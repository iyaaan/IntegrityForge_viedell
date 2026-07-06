package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.stream.Collectors;

public class GapGenerator {

    private static String fillTemplate(String template, String primaryTopic) {
        return template.replace("{primaryTopic}", primaryTopic);
    }

    private static List<String> determineCategories(String dimensionId) {
        List<String> cats = new ArrayList<>();
        String id = dimensionId.toLowerCase();

        if (id.contains("culture") || id.contains("regional") || id.contains("geographic")) {
            cats.add("Geographic Gap");
            cats.add("Population Gap");
        }
        if (id.contains("longitudinal") || id.contains("temporal") || id.contains("time")) {
            cats.add("Temporal Gap");
        }
        if (id.contains("ethics") || id.contains("bias") || id.contains("fairness")) {
            cats.add("Ethical Gap");
        }
        if (id.contains("scale") || id.contains("resource") || id.contains("deployment") || id.contains("iot_security")) {
            cats.add("Technological Gap");
            cats.add("Implementation Gap");
        }
        if (id.contains("interpret") || id.contains("explain") || id.contains("xai")) {
            cats.add("Theoretical Gap");
            cats.add("Methodological Gap");
        }
        if (id.contains("efficiency") || id.contains("real_world") || id.contains("adoption")) {
            cats.add("Implementation Gap");
            cats.add("Evaluation Gap");
        }
        if (id.contains("policy") || id.contains("governance")) {
            cats.add("Policy Gap");
        }

        if (cats.isEmpty()) {
            cats.add("Methodological Gap");
            cats.add("Evaluation Gap");
        }
        return cats;
    }

    private static Map<String, Object> recommendMethodology(List<String> categories) {
        List<String> methods = new ArrayList<>();
        List<String> reasons = new ArrayList<>();

        if (categories.contains("Geographic Gap") || categories.contains("Population Gap")) {
            methods.add("Cross-sectional Survey");
            methods.add("Multi-site Field Study");
            reasons.add("Allows collecting standardized responses from diverse regional/demographic subgroups to mitigate sample skew.");
        }
        if (categories.contains("Temporal Gap")) {
            methods.add("Longitudinal Cohort Study");
            methods.add("Time-series Panel Analysis");
            reasons.add("Tracks participant behaviors and variable dynamics over months/years to detect patterns and establish causality.");
        }
        if (categories.contains("Ethical Gap")) {
            methods.add("Algorithmic Auditing");
            methods.add("Stakeholder Impact Assessment");
            reasons.add("Enables checking outcome distributions for subgroup disparities and evaluating ethical alignment.");
        }
        if (categories.contains("Technological Gap") || categories.contains("Implementation Gap")) {
            methods.add("System Prototype Evaluation");
            methods.add("Empirical Controlled Experiment");
            reasons.add("Measures system scalability, execution latency, and stability under load or resource constraints.");
        }
        if (categories.contains("Policy Gap")) {
            methods.add("Comparative Case Study");
            methods.add("Policy Impact Analysis");
            reasons.add("Analyzes how governance frameworks and regulatory mandates shape real-world institutional outcomes.");
        }
        if (categories.contains("Theoretical Gap") || categories.contains("Methodological Gap")) {
            methods.add("Triangulated Mixed-Methods Study");
            methods.add("Comparative Meta-analysis");
            reasons.add("Synthesizes conceptual models and validates qualitative constructs through structural quantitative measures.");
        }
        if (methods.isEmpty()) {
            methods.add("Exploratory Case Study");
            methods.add("Semi-structured Interviews");
            reasons.add("Surfaces initial insights and constructs for domains with sparse empirical benchmarks.");
        }

        Map<String, Object> rec = new HashMap<>();
        rec.put("recommendedMethods", methods);
        rec.put("reason", String.join(" ", reasons));
        return rec;
    }

    private static int calculateConfidence(
        int domainConf,
        Map<String, Object> topic,
        int evidencePapersCount,
        int forbiddenCount
    ) {
        int score = 70;
        if (domainConf >= 80) score += 10;
        else if (domainConf >= 50) score += 5;

        if (topic != null) {
            int mentions = (Integer) topic.getOrDefault("mentions", 0);
            if (mentions >= 3) score += 8;
            else if (mentions >= 2) score += 4;
        }

        if (evidencePapersCount >= 2) score += 10;
        else if (evidencePapersCount == 1) score += 5;

        if (forbiddenCount == 0) score += 5;
        else score -= 15;

        return Math.max(0, Math.min(score, 98));
    }

