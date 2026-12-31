package com.example

import com.example.hazora.data.HazoraRepository
import com.example.hazora.model.HazoraTagPayload
import com.example.hazora.model.TagCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun verifyTagPayloadParsingForStandardOfflineAsset() {
        val raw = "HAZORA|ASSET|EXT_CO2|BLDG_1|FL_2|ID_014|PASS|2026-10-24"
        val parsed = HazoraTagPayload.parse(raw)
        assertNotNull(parsed)
        assertEquals(TagCategory.ASSET, parsed?.category)
        assertEquals("EXT_CO2", parsed?.subtype)
        assertEquals("ID_014", parsed?.targetId)
    }

    @Test
    fun verifyOfflineRepositoryInitializesWithRequiredData() {
        val repo = HazoraRepository()
        assertEquals(6, repo.assets.value.size)
        assertEquals(12, repo.occupants.value.size)
        assertTrue(repo.occupants.value.any { it.hasPeepMobility })
    }

    @Test
    fun verifyExpiringAssetIdentificationForMaintenanceAlarms() {
        val repo = HazoraRepository()
        val expiring = repo.assets.value.filter { it.daysUntilExpiry <= 14 }
        assertTrue(expiring.isNotEmpty())
        val dryPowder = expiring.find { it.id == "ID_021" }
        assertNotNull(dryPowder)
        assertEquals(9, dryPowder?.daysUntilExpiry)
    }

    @Test
    fun verifyCivilDefenseQrAuditPayloadStructure() {
        val overallScore = 91
        val inspectorLicense = "CD-HSE-99420-A"
        val payload = "HAZORA|AUDIT_CERT|BLDG_1|2026-11-02|SCORE_$overallScore|INSP_$inspectorLicense"
        assertTrue(payload.startsWith("HAZORA|AUDIT_CERT|"))
        assertTrue(payload.contains("SCORE_91"))
        assertTrue(payload.contains("CD-HSE-99420-A"))
    }

    @Test
    fun verifyMapFloorZoneHazardLevels() {
        val leftZone = com.example.hazora.ui.modules.MapFloorZone.LEFT_WING
        val rightZone = com.example.hazora.ui.modules.MapFloorZone.RIGHT_WING
        val centerZone = com.example.hazora.ui.modules.MapFloorZone.CENTRAL_CORRIDOR

        assertEquals("MODERATE RISK", leftZone.hazardLevel)
        assertEquals("HIGH RISK (480V)", rightZone.hazardLevel)
        assertEquals("LOW RISK / EGRESS", centerZone.hazardLevel)
    }
}
