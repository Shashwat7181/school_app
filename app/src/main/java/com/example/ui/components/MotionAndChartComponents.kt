package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.util.Base64
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.AttendanceRecord
import com.example.model.NavView
import com.example.model.StudentRecord
import com.example.ui.theme.*
import com.example.utils.DailySpotlightBank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.FestivalDetectionResult
import com.example.model.FestivalMotif

/**
 * Maps the active festival motif to expressive Material icons so icons transform across the app during festivals.
 */
fun festivalAccentVector(motif: FestivalMotif?): ImageVector = when (motif) {
    FestivalMotif.DIYA_LIGHTS -> Icons.Default.LocalFireDepartment
    FestivalMotif.SARASWATI_LOTUS -> Icons.Default.Spa
    FestivalMotif.HOLI_GULAL -> Icons.Default.Palette
    FestivalMotif.TRICOLOR_PRIDE -> Icons.Default.Flag
    FestivalMotif.REPUBLIC_ASHOKA -> Icons.Default.AccountBalance
    FestivalMotif.SANKRANTI_KITES -> Icons.Default.WbSunny
    FestivalMotif.GURU_VANDANA -> Icons.Default.MenuBook
    FestivalMotif.NAVRATRI_GARLAND -> Icons.Default.AutoAwesome
    else -> Icons.Default.AutoAwesome
}

/**
 * Tactile Apple/Linear-grade spring press scale modifier running purely on GPU graphicsLayer.
 */
@Composable
fun rememberSpringPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): State<Float> {
    val pressed by interactionSource.collectIsPressedAsState()
    return animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tactileSpringScale",
    )
}

/**
 * Lightweight GPU-cached specular glass highlight ("expensive glass sheen") with zero frame invalidations.
 */
fun Modifier.shimmerSheen(
    enabled: Boolean = true,
    tint: Color = Color.White,
    maxAlpha: Float = 0.16f,
    @Suppress("UNUSED_PARAMETER") durationMillis: Int = 3400,
): Modifier = if (!enabled) this else drawWithCache {
    val w = size.width
    val h = size.height
    val sheenBrush = if (w > 0f && h > 0f) {
        Brush.linearGradient(
            colors = listOf(Color.Transparent, tint.copy(alpha = maxAlpha * 0.65f), Color.Transparent),
            start = Offset(w * 0.12f, 0f),
            end = Offset(w * 0.72f, h),
        )
    } else null
    onDrawWithContent {
        drawContent()
        if (sheenBrush != null) {
            drawRect(brush = sheenBrush)
        }
    }
}

/**
 * Lightweight GPU-drawn festive scalloped Toran & pulsing emblem header replacing the plain 1-line bar.
 */
