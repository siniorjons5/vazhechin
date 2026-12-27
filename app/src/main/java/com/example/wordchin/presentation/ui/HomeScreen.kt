package com.example.wordchin.presentation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.AmberCardDeep
import com.example.ui.theme.AmberCardLight
import com.example.ui.theme.AmberCardMid
import com.example.ui.theme.CrimsonDeep
import com.example.ui.theme.CrimsonLight
import com.example.ui.theme.CrimsonMid
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldHighlight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.InkDarkBrown
import com.example.ui.theme.LapisBorderDark
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.LapisLight
import com.example.ui.theme.LapisMid
import com.example.ui.theme.ParchmentInner
import com.example.ui.theme.TurquoiseDeep
import com.example.ui.theme.TurquoiseGlow
import com.example.ui.theme.TurquoiseLight
import com.example.ui.theme.TurquoiseMid
import com.example.ui.theme.WalnutDark
import com.example.ui.theme.WalnutLight
import com.example.ui.theme.WalnutMid
import com.example.wordchin.presentation.GameMode
import com.example.wordchin.presentation.GameUiState
import com.example.wordchin.presentation.ui.components.OrnateCoinPill
import com.example.wordchin.presentation.ui.components.PersianBackground
import com.example.wordchin.presentation.ui.components.PersianDigits

