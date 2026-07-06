package org.integrityforge.lib.analysis;

import java.util.*;

public class DuplicateDetector {

    private static double calculateOverlap(String str1, String str2) {
        String[] w1 = str1.toLowerCase().split("\\s+");
        String[] w2 = str2.toLowerCase().split("\\s+");

        Set<String> words1 = new HashSet<>();
        for (String w : w1) if (w.length() > 3) words1.add(w);

        Set<String> words2 = new HashSet<>();
        for (String w : w2) if (w.length() > 3) words2.add(w);

        if (words1.isEmpty() || words2.isEmpty()) return 0;

        int intersectCount = 0;
        for (String w : words1) {
            if (words2.contains(w)) {
                intersectCount++;
            }
        }

        return (double) intersectCount / Math.min(words1.size(), words2.size());
    }

    public static List<Map<String, Object>> mergeDuplicateGaps(List<Map<String, Object>> gaps) {
        List<Map<String, Object>> merged = new ArrayList<>();

        for (Map<String, Object> gap : gaps) {
            int duplicateIdx = -1;
            for (int i = 0; i < merged.size(); i++) {
                Map<String, Object> m = merged.get(i);
                boolean sameDim = Objects.equals(m.get("dimensionId"), gap.get("dimensionId"));
                boolean sameTitle = ((String) m.get("title")).equalsIgnoreCase((String) gap.get("title"));
                boolean overlap = calculateOverlap((String) m.get("title"), (String) gap.get("title")) >= 0.7;

                if (sameDim || sameTitle || overlap) {
                    duplicateIdx = i;
                    break;
                }
            }

            if (duplicateIdx != -1) {
                Map<String, Object> existing = merged.get(duplicateIdx);

                Set<String> mergedPapers = new LinkedHashSet<>();
                if (existing.get("papers") != null) mergedPapers.addAll((List<String>) existing.get("papers"));
                if (gap.get("papers") != null) mergedPapers.addAll((List<String>) gap.get("papers"));

                Set<String> mergedQuestions = new LinkedHashSet<>();
                if (existing.get("questions") != null) mergedQuestions.addAll((List<String>) existing.get("questions"));
                if (gap.get("questions") != null) mergedQuestions.addAll((List<String>) gap.get("questions"));

                Set<String> mergedCategories = new LinkedHashSet<>();
                if (existing.get("categories") != null) mergedCategories.addAll((List<String>) existing.get("categories"));
                if (gap.get("categories") != null) mergedCategories.addAll((List<String>) gap.get("categories"));

                Map<String, Object> exEv = (Map<String, Object>) existing.get("evidence");
                Map<String, Object> gapEv = (Map<String, Object>) gap.get("evidence");
                Map<String, Object> mergedEvidence = exEv;

                if (exEv != null && gapEv != null) {
                    mergedEvidence = new HashMap<>();
                    Set<String> evPapers = new LinkedHashSet<>();
                    evPapers.addAll((List<String>) exEv.getOrDefault("papers", Collections.emptyList()));
                    evPapers.addAll((List<String>) gapEv.getOrDefault("papers", Collections.emptyList()));

                    Set<String> evTopics = new LinkedHashSet<>();
                    evTopics.addAll((List<String>) exEv.getOrDefault("topics", Collections.emptyList()));
                    evTopics.addAll((List<String>) gapEv.getOrDefault("topics", Collections.emptyList()));

                    Set<String> evContribs = new LinkedHashSet<>();
                    evContribs.addAll((List<String>) exEv.getOrDefault("contributions", Collections.emptyList()));
                    evContribs.addAll((List<String>) gapEv.getOrDefault("contributions", Collections.emptyList()));

                    Set<String> evLimits = new LinkedHashSet<>();
                    evLimits.addAll((List<String>) exEv.getOrDefault("limitations", Collections.emptyList()));
                    evLimits.addAll((List<String>) gapEv.getOrDefault("limitations", Collections.emptyList()));

                    mergedEvidence.put("papers", new ArrayList<>(evPapers));
                    mergedEvidence.put("topics", new ArrayList<>(evTopics));
                    mergedEvidence.put("contributions", new ArrayList<>(evContribs));
                    mergedEvidence.put("limitations", new ArrayList<>(evLimits));
                    mergedEvidence.put("reason", exEv.get("reason") + " Additionally, " + gapEv.get("reason"));
                }

                int c1 = existing.get("confidence") != null ? (Integer) existing.get("confidence") : 75;
                int c2 = gap.get("confidence") != null ? (Integer) gap.get("confidence") : 75;
                int mergedConfidence = (int) Math.round((double) (c1 + c2) / 2);

                existing.put("papers", new ArrayList<>(mergedPapers));
                existing.put("questions", new ArrayList<>(mergedQuestions));
                existing.put("categories", new ArrayList<>(mergedCategories));
                existing.put("evidence", mergedEvidence);
                existing.put("confidence", mergedConfidence);
            } else {
                merged.add(new HashMap<>(gap));
            }
        }

        return merged;
    }
}
