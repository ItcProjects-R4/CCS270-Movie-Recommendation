// File: TagHelper.java
// Role: Shared helper used by BOTH algorithms (same normalization, same score).

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class TagHelper {

    /**
     * Normalizes one tag: trim, lower-case, and collapse inner runs of spaces.
     * "  Science   FICTION " -> "science fiction".
     * A null tag becomes "" (an invalid tag, ignored by makeTagSet).
     */
    public static String normalize(String tag) {
        if (tag == null) {
            return "";
        }
        // Locale.ROOT makes the result independent of the computer's language
        return tag.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    /**
     * Builds the set of UNIQUE, NORMALIZED, VALID tags.
     * Null collection, null tags, blank tags and duplicates are all handled:
     * they simply do not appear in the result.
     */
    public static HashSet<String> makeTagSet(Collection<String> tags) {

        HashSet<String> result = new HashSet<String>();

        if (tags == null) {
            return result;
        }

        for (String tag : tags) {
            String clean = normalize(tag);
            if (!clean.isEmpty()) {
                result.add(clean);
            }
        }

        return result;
    }

    /**
     * Count-based Matching Score = size of the intersection of two tag sets
     * = number of unique tags the movie and the query share.
     * We loop over the SMALLER set and test membership in the larger one
     * (HashSet.contains is O(1) on average), so the cost is O(min(a, b)).
     */
    public static int matchingScore(Set<String> a, Set<String> b) {

        if (a == null || b == null) {
            return 0;
        }

        Set<String> small = a;
        Set<String> large = b;
        if (a.size() > b.size()) {
            small = b;
            large = a;
        }

        int common = 0;
        for (String tag : small) {
            if (large.contains(tag)) {
                common++;
            }
        }
        return common;
    }
}