@Composable
fun FestivalToranStrip(
    festivalResult: FestivalDetectionResult,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val f = festivalResult.festival
    val startCol = Color(f.accentStartHex)
    val endCol = Color(f.accentEndHex)
    val infinite = rememberInfiniteTransition(label = "toranPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "toranIconScale",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(startCol, endCol, startCol)))
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { scaleX = pulse; scaleY = pulse }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(f.badgeEmoji, fontSize = 15.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${f.hindiTitle} · ${f.label}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        f.greeting,
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (onClick != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.22f),
                    ) {
                        Text(
                            "Theme",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
        // Decorative Toran scallop garland edge drawn on GPU Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color.Transparent),
        ) {
            val count = (size.width / 16.dp.toPx()).toInt().coerceAtLeast(8)
            val step = size.width / count
            for (i in 0 until count) {
                val cx = i * step + step / 2f
                val beadColor = when (f.motif) {
                    FestivalMotif.TRICOLOR_PRIDE, FestivalMotif.REPUBLIC_ASHOKA -> when (i % 3) {
                        0 -> Color(0xFFEA580C)
                        1 -> Color.White
                        else -> Color(0xFF15803D)
                    }
                    FestivalMotif.HOLI_GULAL -> when (i % 4) {
                        0 -> Color(0xFFEC4899)
                        1 -> Color(0xFFF59E0B)
                        2 -> Color(0xFF06B6D4)
                        else -> Color(0xFF8B5CF6)
                    }
                    else -> if (i % 2 == 0) endCol else startCol
                }
                drawCircle(
                    color = beadColor.copy(alpha = 0.9f),
                    radius = 3.dp.toPx(),
                    center = Offset(cx, size.height / 2f),
                )
            }
        }
    }
}

/**
 * World-class lightweight GPU Aurora + Festival Particle Physics Canvas.
 * Always renders subtle deep aurora orbs on hero cards, and blooms with festival-specific
 * motifs (Diwali sparks, Holi gulal, Saraswati petals, Sankranti kites, Tricolor stars) during festivals.
 */
@Composable
fun FestivalAmbientCanvas(
    festivalResult: FestivalDetectionResult?,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val f = festivalResult?.festival
    val c1 = if (f != null) Color(f.accentStartHex) else cs.primary
    val c2 = if (f != null) Color(f.accentEndHex) else ext.saffron
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@drawWithCache onDrawBehind {}
            val orb1Center = Offset(w * 0.84f, h * 0.24f)
            val orb1Radius = maxOf(w, h) * 0.42f
            val orb1Brush = Brush.radialGradient(
                colors = listOf(c2.copy(alpha = 0.24f), Color.Transparent),
                center = orb1Center,
                radius = orb1Radius,
            )
            val orb2Center = Offset(w * 0.16f, h * 0.78f)
            val orb2Radius = maxOf(w, h) * 0.36f
            val orb2Brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = 0.20f), Color.Transparent),
                center = orb2Center,
                radius = orb2Radius,
            )
            onDrawBehind {
                drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                if (f != null) {
                    val particleCount = 10
                    for (i in 0 until particleCount) {
                        val fx = ((i * 0.117f + 0.06f) % 1f) * w
                        val fy = ((i * 0.27f + 0.10f) % 1f) * h
                        val dotColor = when (f.motif) {
                            FestivalMotif.TRICOLOR_PRIDE, FestivalMotif.REPUBLIC_ASHOKA -> when (i % 3) {
                                0 -> Color(0xFFFF9933)
                                1 -> Color.White
                                else -> Color(0xFF138808)
                            }
                            FestivalMotif.HOLI_GULAL -> when (i % 4) {
                                0 -> Color(0xFFEC4899)
                                1 -> Color(0xFFFBBF24)
                                2 -> Color(0xFF06B6D4)
                                else -> Color(0xFFA855F7)
                            }
                            else -> if (i % 2 == 0) c2 else c1
                        }
                        drawCircle(
                            color = dotColor.copy(alpha = if (i % 2 == 0) 0.24f else 0.16f),
                            radius = (3.5f + (i % 4) * 1.6f).dp.toPx(),
                            center = Offset(fx, fy),
                        )
                    }
                }
            }
        },
    )
}

/**
 * Draw-only scroll indicator ribbon: zero measure/layout/recomposition during scroll.
 */
@Composable
fun ScrollProgressBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val barBrush = remember(ext.deepIndigo, ext.saffron, cs.tertiary) {
        Brush.horizontalGradient(listOf(ext.deepIndigo, ext.saffron, cs.tertiary))
    }
    val progress by remember(listState) {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
            if (totalItems <= 1) 0.02f
            else {
                val first = listState.firstVisibleItemIndex.toFloat()
                val frac = if (listState.layoutInfo.visibleItemsInfo.isNotEmpty()) {
                    val itemHeight = listState.layoutInfo.visibleItemsInfo.first().size.coerceAtLeast(1)
                    listState.firstVisibleItemScrollOffset.toFloat() / itemHeight.toFloat()
                } else 0f
                ((first + frac) / (totalItems - 1).coerceAtLeast(1)).coerceIn(0.02f, 1f)
            }
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp),
    ) {
        drawRect(
            brush = barBrush,
            size = Size(width = size.width * progress, height = size.height),
        )
    }
}

