package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class PaperContributionExtractor {

    private static String extractObjective(String title, String abstractText) {
        String text = title + ". " + abstractText;
        String[] sentences = text.split("[.!?]\\s+");

        List<Pattern> goalPatterns = Arrays.asList(
            Pattern.compile("aims to", Pattern.CASE_INSENSITIVE),
            Pattern.compile("focuses on", Pattern.CASE_INSENSITIVE),
            Pattern.compile("investigates", Pattern.CASE_INSENSITIVE),
            Pattern.compile("examines", Pattern.CASE_INSENSITIVE),
            Pattern.compile("presents a", Pattern.CASE_INSENSITIVE),
            Pattern.compile("evaluates", Pattern.CASE_INSENSITIVE),
            Pattern.compile("analyzes", Pattern.CASE_INSENSITIVE),
            Pattern.compile("explores", Pattern.CASE_INSENSITIVE),
            Pattern.compile("purpose of this", Pattern.CASE_INSENSITIVE),
            Pattern.compile("this paper study", Pattern.CASE_INSENSITIVE)
        );

        for (String s : sentences) {
            if (goalPatterns.stream().anyMatch(p -> p.matcher(s).find())) {
                return s.trim();
            }
        }

        return sentences.length > 0 && !sentences[0].isEmpty() ? sentences[0].trim() : "Examine topic of " + title;
    }

    private static List<String> extractContributions(String abstractText) {
        String[] sentences = abstractText.split("[.!?]\\s+");
        List<Pattern> patterns = Arrays.asList(
            Pattern.compile("we propose", Pattern.CASE_INSENSITIVE),
            Pattern.compile("we introduce", Pattern.CASE_INSENSITIVE),
            Pattern.compile("we present", Pattern.CASE_INSENSITIVE),
            Pattern.compile("novel", Pattern.CASE_INSENSITIVE),
            Pattern.compile("contribution", Pattern.CASE_INSENSITIVE),
            Pattern.compile("framework", Pattern.CASE_INSENSITIVE),
            Pattern.compile("develop a", Pattern.CASE_INSENSITIVE),
            Pattern.compile("design", Pattern.CASE_INSENSITIVE)
        );

        List<String> found = new ArrayList<>();
        for (String s : sentences) {
            if (patterns.stream().anyMatch(p -> p.matcher(s).find())) {
                found.add(s.trim());
            }
        }

        if (found.isEmpty()) {
            found.add("Provides a descriptive analysis and evaluation of the main study variables.");
        }
        return found;
    }

    private static String extractMethodology(String abstractText) {
        String[] sentences = abstractText.split("[.!?]\\s+");
        List<Pattern> patterns = Arrays.asList(
            Pattern.compile("survey", Pattern.CASE_INSENSITIVE),
            Pattern.compile("experiment", Pattern.CASE_INSENSITIVE),
            Pattern.compile("interview", Pattern.CASE_INSENSITIVE),
            Pattern.compile("focus group", Pattern.CASE_INSENSITIVE),
            Pattern.compile("case study", Pattern.CASE_INSENSITIVE),
            Pattern.compile("empirical", Pattern.CASE_INSENSITIVE),
            Pattern.compile("longitudinal", Pattern.CASE_INSENSITIVE),
            Pattern.compile("regression", Pattern.CASE_INSENSITIVE),
            Pattern.compile("methodology", Pattern.CASE_INSENSITIVE),
            Pattern.compile("mixed-method", Pattern.CASE_INSENSITIVE),
            Pattern.compile("using a", Pattern.CASE_INSENSITIVE),
            Pattern.compile("model", Pattern.CASE_INSENSITIVE)
        );

        for (String s : sentences) {
            if (patterns.stream().anyMatch(p -> p.matcher(s).find())) {
                return s.trim();
            }
        }
        return "Conceptual review and qualitative literature analysis.";
    }

    private static String extractFindings(String abstractText) {
        String[] sentences = abstractText.split("[.!?]\\s+");
        List<Pattern> patterns = Arrays.asList(
            Pattern.compile("results", Pattern.CASE_INSENSITIVE),
            Pattern.compile("findings", Pattern.CASE_INSENSITIVE),
            Pattern.compile("show that", Pattern.CASE_INSENSITIVE),
            Pattern.compile("indicate that", Pattern.CASE_INSENSITIVE),
            Pattern.compile("demonstrates", Pattern.CASE_INSENSITIVE),
            Pattern.compile("reveals", Pattern.CASE_INSENSITIVE),
            Pattern.compile("found to", Pattern.CASE_INSENSITIVE),
            Pattern.compile("conclude", Pattern.CASE_INSENSITIVE)
        );

        for (String s : sentences) {
            if (patterns.stream().anyMatch(p -> p.matcher(s).find())) {
                return s.trim();
            }
        }
        return "Identifies core qualitative patterns and structures within the studied domain.";
    }

    private static List<String> extractExplicitLimitations(String abstractText) {
        String[] sentences = abstractText.split("[.!?]\\s+");
        List<Pattern> patterns = Arrays.asList(
            Pattern.compile("limitation", Pattern.CASE_INSENSITIVE),
            Pattern.compile("restricted", Pattern.CASE_INSENSITIVE),
            Pattern.compile("future research should", Pattern.CASE_INSENSITIVE),
            Pattern.compile("limit", Pattern.CASE_INSENSITIVE),
            Pattern.compile("not address", Pattern.CASE_INSENSITIVE),
            Pattern.compile("excluding", Pattern.CASE_INSENSITIVE),
            Pattern.compile("fails to", Pattern.CASE_INSENSITIVE),
            Pattern.compile("future work", Pattern.CASE_INSENSITIVE)
        );

        List<String> found = new ArrayList<>();
        for (String s : sentences) {
            if (patterns.stream().anyMatch(p -> p.matcher(s).find())) {
                found.add(s.trim());
            }
        }
        return found;
    }

    private static List<String> inferImplicitLimitations(String title, String abstractText, List<String> explicit) {
        String t = (title + " " + abstractText).toLowerCase();
        List<String> inferred = new ArrayList<>();

        List<String> geoKeywords = Arrays.asList("indonesian", "jakarta", "urban", "local school", "university student", "malaysian", "regional", "single city");
        if (geoKeywords.stream().anyMatch(t::contains)) {
            inferred.add("Geographically restricted scope which limits generalizability to international or diverse regional contexts.");
        }

        if (t.contains("student") || t.contains("school") || t.contains("classroom")) {
            inferred.add("Population sample bias focusing predominantly on student demographics rather than general public cohorts.");
        }

        if (t.contains("survey") || t.contains("questionnaire")) {
            inferred.add("Relies on self-reported survey data, introducing potential social desirability and recall biases.");
        }

        if (!t.contains("longitudinal") && (t.contains("survey") || t.contains("cross-sectional") || t.contains("study"))) {
            inferred.add("Cross-sectional timeline limits the ability to establish long-term causal relationships.");
        }

        if (inferred.isEmpty() && explicit.isEmpty()) {
            inferred.add("Restricted to small-scale evaluation constraints without cross-disciplinary validation.");
        }

        return inferred;
    }

    public static List<Map<String, Object>> extractPaperContributions(List<Map<String, Object>> papers) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Map<String, Object> paper : papers) {
            String paperId = (String) paper.get("id");
            String title = (String) paper.get("title");
            String abstractText = (String) paper.get("abstract");

            String objective = extractObjective(title, abstractText);
            List<String> contributions = extractContributions(abstractText);
            String methodology = extractMethodology(abstractText);
            String findings = extractFindings(abstractText);
            List<String> explicit = extractExplicitLimitations(abstractText);
            List<String> implicit = inferImplicitLimitations(title, abstractText, explicit);

            Map<String, Object> res = new HashMap<>();
            res.put("paperId", paperId);
            res.put("paperTitle", title);
            res.put("objective", objective);
            res.put("contributions", contributions);
            res.put("methodology", methodology);
            res.put("findings", findings);
            res.put("explicitLimitations", explicit);
            res.put("implicitLimitations", implicit);
            list.add(res);
        }
        return list;
    }
}
