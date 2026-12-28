package com.example.wordchin.presentation.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutMid
import com.example.wordchin.presentation.audio.GameSfxPlayer
import com.example.wordchin.presentation.audio.MusicTrackRegistry
import kotlin.math.roundToInt

/**
 * Ornate Persian audio mixer dialog crafted from the bundled wood, gold, and turquoise sprites.
 * Supports independent Master, Background Music, and Sound Effects volume sliders & mute toggles,
 * plus music track selection (built-in / random / custom file) and loop mode.
 */
@Composable
fun OrnateSoundSettingsDialog(
    soundEnabled: Boolean,
    masterVolume: Float,
    musicEnabled: Boolean,
    musicVolume: Float,
    sfxEnabled: Boolean,
    sfxVolume: Float,
    selectedTrackId: String = MusicTrackRegistry.TRACK_ID_RANDOM,
    customTrackName: String = "",
    loopEnabled: Boolean = false,
    onToggleMasterSound: () -> Unit,
    onMasterVolumeChange: (Float) -> Unit,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onToggleSfx: () -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onSelectTrack: (String) -> Unit = {},
    onToggleLoop: (Boolean) -> Unit = {},
    onImportCustomTrack: (String) -> Unit = {},
    onClearCustomTrack: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportCustomTrack(uri.toString())
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 460.dp)
                    .padding(vertical = 20.dp)
                    .testTag("ornate_sound_settings_dialog"),
                contentAlignment = Alignment.TopCenter
            ) {
                // Main carved walnut & parchment panel shifted below banner overlap
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 42.dp)
                        .shadow(14.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF3E2614),
                                    Color(0xFF2B190C),
                                    Color(0xFF1F1209)
                                )
                            )
                        )
                        .border(
                            width = 2.5.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(GoldHighlight, GoldRich, GoldShadow)
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 14.dp, end = 14.dp, top = 54.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 1. Master Volume Channel
                        AudioMixerChannelCard(
                            labelDrawableRes = R.drawable.audio_label_master,
                            labelContentDescription = stringResource(R.string.sound_master_label),
                            thumbDrawableRes = R.drawable.audio_thumb_speaker,
                            toggleIconRes = if (soundEnabled && masterVolume > 0.001f) {
                                R.drawable.audio_btn_sound_on
                            } else {
                                R.drawable.audio_btn_sound_off
                            },
                            toggleContentDescription = stringResource(
                                if (soundEnabled && masterVolume > 0.001f) {
                                    R.string.sound_button_on_description
                                } else {
                                    R.string.sound_button_off_description
                                }
                            ),
                            volume = masterVolume,
                            isChannelActive = soundEnabled && masterVolume > 0.001f,
                            tagPrefix = "audio_master",
                            onToggleMute = onToggleMasterSound,
                            onVolumeChange = onMasterVolumeChange,
                            onStepPreview = { newVol ->
                                GameSfxPlayer.playPreview(
                                    soundEnabled = true,
                                    masterVolume = newVol,
                                    sfxEnabled = sfxEnabled,
                                    sfxVolume = sfxVolume
                                )
                            }
                        )

                        // 2. Background Music Channel
                        AudioMixerChannelCard(
                            labelDrawableRes = R.drawable.audio_label_music,
                            labelContentDescription = stringResource(R.string.sound_music_label),
                            thumbDrawableRes = R.drawable.audio_thumb_gem,
                            toggleIconRes = if (musicEnabled && musicVolume > 0.001f) {
                                R.drawable.audio_btn_music_on
                            } else {
                                R.drawable.audio_btn_music_off
                            },
                            toggleContentDescription = stringResource(
                                if (musicEnabled && musicVolume > 0.001f) {
                                    R.string.sound_music_on_description
                                } else {
                                    R.string.sound_music_off_description
                                }
                            ),
                            volume = musicVolume,
                            isChannelActive = soundEnabled && musicEnabled && masterVolume > 0.001f && musicVolume > 0.001f,
                            tagPrefix = "audio_music",
                            onToggleMute = onToggleMusic,
                            onVolumeChange = onMusicVolumeChange,
                            onStepPreview = {}
                        )

                        // 3. Sound Effects Channel
                        AudioMixerChannelCard(
                            labelDrawableRes = R.drawable.audio_label_sfx,
                            labelContentDescription = stringResource(R.string.sound_sfx_label),
                            thumbDrawableRes = R.drawable.audio_thumb_speaker,
                            toggleIconRes = if (sfxEnabled && sfxVolume > 0.001f) {
                                R.drawable.audio_btn_sound_on
                            } else {
                                R.drawable.audio_btn_sound_off
                            },
                            toggleContentDescription = stringResource(
                                if (sfxEnabled && sfxVolume > 0.001f) {
                                    R.string.sound_sfx_on_description
                                } else {
                                    R.string.sound_sfx_off_description
                                }
                            ),
                            volume = sfxVolume,
                            isChannelActive = soundEnabled && sfxEnabled && masterVolume > 0.001f && sfxVolume > 0.001f,
                            tagPrefix = "audio_sfx",
                            onToggleMute = {
                                val willEnable = !sfxEnabled
                                onToggleSfx()
                                if (willEnable) {
                                    GameSfxPlayer.playPreview(
                                        soundEnabled = soundEnabled,
                                        masterVolume = masterVolume,
                                        sfxEnabled = true,
                                        sfxVolume = sfxVolume
                                    )
                                }
                            },
                            onVolumeChange = onSfxVolumeChange,
                            onStepPreview = { newVol ->
                                GameSfxPlayer.playPreview(
                                    soundEnabled = soundEnabled,
                                    masterVolume = masterVolume,
                                    sfxEnabled = true,
                                    sfxVolume = newVol
                                )
                            }
                        )

                        // 4. Music Track Selection & Loop Card
                        OrnateMusicTrackCard(
                            selectedTrackId = selectedTrackId,
                            customTrackName = customTrackName,
                            loopEnabled = loopEnabled,
                            onSelectTrack = onSelectTrack,
                            onToggleLoop = onToggleLoop,
                            onPickCustomTrack = {
                                openAudioLauncher.launch(arrayOf("audio/*"))
                            },
                            onClearCustomTrack = onClearCustomTrack
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Subtle live status caption
                        val statusText = when {
                            !soundEnabled || masterVolume <= 0.001f -> stringResource(R.string.sound_status_muted)
                            !musicEnabled && !sfxEnabled -> stringResource(R.string.sound_status_channels_off)
                            else -> stringResource(
                                R.string.sound_status_summary_format,
                                PersianDigits.format((masterVolume * 100f).roundToInt())
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(LapisDeep.copy(alpha = 0.72f))
                                .border(1.dp, GoldRich.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = GoldHighlight
                            )
                        }
                    }
                }

                // Overlapping Ornate Header Banner ("تنظیمات صدا")
                Image(
                    painter = painterResource(id = R.drawable.audio_header_banner),
                    contentDescription = stringResource(R.string.sound_settings_title),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.76f)
                        .height(92.dp)
                        .zIndex(4f)
                )

                // Floating Gold Close Button ("×") — >= 48.dp touch target
                OrnateAudioSpriteIconButton(
                    drawableRes = R.drawable.audio_btn_close,
                    contentDescription = stringResource(R.string.close_button),
                    visualSize = 42.dp,
                    tag = "audio_close_button",
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 26.dp, end = 2.dp)
                        .zIndex(6f)
                )
            }
        }
    }
}

