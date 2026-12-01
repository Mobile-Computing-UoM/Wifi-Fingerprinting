# Mamdani Fuzzy Inference System (FIS) for Indoor Wi-Fi Location Fingerprinting
**Complete Theoretical Foundation, Architecture, Surveying & Inferencing Guide**

**Authors:** Group E-01 — S. Vithurshan (`220672G`) & S. Pratheep (`220489C`)  
**Core Implementation:** [MamdaniFuzzyStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/MamdaniFuzzyStrategy.kt) | [HybridEnsembleStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/HybridEnsembleStrategy.kt)  
**Target Audience:** Report authors, examiners, and peer developers

---

## 1. What Is Fuzziness & Why Wi-Fi Fingerprinting Is Inherently Fuzzy

### 1.1 The Physical Problem: Signal Readings Are Never Crisp
In textbook classical logic (**crisp logic**), a proposition is strictly binary (`0` or `1`): either `-58 dBm` is `STRONG`, or it is `NOT STRONG`. If a room boundary is defined as `RSSI >= -57 dBm`, then `-57 dBm` returns `True` (`1.0`) while `-58 dBm` — a difference of just `1 dB` — drops abruptly to `False` (`0.0`).

Real indoor 802.11 Wi-Fi radio propagation violates crisp boundaries completely. Across **605,324+ unthrottled ESP32/ESP8266 RF measurements** ([wifi_measurements_all_20261104_222103.csv](file:///media/vithurshan/vithu/wifi_measurements_all_20261104_222103.csv)) and high-iteration smartphone surveys ($N = 329\text{--}383$ scans/spot in [distribution_plots/](file:///media/vithurshan/vithu/mc/distribution_plots/)), we observed that the RSSI received at a fixed physical spot **does not follow a clean, unique, unimodal normal distribution**:

1. **Double-Headed (Bimodal) Distributions ($BC > 0.555$):**
   - Observed in smartphone surveys (`study_room` peaks at `-62 dBm` and `-56 dBm`; `bedroom` `BC = 0.750` with clusters at `-52 dBm` and `-63 dBm`) and ESP32/ESP8266 logs (`Spot_1` ESP8266 `BC = 0.973`, `Spot_6` ESP32 `BC = 0.835–0.989`).
   - Caused physically by **two-state human body shadowing** ($6\text{--}15\text{ dB}$ attenuation at $2.4\text{ GHz}$), **Simple Harmonic Motion (SHM) / Arcsine turning-point dwelling** across standing-wave nodes ($\lambda/2 \approx 6.25\text{ cm}$), **AP automatic channel hopping** (Ch 2 $\leftrightarrow$ Ch 5), and multipath lobe switching.
2. **Left-Skewed Distributions ($\gamma_1 < -0.5$):**
   - Observed in `Spot_1` (`-1.10`), `Spot_2` (`-2.15`), `Spot_3` (`-4.46`), `storage_room` (`-1.78`), and `spot1_hall` (`-1.87`).
   - Caused by taking the logarithmic $\text{RSSI} = 20\log_{10}(R)$ of Rician/Rayleigh multipath envelopes: constructive peaks are capped near the free-space LOS ceiling, while destructive cancellations stretch into a long negative tail.
3. **Right-Skewed Distributions ($\gamma_1 > +0.5$):**
   - Observed near the receiver sensitivity floor (`-90` to `-96 dBm`, e.g., `Spot_1` `Redmi Note 14 Pro+` $\gamma_1 = +1.34$), where weak fades drop below `-96 dBm` and are censored while occasional reflections form an upper tail.

### 1.2 Fuzziness as the Unifying Property
Because every room exhibits a **different, irregular distribution shape**, a single raw RSSI reading is **ambiguous across multiple spots**:
- A single reading of `AP1 = -58 dBm` might come from the lower tail of `Study Room`, the center of `Hall`, or the constructive peak of `Bedroom`.
- **Fuzzy Set Theory** (Zadeh, 1965) formalizes this ambiguity directly: instead of forcing `-58 dBm` into a single discrete bucket or collapsing a spot to one rigid arithmetic average, each RSSI value holds a **continuous degree of membership $\mu_T(x) \in [0.0, 1.0]$** across overlapping linguistic concepts (e.g., `0.33 GOOD` and `0.67 MODERATE`).

This is why we paired **Distance-Weighted $k$-NN (WKNN)** with a **Mamdani Fuzzy Inference System (FIS)** inside our localization architecture ([HybridEnsembleStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/HybridEnsembleStrategy.kt)): WKNN captures raw geometric proximity in $M$-dimensional signal space, while Mamdani FIS performs interpretable, bounded linguistic reasoning over uncertain RF states.

---

## 2. Why Mamdani FIS Over Other Fuzzy & Baseline Systems

| Method | How It Models Signal Uncertainty | Why Chosen or Rejected for Mobile Indoor Localization |
| :--- | :--- | :--- |
| **Crisp `IF–THEN` Rules** | Hard thresholds (`-57 dBm` = True, `-58 dBm` = False) | **Rejected:** A `1 dB` multipath jitter breaks the entire rule (`0.0`). |
| **3D Empirical Fuzzy Matrix** ([FuzzyMatrixStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/FuzzyMatrixStrategy.kt)) | Raw per-integer histogram PMF $\mu(r) = \frac{\text{count}(r)}{N}$ with $\pm 2\text{ dB}$ dilation | **Baseline only (`41.5%` pooled):** Suffers a **zero-probability cliff** when signals drift $> 2\text{ dB}$ (`10.0%` after 24.5h) and sum-to-1 scaling unfairly penalizes wide/bimodal spots. |
| **Takagi–Sugeno–Kang (TSK FIS)** | Fuzzy `IF` inputs, **crisp linear equations** in `THEN` ($y = a_1 x_1 + a_2 x_2 + c$) | **Not chosen:** Indoor RSSI $\to (x,y)$ is **non-monotonic** across concrete walls and corridors; linear consequent hyperplanes do not generalize cleanly across multi-room discontinuities and lose spatial rule transparency. |
| **Weighted $k$-NN (WKNN)** ([KnnStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/KnnStrategy.kt)) | Inverse-square Euclidean distance across individual scan vectors | **Primary Geometric Engine (`59.2%–86.9%`):** Strong metric precision, but black-box (`500` vector comparisons) and unbounded squared errors when 1 AP experiences a `-15 dB` body shadow. |
| **Mamdani FIS** ([MamdaniFuzzyStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/MamdaniFuzzyStrategy.kt)) | **Fuzzy `IF` antecedents AND fuzzy `THEN` spatial sets** with COG defuzzification | **Chosen Fuzzy Engine:** Human-readable `IF–THEN` rules, bounded `[0, 1]` tolerance per AP (prevents single-AP squared-error dominance), zero tuning parameters, and outputs both a discrete spot and continuous $(x^*, y^*)$ coordinates in metres. |

---

## 3. Input Universe & The 9-Term Ruspini Membership Partition

The continuous input variable (**Universe of Discourse**) for every Access Point is physical received signal strength:
$$x = \text{RSSI} \in [-100, 0]\text{ dBm}$$

We partition this shared global universe into **9 overlapping piecewise-linear linguistic terms** with **`6 dB` peak spacing** and **50% adjacent overlap** ([FuzzyRssiTerm](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/MamdaniFuzzyStrategy.kt#L14-L81)):

| # | Linguistic Term | Shape | Parameters `(a, b, c)` / `(a, b, c, d)` (dBm) | Peak ($\mu = 1.0$) | Physical Rationale |
| :-: | :--- | :--- | :--- | :---: | :--- |
| **1** | `UNHEARD` | Left Trapezoid | `(-200, -200, -96, -90)` or `null` | $\le -96$ | Below chipset noise/sensitivity floor (`-95` to `-96 dBm`) |
| **2** | `EXTREMELY_WEAK` | Triangle | `(-96, -90, -84)` | `-90` | Fringe edge-of-coverage reception |
| **3** | `VERY_WEAK` | Triangle | `(-90, -84, -78)` | `-84` | Multi-wall NLOS attenuated signal |
| **4** | `WEAK` | Triangle | `(-84, -78, -72)` | `-78` | Heavy NLOS indoor link |
| **5** | `FAIR` | Triangle | `(-78, -72, -66)` | `-72` | Moderate NLOS link |
| **6** | `MODERATE` | Triangle | `(-72, -66, -60)` | `-66` | Mid-range indoor corridor link |
| **7** | `GOOD` | Triangle | `(-66, -60, -54)` | `-60` | Clear nearby-room reception |
| **8** | `STRONG` | Triangle | `(-60, -54, -48)` | `-54` | Near-AP / open-hallway reception |
| **9** | `VERY_STRONG` | Right Trapezoid | `(-54, -48, 0, 0)` | $\ge -48$ | Direct Line-of-Sight near router (`-48` to `-20 dBm`) |

### Mathematical Membership Equations
- **Triangular membership** $\mu_{\text{tri}}(x; a, b, c)$:
  $$\mu_{\text{tri}}(x; a, b, c) = \max\!\left(0,\; \min\!\left(\frac{x - a}{b - a},\; \frac{c - x}{c - b}\right)\right)$$
- **Trapezoidal shoulder membership** $\mu_{\text{trap}}(x; a, b, c, d)$:
  $$\mu_{\text{trap}}(x; a, b, c, d) = \max\!\left(0,\; \min\!\left(\frac{x - a}{b - a},\; 1,\; \frac{d - x}{d - c}\right)\right)$$

### Why This Exact Partition?
1. **Ruspini Partition Property:** Because adjacent triangles overlap at exactly `50%` ($\mu = 0.5$ at midpoints `-93, -87, ..., -51 dBm`), at every integer or real dBm value $x$, at most two terms are active and their memberships always sum to **`1.0`**:
   $$\sum_{T \in \text{Terms}} \mu_T(x) = 1.0 \quad \forall x \in [-100, 0]$$
   There are zero blind spots ("dead zones") anywhere across the Wi-Fi dynamic range.
2. **Physical `6 dB` Width:** Our pre-experiments measured stationary indoor RSSI standard deviations of $\sigma \approx 1.5\text{--}3.5\text{ dB}$ ($\pm 2\sigma \approx \pm 6\text{ dB}$). A `6 dB` half-width matches normal multipath jitter while still separating rooms `2 m` apart (`5–10 dB` path-loss gradient).
3. **Why Trapezoids at the Ends:** A signal weaker than `-96 dBm` is still completely `UNHEARD` ($\mu = 1.0$), and a signal stronger than `-48 dBm` (e.g. `-35 dBm`) is still `VERY_STRONG` ($\mu = 1.0$).

---

## 4. Phase 1: Offline Surveying Mode (Rule Base Generation)

During offline surveying, the user stands (or sweeps the phone within a ~50 cm radius) at each reference spot $S_j$ with known coordinates $(x_j, y_j)$ and records $N$ raw scans (e.g., $N = 20$ or $30$). **All raw RSSI readings are preserved** (`[r_1, r_2, ..., r_k]`) without discarding outliers.

### Step-by-Step Rule Mining Algorithm (`buildModel`)

1. **Discover AP Universe:** Collect all unique BSSIDs across all surveyed spots: $\mathcal{A} = \{a_1, a_2, \dots, a_M\}$.
2. **Evaluate Presence Rate per `(Spot, AP)`:**
   $$\text{presenceRate}(S_j, a) = \frac{|\text{rawReadings}(S_j, a)|}{N_{\text{total}}(S_j)}$$
   - If the AP was never detected or $\text{presenceRate} < 0.20$ (heard in $<20\%$ of scans), assign antecedent **`UNHEARD`**.
3. **Aggregate Raw Scans into One Dominant Linguistic Term (`MEDIAN` Selection):**
   - Sort the raw readings $r_{(1)} \le r_{(2)} \le \dots \le r_{(k)}$ and compute the **sample median**:
     $$r_{\text{med}} = \begin{cases} r_{((k+1)/2)}, & k \text{ odd} \\ \lfloor (r_{(k/2)} + r_{(k/2+1)}) / 2 \rfloor, & k \text{ even} \end{cases}$$
   - Select the active linguistic term $T^*_{j,a} \neq \text{UNHEARD}$ maximizing $\mu_T(r_{\text{med}})$.
4. **Emit One Human-Readable `IF–THEN` Rule per Spot:**
   $$R_j:\; \mathbf{IF}\; (AP_1 \text{ is } T^*_{j,1}) \;\mathbf{AND}\; (AP_2 \text{ is } T^*_{j,2}) \;\mathbf{AND}\; \dots \;\mathbf{THEN}\; \text{Location is } S_j\,(x_j, y_j)$$
   Antecedents are ordered by descending `presenceRate` so the strongest, most reliable APs appear first in the rule viewer (`showMamdaniRulesDialog()`).

### Why We Selected `MEDIAN` Over `MEAN` Membership and `MODE`

In [MamdaniFuzzyStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/MamdaniFuzzyStrategy.kt#L121-L260), we implemented all three rule-aggregation methods (`MEAN` membership, `MEDIAN`, and `MODE`) and benchmarked them head-to-head across **493 real trials** spanning 5 datasets:

| Dataset | Trials | `Mean` Membership | **`Median`** ⭐ | `Mode` |
| :--- | :---: | :---: | :---: | :---: |
| Exp2 Same-Device ($N=20$, Nov 28) | 99 | **70.7%** | **70.7%** | 69.7% |
| Exp2 Cross-Device (`-8 dB` Calib) | 34 | 38.2% | **52.9%** | 44.1% |
| Base 10-Spot Corridor (Day 1 + Day 2) | 100 | 18.0% | 25.0% | **29.0%** |
| Exp3 Inter-Room + Outside ($N=20$, Dec 1) | 100 | 62.0% | **69.0%** | **69.0%** |
| Exp4 Intra-Room 2m/1m Grid ($N=30$, Dec 1) | 160 | 58.1% | 58.1% | 58.1% |
| **POOLED TOTAL** | **493** | **51.9%** (`256/493`) | **55.8%** (`275/493`) | **55.8%** (`275/493`) |

**Two concrete reasons why `MEDIAN` is our primary decision maker:**
1. **Eliminates Trapezoidal Shoulder Bias (`Mean` flaw):** In the 9-term partition, `STRONG` is a bounded triangle `(-60, -54, -48)` while `VERY_STRONG` is an open-ended trapezoid pinned at `1.0` for all values $\ge -48\text{ dBm}$. Whenever a spot near `-51 dBm` receives a few stronger `-45 dBm` spikes, those spikes earn `1.0` in `VERY_STRONG` and `0.0` in `STRONG`, inflating `Mean` membership into `VERY_STRONG` and causing rule collisions (e.g., `Hall` dropped to **`0.0%`** under `Mean` in Exp3, while `Median` scored **`80.0%`**).
2. **Immune to Small-Sample Quantization Ties (`Mode` flaw):** Although `Mode` ties `Median` at `55.8%` pooled, integer `Mode` is sensitive to random 1-dB bin ties when $N=20\text{--}30$ or while swinging the phone 50 cm, and dropped behind `Median` on cross-device transfer (`44.1%` vs. `52.9%`) and Exp2 (`69.7%` vs. `70.7%`). `Median` is always unique, outlier-resistant, and unbiased.

---

## 5. Phase 2: Online Inferencing Mode (Complete 5-Stage Mamdani Pipeline)

When the user taps **Locate** (or runs an Experiment trial), a crisp live RSSI scan vector $\mathbf{q} = \{q_1, q_2, \dots, q_M\}$ (with optional temporal median smoothing and one-spot cross-device offset correction applied beforehand) enters the 5-stage Mamdani pipeline:

```text
  Crisp Live RSSI Vector q = {AP_1: q_1, AP_2: q_2, ...} (in dBm)
       │
       ▼  STAGE 1: FUZZIFICATION
       │    Evaluate μ_T(q_a) ∈ [0, 1] across all 9 Ruspini sets for each AP
       │
       ▼  STAGE 2: RULE EVALUATION (INFERENCE)
       │    For each spot rule R_j:
       │      strictMin_j = min_a μ_{T*_{j,a}}(q_a)        (Mamdani Min t-norm)
       │      meanDeg_j   = avg_a μ_{T*_{j,a}}(q_a)        (Compensatory average)
       │      α_j = 0.80 * strictMin_j + 0.20 * meanDeg_j  (if any strictMin > 0)
       │            else meanDeg_j                         (Soft-AND fallback)
       │
       ▼  STAGE 3: IMPLICATION (MIN-CLIPPING)
       │    Clip each spot's triangular spatial consequent (spread ±2.0 m) at α_j:
       │      μ'_j(z) = min(α_j, tri(z; c_j - 2.0, c_j, c_j + 2.0))
       │
       ▼  STAGE 4: AGGREGATION (MAX-UNION)
       │    Merge all clipped spatial triangles over continuous X and Y axes:
       │      μ_agg(z) = max_j μ'_j(z)
       │
       ▼  STAGE 5: DEFUZZIFICATION (CENTER OF GRAVITY / CENTROID)
       │    Numerical integration at Δz = 0.1 m step:
       │      z* = Σ(z · μ_agg(z)) / Σ(μ_agg(z))
       │
       ▼  FINAL OUTPUT
            • Predicted Spot Label: S* = argmax_j α_j  (with firing margin α_(1) - α_(2))
            • Continuous 2D Estimate: (x*, y*) metres
```

### Key Implementation Details in Stages 2–5

1. **Active Antecedent Filtering (Stage 2):** For rule $R_j$, only APs that are either *detected in the live query* or *expected by the rule* (`term != UNHEARD`) are evaluated. Thus, a mutually absent third-party AP never penalizes any room.
2. **80/20 Tie-Break + Compensatory Soft-AND Fallback (Stage 2):**
   - Classic strict `min` can produce ties when one shared borderline AP caps two rules at `0.33`, or return `0.0` for *every* room if one AP experiences a sudden `-15 dB` blockage.
   - Blending `0.80 * strictMin + 0.20 * meanDeg` preserves Mamdani's conjunctive `AND` semantics while letting the other APs break exact ties; if *all* rules have `strictMin == 0`, the system smoothly falls back to `meanDeg` so localization never returns `None`.
3. **Implication, Aggregation & Centroid Defuzzification (Stages 3–5):**
   - Each spot $S_j$ has an output triangular fuzzy set centered at its survey coordinate $x_j$ (and independently $y_j$) with half-width `outputSpreadMeters = 2.0 m`.
   - Each triangle is clipped at height $\alpha_j$ (`min`), unioned via `max`, and numerically integrated over `[minCoord - 2.0, maxCoord + 2.0]` in `0.1 m` increments to yield the **Center of Gravity $(x^*, y^*)$**.

---

## 6. Complete Hand-Traceable Numerical Example

Suppose two rooms are surveyed (`outputSpreadMeters = 2.0 m`):
- **Rule $R_1$ (`Hall`, $(2.0, 1.0)\text{ m}$):** `IF AP1 is STRONG (-60,-54,-48) AND AP2 is GOOD (-66,-60,-54) THEN Hall`
- **Rule $R_2$ (`Bedroom`, $(6.0, 4.0)\text{ m}$):** `IF AP1 is GOOD (-66,-60,-54) AND AP2 is MODERATE (-72,-66,-60) THEN Bedroom`

Live scan arrives: **`AP1 = -56 dBm`**, **`AP2 = -61 dBm`**.

1. **Fuzzification:**
   - `AP1 = -56 dBm`: $\mu_{\text{STRONG}}(-56) = \frac{-56 - (-60)}{6} = 0.667$, $\mu_{\text{GOOD}}(-56) = \frac{-54 - (-56)}{6} = 0.333$.
   - `AP2 = -61 dBm`: $\mu_{\text{GOOD}}(-61) = \frac{-61 - (-66)}{6} = 0.833$, $\mu_{\text{MODERATE}}(-61) = \frac{-60 - (-61)}{6} = 0.167$.
2. **Rule Evaluation:**
   - $R_1$ (`Hall`): $\min(0.667, 0.833) = 0.667$, $\text{avg} = 0.750 \implies \alpha_1 = 0.80(0.667) + 0.20(0.750) = \mathbf{0.6833}$.
   - $R_2$ (`Bedroom`): $\min(0.333, 0.167) = 0.167$, $\text{avg} = 0.250 \implies \alpha_2 = 0.80(0.167) + 0.20(0.250) = \mathbf{0.1833}$.
3. **Implication & Aggregation (over $X$):**
   - `Hall` triangle `(0.0, 2.0, 4.0)` is clipped at `0.6833`.
   - `Bedroom` triangle `(4.0, 6.0, 8.0)` is clipped at `0.1833`.
   - $\mu_{\text{agg}}(x) = \max(\mu'_{\text{Hall}}(x), \mu'_{\text{Bedroom}}(x))$.
4. **Defuzzification & Decision:**
   - Winning spot: **`Hall`** ($\alpha_1 = 0.6833 > \alpha_2 = 0.1833$, firing margin $= +0.5000$).
   - COG $x^*$ is pulled slightly from `2.0 m` toward `Bedroom` ($x^* \approx 2.9\text{ m}$), reflecting the `0.1833` secondary firing weight.

---

## 7. Integration with Smart Hybrid & Linguistic Granularity Guidelines

1. **Smart Hybrid Ensemble (`WKNN + Mamdani Median`):**
   In [HybridEnsembleStrategy.kt](file:///media/vithurshan/vithu/mc/app/src/main/java/com/example/wififingerprint/strategy/HybridEnsembleStrategy.kt), normalized inverse-square WKNN probabilities (`55%`) are fused with normalized Mamdani FIS (`MEDIAN`) rule activations (`45%`), and 2D coordinates are blended proportionally (`0.55 * coord_WKNN + 0.45 * coord_Mamdani`). As shown in our intra-room experiment (`Exp4`), Smart Hybrid achieved **`85.6%`** (`0.68 m` mean error), rescuing Mamdani on dense rule-collision spots (`spot5: 0% -> 90%`) while preserving fuzzy stability.
2. **Granularity Rule for Future Extensions:**
   Our linguistic-term sweep (`9, 12, 16, 20, 24` terms) demonstrated that optimal triangle half-width $\Delta$ depends on spatial density:
   - **Inter-room / large-scale ($2\text{--}10\text{ m}$ spacing):** **`9–12` terms (`6.0 dB` spacing)** is optimal (`67%–69%`), absorbing walk-in multipath variance without overfitting. Extending the upper ceiling from `-48 dBm` to `-30 dBm` (`12` terms) eliminates strong-signal trapezoid collisions.
   - **Dense intra-room ($1\text{--}2\text{ m}$ open-room grid):** **`16` terms (`4.3 dB` spacing, `-90..-30 dBm`)** boosted Mamdani accuracy from `58.1%` to **`83.1%`** (`0.73 m` error), whereas pushing to `20–24` terms (`\le 3.3 dB`) overfits to scan noise.
