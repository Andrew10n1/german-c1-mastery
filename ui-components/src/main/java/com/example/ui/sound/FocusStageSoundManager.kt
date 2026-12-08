package com.example.ui.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.VibrationEffect.EFFECT_CLICK
import android.os.VibrationEffect.EFFECT_DOUBLE_CLICK
import android.os.VibrationEffect.EFFECT_HEAVY_CLICK
import android.os.VibrationEffect.EFFECT_TICK
import android.os.Vibrator
import android.os.VibratorManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import com.example.uicomponents.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Focus Stage sound language (item 2 of the immersion delta): short bundled
 * sounds for the experience itself, produced in-house (synthesized at build
 * time, no licensed packs), shipped in res/raw like the voice model and played
 * offline through their own SoundPool / MediaPlayer path, separate from the
 * content audio controllers.
 *
 * Every sound has a paired haptic. Sound and haptics are muted together from
 * Profil (key persisted in DataStore, same pattern as the other stores).
 * Nothing here loops forever except the explicit world ambience, which the
 * session stops on exit and which also respects the mute.
 *
 * Not a MediaSession: this is interface sound, not lesson audio (item 12 stays
 * the MediaSession work for the content path).
 */
object FocusStageSoundManager {

    /** The bundled interface sounds and the events they belong to. */
    enum class Cue {
        /** A correct answer or a good reformulation. */
        CONFIRM,

        /** A missed answer — a gentle nudge, never a punishment sound. */
        MISS,

        /** Session complete — the short rising motif. */
        SESSION_COMPLETE,

        /** The phase ribbon advanced to the next phase. */
        PHASE_TICK,

        /** Low world ambience: engineering office / studio. */
        AMBIENCE_BUERO,

        /** Low world ambience: canteen / everyday. */
        AMBIENCE_KANTINE,

        /** Low world ambience: pitch / dressing room. */
        AMBIENCE_PLATZ,

        /** Low world ambience: university / academic. */
        AMBIENCE_UNI
    }

    private val soundRes = mapOf(
        Cue.CONFIRM to R.raw.sfx_confirm,
        Cue.MISS to R.raw.sfx_miss,
        Cue.SESSION_COMPLETE to R.raw.sfx_session_complete,
        Cue.PHASE_TICK to R.raw.sfx_phase_tick,
        Cue.AMBIENCE_BUERO to R.raw.buero_ambience,
        Cue.AMBIENCE_KANTINE to R.raw.kantine_ambience,
        Cue.AMBIENCE_PLATZ to R.raw.platz_ambience,
        Cue.AMBIENCE_UNI to R.raw.uni_ambience
    )

    /** Haptic paired with each sound (or null for ambience, which is silent-feel). */
    private val pairedHaptic = mapOf(
        Cue.CONFIRM to EFFECT_DOUBLE_CLICK,
        Cue.MISS to EFFECT_HEAVY_CLICK,
        Cue.SESSION_COMPLETE to EFFECT_CLICK,
        Cue.PHASE_TICK to EFFECT_TICK
    )

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val soundPool: SoundPool by lazy {
        SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
    }

    private val loadedIds = mutableMapOf<Cue, Int>()
    private var vibrator: Vibrator? = null

    private val mutedFlow = MutableStateFlow<Boolean?>(null)

    val dataStore: DataStore<Preferences> by lazy {
        androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(
            produceFile = { appContext.preferencesDataStoreFile("german_c1_sound") }
        )
    }

    private lateinit var appContext: Context

    /** Initialise once from an app context (MainActivity). Safe to call again. */
    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                .let { it as? VibratorManager }?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        soundRes.keys.filter { !it.name.startsWith("AMBIENCE") }.forEach { cue ->
            val id = soundPool.load(appContext, soundRes.getValue(cue), 1)
            loadedIds[cue] = id
        }
        // Bug sweep 8 Dec 2026: appScope has no exception handler, so a corrupt DataStore
        // (IOException from data.first()) used to crash the process; default to unmuted.
        appScope.launch { runCatching { hydrateMute() } }
    }

    private suspend fun hydrateMute() {
        mutedFlow.emit(readMuted())
    }

    private suspend fun readMuted(): Boolean =
        dataStore.data.map { prefs -> prefs[MUTED_KEY] ?: false }.first()

    /** Whether the sound language is muted; drives the Profil toggle. */
    val muted: Flow<Boolean> get() = mutedFlow.map { it ?: false }

    fun setMuted(context: Context, value: Boolean) {
        if (value) stopAmbience()
        appScope.launch {
            // A failed write still applies the choice for this process (same crash reason as above).
            try {
                dataStore.edit { it[MUTED_KEY] = value }
            } catch (error: java.io.IOException) {
                android.util.Log.w("FocusStageSound", "Could not persist mute: ${error.message}")
            }
            mutedFlow.emit(value)
        }
    }

    private val MUTED_KEY = booleanPreferencesKey("focus_stage_sound_muted")

    /**
     * Fire a one-shot interface cue with its paired haptic. No-op when muted.
     */
    fun play(cue: Cue) {
        if (isMuted()) return
        val id = loadedIds[cue]
        if (id != null) {
            soundPool.play(id, 0.9f, 0.9f, 1, 0, 1f)
        }
        pairedHaptic[cue]?.let(::playHaptic)
    }

    @Suppress("DEPRECATION")
    private fun playHaptic(effect: Int) {
        val target = vibrator ?: return
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q ->
                target.vibrate(VibrationEffect.createPredefined(effect))
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                target.vibrate(VibrationEffect.createOneShot(40L, VibrationEffect.DEFAULT_AMPLITUDE))
            else -> target.vibrate(40L)
        }
    }

    /**
     * Start a world ambience loop for a session (item 2 + item 7 groundwork).
     * Loops quietly until [stopAmbience]; skips every sound when muted.
     */
    @Volatile
    private var ambiencePlayer: MediaPlayer? = null

    fun startAmbience(cue: Cue) {
        if (isMuted()) return
        if (!::appContext.isInitialized) return // not initialised yet (tests, early start): stay silent
        require(cue.name.startsWith("AMBIENCE")) { "startAmbience needs an AMBIENCE cue" }
        stopAmbience()
        val res = soundRes[cue] ?: return
        val player = MediaPlayer()
        ambiencePlayer = player
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        try {
            player.setDataSource(appContext, android.net.Uri.parse("android.resource://${appContext.packageName}/${res}"))
            player.isLooping = true
            player.setVolume(0.22f, 0.22f)
            player.setOnPreparedListener { it.start() }
            player.prepareAsync()
        } catch (error: Exception) {
            // Ambience is decoration: a failed player must neither crash the screen nor leak.
            runCatching { player.release() }
            if (ambiencePlayer === player) ambiencePlayer = null
        }
    }

    /** Stop the world ambience; safe when nothing is playing. */
    fun stopAmbience() {
        // Bug sweep 8 Dec 2026: stop() throws IllegalStateException on a player that is still
        // preparing (leaving the screen right after startAmbience); release() must still run.
        ambiencePlayer?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        ambiencePlayer = null
    }

    private fun isMuted(): Boolean = mutedFlow.value ?: false
}
