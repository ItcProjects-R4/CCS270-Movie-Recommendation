# Phase 1/2 Audit - CCS270 Movie Recommendation System

Baseline = the code in `MovieRecommendationSystem_ACombined.txt` split into 8 files, compiled with JDK 21,
and probed with a small throw-away test (probe results quoted below were actually executed).

## Baseline status
Compiles: **yes**. Runs: **yes**. Meets the approved requirements: **no**.

## Findings and corrections
| # | Finding in original code (evidence) | Correction |
|---|---|---|
| 1 | Score was **cosine similarity** (`TagHelper.cosineSimilarity`, `double`), not the approved count-based score. | Score = number of shared unique tags (`TagHelper.matchingScore`, `int`). Cosine removed. `Recommendation.score` is now `int`. |
| 2 | **Inconsistent tie-breaking.** DirectScan sorted by score only; InvertedIndex added alphabetical title. For "Action, Science Fiction" the two returned different orders (probe: `Same order? false`). | New shared `Ranker` class: one comparator (score desc, title A-Z ignoring case, exact title, tags text) used by both. |
| 3 | **Crashes on invalid input** (probe): null query list (both algorithms), null movie list (both), null `tags` in `Movie` constructor, null `Movie` in list, null tag inside a movie's tag list (`TagHelper.normalize(null)`). | Null-safe `normalize`, `makeTagSet`, constructors and loops. All covered by tests. |
| 4 | DirectScan rebuilt a `HashSet` of every movie's tags **on every query, twice** (retrieval and ranking) - hides the true cost model and adds avoidable O(N*T) work. | `Movie` stores a normalized tag set once at load time; both algorithms use it. |
| 5 | InvertedIndex normalized tags with `trim().toLowerCase()` but did not skip blank tags, and used `HashSet<Integer>` posting sets. | Index built from the movie's validated normalized set; posting lists are `ArrayList<Integer>` (no duplicates possible). |
| 6 | `Main` printed "Similarity Score" with 3 decimals, handled one query then exited, did not verify the two algorithms agree. | Prints "Matching Score" as integer, loops until `exit`, accepts a command-line query, prints an equivalence check. |
| 7 | `PerformanceTest`: only 4 sizes; 1 query; no warm-up; only the mean was kept (no individual trials); index build not reported; fixed algorithm order; no CSV files; no check that both algorithms agree. | Rewritten: 6 sizes, broad + selective queries, JIT warm-up, 5 trials with raw values saved, randomized order, index build timed separately, correctness gate, CSV output. |
| 8 | Dataset typo "Intersteller". | Corrected to "Interstellar" (data only). |
| 9 | No tests, README, build instructions, or documentation. | Added `tests/TestSuite.java` (28 checks), README, scripts. |
| 10 | Lines like `import` of unused classes, and `Collections`/`Comparator` duplicated in both algorithm classes. | Removed; ranking in `Ranker`. |

## Things that were already fine and were kept
`Movie` public API (`getTitle`, `getTags`), `MovieDatabase` content (15 movies), the two-phase API
(`retrieveCandidates`, `rankCandidates`, `recommend`) used by the benchmark, the seeded data generator idea.

## Notes / assumptions
* The assignment is for **two** students; the code comments use the four roles from the task description. The report uses the real two-person team (names to be supplied).
* Benchmarks in this repository were produced in a 1-vCPU Linux VM (see `benchmarks/environment.txt`). Re-run on your own computer with `./run_all.sh --benchmark` if you want your own hardware in the report.
