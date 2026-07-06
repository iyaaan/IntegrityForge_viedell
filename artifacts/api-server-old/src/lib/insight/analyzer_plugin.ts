import type { ResearchAnalyzer } from "../research_core/analyzer";
import type { SharedKnowledge } from "../research_core/shared_knowledge";
import { runAcademicInsightPipeline } from "./pipeline";
import type { AcademicInsightAnalysis } from "./types";

export const AcademicInsightAnalyzerPlugin: ResearchAnalyzer<AcademicInsightAnalysis> = {
  key: "academicInsights",
  name: "Academic Insight Analyzer",
  description: "Extracts reliability indicators, claim network mappings, and research timeline evolution.",
  version: "1.0.0",
  enabled: true,
  displayOrder: 20,
  category: "Intelligence",
  analyze(sharedKnowledge: SharedKnowledge): AcademicInsightAnalysis {
    const papers = sharedKnowledge.metadata.map(m => ({
      id: m.paperId,
      title: m.title,
      abstract: m.abstract,
      filename: m.filename,
      year: m.year
    }));
    return runAcademicInsightPipeline(papers);
  }
};
