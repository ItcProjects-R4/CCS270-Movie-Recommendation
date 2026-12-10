#!/usr/bin/env bash
# Build, test, demo and benchmark in one go (Linux / macOS / Git Bash).
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir out
javac -Xlint:all -d out src/*.java tests/*.java
echo "== Build OK =="
java -cp out TestSuite | tee tests/test_results.txt
echo "== Demo =="
java -cp out Main "Action, Science Fiction"
if [ "$1" = "--benchmark" ]; then
  java -cp out PerformanceTest benchmarks
  python3 benchmarks/analyze.py
fi
