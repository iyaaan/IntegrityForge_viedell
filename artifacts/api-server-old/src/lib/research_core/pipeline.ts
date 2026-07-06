import type { PaperInsightInput } from "../insight/types";
import { extractSharedKnowledge, type SharedKnowledge } from "./shared_knowledge";
import { getRegisteredAnalyzers } from "./registry";

export interface PipelineDiagnostics {
  startedAt: string;
  finishedAt: string;
  durationMs: number;
  sharedKnowledgeDuration: number;
  analyzers: Record<string, {
    version: string;
    durationMs: number;
    success: boolean;
    cacheHit: boolean;
    error?: string;
  }>;
}

export interface ResearchIntelligenceResult {
  sharedKnowledge: SharedKnowledge;
  analyses: Record<string, any>;
  analysisVersions: Record<string, string>;
  diagnostics: PipelineDiagnostics;
}

export function runResearchIntelligencePipeline(
  papers: PaperInsightInput[],
  projectName?: string,
  cachedSharedKnowledge?: SharedKnowledge
): ResearchIntelligenceResult {
  const startedAt = new Date().toISOString();
  const startTime = Date.now();

  // 1. Shared Knowledge Extraction (Cached or new)
  const skStart = Date.now();
  let sharedKnowledge: SharedKnowledge;
  let cacheHit = false;

  if (cachedSharedKnowledge) {
    sharedKnowledge = cachedSharedKnowledge;
    cacheHit = true;
  } else {
    sharedKnowledge = extractSharedKnowledge(papers, projectName);
  }
  const sharedKnowledgeDuration = Date.now() - skStart;

  // 2. Parallel Coordinated Execution of Pluggable Analyzers
  const analyses: Record<string, any> = {};
  const analysisVersions: Record<string, string> = {
    sharedKnowledge: "1.0.0"
  };
  const analyzerDiagnostics: PipelineDiagnostics["analyzers"] = {};

  const registered = getRegisteredAnalyzers();

  for (const analyzer of registered) {
    if (!analyzer.enabled) continue;

    const key = analyzer.key;
    const aStart = Date.now();
    let success = false;
    let errorMsg: string | undefined;

    try {
      // Execute the analyzer consuming only the immutable SharedKnowledge
      const result = analyzer.analyze(sharedKnowledge);
      analyses[key] = result;
      analysisVersions[key] = analyzer.version;
      success = true;
    } catch (err: any) {
      errorMsg = err?.message || String(err);
      analyses[key] = { error: "Analysis module execution failed", details: errorMsg };
      analysisVersions[key] = analyzer.version;
    }

    analyzerDiagnostics[key] = {
      version: analyzer.version,
      durationMs: Date.now() - aStart,
      success,
      cacheHit: false, // In subsequent phases, this can be linked to analyzer cache status
      ...(errorMsg && { error: errorMsg })
    };
  }

  const finishedAt = new Date().toISOString();
  const durationMs = Date.now() - startTime;

  return {
    sharedKnowledge,
    analyses,
    analysisVersions,
    diagnostics: {
      startedAt,
      finishedAt,
      durationMs,
      sharedKnowledgeDuration,
      analyzers: analyzerDiagnostics
    }
  };
}
