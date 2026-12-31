package com.contentvault.algorithm;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Scores how alike two titles are, from 0 (nothing in common) to 1 (the same).
 * Used to warn about duplicate ideas.
 */
public final class TitleSimilarity {

    /** Titles scoring at least this much are shown as possible duplicates. */
    public static final double LIKELY_DUPLICATE = 0.6;

    private static final Set<String> COMMON_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "by", "for", "from", "how", "i", "in", "is", "it", "my",
            "of", "on", "or", "our", "that", "the", "this", "to", "we", "what", "when", "why", "with", "you", "your");

    private TitleSimilarity() {
    }

    /** A title prepared for comparison, so the work is done once per title. */
    public record Fingerprint(String text, Set<String> words, Map<String, Integer> letterPairs, int pairCount) {
    }

    public static Fingerprint fingerprint(String title) {
        String text = Normalizer.normalize(title, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "") // Accents
                .toLowerCase(Locale.ROOT)
                .replace("(copy)", " ")
                .replaceAll("[^\\p{L}\\p{N}]+", " ") // Punctuation
                .trim();
        Set<String> words = new HashSet<>();
        for (String word : text.split(" ")) {
            if (!word.isEmpty() && !COMMON_WORDS.contains(word)) {
                // Treat "hook" and "hooks" as the same word.
                boolean plural = word.length() > 3 && word.endsWith("s") && !word.endsWith("ss");
                words.add(plural ? word.substring(0, word.length() - 1) : word);
            }
        }
        Map<String, Integer> pairs = new HashMap<>();
        String letters = text.replace(" ", "");
        for (int i = 0; i < letters.length() - 1; i++) {
            pairs.merge(letters.substring(i, i + 2), 1, Integer::sum);
        }
        return new Fingerprint(text, words, pairs, Math.max(0, letters.length() - 1));
    }

    public static double score(String first, String second) {
        return score(fingerprint(first), fingerprint(second));
    }

    public static double score(Fingerprint a, Fingerprint b) {
        if (a.text().isEmpty() || b.text().isEmpty()) {
            return 0;
        }
        if (a.text().equals(b.text())) {
            return 1;
        }
        int sharedWords = 0;
        for (String word : a.words()) {
            if (b.words().contains(word)) {
                sharedWords++;
            }
        }
        int allWords = a.words().size() + b.words().size() - sharedWords;
        double byWords = allWords == 0 ? 0 : (double) sharedWords / allWords;

        // Dice coefficient: the share of neighbouring letter pairs both titles have.
        int sharedPairs = 0;
        for (Map.Entry<String, Integer> pair : a.letterPairs().entrySet()) {
            sharedPairs += Math.min(pair.getValue(), b.letterPairs().getOrDefault(pair.getKey(), 0));
        }
        int allPairs = a.pairCount() + b.pairCount();
        double bySpelling = allPairs == 0 ? 0 : 2.0 * sharedPairs / allPairs;
        // Similar spelling only counts in full when the titles share a real word.
        return Math.min(0.99, Math.max(byWords, sharedWords > 0 ? bySpelling : bySpelling * 0.6));
    }

    /**
     * Groups titles that look like the same thing and returns their positions.
     * Only titles that share a word are compared, which avoids checking every
     * possible pair.
     */
    public static List<List<Integer>> findGroups(List<String> titles) {
        List<Fingerprint> prints = new ArrayList<>();
        Map<String, List<Integer>> titlesByWord = new HashMap<>();
        int[] group = new int[titles.size()];
        for (int i = 0; i < titles.size(); i++) {
            Fingerprint print = fingerprint(titles.get(i));
            prints.add(print);
            group[i] = i; // Every title starts in a group of its own.
            for (String word : print.words()) {
                titlesByWord.computeIfAbsent(word, key -> new ArrayList<>()).add(i);
            }
        }
        for (List<Integer> sharing : titlesByWord.values()) {
            for (int i = 0; i < sharing.size(); i++) {
                for (int j = i + 1; j < sharing.size(); j++) {
                    int a = sharing.get(i);
                    int b = sharing.get(j);
                    if (rootOf(group, a) != rootOf(group, b) && score(prints.get(a), prints.get(b)) >= LIKELY_DUPLICATE) {
                        group[rootOf(group, b)] = rootOf(group, a); // Join the two groups.
                    }
                }
            }
        }
        Map<Integer, List<Integer>> groups = new LinkedHashMap<>();
        for (int i = 0; i < group.length; i++) {
            groups.computeIfAbsent(rootOf(group, i), key -> new ArrayList<>()).add(i);
        }
        groups.values().removeIf(members -> members.size() < 2);
        return new ArrayList<>(groups.values());
    }

    private static int rootOf(int[] group, int index) {
        while (group[index] != index) {
            index = group[index];
        }
        return index;
    }
}
