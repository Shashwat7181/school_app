/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoMidnight
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.ui.theme.SaffronBright
import com.example.utils.SmartHelpDeskEngine
import kotlinx.coroutines.delay

enum class BadgeTone { INDIGO, SAFFRON, EMERALD, ROSE, SLATE }

@Composable
fun StatusBadge(
    label: String,
    tone: BadgeTone = BadgeTone.INDIGO,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val (bg, fg) = when (tone) {
        BadgeTone.INDIGO -> cs.primaryContainer to cs.onPrimaryContainer
        BadgeTone.SAFFRON -> ext.saffronContainer to if (ext.isDark) ext.saffron else ext.deepIndigo
        BadgeTone.EMERALD -> ext.emeraldContainer to if (ext.isDark) ext.emerald else Color(0xFF065F46)
        BadgeTone.ROSE -> cs.errorContainer to cs.onErrorContainer
        BadgeTone.SLATE -> ext.subtleSurface to ext.mutedText
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val rimBrush = remember(ext.isDark, accentColor, ext.cardBorder) {
        Brush.linearGradient(
            listOf(
                if (ext.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f),
                accentColor.copy(alpha = 0.36f),
                ext.cardBorder,
            ),
        )
    }
    val glassBg = remember(ext.isDark, cs.surface, cs.surfaceVariant, accentColor) {
        if (ext.isDark) {
            Brush.verticalGradient(listOf(cs.surface.copy(alpha = 0.92f), cs.surfaceVariant.copy(alpha = 0.78f)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.96f), accentColor.copy(alpha = 0.045f)))
        }
    }
    val surfaceMod = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val scale by rememberSpringPressScale(interactionSource, pressedScale = 0.96f)
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(MaterialTheme.shapes.medium)
            .background(glassBg)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
    } else {
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(glassBg)
    }
    Surface(
        modifier = surfaceMod,
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = ext.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accentColor.copy(alpha = 0.22f), accentColor.copy(alpha = 0.10f)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.merge(MonoDataStyle),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = ext.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val ext = LocalSaraswatiColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(26.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                FilledTonalButton(onClick = onAction, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun AnimatedProgressRing(
    progress: Float,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val anim by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "ring",
    )
    Box(modifier = modifier.size(76.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 8.dp.toPx()
            drawArc(
                color = ext.cardBorder.copy(alpha = 0.65f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.72f), color, ext.saffron, color)),
                startAngle = -90f,
                sweepAngle = 360f * anim,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (anim > 0.02f) {
                val angleRad = Math.toRadians((-90f + 360f * anim).toDouble())
                val radius = (size.minDimension - stroke) / 2f
                val tipX = size.width / 2f + (radius * cos(angleRad)).toFloat()
                val tipY = size.height / 2f + (radius * sin(angleRad)).toFloat()
                drawCircle(
                    color = color.copy(alpha = 0.35f),
                    radius = stroke * 0.85f,
                    center = Offset(tipX, tipY),
                )
                drawCircle(
                    color = Color.White,
                    radius = stroke * 0.32f,
                    center = Offset(tipX, tipY),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.merge(MonoDataStyle),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun AttendanceBarChart(
    points: List<AttendanceTrendPoint>,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    var triggered by remember { mutableStateOf(false) }
    LaunchedEffect(points) { triggered = true }
    val growth by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "bars",
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
        ) {
            if (points.isEmpty()) return@Canvas
            val barSlot = size.width / points.size
            val barWidth = (barSlot * 0.44f).coerceAtMost(42.dp.toPx())
            val chartHeight = size.height - 8.dp.toPx()

            // Subtle baseline
            drawLine(
                color = ext.cardBorder,
                start = Offset(0f, chartHeight),
                end = Offset(size.width, chartHeight),
                strokeWidth = 1.dp.toPx(),
            )

            points.forEachIndexed { idx, pt ->
                val pct = (pt.presentPct.toFloat() / 100f).coerceIn(0.06f, 1f)
                val barH = chartHeight * pct * growth
                val x = idx * barSlot + (barSlot - barWidth) / 2f
                val y = chartHeight - barH
                val corner = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                if (pt.totalCount == 0) {
                    drawRoundRect(
                        color = ext.cardBorder,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = corner,
                    )
                } else {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ext.saffron, cs.primary, cs.primary.copy(alpha = 0.8f)),
                            startY = y,
                            endY = chartHeight,
                        ),
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barH),
                        cornerRadius = corner,
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (pt.totalCount > 0) "${pt.presentPct.toInt()}%" else "—",
                        style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                        color = cs.primary,
                    )
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                    )
                }
            }
        }
    }
}

