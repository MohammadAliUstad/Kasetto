package com.yugentech.kasetto.ui.settings

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallSplit
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LunchDining
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.yugentech.kasetto.R
import com.yugentech.kasetto.ui.components.AnimatedVectorIcon
import com.yugentech.kasetto.ui.components.BlockColor
import com.yugentech.kasetto.ui.components.BlockPadding
import com.yugentech.kasetto.ui.components.ControlSize
import com.yugentech.kasetto.ui.components.Gutter
import com.yugentech.kasetto.ui.components.IconDisc
import com.yugentech.kasetto.ui.components.KasettoShapes
import com.yugentech.kasetto.ui.components.KasettoSheet
import com.yugentech.kasetto.ui.components.SheetHeader
import com.yugentech.kasetto.ui.components.ComingSoonLabel
import com.yugentech.kasetto.ui.components.Hairline
import com.yugentech.kasetto.ui.components.KasettoType
import com.yugentech.kasetto.ui.components.PillButton
import com.yugentech.kasetto.ui.components.PillStyle
import com.yugentech.kasetto.ui.components.softFill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One feature card on the More from us screen. */
private class Feature(val icon: ImageVector, val title: String, val body: String)

/**
 * One of YugenTech's other apps, with its animated icon on the same tile colour as on the home
 * screen. [heroIconSize] is the icon's size in an 88dp tile; smaller tiles scale it down. A null
 * [packageName] means the app isn't out yet.
 */
private class SisterApp(
    val name: String,
    val tagline: String,
    val packageName: String?,
    @DrawableRes val icon: Int,
    val iconBackground: Color,
    val heroIconSize: Dp,
    val animationMillis: Long,
    val features: List<Feature>,
)

private val SisterApps =
    listOf(
        SisterApp(
            name = "Quill",
            tagline = "A modern AI book reader",
            packageName = "com.yugentech.quill",
            icon = R.drawable.avd_quill,
            iconBackground = Color(0xFF576421),
            heroIconSize = 64.dp,
            animationMillis = 1900,
            features =
                listOf(
                    Feature(Icons.Outlined.AutoStories, "A Shelf That Glows", "Your books as a rich library with covers, carousels and a Discover tab for what to read next."),
                    Feature(Icons.Outlined.Psychology, "Meet Aira", "An AI reading companion that answers questions about the book you're in, without spoilers."),
                    Feature(Icons.Outlined.Insights, "Reading Insights", "Streaks, a reading heatmap and your records, all at a glance."),
                    Feature(Icons.Outlined.ColorLens, "Make It Yours", "Colour themes, AMOLED black and a choice of fonts."),
                ),
        ),
        SisterApp(
            name = "Sessions",
            tagline = "Ultimate Pomodoro Timer",
            packageName = "com.yugentech.sessions",
            icon = R.drawable.ic_sessions_animated,
            iconBackground = Color(0xFFFFE6C7),
            heroIconSize = 156.dp,
            animationMillis = 900,
            features =
                listOf(
                    Feature(Icons.Outlined.Timer, "Smart Engine", "Customizable cycles and smart intervals that work out when to trigger long breaks."),
                    Feature(Icons.Outlined.Headphones, "Immersive Audio", "6 curated ambient sounds with adaptive ducking and haptic feedback."),
                    Feature(Icons.Outlined.Analytics, "Deep Analytics", "Heatmaps, total focus time and your peak productivity hours at a glance."),
                    Feature(Icons.Outlined.ColorLens, "Deep Theming", "8 color themes, dynamic Material You, OLED black mode and 6 font options."),
                ),
        ),
        SisterApp(
            name = "Mynt",
            tagline = "Your Voice Money Assistant",
            packageName = null,
            icon = R.drawable.avd_mynt,
            iconBackground = Color(0xFFFBF6E4),
            heroIconSize = 132.dp,
            animationMillis = 1300,
            features =
                listOf(
                    Feature(Icons.Outlined.Mic, "Just Say It", "Tell Mynt what you spent the way you'd tell a friend. Several things in one sentence become separate entries."),
                    Feature(Icons.AutoMirrored.Outlined.CallSplit, "Split Bills", "Split a dinner or a trip between friends just by saying who was there and what it cost."),
                    Feature(Icons.Outlined.AutoAwesome, "Ask About Your Money", "Ask how much you spent on food this month, or who still owes you, and get an answer straight away."),
                    Feature(Icons.Outlined.CheckCircle, "Check Before Saving", "Everything Mynt understood is shown first, so you can fix an amount or a category before it's saved."),
                ),
        ),
        SisterApp(
            name = "Hajime",
            tagline = "Learn to Read Japanese",
            packageName = null,
            icon = R.drawable.avd_hajime,
            iconBackground = Color(0xFFF5F0E8),
            heroIconSize = 156.dp,
            animationMillis = 1660,
            features =
                listOf(
                    Feature(Icons.Outlined.School, "Step by Step", "Hiragana and katakana first, then kanji, words and sentences, one short lesson at a time."),
                    Feature(Icons.Outlined.Translate, "Every JLPT Kanji", "N5 to N1 kanji with readings, meanings, parts, common words and example sentences with furigana."),
                    Feature(Icons.Outlined.Repeat, "Reviews That Remember", "Spaced repetition brings each item back just before you'd forget it, so what you learn sticks."),
                    Feature(Icons.Outlined.Psychology, "Sensei, Your AI Tutor", "Ask anything about Japanese and get stories, sentence breakdowns and quizzes built from what you've learned."),
                ),
        ),
        SisterApp(
            name = "Ryori",
            tagline = "Cook Something Wonderful",
            packageName = null,
            icon = R.drawable.avd_ryori_burger,
            iconBackground = Color(0xFFFDDCB5),
            heroIconSize = 88.dp,
            animationMillis = 1200,
            features =
                listOf(
                    Feature(Icons.Outlined.AutoAwesome, "A Home That Inspires", "A featured carousel, a cuisine and a category of the day, and a Surprise me button for when you can't decide."),
                    Feature(Icons.Outlined.Explore, "Explore Every Kitchen", "Browse recipes by category, cuisine or ingredient, or search for one by name."),
                    Feature(Icons.Outlined.CheckCircle, "Cook Along", "Clear step-by-step instructions, with ingredients you can tick off as you go."),
                    Feature(Icons.Outlined.WifiOff, "Works Offline", "Recipes you've opened are saved on your device and load instantly, even without a connection."),
                ),
        ),
    )

