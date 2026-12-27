/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.penguin.laboratory.glass

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.laboratory.R
import com.penguin.laboratory.glass.rim.AxBlurCustomization
import com.penguin.laboratory.glass.rim.AxBlurCustomization.Rim
import com.penguin.laboratory.glass.rim.AxBlurRimPainter
import com.penguin.laboratory.ui.Backdrop
import com.penguin.laboratory.ui.ConnectedChoice
import com.penguin.laboratory.ui.LevelItem
import com.penguin.laboratory.ui.PercentItem
import com.penguin.laboratory.ui.SegmentedGroup
import com.penguin.laboratory.ui.SwitchItem
import com.penguin.laboratory.ui.rememberBackdrop

/**
 * The blur tint and edge highlight, read by SystemUI and the launcher through
 * AxBlurCustomization (Settings.Global, as Evolution X and Lunaris store them).
 */
object GlassRimStore {
    enum class Style { Frosted, Directional }

    enum class TintSource { Accent, Secondary }

    private fun get(context: Context, key: String, def: Int) =
        Settings.Global.getInt(context.contentResolver, key, def)

    private fun put(context: Context, key: String, value: Int) {
        Settings.Global.putInt(context.contentResolver, key, value)
    }

    fun rimOn(context: Context) = get(context, AxBlurCustomization.RIM_ENABLED, 0) != 0

    fun setRimOn(context: Context, on: Boolean) =
        put(context, AxBlurCustomization.RIM_ENABLED, if (on) 1 else 0)

    fun style(context: Context) =
        if (get(context, AxBlurCustomization.RIM_STYLE, AxBlurCustomization.DEFAULT_RIM_STYLE) ==
                AxBlurCustomization.RIM_STYLE_DIRECTIONAL_GLASS) Style.Directional
        else Style.Frosted

    fun setStyle(context: Context, style: Style) =
        put(
            context,
            AxBlurCustomization.RIM_STYLE,
            if (style == Style.Directional) AxBlurCustomization.RIM_STYLE_DIRECTIONAL_GLASS
            else AxBlurCustomization.RIM_STYLE_CLASSIC,
        )

    fun strength(context: Context) =
        get(context, AxBlurCustomization.RIM_STRENGTH, AxBlurCustomization.DEFAULT_RIM_STRENGTH)
            .coerceIn(0, 100)

    fun setStrength(context: Context, value: Int) =
        put(context, AxBlurCustomization.RIM_STRENGTH, value)

    fun angle(context: Context) =
        Math.floorMod(
            get(context, AxBlurCustomization.RIM_LIGHT_ANGLE, AxBlurCustomization.DEFAULT_RIM_LIGHT_ANGLE),
            360,
        )

    fun setAngle(context: Context, value: Int) =
        put(context, AxBlurCustomization.RIM_LIGHT_ANGLE, value)

    fun tintOn(context: Context) = get(context, AxBlurCustomization.TINT_ENABLED, 0) != 0

    fun setTintOn(context: Context, on: Boolean) =
        put(context, AxBlurCustomization.TINT_ENABLED, if (on) 1 else 0)

    fun tintSource(context: Context) =
        if (get(context, AxBlurCustomization.TINT_MODE, AxBlurCustomization.TINT_ACCENT) ==
                AxBlurCustomization.TINT_SECONDARY) TintSource.Secondary
        else TintSource.Accent

    fun setTintSource(context: Context, source: TintSource) =
        put(
            context,
            AxBlurCustomization.TINT_MODE,
            if (source == TintSource.Secondary) AxBlurCustomization.TINT_SECONDARY
            else AxBlurCustomization.TINT_ACCENT,
        )

    fun tintAlpha(context: Context) =
        get(context, AxBlurCustomization.TINT_ALPHA, 50).coerceIn(0, 100)

    fun setTintAlpha(context: Context, value: Int) =
        put(context, AxBlurCustomization.TINT_ALPHA, value)

