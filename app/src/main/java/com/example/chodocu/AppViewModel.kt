package com.example.chodocu

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val api get() = ApiClient.service

    // ---- trạng thái chung ----
    var token by mutableStateOf<String?>(null); private set
    var user by mutableStateOf<User?>(null); private set
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false); private set
    val loggedIn get() = token != null

    // ---- trang chủ (lọc + phân trang) ----
    var categories by mutableStateOf<List<String>>(emptyList()); private set
    var conditions by mutableStateOf(listOf("Mới 99%", "Như mới", "Đã dùng", "Có xước/lỗi")); private set
    var products by mutableStateOf<List<Product>>(emptyList()); private set
    var total by mutableStateOf(0); private set
    var query by mutableStateOf("")
    var category by mutableStateOf<String?>(null); private set
    var filters by mutableStateOf(Filters()); private set
    private var page = 1
    private var loadingMore = false

    // ---- chi tiết / người bán ----
    var detail by mutableStateOf<ProductDetail?>(null); private set
    var seller by mutableStateOf<SellerProfile?>(null); private set
    var sellerProducts by mutableStateOf<List<Product>>(emptyList()); private set

    // ---- giỏ hàng / đơn hàng / tin của tôi ----
    var cart by mutableStateOf<List<Product>>(emptyList()); private set
    var orders by mutableStateOf<List<Order>>(emptyList()); private set
    var orderSide by mutableStateOf("buyer"); private set
    var myProducts by mutableStateOf<List<Product>>(emptyList()); private set
    var paymentUrl by mutableStateOf<String?>(null)

    init {
        token = prefs.getString("token", null)
        ApiClient.token = token
        prefs.getString("user", null)?.let { user = gson.fromJson(it, User::class.java) }
    }

    private fun call(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true
        try { block() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { message = e.friendly() }
        finally { busy = false }
    }

    private fun saveUser(u: User) {
        user = u
        prefs.edit().putString("user", gson.toJson(u)).apply()
    }

    private fun saveSession(r: AuthResponse) {
        token = r.token; ApiClient.token = r.token
        prefs.edit().putString("token", r.token).apply()
        saveUser(r.user)
    }

    // ================= PHẦN 0: tài khoản =================
    fun login(username: String, password: String, onOk: () -> Unit) = call {
        if (username.isBlank() || password.isBlank()) { message = "Vui lòng nhập tài khoản và mật khẩu"; return@call }
        saveSession(api.login(LoginRequest(username.trim(), password))); onOk()
    }

    fun register(username: String, password: String, name: String, phone: String, onOk: () -> Unit) = call {
        if (username.isBlank() || password.isBlank() || name.isBlank()) { message = "Vui lòng điền đủ họ tên, tên đăng nhập, mật khẩu"; return@call }
        saveSession(api.register(RegisterRequest(username.trim(), password, name.trim(), phone.trim()))); onOk()
    }

    fun logout() {
        token = null; user = null; ApiClient.token = null
        cart = emptyList(); orders = emptyList(); myProducts = emptyList(); products = emptyList()
        detail = null; seller = null; paymentUrl = null
        query = ""; category = null; filters = Filters()
        prefs.edit().clear().apply()
    }

    // ================= PHẦN 5: sửa hồ sơ =================
    fun updateProfile(name: String, phone: String, email: String, address: String, onOk: () -> Unit) = call {
        if (name.isBlank()) { message = "Họ tên không được để trống"; return@call }
        saveUser(api.updateMe(ProfileRequest(name.trim(), phone.trim(), email.trim(), address.trim())))
        message = "Đã lưu thông tin"; onOk()
    }

    // ================= PHẦN 1: tìm kiếm, lọc, phân trang =================
    fun loadCategories() = call {
        val r = api.categories()
        categories = r.categories.orEmpty()
        r.conditions?.takeIf { it.isNotEmpty() }?.let { conditions = it }
    }

    private suspend fun fetchProducts(p: Int) = api.products(
        q = query.trim().ifBlank { null }, category = category,
        location = filters.location, condition = filters.condition,
        min = filters.min.toLongOrNull(), max = filters.max.toLongOrNull(),
        sort = filters.sort, page = p
    )

    fun search(cat: String? = category, f: Filters = filters) = call {
        category = cat; filters = f; page = 1
        val r = fetchProducts(1)
        products = r.items; total = r.total
    }

    fun loadMore() {
        if (loadingMore || products.isEmpty() || products.size >= total) return
        loadingMore = true
        viewModelScope.launch {
            try {
                val r = fetchProducts(page + 1)
                page += 1; total = r.total
                products = (products + r.items).distinctBy { it.id }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { message = e.friendly() }
            finally { loadingMore = false }
        }
    }

    // ================= chi tiết + PHẦN 4: người bán / báo cáo =================
    fun loadDetail(id: String) = call { detail = null; detail = api.product(id) }

    fun loadSeller(username: String) = call {
        seller = null; sellerProducts = emptyList()
        seller = api.userProfile(username)
        sellerProducts = api.products(seller = username).items
    }

    fun report(productId: String, reason: String, note: String) = call {
        api.report(ReportRequest(productId, reason, note)).close()
        message = "Đã gửi báo cáo, cảm ơn bạn!"
    }

    // ================= giỏ hàng =================
    fun addToCart(id: String) = call { api.addToCart(id); message = "Đã thêm vào giỏ hàng" }
    fun loadCart() = call { cart = api.cart() }
    fun removeFromCart(id: String) = call { api.removeFromCart(id); cart = api.cart() }

    // ================= đặt hàng (COD / chuyển khoản) =================
    fun checkout(name: String, phone: String, address: String, method: String, payment: String, onOk: () -> Unit) = call {
        if (method != "meet" && address.isBlank()) { message = "Cần nhập địa chỉ nhận hàng"; return@call }
        api.createOrder(OrderRequest(method, address.trim(), name.trim(), phone.trim(), payment, cart.map { it.id })).close()
        cart = emptyList(); message = "Đặt hàng thành công!"; onOk()
    }

    // ================= PHẦN 6: VNPAY =================
    fun startVnpay(name: String, phone: String, address: String, method: String, onOk: () -> Unit) = call {
        if (method != "meet" && address.isBlank()) { message = "Cần nhập địa chỉ nhận hàng"; return@call }
        val r = api.createPayment(PaymentUrlRequest(method, address.trim(), name.trim(), phone.trim()))
        paymentUrl = r.paymentUrl
        cart = emptyList(); onOk()
    }

    // ================= đơn hàng + PHẦN 4: đánh giá =================
    fun loadOrders(side: String = orderSide) = call { orderSide = side; orders = api.orders(side) }

    fun changeOrder(id: String, status: String) = call {
        api.updateOrderStatus(id, StatusRequest(status)).close()
        orders = api.orders(orderSide)
    }

    fun review(orderId: String, rating: Int, comment: String) = call {
        api.review(ReviewRequest(orderId, rating, comment.trim())).close()
        message = "Cảm ơn bạn đã đánh giá!"
        orders = api.orders(orderSide)
    }

    // ================= PHẦN 2 + 3: đăng tin, quản lý tin =================
    fun loadMyProducts() = call { myProducts = api.myProducts() }

    fun saveProduct(ctx: Context, editId: String?, f: ProductForm, uris: List<Uri>, onOk: () -> Unit) = call {
        val price = f.price.toLongOrNull() ?: -1L
        when {
            f.title.isBlank() -> { message = "Vui lòng nhập tiêu đề"; return@call }
            price < 0 -> { message = "Giá không hợp lệ"; return@call }
            f.category.isBlank() -> { message = "Vui lòng chọn danh mục"; return@call }
            f.condition.isBlank() -> { message = "Vui lòng chọn tình trạng"; return@call }
            editId == null && uris.isEmpty() -> { message = "Hãy chọn ít nhất 1 ảnh"; return@call }
        }
        val fields = mapOf(
            "title" to f.title.trim().asTextBody(),
            "category" to f.category.asTextBody(),
            "price" to price.toString().asTextBody(),
            "description" to f.description.trim().asTextBody(),
            "condition" to f.condition.asTextBody(),
            "percentNew" to f.percentNew.toString().asTextBody(),
            "location" to f.location.asTextBody(),
            "phone" to f.phone.trim().asTextBody()
        )
        val parts = withContext(Dispatchers.IO) { uris.take(5).mapIndexedNotNull { i, u -> uriToPart(ctx, u, i) } }
        val res = if (editId == null) api.createProduct(fields, parts) else api.updateProduct(editId, fields, parts)
        res.close()
        myProducts = api.myProducts()
        val admin = user?.role == "admin"
        message = when {
            editId == null && admin -> "Đã đăng tin"
            editId == null -> "Đã đăng tin, vui lòng chờ Admin duyệt"
            admin -> "Đã cập nhật tin"
            else -> "Đã cập nhật, tin sẽ được duyệt lại"
        }
        onOk()
    }

    fun deleteProduct(id: String) = call {
        api.deleteProduct(id); myProducts = api.myProducts(); message = "Đã xóa tin"
    }

    fun markSold(id: String) = call {
        api.markSold(id).close(); myProducts = api.myProducts(); message = "Đã đánh dấu đã bán"
    }

    fun boost(id: String, days: Int) = call {
        api.boost(id, VipRequest(days)).close(); myProducts = api.myProducts(); message = "Đã đẩy tin lên đầu ($days ngày)"
    }
}
