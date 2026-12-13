/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.features

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.RoleProfile
import com.example.model.TopperAlumniRecord
import com.example.model.UserRole
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSaraswatiColors
import com.example.utils.CampusExtensionsEngine

@Composable
fun PublicTopperAlumniSection(
    records: List<TopperAlumniRecord>,
    canManage: Boolean = false,
    onOpenManagePortal: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var selectedCategory by remember { mutableStateOf("All") }
    val filtered = remember(records, selectedCategory) {
        CampusExtensionsEngine.filterToppers(records, selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "PRIDE OF SARASWATI",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.saffron,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Topper Wall of Fame & Alumni",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            if (canManage) {
                TextButton(
                    onClick = onOpenManagePortal,
                    modifier = Modifier.testTag("public_toppers_manage_btn"),
                ) {
                    Text("Manage →", fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CampusExtensionsEngine.TOPPER_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    modifier = Modifier.testTag("public_topper_filter_${cat.lowercase().replace(' ', '_')}"),
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
        ) {
            items(filtered, key = { it.id }) { item ->
                TopperShowcaseCard(
                    record = item,
                    modifier = Modifier.width(276.dp),
                )
            }
        }
    }
}

@Composable
private fun TopperShowcaseCard(
    record: TopperAlumniRecord,
    modifier: Modifier = Modifier,
    showDelete: Boolean = false,
    onDelete: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val isBoardTopper = record.category.equals("Board Topper", ignoreCase = true)
    val initials = remember(record.studentName) {
        record.studentName.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "SS" }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, if (isBoardTopper) ext.saffron.copy(alpha = 0.55f) else ext.cardBorder),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (isBoardTopper) listOf(ext.saffron, ext.saffronGold)
                                    else listOf(ext.heroStart, ext.heroEnd),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initials,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isBoardTopper) ext.heroStart else Color.White,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            record.studentName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            record.classOrBatch,
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (showDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp).testTag("delete_topper_${record.id}"),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete entry", tint = cs.error, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusBadge(
                    label = record.scoreOrAchievement,
                    tone = if (isBoardTopper) BadgeTone.SAFFRON else BadgeTone.INDIGO,
                )
                StatusBadge(label = record.house, tone = BadgeTone.EMERALD)
            }

            if (record.quote.isNotBlank()) {
                Text(
                    "“${record.quote}”",
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = ext.mutedText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun TopperAlumniPortalScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val records by viewModel.topperAlumni.collectAsStateWithLifecycle()
    val canManage = profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER

    var categoryFilter by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val filtered = remember(records, categoryFilter) {
        CampusExtensionsEngine.filterToppers(records, categoryFilter)
    }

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
                Box(modifier = Modifier.weight(1f)) {
                    SectionHeader(
                        "Topper Wall & Alumni Showcase",
                        "${records.count { it.category == "Board Topper" }} Board Toppers · ${records.count { it.category == "Notable Alumni" }} Notable Alumni",
                    )
                }
                if (canManage) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("topper_add_button"),
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add")
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CampusExtensionsEngine.TOPPER_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.EmojiEvents,
                    title = "No Entries in Category",
                    subtitle = "Switch filters or publish a new Board Topper / Alumni profile.",
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                TopperShowcaseCard(
                    record = item,
                    modifier = Modifier.fillMaxWidth(),
                    showDelete = canManage,
                    onDelete = { viewModel.deleteTopperAlumni(item.id) },
                )
            }
        }
    }

    if (showAddDialog) {
        var studentName by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Board Topper") }
        var classOrBatch by remember { mutableStateOf("Class 12 · 2025-26") }
        var score by remember { mutableStateOf("") }
        var quote by remember { mutableStateOf("") }
        var house by remember { mutableStateOf("Nalanda") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Publish Topper / Alumni") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Board Topper", "Notable Alumni").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = studentName,
                        onValueChange = { studentName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("topper_name_input"),
                    )
                    OutlinedTextField(
                        value = classOrBatch,
                        onValueChange = { classOrBatch = it },
                        label = { Text("Class or Batch") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = score,
                        onValueChange = { score = it },
                        label = { Text("Score / Achievement") },
                        placeholder = { Text("e.g. 98.2% · District Topper") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("topper_score_input"),
                    )
                    OutlinedTextField(
                        value = quote,
                        onValueChange = { quote = it },
                        label = { Text("Short Message / Inspiration") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Nalanda", "Takshashila", "Vikramshila", "Ujjaini").forEach { h ->
                            FilterChip(selected = house == h, onClick = { house = h }, label = { Text(h) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveTopperAlumni(studentName, category, classOrBatch, score, quote, house)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("topper_save_confirm"),
                ) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }
}
