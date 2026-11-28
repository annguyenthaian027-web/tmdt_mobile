@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.chodocu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

// ---------------- Đăng nhập / Đăng ký ----------------
@Composable
fun LoginScreen(vm: AppViewModel, onLoggedIn: () -> Unit) {
    var reg by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("♻️ Chợ Đồ Cũ", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        if (reg) {
            OutlinedTextField(name, { name = it }, label = { Text("Họ và tên") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(username, { username = it }, label = { Text("Tên đăng nhập") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(password, { password = it }, label = { Text("Mật khẩu") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        if (reg) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                if (reg) vm.register(username, password, name, phone, onLoggedIn) else vm.login(username, password, onLoggedIn)
            },
            enabled = !vm.busy, modifier = Modifier.fillMaxWidth()
        ) { Text(if (vm.busy) "Đang xử lý..." else if (reg) "Tạo tài khoản" else "Đăng nhập") }
        TextButton({ reg = !reg }) { Text(if (reg) "Đã có tài khoản? Đăng nhập" else "Chưa có tài khoản? Đăng ký") }
        Text("Tài khoản mẫu: nguoidung / 123456", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ---------------- Tài khoản ----------------
@Composable
fun ProfileScreen(vm: AppViewModel, onEdit: () -> Unit, onMyProducts: () -> Unit, onSell: () -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Tài khoản", style = MaterialTheme.typography.titleLarge)
        Text(vm.user?.name ?: "", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("@${vm.user?.username ?: ""}")
        vm.user?.email?.takeIf { it.isNotBlank() }?.let { Text("Email: $it") }
        vm.user?.phone?.takeIf { it.isNotBlank() }?.let { Text("SĐT: $it") }
        vm.user?.address?.takeIf { it.isNotBlank() }?.let { Text("Địa chỉ: $it") }
        if (vm.user?.role == "admin") Text("Quyền: Quản trị viên")
        Spacer(Modifier.height(12.dp))
        Button(onSell, Modifier.fillMaxWidth()) { Text("Đăng bán sản phẩm") }
        OutlinedButton(onMyProducts, Modifier.fillMaxWidth()) { Text("Tin đăng của tôi") }
        OutlinedButton(onEdit, Modifier.fillMaxWidth()) { Text("Sửa thông tin cá nhân") }
        OutlinedButton({ vm.logout(); onLogout() }, Modifier.fillMaxWidth()) { Text("Đăng xuất") }
    }
}

// ---------------- PHẦN 5: Sửa thông tin cá nhân ----------------
@Composable
fun EditProfileScreen(vm: AppViewModel, onBack: () -> Unit) {
    var name by remember { mutableStateOf(vm.user?.name.orEmpty()) }
    var phone by remember { mutableStateOf(vm.user?.phone.orEmpty()) }
    var email by remember { mutableStateOf(vm.user?.email.orEmpty()) }
    var address by remember { mutableStateOf(vm.user?.address.orEmpty()) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Thông tin cá nhân") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } })
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Tên đăng nhập: @${vm.user?.username.orEmpty()} (không đổi được)", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(name, { name = it }, label = { Text("Họ và tên") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(phone, { phone = it }, label = { Text("Số điện thoại") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(address, { address = it }, label = { Text("Địa chỉ") }, modifier = Modifier.fillMaxWidth())
            Button({ vm.updateProfile(name, phone, email, address, onBack) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (vm.busy) "Đang lưu..." else "Lưu thay đổi")
            }
        }
    }
}

// ---------------- PHẦN 4: Trang người bán + đánh giá ----------------
@Composable
fun SellerScreen(vm: AppViewModel, username: String, onBack: () -> Unit, onOpen: (String) -> Unit) {
    LaunchedEffect(username) { vm.loadSeller(username) }
    val s = vm.seller?.takeIf { it.user.username == username }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Người bán") },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } })
    }) { pad ->
        if (s == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(Modifier.padding(pad), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text(s.user.name ?: s.user.username.orEmpty(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("@${s.user.username.orEmpty()} · Tham gia ${formatDate(s.user.joined)}", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                if (s.count > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                    StarRow(Math.round(s.avg).toInt()); Text("  ${s.avg}/5 (${s.count} đánh giá)")
                } else Text("Chưa có đánh giá nào")
            }
            if (vm.sellerProducts.isNotEmpty()) {
                item { Text("Đang bán (${vm.sellerProducts.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(vm.sellerProducts, key = { it.id }) { p -> Box(Modifier.width(160.dp)) { ProductCard(p) { onOpen(p.id) } } }
                    }
                }
            }
            item { Text("Đánh giá từ người mua", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            val reviews = s.reviews.orEmpty()
            if (reviews.isEmpty()) item { Text("Chưa có đánh giá") }
            items(reviews) { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StarRow(r.rating, 16)
                            Text("  ${r.from?.name ?: r.from?.username ?: "Ẩn danh"} · ${formatDate(r.createdAt)}", style = MaterialTheme.typography.bodySmall)
                        }
                        r.comment?.takeIf { it.isNotBlank() }?.let { Text(it) }
                    }
                }
            }
        }
    }
}
