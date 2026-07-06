package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class EvolutionTimeline {

    private static int extractYear(Map<String, Object> paper) {
        Object yearObj = paper.get("year");
        if (yearObj != null) {
            int year = (Integer) yearObj;
            if (year >= 1900 && year <= 2100) return year;
        }
        String text = paper.getOrDefault("title", "") + " " +
                      paper.getOrDefault("abstract", "") + " " +
                      paper.getOrDefault("filename", "");
        Matcher m = Pattern.compile("\\b(19\\d{2}|20\\d{2})\\b").matcher(text);
        if (m.find()) {
            int parsed = Integer.parseInt(m.group(1));
            if (parsed >= 1900 && parsed <= 2100) return parsed;
        }
        return 2024;
    }

    private static List<String> extractFindings(String abstractText) {
        List<String> sentences = EvidencePatterns.segmentSentences(abstractText);
        List<String> findings = new ArrayList<>();
        Pattern verbs = Pattern.compile("\\b(we found that|findings show|results show|demonstrates that|indicates that|proves that|conclude that|observe that)\\b", Pattern.CASE_INSENSITIVE);

        for (String sent : sentences) {
            if (verbs.matcher(sent).find()) {
                findings.add(sent);
            }
        }

        if (findings.isEmpty() && sentences.size() > 1) {
            findings.add(sentences.get(1));
        }

        return findings;
    }

    public static List<String> rankCorpusConcepts(List<Map<String, Object>> papers) {
        Map<String, Integer> conceptScores = new HashMap<>();

        for (Map<String, Object> paper : papers) {
            String title = (String) paper.getOrDefault("title", "");
            String abstractText = (String) paper.getOrDefault("abstract", "");

            List<String> titleConcepts = ConceptTaxonomy.extractScientificConceptsFromText(title);
            List<String> abstractConcepts = ConceptTaxonomy.extractScientificConceptsFromText(abstractText);

            Set<String> allConcepts = new HashSet<>();
            allConcepts.addAll(titleConcepts);
            allConcepts.addAll(abstractConcepts);

            String titleLower = title.toLowerCase();
            String abstractLower = abstractText.toLowerCase();

            for (String concept : allConcepts) {
                int score = 0;

                if (titleConcepts.contains(concept)) score += 20;

                ConceptTaxonomy.ConceptDefinition def = ConceptTaxonomy.CONCEPT_TAXONOMY.stream()
                    .filter(c -> c.canonical.equals(concept))
                    .findFirst().orElse(null);

                if (def != null) {
                    int matches = 0;
                    for (String alias : def.aliases) {
                        String escaped = Pattern.quote(alias);
                        Pattern p = Pattern.compile("\\b" + escaped + "\\b", Pattern.CASE_INSENSITIVE);

                        Matcher mTitle = p.matcher(titleLower);
                        while (mTitle.find()) matches++;

                        Matcher mAbstract = p.matcher(abstractLower);
                        while (mAbstract.find()) matches++;
                    }
                    score += matches * 10;
                }

                if (concept.split("\\s+").length >= 2) {
                    score += 15;
                }

                if (concept.matches(".*[A-Z].*")) {
                    score += 15;
                }

                List<String> findingsList = extractFindings(abstractText);
                String findingsStr = String.join(" ", findingsList).toLowerCase();
                if (def != null) {
                    for (String alias : def.aliases) {
                        if (findingsStr.contains(alias)) {
                            score += 15;
                            break;
                        }
                    }
                }

                conceptScores.put(concept, conceptScores.getOrDefault(concept, 0) + score);
            }
        }

        List<Map.Entry<String, Integer>> list = new ArrayList<>(conceptScores.entrySet());
        list.sort((a, b) -> {
            if (!b.getValue().equals(a.getValue())) {
                return Integer.compare(b.getValue(), a.getValue());
            }
            return a.getKey().compareTo(b.getKey());
        });

        return list.stream().map(Map.Entry::getKey).limit(15).collect(Collectors.toList());
    }

    public static List<Map<String, Object>> buildEvolutionTimeline(List<Map<String, Object>> papers) {
        class YearData {
            List<String> paperTitles = new ArrayList<>();
            Set<String> concepts = new HashSet<>();
            Set<String> methodologies = new HashSet<>();
            Set<String> findings = new HashSet<>();
        }

        Map<Integer, YearData> yearMap = new HashMap<>();

        for (Map<String, Object> paper : papers) {
            int year = extractYear(paper);
            yearMap.putIfAbsent(year, new YearData());

            YearData data = yearMap.get(year);
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");

            data.paperTitles.add(title);

            List<String> concepts = ConceptTaxonomy.extractScientificConceptsFromText(title + ". " + abstractText);
            data.concepts.addAll(concepts);

            List<String> methodologies = MethodologyTaxonomy.extractMethodologies(abstractText);
            data.methodologies.addAll(methodologies);

            List<String> findings = extractFindings(abstractText);
            data.findings.addAll(findings);
        }

        List<Map<String, Object>> timeline = new ArrayList<>();
        List<Integer> sortedYears = new ArrayList<>(yearMap.keySet());
        Collections.sort(sortedYears);

        for (int year : sortedYears) {
            YearData data = yearMap.get(year);

            List<String> sortedConcepts = new ArrayList<>(data.concepts);
            Collections.sort(sortedConcepts);

            List<String> sortedMethods = new ArrayList<>(data.methodologies);
            Collections.sort(sortedMethods);

            List<String> sortedFindings = new ArrayList<>(data.findings);
            Collections.sort(sortedFindings);

            Map<String, Object> entry = new HashMap<>();
            entry.put("year", year);
            entry.put("papers", data.paperTitles);
            entry.put("concepts", sortedConcepts);
            entry.put("methodologies", sortedMethods);
            entry.put("findings", sortedFindings);
            timeline.add(entry);
        }

        return timeline;
    }
}