    fun reset(context: Context) {
        for (key in listOf(
            AxBlurCustomization.RIM_ENABLED,
            AxBlurCustomization.RIM_STYLE,
            AxBlurCustomization.RIM_STRENGTH,
            AxBlurCustomization.RIM_LIGHT_ANGLE,
            AxBlurCustomization.RIM_TOP_ALPHA,
            AxBlurCustomization.RIM_BOTTOM_ALPHA,
            AxBlurCustomization.RIM_EDGE_WIDTH,
            AxBlurCustomization.RIM_GLOW_DEPTH,
            AxBlurCustomization.RIM_GLOW_ALPHA,
            AxBlurCustomization.TINT_ENABLED,
            AxBlurCustomization.TINT_MODE,
            AxBlurCustomization.TINT_ALPHA,
        )) {
            Settings.Global.putString(context.contentResolver, key, null)
        }
    }

    /** Top %, bottom %, edge (0.1 dp), glow depth (0.1 dp), glow %: set by the presets. */
    fun contour(context: Context) =
        listOf(
            get(context, AxBlurCustomization.RIM_TOP_ALPHA, AxBlurCustomization.DEFAULT_RIM_TOP_ALPHA),
            get(context, AxBlurCustomization.RIM_BOTTOM_ALPHA, AxBlurCustomization.DEFAULT_RIM_BOTTOM_ALPHA),
            get(context, AxBlurCustomization.RIM_EDGE_WIDTH, AxBlurCustomization.DEFAULT_RIM_EDGE_WIDTH_TENTHS),
            get(context, AxBlurCustomization.RIM_GLOW_DEPTH, AxBlurCustomization.DEFAULT_RIM_GLOW_DEPTH_TENTHS),
            get(context, AxBlurCustomization.RIM_GLOW_ALPHA, AxBlurCustomization.DEFAULT_RIM_GLOW_ALPHA),
        )

    /** The rim SystemUI draws for these choices, with the other values at their defaults. */
    fun rim(style: Style, strength: Int, angle: Int, contour: List<Int>) =
        Rim(
            true,
            AxBlurCustomization.DEFAULT_RIM_COLOR,
            strength / 100f,
            contour[0] / 100f,
            contour[1] / 100f,
            AxBlurCustomization.DEFAULT_RIM_SIDE_ALPHA / 100f,
            contour[2] / 10f,
            contour[3] / 10f,
            contour[4] / 100f,
            AxBlurCustomization.DEFAULT_RIM_CORNER_WIDTH_SCALE / 100f,
            AxBlurCustomization.DEFAULT_RIM_CORNER_ALPHA_SCALE / 100f,
            AxBlurCustomization.DEFAULT_RIM_CORNER_TAPER_POWER_TENTHS / 10f,
            if (style == Style.Directional) AxBlurCustomization.RIM_STYLE_DIRECTIONAL_GLASS
            else AxBlurCustomization.RIM_STYLE_CLASSIC,
            angle.toFloat(),
            AxBlurCustomization.DEFAULT_RIM_LIGHT_INTENSITY / 100f,
            AxBlurCustomization.DEFAULT_RIM_OPPOSITE_INTENSITY / 100f,
            AxBlurCustomization.DEFAULT_RIM_LIGHT_ANGLE_RANGE / 100f,
            AxBlurCustomization.DEFAULT_RIM_GLASS_EDGE_WIDTH_TENTHS / 10f,
            AxBlurCustomization.DEFAULT_RIM_GLASS_EDGE_POW_TENTHS / 10f,
        )

    /** The tint colour as AxBlurCustomization resolves it. */
    fun tint(context: Context, source: TintSource, alpha: Int): Int {
        val color =
            context.getColor(
                if (source == TintSource.Secondary) android.R.color.system_accent2_500
                else android.R.color.system_accent1_500
            )
        return (color and 0xFFFFFF) or (Math.round(alpha * 255f / 100f) shl 24)
    }
}

