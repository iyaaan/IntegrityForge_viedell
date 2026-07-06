package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class TopicExtractor {

    private static final Set<String> GENERIC_CONCEPTS = new HashSet<>(Arrays.asList(
        "artificial intelligence", "machine learning", "learning models", "learning model",
        "deep learning", "neural network", "neural networks", "systems", "system",
        "technology", "technologies", "business", "food", "architecture", "education",
        "healthcare", "agriculture", "finance", "iot", "concept", "concepts",
        "data", "model", "models", "processing", "methodology", "methodologies",
        "approach", "approaches", "framework", "frameworks", "information", "analysis",
        "study", "studies", "research", "paper", "papers", "theory", "theories",
        "evaluation", "evaluations", "results", "result", "findings", "finding",
        "performance", "method", "methods", "learning", "model training", "prediction",
        "prediction model", "classification", "overview", "review", "survey",
        "issue", "issues", "challenge", "challenges", "aspect", "aspects",
        "factor", "factors", "domain", "domains", "area", "areas", "field", "fields",
        "context", "contexts", "environment", "environments", "region", "regions",
        "global", "local", "current", "existing", "recent", "previous", "various",
        "different", "multiple", "several", "related", "specific", "general"
    ));

    private static final Set<String> GENERIC_SINGLE_WORDS = new HashSet<>(Arrays.asList(
        "ai", "ml", "iot", "data", "model", "system", "food", "health", "care",
        "work", "time", "cost", "risk", "user", "users", "case", "cases",
        "use", "type", "types", "form", "forms", "level", "levels", "rate", "rates",
        "impact", "effect", "role", "need", "needs"
    ));

    private static final Set<String> STOP_ADJECTIVES_START = new HashSet<>(Arrays.asList(
        "based", "related", "driven", "based", "oriented", "enabled", "supported",
        "led", "focused", "centered", "centric", "specific", "general", "common",
        "various", "different", "multiple", "several", "other", "such", "new",
        "current", "existing", "previous", "recent", "limited", "key", "main",
        "major", "overall", "global", "local", "traditional", "conventional",
        "potential", "possible", "typical", "standard", "basic", "advanced"
    ));

    private static final Set<String> STOP_WORDS_END = new HashSet<>(Arrays.asList(
        "over", "under", "above", "across", "within", "of", "for", "in", "on",
        "at", "by", "with", "and", "or", "to", "from", "the", "a", "an",
        "architectural", "analytical", "empirical", "systematic", "clinical",
        "ethical", "practical", "theoretical", "methodological", "longitudinal",
        "conceptual", "qualitative", "quantitative", "limits", "limitation",
        "limitations", "aspects", "issues", "challenges", "factors", "areas",
        "context", "level", "levels", "rate", "rates", "impact", "effect",
        "performance", "results", "findings", "analysis", "evaluation", "review"
    ));

    private static final Set<String> BLACKLISTED_PHRASES = new HashSet<>(Arrays.asList(
        "based diets", "based diet", "chain management", "influence architectural",
        "limitations over", "global food", "learning models", "model training",
        "data analysis", "study findings", "research results", "current study",
        "current research", "existing literature", "future research", "future work",
        "various factors", "multiple aspects", "different approaches", "key challenges",
        "significant impact", "important role", "various methods", "existing methods",
        "future work should", "work should investigate", "work should explore",
        "research should prioritize", "research should investigate", "research should explore",
        "future research should", "future studies should", "should investigate",
        "should explore", "should prioritize", "should establish", "should address",
        "publication date", "systematic literature", "literature review",
        "experimental evaluation", "experimental results", "remaining challenges",
        "remaining limitations", "existing studies", "existing research"
    ));

    private static String toSingular(String word) {
        String w = word.toLowerCase();
        if (w.endsWith("ies") && w.length() > 4) return w.substring(0, w.length() - 3) + "y";
        if (w.endsWith("sses")) return w;
        if (w.endsWith("xes") || w.endsWith("shes") || w.endsWith("ches")) return w.substring(0, w.length() - 2);
        if (w.endsWith("ses") && w.length() > 4) return w.substring(0, w.length() - 1);
        if (w.endsWith("es") && w.length() > 4) return w.substring(0, w.length() - 1);
        if (w.endsWith("s") && !w.endsWith("ss") && w.length() > 3) return w.substring(0, w.length() - 1);
        return w;
    }

    private static String normalizePhrase(String phrase) {
        if (phrase == null) return "";
        String[] words = phrase.toLowerCase().trim().split("\\s+");
        return Arrays.stream(words).map(TopicExtractor::toSingular).collect(Collectors.joining(" "));
    }

    private static boolean isValidNounPhrase(String phrase) {
        String lower = phrase.toLowerCase().trim();
        String[] words = lower.split("\\s+");

        if (words.length < 2) return false;
        if (BLACKLISTED_PHRASES.contains(lower)) return false;

        Set<String> modalVerbs = new HashSet<>(Arrays.asList("should", "could", "would", "must", "shall", "might", "will", "may"));
        for (String w : words) {
            if (modalVerbs.contains(w)) return false;
        }

        if (STOP_ADJECTIVES_START.contains(words[0]) || STOP_WORDS_END.contains(words[0])) return false;
        if (STOP_WORDS_END.contains(words[words.length - 1])) return false;

        boolean allShort = true;
        for (String w : words) {
            if (w.length() > 1) {
                allShort = false;
                break;
            }
        }
        if (allShort) return false;

        Set<String> stopWords = new HashSet<>(Arrays.asList("the", "a", "an", "in", "on", "at", "by", "of", "for", "to", "and", "or", "with"));
        boolean allStop = true;
        for (String w : words) {
            if (!stopWords.contains(w)) {
                allStop = false;
                break;
            }
        }
        if (allStop) return false;

        return true;
    }

    private static String classifySentenceRole(String sentence) {
        String s = sentence.toLowerCase();
        if (s.matches(".*\\b(aim|focus|investigate|examine|explore|propose|present|study|analyze)\\b.*")) return "objective";
        if (s.matches(".*\\b(results?|findings?|show|demonstrate|reveal|found|indicate|suggest|conclude)\\b.*")) return "finding";
        if (s.matches(".*\\b(limitation|limit|restrict|constrain|exclude|not address|not cover|fail to|unable to)\\b.*")) return "limitation";
        if (s.matches(".*\\b(future (work|research|stud)|further research|recommended|should be (investigated|explored|studied))\\b.*")) return "future_work";
        return "general";
    }

    private static Map<String, Object> calculateSpecificity(
        String term,
        List<Map<String, Object>> papers,
        Set<String> domainKeywords
    ) {
        String lower = term.toLowerCase().trim();
        List<Map<String, Object>> sources = new ArrayList<>();
        int score = 0;

        if (GENERIC_CONCEPTS.contains(lower) || GENERIC_SINGLE_WORDS.contains(lower)) {
            Map<String, Object> res = new HashMap<>();
            res.put("score", -200);
            res.put("sources", sources);
            return res;
        }

        String[] words = lower.split("\\s+");
        if (words.length >= 4) score += 30;
        else if (words.length == 3) score += 20;
        else if (words.length == 2) score += 10;

        if (domainKeywords.contains(lower)) score += 15;

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.getOrDefault("title", "");
            if (title.toLowerCase().contains(lower)) {
                score += 25;
                Map<String, Object> src = new HashMap<>();
                src.put("paperId", paper.get("id"));
                src.put("paperTitle", title);
                src.put("sentence", "The study is explicitly titled: \"" + title + "\"");
                src.put("sentenceType", "title");
                sources.add(src);
                break;
            }
        }

        for (Map<String, Object> paper : papers) {
            String abstractText = (String) paper.getOrDefault("abstract", "");
            List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
            for (String s : sentences) {
                if (!s.toLowerCase().contains(lower)) continue;
                String role = classifySentenceRole(s);

                Map<String, Object> src = new HashMap<>();
                src.put("paperId", paper.get("id"));
                src.put("paperTitle", paper.get("title"));
                src.put("sentence", s);

                if (role.equals("objective")) {
                    score += 20;
                    src.put("sentenceType", "objective");
                    sources.add(src);
                } else if (role.equals("finding")) {
                    score += 15;
                    src.put("sentenceType", "finding");
                    sources.add(src);
                } else if (role.equals("limitation")) {
                    score += 12;
                    src.put("sentenceType", "limitation");
                    sources.add(src);
                } else if (role.equals("future_work")) {
                    score += 12;
                    src.put("sentenceType", "future_work");
                    sources.add(src);
                } else {
                    score += 5;
                    src.put("sentenceType", "general");
                    if (sources.size() < 3) {
                        sources.add(src);
                    }
                }
            }
        }

        Map<String, Object> res = new HashMap<>();
        res.put("score", score);
        res.put("sources", sources);
        return res;
    }

    public static List<Map<String, Object>> extractTopics(List<Map<String, Object>> papers, List<Map<String, Object>> domains) {
        if (domains.isEmpty() || papers.isEmpty()) return new ArrayList<>();

        Set<String> domainKeywords = new HashSet<>();
        Map<String, Object> domainsConfig = DomainRules.getDomains();
        for (Map<String, Object> d : domains) {
            String domainKey = (String) d.get("domainKey");
            Map<String, Object> rule = (Map<String, Object>) domainsConfig.get(domainKey);
            if (rule != null) {
                List<String> topicKeywords = (List<String>) rule.get("topicKeywords");
                if (topicKeywords != null) {
                    for (String k : topicKeywords) {
                        domainKeywords.add(k.toLowerCase().trim());
                    }
                }
            }
        }

        class Candidate {
            Set<String> rawTerms = new HashSet<>();
            Set<String> paperTitles = new HashSet<>();
            int count = 0;
        }

        Map<String, Candidate> candidateMap = new HashMap<>();

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.getOrDefault("title", "");
            String abstractText = (String) paper.getOrDefault("abstract", "");
            String fullText = (title + " " + abstractText).toLowerCase();

            for (String kw : domainKeywords) {
                if (kw.split("\\s+").length < 2) continue;
                if (fullText.contains(kw)) {
                    if (!isValidNounPhrase(kw)) continue;
                    String norm = normalizePhrase(kw);
                    candidateMap.putIfAbsent(norm, new Candidate());
                    Candidate entry = candidateMap.get(norm);
                    entry.rawTerms.add(kw.toLowerCase().trim());
                    entry.paperTitles.add(title);
                    entry.count++;
                }
            }
        }

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.getOrDefault("title", "");
            String abstractText = (String) paper.getOrDefault("abstract", "");
            List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
            for (String sent : sentences) {
                String[] words = sent.toLowerCase()
                    .replaceAll("[^a-z0-9\\s'-]", " ")
                    .split("\\s+");
                List<String> wordsFiltered = new ArrayList<>();
                for (String w : words) {
                    if (w.length() > 2 && !w.matches("^\\d+$")) {
                        wordsFiltered.add(w);
                    }
                }

                for (int i = 0; i < wordsFiltered.size() - 1; i++) {
                    String w1 = wordsFiltered.get(i);
                    String w2 = wordsFiltered.get(i + 1);
                    String bigram = w1 + " " + w2;
                    boolean isRelated = domainKeywords.stream().anyMatch(kw -> kw.contains(w1) || kw.contains(w2));
                    if (isRelated && isValidNounPhrase(bigram)) {
                        String norm = normalizePhrase(bigram);
                        candidateMap.putIfAbsent(norm, new Candidate());
                        Candidate entry = candidateMap.get(norm);
                        entry.rawTerms.add(bigram.toLowerCase().trim());
                        entry.paperTitles.add(title);
                        entry.count++;
                    }
                }

                for (int i = 0; i < wordsFiltered.size() - 2; i++) {
                    String w1 = wordsFiltered.get(i);
                    String w2 = wordsFiltered.get(i + 1);
                    String w3 = wordsFiltered.get(i + 2);
                    String trigram = w1 + " " + w2 + " " + w3;
                    boolean isRelated = domainKeywords.stream().anyMatch(kw -> kw.contains(w1) || kw.contains(w2) || kw.contains(w3));
                    if (isRelated && isValidNounPhrase(trigram)) {
                        String norm = normalizePhrase(trigram);
                        candidateMap.putIfAbsent(norm, new Candidate());
                        Candidate entry = candidateMap.get(norm);
                        entry.rawTerms.add(trigram.toLowerCase().trim());
                        entry.paperTitles.add(title);
                        entry.count++;
                    }
                }
            }
        }

        class Scored {
            String norm;
            String canonicalName;
            int count;
            List<String> papersList;
            int specificity;
            List<Map<String, Object>> sources;
        }

        List<Scored> scoredCandidates = new ArrayList<>();
        int MIN_SPECIFICITY = 10;

        for (Map.Entry<String, Candidate> entry : candidateMap.entrySet()) {
            String norm = entry.getKey();
            Candidate cand = entry.getValue();

            List<String> rawTermsSorted = new ArrayList<>(cand.rawTerms);
            rawTermsSorted.sort((a, b) -> Integer.compare(b.length(), a.length()));
            String canonical = !rawTermsSorted.isEmpty() ? rawTermsSorted.get(0) : norm;

            Map<String, Object> specResult = calculateSpecificity(canonical, papers, domainKeywords);
            int score = (Integer) specResult.get("score");
            List<Map<String, Object>> sources = (List<Map<String, Object>>) specResult.get("sources");

            if (score < MIN_SPECIFICITY) continue;

            Scored s = new Scored();
            s.norm = norm;
            s.canonicalName = canonical;
            s.count = cand.count;
            s.papersList = new ArrayList<>(cand.paperTitles);
            Collections.sort(s.papersList);
            s.specificity = score;
            s.sources = sources;
            scoredCandidates.add(s);
        }

        scoredCandidates.sort((a, b) -> {
            if (b.specificity != a.specificity) return Integer.compare(b.specificity, a.specificity);
            if (b.count != a.count) return Integer.compare(b.count, a.count);
            return a.canonicalName.compareTo(b.canonicalName);
        });

        List<Scored> retained = new ArrayList<>();
        for (Scored candidate : scoredCandidates) {
            String candidateNorm = normalizePhrase(candidate.canonicalName);
            boolean isCoveredByMoreSpecific = false;
            for (Scored r : retained) {
                String retainedNorm = normalizePhrase(r.canonicalName);
                if (!retainedNorm.equals(candidateNorm) &&
                    (retainedNorm.contains(candidateNorm) || r.canonicalName.contains(candidate.canonicalName))) {
                    isCoveredByMoreSpecific = true;
                    break;
                }
            }
            if (!isCoveredByMoreSpecific) {
                retained.add(candidate);
            }
            if (retained.size() >= 6) break;
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Scored candidate : retained) {
            String[] rawWords = candidate.canonicalName.split(" ");
            StringBuilder tc = new StringBuilder();
            for (String w : rawWords) {
                if (w.length() <= 3 && w.equals(w.toUpperCase())) {
                    tc.append(w).append(" ");
                } else {
                    tc.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(" ");
                }
            }
            String titleCased = tc.toString().trim();

            List<String> repTerms = new ArrayList<>();
            repTerms.add(candidate.canonicalName);
            for (String pTitle : candidate.papersList) {
                repTerms.add(pTitle.toLowerCase());
            }
            List<String> sortedRepTerms = repTerms.stream().distinct().sorted().limit(5).collect(Collectors.toList());

            Map<String, Object> topicMap = new HashMap<>();
            topicMap.put("name", titleCased);
            topicMap.put("mentions", candidate.count);
            topicMap.put("papers", candidate.papersList);
            topicMap.put("representativeTerms", sortedRepTerms);
            topicMap.put("specificity", candidate.specificity);
            topicMap.put("sources", candidate.sources.stream().limit(3).collect(Collectors.toList()));
            result.add(topicMap);
        }

        return result;
    }
}
