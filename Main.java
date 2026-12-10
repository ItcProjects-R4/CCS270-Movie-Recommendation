// File: Main.java
// Role: Student 4 - user interface and integration of all components.
//
// Usage:
//   java Main                          -> interactive (type tags, "exit" to quit)
//   java Main "Action, Science Fiction" -> one query, then exit

import java.util.ArrayList;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        ArrayList<Movie> movies = MovieDatabase.getMovies();

        // Both algorithms receive the SAME movie list.
        DirectScan directScan = new DirectScan(movies);
        InvertedIndex invertedIndex = new InvertedIndex(movies);

        System.out.println("MOVIE RECOMMENDATION SYSTEM");
        System.out.println("Movies loaded: " + movies.size());

        // Non-interactive mode: tags given on the command line
        if (args.length > 0) {
            runQuery(String.join(" ", args), directScan, invertedIndex);
            return;
        }

        System.out.println("Available tags:");
        System.out.println("Action, Adventure, Comedy, Drama, Family,");
        System.out.println("Fantasy, Mystery, Romance, Science Fiction, Thriller");

        Scanner input = new Scanner(System.in);

        while (true) {
            System.out.println();
            System.out.println("Enter your preferred tags separated by commas"
                    + " (or type exit):");

            if (!input.hasNextLine()) {
                break;                       // end of input (e.g. piped file)
            }

            String line = input.nextLine();

            if (line.trim().equalsIgnoreCase("exit")) {
                break;
            }

            runQuery(line, directScan, invertedIndex);
        }

        input.close();
    }

    /** Parses one line of input, runs both algorithms and compares them. */
    public static void runQuery(String line,
                                DirectScan directScan,
                                InvertedIndex invertedIndex) {

        ArrayList<String> userTags = parseTags(line);

        if (userTags.isEmpty()) {
            System.out.println("Please enter at least one tag.");
            return;
        }

        System.out.println("Search tags: "
                + new java.util.TreeSet<String>(TagHelper.makeTagSet(userTags)));

        // Single-run timing (includes JVM warm-up; for a real measurement
        // see PerformanceTest).
        long t1 = System.nanoTime();
        ArrayList<Recommendation> direct = directScan.recommend(userTags);
        long t2 = System.nanoTime();
        ArrayList<Recommendation> inverted = invertedIndex.recommend(userTags);
        long t3 = System.nanoTime();

        System.out.println("\n--- Direct Scan Results ---");
        printResults(direct);

        System.out.println("\n--- Inverted Index Results ---");
        printResults(inverted);

        System.out.println("\nBoth algorithms return identical ranked results: "
                + (Ranker.sameResults(direct, inverted) ? "YES" : "NO"));
        System.out.printf("Single-run time (not a benchmark): Direct Scan = %d ns,"
                + " Inverted Index = %d ns%n", t2 - t1, t3 - t2);
    }

    /** Splits "a, b ,c" into ["a","b","c"], dropping empty pieces. */
    public static ArrayList<String> parseTags(String line) {

        ArrayList<String> userTags = new ArrayList<String>();

        if (line == null) {
            return userTags;
        }

        String[] enteredTags = line.split(",");

        for (String tag : enteredTags) {
            if (!tag.trim().isEmpty()) {
                userTags.add(tag.trim());
            }
        }

        return userTags;
    }

    public static void printResults(ArrayList<Recommendation> results) {

        if (results.isEmpty()) {
            System.out.println("No matching movies found.");
            return;
        }

        int rank = 1;
        for (Recommendation result : results) {
            System.out.printf("%2d. %-20s Matching Score: %d%n",
                    rank++,
                    result.getMovie().getTitle(),
                    result.getScore());
        }
    }
}
