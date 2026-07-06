package org.integrityforge.lib.analysis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class EvidencePatterns {

    public static class EvidenceRule {
        public String signal;
        public List<Pattern> patterns;

        public EvidenceRule(String signal, String... regexes) {
            this.signal = signal;
            this.patterns = Arrays.stream(regexes)
                .map(r -> Pattern.compile(r, Pattern.CASE_INSENSITIVE))
                .collect(Collectors.toList());
        }
    }

    public static final List<EvidenceRule> EVIDENCE_PATTERNS = Arrays.asList(
        new EvidenceRule("Dataset & Repositories",
            "\\b(dataset|repository|corpus|benchmarks?|open-source|publicly available|github|zenodo|huggingface)\\b",
            "\\b(records|samples|images|patients|instances|participants)\\b"
        ),
        new EvidenceRule("Methodology Execution",
            "\\b(evaluated|proposed|framework|architecture|experiment|designed|implemented|methodology|model)\\b",
            "\\b(regression|classification|pipeline|system|training|finetun|fine-tun)\\b"
        ),
        new EvidenceRule("Statistical Verification",
            "\\b(p-value|statistical|significance|hypothesis|confidence interval|anova|t-test|chi-square)\\b",
            "\\b(correlation|variance|standard deviation|p\\s*<\\s*0\\.\\d+)\\b"
        ),
        new EvidenceRule("Limitations Discussion",
            "\\b(limitations?|restricted|scope|boundary|constraint|threats? to validity|shortcoming|drawback)\\b",
            "\\b(unable to|fails? to|not address|narrow|limited by)\\b"
        ),
        new EvidenceRule("Future Work & Extensions",
            "\\b(future (work|research|directions?|studies?)|further research|remains to be|should be explored|promising avenue)\\b",
            "\\b(recommend|we plan to|avenues for future|unresolved question)\\b"
        ),
        new EvidenceRule("Quantitative Metrics",
            "\\b(accuracy|f1-score|precision|recall|auc|roc|rmse|mae|map|bleu|rouge|perplexity)\\b",
            "\\b(achieved|attained|scored|yielded|outperformed|metrics?|%\\s*accuracy)\\b"
        )
    );

    public static final List<Pattern> ASSERTION_VERBS = Arrays.asList(
        Pattern.compile("\\bwe (find|demonstrate|show|propose|present|observe|conclude|argue)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bresults? (indicate|reveal|show|demonstrate|suggest)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\bour findings? (confirm|suggest|show)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(evidence suggests|proves that|leads to)\\b", Pattern.CASE_INSENSITIVE)
    );

    public static List<String> segmentSentences(String text) {
        List<String> raw = Arrays.asList(text.split("(?<=[.!?])\\s+"));
        List<String> filtered = new ArrayList<>();
        for (String s : raw) {
            String trimmed = s.trim();
            if (trimmed.length() > 10) {
                filtered.add(trimmed);
            }
        }
        return filtered;
    }
}
