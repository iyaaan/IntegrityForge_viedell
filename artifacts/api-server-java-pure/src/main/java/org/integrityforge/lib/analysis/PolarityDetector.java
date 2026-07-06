package org.integrityforge.lib.analysis;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class PolarityDetector {

    public static final List<Pattern> POSITIVE_SIGNALS = Arrays.asList(
        Pattern.compile("\\b(improv|increas|enhanc|boost|advanc|support|facilitat|enabl|benefit|help|achiev|outperform|acceler|promot|strengthen)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(effective|efficient|accurate|reliable|robust|promising|successful|superior|better|higher|greater)", Pattern.CASE_INSENSITIVE)
    );

    public static final List<Pattern> NEGATIVE_SIGNALS = Arrays.asList(
        Pattern.compile("\\b(fail|degrad|decreas|worsen|challeng|hinder|limit|restrict|reduc|underperform|insufficien|lack)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(ineffective|unreliable|poor|inferior|worse|lower|weaker)", Pattern.CASE_INSENSITIVE)
    );

    public static String detectPolarity(String sentence) {
        boolean hasPositive = POSITIVE_SIGNALS.stream().anyMatch(p -> p.matcher(sentence).find());
        boolean hasNegative = NEGATIVE_SIGNALS.stream().anyMatch(p -> p.matcher(sentence).find());

        if (hasPositive && !hasNegative) return "positive";
        if (hasNegative && !hasPositive) return "negative";
        return "neutral";
    }
}
