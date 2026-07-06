import type { ResearchAnalyzer } from "./analyzer";

// Let's import directly using paths
import { GapAnalyzerPlugin as Gap } from "../gap/analyzer_plugin";
import { AcademicInsightAnalyzerPlugin as Insight } from "../insight/analyzer_plugin";
import { ConsensusAnalyzerPlugin as Consensus } from "../research_consensus/analyzer_plugin";

const analyzers: Array<ResearchAnalyzer<any>> = [
  Gap,
  Insight,
  Consensus
];

export function registerAnalyzer(analyzer: ResearchAnalyzer<any>) {
  if (analyzers.some(a => a.key === analyzer.key)) {
    return;
  }
  analyzers.push(analyzer);
  analyzers.sort((a, b) => a.displayOrder - b.displayOrder);
}

export function getRegisteredAnalyzers(): Array<ResearchAnalyzer<any>> {
  return analyzers;
}
