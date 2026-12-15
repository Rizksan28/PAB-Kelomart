package com.kelomart.app.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.R
import com.kelomart.app.data.User
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace

@Composable
fun WelcomeAuthScreen(
    onGoLogin: () -> Unit,
    onGoRegister: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val vm = appViewModel { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) { vm.reset() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .navigationBarsPadding()
    ) {
        if (onBack != null) {
            KeloTopBar(title = "", onBack = onBack)
        } else {
            Spacer(Modifier.statusBarsPadding())
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Lg, vertical = KeloSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        Spacer(Modifier.weight(1f))
        Image(
            painter = painterResource(id = R.drawable.kelomart_logo),
            contentDescription = "KeloMart",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(120.dp)
                .clip(RoundedCornerShape(26.dp))
        )
        Spacer(Modifier.height(20.dp))
        Text(
            text = "Mari Masuk",
            style = MaterialTheme.typography.displaySmall,
            color = KeloColors.Ink,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Belanja kebutuhan harian dari warung kelontong langganan dengan cepat dan rapi.",
            style = MaterialTheme.typography.bodyLarge,
            color = KeloColors.Ink50,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))

        GoogleButton(
            loading = state.loading,
            onClick = { vm.signInWithGoogle(context) }
        )

        AuthErrorBanner(state.error)

        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(Modifier.weight(1f), color = KeloColors.Lavender)
            Text(
                text = "  atau  ",
                style = MaterialTheme.typography.bodySmall,
                color = KeloColors.Ink50
            )
            HorizontalDivider(Modifier.weight(1f), color = KeloColors.Lavender)
        }
        Spacer(Modifier.height(20.dp))

        KeloButton(
            text = "Masuk dengan Email",
            onClick = onGoLogin,
            variant = KeloButtonVariant.Primary,
            enabled = !state.loading,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Belum punya akun?", color = KeloColors.Ink50, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onGoRegister) {
                Text("Daftar sekarang", color = KeloColors.Red600, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun LoginScreen(onBack: () -> Unit, onGoRegister: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailBlurErr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.reset() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .navigationBarsPadding()
            .imePadding()
    ) {
        KeloTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Masuk ke Akun",
                style = MaterialTheme.typography.headlineMedium,
                color = KeloColors.Ink,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Masukkan email dan password KeloMart Anda.",
                style = MaterialTheme.typography.bodyMedium,
                color = KeloColors.Ink50,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))

            KeloTextField(
                value = email,
                onValueChange = { email = it; emailBlurErr = null },
                label = "Email",
                placeholder = "nama@contoh.com",
                leadingIcon = Icons.Filled.Email,
                error = state.fieldErrors["email"] ?: emailBlurErr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                onBlur = {
                    if (email.isNotBlank() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) {
                        emailBlurErr = "Format email tidak valid"
                    }
                }
            )
            Spacer(Modifier.height(14.dp))
            KeloTextField(
                value = password,
                onValueChange = { password = it },
                label = "Password",
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                error = state.fieldErrors["password"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            AuthErrorBanner(state.error)
            Spacer(Modifier.height(22.dp))

            KeloButton(
                text = "Masuk",
                onClick = { vm.login(email, password) },
                loading = state.loading,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = KeloColors.Lavender)
                Text("  atau  ", style = MaterialTheme.typography.bodySmall, color = KeloColors.Ink50)
                HorizontalDivider(Modifier.weight(1f), color = KeloColors.Lavender)
            }
            Spacer(Modifier.height(18.dp))

            GoogleButton(loading = state.loading, onClick = { vm.signInWithGoogle(context) })

            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Belum punya akun?", color = KeloColors.Ink50, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onGoRegister) {
                    Text("Daftar", color = KeloColors.Red600, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun RegisterScreen(onBack: () -> Unit, onGoLogin: () -> Unit) {
    val vm = appViewModel { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var nameErr by remember { mutableStateOf<String?>(null) }
    var emailErr by remember { mutableStateOf<String?>(null) }
    var pwdErr by remember { mutableStateOf<String?>(null) }
    var confErr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.reset() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .navigationBarsPadding()
            .imePadding()
    ) {
        KeloTopBar(title = "", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Buat Akun Baru",
                style = MaterialTheme.typography.headlineMedium,
                color = KeloColors.Ink,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Daftar sebagai pelanggan KeloMart untuk mulai memesan.",
                style = MaterialTheme.typography.bodyMedium,
                color = KeloColors.Ink50,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(22.dp))

            KeloTextField(
                value = name,
                onValueChange = { name = it; nameErr = null },
                label = "Nama lengkap",
                leadingIcon = Icons.Filled.Person,
                error = state.fieldErrors["name"] ?: nameErr,
                onBlur = {
                    if (name.isNotBlank() && name.trim().length < 2) nameErr = "Minimal 2 karakter"
                }
            )
            Spacer(Modifier.height(12.dp))
            KeloTextField(
                value = email,
                onValueChange = { email = it; emailErr = null },
                label = "Email",
                placeholder = "nama@contoh.com",
                leadingIcon = Icons.Filled.Email,
                error = state.fieldErrors["email"] ?: emailErr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                onBlur = {
                    if (email.isNotBlank() && !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())) {
                        emailErr = "Format email tidak valid"
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
            KeloTextField(
                value = password,
                onValueChange = { password = it; pwdErr = null },
                label = "Password",
                supportingHint = "Minimal 6 karakter",
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                error = state.fieldErrors["password"] ?: pwdErr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                onBlur = {
                    if (password.isNotEmpty() && password.length < 6) pwdErr = "Minimal 6 karakter"
                }
            )
            Spacer(Modifier.height(12.dp))
            KeloTextField(
                value = confirm,
                onValueChange = { confirm = it; confErr = null },
                label = "Ulangi password",
                leadingIcon = Icons.Filled.Lock,
                isPassword = true,
                error = state.fieldErrors["confirm"] ?: confErr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                onBlur = {
                    if (confirm.isNotEmpty() && confirm != password) confErr = "Password belum sama"
                }
            )

            AuthErrorBanner(state.error)
            Spacer(Modifier.height(20.dp))

            KeloButton(
                text = "Daftar",
                onClick = { vm.register(name, email, password, confirm) },
                loading = state.loading,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            GoogleButton(loading = state.loading, onClick = { vm.signInWithGoogle(context) })

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sudah punya akun?", color = KeloColors.Ink50, style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onGoLogin) {
                    Text("Masuk", color = KeloColors.Red600, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun ForgotPinScreen(
    user: User,
    onBack: () -> Unit,
    onResetSuccess: () -> Unit
) {
    val vm = appViewModel("forgot-pin-${user.id}") { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var newPin by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.reset() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .navigationBarsPadding()
            .imePadding()
    ) {
        KeloTopBar(title = "Reset PIN Transaksi", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Lg, vertical = KeloSpace.Md),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Buat PIN baru (6 digit angka) lalu verifikasi identitas akun Anda.",
                style = MaterialTheme.typography.bodyMedium,
                color = KeloColors.Ink50
            )
            KeloTextField(
                value = newPin,
                onValueChange = { val d = it.filter(Char::isDigit); if (d.length <= 6) newPin = d },
                label = "PIN baru (6 digit)",
                supportingHint = "Harus 6 digit angka",
                isPassword = true,
                leadingIcon = Icons.Filled.Lock,
                error = state.fieldErrors["new_pin"],
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
            )
            if (user.hasPassword) {
                KeloTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password akun Anda",
                    isPassword = true,
                    leadingIcon = Icons.Filled.Lock,
                    error = state.fieldErrors["password"],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            }

            AuthErrorBanner(state.error)

            if (user.hasPassword) {
                KeloButton(
                    text = "Reset PIN dengan Password",
                    onClick = { vm.resetPinWithPassword(newPin, password, onResetSuccess) },
                    loading = state.loading,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!user.hasPassword || com.kelomart.app.BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) {
                KeloButton(
                    text = "Verifikasi Ulang dengan Google",
                    onClick = { vm.resetPinWithGoogle(newPin, context, onResetSuccess) },
                    variant = KeloButtonVariant.Secondary,
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GoogleButton(loading: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(KeloRadius.Pill))
            .clickable(enabled = !loading, onClick = onClick),
        shape = RoundedCornerShape(KeloRadius.Pill),
        color = KeloColors.Paper,
        border = BorderStroke(1.2.dp, KeloColors.Lavender)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = KeloColors.Ink)
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(KeloColors.Red50),
                    contentAlignment = Alignment.Center
                ) {
                    Text("G", color = KeloColors.Red600, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Lanjutkan dengan Google",
                    style = MaterialTheme.typography.labelLarge,
                    color = KeloColors.Ink,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun AuthErrorBanner(error: String?) {
    if (error.isNullOrBlank()) return
    Spacer(Modifier.height(12.dp))
    Surface(
        shape = RoundedCornerShape(KeloRadius.Field),
        color = KeloColors.DangerSoft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = KeloColors.Danger,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = error,
                color = KeloColors.Danger,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
