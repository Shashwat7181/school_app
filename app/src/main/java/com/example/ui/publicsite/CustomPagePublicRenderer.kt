package com.example.ui.publicsite

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.*
import com.example.ui.components.StatusBadge
import com.example.ui.components.BadgeTone
import com.example.ui.theme.*
import com.example.utils.CustomPagesLogic
import com.example.utils.FestivalThemeEngine
import com.example.utils.RichBlock
import com.example.utils.RichInlineSpan

@Composable
fun PublicCustomPageBody(
    page: CustomPageRecord,
    cmsOverrides: Map<String, String>,
    onBackHome: () -> Unit,
    onActionLink: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current
    val accent = Color(CustomPagesLogic.parseColorHexOrDefault(page.accentColorHex))

    Column(modifier = Modifier.fillMaxWidth()) {
        // Branded Header Banner matching SARASWATI public theme & live CmsEditableText
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(ext.heroStart, accent))),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onBackHome,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier.height(42.dp).testTag("custom_page_back_home"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back Home")
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Text(
                            "#page/${page.slug}",
                            style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                            color = ext.saffronGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                Text(
                    (cmsOverrides["site.school_name"]?.ifBlank { null } ?: SchoolConstants.SCHOOL_NAME) +
                        (activeFest?.let { " · ${it.festival.badgeEmoji} ${it.festival.hindiTitle}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.saffronGold,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                )
                if (page.subtitle.isNotBlank()) {
                    Text(
                        page.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }

        if (!page.bannerImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = page.bannerImageUrl,
                contentDescription = page.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RichBlocksColumn(
                        rawContent = page.content,
                        accentColor = accent,
                        onActionLink = onActionLink,
                    )
                }
            }

            Text(
                cmsOverrides["site.motto"]?.ifBlank { null } ?: SchoolConstants.MOTTO,
                style = MaterialTheme.typography.labelMedium,
                color = ext.mutedText,
            )
        }
    }
}

@Composable
fun RichBlocksColumn(
    rawContent: String,
    accentColor: Color,
    onActionLink: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val blocks = remember(rawContent) { CustomPagesLogic.parseRichBlocks(rawContent) }

    if (blocks.isEmpty()) {
        Text("No content added to this page yet.", style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { block ->
            when (block) {
                is RichBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineSmall
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleLarge
                    }
                    Text(
                        text = block.text,
                        style = style,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        textAlign = mapAlign(block.align),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is RichBlock.Paragraph -> {
                    Text(
                        text = buildSpansAnnotatedString(block.runs, accentColor),
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurface,
                        textAlign = mapAlign(block.align),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is RichBlock.BulletList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(start = 4.dp)) {
                        block.items.forEach { runs ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                Text("•", color = accentColor, fontWeight = FontWeight.Bold)
                                Text(
                                    text = buildSpansAnnotatedString(runs, accentColor),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                is RichBlock.NumberedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(start = 4.dp)) {
                        block.items.forEachIndexed { idx, runs ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                Text("${idx + 1}.", color = accentColor, fontWeight = FontWeight.Bold)
                                Text(
                                    text = buildSpansAnnotatedString(runs, accentColor),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                is RichBlock.ImageBlock -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AsyncImage(
                            model = block.url,
                            contentDescription = block.caption.ifBlank { "Page media" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 240.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, ext.cardBorder, RoundedCornerShape(14.dp)),
                        )
                        if (block.caption.isNotBlank()) {
                            Text(block.caption, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                        }
                    }
                }

                is RichBlock.ActionButtonBlock -> {
                    Button(
                        onClick = { onActionLink(block.href) },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(block.label, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

private fun mapAlign(align: String): TextAlign = when (align) {
    "center" -> TextAlign.Center
    "right" -> TextAlign.End
    else -> TextAlign.Start
}

private fun buildSpansAnnotatedString(runs: List<RichInlineSpan>, accentColor: Color): AnnotatedString {
    return buildAnnotatedString {
        runs.forEach { run ->
            val style = SpanStyle(
                fontWeight = if (run.bold) FontWeight.Bold else null,
                fontStyle = if (run.italic) FontStyle.Italic else null,
                textDecoration = when {
                    run.underline && !run.linkUrl.isNullOrBlank() -> TextDecoration.Underline
                    run.underline -> TextDecoration.Underline
                    !run.linkUrl.isNullOrBlank() -> TextDecoration.Underline
                    else -> null
                },
                color = if (!run.linkUrl.isNullOrBlank()) accentColor else Color.Unspecified,
            )
            pushStyle(style)
            append(run.text)
            pop()
        }
    }
}

@Composable
fun FloatingDesignerStudioToolbar(
    cmsOverrides: Map<String, String>,
    activeFestival: FestivalDetectionResult?,
    customPagesCount: Int,
    onSaveCmsOverride: (String, String, String) -> Unit,
    onSetFestivalMode: (String) -> Unit,
    onOpenPagesManager: () -> Unit,
    onOpenFullCmsStudio: () -> Unit,
    onOpenPortalDashboard: () -> Unit,
    onMinimize: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var selectedFieldIdx by remember { mutableIntStateOf(0) }
    val field = FestivalThemeEngine.CMS_EDITABLE_TEXT_FIELDS[selectedFieldIdx]
    var draft by remember(field.first, cmsOverrides[field.first]) {
        mutableStateOf(cmsOverrides[field.first] ?: field.third)
    }
    val currentFest = cmsOverrides["site.festival_theme"] ?: "auto"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("floating_designer_studio_toolbar"),
        shape = RoundedCornerShape(22.dp),
        color = cs.surface.copy(alpha = 0.98f),
        border = BorderStroke(1.5.dp, ext.saffron),
        shadowElevation = 14.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(ext.deepIndigo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = ext.saffron, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("🎨 Visual Designer Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            activeFestival?.let { "${it.festival.badgeEmoji} ${it.festival.label}" } ?: "Live Public Home Overlay",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )
                    }
                }
                IconButton(onClick = onMinimize, modifier = Modifier.size(40.dp).testTag("designer_toolbar_minimize")) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize Designer Studio")
                }
            }

            // Quick Actions Row (Pages & Redirects + Full Studio + Portal + Sign Out)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = onOpenPagesManager,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                    modifier = Modifier.height(42.dp).testTag("designer_open_pages_manager_button"),
                ) {
                    Icon(Icons.Default.Web, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("📄 Pages & Redirects ($customPagesCount)", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onOpenFullCmsStudio, modifier = Modifier.height(42.dp)) {
                    Text("Full CMS", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(onClick = onOpenPortalDashboard, modifier = Modifier.height(42.dp)) {
                    Text("ERP Portal", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
                    modifier = Modifier.height(42.dp),
                ) {
                    Text("Sign Out", style = MaterialTheme.typography.labelMedium)
                }
            }

            // Live Copy Field Picker + Inline Editor
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FestivalThemeEngine.CMS_EDITABLE_TEXT_FIELDS.forEachIndexed { index, (_, label, _) ->
                    FilterChip(
                        selected = selectedFieldIdx == index,
                        onClick = { selectedFieldIdx = index },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    label = { Text(field.second) },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSaveCmsOverride(field.first, draft, "text") },
                    colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                    modifier = Modifier.height(50.dp),
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }

            // Quick Festival Pills
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FestivalThemeEngine.DESIGNER_FESTIVAL_OPTIONS.take(6).forEach { (id, label, emoji) ->
                    FilterChip(
                        selected = currentFest == id,
                        onClick = { onSetFestivalMode(id) },
                        label = { Text("$emoji ${label.substringBefore(" (")}", style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }
    }
}
