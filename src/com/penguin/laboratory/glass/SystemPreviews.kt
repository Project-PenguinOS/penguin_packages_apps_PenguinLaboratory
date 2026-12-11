/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.penguin.laboratory.glass

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.laboratory.R
import com.penguin.laboratory.ui.Backdrop
import com.penguin.laboratory.ui.backdropSource
import com.penguin.laboratory.ui.rememberBackdrop
import com.penguin.laboratory.ui.rememberSecure

/** Something colourful for the glass previews to blur. */
@Composable
internal fun PreviewBackdrop(backdrop: Backdrop, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        modifier
            .backdropSource(backdrop)
            .background(
                Brush.linearGradient(listOf(colors.primary, colors.tertiary, colors.secondaryContainer))
            )
    ) {
        val r = size.minDimension
        drawCircle(Color(0xFFFFC107), r * 0.28f, Offset(size.width * 0.18f, size.height * 0.62f))
        drawCircle(Color(0xFF00BCD4), r * 0.22f, Offset(size.width * 0.55f, size.height * 0.78f))
        drawCircle(Color(0xFFE91E63), r * 0.3f, Offset(size.width * 0.88f, size.height * 0.55f))
        drawCircle(Color.White, r * 0.12f, Offset(size.width * 0.38f, size.height * 0.3f))
    }
}

/** A pane of [backdrop] blurred by [blur], washed with [fill] and edged by a rim of [rim]. */
@Composable
private fun PreviewGlass(
    backdrop: Backdrop,
    shape: Shape,
    blur: Dp,
    fill: Color,
    rim: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { origin = it.positionInRoot() }) {
        Box(
            Modifier.matchParentSize()
                .graphicsLayer {
                    clip = true
                    this.shape = shape
                    val r = blur.toPx()
                    renderEffect = if (r > 0.5f) BlurEffect(r, r, TileMode.Clamp) else null
                }
                .drawBehind {
                    translate(backdrop.origin.x - origin.x, backdrop.origin.y - origin.y) {
                        drawLayer(backdrop.layer)
                    }
                }
        )
        Box(Modifier.matchParentSize().clip(shape).background(fill))
        if (rim > 0f) {
            Box(
                Modifier.matchParentSize()
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = (0.9f * rim).coerceAtMost(1f)),
                                Color.White.copy(alpha = (0.2f * rim).coerceAtMost(1f)),
                            )
                        ),
                        shape,
                    )
            )
        }
        content()
    }
}

private fun scaleAlpha(color: Int, scale: Float): Int {
    val a = ((color ushr 24) * scale).toInt().coerceIn(0, 255)
    return (a shl 24) or (color and 0xFFFFFF)
}

/** The same white or black mix SystemUI gives QS glass for a tint of -1..1. */
private fun qsTint(color: Int, amount: Float): Int {
    if (amount == 0f) return color
    val target = if (amount > 0f) 255 else 0
    val t = kotlin.math.abs(amount)
    fun mix(c: Int) = (c + (target - c) * t).toInt().coerceIn(0, 255)
    val a = color ushr 24
    val alpha = (a + (255 - a) * t * 0.35f).toInt().coerceIn(0, 255)
    return (alpha shl 24) or (mix((color shr 16) and 0xFF) shl 16) or
        (mix((color shr 8) and 0xFF) shl 8) or mix(color and 0xFF)
}

private class QsLook(val blur: Float, val tint: Float, val frost: Float, val highlight: Float, val dim: Float)

