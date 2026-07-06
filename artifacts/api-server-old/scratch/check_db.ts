import { db, researchConsensusTable } from "@workspace/db";
import { desc } from "drizzle-orm";

async function main() {
  const rows = await db
    .select()
    .from(researchConsensusTable)
    .orderBy(desc(researchConsensusTable.createdAt))
    .limit(1);

  if (rows.length === 0) {
    console.log("No rows in research_consensus table.");
    return;
  }

  const row = rows[0];
  console.log("PROJECT NAME:", row.projectName);
  console.log("PAPERS COUNT:", row.papers.length);
  for (const p of row.papers) {
    console.log(`  - Title: "${p.title}"`);
    console.log(`    Abstract: "${p.abstract}"`);
  }

  console.log("ANALYSIS RESULTS:");
  console.log("  Consensus count:", row.analysis.consensus.length);
  console.log("  Divergence count:", row.analysis.divergence.length);
  console.log("  Concepts count:", row.analysis.concepts.length);
  console.log("  Methodologies count:", row.analysis.methodologies.length);
  console.log("  Concepts list:", JSON.stringify(row.analysis.concepts.map(c => c.concept)));
  console.log("  Consensus entries:", JSON.stringify(row.analysis.consensus, null, 2));
  console.log("  Summary:", row.analysis.summary);
}

main().catch(err => {
  console.error(err);
  process.exit(1);
});