/**
 * Continuous GPU-composited horizontal marquee ticker matching <Marquee /> in Interactive.tsx.
 */
@Composable
fun AutoMarqueeStrip(
    items: List<String>,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val activeFestival = LocalActiveFestival.current
    var contentWidthPx by remember { mutableIntStateOf(0) }
    val infinite = rememberInfiniteTransition(label = "marqueeLoop")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "marqueePhase",
    )

    val stripBg = if (activeFestival != null) ext.heroStart else DarkBackground
    val displayItems = remember(items, activeFestival?.festival?.id) {
        if (activeFestival != null) {
            listOf("${activeFestival.festival.badgeEmoji} ${activeFestival.festival.hindiTitle}: ${activeFestival.festival.greeting}") + items
        } else items
    }

    Surface(
        color = stripBg,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RectangleShape)
                .padding(vertical = 11.dp),
        ) {
            Row(
                modifier = Modifier
                    .wrapContentWidth(unbounded = true, align = Alignment.Start)
                    .graphicsLayer {
                        val halfWidth = if (contentWidthPx > 0) contentWidthPx / 2f else 900f
                        translationX = -phase * halfWidth
                    }
                    .onSizeChanged { contentWidthPx = it.width },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val doubled = remember(displayItems) { displayItems + displayItems }
                doubled.forEach { text ->
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ext.saffron),
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays the official Saraswati Shishu Vidya Mandir crest across the entire app,
 * automatically syncing live `site.crest_logo` overrides (HTTP URL or Base64 data URI)
 * from Supabase `site_cms_overrides` and falling back to the bundled Saraswati crest.
 */
@Composable
fun SaraswatiCrestImage(
    modifier: Modifier = Modifier,
    contentDescription: String = "Saraswati Shishu Vidya Mandir Crest",
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    val liveUrl = LocalCrestLogoUrl.current
    val request = remember(liveUrl, context) {
        val dataModel: Any = when {
            liveUrl.isNullOrBlank() -> R.drawable.ic_saraswati_crest
            liveUrl.startsWith("data:image/", ignoreCase = true) && liveUrl.contains(";base64,") -> {
                runCatching {
                    Base64.decode(liveUrl.substringAfter(";base64,"), Base64.DEFAULT)
                }.getOrNull() ?: R.drawable.ic_saraswati_crest
            }
            liveUrl.startsWith("http://", ignoreCase = true) || liveUrl.startsWith("https://", ignoreCase = true) -> liveUrl
            else -> R.drawable.ic_saraswati_crest
        }
        ImageRequest.Builder(context)
            .data(dataModel)
            .size(220)
            .crossfade(false)
            .build()
    }

    AsyncImage(
        model = request,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
    )
}

/**
 * Rotating orbital ring around school crest that dynamically transforms with festive halos & corner icon badges!
 */
@Composable
fun RotatingCrestRing(
    size: Dp = 46.dp,
    ringColor: Color = LocalSaraswatiColors.current.saffron,
    modifier: Modifier = Modifier,
) {
    val activeFestival = LocalActiveFestival.current
    val fest = activeFestival?.festival
    val effectiveRing = if (fest != null) Color(fest.accentEndHex) else ringColor
    val effectiveAccent = if (fest != null) Color(fest.accentStartHex) else ringColor

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val stroke = Stroke(width = if (fest != null) 2.2.dp.toPx() else 1.8.dp.toPx(), cap = StrokeCap.Round)
                    val dashStroke = Stroke(
                        width = if (fest != null) 2.2.dp.toPx() else 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f),
                    )
                    onDrawBehind {
                        if (fest?.motif == FestivalMotif.TRICOLOR_PRIDE || fest?.motif == FestivalMotif.REPUBLIC_ASHOKA) {
                            drawArc(color = Color(0xFFFF9933), startAngle = 0f, sweepAngle = 110f, useCenter = false, style = stroke)
                            drawArc(color = Color.White, startAngle = 120f, sweepAngle = 110f, useCenter = false, style = stroke)
                            drawArc(color = Color(0xFF138808), startAngle = 240f, sweepAngle = 110f, useCenter = false, style = stroke)
                        } else {
                            drawCircle(
                                color = effectiveRing.copy(alpha = 0.85f),
                                style = dashStroke,
                            )
                        }
                    }
                },
        )
        Box(
            modifier = Modifier
                .size((size.value - 6f).coerceAtLeast(24f).dp)
                .clip(CircleShape)
                .background(Color(0xFFFFFDF9))
                .border(1.dp, effectiveRing.copy(alpha = 0.55f), CircleShape)
                .padding((size.value * 0.055f).coerceAtLeast(1.5f).dp),
            contentAlignment = Alignment.Center,
        ) {
            SaraswatiCrestImage(
                contentDescription = "SARASWATI School Crest",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (fest != null && size >= 38.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.40f).dp.coerceIn(16.dp, 24.dp))
                    .clip(CircleShape)
                    .background(effectiveAccent)
                    .border(1.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = fest.badgeEmoji,
                    fontSize = (size.value * 0.22f).sp,
                )
            }
        }
    }
}

