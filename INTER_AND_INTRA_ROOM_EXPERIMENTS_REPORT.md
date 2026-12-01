# Multi-Day Inter-Room & Dense Intra-Room Wi-Fi Fingerprinting Experiments Report
**72.6-Hour Temporal Drift Study, Mamdani Aggregation Selection (`Mean` vs. `Median` vs. `Mode`), and 2 m / 1 m Open-Room Grid Evaluation**

**Authors:** Group E-01 — S. Vithurshan (`220672G`) & S. Pratheep (`220489C`)  
**Primary Datasets:** [readings/exp2/](file:///media/vithurshan/vithu/mc/readings/exp2/wifi_fingerprints.csv) | [readings/exp3_inter_room/](file:///media/vithurshan/vithu/mc/readings/exp3_inter_room/experiment_results.csv) | [readings/exp4_intra_room/](file:///media/vithurshan/vithu/mc/readings/exp4_intra_room/experiment_results.csv)

---

## 1. Study 1: Multi-Day Inter-Room + Outside Experiment (Nov 28 vs. Dec 1 — 72.61 Hours Apart)

### 1.1 Experimental Setup & Exact Timeline
To satisfy the assignment requirement of evaluating localization across **two separate time periods** with identical physical Access Point (AP) placements, we conducted two complete inter-room + outdoor campaigns across **10 shared spots** (6 indoor rooms: `study_room`, `hall`, `corridor`, `bedroom`, `kitchen`, `room2`; and 4 semi-outdoor/adjacent zones: `utility_room`, `gate`, `east`, `northeast`):

| Campaign | Survey Window (UTC) | Survey Protocol | Inference Window (UTC) | Inference Trials | Shared APs |
| :--- | :--- | :--- | :--- | :---: | :--- |
| **Session A (`Exp2`, Day 0)** | `2026-11-28 05:12:06` $\to$ `05:19:21` | Fixed $N=20$ scans/spot (`200` scans) | `2026-11-28 05:19:44` $\to$ `05:33:06` | **99** live trials | `anon_f082db6ecd8e`, `anon_eae226477d21`, `anon_61a883c42d2b` |
| **Session B (`Exp3`, +3 Days)** | `2026-12-01 05:36:18` $\to$ `05:53:59` | Fixed $N=20$ scans/spot (`18` train / `2` holdout) | `2026-12-01 05:56:03` $\to$ `06:04:43` | **100** (`10` trials $\times$ `10` spots) | Same 3 APs in identical fixed positions |
| **Elapsed Time Gap** | **72 hours 24 min** (survey-to-survey) | — | **72 hours 36 min 19 sec (`72.61 h`)** | — | — |

### 1.2 Overall & Per-Spot Accuracy Comparison (Session A vs. Session B)

#### Overall Summary
| Strategy | Session A (`Nov 28`, $n=99$) | Session B (`Dec 1`, $n=100$) | Cross-Day Delta |
| :--- | :---: | :---: | :---: |
| **WKNN ($k=3$)** | **75.8%** (75/99) | **78.0%** (78/100) | `+2.2%` |
| **Smart Hybrid (`WKNN + Mamdani`)** | *Not yet logged in Exp2 CSV* | **76.0%** (76/100) | — |
| **Mamdani FIS (`Median`)** ⭐ | *Not logged separately* | **69.0%** (69/100) | — |
| **Mamdani FIS (`Mode`)** | *Not logged separately* | **69.0%** (69/100) | — |
| **Mamdani FIS (`Mean`)** | **75.8%** (75/99) | 62.0% (62/100) | `-13.8%` |
| **Cross-Device Pattern** | 66.7% (66/99) | 62.0% (62/100) | `-4.7%` |
| **3D Fuzzy Matrix** | 37.4% (37/99) | 43.0% (43/100) | `+5.6%` |

#### Per-Spot Breakdown (Nov 28 vs. Dec 1)
| Spot | `Nov 28` ($n$) | `Nov 28` WKNN | `Nov 28` Mamdani (`Mean`) | `Nov 28` 3D Fuzzy | `Nov 28` Pattern | `Dec 1` ($n$) | `Dec 1` WKNN | `Dec 1` Hybrid | `Dec 1` Mamdani (`Mean`) | `Dec 1` Mamdani (`Med`) | `Dec 1` Mamdani (`Mode`) | `Dec 1` 3D Fuzzy | `Dec 1` Pattern |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`utility_room`** | 9 | 22.2% | 77.8% | 0.0% | 66.7% | 10 | **100.0%** | **100.0%** | **100.0%** | **100.0%** | 90.0% | 80.0% | 60.0% |
| **`bedroom`** | 5 | 80.0% | **100.0%** | 20.0% | 60.0% | 10 | **100.0%** | 90.0% | 10.0% | 40.0% | 70.0% | 40.0% | 10.0% |
| **`corridor`** | 7 | **85.7%** | **85.7%** | 42.9% | **85.7%** | 10 | 50.0% | 50.0% | 40.0% | 50.0% | 20.0% | 40.0% | 50.0% |
| **`east`** | 7 | 85.7% | **100.0%** | 71.4% | 71.4% | 10 | **100.0%** | **100.0%** | 80.0% | 80.0% | 80.0% | 50.0% | 80.0% |
| **`gate`** | 10 | **100.0%** | **100.0%** | 20.0% | 90.0% | 10 | 50.0% | 50.0% | **80.0%** | **80.0%** | **80.0%** | 10.0% | **80.0%** |
| **`hall`** | 6 | **83.3%** | 66.7% | 50.0% | **83.3%** | 10 | 20.0% | 20.0% | 0.0% | 80.0% | **90.0%** | 10.0% | 60.0% |
| **`kitchen`** | 11 | 36.4% | **81.8%** | 0.0% | 27.3% | 10 | **90.0%** | **90.0%** | **90.0%** | 80.0% | 80.0% | 20.0% | 80.0% |
| **`northeast`** | 13 | 69.2% | 61.5% | **84.6%** | 0.0% | 10 | 80.0% | **90.0%** | 70.0% | 30.0% | 30.0% | 70.0% | 10.0% |
| **`study_room`** | 11 | **100.0%** | 90.9% | 81.8% | **100.0%** | 10 | **100.0%** | **100.0%** | **100.0%** | **100.0%** | **100.0%** | 70.0% | **100.0%** |
| **`room2`** | 20 | **90.0%** | 45.0% | 15.0% | **90.0%** | 10 | **90.0%** | 70.0% | 50.0% | 50.0% | 50.0% | 40.0% | **90.0%** |

### 1.3 Did the RF Environment Change Over 72.6 Hours? (Per-AP Drift & Cross-Day Transfer)

Comparing the Nov 28 survey map (`Exp2`) against the Dec 1 survey map (`Exp3`) across all 10 spots reveals **measurable, asymmetric 72-hour RF drift** even though all 3 APs remained physically stationary:

| Spot | `Project-AP-3` (`..2d2b`) Nov28 $\to$ Dec1 | `Dialog 4G 610` (`..7d21`) Nov28 $\to$ Dec1 | `SLT-4G_599285` (`..cd8e`) Nov28 $\to$ Dec1 |
| :--- | :---: | :---: | :---: |
| **`bedroom`** | `-70.7 -> -69.3` (`+1.4 dB`) | `-59.9 -> -54.0` (`+5.9 dB`) | `-50.0 -> -51.3` (`-1.3 dB`) |
| **`corridor`** | `-58.9 -> -61.6` (`-2.7 dB`) | `-67.6 -> -67.5` (`+0.2 dB`) | `-55.4 -> -62.4` (`-7.0 dB`) |
| **`east`** | `-83.2 -> -86.3` (`-3.1 dB`) | `-65.8 -> -61.0` (`+4.8 dB`) | `-58.2 -> -61.7` (`-3.5 dB`) |
| **`gate`** | `-83.3 -> -83.1` (`+0.2 dB`) | `-76.7 -> -67.3` (`+9.4 dB`) | `-55.4 -> -58.3` (`-2.9 dB`) |
| **`hall`** | `-75.0 -> -72.3` (`+2.7 dB`) | `-52.8 -> -51.3` (`+1.5 dB`) | `-34.4 -> -38.6` (`-4.2 dB`) |
| **`kitchen`** | `-65.0 -> -67.3` (`-2.3 dB`) | `-73.4 -> -69.3` (`+4.1 dB`) | `-58.7 -> -62.9` (`-4.2 dB`) |
| **`northeast`** | `-85.7 -> -84.9` (`+0.8 dB`) | `-75.3 -> -72.0` (`+3.3 dB`) | `-62.1 -> -64.3` (`-2.2 dB`) |
| **`room2`** | `-45.3 -> -38.3` (`+7.0 dB`) | `-76.8 -> -76.9` (`-0.1 dB`) | `-59.0 -> -64.0` (`-5.0 dB`) |
| **`study_room`** | `-73.9 -> -73.6` (`+0.3 dB`) | `-37.6 -> -35.2` (`+2.4 dB`) | `-46.1 -> -41.9` (`+4.2 dB`) |
| **`utility_room`** | `-82.9 -> -85.4` (`-2.4 dB`) | `-82.1 -> -81.0` (`+1.1 dB`) | `-67.3 -> -70.6` (`-3.3 dB`) |
| **10-Spot Mean Shift** | **`+0.18 dB`** (`|Δ| = 2.29 dB`) | **`+3.27 dB`** (`|Δ| = 3.29 dB`) | **`-2.94 dB`** (`|Δ| = 3.79 dB`) |

**Key Temporal Finding:** `Dialog 4G 610` became **`+3.27 dB` stronger** while `SLT-4G_599285` became **`-2.94 dB` weaker** — an opposite-direction **`6.21 dB` relative tilt** over 72.6 hours. When we evaluated the **Nov 28 survey map directly on Dec 1 live test scans (+72.6 hours later without re-surveying)**:
- **WKNN ($k=3$):** dropped from `75.8%` $\to$ **`67.0%`** (`67/100`)
- **Mamdani (`Median`):** held at **`67.0%`** (`67/100`), matching WKNN
- **Mamdani (`Mode`):** reached **`71.0%`** (`71/100`)
- **Mamdani (`Mean`):** collapsed from `75.8%` $\to$ **`45.0%`** (`45/100`)

---

## 2. Study 2: Why `MEDIAN` Was Chosen as the Mamdani Decision Maker

Across **5 real experimental benchmarks (493 total trials)** using the fixed 9-term Ruspini partition:

| Benchmark | Trials ($N$) | `Mean` Membership | **`Median`** ⭐ | `Mode` |
| :--- | :---: | :---: | :---: | :---: |
| Exp2 Same-Device ($N=20$, Nov 28) | 99 | **70.7%** (70) | **70.7%** (70) | 69.7% (69) |
| Exp2 Cross-Device (`-8 dB` Calib, Nov 28) | 34 | 38.2% (13) | **52.9%** (18) | 44.1% (15) |
| Base 10-Spot Corridor (Day 1 + Day 2, $N=50$) | 100 | 18.0% (18) | 25.0% (25) | **29.0%** (29) |
| Exp3 Inter-Room + Outside ($N=20$, Dec 1) | 100 | 62.0% (62) | **69.0%** (69) | **69.0%** (69) |
| Exp4 Intra-Room 2m/1m Grid ($N=30$, Dec 1) | 160 | 58.1% (93) | 58.1% (93) | 58.1% (93) |
| **POOLED TOTAL** | **493** | **51.9%** (256/493) | **55.8%** (275/493) | **55.8%** (275/493) |

**Conclusion:** **`MEDIAN` is the best choice** for the 9-term Mamdani FIS (`+3.9%` pooled over `Mean`; `+7.0%` on Exp3 Inter-Room; `+14.7%` on Cross-Device; `+22.0%` on 72.6-hour Cross-Day transfer). `Mean` membership suffers from upward **trapezoidal shoulder bias** (`VERY_STRONG` stays at `1.0` for all RSSI $\ge -48\text{ dBm}$, pulling `Hall` and `Bedroom` rules into `Study Room`), while `Mode` is vulnerable to integer bin ties on small surveys (`N=20–30`).

---

## 3. Study 3: Dense Intra-Room 2 m / 1 m Grid Experiment (`Exp4`, Dec 1 — 8 Spots, 160 Trials)

Evaluated inside a single room with minimal obstacles (`2026-12-01 06:40–06:55 UTC`) using **30 survey scans/spot** and **20 inference trials/spot** (`160` total trials) across an 8-point coordinate grid (2 m spacing, with `spot2`–`spot3` and `spot4`–`spot5` spaced 1 m apart along $y=4\text{ m} \leftrightarrow y=5\text{ m}$).

### 3.1 Survey Data Projection (`wifi_fingerprints.csv`)
*(In this open room, RSSI spreads were tight ($\sigma = 0.56\text{--}3.45\text{ dB}$), so `Mean`, `Median`, and `Mode` selected the **exact same** linguistic term in all 24 `(spot, AP)` cells.)*

| Spot | True $(x, y)$ (m) | `Project-AP-3` (`..2d2b`) Mean±Std / Med / Mode `[Range]` $\to$ Term | `Dialog 4G 610` (`..7d21`) Mean±Std / Med / Mode `[Range]` $\to$ Term | `SLT-4G_599285` (`..cd8e`) Mean±Std / Med / Mode `[Range]` $\to$ Term |
| :--- | :---: | :--- | :--- | :--- |
| **`spot0`** | $(0.0, 0.0)$ | $-84.28\pm1.07$ / $-84$ / $-85$ `[-87,-82]` $\to$ `VERY_WEAK` | $-66.70\pm1.06$ / $-67$ / $-67$ `[-69,-65]` $\to$ `MODERATE` | $-60.10\pm1.32$ / $-60$ / $-60$ `[-66,-59]` $\to$ `GOOD` |
| **`spot1`** | $(0.0, 2.0)$ | $-76.93\pm1.51$ / $-76$ / $-76$ `[-83,-75]` $\to$ `WEAK` | $-61.87\pm2.29$ / $-62$ / $-62$ `[-64,-51]` $\to$ `GOOD` | $-59.47\pm1.33$ / $-59$ / $-59$ `[-61,-54]` $\to$ `GOOD` |
| **`spot2`** ⚠️ | $(0.0, 4.0)$ | $-85.31\pm1.14$ / $-85$ / $-85$ `[-88,-83]` $\to$ `VERY_WEAK` | $-56.33\pm1.75$ / $-56$ / $-56$ `[-60,-50]` $\to$ `STRONG` | $-32.73\pm1.36$ / $-33$ / $-33$ `[-35,-30]` $\to$ `VERY_STRONG` |
| **`spot3`** | $(0.0, 5.0)$ | $-81.57\pm1.38$ / $-81.5$ / $-81$ `[-84,-77]` $\to$ `VERY_WEAK` | $-45.38\pm3.45$ / $-46$ / $-46$ `[-48,-32]` $\to$ `VERY_STRONG` | $-39.63\pm0.56$ / $-40$ / $-40$ `[-41,-39]` $\to$ `VERY_STRONG` |
| **`spot4`** | $(2.0, 5.0)$ | $-86.59\pm1.08$ / $-86$ / $-86$ `[-89,-85]` $\to$ `VERY_WEAK` | $-54.21\pm2.48$ / $-55$ / $-55$ `[-57,-43]` $\to$ `STRONG` | $-51.40\pm1.69$ / $-51$ / $-51$ `[-56,-49]` $\to$ `STRONG` |
| **`spot5`** ⚠️ | $(2.0, 4.0)$ | $-84.78\pm0.89$ / $-85$ / $-85$ `[-88,-83]` $\to$ `VERY_WEAK` | $-52.53\pm0.82$ / $-52$ / $-52$ `[-54,-51]` $\to$ `STRONG` | $-48.00\pm1.08$ / $-48$ / $-48$ `[-53,-46]` $\to$ `VERY_STRONG` |
| **`spot6`** | $(2.0, 2.0)$ | $-83.96\pm2.05$ / $-84$ / $-85$ `[-86,-76]` $\to$ `VERY_WEAK` | $-63.67\pm1.84$ / $-64$ / $-64$ `[-67,-56]` $\to$ `MODERATE` | $-44.67\pm1.73$ / $-45$ / $-45$ `[-52,-42]` $\to$ `VERY_STRONG` |
| **`spot7`** | $(2.0, 0.0)$ | $-87.50\pm1.50$ / $-88$ / $-88$ `[-90,-83]` $\to$ `EXTREMELY_WEAK` | $-66.33\pm1.77$ / $-66$ / $-66$ `[-72,-63]` $\to$ `MODERATE` | $-55.73\pm0.94$ / $-56$ / $-56$ `[-57,-52]` $\to$ `STRONG` |

### 3.2 Overall Inference Performance (`160` Trials)

| Strategy | Overall Accuracy (%) | Correct / 160 | Euclidean Error Mean $\pm$ Std (m) | Combined Error Range `[Min, Max]` (m) |
| :--- | :---: | :---: | :---: | :---: |
| **WKNN ($k=3$)** | **86.9%** | **139 / 160** | **$0.320 \pm 0.698$** | `[0.000, 5.000]` |
| **Smart Hybrid (`WKNN + Mamdani`)** | **85.6%** | **137 / 160** | **$0.679 \pm 0.489$** | `[0.178, 4.012]` |
| **3D Fuzzy Matrix** | 73.1% | 117 / 160 | $0.526 \pm 0.974$ | `[0.000, 5.000]` |
| **Mamdani FIS (`Mean / Median / Mode`)** | 58.1% | 93 / 160 | $1.183 \pm 0.492$ | `[0.395, 2.817]` |
| **Cross-Device Pattern** | 43.1% | 69 / 160 | $1.085 \pm 1.075$ | `[0.000, 5.385]` |

### 3.3 Per-Spot $\times$ Per-Method Inference Projection (`20` Trials per Spot)

Each cell shows: **`Accuracy % (n/20)`**, **`Avg Pred (x, y)`**, **`Error Mean ± Std (m)`**, and **`[Min–Max] (m)`**.

| Spot (True $(x,y)$) | WKNN | Smart Hybrid | 3D Fuzzy Matrix | Mamdani (`Mean / Med / Mode`) | Pattern |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`spot0`** `(0, 0)` | **85.0%** (17/20)<br>`(0.53, 0.01)`<br>`0.529±0.642m` `[0.00–2.00]` | **85.0%** (17/20)<br>`(0.57, 0.35)`<br>`0.693±0.390m` `[0.30–1.58]` | **70.0%** (14/20)<br>`(0.20, 0.40)`<br>`0.600±0.940m` `[0.00–2.00]` | **100.0%** (20/20)<br>`(0.63, 0.76)`<br>`0.994±0.255m` `[0.66–1.47]` | **35.0%** (7/20)<br>`(1.30, 0.00)`<br>`1.300±0.979m` `[0.00–2.00]` |
| **`spot1`** `(0, 2)` | **80.0%** (16/20)<br>`(0.40, 1.82)`<br>`0.493±0.854m` `[0.00–2.83]` | **85.0%** (17/20)<br>`(0.68, 2.06)`<br>`0.738±0.498m` `[0.38–1.95]` | **80.0%** (16/20)<br>`(0.40, 1.95)`<br>`0.563±1.184m` `[0.00–3.61]` | **70.0%** (14/20)<br>`(1.01, 2.36)`<br>`1.107±0.412m` `[0.70–2.71]` | **0.0%** (0/20)<br>`(0.30, 0.00)`<br>`2.124±0.303m` `[2.00–2.83]` |
| **`spot2`** `(0, 4)` | **100.0%** (20/20)<br>`(0.00, 4.00)`<br>`0.000±0.000m` `[0.00–0.00]` | **100.0%** (20/20)<br>`(0.45, 3.81)`<br>`0.490±0.015m` `[0.47–0.51]` | **70.0%** (14/20)<br>`(0.10, 4.30)`<br>`0.362±0.623m` `[0.00–2.24]` | **100.0%** (20/20)<br>`(1.00, 3.58)`<br>`1.088±0.033m` `[1.05–1.14]` | **100.0%** (20/20)<br>`(0.00, 4.00)`<br>`0.000±0.000m` `[0.00–0.00]` |
| **`spot3`** `(0, 5)` | **90.0%** (18/20)<br>`(0.06, 4.70)`<br>`0.332±1.158m` `[0.00–5.00]` | **90.0%** (18/20)<br>`(0.23, 4.42)`<br>`0.649±0.831m` `[0.35–4.01]` | **95.0%** (19/20)<br>`(0.00, 4.75)`<br>`0.250±1.118m` `[0.00–5.00]` | **95.0%** (19/20)<br>`(0.45, 4.07)`<br>`1.039±0.469m` `[0.78–2.82]` | **35.0%** (7/20)<br>`(1.20, 4.05)`<br>`1.649±1.425m` `[0.00–5.39]` |
| **`spot4`** `(2, 5)` | **95.0%** (19/20)<br>`(2.00, 4.87)`<br>`0.129±0.176m` `[0.00–0.64]` | **85.0%** (17/20)<br>`(1.56, 4.42)`<br>`0.736±0.129m` `[0.55–1.02]` | **70.0%** (14/20)<br>`(2.00, 4.70)`<br>`0.300±0.470m` `[0.00–1.00]` | **10.0%** (2/20) ❌<br>`(1.02, 3.87)`<br>`1.507±0.175m` `[1.23–2.06]` | **90.0%** (18/20)<br>`(2.00, 4.90)`<br>`0.100±0.308m` `[0.00–1.00]` |
| **`spot5`** `(2, 4)` | **85.0%** (17/20)<br>`(2.00, 4.16)`<br>`0.159±0.326m` `[0.00–1.00]` | **90.0%** (18/20)<br>`(1.55, 3.95)`<br>`0.515±0.062m` `[0.45–0.71]` | **90.0%** (18/20)<br>`(2.00, 4.10)`<br>`0.100±0.308m` `[0.00–1.00]` | **0.0%** (0/20) ❌<br>`(0.99, 3.69)`<br>`1.110±0.199m` `[0.45–1.47]` | **0.0%** (0/20)<br>`(2.00, 5.00)`<br>`1.000±0.000m` `[1.00–1.00]` |
| **`spot6`** `(2, 2)` | **90.0%** (18/20)<br>`(1.91, 2.05)`<br>`0.277±0.862m` `[0.00–3.41]` | **90.0%** (18/20)<br>`(1.76, 2.19)`<br>`0.372±0.536m` `[0.18–2.52]` | **35.0%** (7/20)<br>`(1.40, 2.25)`<br>`1.450±1.146m` `[0.00–3.00]` | **90.0%** (18/20)<br>`(1.57, 2.36)`<br>`0.558±0.265m` `[0.40–1.46]` | **80.0%** (16/20)<br>`(1.60, 2.45)`<br>`0.604±1.250m` `[0.00–3.61]` |
| **`spot7`** `(2, 0)` | **70.0%** (14/20)<br>`(1.39, 0.07)`<br>`0.641±0.595m` `[0.00–2.00]` | **60.0%** (12/20)<br>`(0.97, 0.64)`<br>`1.238±0.320m` `[0.91–2.11]` | **75.0%** (15/20)<br>`(1.70, 0.40)`<br>`0.583±1.056m` `[0.00–2.83]` | **0.0%** (0/20) ❌<br>`(0.46, 1.34)`<br>`2.063±0.119m` `[1.91–2.43]` | **5.0%** (1/20)<br>`(0.10, 0.00)`<br>`1.900±0.447m` `[0.00–2.00]` |

### 3.4 Root-Cause Diagnosis of the Mamdani Zero/Low-Accuracy Spots (`spot4`, `spot5`, `spot7`)

1. **`spot5` = `0.0%` (`14/20` predicted `spot2`, `5/20` `spot3`, `1/20` `spot4`) — Exact Rule Collision:**
   `spot2 (0, 4)` and `spot5 (2, 4)` generated the **exact same IF–THEN rule** (`VERY_WEAK, STRONG, VERY_STRONG`) despite `SLT-4G_599285` differing by **`15.3 dB`** (`-32.73 dBm` vs `-48.00 dBm`). Because `VERY_STRONG` is a flat trapezoid pinned at `1.0` from `-48` to `0 dBm`, Mamdani discarded that `15.3 dB` separation, and rule order (`spot2` before `spot5`) awarded every tie to `spot2`.
2. **`spot4` = `10.0%` (`18/20` predicted `spot2`) — `0.75 dB` Crossover Across `-51 dBm`:**
   `spot4`'s `SLT-4G` survey mean was `-51.40 dBm` (`STRONG`), but shifted `+0.75 dB` during live testing to **`-50.65 dBm`**, where $\mu_{\text{VERY\_STRONG}}(-50.65) = 0.56 > \mu_{\text{STRONG}}(-50.65) = 0.44$, flipping 18/20 trials to `spot2`.
3. **`spot7` = `0.0%` (`19/20` predicted `spot0`) — `+4.87 dB` Live Shift on `Project-AP-3`:**
   During live testing at `spot7`, `Project-AP-3` rose from `-87.50 dBm` (`EXTREMELY_WEAK`, support `[-96, -84]`) to **`-82.63 dBm`**, giving `0.00` to `spot7`'s `EXTREMELY_WEAK` clause and `0.77` to `spot0`'s `VERY_WEAK` clause.

### 3.5 Granularity Sweep (`9, 12, 16, 20, 24` Linguistic Terms) — Proof of Resolution vs. Noise Trade-Off

Replaying the exact raw `experiment_results.csv` signals across finer Ruspini partitions (`-90` to `-30 dBm`):

| Linguistic Terms ($T$) | Triangle Spacing ($\Delta$) | `Exp4` Intra-Room (`Mean`) | `Exp4` Intra-Room (`Med`) | `Exp4` Rule Collisions | `Exp3` Inter-Room (`Mean`) | `Exp3` Inter-Room (`Med`) |
| :---: | :---: | :---: | :---: | :--- | :---: | :---: |
| **9 (Baseline, `-90..-48`)** | `6.0 dB` | 58.1% (`1.18 m`) | 58.1% (`1.18 m`) | `['spot2', 'spot5']` | 65.0% | **69.0%** |
| **12 (`-90..-30`)** | `6.0 dB` | 73.8% (`0.99 m`) | 71.2% (`1.07 m`) | **None (`0`)** (`spot5: 95%`) | **67.0%** | 63.0% |
| **16 (`-90..-30`)** ⭐ | **`4.3 dB`** | **83.1% (`0.73 m`)** | **77.5% (`0.82 m`)** | **None (`0`)** (`spot4: 100%, spot7: 90%`) | 53.0% | 51.0% |
| **20 (`-90..-30`)** | `3.3 dB` | 67.5% (`1.01 m`) | 54.4% (`1.06 m`) | None | 43.0% | 47.0% |
| **24 (`-90..-30`)** | `2.7 dB` | 70.6% (`1.01 m`) | 72.5% (`1.00 m`) | None | 37.0% | 49.0% |

---

## 4. Final Conclusions & Key Takeaways

1. **Multi-Day Drift Is Real and Asymmetric:** Over **72.61 hours**, individual APs shifted by `+3.27 dB` and `-2.94 dB` in opposite directions (`6.21 dB` tilt), cutting un-resurveyed `WKNN` from `75.8% -> 67.0%` and `Mamdani (Mean)` from `75.8% -> 45.0%`, while `Mamdani (Median)` (`67.0%`) and `Mamdani (Mode)` (`71.0%`) proved substantially more resilient.
2. **Median Aggregation Is Optimal for the Fixed 9-Term FIS:** Across `493` pooled trials, `Median` (`55.8%`) outperformed `Mean` (`51.9%`) by eliminating the `-48 dBm` trapezoid bias while avoiding `Mode` tie instability.
3. **Dense Intra-Room vs. Inter-Room Behaviour:** In open-room 1–2 m grids, **`WKNN` (`86.9%`, `0.320 m`)** and **`Smart Hybrid` (`85.6%`, `0.679 m`)** lead cleanly, while extending Mamdani from 9 to **`16` linguistic terms (`4.3 dB` spacing)** rescues its intra-room failures (`58.1% -> 83.1%`, `0.73 m` error). Conversely, in multi-room walk-in tests (`Exp3`), `9–12` terms (`6.0 dB`) are needed to tolerate wall/body-shadowing variance.
