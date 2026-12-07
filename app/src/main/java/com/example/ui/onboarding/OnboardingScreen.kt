package com.example.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SchoolConstants
import com.example.ui.components.SaraswatiCrestImage
import com.example.ui.theme.CrestBackdrop
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoMidnight
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronBright
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val imageRes: Int,
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
) {
    val slides = listOf(
        OnboardingSlide(
            title = "Welcome to SARASWATI",
            subtitle = "${SchoolConstants.SCHOOL_NAME}, ${SchoolConstants.CITY}. Explore our live campus showcase, online admissions, and 24×7 TC verification.",
            badge = SchoolConstants.MOTTO,
            icon = Icons.Default.School,
            imageRes = R.drawable.img_campus_hero_1796619703766,
        ),
        OnboardingSlide(
            title = "Live Cloud Sync & Offline Cache",
            subtitle = "Real-time synchronization with Supabase across Principal, Acharya, and Student/Parent portals — with automatic offline Room caching when connectivity dips.",
            badge = "Supabase + Offline Queue",
            icon = Icons.Default.CloudSync,
            imageRes = R.drawable.img_smart_classroom_1796619705148,
        ),
        OnboardingSlide(
            title = "Biometric Lock & Instant Exports",
            subtitle = "Secure school data with Fingerprint / Face unlock, Dark Mode for late-night study, and 1-tap CBSE Report Card & Fee Receipt PDF/CSV exports.",
            badge = "Security & Productivity",
            icon = Icons.Default.Fingerprint,
            imageRes = R.drawable.img_science_lab_1796619705178,
        ),
    )

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SaraswatiCrestImage(
                        contentDescription = SchoolConstants.SCHOOL_NAME,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CrestBackdrop),
                    )
                    Column {
                        Text("SARASWATI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Text(SchoolConstants.SHORT_NAME, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                    }
                }
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_skip_button"),
                ) {
                    Text("Skip")
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .height(270.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    ) {
                        Image(
                            painter = painterResource(slide.imageRes),
                            contentDescription = slide.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, IndigoMidnight.copy(alpha = 0.85f))
                                    )
                                ),
                        )
                        Surface(
                            color = SaffronBright,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(slide.icon, contentDescription = null, tint = IndigoMidnight, modifier = Modifier.size(16.dp))
                                Text(
                                    slide.badge,
                                    color = IndigoMidnight,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        color = cs.onBackground,
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = slide.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = ext.mutedText,
                        modifier = Modifier.widthIn(max = 480.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(slides.size) { index ->
                        val selected = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (selected) 28.dp else 9.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "dotWidth",
                        )
                        val color by animateColorAsState(
                            targetValue = if (selected) IndigoDeep else ext.cardBorder,
                            label = "dotColor",
                        )
                        Box(
                            modifier = Modifier
                                .height(9.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color),
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < slides.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onFinish()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("onboarding_next_button"),
                ) {
                    Text(if (pagerState.currentPage < slides.lastIndex) "Next" else "Enter Campus")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