/** Lock screen and home screen glass settings of Penguin Laboratory. */
object PlaceGlassStore {
    /** Read by SystemUI: the lock screen clock drawn as glass. */
    const val CLOCK = "lock_screen_clock_glass"
    /** Read by SystemUI: keeps the date and weather out of the clock glass. */
    const val CLOCK_ONLY = "lock_screen_clock_glass_clock_only"
    /** Read by the launcher; see its LiquidGlass. */
    const val FOLDERS = "penguin_liquid_glass_folders"
    const val SEARCH = "penguin_liquid_glass_search_pill"
    /** Read by the launcher: the blur of folders and the search pill, in percent. */
    const val SEARCH_BLUR = "penguin_liquid_glass_search_blur"
    /** Read by SystemUI: the lock screen glass blur (clock glass and cards), in percent. */
    const val LOCK_BLUR = "penguin_liquid_glass_lock_blur"

    val LOCK_KEYS = listOf(CLOCK, CLOCK_ONLY, LOCK_BLUR)
    val HOME_KEYS = listOf(FOLDERS, SEARCH, SEARCH_BLUR)

    fun get(context: Context, key: String, def: Int) =
        Settings.Secure.getInt(context.contentResolver, key, def)

    fun put(context: Context, key: String, value: Int) {
        Settings.Secure.putInt(context.contentResolver, key, value)
    }
}

/** A pane of [backdrop] blurred by [blur] and washed with [fill]; the edge is drawn by the caller. */
@Composable
private fun BackdropPane(
    backdrop: Backdrop,
    shape: Shape,
    blur: Dp,
    fill: Color,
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
                .drawWithContent {
                    translate(backdrop.origin.x - origin.x, backdrop.origin.y - origin.y) {
                        drawLayer(backdrop.layer)
                    }
                }
        )
        Box(Modifier.matchParentSize().clip(shape).background(fill))
        content()
    }
}

/** The edge highlight as SystemUI draws it, or nothing for a null [rim]. */
@Composable
internal fun Modifier.edgeHighlight(rim: Rim?, radius: Dp): Modifier {
    val painter = remember { AxBlurRimPainter() }
    if (rim == null) return this
    return drawWithContent {
        drawContent()
        drawIntoCanvas {
            painter.draw(
                it.nativeCanvas, rim, density, 0f, 0f, size.width, size.height,
                radius.toPx(), null, 255,
            )
        }
    }
}