/** Opens the Play Store app if it's there, otherwise the store's web page. */
private fun openPlayStore(context: Context, packageName: String) {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    val web =
        Intent(
            Intent.ACTION_VIEW,
            "https://play.google.com/store/apps/details?id=$packageName".toUri(),
        )
    runCatching { context.startActivity(market) }
        .onFailure { runCatching { context.startActivity(web) } }
}

/** An app's icon tile; a tap replays its animation. */
@Composable
private fun AppIconTile(app: SisterApp, tileSize: Dp, corner: Dp) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var isAnimating by remember { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier.size(tileSize)
                .clip(RoundedCornerShape(corner))
                .background(app.iconBackground)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!isAnimating) {
                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                        isAnimating = true
                        scope.launch {
                            delay(app.animationMillis)
                            isAnimating = false
                        }
                    }
                },
    ) {
        AnimatedVectorIcon(
            res = app.icon,
            isAnimating = isAnimating,
            modifier = Modifier.requiredSize(app.heroIconSize * (tileSize / 88.dp)),
        )
    }
}

/**
 * The short version of More from us, opened from Settings: each app's icon, name and tagline with
 * a Play Store button, then a link to the full screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFromUsSheet(onDismiss: () -> Unit, onSeeAll: () -> Unit) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    run {
        KasettoSheet(onDismiss = onDismiss, sheetState = sheetState) {
            SheetHeader(title = "More from us", subtitle = "Five more apps, made with the same care.")
            Column(Modifier.fillMaxWidth().padding(horizontal = Gutter.Sheet).padding(bottom = Gutter.Sheet)) {
                Column {
                    SisterApps.forEachIndexed { index, app ->
                        SheetAppRow(
                            app = app,
                            index = index,
                            count = SisterApps.size,
                            onGet = app.packageName?.let { pkg -> { openPlayStore(context, pkg) } },
                        )
                    }
                }
                PillButton(
                    text = "See all features",
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    style = PillStyle.Secondary,
                    onClick = {
                        // Slide the sheet away first, so it doesn't vanish under the new screen
                        scope
                            .launch { sheetState.hide() }
                            .invokeOnCompletion {
                                onDismiss()
                                onSeeAll()
                            }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    size = ControlSize.Large,
                )
            }
        }
    }
}

@Composable
private fun SheetAppRow(app: SisterApp, index: Int, @Suppress("UNUSED_PARAMETER") count: Int, onGet: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth()) {
        if (index > 0) Hairline()
        Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIconTile(app, tileSize = 56.dp, corner = 18.dp)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(text = app.name, style = KasettoType.cardTitle)
                Text(
                    text = app.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onGet == null) {
                ComingSoonLabel()
            } else {
                PillButton(text = "Get", onClick = onGet, size = ControlSize.Small)
            }
        }
    }
}

/**
 * The full More from us screen, as Quill's: a short intro, then each app as a hero card with a
 * carousel of what it does, quiet star dividers between them, and a closing card for the family.
 */
