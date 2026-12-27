package io.github.chlorenzof.boxwod

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.chlorenzof.boxwod.resources.Res
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

private lateinit var appContext: Context

/** Debe llamarse antes de mostrar [App]. */
fun initPlatform(context: Context) {
    appContext = context.applicationContext
}

private val prefs by lazy { appContext.getSharedPreferences("timer", Context.MODE_PRIVATE) }

actual val apkUrl: String? = null
actual fun nowMs(): Long = SystemClock.elapsedRealtime()
actual fun loadPref(key: String): String? = prefs.getString(key, null)
actual fun savePref(key: String, value: String): Boolean = prefs.edit().putString(key, value).commit()
actual fun epochMs(): Long = System.currentTimeMillis()
actual fun formatDate(epochMs: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("es")).format(Date(epochMs))

private const val SAMPLE_RATE = 44_100
private val tracks = mutableMapOf<Pair<Int, Int>, AudioTrack>()

actual fun primeSound() = Unit

actual fun beep(frequencyHz: Int, durationMs: Int) {
    val track = tracks.getOrPut(frequencyHz to durationMs) { tone(frequencyHz, durationMs) }
    if (track.state != AudioTrack.STATE_INITIALIZED) return
    track.stop()
    track.reloadStaticData()
    track.play()
}

private val voices = mutableMapOf<String, AudioTrack>()

actual suspend fun loadVoice(path: String) {
    if (path in voices) return
    val wav = ByteBuffer.wrap(Res.readBytes(path)).order(ByteOrder.LITTLE_ENDIAN)
    // Cabecera WAV estándar de 44 bytes; la frecuencia está en el byte 24.
    val sampleRate = wav.getInt(24)
    wav.position(44)
    val samples = ShortArray(wav.remaining() / 2).also { wav.asShortBuffer().get(it) }
    voices[path] = staticTrack(samples, sampleRate)
}

actual fun playVoice(path: String): Boolean {
    val track = voices[path] ?: return false
    if (track.state != AudioTrack.STATE_INITIALIZED) return false
    track.stop()
    track.reloadStaticData()
    track.play()
    return true
}

private fun tone(frequencyHz: Int, durationMs: Int): AudioTrack {
    val count = SAMPLE_RATE * durationMs / 1000
    val fade = SAMPLE_RATE / 100
    val samples = ShortArray(count) { i ->
        val envelope = minOf(1.0, i / fade.toDouble(), (count - i) / fade.toDouble())
        (sin(2 * PI * frequencyHz * i / SAMPLE_RATE) * envelope * 0.8 * Short.MAX_VALUE).toInt().toShort()
    }
    return staticTrack(samples, SAMPLE_RATE)
}

private fun staticTrack(samples: ShortArray, sampleRate: Int): AudioTrack =
    AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
        .apply { write(samples, 0, samples.size) }

@Composable
actual fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
actual fun OnBack(action: () -> Unit) = BackHandler(onBack = action)

@Composable
actual fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
