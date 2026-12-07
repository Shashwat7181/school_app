package com.example.ui.publicsite

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun PublicSchoolScreen(
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenLogin: () -> Unit,
    gallery: List<EventGalleryRecord>,
    notices: List<NoticeItem>,
    inquiryBusy: Boolean,
    inquirySuccess: AdmissionInquiryRecord?,
    onSubmitInquiry: (String, String, String, String, String) -> Unit,
    onClearInquirySuccess: () -> Unit,
    tcBusy: Boolean,
    tcResult: PublicTcVerificationResult?,
    onVerifyTc: (String) -> Unit,
    aiMessages: List<ChatMessage>,
    onSendAi: (String) -> Unit,
    cmsOverrides: Map<String, String> = emptyMap(),
    activeFestival: FestivalDetectionResult? = null,
    reportVerifyBusy: Boolean = false,
    reportVerifyResult: PublicReportCardVerificationResult? = null,
    onVerifyReportCard: (String, String, String) -> Unit = { _, _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var activeStageId by remember { mutableStateOf("primary") }
    var menuExpanded by remember { mutableStateOf(false) }
    var lightboxItem by remember { mutableStateOf<EventGalleryRecord?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    val showBackToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }
    val headerElevated by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20 }
    }

    val jumpTo: (Int) -> Unit = { idx ->
        menuExpanded = false
        coroutineScope.launch { listState.animateScrollToItem(idx) }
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
        "Contact" to 10,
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
                color = cs.surface.copy(alpha = 0.96f),
                tonalElevation = if (headerElevated) 6.dp else 1.dp,
                shadowElevation = if (headerElevated) 6.dp else 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                Column {
                    ScrollProgressBar(listState = listState)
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
                            RotatingCrestRing(size = 42.dp, ringColor = SaffronBright)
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
                                tint = if (isDarkMode) SaffronBright else IndigoDeep,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        // Gradient Portal Login Button matching PublicSchoolWebsite.tsx
                        Surface(
                            onClick = onOpenLogin,
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(IndigoDeep, IndigoPrimary, SaffronBright)))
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
                        }
                    }
                    HorizontalDivider(color = ext.cardBorder.copy(alpha = 0.7f))
                    activeFestival?.let { af ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(Color(af.festival.accentStartHex), Color(af.festival.accentEndHex))))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "${af.festival.badgeEmoji} ${af.festival.hindiTitle} — ${af.festival.greeting}",
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Scrollable Website Sections matching PublicSchoolWebsite.tsx top-to-bottom order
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
                    AboutPrincipalSection(onVisitClick = { jumpTo(8) })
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
                item(key = "verify_report_card") {
                    PublicReportCardVerificationSection(
                        busy = reportVerifyBusy,
                        result = reportVerifyResult,
                        onVerify = onVerifyReportCard,
                    )
                }

                // 10: Dark Slate Contact Footer
                item(key = "footer") {
                    PublicContactFooterSection(
                        onOpenLogin = onOpenLogin,
                        onJumpSection = jumpTo,
                    )
                }
            }
        }

        // Back-to-top + AI Sahayak floating buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = showBackToTop,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                SmallFloatingActionButton(
                    onClick = { jumpTo(0) },
                    containerColor = cs.surface,
                    contentColor = IndigoDeep,
                    shape = CircleShape,
                    modifier = Modifier.testTag("public_back_to_top"),
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Back to top")
                }
            }
            ExtendedFloatingActionButton(
                onClick = { showAiSheet = true },
                containerColor = IndigoDeep,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SaffronBright) },
                text = { Text("AI Sahayak") },
                modifier = Modifier.testTag("public_ai_sahayak_fab"),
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

    if (showAiSheet) {
        AiSahayakSheet(
            messages = aiMessages,
            role = null,
            onSend = onSendAi,
            onDismiss = { showAiSheet = false },
        )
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    if (ext.isDark) listOf(Color(0xFF0B1120), cs.background)
                    else listOf(Color.White, Color(0xFFF8FAFC), Color(0xFFF1F5F9)),
                ),
            )
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Motto bar
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SaraswatiCrestImage(
                contentDescription = "Official Saraswati Crest",
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(CrestBackdrop)
                    .border(1.2.dp, SaffronBright.copy(alpha = 0.7f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(2.dp)
                    .background(Brush.horizontalGradient(listOf(SaffronBright, SaffronGold))),
            )
            Text(
                text = cmsOverrides["site.motto"]?.ifBlank { null } ?: SchoolConstants.MOTTO,
                style = MaterialTheme.typography.labelMedium,
                color = if (ext.isDark) SaffronBright else Color(0xFFB45309),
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

        // Dual CTAs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onOpenLogin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                modifier = Modifier
                    .weight(1.25f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(IndigoDeep, IndigoPrimary)))
                    .testTag("hero_portal_login_button"),
            ) {
                Text("Student / Staff Portal", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }

            OutlinedButton(
                onClick = onOpenInquiry,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SaffronBright),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SaffronBright.copy(alpha = 0.12f),
                    contentColor = if (ext.isDark) SaffronBright else Color(0xFF92400E),
                ),
                modifier = Modifier
                    .weight(0.95f)
                    .height(50.dp)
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
            Image(
                painter = painterResource(R.drawable.img_campus_hero_1796619703766),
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
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SaffronBright, modifier = Modifier.size(14.dp))
                            Text("AI-Enabled Academics", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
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
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(14.dp))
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
                    Text("Musafirkhana Campus · Amethi (U.P.)", style = MaterialTheme.typography.labelSmall, color = SaffronBright, fontWeight = FontWeight.SemiBold)
                    Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text("Session 2026–27", style = MaterialTheme.typography.labelSmall.merge(MonoDataStyle), color = Color.White.copy(alpha = 0.85f))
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
            Icon(icon, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun HeroSpotlightStatsGrid() {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current
    val items = listOf(
        Triple("Experienced Faculty", "Dedicated subject mentors for Primary, Middle & Senior classes", Icons.Default.HowToReg to IndigoDeep),
        Triple("Smart AI-Enabled Academics", "Interactive visual classrooms & SARASWATI AI exam preparation", Icons.Default.AutoAwesome to IndigoPrimary),
        Triple("Holistic Sanskar & Discipline", "Daily morning Vandana, yoga, moral values & respectful conduct", Icons.Default.Favorite to SaffronBright),
        Triple("100% Digital Parent Connect", "Real-time attendance, homework alerts & term report cards", Icons.Default.VerifiedUser to EmeraldAccent),
    )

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
private fun AboutPrincipalSection(onVisitClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            shadowElevation = 3.dp,
        ) {
            Column {
                Box(modifier = Modifier.fillMaxWidth().height(210.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_cultural_pavilion_1796619705615),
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
                        Text("Principal's Desk", style = MaterialTheme.typography.labelSmall, color = SaffronBright, fontWeight = FontWeight.Bold)
                        Text(SchoolConstants.SCHOOL_NAME, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Text(SchoolConstants.CITY, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                }
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.FormatQuote, contentDescription = null, tint = SaffronBright, modifier = Modifier.size(28.dp))
                    PublicEyebrow("About School & Principal's Message")
                    Text(
                        "Building disciplined minds and compassionate citizens for tomorrow.",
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
                            Text("Schedule a Visit →", color = IndigoPrimary, fontWeight = FontWeight.Bold)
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
                            .background(SaffronBright.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            when (fac.id) {
                                "cultural-values" -> Icons.Default.Spa
                                "digital-tracking" -> Icons.Default.TabletAndroid
                                else -> Icons.Default.VerifiedUser
                            },
                            contentDescription = null,
                            tint = SaffronBright,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fac.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = IndigoPrimary, fontWeight = FontWeight.Bold)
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
                Image(
                    painter = painterResource(imageRes),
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
