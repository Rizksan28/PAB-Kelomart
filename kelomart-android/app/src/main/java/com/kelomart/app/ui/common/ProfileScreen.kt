package com.kelomart.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kelomart.app.BuildConfig
import com.kelomart.app.data.User
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace

@Composable
fun ProfileScreen(
    user: User,
    onEditProfile: () -> Unit,
    onChangePin: () -> Unit,
    onForgotPin: () -> Unit,
    onLogout: () -> Unit,
    unreadNotifs: Int = 0,
    onNotifications: (() -> Unit)? = null
) {
    var confirmLogout by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar(title = "Akun Saya")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Profile card
            Surface(
                shape = RoundedCornerShape(KeloRadius.Card),
                color = KeloColors.Lavender50,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(KeloColors.Paper)
                            .border(2.dp, KeloColors.Red500, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!user.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = user.avatarUrl,
                                contentDescription = "Foto profil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = KeloColors.Ink50, modifier = Modifier.size(44.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(user.name, style = MaterialTheme.typography.headlineSmall, color = KeloColors.Ink)
                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink50)
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(KeloRadius.Pill),
                        color = if (user.isAdmin) KeloColors.Ink else KeloColors.Red50
                    ) {
                        Text(
                            text = if (user.isAdmin) "Admin / Pemilik Toko" else "Pelanggan",
                            color = if (user.isAdmin) KeloColors.Paper else KeloColors.Red600,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Info summary
            Surface(
                shape = RoundedCornerShape(KeloRadius.Card),
                color = KeloColors.Paper,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KeloColors.Lavender, RoundedCornerShape(KeloRadius.Card))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoRow(Icons.Filled.Phone, "Nomor HP", user.phone ?: "Belum diisi")
                    HorizontalDivider(color = KeloColors.Lavender)
                    InfoRow(Icons.Filled.Home, "Alamat Default", user.address ?: "Belum diisi")
                }
            }

            Spacer(Modifier.height(16.dp))

            // Action menu
            Surface(
                shape = RoundedCornerShape(KeloRadius.Card),
                color = KeloColors.Paper,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KeloColors.Lavender, RoundedCornerShape(KeloRadius.Card))
            ) {
                Column {
                    if (onNotifications != null) {
                        ProfileMenuItem(
                            icon = Icons.Filled.Notifications,
                            title = "Kotak Masuk Notifikasi",
                            subtitle = if (unreadNotifs > 0) "$unreadNotifs pesan belum dibaca" else "Info status pesanan & pembayaran",
                            badgeCount = unreadNotifs,
                            onClick = onNotifications
                        )
                        HorizontalDivider(color = KeloColors.Lavender, modifier = Modifier.padding(horizontal = 16.dp))
                    }
                    ProfileMenuItem(
                        icon = Icons.Filled.Edit,
                        title = "Edit Profil & Foto",
                        subtitle = "Ubah nama, nomor HP, alamat default",
                        onClick = onEditProfile
                    )
                    HorizontalDivider(color = KeloColors.Lavender, modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileMenuItem(
                        icon = Icons.Filled.Lock,
                        title = if (user.hasPin) "Ubah PIN Transaksi" else "Buat PIN Transaksi",
                        subtitle = if (user.hasPin) "PIN 6 digit aktif" else "Wajib untuk konfirmasi pesanan",
                        onClick = onChangePin
                    )
                    if (user.hasPin) {
                        HorizontalDivider(color = KeloColors.Lavender, modifier = Modifier.padding(horizontal = 16.dp))
                        ProfileMenuItem(
                            icon = Icons.Filled.LockReset,
                            title = "Lupa / Reset PIN",
                            subtitle = "Atur ulang PIN via password atau Google",
                            onClick = onForgotPin
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            KeloButton(
                text = "Keluar dari Akun",
                onClick = { confirmLogout = true },
                variant = KeloButtonVariant.DangerOutline,
                leadingIcon = Icons.AutoMirrored.Filled.ExitToApp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Server: ${BuildConfig.BASE_URL}",
                style = MaterialTheme.typography.bodySmall,
                color = KeloColors.Ink30
            )
            Spacer(Modifier.height(96.dp))
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Keluar dari akun?") },
            text = { Text("Sesi login Anda akan diakhiri di perangkat ini.") },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; onLogout() }) {
                    Text("Keluar", color = KeloColors.Danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = KeloColors.Red500, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = KeloColors.Ink50)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = KeloColors.Ink, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (badgeCount > 0) KeloColors.Red50 else KeloColors.Lavender50),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (badgeCount > 0) KeloColors.Red600 else KeloColors.Ink,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (badgeCount > 0) KeloColors.Red600 else KeloColors.Ink50,
                fontWeight = if (badgeCount > 0) FontWeight.SemiBold else FontWeight.Normal
            )
        }
        if (badgeCount > 0) {
            Surface(
                shape = RoundedCornerShape(KeloRadius.Pill),
                color = KeloColors.Red500,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = KeloColors.Paper,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = KeloColors.Ink50)
    }
}
