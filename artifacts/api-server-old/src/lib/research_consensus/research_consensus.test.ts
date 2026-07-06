import { test } from 'node:test';
import assert from 'node:assert';
import { runResearchConsensusPipeline } from './research_consensus_engine';
import type { PaperInsightInput } from '../insight/types';

// ─── Healthcare/XAI domain papers testing synonym consensus ──────────
const healthcareXAIPapers: PaperInsightInput[] = [
  {
    id: "paper-1",
    title: "Explainability improves clinician trust in AI systems",
    abstract: "In this experiment, we evaluate explainable AI methods for clinical decision support. Results show that explainability improves clinician trust. Limitations include limited datasets. Future research should explore explainable AI techniques.",
    year: 2023
  },
  {
    id: "paper-2",
    title: "Grad-CAM explanations improve physician confidence",
    abstract: "This study proposes Grad-CAM-based explanations for medical imaging. We demonstrate that transparency increases physician confidence and clinical adoption. However, a limitation is privacy concerns for patient data. Future work should investigate federated learning for privacy preservation.",
    year: 2024
  },
  {
    id: "paper-3",
    title: "Explainable AI increases clinical adoption of deep learning",
    abstract: "This systematic literature review synthesizes research on explainable AI in healthcare. We conclude that interpretability improves clinical adoption. However, challenges include limited public datasets and computational cost. Future studies should evaluate clinical validation in hospital deployment.",
    year: 2024
  }
];

test('Consensus - Synonymous findings produce consensus', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  // All three papers talk about explainability improving trust/confidence/adoption
  // These should normalize to the same concept and produce consensus
  assert.ok(result.consensus.length > 0, "Should detect consensus entries from synonymous findings");

  // Find the XAI/explainability-related consensus
  const xaiConsensus = result.consensus.find(c =>
    c.concept.toLowerCase().includes("explainable ai") ||
    c.concept.toLowerCase().includes("clinical decision support")
  );
  assert.ok(xaiConsensus, `Should find Explainable AI or Clinical Decision Support consensus. Got: ${result.consensus.map(c => c.concept).join(", ")}`);
  assert.ok(xaiConsensus!.count >= 2, `Consensus should have ≥2 supporting papers, got ${xaiConsensus!.count}`);
  assert.ok(xaiConsensus!.strength, "Consensus should include strength rating");
});

test('Consensus - Methodology detection does not misclassify reviews', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  // Paper 3 is a "systematic literature review" — it should NOT be classified as "Case Study"
  const caseStudy = result.methodologies.find(m => m.methodology === "Case Study");
  const slr = result.methodologies.find(m => m.methodology === "Systematic Literature Review");

  assert.ok(slr, "Should detect Systematic Literature Review methodology");
  // Paper 3 says "systematic literature review" — it should not appear as Case Study
  if (caseStudy) {
    assert.ok(
      !caseStudy.contributingPapers.some(p => p.includes("Explainable AI increases clinical adoption")),
      "Systematic literature review paper should NOT be misclassified as Case Study"
    );
  }
});

test('Consensus - Limitation normalization clusters equivalent phrases', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  assert.ok(result.limitations.length > 0, "Should have aggregated limitations");

  // "limited datasets" and "limited public datasets" should cluster together
  const datasetLim = result.limitations.find(l => l.limitation === "Limited Datasets");
  assert.ok(datasetLim, `Should cluster under "Limited Datasets". Got: ${result.limitations.map(l => l.limitation).join(", ")}`);
  assert.ok(datasetLim!.count >= 2, `Limited Datasets should have ≥2 papers, got ${datasetLim!.count}`);
});

test('Consensus - Future directions cluster by normalized concepts', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  assert.ok(result.futureDirections.length > 0, "Should have aggregated future directions");

  // Paper 1 says "explore explainable AI techniques"
  // Paper 3 says "clinical validation in hospital deployment"
  const xaiDir = result.futureDirections.find(f => f.direction === "Explainable AI");
  assert.ok(xaiDir, `Should group under "Explainable AI" future direction. Got: ${result.futureDirections.map(f => f.direction).join(", ")}`);
});

test('Consensus - Executive summary reflects highest-ranked consensus', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  // Summary should NOT contain "fragmented developmental stages" when consensus exists
  assert.ok(!result.summary.includes("fragmented developmental stages"),
    "Summary should not say 'fragmented' when consensus exists");

  // Summary should mention the top concept
  assert.ok(result.summary.includes("consistently demonstrates"),
    "Summary should describe strongest consensus with 'consistently demonstrates'");
});

test('Consensus - Scientific concept detection finds healthcare-domain concepts', () => {
  const result = runResearchConsensusPipeline(healthcareXAIPapers);

  const conceptNames = result.concepts.map(c => c.concept);

  assert.ok(conceptNames.includes("Explainable AI"),
    `Should detect "Explainable AI". Got: ${conceptNames.join(", ")}`);
  assert.ok(
    conceptNames.includes("Clinical Decision Support") || conceptNames.includes("Deep Learning"),
    `Should detect healthcare/ML domain concepts. Got: ${conceptNames.join(", ")}`
  );
});

test('Consensus - Determinism & byte-level reproducibility', () => {
  const result1 = runResearchConsensusPipeline(healthcareXAIPapers);
  const result2 = runResearchConsensusPipeline(healthcareXAIPapers);

  assert.deepStrictEqual(result1, result2, "Output must be byte-level identical across runs");
});
