import type { PaperInsightInput } from "../insight/types";
import { extractMethodologies } from "../insight/evolution_timeline";
import type { MethodologyAggregation } from "./types";

export function aggregateMethodologies(papers: PaperInsightInput[]): MethodologyAggregation[] {
  const methodMap = new Map<string, Set<string>>();

  for (const paper of papers) {
    const methodologies = extractMethodologies(paper.abstract);
    if (methodologies.length === 0) continue; // No fallback — only explicit evidence

    for (const m of methodologies) {
      if (!methodMap.has(m)) {
        methodMap.set(m, new Set());
      }
      methodMap.get(m)!.add(paper.title);
    }
  }

  const result: MethodologyAggregation[] = [];
  for (const [methodology, papersSet] of methodMap.entries()) {
    result.push({
      methodology,
      count: papersSet.size,
      contributingPapers: Array.from(papersSet).sort()
    });
  }

  return result.sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.methodology.localeCompare(b.methodology);
  });
}
