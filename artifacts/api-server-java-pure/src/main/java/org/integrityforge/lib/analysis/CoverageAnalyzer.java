package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.stream.Collectors;

public class CoverageAnalyzer {

    private static List<Map<String, Object>> findEvidenceTraces(
        Map<String, Object> paper,
        String topicName
    ) {
        String lower = topicName.toLowerCase();
        List<Map<String, Object>> traces = new ArrayList<>();

        String title = (String) paper.getOrDefault("title", "");
        if (title.toLowerCase().contains(lower)) {
            Map<String, Object> trace = new HashMap<>();
            trace.put("paperId", paper.get("id"));
            trace.put("paperTitle", title);
            trace.put("sentence", "Explicitly titled: \"" + title + "\"");
            trace.put("sentenceType", "title");
            traces.add(trace);
        }

        String abstractText = (String) paper.getOrDefault("abstract", "");
        List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
        for (String s : sentences) {
            if (!s.toLowerCase().contains(lower)) continue;
            String role = classifySentenceRole(s);
            Map<String, Object> trace = new HashMap<>();
            trace.put("paperId", paper.get("id"));
            trace.put("paperTitle", title);
            trace.put("sentence", s.trim());
            trace.put("sentenceType", role);
            traces.add(trace);
        }

        Map<String, Integer> priority = new HashMap<>();
        priority.put("title", 0);
        priority.put("objective", 1);
        priority.put("finding", 2);
        priority.put("limitation", 3);
        priority.put("future_work", 4);
        priority.put("general", 5);

        traces.sort((a, b) -> Integer.compare(
            priority.getOrDefault(a.get("sentenceType"), 5),
            priority.getOrDefault(b.get("sentenceType"), 5)
        ));

        return traces;
    }

    private static String classifySentenceRole(String sentence) {
        String s = sentence.toLowerCase();
        if (s.matches(".*\\b(aim|focus|investigate|examine|explore|propose|present|study|analyze)\\b.*")) return "objective";
        if (s.matches(".*\\b(results?|findings?|show|demonstrate|reveal|found|indicate|suggest|conclude)\\b.*")) return "finding";
        if (s.matches(".*\\b(limitation|limit|restrict|constrain|exclude|not address|not cover|fail to|unable to)\\b.*")) return "limitation";
        if (s.matches(".*\\b(future (work|research|stud)|further research|recommended|should be (investigated|explored|studied))\\b.*")) return "future_work";
        return "general";
    }

