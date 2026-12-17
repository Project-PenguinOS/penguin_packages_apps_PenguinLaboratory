/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.penguin.laboratory.glass

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.penguin.laboratory.R
import com.penguin.laboratory.tabs.LabTabs
import com.penguin.laboratory.ui.ConnectedChoice
import com.penguin.laboratory.ui.FloatingTabBar
import com.penguin.laboratory.ui.GlassLook
import com.penguin.laboratory.ui.GlassPlaces
import com.penguin.laboratory.ui.LabTheme
import com.penguin.laboratory.ui.LevelItem
import com.penguin.laboratory.ui.PercentItem
import com.penguin.laboratory.ui.SectionHeader
import com.penguin.laboratory.ui.SegmentedGroup
import com.penguin.laboratory.ui.SignedSliderItem
import com.penguin.laboratory.ui.SwitchItem
import com.penguin.laboratory.ui.TabItem
import com.penguin.laboratory.ui.rememberBackdrop

/** Liquid Glass: the system's blurred surfaces drawn as glass that bends and catches light. */
object LiquidGlassStore {
    /** Read by the window manager, which hands it to SurfaceFlinger. */
    private const val KEY = "penguin_liquid_glass"

    fun isEnabled(context: Context) = Settings.Secure.getInt(context.contentResolver, KEY, 0) != 0

    fun setEnabled(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, KEY, if (enabled) 1 else 0)
    }

    enum class Style { Ios, ColorOs }

    private const val STYLE_KEY = "penguin_liquid_glass_style"

    fun style(context: Context) =
        if (Settings.Secure.getInt(context.contentResolver, STYLE_KEY, 0) == 1) Style.ColorOs
        else Style.Ios

    fun setStyle(context: Context, style: Style) {
        Settings.Secure.putInt(
            context.contentResolver,
            STYLE_KEY,
            if (style == Style.ColorOs) 1 else 0,
        )
    }

    /** Glass in the shade; off gives Quick Settings and notifications the plain blur. */
    private const val SHADE_KEY = "penguin_liquid_glass_shade"

    fun isShade(context: Context) = Settings.Secure.getInt(context.contentResolver, SHADE_KEY, 1) != 0

    fun setShade(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, SHADE_KEY, if (enabled) 1 else 0)
    }

    /** A faint accent tint behind the notifications in the shade, read by SystemUI. */
    private const val DUAL_TONE_KEY = "penguin_liquid_glass_dual_tone"

    fun isDualTone(context: Context) =
        Settings.Secure.getInt(context.contentResolver, DUAL_TONE_KEY, 0) == 1

    fun setDualTone(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, DUAL_TONE_KEY, if (enabled) 1 else 0)
    }

    /** The standard dual-tone shade, used when the shade has no glass. On by default. */
    private const val PLAIN_DUAL_TONE_KEY = "qs_dual_tone"

    fun isPlainDualTone(context: Context) =
        Settings.System.getInt(context.contentResolver, PLAIN_DUAL_TONE_KEY, 1) == 1

    fun setPlainDualTone(context: Context, enabled: Boolean) {
        Settings.System.putInt(context.contentResolver, PLAIN_DUAL_TONE_KEY, if (enabled) 1 else 0)
    }

    /** Look settings in percent; see [GlassLook] for the ranges. */
    fun look(context: Context, key: String, def: Int) =
        Settings.Secure.getInt(context.contentResolver, key, def)

    fun setLook(context: Context, key: String, value: Int) {
        Settings.Secure.putInt(context.contentResolver, key, value)
    }

    /** Liquid Glass notification look, read by SystemUI. */
    object Notif {
        const val BLUR = "penguin_liquid_glass_notif_blur"
        const val TINT = "penguin_liquid_glass_notif_tint"
        const val HEADER_SIZE = "penguin_liquid_glass_notif_header_size"
        const val HEADER_WEIGHT = "penguin_liquid_glass_notif_header_weight"
        const val TITLE_WEIGHT = "penguin_liquid_glass_notif_title_weight"
        val KEYS = listOf(BLUR, TINT, HEADER_SIZE, HEADER_WEIGHT, TITLE_WEIGHT)
        val SIZES = listOf(80, 90, 100, 110, 120, 130)
        val WEIGHTS = listOf(400, 500, 650, 750, 900)
        const val DEFAULT_WEIGHT = 650
    }

    /** Liquid Glass look of quick settings, read by SystemUI. */
    object Qs {
        const val BLUR = "penguin_liquid_glass_qs_blur"
        const val TINT = "penguin_liquid_glass_qs_tint"
        const val FROST = "penguin_liquid_glass_qs_frost"
        const val HIGHLIGHT = "penguin_liquid_glass_qs_highlight"
        const val DIM = "penguin_liquid_glass_qs_dim"
        val KEYS = listOf(BLUR, TINT, FROST, HIGHLIGHT, DIM)
    }

    fun resetQs(context: Context) {
        Qs.KEYS.forEach { Settings.Secure.putString(context.contentResolver, it, null) }
    }

    fun resetNotif(context: Context) {
        Notif.KEYS.forEach { Settings.Secure.putString(context.contentResolver, it, null) }
    }

    fun resetLook(context: Context) {
        GlassLook.KEYS.forEach { Settings.Secure.putString(context.contentResolver, it, null) }
    }
}