    private static String toSingular(String word) {
        String w = word.toLowerCase();
        if (w.endsWith("ies") && w.length() > 4) return w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("xes") || w.endsWith("shes") || w.endsWith("ches")) return w.substring(0, w.length() - 2);
        if (w.endsWith("ses") && w.length() > 4) return w.substring(0, w.length() - 1);
        if (w.endsWith("es") && w.length() > 4) return w.substring(0, w.length() - 1);
        if (w.endsWith("s") && !w.endsWith("ss") && w.length() > 3) return w.substring(0, w.length() - 1);
        return w;
    }

    private static String normalizeTerm(String term) {
        if (term == null) return "";
        String[] words = term.toLowerCase().trim().split("\\s+");
        return Arrays.stream(words).map(GapGenerator::toSingular).collect(Collectors.joining(" "));
    }

    private static Map<String, Object> extractEvidenceForDimension(
        Map<String, Object> contribution,
        List<String> dimKeywords
    ) {
        List<String> usedLimitations = new ArrayList<>();
        List<String> usedContributions = new ArrayList<>();
        List<Map<String, Object>> traces = new ArrayList<>();

        List<String> explicit = (List<String>) contribution.get("explicitLimitations");
        if (explicit != null) {
            for (String l : explicit) {
                if (dimKeywords.stream().anyMatch(kw -> l.toLowerCase().contains(kw.toLowerCase()))) {
                    usedLimitations.add("\"" + contribution.get("paperTitle") + "\" — explicit limitation: " + l);
                    Map<String, Object> trace = new HashMap<>();
                    trace.put("paperId", contribution.get("paperId"));
                    trace.put("paperTitle", contribution.get("paperTitle"));
                    trace.put("sentence", l);
                    trace.put("sentenceType", "limitation");
                    traces.add(trace);
                }
            }
        }

        List<String> implicit = (List<String>) contribution.get("implicitLimitations");
        if (implicit != null) {
            for (String l : implicit) {
                if (dimKeywords.stream().anyMatch(kw -> l.toLowerCase().contains(kw.toLowerCase()))) {
                    usedLimitations.add("\"" + contribution.get("paperTitle") + "\" — implicit limitation: " + l);
                    Map<String, Object> trace = new HashMap<>();
                    trace.put("paperId", contribution.get("paperId"));
                    trace.put("paperTitle", contribution.get("paperTitle"));
                    trace.put("sentence", l);
                    trace.put("sentenceType", "future_work");
                    traces.add(trace);
                }
            }
        }

        List<String> contribs = (List<String>) contribution.get("contributions");
        if (contribs != null) {
            for (String co : contribs) {
                if (dimKeywords.stream().anyMatch(kw -> co.toLowerCase().contains(kw.toLowerCase()))) {
                    usedContributions.add("\"" + contribution.get("paperTitle") + "\" — contribution: " + co);
                    Map<String, Object> trace = new HashMap<>();
                    trace.put("paperId", contribution.get("paperId"));
                    trace.put("paperTitle", contribution.get("paperTitle"));
                    trace.put("sentence", co);
                    trace.put("sentenceType", "finding");
                    traces.add(trace);
                }
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("usedLimitations", usedLimitations);
        res.put("usedContributions", usedContributions);
        res.put("traces", traces);
        return res;
    }

    public static List<Map<String, Object>> generateGaps(
        List<Map<String, Object>> papers,
        List<Map<String, Object>> domains,
        List<Map<String, Object>> topics,
        List<Map<String, Object>> contributions
    ) {
        if (domains.isEmpty()) return new ArrayList<>();

        Map<String, Object> primaryDomain = domains.get(0);
        int confidenceVal = (Integer) primaryDomain.get("confidence");
        if (confidenceVal < 70) return new ArrayList<>();

        String primaryTopic = !topics.isEmpty()
            ? ((String) topics.get(0).get("name")).toLowerCase()
            : ((String) primaryDomain.get("displayName")).toLowerCase();

        List<Map<String, Object>> candidates = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> p : papers) {
            sb.append(p.getOrDefault("title", "")).append(" ").append(p.getOrDefault("abstract", "")).append(" ");
        }
        String fullText = sb.toString().toLowerCase();

        Map<String, Object> domainsConfig = DomainRules.getDomains();
        Map<String, Object> rule = (Map<String, Object>) domainsConfig.get(primaryDomain.get("domainKey"));
        if (rule == null) return new ArrayList<>();

        List<Map<String, Object>> matchedDimensions = new ArrayList<>();
        List<String> forbiddenInGaps = (List<String>) rule.getOrDefault("forbiddenInGaps", new ArrayList<>());

        Map<String, Object> subdomains = (Map<String, Object>) rule.get("subdomains");
        if (subdomains != null) {
            for (Object subObj : subdomains.values()) {
                Map<String, Object> sub = (Map<String, Object>) subObj;
                List<String> keywords = (List<String>) sub.get("keywords");
                long subHits = keywords.stream().filter(kw -> fullText.contains(kw.toLowerCase())).count();
                if (subHits > 0) {
                    List<Map<String, Object>> gapDimensions = (List<Map<String, Object>>) sub.get("gapDimensions");
                    if (gapDimensions != null) {
                        matchedDimensions.addAll(gapDimensions);
                    }
                }
            }
        }

        if (matchedDimensions.isEmpty()) {
            List<Map<String, Object>> genericTemplates = (List<Map<String, Object>>) rule.get("genericTemplates");
            if (genericTemplates != null) {
                matchedDimensions.addAll(genericTemplates);
            }
        }

        for (Map<String, Object> dim : matchedDimensions) {
            List<String> triggerIfAbsent = (List<String>) dim.get("triggerIfAbsent");
            boolean isAbsent = triggerIfAbsent.stream().noneMatch(kw -> fullText.contains(kw.toLowerCase()));
            if (!isAbsent) continue;

            List<String> forbiddenHits = forbiddenInGaps.stream().filter(fc ->
                ((String) dim.get("description")).toLowerCase().contains(fc.toLowerCase()) ||
                ((List<String>) dim.get("researchQuestions")).stream().anyMatch(q -> q.toLowerCase().contains(fc.toLowerCase()))
            ).collect(Collectors.toList());

            List<String> supportingPaperTitles = new ArrayList<>();
            List<String> allLimitations = new ArrayList<>();
            List<String> allContributions = new ArrayList<>();
            List<Map<String, Object>> allTraces = new ArrayList<>();

            for (Map<String, Object> c : contributions) {
                Map<String, Object> ev = extractEvidenceForDimension(c, triggerIfAbsent);
                List<String> usedLimitations = (List<String>) ev.get("usedLimitations");
                List<String> usedContributions = (List<String>) ev.get("usedContributions");
                List<Map<String, Object>> traces = (List<Map<String, Object>>) ev.get("traces");

                if (!usedLimitations.isEmpty() || !usedContributions.isEmpty()) {
                    supportingPaperTitles.add((String) c.get("paperTitle"));
                    allLimitations.addAll(usedLimitations);
                    allContributions.addAll(usedContributions);
                    allTraces.addAll(traces);
                }
            }

            if (allLimitations.isEmpty() && allContributions.isEmpty()) {
                continue;
            }

            String dimId = (String) dim.get("id");
            String dimName = (String) dim.get("name");
            List<String> categories = determineCategories(dimId);
            Map<String, Object> methodologyRecommendation = recommendMethodology(categories);
            Map<String, Object> topTopic = !topics.isEmpty() ? topics.get(0) : null;
            int confidence = calculateConfidence(confidenceVal, topTopic, supportingPaperTitles.size(), forbiddenHits.size());

            String description = fillTemplate((String) dim.get("description"), primaryTopic);
            if (confidence < 75) {
                description = "Based on limited evidence from the uploaded papers, this aspect may lack validation: " + description;
            }

            Map<String, Object> evidence = new HashMap<>();
            evidence.put("papers", supportingPaperTitles);
            evidence.put("topics", topics.stream().limit(2).map(t -> t.get("name")).collect(Collectors.toList()));
            evidence.put("contributions", allContributions);
            evidence.put("limitations", allLimitations);
            evidence.put("reason", "None of the analyzed studies evaluate \"" + dimName + "\" within the scope of \"" + primaryTopic + "\".");
            evidence.put("traces", allTraces.stream().limit(5).collect(Collectors.toList()));

            Map<String, Object> candidate = new HashMap<>();
            candidate.put("dimensionId", dimId);
            candidate.put("domainKey", primaryDomain.get("domainKey"));
            candidate.put("title", dimName);
            candidate.put("description", description);
            candidate.put("papers", supportingPaperTitles);
            candidate.put("questions", ((List<String>) dim.get("researchQuestions")).stream().map(q -> fillTemplate(q, primaryTopic)).collect(Collectors.toList()));
            candidate.put("confidence", confidence);
            candidate.put("categories", categories);
            candidate.put("evidence", evidence);
            candidate.put("methodologyRecommendation", methodologyRecommendation);

            candidates.add(candidate);
            if (candidates.size() >= 4) break;
        }

        if (candidates.isEmpty() && topics.size() >= 2) {
            String t1 = (String) topics.get(0).get("name");
            String t2 = (String) topics.get(1).get("name");
            String norm1 = normalizeTerm(t1);
            String norm2 = normalizeTerm(t2);

            if (!norm1.equals(norm2) && !norm1.contains(norm2) && !norm2.contains(norm1)) {
                String domainName = (String) primaryDomain.get("displayName");
                boolean hasAnyEvidence = contributions.stream().anyMatch(c -> {
                    List<String> explicit = (List<String>) c.get("explicitLimitations");
                    List<String> implicit = (List<String>) c.get("implicitLimitations");
                    return (explicit != null && !explicit.isEmpty()) || (implicit != null && !implicit.isEmpty());
                });

                if (hasAnyEvidence) {
                    List<String> categories = Arrays.asList("Theoretical Gap", "Methodological Gap");
                    Map<String, Object> methodologyRecommendation = recommendMethodology(categories);

                    List<String> paperTitles = papers.stream().map(p -> (String) p.getOrDefault("title", "")).collect(Collectors.toList());

                    Map<String, Object> evidence = new HashMap<>();
                    evidence.put("papers", paperTitles);
                    evidence.put("topics", Arrays.asList(t1, t2));
                    evidence.put("contributions", Arrays.asList("Studies evaluate " + t1.toLowerCase() + " and " + t2.toLowerCase() + " in isolation."));
                    evidence.put("limitations", contributions.stream().flatMap(c -> {
                        List<String> explicit = (List<String>) c.get("explicitLimitations");
                        return explicit != null ? explicit.stream().limit(1) : java.util.stream.Stream.empty();
                    }).collect(Collectors.toList()));
                    evidence.put("reason", "No paper in the collection analyzes the intersection of " + t1.toLowerCase() + " and " + t2.toLowerCase() + ".");

                    Map<String, Object> candidate = new HashMap<>();
                    candidate.put("dimensionId", "fallback_integration");
                    candidate.put("domainKey", primaryDomain.get("domainKey"));
                    candidate.put("title", "Integrated Investigation of " + t1 + " and " + t2);
                    candidate.put("description", "Within " + domainName + ", papers examine " + t1.toLowerCase() + " and " + t2.toLowerCase() + " independently. No paper in the corpus analyzes their intersection or combined influence.");
                    candidate.put("papers", paperTitles);
                    candidate.put("questions", Arrays.asList(
                        "How does " + t1.toLowerCase() + " jointly influence and interact with " + t2.toLowerCase() + " in " + domainName + " contexts?",
                        "What methodological approaches would best illuminate the relationship between " + t1.toLowerCase() + " and " + t2.toLowerCase() + "?"
                    ));
                    candidate.put("confidence", 70);
                    candidate.put("categories", categories);
                    candidate.put("evidence", evidence);
                    candidate.put("methodologyRecommendation", methodologyRecommendation);

                    candidates.add(candidate);
                }
            }
        }

        return candidates.stream().limit(5).collect(Collectors.toList());
    }
}
