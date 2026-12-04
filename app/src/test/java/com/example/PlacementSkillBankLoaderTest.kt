package com.example

import com.example.data.curriculum.PlacementSkillBankLoader
import com.example.domain.engine.PlacementSkill
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PlacementSkillBankLoaderTest {
    @Test
    fun missingAsset_servesBuiltInCanDoForBothProductiveSkills() {
        val bank = PlacementSkillBankLoader.load(null)
        assertTrue(bank.items.isEmpty())
        assertEquals(4, bank.canDo.count { it.skill == PlacementSkill.SPRECHEN })
        assertEquals(4, bank.canDo.count { it.skill == PlacementSkill.SCHREIBEN })
    }

    @Test
    fun parse_keepsValidItems_skipsBadOnes() {
        val json = JSONObject(
            """{"items":[
              {"id":"l1","skill":"LESEN","difficultyTier":2,"passageDe":"Text","promptDe":"p","options":["a","b","c","d"],"correctIndex":0,"explanationDe":"e"},
              {"id":"h1","skill":"HOEREN","difficultyTier":3,"audioUnitId":"s0-diagnose","promptDe":"p","options":["a","b","c","d"],"correctIndex":3,"explanationDe":"e"},
              {"id":"bad1","skill":"LESEN","difficultyTier":2,"promptDe":"p","options":["a","b","c","d"],"correctIndex":0,"explanationDe":"e"},
              {"id":"bad2","skill":"SPRECHEN","difficultyTier":2,"passageDe":"x","promptDe":"p","options":["a","b","c","d"],"correctIndex":0,"explanationDe":"e"},
              {"id":"l1","skill":"LESEN","difficultyTier":2,"passageDe":"Text","promptDe":"p","options":["a","b","c","d"],"correctIndex":0,"explanationDe":"e"}
            ],"canDo":[{"id":"c1","skill":"SPRECHEN","tier":2,"statementDe":"Ich kann."}]}"""
        )
        val bank = PlacementSkillBankLoader.parse(json)
        assertEquals(listOf("l1", "h1"), bank.items.map { it.id })
        assertEquals(1, bank.canDo.size)
    }

    @Test
    fun parse_withoutCanDo_fallsBackToDefaults() {
        val bank = PlacementSkillBankLoader.parse(JSONObject("""{"items":[]}"""))
        assertEquals(PlacementSkillBankLoader.DEFAULT_CAN_DO, bank.canDo)
    }
}
