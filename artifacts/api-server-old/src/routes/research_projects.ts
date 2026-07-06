import { Router } from "express";
import { eq } from "drizzle-orm";
import { getAuth } from "@clerk/express";
import { db, researchProjectsTable } from "@workspace/db";
import { serializeDates } from "../lib/serialize";
import { runResearchIntelligencePipeline } from "../lib/research_core/pipeline";
import {
  ListResearchProjectsResponse,
  CreateResearchProjectBody,
  GetResearchProjectParams,
  GetResearchProjectResponse,
  DeleteResearchProjectParams,
  DeleteResearchProjectResponse,
} from "@workspace/api-zod";

const router: ReturnType<typeof Router> = Router();

router.get("/research-projects", async (req, res): Promise<void> => {
  const auth = getAuth(req);
  const clerkId = auth?.userId ?? null;

  const rows = clerkId
    ? await db
        .select()
        .from(researchProjectsTable)
        .where(eq(researchProjectsTable.clerkId, clerkId))
        .orderBy(researchProjectsTable.createdAt)
    : await db.select().from(researchProjectsTable).orderBy(researchProjectsTable.createdAt);

  res.json(ListResearchProjectsResponse.parse(serializeDates(rows)));
});

router.post("/research-projects", async (req, res): Promise<void> => {
  const parsed = CreateResearchProjectBody.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ error: parsed.error.message });
    return;
  }

  const { projectName, papers } = parsed.data;

  // Map input papers to include deterministic IDs
  const papersWithId = papers.map((p, idx) => ({
    id: `paper-${Date.now()}-${idx}`,
    title: p.title,
    abstract: p.abstract,
    filename: p.filename || `paper_${idx + 1}.txt`,
    year: p.year ?? undefined
  }));

  // Run the plugin-driven research pipeline
  const pipelineResult = runResearchIntelligencePipeline(papersWithId, projectName);

  const auth = getAuth(req);
  const clerkId = auth?.userId ?? null;

  const [row] = await db
    .insert(researchProjectsTable)
    .values({
      clerkId,
      projectName,
      papers: papersWithId,
      sharedKnowledge: pipelineResult.sharedKnowledge,
      analyses: pipelineResult.analyses,
      analysisVersions: pipelineResult.analysisVersions,
      diagnostics: pipelineResult.diagnostics,
    })
    .returning();

  res.status(201).json(GetResearchProjectResponse.parse(serializeDates(row)));
});

router.get("/research-projects/:id", async (req, res): Promise<void> => {
  const params = GetResearchProjectParams.safeParse(req.params);
  if (!params.success) {
    res.status(400).json({ error: params.error.message });
    return;
  }

  const [row] = await db
    .select()
    .from(researchProjectsTable)
    .where(eq(researchProjectsTable.id, params.data.id));

  if (!row) {
    res.status(404).json({ error: "Research project not found" });
    return;
  }

  res.json(GetResearchProjectResponse.parse(serializeDates(row)));
});

router.delete("/research-projects/:id", async (req, res): Promise<void> => {
  const params = DeleteResearchProjectParams.safeParse(req.params);
  if (!params.success) {
    res.status(400).json({ error: params.error.message });
    return;
  }

  const [row] = await db
    .delete(researchProjectsTable)
    .where(eq(researchProjectsTable.id, params.data.id))
    .returning();

  if (!row) {
    res.status(404).json({ error: "Research project not found" });
    return;
  }

  res.json(DeleteResearchProjectResponse.parse(serializeDates(row)));
});

export default router;