/** Tint and edge highlight of every glass and blurred surface, from Evolution X. */
@Composable
internal fun EdgeHighlightSection(footer: @Composable (Int) -> Unit) {
    val context = LocalContext.current
    var rimOn by remember { mutableStateOf(GlassRimStore.rimOn(context)) }
    var style by remember { mutableStateOf(GlassRimStore.style(context)) }
    var strength by remember { mutableIntStateOf(GlassRimStore.strength(context)) }
    var angle by remember { mutableIntStateOf(GlassRimStore.angle(context)) }
    var tintOn by remember { mutableStateOf(GlassRimStore.tintOn(context)) }
    var source by remember { mutableStateOf(GlassRimStore.tintSource(context)) }
    var tintAlpha by remember { mutableIntStateOf(GlassRimStore.tintAlpha(context)) }
    val showAngle = rimOn && style == GlassRimStore.Style.Directional
    val rimCount = if (showAngle) 3 else 2

    Column {
        RimPreview(
            rim = if (rimOn) GlassRimStore.rim(style, strength, angle, GlassRimStore.contour(context)) else null,
            tint = if (tintOn) GlassRimStore.tint(context, source, tintAlpha) else 0,
        )
        SegmentedGroup {
            SwitchItem(
                title = stringResource(R.string.liquid_glass_rim),
                supporting = stringResource(R.string.liquid_glass_rim_summary),
                checked = rimOn,
                onCheckedChange = {
                    GlassRimStore.setRimOn(context, it)
                    rimOn = it
                },
                index = 0,
                count = rimCount,
                icon = R.drawable.materialsymbols_ic_highlight_rounded_filled,
            )
            PercentItem(
                title = stringResource(R.string.liquid_glass_rim_strength),
                value = strength / 100f,
                onValueChange = {
                    strength = Math.round(it * 100)
                    GlassRimStore.setStrength(context, strength)
                },
                index = 1,
                count = rimCount,
                icon = R.drawable.materialsymbols_ic_flare_rounded_filled,
                enabled = rimOn,
            )
            if (showAngle) {
                LevelItem(
                    title = stringResource(R.string.liquid_glass_rim_angle),
                    labels = AngleLabels,
                    value = angle / AngleStep,
                    onValueChange = {
                        angle = it * AngleStep
                        GlassRimStore.setAngle(context, angle)
                    },
                    index = 2,
                    count = 3,
                    icon = R.drawable.materialsymbols_ic_rotate_right_rounded_filled,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        ConnectedChoice(
            options = GlassRimStore.Style.entries,
            selected = style,
            onSelect = {
                GlassRimStore.setStyle(context, it)
                style = it
            },
            enabled = rimOn,
            label = {
                stringResource(
                    when (it) {
                        GlassRimStore.Style.Frosted -> R.string.liquid_glass_rim_style_frosted
                        GlassRimStore.Style.Directional -> R.string.liquid_glass_rim_style_directional
                    }
                )
            },
        )
        footer(R.string.liquid_glass_rim_footer)
        SegmentedGroup {
            SwitchItem(
                title = stringResource(R.string.liquid_glass_blur_tint),
                supporting = stringResource(R.string.liquid_glass_blur_tint_summary),
                checked = tintOn,
                onCheckedChange = {
                    GlassRimStore.setTintOn(context, it)
                    tintOn = it
                },
                index = 0,
                count = 2,
                icon = R.drawable.materialsymbols_ic_palette_rounded_filled,
            )
            PercentItem(
                title = stringResource(R.string.liquid_glass_blur_tint_intensity),
                value = tintAlpha / 100f,
                onValueChange = {
                    tintAlpha = Math.round(it * 100)
                    GlassRimStore.setTintAlpha(context, tintAlpha)
                },
                index = 1,
                count = 2,
                icon = R.drawable.materialsymbols_ic_colorize_rounded_filled,
                enabled = tintOn,
            )
        }
        Spacer(Modifier.height(8.dp))
        ConnectedChoice(
            options = GlassRimStore.TintSource.entries,
            selected = source,
            onSelect = {
                GlassRimStore.setTintSource(context, it)
                source = it
            },
            enabled = tintOn,
            label = {
                stringResource(
                    when (it) {
                        GlassRimStore.TintSource.Accent -> R.string.liquid_glass_blur_tint_accent
                        GlassRimStore.TintSource.Secondary -> R.string.liquid_glass_blur_tint_secondary
                    }
                )
            },
        )
    }
}

private const val AngleStep = 15
private val AngleLabels = (0 until 360 step AngleStep).map { "$it°" }

/** A card and a pill of glass with the tint and edge highlight as chosen. */
@Composable
private fun RimPreview(rim: Rim?, tint: Int) {
    val backdrop = rememberBackdrop()
    val fill = Color(tint).takeIf { tint != 0 } ?: Color.White.copy(alpha = 0.12f)
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(176.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        PreviewBackdrop(backdrop, Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.Center).padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BackdropPane(
                backdrop,
                RoundedCornerShape(24.dp),
                20.dp,
                fill,
                Modifier.widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .height(84.dp)
                    .edgeHighlight(rim, 24.dp),
            ) {
                Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp)) {
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFF2D55)))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            stringResource(R.string.liquid_glass_preview_notif_title),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            stringResource(R.string.liquid_glass_preview_notif_app),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            BackdropPane(
                backdrop,
                CircleShape,
                16.dp,
                fill,
                Modifier.size(width = 176.dp, height = 44.dp).edgeHighlight(rim, 22.dp),
            ) {
                Icon(
                    painterResource(R.drawable.materialsymbols_ic_search_rounded_filled),
                    null,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp).size(20.dp),
                )
            }
        }
    }
}