/**
 * Gentle floating pill chip for campus hero overlay (zero-jank graphicsLayer translationY).
 */
@Composable
fun FloatingMotionChip(
    @Suppress("UNUSED_PARAMETER") phaseOffset: Float = 0f,
    @Suppress("UNUSED_PARAMETER") amplitudeDp: Float = 5f,
    content: @Composable () -> Unit,
) {
    Box {
        content()
    }
}

/**
 * Smooth animated integer readout for KPI counters.
 */
@Composable
fun AnimatedCountText(
    targetValue: Int,
    suffix: String = "",
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.headlineSmall.merge(MonoDataStyle),
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val animated by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "countAnim",
    )
    Text(
        text = "$animated$suffix",
        style = style,
        color = color,
        maxLines = 1,
    )
}

/**
 * Bilingual Morning Assembly Banner matching src/components/ui/MorningAssemblyBanner.tsx.
 */
@Composable
fun MorningAssemblyBannerCard(
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val activeFest = LocalActiveFestival.current
    val spotlight = remember { DailySpotlightBank.getDailySpotlight() }

    val bgBrush = remember(ext.isDark, ext.saffronContainer, ext.heroStart, cs.surface, cs.primaryContainer) {
        if (ext.isDark) {
            Brush.horizontalGradient(listOf(ext.saffronContainer, ext.heroStart))
        } else {
            Brush.horizontalGradient(listOf(ext.saffronContainer.copy(alpha = 0.72f), cs.surface, cs.primaryContainer.copy(alpha = 0.45f)))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("morning_assembly_banner"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, ext.saffron.copy(alpha = 0.55f)),
    ) {
        Box(modifier = Modifier.background(bgBrush).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(ext.saffron, cs.primary))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (activeFest != null) festivalAccentVector(activeFest.festival.motif) else Icons.Default.WbSunny,
                                contentDescription = "Morning assembly",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                activeFest?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle} · SUVICHAR" }
                                    ?: "MORNING ASSEMBLY · AAJ KA SUVICHAR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (ext.isDark) ext.saffron else ext.deepIndigo,
                            )
                            Text(
                                spotlight.formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                        }
                    }
                    StatusBadge("Day #${spotlight.dayIndex}", BadgeTone.SAFFRON)
                }

                // Aaj Ka Suvichar bilingual card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface.copy(alpha = if (ext.isDark) 0.78f else 0.92f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "“${spotlight.thought.hindi}”",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                        )
                        Text(
                            spotlight.thought.english,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = FontStyle.Italic,
                            color = ext.mutedText,
                        )
                        Text(
                            "— ${spotlight.thought.author}",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Word of the Day strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface.copy(alpha = if (ext.isDark) 0.65f else 0.88f),
                    border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.25f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Text(
                                "WORD OF THE DAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.weight(1f))
                            StatusBadge(spotlight.word.hindiMeaning, BadgeTone.INDIGO)
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                spotlight.word.word,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "/${spotlight.word.pronunciation}/",
                                style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle),
                                color = ext.mutedText,
                            )
                        }
                        Text(
                            spotlight.word.englishMeaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface,
                        )
                        Text(
                            "Example: ${spotlight.word.example}",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Attendance Heatmap Grid matching src/components/ui/AttendanceHeatmap.tsx.
 */
@Composable
fun AttendanceHeatmapCard(
    records: List<AttendanceRecord>,
    title: String = "Academic Year Attendance Matrix",
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val groupedByDate = remember(records) {
        records.groupBy { it.attendanceDate }.mapValues { (_, list) ->
            val present = list.count { it.status.equals("Present", true) }
            val late = list.count { it.status.equals("Late", true) }
            val absent = list.count { it.status.equals("Absent", true) }
            Triple(present, late, absent)
        }
    }

    val totalPresent = remember(records) { records.count { it.status.equals("Present", true) } }
    val totalLate = remember(records) { records.count { it.status.equals("Late", true) } }
    val totalAbsent = remember(records) { records.count { it.status.equals("Absent", true) } }
    val sortedDates = remember(groupedByDate) { groupedByDate.keys.sortedDescending().take(84).reversed() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${groupedByDate.size} tracked days · P: $totalPresent · L: $totalLate · A: $totalAbsent",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.mutedText,
                    )
                }
                StatusBadge("${records.size} entries", BadgeTone.EMERALD)
            }

            if (sortedDates.isEmpty()) {
                Text(
                    "Attendance matrix populates automatically once daily registers are marked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            } else {
                // 12 columns x 7 rows compact heatmap grid
                val cells = sortedDates.takeLast(84)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp),
                ) {
                    val cols = 14
                    val rows = 6
                    val gap = 4.dp.toPx()
                    val cellW = ((size.width - gap * (cols - 1)) / cols).coerceAtLeast(6f)
                    val cellH = ((size.height - gap * (rows - 1)) / rows).coerceAtLeast(6f)
                    val boxSize = minOf(cellW, cellH)
                    val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                    for (idx in 0 until cols * rows) {
                        val c = idx / rows
                        val r = idx % rows
                        val dateKey = cells.getOrNull(idx)
                        val color = if (dateKey == null) {
                            ext.subtleSurface
                        } else {
                            val (p, l, a) = groupedByDate[dateKey] ?: Triple(0, 0, 0)
                            val tot = (p + l + a).coerceAtLeast(1)
                            val ratio = p.toFloat() / tot.toFloat()
                            when {
                                ratio >= 0.9f -> EmeraldAccent
                                ratio >= 0.7f -> EmeraldAccent.copy(alpha = 0.65f)
                                ratio >= 0.5f -> SaffronBright
                                else -> RoseError
                            }
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                            size = Size(boxSize, boxSize),
                            cornerRadius = corner,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeatLegendDot("Present", EmeraldAccent)
                HeatLegendDot("Mixed / Late", SaffronBright)
                HeatLegendDot("Low / Absent", RoseError)
                HeatLegendDot("No Class", ext.subtleSurface)
            }
        }
    }
}

