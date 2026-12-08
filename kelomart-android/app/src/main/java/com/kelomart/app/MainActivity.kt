package com.kelomart.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.ui.AdminShell
import com.kelomart.app.ui.CustomerShell
import com.kelomart.app.ui.auth.LoginScreen
import com.kelomart.app.ui.auth.RegisterScreen
import com.kelomart.app.ui.theme.KeloTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeloTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { AppRoot() }
            }
        }
    }
}

/** Pilih tampilan berdasarkan sesi: belum login, admin, atau customer. */
@Composable
private fun AppRoot() {
    val app = LocalContext.current.applicationContext as KeloApp
    val user by app.session.user.collectAsStateWithLifecycle()
    var showRegister by rememberSaveable { mutableStateOf(false) }

    val u = user
    when {
        u == null -> {
            if (showRegister) RegisterScreen(onBack = { showRegister = false })
            else LoginScreen(onGoRegister = { showRegister = true })
        }
        u.isAdmin -> key(u.id) { AdminShell(u) }
        else -> key(u.id) { CustomerShell(u) }
    }
}
