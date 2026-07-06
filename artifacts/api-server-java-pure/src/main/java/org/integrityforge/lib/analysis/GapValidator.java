package org.integrityforge.lib.analysis;

import java.util.*;
import java.util.stream.Collectors;

public class GapValidator {

    public static class ValidationResult {
        public boolean passed;
        public String dimensionId;
        public List<String> notes = new ArrayList<>();
    }

    public static ValidationResult validateGap(
        Map<String, Object> gap,
        List<Map<String, Object>> papers,
        List<Map<String, Object>> domains,
        List<Map<String, Object>> contributions
    ) {
        ValidationResult result = new ValidationResult();
        result.dimensionId = (String) gap.get("dimensionId");
        result.passed = true;

        List<String> notes = result.notes;

        String primaryDomainKey = !domains.isEmpty() ? (String) domains.get(0).get("domainKey") : null;
        Map<String, Object> domainsConfig = DomainRules.getDomains();
        Map<String, Object> rule = primaryDomainKey != null ? (Map<String, Object>) domainsConfig.get(primaryDomainKey) : null;

        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> p : papers) {
            sb.append(p.getOrDefault("title", "")).append(" ").append(p.getOrDefault("abstract", "")).append(" ");
        }
        String fullText = sb.toString().toLowerCase();

        // 1. Domain Consistency
        List<String> detectedKeys = domains.stream().map(d -> (String) d.get("domainKey")).collect(Collectors.toList());
        String gapDomainKey = (String) gap.get("domainKey");
        if (!detectedKeys.contains(gapDomainKey)) {
            notes.add("FAIL [Domain Consistency]: Gap domain '" + gapDomainKey + "' does not match any detected domain (" + String.join(", ", detectedKeys) + ").");
            result.passed = false;
        } else {
            notes.add("PASS [Domain Consistency]: Gap aligns with detected domain '" + gapDomainKey + "'.");
        }

        // 2. Evidence Backing
        Map<String, Object> evidence = (Map<String, Object>) gap.get("evidence");
        boolean hasEvidence = false;
        if (evidence != null) {
            List<?> limitations = (List<?>) evidence.get("limitations");
            List<?> contribs = (List<?>) evidence.get("contributions");
            List<?> traces = (List<?>) evidence.get("traces");
            hasEvidence = (limitations != null && !limitations.isEmpty()) ||
                          (contribs != null && !contribs.isEmpty()) ||
                          (traces != null && !traces.isEmpty());
        }

        if (!hasEvidence) {
            notes.add("FAIL [Evidence Backing]: Gap \"" + gap.get("title") + "\" has no paper-level citation. Generated gaps must be evidence-backed.");
            result.passed = false;
        } else {
            List<?> papersCited = (List<?>) (evidence != null ? evidence.get("papers") : null);
            int citeCount = papersCited != null ? papersCited.size() : 0;
            notes.add("PASS [Evidence Backing]: Gap is supported by " + citeCount + " paper(s).");
        }

        // 3. Concept Leakage
        if (rule != null) {
            String gapText = (((String) gap.get("title")) + " " +
                              ((String) gap.get("description")) + " " +
                              String.join(" ", (List<String>) gap.get("questions"))).toLowerCase();

            List<String> forbiddenInGaps = (List<String>) rule.getOrDefault("forbiddenInGaps", new ArrayList<>());
            List<String> violations = forbiddenInGaps.stream()
                .filter(fc -> gapText.contains(fc.toLowerCase()))
                .collect(Collectors.toList());

            if (!violations.isEmpty()) {
                notes.add("FAIL [Concept Leakage]: Gap introduces forbidden concepts (" + String.join(", ", violations) + ") not consistent with " + rule.get("displayName") + ".");
                result.passed = false;
            } else {
                notes.add("PASS [Concept Leakage]: No forbidden out-of-discipline concepts detected.");
            }
        }

        // 4. Coverage Overlap
        String findingsText = contributions.stream()
            .map(c -> ((String) c.get("methodology")) + " " + ((String) c.get("findings")))
            .collect(Collectors.joining(" "))
            .toLowerCase();

