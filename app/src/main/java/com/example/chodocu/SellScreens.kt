@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// ---------------- PHẦN 3: Tin đăng của tôi ----------------
@Composable
fun MyProductsScreen(vm: AppViewModel, onBack: () -> Unit, onNew: () -> Unit, onEdit: (String) -> Unit) {
    LaunchedEffect(Unit) { vm.loadMyProducts() }
    var toDelete by remember { mutableStateOf<Product?>(null) }
    var toSold by remember { mutableStateOf<Product?>(null) }
    var toBoost by remember { mutableStateOf<Product?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Tin đăng của tôi") },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Đăng tin") })
        }
    ) { pad ->
        if (vm.myProducts.isEmpty() && !vm.busy) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { Text("Bạn chưa đăng tin nào") }
        }
        LazyColumn(
            Modifier.padding(pad), contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(vm.myProducts, key = { it.id }) { p ->
                Card {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Img(p.firstImage, Modifier.size(72.dp).clip(MaterialTheme.shapes.small))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(p.title.orEmpty(), maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                Text(money(p.price), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                val color = when (p.status) {
                                    "approved" -> Color(0xFF16A34A); "rejected" -> Color(0xFFDC2626)
                                    "pending" -> Color(0xFFD97706); else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    (PRODUCT_STATUS[p.status] ?: p.status.orEmpty()) + if (p.vip == true) " · ⭐ VIP" else "",
                                    color = color, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        if (p.status == "rejected" && !p.rejectReason.isNullOrBlank()) {
                            Text("Lý do bị từ chối: ${p.rejectReason}", color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val locked = p.status == "reserved" || p.status == "sold"
                            if (!locked) OutlinedButton({ onEdit(p.id) }) { Text("Sửa") }
                            if (p.status == "approved") {
                                OutlinedButton({ toBoost = p }) { Text("Đẩy tin") }
                                OutlinedButton({ toSold = p }) { Text("Đã bán") }
                            }
                            if (p.status != "reserved") OutlinedButton({ toDelete = p }) { Text("Xóa") }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { p -> ConfirmDialog("Xóa tin?", "Xóa \"${p.title}\"? Thao tác này không hoàn tác được.", "Xóa",
        onConfirm = { vm.deleteProduct(p.id) }, onDismiss = { toDelete = null }) }
    toSold?.let { p -> ConfirmDialog("Đánh dấu đã bán?", "Tin \"${p.title}\" sẽ không còn hiển thị để mua.", "Đã bán",
        onConfirm = { vm.markSold(p.id) }, onDismiss = { toSold = null }) }
    toBoost?.let { p ->
        AlertDialog(
            onDismissRequest = { toBoost = null },
            title = { Text("Đẩy tin lên đầu") },
            text = { Text("Tin \"${p.title}\" sẽ được ưu tiên hiển thị (VIP) và làm mới thời gian đăng.") },
            confirmButton = { TextButton({ vm.boost(p.id, 15); toBoost = null }) { Text("15 ngày") } },
            dismissButton = { TextButton({ vm.boost(p.id, 7); toBoost = null }) { Text("7 ngày") } }
        )
    }
}

// ---------------- PHẦN 2: Đăng tin / sửa tin ----------------
@Composable
fun ProductFormScreen(vm: AppViewModel, editId: String?, onBack: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        if (vm.categories.isEmpty()) vm.loadCategories()
        if (editId != null && vm.myProducts.isEmpty()) vm.loadMyProducts()
    }
    val existing = remember(editId, vm.myProducts) { vm.myProducts.firstOrNull { it.id == editId } }

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.category.orEmpty()) }
    var price by remember(existing) { mutableStateOf(existing?.price?.toString().orEmpty()) }
    var condition by remember(existing) { mutableStateOf(existing?.condition.orEmpty()) }
    var percentNew by remember(existing) { mutableStateOf((existing?.percentNew ?: 90).toFloat()) }
    var desc by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var location by remember(existing) { mutableStateOf(existing?.location.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: vm.user?.phone.orEmpty()) }
    var picked by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { picked = it }

    Scaffold(topBar = {
        TopAppBar(title = { Text(if (editId == null) "Đăng tin bán" else "Sửa tin") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Ảnh sản phẩm", fontWeight = FontWeight.Bold)
            OutlinedButton({ picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth()) {
                Text(if (picked.isEmpty()) "Chọn ảnh (tối đa 5)" else "Đã chọn ${picked.size} ảnh — bấm để chọn lại")
            }
            val shown: List<Any> = if (picked.isNotEmpty()) picked else existing?.images.orEmpty().mapNotNull { fixUrl(it) }
            if (shown.isNotEmpty()) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.forEach { Img(it, Modifier.size(88.dp).clip(MaterialTheme.shapes.small)) }
                }
            }
            if (editId != null) Text("Nếu chọn ảnh mới, toàn bộ ảnh cũ sẽ được thay thế.", style = MaterialTheme.typography.bodySmall)

            OutlinedTextField(title, { title = it.take(120) }, label = { Text("Tiêu đề *") }, modifier = Modifier.fillMaxWidth())
            Dropdown("Danh mục *", category, vm.categories) { category = it }
            OutlinedTextField(price, { price = it.filter(Char::isDigit) }, label = { Text("Giá bán (đ) *") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

            Text("Tình trạng *", fontWeight = FontWeight.Bold)
            ChipRow(vm.conditions.map { it to it }, condition.ifBlank { null }) { condition = it.orEmpty() }
            Text("Độ mới: ${percentNew.toInt()}%")
            Slider(percentNew, { percentNew = it }, valueRange = 10f..100f, steps = 17)

            OutlinedTextField(desc, { desc = it }, label = { Text("Mô tả chi tiết") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Dropdown("Khu vực", location, LOCS) { location = it }
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại liên hệ") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    vm.saveProduct(ctx, editId, ProductForm(title, category, price, desc, condition, percentNew.toInt(), location, phone), picked, onDone)
                },
                enabled = !vm.busy, modifier = Modifier.fillMaxWidth()
            ) { Text(if (vm.busy) "Đang tải lên..." else if (editId == null) "Đăng tin" else "Lưu thay đổi") }
            Text("Tin của người dùng thường cần Admin duyệt trước khi hiển thị.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
