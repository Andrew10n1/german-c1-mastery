package com.example

import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(SonareRobolectricTestRunner::class)
@Config(sdk = [35])
class ShareIntentTest {
    private fun send(text: String?, type: String = "text/plain") = Intent(Intent.ACTION_SEND).apply {
        this.type = type
        if (text != null) putExtra(Intent.EXTRA_TEXT, text)
    }

    @Test fun sharedPlainTextIsReturned() {
        assertEquals("Ein deutscher Satz.", ShareIntent.sharedInput(send("  Ein deutscher Satz.  ")))
    }

    @Test fun browserShareOfTitleAndLinkKeepsOnlyTheLink() {
        assertEquals("https://example.org/artikel?id=1", ShareIntent.sharedInput(send("Radwege in Städten\nhttps://example.org/artikel?id=1")))
    }

    @Test fun longTextWithALinkInsideStaysAsText() {
        val text = "Lange Passage. ".repeat(40) + "https://example.org/x"
        assertEquals(text.trim(), ShareIntent.sharedInput(send(text)))
    }

    @Test fun twoLinksStayAsText() {
        val text = "https://a.example https://b.example"
        assertEquals(text, ShareIntent.sharedInput(send(text)))
    }

    @Test fun blankMissingOrForeignIntentsAreIgnored() {
        assertNull(ShareIntent.sharedInput(send("   ")))
        assertNull(ShareIntent.sharedInput(send(null)))
        assertNull(ShareIntent.sharedInput(send("x", type = "image/png")))
        assertNull(ShareIntent.sharedInput(Intent(Intent.ACTION_MAIN).putExtra(Intent.EXTRA_TEXT, "x")))
        assertNull(ShareIntent.sharedInput(null))
    }

    @Test fun forwardedExtraIsAccepted() {
        assertEquals("Hallo Welt", ShareIntent.sharedInput(Intent("com.example.FORWARD").putExtra(EXTRA_SHARED_TEXT, "Hallo Welt")))
    }

    @Test fun veryLongShareIsCapped() {
        assertEquals(62_000, ShareIntent.sharedInput(send("a ".repeat(40_000)))!!.length.coerceAtMost(62_000))
        assertTrue(ShareIntent.sharedInput(send("wort ".repeat(40_000)))!!.length <= 62_000)
    }

    @Test fun manifestOffersAShareTargetAndKeepsTheLauncherAndSingleTop() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val pm = ctx.packageManager
        val share = pm.queryIntentActivities(Intent(Intent.ACTION_SEND).setType("text/plain"), 0)
            .filter { it.activityInfo.packageName == ctx.packageName }
        assertEquals(listOf("com.example.ShareToMeineQuellen"), share.map { it.activityInfo.name })
        assertTrue(share.single().activityInfo.exported)
        val launcher = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName), PackageManager.MATCH_DISABLED_COMPONENTS
        ).map { it.activityInfo.name }
        assertTrue(launcher.contains("com.example.IconDefault"))
        val main = pm.getActivityInfo(android.content.ComponentName(ctx, MainActivity::class.java), 0)
        assertEquals(android.content.pm.ActivityInfo.LAUNCH_SINGLE_TOP, main.launchMode)
        assertEquals(false, main.exported)
    }
}
