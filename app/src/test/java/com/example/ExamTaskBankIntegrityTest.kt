package com.example

import com.example.data.curriculum.ExamTaskBankLoader
import com.example.data.curriculum.ExamTaskFormat
import com.example.data.curriculum.ExamTaskSkill
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The shipped Lesen and Hören task banks are honest, complete and loadable (4 Dec 2026, Instinct). */
class ExamTaskBankIntegrityTest {
    private fun raw(name: String): JSONObject {
        val path = listOf("src/main/assets/$name", "app/src/main/assets/$name").first { File(it).exists() }
        return JSONObject(File(path).readText())
    }

    private val lesen by lazy { ExamTaskBankLoader.loadLesen() }
    private val hoeren by lazy { ExamTaskBankLoader.loadHoeren() }

    @Test fun everyTaskInTheFilesLoads() {
        assertEquals((listOf(ExamTaskBankLoader.LESEN_FILE) + ExamTaskBankLoader.LESEN_EXTRA_FILES).sumOf { raw(it).getJSONArray("tasks").length() }, lesen.size)
        assertEquals(raw(ExamTaskBankLoader.HOEREN_FILE).getJSONArray("tasks").length(), hoeren.size)
        assertTrue(lesen.isNotEmpty() && hoeren.isNotEmpty())
    }

    @Test fun banksAreLabelledAsSimulations() {
        for (n in listOf(ExamTaskBankLoader.LESEN_FILE, ExamTaskBankLoader.HOEREN_FILE)) {
            val r = raw(n)
            assertTrue(r.getString("noticeDe").contains("kein Original-Prüfungsmaterial"))
            assertTrue(r.getString("reviewStatus").contains("review pending"))
        }
    }

    @Test fun idsAreUniqueAcrossBothBanks() {
        val ids = (lesen + hoeren).flatMap { listOf(it.id) + it.questions.map { q -> q.id } }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun hoerenTasksNeedNoAudioFileAndAreSpeakable() {
        hoeren.forEach {
            val t = it.transcriptDe.orEmpty()
            assertTrue("${it.id} transcript too short", t.length in 150..900)
            assertTrue(it.format == ExamTaskFormat.MC || it.format == ExamTaskFormat.RICHTIG_FALSCH)
        }
    }

    @Test fun lesenTasksCarryPassages() {
        lesen.forEach {
            assertEquals(ExamTaskSkill.LESEN, it.skill)
            assertFalse(it.passageDe.isNullOrBlank())
        }
    }

    @Test fun lesenPassagesAreAtLeast150Words() {
        lesen.forEach {
            val words = it.passageDe.orEmpty().split(Regex("\\s+")).count { w -> w.isNotBlank() }
            assertTrue("${it.id} has only $words words", words >= 150)
        }
    }

    @Test fun explanationsAreNeverBlank() {
        (lesen + hoeren).forEach { t -> t.questions.forEach { assertTrue(it.id, it.explanationDe.length > 20) } }
    }
}