@Composable
fun BouncyEntrance(
    @Suppress("UNUSED_PARAMETER") delayMillis: Int = 0,
    content: @Composable () -> Unit,
) {
    var played by rememberSaveable { mutableStateOf(false) }
    val progress = remember { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!played) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
            )
            played = true
        }
    }
    if (played && progress.value >= 0.999f) {
        content()
    } else {
        Box(
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                alpha = 0.90f + 0.10f * p
                translationY = (1f - p) * 6f
            },
        ) {
            content()
        }
    }
}

@Composable
fun GalleryLightboxDialog(
    item: EventGalleryRecord,
    onDismiss: () -> Unit,
    allItems: List<EventGalleryRecord> = emptyList(),
    onNavigate: ((EventGalleryRecord) -> Unit)? = null,
) {
    val context = LocalContext.current
    val ext = LocalSaraswatiColors.current
    val idx = remember(item.id, allItems) { allItems.indexOfFirst { it.id == item.id } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 620.dp)
                .padding(16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .background(IndigoMidnight),
                ) {
                    if (item.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.imageUrl,
                            contentDescription = item.eventTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (item.localDrawableRes != null) {
                        Image(
                            painter = painterResource(item.localDrawableRes),
                            contentDescription = item.eventTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                val text = "${item.eventTitle} — ${item.category} (${item.eventDate})\n${item.description}\n${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY}"
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Campus Moment"))
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("share_lightbox_button"),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share campus moment", tint = Color.White)
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("close_lightbox_button"),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                        }
                    }

                    if (onNavigate != null && allItems.size > 1 && idx >= 0) {
                        IconButton(
                            onClick = {
                                val prev = allItems[(idx - 1 + allItems.size) % allItems.size]
                                onNavigate(prev)
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("prev_lightbox_button"),
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Previous photo", tint = Color.White)
                        }
                        IconButton(
                            onClick = {
                                val next = allItems[(idx + 1) % allItems.size]
                                onNavigate(next)
                            },
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("next_lightbox_button"),
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next photo", tint = Color.White)
                        }
                    }
                }
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(item.category, BadgeTone.SAFFRON)
                        if (item.functionName.isNotBlank()) StatusBadge(item.functionName, BadgeTone.INDIGO)
                        Text(item.eventDate, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                    }
                    Text(item.eventTitle, style = MaterialTheme.typography.titleLarge)
                    if (item.description.isNotBlank()) {
                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartHelpDeskSheet(
    messages: List<ChatMessage>,
    role: UserRole?,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val topics = remember(role) { SmartHelpDeskEngine.getQuickTopics(role) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 600.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            val ext = LocalSaraswatiColors.current
            val activeFest = com.example.ui.theme.LocalActiveFestival.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.SupportAgent,
                    contentDescription = null,
                    tint = ext.saffronGold,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("SARASWATI Smart Help Desk", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "Live Bilingual School Support (${role?.shortLabel ?: "Public Campus"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                topics.forEach { topic ->
                    SuggestionChip(
                        onClick = { onSend(topic) },
                        label = { Text(topic, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("help_chip_${topic.take(12).lowercase().replace(' ', '_')}"),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.sender == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isUser) 16.dp else 4.dp,
                                bottomEnd = if (isUser) 4.dp else 16.dp,
                            ),
                            modifier = Modifier.widthIn(max = 310.dp),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = msg.timestamp,
                                    color = if (isUser) Color.White.copy(alpha = 0.7f) else LocalSaraswatiColors.current.mutedText,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask about attendance, fees, TC, homework...") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("help_desk_input"),
                )
                FilledIconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSend(input)
                            input = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("help_desk_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send question")
                }
            }
        }
    }
}

@Composable
fun AboutDeveloperDialog(
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ext.saffron),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "SM",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = ext.heroStart,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            SchoolConstants.DEVELOPER_NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            SchoolConstants.DEVELOPER_ROLE,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.saffronGold,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close developer info", tint = Color.White)
                    }
                }

                Text(
                    "${SchoolConstants.PORTAL_TAGLINE} (${SchoolConstants.APP_VERSION_LABEL})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Architected, designed, and developed end-to-end by ${SchoolConstants.DEVELOPER_NAME} for ${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            Text("Kotlin · Jetpack Compose · Material 3", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(16.dp))
                            Text("Room Offline Vault · Supabase Cloud Sync · FNV-1a Audit", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("about_developer_close"),
                ) {
                    Text("Close")
                }
            }
        }
    }
}
