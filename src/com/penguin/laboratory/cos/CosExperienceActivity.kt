/*
 * Copyright (C) 2026 The PenguinOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.penguin.laboratory.cos

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.penguin.laboratory.R
import com.penguin.laboratory.ui.ConnectedChoice
import com.penguin.laboratory.ui.LabTheme
import com.penguin.laboratory.ui.LevelItem
import com.penguin.laboratory.ui.SectionHeader
import com.penguin.laboratory.ui.SegmentedGroup
import com.penguin.laboratory.ui.SwitchItem

object CosExperienceStore {
    private const val ALL = "penguin_cos_experience"
    private const val CLOCK_STACKED = "penguin_cos_clock_stacked"
    private const val NOTIF_SPACING = "penguin_cos_notif_spacing"

    enum class Part(
        val key: String,
        val title: Int,
        val summary: Int,
        val icon: Int,
        val defaultOn: Boolean = false,
    ) {
        AppMotion(
            "penguin_cos_app_motion",
            R.string.cos_app_motion,
            R.string.cos_app_motion_summary,
            R.drawable.materialsymbols_ic_animation_rounded_filled,
            defaultOn = true,
        ),
        Recents(
            "penguin_cos_recents",
            R.string.cos_recents,
            R.string.cos_recents_summary,
            R.drawable.materialsymbols_ic_tab_recent_rounded_filled,
        ),
        Shade(
            "penguin_cos_shade",
            R.string.cos_shade,
            R.string.cos_shade_summary,
            R.drawable.materialsymbols_ic_swipe_up_rounded_filled,
        ),
        QuickSettings(
            "penguin_cos_qs",
            R.string.cos_qs,
            R.string.cos_qs_summary,
            R.drawable.materialsymbols_ic_toggle_on_rounded_filled,
        ),
        Volume(
            "penguin_cos_volume",
            R.string.cos_volume,
            R.string.cos_volume_summary,
            R.drawable.materialsymbols_ic_volume_up_rounded_filled,
        ),
        MediaLights(
            "penguin_cos_media",
            R.string.cos_media,
            R.string.cos_media_summary,
            R.drawable.materialsymbols_ic_graphic_eq_rounded_filled,
        ),
        LockscreenMedia(
            "penguin_cos_lockscreen_media",
            R.string.cos_lockscreen_media,
            R.string.cos_lockscreen_media_summary,
            R.drawable.materialsymbols_ic_music_note_rounded_filled,
        ),
        LockscreenGlass(
            "penguin_cos_lockscreen_glass",
            R.string.cos_lockscreen_glass,
            R.string.cos_lockscreen_glass_summary,
            R.drawable.materialsymbols_ic_blur_on_rounded_filled,
        ),
        Clock(
            "penguin_cos_clock",
            R.string.cos_clock,
            R.string.cos_clock_summary,
            R.drawable.materialsymbols_ic_schedule_rounded_filled,
        ),
        DataIcon(
            "penguin_cos_data_icon",
            R.string.cos_data_icon,
            R.string.cos_data_icon_summary,
            R.drawable.materialsymbols_ic_signal_cellular_alt_rounded_filled,
            defaultOn = false,
        ),
    }

    private fun all(context: Context, part: Part) =
        Settings.Secure.getInt(context.contentResolver, ALL, if (part.defaultOn) 1 else 0)

    fun isOn(context: Context, part: Part) =
        Settings.Secure.getInt(context.contentResolver, part.key, all(context, part)) == 1

    fun setOn(context: Context, part: Part, on: Boolean) {
        Settings.Secure.putInt(context.contentResolver, part.key, if (on) 1 else 0)
    }

    fun isClockStacked(context: Context) =
        Settings.Secure.getInt(context.contentResolver, CLOCK_STACKED, 0) == 1

    fun setClockStacked(context: Context, on: Boolean) {
        Settings.Secure.putInt(context.contentResolver, CLOCK_STACKED, if (on) 1 else 0)
    }

    fun isNotifSpacing(context: Context) =
        Settings.Secure.getInt(context.contentResolver, NOTIF_SPACING, 0) == 1

    fun setNotifSpacing(context: Context, on: Boolean) {
        Settings.Secure.putInt(context.contentResolver, NOTIF_SPACING, if (on) 1 else 0)
    }

    fun onCount(context: Context) = Part.entries.count { isOn(context, it) }

    fun setAll(context: Context, on: Boolean) {
        Settings.Secure.putInt(context.contentResolver, ALL, if (on) 1 else 0)
        Part.entries.forEach { setOn(context, it, on) }
    }
}

private const val MOTION_PRESET = "penguin_cos_motion_preset"

private enum class MotionControl(
    nameSuffix: String,
    val title: Int,
    val range: IntProgression,
    val default: Int,
    val part: CosExperienceStore.Part? = CosExperienceStore.Part.AppMotion,
) {
    OpenSpeed("open_speed", R.string.cos_motion_open_speed, 75..150 step 5, 100),
    OpenStiffness("open_stiffness", R.string.cos_motion_open_stiffness, 70..150 step 5, 100),
    OpenDamping("open_damping", R.string.cos_motion_open_damping, 96..120 step 2, 104),
    CloseSpeed("close_speed", R.string.cos_motion_close_speed, 80..140 step 5, 100),
    CloseDamping("close_damping", R.string.cos_motion_close_damping, 90..115 step 5, 100),
    CornerSpeed("corner_speed", R.string.cos_motion_corner_speed, 75..150 step 5, 100),
    OpenFade("open_fade", R.string.cos_motion_open_fade, 5..25, 10),
    CloseFade("close_fade", R.string.cos_motion_close_fade, 55..85 step 5, 70),
    RecentsStiffness(
        "recents_stiffness", R.string.cos_motion_recents_stiffness, 70..150 step 5, 100,
        CosExperienceStore.Part.Recents,
    ),
    FolderStiffness(
        "folder_stiffness", R.string.cos_motion_folder_stiffness, 75..150 step 5, 100, null,
    );

    val key = "penguin_cos_motion_$nameSuffix"
    val labels = range.map { "$it%" }

    fun read(context: Context): Int {
        val value = Settings.Secure.getInt(context.contentResolver, key, default)
            .coerceIn(range.first, range.last)
        return range.minBy { kotlin.math.abs(it - value) }
    }
}

class CosExperienceActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { LabTheme { CosExperience() } }
    }

    @Composable
    private fun CosExperience() {
        val parts = CosExperienceStore.Part.entries
        var on by remember {
            mutableStateOf(parts.associateWith { CosExperienceStore.isOn(this, it) })
        }
        var stacked by remember { mutableStateOf(CosExperienceStore.isClockStacked(this)) }
        var spacing by remember { mutableStateOf(CosExperienceStore.isNotifSpacing(this)) }
        val everything = on.values.all { it }
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.cos_title)) },
                    subtitle = { Text(stringResource(R.string.cos_entry_summary)) },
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
                item {
                    SegmentedGroup {
                        SwitchItem(
                            title = stringResource(R.string.cos_all),
                            supporting = stringResource(R.string.cos_all_summary),
                            checked = everything,
                            onCheckedChange = { checked ->
                                CosExperienceStore.setAll(this@CosExperienceActivity, checked)
                                on = parts.associateWith { checked }
                            },
                            index = 0,
                            count = 1,
                            icon = R.drawable.materialsymbols_ic_auto_awesome_rounded_filled,
                        )
                    }
                }
                item { SectionHeader(stringResource(R.string.cos_parts_header)) }
                item {
                    SegmentedGroup {
                        parts.forEachIndexed { index, part ->
                            SwitchItem(
                                title = stringResource(part.title),
                                supporting = stringResource(part.summary),
                                checked = on.getValue(part),
                                onCheckedChange = { checked ->
                                    CosExperienceStore.setOn(this@CosExperienceActivity, part, checked)
                                    on = on + (part to checked)
                                },
                                index = index,
                                count = parts.size,
                                icon = part.icon,
                            )
                        }
                    }
                }
                item { SectionHeader(stringResource(R.string.cos_motion_header)) }
                item { MotionSettings(on) }
                if (on.getValue(CosExperienceStore.Part.Clock)) {
                    item { SectionHeader(stringResource(R.string.cos_clock)) }
                    item {
                        SegmentedGroup {
                            SwitchItem(
                                title = stringResource(R.string.cos_clock_stacked),
                                supporting = stringResource(R.string.cos_clock_stacked_summary),
                                checked = stacked,
                                onCheckedChange = { checked ->
                                    CosExperienceStore.setClockStacked(
                                        this@CosExperienceActivity,
                                        checked,
                                    )
                                    stacked = checked
                                },
                                index = 0,
                                count = 1,
                                icon = R.drawable.materialsymbols_ic_schedule_rounded_filled,
                            )
                        }
                    }
                }
                item { SectionHeader(stringResource(R.string.cos_notifications_header)) }
                item {
                    SegmentedGroup {
                        SwitchItem(
                            title = stringResource(R.string.cos_notif_spacing),
                            supporting = stringResource(R.string.cos_notif_spacing_summary),
                            checked = spacing,
                            onCheckedChange = { checked ->
                                CosExperienceStore.setNotifSpacing(
                                    this@CosExperienceActivity,
                                    checked,
                                )
                                spacing = checked
                            },
                            index = 0,
                            count = 1,
                            icon = R.drawable.materialsymbols_ic_notifications_active_rounded_filled,
                        )
                    }
                }
                item {
                    Text(
                        stringResource(R.string.cos_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                    )
                }
            }
        }
    }

    @Composable
    private fun MotionSettings(on: Map<CosExperienceStore.Part, Boolean>) {
        val controls = MotionControl.entries.filter { it.part == null || on[it.part] == true }
        var preset by remember {
            mutableStateOf(Settings.Secure.getInt(contentResolver, MOTION_PRESET, 0))
        }
        var values by remember {
            mutableStateOf(MotionControl.entries.associateWith { it.read(this) })
        }
        Text(
            stringResource(R.string.cos_motion_summary),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (on[CosExperienceStore.Part.AppMotion] == true) {
            ConnectedChoice(
                options = listOf(0, 1),
                selected = preset,
                onSelect = {
                    if (Settings.Secure.putInt(contentResolver, MOTION_PRESET, it)) preset = it
                },
                label = {
                    stringResource(
                        if (it == 1) R.string.cos_motion_preset_ios
                        else R.string.cos_motion_preset_coloros
                    )
                },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
        SegmentedGroup {
            controls.forEachIndexed { index, control ->
                LevelItem(
                    title = stringResource(control.title),
                    labels = control.labels,
                    value = control.range.indexOf(values.getValue(control)),
                    onValueChange = { step ->
                        val value = control.range.elementAt(step)
                        if (values[control] != value &&
                            Settings.Secure.putInt(contentResolver, control.key, value)
                        ) {
                            values = values + (control to value)
                        }
                    },
                    index = index,
                    count = controls.size,
                )
            }
        }
        TextButton(
            onClick = {
                MotionControl.entries.forEach {
                    Settings.Secure.putInt(contentResolver, it.key, it.default)
                }
                values = MotionControl.entries.associateWith { it.read(this) }
            }
        ) {
            Text(stringResource(R.string.cos_motion_reset))
        }
    }
}
