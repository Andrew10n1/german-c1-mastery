package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.example.SonareRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Real Android resource render of the launcher icons: the actual adaptive-icon XML, drawable
 * layers, bitmap and dots, drawn with a circle mask and a squircle-ish rounded mask.
 * Gated like the screenshot test (BEAT_SCREENSHOTS) so it only runs in the screenshots workflow.
 */
@RunWith(SonareRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "xxxhdpi")
class LauncherIconRenderTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test fun renderAllLauncherIcons() {
        assumeTrue(System.getenv("BEAT_SCREENSHOTS") != null)
        val names = listOf("ic_launcher", "ic_launcher_theme_zinnober", "ic_launcher_theme_lagune", "ic_launcher_theme_safran")
        val size = 288 // 72dp visible window at 4x, so 108dp layer = 432px and dp insets scale correctly
        val sheet = Bitmap.createBitmap(size * names.size + 20 * (names.size + 1), size * 2 + 60, Bitmap.Config.ARGB_8888)
        val sc = Canvas(sheet)
        sc.drawColor(0xFF2A2A2A.toInt())
        names.forEachIndexed { i, name ->
            val id = context.resources.getIdentifier(name, "mipmap", context.packageName)
            assertTrue("missing $name", id != 0)
            val d = ResourcesCompat.getDrawable(context.resources, id, null)!!
            listOf(false, true).forEachIndexed { row, circle ->
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                // Adaptive icons render 108dp layers with 18dp bleed; draw the full 108 grid then mask the inner 72.
                val full = (size * 108f / 72f).toInt()
                val off = -(full - size) / 2
                d.setBounds(off, off, off + full, off + full)
                val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                d.draw(Canvas(layer))
                val mask = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val p = Paint(Paint.ANTI_ALIAS_FLAG)
                val path = Path()
                if (circle) path.addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
                else path.addRoundRect(0f, 0f, size.toFloat(), size.toFloat(), size * 0.28f, size * 0.28f, Path.Direction.CW)
                Canvas(mask).drawPath(path, p)
                c.drawBitmap(layer, 0f, 0f, null)
                val q = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
                c.drawBitmap(mask, 0f, 0f, q)
                sc.drawBitmap(bmp, (20 + i * (size + 20)).toFloat(), (20 + row * (size + 20)).toFloat(), null)
            }
        }
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "launcher_icons.png")).use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
