package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ClaimNetwork {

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

    public static Map<String, Object> buildClaimNetwork(List<Map<String, Object>> papers) {
        List<Map<String, Object>> nodes = new ArrayList<>();
        List<Map<String, Object>> edges = new ArrayList<>();

        class ClaimInfo {
            String sentence;
            String paperId;
            String paperTitle;
        }

        Map<String, ClaimInfo> claimMap = new HashMap<>();
        int nodeCounter = 0;

        for (Map<String, Object> paper : papers) {
            String paperId = (String) paper.get("id");
            String title = (String) paper.get("title");

            List<Map<String, String>> claims = extractClaimsFromPaper(paper);
            for (Map<String, String> c : claims) {
                nodeCounter++;
                String id = "claim-" + paperId + "-" + nodeCounter;

                Map<String, Object> node = new HashMap<>();
                node.put("id", id);
                node.put("label", c.get("label"));
                node.put("paperId", paperId);
                node.put("paperTitle", title);
                nodes.add(node);

                ClaimInfo info = new ClaimInfo();
                info.sentence = c.get("sentence");
                info.paperId = paperId;
                info.paperTitle = title;
                claimMap.put(id, info);
            }
        }

        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                Map<String, Object> nodeA = nodes.get(i);
                Map<String, Object> nodeB = nodes.get(j);

                String paperIdA = (String) nodeA.get("paperId");
                String paperIdB = (String) nodeB.get("paperId");

                if (paperIdA.equals(paperIdB)) continue;

                ClaimInfo claimAInfo = claimMap.get(nodeA.get("id"));
                ClaimInfo claimBInfo = claimMap.get(nodeB.get("id"));

                Map<String, Object> paperAObj = papers.stream().filter(p -> p.get("id").equals(paperIdA)).findFirst().get();
                Map<String, Object> paperBObj = papers.stream().filter(p -> p.get("id").equals(paperIdB)).findFirst().get();

                List<String> conceptsA = ConceptTaxonomy.extractScientificConceptsFromText(claimAInfo.sentence);
                List<String> conceptsB = ConceptTaxonomy.extractScientificConceptsFromText(claimBInfo.sentence);
                List<String> sharedConcepts = conceptsA.stream().filter(conceptsB::contains).collect(Collectors.toList());

                if (sharedConcepts.isEmpty()) continue;

                String textA = claimAInfo.sentence.toLowerCase();
                String textB = claimBInfo.sentence.toLowerCase();

                Pattern pSurvey = Pattern.compile("\\b(survey|review|synthesize|overview|literature)\\b", Pattern.CASE_INSENSITIVE);
                Pattern pProposes = Pattern.compile("\\b(propose|present|introduce|design|develop|build)\\b", Pattern.CASE_INSENSITIVE);
                Pattern pEvaluates = Pattern.compile("\\b(evaluate|assess|test|experiment|compare|study|analyze)\\b", Pattern.CASE_INSENSITIVE);
                Pattern pImproves = Pattern.compile("\\b(improve|enhance|advance|outperform|boost|mitigate|address)\\b", Pattern.CASE_INSENSITIVE);

                boolean isSurveyA = pSurvey.matcher(textA).find() || ((String) paperAObj.getOrDefault("title", "")).toLowerCase().contains("survey");
                boolean isSurveyB = pSurvey.matcher(textB).find() || ((String) paperBObj.getOrDefault("title", "")).toLowerCase().contains("survey");

                boolean proposesA = pProposes.matcher(textA).find();
                boolean proposesB = pProposes.matcher(textB).find();

                boolean evaluatesA = pEvaluates.matcher(textA).find();
                boolean evaluatesB = pEvaluates.matcher(textB).find();

                boolean improvesA = pImproves.matcher(textA).find();
                boolean improvesB = pImproves.matcher(textB).find();

                boolean hasIntentMatch = (isSurveyA || isSurveyB) ||
                                         (proposesA && proposesB) ||
                                         (evaluatesA && evaluatesB) ||
                                         (improvesA || improvesB) ||
                                         (proposesA && evaluatesB) ||
                                         (evaluatesA && proposesB);

                if (!hasIntentMatch) continue;

                String edgeType = "supports";
                int confidence = 70;
                String reason = "";

                int yearA = paperAObj.get("year") != null ? (Integer) paperAObj.get("year") : 0;
                int yearB = paperBObj.get("year") != null ? (Integer) paperBObj.get("year") : 0;

                Pattern pContradict = Pattern.compile("\\b(fail|not|cannot|contradict|unable|fails|limitation|degrade|decrease)\\b", Pattern.CASE_INSENSITIVE);
                boolean contradictsA = pContradict.matcher(textA).find();
                boolean contradictsB = pContradict.matcher(textB).find();

                if (isSurveyA && !isSurveyB) {
                    edgeType = "summarizes";
                    confidence = 90;
                    reason = "Paper A (\"" + nodeA.get("paperTitle") + "\") surveys or synthesizes research on " + String.join(" and ", sharedConcepts) + " introduced or evaluated in Paper B (\"" + nodeB.get("paperTitle") + "\").";
                } else if (isSurveyB && !isSurveyA) {
                    edgeType = "summarizes";
                    confidence = 90;
                    reason = "Paper B (\"" + nodeB.get("paperTitle") + "\") surveys or synthesizes research on " + String.join(" and ", sharedConcepts) + " introduced or evaluated in Paper A (\"" + nodeA.get("paperTitle") + "\").";
                } else if (contradictsA != contradictsB) {
                    edgeType = "contradicts";
                    confidence = 85;
                    reason = "Paper A reports different findings on " + String.join(", ", sharedConcepts) + " compared to Paper B.";
                } else if (improvesB && yearB > yearA) {
                    edgeType = "improves";
                    confidence = 88;
                    reason = "Paper B (\"" + nodeB.get("paperTitle") + "\"), published in " + yearB + ", explicitly improves upon the " + String.join(", ", sharedConcepts) + " methods in Paper A (\"" + nodeA.get("paperTitle") + "\").";
                } else if (improvesA && yearA > yearB) {
                    edgeType = "improves";
                    confidence = 88;
                    reason = "Paper A (\"" + nodeA.get("paperTitle") + "\"), published in " + yearA + ", explicitly improves upon the " + String.join(", ", sharedConcepts) + " methods in Paper B (\"" + nodeB.get("paperTitle") + "\").";
                } else if (yearB > yearA && yearA > 0) {
                    edgeType = "extends";
                    confidence = 82;
                    reason = "Paper B (\"" + nodeB.get("paperTitle") + "\") builds on techniques related to " + String.join(", ", sharedConcepts) + " outlined in Paper A (\"" + nodeA.get("paperTitle") + "\").";
                } else if (yearA > yearB && yearB > 0) {
                    edgeType = "extends";
                    confidence = 82;
                    reason = "Paper A (\"" + nodeA.get("paperTitle") + "\") builds on techniques related to " + String.join(", ", sharedConcepts) + " outlined in Paper B (\"" + nodeB.get("paperTitle") + "\").";
                } else {
                    edgeType = "supports";
                    confidence = 80;
                    reason = "Both papers report compatible evaluations or architectures concerning " + String.join(" and ", sharedConcepts) + ".";
                }

                List<String> evidenceList = Arrays.asList(
                    "Deterministic rule used: " + edgeType.toUpperCase(),
                    "Confidence score: " + confidence + "%",
                    "Shared concepts: " + String.join(", ", sharedConcepts),
                    "Explanation: " + reason,
                    "Source A: \"" + claimAInfo.sentence + "\"",
                    "Source B: \"" + claimBInfo.sentence + "\""
                );

                String mappedType = "supports";
                if (edgeType.equals("contradicts")) mappedType = "contradicts";
                else if (edgeType.equals("extends") || edgeType.equals("improves") || edgeType.equals("summarizes")) mappedType = "extends";

                Map<String, Object> edge = new HashMap<>();
                edge.put("sourceClaimId", nodeA.get("id"));
                edge.put("targetClaimId", nodeB.get("id"));
                edge.put("type", mappedType);
                edge.put("semanticType", edgeType);
                edge.put("confidence", confidence);
                edge.put("sharedConcepts", sharedConcepts);
                edge.put("explanation", reason);
                edge.put("evidence", evidenceList);
                edges.add(edge);
            }
        }

        edges.sort((a, b) -> {
            int comp = ((String) a.get("sourceClaimId")).compareTo((String) b.get("sourceClaimId"));
            if (comp != 0) return comp;
            return ((String) a.get("targetClaimId")).compareTo((String) b.get("targetClaimId"));
        });

        Map<String, Object> network = new HashMap<>();
        network.put("nodes", nodes);
        network.put("edges", edges);
        return network;
    }
}
