package io.github.chlorenzof.boxwod

import androidx.compose.runtime.Composable

/** Dirección del APK, solo en la web; null dentro de la app Android. */
expect val apkUrl: String?

/** Reloj monótono en milisegundos. */
expect fun nowMs(): Long

expect fun loadPref(key: String): String?
/** Devuelve false si el dispositivo no permitió guardar. */
expect fun savePref(key: String, value: String): Boolean

/** Fecha y hora actuales, en milisegundos desde 1970. */
expect fun epochMs(): Long

/** Fecha corta en español, como "27 dic 2026". */
expect fun formatDate(epochMs: Long): String

/** Prepara el audio. En la web debe llamarse desde un toque del usuario. */
expect fun primeSound()
expect fun beep(frequencyHz: Int, durationMs: Int)

/** Carga una frase grabada (WAV mono de 16 bits) de composeResources. */
expect suspend fun loadVoice(path: String)

/** Reproduce una frase; devuelve false si aún no está cargada. */
expect fun playVoice(path: String): Boolean

@Composable
expect fun KeepScreenOn()

@Composable
expect fun OnBack(action: () -> Unit)

/** Ajusta los iconos de las barras del sistema al fondo de la app. */
@Composable
expect fun SystemBarIcons(dark: Boolean)
