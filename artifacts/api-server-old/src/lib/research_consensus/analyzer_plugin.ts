import type { ResearchAnalyzer } from "../research_core/analyzer";
import type { SharedKnowledge } from "../research_core/shared_knowledge";
import { runResearchConsensusPipeline } from "./research_consensus_engine";
import type { ResearchConsensusAnalysis } from "./types";

export const ConsensusAnalyzerPlugin: ResearchAnalyzer<ResearchConsensusAnalysis> = {
  key: "researchConsensus",
  name: "Research Consensus Engine",
  description: "Aggregates corpus-wide consensus, divergence, limitations, and future work.",
  version: "1.0.0",
  enabled: true,
  displayOrder: 30,
  category: "Consensus",
  analyze(sharedKnowledge: SharedKnowledge): ResearchConsensusAnalysis {
    const papers = sharedKnowledge.metadata.map(m => ({
      id: m.paperId,
      title: m.title,
      abstract: m.abstract,
      filename: m.filename,
      year: m.year
    }));
    return runResearchConsensusPipeline(papers);
  }
};
