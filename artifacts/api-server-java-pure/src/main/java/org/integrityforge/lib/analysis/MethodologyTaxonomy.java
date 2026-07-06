package org.integrityforge.lib.analysis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MethodologyTaxonomy {

    public static final List<String> COMMON_METHODOLOGIES = Arrays.asList(
        "Experiment", "Survey", "Systematic Literature Review", "Meta-analysis",
        "Case Study", "Machine Learning", "Deep Learning", "Federated Learning",
        "Reinforcement Learning", "Neural Network", "Random Forest", "Support Vector Machine"
    );

    public static List<String> extractMethodologies(String abstractText) {
        List<String> matched = new ArrayList<>();
        String lower = abstractText.toLowerCase();
        for (String m : COMMON_METHODOLOGIES) {
            if (lower.contains(m.toLowerCase())) {
                matched.add(m);
            }
        }
        return matched;
    }
}
