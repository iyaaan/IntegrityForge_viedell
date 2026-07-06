import { Router } from "express";
import { eq } from "drizzle-orm";
import { getAuth } from "@clerk/express";
import { db, gapAnalysesTable, researchProjectsTable } from "@workspace/db";
import { serializeDates } from "../lib/serialize";
import {
  ListGapAnalysesResponse,
  CreateGapAnalysisBody,
  GetGapAnalysisParams,
  GetGapAnalysisResponse,
  DeleteGapAnalysisParams,
  DeleteGapAnalysisResponse,
} from "@workspace/api-zod";
import { runResearchIntelligencePipeline } from "../lib/research_core/pipeline";

const router: ReturnType<typeof Router> = Router();

router.get("/gap-analyses", async (req, res): Promise<void> => {
  const auth = getAuth(req);
  const clerkId = auth?.userId ?? null;

  // 1. Fetch from unified research projects
  const unifiedRows = clerkId
    ? await db
        .select()
        .from(researchProjectsTable)
        .where(eq(researchProjectsTable.clerkId, clerkId))
        .orderBy(researchProjectsTable.createdAt)
    : await db.select().from(researchProjectsTable).orderBy(researchProjectsTable.createdAt);

  const mappedUnified = unifiedRows.map(r => ({
    id: r.id,
    clerkId: r.clerkId,
    projectName: r.projectName,
    papers: r.papers,
    analysis: r.analyses.gapAnalysis || { topics: [], gaps: [], trends: [] },
    createdAt: r.createdAt
  }));

  // 2. Fetch from legacy gap analyses table for fallbacks
  const legacyRows = clerkId
    ? await db
        .select()
        .from(gapAnalysesTable)
        .where(eq(gapAnalysesTable.clerkId, clerkId))
        .orderBy(gapAnalysesTable.createdAt)
    : await db.select().from(gapAnalysesTable).orderBy(gapAnalysesTable.createdAt);

  // Combine results
  const combined = [...mappedUnified, ...legacyRows];

  res.json(ListGapAnalysesResponse.parse(serializeDates(combined)));
});

router.post("/gap-analyses", async (req, res): Promise<void> => {
  const parsed = CreateGapAnalysisBody.safeParse(req.body);
  if (!parsed.success) {
    res.status(400).json({ error: parsed.error.message });
    return;
  }

  const { projectName, papers } = parsed.data;

  const papersWithId = papers.map((p, idx) => ({
    id: `paper-${Date.now()}-${idx}`,
    title: p.title,
    abstract: p.abstract,
    filename: p.filename || `paper_${idx + 1}.txt`,
    year: (p as any).year ?? undefined
  }));

  // Create unified research project instead of a separate legacy gap analysis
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

  const responsePayload = {
    id: row.id,
    clerkId: row.clerkId,
    projectName: row.projectName,
    papers: row.papers,
    analysis: row.analyses.gapAnalysis || { topics: [], gaps: [], trends: [] },
    createdAt: row.createdAt
  };

  res.status(201).json(GetGapAnalysisResponse.parse(serializeDates(responsePayload)));
});

router.get("/gap-analyses/:id", async (req, res): Promise<void> => {
  const params = GetGapAnalysisParams.safeParse(req.params);
  if (!params.success) {
    res.status(400).json({ error: params.error.message });
    return;
  }

  // 1. Try fetching from unified research projects
  const [unifiedRow] = await db
    .select()
    .from(researchProjectsTable)
    .where(eq(researchProjectsTable.id, params.data.id));

  if (unifiedRow) {
    const payload = {
      id: unifiedRow.id,
      clerkId: unifiedRow.clerkId,
      projectName: unifiedRow.projectName,
      papers: unifiedRow.papers,
      analysis: unifiedRow.analyses.gapAnalysis || { topics: [], gaps: [], trends: [] },
      createdAt: unifiedRow.createdAt
    };
    res.json(GetGapAnalysisResponse.parse(serializeDates(payload)));
    return;
  }

  // 2. Fallback to legacy gap analyses
  const [legacyRow] = await db
    .select()
    .from(gapAnalysesTable)
    .where(eq(gapAnalysesTable.id, params.data.id));

  if (!legacyRow) {
    res.status(404).json({ error: "Gap analysis not found" });
    return;
  }

  res.json(GetGapAnalysisResponse.parse(serializeDates(legacyRow)));
});

router.delete("/gap-analyses/:id", async (req, res): Promise<void> => {
  const params = DeleteGapAnalysisParams.safeParse(req.params);
  if (!params.success) {
    res.status(400).json({ error: params.error.message });
    return;
  }

  // Try unified project deletion first
  const [unifiedRow] = await db
    .delete(researchProjectsTable)
    .where(eq(researchProjectsTable.id, params.data.id))
    .returning();

  if (unifiedRow) {
    const payload = {
      id: unifiedRow.id,
      clerkId: unifiedRow.clerkId,
      projectName: unifiedRow.projectName,
      papers: unifiedRow.papers,
      analysis: unifiedRow.analyses.gapAnalysis || { topics: [], gaps: [], trends: [] },
      createdAt: unifiedRow.createdAt
    };
    res.json(DeleteGapAnalysisResponse.parse(serializeDates(payload)));
    return;
  }

  // Fallback to legacy gap analyses deletion
  const [legacyRow] = await db
    .delete(gapAnalysesTable)
    .where(eq(gapAnalysesTable.id, params.data.id))
    .returning();

  if (!legacyRow) {
    res.status(404).json({ error: "Gap analysis not found" });
    return;
  }

  res.json(DeleteGapAnalysisResponse.parse(serializeDates(legacyRow)));
});

export default router;