@Composable
private fun AudioMixerChannelCard(
    labelDrawableRes: Int,
    labelContentDescription: String,
    thumbDrawableRes: Int,
    toggleIconRes: Int,
    toggleContentDescription: String,
    volume: Float,
    isChannelActive: Boolean,
    tagPrefix: String,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onStepPreview: (Float) -> Unit
) {
    val percentInt = (volume.coerceIn(0f, 1f) * 100f).roundToInt()
    val effectivePercentText = if (isChannelActive) {
        "${PersianDigits.format(percentInt)}٪"
    } else {
        "${PersianDigits.format(0)}٪"
    }
    val sliderAlpha by animateFloatAsState(
        targetValue = if (isChannelActive) 1f else 0.56f,
        animationSpec = tween(durationMillis = 180),
        label = "${tagPrefix}_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WalnutMid.copy(alpha = 0.56f),
                        WalnutDark.copy(alpha = 0.68f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                color = if (isChannelActive) GoldRich.copy(alpha = 0.65f) else GoldRich.copy(alpha = 0.28f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Top Row: Ornate Label Plaque | Live Percentage Pill | Mute Toggle Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Image(
                painter = painterResource(id = labelDrawableRes),
                contentDescription = labelContentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(40.dp)
                    .widthIn(min = 112.dp, max = 148.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Warm parchment-and-gold percentage plaque
                Box(
                    modifier = Modifier
                        .widthIn(min = 60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFFF6E7C4), ParchmentInner)
                            )
                        )
                        .border(1.5.dp, GoldRich, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .testTag("${tagPrefix}_percent"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = effectivePercentText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 13.5.sp
                        ),
                        color = if (isChannelActive) InkDarkBrown else InkDarkBrown.copy(alpha = 0.45f),
                        maxLines = 1
                    )
                }

                OrnateAudioSpriteIconButton(
                    drawableRes = toggleIconRes,
                    contentDescription = toggleContentDescription,
                    visualSize = 42.dp,
                    tag = "${tagPrefix}_mute_button",
                    onClick = onToggleMute
                )
            }
        }

        // Bottom Row (LTR): [ − ]  [ ==== Carved Track + Turquoise Fill + Gem/Speaker Thumb ==== ]  [ + ]
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                OrnateAudioSpriteIconButton(
                    drawableRes = R.drawable.audio_btn_minus,
                    contentDescription = stringResource(R.string.sound_volume_decrease_desc),
                    visualSize = 36.dp,
                    tag = "${tagPrefix}_minus_button",
                    onClick = {
                        val next = ((volume * 10f).roundToInt() - 1).coerceIn(0, 10) / 10f
                        onVolumeChange(next)
                        if (next > 0f) onStepPreview(next)
                    }
                )

                OrnateAudioSlider(
                    value = if (isChannelActive) volume else 0f,
                    thumbDrawableRes = thumbDrawableRes,
                    contentDescription = labelContentDescription,
                    tag = "${tagPrefix}_slider",
                    onValueChange = onVolumeChange,
                    onDragEnd = { onStepPreview(volume) },
                    modifier = Modifier
                        .weight(1f)
                        .alpha(sliderAlpha)
                )

                OrnateAudioSpriteIconButton(
                    drawableRes = R.drawable.audio_btn_plus,
                    contentDescription = stringResource(R.string.sound_volume_increase_desc),
                    visualSize = 36.dp,
                    tag = "${tagPrefix}_plus_button",
                    onClick = {
                        val next = ((volume * 10f).roundToInt() + 1).coerceIn(0, 10) / 10f
                        onVolumeChange(next)
                        onStepPreview(next)
                    }
                )
            }
        }
    }
}

