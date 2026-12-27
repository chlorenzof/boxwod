package io.github.chlorenzof.boxwod

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 20.sp,
    color: Color = LocalTones.current.ink,
    bold: Boolean = false,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        lineHeight = size * 1.15f,
        fontFamily = LocalFont.current,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Medium,
        textAlign = align,
        maxLines = maxLines,
        style = TabularDigits,
    )
}

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val tones = LocalTones.current
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.35f)
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tones.accent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, size = 26.sp, color = tones.onAccent, bold = true)
    }
}

enum class Glyph { Back, Close, Plus, Minus, Play, Pause, Skip, Up }

@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val stroke = w * 0.1f
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * w, y1 * w), Offset(x2 * w, y2 * w), stroke, StrokeCap.Round)
        fun triangle(left: Float, right: Float) = drawPath(
            Path().apply {
                moveTo(left * w, 0.15f * w)
                lineTo(right * w, 0.5f * w)
                lineTo(left * w, 0.85f * w)
                close()
            },
            color,
        )
        when (glyph) {
            Glyph.Back -> { line(0.62f, 0.2f, 0.32f, 0.5f); line(0.32f, 0.5f, 0.62f, 0.8f) }
            Glyph.Up -> { line(0.2f, 0.62f, 0.5f, 0.32f); line(0.5f, 0.32f, 0.8f, 0.62f) }
            Glyph.Close -> { line(0.22f, 0.22f, 0.78f, 0.78f); line(0.78f, 0.22f, 0.22f, 0.78f) }
            Glyph.Plus -> { line(0.18f, 0.5f, 0.82f, 0.5f); line(0.5f, 0.18f, 0.5f, 0.82f) }
            Glyph.Minus -> line(0.18f, 0.5f, 0.82f, 0.5f)
            Glyph.Play -> triangle(0.25f, 0.88f)
            Glyph.Pause -> {
                drawRect(color, Offset(0.22f * w, 0.17f * w), Size(0.2f * w, 0.66f * w))
                drawRect(color, Offset(0.58f * w, 0.17f * w), Size(0.2f * w, 0.66f * w))
            }
            Glyph.Skip -> {
                triangle(0.2f, 0.7f)
                drawRect(color, Offset(0.7f * w, 0.17f * w), Size(0.12f * w, 0.66f * w))
            }
        }
    }
}

@Composable
fun GlyphButton(
    glyph: Glyph,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    filled: Boolean = false,
    outlined: Boolean = false,
    enabled: Boolean = true,
    interaction: MutableInteractionSource? = null,
    onClick: () -> Unit,
) {
    val tones = LocalTones.current
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.3f)
            .size(size)
            .clip(CircleShape)
            .then(if (filled) Modifier.background(tones.accent) else Modifier)
            .then(if (outlined) Modifier.border(1.5.dp, tones.line, CircleShape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph, if (filled) tones.onAccent else tones.ink, size * 0.44f)
    }
}

/** Botón que repite la acción mientras se mantiene pulsado. */
@Composable
private fun RepeatButton(glyph: Glyph, description: String, enabled: Boolean, onStep: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val step by rememberUpdatedState(onStep)
    var repeated by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            repeated = false
            delay(450)
            repeated = true
            while (true) {
                step()
                delay(90)
            }
        }
    }
    GlyphButton(glyph, description, outlined = true, enabled = enabled, interaction = interaction) {
        // Al soltar tras una pulsación larga también llega un clic: se ignora.
        if (repeated) repeated = false else step()
    }
}

@Composable
fun Stepper(label: String, value: String, canDecrease: Boolean, canIncrease: Boolean, onStep: (up: Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 76.dp), verticalAlignment = Alignment.CenterVertically) {
        Label(label, Modifier.weight(1f).padding(end = 8.dp), size = 21.sp)
        RepeatButton(Glyph.Minus, "Menos: $label", canDecrease) { onStep(false) }
        Label(
            value,
            Modifier.widthIn(min = 100.dp).padding(horizontal = 6.dp),
            size = if (value.length > 7) 22.sp else 34.sp,
            bold = true,
            align = TextAlign.Center,
            maxLines = 1,
        )
        RepeatButton(Glyph.Plus, "Más: $label", canIncrease) { onStep(true) }
    }
}

@Composable
fun TimeStepper(label: String, sec: Int, min: Int, max: Int = 3600, zeroText: String? = null, onChange: (Int) -> Unit) {
    Stepper(
        label = label,
        value = if (sec == 0 && zeroText != null) zeroText else clock(sec),
        canDecrease = sec > min,
        canIncrease = sec < max,
    ) { up -> onChange(nextTime(sec, up).coerceIn(min, max)) }
}

/** Campo de texto con su nombre encima. */
@Composable
fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "",
    number: Boolean = false,
) {
    val tones = LocalTones.current
    Column(modifier) {
        Label(label, size = 17.sp, color = tones.muted)
        BasicTextField(
            value = value,
            onValueChange = { text ->
                onChange(if (number) text.filter { it in '0'..'9' }.take(4) else text.take(120))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (number) KeyboardType.Number else KeyboardType.Text,
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            textStyle = TabularDigits.copy(
                color = tones.ink,
                fontSize = 24.sp,
                fontFamily = LocalFont.current,
                fontWeight = FontWeight.SemiBold,
            ),
            cursorBrush = SolidColor(tones.ink),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).semantics { contentDescription = label },
            decorationBox = { input ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .border(1.5.dp, tones.muted, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Label(hint, size = 20.sp, color = tones.muted, maxLines = 1)
                    input()
                }
            },
        )
    }
}

@Composable
fun Choice(text: String, selected: Boolean, onClick: () -> Unit) {
    val tones = LocalTones.current
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (selected) Modifier.background(tones.accent) else Modifier)
            .border(1.5.dp, if (selected) tones.accent else tones.muted, RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Label(text, bold = true, color = if (selected) tones.onAccent else tones.ink) }
}

@Composable
fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LocalTones.current.line))
}
