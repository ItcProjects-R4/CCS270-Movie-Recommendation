#!/usr/bin/env python3
"""Reads raw_results.csv / summary_results.csv (written by PerformanceTest)
and produces: graphs (*.png), tables (tables.md), growth exponents (growth_exponents.csv).
Usage: python3 analyze.py        (needs matplotlib, numpy)"""
import csv, math, os
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np

here = os.path.dirname(os.path.abspath(__file__))
summ = list(csv.DictReader(open(os.path.join(here, "summary_results.csv"))))
raw = list(csv.DictReader(open(os.path.join(here, "raw_results.csv"))))
ALGS = ["Direct Scan", "Inverted Index"]
COL = {"Direct Scan": "#c0392b", "Inverted Index": "#1f6fb2"}
MK = {"Direct Scan": "o", "Inverted Index": "s"}

def series(op, scen, alg):
    pts = [(int(r["size"]), float(r["mean_ns"]) / 1000.0, float(r["stdev_ns"]) / 1000.0,
            int(r["candidates_K"])) for r in summ
           if r["operation"] == op and r["scenario"] == scen and r["algorithm"] == alg]
    return sorted(pts)

def plot_op(op, title, fname):
    fig, axes = plt.subplots(1, 2, figsize=(11, 4.4))
    for ax, scen, lab in zip(axes, ["broad", "selective"],
                             ["Broad query (Action, Comedy, Adventure)",
                              "Selective query (Cyberpunk, Heist, Mockumentary)"]):
        for alg in ALGS:
            p = series(op, scen, alg)
            x = [a[0] for a in p]; y = [a[1] for a in p]; e = [a[2] for a in p]
            ax.errorbar(x, y, yerr=e, marker=MK[alg], color=COL[alg], label=alg,
                        capsize=3, linewidth=1.6, markersize=5)
        ax.set_xscale("log"); ax.set_yscale("log")
        ax.set_xlabel("Input size n (number of movies)")
        ax.set_ylabel("Mean time per call (microseconds, µs)")
        ax.set_title(lab, fontsize=10); ax.grid(True, which="both", alpha=0.3)
        ax.legend()
    fig.suptitle(title + "  (mean of 5 trials, error bars = ±1 sample st. dev.)", fontsize=11)
    fig.tight_layout(); fig.savefig(os.path.join(here, fname), dpi=170); plt.close(fig)

plot_op("retrieval", "Candidate retrieval time vs. input size", "retrieval_comparison.png")
plot_op("ranking", "Ranking time vs. input size", "ranking_comparison.png")
plot_op("end_to_end", "End-to-end query time (retrieval + ranking) vs. input size",
        "end_to_end_comparison.png")

# index build graph + linear reference
p = [(int(r["size"]), float(r["mean_ns"]) / 1000.0, float(r["stdev_ns"]) / 1000.0)
     for r in summ if r["operation"] == "index_build"]
p.sort()
fig, ax = plt.subplots(figsize=(5.6, 4.2))
ax.errorbar([a[0] for a in p], [a[1] for a in p], yerr=[a[2] for a in p], marker="s",
            color=COL["Inverted Index"], capsize=3, label="Index construction (measured)")
x0, y0 = p[2][0], p[2][1]
ax.plot([a[0] for a in p], [y0 * a[0] / x0 for a in p], "--", color="gray",
        label="Linear reference O(n)")
ax.set_xscale("log"); ax.set_yscale("log")
ax.set_xlabel("Input size n (number of movies)"); ax.set_ylabel("Mean build time (microseconds, µs)")
ax.set_title("Inverted index construction (preprocessing)", fontsize=10)
ax.grid(True, which="both", alpha=0.3); ax.legend()
fig.tight_layout(); fig.savefig(os.path.join(here, "index_build.png"), dpi=170); plt.close(fig)

