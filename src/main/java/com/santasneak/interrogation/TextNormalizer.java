package com.santasneak.interrogation;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class TextNormalizer {
    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String lower = input.toLowerCase(Locale.ROOT)
                .replace('ё', 'е')
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return lower;
    }

    public static List<String> tokenize(String input) {
        String norm = normalize(input);
        if (norm.isEmpty()) {
            return List.of();
        }
        return Arrays.stream(norm.split(" "))
                .filter(t -> !t.isBlank())
                .collect(Collectors.toList());
    }

    public static Set<String> tokenSet(String input) {
        return new HashSet<>(tokenize(input));
    }

    public static double jaccardSimilarity(String a, String b) {
        Set<String> setA = tokenSet(a);
        Set<String> setB = tokenSet(b);
        if (setA.isEmpty() && setB.isEmpty()) {
            return 1.0;
        }
        if (setA.isEmpty() || setB.isEmpty()) {
            return 0.0;
        }
        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);
        Set<String> union = new HashSet<>(setA);
        union.addAll(setB);
        return (double) intersection.size() / (double) union.size();
    }

    private static final java.util.Map<String, java.util.regex.Pattern> STEM_PATTERNS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public static boolean containsAnyStem(String normalized, String... stems) {
        if (normalized == null || normalized.isEmpty()) {
            return false;
        }
        for (String stem : stems) {
            java.util.regex.Pattern pattern = STEM_PATTERNS.computeIfAbsent(stem, s ->
                    java.util.regex.Pattern.compile("(?<![\\p{L}])" + java.util.regex.Pattern.quote(s)));
            if (pattern.matcher(normalized).find()) {
                return true;
            }
        }
        return false;
    }

    private TextNormalizer() {}
}
