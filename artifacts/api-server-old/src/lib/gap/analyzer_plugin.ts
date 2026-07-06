import type { ResearchAnalyzer } from "../research_core/analyzer";
import type { SharedKnowledge } from "../research_core/shared_knowledge";
import { runGapAnalysisPipeline } from "./pipeline";
import type { AnalyzerResult } from "./types";

export const GapAnalyzerPlugin: ResearchAnalyzer<AnalyzerResult> = {
  key: "gapAnalysis",
  name: "Research Gap Finder",
  description: "Detects literature research gaps, topic counts, and coverage maps.",
  version: "1.0.0",
  enabled: true,
  displayOrder: 10,
  category: "Gaps",
  analyze(sharedKnowledge: SharedKnowledge): AnalyzerResult {
    const papers = sharedKnowledge.metadata.map(m => ({
      id: m.paperId,
      title: m.title,
      abstract: m.abstract,
      filename: m.filename,
      year: m.year
    }));
    // We can pass the project name if we fetch it, but the preprocessor already mapped domain classification.
    // Re-running it here preserves exact output structure.
    return runGapAnalysisPipeline(papers);
  }
};
