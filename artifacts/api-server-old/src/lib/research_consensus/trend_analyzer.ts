import type { AcademicInsightAnalysis } from "../insight/types";
import type { TrendEntry } from "./types";

export function analyzeTrends(analysis: AcademicInsightAnalysis): TrendEntry[] {
  const trends: TrendEntry[] = [];

  for (const entry of analysis.timeline) {
    const { year, papers, concepts, methodologies } = entry;

    let description = "Research concentrates on foundational concepts and methods.";

    const hasConcept = (c: string) => concepts.some(val => val.toLowerCase().includes(c.toLowerCase()));
    const hasMethod = (m: string) => methodologies.some(val => val.toLowerCase().includes(m.toLowerCase()));

    if (hasConcept("Multimodal")) {
      description = "Multimodal AI and cross-modal modeling increase rapidly.";
    } else if (hasConcept("Explainability") || hasConcept("XAI")) {
      description = "Explainable AI and model interpretability become common.";
    } else if (hasConcept("Retrieval-Augmented") || hasConcept("RAG")) {
      description = "Retrieval-Augmented Generation (RAG) gains significant traction.";
    } else if (hasConcept("Large Language Models") || hasConcept("LLM")) {
      description = "Large Language Models (LLMs) and generative tasks emerge as primary topics.";
    } else if (hasConcept("Transformer") || hasConcept("BERT")) {
      description = "Transformer architectures and language modeling emerge.";
    } else if (hasMethod("Deep Learning") || hasMethod("Neural Network")) {
      description = "Deep Learning and neural network methods dominate.";
    } else if (concepts.length > 0) {
      description = `Focus shifts towards ${concepts.slice(0, 2).join(" and ")} methods.`;
    }

    trends.push({
      year,
      papers,
      description
    });
  }

  return trends.sort((a, b) => a.year - b.year);
}
