@file:OptIn(ExperimentalWasmJsInterop::class)

package io.github.chlorenzof.boxwod

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

private fun jsNow(): Double = js("performance.now()")
private fun jsLoad(key: String): String? = js("{ try { return localStorage.getItem(key); } catch (e) { return null; } }")
private fun jsSave(key: String, value: String): Boolean =
    js("{ try { localStorage.setItem(key, value); return true; } catch (e) { return false; } }")
private fun jsEpoch(): Double = js("Date.now()")
private fun jsDate(ms: Double): String =
    js("new Date(ms).toLocaleDateString('es', { day: 'numeric', month: 'short', year: 'numeric' })")

/** Definida en index.html, que también la llama en cada toque. */
private fun jsPrime(): Unit = js("{ window.timerPrime(); }")

private fun jsBeep(frequency: Int, ms: Int): Unit = js(
    """{
        const ctx = window.timerAudio;
        if (!ctx) return;
        if (ctx.state !== 'running') ctx.resume().catch(() => {});
        const osc = ctx.createOscillator(), gain = ctx.createGain();
        const start = ctx.currentTime, end = start + ms / 1000;
        osc.frequency.value = frequency;
        gain.gain.setValueAtTime(0, start);
        gain.gain.linearRampToValueAtTime(0.6, start + 0.01);
        gain.gain.setValueAtTime(0.6, end - 0.01);
        gain.gain.linearRampToValueAtTime(0, end);
        osc.connect(gain).connect(ctx.destination);
        osc.start(start);
        osc.stop(end);
    }"""
)

private fun jsLoadVoice(path: String, url: String): Unit = js(
    """{
        const voices = window.timerVoices || (window.timerVoices = {});
        if (voices[path]) return;
        fetch(url)
            .then(r => { if (!r.ok) throw new Error(r.status); return r.arrayBuffer(); })
            .then(data => new OfflineAudioContext(1, 1, 44100).decodeAudioData(data))
            .then(buffer => { voices[path] = buffer; })
            .catch(e => console.error('No se pudo cargar la voz', path, e));
    }"""
)

private fun jsPlayVoice(path: String): Boolean = js(
    """{
        const ctx = window.timerAudio, buffer = window.timerVoices && window.timerVoices[path];
        if (!ctx || !buffer) return false;
        if (ctx.state !== 'running') ctx.resume().catch(() => {});
        const source = ctx.createBufferSource();
        source.buffer = buffer;
        source.connect(ctx.destination);
        source.start();
        return true;
    }"""
)

private fun jsKeepAwake(on: Boolean): Unit = js(
    """{
        window.timerAwake = on;
        const request = () => {
            if (!window.timerAwake || !navigator.wakeLock || document.visibilityState !== 'visible') return;
            navigator.wakeLock.request('screen').then(lock => {
                if (window.timerAwake) window.timerLock = lock; else lock.release();
            }).catch(() => {});
        };
        if (!window.timerWakeListener) {
            window.timerWakeListener = true;
            document.addEventListener('visibilitychange', request);
        }
        if (on) request();
        else if (window.timerLock) { window.timerLock.release(); window.timerLock = null; }
    }"""
)

actual val apkUrl: String? = "boxwod.apk?v=$APP_VERSION"
actual fun nowMs(): Long = jsNow().toLong()
actual fun loadPref(key: String): String? = jsLoad(key)
actual fun savePref(key: String, value: String): Boolean = jsSave(key, value)
actual fun epochMs(): Long = jsEpoch().toLong()
actual fun formatDate(epochMs: Long): String = jsDate(epochMs.toDouble())
actual fun primeSound() = jsPrime()
actual fun beep(frequencyHz: Int, durationMs: Int) = jsBeep(frequencyHz, durationMs)

// Relativa a la página: también funciona dentro de una subcarpeta como /pruebaapp/.
private const val RESOURCES = "./composeResources/io.github.chlorenzof.boxwod.resources/"

actual suspend fun loadVoice(path: String) = jsLoadVoice(path, "$RESOURCES$path?v=$APP_VERSION")
actual fun playVoice(path: String): Boolean = jsPlayVoice(path)

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        jsKeepAwake(true)
        onDispose { jsKeepAwake(false) }
    }
}

@Composable
actual fun OnBack(action: () -> Unit) = Unit

@Composable
actual fun SystemBarIcons(dark: Boolean) = Unit