        Map<String, Object> dimRule = null;
        if (rule != null) {
            Map<String, Object> subdomains = (Map<String, Object>) rule.get("subdomains");
            if (subdomains != null) {
                for (Object subObj : subdomains.values()) {
                    Map<String, Object> sub = (Map<String, Object>) subObj;
                    List<Map<String, Object>> gapDimensions = (List<Map<String, Object>>) sub.get("gapDimensions");
                    if (gapDimensions != null) {
                        for (Map<String, Object> d : gapDimensions) {
                            if (d.get("id").equals(gap.get("dimensionId"))) {
                                dimRule = d;
                                break;
                            }
                        }
                    }
                    if (dimRule != null) break;
                }
            }
        }

        if (dimRule != null) {
            List<String> triggerIfAbsent = (List<String>) dimRule.get("triggerIfAbsent");
            List<String> coverageHits = triggerIfAbsent.stream()
                .filter(kw -> findingsText.contains(kw.toLowerCase()))
                .collect(Collectors.toList());

            if (coverageHits.size() >= 2) {
                notes.add("FAIL [Coverage Overlap]: Gap dimension \"" + gap.get("title") + "\" appears already discussed in findings: (" + String.join(", ", coverageHits) + ").");
                result.passed = false;
            } else {
                notes.add("PASS [Coverage Overlap]: Gap dimensions verified as unaddressed in current findings.");
            }
        }

        // 5. Semantic Coherence
        if (rule != null) {
            String gapText = (((String) gap.get("title")) + " " +
                              ((String) gap.get("description")) + " " +
                              String.join(" ", (List<String>) gap.get("questions"))).toLowerCase();

            List<String> expectedActors = (List<String>) rule.getOrDefault("expectedActors", new ArrayList<>());
            List<String> mentionedActors = expectedActors.stream()
                .filter(a -> gapText.contains(a.toLowerCase()))
                .collect(Collectors.toList());

            if (!mentionedActors.isEmpty()) {
                List<String> allOtherConcepts = new ArrayList<>();
                for (Map.Entry<String, Object> entry : domainsConfig.entrySet()) {
                    if (!entry.getKey().equals(gapDomainKey)) {
                        Map<String, Object> otherRule = (Map<String, Object>) entry.getValue();
                        List<String> expectedConcepts = (List<String>) otherRule.getOrDefault("expectedConcepts", new ArrayList<>());
                        allOtherConcepts.addAll(expectedConcepts);
                    }
                }

                List<String> conflictingConcepts = allOtherConcepts.stream()
                    .filter(c -> gapText.contains(c.toLowerCase()) && !fullText.contains(c.toLowerCase()))
                    .collect(Collectors.toList());

                if (!conflictingConcepts.isEmpty()) {
                    notes.add("FAIL [Semantic Coherence]: Gap combines domain actors (" + String.join(", ", mentionedActors) + ") with unrelated cross-domain concepts (" + String.join(", ", conflictingConcepts) + ") not in source text.");
                    result.passed = false;
                } else {
                    notes.add("PASS [Semantic Coherence]: Domain actors (" + String.join(", ", mentionedActors) + ") are consistent with generated concepts.");
                }
            } else {
                notes.add("PASS [Semantic Coherence]: No domain-actor mismatch detected.");
            }
        }

        return result;
    }

    public static Map<String, Object> filterValidGaps(
        List<Map<String, Object>> gaps,
        List<Map<String, Object>> papers,
        List<Map<String, Object>> domains,
        List<Map<String, Object>> contributions
    ) {
        List<Map<String, Object>> validGaps = new ArrayList<>();
        List<String> allNotes = new ArrayList<>();

        for (Map<String, Object> gap : gaps) {
            ValidationResult res = validateGap(gap, papers, domains, contributions);
            Map<String, Object> valMap = new HashMap<>();
            valMap.put("passed", res.passed);
            valMap.put("notes", res.notes);
            gap.put("validation", valMap);

            for (String n : res.notes) {
                allNotes.add("[" + gap.get("title") + "] " + n);
            }

            if (res.passed) {
                validGaps.add(gap);
            }
        }

        if (validGaps.isEmpty() && !gaps.isEmpty()) {
            allNotes.add("NOTE [All Gaps Rejected]: All candidate gaps failed strict validation. Returning empty — the uploaded literature does not provide sufficient evidence to generate valid research gaps for this corpus.");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("gaps", validGaps);
        result.put("allNotes", allNotes);
        return result;
    }
}
