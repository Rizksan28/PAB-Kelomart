package com.kelomart.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.ui.AdminShell
import com.kelomart.app.ui.CustomerShell
import com.kelomart.app.ui.GuestShell
import com.kelomart.app.ui.auth.AuthViewModel
import com.kelomart.app.ui.auth.FillProfileScreen
import com.kelomart.app.ui.auth.LoginScreen
import com.kelomart.app.ui.auth.PinSetupScreen
import com.kelomart.app.ui.auth.RegisterScreen
import com.kelomart.app.ui.auth.WelcomeAuthScreen
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.onboarding.KeloSplashScreen
import com.kelomart.app.ui.onboarding.OnboardingScreen
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloTheme
import com.kelomart.app.ui.theme.LocalReducedMotion

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        setContent {
            KeloTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot()
                }
            }
        }
    }
}

private enum class GuestScreenStep {
    LANDING, WELCOME, LOGIN, REGISTER
}

@Composable
private fun AppRoot() {
    val app = LocalContext.current.applicationContext as KeloApp
    val user by app.session.user.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    var splashDone by rememberSaveable { mutableStateOf(false) }
    var onboardingSeen by remember { mutableStateOf(app.session.onboardingSeen) }
    var guestStep by rememberSaveable { mutableStateOf(GuestScreenStep.LANDING) }

    LaunchedEffect(user?.id) {
        if (user != null) {
            app.repo.refreshMe()
        } else {
            guestStep = GuestScreenStep.LANDING
        }
    }

    BackHandler(enabled = splashDone && onboardingSeen && user == null && guestStep != GuestScreenStep.LANDING) {
        guestStep = when (guestStep) {
            GuestScreenStep.LOGIN, GuestScreenStep.REGISTER -> GuestScreenStep.WELCOME
            GuestScreenStep.WELCOME -> GuestScreenStep.LANDING
            GuestScreenStep.LANDING -> GuestScreenStep.LANDING
        }
    }

    val stageKey = when {
        !splashDone -> "splash"
        !onboardingSeen -> "onboarding"
        user == null -> "guest-${guestStep.name}"
        !user!!.profileComplete -> "setup-profile-${user!!.id}"
        !user!!.hasPin -> "setup-pin-${user!!.id}"
        user!!.isAdmin -> "admin-${user!!.id}"
        else -> "customer-${user!!.id}"
    }

    AnimatedContent(
        targetState = stageKey,
        transitionSpec = {
            if (reducedMotion) fadeIn(tween(1)) togetherWith fadeOut(tween(1))
            else fadeIn(KeloMotion.screenTween(260)) togetherWith fadeOut(KeloMotion.screenTween(200))
        },
        label = "appRootStage"
    ) { stage ->
        val u = user
        when {
            stage == "splash" -> KeloSplashScreen(onFinished = { splashDone = true })
            stage == "onboarding" -> OnboardingScreen(onDone = {
                app.session.onboardingSeen = true
                onboardingSeen = true
            })
            u == null -> when (guestStep) {
                GuestScreenStep.LANDING -> GuestShell(
                    onGoAuth = { guestStep = GuestScreenStep.WELCOME }
                )
                GuestScreenStep.WELCOME -> WelcomeAuthScreen(
                    onGoLogin = { guestStep = GuestScreenStep.LOGIN },
                    onGoRegister = { guestStep = GuestScreenStep.REGISTER },
                    onBack = { guestStep = GuestScreenStep.LANDING }
                )
                GuestScreenStep.LOGIN -> LoginScreen(
                    onBack = { guestStep = GuestScreenStep.WELCOME },
                    onGoRegister = { guestStep = GuestScreenStep.REGISTER }
                )
                GuestScreenStep.REGISTER -> RegisterScreen(
                    onBack = { guestStep = GuestScreenStep.WELCOME },
                    onGoLogin = { guestStep = GuestScreenStep.LOGIN }
                )
            }
            !u.profileComplete -> {
                val authVm = appViewModel("logout-${u.id}") { AuthViewModel(it.repo) }
                FillProfileScreen(
                    user = u,
                    isEditMode = false,
                    onLogout = { authVm.logout() }
                )
            }
            !u.hasPin -> {
                val authVm = appViewModel("logout-${u.id}") { AuthViewModel(it.repo) }
                PinSetupScreen(
                    user = u,
                    isChangeMode = false,
                    onLogout = { authVm.logout() }
                )
            }
            u.isAdmin -> key(u.id) { AdminShell(u) }
            else -> key(u.id) { CustomerShell(u) }
        }
    }
}
