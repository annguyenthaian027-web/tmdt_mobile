@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

// ---------------- Giỏ hàng ----------------
@Composable
fun CartScreen(vm: AppViewModel, onCheckout: () -> Unit) {
    LaunchedEffect(Unit) { vm.loadCart() }
    Column(Modifier.fillMaxSize()) {
        Text("Giỏ hàng", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(16.dp))
        if (vm.cart.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text("Giỏ hàng trống") }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.cart, key = { it.id }) { p ->
                    Card {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Img(p.firstImage, Modifier.size(72.dp).clip(MaterialTheme.shapes.small))
                            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(p.title.orEmpty(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(money(p.price), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                            IconButton({ vm.removeFromCart(p.id) }) { Icon(Icons.Default.Delete, "Xóa") }
                        }
                    }
                }
            }
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Tạm tính", style = MaterialTheme.typography.bodySmall)
                        Text(money(vm.cart.sumOf { it.price }), fontWeight = FontWeight.Bold)
                    }
                    Button(onCheckout) { Text("Đặt hàng") }
                }
            }
        }
    }
}

// ---------------- Thanh toán ----------------
@Composable
fun CheckoutScreen(vm: AppViewModel, onBack: () -> Unit, onDone: () -> Unit, onVnpay: () -> Unit) {
    var name by remember { mutableStateOf(vm.user?.name.orEmpty()) }
    var phone by remember { mutableStateOf(vm.user?.phone.orEmpty()) }
    var address by remember { mutableStateOf(vm.user?.address.orEmpty()) }
    var method by remember { mutableStateOf("meet") }
    var payment by remember { mutableStateOf("cod") }
    val sub = vm.cart.sumOf { it.price }
    val fee = SHIPPING_FEE[method] ?: 0L

    Scaffold(topBar = {
        TopAppBar(title = { Text("Đặt hàng") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Người nhận") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("Địa chỉ nhận hàng") }, modifier = Modifier.fillMaxWidth())

            Text("Hình thức nhận hàng", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            SHIPPING_NAME.forEach { (k, label) ->
                Row(Modifier.fillMaxWidth().clickable { method = k }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(method == k, { method = k })
                    val f = SHIPPING_FEE[k] ?: 0L
                    Text("$label (${if (f == 0L) "miễn phí" else money(f)})")
                }
            }
            Text("Thanh toán", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            PAYMENT_NAME.forEach { (k, label) ->
                Row(Modifier.fillMaxWidth().clickable { payment = k }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(payment == k, { payment = k })
                    Text(if (k == "vnpay") "Online qua VNPAY (ATM / QR / Thẻ)" else label)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Tạm tính: ${money(sub)}")
            Text("Phí giao: ${money(fee)}")
            Text("Tổng: ${money(sub + fee)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    if (payment == "vnpay") vm.startVnpay(name, phone, address, method, onVnpay)
                    else vm.checkout(name, phone, address, method, payment, onDone)
                },
                enabled = !vm.busy && vm.cart.isNotEmpty(), modifier = Modifier.fillMaxWidth()
            ) { Text(if (vm.busy) "Đang xử lý..." else if (payment == "vnpay") "Thanh toán qua VNPAY" else "Xác nhận đặt hàng") }
        }
    }
}

// ---------------- VNPAY: mở trang thanh toán trong WebView ----------------
private data class VnpayResult(val ok: Boolean, val code: String, val amount: String?, val txn: String?)

// Server chuyển hướng về web client dạng  http://.../#vnpay_return?ok=1&code=00&amount=...  -> bắt lại trong app
private fun parseResult(u: String): VnpayResult {
    val q = Uri.parse("http://x/?" + u.substringAfter("#vnpay_return?"))
    return VnpayResult(q.getQueryParameter("ok") == "1", q.getQueryParameter("code") ?: "99", q.getQueryParameter("amount"), q.getQueryParameter("txn"))
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VnpayScreen(vm: AppViewModel, onFinish: () -> Unit) {
    val url = vm.paymentUrl
    var result by remember { mutableStateOf<VnpayResult?>(null) }
    var confirmExit by remember { mutableStateOf(false) }

    LaunchedEffect(result) { if (result != null) vm.loadCart() } // thanh toán lỗi -> server trả hàng lại giỏ

    if (result != null) {
        val r = result!!
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (r.ok) "✅" else "❌", style = MaterialTheme.typography.displayMedium)
            Text(if (r.ok) "Thanh toán thành công!" else "Thanh toán không thành công", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(VNPAY_MSG[r.code] ?: VNPAY_MSG.getValue("99"))
            if (r.ok) {
                r.amount?.toDoubleOrNull()?.let { Text("Số tiền: ${money(it.toLong())}") }
                r.txn?.takeIf { it.isNotBlank() }?.let { Text("Mã giao dịch VNPAY: $it") }
            } else Text("Sản phẩm đã được đưa lại vào giỏ hàng.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))
            Button({ vm.paymentUrl = null; onFinish() }) { Text("Xem đơn hàng") }
        }
        return
    }
    if (url == null) { LaunchedEffect(Unit) { onFinish() }; return }

    BackHandler { confirmExit = true }
    if (confirmExit) ConfirmDialog(
        "Rời khỏi thanh toán?",
        "Đơn hàng vẫn được giữ 15 phút ở trạng thái chờ thanh toán. Bạn có thể xem lại trong mục Đơn hàng.",
        "Rời đi", onConfirm = { vm.paymentUrl = null; onFinish() }, onDismiss = { confirmExit = false }
    )

    AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
        WebView(ctx).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    val u = request.url.toString()
                    if (u.contains("#vnpay_return?")) { result = parseResult(u); return true }
                    // VNPAY gọi về returnUrl dạng http://localhost:5000/... -> đổi sang BASE_URL để máy ảo truy cập được
                    if (u.contains("/api/orders/vnpay_return")) {
                        val fixed = fixUrl(u)
                        if (fixed != null && fixed != u) { view.loadUrl(fixed); return true }
                    }
                    return false
                }
                override fun onPageStarted(view: WebView, u: String, favicon: Bitmap?) {
                    if (u.contains("#vnpay_return?")) { view.stopLoading(); result = parseResult(u) }
                }
            }
            loadUrl(url)
        }
    })
}
