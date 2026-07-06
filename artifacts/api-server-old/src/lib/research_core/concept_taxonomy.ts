import { CONCEPT_TAXONOMY, type ConceptDefinition } from "../insight/taxonomy";

export { CONCEPT_TAXONOMY, ConceptDefinition };

export function extractScientificConceptsFromText(text: string): string[] {
  const matched = new Set<string>();
  const lower = text.toLowerCase();

  for (const def of CONCEPT_TAXONOMY) {
    for (const alias of def.aliases) {
      const escaped = alias.replace(/[-\/\\^$*+?.()|[\]{}]/g, "\\$&");
      const regex = new RegExp(`\\b${escaped}\\b`, "i");
      if (regex.test(lower)) {
        matched.add(def.canonical);
      }
    }
  }

  return Array.from(matched);
}
