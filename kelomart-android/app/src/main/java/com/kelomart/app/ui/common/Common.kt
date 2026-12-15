package com.kelomart.app.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kelomart.app.KeloApp
import com.kelomart.app.ui.components.ErrorState
import com.kelomart.app.ui.components.ListSkeleton
import com.kelomart.app.ui.theme.KeloColors
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.util.Locale

/** Status pemuatan data untuk satu layar. */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun rupiah(value: Int): String {
    val f = NumberFormat.getNumberInstance(Locale("id", "ID"))
    return "Rp" + f.format(value)
}

/** "2026-12-07 22:08:46" menjadi "07/12/2026 22:08". */
fun prettyDate(raw: String): String {
    val m = Regex("""(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{2}:\d{2}))?""").find(raw) ?: return raw
    val (y, mo, d, t) = m.destructured
    return "$d/$mo/$y" + if (t.isNotEmpty()) " $t" else ""
}

/** Buat ViewModel yang membutuhkan repository / session dari KeloApp. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String? = null, crossinline build: (KeloApp) -> VM): VM {
    val app = LocalContext.current.applicationContext as KeloApp
    return viewModel(key = key, factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = build(app) as T
    })
}

/** Menampilkan UiState: skeleton loading, error (dengan tombol coba lagi), atau konten. */
@Composable
fun <T> StateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    loadingContent: @Composable () -> Unit = { ListSkeleton() },
    content: @Composable (T) -> Unit
) {
    when (state) {
        is UiState.Loading -> loadingContent()
        is UiState.Error -> ErrorState(state.message, onRetry)
        is UiState.Success -> content(state.data)
    }
}

@Composable
fun FormError(text: String?) {
    if (text != null) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = KeloColors.Danger,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(text, color = KeloColors.Danger, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Kompres gambar galeri ke JPEG maksimal 1024px agar aman di bawah batas 2 MB server. */
fun compressImageUri(context: Context, uri: Uri): ByteArray? = try {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    bmp?.let {
        val scale = 1024f / maxOf(it.width, it.height)
        val out = if (scale < 1f) {
            Bitmap.createScaledBitmap(it, (it.width * scale).toInt(), (it.height * scale).toInt(), true)
        } else it
        ByteArrayOutputStream().also { s -> out.compress(Bitmap.CompressFormat.JPEG, 85, s) }.toByteArray()
    }
} catch (_: Exception) {
    null
}
