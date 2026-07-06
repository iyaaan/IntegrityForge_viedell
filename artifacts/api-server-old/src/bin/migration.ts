import { db, gapAnalysesTable, academicInsightsTable, researchConsensusTable, researchProjectsTable } from "@workspace/db";
import { runResearchIntelligencePipeline } from "../lib/research_core/pipeline";

async function runMigration() {
  console.log("Starting research platform database consolidation migration...");

  // 1. Fetch all legacy rows
  const gapRows = await db.select().from(gapAnalysesTable);
  const insightRows = await db.select().from(academicInsightsTable);
  const consensusRows = await db.select().from(researchConsensusTable);

  console.log(`Found legacy entries:
  - Gap analyses: ${gapRows.length}
  - Academic insights: ${insightRows.length}
  - Research consensus: ${consensusRows.length}`);

  // Group by (clerkId + projectName) to merge them into unified projects
  const groups = new Map<string, {
    clerkId: string | null;
    projectName: string;
    papers: Array<any>;
  }>();

  function addPapers(clerkId: string | null, projectName: string, papers: any[]) {
    const key = `${clerkId || "null"}::${projectName}`;
    if (!groups.has(key)) {
      groups.set(key, { clerkId, projectName, papers: [] });
    }
    const group = groups.get(key)!;
    // Add unique papers by title
    for (const p of papers) {
      if (!group.papers.some(gp => gp.title.toLowerCase() === p.title.toLowerCase())) {
        group.papers.push(p);
      }
    }
  }

  for (const row of gapRows) {
    addPapers(row.clerkId, row.projectName, row.papers);
  }
  for (const row of insightRows) {
    addPapers(row.clerkId, row.projectName, row.papers);
  }
  for (const row of consensusRows) {
    addPapers(row.clerkId, row.projectName, row.papers);
  }

  console.log(`Grouping complete. Found ${groups.size} unified Research Projects to create.`);

  let migratedCount = 0;
  for (const [key, val] of groups.entries()) {
    console.log(`Migrating project: "${val.projectName}" with ${val.papers.length} papers...`);

    try {
      // Re-run the unified pipeline to build first-class SharedKnowledge and analyses
      const pipelineResult = runResearchIntelligencePipeline(val.papers, val.projectName);

      await db.insert(researchProjectsTable).values({
        clerkId: val.clerkId,
        projectName: val.projectName,
        papers: val.papers,
        sharedKnowledge: pipelineResult.sharedKnowledge,
        analyses: pipelineResult.analyses,
        analysisVersions: pipelineResult.analysisVersions,
        diagnostics: pipelineResult.diagnostics,
      });

      migratedCount++;
    } catch (err) {
      console.error(`Failed to migrate project "${val.projectName}":`, err);
    }
  }

  console.log(`\nMigration completed successfully. Migrated ${migratedCount} projects.`);
}

runMigration().catch(err => {
  console.error("Migration failed:", err);
  process.exit(1);
});
