import type { SharedKnowledge } from "./shared_knowledge";

export interface ResearchAnalyzer<T> {
  key: string;
  name: string;
  description: string;
  version: string;
  enabled: boolean;
  displayOrder: number;
  category: string;
  icon?: string;
  analyze(sharedKnowledge: SharedKnowledge): T;
}
