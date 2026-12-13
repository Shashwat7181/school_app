/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SupabaseConfig
import com.example.model.SchoolConstants
import com.example.ui.components.RotatingCrestRing
import com.example.ui.theme.*

@Composable
fun LoginScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onBackToWebsite: () -> Unit,
    isDarkMode: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val infinite = rememberInfiniteTransition(label = "loginAurora")
    val orbShift by infinite.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbShift",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val isWide = maxWidth >= 820.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Bar matching LoginView.tsx: Back to Home + Theme toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBackToWebsite,
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("login_back_home_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Home", modifier = Modifier.size(16.dp))
                        Text("Home", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    onClick = onToggleDarkMode,
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("login_theme_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = "Toggle theme",
                            modifier = Modifier.size(16.dp),
                            tint = if (isDarkMode) SaffronBright else IndigoDeep,
                        )
                        Text(if (isDarkMode) "Light Mode" else "Dark Mode", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp).align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    BrandShowcasePanel(
                        orbShift = orbShift,
                        modifier = Modifier.weight(1.05f),
                    )
                    AuthCardPanel(
                        email = email,
                        onEmailChange = { email = it; onClearError() },
                        password = password,
                        onPasswordChange = { password = it; onClearError() },
                        showPassword = showPassword,
                        onToggleShowPassword = { showPassword = !showPassword },
                        isBusy = isBusy,
                        errorMessage = errorMessage,
                        onSubmit = { onSignIn(email, password) },
                        modifier = Modifier.weight(0.95f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).align(Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    AuthCardPanel(
                        email = email,
                        onEmailChange = { email = it; onClearError() },
                        password = password,
                        onPasswordChange = { password = it; onClearError() },
                        showPassword = showPassword,
                        onToggleShowPassword = { showPassword = !showPassword },
                        isBusy = isBusy,
                        errorMessage = errorMessage,
                        onSubmit = { onSignIn(email, password) },
                    )
                    BrandShowcasePanel(orbShift = orbShift)
                }
            }

            // Institutional & Developer Footer Note
            Column(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "${SchoolConstants.SCHOOL_NAME} · ${SchoolConstants.CITY} · ${SchoolConstants.AFFILIATION}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.mutedText,
                )
                Text(
                    "${SchoolConstants.DEVELOPER_CREDIT} · ${SchoolConstants.APP_VERSION_LABEL}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Translucent Auth Overlay matching LoginView.tsx
        if (isBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = cs.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    tonalElevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = IndigoDeep)
                        Text("Authenticating with ${SchoolConstants.PORTAL_NAME}…", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthCardPanel(
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = 6.dp,
    ) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    SchoolConstants.PORTAL_TAGLINE.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.saffron,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                )
                Text(
                    "Sign in to ${SchoolConstants.PORTAL_NAME}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Use your school-issued email & password to open your Principal, Teacher, or Student workspace.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.mutedText,
                )
            }

            // Institutional Notice Box matching LoginView.tsx
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "School-Issued Access Only",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                        )
                        Text(
                            "Accounts are verified directly through ${SchoolConstants.SCHOOL_NAME} Supabase Authentication. Contact school office for password resets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            if (!SupabaseConfig.isConfigured) {
                var showSecretsGuide by remember { mutableStateOf(false) }
                Surface(
                    onClick = { showSecretsGuide = !showSecretsGuide },
                    shape = RoundedCornerShape(14.dp),
                    color = ext.saffronContainer,
                    border = BorderStroke(1.dp, SaffronBright.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("login_secrets_guide_toggle"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = IndigoDeep, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        "Offline & Demo Mode Active",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoMidnight,
                                    )
                                    Text(
                                        "Use demo@sarswati.com / Demo@1234 or tap for Cloud Setup",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IndigoMidnight.copy(alpha = 0.8f),
                                    )
                                }
                            }
                            Icon(
                                if (showSecretsGuide) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle Cloud Sync Secrets guide",
                                tint = IndigoDeep,
                            )
                        }
                        AnimatedVisibility(visible = showSecretsGuide) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                HorizontalDivider(color = SaffronBright.copy(alpha = 0.4f))
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "Live Supabase Sync Setup:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoMidnight,
                                )
                                Text(
                                    "1. Open the Developer Cloud Secrets panel.\n" +
                                        "2. Add key SUPABASE_ANON_KEY with your project anon key.\n" +
                                        "3. Rebuild the app to enable live cloud sync.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IndigoMidnight.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.errorContainer,
                    border = BorderStroke(1.dp, cs.error),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = cs.error)
                        Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.onErrorContainer)
                    }
                }
            }

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Institutional Email") },
                placeholder = { Text("name@saraswatividyamandir.edu.in") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
            )

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = onToggleShowPassword, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(
                            if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (showPassword) "Hide password" else "Show password",
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
            )

            Button(
                onClick = onSubmit,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(ext.heroStart, ext.heroEnd, cs.primary)))
                    .testTag("login_submit_button"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Login, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Text("Sign In", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun BrandShowcasePanel(
    orbShift: Float,
    modifier: Modifier = Modifier,
) {
    val ext = LocalSaraswatiColors.current
    val cs = MaterialTheme.colorScheme
    val activeFest = LocalActiveFestival.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd, cs.primary)))
                .padding(22.dp),
        ) {
            com.example.ui.components.FestivalAmbientCanvas(
                festivalResult = activeFest,
                modifier = Modifier.matchParentSize(),
            )
            // Subtle floating aurora highlight
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.TopEnd)
                    .graphicsLayer { translationX = orbShift; translationY = -orbShift * 0.6f }
                    .clip(CircleShape)
                    .background(ext.saffron.copy(alpha = 0.16f)),
            )

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RotatingCrestRing(size = 50.dp, ringColor = ext.saffronGold)
                    Column {
                        Text(
                            SchoolConstants.PORTAL_NAME,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            activeFest?.let { "${it.festival.badgeEmoji} ${it.festival.hindiTitle}" } ?: SchoolConstants.PORTAL_TAGLINE,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.saffronGold,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    Text(
                        "Academic Session 2026–27",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Text(
                    "One unified academic workspace for leadership, faculty, and families.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    "“${SchoolConstants.MOTTO}”",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = Color.White.copy(alpha = 0.88f),
                )

                // Campus Photo Card matching LoginView.tsx
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_campus_hero_1796619703766),
                        contentDescription = SchoolConstants.SCHOOL_NAME,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)))),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column {
                            Text(
                                SchoolConstants.SCHOOL_NAME,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                SchoolConstants.CITY,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SaffronBright,
                        ) {
                            Text(
                                "Code ${SchoolConstants.SCHOOL_CODE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoMidnight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BiometricGateScreen(
    profile: com.example.model.RoleProfile,
    onUnlockClick: () -> Unit,
    onSignOut: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalSaraswatiColors.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ext.heroStart, cs.background)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, ext.cardBorder),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                RotatingCrestRing(size = 64.dp, ringColor = ext.saffron)
                Text("Biometric Security Lock", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Signed in as ${profile.userName} (${profile.shortLabel})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.mutedText,
                )
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.deepIndigo),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("biometric_unlock_button"),
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Unlock SARASWATI Portal")
                }
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Text("Sign Out & Switch Account", color = cs.error)
                }
            }
        }
    }
}
