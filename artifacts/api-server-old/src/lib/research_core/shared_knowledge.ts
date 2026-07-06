import type { PaperInsightInput } from "../insight/types";
import { extractScientificConceptsFromText } from "./concept_taxonomy";
import { extractMethodologies } from "./methodology_taxonomy";
import { detectPolarity } from "./polarity_patterns";
import { EVIDENCE_PATTERNS, ASSERTION_VERBS, segmentSentences } from "./evidence_patterns";
import { classifyDomain } from "../gap/01_classifier";
import { extractPaperContributions } from "../gap/02b_contribution_extractor";

export interface SharedKnowledge {
  metadata: Array<{ paperId: string; title: string; abstract: string; filename?: string; year: number }>;
  publicationTimeline: Array<{ year: number; papers: string[] }>;
  concepts: Array<{ paperId: string; list: string[] }>;
  methodologies: Array<{ paperId: string; list: string[] }>;
  claims: Array<{ paperId: string; list: Array<{ sentence: string; label: string }> }>;
  evidenceSignals: Array<{ paperId: string; list: Array<{ signal: string; sentence: string }> }>;
  limitations: Array<{ paperId: string; list: Array<{ sentence: string; cluster: string }> }>;
  futureDirections: Array<{ paperId: string; list: Array<{ sentence: string; direction: string }> }>;
  contributions: Array<{ paperId: string; list: string[] }>;
  keywords: Array<{ paperId: string; list: string[] }>;
  domainScores: Array<{ paperId: string; domain: string; score: number }>;
}

// Helper: infer publication year if not given
function extractYear(paper: PaperInsightInput): number {
  if (paper.year && paper.year >= 1900 && paper.year <= 2100) {
    return paper.year;
  }
  const text = `${paper.title} ${paper.abstract} ${paper.filename || ""}`;
  const match = text.match(/\b(19\d{2}|20\d{2})\b/);
  if (match) {
    const parsed = parseInt(match[1], 10);
    if (parsed >= 1900 && parsed <= 2100) return parsed;
  }
  return 2024;
}

// Helper: classify limitations
function classifyLimitation(sentence: string): string {
  const lower = sentence.toLowerCase();
  const LIMITATION_RULES = [
    {
      cluster: "Limited Datasets",
      keywords: ["limited dataset", "small dataset", "insufficient dataset", "limited public dataset", "limited data", "small sample", "sample size", "limited training data", "scarce data", "data scarcity", "lack of data", "insufficient data"]
    },
    {
      cluster: "Class Imbalance",
      keywords: ["class imbalance", "imbalanced", "skew", "unbalanced", "data imbalance"]
    },
    {
      cluster: "Lack of Explainability",
      keywords: ["explainab", "interpretab", "black box", "transparency", "opaque", "lack of explanation", "not interpretable"]
    },
    {
      cluster: "Privacy",
      keywords: ["privacy", "patient privacy", "data confidentiality", "confidential", "data protection", "sensitive data"]
    },
    {
      cluster: "Benchmark Standardization",
      keywords: ["benchmark", "evaluation standard", "inconsistent protocol", "missing evaluation", "lack of benchmark", "standardiz", "no common metric", "evaluation metric"]
    },
    {
      cluster: "Computational Cost",
      keywords: ["computational", "compute", "training overhead", "high cost", "resource-intensive", "gpu", "memory requirement", "scalab"]
    },
    {
      cluster: "Generalizability",
      keywords: ["generaliz", "domain-specific", "domain specific", "transferab", "cross-domain", "external validity", "limited scope"]
    },
  ];

  for (const rule of LIMITATION_RULES) {
    for (const kw of rule.keywords) {
      if (lower.includes(kw)) {
        return rule.cluster;
      }
    }
  }
  return "Evaluation and Generalizability Constraints";
}

