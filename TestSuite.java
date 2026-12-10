// File: TestSuite.java
// Dependency-free automated test suite (no JUnit needed).
// Run:  java -cp out TestSuite       (exit code 0 = all passed)
//
// Every scenario is run through BOTH algorithms, each result is compared with
// an expected answer, and the two algorithms are compared with each other.
// The "oracle" (reference answer) is written independently inside this file
// with plain loops, so the tests do not simply re-use the code under test.

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

public class TestSuite {

    private static int passed = 0;
    private static int failed = 0;

    // ------------------------------------------------------------ helpers

    private static ArrayList<String> tags(String... t) {
        return new ArrayList<String>(Arrays.asList(t));
    }

    private static Movie movie(String title, String... t) {
        return new Movie(title, tags(t));
    }

    private static ArrayList<Movie> list(Movie... m) {
        return new ArrayList<Movie>(Arrays.asList(m));
    }

    /** "Title:score,Title:score" - compact text form of a ranked list. */
    private static String show(List<Recommendation> r) {
        StringBuilder sb = new StringBuilder();
        for (Recommendation x : r) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(x.getMovie().getTitle()).append(':').append(x.getScore());
        }
        return sb.toString();
    }

    private static void record(String name, boolean ok, String detail) {
        if (ok) {
            passed++;
            System.out.printf("PASS  %-62s%n", name);
        } else {
            failed++;
            System.out.printf("FAIL  %-62s%n        %s%n", name, detail);
        }
    }

    /**
     * Runs a scenario through both algorithms and checks:
     *  (a) Direct Scan result == expected, (b) Inverted Index == expected,
     *  (c) the two results are equivalent.
     */
    private static void scenario(String name, ArrayList<Movie> movies,
                                 ArrayList<String> query, String expected) {
        String d = "", i = "", problem = "";
        boolean ok;
        try {
            ArrayList<Recommendation> rd = new DirectScan(movies).recommend(query);
            ArrayList<Recommendation> ri = new InvertedIndex(movies).recommend(query);
            d = show(rd);
            i = show(ri);
            ok = d.equals(expected) && i.equals(expected)
                    && Ranker.sameResults(rd, ri);
            if (!ok) {
                problem = "expected=[" + expected + "] direct=[" + d
                        + "] inverted=[" + i + "]";
            }
        } catch (Throwable t) {
            ok = false;
            problem = "threw " + t;
        }
        record(name, ok, problem);
    }

    // independent reference implementation (does not use TagHelper)
    private static int oracleScore(List<String> query, Movie m) {
        HashSet<String> q = new HashSet<String>();
        for (String s : query) {
            if (s != null && s.trim().length() > 0) {
                q.add(s.trim().toLowerCase().replaceAll("\\s+", " "));
            }
        }
        HashSet<String> mt = new HashSet<String>();
        for (String s : m.getTags()) {
            if (s != null && s.trim().length() > 0) {
                mt.add(s.trim().toLowerCase().replaceAll("\\s+", " "));
            }
        }
        int c = 0;
        for (String s : q) if (mt.contains(s)) c++;
        return c;
    }

    // -------------------------------------------------------------- tests

    public static void main(String[] args) {

        System.out.println("=== CCS270 Movie Recommendation - Automated Test Suite ===\n");

        ArrayList<Movie> demo = MovieDatabase.getMovies();

        // ---- 1-10: the ten mandatory cases ----------------------------
        System.out.println("--- Mandatory cases ---");

        scenario("01 One matching tag (Romance)", demo, tags("Romance"),
                "About Time:1, Titanic:1");

        scenario("02 Multiple matching tags (Action, Science Fiction)", demo,
                tags("Action", "Science Fiction"),
                "Interstellar:2, 21 Jump Street:1, Inception:1, Jumanji:1,"
                + " Jurassic Park:1, Mission:Impossible:1");

        scenario("03 No matching movies (unknown tag)", demo,
                tags("Horror"), "");

        scenario("04 Empty user input (empty list)", demo, tags(), "");

        scenario("05 Duplicate user tags counted once", demo,
                tags("Action", "action", "ACTION", " Action "),
                "21 Jump Street:1, Inception:1, Interstellar:1, Jumanji:1,"
                + " Mission:Impossible:1");

        scenario("06 Upper/lower case tags", demo,
                tags("cOmEdY", "FAMILY"),
                "Home Alone:2, Yes Day:2, 21 Jump Street:1, About Time:1,"
                + " Tangled:1");

        scenario("07 Leading/trailing spaces", demo,
                tags("   Mystery   ", "\tThriller\t"),
                "Knives Out:2, Inception:1, Mission:Impossible:1, Prisoners:1");

        scenario("08a Invalid tags: null / blank / empty mixed with valid", demo,
                tags(null, "", "   ", "Drama", null),
                "Cast Away:1, Prisoners:1, Titanic:1");

        scenario("08b Invalid tags only (all null/blank)", demo,
                tags(null, "", "  "), "");

        {   // 08c: null list objects must not crash
            String problem = "";
            boolean ok = true;
            try {
                ok = new DirectScan(demo).recommend(null).isEmpty()
                        && new InvertedIndex(demo).recommend(null).isEmpty();
            } catch (Throwable t) { ok = false; problem = "threw " + t; }
            record("08c Null query list", ok, problem);
        }

        scenario("09 Equal scores -> alphabetical tie-break", 
                list(movie("Zeta", "a", "b"), movie("alpha", "a"),
                     movie("Mid", "b"), movie("Beta", "a", "x")),
                tags("a", "b"),
                "Zeta:2, alpha:1, Beta:1, Mid:1");

        scenario("10a Empty movie collection", new ArrayList<Movie>(),
                tags("Action"), "");

        {   // 10b: null movie collection / null movie objects
            String problem = "";
            boolean ok;
            try {
                ArrayList<Movie> withNull = list(null, movie("A", "x"), null);
                ok = new DirectScan(null).recommend(tags("x")).isEmpty()
                        && new InvertedIndex(null).recommend(tags("x")).isEmpty()
                        && show(new DirectScan(withNull).recommend(tags("x"))).equals("A:1")
                        && show(new InvertedIndex(withNull).recommend(tags("x"))).equals("A:1");
            } catch (Throwable t) { ok = false; problem = "threw " + t; }
            record("10b Null movie list / null movie objects", ok, problem);
        }

        // ---- scoring and ranking correctness --------------------------
        System.out.println("\n--- Scoring, ranking and boundary checks ---");

        scenario("11 Project-spec example (A=2, B=1, C excluded)",
                list(movie("Movie A", "Action", "Science Fiction"),
                     movie("Movie B", "Action", "Comedy"),
                     movie("Movie C", "Romance", "Drama")),
                tags("Action", "Science Fiction"),
                "Movie A:2, Movie B:1");

        scenario("12 Query contains every tag a movie has (max score)",
                list(movie("M", "a", "b", "c")), tags("a", "b", "c", "d"),
                "M:3");

        scenario("13 Movie with duplicate tags counts each tag once",
                list(movie("D", "Action", "action", " ACTION ")),
                tags("Action"), "D:1");

        scenario("14 Movie with no tags is excluded",
                list(movie("Empty"), movie("Tagged", "x")), tags("x"),
                "Tagged:1");

        scenario("15 Inner multiple spaces normalized",
                list(movie("SF", "Science   Fiction")),
                tags("science fiction"), "SF:1");

        scenario("16 Query of 1 tag matched by ALL movies (tie everywhere)",
                list(movie("C", "t"), movie("a", "t"), movie("B", "t")),
                tags("t"), "a:1, B:1, C:1");

        scenario("17 Same title, different tags - deterministic order",
                list(movie("Dup", "x", "z"), movie("Dup", "x", "y")),
                tags("x"), "Dup:1, Dup:1");

        {   // 17b: order of the two 'Dup' movies must be identical in both
            ArrayList<Movie> ms = list(movie("Dup", "x", "z"), movie("Dup", "x", "y"));
            boolean ok = Ranker.sameResults(
                    new DirectScan(ms).recommend(tags("x")),
                    new InvertedIndex(ms).recommend(tags("x")));
            record("17b Same-title movies ordered identically by both", ok,
                    "orders differ");
        }

        {   // 18: Movie constructor with null title / null tags
            String problem = "";
            boolean ok;
            try {
                Movie m1 = new Movie(null, null);
                Movie m2 = new Movie("T", tags("a", null, " "));
                ok = m1.getTags().isEmpty() && m1.getNormalizedTags().isEmpty()
                        && m2.getNormalizedTags().size() == 1;
            } catch (Throwable t) { ok = false; problem = "threw " + t; }
            record("18 Movie constructor handles null title / null tags", ok, problem);
        }

        {   // 19: ranking is non-increasing in score for the demo database
            boolean ok = true;
            String problem = "";
            ArrayList<Recommendation> r = new DirectScan(demo)
                    .recommend(tags("Action", "Adventure", "Comedy"));
            for (int k = 1; k < r.size(); k++) {
                if (r.get(k - 1).getScore() < r.get(k).getScore()) {
                    ok = false; problem = "not descending at " + k;
                }
            }
            for (Recommendation x : r) {
                if (x.getScore() <= 0) { ok = false; problem = "zero score present"; }
            }
            record("19 Ranking descending and no zero-score entry", ok, problem);
        }

        {   // 20: index statistics on the 15-movie database
            InvertedIndex ii = new InvertedIndex(demo);
            boolean ok = ii.getNumberOfTags() == 10 && ii.getTotalPostings() == 30;
            record("20 Index statistics (10 tags, 30 postings for 15 movies)", ok,
                    "tags=" + ii.getNumberOfTags() + " postings=" + ii.getTotalPostings());
        }

        {   // 21: Main.parseTags helper
            ArrayList<String> p = Main.parseTags(" a ,, b,   ,c ");
            boolean ok = p.equals(tags("a", "b", "c"))
                    && Main.parseTags("").isEmpty()
                    && Main.parseTags(null).isEmpty()
                    && Main.parseTags(" , , ").isEmpty();
            record("21 Main.parseTags splits/cleans console input", ok, "got " + p);
        }

        {   // 22: scores equal an independently written oracle (demo db)
            boolean ok = true;
            String problem = "";
            String[][] queries = {
                    {"Action"}, {"Comedy", "Family"}, {"Drama", "Romance", "Mystery"},
                    {"Science Fiction", "Adventure", "Fantasy", "Thriller"}};
            for (String[] q : queries) {
                ArrayList<String> qs = tags(q);
                for (Recommendation r : new DirectScan(demo).recommend(qs)) {
                    if (r.getScore() != oracleScore(qs, r.getMovie())) {
                        ok = false; problem = "score mismatch for " + r.getMovie().getTitle();
                    }
                }
                int expectedCount = 0;
                for (Movie m : demo) if (oracleScore(qs, m) > 0) expectedCount++;
                if (new DirectScan(demo).recommend(qs).size() != expectedCount
                        || new InvertedIndex(demo).recommend(qs).size() != expectedCount) {
                    ok = false; problem = "result count mismatch";
                }
            }
            record("22 Scores and result counts match independent oracle", ok, problem);
        }

        {   // 22b: rankCandidates must itself exclude zero-score movies, even
            // when it is handed movies that were NOT pre-filtered by retrieval
            ArrayList<Movie> all = list(movie("Match", "a"), movie("NoMatch", "z"),
                                        movie("NoTags"));
            boolean ok = show(new DirectScan(all).rankCandidates(all, tags("a"))).equals("Match:1")
                    && show(new InvertedIndex(all).rankCandidates(all, tags("a"))).equals("Match:1")
                    && new DirectScan(all).rankCandidates(null, tags("a")).isEmpty()
                    && new InvertedIndex(all).rankCandidates(null, tags("a")).isEmpty();
            record("22b rankCandidates itself excludes zero-score movies", ok, "zero score kept");
        }

        // ---- randomized equivalence -----------------------------------
        System.out.println("\n--- Randomized equivalence (Direct Scan vs Inverted Index) ---");
        {
            Random rnd = new Random(2701);
            String[] pool = {"Action", "comedy", " Drama ", "SCI FI", "Noir", "x", "Y y",
                             "", "   ", null, "Heist", "Western"};
            int trials = 500, bad = 0;
            String problem = "";
            for (int t = 0; t < trials; t++) {
                int n = rnd.nextInt(60);                       // 0..59 movies
                ArrayList<Movie> ms = new ArrayList<Movie>();
                for (int a = 0; a < n; a++) {
                    ArrayList<String> mt = new ArrayList<String>();
                    int k = rnd.nextInt(5);                    // 0..4 tags
                    for (int b = 0; b < k; b++) mt.add(pool[rnd.nextInt(pool.length)]);
                    ms.add(new Movie("T" + rnd.nextInt(20), mt));   // duplicate titles occur
                }
                ArrayList<String> q = new ArrayList<String>();
                int qk = rnd.nextInt(6);
                for (int b = 0; b < qk; b++) q.add(pool[rnd.nextInt(pool.length)]);

                ArrayList<Recommendation> rd = new DirectScan(ms).recommend(q);
                ArrayList<Recommendation> ri = new InvertedIndex(ms).recommend(q);
                boolean same = Ranker.sameResults(rd, ri);
                // independent size check against oracle
                int expected = 0;
                for (Movie m : ms) if (oracleScore(q, m) > 0) expected++;
                if (!same || rd.size() != expected) {
                    bad++;
                    problem = "case " + t + ": direct=" + show(rd) + " inverted=" + show(ri);
                }
            }
            record("23 " + trials + " random datasets/queries: both algorithms identical"
                    + " and size matches oracle", bad == 0, bad + " mismatches; last: " + problem);
        }

        // ---- summary ---------------------------------------------------
        System.out.println("\n==========================================");
        System.out.println("TOTAL checks: " + (passed + failed)
                + "   PASSED: " + passed + "   FAILED: " + failed);
        System.out.println(failed == 0 ? "RESULT: ALL TESTS PASSED" : "RESULT: SOME TESTS FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }
}
