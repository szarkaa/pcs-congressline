package hu.congressline.pcs.service.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Simple, non-scientific finder of workplace names that are probably the same workplace typed in differently
 * (e.g. 'Nemzeti Múzeum', 'A Nemzeti Muzeum', 'Nemzti muzeum'): names are compared after removing accents,
 * case, punctuation, spaces and articles, and count as similar when their edit distance is small compared to their length.
 */
public final class WorkplaceNameSimilarity {

    private static final Set<String> IGNORED_WORDS = Set.of("a", "az", "the", "es", "and", "of");
    private static final int MIN_FUZZY_LENGTH = 5;
    private static final int LENGTH_PER_ALLOWED_EDIT = 6;

    private WorkplaceNameSimilarity() {
    }

    /**
     * Strips accents, case, punctuation, whitespace and articles, e.g. 'A Nemzeti Múzeum, Budapest' -> 'nemzetimuzeumbudapest'.
     */
    public static String normalize(String name) {
        if (name == null) {
            return "";
        }
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return Arrays.stream(plain.split("[^a-z0-9]+"))
            .filter(word -> !word.isEmpty() && !IGNORED_WORDS.contains(word))
            .collect(Collectors.joining());
    }

    /**
     * Whether two already {@link #normalize normalized} names are similar enough to be the same workplace.
     */
    public static boolean isSimilar(String normalizedA, String normalizedB) {
        if (normalizedA.isEmpty() || normalizedB.isEmpty()) {
            return false;
        }
        if (normalizedA.equals(normalizedB)) {
            return true;
        }
        int maxLength = Math.max(normalizedA.length(), normalizedB.length());
        if (Math.min(normalizedA.length(), normalizedB.length()) < MIN_FUZZY_LENGTH) {
            return false;
        }
        int allowedEdits = allowedEdits(maxLength);
        return Math.abs(normalizedA.length() - normalizedB.length()) <= allowedEdits
            && boundedDistance(normalizedA, normalizedB, allowedEdits) <= allowedEdits;
    }

    /**
     * Groups the items whose names are similar to each other (transitively); only groups of at least two items are returned,
     * the largest groups first, the items of a group ordered by name.
     */
    public static <T> List<List<T>> groupSimilar(List<T> items, Function<T, String> nameOf) {
        List<T> sorted = new ArrayList<>(items);
        List<String> keys = new ArrayList<>();
        sorted.sort(Comparator.comparingInt(item -> normalize(nameOf.apply(item)).length()));
        sorted.forEach(item -> keys.add(normalize(nameOf.apply(item))));

        int[] parent = new int[sorted.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
        }
        for (int i = 0; i < sorted.size(); i++) {
            for (int j = i + 1; j < sorted.size(); j++) {
                int lengthB = keys.get(j).length();
                if (lengthB - keys.get(i).length() > allowedEdits(lengthB)) {
                    break; // sorted by length: every later name is even longer
                }
                if (isSimilar(keys.get(i), keys.get(j))) {
                    parent[find(parent, i)] = find(parent, j);
                }
            }
        }

        Map<Integer, List<T>> groups = new LinkedHashMap<>();
        for (int i = 0; i < sorted.size(); i++) {
            groups.computeIfAbsent(find(parent, i), root -> new ArrayList<>()).add(sorted.get(i));
        }
        Comparator<T> byName = Comparator.comparing(item -> String.valueOf(nameOf.apply(item)), String.CASE_INSENSITIVE_ORDER);
        return groups.values().stream()
            .filter(group -> group.size() > 1)
            .map(group -> {
                group.sort(byName);
                return group;
            })
            .sorted(Comparator.<List<T>>comparingInt(List::size).reversed()
                .thenComparing(group -> String.valueOf(nameOf.apply(group.get(0))), String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    private static int allowedEdits(int length) {
        return Math.max(1, length / LENGTH_PER_ALLOWED_EDIT);
    }

    private static int find(int[] parent, int index) {
        int root = index;
        while (parent[root] != root) {
            root = parent[root];
        }
        return root;
    }

    // Levenshtein distance, giving up (returning limit + 1) as soon as it is sure to exceed the limit
    private static int boundedDistance(String a, String b, int limit) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            int rowMin = current[0];
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(Math.min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost);
                rowMin = Math.min(rowMin, current[j]);
            }
            if (rowMin > limit) {
                return limit + 1;
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[b.length()];
    }
}
