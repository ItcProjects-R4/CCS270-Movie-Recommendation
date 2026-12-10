# CCS270 - Movie Recommendation System Based on Tags (Fall 2026)

Compares two ways to recommend movies from user-selected tags:

1. **Direct Scan** - sequential (exhaustive) search over all movies (`src/DirectScan.java`).
2. **Hash-based Inverted Index** - `HashMap<tag, list of movie positions>` (`src/InvertedIndex.java`).

**Matching Score** (both algorithms) = number of *unique* tags shared by the movie and the query
(case-insensitive, spaces trimmed, duplicates counted once). Movies with score 0 are excluded.
Order: higher score first; ties -> title A-Z (shared rule in `Ranker.java`).

## Requirements
JDK 11 or newer (tested with OpenJDK 21). Python 3 + matplotlib + numpy only for the graphs (optional).

## Build, test, run
```bash
./run_all.sh                 # Linux/macOS/Git Bash: compile, run tests, run demo
./run_all.sh --benchmark     # also run the benchmark and regenerate graphs/tables
run_all.bat                  # Windows (add the word 'benchmark' to also benchmark)
```
Manual commands:
```bash
mkdir out
javac -d out src/*.java tests/*.java
java -cp out TestSuite                      # 28 automated checks
java -cp out Main                           # interactive: type tags separated by commas, 'exit' to quit
java -cp out Main "Action, Science Fiction" # one query
java -cp out PerformanceTest benchmarks     # ~25 s, writes CSV files
python3 benchmarks/analyze.py               # graphs + tables.md + growth_exponents.csv
```

## Project layout
```
src/         Movie, MovieDatabase, Recommendation, TagHelper, Ranker, DirectScan,
             InvertedIndex, Main, PerformanceTest
tests/       TestSuite.java (+ test_results.txt = real output of the last run)
benchmarks/  raw_results.csv, summary_results.csv, index_stats.csv, environment.txt,
             *.png graphs, tables.md, growth_exponents.csv, analyze.py
report/ presentation/ oral_exam/ docs/   deliverables and audit (docs/Audit_Report.md)
```

## Team / GitHub
Team members: **[Student 1 name, ID]**, **[Student 2 name, ID]**  
GitHub repository: **[insert link once the repository is published]**

## AI-use disclosure
An AI assistant (Claude, Anthropic) was used to audit the starter code, help rewrite and test it,
generate benchmark and documentation drafts. Both team members must review and understand all code and results.
