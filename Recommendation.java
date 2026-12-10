// File: Recommendation.java
// Role: Student 1. Score changed from double (cosine) to int (count-based).

/**
 * One result row: a movie and its Matching Score.
 * Matching Score = number of UNIQUE tags shared between the movie and the
 * user's search tags (an int between 1 and the number of query tags).
 */
public class Recommendation {

    private final Movie movie;
    private final int score;

    public Recommendation(Movie movie, int score) {
        this.movie = movie;
        this.score = score;
    }

    public Movie getMovie() {
        return movie;
    }

    public int getScore() {
        return score;
    }
}