/** The lock screen clock, and the date and weather by it, as glass. */
@Composable
internal fun LockScreenGlassSection(footer: @Composable (Int) -> Unit) {
    val context = LocalContext.current
    var clock by remember { mutableStateOf(PlaceGlassStore.get(context, PlaceGlassStore.CLOCK, 0) != 0) }
    var date by remember {
        mutableStateOf(PlaceGlassStore.get(context, PlaceGlassStore.CLOCK_ONLY, 0) == 0)
    }
    var blur by remember {
        mutableFloatStateOf(PlaceGlassStore.get(context, PlaceGlassStore.LOCK_BLUR, 100).coerceIn(0, 200) / 200f)
    }
    Column {
        LockPreview(clock, clock && date, blur * 2f)
        SegmentedGroup {
            SwitchItem(
                title = stringResource(R.string.liquid_glass_lock_clock),
                supporting = stringResource(R.string.liquid_glass_lock_clock_summary),
                checked = clock,
                onCheckedChange = {
                    PlaceGlassStore.put(context, PlaceGlassStore.CLOCK, if (it) 1 else 0)
                    clock = it
                },
                index = 0,
                count = 3,
                icon = R.drawable.materialsymbols_ic_schedule_rounded_filled,
            )
            SwitchItem(
                title = stringResource(R.string.liquid_glass_lock_date),
                supporting = stringResource(R.string.liquid_glass_lock_date_summary),
                checked = date,
                onCheckedChange = {
                    PlaceGlassStore.put(context, PlaceGlassStore.CLOCK_ONLY, if (it) 0 else 1)
                    date = it
                },
                index = 1,
                count = 3,
                icon = R.drawable.materialsymbols_ic_partly_cloudy_day_rounded_filled,
                enabled = clock,
            )
            PercentItem(
                title = stringResource(R.string.liquid_glass_lock_blur),
                value = blur,
                onValueChange = {
                    blur = it
                    PlaceGlassStore.put(context, PlaceGlassStore.LOCK_BLUR, Math.round(it * 200))
                },
                index = 2,
                count = 3,
                icon = R.drawable.materialsymbols_ic_blur_on_rounded_filled,
                scale = 2f,
            )
        }
        footer(R.string.liquid_glass_lock_footer)
    }
}

/** Frosted, lit glyphs as the clock glass reads; solid white otherwise. */
private fun glassText(glass: Boolean, size: Float) =
    if (glass) {
        TextStyle(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.35f))),
            shadow = Shadow(Color.Black.copy(alpha = 0.25f), Offset(0f, 2f), 8f),
            fontSize = size.sp,
        )
    } else {
        TextStyle(color = Color.White, fontSize = size.sp)
    }

@Composable
private fun LockPreview(clock: Boolean, date: Boolean, blur: Float) {
    val backdrop = rememberBackdrop()
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(216.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        PreviewBackdrop(backdrop, Modifier.fillMaxSize())
        Icon(
            painterResource(R.drawable.materialsymbols_ic_lock_rounded_filled),
            null,
            tint = Color.White,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp).size(18.dp),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.materialsymbols_ic_partly_cloudy_day_rounded_filled),
                    null,
                    tint = if (date) Color.White.copy(alpha = 0.6f) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.liquid_glass_lock_preview_date), style = glassText(date, 15f))
            }
            Text(
                stringResource(R.string.liquid_glass_lock_preview_time),
                style = glassText(clock, 72f).copy(fontWeight = FontWeight.SemiBold),
            )
        }
        // A notification card, frosted by the lock screen blur.
        BackdropPane(
            backdrop,
            RoundedCornerShape(16.dp),
            14.dp * blur,
            Color.Black.copy(alpha = 0.12f),
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 12.dp)
                .size(width = 240.dp, height = 36.dp)
                .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
        ) {
            Text(
                stringResource(R.string.liquid_glass_lock_preview_card),
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 14.dp),
            )
        }
    }
}