/** Quick settings tiles and a slider over a dimmed backdrop, as the sliders set them. */
@Composable
internal fun QsPreview() {
    val q = LiquidGlassStore.Qs
    val look =
        rememberSecure(q.KEYS) {
            fun get(key: String, def: Int) =
                Settings.Secure.getInt(it.contentResolver, key, def).coerceIn(if (key == q.TINT) -100 else 0, if (key == q.TINT) 100 else 200)
            QsLook(
                get(q.BLUR, 100) / 100f,
                get(q.TINT, 0) / 100f,
                get(q.FROST, 100) / 100f,
                get(q.HIGHLIGHT, 100) / 100f,
                get(q.DIM, 100) / 100f,
            )
        }
    val backdrop = rememberBackdrop()
    val surface = Color(qsTint(scaleAlpha(0x3AFFFFFF, look.frost), look.tint))
    val control = Color(qsTint(scaleAlpha(0x3DFFFFFF, look.frost), look.tint))
    val dim = Color(scaleAlpha(0x52000000, look.dim))
    val blur = 22.dp * look.blur
    val tileShape = RoundedCornerShape(22.dp)

    @Composable
    fun Tile(icon: Int, active: Boolean, modifier: Modifier) {
        PreviewGlass(backdrop, tileShape, blur, surface, look.highlight, modifier) {
            Box(
                Modifier.align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (active) Color(0xFF0A84FF) else control),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(208.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        PreviewBackdrop(backdrop, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(dim))
        // Square tiles sized by the height, smaller when the width is short, and centred so a wide
        // preview doesn't stretch them.
        val gap = 10.dp
        val tile = minOf((maxHeight - 28.dp - gap) / 2, (maxWidth - 28.dp - gap * 3) / 4)
        Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(gap)) {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Tile(R.drawable.materialsymbols_ic_network_wifi_rounded_filled, true, Modifier.size(tile))
                    Tile(R.drawable.materialsymbols_ic_signal_cellular_alt_rounded_filled, false, Modifier.size(tile))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    Tile(R.drawable.materialsymbols_ic_bedtime_rounded_filled, false, Modifier.size(tile))
                    Tile(R.drawable.materialsymbols_ic_screen_rotation_rounded_filled, true, Modifier.size(tile))
                }
            }
            for (icon in listOf(
                R.drawable.materialsymbols_ic_brightness_medium_rounded_filled,
                R.drawable.materialsymbols_ic_volume_up_rounded_filled,
            )) {
                PreviewGlass(backdrop, tileShape, blur, control, look.highlight, Modifier.width(tile).height(tile * 2 + gap)) {
                    Box(Modifier.matchParentSize().clip(tileShape)) {
                        Box(
                            Modifier.align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .fillMaxHeight(0.45f)
                                .background(Color.White.copy(alpha = 0.9f))
                        )
                    }
                    Icon(
                        painterResource(icon),
                        null,
                        tint = Color(0xFF3A3A3C),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).size(22.dp),
                    )
                }
            }
        }
    }
}

/** A notification card as SystemUI draws it under Liquid Glass, following the sliders. */
@Composable
internal fun NotificationPreview() {
    val n = LiquidGlassStore.Notif
    val values =
        rememberSecure(n.KEYS) { context -> n.KEYS.associateWith { LiquidGlassStore.look(context, it, Int.MIN_VALUE) } }
    fun get(key: String, def: Int) = values[key]?.takeIf { it != Int.MIN_VALUE } ?: def
    val blur = get(n.BLUR, 100).coerceIn(0, 200) / 100f
    val tint = get(n.TINT, 0).coerceIn(-100, 100) / 100f
    val size = get(n.HEADER_SIZE, 100).coerceIn(50, 200) / 100f
    val headerWeight = FontWeight(get(n.HEADER_WEIGHT, n.DEFAULT_WEIGHT).coerceIn(100, 1000))
    val titleWeight = FontWeight(get(n.TITLE_WEIGHT, n.DEFAULT_WEIGHT).coerceIn(100, 1000))
    // SystemUI's card surface, mixed as tintNotification does: a light frost with dark text in
    // light theme, the dark view surface otherwise.
    val dark = isSystemInDarkTheme()
    val base = if (dark) 0x59121216 else 0xA6F2F2F2.toInt()
    val ink = if (dark) Color.White else Color(0xFF1B1B1F)
    val fill =
        if (tint == 0f) Color(base)
        else {
            val target = if (tint > 0f) 255 else 0
            val amount = kotlin.math.abs(tint)
            fun mix(c: Int) = (c + (target - c) * amount * 0.6f).toInt().coerceIn(0, 255)
            val alpha = (base ushr 24).let { (it + (255 - it) * amount * 0.35f).toInt().coerceIn(0, 255) }
            Color(
                (alpha shl 24) or (mix((base shr 16) and 0xFF) shl 16) or
                    (mix((base shr 8) and 0xFF) shl 8) or mix(base and 0xFF)
            )
        }
    val backdrop = rememberBackdrop()
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(168.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        PreviewBackdrop(backdrop, Modifier.fillMaxSize())
        PreviewGlass(
            backdrop,
            RoundedCornerShape(24.dp),
            24.dp * blur,
            fill,
            0.5f,
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 14.dp),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF30D158)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.materialsymbols_ic_notifications_active_rounded_filled),
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        stringResource(R.string.liquid_glass_preview_notif_app),
                        color = ink.copy(alpha = 0.85f),
                        fontSize = 12.sp * size,
                        fontWeight = headerWeight,
                    )
                    Text(
                        stringResource(R.string.liquid_glass_preview_notif_title),
                        color = ink,
                        fontSize = 15.sp,
                        fontWeight = titleWeight,
                    )
                    Text(
                        stringResource(R.string.liquid_glass_preview_notif_text),
                        color = ink.copy(alpha = 0.8f),
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
