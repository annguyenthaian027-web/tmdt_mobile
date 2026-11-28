@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun OrdersScreen(vm: AppViewModel) {
    LaunchedEffect(Unit) { vm.loadOrders() }
    var reviewing by remember { mutableStateOf<Order?>(null) }

    Column(Modifier.fillMaxSize()) {
        Text("Đơn hàng", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(vm.orderSide == "buyer", { vm.loadOrders("buyer") }, label = { Text("Đơn tôi mua") })
            FilterChip(vm.orderSide == "seller", { vm.loadOrders("seller") }, label = { Text("Đơn khách đặt") })
        }
        if (vm.orders.isEmpty() && !vm.busy) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Chưa có đơn hàng") }
        }
        LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.orders, key = { it.id }) { o ->
                OrderCard(o, vm.orderSide, onChange = { s -> vm.changeOrder(o.id, s) }, onReview = { reviewing = o })
            }
        }
    }
    reviewing?.let { o ->
        ReviewDialog(o, onDismiss = { reviewing = null }) { stars, comment -> vm.review(o.id, stars, comment); reviewing = null }
    }
}

// Các bước chuyển trạng thái server cho phép (khớp routes.js)
private fun nextActions(o: Order, side: String): List<Pair<String, String>> = when (side) {
    "seller" -> when (o.status) {
        "pending" -> listOf("confirmed" to "Xác nhận", "cancelled" to "Từ chối")
        "confirmed" -> listOf("shipping" to "Giao hàng", "cancelled" to "Hủy")
        "shipping" -> listOf("completed" to "Hoàn tất")
        else -> emptyList()
    }
    else -> when {
        o.status == "pending" -> listOf("cancelled" to "Hủy đơn")
        o.status == "shipping" -> listOf("completed" to "Đã nhận hàng")
        o.status == "confirmed" && o.shipping?.method == "meet" -> listOf("completed" to "Đã nhận hàng")
        else -> emptyList()
    }
}

private fun payTag(o: Order) = if (o.payment != "vnpay") "" else when (o.paymentStatus) {
    "paid" -> " (Đã thanh toán)"
    "failed" -> " (Thanh toán thất bại)"
    else -> " (Chờ thanh toán)"
}

@Composable
fun OrderCard(o: Order, side: String, onChange: (String) -> Unit, onReview: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val other = if (side == "seller") o.buyer else o.seller
            Text("${if (side == "seller") "Người mua" else "Người bán"}: ${other?.name ?: other?.username ?: "-"}", fontWeight = FontWeight.Medium)
            o.items.orEmpty().forEach { Text("• ${it.title} — ${money(it.price)}", style = MaterialTheme.typography.bodyMedium) }
            Text("Tổng: ${money(o.total)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Thanh toán: ${PAYMENT_NAME[o.payment] ?: o.payment ?: "-"}${payTag(o)}", style = MaterialTheme.typography.bodySmall)
            o.shipping?.takeIf { !it.address.isNullOrBlank() }?.let { Text("Giao đến: ${it.address}", style = MaterialTheme.typography.bodySmall) }
            Text("Trạng thái: ${ORDER_STATUS[o.status] ?: o.status}")

            val acts = nextActions(o, side)
            val canReview = side == "buyer" && o.status == "completed" && !o.reviewed
            if (acts.isNotEmpty() || canReview) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    acts.forEach { (st, label) ->
                        if (st == "cancelled") OutlinedButton({ onChange(st) }) { Text(label) }
                        else Button({ onChange(st) }) { Text(label) }
                    }
                    if (canReview) Button(onReview) { Text("Đánh giá") }
                }
            }
            if (side == "buyer" && o.reviewed) Text("✓ Bạn đã đánh giá đơn này", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ReviewDialog(o: Order, onDismiss: () -> Unit, onSend: (Int, String) -> Unit) {
    var stars by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Đánh giá ${o.seller?.name ?: o.seller?.username ?: "người bán"}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StarRow(stars, 36) { stars = it }
                OutlinedTextField(comment, { comment = it.take(500) }, label = { Text("Nhận xét (không bắt buộc)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton({ onSend(stars, comment) }) { Text("Gửi đánh giá") } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } }
    )
}