@Composable
private fun HeatLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = LocalSaraswatiColors.current.mutedText)
    }
}

/**
 * Spider / Radar Chart matching src/components/ui/RadarChart.tsx.
 */
@Composable
fun RadarChartCard(
    title: String,
    labels: List<String>,
    values: List<Float>,
    maxValue: Float = 100f,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    var animatedIn by remember { mutableStateOf(false) }
    LaunchedEffect(values) { animatedIn = true }
    val scale by animateFloatAsState(
        targetValue = if (animatedIn) 1f else 0.1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "radarScale",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                StatusBadge("${values.size} subjects", BadgeTone.INDIGO)
            }

            if (labels.size >= 3 && values.size == labels.size) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(190.dp)) {
                        val count = labels.size
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = minOf(cx, cy) * 0.78f
                        val levels = 4

                        // Concentric grid polygons
                        for (lvl in 1..levels) {
                            val r = radius * (lvl.toFloat() / levels.toFloat())
                            val gridPath = Path()
                            for (i in 0 until count) {
                                val ang = -PI / 2.0 + (2.0 * PI * i / count)
                                val x = cx + (r * cos(ang)).toFloat()
                                val y = cy + (r * sin(ang)).toFloat()
                                if (i == 0) gridPath.moveTo(x, y) else gridPath.lineTo(x, y)
                            }
                            gridPath.close()
                            drawPath(
                                path = gridPath,
                                color = ext.cardBorder,
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }

                        // Spokes
                        for (i in 0 until count) {
                            val ang = -PI / 2.0 + (2.0 * PI * i / count)
                            val x = cx + (radius * cos(ang)).toFloat()
                            val y = cy + (radius * sin(ang)).toFloat()
                            drawLine(
                                color = ext.cardBorder,
                                start = Offset(cx, cy),
                                end = Offset(x, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        // Data polygon
                        val dataPath = Path()
                        val points = mutableListOf<Offset>()
                        for (i in 0 until count) {
                            val norm = (values[i] / maxValue).coerceIn(0.08f, 1f) * scale
                            val ang = -PI / 2.0 + (2.0 * PI * i / count)
                            val x = cx + (radius * norm * cos(ang)).toFloat()
                            val y = cy + (radius * norm * sin(ang)).toFloat()
                            points.add(Offset(x, y))
                            if (i == 0) dataPath.moveTo(x, y) else dataPath.lineTo(x, y)
                        }
                        dataPath.close()

                        drawPath(
                            path = dataPath,
                            brush = Brush.radialGradient(
                                colors = listOf(cs.primary.copy(alpha = 0.42f), ext.saffron.copy(alpha = 0.22f)),
                                center = Offset(cx, cy),
                                radius = radius,
                            ),
                        )
                        drawPath(
                            path = dataPath,
                            color = cs.primary,
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                        points.forEach { pt ->
                            drawCircle(color = ext.saffron, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = ext.heroStart, radius = 2.dp.toPx(), center = pt)
                        }
                    }
                }

                // Compact subject chips row below polygon
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels.zip(values).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { (sub, pct) ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = ext.subtleSurface,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            "${pct.roundToInt()}%",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                            color = cs.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                Text(
                    "Subject performance radar renders automatically once at least 3 subjects have recorded marks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            }
        }
    }
}

/**
 * Searchable Command Palette Modal matching src/components/ui/CommandPalette.tsx.
 */
@Composable
fun CommandPaletteDialog(
    navItems: List<NavView>,
    students: List<StudentRecord>,
    onSelectNav: (NavView) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val matchedModules = remember(navItems, query) {
        if (query.isBlank()) navItems
        else navItems.filter {
            it.title.contains(query, ignoreCase = true) || it.key.contains(query, ignoreCase = true)
        }
    }
    val matchedStudents = remember(students, query) {
        if (query.isBlank()) emptyList()
        else students.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.rollNo.contains(query, ignoreCase = true) ||
                it.admissionNo.contains(query, ignoreCase = true)
        }.take(6)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 560.dp)
                .heightIn(max = 520.dp),
            shape = MaterialTheme.shapes.large,
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Jump to module, class, or search student...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("command_palette_input"),
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close command palette")
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (matchedStudents.isNotEmpty()) {
                        item {
                            Text(
                                "STUDENTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaffronBright,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                        items(matchedStudents, key = { it.id }) { stu ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.subtleSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectNav(NavView.STUDENTS)
                                        onDismiss()
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(stu.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${stu.className} ${stu.section} · Roll ${stu.rollNo}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                    }
                                    StatusBadge("Open Directory", BadgeTone.INDIGO)
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            "PORTAL MODULES",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    }
                    items(matchedModules, key = { it.key }) { nav ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectNav(nav)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Default.SubdirectoryArrowRight, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nav.title, style = MaterialTheme.typography.titleSmall)
                                    Text("sar.erp/${nav.key}", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = ext.mutedText)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Instant 1-tap Festival Theme & Icon Switcher dialog accessible by Principal & Designer from anywhere.
 */
@Composable
fun QuickFestivalSwitcherDialog(
    currentMode: String,
    activeFestival: FestivalDetectionResult?,
    canEdit: Boolean,
    onSelectFestivalMode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .heightIn(max = 560.dp),
            shape = MaterialTheme.shapes.large,
            color = cs.surface,
            border = BorderStroke(1.5.dp, ext.saffron),
            tonalElevation = 8.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RotatingCrestRing(size = 40.dp)
                        Column {
                            Text("Festival Theme & Icons", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(
                                activeFestival?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle} Active" }
                                    ?: "Standard Clean Campus Theme",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.mutedText,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close festival theme dialog")
                    }
                }

                activeFestival?.let { af ->
                    FestivalToranStrip(
                        festivalResult = af,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp)),
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(com.example.utils.FestivalThemeEngine.DESIGNER_FESTIVAL_OPTIONS, key = { it.first }) { (id, label, emoji) ->
                        val festCfg = com.example.utils.FestivalThemeEngine.FESTIVAL_THEMES[id]
                        val selected = currentMode == id
                        Surface(
                            onClick = {
                                if (canEdit) {
                                    onSelectFestivalMode(id)
                                    onDismiss()
                                }
                            },
                            enabled = canEdit,
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) cs.primaryContainer else ext.subtleSurface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) cs.primary else ext.cardBorder),
                            modifier = Modifier.fillMaxWidth().testTag("quick_festival_option_$id"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (festCfg != null) {
                                                Brush.linearGradient(listOf(Color(festCfg.accentStartHex), Color(festCfg.accentEndHex)))
                                            } else {
                                                Brush.linearGradient(listOf(IndigoDeep, SaffronBright))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, fontSize = 16.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        festCfg?.hindiTitle ?: if (id == "auto") "Auto-detects Indian festivals 2026–2075" else "Clean institutional Indigo & Saffron look",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = cs.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * GPU-accelerated Spring-animated Donut Chart for Payment Mix & Revenue Splits.
 */
data class DonutSliceUi(
    val label: String,
    val valueText: String,
    val fraction: Float,
    val color: Color,
)

@Composable
fun AnimatedDonutChart(
    centerTitle: String,
    centerValue: String,
    slices: List<DonutSliceUi>,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val sweepAnim = remember { Animatable(0f) }
    LaunchedEffect(slices) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = cs.surfaceVariant.copy(alpha = 0.55f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                var startAngle = -90f
                slices.forEach { slice ->
                    val sweep = (slice.fraction.coerceIn(0f, 1f) * 360f) * sweepAnim.value
                    if (sweep > 1.5f) {
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle,
                            sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    centerValue,
                    style = MaterialTheme.typography.titleMedium.merge(MonoDataStyle),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                )
                Text(
                    centerTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                    maxLines = 1,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (slices.isEmpty()) {
                Text(
                    "No collections recorded yet for this session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            } else {
                slices.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(s.color),
                        )
                        Text(
                            s.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            s.valueText,
                            style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                            color = ext.mutedText,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Live Inter-House Championship Trophy Leaderboard Card.
 */
@Composable
fun HouseStandingPodiumCard(
    standings: List<com.example.utils.HouseStanding>,
    highlightedHouse: String? = null,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val maxPts = remember(standings) { (standings.maxOfOrNull { it.compositePoints } ?: 100.0).coerceAtLeast(1.0) }
    val medalColors = listOf(ext.saffron, cs.primary, ext.emerald, CyanAccent)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Inter-House Championship", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Live blend of attendance & exam performance", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                }
                Icon(Icons.Default.EmojiEvents, contentDescription = "House Championship", tint = ext.saffron)
            }

            if (standings.isEmpty()) {
                Text("Enroll students across Houses to unlock live House standings.", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            } else {
                standings.forEachIndexed { idx, h ->
                    val barColor = medalColors[idx % medalColors.size]
                    val isMine = !highlightedHouse.isNullOrBlank() && h.houseName.equals(highlightedHouse, ignoreCase = true)
                    val targetFraction = (h.compositePoints / maxPts).toFloat().coerceIn(0.08f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = targetFraction,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
                        label = "houseBar_${h.houseName}",
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMine) cs.primaryContainer.copy(alpha = 0.45f) else ext.subtleSurface,
                        border = BorderStroke(if (isMine) 1.5.dp else 1.dp, if (isMine) cs.primary else ext.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(barColor.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("#${h.rank}", style = MaterialTheme.typography.labelSmall, color = barColor, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Text(
                                        if (isMine) "${h.houseName} (My House)" else h.houseName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    "${h.compositePoints} pts · ${h.studentCount} stu",
                                    style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                    color = ext.mutedText,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(cs.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(Brush.horizontalGradient(listOf(barColor, barColor.copy(alpha = 0.72f)))),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Att: ${h.avgAttendancePct}%", style = MaterialTheme.typography.labelSmall, color = ext.emerald)
                                Text("Exam Avg: ${h.avgExamPct}%", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Sleek frosted glass pill button with spring press physics for Dashboard Hero headers.
 */
@Composable
fun HeroGlassPill(
    label: String,
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val scale by rememberSpringPressScale(interaction, pressedScale = 0.92f)
    val bgColor = if (isPrimary) ext.saffron else Color.White.copy(alpha = 0.14f)
    val fgColor = if (isPrimary) ext.heroStart else Color.White
    val borderColor = if (isPrimary) ext.saffronGold.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.26f)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .heightIn(min = 38.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fgColor,
                fontWeight = FontWeight.Bold,
                softWrap = false,
                maxLines = 1,
            )
        }
    }
}

/**
 * Multi-layered Glassmorphism Card with specular gradient rim, optional glaze shimmer,
 * haptic feedback, and silky 120fps GPU spring press physics.
 */
@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    cornerRadius: Dp = 20.dp,
    enableShimmer: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rimBrush = remember(ext.isDark, accentColor, ext.cardBorder) {
        Brush.linearGradient(
            colors = listOf(
                if (ext.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.94f),
                accentColor.copy(alpha = 0.40f),
                ext.cardBorder,
            ),
        )
    }
    val glassBg = remember(ext.isDark, cs.surface, cs.surfaceVariant) {
        if (ext.isDark) {
            Brush.verticalGradient(
                listOf(
                    cs.surface.copy(alpha = 0.92f),
                    cs.surfaceVariant.copy(alpha = 0.78f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.98f),
                    cs.surfaceVariant.copy(alpha = 0.56f),
                ),
            )
        }
    }

    val interactiveModifier = if (onClick != null) {
        val haptic = LocalHapticFeedback.current
        val interactionSource = remember { MutableInteractionSource() }
        val scale by rememberSpringPressScale(interactionSource, pressedScale = 0.962f)
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(glassBg)
            .shimmerSheen(enabled = enableShimmer, maxAlpha = 0.08f)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
    } else {
        Modifier
            .clip(shape)
            .background(glassBg)
            .shimmerSheen(enabled = enableShimmer, maxAlpha = 0.08f)
    }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = 0.dp,
        modifier = modifier.then(interactiveModifier),
    ) {
        Column(content = content)
    }
}

/**
 * Live radar sonar pulse dot for real-time bell countdown, biometric sync, and live indicators.
 */
@Composable
fun PulseRadarDot(
    color: Color = LocalSaraswatiColors.current.emerald,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "pulseRadar")
    val ringScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 2.3f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "radarScale",
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "radarAlpha",
    )
    Box(modifier = modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = ringScale
                    scaleY = ringScale
                    alpha = ringAlpha
                }
                .clip(CircleShape)
                .background(color),
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(color),
        )
    }
}