@Composable
private fun OrnateAudioSlider(
    value: Float,
    thumbDrawableRes: Int,
    contentDescription: String,
    tag: String,
    onValueChange: (Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clampedValue = value.coerceIn(0f, 1f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .testTag(tag)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.CenterStart
    ) {
        val density = LocalDensity.current
        val trackWidthPx = with(density) { maxWidth.toPx() }
        // Inner carved groove ratios matching audio_slider_track.webp
        val grooveStartFrac = 0.095f
        val grooveEndFrac = 0.905f
        val usableStartPx = trackWidthPx * grooveStartFrac
        val usableWidthPx = (trackWidthPx * (grooveEndFrac - grooveStartFrac)).coerceAtLeast(1f)

        val thumbSize = 34.dp
        val thumbSizePx = with(density) { thumbSize.toPx() }
        val thumbCenterX = usableStartPx + usableWidthPx * clampedValue
        val thumbOffsetX = (thumbCenterX - thumbSizePx / 2f).roundToInt()

        // 1. Touch gesture overlay across full 48.dp height
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(trackWidthPx) {
                    detectTapGestures { offset ->
                        val fraction = ((offset.x - usableStartPx) / usableWidthPx).coerceIn(0f, 1f)
                        latestOnValueChange(fraction)
                        latestOnDragEnd()
                    }
                }
                .pointerInput(trackWidthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = { latestOnDragEnd() },
                        onDragCancel = { latestOnDragEnd() }
                    ) { change, _ ->
                        change.consume()
                        val fraction = ((change.position.x - usableStartPx) / usableWidthPx).coerceIn(0f, 1f)
                        latestOnValueChange(fraction)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // 2. Empty carved wooden track sprite
            Image(
                painter = painterResource(id = R.drawable.audio_slider_track),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
            )

            // 3. Glowing turquoise fill bar recessed neatly inside the track groove
            Box(
                modifier = Modifier
                    .fillMaxWidth(grooveEndFrac - grooveStartFrac)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .align(Alignment.Center)
            ) {
                if (clampedValue > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clampedValue)
                            .clip(RoundedCornerShape(50))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        TurquoiseDeep,
                                        TurquoiseMid,
                                        TurquoiseLight,
                                        Color(0xFFA8FFF9)
                                    )
                                )
                            )
                    ) {
                        // Subtle top specular gleam line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .padding(horizontal = 4.dp)
                                .offset(y = 1.dp)
                                .background(
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(50)
                                )
                        )
                    }
                }
            }
        }

        // 4. Ornate circular medallion thumb (gem or gold speaker)
        Image(
            painter = painterResource(id = thumbDrawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .offset { IntOffset(thumbOffsetX, 0) }
                .size(thumbSize)
                .shadow(4.dp, CircleShape)
        )
    }
}

