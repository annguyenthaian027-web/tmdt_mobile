@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DetailScreen(
    vm: AppViewModel, id: String,
    onBack: () -> Unit, onCart: () -> Unit, onSeller: (String) -> Unit, onOpen: (String) -> Unit
) {
    val ctx = LocalContext.current
    LaunchedEffect(id) { vm.loadDetail(id) }
    val d = vm.detail?.takeIf { it.product.id == id }
    var showReport by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Chi tiết") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
            actions = { if (d != null) TextButton({ showReport = true }) { Text("Báo cáo") } }
        )
    }) { pad ->
        if (d == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val p = d.product
        val imgs = p.images.orEmpty().mapNotNull { fixUrl(it) }
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (imgs.isEmpty()) Img(null, Modifier.fillMaxWidth().height(260.dp))
            else LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(imgs) { u -> Img(u, Modifier.fillParentMaxWidth().height(260.dp)) }
            }
            if (imgs.size > 1) Text("Vuốt ngang để xem ${imgs.size} ảnh", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 16.dp, top = 4.dp))

            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(p.title.orEmpty(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(money(p.price), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("Tình trạng: ${p.condition ?: "-"}${p.percentNew?.let { " ($it%)" } ?: ""}")
                Text("Khu vực: ${p.location ?: "-"}")
                Text("Danh mục: ${p.category ?: "-"}")
                HorizontalDivider(Modifier.padding(vertical = 6.dp))

                // Người bán (bấm để xem trang người bán + đánh giá)
                val sellerName = p.seller?.name ?: p.seller?.username
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = p.seller?.username != null) { p.seller?.username?.let(onSeller) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Người bán: ${sellerName ?: "-"}", fontWeight = FontWeight.Medium)
                        val r = d.seller
                        if (r != null && r.count > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                            StarRow(Math.round(r.avg).toInt(), 16); Text("  ${r.avg} (${r.count} đánh giá)")
                        } else Text("Chưa có đánh giá", style = MaterialTheme.typography.bodySmall)
                    }
                    if (p.seller?.username != null) Text("Xem ›", color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(Modifier.padding(vertical = 6.dp))
                Text(p.description?.ifBlank { null } ?: "Chưa có mô tả")
                Spacer(Modifier.height(12.dp))

                val canBuy = p.status == "approved" && p.seller?.id != vm.user?.id
                Button({ vm.addToCart(p.id) }, enabled = canBuy && !vm.busy, modifier = Modifier.fillMaxWidth()) {
                    Text(if (p.status != "approved") "Sản phẩm không còn bán" else if (!canBuy) "Tin của bạn" else "Thêm vào giỏ hàng")
                }
                OutlinedButton(onCart, Modifier.fillMaxWidth()) { Text("Xem giỏ hàng") }
                p.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                    OutlinedButton(
                        { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) },
                        Modifier.fillMaxWidth()
                    ) { Text("Gọi người bán: $phone") }
                }
            }

            val rel = d.related.orEmpty()
            if (rel.isNotEmpty()) {
                Text("Sản phẩm liên quan", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rel, key = { it.id }) { r -> Box(Modifier.width(160.dp)) { ProductCard(r) { onOpen(r.id) } } }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showReport && d != null) ReportDialog(
        onDismiss = { showReport = false },
        onSend = { reason, note -> vm.report(d.product.id, reason, note); showReport = false }
    )
}

@Composable
private fun ReportDialog(onDismiss: () -> Unit, onSend: (String, String) -> Unit) {
    var reason by remember { mutableStateOf(REPORT_REASONS.first()) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Báo cáo tin này") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipRow(REPORT_REASONS.map { it to it }, reason) { reason = it ?: reason }
                OutlinedTextField(note, { note = it }, label = { Text("Mô tả thêm (không bắt buộc)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton({ onSend(reason, note) }) { Text("Gửi báo cáo") } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } }
    )
}
