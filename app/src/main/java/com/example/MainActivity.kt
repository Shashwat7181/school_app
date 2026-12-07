package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.auth.BiometricGateScreen
import com.example.ui.auth.LoginScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.portals.AppShell
import com.example.ui.publicsite.PublicSchoolScreen
import com.example.ui.theme.LocalCrestLogoUrl
import com.example.ui.theme.LocalSaraswatiColors
import com.example.ui.theme.SaraswatiTheme
import com.example.utils.BiometricHelper
import kotlinx.coroutines.delay

private enum class RootRoute {
    ONBOARDING,
    PUBLIC_SITE,
    LOGIN,
    BIOMETRIC_GATE,
    PORTAL,
}

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
            val onboardingInitialized by viewModel.onboardingInitialized.collectAsStateWithLifecycle()
            val showOnboarding by viewModel.showOnboarding.collectAsStateWithLifecycle()
            val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
            val biometricLocked by viewModel.biometricLocked.collectAsStateWithLifecycle()
            val crestLogoUrl by viewModel.crestLogoUrl.collectAsStateWithLifecycle()
            val toast by viewModel.toast.collectAsStateWithLifecycle()

            var wantsLoginScreen by remember { mutableStateOf(false) }

            val activeRoute = when {
                !onboardingInitialized -> RootRoute.PUBLIC_SITE
                showOnboarding -> RootRoute.ONBOARDING
                currentProfile != null && biometricLocked -> RootRoute.BIOMETRIC_GATE
                currentProfile != null -> RootRoute.PORTAL
                wantsLoginScreen -> RootRoute.LOGIN
                else -> RootRoute.PUBLIC_SITE
            }

            BackHandler(enabled = activeRoute == RootRoute.LOGIN) {
                wantsLoginScreen = false
            }

            LaunchedEffect(toast?.id) {
                if (toast != null) {
                    delay(3200)
                    viewModel.dismissToast()
                }
            }

            CompositionLocalProvider(LocalCrestLogoUrl provides crestLogoUrl) {
                SaraswatiTheme(darkTheme = isDarkMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = activeRoute,
                        transitionSpec = {
                            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 24 })
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "rootNavigation",
                    ) { route ->
                        when (route) {
                            RootRoute.ONBOARDING -> {
                                OnboardingScreen(
                                    onFinish = { viewModel.completeOnboarding() },
                                )
                            }

                            RootRoute.PUBLIC_SITE -> {
                                val gallery by viewModel.publicGallery.collectAsStateWithLifecycle()
                                val notices by viewModel.publicNotices.collectAsStateWithLifecycle()
                                val inquiryBusy by viewModel.inquiryBusy.collectAsStateWithLifecycle()
                                val inquirySuccess by viewModel.inquirySuccess.collectAsStateWithLifecycle()
                                val tcBusy by viewModel.tcBusy.collectAsStateWithLifecycle()
                                val tcResult by viewModel.tcResult.collectAsStateWithLifecycle()
                                val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
                                val cmsOverrides by viewModel.cmsOverrides.collectAsStateWithLifecycle()
                                val activeFestival by viewModel.activeFestival.collectAsStateWithLifecycle()
                                val reportVerifyBusy by viewModel.reportVerifyBusy.collectAsStateWithLifecycle()
                                val reportVerifyResult by viewModel.reportVerifyResult.collectAsStateWithLifecycle()

                                PublicSchoolScreen(
                                    isDarkMode = isDarkMode,
                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                    onOpenLogin = { wantsLoginScreen = true },
                                    gallery = gallery,
                                    notices = notices,
                                    inquiryBusy = inquiryBusy,
                                    inquirySuccess = inquirySuccess,
                                    onSubmitInquiry = viewModel::submitInquiry,
                                    onClearInquirySuccess = viewModel::clearInquirySuccess,
                                    tcBusy = tcBusy,
                                    tcResult = tcResult,
                                    onVerifyTc = viewModel::verifyTc,
                                    aiMessages = aiMessages,
                                    onSendAi = viewModel::sendAiMessage,
                                    cmsOverrides = cmsOverrides,
                                    activeFestival = activeFestival,
                                    reportVerifyBusy = reportVerifyBusy,
                                    reportVerifyResult = reportVerifyResult,
                                    onVerifyReportCard = viewModel::verifyPublicReportCard,
                                )
                            }

                            RootRoute.LOGIN -> {
                                val loginBusy by viewModel.loginBusy.collectAsStateWithLifecycle()
                                val loginError by viewModel.loginError.collectAsStateWithLifecycle()

                                LoginScreen(
                                    isBusy = loginBusy,
                                    errorMessage = loginError,
                                    onClearError = viewModel::clearLoginError,
                                    onSignIn = { email, password ->
                                        viewModel.signIn(email, password) {
                                            wantsLoginScreen = false
                                        }
                                    },
                                    onBackToWebsite = { wantsLoginScreen = false },
                                    isDarkMode = isDarkMode,
                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                )
                            }

                            RootRoute.BIOMETRIC_GATE -> {
                                val profile = currentProfile
                                if (profile != null) {
                                    BiometricGateScreen(
                                        profile = profile,
                                        onUnlockClick = {
                                            if (BiometricHelper.canAuthenticate(this@MainActivity)) {
                                                BiometricHelper.authenticate(
                                                    activity = this@MainActivity,
                                                    onSuccess = { viewModel.unlockBiometric() },
                                                    onError = { msg ->
                                                        viewModel.notifyUser("Biometric Required", msg, isError = true)
                                                    },
                                                )
                                            } else {
                                                viewModel.unlockBiometric()
                                            }
                                        },
                                        onSignOut = {
                                            viewModel.signOut { wantsLoginScreen = false }
                                        },
                                    )
                                }
                            }

                            RootRoute.PORTAL -> {
                                val profile = currentProfile
                                if (profile != null) {
                                    AppShell(
                                        viewModel = viewModel,
                                        profile = profile,
                                        onSignedOut = { wantsLoginScreen = false },
                                    )
                                }
                            }
                        }
                    }

                    // Global Toast Banner respecting status bars
                    AnimatedVisibility(
                        visible = toast != null,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        toast?.let { t ->
                            val cs = MaterialTheme.colorScheme
                            val ext = LocalSaraswatiColors.current
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (t.isError) cs.errorContainer else cs.surface,
                                border = BorderStroke(1.dp, if (t.isError) cs.error else ext.emerald),
                                shadowElevation = 6.dp,
                                modifier = Modifier.widthIn(max = 460.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (t.isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (t.isError) cs.error else ext.emerald,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall)
                                        if (t.message.isNotBlank()) {
                                            Text(t.message, style = MaterialTheme.typography.bodySmall, color = ext.mutedText)
                                        }
                                    }
                                    IconButton(onClick = viewModel::dismissToast, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = ext.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
