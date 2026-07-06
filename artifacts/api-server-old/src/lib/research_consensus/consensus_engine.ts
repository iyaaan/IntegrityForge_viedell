import type { PaperInsightInput } from "../insight/types";
import type { AcademicInsightAnalysis } from "../insight/types";
import { extractScientificConceptsFromText } from "../insight/taxonomy";
import type { ConsensusEntry, DivergenceEntry } from "./types";

// ─── Polarity Detection ───────────────────────────────────────────────
const POSITIVE_SIGNALS = [
  /\b(improv|increas|enhanc|boost|advanc|support|facilitat|enabl|benefit|help|achiev|outperform|acceler|promot|strengthen)/i,
  /\b(effective|efficient|accurate|reliable|robust|promising|successful|superior|better|higher|greater)/i,
];
const NEGATIVE_SIGNALS = [
  /\b(fail|degrad|decreas|worsen|challeng|hinder|limit|restrict|reduc|underperform|insufficien|lack)/i,
  /\b(ineffective|unreliable|poor|inferior|worse|lower|weaker)/i,
];

type Polarity = "positive" | "negative" | "neutral";

function detectPolarity(sentence: string): Polarity {
  const hasPositive = POSITIVE_SIGNALS.some(r => r.test(sentence));
  const hasNegative = NEGATIVE_SIGNALS.some(r => r.test(sentence));
  if (hasPositive && !hasNegative) return "positive";
  if (hasNegative && !hasPositive) return "negative";
  return "neutral";
}

// ─── Finding Extraction ──────────────────────────────────────────────
function segmentSentences(text: string): string[] {
  return text
    .split(/(?<=[.!?])\s+/)
    .map(s => s.trim())
    .filter(s => s.length > 10);
}

interface NormalizedFinding {
  paperTitle: string;
  sentence: string;
  concepts: string[];
  polarity: Polarity;
}

function extractNormalizedFindings(papers: PaperInsightInput[]): NormalizedFinding[] {
  const findings: NormalizedFinding[] = [];

  for (const paper of papers) {
    const fullText = `${paper.title}. ${paper.abstract}`;
    const sentences = segmentSentences(fullText);

    for (const sent of sentences) {
      const concepts = extractScientificConceptsFromText(sent);
      if (concepts.length === 0) continue;

      findings.push({
        paperTitle: paper.title,
        sentence: sent,
        concepts,
        polarity: detectPolarity(sent),
      });
    }
  }

  return findings;
}

// ─── Consensus Strength ──────────────────────────────────────────────
function consensusStrength(count: number): string {
  if (count >= 4) return "★★★★★ Very Strong";
  if (count >= 3) return "★★★★ Strong";
  return "★★★ Moderate";
}

// ─── Main Export ─────────────────────────────────────────────────────
export function extractConsensusAndDivergence(
  analysis: AcademicInsightAnalysis,
  papers: PaperInsightInput[]
): { consensus: ConsensusEntry[]; divergence: DivergenceEntry[] } {
  const findings = extractNormalizedFindings(papers);

  // ── Group findings by (concept, polarity) ──
  // Key = "concept::polarity"
  const groups = new Map<string, { papers: Set<string>; snippets: Set<string> }>();

  for (const f of findings) {
    for (const concept of f.concepts) {
      const key = `${concept}::${f.polarity}`;
      if (!groups.has(key)) {
        groups.set(key, { papers: new Set(), snippets: new Set() });
      }
      const g = groups.get(key)!;
      g.papers.add(f.paperTitle);
      g.snippets.add(f.sentence);
    }
  }

  // ── Build consensus (same concept + same polarity, ≥2 papers) ──
  const consensus: ConsensusEntry[] = [];
  for (const [key, data] of groups.entries()) {
    if (data.papers.size < 2) continue;
    const [concept, polarity] = key.split("::");
    const label = polarity === "positive"
      ? `${concept} — Positive Impact`
      : polarity === "negative"
        ? `${concept} — Challenges`
        : concept;

    consensus.push({
      concept: label,
      supportingPapers: Array.from(data.papers).sort(),
      evidenceSnippets: Array.from(data.snippets).sort(),
      count: data.papers.size,
      strength: consensusStrength(data.papers.size),
    });
  }

  consensus.sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.concept.localeCompare(b.concept);
  });

  // ── Build divergence (same concept, opposite polarity, ≥1 paper each) ──
  const divergence: DivergenceEntry[] = [];
  const conceptPolarities = new Map<string, { positive: NormalizedFinding[]; negative: NormalizedFinding[] }>();

  for (const f of findings) {
    if (f.polarity === "neutral") continue;
    for (const concept of f.concepts) {
      if (!conceptPolarities.has(concept)) {
        conceptPolarities.set(concept, { positive: [], negative: [] });
      }
      conceptPolarities.get(concept)![f.polarity === "positive" ? "positive" : "negative"].push(f);
    }
  }

  for (const [concept, sides] of conceptPolarities.entries()) {
    if (sides.positive.length === 0 || sides.negative.length === 0) continue;

    // Pick the first from each side (deterministic: already insertion-ordered)
    const posF = sides.positive[0];
    const negF = sides.negative[0];

    // Skip if same paper
    if (posF.paperTitle === negF.paperTitle) continue;

    divergence.push({
      concept,
      paperATitle: posF.paperTitle,
      claimA: posF.sentence,
      paperBTitle: negF.paperTitle,
      claimB: negF.sentence,
      reason: `Different findings regarding ${concept}: one reports positive impact while the other identifies challenges or limitations.`,
    });
  }

  // Also pick up contradictions from the claim network edges
  const { nodes, edges } = analysis.claimNetwork;
  const claimNodeMap = new Map(nodes.map(n => [n.id, n]));

  for (const edge of edges) {
    if (edge.type !== "contradicts") continue;
    const sourceNode = claimNodeMap.get(edge.sourceClaimId);
    const targetNode = claimNodeMap.get(edge.targetClaimId);
    if (!sourceNode || !targetNode) continue;

    const concepts = edge.sharedConcepts || [];
    const concept = concepts[0] || "General Research";

    // Avoid duplicates
    const alreadyExists = divergence.some(
      d => d.concept === concept && d.paperATitle === sourceNode.paperTitle && d.paperBTitle === targetNode.paperTitle
    );
    if (alreadyExists) continue;

    divergence.push({
      concept,
      paperATitle: sourceNode.paperTitle,
      claimA: sourceNode.label,
      paperBTitle: targetNode.paperTitle,
      claimB: targetNode.label,
      reason: `Different datasets and evaluation settings regarding ${concept}.`,
    });
  }

  return { consensus, divergence };
}
