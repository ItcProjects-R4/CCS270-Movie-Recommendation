@echo off
REM Build, test and demo on Windows (needs JDK 11+ on PATH). Add "benchmark" to also run the benchmark.
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java tests\*.java > sources.txt
javac -Xlint:all -d out @sources.txt || exit /b 1
del sources.txt
echo == Build OK ==
java -cp out TestSuite > tests\test_results.txt
type tests\test_results.txt
echo == Demo ==
java -cp out Main "Action, Science Fiction"
if "%1"=="benchmark" (
  java -cp out PerformanceTest benchmarks
  python benchmarks\analyze.py
)
