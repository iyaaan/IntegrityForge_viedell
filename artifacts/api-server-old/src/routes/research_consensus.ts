import { Router } from "express";
import { eq } from "drizzle-orm";
import { getAuth } from "@clerk/express";
import { db, researchConsensusTable, researchProjectsTable } from "@workspace/db";
import { serializeDates } from "../lib/serialize";
import { runResearchIntelligencePipeline } from "../lib/research_core/pipeline";
import {
  ListResearchConsensusResponse,
  CreateResearchConsensusBody,
  GetResearchConsensusParams,
  GetResearchConsensusResponse,
  DeleteResearchConsensusParams,
  DeleteResearchConsensusResponse,
} from "@workspace/api-zod";

const router: ReturnType<typeof Router> = Router();

router.get("/research-consensus", async (req, res): Promise<void> => {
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
    analysis: r.analyses.researchConsensus || {
      consensus: [],
      divergence: [],
      trends: [],
      methodologies: [],
      concepts: [],
      limitations: [],
      futureDirections: [],
      maturity: { level: "Emerging", score: 0, reasons: [] },
      summary: ""
    },
    createdAt: r.createdAt
  }));

  // 2. Fetch from legacy research consensus
  const legacyRows = clerkId
    ? await db
        .select()
        .from(researchConsensusTable)
        .where(eq(researchConsensusTable.clerkId, clerkId))
        .orderBy(researchConsensusTable.createdAt)
    : await db.select().from(researchConsensusTable).orderBy(researchConsensusTable.createdAt);

  const combined = [...mappedUnified, ...legacyRows];

  res.json(ListResearchConsensusResponse.parse(serializeDates(combined)));
});

router.post("/research-consensus", async (req, res): Promise<void> => {
  const parsed = CreateResearchConsensusBody.safeParse(req.body);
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
    year: p.year ?? undefined
  }));

  // Create unified research project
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
    analysis: row.analyses.researchConsensus || {
      consensus: [],
      divergence: [],
      trends: [],
      methodologies: [],
      concepts: [],
      limitations: [],
      futureDirections: [],
      maturity: { level: "Emerging", score: 0, reasons: [] },
      summary: ""
    },
    createdAt: row.createdAt
  };

  res.status(201).json(GetResearchConsensusResponse.parse(serializeDates(responsePayload)));
});

router.get("/research-consensus/:id", async (req, res): Promise<void> => {
  const params = GetResearchConsensusParams.safeParse(req.params);
  if (!params.success) {
    res.status(400).json({ error: params.error.message });
    return;
  }

  // 1. Try unified research projects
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
      analysis: unifiedRow.analyses.researchConsensus || {
        consensus: [],
        divergence: [],
        trends: [],
        methodologies: [],
        concepts: [],
        limitations: [],
        futureDirections: [],
        maturity: { level: "Emerging", score: 0, reasons: [] },
        summary: ""
      },
      createdAt: unifiedRow.createdAt
    };
    res.json(GetResearchConsensusResponse.parse(serializeDates(payload)));
    return;
  }

  // 2. Fallback to legacy
  const [legacyRow] = await db
    .select()
    .from(researchConsensusTable)
    .where(eq(researchConsensusTable.id, params.data.id));

  if (!legacyRow) {
    res.status(404).json({ error: "Research consensus report not found" });
    return;
  }

  res.json(GetResearchConsensusResponse.parse(serializeDates(legacyRow)));
});

router.delete("/research-consensus/:id", async (req, res): Promise<void> => {
  const params = DeleteResearchConsensusParams.safeParse(req.params);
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
      analysis: unifiedRow.analyses.researchConsensus || {
        consensus: [],
        divergence: [],
        trends: [],
        methodologies: [],
        concepts: [],
        limitations: [],
        futureDirections: [],
        maturity: { level: "Emerging", score: 0, reasons: [] },
        summary: ""
      },
      createdAt: unifiedRow.createdAt
    };
    res.json(DeleteResearchConsensusResponse.parse(serializeDates(payload)));
    return;
  }

  // Fallback to legacy
  const [legacyRow] = await db
    .delete(researchConsensusTable)
    .where(eq(researchConsensusTable.id, params.data.id))
    .returning();

  if (!legacyRow) {
    res.status(404).json({ error: "Research consensus report not found" });
    return;
  }

  res.json(DeleteResearchConsensusResponse.parse(serializeDates(legacyRow)));
});

export default router;