// Helper: classify future work
function classifyDirection(sentence: string): string {
  const lower = sentence.toLowerCase();
  const DIRECTION_RULES = [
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
      keywords: ["clinical validation", "clinical studies", "clinical trial", "hospital deployment", "larger clinical", "real-world clinical"]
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

  for (const rule of DIRECTION_RULES) {
    for (const kw of rule.keywords) {
      if (lower.includes(kw)) {
        return rule.direction;
      }
    }
  }

  const concepts = extractScientificConceptsFromText(sentence);
  if (concepts.length > 0) {
    return concepts[0];
  }

  return "General Model Optimization and Scalability";
}

export function extractSharedKnowledge(papers: PaperInsightInput[], projectName?: string): SharedKnowledge {
  const metadata: SharedKnowledge["metadata"] = [];
  const publicationTimelineMap = new Map<number, Set<string>>();
  const concepts: SharedKnowledge["concepts"] = [];
  const methodologies: SharedKnowledge["methodologies"] = [];
  const claims: SharedKnowledge["claims"] = [];
  const evidenceSignals: SharedKnowledge["evidenceSignals"] = [];
  const limitations: SharedKnowledge["limitations"] = [];
  const futureDirections: SharedKnowledge["futureDirections"] = [];
  const contributions: SharedKnowledge["contributions"] = [];
  const keywords: SharedKnowledge["keywords"] = [];
  const domainScores: SharedKnowledge["domainScores"] = [];

  // Run legacy classification and contributions
  const contributionsList = extractPaperContributions(papers);
  const domainList = classifyDomain(papers, projectName);

  for (const paper of papers) {
    const year = extractYear(paper);
    const paperId = paper.id;

    metadata.push({
      paperId,
      title: paper.title,
      abstract: paper.abstract,
      filename: paper.filename,
      year
    });

    if (!publicationTimelineMap.has(year)) {
      publicationTimelineMap.set(year, new Set());
    }
    publicationTimelineMap.get(year)!.add(paper.title);

    // Extract concepts
    const conceptsList = extractScientificConceptsFromText(`${paper.title}. ${paper.abstract}`);
    concepts.push({ paperId, list: conceptsList });

    // Extract methodologies
    const methodologiesList = extractMethodologies(paper.abstract);
    methodologies.push({ paperId, list: methodologiesList });

    // Extract claims
    const fullText = `${paper.title}. ${paper.abstract}`;
    const sentences = segmentSentences(fullText);
    const claimList: Array<{ sentence: string; label: string }> = [];
    for (const sent of sentences) {
      if (ASSERTION_VERBS.some(regex => regex.test(sent))) {
        let label = sent;
        if (label.length > 85) {
          label = label.substring(0, 82) + "...";
        }
        claimList.push({
          sentence: sent,
          label: label.replace(/\s+/g, " ").trim()
        });
      }
    }
    if (claimList.length === 0) {
      claimList.push({ sentence: paper.title, label: paper.title });
    }
    claims.push({ paperId, list: claimList });

    // Extract evidence signals (reliability signals)
    const evidenceList: Array<{ signal: string; sentence: string }> = [];
    const limitationsList: Array<{ sentence: string; cluster: string }> = [];
    const futureList: Array<{ sentence: string; direction: string }> = [];

    for (const sent of sentences) {
      for (const rule of EVIDENCE_PATTERNS) {
        if (rule.patterns.some(p => p.test(sent))) {
          evidenceList.push({ signal: rule.signal, sentence: sent });
          if (rule.signal === "Limitations Discussion") {
            limitationsList.push({ sentence: sent, cluster: classifyLimitation(sent) });
          } else if (rule.signal === "Future Work & Extensions") {
            futureList.push({ sentence: sent, direction: classifyDirection(sent) });
          }
        }
      }
    }

    // Direct sentence scans fallback for limitations & future indicators
    const LIMITATION_INDICATORS = [
      /\b(limitation|limits?|restricted?|constrains?|excludes?|threats? to validity|does not address|scope is restricted)/i,
      /\b(unable to|not cover|fails? to|challenge|difficult|drawback)/i,
      /\b(however|although|despite|nonetheless|nevertheless)/i,
    ];
    const FUTURE_WORK_INDICATORS = [
      /\b(future (works?|research|studies?|directions?)|further research|should (be )?(investigated|explored|studied|evaluated|examined))/i,
      /\b(avenues for future|unresolved questions|remains to be|open challenge|promising direction)/i,
      /\b(we recommend|we suggest|it is recommended)/i,
    ];

    for (const sent of sentences) {
      if (LIMITATION_INDICATORS.some(r => r.test(sent))) {
        const cluster = classifyLimitation(sent);
        if (!limitationsList.some(l => l.sentence === sent)) {
          limitationsList.push({ sentence: sent, cluster });
        }
      }
      if (FUTURE_WORK_INDICATORS.some(r => r.test(sent))) {
        const direction = classifyDirection(sent);
        if (!futureList.some(f => f.sentence === sent)) {
          futureList.push({ sentence: sent, direction });
        }
      }
    }

    evidenceSignals.push({ paperId, list: evidenceList });
    limitations.push({ paperId, list: limitationsList });
    futureDirections.push({ paperId, list: futureList });

    // Keywords and contributions
    const contrib = contributionsList.find(c => c.paperId === paperId);
    contributions.push({
      paperId,
      list: contrib ? [
        `Objective: ${contrib.objective}`,
        ...contrib.contributions,
        `Methodology: ${contrib.methodology}`,
        `Findings: ${contrib.findings}`,
        ...contrib.explicitLimitations,
        ...contrib.implicitLimitations
      ] : []
    });

    keywords.push({ paperId, list: conceptsList.slice(0, 5) });
  }

  // Populate domainScores
  for (const dom of domainList) {
    for (const paper of papers) {
      domainScores.push({ paperId: paper.id, domain: dom.displayName, score: dom.confidence });
    }
  }

  const publicationTimeline = Array.from(publicationTimelineMap.entries()).map(([year, papersSet]) => ({
    year,
    papers: Array.from(papersSet).sort()
  })).sort((a, b) => a.year - b.year);

  return {
    metadata,
    publicationTimeline,
    concepts,
    methodologies,
    claims,
    evidenceSignals,
    limitations,
    futureDirections,
    contributions,
    keywords,
    domainScores
  };
}