/** Folders and the search pill on the home screen. */
@Composable
internal fun HomeGlassSection(glassOn: Boolean, footer: @Composable (Int) -> Unit) {
    val context = LocalContext.current
    var folders by remember { mutableStateOf(PlaceGlassStore.get(context, PlaceGlassStore.FOLDERS, 1) != 0) }
    var search by remember { mutableStateOf(PlaceGlassStore.get(context, PlaceGlassStore.SEARCH, 1) != 0) }
    var frost by remember {
        mutableFloatStateOf(PlaceGlassStore.get(context, PlaceGlassStore.SEARCH_BLUR, 100).coerceIn(0, 200) / 200f)
    }
    Column {
        HomePreview(folders && glassOn, search, frost * 2f)
        SegmentedGroup {
            SwitchItem(
                title = stringResource(R.string.liquid_glass_home_folders),
                supporting = stringResource(R.string.liquid_glass_home_folders_summary),
                checked = folders,
                onCheckedChange = {
                    PlaceGlassStore.put(context, PlaceGlassStore.FOLDERS, if (it) 1 else 0)
                    folders = it
                },
                index = 0,
                count = 3,
                icon = R.drawable.materialsymbols_ic_folder_rounded_filled,
                enabled = glassOn,
            )
            SwitchItem(
                title = stringResource(R.string.liquid_glass_home_search),
                supporting = stringResource(R.string.liquid_glass_home_search_summary),
                checked = search,
                onCheckedChange = {
                    PlaceGlassStore.put(context, PlaceGlassStore.SEARCH, if (it) 1 else 0)
                    search = it
                },
                index = 1,
                count = 3,
                icon = R.drawable.materialsymbols_ic_search_rounded_filled,
            )
            PercentItem(
                title = stringResource(R.string.liquid_glass_home_blur),
                value = frost,
                onValueChange = {
                    frost = it
                    PlaceGlassStore.put(context, PlaceGlassStore.SEARCH_BLUR, Math.round(it * 200))
                },
                index = 2,
                count = 3,
                icon = R.drawable.materialsymbols_ic_blur_on_rounded_filled,
                enabled = search || (folders && glassOn),
                scale = 2f,
            )
        }
        footer(R.string.liquid_glass_home_footer)
    }
}

@Composable
private fun HomePreview(folderGlass: Boolean, searchGlass: Boolean, frost: Float) {
    val backdrop = rememberBackdrop()
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .height(176.dp)
            .clip(RoundedCornerShape(28.dp))
    ) {
        PreviewBackdrop(backdrop, Modifier.fillMaxSize())
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // A folder: the launcher's lighter veil and lit rim under glass, a denser fill without.
            val folderShape = RoundedCornerShape(18.dp)
            BackdropPane(
                backdrop,
                folderShape,
                12.dp * frost,
                Color.White.copy(alpha = if (folderGlass) 0.18f else 0.32f),
                Modifier.size(72.dp)
                    .then(
                        if (folderGlass) {
                            Modifier.border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.6f), Color.Transparent, Color.White.copy(alpha = 0.3f))
                                ),
                                folderShape,
                            )
                        } else Modifier
                    ),
            ) {
                Column(
                    Modifier.align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (row in listOf(listOf(0xFF34C759, 0xFF0A84FF), listOf(0xFFFF9F0A, 0xFFFF375F))) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (c in row) {
                                Box(Modifier.size(20.dp).clip(RoundedCornerShape(6.dp)).background(Color(c)))
                            }
                        }
                    }
                }
            }
            // The search pill: glass at the chosen frost, or the plain fill.
            BackdropPane(
                backdrop,
                CircleShape,
                if (searchGlass) 6.dp * frost else 0.dp,
                if (searchGlass) Color.Black.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.31f),
                Modifier.size(width = 200.dp, height = 44.dp)
                    .then(
                        if (searchGlass) Modifier
                        else Modifier.background(Color.Black.copy(alpha = 0.31f), CircleShape)
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            ) {
                Row(
                    Modifier.align(Alignment.CenterStart).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.materialsymbols_ic_search_rounded_filled),
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.liquid_glass_home_preview_search),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                    )
                }
            }
        }
    }
}
