// File: PerformanceTest.java
// Role: Student 4 - empirical evaluation (benchmark harness).
//
// Run:  java -cp out PerformanceTest [outputFolder]      (default: benchmarks)
//
// WHAT IS MEASURED (all with System.nanoTime(), nothing printed inside timers)
//   retrieval   : retrieveCandidates(query)       - Direct Scan vs Inverted Index
//   ranking     : rankCandidates(candidates,query) - same candidate list for both
//   end_to_end  : recommend(query) = retrieval + ranking
//   index_build : new InvertedIndex(movies)  (preprocessing, reported SEPARATELY;
//                 it is NOT included in any query timing above)
//
// INPUT SIZE n = number of movies in the collection.
// FAIRNESS: same generated movie list, same query tags, same candidate list for
//   ranking, JIT warm-up before timing, algorithm order randomized per trial.
// TRIALS: 5 trials per (size, scenario, operation, algorithm). One trial = the
//   AVERAGE time of 'reps' consecutive calls (reported in ns per call), because
//   a single call on small inputs is too short for nanoTime to measure reliably.

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.function.IntSupplier;

public class PerformanceTest {

    private static final int TRIALS = 5;                       // required minimum
    private static final int[] SIZES = {100, 500, 1000, 5000, 10000, 50000};

    private static final String[] GENRES = {
            "Action", "Adventure", "Comedy", "Drama", "Family",
            "Fantasy", "Mystery", "Romance", "Science Fiction", "Thriller"
    };

    // 30 less-common tags: each appears in ~1.7% of the movies
    private static final String[] NICHE = {
            "Noir", "Heist", "Western", "Musical", "War", "Biography", "Sport",
            "Horror", "Crime", "Documentary", "Animation", "Superhero", "Zombie",
            "Vampire", "Spy", "Courtroom", "Disaster", "Road Trip",
            "Coming Of Age", "Time Travel", "Space Opera", "Cyberpunk",
            "Post Apocalyptic", "Found Footage", "Mockumentary", "Slasher",
            "Martial Arts", "Pirate", "Survival", "Satire"
    };

    private static final String[] SCENARIO_NAMES = {"broad", "selective"};
    private static final ArrayList<ArrayList<String>> SCENARIO_QUERIES =
            new ArrayList<ArrayList<String>>();
    static {
        // broad: three very common genre tags -> a large share of movies match
        SCENARIO_QUERIES.add(new ArrayList<String>(
                Arrays.asList("Action", "Comedy", "Adventure")));
        // selective: three rare tags -> only a small share of movies match
        SCENARIO_QUERIES.add(new ArrayList<String>(
                Arrays.asList("Cyberpunk", "Heist", "Mockumentary")));
    }

    private static long sink = 0;    // consumes results so the JIT cannot skip the work

