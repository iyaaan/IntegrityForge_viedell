import type { PaperInsightInput } from "../insight/types";

export interface ResearchConsensusInput extends PaperInsightInput {}

export interface ConsensusEntry {
  concept: string;
  supportingPapers: string[];
  evidenceSnippets: string[];
  count: number;
  strength?: string;
}

export interface DivergenceEntry {
  concept: string;
  paperATitle: string;
  claimA: string;
  paperBTitle: string;
  claimB: string;
  reason: string;
}

export interface TrendEntry {
  year: number;
  papers: string[];
  description: string;
}

export interface MethodologyAggregation {
  methodology: string;
  count: number;
  contributingPapers: string[];
}

export interface ConceptAggregation {
  concept: string;
  count: number;
  contributingPapers: string[];
}

export interface LimitationAggregation {
  limitation: string;
  count: number;
  contributingPapers: string[];
  evidenceSnippets: string[];
}

export interface FutureDirectionAggregation {
  direction: string;
  count: number;
  contributingPapers: string[];
  evidenceSnippets: string[];
}

export interface MaturityAssessment {
  level: "Emerging" | "Growing" | "Mature";
  score: number;
  reasons: string[];
}

export interface ResearchConsensusAnalysis {
  consensus: ConsensusEntry[];
  divergence: DivergenceEntry[];
  trends: TrendEntry[];
  methodologies: MethodologyAggregation[];
  concepts: ConceptAggregation[];
  limitations: LimitationAggregation[];
  futureDirections: FutureDirectionAggregation[];
  maturity: MaturityAssessment;
  summary: string;
}
