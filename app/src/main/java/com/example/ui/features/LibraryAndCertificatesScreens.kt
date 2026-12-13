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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainViewModel
import com.example.model.*
import com.example.ui.components.BadgeTone
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.MonoDataStyle
import com.example.utils.AcademicLogic
import com.example.utils.AppReviewAuth
import com.example.utils.CampusExtensionsEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryTrackerScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val books by viewModel.libraryBooks.collectAsStateWithLifecycle()
    val loans by viewModel.libraryLoans.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()

    val isStaff = profile.role != UserRole.STUDENT
    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Catalog, 1 = Issued Loans
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var showAddBookDialog by remember { mutableStateOf(false) }
    var issueTargetBook by remember { mutableStateOf<LibraryBookRecord?>(null) }

    val filteredBooks = remember(books, search, category) {
        val q = search.trim().lowercase()
        books.filter { b ->
            val catOk = category == "All" || b.category.equals(category, ignoreCase = true)
            val qOk = q.isBlank() || b.title.lowercase().contains(q) || b.author.lowercase().contains(q) || b.accessionNo.lowercase().contains(q)
            catOk && qOk
        }
    }

    val visibleLoans = remember(loans, isStaff, linked) {
        if (isStaff) loans
        else if (linked != null) loans.filter { it.studentId == linked.id || it.rollNo == linked.rollNo }
        else loans
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("SARASWATI VIDYA KENDRA", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                        Text("Smart Library Tracker", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${books.sumOf { it.availableCopies }} / ${books.sumOf { it.totalCopies }} books available · ${loans.count { it.status == "Issued" }} active issues",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    if (isStaff) {
                        Button(
                            onClick = { showAddBookDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("library_add_book_button"),
                        ) {
                            Icon(Icons.Default.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Book", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Book Catalog (${books.size})") },
                    modifier = Modifier.testTag("library_tab_catalog"),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Issue & Return (${visibleLoans.count { it.status == "Issued" }})") },
                    modifier = Modifier.testTag("library_tab_loans"),
                )
            }
        }

        if (activeTab == 0) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search title, author or accession no...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
                )
            }
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampusExtensionsEngine.BOOK_CATEGORIES.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
            }
            if (filteredBooks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.MenuBook,
                        title = "No Matching Books",
                        subtitle = "Adjust your search or category filter.",
                    )
                }
            } else {
                items(filteredBooks, key = { it.id }) { book ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${book.author} · ${book.category}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    StatusBadge(book.accessionNo, BadgeTone.INDIGO)
                                    StatusBadge(book.shelfCode, BadgeTone.SLATE)
                                    StatusBadge(
                                        "${book.availableCopies}/${book.totalCopies} Free",
                                        if (book.availableCopies > 0) BadgeTone.EMERALD else BadgeTone.ROSE,
                                    )
                                }
                            }
                            if (isStaff) {
                                Button(
                                    onClick = { issueTargetBook = book },
                                    enabled = book.availableCopies > 0,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("library_issue_${book.id}"),
                                ) {
                                    Text("Issue")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (visibleLoans.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.AutoStories,
                        title = "No Book Loans Recorded",
                        subtitle = "Issued books and 14-day return schedules appear here.",
                    )
                }
            } else {
                items(visibleLoans, key = { it.id }) { loan ->
                    val overdue = CampusExtensionsEngine.isLoanOverdue(loan, today)
                    val tone = when {
                        loan.status == "Returned" -> BadgeTone.EMERALD
                        overdue -> BadgeTone.ROSE
                        else -> BadgeTone.SAFFRON
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, if (overdue) cs.error.copy(alpha = 0.6f) else ext.cardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(loan.bookTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusBadge(if (overdue) "Overdue" else loan.status, tone)
                            }
                            Text(
                                "${loan.studentName} (${loan.className} · Roll ${loan.rollNo}) · ${loan.accessionNo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.mutedText,
                            )
                            Text(
                                if (loan.status == "Returned") "Issued ${loan.issuedDate} · Returned ${loan.returnedDate ?: ""}"
                                else "Issued ${loan.issuedDate} · Due ${loan.dueDate}",
                                style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle),
                                color = if (overdue) cs.error else ext.mutedText,
                            )
                            if (loan.remarks.isNotBlank()) {
                                Text("Note: ${loan.remarks}", style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                            }
                            if (isStaff && loan.status == "Issued") {
                                OutlinedButton(
                                    onClick = { viewModel.returnLibraryBook(loan.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("library_return_${loan.id}"),
                                ) {
                                    Icon(Icons.Default.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark Returned")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBookDialog) {
        var accession by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Science") }
        var shelf by remember { mutableStateOf("Rack A-2") }
        var copiesText by remember { mutableStateOf("5") }

        AlertDialog(
            onDismissRequest = { showAddBookDialog = false },
            title = { Text("Add Book to Library") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Book Title") }, singleLine = true)
                    OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author / Publisher") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = accession, onValueChange = { accession = it }, label = { Text("Accession No") }, placeholder = { Text("LIB-1006") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = copiesText, onValueChange = { copiesText = it.filter(Char::isDigit) }, label = { Text("Copies") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    }
                    OutlinedTextField(value = shelf, onValueChange = { shelf = it }, label = { Text("Shelf / Rack Code") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CampusExtensionsEngine.BOOK_CATEGORIES.drop(1).forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addLibraryBook(accession, title, author, cat, shelf, copiesText.toIntOrNull() ?: 5)
                    showAddBookDialog = false
                }) { Text("Save Book") }
            },
            dismissButton = { TextButton(onClick = { showAddBookDialog = false }) { Text("Cancel") } },
        )
    }

    issueTargetBook?.let { book ->
        val candidateStudents = remember(students) { students.ifEmpty { AppReviewAuth.sampleStudents() } }
        var selectedStudent by remember(book.id) { mutableStateOf(candidateStudents.firstOrNull()) }
        var remarks by remember(book.id) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { issueTargetBook = null },
            title = { Text("Issue '${book.title}'") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Student (14-day return cycle):", style = MaterialTheme.typography.labelMedium)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.heightIn(max = 180.dp).horizontalScroll(rememberScrollState())) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            candidateStudents.take(10).forEach { s ->
                                FilterChip(
                                    selected = selectedStudent?.id == s.id,
                                    onClick = { selectedStudent = s },
                                    label = { Text("${s.name} (${s.className}-${s.rollNo})") },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = remarks,
                        onValueChange = { remarks = it },
                        label = { Text("Remarks (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedStudent != null,
                    onClick = {
                        selectedStudent?.let { viewModel.issueLibraryBook(book.id, it, remarks) }
                        issueTargetBook = null
                    },
                ) { Text("Issue Book") }
            },
            dismissButton = { TextButton(onClick = { issueTargetBook = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun CertificatesHubScreen(
    viewModel: MainViewModel,
    profile: RoleProfile,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val certificates by viewModel.certificates.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val busyId by viewModel.busyCertificateId.collectAsStateWithLifecycle()

    val isStaff = profile.role != UserRole.STUDENT
    val linked = remember(students, profile) { AcademicLogic.findLinkedStudent(students, profile) }
    val allCandidates = remember(students) { students.ifEmpty { AppReviewAuth.sampleStudents() } }

    val visibleCerts = remember(certificates, isStaff, linked) {
        if (isStaff) certificates
        else if (linked != null) certificates.filter { it.studentId == linked.id || it.admissionNo == linked.admissionNo }
        else certificates
    }

    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd)))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("OFFICIAL DOCUMENT DESK", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                        Text("Certificates & Bonafide Hub", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Serialized PDF generation for Bonafide, Character & Scholarship recommendations",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ext.saffron, contentColor = ext.heroStart),
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cert_new_button"),
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isStaff) "Issue" else "Request", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            SectionHeader(
                if (isStaff) "Issued & Requested Certificates" else "My Certificates & Requests",
                "${visibleCerts.count { it.status == "Issued" }} Issued · ${visibleCerts.count { it.status == "Requested" }} Pending",
            )
        }

        if (visibleCerts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.WorkspacePremium,
                    title = "No Certificates Yet",
                    subtitle = "Tap '${if (isStaff) "Issue" else "Request"}' above to create a serialized Bonafide or Scholarship certificate.",
                )
            }
        } else {
            items(visibleCerts, key = { it.id }) { cert ->
                val isIssued = cert.status == "Issued"
                val isBusy = busyId == cert.id
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth().testTag("cert_card_${cert.id}"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cert.certificateType, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(cert.serialNumber, style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = cs.primary)
                            }
                            StatusBadge(cert.status, if (isIssued) BadgeTone.EMERALD else BadgeTone.SAFFRON)
                        }

                        Text(
                            "${cert.studentName} · ${cert.className} · Adm ${cert.admissionNo}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Guardian: ${cert.fatherOrGuardianName} · Purpose: ${cert.purpose}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "Date: ${cert.issuedDate} · ${cert.issuedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.mutedText,
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!isIssued && isStaff) {
                                Button(
                                    onClick = { viewModel.approveCertificateRequest(cert.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cert_approve_${cert.id}"),
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Approve & Issue")
                                }
                            }
                            if (isIssued) {
                                Button(
                                    onClick = { viewModel.openOrShareCertificatePdf(cert, share = false) },
                                    enabled = !isBusy,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cert_pdf_${cert.id}"),
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                    } else {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open PDF")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.openOrShareCertificatePdf(cert, share = true) },
                                    enabled = !isBusy,
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cert_share_${cert.id}"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = "Share PDF", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var selectedStudent by remember { mutableStateOf(linked ?: allCandidates.firstOrNull()) }
        var certType by remember { mutableStateOf(CampusExtensionsEngine.CERTIFICATE_TYPES.first()) }
        var purpose by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (isStaff) "Issue Official Certificate" else "Request School Certificate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isStaff && allCandidates.isNotEmpty()) {
                        Text("Student:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            allCandidates.take(10).forEach { s ->
                                FilterChip(
                                    selected = selectedStudent?.id == s.id,
                                    onClick = { selectedStudent = s },
                                    label = { Text("${s.name} (${s.className})") },
                                )
                            }
                        }
                    } else {
                        Text("For: ${selectedStudent?.name ?: profile.userName}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Text("Certificate Type:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CampusExtensionsEngine.CERTIFICATE_TYPES.forEach { t ->
                            FilterChip(selected = certType == t, onClick = { certType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = purpose,
                        onValueChange = { purpose = it },
                        label = { Text("Purpose / Scholarship Portal") },
                        placeholder = { Text("e.g. UP Scholarship / Passport / Bank KYC") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("cert_purpose_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedStudent != null,
                    onClick = {
                        selectedStudent?.let { viewModel.issueOrRequestCertificate(it, certType, purpose) }
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("cert_confirm_button"),
                ) { Text(if (isStaff) "Generate & Issue" else "Submit Request") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } },
        )
    }
}
