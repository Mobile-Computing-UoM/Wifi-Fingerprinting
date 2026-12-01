package com.example.wififingerprint

import com.example.wififingerprint.strategy.FuzzyRssiTerm
import com.example.wififingerprint.strategy.LiveQueryScan
import com.example.wififingerprint.strategy.MamdaniAggregationMode
import com.example.wififingerprint.strategy.MamdaniFuzzyStrategy
import com.example.wififingerprint.strategy.RawApMeasurement
import com.example.wififingerprint.strategy.RawSurveySpot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MamdaniFuzzyStrategyTest {

    @Test
    fun fuzzificationFormsComplete9TermRuspiniPartition() {
        // Missing AP -> UNHEARD = 1.0
        assertEquals(1.0, FuzzyRssiTerm.UNHEARD.membership(null), 1e-6)
        assertEquals(0.0, FuzzyRssiTerm.VERY_STRONG.membership(null), 1e-6)

        // Verify all 9 peaks
        assertEquals(FuzzyRssiTerm.UNHEARD, FuzzyRssiTerm.dominantTerm(-98))
        assertEquals(FuzzyRssiTerm.EXTREMELY_WEAK, FuzzyRssiTerm.dominantTerm(-90))
        assertEquals(FuzzyRssiTerm.VERY_WEAK, FuzzyRssiTerm.dominantTerm(-84))
        assertEquals(FuzzyRssiTerm.WEAK, FuzzyRssiTerm.dominantTerm(-78))
        assertEquals(FuzzyRssiTerm.FAIR, FuzzyRssiTerm.dominantTerm(-72))
        assertEquals(FuzzyRssiTerm.MODERATE, FuzzyRssiTerm.dominantTerm(-66))
        assertEquals(FuzzyRssiTerm.GOOD, FuzzyRssiTerm.dominantTerm(-60))
        assertEquals(FuzzyRssiTerm.STRONG, FuzzyRssiTerm.dominantTerm(-54))
        assertEquals(FuzzyRssiTerm.VERY_STRONG, FuzzyRssiTerm.dominantTerm(-45))

        // Verify Ruspini partition: sum of memberships == 1.0 for every dBm in [-100, -30]
        for (rssi in -100..-30) {
            val sum = FuzzyRssiTerm.fuzzify(rssi).values.sum()
            assertEquals("Ruspini sum failed at $rssi dBm", 1.0, sum, 1e-6)
        }

        // Boundary overlap: -57 dBm splits 50/50 between GOOD and STRONG
        assertEquals(0.5, FuzzyRssiTerm.GOOD.membership(-57), 1e-6)
        assertEquals(0.5, FuzzyRssiTerm.STRONG.membership(-57), 1e-6)
    }

    @Test
    fun mamdaniInfersCorrectSpotAndDefuzzifiesCoordinates() {
        val spot1 = RawSurveySpot(
            spotLabel = "S1",
            measurements = listOf(
                RawApMeasurement("aa:bb:cc:00:00:01", "AP1", listOf(-46, -47, -45, -48), -46),
                RawApMeasurement("aa:bb:cc:00:00:02", "AP2", listOf(-85, -86, -84, -85), -85)
            ),
            totalScans = 4,
            coordX = 0.0,
            coordY = 0.0
        )
        val spot2 = RawSurveySpot(
            spotLabel = "S2",
            measurements = listOf(
                RawApMeasurement("aa:bb:cc:00:00:01", "AP1", listOf(-73, -72, -74, -73), -73),
                RawApMeasurement("aa:bb:cc:00:00:02", "AP2", listOf(-47, -46, -48, -47), -47)
            ),
            totalScans = 4,
            coordX = 4.0,
            coordY = 2.0
        )

        val strategy = MamdaniFuzzyStrategy()
        strategy.buildModel(listOf(spot1, spot2))

        assertTrue(strategy.isModelLoaded())
        assertEquals(2, strategy.getRules().size)

        // Query clearly at S1
        val queryAtS1 = LiveQueryScan(
            readings = mapOf(
                "aa:bb:cc:00:00:01" to -46,
                "aa:bb:cc:00:00:02" to -85
            )
        )
        val res1 = strategy.infer(queryAtS1)
        assertEquals("S1", res1.predictedSpot)
        val coords1 = strategy.lastEstimatedCoords
        assertNotNull(coords1)
        assertEquals(0.0, coords1!!.first, 0.25)
        assertEquals(0.0, coords1.second, 0.25)

        // Query clearly at S2
        val queryAtS2 = LiveQueryScan(
            readings = mapOf(
                "aa:bb:cc:00:00:01" to -73,
                "aa:bb:cc:00:00:02" to -47
            )
        )
        val res2 = strategy.infer(queryAtS2)
        assertEquals("S2", res2.predictedSpot)
        val coords2 = strategy.lastEstimatedCoords
        assertNotNull(coords2)
        assertEquals(4.0, coords2!!.first, 0.25)
        assertEquals(2.0, coords2.second, 0.25)
    }

    @Test
    fun mamdaniCompensatoryFallbackHandlesOutlierWithoutReturningNull() {
        val spot1 = RawSurveySpot(
            spotLabel = "S1",
            measurements = listOf(
                RawApMeasurement("aa:bb:cc:00:00:01", "AP1", listOf(-45, -46, -45), -45),
                RawApMeasurement("aa:bb:cc:00:00:02", "AP2", listOf(-60, -61, -62), -61)
            ),
            totalScans = 3,
            coordX = 0.0,
            coordY = 0.0
        )
        val spot2 = RawSurveySpot(
            spotLabel = "S2",
            measurements = listOf(
                RawApMeasurement("aa:bb:cc:00:00:01", "AP1", listOf(-85, -86, -84), -85),
                RawApMeasurement("aa:bb:cc:00:00:02", "AP2", listOf(-84, -85, -86), -85)
            ),
            totalScans = 3,
            coordX = 6.0,
            coordY = 0.0
        )

        val strategy = MamdaniFuzzyStrategy()
        strategy.buildModel(listOf(spot1, spot2))

        // AP1 matches S1 strongly (-45), but AP2 has an unexpected huge dropout (-90)
        // Strict min would be 0.0 for all rules; fallback must still predict S1 cleanly.
        val noisyQuery = LiveQueryScan(
            readings = mapOf(
                "aa:bb:cc:00:00:01" to -45,
                "aa:bb:cc:00:00:02" to -90
            )
        )
        val res = strategy.infer(noisyQuery)
        assertNotNull(res.predictedSpot)
        assertEquals("S1", res.predictedSpot)
        assertTrue(strategy.getFormattedRuleBase().contains("MAMDANI FUZZY INFERENCE SYSTEM"))
    }

    @Test
    fun mamdaniAggregationModesCompareMeanMedianAndMode() {
        // Skewed / bimodal samples for S1 AP1:
        // Cluster around -54 (STRONG) + scattered weaker values (-72, -73, -74, -84, -85)
        // Plus one duplicate at -60 (GOOD) -> let's craft a dataset where Mean, Median, and Mode diverge cleanly:
        // Mode = -48 (VERY_STRONG, count 3)
        // Median = -60 (GOOD, middle element of 9 sorted values)
        // Mean membership favors STRONG (-54) because 4 values cluster at -54/-55/-53/-52? Wait:
        // Let's use 11 readings: [-48, -48, -48, -54, -55, -60, -61, -72, -78, -84, -90]
        //   - Mode = -48 -> VERY_STRONG
        //   - Median (index 5) = -60 -> GOOD
        //   - Mean membership: VERY_STRONG gets 3*1.0 + 1*0.0 = 3.0; STRONG gets 1*1.0 + 1*0.833 + 1*0.0 = 1.833 -> wait!
        // Let's make Mean pick STRONG (-54): 4 readings near -54 [-54, -54, -55, -53] -> STRONG = 1 + 1 + 0.83 + 0.83 = 3.67
        // Mode = -48 (5 times? no, then VERY_STRONG gets 5.0!).
        // To make Mean != Mode: Mode is a spike of 3 identical values at -72 (FAIR), while 4 slightly spread values sit at [-55, -54, -53, -52] (STRONG sum = 0.83+1+0.83+0.67 = 3.33 > 3.0),
        // and Median sits at -60 (GOOD):
        // Sorted (11 values): [-78, -72, -72, -72, -66, -60, -55, -54, -53, -52, -48]
        //   - Mode: -72 (3 occurrences) -> FAIR
        //   - Median (index 5): -60 -> GOOD
        //   - Mean membership: STRONG has (-60:0, -55:0.833, -54:1.0, -53:0.833, -52:0.667, -48:0) -> sum = 3.333 > FAIR sum (3.0 + 0 = 3.0)!
        val readings = listOf(-78, -72, -72, -72, -66, -60, -55, -54, -53, -52, -48)
        val spot = RawSurveySpot(
            spotLabel = "TestSpot",
            measurements = listOf(RawApMeasurement("ap1", "AP1", readings, -61)),
            totalScans = readings.size,
            coordX = 1.0,
            coordY = 1.0
        )

        val meanStrat = MamdaniFuzzyStrategy(aggregationMode = MamdaniAggregationMode.MEAN)
        val medianStrat = MamdaniFuzzyStrategy(aggregationMode = MamdaniAggregationMode.MEDIAN)
        val modeStrat = MamdaniFuzzyStrategy(aggregationMode = MamdaniAggregationMode.MODE)

        meanStrat.buildModel(listOf(spot))
        medianStrat.buildModel(listOf(spot))
        modeStrat.buildModel(listOf(spot))

        assertEquals(FuzzyRssiTerm.STRONG, meanStrat.getRules().first().antecedents.first().term)
        assertEquals(FuzzyRssiTerm.GOOD, medianStrat.getRules().first().antecedents.first().term)
        assertEquals(FuzzyRssiTerm.FAIR, modeStrat.getRules().first().antecedents.first().term)

        assertEquals("Strategy 4: Mamdani FIS (Mean)", meanStrat.name)
        assertEquals("Strategy 4: Mamdani FIS (Median)", medianStrat.name)
        assertEquals("Strategy 4: Mamdani FIS (Mode)", modeStrat.name)
    }
}
