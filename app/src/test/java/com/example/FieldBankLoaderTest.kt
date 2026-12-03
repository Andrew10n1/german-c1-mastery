package com.example

import com.example.data.curriculum.FieldBankKind
import com.example.data.curriculum.FieldBankLoader
import com.example.data.resource.PersonalisationProfile
import com.example.data.resource.Register
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

// Field text banks (3 Dec 2026, Instinct): parsing, registers and field-driven picks.
class FieldBankLoaderTest {
    private val sample = """{"version":1,"scenarios":[
      {"id":"a","title":"Auto","tags":["ENGINEERING_AUTOMOTIVE","Technologie"],"germanInput":"Formell","germanInputInformell":"Locker"},
      {"id":"b","title":"Recht","context":"LAW","tags":["Gesellschaft"],"germanInput":"Nur formell"},
      {"id":"c","title":"Training","tags":["FOOTBALL_COACHING"],"germanInput":"Coach"},
      {"id":"","title":"ohne id"}]}"""

    private val autoCoach = PersonalisationProfile(fields = mapOf("ENGINEERING_AUTOMOTIVE" to 50, "FOOTBALL_COACHING" to 50))
    private val lawIt = PersonalisationProfile(fields = mapOf("LAW" to 50, "IT_SOFTWARE" to 50))

    @Test fun parsesItemsAndDropsMissingIds() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        assertEquals(listOf("a", "b", "c"), items.map { it.id })
        assertTrue("LAW" in items[1].tags)
    }

    @Test fun registerPicksInformalVariantOnlyWhenPresent() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        assertEquals("Locker", items[0].text("germanInput", Register.INFORMELL))
        assertEquals("Formell", items[0].text("germanInput", Register.NEUTRAL))
        assertEquals("Nur formell", items[1].text("germanInput", Register.INFORMELL))
    }

    @Test fun badOrEmptyInputGivesEmptyList() {
        assertTrue(FieldBankLoader.parse("not json", FieldBankKind.PERSONAS).isEmpty())
        assertTrue(FieldBankLoader.parse("{}", FieldBankKind.PERSONAS).isEmpty())
    }

    @Test fun emptyProfileKeepsNeutral() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        assertNull(FieldBankLoader.pickForSlot(items, PersonalisationProfile(), 0))
    }

    @Test fun differentProfilesPickDifferentItems() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        val a = FieldBankLoader.pickMany(items, autoCoach, 2).map { it.id }.toSet()
        val b = FieldBankLoader.pickMany(items, lawIt, 2).map { it.id }.toSet()
        assertEquals(setOf("a", "c"), a)
        assertEquals("b", FieldBankLoader.pickMany(items, lawIt, 2).first().id)
        assertTrue("c" !in b)
    }

    @Test fun pickDistinctCoversEachField() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        val ids = FieldBankLoader.pickDistinct(items, autoCoach, 4).map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(setOf("a", "c"), ids.toSet())
    }

    @Test fun dailyPickRotatesAcrossDaysAndDiffersByProfile() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        val days = (20000L until 20004L).map { FieldBankLoader.dailyPick(items, autoCoach, it)!!.id }.toSet()
        assertEquals(setOf("a", "c"), days)
        assertEquals("b", FieldBankLoader.dailyPick(items, lawIt, 20000L)!!.id)
        assertNull(FieldBankLoader.dailyPick(items, PersonalisationProfile(), 20000L))
    }

    @Test fun slotsRotateAcrossSelectedFields() {
        val items = FieldBankLoader.parse(sample, FieldBankKind.SCENARIOS)
        // 50/50 gives two slots per field: [A, A, C, C]
        val ids = (0 until 4).map { FieldBankLoader.pickForSlot(items, autoCoach, it)!!.id }
        assertEquals(setOf("a", "c"), ids.toSet())
    }

    // Real banks from Lane O, when present in the tree: two profiles must differ.
    private fun bank(kind: FieldBankKind): List<com.example.data.curriculum.FieldBankItem>? {
        val f = listOf("src/main/assets/${kind.assetName}", "app/src/main/assets/${kind.assetName}").map(::File).firstOrNull { it.exists() }
        assumeTrue("bank ${kind.assetName} not in tree yet", f != null)
        return FieldBankLoader.parse(f!!.readText(), kind)
    }

    @Test fun realBanksGiveDifferentDaysForTwoProfiles() {
        FieldBankKind.entries.forEach { kind ->
            val items = bank(kind) ?: return
            assertTrue("${kind.name} bank not empty", items.isNotEmpty())
            val a = FieldBankLoader.pickMany(items, autoCoach, 3).map { it.id }
            val b = FieldBankLoader.pickMany(items, lawIt, 3).map { it.id }
            assertTrue("${kind.name} has picks for both", a.isNotEmpty() && b.isNotEmpty())
            assertNotEquals("${kind.name} differs by profile", a, b)
            assertTrue("${kind.name} A picks only Automotive/Coaching", a.all { id ->
                items.first { it.id == id }.tags.any { it == "ENGINEERING_AUTOMOTIVE" || it == "FOOTBALL_COACHING" } })
        }
    }
}
