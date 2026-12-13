package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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

/**
 * Top scroll indicator ribbon matching ScrollProgressBar in Interactive.tsx.
 */
@Composable
fun ScrollProgressBar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val progress by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount.coerceAtLeast(1)
            if (totalItems <= 1) 0f
            else {
                val first = listState.firstVisibleItemIndex.toFloat()
                val frac = if (listState.layoutInfo.visibleItemsInfo.isNotEmpty()) {
                    val itemHeight = listState.layoutInfo.visibleItemsInfo.first().size.coerceAtLeast(1)
                    listState.firstVisibleItemScrollOffset.toFloat() / itemHeight.toFloat()
                } else 0f
                ((first + frac) / (totalItems - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
            }
        }
    }
    val smoothProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "scrollBar",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(smoothProgress.coerceAtLeast(0.02f))
                .fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(IndigoDeep, SaffronBright, EmeraldAccent))),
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

    Surface(
        color = DarkBackground,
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
                val doubled = items + items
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
                                .background(SaffronBright),
                        )
                        Text(
                            text = text,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.92f),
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
    contentScale: ContentScale = ContentScale.Crop,
) {
    val liveUrl = LocalCrestLogoUrl.current
    val decodedModel: Any? = remember(liveUrl) {
        when {
            liveUrl.isNullOrBlank() -> null
            liveUrl.startsWith("data:image/", ignoreCase = true) && liveUrl.contains(";base64,") -> {
                runCatching {
                    Base64.decode(liveUrl.substringAfter(";base64,"), Base64.DEFAULT)
                }.getOrNull()
            }
            liveUrl.startsWith("http://", ignoreCase = true) || liveUrl.startsWith("https://", ignoreCase = true) -> liveUrl
            else -> null
        }
    }

    if (decodedModel != null) {
        AsyncImage(
            model = decodedModel,
            contentDescription = contentDescription,
            placeholder = painterResource(R.drawable.ic_saraswati_crest),
            error = painterResource(R.drawable.ic_saraswati_crest),
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(R.drawable.ic_saraswati_crest),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

/**
 * Rotating dashed orbital ring around school crest using GPU graphicsLayer rotationZ.
 */
@Composable
fun RotatingCrestRing(
    size: Dp = 46.dp,
    ringColor: Color = SaffronBright,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "crestRing")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(24000, easing = LinearEasing)),
        label = "crestRotation",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = angle },
        ) {
            drawCircle(
                color = ringColor.copy(alpha = 0.72f),
                style = Stroke(
                    width = 1.8.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                ),
            )
        }
        SaraswatiCrestImage(
            contentDescription = "SARASWATI School Crest",
            modifier = Modifier
                .size(size - 6.dp)
                .clip(CircleShape)
                .background(CrestBackdrop),
        )
    }
}

/**
 * Gentle floating pill chip for campus hero overlay (zero-jank graphicsLayer translationY).
 */
@Composable
fun FloatingMotionChip(
    phaseOffset: Float = 0f,
    amplitudeDp: Float = 5f,
    content: @Composable () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "floatChip")
    val offset by infinite.animateFloat(
        initialValue = -amplitudeDp,
        targetValue = amplitudeDp,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset((phaseOffset * 1000).toInt()),
        ),
        label = "floatY",
    )
    Box(modifier = Modifier.graphicsLayer { translationY = offset }) {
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
    val spotlight = remember { DailySpotlightBank.getDailySpotlight() }

    val infinite = rememberInfiniteTransition(label = "assemblySunrise")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    val wobble by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "wobble",
    )

    val bgBrush = if (ext.isDark) {
        Brush.horizontalGradient(listOf(Color(0xFF281D0D), Color(0xFF1E1B3A)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFFF7ED), Color(0xFFEEF2FF)))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("morning_assembly_banner"),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, SaffronBright.copy(alpha = 0.45f)),
    ) {
        Box(modifier = Modifier.background(bgBrush).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header row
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
                                .graphicsLayer { scaleX = pulse; scaleY = pulse }
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(SaffronBright, Color(0xFFEA580C)))),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.WbSunny,
                                contentDescription = "Morning assembly sunrise",
                                tint = Color.White,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = wobble },
                            )
                        }
                        Column {
                            Text(
                                "MORNING ASSEMBLY · AAJ KA SUVICHAR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (ext.isDark) SaffronBright else Color(0xFFB45309),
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
                    color = cs.surface.copy(alpha = if (ext.isDark) 0.72f else 0.90f),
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
                            color = IndigoPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                // Word of the Day strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surface.copy(alpha = if (ext.isDark) 0.60f else 0.85f),
                    border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.22f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                "WORD OF THE DAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoPrimary,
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
                                colors = listOf(IndigoPrimary.copy(alpha = 0.42f), SaffronBright.copy(alpha = 0.18f)),
                                center = Offset(cx, cy),
                                radius = radius,
                            ),
                        )
                        drawPath(
                            path = dataPath,
                            color = IndigoPrimary,
                            style = Stroke(width = 2.4.dp.toPx()),
                        )
                        points.forEach { pt ->
                            drawCircle(color = SaffronBright, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = IndigoMidnight, radius = 2.dp.toPx(), center = pt)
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
                                            color = IndigoPrimary,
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
                                Icon(Icons.Default.SubdirectoryArrowRight, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(18.dp))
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