/** A place that draws its own glass, shown only when its app is installed. */
private class Place(val id: String, val title: Int, val icon: Int, val pkg: String?)

private val Places =
    listOf(
        Place(GlassPlaces.LAB, R.string.laboratory_title, R.drawable.materialsymbols_ic_science_rounded_filled, null),
        Place(
            GlassPlaces.DIALER,
            R.string.liquid_glass_place_dialer,
            R.drawable.materialsymbols_ic_call_rounded_filled,
            "com.penguin.dialer",
        ),
    )

class LiquidGlassActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { LabTheme { LiquidGlass() } }
    }

    private fun installed(pkg: String?) =
        pkg == null ||
            try {
                packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }

    @Composable
    private fun LiquidGlass() {
        val context = this
        var enabled by remember { mutableStateOf(LiquidGlassStore.isEnabled(context)) }
        var tabBars by remember { mutableStateOf(TabBarStore.isEnabled(context)) }
        var style by remember { mutableStateOf(LiquidGlassStore.style(context)) }
        var dualTone by remember { mutableStateOf(LiquidGlassStore.isDualTone(context)) }
        var plainDualTone by remember { mutableStateOf(LiquidGlassStore.isPlainDualTone(context)) }
        var shade by remember { mutableStateOf(LiquidGlassStore.isShade(context)) }
        val places = remember { Places.filter { installed(it.pkg) } }
        val placeOn = remember { places.associate { it.id to mutableStateOf(GlassPlaces.isOn(context, it.id)) } }
        // Bumped by Reset so the sliders read the defaults back.
        var lookGeneration by remember { mutableIntStateOf(0) }
        var notifGeneration by remember { mutableIntStateOf(0) }
        var qsGeneration by remember { mutableIntStateOf(0) }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

        @Composable
        fun Footer(text: Int) {
            Text(
                stringResource(text),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }

        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.liquid_glass_title)) },
                    subtitle = { Text(stringResource(R.string.liquid_glass_entry_summary)) },
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = null)
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { padding ->
            LazyColumn(
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    )
            ) {
                item { SectionHeader(stringResource(R.string.liquid_glass_system_header)) }
                item {
                    SegmentedGroup {
                        SwitchItem(
                            title = stringResource(R.string.liquid_glass_use),
                            supporting = stringResource(R.string.liquid_glass_use_summary),
                            checked = enabled,
                            onCheckedChange = {
                                LiquidGlassStore.setEnabled(context, it)
                                enabled = it
                            },
                            index = 0,
                            count = 1,
                            icon = R.drawable.materialsymbols_ic_water_drop_rounded_filled,
                        )
                    }
                }
                item { SectionHeader(stringResource(R.string.background_blur_header)) }
                item {
                    SegmentedGroup {
                        PercentItem(
                            title = stringResource(R.string.background_blur),
                            value =
                                Settings.System.getInt(
                                    context.contentResolver,
                                    BLUR_INTENSITY_KEY,
                                    100,
                                ).coerceIn(0, 200) / 200f,
                            onValueChange = {
                                Settings.System.putInt(
                                    context.contentResolver,
                                    BLUR_INTENSITY_KEY,
                                    Math.round(it * 200),
                                )
                            },
                            index = 0,
                            count = 1,
                            icon = R.drawable.materialsymbols_ic_blur_on_rounded_filled,
                            scale = 2f,
                        )
                    }
                }
                item { Footer(R.string.background_blur_summary) }
                item { SectionHeader(stringResource(R.string.liquid_glass_style_header)) }
                item {
                    ConnectedChoice(
                        options = LiquidGlassStore.Style.entries,
                        selected = style,
                        onSelect = {
                            LiquidGlassStore.setStyle(context, it)
                            style = it
                        },
                        enabled = enabled,
                        label = {
                            stringResource(
                                when (it) {
                                    LiquidGlassStore.Style.Ios -> R.string.liquid_glass_style_ios
                                    LiquidGlassStore.Style.ColorOs ->
                                        R.string.liquid_glass_style_coloros
                                }
                            )
                        },
                    )
                }
                item {
                    Footer(
                        if (style == LiquidGlassStore.Style.ColorOs)
                            R.string.liquid_glass_style_coloros_summary
                        else R.string.liquid_glass_style_ios_summary
                    )
                }

                item { SectionHeader(stringResource(R.string.liquid_glass_places_header)) }
                item {
                    SegmentedGroup {
                        places.forEachIndexed { index, place ->
                            var on by placeOn.getValue(place.id)
                            SwitchItem(
                                title = stringResource(place.title),
                                checked = on,
                                onCheckedChange = {
                                    GlassPlaces.setOn(context, place.id, it)
                                    on = it
                                },
                                index = index,
                                count = places.size,
                                icon = place.icon,
                            )
                        }
                    }
                }
                item { Footer(R.string.liquid_glass_places_summary) }

                item { SectionHeader(stringResource(R.string.liquid_glass_look_header)) }
                item { Preview() }
                item(key = "look-$lookGeneration") {
                    SegmentedGroup {
                        LookSlider(R.string.liquid_glass_blur, GlassLook.BLUR, 100, 200, 0, 5,
                            R.drawable.materialsymbols_ic_blur_on_rounded_filled)
                        SignedSliderItem(
                            title = stringResource(R.string.liquid_glass_tint),
                            value = LiquidGlassStore.look(context, GlassLook.TINT, 0) / 100f,
                            onValueChange = {
                                LiquidGlassStore.setLook(context, GlassLook.TINT, Math.round(it * 100))
                            },
                            index = 1,
                            count = 5,
                            icon = R.drawable.materialsymbols_ic_contrast_rounded_filled,
                        )
                        LookSlider(R.string.liquid_glass_frost, GlassLook.FROST, 100, 200, 2, 5,
                            R.drawable.materialsymbols_ic_opacity_rounded_filled)
                        LookSlider(R.string.liquid_glass_highlight, GlassLook.HIGHLIGHT, 100, 200, 3, 5,
                            R.drawable.materialsymbols_ic_flare_rounded_filled)
                        LookSlider(R.string.liquid_glass_refraction_header, GlassLook.REFRACTION, 60, 100, 4, 5,
                            R.drawable.materialsymbols_ic_water_drop_rounded_filled)
                    }
                }
                item { Footer(R.string.liquid_glass_look_summary) }
                item {
                    SegmentedGroup {
                        SegmentedListItem(
                            onClick = {
                                LiquidGlassStore.resetLook(context)
                                lookGeneration++
                            },
                            shapes = ListItemDefaults.segmentedShapes(0, 1),
                            leadingContent = {
                                Icon(
                                    painterResource(R.drawable.materialsymbols_ic_restart_alt_rounded_filled),
                                    contentDescription = null,
                                )
                            },
                        ) {
                            Text(stringResource(R.string.liquid_glass_look_reset))
                        }
                    }
                }

                item { SectionHeader(stringResource(R.string.liquid_glass_notif_header)) }
                item { NotificationPreview() }
                item(key = "notif-$notifGeneration") { NotificationLook() }
                item { Footer(R.string.liquid_glass_notif_summary) }
                item {
                    SegmentedGroup {
                        SegmentedListItem(
                            onClick = {
                                LiquidGlassStore.resetNotif(context)
                                notifGeneration++
                            },
                            shapes = ListItemDefaults.segmentedShapes(0, 1),
                            leadingContent = {
                                Icon(
                                    painterResource(R.drawable.materialsymbols_ic_restart_alt_rounded_filled),
                                    contentDescription = null,
                                )
                            },
                        ) {
                            Text(stringResource(R.string.liquid_glass_notif_reset))
                        }
                    }
                }

                item { SectionHeader(stringResource(R.string.liquid_glass_qs_header)) }
                item { QsPreview() }
                item(key = "qs-$qsGeneration") {
                    val q = LiquidGlassStore.Qs
                    SegmentedGroup {
                        LookSlider(R.string.liquid_glass_blur, q.BLUR, 100, 200, 0, 5,
                            R.drawable.materialsymbols_ic_blur_on_rounded_filled)
                        SignedSliderItem(
                            title = stringResource(R.string.liquid_glass_tint),
                            value = LiquidGlassStore.look(context, q.TINT, 0) / 100f,
                            onValueChange = {
                                LiquidGlassStore.setLook(context, q.TINT, Math.round(it * 100))
                            },
                            index = 1,
                            count = 5,
                            icon = R.drawable.materialsymbols_ic_contrast_rounded_filled,
                        )
                        LookSlider(R.string.liquid_glass_frost, q.FROST, 100, 200, 2, 5,
                            R.drawable.materialsymbols_ic_opacity_rounded_filled)
                        LookSlider(R.string.liquid_glass_highlight, q.HIGHLIGHT, 100, 200, 3, 5,
                            R.drawable.materialsymbols_ic_flare_rounded_filled)
                        LookSlider(R.string.liquid_glass_qs_dim, q.DIM, 100, 200, 4, 5,
                            R.drawable.materialsymbols_ic_brightness_medium_rounded_filled)
                    }
                }
                item { Footer(R.string.liquid_glass_qs_summary) }
                item {
                    SegmentedGroup {
                        SegmentedListItem(
                            onClick = {
                                LiquidGlassStore.resetQs(context)
                                qsGeneration++
                            },
                            shapes = ListItemDefaults.segmentedShapes(0, 1),
                            leadingContent = {
                                Icon(
                                    painterResource(R.drawable.materialsymbols_ic_restart_alt_rounded_filled),
                                    contentDescription = null,
                                )
                            },
                        ) {
                            Text(stringResource(R.string.liquid_glass_qs_reset))
                        }
                    }
                }

                item { EdgeHighlightSection { Footer(it) } }
                item { LockScreenGlassSection { Footer(it) } }
                item { HomeGlassSection(enabled) { Footer(it) } }

                item { SectionHeader(stringResource(R.string.liquid_glass_shade_header)) }
                item {
                    SegmentedGroup {
                        SwitchItem(
                            title = stringResource(R.string.liquid_glass_shade),
                            supporting = stringResource(R.string.liquid_glass_shade_summary),
                            checked = shade,
                            onCheckedChange = {
                                LiquidGlassStore.setShade(context, it)
                                shade = it
                            },
                            index = 0,
                            count = 2,
                            icon = R.drawable.materialsymbols_ic_tune_rounded_filled,
                            enabled = enabled,
                        )
                        // With glass in the shade this is the glass tint; otherwise the standard
                        // dual tone, so it works with Liquid Glass off too.
                        val glassShade = enabled && shade
                        SwitchItem(
                            title = stringResource(R.string.liquid_glass_dual_tone),
                            supporting =
                                stringResource(
                                    if (glassShade) R.string.liquid_glass_dual_tone_summary
                                    else R.string.liquid_glass_dual_tone_plain_summary
                                ),
                            checked = if (glassShade) dualTone else plainDualTone,
                            onCheckedChange = {
                                if (glassShade) {
                                    LiquidGlassStore.setDualTone(context, it)
                                    dualTone = it
                                } else {
                                    LiquidGlassStore.setPlainDualTone(context, it)
                                    plainDualTone = it
                                }
                            },
                            index = 1,
                            count = 2,
                        )
                    }
                }
                item { SectionHeader(stringResource(R.string.tab_bars_header)) }
                item {
                    SegmentedGroup {
                        SwitchItem(
                            title = stringResource(R.string.tab_bars_use),
                            supporting = stringResource(R.string.tab_bars_use_summary),
                            checked = tabBars,
                            onCheckedChange = {
                                TabBarStore.setEnabled(context, it)
                                tabBars = it
                            },
                            index = 0,
                            count = 2,
                            icon = R.drawable.materialsymbols_ic_dock_to_bottom_rounded_filled,
                        )
                        SegmentedListItem(
                            onClick = {
                                startActivity(Intent(context, TabBarAppsActivity::class.java))
                            },
                            shapes = ListItemDefaults.segmentedShapes(1, 2),
                            enabled = tabBars,
                            leadingContent = {
                                Icon(
                                    painterResource(R.drawable.materialsymbols_ic_apps_rounded_filled),
                                    contentDescription = null,
                                )
                            },
                            supportingContent = {
                                Text(stringResource(R.string.tab_bars_apps_summary))
                            },
                        ) {
                            Text(stringResource(R.string.tab_bars_apps_title))
                        }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.liquid_glass_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    )
                }
            }
        }
    }

    /** Blur, tint and header type of notification cards under Liquid Glass. */
    @Composable
    private fun NotificationLook() {
        val context = this
        val n = LiquidGlassStore.Notif
        val weightNames =
            listOf(
                stringResource(R.string.font_weight_regular),
                stringResource(R.string.font_weight_medium),
                stringResource(R.string.font_weight_semibold),
                stringResource(R.string.font_weight_bold),
                stringResource(R.string.font_weight_black),
            )
        fun weightIndex(key: String) =
            n.WEIGHTS.indexOf(LiquidGlassStore.look(context, key, n.DEFAULT_WEIGHT))
                .let { if (it < 0) n.WEIGHTS.indexOf(n.DEFAULT_WEIGHT) else it }
        var size by remember {
            mutableIntStateOf(
                n.SIZES.indexOf(LiquidGlassStore.look(context, n.HEADER_SIZE, 100))
                    .let { if (it < 0) n.SIZES.indexOf(100) else it }
            )
        }
        var headerWeight by remember { mutableIntStateOf(weightIndex(n.HEADER_WEIGHT)) }
        var titleWeight by remember { mutableIntStateOf(weightIndex(n.TITLE_WEIGHT)) }
        SegmentedGroup {
            LookSlider(R.string.liquid_glass_notif_blur, n.BLUR, 100, 200, 0, 5,
                R.drawable.materialsymbols_ic_blur_on_rounded_filled)
            SignedSliderItem(
                title = stringResource(R.string.liquid_glass_notif_tint),
                value = LiquidGlassStore.look(context, n.TINT, 0) / 100f,
                onValueChange = {
                    LiquidGlassStore.setLook(context, n.TINT, Math.round(it * 100))
                },
                index = 1,
                count = 5,
                icon = R.drawable.materialsymbols_ic_contrast_rounded_filled,
            )
            LevelItem(
                title = stringResource(R.string.liquid_glass_notif_header_size),
                labels = n.SIZES.map { "$it%" },
                value = size,
                onValueChange = {
                    size = it
                    LiquidGlassStore.setLook(context, n.HEADER_SIZE, n.SIZES[it])
                },
                index = 2,
                count = 5,
                icon = R.drawable.materialsymbols_ic_open_in_full_rounded_filled,
            )
            LevelItem(
                title = stringResource(R.string.liquid_glass_notif_header_weight),
                labels = weightNames,
                value = headerWeight,
                onValueChange = {
                    headerWeight = it
                    LiquidGlassStore.setLook(context, n.HEADER_WEIGHT, n.WEIGHTS[it])
                },
                index = 3,
                count = 5,
                icon = R.drawable.materialsymbols_ic_font_download_rounded_filled,
            )
            LevelItem(
                title = stringResource(R.string.liquid_glass_notif_title_weight),
                labels = weightNames,
                value = titleWeight,
                onValueChange = {
                    titleWeight = it
                    LiquidGlassStore.setLook(context, n.TITLE_WEIGHT, n.WEIGHTS[it])
                },
                index = 4,
                count = 5,
                icon = R.drawable.materialsymbols_ic_format_paint_rounded_filled,
            )
        }
    }

    /** A 0-[max]% look setting, [def] by default. */
    @Composable
    private fun LookSlider(title: Int, key: String, def: Int, max: Int, index: Int, count: Int, icon: Int) {
        PercentItem(
            title = stringResource(title),
            value = LiquidGlassStore.look(this, key, def).coerceIn(0, max) / max.toFloat(),
            onValueChange = {
                LiquidGlassStore.setLook(this, key, Math.round(it * max))
            },
            index = index,
            count = count,
            icon = icon,
            scale = max / 100f,
        )
    }

    /** A glass tab bar over something colourful, following the sliders live. */
    @Composable
    private fun Preview() {
        val backdrop = rememberBackdrop()
        val items = remember {
            listOf(TabItem(R.string.tab_originals, R.drawable.materialsymbols_ic_science_rounded_filled)) +
                LabTabs.all.take(2).map { TabItem(it.label, it.icon) }
        }
        var selected by remember { mutableIntStateOf(0) }
        Box(
            Modifier.fillMaxWidth()
                .padding(bottom = 8.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(28.dp))
        ) {
            PreviewBackdrop(backdrop, Modifier.fillMaxSize())
            FloatingTabBar(
                items = items,
                selected = selected,
                onSelect = { selected = it },
                glass = true,
                collapsed = false,
                onExpand = {},
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            )
        }
    }
}

// Settings.System.BLUR_INTENSITY: scales the shade, bouncer, app drawer and recents blur.
private const val BLUR_INTENSITY_KEY = "blur_intensity"
