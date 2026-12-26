@file:OptIn(ExperimentalWasmJsInterop::class)

package com.example.programaprueba

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

private fun jsNow(): Double = js("performance.now()")
private fun jsLoad(key: String): String? = js("{ try { return localStorage.getItem(key); } catch (e) { return null; } }")
private fun jsSave(key: String, value: String): Unit = js("{ try { localStorage.setItem(key, value); } catch (e) {} }")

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

actual fun nowMs(): Long = jsNow().toLong()
actual fun loadPref(key: String): String? = jsLoad(key)
actual fun savePref(key: String, value: String) = jsSave(key, value)
actual fun primeSound() = jsPrime()
actual fun beep(frequencyHz: Int, durationMs: Int) = jsBeep(frequencyHz, durationMs)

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
