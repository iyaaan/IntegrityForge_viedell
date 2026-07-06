import type { PaperInsightInput } from "../insight/types";
import type { AcademicInsightAnalysis } from "../insight/types";
import type { LimitationAggregation } from "./types";

// ─── Deterministic Limitation Normalization Rules ─────────────────────
interface LimitationRule {
  cluster: string;
  keywords: string[];
}

const LIMITATION_RULES: LimitationRule[] = [
  {
    cluster: "Limited Datasets",
    keywords: ["limited dataset", "small dataset", "insufficient dataset", "limited public dataset",
      "limited data", "small sample", "sample size", "limited training data", "scarce data",
      "data scarcity", "lack of data", "insufficient data"]
  },
  {
    cluster: "Class Imbalance",
    keywords: ["class imbalance", "imbalanced", "skew", "unbalanced", "data imbalance"]
  },
  {
    cluster: "Lack of Explainability",
    keywords: ["explainab", "interpretab", "black box", "transparency", "opaque",
      "lack of explanation", "not interpretable"]
  },
  {
    cluster: "Privacy",
    keywords: ["privacy", "patient privacy", "data confidentiality", "confidential",
      "data protection", "sensitive data"]
  },
  {
    cluster: "Benchmark Standardization",
    keywords: ["benchmark", "evaluation standard", "inconsistent protocol", "missing evaluation",
      "lack of benchmark", "standardiz", "no common metric", "evaluation metric"]
  },
  {
    cluster: "Computational Cost",
    keywords: ["computational", "compute", "training overhead", "high cost",
      "resource-intensive", "gpu", "memory requirement", "scalab"]
  },
  {
    cluster: "Generalizability",
    keywords: ["generaliz", "domain-specific", "domain specific", "transferab",
      "cross-domain", "external validity", "limited scope"]
  },
];

function classifyLimitation(sentence: string): string {
  const lower = sentence.toLowerCase();
  for (const rule of LIMITATION_RULES) {
    for (const kw of rule.keywords) {
      if (lower.includes(kw)) {
        return rule.cluster;
      }
    }
  }
  return "Evaluation and Generalizability Constraints";
}

// ─── Sentence-level limitation extraction ────────────────────────────
function segmentSentences(text: string): string[] {
  return text
    .split(/(?<=[.!?])\s+/)
    .map(s => s.trim())
    .filter(s => s.length > 10);
}

const LIMITATION_INDICATORS = [
  /\b(limitation|limits?|restricted?|constrains?|excludes?|threats? to validity|does not address|scope is restricted)/i,
  /\b(unable to|not cover|fails? to|challenge|difficult|drawback)/i,
  /\b(however|although|despite|nonetheless|nevertheless)/i,
];

export function aggregateLimitations(
  analysis: AcademicInsightAnalysis,
  papers: PaperInsightInput[]
): LimitationAggregation[] {
  const clusters = new Map<string, { papers: Set<string>; snippets: Set<string> }>();

  // Source 1: Reliability analyzer evidence (already extracted)
  for (const rel of analysis.reliability) {
    const limits = rel.supportingEvidence.filter(e => e.signal === "Limitations Discussion");
    for (const item of limits) {
      const cluster = classifyLimitation(item.sentence);
      if (!clusters.has(cluster)) {
        clusters.set(cluster, { papers: new Set(), snippets: new Set() });
      }
      clusters.get(cluster)!.papers.add(rel.paperTitle);
      clusters.get(cluster)!.snippets.add(item.sentence);
    }
  }

  // Source 2: Direct sentence scan for limitation indicators in abstracts
  for (const paper of papers) {
    const sentences = segmentSentences(paper.abstract);
    for (const sent of sentences) {
      if (!LIMITATION_INDICATORS.some(r => r.test(sent))) continue;

      const cluster = classifyLimitation(sent);
      if (!clusters.has(cluster)) {
        clusters.set(cluster, { papers: new Set(), snippets: new Set() });
      }
      clusters.get(cluster)!.papers.add(paper.title);
      clusters.get(cluster)!.snippets.add(sent);
    }
  }

  const result: LimitationAggregation[] = [];
  for (const [limitation, data] of clusters.entries()) {
    result.push({
      limitation,
      count: data.papers.size,
      contributingPapers: Array.from(data.papers).sort(),
      evidenceSnippets: Array.from(data.snippets).sort()
    });
  }

  return result.sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.limitation.localeCompare(b.limitation);
  });
}
