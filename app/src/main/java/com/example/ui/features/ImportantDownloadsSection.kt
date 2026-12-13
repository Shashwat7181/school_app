package com.example.ui.features

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.data.SupabaseConfig
import com.example.model.ImportantDownloadRecord
import com.example.model.RoleProfile
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.DocumentFileHelper
import com.example.utils.ImportantDownloadsEngine
import kotlinx.coroutines.launch

@Composable
fun PublicImportantDownloadsSection(
    downloads: List<ImportantDownloadRecord>,
    busyDownloadId: String?,
    onDownloadOrOpen: (ImportantDownloadRecord) -> Unit,
    onShare: (ImportantDownloadRecord) -> Unit,
    canManage: Boolean = false,
    onOpenManagePortal: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }

    val filtered = remember(downloads, selectedCategory, searchQuery) {
        ImportantDownloadsEngine.filterDownloads(downloads, selectedCategory, searchQuery)
    }
    val visibleItems = remember(filtered, showAll) {
        if (showAll || filtered.size <= 5) filtered else filtered.take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "OFFICIAL RESOURCES",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.saffron,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "Important Downloads",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "Syllabus, Date Sheets, Prospectus, Forms & Circulars (PDF, Docs, Sheets & Images).",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            }
            if (canManage && onOpenManagePortal != null) {
                FilledTonalButton(
                    onClick = onOpenManagePortal,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("public_downloads_manage_button"),
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search circulars, syllabus, class or form…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("public_downloads_search_input"),
        )

        DownloadCategoryChipBar(
            selectedCategory = selectedCategory,
            onSelectCategory = { selectedCategory = it },
            tagPrefix = "public_dl_cat_",
        )

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.FolderOff,
                title = "No matching documents",
                subtitle = "Try selecting All categories or clearing the search filter.",
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                visibleItems.forEach { item ->
                    ImportantDownloadItemCard(
                        record = item,
                        isBusy = busyDownloadId == item.id,
                        canDelete = false,
                        onOpenOrDownload = { onDownloadOrOpen(item) },
                        onShare = { onShare(item) },
                        onDelete = {},
                    )
                }
            }
            if (filtered.size > 5) {
                OutlinedButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("public_downloads_toggle_all"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ext.cardBorder),
                ) {
                    Text(
                        if (showAll) "Show Fewer Documents" else "View All ${filtered.size} Documents",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun ImportantDownloadsPortalScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val downloads by viewModel.importantDownloads.collectAsStateWithLifecycle()
    val busyDownloadId by viewModel.busyDownloadId.collectAsStateWithLifecycle()
    val uploadBusy by viewModel.downloadUploadBusy.collectAsStateWithLifecycle()

    val canManage = remember(profile.role) {
        ImportantDownloadsEngine.canManageDownloads(profile.role)
    }

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showSecretsHelp by remember { mutableStateOf(false) }

    // Upload form state (Admin / Designer only)
    var showUploadPanel by remember { mutableStateOf(canManage) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedLabel by remember { mutableStateOf("") }
    var docTitle by remember { mutableStateOf("") }
    var docCategory by remember { mutableStateOf("Syllabus") }
    var docTargetClass by remember { mutableStateOf("All Classes") }
    var docDescription by remember { mutableStateOf("") }
    var confirmDeleteRecord by remember { mutableStateOf<ImportantDownloadRecord?>(null) }

    val openDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            scope.launch {
                val meta = runCatching { DocumentFileHelper.readPickedDocument(context, uri) }.getOrNull()
                if (meta != null) {
                    pickedLabel = "${meta.fileName} (${ImportantDownloadsEngine.formatFileSize(meta.bytes.size.toLong())})"
                    if (docTitle.isBlank()) {
                        docTitle = meta.fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
                    }
                }
            }
        }
    }

    val filtered = remember(downloads, selectedCategory, searchQuery) {
        ImportantDownloadsEngine.filterDownloads(downloads, selectedCategory, searchQuery)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            SectionHeader(
                title = "Important Downloads",
                subtitle = if (canManage) {
                    "Upload PDFs, Docs, Sheets & Images for students, parents & public home page."
                } else {
                    "Browse & download official syllabus, date sheets, circulars & forms."
                },
                actionLabel = if (canManage) {
                    if (showUploadPanel) "Hide Upload" else "Upload File"
                } else null,
                onAction = if (canManage) {
                    { showUploadPanel = !showUploadPanel }
                } else null,
            )
        }

        if (!SupabaseConfig.isConfigured) {
            item(key = "secrets_tip") {
                Surface(
                    onClick = { showSecretsHelp = !showSecretsHelp },
                    shape = RoundedCornerShape(16.dp),
                    color = ext.saffronContainer,
                    border = BorderStroke(1.dp, SaffronBright.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("portal_downloads_secrets_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.OfflinePin, contentDescription = null, tint = IndigoDeep)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Offline Vault Active · Device & Room Ready",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IndigoMidnight,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Files save & open offline. Tap for Cloud Sync setup.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IndigoMidnight.copy(alpha = 0.8f),
                                )
                            }
                            Icon(
                                if (showSecretsHelp) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle cloud setup steps",
                                tint = IndigoDeep,
                            )
                        }
                        AnimatedVisibility(visible = showSecretsHelp) {
                            Text(
                                "To sync uploaded PDFs across all devices:\n" +
                                    "1. Open the Developer Cloud Secrets panel.\n" +
                                    "2. Add SUPABASE_ANON_KEY with your Supabase anon key.\n" +
                                    "3. Rebuild the app — uploads automatically push to cloud storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = IndigoMidnight.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }

        if (canManage && showUploadPanel) {
            item(key = "upload_panel") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = ext.saffron)
                            Column {
                                Text(
                                    "Publish New Document (${profile.shortLabel})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Supports PDF, DOC/DOCX, XLS/XLSX/CSV & Images (max 15 MB)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                openDocLauncher.launch(ImportantDownloadsEngine.ALLOWED_OPEN_DOCUMENT_MIME_TYPES)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("downloads_pick_file_button"),
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                pickedLabel.ifBlank { "Choose PDF, Word, Excel or Image File" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedTextField(
                            value = docTitle,
                            onValueChange = { docTitle = it },
                            label = { Text("Document Title *") },
                            placeholder = { Text("e.g., Class 10 Half-Yearly Date Sheet") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_title_input"),
                        )

                        Text("Category Tag", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ImportantDownloadsEngine.UPLOAD_CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = docCategory == cat,
                                    onClick = { docCategory = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("downloads_upload_cat_$cat"),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = docTargetClass,
                            onValueChange = { docTargetClass = it },
                            label = { Text("Target Class / Audience") },
                            placeholder = { Text("All Classes, Class 10, Parents") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_class_input"),
                        )

                        OutlinedTextField(
                            value = docDescription,
                            onValueChange = { docDescription = it },
                            label = { Text("Short Note (Optional)") },
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("downloads_desc_input"),
                        )

                        Button(
                            onClick = {
                                viewModel.publishImportantDownload(
                                    title = docTitle,
                                    category = docCategory,
                                    description = docDescription,
                                    targetClass = docTargetClass,
                                    pickedUri = pickedUri,
                                ) {
                                    pickedUri = null
                                    pickedLabel = ""
                                    docTitle = ""
                                    docDescription = ""
                                }
                            },
                            enabled = !uploadBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("downloads_publish_button"),
                        ) {
                            if (uploadBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Publishing…", color = Color.White)
                            } else {
                                Icon(Icons.Default.Publish, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Publish to Public & Portal", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search documents (${filtered.size})…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_downloads_search_input"),
                )
                DownloadCategoryChipBar(
                    selectedCategory = selectedCategory,
                    onSelectCategory = { selectedCategory = it },
                    tagPrefix = "portal_dl_cat_",
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptyStateCard(
                    icon = Icons.Default.FolderOff,
                    title = "No Documents Found",
                    subtitle = if (canManage) "Tap Upload File above to add your first PDF, Doc, Sheet, or Image." else "No files match your filter.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                ImportantDownloadItemCard(
                    record = item,
                    isBusy = busyDownloadId == item.id,
                    canDelete = canManage,
                    onOpenOrDownload = { viewModel.openOrDownloadDocument(item) },
                    onShare = { viewModel.shareImportantDownload(item) },
                    onDelete = { confirmDeleteRecord = item },
                )
            }
        }
    }

    confirmDeleteRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmDeleteRecord = null },
            title = { Text("Remove Document?") },
            text = { Text("Remove \"${target.title}\" (${target.fileName}) from Important Downloads?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteImportantDownload(target)
                        confirmDeleteRecord = null
                    },
                    modifier = Modifier.testTag("confirm_delete_download_button"),
                ) {
                    Text("Delete", color = cs.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRecord = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun DownloadCategoryChipBar(
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    tagPrefix: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ImportantDownloadsEngine.CATEGORIES.forEach { cat ->
            FilterChip(
                selected = selectedCategory == cat,
                onClick = { onSelectCategory(cat) },
                label = { Text(cat) },
                modifier = Modifier.testTag("$tagPrefix$cat"),
            )
        }
    }
}

@Composable
private fun ImportantDownloadItemCard(
    record: ImportantDownloadRecord,
    isBusy: Boolean,
    canDelete: Boolean,
    onOpenOrDownload: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    val formatBg = when (record.fileExtLabel.uppercase()) {
        "PDF" -> RoseError
        "DOC" -> IndigoDeep
        "XLS" -> EmeraldAccent
        "IMG" -> SaffronBright
        else -> cs.primary
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_card_${record.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(formatBg.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = record.fileExtLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (record.fileExtLabel == "IMG") IndigoMidnight else formatBg,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(record.category, BadgeTone.INDIGO)
                        if (record.targetClass.isNotBlank()) {
                            StatusBadge(record.targetClass, BadgeTone.SAFFRON)
                        }
                        if (!record.isSynced) {
                            StatusBadge("Local", BadgeTone.SLATE)
                        }
                    }
                    if (record.description.isNotBlank()) {
                        Text(
                            text = record.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${record.fileName} · ${ImportantDownloadsEngine.formatFileSize(record.fileSizeBytes)} · ${record.uploadedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onOpenOrDownload,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_open_btn_${record.id}"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("Opening…", color = Color.White)
                    } else {
                        Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download / Open", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedIconButton(
                    onClick = onShare,
                    enabled = !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("download_share_btn_${record.id}"),
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share ${record.title}")
                }

                if (canDelete) {
                    OutlinedIconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("download_delete_btn_${record.id}"),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${record.title}", tint = cs.error)
                    }
                }
            }
        }
    }
}
