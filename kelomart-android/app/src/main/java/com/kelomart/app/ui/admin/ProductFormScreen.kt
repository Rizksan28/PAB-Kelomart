package com.kelomart.app.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kelomart.app.data.Product
import com.kelomart.app.ui.common.FormError
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.appViewModel
import com.kelomart.app.ui.common.compressImageUri
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.components.KeloTextField
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ProductFormScreen(productId: Int?, onDone: () -> Unit, onBack: () -> Unit) {
    val vm = appViewModel { ProductFormViewModel(it.repo, productId) }
    val existing by vm.existing.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = KeloColors.Paper,
        topBar = {
            KeloTopBar(
                title = if (productId == null) "Tambah Produk" else "Ubah Produk",
                onBack = onBack
            )
        }
    ) { pad ->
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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedUri = uri
    }
    val fields = (save as? SaveState.Error)?.fields ?: emptyMap()

    LaunchedEffect(save) { if (save is SaveState.Saved) onDone() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = KeloSpace.Screen, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Photo card
        Surface(
            shape = RoundedCornerShape(KeloRadius.Card),
            color = KeloColors.Lavender50,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(KeloColors.Paper),
                    contentAlignment = Alignment.Center
                ) {
                    val model: Any? = pickedUri ?: product?.imageUrl
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = "Foto produk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Filled.AddPhotoAlternate, null, tint = KeloColors.Ink30, modifier = Modifier.size(56.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                KeloButton(
                    text = if (pickedUri != null || product?.imageUrl != null) "Ganti Foto Produk" else "Pilih Foto dari Galeri",
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    variant = KeloButtonVariant.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Info card
        Surface(
            shape = RoundedCornerShape(KeloRadius.Card),
            color = KeloColors.Paper,
            border = BorderStroke(1.dp, KeloColors.Lavender)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Informasi Produk", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                KeloTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nama produk",
                    error = fields["name"]
                )
                Text("Kategori", style = MaterialTheme.typography.labelLarge, color = KeloColors.Ink70)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { c ->
                        FilterChip(
                            selected = categoryId == c.id,
                            onClick = { categoryId = c.id },
                            label = { Text(c.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Red50,
                                selectedLabelColor = KeloColors.Red600
                            )
                        )
                    }
                }
                FormError(fields["category_id"])
                KeloTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Deskripsi (opsional)",
                    singleLine = false,
                    minLines = 2
                )
            }
        }

        // Price & stock card
        Surface(
            shape = RoundedCornerShape(KeloRadius.Card),
            color = KeloColors.Paper,
            border = BorderStroke(1.dp, KeloColors.Lavender)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Harga & Stok", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KeloTextField(
                        value = price,
                        onValueChange = { price = it.filter(Char::isDigit) },
                        label = "Harga (Rp)",
                        error = fields["price"],
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    KeloTextField(
                        value = stock,
                        onValueChange = { stock = it.filter(Char::isDigit) },
                        label = "Stok",
                        error = fields["stock"],
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                KeloTextField(
                    value = stockMin,
                    onValueChange = { stockMin = it.filter(Char::isDigit) },
                    label = "Batas stok menipis",
                    error = fields["stock_min"],
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tersedia untuk dipesan", Modifier.weight(1f), fontWeight = FontWeight.Medium, color = KeloColors.Ink)
                    Switch(
                        checked = available,
                        onCheckedChange = { available = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = KeloColors.Paper, checkedTrackColor = KeloColors.Red500)
                    )
                }
            }
        }

        // Variants card
        Surface(
            shape = RoundedCornerShape(KeloRadius.Card),
            color = KeloColors.Paper,
            border = BorderStroke(1.dp, KeloColors.Lavender)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Varian (Opsional)", style = MaterialTheme.typography.titleSmall, color = KeloColors.Ink)
                Text(
                    "Untuk minuman racikan: tambahkan pilihan rasa dan ukuran gelas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KeloColors.Ink50
                )
                options.forEachIndexed { i, o ->
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = o.type == "rasa",
                            onClick = { options[i] = o.copy(type = if (o.type == "rasa") "ukuran" else "rasa") },
                            label = { Text(if (o.type == "rasa") "Rasa" else "Ukuran") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeloColors.Red50,
                                selectedLabelColor = KeloColors.Red600
                            )
                        )
                        KeloTextField(
                            value = o.name,
                            onValueChange = { options[i] = o.copy(name = it) },
                            label = "Nama",
                            modifier = Modifier.weight(1f)
                        )
                        KeloTextField(
                            value = o.extraPrice,
                            onValueChange = { options[i] = o.copy(extraPrice = it.filter(Char::isDigit)) },
                            label = "+Rp",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.75f)
                        )
                        IconButton(
                            onClick = { options.removeAt(i) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus varian", tint = KeloColors.Danger)
                        }
                    }
                }
                FormError(fields["options"])
                KeloButton(
                    text = "Tambah Varian",
                    onClick = { options.add(OptionDraft("rasa", "", "0")) },
                    variant = KeloButtonVariant.Ghost,
                    leadingIcon = Icons.Filled.Add,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        (save as? SaveState.Error)?.let { FormError(it.message) }

        KeloButton(
            text = "Simpan Produk",
            onClick = {
                scope.launch {
                    val uri = pickedUri
                    val bytes = if (uri != null) withContext(Dispatchers.IO) { compressImageUri(context, uri) } else null
                    vm.submit(
                        name, categoryId, price, stock, stockMin, description, available,
                        options.toList(), bytes, if (bytes != null) "image/jpeg" else null
                    )
                }
            },
            loading = save is SaveState.Saving,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}
