// Patterns for reliability signaling
export const EVIDENCE_PATTERNS = [
  {
    signal: "Dataset & Repositories",
    patterns: [
      /\b(dataset|repository|corpus|benchmarks?|open-source|publicly available|github|zenodo|huggingface)\b/i,
      /\b(records|samples|images|patients|instances|participants)\b/i
    ]
  },
  {
    signal: "Methodology Execution",
    patterns: [
      /\b(evaluated|proposed|framework|architecture|experiment|designed|implemented|methodology|model)\b/i,
      /\b(regression|classification|pipeline|system|training|finetun|fine-tun)\b/i
    ]
  },
  {
    signal: "Statistical Verification",
    patterns: [
      /\b(p-value|statistical|significance|hypothesis|confidence interval|anova|t-test|chi-square)\b/i,
      /\b(correlation|variance|standard deviation|p\s*<\s*0\.\d+)\b/i
    ]
  },
  {
    signal: "Limitations Discussion",
    patterns: [
      /\b(limitations?|restricted|scope|boundary|constraint|threats? to validity|shortcoming|drawback)\b/i,
      /\b(unable to|fails? to|not address|narrow|limited by)\b/i
    ]
  },
  {
    signal: "Future Work & Extensions",
    patterns: [
      /\b(future (work|research|directions?|studies?)|further research|remains to be|should be explored|promising avenue)\b/i,
      /\b(recommend|we plan to|avenues for future|unresolved question)\b/i
    ]
  },
  {
    signal: "Quantitative Metrics",
    patterns: [
      /\b(accuracy|f1-score|precision|recall|auc|roc|rmse|mae|map|bleu|rouge|perplexity)\b/i,
      /\b(achieved|attained|scored|yielded|outperformed|metrics?|%\s*accuracy)\b/i
    ]
  }
];

export const ASSERTION_VERBS = [
  /\bwe (find|demonstrate|show|propose|present|observe|conclude|argue)\b/i,
  /\bresults? (indicate|reveal|show|demonstrate|suggest)\b/i,
  /\bour findings? (confirm|suggest|show)\b/i,
  /\b(evidence suggests|proves that|leads to)\b/i
];

export function segmentSentences(text: string): string[] {
  return text
    .split(/(?<=[.!?])\s+/)
    .map(s => s.trim())
    .filter(s => s.length > 10);
}
