import type { PaperInsightInput } from "../insight/types";
import type { AcademicInsightAnalysis } from "../insight/types";
import { extractScientificConceptsFromText } from "../insight/taxonomy";
import type { FutureDirectionAggregation } from "./types";

// ─── Deterministic Future-Direction Normalization Rules ──────────────
interface DirectionRule {
  direction: string;
  keywords: string[];
}

const DIRECTION_RULES: DirectionRule[] = [
  {
    direction: "Explainable AI",
    keywords: ["explainab", "interpretab", "xai", "transparency", "transparent model"]
  },
  {
    direction: "Federated Learning",
    keywords: ["federat", "collaborative learning", "decentralized"]
  },
  {
    direction: "Multimodal Learning",
    keywords: ["multimodal", "cross-modal", "audio", "vision"]
  },
  {
    direction: "Privacy-Preserving Systems",
    keywords: ["privacy", "secure", "cryptograph", "differential privacy", "confidential"]
  },
  {
    direction: "Clinical Validation",
    keywords: ["clinical validation", "clinical studies", "clinical trial",
      "hospital deployment", "larger clinical", "real-world clinical"]
  },
  {
    direction: "Benchmark Standardization",
    keywords: ["benchmark", "standardiz", "evaluation framework", "common metric"]
  },
  {
    direction: "Scalability",
    keywords: ["scal", "large-scale", "deployment", "production"]
  },
];

function classifyDirection(sentence: string): string {
  const lower = sentence.toLowerCase();

  // Try rule-based classification first
  for (const rule of DIRECTION_RULES) {
    for (const kw of rule.keywords) {
      if (lower.includes(kw)) {
        return rule.direction;
      }
    }
  }

  // Fallback: use taxonomy concept extraction
  const concepts = extractScientificConceptsFromText(sentence);
  if (concepts.length > 0) {
    return concepts[0]; // Use highest-priority matched concept
  }

  return "General Model Optimization and Scalability";
}

// ─── Sentence-level future-work extraction ───────────────────────────
function segmentSentences(text: string): string[] {
  return text
    .split(/(?<=[.!?])\s+/)
    .map(s => s.trim())
    .filter(s => s.length > 10);
}

const FUTURE_WORK_INDICATORS = [
  /\b(future (works?|research|studies?|directions?)|further research|should (be )?(investigated|explored|studied|evaluated|examined))/i,
  /\b(avenues for future|unresolved questions|remains to be|open challenge|promising direction)/i,
  /\b(we recommend|we suggest|it is recommended)/i,
];

export function aggregateFutureDirections(
  analysis: AcademicInsightAnalysis,
  papers: PaperInsightInput[]
): FutureDirectionAggregation[] {
  const clusters = new Map<string, { papers: Set<string>; snippets: Set<string> }>();

  // Source 1: Reliability analyzer evidence
  for (const rel of analysis.reliability) {
    const futureEvidence = rel.supportingEvidence.filter(e => e.signal === "Future Work & Extensions");
    for (const item of futureEvidence) {
      const direction = classifyDirection(item.sentence);
      if (!clusters.has(direction)) {
        clusters.set(direction, { papers: new Set(), snippets: new Set() });
      }
      clusters.get(direction)!.papers.add(rel.paperTitle);
      clusters.get(direction)!.snippets.add(item.sentence);
    }
  }

  // Source 2: Direct sentence scan for future-work indicators in abstracts
  for (const paper of papers) {
    const sentences = segmentSentences(paper.abstract);
    for (const sent of sentences) {
      if (!FUTURE_WORK_INDICATORS.some(r => r.test(sent))) continue;

      const direction = classifyDirection(sent);
      if (!clusters.has(direction)) {
        clusters.set(direction, { papers: new Set(), snippets: new Set() });
      }
      clusters.get(direction)!.papers.add(paper.title);
      clusters.get(direction)!.snippets.add(sent);
    }
  }

  const result: FutureDirectionAggregation[] = [];
  for (const [direction, data] of clusters.entries()) {
    result.push({
      direction,
      count: data.papers.size,
      contributingPapers: Array.from(data.papers).sort(),
      evidenceSnippets: Array.from(data.snippets).sort()
    });
  }

  return result.sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.direction.localeCompare(b.direction);
  });
}