    public static void main(String[] args) throws IOException {

        String outDir = (args.length > 0) ? args[0] : "benchmarks";
        new File(outDir).mkdirs();

        PrintWriter raw = new PrintWriter(new FileWriter(outDir + "/raw_results.csv"));
        PrintWriter summary = new PrintWriter(new FileWriter(outDir + "/summary_results.csv"));
        PrintWriter stats = new PrintWriter(new FileWriter(outDir + "/index_stats.csv"));
        PrintWriter env = new PrintWriter(new FileWriter(outDir + "/environment.txt"));

        raw.println("size,scenario,operation,algorithm,trial,reps,ns_per_call,candidates_K,result_size");
        summary.println("size,scenario,operation,algorithm,trials,mean_ns,min_ns,max_ns,stdev_ns,mean_us,candidates_K");
        stats.println("size,avg_tags_per_movie,distinct_tags,total_postings");

        writeEnvironment(env);

        Random orderRandom = new Random(12345);     // randomizes algorithm order

        System.out.println("Global JIT warm-up ...");
        globalWarmUp();

        for (int size : SIZES) {

            ArrayList<Movie> movies = generateMovies(size);
            DirectScan direct = new DirectScan(movies);
            InvertedIndex inverted = new InvertedIndex(movies);

            // ---- preprocessing: index construction, measured separately ----
            double avgTags = 0;
            for (Movie m : movies) avgTags += m.getNormalizedTags().size();
            avgTags /= size;
            stats.println(size + "," + String.format("%.3f", avgTags) + ","
                    + inverted.getNumberOfTags() + "," + inverted.getTotalPostings());

            measureIndexBuild(size, movies, raw, summary);

            // ---- query operations for each scenario ----
            for (int s = 0; s < SCENARIO_NAMES.length; s++) {

                final String scenario = SCENARIO_NAMES[s];
                final ArrayList<String> query = SCENARIO_QUERIES.get(s);

                // correctness gate: never benchmark two algorithms that disagree
                if (!Ranker.sameResults(direct.recommend(query), inverted.recommend(query))) {
                    throw new IllegalStateException("Algorithms disagree for size "
                            + size + ", scenario " + scenario);
                }

                // identical candidate list for the ranking benchmark
                final ArrayList<Movie> candidates = direct.retrieveCandidates(query);
                final int K = candidates.size();
                final int resultSize = direct.recommend(query).size();

                int reps = Math.max(5, Math.min(200, 1_000_000 / size));

                // per-configuration warm-up (not recorded)
                for (int w = 0; w < 30; w++) {
                    sink += direct.retrieveCandidates(query).size();
                    sink += inverted.retrieveCandidates(query).size();
                    sink += direct.rankCandidates(candidates, query).size();
                    sink += inverted.rankCandidates(candidates, query).size();
                }

                final DirectScan d = direct;
                final InvertedIndex v = inverted;

                IntSupplier[][] ops = new IntSupplier[3][2];
                String[] opNames = {"retrieval", "ranking", "end_to_end"};
                ops[0][0] = () -> d.retrieveCandidates(query).size();
                ops[0][1] = () -> v.retrieveCandidates(query).size();
                ops[1][0] = () -> d.rankCandidates(candidates, query).size();
                ops[1][1] = () -> v.rankCandidates(candidates, query).size();
                ops[2][0] = () -> d.recommend(query).size();
                ops[2][1] = () -> v.recommend(query).size();
                String[] algNames = {"Direct Scan", "Inverted Index"};

                for (int o = 0; o < 3; o++) {

                    long[][] trialNs = new long[2][TRIALS];

                    for (int t = 0; t < TRIALS; t++) {
                        // random order of the two algorithms for this trial
                        int first = orderRandom.nextInt(2);
                        for (int k = 0; k < 2; k++) {
                            int a = (k == 0) ? first : 1 - first;
                            System.gc();                       // outside the timer
                            trialNs[a][t] = timeBatch(ops[o][a], reps);
                        }
                    }

                    for (int a = 0; a < 2; a++) {
                        for (int t = 0; t < TRIALS; t++) {
                            raw.println(size + "," + scenario + "," + opNames[o] + ","
                                    + algNames[a] + "," + (t + 1) + "," + reps + ","
                                    + trialNs[a][t] + "," + K + "," + resultSize);
                        }
                        writeSummary(summary, size, scenario, opNames[o], algNames[a],
                                trialNs[a], K);
                    }
                }
                System.out.printf("size=%d scenario=%s K=%d done%n", size, scenario, K);
            }
        }

        raw.close(); summary.close(); stats.close(); env.close();
        System.out.println("Results written to " + outDir + "/  (sink=" + sink + ")");
    }

    // ------------------------------------------------------------------

    /** Average nanoseconds per call over 'reps' consecutive calls. */
    private static long timeBatch(IntSupplier op, int reps) {
        int local = 0;
        long start = System.nanoTime();
        for (int i = 0; i < reps; i++) {
            local += op.getAsInt();
        }
        long end = System.nanoTime();
        sink += local;
        return (end - start) / reps;
    }

