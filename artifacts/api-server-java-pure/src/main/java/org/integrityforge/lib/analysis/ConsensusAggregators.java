package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ConsensusAggregators {

    public static class LimitationRule {
        public String cluster;
        public List<String> keywords;

        public LimitationRule(String cluster, String... keywords) {
            this.cluster = cluster;
            this.keywords = Arrays.asList(keywords);
        }
    }

    private static final List<LimitationRule> LIMITATION_RULES = Arrays.asList(
        new LimitationRule("Limited Datasets", "limited dataset", "small dataset", "insufficient dataset", "limited public dataset",
            "limited data", "small sample", "sample size", "limited training data", "scarce data", "data scarcity", "lack of data", "insufficient data"),
        new LimitationRule("Class Imbalance", "class imbalance", "imbalanced", "skew", "unbalanced", "data imbalance"),
        new LimitationRule("Lack of Explainability", "explainab", "interpretab", "black box", "transparency", "opaque", "lack of explanation", "not interpretable"),
        new LimitationRule("Privacy", "privacy", "patient privacy", "data confidentiality", "confidential", "data protection", "sensitive data"),
        new LimitationRule("Benchmark Standardization", "benchmark", "evaluation standard", "inconsistent protocol", "missing evaluation", "lack of benchmark", "standardiz", "no common metric", "evaluation metric"),
        new LimitationRule("Computational Cost", "computational", "compute", "training overhead", "high cost", "resource-intensive", "gpu", "memory requirement", "scalab"),
        new LimitationRule("Generalizability", "generaliz", "domain-specific", "domain specific", "transferab", "cross-domain", "external validity", "limited scope")
    );

    private static String classifyLimitation(String sentence) {
        String lower = sentence.toLowerCase();
        for (LimitationRule rule : LIMITATION_RULES) {
            for (String kw : rule.keywords) {
                if (lower.contains(kw)) {
                    return rule.cluster;
                }
            }
        }
        return "Evaluation and Generalizability Constraints";
    }

    private static final List<Pattern> LIMITATION_INDICATORS = Arrays.asList(
        Pattern.compile("\\b(limitation|limits?|restricted?|constrains?|excludes?|threats? to validity|does not address|scope is restricted)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(unable to|not cover|fails? to|challenge|difficult|drawback)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(however|although|despite|nonetheless|nevertheless)", Pattern.CASE_INSENSITIVE)
    );

    public static List<Map<String, Object>> aggregateLimitations(
        Map<String, Object> analysis,
        List<Map<String, Object>> papers
    ) {
        class GroupData {
            Set<String> papers = new LinkedHashSet<>();
            Set<String> snippets = new LinkedHashSet<>();
        }

        Map<String, GroupData> clusters = new HashMap<>();

        List<Map<String, Object>> reliability = (List<Map<String, Object>>) analysis.getOrDefault("reliability", Collections.emptyList());
        for (Map<String, Object> rel : reliability) {
            List<Map<String, Object>> supportingEvidence = (List<Map<String, Object>>) rel.getOrDefault("supportingEvidence", Collections.emptyList());
            List<Map<String, Object>> limits = supportingEvidence.stream()
                .filter(e -> e.get("signal").equals("Limitations Discussion"))
                .collect(Collectors.toList());

            for (Map<String, Object> item : limits) {
                String sent = (String) item.get("sentence");
                String cluster = classifyLimitation(sent);
                clusters.putIfAbsent(cluster, new GroupData());
                GroupData g = clusters.get(cluster);
                g.papers.add((String) rel.get("paperTitle"));
                g.snippets.add(sent);
            }
        }

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");
            List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
            for (String sent : sentences) {
                if (LIMITATION_INDICATORS.stream().noneMatch(p -> p.matcher(sent).find())) continue;

                String cluster = classifyLimitation(sent);
                clusters.putIfAbsent(cluster, new GroupData());
                GroupData g = clusters.get(cluster);
                g.papers.add(title);
                g.snippets.add(sent);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, GroupData> entry : clusters.entrySet()) {
            GroupData data = entry.getValue();

            List<String> sortedPapers = new ArrayList<>(data.papers);
            Collections.sort(sortedPapers);

            List<String> sortedSnippets = new ArrayList<>(data.snippets);
            Collections.sort(sortedSnippets);

            Map<String, Object> item = new HashMap<>();
            item.put("limitation", entry.getKey());
            item.put("count", data.papers.size());
            item.put("contributingPapers", sortedPapers);
            item.put("evidenceSnippets", sortedSnippets);
            result.add(item);
        }

        result.sort((a, b) -> {
            int c1 = (Integer) a.get("count");
            int c2 = (Integer) b.get("count");
            if (c2 != c1) return Integer.compare(c2, c1);
            return ((String) a.get("limitation")).compareTo((String) b.get("limitation"));
        });

        return result;
    }

    public static List<Map<String, Object>> aggregateMethodologies(List<Map<String, Object>> papers) {
        Map<String, Set<String>> methodMap = new HashMap<>();

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");
            List<String> methodologies = MethodologyTaxonomy.extractMethodologies(abstractText);

            for (String m : methodologies) {
                methodMap.putIfAbsent(m, new LinkedHashSet<>());
                methodMap.get(m).add(title);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry : methodMap.entrySet()) {
            List<String> sortedPapers = new ArrayList<>(entry.getValue());
            Collections.sort(sortedPapers);

            Map<String, Object> item = new HashMap<>();
            item.put("methodology", entry.getKey());
            item.put("count", entry.getValue().size());
            item.put("contributingPapers", sortedPapers);
            result.add(item);
        }

        result.sort((a, b) -> {
            int c1 = (Integer) a.get("count");
            int c2 = (Integer) b.get("count");
            if (c2 != c1) return Integer.compare(c2, c1);
            return ((String) a.get("methodology")).compareTo((String) b.get("methodology"));
        });

        return result;
    }

    public static List<Map<String, Object>> analyzeTrends(Map<String, Object> analysis) {
        List<Map<String, Object>> trends = new ArrayList<>();

        List<Map<String, Object>> timeline = (List<Map<String, Object>>) analysis.getOrDefault("timeline", Collections.emptyList());
        for (Map<String, Object> entry : timeline) {
            int year = (Integer) entry.get("year");
            List<String> papers = (List<String>) entry.get("papers");
            List<String> concepts = (List<String>) entry.get("concepts");
            List<String> methodologies = (List<String>) entry.get("methodologies");

            String description = "Research concentrates on foundational concepts and methods.";

            final List<String> finalConcepts = concepts;
            final List<String> finalMethodologies = methodologies;

            java.util.function.BiFunction<List<String>, String, Boolean> hasItem = (list, query) ->
                list.stream().anyMatch(val -> val.toLowerCase().contains(query.toLowerCase()));

            if (hasItem.apply(finalConcepts, "Multimodal")) {
                description = "Multimodal AI and cross-modal modeling increase rapidly.";
            } else if (hasItem.apply(finalConcepts, "Explainability") || hasItem.apply(finalConcepts, "XAI")) {
                description = "Explainable AI and model interpretability become common.";
            } else if (hasItem.apply(finalConcepts, "Retrieval-Augmented") || hasItem.apply(finalConcepts, "RAG")) {
                description = "Retrieval-Augmented Generation (RAG) gains significant traction.";
            } else if (hasItem.apply(finalConcepts, "Large Language Models") || hasItem.apply(finalConcepts, "LLM")) {
                description = "Large Language Models (LLMs) and generative tasks emerge as primary topics.";
            } else if (hasItem.apply(finalConcepts, "Transformer") || hasItem.apply(finalConcepts, "BERT")) {
                description = "Transformer architectures and language modeling emerge.";
            } else if (hasItem.apply(finalMethodologies, "Deep Learning") || hasItem.apply(finalMethodologies, "Neural Network")) {
                description = "Deep Learning and neural network methods dominate.";
            } else if (!concepts.isEmpty()) {
                description = "Focus shifts towards " + String.join(" and ", concepts.stream().limit(2).collect(Collectors.toList())) + " methods.";
            }

            Map<String, Object> item = new HashMap<>();
            item.put("year", year);
            item.put("papers", papers);
            item.put("description", description);
            trends.add(item);
        }

        trends.sort(Comparator.comparingInt(a -> (Integer) a.get("year")));
        return trends;
    }

    public static class DirectionRule {
        public String direction;
        public List<String> keywords;

        public DirectionRule(String direction, String... keywords) {
            this.direction = direction;
            this.keywords = Arrays.asList(keywords);
        }
    }

    private static final List<DirectionRule> DIRECTION_RULES = Arrays.asList(
        new DirectionRule("Explainable AI", "explainab", "interpretab", "xai", "transparency", "transparent model"),
        new DirectionRule("Federated Learning", "federat", "collaborative learning", "decentralized"),
        new DirectionRule("Multimodal Learning", "multimodal", "cross-modal", "audio", "vision"),
        new DirectionRule("Privacy-Preserving Systems", "privacy", "secure", "cryptograph", "differential privacy", "confidential"),
        new DirectionRule("Clinical Validation", "clinical validation", "clinical studies", "clinical trial", "hospital deployment", "larger clinical", "real-world clinical"),
        new DirectionRule("Benchmark Standardization", "benchmark", "standardiz", "evaluation framework", "common metric"),
        new DirectionRule("Scalability", "scal", "large-scale", "deployment", "production")
    );

    private static String classifyDirection(String sentence) {
        String lower = sentence.toLowerCase();
        for (DirectionRule rule : DIRECTION_RULES) {
            for (String kw : rule.keywords) {
                if (lower.contains(kw)) {
                    return rule.direction;
                }
            }
        }

        List<String> concepts = ConceptTaxonomy.extractScientificConceptsFromText(sentence);
        if (!concepts.isEmpty()) {
            return concepts.get(0);
        }

        return "General Model Optimization and Scalability";
    }

    private static final List<Pattern> FUTURE_WORK_INDICATORS = Arrays.asList(
        Pattern.compile("\\b(future (works?|research|studies?|directions?)|further research|should (be )?(investigated|explored|studied|evaluated|examined))", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(avenues for future|unresolved questions|remains to be|open challenge|promising direction)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(we recommend|we suggest|it is recommended)", Pattern.CASE_INSENSITIVE)
    );

    public static List<Map<String, Object>> aggregateFutureDirections(
        Map<String, Object> analysis,
        List<Map<String, Object>> papers
    ) {
        class GroupData {
            Set<String> papers = new LinkedHashSet<>();
            Set<String> snippets = new LinkedHashSet<>();
        }

        Map<String, GroupData> clusters = new HashMap<>();

        List<Map<String, Object>> reliability = (List<Map<String, Object>>) analysis.getOrDefault("reliability", Collections.emptyList());
        for (Map<String, Object> rel : reliability) {
            List<Map<String, Object>> supportingEvidence = (List<Map<String, Object>>) rel.getOrDefault("supportingEvidence", Collections.emptyList());
            List<Map<String, Object>> futureEvidence = supportingEvidence.stream()
                .filter(e -> e.get("signal").equals("Future Work & Extensions"))
                .collect(Collectors.toList());

            for (Map<String, Object> item : futureEvidence) {
                String sent = (String) item.get("sentence");
                String direction = classifyDirection(sent);
                clusters.putIfAbsent(direction, new GroupData());
                GroupData g = clusters.get(direction);
                g.papers.add((String) rel.get("paperTitle"));
                g.snippets.add(sent);
            }
        }

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");
            List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
            for (String sent : sentences) {
                if (FUTURE_WORK_INDICATORS.stream().noneMatch(p -> p.matcher(sent).find())) continue;

                String direction = classifyDirection(sent);
                clusters.putIfAbsent(direction, new GroupData());
                GroupData g = clusters.get(direction);
                g.papers.add(title);
                g.snippets.add(sent);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, GroupData> entry : clusters.entrySet()) {
            GroupData data = entry.getValue();

            List<String> sortedPapers = new ArrayList<>(data.papers);
            Collections.sort(sortedPapers);

            List<String> sortedSnippets = new ArrayList<>(data.snippets);
            Collections.sort(sortedSnippets);

            Map<String, Object> item = new HashMap<>();
            item.put("direction", entry.getKey());
            item.put("count", data.papers.size());
            item.put("contributingPapers", sortedPapers);
            item.put("evidenceSnippets", sortedSnippets);
            result.add(item);
        }

        result.sort((a, b) -> {
            int c1 = (Integer) a.get("count");
            int c2 = (Integer) b.get("count");
            if (c2 != c1) return Integer.compare(c2, c1);
            return ((String) a.get("direction")).compareTo((String) b.get("direction"));
        });

        return result;
    }
}