    public static List<Map<String, Object>> analyzeCoverage(
        List<Map<String, Object>> papers,
        List<Map<String, Object>> topics,
        List<Map<String, Object>> contributions
    ) {
        List<Map<String, Object>> resultList = new ArrayList<>();

        for (Map<String, Object> topic : topics) {
            String topicName = (String) topic.get("name");
            String lower = topicName.toLowerCase();

            List<Map<String, Object>> allTraces = new ArrayList<>();
            for (Map<String, Object> paper : papers) {
                allTraces.addAll(findEvidenceTraces(paper, lower));
            }

            Set<String> coveredPaperIds = allTraces.stream().map(t -> (String) t.get("paperId")).collect(Collectors.toSet());
            List<Map<String, Object>> coveredContribs = contributions.stream()
                .filter(c -> coveredPaperIds.contains(c.get("paperId")))
                .collect(Collectors.toList());

            // 1. Covered
            String covered;
            List<Map<String, Object>> objectiveTraces = allTraces.stream()
                .filter(t -> {
                    String st = (String) t.get("sentenceType");
                    return st.equals("title") || st.equals("objective") || st.equals("finding");
                })
                .collect(Collectors.toList());

            if (objectiveTraces.isEmpty()) {
                covered = "None of the " + papers.size() + " uploaded papers explicitly address \"" + topicName + "\" as a primary focus.";
            } else {
                List<String> uniquePaperTitles = objectiveTraces.stream().map(t -> (String) t.get("paperTitle")).distinct().collect(Collectors.toList());
                String detail = objectiveTraces.stream().limit(2).map(t -> {
                    String paperTitle = (String) t.get("paperTitle");
                    String shortTitle = paperTitle.length() > 40 ? paperTitle.substring(0, 40) + "..." : paperTitle;
                    String sent = (String) t.get("sentence");
                    String shortSent = sent.length() > 120 ? sent.substring(0, 120) : sent;
                    return "\"" + shortTitle + "\" (" + t.get("sentenceType") + "): " + shortSent.replaceAll("\\s+", " ");
                }).collect(Collectors.joining(" | "));
                covered = uniquePaperTitles.size() + " of " + papers.size() + " papers address " + lower + ": " + detail + ".";
            }

            // 2. Partial
            String partial;
            List<Map<String, Object>> limitationTraces = allTraces.stream()
                .filter(t -> {
                    String st = (String) t.get("sentenceType");
                    return st.equals("limitation") || st.equals("future_work");
                })
                .collect(Collectors.toList());

            List<String> explicitLimits = new ArrayList<>();
            for (Map<String, Object> c : coveredContribs) {
                List<String> explicitLimitsList = (List<String>) c.get("explicitLimitations");
                if (explicitLimitsList != null) {
                    for (String l : explicitLimitsList) {
                        if (l.toLowerCase().contains(lower) || Arrays.stream(lower.split(" ")).anyMatch(w -> w.length() > 4 && l.toLowerCase().contains(w))) {
                            explicitLimits.add("\"" + c.get("paperTitle") + "\": " + l);
                        }
                    }
                }
            }

            if (limitationTraces.isEmpty() && explicitLimits.isEmpty()) {
                partial = "Insufficient evidence from the uploaded papers to identify documented limitations or partial coverage of this topic.";
            } else {
                List<String> limitDetails = new ArrayList<>();
                for (Map<String, Object> t : limitationTraces.stream().limit(2).collect(Collectors.toList())) {
                    String sent = (String) t.get("sentence");
                    limitDetails.add(sent.substring(0, Math.min(sent.length(), 120)).replaceAll("\\s+", " "));
                }
                for (String l : explicitLimits.stream().limit(2 - limitDetails.size()).collect(Collectors.toList())) {
                    limitDetails.add(l.substring(0, Math.min(l.length(), 120)));
                }
                partial = "Documented limitations: " + String.join(" | ", limitDetails) + ".";
            }

            // 3. Missing
            String missing;
            List<Map<String, Object>> futureTraces = allTraces.stream()
                .filter(t -> t.get("sentenceType").equals("future_work"))
                .collect(Collectors.toList());

            List<String> futureWorkLimits = new ArrayList<>();
            for (Map<String, Object> c : coveredContribs) {
                List<String> implicitLimitsList = (List<String>) c.get("implicitLimitations");
                if (implicitLimitsList != null) {
                    for (String l : implicitLimitsList) {
                        if (Arrays.stream(lower.split(" ")).anyMatch(w -> w.length() > 4 && l.toLowerCase().contains(w))) {
                            futureWorkLimits.add("\"" + c.get("paperTitle") + "\": " + l);
                        }
                    }
                }
            }

            if (futureTraces.isEmpty() && futureWorkLimits.isEmpty() && coveredPaperIds.isEmpty()) {
                missing = "\"" + topicName + "\" does not appear in the uploaded literature. It may represent an entirely unexplored aspect.";
            } else if (futureTraces.isEmpty() && futureWorkLimits.isEmpty()) {
                missing = "The uploaded papers do not explicitly identify future work or missing dimensions for this topic.";
            } else {
                List<String> missingDetails = new ArrayList<>();
                for (Map<String, Object> t : futureTraces.stream().limit(2).collect(Collectors.toList())) {
                    String sent = (String) t.get("sentence");
                    missingDetails.add(sent.substring(0, Math.min(sent.length(), 120)).replaceAll("\\s+", " "));
                }
                for (String l : futureWorkLimits.stream().limit(2 - missingDetails.size()).collect(Collectors.toList())) {
                    missingDetails.add(l.substring(0, Math.min(l.length(), 120)));
                }
                missing = "Suggested future directions from the literature: " + String.join(" | ", missingDetails) + ".";
            }

            Map<String, Object> coverageMap = new HashMap<>();
            coverageMap.put("topic", topicName);
            coverageMap.put("covered", covered);
            coverageMap.put("partial", partial);
            coverageMap.put("missing", missing);
            coverageMap.put("sources", allTraces.stream().limit(5).collect(Collectors.toList()));
            resultList.add(coverageMap);
        }

        return resultList;
    }
}
