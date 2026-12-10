// File: DirectScan.java
// Role: Student 2 - Direct Scan (exhaustive / sequential search).
//
// IMPORTANT: this class deliberately uses NO HashMap and NO inverted index.
// Every query walks through the WHOLE movie list, one movie after another.

import java.util.ArrayList;
import java.util.HashSet;

public class DirectScan {

    private final ArrayList<Movie> movies;

    /** Receives the movie list from Student 1 (null is treated as empty). */
    public DirectScan(ArrayList<Movie> movies) {
        if (movies == null) {
            this.movies = new ArrayList<Movie>();
        } else {
            this.movies = movies;
        }
    }

    /**
     * OPERATION 1 - Candidate retrieval.
     * Scans ALL movies sequentially and keeps every movie that shares at
     * least one tag with the user's search tags.
     * Cost: N movies x (at most Q hash look-ups each) -> O(N * Q) worst case.
     */
    public ArrayList<Movie> retrieveCandidates(ArrayList<String> userTags) {

        ArrayList<Movie> candidates = new ArrayList<Movie>();

        // Clean the query once: trimmed, lower-case, unique, no null/blank.
        HashSet<String> selectedTags = TagHelper.makeTagSet(userTags);

        if (selectedTags.isEmpty()) {
            return candidates;              // nothing valid to search for
        }

        for (Movie movie : movies) {        // sequential scan of every movie

            if (movie == null) {
                continue;                   // ignore invalid movie objects
            }

            for (String tag : selectedTags) {
                if (movie.getNormalizedTags().contains(tag)) {
                    candidates.add(movie);  // shares at least one tag
                    break;                  // no need to test remaining tags
                }
            }
        }

        return candidates;
    }

    /**
     * OPERATION 2 - Ranking.
     * Computes the count-based Matching Score of each candidate, drops
     * movies whose score is 0, and sorts by descending score using the
     * shared rule in Ranker (ties -> alphabetical title).
     * Cost: O(K * min(Q,T)) for scoring + O(K log K) for sorting.
     */
    public ArrayList<Recommendation> rankCandidates(
            ArrayList<Movie> candidates,
            ArrayList<String> userTags) {

        ArrayList<Recommendation> results = new ArrayList<Recommendation>();

        if (candidates == null) {
            return results;
        }

        HashSet<String> selectedTags = TagHelper.makeTagSet(userTags);

        for (Movie movie : candidates) {

            if (movie == null) {
                continue;
            }

            int score = TagHelper.matchingScore(
                    selectedTags, movie.getNormalizedTags());

            if (score > 0) {                // exclude zero-score movies
                results.add(new Recommendation(movie, score));
            }
        }

        Ranker.sort(results);               // score desc, then title A-Z
        return results;
    }

    /** Full pipeline: retrieve, then rank. */
    public ArrayList<Recommendation> recommend(ArrayList<String> userTags) {

        ArrayList<Movie> candidates = retrieveCandidates(userTags);

        return rankCandidates(candidates, userTags);
    }
}