    private static void measureIndexBuild(int size, ArrayList<Movie> movies,
                                          PrintWriter raw, PrintWriter summary) {
        for (int w = 0; w < 5; w++) {
            sink += new InvertedIndex(movies).getTotalPostings();      // warm-up
        }
        int reps = Math.max(2, Math.min(50, 200_000 / size));
        long[] trialNs = new long[TRIALS];
        for (int t = 0; t < TRIALS; t++) {
            System.gc();
            long start = System.nanoTime();
            int local = 0;
            for (int i = 0; i < reps; i++) {
                local += new InvertedIndex(movies).getTotalPostings();
            }
            long end = System.nanoTime();
            sink += local;
            trialNs[t] = (end - start) / reps;
            raw.println(size + ",none,index_build,Inverted Index," + (t + 1) + ","
                    + reps + "," + trialNs[t] + ",0,0");
        }
        writeSummary(summary, size, "none", "index_build", "Inverted Index", trialNs, 0);
    }

    private static void writeSummary(PrintWriter out, int size, String scenario,
                                     String op, String alg, long[] ns, int K) {
        double mean = 0;
        long min = Long.MAX_VALUE, max = Long.MIN_VALUE;
        for (long x : ns) { mean += x; min = Math.min(min, x); max = Math.max(max, x); }
        mean /= ns.length;
        double var = 0;
        for (long x : ns) var += (x - mean) * (x - mean);
        double stdev = Math.sqrt(var / (ns.length - 1));       // sample st. deviation
        out.println(size + "," + scenario + "," + op + "," + alg + "," + ns.length + ","
                + String.format("%.1f,%d,%d,%.1f,%.3f,%d",
                        mean, min, max, stdev, mean / 1000.0, K));
    }

    /** Runs both algorithms on a mid-size input so the JIT compiles hot code. */
    private static void globalWarmUp() {
        ArrayList<Movie> movies = generateMovies(2000);
        DirectScan d = new DirectScan(movies);
        InvertedIndex v = new InvertedIndex(movies);
        for (int round = 0; round < 300; round++) {
            for (ArrayList<String> q : SCENARIO_QUERIES) {
                sink += d.recommend(q).size();
                sink += v.recommend(q).size();
            }
            if (round % 50 == 0) sink += new InvertedIndex(movies).getTotalPostings();
        }
    }

    /**
     * Synthetic dataset. Each movie gets 2-4 distinct genre tags (as in the
     * original generator), and with probability 0.5 one extra "niche" tag.
     * Fixed seed (270) -> identical data on every run; the dataset of size n
     * is a prefix of the dataset of size n+1.
     */
    static ArrayList<Movie> generateMovies(int size) {

        ArrayList<Movie> movies = new ArrayList<Movie>();
        Random random = new Random(270);

        for (int i = 0; i < size; i++) {

            ArrayList<String> movieTags = new ArrayList<String>();
            int numberOfGenres = 2 + random.nextInt(3);

            while (movieTags.size() < numberOfGenres) {
                String tag = GENRES[random.nextInt(GENRES.length)];
                if (!movieTags.contains(tag)) {
                    movieTags.add(tag);
                }
            }

            if (random.nextBoolean()) {
                movieTags.add(NICHE[random.nextInt(NICHE.length)]);
            }

            movies.add(new Movie("Movie " + (i + 1), movieTags));
        }

        return movies;
    }

    private static void writeEnvironment(PrintWriter env) {
        env.println("java.version=" + System.getProperty("java.version"));
        env.println("java.vm.name=" + System.getProperty("java.vm.name"));
        env.println("java.vendor=" + System.getProperty("java.vendor"));
        env.println("os.name=" + System.getProperty("os.name"));
        env.println("os.version=" + System.getProperty("os.version"));
        env.println("os.arch=" + System.getProperty("os.arch"));
        env.println("availableProcessors=" + Runtime.getRuntime().availableProcessors());
        env.println("maxHeapMB=" + Runtime.getRuntime().maxMemory() / (1024 * 1024));
        env.println("trials=" + TRIALS);
        env.println("sizes=" + Arrays.toString(SIZES));
        env.println("timer=System.nanoTime()");
    }
}
