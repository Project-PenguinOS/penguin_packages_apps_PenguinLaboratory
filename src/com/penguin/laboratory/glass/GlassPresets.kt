/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.penguin.laboratory.glass

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.penguin.laboratory.R
import com.penguin.laboratory.glass.rim.AxBlurCustomization
import com.penguin.laboratory.styles.StylesStore
import com.penguin.laboratory.ui.GlassLook
import com.penguin.laboratory.ui.GlassSurface
import com.penguin.laboratory.ui.LocalGlassLook
import com.penguin.laboratory.ui.rememberBackdrop

private const val IOS = 0
private const val COLOROS = 1

private const val EDGE_OFF = 0
private const val EDGE_FROSTED = 1
private const val EDGE_LIT = 2
private const val EDGE_CONTOUR = 3

/** ColorOS 17's edge line: top %, bottom %, edge (0.1 dp), glow depth (0.1 dp), glow %. */
private val CONTOUR = listOf(15, 20, 13, 130, 45)

private val DEFAULT_CONTOUR =
    listOf(
        AxBlurCustomization.DEFAULT_RIM_TOP_ALPHA,
        AxBlurCustomization.DEFAULT_RIM_BOTTOM_ALPHA,
        AxBlurCustomization.DEFAULT_RIM_EDGE_WIDTH_TENTHS,
        AxBlurCustomization.DEFAULT_RIM_GLOW_DEPTH_TENTHS,
        AxBlurCustomization.DEFAULT_RIM_GLOW_ALPHA,
    )

/** The edge highlight's light angle, counted anticlockwise from the right. */
private const val LIGHT_FROM_TOP = 90

object GlassPresets {
    private enum class Table { Secure, Global, System }

    private class Slot(val table: Table, val key: String, val default: Int)

    private val n = LiquidGlassStore.Notif
    private val q = LiquidGlassStore.Qs

    // The order of every preset's values below.
    private val slots =
        listOf(
            Slot(Table.Secure, LiquidGlassStore.LENS_KEY, 0),
            Slot(Table.Secure, LiquidGlassStore.LENS_DEPTH, 50),
            Slot(Table.Secure, LiquidGlassStore.LENS_BEND, 60),
            Slot(Table.Secure, LiquidGlassStore.LENS_CHROMA, 12),
            Slot(Table.Secure, LiquidGlassStore.LENS_FROST, 0),
            Slot(Table.Secure, GlassLook.BLUR, 100),
            Slot(Table.Secure, GlassLook.TINT, 0),
            Slot(Table.Secure, GlassLook.FROST, 100),
            Slot(Table.Secure, GlassLook.HIGHLIGHT, 100),
            Slot(Table.Secure, GlassLook.REFRACTION, 60),
            Slot(Table.Secure, n.BLUR, 100),
            Slot(Table.Secure, n.TINT, 0),
            Slot(Table.Secure, q.BLUR, 100),
            Slot(Table.Secure, q.TINT, 0),
            Slot(Table.Secure, q.FROST, 100),
            Slot(Table.Secure, q.HIGHLIGHT, 100),
            Slot(Table.Secure, q.DIM, 100),
            Slot(Table.Secure, PlaceGlassStore.LOCK_BLUR, 100),
            Slot(Table.Global, AxBlurCustomization.RIM_STRENGTH, AxBlurCustomization.DEFAULT_RIM_STRENGTH),
            Slot(Table.System, "blur_intensity", 100),
            Slot(Table.Secure, LiquidGlassStore.KEY, 0),
            Slot(Table.Secure, LiquidGlassStore.STYLE_KEY, 0),
            Slot(Table.Secure, LiquidGlassStore.SHADE_KEY, 1),
            Slot(Table.Secure, StylesStore.SHADE_BLUR, 1),
            Slot(Table.Global, AxBlurCustomization.RIM_ENABLED, 0),
            Slot(Table.Global, AxBlurCustomization.RIM_STYLE, AxBlurCustomization.DEFAULT_RIM_STYLE),
            Slot(Table.Global, AxBlurCustomization.RIM_LIGHT_ANGLE, AxBlurCustomization.DEFAULT_RIM_LIGHT_ANGLE),
            Slot(Table.Global, AxBlurCustomization.TINT_ENABLED, 0),
            Slot(Table.Secure, PlaceGlassStore.SEARCH_BLUR, 100),
            Slot(Table.Secure, PlaceGlassStore.FOLDERS, 1),
            Slot(Table.Secure, PlaceGlassStore.SEARCH, 1),
            Slot(Table.Global, AxBlurCustomization.RIM_TOP_ALPHA, DEFAULT_CONTOUR[0]),
            Slot(Table.Global, AxBlurCustomization.RIM_BOTTOM_ALPHA, DEFAULT_CONTOUR[1]),
            Slot(Table.Global, AxBlurCustomization.RIM_EDGE_WIDTH, DEFAULT_CONTOUR[2]),
            Slot(Table.Global, AxBlurCustomization.RIM_GLOW_DEPTH, DEFAULT_CONTOUR[3]),
            Slot(Table.Global, AxBlurCustomization.RIM_GLOW_ALPHA, DEFAULT_CONTOUR[4]),
        )

