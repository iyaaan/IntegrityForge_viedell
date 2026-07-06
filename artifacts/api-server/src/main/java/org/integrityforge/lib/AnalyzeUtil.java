package org.integrityforge.lib;

import java.util.*;
import java.util.regex.*;

public class AnalyzeUtil {

    private static final String[] AI_PHRASES = {
        "it is worth noting", "it is important to note", "it is essential to", "in conclusion",
        "in summary", "to summarize", "furthermore", "moreover", "in addition", "it is crucial",
        "plays a crucial role", "plays a vital role", "plays an important role", "it is evident",
        "it is clear", "as mentioned", "as previously", "delve into", "dive into", "shed light",
        "in the realm of", "landscape of", "at its core", "at the heart of", "underpins",
        "underscores", "it goes without saying", "needless to say", "it should be noted",
        "it can be argued", "one must consider", "a myriad of", "multifaceted", "nuanced",
        "leverage", "utilize", "facilitate", "demonstrate", "robust", "comprehensive",
        "holistic", "paradigm", "synergy", "streamline", "cutting-edge", "state-of-the-art",
        "best practices"
    };

    private static final String[] CONTRACTIONS = {
        "don't", "doesn't", "didn't", "can't", "couldn't", "won't", "wouldn't",
        "isn't", "aren't", "wasn't", "weren't", "haven't", "hasn't", "hadn't",
        "i'm", "i've", "i'll", "i'd", "you're", "you've", "you'll", "you'd",
        "he's", "she's", "it's", "we're", "we've", "we'll", "we'd", "they're",
        "they've", "they'll", "they'd", "that's", "there's", "here's", "let's",
        "who's", "what's", "how's"
    };

    private static final String[] FIRST_PERSON = {
        "i", "me", "my", "mine", "myself", "we", "us", "our", "ours", "ourselves"
    };

    private static final Pattern[] PASSIVE_PATTERNS = {
        Pattern.compile("\\b(is|are|was|were|be|been|being)\\s+\\w+ed\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(is|are|was|were)\\s+\\w+en\\b", Pattern.CASE_INSENSITIVE)
    };

    private static List<String> sentences(String text) {
        List<String> list = new ArrayList<>();
        // Split by sentences using lookbehind for sentence terminators followed by spaces
        String[] parts = text.split("(?<=[.!?])\\s+");
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private static List<String> words(String text) {
        List<String> list = new ArrayList<>();
        String normalized = text.toLowerCase().replaceAll("[^a-z0-9\\s']", " ");
        String[] parts = normalized.split("\\s+");
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private static double stdDev(List<Integer> nums) {
        if (nums.size() < 2) return 0;
        double sum = 0;
        for (int n : nums) sum += n;
        double mean = sum / nums.size();
        double sumSqDiff = 0;
        for (int n : nums) {
            sumSqDiff += Math.pow(n - mean, 2);
        }
        return Math.sqrt(sumSqDiff / nums.size());
    }

    public static float detectAI(String text) {
        if (text == null || text.trim().length() < 30) return 0.0f;

        String lower = text.toLowerCase();
        List<String> wordList = words(text);
        List<String> sentList = sentences(text);
        int totalWords = wordList.size();
        int totalSentences = sentList.size();

        if (totalWords == 0 || totalSentences == 0) return 0.0f;

        // 1. AI phrase density (weight: 30)
        int phraseHits = 0;
        for (String phrase : AI_PHRASES) {
            // Escape special regex characters in the phrase
            String regex = phrase.replaceAll("\\s+", "\\\\s+");
            Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(lower);
            while (matcher.find()) {
                phraseHits++;
            }
        }
        double phraseDensity = ((double) phraseHits / totalWords) * 100.0;
        double phraseScore = Math.min(30.0, phraseDensity * 30.0);

        // 2. Contraction scarcity (weight: 20)
        int contractionCount = 0;
        for (String c : CONTRACTIONS) {
            Pattern pattern = Pattern.compile("\\b" + Pattern.quote(c) + "\\b", Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                contractionCount++;
            }
        }
        double contractionRate = (double) contractionCount / totalWords;
        double contractionScore = Math.max(0.0, 20.0 - contractionRate * 1000.0);

        // 3. First-person scarcity (weight: 15)
        int fpCount = 0;
        for (String fp : FIRST_PERSON) {
            Pattern pattern = Pattern.compile("\\b" + Pattern.quote(fp) + "\\b", Pattern.CASE_INSENSITIVE);
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                fpCount++;
            }
        }
        double fpRate = (double) fpCount / totalWords;
        double fpScore = Math.max(0.0, 15.0 - fpRate * 500.0);

        // 4. Sentence-length uniformity (weight: 20)
        List<Integer> sentLengths = new ArrayList<>();
        for (String s : sentList) {
            sentLengths.add(words(s).size());
        }
        double sd = stdDev(sentLengths);
        double totalLen = 0;
        for (int l : sentLengths) totalLen += l;
        double avgLen = totalLen / sentLengths.size();
        double cv = avgLen > 0 ? sd / avgLen : 0;
        double uniformityScore = Math.max(0.0, 20.0 - cv * 40.0);

        // 5. Passive voice density (weight: 15)
        int passiveCount = 0;
        for (Pattern pat : PASSIVE_PATTERNS) {
            Matcher matcher = pat.matcher(text);
            while (matcher.find()) {
                passiveCount++;
            }
        }
        double passiveRate = (double) passiveCount / totalSentences;
        double passiveScore = Math.min(15.0, passiveRate * 37.5);

        double raw = phraseScore + contractionScore + fpScore + uniformityScore + passiveScore;
        return (float) Math.min(100.0, Math.max(0.0, raw));
    }

    private static Set<String> buildShingles(String text, int k) {
        String chars = text.toLowerCase().replaceAll("\\s+", " ").trim();
        Set<String> shingles = new HashSet<>();
        for (int i = 0; i <= chars.length() - k; i++) {
            shingles.add(chars.substring(i, i + k));
        }
        return shingles;
    }

    public static float detectPlagiarism(String text, List<String> others) {
        if (text == null || text.trim().length() < 30 || others == null || others.isEmpty()) return 0.0f;

        Set<String> shingles = buildShingles(text, 5);
        double maxSim = 0.0;

        for (String other : others) {
            if (other == null || other.trim().length() < 30) continue;
            Set<String> otherShingles = buildShingles(other, 5);
            
            // Jaccard J(A, B) = |A intersects B| / |A union B|
            int intersection = 0;
            for (String s : shingles) {
                if (otherShingles.contains(s)) {
                    intersection++;
                }
            }
            int union = shingles.size() + otherShingles.size() - intersection;
            double sim = union == 0 ? 0.0 : ((double) intersection / union) * 100.0;
            if (sim > maxSim) {
                maxSim = sim;
            }
        }

        return (float) Math.min(100.0, Math.max(0.0, maxSim));
    }
}
