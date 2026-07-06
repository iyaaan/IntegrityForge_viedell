package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.stream.Collectors;

public class ConsensusEngine {

    public static class NormalizedFinding {
        public String paperTitle;
        public String sentence;
        public List<String> concepts;
        public String polarity;
    }

    private static List<NormalizedFinding> extractNormalizedFindings(List<Map<String, Object>> papers) {
        List<NormalizedFinding> findings = new ArrayList<>();

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.getOrDefault("title", "");
            String abstractText = (String) paper.getOrDefault("abstract", "");
            String fullText = title + ". " + abstractText;
            List<String> sentences = EvidencePatterns.segmentSentences(fullText);

            for (String sent : sentences) {
                List<String> concepts = ConceptTaxonomy.extractScientificConceptsFromText(sent);
                if (concepts.isEmpty()) continue;

                NormalizedFinding f = new NormalizedFinding();
                f.paperTitle = title;
                f.sentence = sent;
                f.concepts = concepts;
                f.polarity = PolarityDetector.detectPolarity(sent);
                findings.add(f);
            }
        }

        return findings;
    }

    private static String consensusStrength(int count) {
        if (count >= 4) return "★★★★★ Very Strong";
        if (count >= 3) return "★★★★ Strong";
        return "★★★ Moderate";
    }

    public static Map<String, Object> extractConsensusAndDivergence(
        Map<String, Object> claimNetwork,
        List<Map<String, Object>> papers
    ) {
        List<NormalizedFinding> findings = extractNormalizedFindings(papers);

        class GroupData {
            Set<String> papers = new LinkedHashSet<>();
            Set<String> snippets = new LinkedHashSet<>();
        }

        Map<String, GroupData> groups = new HashMap<>();

        for (NormalizedFinding f : findings) {
            for (String concept : f.concepts) {
                String key = concept + "::" + f.polarity;
                groups.putIfAbsent(key, new GroupData());
                GroupData g = groups.get(key);
                g.papers.add(f.paperTitle);
                g.snippets.add(f.sentence);
            }
        }

        List<Map<String, Object>> consensus = new ArrayList<>();
        for (Map.Entry<String, GroupData> entry : groups.entrySet()) {
            GroupData data = entry.getValue();
            if (data.papers.size() < 2) continue;

            String[] parts = entry.getKey().split("::");
            String concept = parts[0];
            String polarity = parts[1];

            String label = concept;
            if (polarity.equals("positive")) {
                label = concept + " — Positive Impact";
            } else if (polarity.equals("negative")) {
                label = concept + " — Challenges";
            }

            List<String> sortedPapers = new ArrayList<>(data.papers);
            Collections.sort(sortedPapers);

            List<String> sortedSnippets = new ArrayList<>(data.snippets);
            Collections.sort(sortedSnippets);

            Map<String, Object> item = new HashMap<>();
            item.put("concept", label);
            item.put("supportingPapers", sortedPapers);
            item.put("evidenceSnippets", sortedSnippets);
            item.put("count", data.papers.size());
            item.put("strength", consensusStrength(data.papers.size()));
            consensus.add(item);
        }

        consensus.sort((a, b) -> {
            int c1 = (Integer) a.get("count");
            int c2 = (Integer) b.get("count");
            if (c2 != c1) return Integer.compare(c2, c1);
            return ((String) a.get("concept")).compareTo((String) b.get("concept"));
        });

        List<Map<String, Object>> divergence = new ArrayList<>();
        class SideData {
            List<NormalizedFinding> positive = new ArrayList<>();
            List<NormalizedFinding> negative = new ArrayList<>();
        }

        Map<String, SideData> conceptPolarities = new HashMap<>();

        for (NormalizedFinding f : findings) {
            if (f.polarity.equals("neutral")) continue;
            for (String concept : f.concepts) {
                conceptPolarities.putIfAbsent(concept, new SideData());
                SideData side = conceptPolarities.get(concept);
                if (f.polarity.equals("positive")) {
                    side.positive.add(f);
                } else {
                    side.negative.add(f);
                }
            }
        }

        for (Map.Entry<String, SideData> entry : conceptPolarities.entrySet()) {
            String concept = entry.getKey();
            SideData sides = entry.getValue();

            if (sides.positive.isEmpty() || sides.negative.isEmpty()) continue;

            NormalizedFinding posF = sides.positive.get(0);
            NormalizedFinding negF = sides.negative.get(0);

            if (posF.paperTitle.equals(negF.paperTitle)) continue;

            Map<String, Object> item = new HashMap<>();
            item.put("concept", concept);
            item.put("paperATitle", posF.paperTitle);
            item.put("claimA", posF.sentence);
            item.put("paperBTitle", negF.paperTitle);
            item.put("claimB", negF.sentence);
            item.put("reason", "Different findings regarding " + concept + ": one reports positive impact while the other identifies challenges or limitations.");
            divergence.add(item);
        }

        List<Map<String, Object>> nodes = (List<Map<String, Object>>) claimNetwork.getOrDefault("nodes", Collections.emptyList());
        List<Map<String, Object>> edges = (List<Map<String, Object>>) claimNetwork.getOrDefault("edges", Collections.emptyList());

        Map<String, Map<String, Object>> claimNodeMap = nodes.stream().collect(Collectors.toMap(
            n -> (String) n.get("id"),
            n -> n
        ));

        for (Map<String, Object> edge : edges) {
            if (!edge.get("type").equals("contradicts")) continue;
            Map<String, Object> sourceNode = claimNodeMap.get(edge.get("sourceClaimId"));
            Map<String, Object> targetNode = claimNodeMap.get(edge.get("targetClaimId"));
            if (sourceNode == null || targetNode == null) continue;

            List<String> sharedConcepts = (List<String>) edge.get("sharedConcepts");
            String concept = (sharedConcepts != null && !sharedConcepts.isEmpty()) ? sharedConcepts.get(0) : "General Research";

            final String finalConcept = concept;
            boolean alreadyExists = divergence.stream().anyMatch(d ->
                d.get("concept").equals(finalConcept) &&
                d.get("paperATitle").equals(sourceNode.get("paperTitle")) &&
                d.get("paperBTitle").equals(targetNode.get("paperTitle"))
            );
            if (alreadyExists) continue;

            Map<String, Object> item = new HashMap<>();
            item.put("concept", concept);
            item.put("paperATitle", sourceNode.get("paperTitle"));
            item.put("claimA", sourceNode.get("label"));
            item.put("paperBTitle", targetNode.get("paperTitle"));
            item.put("claimB", targetNode.get("label"));
            item.put("reason", "Different datasets and evaluation settings regarding " + concept + ".");
            divergence.add(item);
        }

        Map<String, Object> res = new HashMap<>();
        res.put("consensus", consensus);
        res.put("divergence", divergence);
        return res;
    }
}
