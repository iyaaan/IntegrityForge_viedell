import type { PaperInsightInput } from "../insight/types";
import { runAcademicInsightPipeline } from "../insight/pipeline";
import { extractScientificConceptsFromText } from "../insight/taxonomy";
import { extractConsensusAndDivergence } from "./consensus_engine";
import { analyzeTrends } from "./trend_analyzer";
import { aggregateMethodologies } from "./methodology_aggregator";
import { aggregateLimitations } from "./limitation_aggregator";
import { aggregateFutureDirections } from "./future_direction";
import type {
  ResearchConsensusAnalysis,
  ConceptAggregation,
  MaturityAssessment
} from "./types";

export function runResearchConsensusPipeline(papers: PaperInsightInput[]): ResearchConsensusAnalysis {
  // 1. Run Academic Insight Pipeline to get grounding data (reuse existing pipelines)
  const insightAnalysis = runAcademicInsightPipeline(papers);

  // 2. Extract consensus and divergence (now concept-normalized + polarity-aware)
  const { consensus, divergence } = extractConsensusAndDivergence(insightAnalysis, papers);

  // 3. Analyze trends
  const trends = analyzeTrends(insightAnalysis);

  // 4. Aggregate methodologies
  const methodologies = aggregateMethodologies(papers);

  // 5. Aggregate dominant scientific concepts (reuse taxonomy)
  const conceptMap = new Map<string, Set<string>>();
  for (const paper of papers) {
    const concepts = extractScientificConceptsFromText(`${paper.title}. ${paper.abstract}`);
    for (const c of concepts) {
      if (!conceptMap.has(c)) {
        conceptMap.set(c, new Set());
      }
      conceptMap.get(c)!.add(paper.title);
    }
  }
  const concepts: ConceptAggregation[] = Array.from(conceptMap.entries()).map(([concept, papersSet]) => ({
    concept,
    count: papersSet.size,
    contributingPapers: Array.from(papersSet).sort()
  })).sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.concept.localeCompare(b.concept);
  });

  // 6. Aggregate limitations (now with expanded normalization)
  const limitations = aggregateLimitations(insightAnalysis, papers);

  // 7. Aggregate future directions (now concept-clustered)
  const futureDirections = aggregateFutureDirections(insightAnalysis, papers);

  // 8. Research Maturity Assessment (Rule Engine)
  const uniqueYears = new Set(trends.map(t => t.year));
  const uniqueMethods = new Set(methodologies.map(m => m.methodology));
  const uniqueConcepts = new Set(concepts.map(c => c.concept));

  const yearsScore = Math.min(3, uniqueYears.size);
  const methodsScore = Math.min(3, uniqueMethods.size);
  const consensusScore = Math.min(3, consensus.length);
  const futureScore = Math.min(3, futureDirections.length);
  const conceptsScore = Math.min(3, uniqueConcepts.size);

  const maturityScore = yearsScore + methodsScore + consensusScore + futureScore + conceptsScore;
  let level: "Emerging" | "Growing" | "Mature" = "Emerging";
  if (maturityScore >= 8) {
    level = "Mature";
  } else if (maturityScore >= 4) {
    level = "Growing";
  }

  const reasons: string[] = [];
  if (uniqueYears.size >= 2) reasons.push("increasing publication count");
  if (uniqueMethods.size >= 3) reasons.push("recurring methodologies");
  if (consensus.length >= 1) reasons.push("established research consensus");
  if (futureDirections.length >= 2) reasons.push("multiple future work recommendations");
  if (uniqueConcepts.size >= 3) reasons.push("diverse concept coverage");

  const maturity: MaturityAssessment = {
    level,
    score: maturityScore,
    reasons: reasons.length > 0 ? reasons : ["limited research activity signals"]
  };

  // 9. Executive Summary (Template-based, evidence-grounded)
  const topConceptsStr = concepts.slice(0, 3).map(c => c.concept).join(", ");
  const topMethodsStr = methodologies.slice(0, 2).map(m => m.methodology).join(" and ");

  // Use highest-ranked consensus for "strongest consensus" sentence
  let strongestConsensusStr: string;
  if (consensus.length > 0) {
    const top = consensus[0];
    const conceptName = top.concept.replace(/ — Positive Impact$/, "").replace(/ — Challenges$/, "");
    const paperNames = top.supportingPapers.slice(0, 3).join(", ");
    strongestConsensusStr = `that ${conceptName} consistently demonstrates significant research impact, supported by ${top.count} papers (${paperNames})`;
  } else {
    strongestConsensusStr = "that research is still in early developmental stages with no strong cross-paper agreement yet detected";
  }

  const recurringLimits = limitations.length > 0
    ? limitations.slice(0, 3).map(l => l.limitation.toLowerCase()).join(", ")
    : "general methodology and validation constraints";

  const recurringFuture = futureDirections.length > 0
    ? futureDirections.slice(0, 2).map(f => f.direction.toLowerCase()).join(" and ")
    : "further research extensions";

  const summary = `Research Landscape Summary\n\n` +
    `The uploaded literature primarily investigates ${topConceptsStr || "specialized domain topics"}.\n\n` +
    `Most studies employ ${topMethodsStr || "experimental"} methodologies.\n\n` +
    `The strongest consensus is ${strongestConsensusStr}.\n\n` +
    `Recurring challenges include ${recurringLimits}.\n\n` +
    `Recent publications indicate increasing interest in ${recurringFuture}.\n\n` +
    `Overall, the literature suggests a ${level.toLowerCase()} transition toward advanced intelligent systems.`;

  return {
    consensus,
    divergence,
    trends,
    methodologies,
    concepts,
    limitations,
    futureDirections,
    maturity,
    summary
  };
}
