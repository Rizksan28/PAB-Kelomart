package com.kelomart.app.ui.theme

import androidx.compose.ui.graphics.Color

object KeloColors {
    val Red500 = Color(0xFFEA2641)      // Brand utama, CTA, tab aktif, badge, harga besar
    val Red600 = Color(0xFFCC1A37)      // Teks merah kecil (>= 5.4:1 di atas putih), gradien CTA
    val Red50 = Color(0xFFFDE8EB)       // Latar chip terpilih, highlight lembut
    val Danger = Color(0xFFB3122A)      // Error & destruktif (selalu + ikon & teks)
    val DangerSoft = Color(0xFFFCE8EB)  // Latar badge error/batal

    val Lavender = Color(0xFFE1DEE7)    // Permukaan sekunder, skeleton, border lembut
    val Lavender50 = Color(0xFFF4F2F7)  // Latar field & kartu tenggelam

    val Ink = Color(0xFF000000)         // Judul utama, tombol sekunder, status sukses
    val Ink70 = Color(0xFF3D3A44)       // Subjudul, body kuat
    val Ink50 = Color(0xFF6B6775)       // Teks sekunder, label, placeholder
    val Ink30 = Color(0xFFA9A5B1)       // Divider, nonaktif, ikon halus
    val Paper = Color(0xFFFFFFFF)       // Latar utama & kartu
}
