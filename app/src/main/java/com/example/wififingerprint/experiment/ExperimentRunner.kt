package com.example.wififingerprint.experiment

import android.os.Handler
import android.os.Looper
import com.example.wififingerprint.strategy.FuzzyMatrixStrategy
import com.example.wififingerprint.strategy.HybridEnsembleStrategy
import com.example.wififingerprint.strategy.KnnStrategy
import com.example.wififingerprint.strategy.LiveQueryScan
import com.example.wififingerprint.strategy.MamdaniFuzzyStrategy
import com.example.wififingerprint.strategy.PatternStrategy
import kotlin.math.roundToInt
import kotlin.math.sqrt

interface ExperimentListener {
    fun onScanProgress(trialIndex: Int, totalTrials: Int, scanIndex: Int, totalScans: Int)
    fun onTrialCompleted(result: ExperimentIterationResult, stats: ExperimentSummaryStats)
    fun onExperimentFinished(stats: ExperimentSummaryStats)
    fun onExperimentAborted(completedTrials: Int)
    fun onLog(message: String)
    fun requestWifiScan(): Boolean
}

class ExperimentRunner(
    private val knnStrategy: KnnStrategy,
    private val fuzzyMatrixStrategy: FuzzyMatrixStrategy,
    private val csvManager: ExperimentCsvManager,
    private val listener: ExperimentListener,
    private val queryPreprocessor: ((LiveQueryScan) -> LiveQueryScan)? = null,
    private val patternStrategy: PatternStrategy? = null,
    private val mamdaniFuzzyStrategy: MamdaniFuzzyStrategy? = null,
    private val mamdaniMedianStrategy: MamdaniFuzzyStrategy? = null,
    private val mamdaniModeStrategy: MamdaniFuzzyStrategy? = null,
    private val hybridStrategy: HybridEnsembleStrategy? = null
) {
    private val handler = Handler(Looper.getMainLooper())
    private var config: ExperimentConfig = ExperimentConfig()

    var isRunning: Boolean = false
        private set

    private var currentTrialIndex = 0
    private var currentScanIndex = 0
    private val trialSampleBuffer = mutableMapOf<String, MutableList<Int>>()
    private val trialBssidToSsid = mutableMapOf<String, String>()
    private val sessionResults = mutableListOf<ExperimentIterationResult>()

    /**
     * Starts a batch experiment run with the specified configuration.
     */
    fun startExperiment(experimentConfig: ExperimentConfig) {
        if (isRunning) return
        this.config = experimentConfig
        this.isRunning = true
        this.currentTrialIndex = 1
        this.currentScanIndex = 0
        this.trialSampleBuffer.clear()
        this.trialBssidToSsid.clear()
        this.sessionResults.clear()

        listener.onLog("\n========================================\n")
        listener.onLog("🔬 Starting Experiment Run at '${config.actualSpot}' (${config.separationMeters}m separation)\n")
        listener.onLog("• Target Trials: ${config.totalTrials} (averaging ${config.locateScansPerTrial} scans each)\n")
        listener.onLog("• Ground Truth: (${config.actualX}m, ${config.actualY}m)\n")
        listener.onLog("========================================\n\n")

        triggerNextScan()
    }

    /**
     * Halts an active experiment run.
     */
    fun stopExperiment() {
        if (!isRunning) return
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        val completed = sessionResults.size
        listener.onLog("\n⏹️ Experiment aborted by user after $completed trial(s).\n")
        listener.onExperimentAborted(completed)
    }

    /**
     * Called by MainActivity when a fresh Wi-Fi scan finishes.
     */
    fun onScanResultsAvailable(
        scanMap: Map<String, Int>,
        bssidToSsid: Map<String, String>
    ) {
        if (!isRunning) return

        currentScanIndex++
        trialBssidToSsid.putAll(bssidToSsid)

        for ((bssid, rssi) in scanMap) {
            trialSampleBuffer.getOrPut(bssid) { mutableListOf() }.add(rssi)
        }

        listener.onScanProgress(
            trialIndex = currentTrialIndex,
            totalTrials = config.totalTrials,
            scanIndex = currentScanIndex,
            totalScans = config.locateScansPerTrial
        )

        if (currentScanIndex < config.locateScansPerTrial) {
            // Need more scans for current locate estimation
            handler.postDelayed({
                if (isRunning) triggerNextScan()
            }, 1200)
        } else {
            // Trial completed: evaluate localization
            processCompletedTrial()
        }
    }

    private fun triggerNextScan() {
        if (!isRunning) return
        val started = listener.requestWifiScan()
        if (!started) {
            // Retry after delay if Wi-Fi manager rejected startScan
            handler.postDelayed({
                if (isRunning) triggerNextScan()
            }, 1500)
        }
    }

    private fun processCompletedTrial() {
        val averagedFingerprint = trialSampleBuffer.mapValues { (_, readings) ->
            readings.average().roundToInt()
        }

        val rawQuery = LiveQueryScan(averagedFingerprint, trialBssidToSsid)
        val query = queryPreprocessor?.invoke(rawQuery) ?: rawQuery

        // Evaluate all strategies (Pattern uses rawQuery; k-NN, Fuzzy Matrix, Mamdani FIS variants & Hybrid use calibrated query)
        val knnRes = knnStrategy.infer(query)
        val fuzzyRes = fuzzyMatrixStrategy.infer(query)
        val patternRes = patternStrategy?.infer(rawQuery)
        val mamdaniRes = mamdaniFuzzyStrategy?.infer(query)
        val mamdaniMedianRes = mamdaniMedianStrategy?.infer(query)
        val mamdaniModeRes = mamdaniModeStrategy?.infer(query)
        val hybridRes = hybridStrategy?.infer(query)

        val knnSpot = knnRes.predictedSpot ?: "Unknown"
        val fuzzySpot = fuzzyRes.predictedSpot ?: "Unknown"
        val patternSpot = patternRes?.predictedSpot ?: ""
        val mamdaniSpot = mamdaniRes?.predictedSpot ?: ""
        val mamdaniMedianSpot = mamdaniMedianRes?.predictedSpot ?: ""
        val mamdaniModeSpot = mamdaniModeRes?.predictedSpot ?: ""
        val hybridSpot = hybridRes?.predictedSpot ?: ""

        // Compute 2D coordinate predictions and metric Euclidean errors
        val knnCoords = knnStrategy.estimateCoordinatesMetres(query)
            ?: KnnStrategy.getCoordinatesForSpot(knnSpot)
            ?: Pair(0.0, 0.0)

        val fuzzyCoords = fuzzyMatrixStrategy.getCoordinatesForSpot(fuzzySpot)
            ?: KnnStrategy.getCoordinatesForSpot(fuzzySpot)
            ?: Pair(0.0, 0.0)

        val patternCoords = if (patternSpot.isNotBlank()) {
            fuzzyMatrixStrategy.getCoordinatesForSpot(patternSpot)
                ?: KnnStrategy.getCoordinatesForSpot(patternSpot)
                ?: Pair(0.0, 0.0)
        } else {
            Pair(0.0, 0.0)
        }

        val mamdaniCoords = if (mamdaniSpot.isNotBlank()) {
            mamdaniFuzzyStrategy?.lastEstimatedCoords
                ?: mamdaniFuzzyStrategy?.getCoordinatesForSpot(mamdaniSpot)
                ?: KnnStrategy.getCoordinatesForSpot(mamdaniSpot)
                ?: Pair(0.0, 0.0)
        } else {
            Pair(0.0, 0.0)
        }

        val mamdaniMedianCoords = if (mamdaniMedianSpot.isNotBlank()) {
            mamdaniMedianStrategy?.lastEstimatedCoords
                ?: mamdaniMedianStrategy?.getCoordinatesForSpot(mamdaniMedianSpot)
                ?: KnnStrategy.getCoordinatesForSpot(mamdaniMedianSpot)
                ?: Pair(0.0, 0.0)
        } else {
            Pair(0.0, 0.0)
        }

        val mamdaniModeCoords = if (mamdaniModeSpot.isNotBlank()) {
            mamdaniModeStrategy?.lastEstimatedCoords
                ?: mamdaniModeStrategy?.getCoordinatesForSpot(mamdaniModeSpot)
                ?: KnnStrategy.getCoordinatesForSpot(mamdaniModeSpot)
                ?: Pair(0.0, 0.0)
        } else {
            Pair(0.0, 0.0)
        }

        val hybridCoords = if (hybridSpot.isNotBlank()) {
            hybridStrategy?.lastEstimatedCoords
                ?: KnnStrategy.getCoordinatesForSpot(hybridSpot)
                ?: Pair(0.0, 0.0)
        } else {
            Pair(0.0, 0.0)
        }

        val dxKnn = config.actualX - knnCoords.first
        val dyKnn = config.actualY - knnCoords.second
        val knnError = sqrt(dxKnn * dxKnn + dyKnn * dyKnn)

        val dxFuzzy = config.actualX - fuzzyCoords.first
        val dyFuzzy = config.actualY - fuzzyCoords.second
        val fuzzyError = sqrt(dxFuzzy * dxFuzzy + dyFuzzy * dyFuzzy)

        val dxPattern = config.actualX - patternCoords.first
        val dyPattern = config.actualY - patternCoords.second
        val patternError = if (patternSpot.isNotBlank()) sqrt(dxPattern * dxPattern + dyPattern * dyPattern) else 0.0

        val dxMamdani = config.actualX - mamdaniCoords.first
        val dyMamdani = config.actualY - mamdaniCoords.second
        val mamdaniError = if (mamdaniSpot.isNotBlank()) sqrt(dxMamdani * dxMamdani + dyMamdani * dyMamdani) else 0.0

        val dxMamdaniMed = config.actualX - mamdaniMedianCoords.first
        val dyMamdaniMed = config.actualY - mamdaniMedianCoords.second
        val mamdaniMedianError = if (mamdaniMedianSpot.isNotBlank()) sqrt(dxMamdaniMed * dxMamdaniMed + dyMamdaniMed * dyMamdaniMed) else 0.0

        val dxMamdaniMod = config.actualX - mamdaniModeCoords.first
        val dyMamdaniMod = config.actualY - mamdaniModeCoords.second
        val mamdaniModeError = if (mamdaniModeSpot.isNotBlank()) sqrt(dxMamdaniMod * dxMamdaniMod + dyMamdaniMod * dyMamdaniMod) else 0.0

        val dxHybrid = config.actualX - hybridCoords.first
        val dyHybrid = config.actualY - hybridCoords.second
        val hybridError = if (hybridSpot.isNotBlank()) sqrt(dxHybrid * dxHybrid + dyHybrid * dyHybrid) else 0.0

        val iterResult = ExperimentIterationResult.create(
            separationMeters = config.separationMeters,
            trialIndex = currentTrialIndex,
            totalTrials = config.totalTrials,
            locateScans = config.locateScansPerTrial,
            actualSpot = config.actualSpot,
            actualX = config.actualX,
            actualY = config.actualY,
            knnPredSpot = knnSpot,
            knnPredX = knnCoords.first,
            knnPredY = knnCoords.second,
            knnErrorMeters = knnError,
            fuzzyPredSpot = fuzzySpot,
            fuzzyPredX = fuzzyCoords.first,
            fuzzyPredY = fuzzyCoords.second,
            fuzzyErrorMeters = fuzzyError,
            rawSignalsMap = averagedFingerprint,
            patternPredSpot = patternSpot,
            patternPredX = patternCoords.first,
            patternPredY = patternCoords.second,
            patternErrorMeters = patternError,
            mamdaniPredSpot = mamdaniSpot,
            mamdaniPredX = mamdaniCoords.first,
            mamdaniPredY = mamdaniCoords.second,
            mamdaniErrorMeters = mamdaniError,
            mamdaniMedianPredSpot = mamdaniMedianSpot,
            mamdaniMedianPredX = mamdaniMedianCoords.first,
            mamdaniMedianPredY = mamdaniMedianCoords.second,
            mamdaniMedianErrorMeters = mamdaniMedianError,
            mamdaniModePredSpot = mamdaniModeSpot,
            mamdaniModePredX = mamdaniModeCoords.first,
            mamdaniModePredY = mamdaniModeCoords.second,
            mamdaniModeErrorMeters = mamdaniModeError,
            hybridPredSpot = hybridSpot,
            hybridPredX = hybridCoords.first,
            hybridPredY = hybridCoords.second,
            hybridErrorMeters = hybridError
        )

        csvManager.appendResult(iterResult)
        sessionResults.add(iterResult)

        val stats = computeRunningStats()
        listener.onTrialCompleted(iterResult, stats)

        val knnMatchIcon = if (iterResult.knnCorrect) "✅" else "❌"
        val fuzzyMatchIcon = if (iterResult.fuzzyCorrect) "✅" else "❌"
        val patMatchIcon = if (iterResult.patternCorrect) "✅" else "❌"
        val mamMatchIcon = if (iterResult.mamdaniCorrect) "✅" else "❌"
        val mamMedIcon = if (iterResult.mamdaniMedianCorrect) "✅" else "❌"
        val mamModIcon = if (iterResult.mamdaniModeCorrect) "✅" else "❌"
        val hybIcon = if (iterResult.hybridCorrect) "✅" else "❌"

        listener.onLog("Trial ${currentTrialIndex}/${config.totalTrials}: " +
                "k-NN=$knnSpot $knnMatchIcon (${"%.2f".format(knnError)}m) | " +
                "Matrix=$fuzzySpot $fuzzyMatchIcon (${"%.2f".format(fuzzyError)}m)" +
                (if (patternSpot.isNotBlank()) " | Pattern=$patternSpot $patMatchIcon (${"%.2f".format(patternError)}m)" else "") +
                (if (mamdaniSpot.isNotBlank()) " | M(Mean)=$mamdaniSpot $mamMatchIcon (${"%.2f".format(mamdaniError)}m)" else "") +
                (if (mamdaniMedianSpot.isNotBlank()) " | M(Med)=$mamdaniMedianSpot $mamMedIcon (${"%.2f".format(mamdaniMedianError)}m)" else "") +
                (if (mamdaniModeSpot.isNotBlank()) " | M(Mode)=$mamdaniModeSpot $mamModIcon (${"%.2f".format(mamdaniModeError)}m)" else "") +
                (if (hybridSpot.isNotBlank()) " | Hybrid=$hybridSpot $hybIcon (${"%.2f".format(hybridError)}m)" else "") +
                "\n")

        if (currentTrialIndex < config.totalTrials) {
            currentTrialIndex++
            currentScanIndex = 0
            trialSampleBuffer.clear()
            trialBssidToSsid.clear()

            handler.postDelayed({
                if (isRunning) triggerNextScan()
            }, 1200)
        } else {
            isRunning = false
            listener.onLog("\n========================================\n")
            listener.onLog("🎉 Experiment Finished! (${sessionResults.size} trials)\n")
            listener.onLog("• k-NN Accuracy:           ${"%.1f".format(stats.knnAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.knnAvgErrorMeters)}m)\n")
            listener.onLog("• Matrix Accuracy:         ${"%.1f".format(stats.fuzzyAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.fuzzyAvgErrorMeters)}m)\n")
            if (patternStrategy != null) {
                listener.onLog("• Pattern Accuracy:        ${"%.1f".format(stats.patternAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.patternAvgErrorMeters)}m)\n")
            }
            if (mamdaniFuzzyStrategy != null) {
                listener.onLog("• Mamdani (Mean) Acc:      ${"%.1f".format(stats.mamdaniAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.mamdaniAvgErrorMeters)}m)\n")
            }
            if (mamdaniMedianStrategy != null) {
                listener.onLog("• Mamdani (Median) Acc:    ${"%.1f".format(stats.mamdaniMedianAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.mamdaniMedianAvgErrorMeters)}m)\n")
            }
            if (mamdaniModeStrategy != null) {
                listener.onLog("• Mamdani (Mode) Acc:      ${"%.1f".format(stats.mamdaniModeAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.mamdaniModeAvgErrorMeters)}m)\n")
            }
            if (hybridStrategy != null) {
                listener.onLog("• Smart Hybrid Accuracy:   ${"%.1f".format(stats.hybridAccuracyPct)}% (Mean Err: ${"%.2f".format(stats.hybridAvgErrorMeters)}m)\n")
            }
            listener.onLog("💾 Results appended to ${ExperimentCsvManager.EXPERIMENT_CSV_FILE_NAME}\n")
            listener.onLog("========================================\n\n")
            listener.onExperimentFinished(stats)
        }
    }

    private fun computeRunningStats(): ExperimentSummaryStats {
        val total = sessionResults.size
        if (total == 0) {
            return ExperimentSummaryStats(
                separationMeters = config.separationMeters,
                actualSpot = config.actualSpot,
                completedTrials = 0,
                targetTrials = config.totalTrials,
                knnCorrectCount = 0,
                knnAccuracyPct = 0.0,
                knnAvgErrorMeters = 0.0,
                fuzzyCorrectCount = 0,
                fuzzyAccuracyPct = 0.0,
                fuzzyAvgErrorMeters = 0.0
            )
        }

        val knnCorrect = sessionResults.count { it.knnCorrect }
        val fuzzyCorrect = sessionResults.count { it.fuzzyCorrect }
        val patCorrect = sessionResults.count { it.patternCorrect }
        val mamCorrect = sessionResults.count { it.mamdaniCorrect }
        val mamMedCorrect = sessionResults.count { it.mamdaniMedianCorrect }
        val mamModCorrect = sessionResults.count { it.mamdaniModeCorrect }
        val hybCorrect = sessionResults.count { it.hybridCorrect }

        val knnAvgErr = sessionResults.map { it.knnErrorMeters }.average()
        val fuzzyAvgErr = sessionResults.map { it.fuzzyErrorMeters }.average()
        val patAvgErr = sessionResults.map { it.patternErrorMeters }.average()
        val mamAvgErr = sessionResults.map { it.mamdaniErrorMeters }.average()
        val mamMedAvgErr = sessionResults.map { it.mamdaniMedianErrorMeters }.average()
        val mamModAvgErr = sessionResults.map { it.mamdaniModeErrorMeters }.average()
        val hybAvgErr = sessionResults.map { it.hybridErrorMeters }.average()

        return ExperimentSummaryStats(
            separationMeters = config.separationMeters,
            actualSpot = config.actualSpot,
            completedTrials = total,
            targetTrials = config.totalTrials,
            knnCorrectCount = knnCorrect,
            knnAccuracyPct = (knnCorrect.toDouble() / total) * 100.0,
            knnAvgErrorMeters = knnAvgErr,
            fuzzyCorrectCount = fuzzyCorrect,
            fuzzyAccuracyPct = (fuzzyCorrect.toDouble() / total) * 100.0,
            fuzzyAvgErrorMeters = fuzzyAvgErr,
            patternCorrectCount = patCorrect,
            patternAccuracyPct = (patCorrect.toDouble() / total) * 100.0,
            patternAvgErrorMeters = patAvgErr,
            mamdaniCorrectCount = mamCorrect,
            mamdaniAccuracyPct = (mamCorrect.toDouble() / total) * 100.0,
            mamdaniAvgErrorMeters = mamAvgErr,
            mamdaniMedianCorrectCount = mamMedCorrect,
            mamdaniMedianAccuracyPct = (mamMedCorrect.toDouble() / total) * 100.0,
            mamdaniMedianAvgErrorMeters = mamMedAvgErr,
            mamdaniModeCorrectCount = mamModCorrect,
            mamdaniModeAccuracyPct = (mamModCorrect.toDouble() / total) * 100.0,
            mamdaniModeAvgErrorMeters = mamModAvgErr,
            hybridCorrectCount = hybCorrect,
            hybridAccuracyPct = (hybCorrect.toDouble() / total) * 100.0,
            hybridAvgErrorMeters = hybAvgErr
        )
    }
}

