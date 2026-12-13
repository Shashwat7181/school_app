/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.publicsite

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
internal fun PublicEyebrow(label: String) {
    val ext = LocalSaraswatiColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(2.dp)
                .background(Brush.horizontalGradient(listOf(ext.saffron, Color.Transparent))),
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (ext.isDark) ext.saffron else ext.deepIndigo,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
internal fun PublicAcademicStagesSection(
    activeStageId: String,
    onSelectStage: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val currentStage = SchoolConstants.ACADEMIC_WINGS.firstOrNull { it.id == activeStageId }
        ?: SchoolConstants.ACADEMIC_WINGS.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PublicEyebrow("Academic Architecture")
        Text(
            "Structured learning across every foundational stage",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            "Select an academic wing below to inspect curriculum goals, core subjects, and mentoring philosophy.",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
        )

        // 3 Stage Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SchoolConstants.ACADEMIC_WINGS.forEach { stage ->
                val selected = stage.id == activeStageId
                Surface(
                    onClick = { onSelectStage(stage.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) cs.primaryContainer else cs.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ext.deepIndigo else ext.cardBorder),
                    modifier = Modifier
                        .width(210.dp)
                        .testTag("academic_stage_${stage.id}"),
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    if (selected) Brush.horizontalGradient(listOf(ext.deepIndigo, ext.saffron))
                                    else Brush.horizontalGradient(listOf(ext.cardBorder, ext.cardBorder)),
                                ),
                        )
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusBadge(stage.badge, if (selected) BadgeTone.SAFFRON else BadgeTone.SLATE)
                            Spacer(Modifier.height(2.dp))
                            Text(stage.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(stage.subtitle, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
        }

        // Animated Stage Detail Card
        AnimatedContent(
            targetState = currentStage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "academicStageDetail",
        ) { stage ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge("${stage.title} · ${stage.subtitle}", BadgeTone.INDIGO)
                        Icon(Icons.Default.School, contentDescription = null, tint = cs.primary)
                    }
                    Text(stage.focusTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stage.summary, style = MaterialTheme.typography.bodyMedium, color = ext.mutedText)

                    Text("KEY STAGE PILLARS", style = MaterialTheme.typography.labelSmall, color = ext.saffron, fontWeight = FontWeight.Bold)
                    stage.pillars.forEach { (pTitle, pDetail) ->
                        Surface(shape = RoundedCornerShape(14.dp), color = ext.subtleSurface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(pTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(pDetail, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                }
                            }
                        }
                    }

                    Text("CORE CURRICULUM SUBJECTS", style = MaterialTheme.typography.labelSmall, color = ext.mutedText, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        stage.subjects.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { subj ->
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        color = ext.emeraldContainer.copy(alpha = 0.5f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(15.dp))
                                            Text(subj, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublicReportCardVerificationSection(
    busy: Boolean,
    result: PublicReportCardVerificationResult?,
    onVerify: (String, String, String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var sessionYear by remember { mutableStateOf("2026-27") }
    var className by remember { mutableStateOf("Class 10") }
    var rollNo by remember { mutableStateOf("") }
    var classMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PublicEyebrow("Digital Marksheet Verification")
        Text("Online Pragati Patra Verification", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(
            "Parents & Universities can verify published term and annual marksheets (Pragati Patra) live from Supabase.",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    var sessionMenuOpen by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.weight(0.9f)) {
                        OutlinedTextField(
                            value = sessionYear,
                            onValueChange = { sessionYear = it },
                            label = { Text("Session") },
                            trailingIcon = {
                                IconButton(onClick = { sessionMenuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select session")
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("public_report_session_input"),
                        )
                        DropdownMenu(expanded = sessionMenuOpen, onDismissRequest = { sessionMenuOpen = false }) {
                            listOf("2026-27", "2025-26").forEach { ses ->
                                DropdownMenuItem(
                                    text = { Text("Session $ses") },
                                    onClick = { sessionYear = ses; sessionMenuOpen = false },
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1.1f)) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Class") },
                            trailingIcon = {
                                IconButton(onClick = { classMenuOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select class")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { classMenuOpen = true }
                                .testTag("public_report_class_selector"),
                        )
                        DropdownMenu(
                            expanded = classMenuOpen,
                            onDismissRequest = { classMenuOpen = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            SchoolConstants.CLASSES_LIST.forEach { cls ->
                                DropdownMenuItem(text = { Text(cls) }, onClick = { className = cls; classMenuOpen = false })
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = rollNo,
                        onValueChange = { rollNo = it },
                        label = { Text("Student Roll No (e.g. 1)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("public_report_roll_input"),
                    )
                    Button(
                        onClick = { onVerify(sessionYear, className, rollNo) },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                        modifier = Modifier.height(52.dp).testTag("public_report_verify_button"),
                    ) {
                        Text(if (busy) "..." else "Verify Result", fontWeight = FontWeight.Bold)
                    }
                }

                result?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (res.verified) ext.emeraldContainer else ext.saffronContainer,
                        border = BorderStroke(1.dp, if (res.verified) EmeraldAccent else SaffronBright),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (res.verified && res.reportCard != null) {
                                val card = res.reportCard
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldAccent)
                                    Text("VERIFIED PRAGATI PATRA", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Text("${card.student.name} · ${card.student.className}-${card.student.section} · Roll ${card.student.rollNo}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Total: ${card.wholeExamObtained.toInt()} / ${card.wholeExamMax.toInt()} (${card.percentage}%) · ${card.division} Division · Rank ${card.rankLabel} · ${card.result}",
                                    style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle),
                                )
                            } else {
                                Text(res.reason ?: "Result unavailable for the entered details.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublicGallerySection(
    gallery: List<EventGalleryRecord>,
    onOpenLightbox: (EventGalleryRecord) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val photos = remember(gallery) { gallery.ifEmpty { SchoolConstants.GALLERY_MOMENTS_FALLBACK } }
    val categories = listOf("All", "Annual Function", "Sports Day", "Science & Academic", "National Festival")
    var selectedCategory by remember { mutableStateOf("All") }

    val filtered = remember(photos, selectedCategory) {
        if (selectedCategory == "All") photos else photos.filter { it.category.equals(selectedCategory, true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PublicEyebrow("Campus Life & Festivals")
                Text("Campus Moments Gallery", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            }
            StatusBadge(if (gallery.isEmpty()) "Curated" else "Live Supabase", BadgeTone.EMERALD)
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            categories.forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    modifier = Modifier.testTag("gallery_filter_$cat"),
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.PhotoLibrary,
                title = "No Photos in $selectedCategory",
                subtitle = "Switch category to view all campus moments.",
                actionLabel = "Show All",
                onAction = { selectedCategory = "All" },
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                filtered.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { photo ->
                            Surface(
                                onClick = { onOpenLightbox(photo) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("public_gallery_${photo.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = cs.surface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(132.dp)
                                            .background(IndigoMidnight),
                                    ) {
                                        val galContext = LocalContext.current
                                        val galReq = remember(galContext, photo.imageUrl, photo.localDrawableRes) {
                                            val source: Any? = when {
                                                photo.imageUrl.isNotBlank() -> photo.imageUrl
                                                photo.localDrawableRes != null -> photo.localDrawableRes
                                                else -> null
                                            }
                                            source?.let {
                                                ImageRequest.Builder(galContext)
                                                    .data(it)
                                                    .size(540, 360)
                                                    .crossfade(false)
                                                    .build()
                                            }
                                        }
                                        if (galReq != null) {
                                            AsyncImage(
                                                model = galReq,
                                                contentDescription = photo.eventTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(8.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp),
                                        ) {
                                            Text(photo.category, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                        }
                                    }
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(photo.eventTitle, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(photo.eventDate, style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublicNoticeBoardSection(notices: List<NoticeItem>) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var categoryFilter by remember { mutableStateOf("All") }

    val mergedNotices = remember(notices) {
        if (notices.isEmpty()) {
            SchoolConstants.PUBLIC_NOTICES_FALLBACK
        } else {
            notices.map { n ->
                val lower = n.title.lowercase()
                val cat = when {
                    lower.contains("admission") || lower.contains("registration") || lower.contains("fee") -> "Admissions"
                    n.priority.equals("Academic", true) || lower.contains("exam") || lower.contains("result") -> "Academic"
                    else -> "Campus"
                }
                PublicBulletinItem(
                    id = n.id,
                    title = n.title,
                    date = n.date,
                    tag = n.priority,
                    category = cat,
                    summary = "Circular for ${n.audience} · Issued by ${n.issuedBy}.",
                    audience = n.audience,
                    issuedBy = n.issuedBy,
                )
            }
        }
    }

    val filtered = remember(mergedNotices, categoryFilter) {
        if (categoryFilter == "All") mergedNotices else mergedNotices.filter { it.category == categoryFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PublicEyebrow("Official School Bulletin")
                Text("Public Notice Board", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            }
            StatusBadge(if (notices.isEmpty()) "School Bulletin" else "Live Supabase", if (notices.isEmpty()) BadgeTone.INDIGO else BadgeTone.EMERALD)
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Admissions", "Academic", "Campus").forEach { tab ->
                FilterChip(
                    selected = categoryFilter == tab,
                    onClick = { categoryFilter = tab },
                    label = { Text(tab) },
                )
            }
        }

        filtered.forEach { n ->
            val tone = when (n.tag) {
                "Urgent" -> BadgeTone.ROSE
                "Academic" -> BadgeTone.INDIGO
                else -> BadgeTone.SAFFRON
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(n.tag, tone)
                            StatusBadge(n.category, BadgeTone.SLATE)
                        }
                        Text(n.date, style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = ext.mutedText)
                    }
                    Text(n.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (n.summary.isNotBlank()) {
                        Text(n.summary, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                    Text("Audience: ${n.audience} · ${n.issuedBy}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                }
            }
        }
    }
}

@Composable
internal fun PublicAdmissionInquirySection(
    inquiryBusy: Boolean,
    inquirySuccess: AdmissionInquiryRecord?,
    onSubmitInquiry: (String, String, String, String, String) -> Unit,
    onClearInquirySuccess: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    var studentName by remember { mutableStateOf("") }
    var parentName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var applyingClass by remember { mutableStateOf("Class 1") }
    var previousSchool by remember { mutableStateOf("") }
    var classDropdownOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PublicEyebrow("Admissions Session 2026–27")
        Text("Online Admission Inquiry", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(
            "Submit student inquiry directly to the Principal's Office & Admission Cell at Musafirkhana.",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
        )

        AnimatedVisibility(visible = inquirySuccess != null) {
            inquirySuccess?.let { rec ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ext.emeraldContainer,
                    border = BorderStroke(1.dp, EmeraldAccent),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Inquiry Registered (#${rec.id.take(8)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Student: ${rec.studentName} (${rec.applyingClass}) · Office will call +91 ${rec.phone}", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = onClearInquirySuccess) { Text("Dismiss") }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = studentName,
                    onValueChange = { studentName = it },
                    label = { Text("Student Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inquiry_student_name"),
                )
                OutlinedTextField(
                    value = parentName,
                    onValueChange = { parentName = it },
                    label = { Text("Parent / Guardian Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inquiry_parent_name"),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (it.length <= 10) phone = it },
                        label = { Text("10-Digit Mobile *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1.1f).testTag("inquiry_phone"),
                    )
                    Box(modifier = Modifier.weight(0.9f)) {
                        OutlinedTextField(
                            value = applyingClass,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Class *") },
                            trailingIcon = {
                                IconButton(onClick = { classDropdownOpen = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Select class")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { classDropdownOpen = true }
                                .testTag("inquiry_class_selector"),
                        )
                        DropdownMenu(
                            expanded = classDropdownOpen,
                            onDismissRequest = { classDropdownOpen = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            SchoolConstants.CLASSES_LIST.forEach { cls ->
                                DropdownMenuItem(
                                    text = { Text(cls) },
                                    onClick = { applyingClass = cls; classDropdownOpen = false },
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = previousSchool,
                    onValueChange = { previousSchool = it },
                    label = { Text("Previous School (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("inquiry_prev_school"),
                )
                Button(
                    onClick = { onSubmitInquiry(studentName, parentName, phone, applyingClass, previousSchool) },
                    enabled = !inquiryBusy,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("inquiry_submit_button"),
                ) {
                    if (inquiryBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit Admission Inquiry", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublicTcVerificationSection(
    tcBusy: Boolean,
    tcResult: PublicTcVerificationResult?,
    onVerifyTc: (String) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    var tcLookup by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PublicEyebrow("Verified Institutional Record")
        Text("Online TC Verification", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(
            "Verify an issued Transfer Certificate (TC) in real time against our institutional records using the Admission Number or Roll Number.",
            style = MaterialTheme.typography.bodyMedium,
            color = ext.mutedText,
        )

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = tcLookup,
                        onValueChange = { tcLookup = it },
                        label = { Text("Admission No or Roll No (e.g., SSVM-2026-001)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("tc_lookup_input"),
                    )
                    Button(
                        onClick = { onVerifyTc(tcLookup) },
                        enabled = !tcBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                        modifier = Modifier.height(52.dp).testTag("tc_verify_button"),
                    ) {
                        Text(if (tcBusy) "…" else "Verify TC", fontWeight = FontWeight.Bold)
                    }
                }

                tcResult?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (res.found) ext.emeraldContainer else ext.saffronContainer,
                        border = BorderStroke(1.dp, if (res.found) EmeraldAccent else SaffronBright),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    if (res.found) Icons.Default.Verified else Icons.Default.Info,
                                    contentDescription = null,
                                    tint = if (res.found) EmeraldAccent else SaffronBright,
                                )
                                Text(
                                    if (res.found) "VERIFIED INSTITUTIONAL RECORD" else "No Matching TC Found",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (res.found) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Student Name", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        Text(res.studentName ?: "-", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Class", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        Text(res.className ?: "-", style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Adm / Roll No", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        Text("${res.admissionNo ?: "-"} · ${res.rollNo ?: "-"}", style = MaterialTheme.typography.bodySmall.merge(MonoDataStyle))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("TC Status", style = MaterialTheme.typography.labelSmall, color = ext.mutedText)
                                        Text("${res.tcStatus ?: "Active"} (${res.sessionLabel ?: "2026-27"})", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else {
                                Text(
                                    res.note ?: "Contact school office near Railway Station, Musafirkhana.",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PublicContactFooterSection(
    onOpenLogin: () -> Unit,
    onJumpSection: (Int) -> Unit,
    onOpenDeveloperInfo: () -> Unit = {},
) {
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current
    val footerBg = if (activeFest != null) ext.heroStart else DarkBackground
    Surface(
        color = footerBg,
        contentColor = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RotatingCrestRing(size = 46.dp, ringColor = ext.saffron)
                Column {
                    Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("${SchoolConstants.AFFILIATION} · School Code ${SchoolConstants.SCHOOL_CODE}", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FooterInfoRow(Icons.Default.LocationOn, SchoolConstants.ADDRESS, ext.saffronGold)
                FooterInfoRow(Icons.Default.Schedule, SchoolConstants.OFFICE_HOURS, ext.saffronGold)
                FooterInfoRow(Icons.Default.Phone, SchoolConstants.PHONE, ext.saffronGold)
                FooterInfoRow(Icons.Default.Email, SchoolConstants.EMAIL, ext.saffronGold)
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("About", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.clickable { onJumpSection(3) })
                    Text("Academics", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.clickable { onJumpSection(5) })
                    Text("Notices", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.clickable { onJumpSection(7) })
                    Text("Downloads", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.clickable { onJumpSection(11) })
                    Text("Verify TC", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), modifier = Modifier.clickable { onJumpSection(9) })
                }
                TextButton(onClick = onOpenLogin) {
                    Text("Portal Login →", color = ext.saffronGold, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                onClick = onOpenDeveloperInfo,
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, ext.saffronGold.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("footer_developer_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = ext.saffronGold, modifier = Modifier.size(15.dp))
                    Text(
                        "${SchoolConstants.DEVELOPER_CREDIT} · ${SchoolConstants.APP_VERSION_LABEL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.saffronGold,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                "© 2026 ${SchoolConstants.SCHOOL_NAME} · ${SchoolConstants.CITY} · Powered by ${SchoolConstants.PORTAL_TAGLINE}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f),
            )
        }
    }
}

@Composable
private fun FooterInfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
    }
}
