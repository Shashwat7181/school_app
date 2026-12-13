/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.publicsite

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.MainViewModel
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.features.CustomPagesManagerContent
import com.example.ui.features.PublicImportantDownloadsSection
import com.example.ui.theme.*
import com.example.utils.CustomPageAction
import com.example.utils.CustomPagesLogic
import com.example.utils.ImportantDownloadsEngine
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicSchoolScreen(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenLogin: () -> Unit,
    gallery: List<EventGalleryRecord>,
    notices: List<NoticeItem>,
    importantDownloads: List<ImportantDownloadRecord> = ImportantDownloadsEngine.STARTER_DOWNLOADS,
    topperAlumni: List<TopperAlumniRecord> = com.example.utils.CampusExtensionsEngine.DEFAULT_TOPPERS_ALUMNI,
    busyDownloadId: String? = null,
    onDownloadOrOpen: (ImportantDownloadRecord) -> Unit = {},
    onShareDownload: (ImportantDownloadRecord) -> Unit = {},
    inquiryBusy: Boolean,
    inquirySuccess: AdmissionInquiryRecord?,
    onSubmitInquiry: (String, String, String, String, String) -> Unit,
    onClearInquirySuccess: () -> Unit,
    tcBusy: Boolean,
    tcResult: PublicTcVerificationResult?,
    onVerifyTc: (String) -> Unit,
    helpDeskMessages: List<ChatMessage>,
    onSendHelpDesk: (String) -> Unit,
    cmsOverrides: Map<String, String> = emptyMap(),
    activeFestival: FestivalDetectionResult? = null,
    reportVerifyBusy: Boolean = false,
    reportVerifyResult: PublicReportCardVerificationResult? = null,
    onVerifyReportCard: (String, String, String) -> Unit = { _, _, _ -> },
    customPages: List<CustomPageRecord> = emptyList(),
    loggedInProfile: RoleProfile? = null,
    designerToolbarOpen: Boolean = false,
    onToggleDesignerToolbar: () -> Unit = {},
    onSaveCmsOverride: (String, String, String) -> Unit = { _, _, _ -> },
    onSetFestivalMode: (String) -> Unit = {},
    onOpenDesignerPortal: (NavView) -> Unit = {},
    onSignOutDesigner: () -> Unit = {},
    viewModel: MainViewModel? = null,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var activeStageId by remember { mutableStateOf("primary") }
    var menuExpanded by remember { mutableStateOf(false) }
    var lightboxItem by remember { mutableStateOf<EventGalleryRecord?>(null) }
    var showHelpDeskSheet by remember { mutableStateOf(false) }
    var activeCustomPageSlug by remember { mutableStateOf<String?>(null) }
    var showPagesManagerSheet by remember { mutableStateOf(false) }
    var showFestivalSwitcher by remember { mutableStateOf(false) }
    var showAboutDeveloper by remember { mutableStateOf(false) }

    val publishedNavbarPages = remember(customPages) {
        customPages.filter { it.isPublished && it.showInNavbar }
    }
    val activeCustomPage = remember(customPages, activeCustomPageSlug) {
        activeCustomPageSlug?.let { slug -> customPages.firstOrNull { it.slug == slug && it.isPublished } }
    }

    val isDesignerLoggedIn = loggedInProfile?.role == UserRole.DESIGNER

    BackHandler(enabled = activeCustomPage != null) {
        activeCustomPageSlug = null
    }

    val showBackToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }
    val headerElevated by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20 }
    }

    val jumpTo: (Int) -> Unit = { idx ->
        menuExpanded = false
        activeCustomPageSlug = null
        coroutineScope.launch { listState.animateScrollToItem(idx) }
    }

    val handleLinkOrHref: (String) -> Unit = { rawHref ->
        val href = rawHref.trim()
        when {
            href.startsWith("#portal=", ignoreCase = true) -> {
                val key = href.substringAfter("=", "").trim()
                val targetNav = NavView.entries.firstOrNull { it.key == key } ?: NavView.DASHBOARD
                if (loggedInProfile != null) onOpenDesignerPortal(targetNav) else onOpenLogin()
            }
            href.startsWith("#page/", ignoreCase = true) -> {
                activeCustomPageSlug = CustomPagesLogic.sanitizeSlug(href.removePrefix("#page/"))
            }
            href.isNotBlank() -> {
                runCatching {
                    val uri = Uri.parse(if (href.startsWith("http", true)) href else "https://$href")
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                }
            }
        }
    }

    val openCustomPage: (CustomPageRecord) -> Unit = { page ->
        menuExpanded = false
        when (val action = CustomPagesLogic.resolveCustomPageAction(page)) {
            is CustomPageAction.OpenPage -> activeCustomPageSlug = action.page.slug
            is CustomPageAction.RedirectCustomSlug -> activeCustomPageSlug = action.slug
            is CustomPageAction.RedirectPortal -> {
                val targetNav = NavView.entries.firstOrNull { it.key == action.viewKey } ?: NavView.DASHBOARD
                if (loggedInProfile != null) onOpenDesignerPortal(targetNav) else onOpenLogin()
            }
            is CustomPageAction.RedirectExternal -> handleLinkOrHref(action.url)
        }
    }

    val navLinks = listOf(
        "Home" to 0,
        "About School" to 3,
        "Facilities" to 4,
        "Academics" to 5,
        "Gallery" to 6,
        "Notice Board" to 7,
        "Admission Inquiry" to 8,
        "Verify TC" to 9,
        "Downloads" to 11,
        "Toppers & Alumni" to 12,
        "Contact" to 13,
    )

    val allGalleryPhotos = remember(gallery) { gallery.ifEmpty { SchoolConstants.GALLERY_MOMENTS_FALLBACK } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header matching PublicSchoolWebsite.tsx
            Surface(
                color = cs.surface,
                tonalElevation = if (headerElevated) 3.dp else 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Column {
                    ScrollProgressBar(listState = listState)
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = if (headerElevated) 0.7f else 0.25f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { jumpTo(0) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            RotatingCrestRing(size = 42.dp)
                            Column {
                                Text(
                                    cmsOverrides["site.portal_name"]?.ifBlank { null } ?: SchoolConstants.PORTAL_NAME,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                )
                                Text(
                                    cmsOverrides["site.school_name"]?.ifBlank { null } ?: SchoolConstants.SCHOOL_NAME,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleDarkMode,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, ext.cardBorder, RoundedCornerShape(12.dp))
                                .testTag("public_theme_toggle"),
                        ) {
                            Icon(
                                if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Toggle theme",
                                tint = if (isDarkMode) ext.saffron else ext.deepIndigo,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        if (isDesignerLoggedIn) {
                            Surface(
                                onClick = onToggleDesignerToolbar,
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (designerToolbarOpen) {
                                            Brush.horizontalGradient(listOf(ext.saffron, ext.saffronGold))
                                        } else {
                                            Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd))
                                        }
                                    )
                                    .shimmerSheen(maxAlpha = 0.16f, durationMillis = 3200)
                                    .minimumInteractiveComponentSize()
                                    .testTag("navbar_designer_studio_toggle"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        "🎨 Designer Studio",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (designerToolbarOpen) ext.heroStart else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                        } else {
                            // Gradient Portal Login Button matching PublicSchoolWebsite.tsx
                            Surface(
                                onClick = onOpenLogin,
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.horizontalGradient(listOf(ext.heroStart, cs.primary, ext.saffron)))
                                    .shimmerSheen(maxAlpha = 0.18f, durationMillis = 3200)
                                    .minimumInteractiveComponentSize()
                                    .testTag("public_portal_login_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text("Portal Login", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        IconButton(
                            onClick = { menuExpanded = !menuExpanded },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, ext.cardBorder, RoundedCornerShape(12.dp))
                                .testTag("public_nav_menu_button"),
                        ) {
                            Icon(
                                if (menuExpanded) Icons.Default.Close else Icons.Default.Menu,
                                contentDescription = "Toggle navigation menu",
                            )
                        }
                    }

                    // Collapsible 2-column navigation menu matching mobile nav in PublicSchoolWebsite.tsx
                    AnimatedVisibility(
                        visible = menuExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cs.surface)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            navLinks.chunked(3).forEach { row ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { (label, idx) ->
                                        Surface(
                                            onClick = { jumpTo(idx) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = ext.subtleSurface,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            if (publishedNavbarPages.isNotEmpty()) {
                                HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 4.dp))
                                Text("Custom Pages", style = MaterialTheme.typography.labelSmall, color = ext.mutedText, fontWeight = FontWeight.Bold)
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    publishedNavbarPages.forEach { pg ->
                                        AssistChip(
                                            onClick = { openCustomPage(pg) },
                                            label = { Text(pg.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (publishedNavbarPages.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ext.subtleSurface)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { activeCustomPageSlug = null },
                                shape = RoundedCornerShape(999.dp),
                                color = if (activeCustomPage == null) ext.deepIndigo else cs.surface,
                                border = BorderStroke(1.dp, ext.cardBorder),
                            ) {
                                Text(
                                    "Home",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeCustomPage == null) Color.White else cs.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            publishedNavbarPages.forEach { pg ->
                                val selected = activeCustomPage?.slug == pg.slug
                                Surface(
                                    onClick = { openCustomPage(pg) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) Color(CustomPagesLogic.parseColorHexOrDefault(pg.accentColorHex)) else cs.surface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                ) {
                                    Text(
                                        pg.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else cs.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.7f))
                    activeFestival?.let { af ->
                        FestivalToranStrip(
                            festivalResult = af,
                            onClick = { showFestivalSwitcher = true },
                        )
                    }
                }
            }

            // Scrollable Website Sections OR Dynamic Custom Page (#page/<slug>)
            if (activeCustomPage != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    PublicCustomPageBody(
                        page = activeCustomPage,
                        cmsOverrides = cmsOverrides,
                        onBackHome = { activeCustomPageSlug = null },
                        onActionLink = handleLinkOrHref,
                    )
                    PublicContactFooterSection(
                        onOpenLogin = onOpenLogin,
                        onJumpSection = jumpTo,
                        onOpenDeveloperInfo = { showAboutDeveloper = true },
                    )
                }
            } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                // 0: Hero Section
                item(key = "hero") {
                    HeroSection(
                        onOpenLogin = onOpenLogin,
                        onOpenInquiry = { jumpTo(8) },
                        cmsOverrides = cmsOverrides,
                    )
                }

                // 1: Dark Slate Marquee Strip (moved right after hero + stat cards just like web!)
                item(key = "statCards") {
                    HeroSpotlightStatsGrid()
                }

                // 2: Marquee Ticker
                item(key = "marquee") {
                    AutoMarqueeStrip(items = SchoolConstants.CAMPUS_HIGHLIGHTS)
                }

                // 3: About School & Principal's Message
                item(key = "about") {
                    AboutPrincipalSection(
                        headlineOverride = cmsOverrides["about.headline"],
                        onVisitClick = { jumpTo(8) },
                    )
                }

                // 4: Bento Facilities Showcase
                item(key = "facilities") {
                    WhyChooseSaraswatiBento()
                }

                // 5: Academic Architecture (Primary, Middle, Senior Secondary)
                item(key = "academics") {
                    PublicAcademicStagesSection(
                        activeStageId = activeStageId,
                        onSelectStage = { activeStageId = it },
                    )
                }

                // 6: Campus Moments Gallery
                item(key = "gallery") {
                    PublicGallerySection(
                        gallery = gallery,
                        onOpenLightbox = { lightboxItem = it },
                    )
                }

                // 7: Public Notice Board
                item(key = "notices") {
                    PublicNoticeBoardSection(notices = notices)
                }

                // 8: Admission Inquiry Form
                item(key = "inquiry") {
                    PublicAdmissionInquirySection(
                        inquiryBusy = inquiryBusy,
                        inquirySuccess = inquirySuccess,
                        onSubmitInquiry = onSubmitInquiry,
                        onClearInquirySuccess = onClearInquirySuccess,
                    )
                }

                // 9: Online TC & Report Card Verification
                item(key = "verify_tc") {
                    PublicTcVerificationSection(
                        tcBusy = tcBusy,
                        tcResult = tcResult,
                        onVerifyTc = onVerifyTc,
                    )
                }
                // 10: Report Card Verification
                item(key = "verify_report_card") {
                    PublicReportCardVerificationSection(
                        busy = reportVerifyBusy,
                        result = reportVerifyResult,
                        onVerify = onVerifyReportCard,
                    )
                }

                // 11: Important Downloads (Public Syllabus, Prospectus, Date Sheets, Circulars)
                item(key = "important_downloads") {
                    PublicImportantDownloadsSection(
                        downloads = importantDownloads,
                        busyDownloadId = busyDownloadId,
                        onDownloadOrOpen = onDownloadOrOpen,
                        onShare = onShareDownload,
                        canManage = ImportantDownloadsEngine.canManageDownloads(loggedInProfile?.role),
                        onOpenManagePortal = { onOpenDesignerPortal(NavView.IMPORTANT_DOWNLOADS) },
                    )
                }

                // 12: Topper Wall of Fame & Alumni Showcase
                item(key = "topper_alumni") {
                    com.example.ui.features.PublicTopperAlumniSection(
                        records = topperAlumni,
                        canManage = ImportantDownloadsEngine.canManageDownloads(loggedInProfile?.role),
                        onOpenManagePortal = { onOpenDesignerPortal(NavView.TOPPER_ALUMNI) },
                    )
                }

                // 13: Dark Slate Contact Footer
                item(key = "footer") {
                    PublicContactFooterSection(
                        onOpenLogin = onOpenLogin,
                        onJumpSection = jumpTo,
                        onOpenDeveloperInfo = { showAboutDeveloper = true },
                    )
                }
            }
            }
        }

        // Back-to-top + Smart Help Desk floating buttons (hidden while Designer toolbar is open to avoid overlap)
        AnimatedVisibility(
            visible = !(isDesignerLoggedIn && designerToolbarOpen),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(
                    visible = showBackToTop && activeCustomPage == null,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                ) {
                    SmallFloatingActionButton(
                        onClick = { jumpTo(0) },
                        containerColor = cs.surface,
                        contentColor = ext.deepIndigo,
                        shape = CircleShape,
                        modifier = Modifier.testTag("public_back_to_top"),
                    ) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                    }
                }
                ExtendedFloatingActionButton(
                    onClick = { showHelpDeskSheet = true },
                    containerColor = ext.heroEnd,
                    contentColor = Color.White,
                    icon = { Icon(activeFestival?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.SupportAgent, contentDescription = null, tint = ext.saffronGold) },
                    text = { Text("Help Desk") },
                    modifier = Modifier.testTag("public_help_desk_fab"),
                )
            }
        }

        // Floating Visual Designer Studio Toolbar when Designer is logged in
        AnimatedVisibility(
            visible = isDesignerLoggedIn && designerToolbarOpen,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingDesignerStudioToolbar(
                cmsOverrides = cmsOverrides,
                activeFestival = activeFestival,
                customPagesCount = customPages.size,
                onSaveCmsOverride = onSaveCmsOverride,
                onSetFestivalMode = onSetFestivalMode,
                onOpenPagesManager = { showPagesManagerSheet = true },
                onOpenFullCmsStudio = { onOpenDesignerPortal(NavView.CMS_STUDIO) },
                onOpenPortalDashboard = { onOpenDesignerPortal(NavView.DASHBOARD) },
                onMinimize = onToggleDesignerToolbar,
                onSignOut = onSignOutDesigner,
            )
        }
    }

    lightboxItem?.let { item ->
        GalleryLightboxDialog(
            item = item,
            onDismiss = { lightboxItem = null },
            allItems = allGalleryPhotos,
            onNavigate = { nextItem -> lightboxItem = nextItem },
        )
    }

    if (showHelpDeskSheet) {
        SmartHelpDeskSheet(
            messages = helpDeskMessages,
            role = loggedInProfile?.role,
            onSend = onSendHelpDesk,
            onDismiss = { showHelpDeskSheet = false },
        )
    }

    if (showPagesManagerSheet && viewModel != null && loggedInProfile != null) {
        ModalBottomSheet(
            onDismissRequest = { showPagesManagerSheet = false },
            containerColor = cs.background,
            modifier = Modifier.fillMaxHeight(0.92f),
        ) {
            Box(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                CustomPagesManagerContent(
                    viewModel = viewModel,
                    profile = loggedInProfile,
                    onPreviewPage = { page ->
                        showPagesManagerSheet = false
                        openCustomPage(page)
                    },
                )
            }
        }
    }

    if (showFestivalSwitcher) {
        QuickFestivalSwitcherDialog(
            currentMode = cmsOverrides["site.festival_theme"] ?: "auto",
            activeFestival = activeFestival,
            canEdit = loggedInProfile?.role == UserRole.DESIGNER || loggedInProfile?.role == UserRole.PRINCIPAL,
            onSelectFestivalMode = onSetFestivalMode,
            onDismiss = { showFestivalSwitcher = false },
        )
    }

    if (showAboutDeveloper) {
        AboutDeveloperDialog(onDismiss = { showAboutDeveloper = false })
    }
}

@Composable
private fun HeroSection(
    onOpenLogin: () -> Unit,
    onOpenInquiry: () -> Unit,
    cmsOverrides: Map<String, String> = emptyMap(),
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val activeFest = LocalActiveFestival.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    if (ext.isDark) listOf(ext.heroStart.copy(alpha = 0.72f), cs.background)
                    else listOf(cs.surface, cs.background, ext.subtleSurface),
                ),
            ),
    ) {
        FestivalAmbientCanvas(
            festivalResult = activeFest,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Motto bar + rotating festival crest
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RotatingCrestRing(size = 44.dp)
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(2.dp)
                        .background(Brush.horizontalGradient(listOf(ext.saffron, ext.saffronGold))),
                )
                Text(
                    text = cmsOverrides["site.motto"]?.ifBlank { null } ?: SchoolConstants.MOTTO,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ext.isDark) ext.saffron else ext.deepIndigo,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Headline matching PublicSchoolWebsite.tsx + live CMS override
            Text(
                text = cmsOverrides["hero.headline"]?.ifBlank { null }
                    ?: "Where timeless Indian sanskar meets smart modern academics.",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 38.sp,
                color = cs.onBackground,
            )

            Text(
                text = cmsOverrides["hero.subtext"]?.ifBlank { null }
                    ?: "Welcome to ${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY} — an institution rooted in character, discipline, and cultural heritage while equipping students from Nursery to Class XII with next-generation digital classrooms and live parent transparency.",
                style = MaterialTheme.typography.bodyLarge,
                color = ext.mutedText,
            )

            // Hero Chips
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroInfoChip(Icons.Default.WorkspacePremium, SchoolConstants.AFFILIATION)
                HeroInfoChip(Icons.Default.QrCode2, "School Code ${SchoolConstants.SCHOOL_CODE}")
                HeroInfoChip(Icons.Default.School, "Nursery to Class XII")
            }

            // Dual CTAs with GPU shimmer sheen + spring press physics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val ctaInteraction = remember { MutableInteractionSource() }
                val ctaScale by rememberSpringPressScale(ctaInteraction, pressedScale = 0.95f)
                val inquiryInteraction = remember { MutableInteractionSource() }
                val inquiryScale by rememberSpringPressScale(inquiryInteraction, pressedScale = 0.95f)

                Button(
                    onClick = onOpenLogin,
                    interactionSource = ctaInteraction,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .graphicsLayer {
                            scaleX = ctaScale
                            scaleY = ctaScale
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(ext.heroEnd, cs.primary)))
                        .shimmerSheen(maxAlpha = 0.16f, durationMillis = 3200)
                        .testTag("hero_portal_login_button"),
                ) {
                    Text("Student / Staff Portal", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }

                OutlinedButton(
                    onClick = onOpenInquiry,
                    interactionSource = inquiryInteraction,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ext.saffron),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ext.saffron.copy(alpha = 0.14f),
                        contentColor = if (ext.isDark) ext.saffron else ext.deepIndigo,
                    ),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(50.dp)
                        .graphicsLayer {
                            scaleX = inquiryScale
                            scaleY = inquiryScale
                        }
                        .testTag("hero_admission_inquiry_button"),
                ) {
                    Text("Admission Inquiry", fontWeight = FontWeight.Bold)
                }
            }

        // Hero Campus Card with floating glass badges
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, ext.cardBorder, RoundedCornerShape(24.dp)),
        ) {
            val heroContext = LocalContext.current
            val heroImgReq = remember(heroContext) {
                ImageRequest.Builder(heroContext)
                    .data(R.drawable.img_campus_hero_1796619703766)
                    .size(960, 540)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = heroImgReq,
                contentDescription = "Saraswati Shishu Vidya Mandir campus courtyard in Musafirkhana, Amethi",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
            )

            // Floating Glass Badges
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FloatingMotionChip(phaseOffset = 0f) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(activeFest?.let { festivalAccentVector(it.festival.motif) } ?: Icons.Default.School, contentDescription = null, tint = ext.saffron, modifier = Modifier.size(14.dp))
                            Text("Smart Digital Academics", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                FloatingMotionChip(phaseOffset = 1.2f) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.52f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ext.emerald, modifier = Modifier.size(14.dp))
                            Text("Safe Campus", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Musafirkhana Campus · Amethi (U.P.)", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.SemiBold)
                        Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Text("Session 2026–27", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
    }
}

@Composable
private fun HeroInfoChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun HeroSpotlightStatsGrid() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val items = remember(cs.primary, ext.deepIndigo, ext.saffron, ext.emerald) {
        listOf(
            Triple("Experienced Faculty", "Dedicated subject mentors for Primary, Middle & Senior classes", Icons.Default.HowToReg to ext.deepIndigo),
            Triple("Smart Digital Academics", "Interactive visual classrooms & SARASWATI smart exam preparation", Icons.Default.School to cs.primary),
            Triple("Holistic Sanskar & Discipline", "Daily morning Vandana, yoga, moral values & respectful conduct", Icons.Default.Favorite to ext.saffron),
            Triple("100% Digital Parent Connect", "Real-time attendance, homework alerts & term report cards", Icons.Default.VerifiedUser to ext.emerald),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (title, detail, iconColor) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(iconColor.second.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(iconColor.first, contentDescription = null, tint = iconColor.second, modifier = Modifier.size(20.dp))
                            }
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(detail, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutPrincipalSection(
    headlineOverride: String? = null,
    onVisitClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            shadowElevation = 0.dp,
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    val pavContext = LocalContext.current
                    val pavReq = remember(pavContext) {
                        ImageRequest.Builder(pavContext)
                            .data(R.drawable.img_cultural_pavilion_1796619705615)
                            .size(960, 480)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = pavReq,
                        contentDescription = "Saraswati Shishu Vidya Mandir cultural pavilion",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))),
                    )
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                        Text("Principal's Desk", style = MaterialTheme.typography.labelSmall, color = ext.saffronGold, fontWeight = FontWeight.Bold)
                        Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(SchoolConstants.CITY, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.FormatQuote, contentDescription = null, tint = ext.saffron, modifier = Modifier.size(28.dp))
                    PublicEyebrow("About School & Principal's Message")
                    Text(
                        headlineOverride?.ifBlank { null } ?: "Building disciplined minds and compassionate citizens for tomorrow.",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "At Saraswati Shishu Vidya Mandir, Musafirkhana, education goes far beyond textbooks and examinations. True learning harmonizes intellectual curiosity with humility, respect for elders, self-discipline, and service to society.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    Text(
                        "While our classrooms preserve the warmth of Bharatiya sanskar and morning Vandana, our academic delivery embraces modern pedagogy—interactive smart boards, well-equipped science and computer laboratories, and our SARASWATI digital platform that keeps every parent informed of daily attendance, homework, and term results.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ext.mutedText,
                    )
                    HorizontalDivider(color = ext.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(SchoolConstants.PRINCIPAL_NAME, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(SchoolConstants.PRINCIPAL_DESIGNATION, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                        }
                        TextButton(onClick = onVisitClick) {
                            Text("Schedule a Visit →", color = cs.primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WhyChooseSaraswatiBento() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ext.subtleSurface)
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PublicEyebrow("Campus Infrastructure & Culture")
        Text("Why Choose Saraswati", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)

        // Photo Bento 1: Smart Classrooms
        FacilityPhotoCard(
            imageRes = R.drawable.img_smart_classroom_1796619705148,
            badge = "Smart Classrooms",
            badgeTone = BadgeTone.INDIGO,
            description = "Audio-visual boards, NCERT concept visualization, and teacher-guided digital learning in clean, well-ventilated rooms.",
        )

        // Photo Bento 2: Computer & Science Labs
        FacilityPhotoCard(
            imageRes = R.drawable.img_science_lab_1796619705178,
            badge = "Computer & Science Labs",
            badgeTone = BadgeTone.EMERALD,
            description = "Dedicated Physics, Chemistry, Biology apparatus and Computer Systems supporting board practicals and modern digital skills.",
        )

        // 3 Value Pillars
        SchoolConstants.SCHOOL_FACILITIES.drop(2).forEach { fac ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ext.saffron.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (fac.id) {
                                "cultural-values" -> Icons.Default.Spa
                                "digital-tracking" -> Icons.Default.TabletAndroid
                                else -> Icons.Default.VerifiedUser
                            },
                            contentDescription = null,
                            tint = ext.saffron,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fac.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = cs.primary, fontWeight = FontWeight.Bold)
                        Text(fac.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(fac.description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
            }
        }
    }
}

@Composable
private fun FacilityPhotoCard(
    imageRes: Int,
    badge: String,
    badgeTone: BadgeTone,
    description: String,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                val facContext = LocalContext.current
                val facReq = remember(facContext, imageRes) {
                    ImageRequest.Builder(facContext)
                        .data(imageRes)
                        .size(840, 400)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = facReq,
                    contentDescription = badge,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBadge(badge, badgeTone)
                Text(description, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
            }
        }
    }
}