@Composable
fun MoreAppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    com.yugentech.kasetto.ui.components.SubScreenScaffold(
        title = "More from us",
        subtitle = null,
        onBack = onBack,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Column(
                    Modifier.padding(horizontal = Gutter.Page),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(text = "Five more apps, made with the same care", style = KasettoType.blockTitle)
                    Text(
                        text =
                            "If you enjoy playing with Kasetto, you might like reading with " +
                                "Quill, focusing with Sessions, keeping track of your money with " +
                                "Mynt, learning Japanese with Hajime and cooking with Ryori.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            SisterApps.forEachIndexed { index, app ->
                item(key = app.name) {
                    AppHero(
                        app = app,
                        onGet = app.packageName?.let { pkg -> { openPlayStore(context, pkg) } },
                    )
                }
                item(key = "${app.name}-features") { FeatureCarousel(app.features, colorOffset = index) }
                item(key = "${app.name}-divider") { StarDivider() }
            }
            item { ClosingCard() }
        }
    }
}

@Composable
private fun AppHero(app: SisterApp, onGet: (() -> Unit)?) {
    Box(Modifier.fillMaxWidth().padding(horizontal = Gutter.Block).clip(KasettoShapes.Block).background(softFill())) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppIconTile(app, tileSize = 88.dp, corner = 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(text = app.name, style = KasettoType.blockTitle)
                    Text(
                        text = app.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onGet == null) {
                    ComingSoonLabel()
                } else {
                    PillButton(
                        text = "Get it on Play",
                        icon = Icons.AutoMirrored.Rounded.OpenInNew,
                        onClick = onGet,
                        size = ControlSize.Small,
                    )
                }
            }
        }
    }
}

/** What an app does, as a row of cards; the colours rotate so neighbouring apps differ. */
@Composable
private fun FeatureCarousel(features: List<Feature>, colorOffset: Int) {
    val tones =
        listOf(BlockColor.Forest, BlockColor.Blossom, BlockColor.Lime, BlockColor.Ember)
            .map { it.fill to it.ink }
    LazyRow(
        contentPadding = PaddingValues(horizontal = Gutter.Block),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(features) { i, feature ->
            val (container, content) = tones[(i + colorOffset) % tones.size]
            Box(Modifier.width(220.dp).height(176.dp).clip(KasettoShapes.Card).background(container)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconDisc(feature.icon, container = content.copy(alpha = 0.12f), tint = content)
                    Text(text = feature.title, style = KasettoType.cardTitle, color = content)
                    Text(
                        text = feature.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = content.copy(alpha = 0.85f),
                        maxLines = 4,
                    )
                }
            }
        }
    }
}

/** A quiet break between apps: two hairlines with a small star between them. */
@Composable
private fun StarDivider() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Gutter.Page),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Hairline(Modifier.weight(1f))
        Text("✦", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline)
        Hairline(Modifier.weight(1f))
    }
}

/** One card for the whole family, Kasetto included. */
@Composable
private fun ClosingCard() {
    val onContainer = BlockColor.Flame.ink
    Box(Modifier.fillMaxWidth().padding(horizontal = Gutter.Block).clip(KasettoShapes.Block).background(BlockColor.Flame.fill)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(BlockPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                        Icons.Outlined.SportsEsports to "Kasetto",
                        Icons.Outlined.AutoStories to "Quill",
                        Icons.Outlined.Timer to "Sessions",
                        Icons.Outlined.AccountBalanceWallet to "Mynt",
                        Icons.Outlined.Translate to "Hajime",
                        Icons.Outlined.LunchDining to "Ryori",
                    )
                    .forEach { (icon, name) ->
                        IconDisc(icon, container = onContainer.copy(alpha = 0.12f), tint = onContainer, contentDescription = name)
                    }
            }
            Text(
                text = "Play. Read. Focus. Track. Learn. Cook.",
                style = KasettoType.blockTitle,
                color = onContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text =
                    "Kasetto, Quill, Sessions, Mynt, Hajime and Ryori are made by YugenTech: " +
                        "small, thoughtful apps built to make everyday moments a little calmer.",
                style = MaterialTheme.typography.bodyMedium,
                color = onContainer.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
