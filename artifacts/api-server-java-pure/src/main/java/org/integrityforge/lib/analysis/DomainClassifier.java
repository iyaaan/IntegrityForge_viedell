package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.stream.Collectors;

public class DomainClassifier {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
        "the","a","an","and","or","of","in","on","at","to","for","with","by","is","are","was","were","be","been","this","that","these","those","it","its","we","our","they","their","he","she","her","him","paper","study","research","method","results","using","used","shows","examine","present","focus","findings","conclude"
    ));

    private static List<String> tokenizeText(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9\\s]", " ");
        String[] tokens = cleaned.split("\\s+");
        List<String> list = new ArrayList<>();
        for (String w : tokens) {
            if (w.length() > 2 && !STOP_WORDS.contains(w)) {
                list.add(w);
            }
        }
        return list;
    }

    private static List<String> buildNgrams(List<String> tokens, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i <= tokens.size() - n; i++) {
            List<String> sub = tokens.subList(i, i + n);
            out.add(String.join(" ", sub));
        }
        return out;
    }

    private static boolean hintMatchesDomain(String hintLower, String displayName, List<String> keywords) {
        if (hintLower.contains(displayName.toLowerCase())) {
            return true;
        }
        for (String kw : keywords) {
            String kwLower = kw.toLowerCase();
            if (kwLower.length() >= 3 && hintLower.contains(kwLower)) {
                return true;
            }
        }
        return false;
    }

    public static List<Map<String, Object>> classifyDomain(List<Map<String, Object>> papers, String userDomainHint) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> p : papers) {
            sb.append(p.getOrDefault("title", "")).append(" ").append(p.getOrDefault("abstract", "")).append(" ");
        }
        String fullText = sb.toString().toLowerCase();
        List<String> tokens = tokenizeText(fullText);
        Set<String> unigrams = new HashSet<>(tokens);
        Set<String> bigrams = new HashSet<>(buildNgrams(tokens, 2));
        Set<String> trigrams = new HashSet<>(buildNgrams(tokens, 3));

        String hintLower = userDomainHint != null ? userDomainHint.toLowerCase().trim() : "";

        List<Map<String, Object>> rawScores = new ArrayList<>();
        Map<String, Object> domains = DomainRules.getDomains();

        for (Map.Entry<String, Object> entry : domains.entrySet()) {
            String key = entry.getKey();
            Map<String, Object> rule = (Map<String, Object>) entry.getValue();
            String displayName = (String) rule.get("displayName");
            List<String> keywords = (List<String>) rule.get("keywords");

            int hits = 0;
            for (String kw : keywords) {
                String kwLower = kw.toLowerCase();
                String[] kwTokens = kwLower.split("\\s+");
                if (kwTokens.length == 1 && unigrams.contains(kwLower)) {
                    hits += 2;
                } else if (kwTokens.length == 2 && bigrams.contains(kwLower)) {
                    hits += 3;
                } else if (kwTokens.length >= 3 && trigrams.contains(kwLower)) {
                    hits += 4;
                } else if (fullText.contains(kwLower)) {
                    hits += 1;
                }
            }

            boolean hintMatch = !hintLower.isEmpty() && hintMatchesDomain(hintLower, displayName, keywords);
            Map<String, Object> scoreMap = new HashMap<>();
            scoreMap.put("domainKey", key);
            scoreMap.put("displayName", displayName);
            scoreMap.put("hits", hits);
            scoreMap.put("hintMatch", hintMatch);
            rawScores.add(scoreMap);
        }

        boolean anyHintMatch = rawScores.stream().anyMatch(s -> (Boolean) s.get("hintMatch"));
        int maxHits = rawScores.stream().mapToInt(s -> (Integer) s.get("hits")).max().orElse(1);
        if (maxHits == 0) maxHits = 1;

        final int finalMaxHits = maxHits;
        List<Map<String, Object>> normalized = new ArrayList<>();
        for (Map<String, Object> s : rawScores) {
            int hits = (Integer) s.get("hits");
            boolean hintMatch = (Boolean) s.get("hintMatch");
            int confidence = (int) Math.round(((double) hits / finalMaxHits) * 100);

            if (anyHintMatch) {
                if (hintMatch) {
                    confidence = 100;
                } else {
                    confidence = Math.min(confidence, 80);
                }
            }

            Map<String, Object> match = new HashMap<>();
            match.put("domainKey", s.get("domainKey"));
            match.put("displayName", s.get("displayName"));
            match.put("confidence", confidence);
            normalized.add(match);
        }

        return normalized.stream()
            .filter(s -> (Integer) s.get("confidence") >= 10)
            .sorted((a, b) -> Integer.compare((Integer) b.get("confidence"), (Integer) a.get("confidence")))
            .limit(3)
            .collect(Collectors.toList());
    }
}
