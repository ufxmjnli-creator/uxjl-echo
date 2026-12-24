package top.uxjl.echo.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStressTestGeneratorTest {

    @Test
    fun enterprisePoolHasAtLeastEightHundredUniqueDomesticCompanies() {
        val pool = LocalStressTestGenerator.enterprisePool
        assertTrue("Expected >= 800 unique enterprises, got ${pool.size}", pool.size >= 800)
        assertEquals(pool.size, pool.map { it.name }.toSet().size)
    }

    @Test
    fun generateTenThousandMixedRecordsCoversAllExtractorsAndRules() {
        val presetRules = PresetRules.defaults()
        val (records, stats) = LocalStressTestGenerator.generateBatch(
            count = 10_000,
            enabledRules = presetRules,
            nowMs = 1_766_500_000_000L,
            seed = 20261224L
        )

        assertEquals(10_000, records.size)
        assertTrue("Expected >= 800 unique companies used, got ${stats.uniqueCompaniesUsed}", stats.uniqueCompaniesUsed >= 800)
        assertTrue("Expected OTP hits > 500, got ${stats.otpHits}", stats.otpHits > 500)
        assertTrue("Expected pickup hits > 500, got ${stats.pickupHits}", stats.pickupHits > 500)
        assertTrue("Expected bill hits > 500, got ${stats.billHits}", stats.billHits > 500)
        assertTrue("Expected filtered spam hits > 500, got ${stats.filteredHits}", stats.filteredHits > 500)
        assertTrue(records.all { it.sourceDevice == LocalStressTestGenerator.STRESS_TEST_SOURCE })
    }
}