    enum class Preset(
        val label: Int,
        style: Int,
        edge: Int,
        homeBlur: Int,
        vararg look: Int,
    ) {
        //       lens: on depth bend chroma frost | look: blur tint frost light bend
        //       notif: blur tint | qs: blur tint frost light dim | lock blur | edge | background blur
        Ios(R.string.glass_preset_ios, IOS, EDGE_LIT, 100,
            1, 40, 70, 6, 8, 100, 5, 80, 120, 70, 20, 5, 100, 5, 80, 130, 130, 60, 70, 110),
        ColorOs(R.string.glass_preset_coloros, COLOROS, EDGE_CONTOUR, 100,
            0, 50, 60, 12, 0, 100, 0, 100, 100, 60, 100, 0, 100, 0, 100, 100, 100, 100, 100, 100),
        Classic(R.string.glass_preset_classic, IOS, EDGE_OFF, 100,
            0, 50, 60, 12, 0, 100, 0, 100, 100, 60, 100, 0, 100, 0, 100, 100, 100, 100, 100, 100),
        Clear(R.string.glass_preset_clear, IOS, EDGE_OFF, 60,
            1, 50, 60, 12, 0, 60, 0, 50, 110, 60, 0, 0, 60, 0, 50, 110, 90, 40, 80, 80),
        Frosted(R.string.glass_preset_frosted, IOS, EDGE_FROSTED, 150,
            1, 50, 50, 8, 70, 150, 10, 150, 90, 50, 150, 85, 150, 10, 150, 90, 100, 150, 60, 140),
        Smoky(R.string.glass_preset_smoky, IOS, EDGE_FROSTED, 120,
            1, 50, 60, 12, 20, 120, -50, 110, 80, 60, 120, -50, 120, -50, 110, 80, 130, 120, 50, 120),
        Subtle(R.string.glass_preset_subtle, IOS, EDGE_OFF, 100,
            1, 25, 30, 0, 15, 100, 0, 100, 60, 40, 100, 0, 100, 0, 100, 60, 100, 100, 40, 100),
        Bold(R.string.glass_preset_bold, IOS, EDGE_LIT, 80,
            1, 85, 100, 30, 0, 80, -10, 50, 150, 100, 60, -10, 80, -10, 60, 150, 110, 80, 100, 100),
        Prism(R.string.glass_preset_prism, IOS, EDGE_LIT, 100,
            1, 75, 100, 100, 0, 100, 0, 70, 130, 80, 60, 0, 100, 0, 70, 130, 100, 100, 80, 100);

        val values: List<Int> =
            look.toList() +
                listOf(
                    1, style, 1, 1,
                    if (edge == EDGE_OFF) 0 else 1,
                    if (edge == EDGE_LIT) AxBlurCustomization.RIM_STYLE_DIRECTIONAL_GLASS
                    else AxBlurCustomization.RIM_STYLE_CLASSIC,
                    LIGHT_FROM_TOP, 0, homeBlur, 1, 1,
                ) +
                if (edge == EDGE_CONTOUR) CONTOUR else DEFAULT_CONTOUR
    }

    private fun uri(slot: Slot): Uri =
        when (slot.table) {
            Table.Secure -> Settings.Secure.getUriFor(slot.key)
            Table.Global -> Settings.Global.getUriFor(slot.key)
            Table.System -> Settings.System.getUriFor(slot.key)
        }

    private fun get(context: Context, slot: Slot): Int {
        val resolver = context.contentResolver
        return when (slot.table) {
            Table.Secure -> Settings.Secure.getInt(resolver, slot.key, slot.default)
            Table.Global -> Settings.Global.getInt(resolver, slot.key, slot.default)
            Table.System -> Settings.System.getInt(resolver, slot.key, slot.default)
        }
    }

    private fun put(context: Context, slot: Slot, value: Int) {
        val resolver = context.contentResolver
        when (slot.table) {
            Table.Secure -> Settings.Secure.putInt(resolver, slot.key, value)
            Table.Global -> Settings.Global.putInt(resolver, slot.key, value)
            Table.System -> Settings.System.putInt(resolver, slot.key, value)
        }
    }

