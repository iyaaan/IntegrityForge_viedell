import { Router } from "express";
import { eq } from "drizzle-orm";
import { getAuth } from "@clerk/express";
import { db, academicInsightsTable, researchProjectsTable } from "@workspace/db";
import { serializeDates } from "../lib/serialize";
import { runResearchIntelligencePipeline } from "../lib/research_core/pipeline";
import {
  ListAcademicInsightsResponse,
  CreateAcademicInsightBody,
  GetAcademicInsightParams,
  GetAcademicInsightResponse,
  DeleteAcademicInsightParams,
  DeleteAcademicInsightResponse,
} from "@workspace/api-zod";

const router: ReturnType<typeof Router> = Router();

router.get("/academic-insights", async (req, res): Promise<void> => {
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
    analysis: r.analyses.academicInsights || { reliability: [], claimNetwork: { nodes: [], edges: [] }, timeline: [], rankedConcepts: [] },
    createdAt: r.createdAt
  }));

  // 2. Fetch from legacy academic insights
  const legacyRows = clerkId
    ? await db
        .select()
        .from(academicInsightsTable)
        .where(eq(academicInsightsTable.clerkId, clerkId))
        .orderBy(academicInsightsTable.createdAt)
    : await db.select().from(academicInsightsTable).orderBy(academicInsightsTable.createdAt);

  const sanitizedLegacy = legacyRows.map((row) => {
    const analysis = row.analysis as any;
    if (analysis && !analysis.rankedConcepts) {
      analysis.rankedConcepts = [];
    }
    return row;
  });

  const combined = [...mappedUnified, ...sanitizedLegacy];

  res.json(ListAcademicInsightsResponse.parse(serializeDates(combined)));
});

router.post("/academic-insights", async (req, res): Promise<void> => {
  const parsed = CreateAcademicInsightBody.safeParse(req.body);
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
    analysis: row.analyses.academicInsights || { reliability: [], claimNetwork: { nodes: [], edges: [] }, timeline: [], rankedConcepts: [] },
    createdAt: row.createdAt
  };

  res.status(201).json(GetAcademicInsightResponse.parse(serializeDates(responsePayload)));
});

router.get("/academic-insights/:id", async (req, res): Promise<void> => {
  const params = GetAcademicInsightParams.safeParse(req.params);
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
      analysis: unifiedRow.analyses.academicInsights || { reliability: [], claimNetwork: { nodes: [], edges: [] }, timeline: [], rankedConcepts: [] },
      createdAt: unifiedRow.createdAt
    };
    res.json(GetAcademicInsightResponse.parse(serializeDates(payload)));
    return;
  }

  // 2. Fallback to legacy
  const [legacyRow] = await db
    .select()
    .from(academicInsightsTable)
    .where(eq(academicInsightsTable.id, params.data.id));

  if (!legacyRow) {
    res.status(404).json({ error: "Academic insight not found" });
    return;
  }

  const analysis = legacyRow.analysis as any;
  if (analysis && !analysis.rankedConcepts) {
    analysis.rankedConcepts = [];
  }

  res.json(GetAcademicInsightResponse.parse(serializeDates(legacyRow)));
});

router.delete("/academic-insights/:id", async (req, res): Promise<void> => {
  const params = DeleteAcademicInsightParams.safeParse(req.params);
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
      analysis: unifiedRow.analyses.academicInsights || { reliability: [], claimNetwork: { nodes: [], edges: [] }, timeline: [], rankedConcepts: [] },
      createdAt: unifiedRow.createdAt
    };
    res.json(DeleteAcademicInsightResponse.parse(serializeDates(payload)));
    return;
  }

  // Fallback to legacy
  const [legacyRow] = await db
    .delete(academicInsightsTable)
    .where(eq(academicInsightsTable.id, params.data.id))
    .returning();

  if (!legacyRow) {
    res.status(404).json({ error: "Academic insight not found" });
    return;
  }

  res.json(DeleteAcademicInsightResponse.parse(serializeDates(legacyRow)));
});

export default router;
