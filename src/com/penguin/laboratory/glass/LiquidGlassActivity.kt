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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.saveable.rememberSaveable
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
    const val KEY = "penguin_liquid_glass"

    fun isEnabled(context: Context) = Settings.Secure.getInt(context.contentResolver, KEY, 0) != 0

    fun setEnabled(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, KEY, if (enabled) 1 else 0)
    }

    enum class Style { Ios, ColorOs }

    const val STYLE_KEY = "penguin_liquid_glass_style"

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

    /**
     * Read by the window manager, which hands it to SurfaceFlinger, and by the launcher and
     * SystemUI.
     */
    const val LENS_KEY = "penguin_liquid_glass_lens"
    const val LENS_DEPTH = "penguin_liquid_glass_lens_depth"
    const val LENS_BEND = "penguin_liquid_glass_lens_bend"
    const val LENS_CHROMA = "penguin_liquid_glass_lens_chroma"
    const val LENS_FROST = "penguin_liquid_glass_lens_frost"
    val LENS_KEYS = listOf(LENS_DEPTH, LENS_BEND, LENS_CHROMA, LENS_FROST)

    fun isLens(context: Context) = Settings.Secure.getInt(context.contentResolver, LENS_KEY, 0) != 0

    fun setLens(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, LENS_KEY, if (enabled) 1 else 0)
    }

    const val SHADE_WALLPAPER_KEY = "penguin_shade_lock_wallpaper"

    fun isShadeWallpaper(context: Context) =
        Settings.Secure.getInt(context.contentResolver, SHADE_WALLPAPER_KEY, 0) != 0

    fun setShadeWallpaper(context: Context, enabled: Boolean) {
        Settings.Secure.putInt(context.contentResolver, SHADE_WALLPAPER_KEY, if (enabled) 1 else 0)
    }

    /** Glass in the shade; off gives Quick Settings and notifications the plain blur. */
    const val SHADE_KEY = "penguin_liquid_glass_shade"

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

    /** Clears [keys], so each reads its default. */
    fun reset(context: Context, keys: List<String>) {
        keys.forEach { Settings.Secure.putString(context.contentResolver, it, null) }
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
        Place(
            GlassPlaces.BROWSER,
            R.string.liquid_glass_place_browser,
            R.drawable.materialsymbols_ic_public_rounded_filled,
            "com.penguin.browser",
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

    private enum class Page(val title: Int, val summary: Int, val icon: Int) {
        Main(R.string.liquid_glass_title, R.string.liquid_glass_entry_summary,
            R.drawable.materialsymbols_ic_water_drop_rounded_filled),
        Glass(R.string.glass_page_glass, R.string.glass_page_glass_summary,
            R.drawable.materialsymbols_ic_water_drop_rounded_filled),
        Edge(R.string.liquid_glass_rim_header, R.string.glass_page_edge_summary,
            R.drawable.materialsymbols_ic_highlight_rounded_filled),
        Shade(R.string.glass_page_shade, R.string.glass_page_shade_summary,
            R.drawable.materialsymbols_ic_tune_rounded_filled),
        Lock(R.string.liquid_glass_lock_header, R.string.glass_page_lock_summary,
            R.drawable.materialsymbols_ic_lock_rounded_filled),
        Home(R.string.liquid_glass_home_header, R.string.glass_page_home_summary,
            R.drawable.materialsymbols_ic_folder_rounded_filled),
        Apps(R.string.glass_page_apps, R.string.glass_page_apps_summary,
            R.drawable.materialsymbols_ic_apps_rounded_filled),
    }

    @Composable
    private fun LiquidGlass() {
        var page by rememberSaveable { mutableStateOf(Page.Main) }
        BackHandler(enabled = page != Page.Main) { page = Page.Main }
        val mainList = rememberLazyListState()
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val into = if (targetState == Page.Main) -1 else 1
                (slideInHorizontally { it / 8 * into } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 8 * into } + fadeOut())
            },
            label = "glass page",
        ) { shown ->
            GlassPage(
                shown,
                if (shown == Page.Main) mainList else rememberLazyListState(),
                onOpen = { page = it },
                onBack = { if (shown == Page.Main) finish() else page = Page.Main },
            )
        }
    }

    @Composable
    private fun GlassPage(
        page: Page,
        listState: LazyListState,
        onOpen: (Page) -> Unit,
        onBack: () -> Unit,
    ) {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text(stringResource(page.title)) },
                    subtitle = { Text(stringResource(page.summary)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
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
            // Bumped by a preset or a reset, so everything reads its setting back.
            var generation by remember { mutableIntStateOf(0) }
            LazyColumn(
                state = listState,
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp,
                    ),
                modifier = Modifier.fillMaxSize(),
            ) {
                when (page) {
                    Page.Main -> mainPage(generation, onOpen) { generation++ }
                    Page.Glass -> glassPage(generation)
                    Page.Edge ->
                        item(key = "edge-$generation") { EdgeHighlightSection { Footer(it) } }
                    Page.Shade -> shadePage(generation)
                    Page.Lock ->
                        item(key = "lock-$generation") { LockScreenGlassSection { Footer(it) } }
                    Page.Home ->
                        item(key = "home-$generation") {
                            HomeGlassSection(LiquidGlassStore.isEnabled(this@LiquidGlassActivity)) {
                                Footer(it)
                            }
                        }
                    Page.Apps -> appsPage()
                }
                if (page != Page.Main && page != Page.Apps) {
                    item(key = "reset") {
                        ResetItem {
                            reset(page)
                            generation++
                        }
                    }
                }
            }
        }
    }

    private fun reset(page: Page) {
        val store = LiquidGlassStore
        when (page) {
            Page.Glass -> store.reset(this, GlassLook.KEYS + store.LENS_KEYS)
            Page.Edge -> GlassRimStore.reset(this)
            Page.Shade -> store.reset(this, LiquidGlassStore.Notif.KEYS + LiquidGlassStore.Qs.KEYS)
            Page.Lock -> store.reset(this, PlaceGlassStore.LOCK_KEYS)
            Page.Home -> store.reset(this, PlaceGlassStore.HOME_KEYS)
            Page.Main,
            Page.Apps -> {}
        }
    }

    @Composable
    private fun Footer(text: Int) {
        Text(
            stringResource(text),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }

    @Composable
    private fun ResetItem(onClick: () -> Unit) {
        SegmentedGroup(Modifier.padding(top = 16.dp)) {
            SegmentedListItem(
                onClick = onClick,
                shapes = ListItemDefaults.segmentedShapes(0, 1),
                leadingContent = {
                    Icon(
                        painterResource(R.drawable.materialsymbols_ic_restart_alt_rounded_filled),
                        contentDescription = null,
                    )
                },
            ) {
                Text(stringResource(R.string.glass_page_reset))
            }
        }
    }

    private fun LazyListScope.mainPage(
        generation: Int,
        onOpen: (Page) -> Unit,
        onPreset: () -> Unit,
    ) {
        val context = this@LiquidGlassActivity
        item(key = "use-$generation") {
            var enabled by remember { mutableStateOf(LiquidGlassStore.isEnabled(context)) }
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
        item { SectionHeader(stringResource(R.string.glass_presets_header)) }
        item(key = "presets") { GlassPresetRow(onPreset) }
        item { Footer(R.string.glass_presets_summary) }

        item { SectionHeader(stringResource(R.string.background_blur_header)) }
        item(key = "background-blur-$generation") {
            SegmentedGroup {
                PercentItem(
                    title = stringResource(R.string.background_blur),
                    value =
                        Settings.System.getInt(contentResolver, BLUR_INTENSITY_KEY, 100)
                            .coerceIn(0, 200) / 200f,
                    onValueChange = {
                        Settings.System.putInt(
                            contentResolver,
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

        item { SectionHeader(stringResource(R.string.glass_page_tune_header)) }
        item {
            val pages = Page.entries - Page.Main
            SegmentedGroup {
                pages.forEachIndexed { index, page ->
                    SegmentedListItem(
                        onClick = { onOpen(page) },
                        shapes = ListItemDefaults.segmentedShapes(index, pages.size),
                        leadingContent = {
                            Icon(painterResource(page.icon), contentDescription = null)
                        },
                        supportingContent = { Text(stringResource(page.summary)) },
                    ) {
                        Text(stringResource(page.title))
                    }
                }
            }
        }
    }

    private fun LazyListScope.glassPage(generation: Int) {
        val context = this@LiquidGlassActivity
        item { Preview() }
        item(key = "style") {
            var style by remember { mutableStateOf(LiquidGlassStore.style(context)) }
            Column {
                SectionHeader(stringResource(R.string.liquid_glass_style_header))
                ConnectedChoice(
                    options = LiquidGlassStore.Style.entries,
                    selected = style,
                    onSelect = {
                        LiquidGlassStore.setStyle(context, it)
                        style = it
                    },
                    enabled = LiquidGlassStore.isEnabled(context),
                    label = {
                        stringResource(
                            when (it) {
                                LiquidGlassStore.Style.Ios -> R.string.liquid_glass_style_ios
                                LiquidGlassStore.Style.ColorOs -> R.string.liquid_glass_style_coloros
                            }
                        )
                    },
                )
                Footer(
                    if (style == LiquidGlassStore.Style.ColorOs)
                        R.string.liquid_glass_style_coloros_summary
                    else R.string.liquid_glass_style_ios_summary
                )
            }
        }

        item { SectionHeader(stringResource(R.string.liquid_glass_look_header)) }
        item(key = "look-$generation") {
            SegmentedGroup {
                LookSlider(R.string.liquid_glass_blur, GlassLook.BLUR, 100, 200, 0, 5,
                    R.drawable.materialsymbols_ic_blur_on_rounded_filled)
                TintSlider(R.string.liquid_glass_tint, GlassLook.TINT, 1, 5)
                LookSlider(R.string.liquid_glass_frost, GlassLook.FROST, 100, 200, 2, 5,
                    R.drawable.materialsymbols_ic_opacity_rounded_filled)
                LookSlider(R.string.liquid_glass_highlight, GlassLook.HIGHLIGHT, 100, 200, 3, 5,
                    R.drawable.materialsymbols_ic_flare_rounded_filled)
                LookSlider(R.string.liquid_glass_refraction_header, GlassLook.REFRACTION, 60, 100, 4, 5,
                    R.drawable.materialsymbols_ic_water_drop_rounded_filled)
            }
        }
        item { Footer(R.string.liquid_glass_look_summary) }

        item { SectionHeader(stringResource(R.string.liquid_glass_lens_header)) }
        item(key = "lens-$generation") {
            var lens by remember { mutableStateOf(LiquidGlassStore.isLens(context)) }
            val count = if (lens) 5 else 1
            SegmentedGroup {
                SwitchItem(
                    title = stringResource(R.string.liquid_glass_lens),
                    supporting = stringResource(R.string.liquid_glass_lens_summary),
                    checked = lens,
                    onCheckedChange = {
                        LiquidGlassStore.setLens(context, it)
                        lens = it
                    },
                    index = 0,
                    count = count,
                    icon = R.drawable.materialsymbols_ic_water_drop_rounded_filled,
                )
                if (lens) {
                    LookSlider(R.string.liquid_glass_lens_depth, LiquidGlassStore.LENS_DEPTH,
                        50, 100, 1, count, R.drawable.materialsymbols_ic_opacity_rounded_filled)
                    LookSlider(R.string.liquid_glass_lens_bend, LiquidGlassStore.LENS_BEND,
                        60, 100, 2, count, R.drawable.materialsymbols_ic_water_drop_rounded_filled)
                    LookSlider(R.string.liquid_glass_lens_chroma, LiquidGlassStore.LENS_CHROMA,
                        12, 100, 3, count, R.drawable.materialsymbols_ic_flare_rounded_filled)
                    LookSlider(R.string.liquid_glass_lens_frost, LiquidGlassStore.LENS_FROST,
                        0, 100, 4, count, R.drawable.materialsymbols_ic_blur_on_rounded_filled)
                }
            }
        }
        item { Footer(R.string.liquid_glass_lens_footer) }
    }

    private fun LazyListScope.shadePage(generation: Int) {
        item(key = "shade") { ShadeSwitches() }

        item { SectionHeader(stringResource(R.string.liquid_glass_notif_header)) }
        item { NotificationPreview() }
        item(key = "notif-$generation") { NotificationLook() }
        item { Footer(R.string.liquid_glass_notif_summary) }

        item { SectionHeader(stringResource(R.string.liquid_glass_qs_header)) }
        item { QsPreview() }
        item(key = "qs-$generation") {
            val q = LiquidGlassStore.Qs
            SegmentedGroup {
                LookSlider(R.string.liquid_glass_blur, q.BLUR, 100, 200, 0, 5,
                    R.drawable.materialsymbols_ic_blur_on_rounded_filled)
                TintSlider(R.string.liquid_glass_tint, q.TINT, 1, 5)
                LookSlider(R.string.liquid_glass_frost, q.FROST, 100, 200, 2, 5,
                    R.drawable.materialsymbols_ic_opacity_rounded_filled)
                LookSlider(R.string.liquid_glass_highlight, q.HIGHLIGHT, 100, 200, 3, 5,
                    R.drawable.materialsymbols_ic_flare_rounded_filled)
                LookSlider(R.string.liquid_glass_qs_dim, q.DIM, 100, 200, 4, 5,
                    R.drawable.materialsymbols_ic_brightness_medium_rounded_filled)
            }
        }
        item { Footer(R.string.liquid_glass_qs_summary) }
    }

    @Composable
    private fun ShadeSwitches() {
        val context = this
        val enabled = LiquidGlassStore.isEnabled(context)
        var shade by remember { mutableStateOf(LiquidGlassStore.isShade(context)) }
        var dualTone by remember { mutableStateOf(LiquidGlassStore.isDualTone(context)) }
        var plainDualTone by remember { mutableStateOf(LiquidGlassStore.isPlainDualTone(context)) }
        var wallpaper by remember { mutableStateOf(LiquidGlassStore.isShadeWallpaper(context)) }
        // Tablets keep their own shade backdrop.
        val hasWallpaper = resources.configuration.smallestScreenWidthDp < 600
        val count = if (hasWallpaper) 3 else 2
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
                count = count,
                icon = R.drawable.materialsymbols_ic_tune_rounded_filled,
                enabled = enabled,
            )
            // The glass tint, or the standard dual tone without glass.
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
                count = count,
                icon = R.drawable.materialsymbols_ic_contrast_rounded_filled,
            )
            if (hasWallpaper) {
                SwitchItem(
                    title = stringResource(R.string.shade_wallpaper),
                    supporting = stringResource(R.string.shade_wallpaper_summary),
                    checked = wallpaper,
                    onCheckedChange = {
                        LiquidGlassStore.setShadeWallpaper(context, it)
                        wallpaper = it
                    },
                    index = 2,
                    count = count,
                    icon = R.drawable.materialsymbols_ic_image_rounded_filled,
                )
            }
        }
    }

    private fun LazyListScope.appsPage() {
        val context = this@LiquidGlassActivity
        item {
            val places = remember { Places.filter { installed(it.pkg) } }
            Column {
                SectionHeader(stringResource(R.string.liquid_glass_places_header))
                SegmentedGroup {
                    places.forEachIndexed { index, place ->
                        var on by remember { mutableStateOf(GlassPlaces.isOn(context, place.id)) }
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
                Footer(R.string.liquid_glass_places_summary)
            }
        }
        item {
            var tabBars by remember { mutableStateOf(TabBarStore.isEnabled(context)) }
            Column {
                SectionHeader(stringResource(R.string.tab_bars_header))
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
                        onClick = { startActivity(Intent(context, TabBarAppsActivity::class.java)) },
                        shapes = ListItemDefaults.segmentedShapes(1, 2),
                        enabled = tabBars,
                        leadingContent = {
                            Icon(
                                painterResource(R.drawable.materialsymbols_ic_apps_rounded_filled),
                                contentDescription = null,
                            )
                        },
                        supportingContent = { Text(stringResource(R.string.tab_bars_apps_summary)) },
                    ) {
                        Text(stringResource(R.string.tab_bars_apps_title))
                    }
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
            TintSlider(R.string.liquid_glass_notif_tint, n.TINT, 1, 5)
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
    private fun LookSlider(
        title: Int,
        key: String,
        def: Int,
        max: Int,
        index: Int,
        count: Int,
        icon: Int,
    ) {
        PercentItem(
            title = stringResource(title),
            value = LiquidGlassStore.look(this, key, def).coerceIn(0, max) / max.toFloat(),
            onValueChange = { LiquidGlassStore.setLook(this, key, Math.round(it * max)) },
            index = index,
            count = count,
            icon = icon,
            scale = max / 100f,
        )
    }

    /** A tint setting from -100 (black) to 100 (white), 0 by default. */
    @Composable
    private fun TintSlider(title: Int, key: String, index: Int, count: Int) {
        SignedSliderItem(
            title = stringResource(title),
            value = LiquidGlassStore.look(this, key, 0) / 100f,
            onValueChange = { LiquidGlassStore.setLook(this, key, Math.round(it * 100)) },
            index = index,
            count = count,
            icon = R.drawable.materialsymbols_ic_contrast_rounded_filled,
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
