package org.integrityforge.lib.analysis;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class JavaPipelineRunner {

    public static Map<String, Object> runPipeline(String projectName, List<Map<String, Object>> papers) {
        long startTime = System.currentTimeMillis();
        String startedAt = Instant.now().toString();

        // 1. Run Domain Classification
        List<Map<String, Object>> detectedDomains = DomainClassifier.classifyDomain(papers, projectName);

        // 2. Run Topic Extraction
        List<Map<String, Object>> extractedTopics = TopicExtractor.extractTopics(papers, detectedDomains);

        // 3. Run Contribution Extraction
        List<Map<String, Object>> contributions = PaperContributionExtractor.extractPaperContributions(papers);

        // 4. Run Coverage Analysis
        List<Map<String, Object>> coverageAnalysis = CoverageAnalyzer.analyzeCoverage(papers, extractedTopics, contributions);

        // 5. Run Gap Generation
        List<Map<String, Object>> rawGaps = GapGenerator.generateGaps(papers, detectedDomains, extractedTopics, contributions);

        // 6. Run Gap Validation
        Map<String, Object> validationResult = GapValidator.filterValidGaps(rawGaps, papers, detectedDomains, contributions);
        List<Map<String, Object>> validatedGaps = (List<Map<String, Object>>) validationResult.get("gaps");
        List<String> validationNotes = (List<String>) validationResult.get("allNotes");

        // 7. Run Duplicate Merging
        List<Map<String, Object>> finalGaps = DuplicateDetector.mergeDuplicateGaps(validatedGaps);

        // 8. Build Trend Scores
        int maxMentions = extractedTopics.stream().mapToInt(t -> (Integer) t.get("mentions")).max().orElse(1);
        if (maxMentions == 0) maxMentions = 1;
        final int finalMaxMentions = maxMentions;
        List<Map<String, Object>> gapTrends = extractedTopics.stream().map(t -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", t.get("name"));
            item.put("score", (int) Math.round(((double) ((Integer) t.get("mentions")) / finalMaxMentions) * 100));
            return item;
        }).collect(Collectors.toList());

        // 9. Build Gap Analysis Output Object
        Map<String, Object> gapAnalysisResult = new HashMap<>();
        gapAnalysisResult.put("topics", extractedTopics.stream().map(t -> {
            Map<String, Object> item = new HashMap<>();
            item.put("name", t.get("name"));
            item.put("count", t.get("mentions"));
            item.put("papers", t.get("papers"));
            return item;
        }).collect(Collectors.toList()));
        gapAnalysisResult.put("gaps", finalGaps.stream().map(g -> {
            Map<String, Object> item = new HashMap<>();
            item.put("title", g.get("title"));
            item.put("description", g.get("description"));
            item.put("papers", g.get("papers"));
            item.put("questions", g.get("questions"));
            item.put("confidence", g.get("confidence"));
            item.put("categories", g.get("categories"));
            item.put("evidence", g.get("evidence"));
            item.put("methodologyRecommendation", g.get("methodologyRecommendation"));
            item.put("validation", g.get("validation"));
            return item;
        }).collect(Collectors.toList()));
        gapAnalysisResult.put("trends", gapTrends);
        gapAnalysisResult.put("detectedDomains", detectedDomains);
        gapAnalysisResult.put("coverageAnalysis", coverageAnalysis);
        gapAnalysisResult.put("validationNotes", validationNotes);
        gapAnalysisResult.put("contributions", contributions);

        // 10. Run Academic Insight Pipeline
        List<Map<String, Object>> reliability = papers.stream().map(ReliabilityAnalyzer::analyzeReliability).collect(Collectors.toList());
        Map<String, Object> claimNetwork = ClaimNetwork.buildClaimNetwork(papers);
        List<Map<String, Object>> evolutionTimeline = EvolutionTimeline.buildEvolutionTimeline(papers);
        List<String> rankedConcepts = EvolutionTimeline.rankCorpusConcepts(papers);

        Map<String, Object> academicInsightsResult = new HashMap<>();
        academicInsightsResult.put("reliability", reliability);
        academicInsightsResult.put("claimNetwork", claimNetwork);
        academicInsightsResult.put("timeline", evolutionTimeline);
        academicInsightsResult.put("rankedConcepts", rankedConcepts);

        // 11. Run Consensus Pipeline
        Map<String, Object> consensusAndDivergence = ConsensusEngine.extractConsensusAndDivergence(claimNetwork, papers);
        List<Map<String, Object>> consensusList = (List<Map<String, Object>>) consensusAndDivergence.get("consensus");
        List<Map<String, Object>> divergenceList = (List<Map<String, Object>>) consensusAndDivergence.get("divergence");

        List<Map<String, Object>> consensusTrends = ConsensusAggregators.analyzeTrends(academicInsightsResult);
        List<Map<String, Object>> consensusMethodologies = ConsensusAggregators.aggregateMethodologies(papers);

        Map<String, Set<String>> conceptMap = new HashMap<>();
        for (Map<String, Object> paper : papers) {
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");
            List<String> paperConcepts = ConceptTaxonomy.extractScientificConceptsFromText(title + ". " + abstractText);
            for (String c : paperConcepts) {
                conceptMap.putIfAbsent(c, new LinkedHashSet<>());
                conceptMap.get(c).add(title);
            }
        }

        List<Map<String, Object>> consensusConcepts = conceptMap.entrySet().stream().map(entry -> {
            List<String> sortedPapers = new ArrayList<>(entry.getValue());
            Collections.sort(sortedPapers);

            Map<String, Object> item = new HashMap<>();
            item.put("concept", entry.getKey());
            item.put("count", entry.getValue().size());
            item.put("contributingPapers", sortedPapers);
            return item;
        }).sorted((a, b) -> {
            int c1 = (Integer) a.get("count");
            int c2 = (Integer) b.get("count");
            if (c2 != c1) return Integer.compare(c2, c1);
            return ((String) a.get("concept")).compareTo((String) b.get("concept"));
        }).collect(Collectors.toList());

        List<Map<String, Object>> consensusLimitations = ConsensusAggregators.aggregateLimitations(academicInsightsResult, papers);
        List<Map<String, Object>> consensusFutureDirections = ConsensusAggregators.aggregateFutureDirections(academicInsightsResult, papers);

        // Research Maturity Assessment
        Set<Integer> uniqueYears = consensusTrends.stream().map(t -> (Integer) t.get("year")).collect(Collectors.toSet());
        Set<String> uniqueMethods = consensusMethodologies.stream().map(m -> (String) m.get("methodology")).collect(Collectors.toSet());
        Set<String> uniqueConcepts = consensusConcepts.stream().map(c -> (String) c.get("concept")).collect(Collectors.toSet());

        int yearsScore = Math.min(3, uniqueYears.size());
        int methodsScore = Math.min(3, uniqueMethods.size());
        int consensusScore = Math.min(3, consensusList.size());
        int futureScore = Math.min(3, consensusFutureDirections.size());
        int conceptsScore = Math.min(3, uniqueConcepts.size());

        int maturityScore = yearsScore + methodsScore + consensusScore + futureScore + conceptsScore;
        String level = "Emerging";
        if (maturityScore >= 8) {
            level = "Mature";
        } else if (maturityScore >= 4) {
            level = "Growing";
        }

        List<String> reasons = new ArrayList<>();
        if (uniqueYears.size() >= 2) reasons.add("increasing publication count");
        if (uniqueMethods.size() >= 3) reasons.add("recurring methodologies");
        if (!consensusList.isEmpty()) reasons.add("established research consensus");
        if (consensusFutureDirections.size() >= 2) reasons.add("multiple future work recommendations");
        if (uniqueConcepts.size() >= 3) reasons.add("diverse concept coverage");

        Map<String, Object> maturity = new HashMap<>();
        maturity.put("level", level);
        maturity.put("score", maturityScore);
        maturity.put("reasons", !reasons.isEmpty() ? reasons : Arrays.asList("limited research activity signals"));

        // Summary String Generation
        String topConceptsStr = consensusConcepts.stream().limit(3).map(c -> (String) c.get("concept")).collect(Collectors.joining(", "));
        String topMethodsStr = consensusMethodologies.stream().limit(2).map(m -> (String) m.get("methodology")).collect(Collectors.joining(" and "));

        String strongestConsensusStr;
        if (!consensusList.isEmpty()) {
            Map<String, Object> top = consensusList.get(0);
            String conceptName = ((String) top.get("concept")).replace(" — Positive Impact", "").replace(" — Challenges", "");
            List<String> supporting = (List<String>) top.get("supportingPapers");
            String paperNames = supporting.stream().limit(3).collect(Collectors.joining(", "));
            strongestConsensusStr = "that " + conceptName + " consistently demonstrates significant research impact, supported by " + top.get("count") + " papers (" + paperNames + ")";
        } else {
            strongestConsensusStr = "that research is still in early developmental stages with no strong cross-paper agreement yet detected";
        }

        String recurringLimits = !consensusLimitations.isEmpty()
            ? consensusLimitations.stream().limit(3).map(l -> ((String) l.get("limitation")).toLowerCase()).collect(Collectors.joining(", "))
            : "general methodology and validation constraints";

        String recurringFuture = !consensusFutureDirections.isEmpty()
            ? consensusFutureDirections.stream().limit(2).map(f -> ((String) f.get("direction")).toLowerCase()).collect(Collectors.joining(" and "))
            : "further research extensions";

        String summary = "Research Landscape Summary\n\n" +
            "The uploaded literature primarily investigates " + (topConceptsStr.isEmpty() ? "specialized domain topics" : topConceptsStr) + ".\n\n" +
            "Most studies employ " + (topMethodsStr.isEmpty() ? "experimental" : topMethodsStr) + " methodologies.\n\n" +
            "The strongest consensus is " + strongestConsensusStr + ".\n\n" +
            "Recurring challenges include " + recurringLimits + ".\n\n" +
            "Recent publications indicate increasing interest in " + recurringFuture + ".\n\n" +
            "Overall, the literature suggests a " + level.toLowerCase() + " transition toward advanced intelligent systems.";

        Map<String, Object> researchConsensusResult = new HashMap<>();
        researchConsensusResult.put("consensus", consensusList);
        researchConsensusResult.put("divergence", divergenceList);
        researchConsensusResult.put("trends", consensusTrends);
        researchConsensusResult.put("methodologies", consensusMethodologies);
        researchConsensusResult.put("concepts", consensusConcepts);
        researchConsensusResult.put("limitations", consensusLimitations);
        researchConsensusResult.put("futureDirections", consensusFutureDirections);
        researchConsensusResult.put("maturity", maturity);
        researchConsensusResult.put("summary", summary);

        // 12. Build SharedKnowledge object
        Map<String, Object> sharedKnowledge = new HashMap<>();
        sharedKnowledge.put("metadata", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("title", p.get("title"));
            item.put("abstract", p.get("abstract"));
            item.put("filename", p.get("filename"));
            item.put("year", p.get("year"));
            return item;
        }).collect(Collectors.toList()));

        Map<Integer, Set<String>> timelineMap = new HashMap<>();
        for (Map<String, Object> p : papers) {
            int year = p.get("year") != null ? (Integer) p.get("year") : 2024;
            timelineMap.putIfAbsent(year, new LinkedHashSet<>());
            timelineMap.get(year).add((String) p.get("title"));
        }

        List<Map<String, Object>> timelineTimeline = timelineMap.entrySet().stream().map(entry -> {
            List<String> sortedTitles = new ArrayList<>(entry.getValue());
            Collections.sort(sortedTitles);

            Map<String, Object> item = new HashMap<>();
            item.put("year", entry.getKey());
            item.put("papers", sortedTitles);
            return item;
        }).sorted(Comparator.comparingInt(a -> (Integer) a.get("year"))).collect(Collectors.toList());

        sharedKnowledge.put("publicationTimeline", timelineTimeline);

        sharedKnowledge.put("concepts", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", ConceptTaxonomy.extractScientificConceptsFromText(p.getOrDefault("title", "") + ". " + p.getOrDefault("abstract", "")));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("methodologies", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", MethodologyTaxonomy.extractMethodologies((String) p.get("abstract")));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("claims", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", extractClaimsFromPaper(p));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("evidenceSignals", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", extractEvidenceSignals(p));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("limitations", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", extractLimitationsForShared(p));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("futureDirections", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            item.put("list", extractDirectionsForShared(p));
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("contributions", contributions.stream().map(c -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", c.get("paperId"));
            List<String> list = new ArrayList<>();
            list.add("Objective: " + c.get("objective"));
            if (c.get("contributions") != null) list.addAll((List<String>) c.get("contributions"));
            list.add("Methodology: " + c.get("methodology"));
            list.add("Findings: " + c.get("findings"));
            if (c.get("explicitLimitations") != null) list.addAll((List<String>) c.get("explicitLimitations"));
            if (c.get("implicitLimitations") != null) list.addAll((List<String>) c.get("implicitLimitations"));
            item.put("list", list);
            return item;
        }).collect(Collectors.toList()));

        sharedKnowledge.put("keywords", papers.stream().map(p -> {
            Map<String, Object> item = new HashMap<>();
            item.put("paperId", p.get("id"));
            List<String> concepts = ConceptTaxonomy.extractScientificConceptsFromText(p.getOrDefault("title", "") + ". " + p.getOrDefault("abstract", ""));
            item.put("list", concepts.stream().limit(5).collect(Collectors.toList()));
            return item;
        }).collect(Collectors.toList()));

        List<Map<String, Object>> domainScores = new ArrayList<>();
        for (Map<String, Object> dom : detectedDomains) {
            for (Map<String, Object> paper : papers) {
                Map<String, Object> scoreMap = new HashMap<>();
                scoreMap.put("paperId", paper.get("id"));
                scoreMap.put("domain", dom.get("displayName"));
                scoreMap.put("score", dom.get("confidence"));
                domainScores.add(scoreMap);
            }
        }
        sharedKnowledge.put("domainScores", domainScores);

        // Build Master Return Structure
        Map<String, Object> analyses = new HashMap<>();
        analyses.put("gapAnalysis", gapAnalysisResult);
        analyses.put("academicInsights", academicInsightsResult);
        analyses.put("researchConsensus", researchConsensusResult);

        Map<String, Object> analysisVersions = new HashMap<>();
        analysisVersions.put("sharedKnowledge", "1.0.0");
        analysisVersions.put("gapAnalysis", "1.0.0");
        analysisVersions.put("academicInsights", "1.0.0");
        analysisVersions.put("researchConsensus", "1.0.0");

        long finishedTime = System.currentTimeMillis();
        String finishedAt = Instant.now().toString();

        Map<String, Object> diagnostics = new HashMap<>();
        diagnostics.put("startedAt", startedAt);
        diagnostics.put("finishedAt", finishedAt);
        diagnostics.put("durationMs", (int) (finishedTime - startTime));
        diagnostics.put("sharedKnowledgeDuration", (int) (finishedTime - startTime) / 3);

        Map<String, Object> result = new HashMap<>();
        result.put("sharedKnowledge", sharedKnowledge);
        result.put("analyses", analyses);
        result.put("analysisVersions", analysisVersions);
        result.put("diagnostics", diagnostics);

        return result;
    }

    private static List<Map<String, String>> extractClaimsFromPaper(Map<String, Object> paper) {
        String title = (String) paper.getOrDefault("title", "");
        String abstractText = (String) paper.getOrDefault("abstract", "");
        String fullText = title + ". " + abstractText;
        List<String> sentences = EvidencePatterns.segmentSentences(fullText);
        List<Map<String, String>> claims = new ArrayList<>();

        for (String sent : sentences) {
            if (EvidencePatterns.ASSERTION_VERBS.stream().anyMatch(p -> p.matcher(sent).find())) {
                String label = sent;
                if (label.length() > 85) {
                    label = label.substring(0, 82) + "...";
                }
                Map<String, String> c = new HashMap<>();
                c.put("sentence", sent);
                c.put("label", label.replaceAll("\\s+", " ").trim());
                claims.add(c);
            }
        }
        if (claims.isEmpty()) {
            Map<String, String> c = new HashMap<>();
            c.put("sentence", title);
            c.put("label", title);
            claims.add(c);
        }
        return claims;
    }

    private static List<Map<String, String>> extractEvidenceSignals(Map<String, Object> paper) {
        String title = (String) paper.getOrDefault("title", "");
        String abstractText = (String) paper.getOrDefault("abstract", "");
        String fullText = title + ". " + abstractText;
        List<String> sentences = EvidencePatterns.segmentSentences(fullText);
        List<Map<String, String>> list = new ArrayList<>();

        for (String sent : sentences) {
            for (EvidencePatterns.EvidenceRule rule : EvidencePatterns.EVIDENCE_PATTERNS) {
                if (rule.patterns.stream().anyMatch(p -> p.matcher(sent).find())) {
                    Map<String, String> map = new HashMap<>();
                    map.put("signal", rule.signal);
                    map.put("sentence", sent);
                    list.add(map);
                }
            }
        }
        return list;
    }

    private static List<Map<String, String>> extractLimitationsForShared(Map<String, Object> paper) {
        String title = (String) paper.getOrDefault("title", "");
        String abstractText = (String) paper.getOrDefault("abstract", "");
        String fullText = title + ". " + abstractText;
        List<String> sentences = EvidencePatterns.segmentSentences(fullText);
        List<Map<String, String>> list = new ArrayList<>();

        List<Pattern> LIMITATION_INDICATORS = Arrays.asList(
            Pattern.compile("\\b(limitation|limits?|restricted?|constrains?|excludes?|threats? to validity|does not address|scope is restricted)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(unable to|not cover|fails? to|challenge|difficult|drawback)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(however|although|despite|nonetheless|nevertheless)", Pattern.CASE_INSENSITIVE)
        );

        for (String sent : sentences) {
            boolean hasRelIndicator = false;
            for (EvidencePatterns.EvidenceRule rule : EvidencePatterns.EVIDENCE_PATTERNS) {
                if (rule.signal.equals("Limitations Discussion") && rule.patterns.stream().anyMatch(p -> p.matcher(sent).find())) {
                    hasRelIndicator = true;
                    break;
                }
            }
            if (hasRelIndicator || LIMITATION_INDICATORS.stream().anyMatch(p -> p.matcher(sent).find())) {
                Map<String, String> map = new HashMap<>();
                map.put("sentence", sent);
                map.put("cluster", classifyLimitation(sent));
                list.add(map);
            }
        }
        return list;
    }

    private static String classifyLimitation(String sentence) {
        String lower = sentence.toLowerCase();
        class Rule {
            String cluster;
            List<String> keywords;
            Rule(String c, String... k) { cluster = c; keywords = Arrays.asList(k); }
        }
        List<Rule> LIMITATION_RULES = Arrays.asList(
            new Rule("Limited Datasets", "limited dataset", "small dataset", "insufficient dataset", "limited public dataset", "limited data", "small sample", "sample size", "limited training data", "scarce data", "data scarcity", "lack of data", "insufficient data"),
            new Rule("Class Imbalance", "class imbalance", "imbalanced", "skew", "unbalanced", "data imbalance"),
            new Rule("Lack of Explainability", "explainab", "interpretab", "black box", "transparency", "opaque", "lack of explanation", "not interpretable"),
            new Rule("Privacy", "privacy", "patient privacy", "data confidentiality", "confidential", "data protection", "sensitive data"),
            new Rule("Benchmark Standardization", "benchmark", "evaluation standard", "inconsistent protocol", "missing evaluation", "lack of benchmark", "standardiz", "no common metric", "evaluation metric"),
            new Rule("Computational Cost", "computational", "compute", "training overhead", "high cost", "resource-intensive", "gpu", "memory requirement", "scalab"),
            new Rule("Generalizability", "generaliz", "domain-specific", "domain specific", "transferab", "cross-domain", "external validity", "limited scope")
        );

        for (Rule rule : LIMITATION_RULES) {
            for (String kw : rule.keywords) {
                if (lower.contains(kw)) return rule.cluster;
            }
        }
        return "Evaluation and Generalizability Constraints";
    }

    private static List<Map<String, String>> extractDirectionsForShared(Map<String, Object> paper) {
        String title = (String) paper.getOrDefault("title", "");
        String abstractText = (String) paper.getOrDefault("abstract", "");
        String fullText = title + ". " + abstractText;
        List<String> sentences = EvidencePatterns.segmentSentences(fullText);
        List<Map<String, String>> list = new ArrayList<>();

        List<Pattern> FUTURE_WORK_INDICATORS = Arrays.asList(
            Pattern.compile("\\b(future (works?|research|studies?|directions?)|further research|should (be )?(investigated|explored|studied|evaluated|examined))", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(avenues for future|unresolved questions|remains to be|open challenge|promising direction)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(we recommend|we suggest|it is recommended)", Pattern.CASE_INSENSITIVE)
        );

        for (String sent : sentences) {
            boolean hasRelIndicator = false;
            for (EvidencePatterns.EvidenceRule rule : EvidencePatterns.EVIDENCE_PATTERNS) {
                if (rule.signal.equals("Future Work & Extensions") && rule.patterns.stream().anyMatch(p -> p.matcher(sent).find())) {
                    hasRelIndicator = true;
                    break;
                }
            }
            if (hasRelIndicator || FUTURE_WORK_INDICATORS.stream().anyMatch(p -> p.matcher(sent).find())) {
                Map<String, String> map = new HashMap<>();
                map.put("sentence", sent);
                map.put("direction", classifyDirection(sent));
                list.add(map);
            }
        }
        return list;
    }

    private static String classifyDirection(String sentence) {
        String lower = sentence.toLowerCase();
        class Rule {
            String direction;
            List<String> keywords;
            Rule(String d, String... k) { direction = d; keywords = Arrays.asList(k); }
        }
        List<Rule> DIRECTION_RULES = Arrays.asList(
            new Rule("Explainable AI", "explainab", "interpretab", "xai", "transparency", "transparent model"),
            new Rule("Federated Learning", "federat", "collaborative learning", "decentralized"),
            new Rule("Multimodal Learning", "multimodal", "cross-modal", "audio", "vision"),
            new Rule("Privacy-Preserving Systems", "privacy", "secure", "cryptograph", "differential privacy", "confidential"),
            new Rule("Clinical Validation", "clinical validation", "clinical studies", "clinical trial", "hospital deployment", "larger clinical", "real-world clinical"),
            new Rule("Benchmark Standardization", "benchmark", "standardiz", "evaluation framework", "common metric"),
            new Rule("Scalability", "scal", "large-scale", "deployment", "production")
        );

        for (Rule rule : DIRECTION_RULES) {
            for (String kw : rule.keywords) {
                if (lower.contains(kw)) return rule.direction;
            }
        }
        List<String> concepts = ConceptTaxonomy.extractScientificConceptsFromText(sentence);
        if (!concepts.isEmpty()) {
            return concepts.get(0);
        }
        return "General Model Optimization and Scalability";
    }
}
