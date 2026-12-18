package com.example.ui.screens

/** Never flash a decorative scene while a reader's saved comfort settings are still loading. */
internal object ReaderSceneGate {
    fun allow(paperLoaded: Boolean, immersiveLoaded: Boolean, paper: Boolean, immersive: Boolean): Boolean =
        paperLoaded && immersiveLoaded && !paper && !immersive
}
