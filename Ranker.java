// File: Ranker.java
// Role: Shared ranking rules so that Direct Scan and Inverted Index ALWAYS
//       order results identically (same sort rule, same tie-breaking).

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class Ranker {

    /**
     * Ranking order:
     *   1. higher Matching Score first;
     *   2. equal score -> title in alphabetical order (ignoring case);
     *   3. still equal -> exact title (so "a" and "A" are ordered consistently);
     *   4. still equal -> the movie's tags as text (only needed for two
     *      different movies that have the same title).
     * This is a TOTAL order, so the final list does not depend on the order
     * in which candidates were collected (dataset order vs. hash order).
     */
    public static final Comparator<Recommendation> ORDER =
            new Comparator<Recommendation>() {

        public int compare(Recommendation a, Recommendation b) {

            int result = Integer.compare(b.getScore(), a.getScore());
            if (result != 0) {
                return result;
            }

            String titleA = a.getMovie().getTitle();
            String titleB = b.getMovie().getTitle();

            result = titleA.compareToIgnoreCase(titleB);
            if (result != 0) {
                return result;
            }

            result = titleA.compareTo(titleB);
            if (result != 0) {
                return result;
            }

            return tagsAsText(a.getMovie()).compareTo(tagsAsText(b.getMovie()));
        }
    };

    private static String tagsAsText(Movie movie) {
        ArrayList<String> sorted =
                new ArrayList<String>(movie.getNormalizedTags());
        Collections.sort(sorted);
        return sorted.toString();
    }

    /** Sorts in place using the shared rule. */
    public static void sort(ArrayList<Recommendation> results) {
        Collections.sort(results, ORDER);
    }

    /**
     * True if two ranked lists are equivalent: same length and, at every
     * position, same title, same tags and same score.
     * (We compare content, not object identity.)
     */
    public static boolean sameResults(List<Recommendation> x,
                                      List<Recommendation> y) {
        if (x == null || y == null || x.size() != y.size()) {
            return false;
        }
        for (int i = 0; i < x.size(); i++) {
            Recommendation a = x.get(i);
            Recommendation b = y.get(i);
            if (a.getScore() != b.getScore()
                    || !a.getMovie().getTitle().equals(b.getMovie().getTitle())
                    || !a.getMovie().getNormalizedTags()
                          .equals(b.getMovie().getNormalizedTags())) {
                return false;
            }
        }
        return true;
    }
}
