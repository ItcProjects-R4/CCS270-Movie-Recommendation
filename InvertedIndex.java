// File: InvertedIndex.java
// Role: Student 3 - Hash-based inverted index.
//
// Idea: instead of asking "which tags does each movie have?" for every movie
// at query time, we pre-compute the opposite: "which movies have this tag?".
//   index:  tag (normalized String)  ->  list of movie positions
// A query then only touches the lists of the query tags.

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

public class InvertedIndex {

    private final ArrayList<Movie> movies;

    // tag -> positions (indices) of the movies that contain this tag
    private final HashMap<String, ArrayList<Integer>> index;

    private int totalPostings = 0;   // total number of (tag, movie) entries

    /** Builds the index once. The index is a snapshot of the list. */
    public InvertedIndex(ArrayList<Movie> movies) {

        if (movies == null) {
            this.movies = new ArrayList<Movie>();
        } else {
            this.movies = movies;
        }

        this.index = new HashMap<String, ArrayList<Integer>>();

        buildIndex();
    }

    /**
     * PREPROCESSING - index construction.
     * For every movie and every one of its UNIQUE normalized tags, append the
     * movie's position to that tag's list. Cost: O(N * T) average.
     */
    private void buildIndex() {

        for (int i = 0; i < movies.size(); i++) {

            Movie movie = movies.get(i);

            if (movie == null) {
                continue;
            }

            // normalized set => a movie is added at most once per tag
            for (String tag : movie.getNormalizedTags()) {

                ArrayList<Integer> list = index.get(tag);

                if (list == null) {
                    list = new ArrayList<Integer>();
                    index.put(tag, list);
                }

                list.add(i);
                totalPostings++;
            }
        }
    }

    /**
     * OPERATION 1 - Candidate retrieval.
     * Looks up each query tag in the HashMap (O(1) average) and merges the
     * movie lists. Only movies that have at least one query tag are touched.
     * Cost: O(Q + P) where P = total size of the Q posting lists (P <= N*Q).
     */
    public ArrayList<Movie> retrieveCandidates(ArrayList<String> userTags) {

        ArrayList<Movie> candidates = new ArrayList<Movie>();

        HashSet<String> selectedTags = TagHelper.makeTagSet(userTags);

        // a movie that matches 2 tags appears in 2 lists -> HashSet removes
        // the duplicate so each candidate is added once
        HashSet<Integer> candidatePositions = new HashSet<Integer>();

        for (String tag : selectedTags) {

            ArrayList<Integer> list = index.get(tag);

            if (list != null) {
                candidatePositions.addAll(list);
            }
        }

        for (int position : candidatePositions) {
            candidates.add(movies.get(position));
        }

        return candidates;
    }

    /**
     * OPERATION 2 - Ranking. Uses EXACTLY the same scoring function and the
     * same shared sorting rule as Direct Scan (TagHelper + Ranker).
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

            if (score > 0) {
                results.add(new Recommendation(movie, score));
            }
        }

        Ranker.sort(results);
        return results;
    }

    /** Full pipeline: retrieve, then rank. */
    public ArrayList<Recommendation> recommend(ArrayList<String> userTags) {

        ArrayList<Movie> candidates = retrieveCandidates(userTags);

        return rankCandidates(candidates, userTags);
    }

    // ---- statistics used in the space-complexity discussion ----

    /** Number of distinct tags (= number of keys in the HashMap). */
    public int getNumberOfTags() {
        return index.size();
    }

    /** Total number of (tag -> movie) entries stored in all lists. */
    public int getTotalPostings() {
        return totalPostings;
    }
}
