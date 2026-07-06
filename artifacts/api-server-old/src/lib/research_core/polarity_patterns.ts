export const POSITIVE_SIGNALS = [
  /\b(improv|increas|enhanc|boost|advanc|support|facilitat|enabl|benefit|help|achiev|outperform|acceler|promot|strengthen)/i,
  /\b(effective|efficient|accurate|reliable|robust|promising|successful|superior|better|higher|greater)/i,
];

export const NEGATIVE_SIGNALS = [
  /\b(fail|degrad|decreas|worsen|challeng|hinder|limit|restrict|reduc|underperform|insufficien|lack)/i,
  /\b(ineffective|unreliable|poor|inferior|worse|lower|weaker)/i,
];

export type Polarity = "positive" | "negative" | "neutral";

export function detectPolarity(sentence: string): Polarity {
  const hasPositive = POSITIVE_SIGNALS.some(r => r.test(sentence));
  const hasNegative = NEGATIVE_SIGNALS.some(r => r.test(sentence));
  if (hasPositive && !hasNegative) return "positive";
  if (hasNegative && !hasPositive) return "negative";
  return "neutral";
}
