export const COMMON_METHODOLOGIES = [
  "Experiment", "Survey", "Systematic Literature Review", "Meta-analysis",
  "Case Study", "Machine Learning", "Deep Learning", "Federated Learning",
  "Reinforcement Learning", "Neural Network", "Random Forest", "Support Vector Machine"
];

export function extractMethodologies(abstract: string): string[] {
  const matched: string[] = [];
  const lower = abstract.toLowerCase();
  for (const m of COMMON_METHODOLOGIES) {
    if (lower.includes(m.toLowerCase())) {
      matched.push(m);
    }
  }
  return matched;
}