    private const val PREFS = "glass_presets"
    private const val CUSTOM = "custom"
    private const val SAVED_BEFORE_SYSTEM_SLOTS = 20
    private const val SAVED_BEFORE_CONTOUR = 31

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun now(context: Context) = slots.map { get(context, it) }

    /** The user's own tuning, kept when they leave it for a preset. */
    fun custom(context: Context): List<Int>? =
        prefs(context).getString(CUSTOM, null)?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size in SAVED_BEFORE_SYSTEM_SLOTS..slots.size }
            // Saved by an older version: the settings it did not cover stay as they are.
            ?.let { it + now(context).take(SAVED_BEFORE_CONTOUR).drop(it.size) }
            ?.let { saved -> saved + slots.drop(saved.size).map { it.default } }

    private fun write(context: Context, values: List<Int>) {
        slots.forEachIndexed { i, slot -> put(context, slot, values[i]) }
    }

    fun apply(context: Context, preset: Preset) {
        val now = now(context)
        if (Preset.entries.none { it.values == now }) {
            prefs(context).edit().putString(CUSTOM, now.joinToString(",")).apply()
        }
        write(context, preset.values)
    }

    fun applyCustom(context: Context) {
        custom(context)?.let { write(context, it) }
    }

    /** The edge highlight of [values], or null while it is off. */
    fun rim(values: List<Int>): AxBlurCustomization.Rim? =
        if (values[24] == 0) null
        else
            GlassRimStore.rim(
                if (values[25] == AxBlurCustomization.RIM_STYLE_DIRECTIONAL_GLASS)
                    GlassRimStore.Style.Directional
                else GlassRimStore.Style.Frosted,
                values[18],
                values[26],
                values.subList(SAVED_BEFORE_CONTOUR, slots.size),
            )

    fun look(values: List<Int>): GlassLook =
        GlassLook(
            blur = values[5].coerceIn(0, 200) / 100f,
            tint = values[6].coerceIn(-100, 100) / 100f,
            frost = values[7].coerceIn(0, 200) / 100f,
            highlight = values[8].coerceIn(0, 200) / 100f,
            refraction = values[9].coerceIn(0, 100) / 60f,
            lens =
                if (values[0] == 0) null
                else GlassLook.lens(values[1], values[2], values[3], values[4]),
        )

    /** The preset every slider sits on, or null once one has been moved off it. */
    fun current(context: Context): Preset? {
        val now = now(context)
        return Preset.entries.firstOrNull { it.values == now }
    }

    fun onCustom(context: Context): Boolean = custom(context) == now(context)

    @Composable
    fun rememberCurrent(): Pair<Preset?, Boolean> {
        val context = LocalContext.current
        var state by remember { mutableStateOf(current(context) to onCustom(context)) }
        DisposableEffect(context) {
            val observer =
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        state = current(context) to onCustom(context)
                    }
                }
            slots.forEach {
                context.contentResolver.registerContentObserver(uri(it), false, observer)
            }
            state = current(context) to onCustom(context)
            onDispose { context.contentResolver.unregisterContentObserver(observer) }
        }
        return state
    }
}

/** The page's presets, each previewed with its own glass; [onApplied] reloads the sections below. */
@Composable
internal fun GlassPresetRow(onApplied: () -> Unit) {
    val context = LocalContext.current
    val (current, onCustom) = GlassPresets.rememberCurrent()
    val custom = GlassPresets.custom(context)
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(GlassPresets.Preset.entries) { preset ->
            PresetCard(
                label = stringResource(preset.label),
                look = GlassPresets.look(preset.values),
                rim = GlassPresets.rim(preset.values),
                selected = preset == current,
            ) {
                GlassPresets.apply(context, preset)
                onApplied()
            }
        }
        // Saved when the user's own tuning is left for a preset, so it can be brought back.
        if (custom != null) {
            item {
                PresetCard(
                    label = stringResource(R.string.glass_preset_custom),
                    look = GlassPresets.look(custom),
                    rim = GlassPresets.rim(custom),
                    selected = current == null && onCustom,
                ) {
                    GlassPresets.applyCustom(context)
                    onApplied()
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    label: String,
    look: GlassLook,
    rim: AxBlurCustomization.Rim?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val backdrop = rememberBackdrop()
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.width(104.dp)
            .clip(shape)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else colors.outlineVariant,
                shape,
            )
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(14.dp))) {
            PreviewBackdrop(backdrop, Modifier.matchParentSize())
            CompositionLocalProvider(LocalGlassLook provides look) {
                GlassSurface(
                    true,
                    backdrop,
                    Modifier.align(Alignment.Center)
                        .fillMaxWidth(0.82f)
                        .height(40.dp)
                        .edgeHighlight(rim, 20.dp),
                ) {}
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
        )
    }
}
