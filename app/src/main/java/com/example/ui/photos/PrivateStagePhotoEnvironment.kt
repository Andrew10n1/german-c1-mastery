package com.example.ui.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

internal val LocalPrivateStagePhotoStore = staticCompositionLocalOf<PrivateStagePhotos?> { null }
private val LocalPrivateStagePhotoCredit = staticCompositionLocalOf<String?> { null }
internal val LocalPrivateStagePhotos = staticCompositionLocalOf<Map<PrivateStagePhotoSlot, PrivateStagePhoto>> { emptyMap() }

@Composable
internal fun PrivateStagePhotoEnvironment(ownerName: String?, content: @Composable () -> Unit) {
    val app = LocalContext.current.applicationContext
    val store = remember(app) { PrivateStagePhotos(app) }
    LaunchedEffect(store) { store.load() }
    val photos by store.images.collectAsStateWithLifecycle()
    val firstName = ownerName?.trim()?.substringBefore(' ')?.take(24)?.takeIf { it.isNotBlank() }
    val credit = firstName?.let { "Foto: $it" }
    CompositionLocalProvider(LocalPrivateStagePhotoStore provides store, LocalPrivateStagePhotos provides photos,
        LocalPrivateStagePhotoCredit provides credit, content = content)
}

internal data class DecodedStagePhoto(val source: PrivateStagePhoto, val painter: BitmapPainter)

/** Decode the known private file off the UI thread. No network or image cache is involved. */
@Composable
internal fun rememberPrivateStagePhoto(slot: PrivateStagePhotoSlot?): DecodedStagePhoto? {
    val photos = LocalPrivateStagePhotos.current
    val photo = slot?.let(photos::get)
    val decoded by produceState<DecodedStagePhoto?>(null, photo) {
        value = if (photo == null) null else withContext(Dispatchers.IO) {
            val bitmap = try { photo.copy.inputStream().use { BitmapFactory.decodeStream(it) } }
                catch (_: IOException) { null }
            bitmap?.let { DecodedStagePhoto(photo, BitmapPainter(it.asImageBitmap())) }
        }
    }
    // produceState keeps its previous value until the new decode settles. Never use another slot's pixels.
    return decoded?.takeIf { it.source == photo }
}

@Composable
internal fun privateStagePhotoCredit(): String = privateStagePhotoAuthorCredit() ?: "Eigenes Foto"

@Composable
internal fun privateStagePhotoAuthorCredit(): String? = LocalPrivateStagePhotoCredit.current
