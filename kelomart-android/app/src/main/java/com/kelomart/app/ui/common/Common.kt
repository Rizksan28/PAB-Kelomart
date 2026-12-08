package com.kelomart.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.kelomart.app.KeloApp
import com.kelomart.app.data.OrderStatus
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
    val m = Regex("""(\d{4})-(\d{2})-(\d{2})(?: (\d{2}:\d{2}))?""").find(raw) ?: return raw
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

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
        if (onRetry != null) {
            Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("Coba lagi") }
        }
    }
}

@Composable
fun EmptyBox(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.ShoppingBasket, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(48.dp))
        Text(message, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Menampilkan UiState: loading, error (dengan tombol coba lagi), atau konten. */
@Composable
fun <T> StateContent(state: UiState<T>, onRetry: () -> Unit, content: @Composable (T) -> Unit) {
    when (state) {
        is UiState.Loading -> LoadingBox()
        is UiState.Error -> ErrorBox(state.message, onRetry)
        is UiState.Success -> content(state.data)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeloTopBar(title: String, actions: @Composable () -> Unit = {}, navigationIcon: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        navigationIcon = navigationIcon,
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = Color.White,
            navigationIconContentColor = Color.White,
            actionIconContentColor = Color.White
        )
    )
}

@Composable
fun ProductImage(url: String?, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.ShoppingBasket, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun QtyStepper(value: Int, onChange: (Int) -> Unit, min: Int = 1, max: Int = 99) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = { if (value > min) onChange(value - 1) },
            enabled = value > min,
            colors = IconButtonDefaults.filledTonalIconButtonColors(),
            modifier = Modifier.size(32.dp)
        ) { Icon(Icons.Filled.Remove, "Kurangi") }
        Text(value.toString(), modifier = Modifier.padding(horizontal = 14.dp), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        IconButton(
            onClick = { if (value < max) onChange(value + 1) },
            enabled = value < max,
            colors = IconButtonDefaults.filledTonalIconButtonColors(),
            modifier = Modifier.size(32.dp)
        ) { Icon(Icons.Filled.Add, "Tambah") }
    }
}

@Composable
fun StatusChip(status: String, method: String? = null) {
    val (bg, fg) = when (status) {
        OrderStatus.MENUNGGU -> Color(0xFFFFEBC2) to Color(0xFF7A5200)
        OrderStatus.DIPROSES -> Color(0xFFD6E8FF) to Color(0xFF0D4A94)
        OrderStatus.SIAP -> Color(0xFFD7F2E2) to Color(0xFF0F5A33)
        OrderStatus.SELESAI -> Color(0xFFE3E3E3) to Color(0xFF333333)
        else -> Color(0xFFFFDAD6) to Color(0xFF8C1D18)
    }
    Box(Modifier.clip(CircleShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(OrderStatus.label(status, method), color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun FormError(text: String?) {
    if (text != null) {
        Text(text, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp))
    }
}