# speed-up graph (Direct / Inverted) for end-to-end and retrieval
fig, ax = plt.subplots(figsize=(6.4, 4.2))
for scen, ls in [("broad", "-"), ("selective", "--")]:
    d = series("retrieval", scen, "Direct Scan"); v = series("retrieval", scen, "Inverted Index")
    ax.plot([a[0] for a in d], [a[1] / b[1] for a, b in zip(d, v)], ls, marker="o",
            label=f"Retrieval, {scen} query")
ax.axhline(1.0, color="black", linewidth=0.8)
ax.set_xscale("log"); ax.set_xlabel("Input size n (number of movies)")
ax.set_ylabel("Speed-up = T(Direct Scan) / T(Inverted Index)  (×)")
ax.set_title("Retrieval speed-up of the inverted index (>1 means index is faster)", fontsize=9)
ax.grid(True, which="both", alpha=0.3); ax.legend()
fig.tight_layout(); fig.savefig(os.path.join(here, "speedup.png"), dpi=170); plt.close(fig)

# ---- growth exponents: slope of log(time) vs log(n) -------------------
with open(os.path.join(here, "growth_exponents.csv"), "w", newline="") as f:
    w = csv.writer(f); w.writerow(["operation", "scenario", "algorithm", "log_log_slope", "interpretation"])
    for op in ["retrieval", "ranking", "end_to_end", "index_build"]:
        for scen in (["none"] if op == "index_build" else ["broad", "selective"]):
            for alg in (["Inverted Index"] if op == "index_build" else ALGS):
                pts = series(op, scen, alg)
                # use n >= 1000 to reduce small-n noise
                pts = [q for q in pts if q[0] >= 1000]
                xs = np.log([q[0] for q in pts]); ys = np.log([q[1] for q in pts])
                s = float(np.polyfit(xs, ys, 1)[0])
                w.writerow([op, scen, alg, f"{s:.2f}", "~1 = linear, ~1.1 = n log n-ish"])

# ---- markdown tables ---------------------------------------------------
def fmt(v):
    return f"{v/1000:.2f}" if v >= 1000 else f"{v/1000:.3f}"

L = []
for op, label in [("retrieval", "Candidate retrieval"), ("ranking", "Ranking"),
                  ("end_to_end", "End-to-end query")]:
    for scen in ["broad", "selective"]:
        L.append(f"\n### {label} - {scen} query (time per call in microseconds, µs)\n")
        L.append("| Method | n | K | Trial 1 | Trial 2 | Trial 3 | Trial 4 | Trial 5 | Mean |")
        L.append("|---|---|---|---|---|---|---|---|---|")
        sizes = sorted({int(r["size"]) for r in summ})
        for n in sizes:
            for alg in ALGS:
                t = [float(r["ns_per_call"]) for r in raw if r["operation"] == op and
                     r["scenario"] == scen and r["algorithm"] == alg and int(r["size"]) == n]
                K = [r["candidates_K"] for r in raw if r["operation"] == op and r["scenario"] == scen
                     and r["algorithm"] == alg and int(r["size"]) == n][0]
                L.append(f"| {alg} | {n} | {K} | " + " | ".join(f"{x/1000:.2f}" for x in t)
                         + f" | **{sum(t)/len(t)/1000:.2f}** |")
L.append("\n### Index construction (preprocessing), µs per build\n")
L.append("| Method | n | Trial 1 | Trial 2 | Trial 3 | Trial 4 | Trial 5 | Mean |")
L.append("|---|---|---|---|---|---|---|---|")
for n in sorted({int(r["size"]) for r in summ}):
    t = [float(r["ns_per_call"]) for r in raw if r["operation"] == "index_build" and int(r["size"]) == n]
    L.append(f"| Inverted Index | {n} | " + " | ".join(f"{x/1000:.2f}" for x in t) + f" | **{sum(t)/len(t)/1000:.2f}** |")
open(os.path.join(here, "tables.md"), "w").write("\n".join(L) + "\n")
print("graphs, tables.md and growth_exponents.csv written")
