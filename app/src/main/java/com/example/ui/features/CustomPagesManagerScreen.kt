package com.example.ui.features

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.CustomPageRecord
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.publicsite.RichBlocksColumn
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.CustomPagesLogic

@Composable
fun CustomPagesManagerScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    CustomPagesManagerContent(
        viewModel = viewModel,
        profile = profile,
        onPreviewPage = { page ->
            viewModel.enterDesignerPublicStudio(openToolbar = false)
        },
    )
}

@Composable
fun CustomPagesManagerContent(
    viewModel: MainViewModel,
    profile: RoleProfile,
    onPreviewPage: ((CustomPageRecord) -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current

    val pages by viewModel.customPages.collectAsStateWithLifecycle()

    var editingPage by remember { mutableStateOf<CustomPageRecord?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<CustomPageRecord?>(null) }

    // Editor states
    var title by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    var slugManuallyEdited by remember { mutableStateOf(false) }
    var subtitle by remember { mutableStateOf("") }
    var bannerUrl by remember { mutableStateOf("") }
    var accentColorHex by remember { mutableStateOf("#3730A3") }
    var showInNavbar by remember { mutableStateOf(true) }
    var isPublished by remember { mutableStateOf(true) }
    var redirectUrl by remember { mutableStateOf("") }
    var contentField by remember { mutableStateOf(TextFieldValue("")) }
    var editorModePreview by remember { mutableStateOf(false) }

    // Dialog states for Word toolbar inserts
    var showInsertImageDialog by remember { mutableStateOf(false) }
    var showInsertButtonDialog by remember { mutableStateOf(false) }
    var uploadForBanner by remember { mutableStateOf(false) }

    fun openEditorFor(page: CustomPageRecord?) {
        editingPage = page ?: CustomPageRecord(
            id = "",
            title = "",
            slug = "",
            subtitle = "",
            content = "<h2>Welcome to Our New Page</h2>\n<p>Write announcements, event schedules, or guidelines here using the Word-style toolbar above.</p>\n<ul>\n  <li>Key point one</li>\n  <li>Key point two</li>\n</ul>",
        )
        title = page?.title ?: ""
        slug = page?.slug ?: ""
        slugManuallyEdited = page != null
        subtitle = page?.subtitle ?: ""
        bannerUrl = page?.bannerImageUrl.orEmpty()
        accentColorHex = page?.accentColorHex ?: "#3730A3"
        showInNavbar = page?.showInNavbar ?: true
        isPublished = page?.isPublished ?: true
        redirectUrl = page?.redirectUrl.orEmpty()
        contentField = TextFieldValue(editingPage?.content.orEmpty())
        editorModePreview = false
    }

    fun applyFormatting(wrapPrefix: String, wrapSuffix: String, defaultInner: String) {
        val sel = contentField.selection
        val full = contentField.text
        val start = sel.min.coerceIn(0, full.length)
        val end = sel.max.coerceIn(0, full.length)
        val selected = if (end > start) full.substring(start, end) else defaultInner
        val inserted = "$wrapPrefix$selected$wrapSuffix"
        val nextText = full.substring(0, start) + inserted + full.substring(end)
        val newCursor = (start + inserted.length).coerceAtMost(nextText.length)
        contentField = TextFieldValue(nextText, TextRange(newCursor))
    }

    fun insertBlockAtCursor(snippet: String) {
        val full = contentField.text
        val pos = contentField.selection.max.coerceIn(0, full.length)
        val prefix = if (pos > 0 && !full.substring(0, pos).endsWith("\n")) "\n" else ""
        val nextText = full.substring(0, pos) + prefix + snippet + "\n" + full.substring(pos)
        val newCursor = (pos + prefix.length + snippet.length + 1).coerceAtMost(nextText.length)
        contentField = TextFieldValue(nextText, TextRange(newCursor))
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                val mime = context.contentResolver.getType(uri) ?: "image/png"
                if (bytes != null) {
                    viewModel.uploadCustomPageMedia("page_${System.currentTimeMillis()}.png", bytes, mime) { url ->
                        if (uploadForBanner) {
                            bannerUrl = url
                        } else {
                            insertBlockAtCursor("<img src=\"$url\" alt=\"Campus Highlight\" />")
                        }
                    }
                }
            }
        }
    }

    if (editingPage != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { editingPage = null },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("page_editor_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Pages")
                        }
                        Column {
                            Text(
                                if (editingPage?.id.isNullOrBlank()) "Create Custom Page" else "Edit Custom Page",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("#page/${CustomPagesLogic.sanitizeSlug(slug.ifBlank { title })}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = cs.primary)
                        }
                    }
                    Button(
                        onClick = {
                            val record = CustomPageRecord(
                                id = editingPage?.id.orEmpty(),
                                title = title,
                                slug = CustomPagesLogic.sanitizeSlug(slug.ifBlank { title }),
                                subtitle = subtitle,
                                content = contentField.text,
                                bannerImageUrl = bannerUrl.ifBlank { null },
                                accentColorHex = accentColorHex,
                                showInNavbar = showInNavbar,
                                isPublished = isPublished,
                                redirectUrl = redirectUrl.ifBlank { null },
                            )
                            viewModel.saveCustomPage(record)
                            editingPage = null
                        },
                        enabled = title.trim().isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(48.dp).testTag("save_custom_page_button"),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Page")
                    }
                }
            }

            // Metadata Card
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { next ->
                                title = next
                                if (!slugManuallyEdited) {
                                    slug = CustomPagesLogic.sanitizeSlug(next)
                                }
                            },
                            label = { Text("Page Title * (e.g. Annual Sports Day)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_page_title_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = slug,
                                onValueChange = {
                                    slugManuallyEdited = true
                                    slug = CustomPagesLogic.sanitizeSlug(it)
                                },
                                label = { Text("URL Slug (#page/...)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("custom_page_slug_input"),
                            )
                            OutlinedTextField(
                                value = subtitle,
                                onValueChange = { subtitle = it },
                                label = { Text("Subtitle") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = bannerUrl,
                                onValueChange = { bannerUrl = it },
                                label = { Text("Banner Image URL (Optional)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = {
                                    uploadForBanner = true
                                    mediaPicker.launch("image/*")
                                },
                                modifier = Modifier.height(52.dp),
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = "Upload banner")
                            }
                        }

                        // Accent color picker
                        Text("Page Accent Color", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CustomPagesLogic.ACCENT_COLOR_PRESETS.forEach { (hex, label) ->
                                val selected = accentColorHex.equals(hex, ignoreCase = true)
                                val swatchColor = Color(CustomPagesLogic.parseColorHexOrDefault(hex))
                                Surface(
                                    onClick = { accentColorHex = hex },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) swatchColor.copy(alpha = 0.16f) else cs.surface,
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) swatchColor else ext.cardBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(swatchColor))
                                        Text(label, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // Navbar + Published toggles
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Show in Navbar", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = showInNavbar, onCheckedChange = { showInNavbar = it })
                            }
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Published", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                            }
                        }

                        // Custom Redirect Rule
                        OutlinedTextField(
                            value = redirectUrl,
                            onValueChange = { redirectUrl = it },
                            label = { Text("Custom Redirect Rule (Optional: https://... or #portal=fees)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_page_redirect_input"),
                        )
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "No Redirect" to "",
                                "#portal=fees" to "#portal=fees",
                                "#portal=marks" to "#portal=marks",
                                "#portal=events" to "#portal=events",
                            ).forEach { (chipLabel, valStr) ->
                                FilterChip(
                                    selected = redirectUrl == valStr,
                                    onClick = { redirectUrl = valStr },
                                    label = { Text(chipLabel) },
                                )
                            }
                        }
                    }
                }
            }

            // MS Word-Style Rich Content Toolbar & Editor
            item {
                Surface(shape = MaterialTheme.shapes.large, color = cs.surface, border = BorderStroke(1.dp, ext.cardBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Word-Style Rich Content Editor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !editorModePreview,
                                    onClick = { editorModePreview = false },
                                    label = { Text("Compose") },
                                )
                                FilterChip(
                                    selected = editorModePreview,
                                    onClick = { editorModePreview = true },
                                    label = { Text("Visual Preview") },
                                )
                            }
                        }

                        if (!editorModePreview) {
                            // Ribbon Toolbar
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.subtleSurface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    WordToolButton("H2", "Insert Heading") {
                                        applyFormatting("<h2>", "</h2>", "Section Heading")
                                    }
                                    WordToolIconButton(Icons.Default.FormatBold, "Bold") {
                                        applyFormatting("<strong>", "</strong>", "bold text")
                                    }
                                    WordToolIconButton(Icons.Default.FormatItalic, "Italic") {
                                        applyFormatting("<em>", "</em>", "italic text")
                                    }
                                    WordToolIconButton(Icons.Default.FormatUnderlined, "Underline") {
                                        applyFormatting("<u>", "</u>", "underlined text")
                                    }
                                    WordToolIconButton(Icons.AutoMirrored.Filled.FormatListBulleted, "Bullet List") {
                                        insertBlockAtCursor("<ul>\n  <li>Item 1</li>\n  <li>Item 2</li>\n</ul>")
                                    }
                                    WordToolIconButton(Icons.Default.FormatListNumbered, "Numbered List") {
                                        insertBlockAtCursor("<ol>\n  <li>First step</li>\n  <li>Second step</li>\n</ol>")
                                    }
                                    WordToolIconButton(Icons.AutoMirrored.Filled.FormatAlignLeft, "Align Left") {
                                        applyFormatting("<div style=\"text-align: left\">", "</div>", "Left aligned paragraph")
                                    }
                                    WordToolIconButton(Icons.Default.FormatAlignCenter, "Align Center") {
                                        applyFormatting("<div style=\"text-align: center\">", "</div>", "Centered text")
                                    }
                                    WordToolIconButton(Icons.AutoMirrored.Filled.FormatAlignRight, "Align Right") {
                                        applyFormatting("<div style=\"text-align: right\">", "</div>", "Right aligned text")
                                    }
                                    WordToolButton("IMG", "Insert Image URL or Upload") {
                                        showInsertImageDialog = true
                                    }
                                    WordToolButton("BTN", "Insert Action Button / Link") {
                                        showInsertButtonDialog = true
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = contentField,
                                onValueChange = { contentField = it },
                                label = { Text("Page Body (Use Word Toolbar above or write directly)") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 220.dp)
                                    .testTag("custom_page_content_input"),
                                minLines = 8,
                            )
                        } else {
                            val accentColor = Color(CustomPagesLogic.parseColorHexOrDefault(accentColorHex))
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cs.background,
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        title.ifBlank { "Untitled Page" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accentColor,
                                    )
                                    if (subtitle.isNotBlank()) {
                                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)
                                    }
                                    HorizontalDivider(color = ext.cardBorder)
                                    RichBlocksColumn(
                                        rawContent = contentField.text,
                                        accentColor = accentColor,
                                        onActionLink = {},
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionHeader(
                            "Pages & Redirects Manager",
                            "No-code dynamic pages synced to public Navbar & #page/<slug>",
                        )
                    }
                    Button(
                        onClick = { openEditorFor(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep),
                        modifier = Modifier.height(48.dp).testTag("create_custom_page_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Page")
                    }
                }
            }

            if (pages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Web,
                        title = "No Custom Pages Yet",
                        subtitle = "Create dynamic campus pages (e.g. Sports Day, Fee Rules, Prospectus) or Navbar redirect links using the Word-style editor.",
                    )
                }
            } else {
                items(pages, key = { it.id }) { p ->
                    val swatch = Color(CustomPagesLogic.parseColorHexOrDefault(p.accentColorHex))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(swatch))
                                    Column {
                                        Text(p.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("#page/${p.slug}", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = cs.primary)
                                    }
                                }
                                StatusBadge(
                                    if (p.isPublished) "Published" else "Draft",
                                    if (p.isPublished) BadgeTone.EMERALD else BadgeTone.SLATE,
                                )
                            }

                            if (p.subtitle.isNotBlank()) {
                                Text(p.subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }

                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (p.showInNavbar) StatusBadge("Navbar Link", BadgeTone.INDIGO)
                                if (!p.redirectUrl.isNullOrBlank()) StatusBadge("Redirects → ${p.redirectUrl}", BadgeTone.SAFFRON)
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (onPreviewPage != null) {
                                    TextButton(onClick = { onPreviewPage(p) }) {
                                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Preview")
                                    }
                                }
                                TextButton(onClick = { openEditorFor(p) }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                TextButton(
                                    onClick = { deleteConfirmTarget = p },
                                    colors = ButtonDefaults.textButtonColors(contentColor = cs.error),
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Insert Image Modal
    if (showInsertImageDialog) {
        var imgUrlDraft by remember { mutableStateOf("") }
        var imgAltDraft by remember { mutableStateOf("Campus Highlight") }
        AlertDialog(
            onDismissRequest = { showInsertImageDialog = false },
            title = { Text("Insert Image into Page") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = imgUrlDraft, onValueChange = { imgUrlDraft = it }, label = { Text("Image URL (https://...)") }, singleLine = true)
                    OutlinedTextField(value = imgAltDraft, onValueChange = { imgAltDraft = it }, label = { Text("Caption / Alt Text") }, singleLine = true)
                    OutlinedButton(
                        onClick = {
                            uploadForBanner = false
                            showInsertImageDialog = false
                            mediaPicker.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Pick & Upload from Device Gallery")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (imgUrlDraft.isNotBlank()) {
                            insertBlockAtCursor("<img src=\"${imgUrlDraft.trim()}\" alt=\"${imgAltDraft.trim()}\" />")
                        }
                        showInsertImageDialog = false
                    },
                    enabled = imgUrlDraft.isNotBlank(),
                ) { Text("Insert URL") }
            },
            dismissButton = { TextButton(onClick = { showInsertImageDialog = false }) { Text("Cancel") } },
        )
    }

    // Insert Action Button Modal
    if (showInsertButtonDialog) {
        var btnLabel by remember { mutableStateOf("Apply / Learn More") }
        var btnUrl by remember { mutableStateOf("#portal=fees") }
        AlertDialog(
            onDismissRequest = { showInsertButtonDialog = false },
            title = { Text("Insert Action Button / Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = btnLabel, onValueChange = { btnLabel = it }, label = { Text("Button Label") }, singleLine = true)
                    OutlinedTextField(value = btnUrl, onValueChange = { btnUrl = it }, label = { Text("Target URL (#portal=fees, #page/..., https://...)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (btnLabel.isNotBlank() && btnUrl.isNotBlank()) {
                            insertBlockAtCursor("<a class=\"btn\" href=\"${btnUrl.trim()}\">${btnLabel.trim()}</a>")
                        }
                        showInsertButtonDialog = false
                    },
                    enabled = btnLabel.isNotBlank() && btnUrl.isNotBlank(),
                ) { Text("Insert Button") }
            },
            dismissButton = { TextButton(onClick = { showInsertButtonDialog = false }) { Text("Cancel") } },
        )
    }

    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("Delete '${target.title}'?") },
            text = { Text("This removes #page/${target.slug} from the public website Navbar and custom routes.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCustomPage(target.id)
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                ) { Text("Delete Page") }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmTarget = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun WordToolButton(label: String, tooltip: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalSaraswatiColors.current.cardBorder),
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun WordToolIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalSaraswatiColors.current.cardBorder),
        modifier = Modifier.minimumInteractiveComponentSize(),
    ) {
        Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, modifier = Modifier.size(18.dp))
        }
    }
}
