package com.example

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.AppDatabase
import com.example.export.AnkiApkgImport
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Device proof for item 10's merge gate (10 Dec 2026): the zstd-compressed DEFAULT Anki
 * export imports on a real Android runtime. The JVM suite already covers parsing; this
 * test exists to prove the zstd-jni native library loads and decodes on Android (x86_64
 * emulator here; the personal-apk job covers arm64 packaging) - a JVM pass alone cannot
 * show that.
 */
@RunWith(AndroidJUnit4::class)
class AnkiApkgImportDeviceTest {

    @Test
    fun defaultZstdExportImportsOnDevice() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fixture = File.createTempFile("anki-device", ".apkg", context.cacheDir)
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("apkg/current-default-export.apkg").use { input ->
                fixture.outputStream().use { input.copyTo(it) }
            }
        val db = AppDatabase.getInstance(context)
        try {
            val r = AnkiApkgImport.importIntoVocabulary(context, Uri.fromFile(fixture), "English")
            assertEquals(2, r.imported)
            assertEquals(0, r.duplicates)
            assertEquals(0, r.skipped)
            val words = db.savedVocabularyDao().getAllOnce().map { it.word }.toSet()
            assertEquals(setOf("die Ausdauer", "jdm. etwas unterstellen"), words)
        } finally {
            // Never leave smoke rows behind in the debug install.
            db.savedVocabularyDao().getAllOnce()
                .filter { it.provenance == "anki-import" }
                .forEach { db.savedVocabularyDao().delete(it.id) }
            fixture.delete()
        }
    }
}
