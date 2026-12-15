package com.kelomart.app.ui.auth

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kelomart.app.data.User
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.common.compressImageUri
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.PinPad
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FillProfileScreen(
    user: User,
    isEditMode: Boolean = false,
    onBack: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null,
    onSaved: () -> Unit = {}
) {
    val vm = appViewModel("profile-edit-${user.id}") { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by rememberSaveable(user.id) { mutableStateOf(user.name) }
    var phone by rememberSaveable(user.id) { mutableStateOf(user.phone ?: "") }
    var address by rememberSaveable(user.id) { mutableStateOf(user.address ?: "") }
    var pickedAvatar by remember { mutableStateOf<Uri?>(null) }

    var phoneBlurErr by remember { mutableStateOf<String?>(null) }
    var addrBlurErr by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatar = uri
    }

    LaunchedEffect(Unit) { vm.reset() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .navigationBarsPadding()
            .imePadding()
    ) {
        if (onBack != null) {
            KeloTopBar(
                title = if (isEditMode) "Edit Profil" else "Lengkapi Profil",
                onBack = onBack
            )
        } else {
            KeloTopBar(
                title = "Lengkapi Profil",
                subtitle = "Langkah 1 dari 2",
                actions = {
                    if (onLogout != null) {
                        TextButton(onClick = onLogout) {
                            Text("Keluar", color = KeloColors.Ink50)
                        }
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Lg, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar picker
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center
            ) {
                val model: Any? = pickedAvatar ?: user.avatarUrl
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = "Foto profil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, KeloColors.Lavender, CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(KeloColors.Lavender50),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = "Pilih foto profil",
                            tint = KeloColors.Ink50,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(KeloColors.Red500)
                        .border(2.dp, KeloColors.Paper, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CameraAlt,
                        contentDescription = "Ubah foto",
                        tint = KeloColors.Paper,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Ketuk untuk unggah foto profil",
                style = MaterialTheme.typography.bodySmall,
                color = KeloColors.Ink50
            )

            Spacer(Modifier.height(22.dp))
            KeloTextField(
                value = name,
                onValueChange = { name = it },
                label = "Nama lengkap",
                leadingIcon = Icons.Filled.Person,
                error = state.fieldErrors["name"]
            )
            Spacer(Modifier.height(14.dp))
            KeloTextField(
                value = phone,
                onValueChange = { phone = it; phoneBlurErr = null },
                label = "Nomor HP",
                placeholder = "081234567890",
                supportingHint = "Dipakai untuk konfirmasi & pengiriman kurir",
                leadingIcon = Icons.Filled.Phone,
                error = state.fieldErrors["phone"] ?: phoneBlurErr,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                onBlur = {
                    val norm = phone.replace(" ", "").replace("-", "").trim()
                    if (norm.isNotEmpty() && !Regex("""^(\+62|62|0)8[0-9]{7,12}$""").matches(norm)) {
                        phoneBlurErr = "Format tidak valid (contoh: 081234567890)"
                    }
                }
            )
            Spacer(Modifier.height(14.dp))
            KeloTextField(
                value = address,
                onValueChange = { if (it.length <= 255) { address = it; addrBlurErr = null } },
                label = "Alamat default (opsional)",
                placeholder = "Jalan, nomor rumah, RT/RW, patokan",
                supportingHint = "Terisi otomatis saat memilih kirim via kurir (10–255 karakter)",
                leadingIcon = Icons.Filled.Home,
                singleLine = false,
                minLines = 2,
                error = state.fieldErrors["address"] ?: addrBlurErr,
                onBlur = {
                    val t = address.trim()
                    if (t.isNotEmpty() && t.length < 10) addrBlurErr = "Minimal 10 karakter jika diisi"
                }
            )

            AuthErrorBanner(state.error)
            Spacer(Modifier.height(24.dp))

            KeloButton(
                text = if (isEditMode) "Simpan Perubahan" else "Lanjutkan",
                loading = state.loading,
                onClick = {
                    scope.launch {
                        val bytes = pickedAvatar?.let { uri ->
                            withContext(Dispatchers.IO) { compressImageUri(context, uri) }
                        }
                        vm.saveProfile(name, phone, address, bytes, onSaved)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun PinSetupScreen(
    user: User,
    isChangeMode: Boolean = false,
    onBack: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null,
    onForgotPin: (() -> Unit)? = null,
    onDone: () -> Unit = {}
) {
    val vm = appViewModel("pin-setup-${user.id}") { AuthViewModel(it.repo) }
    val state by vm.state.collectAsStateWithLifecycle()

    // Step: 0 = current PIN (change mode), 1 = new PIN, 2 = confirm PIN
    var step by rememberSaveable { mutableStateOf(if (isChangeMode && user.hasPin) 0 else 1) }
    var currentPin by rememberSaveable { mutableStateOf("") }
    var firstPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    var errKey by remember { mutableStateOf(0) }
    var showWelcomeDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.reset() }
    LaunchedEffect(state.error) {
        if (state.error != null) {
            errKey++
            if (step == 0) currentPin = "" else confirmPin = ""
        }
    }

    if (showWelcomeDialog) {
        AlertDialog(
            onDismissRequest = {
                showWelcomeDialog = false
                onDone()
            },
            icon = {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = KeloColors.Ink, modifier = Modifier.size(44.dp))
            },
            title = {
                Text("Selamat datang di KeloMart!", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            },
            text = {
                Text(
                    "Profil dan PIN transaksi Anda sudah siap. Mulai belanja kebutuhan harian sekarang.",
                    textAlign = TextAlign.Center,
                    color = KeloColors.Ink50
                )
            },
            confirmButton = {
                KeloButton(
                    text = "Mulai Belanja",
                    onClick = { showWelcomeDialog = false; onDone() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        KeloTopBar(
            title = if (isChangeMode) "Ubah PIN" else "Buat PIN Transaksi",
            subtitle = if (!isChangeMode) "Langkah 2 dari 2" else null,
            onBack = if (step > (if (isChangeMode && user.hasPin) 0 else 1)) {
                {
                    localError = null
                    vm.reset()
                    if (step == 2) {
                        confirmPin = ""
                        step = 1
                    } else if (step == 1 && isChangeMode && user.hasPin) {
                        firstPin = ""
                        step = 0
                    }
                }
            } else onBack,
            actions = {
                if (!isChangeMode && onLogout != null) {
                    TextButton(onClick = onLogout) {
                        Text("Keluar", color = KeloColors.Ink50)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KeloSpace.Lg, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "pinStepHeader"
            ) { s ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val (title, desc) = when (s) {
                        0 -> "Masukkan PIN Lama" to "Verifikasi PIN transaksi Anda saat ini sebelum menggantinya."
                        1 -> "Buat PIN 6 Digit" to "PIN dipakai untuk mengonfirmasi checkout dan pembatalan transaksi."
                        else -> "Ulangi PIN Baru" to "Masukkan kembali 6 digit PIN yang sama untuk memastikan."
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = KeloColors.Ink,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = KeloColors.Ink50,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val displayErr = localError ?: state.error
            AuthErrorBanner(displayErr)

            if (state.loading) {
                Box(Modifier.height(320.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = KeloColors.Red500)
                }
            } else {
                val activePin = when (step) {
                    0 -> currentPin
                    1 -> firstPin
                    else -> confirmPin
                }
                PinPad(
                    pin = activePin,
                    onPinChange = {
                        localError = null
                        when (step) {
                            0 -> currentPin = it
                            1 -> firstPin = it
                            else -> confirmPin = it
                        }
                    },
                    onComplete = { completed ->
                        when (step) {
                            0 -> {
                                step = 1
                                firstPin = ""
                            }
                            1 -> {
                                firstPin = completed
                                confirmPin = ""
                                step = 2
                            }
                            else -> {
                                if (completed != firstPin) {
                                    localError = "PIN konfirmasi tidak sama. Coba lagi."
                                    errKey++
                                    confirmPin = ""
                                } else {
                                    vm.updatePin(
                                        pin = completed,
                                        currentPin = if (isChangeMode && user.hasPin) currentPin else null
                                    ) {
                                        if (!isChangeMode) showWelcomeDialog = true
                                        else onDone()
                                    }
                                }
                            }
                        }
                    },
                    isError = displayErr != null,
                    errorKey = errKey,
                    leftActionLabel = if (step == 0 && onForgotPin != null) "Lupa PIN?" else null,
                    onLeftAction = if (step == 0) onForgotPin else null
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
