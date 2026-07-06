package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ReliabilityAnalyzer {

    public static class SignalRule {
        public String key;
        public String name;
        public int points;
        public List<Pattern> patterns;
        public String missingWarning;

        public SignalRule(String key, String name, int points, String missingWarning, String... regexes) {
            this.key = key;
            this.name = name;
            this.points = points;
            this.missingWarning = missingWarning;
            this.patterns = Arrays.stream(regexes)
                .map(r -> Pattern.compile(r, Pattern.CASE_INSENSITIVE))
                .collect(Collectors.toList());
        }
    }

    public static final List<SignalRule> SIGNAL_RULES = Arrays.asList(
        new SignalRule("dataset", "Dataset & Sample Specification", 20,
            "Lack of explicit dataset or participant sample size details.",
            "\\b(datasets?|samples?|participants?|respondents?|corpus|subjects?|n\\s*=\\s*\\d+)\\b",
            "\\b(surveyed|interviewed|sampled|cohorts? of|data collected)\\b"
        ),
        new SignalRule("methodology", "Explicit Methodology Statement", 15,
            "No clear methodology description or research design identified.",
            "\\b(methodolog(y|ies)|case stud(y|ies)|experiments?|controlled trials?|mixed-methods|qualitative|quantitative|survey designs?|empirical analysis)\\b",
            "\\b(we propose a|we developed a|this study utilizes|research design)\\b"
        ),
        new SignalRule("statistics", "Statistical Evaluation", 15,
            "Absence of formal statistical significance testing or regression results.",
            "\\b(p-values?|anova|t-tests?|regressions?|correlations?|statistical significance|chi-square|confidence intervals?|p\\s*<\\s*0?\\.\\d+)\\b",
            "\\b(statistically significant|variance|standard deviation)\\b"
        ),
        new SignalRule("limitations", "Limitations Discussion", 15,
            "No explicit discussion of study boundaries or threats to validity.",
            "\\b(limitations?|limits?|restricted?|constrains?|excludes?|threats to validity|does not address|scope is restricted)\\b",
            "\\b(unable to|not cover|fails? to)\\b"
        ),
        new SignalRule("future_work", "Future Work & Extensions", 15,
            "No recommendations or directions outlined for future work.",
            "\\b(future (works?|research|studies)|further research|recommended|should be (investigated|explored|studied))\\b",
            "\\b(avenues for future|unresolved questions)\\b"
        ),
        new SignalRule("metrics", "Quantitative Metrics", 20,
            "No standard quantitative metrics, benchmarks, or baseline comparisons reported.",
            "\\b(accurac(y|ies)|f1-scores?|precisions?|recalls?|auc|mae|rmse|baselines?|benchmarks?|percent(age)?s?)\\b",
            "\\b(performance of|outperformed|improved by \\d+)\\b"
        )
    );

    public static List<String> segmentSentences(String text) {
        List<String> raw = Arrays.asList(text.split("(?<=[.!?])\\s+"));
        List<String> filtered = new ArrayList<>();
        for (String s : raw) {
            String trimmed = s.trim();
            if (trimmed.length() > 5) {
                filtered.add(trimmed);
            }
        }
        return filtered;
    }

    public static Map<String, Object> analyzeReliability(Map<String, Object> paper) {
        String title = (String) paper.getOrDefault("title", "");
        String abstractText = (String) paper.getOrDefault("abstract", "");
        String fullText = title + ". " + abstractText;
        List<String> sentences = segmentSentences(fullText);

        int score = 0;
        List<Map<String, Object>> supportingEvidence = new ArrayList<>();
        List<String> weaknesses = new ArrayList<>();

        for (SignalRule rule : SIGNAL_RULES) {
            boolean matchFound = false;
            for (String sent : sentences) {
                if (rule.patterns.stream().anyMatch(p -> p.matcher(sent).find())) {
                    Map<String, Object> evidence = new HashMap<>();
                    evidence.put("signal", rule.name);
                    evidence.put("sentence", sent);
                    supportingEvidence.add(evidence);
                    score += rule.points;
                    matchFound = true;
                    break;
                }
            }
            if (!matchFound) {
                weaknesses.add(rule.missingWarning);
            }
        }

        String reliabilityLevel = "Low";
        if (score >= 90) reliabilityLevel = "Exceptional";
        else if (score >= 70) reliabilityLevel = "High";
        else if (score >= 40) reliabilityLevel = "Medium";

        int confidence = Math.min(98, 70 + supportingEvidence.size() * 4);

        int hitCount = supportingEvidence.size();
        StringBuilder explBuilder = new StringBuilder();
        explBuilder.append("This paper achieves an evidence reliability score of ")
            .append(score).append("/100 (").append(reliabilityLevel).append(" Reliability) based on finding ")
            .append(hitCount).append(" of the 6 core scientific validity signals in the title and abstract text. ");

        if (!weaknesses.isEmpty()) {
            explBuilder.append("Areas where scientific grounding could be improved include: ")
                .append(weaknesses.stream().map(w -> w.replaceAll("\\.$", "")).collect(Collectors.joining("; ")))
                .append(".");
        } else {
            explBuilder.append("The paper demonstrates rigorous reporting standards, satisfying all evaluated quality dimensions.");
        }

        Map<String, Object> res = new HashMap<>();
        res.put("paperId", paper.get("id"));
        res.put("paperTitle", title);
        res.put("score", score);
        res.put("reliabilityLevel", reliabilityLevel);
        res.put("supportingEvidence", supportingEvidence);
        res.put("weaknesses", weaknesses);
        res.put("confidence", confidence);
        res.put("explanation", explBuilder.toString());
        return res;
    }
}
