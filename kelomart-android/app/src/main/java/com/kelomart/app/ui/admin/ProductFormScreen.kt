package com.kelomart.app.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kelomart.app.data.Product
import com.kelomart.app.ui.common.FormError
import com.kelomart.app.ui.common.KeloTopBar
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.appViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** Baca gambar dari galeri, perkecil maksimal 1024 px dan kompres JPEG agar jauh di bawah batas 2 MB server. */
private fun loadImageBytes(context: Context, uri: Uri): ByteArray? = try {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    bmp?.let {
        val scale = 1024f / maxOf(it.width, it.height)
        val out = if (scale < 1f) Bitmap.createScaledBitmap(it, (it.width * scale).toInt(), (it.height * scale).toInt(), true) else it
        ByteArrayOutputStream().also { s -> out.compress(Bitmap.CompressFormat.JPEG, 85, s) }.toByteArray()
    }
} catch (e: Exception) {
    null
}

@Composable
fun ProductFormScreen(productId: Int?, onDone: () -> Unit, onBack: () -> Unit) {
    val vm = appViewModel { ProductFormViewModel(it.repo, productId) }
    val existing by vm.existing.collectAsStateWithLifecycle()

    Scaffold(topBar = {
        KeloTopBar(if (productId == null) "Tambah Produk" else "Ubah Produk", navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
        })
    }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            StateContent(existing, onRetry = vm::load) { product ->
                ProductFormContent(vm, product, onDone)
            }
        }
    }
}

@Composable
private fun ProductFormContent(vm: ProductFormViewModel, product: Product?, onDone: () -> Unit) {
    val categories by vm.categories.collectAsStateWithLifecycle()
    val save by vm.save.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(product?.name ?: "") }
    var categoryId by remember { mutableStateOf(product?.categoryId) }
    var price by remember { mutableStateOf(product?.price?.toString() ?: "") }
    var stock by remember { mutableStateOf(product?.stock?.toString() ?: "") }
    var stockMin by remember { mutableStateOf(product?.stockMin?.toString() ?: "5") }
    var description by remember { mutableStateOf(product?.description ?: "") }
    var available by remember { mutableStateOf(product?.isAvailable ?: true) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    val options = remember {
        mutableStateListOf<OptionDraft>().also { l ->
            product?.optionList?.forEach { l.add(OptionDraft(it.type, it.name, it.extraPrice.toString())) }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) pickedUri = uri }
    val fields = (save as? SaveState.Error)?.fields ?: emptyMap()

    LaunchedEffect(save) { if (save is SaveState.Saved) onDone() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        // Foto produk
        Box(
            Modifier.fillMaxWidth().height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            val model: Any? = pickedUri ?: product?.imageUrl
            if (model != null) {
                AsyncImage(model = model, contentDescription = "Foto produk", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Filled.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(56.dp))
            }
        }
        OutlinedButton(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text(if (hasPhoto(pickedUri, product)) "Ganti foto" else "Pilih foto dari galeri")
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama produk") }, singleLine = true, isError = fields.containsKey("name"), modifier = Modifier.fillMaxWidth())
        FormError(fields["name"])

        Spacer(Modifier.height(8.dp))
        Text("Kategori", fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().horizontalScrollRow(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { c ->
                FilterChip(selected = categoryId == c.id, onClick = { categoryId = c.id }, label = { Text(c.name) })
            }
        }
        FormError(fields["category_id"])

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Harga (Rp)") }, singleLine = true, isError = fields.containsKey("price"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                FormError(fields["price"])
            }
            Column(Modifier.weight(1f)) {
                OutlinedTextField(value = stock, onValueChange = { stock = it.filter(Char::isDigit) }, label = { Text("Stok") }, singleLine = true, isError = fields.containsKey("stock"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                FormError(fields["stock"])
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = stockMin, onValueChange = { stockMin = it.filter(Char::isDigit) }, label = { Text("Batas stok menipis") }, singleLine = true, isError = fields.containsKey("stock_min"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        FormError(fields["stock_min"])
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Deskripsi (opsional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tersedia untuk dipesan", Modifier.weight(1f))
            Switch(checked = available, onCheckedChange = { available = it })
        }

        // Varian (rasa dan ukuran), terutama untuk minuman racikan
        Text("Varian (opsional)", fontWeight = FontWeight.SemiBold)
        Text("Untuk minuman racikan: tambahkan pilihan rasa dan ukuran gelas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        options.forEachIndexed { i, o ->
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = o.type == "rasa", onClick = { options[i] = o.copy(type = if (o.type == "rasa") "ukuran" else "rasa") }, label = { Text(if (o.type == "rasa") "Rasa" else "Ukuran") })
                OutlinedTextField(value = o.name, onValueChange = { options[i] = o.copy(name = it) }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = o.extraPrice, onValueChange = { options[i] = o.copy(extraPrice = it.filter(Char::isDigit)) }, label = { Text("+Rp") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.7f))
                IconButton(onClick = { options.removeAt(i) }) { Icon(Icons.Filled.Close, "Hapus varian") }
            }
        }
        FormError(fields["options"])
        OutlinedButton(onClick = { options.add(OptionDraft("rasa", "", "0")) }, modifier = Modifier.padding(top = 8.dp)) {
            Icon(Icons.Filled.Add, null)
            Text("Tambah varian")
        }

        (save as? SaveState.Error)?.let { Spacer(Modifier.height(8.dp)); FormError(it.message) }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                scope.launch {
                    val uri = pickedUri
                    val bytes = if (uri != null) withContext(Dispatchers.IO) { loadImageBytes(context, uri) } else null
                    vm.submit(name, categoryId, price, stock, stockMin, description, available, options.toList(), bytes, if (bytes != null) "image/jpeg" else null)
                }
            },
            enabled = save !is SaveState.Saving,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            if (save is SaveState.Saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text("Simpan")
        }
    }
}

private fun hasPhoto(picked: Uri?, product: Product?): Boolean = picked != null || product?.imageUrl != null

@Composable
private fun Modifier.horizontalScrollRow(): Modifier = this.then(Modifier.horizontalScroll(rememberScrollState()))