@Composable
private fun OrnateAudioSpriteIconButton(
    drawableRes: Int,
    contentDescription: String,
    visualSize: Dp,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .testTag(tag)
            .clip(CircleShape)
            .clickable(
                onClick = onClick,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = GoldBright)
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(visualSize)
        )
    }
}

@Composable
private fun OrnateMusicTrackCard(
    selectedTrackId: String,
    customTrackName: String,
    loopEnabled: Boolean,
    onSelectTrack: (String) -> Unit,
    onToggleLoop: (Boolean) -> Unit,
    onPickCustomTrack: () -> Unit,
    onClearCustomTrack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        WalnutMid.copy(alpha = 0.56f),
                        WalnutDark.copy(alpha = 0.68f)
                    )
                )
            )
            .border(
                width = 1.2.dp,
                color = GoldRich.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LibraryMusic,
                contentDescription = null,
                tint = GoldHighlight,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_music_track_title),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldHighlight
                )
                Text(
                    text = stringResource(
                        R.string.settings_music_track_current_format,
                        MusicTrackRegistry.titleFor(selectedTrackId, customTrackName)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEBD9B4),
                    maxLines = 1
                )
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dialog_music_tracks_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MusicTrackRegistry.ALL_PRESETS, key = { it.id }) { option ->
                val isSelected = selectedTrackId == option.id
                Surface(
                    onClick = { onSelectTrack(option.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) GoldBright else Color(0xFF2C1B0E),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) GoldHighlight else GoldRich.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dialog_music_track_${option.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = InkDarkBrown,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = option.titlePersian,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            color = if (isSelected) InkDarkBrown else Color(0xFFF3E4C6),
                            maxLines = 1
                        )
                    }
                }
            }

            item(key = "custom_audio") {
                val hasCustom = customTrackName.isNotBlank()
                val isCustomSelected = selectedTrackId == MusicTrackRegistry.TRACK_ID_CUSTOM && hasCustom
                Surface(
                    onClick = {
                        if (hasCustom && !isCustomSelected) {
                            onSelectTrack(MusicTrackRegistry.TRACK_ID_CUSTOM)
                        } else {
                            onPickCustomTrack()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCustomSelected) GoldBright else TurquoiseDeep.copy(alpha = 0.72f),
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (isCustomSelected) GoldHighlight else TurquoiseLight.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dialog_pick_custom_music_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = if (isCustomSelected) InkDarkBrown else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (hasCustom) customTrackName else stringResource(R.string.settings_music_pick_custom),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isCustomSelected) InkDarkBrown else Color.White,
                            maxLines = 1
                        )
                        if (hasCustom) {
                            IconButton(
                                onClick = onClearCustomTrack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dialog_clear_custom_music_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.settings_music_clear_custom),
                                    tint = if (isCustomSelected) InkDarkBrown else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Loop Mode Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF23150A).copy(alpha = 0.7f))
                .border(1.dp, GoldRich.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                .clickable { onToggleLoop(!loopEnabled) }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (loopEnabled) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = null,
                tint = if (loopEnabled) TurquoiseLight else GoldHighlight,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_music_loop_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = GoldHighlight
                )
                Text(
                    text = stringResource(
                        if (loopEnabled) R.string.settings_music_loop_on_subtitle
                        else R.string.settings_music_loop_off_subtitle
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEBD9B4)
                )
            }
            Switch(
                checked = loopEnabled,
                onCheckedChange = onToggleLoop,
                modifier = Modifier.testTag("dialog_music_loop_switch"),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = GoldHighlight,
                    checkedTrackColor = TurquoiseMid
                )
            )
        }
    }
}