@Composable
fun HomeScreen(
    uiState: GameUiState,
    onStartMode: (GameMode) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStatsDialog by remember { mutableStateOf(false) }
    var showDictionaryDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
            PersianBackground(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Bar: Player Emblem, Coin Pill, Live Stage Badge
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PlayerMedallionButton(
                                onClick = {
                                    onRefreshStats()
                                    showStatsDialog = true
                                }
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OrnateCoinPill(
                                    coins = uiState.totalScore,
                                    onClick = {
                                        onRefreshStats()
                                        showStatsDialog = true
                                    }
                                )

                                StageBadgePill(
                                    stageNumber = uiState.currentStageNumber
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Ornate Persian Title Crest: «واژه‌چین»
                        WordchinTitleCrest(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .padding(vertical = 8.dp)
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        // 2×2 Mode Cards Grid
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                HomeModeCard(
                                    title = stringResource(R.string.mode_infinite),
                                    gradientColors = listOf(LapisLight, LapisMid, LapisDeep),
                                    plaqueColors = listOf(TurquoiseLight, TurquoiseMid, TurquoiseDeep),
                                    titleColor = Color.White,
                                    tag = "mode_infinite_card",
                                    onClick = { onStartMode(GameMode.INFINITE) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = GoldHighlight.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .align(Alignment.Center)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.AllInclusive,
                                            contentDescription = null,
                                            tint = GoldHighlight,
                                            modifier = Modifier.size(66.dp)
                                        )
                                    }
                                }

                                HomeModeCard(
                                    title = stringResource(R.string.mode_duel),
                                    gradientColors = listOf(CrimsonLight, CrimsonMid, CrimsonDeep),
                                    plaqueColors = listOf(CrimsonMid, CrimsonDeep, CrimsonDeep),
                                    titleColor = GoldHighlight,
                                    tag = "mode_duel_card",
                                    onClick = { onStartMode(GameMode.DUEL) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DuelEmblemGraphic(modifier = Modifier.size(74.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                HomeModeCard(
                                    title = stringResource(R.string.mode_timed),
                                    gradientColors = listOf(AmberCardLight, AmberCardMid, AmberCardDeep),
                                    plaqueColors = listOf(GoldBright, AmberCardMid, AmberCardDeep),
                                    titleColor = Color.White,
                                    tag = "mode_timed_card",
                                    onClick = { onStartMode(GameMode.TIMED) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ui_stopwatch),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(72.dp)
                                    )
                                }

                                HomeModeCard(
                                    title = stringResource(R.string.mode_settings),
                                    gradientColors = listOf(WalnutLight, WalnutMid, WalnutDark),
                                    plaqueColors = listOf(WalnutMid, WalnutDark, WalnutDark),
                                    titleColor = GoldHighlight,
                                    tag = "mode_settings_card",
                                    onClick = onOpenSettings,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = true))
                        Spacer(modifier = Modifier.height(24.dp))

                        // Bottom Ornate Dock (Real Stats, Dictionary, Open Source Licenses)
                        HomeBottomDock(
                            onOpenStats = {
                                onRefreshStats()
                                showStatsDialog = true
                            },
                            onOpenDictionary = {
                                onRefreshStats()
                                showDictionaryDialog = true
                            },
                            onOpenLicenses = { showLicensesDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showStatsDialog) {
        StatsSummaryDialog(
            title = stringResource(R.string.stats_dialog_title),
            rows = listOf(
                stringResource(R.string.stats_completed_stages) to PersianDigits.format(uiState.completedStagesCount),
                stringResource(R.string.stats_total_coins) to PersianDigits.format(uiState.totalScore, useGrouping = true),
                stringResource(R.string.stats_discovered_words) to PersianDigits.format(uiState.discoveredWordsCount)
            ),
            icon = Icons.Rounded.EmojiEvents,
            onDismiss = { showStatsDialog = false }
        )
    }

    if (showDictionaryDialog) {
        val remaining = (uiState.totalDictionarySize - uiState.discoveredWordsCount).coerceAtLeast(0)
        StatsSummaryDialog(
            title = stringResource(R.string.dictionary_dialog_title),
            rows = listOf(
                stringResource(R.string.dictionary_total_words) to PersianDigits.format(uiState.totalDictionarySize, useGrouping = true),
                stringResource(R.string.dictionary_discovered_words) to PersianDigits.format(uiState.discoveredWordsCount, useGrouping = true),
                stringResource(R.string.dictionary_remaining_words) to PersianDigits.format(remaining, useGrouping = true)
            ),
            icon = Icons.Rounded.MenuBook,
            onDismiss = { showDictionaryDialog = false }
        )
    }

    if (showLicensesDialog) {
        OpenSourceLicensesDialog(onDismiss = { showLicensesDialog = false })
    }
}

@Composable
private fun PlayerMedallionButton(
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag("home_profile_button")
            .size(56.dp)
            .shadow(5.dp, CircleShape)
            .background(
                Brush.radialGradient(listOf(TurquoiseLight, LapisMid, LapisDeep)),
                CircleShape
            )
            .border(
                width = 3.dp,
                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                shape = CircleShape
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = stringResource(R.string.player_profile_description),
            tint = GoldHighlight,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun StageBadgePill(
    stageNumber: Long
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .height(34.dp)
            .shadow(4.dp, shape)
            .background(
                Brush.verticalGradient(listOf(LapisLight, LapisMid, LapisDeep)),
                shape
            )
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                shape = shape
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.SportsEsports,
            contentDescription = null,
            tint = GoldHighlight,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = stringResource(
                R.string.stage_label_format,
                PersianDigits.format(stageNumber)
            ),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp
            ),
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun WordchinTitleCrest(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.height(126.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ui_stage_crest),
            contentDescription = stringResource(R.string.game_title),
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.game_title),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 36.sp
                ),
                color = GoldHighlight
            )
        }
        Icon(
            imageVector = Icons.Rounded.AllInclusive,
            contentDescription = null,
            tint = TurquoiseGlow,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 11.dp)
                .size(20.dp)
        )
    }
}

@Composable
private fun HomeModeCard(
    title: String,
    gradientColors: List<Color>,
    plaqueColors: List<Color>,
    titleColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .testTag(tag)
            .aspectRatio(0.95f)
            .shadow(8.dp, shape, ambientColor = WalnutDark)
            .clip(shape)
            .background(Brush.verticalGradient(gradientColors))
            .border(
                width = 3.dp,
                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich, GoldShadow)),
                shape = shape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = GoldHighlight.copy(alpha = 0.35f)),
                onClick = onClick
            )
    ) {
        // Subtle inner ornate frame & corner dots
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            drawRoundRect(
                color = GoldHighlight.copy(alpha = 0.38f),
                style = Stroke(width = 1.4.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(15.dp.toPx())
            )
            val cornerInset = 8.dp.toPx()
            val corners = listOf(
                Offset(cornerInset, cornerInset),
                Offset(size.width - cornerInset, cornerInset),
                Offset(cornerInset, size.height - cornerInset),
                Offset(size.width - cornerInset, size.height - cornerInset)
            )
            corners.forEach {
                drawCircle(color = GoldHighlight.copy(alpha = 0.55f), radius = 2.6.dp.toPx(), center = it)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                artwork()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(Brush.horizontalGradient(plaqueColors), RoundedCornerShape(12.dp))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich)),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    ),
                    color = titleColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun DuelEmblemGraphic(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(62.dp)
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            val p1 = Offset(size.width * 0.16f, size.height * 0.14f)
            val p2 = Offset(size.width * 0.84f, size.height * 0.82f)
            val p3 = Offset(size.width * 0.84f, size.height * 0.14f)
            val p4 = Offset(size.width * 0.16f, size.height * 0.82f)
            drawLine(color = Color.White, start = p1, end = p2, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color = Color.White, start = p3, end = p4, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color = GoldHighlight, start = Offset(size.width * 0.2f, size.height * 0.72f), end = Offset(size.width * 0.32f, size.height * 0.84f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawLine(color = GoldHighlight, start = Offset(size.width * 0.8f, size.height * 0.72f), end = Offset(size.width * 0.68f, size.height * 0.84f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun HomeBottomDock(
    onOpenStats: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenLicenses: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Arched lapis footer strip
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.42f)
                lineTo(size.width * 0.16f, size.height * 0.42f)
                cubicTo(
                    size.width * 0.24f, size.height * 0.42f,
                    size.width * 0.27f, size.height * 0.12f,
                    size.width * 0.36f, size.height * 0.12f
                )
                lineTo(size.width * 0.64f, size.height * 0.12f)
                cubicTo(
                    size.width * 0.73f, size.height * 0.12f,
                    size.width * 0.76f, size.height * 0.42f,
                    size.width * 0.84f, size.height * 0.42f
                )
                lineTo(size.width, size.height * 0.42f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(LapisLight, LapisMid, LapisBorderDark))
            )
            drawPath(
                path = path,
                color = GoldBright.copy(alpha = 0.85f),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockIconButton(
                icon = Icons.Rounded.EmojiEvents,
                contentDescription = stringResource(R.string.home_stats_description),
                tag = "home_stats_button",
                onClick = onOpenStats
            )
            DockIconButton(
                icon = Icons.Rounded.MenuBook,
                contentDescription = stringResource(R.string.home_dictionary_description),
                tag = "home_dictionary_button",
                onClick = onOpenDictionary
            )
            DockIconButton(
                icon = Icons.Outlined.Description,
                contentDescription = stringResource(R.string.home_licenses_description),
                tag = "home_licenses_button",
                onClick = onOpenLicenses
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(54.dp)
            .shadow(4.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(TurquoiseLight, TurquoiseDeep)))
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(GoldHighlight, GoldRich)),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = GoldHighlight,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun StatsSummaryDialog(
    title: String,
    rows: List<Pair<String, String>>,
    icon: ImageVector,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .widthIn(max = 420.dp),
                shape = RoundedCornerShape(24.dp),
                color = ParchmentInner,
                border = BorderStroke(2.5.dp, GoldRich),
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = LapisMid,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = LapisDeep
                        )
                    }

                    HorizontalDivider(color = GoldRich.copy(alpha = 0.4f))

                    rows.forEach { (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .border(1.dp, GoldRich.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = InkDarkBrown
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = LapisMid,
                                textAlign = TextAlign.End
                            )
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LapisMid)
                    ) {
                        Text(
                            text = stringResource(R.string.close_button),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = GoldHighlight
                        )
                    }
                }
            }
        }
    }
}
