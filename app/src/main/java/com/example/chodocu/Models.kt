package com.example.chodocu

import java.text.NumberFormat
import java.util.Locale
import com.google.gson.annotations.SerializedName

data class User(
    val id: String? = null,
    val username: String? = null,
    val email: String? = null,
    val name: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val role: String? = null
)

// Server có chỗ trả object (đã populate), có chỗ trả mỗi id -> Api.kt có deserializer chấp nhận cả hai
data class UserRef(
    @SerializedName("_id") val id: String? = null,
    val username: String? = null,
    val name: String? = null,
    val phone: String? = null
)

data class Product(
    @SerializedName("_id") val id: String,
    val title: String? = null,
    val category: String? = null,
    val price: Long = 0,
    val description: String? = null,
    val condition: String? = null,
    val percentNew: Int? = null,
    val location: String? = null,
    val phone: String? = null,
    val images: List<String>? = null,
    val seller: UserRef? = null,
    val status: String? = null,
    val rejectReason: String? = null,
    val vip: Boolean? = null
) {
    val firstImage: String? get() = fixUrl(images?.firstOrNull())
}

data class SellerRating(val avg: Double = 0.0, val count: Int = 0)
data class ProductDetail(val product: Product, val seller: SellerRating? = null, val related: List<Product>? = null)

data class AuthResponse(val token: String, val user: User)
data class LoginRequest(val username: String, val password: String)
data class RegisterRequest(val username: String, val password: String, val name: String, val phone: String)
data class ProfileRequest(val name: String, val phone: String, val email: String, val address: String)
data class CategoriesResponse(val categories: List<String>? = null, val conditions: List<String>? = null)
data class ProductsResponse(val items: List<Product> = emptyList(), val total: Int = 0, val page: Int = 1)
data class OkResponse(val ok: Int? = null)
data class VipRequest(val days: Int)

data class OrderItem(val title: String? = null, val price: Long = 0)
data class Shipping(val method: String? = null, val fee: Long = 0, val recipientName: String? = null, val phone: String? = null, val address: String? = null)
data class Order(
    @SerializedName("_id") val id: String,
    val items: List<OrderItem>? = null,
    val shipping: Shipping? = null,
    val payment: String? = null,
    val paymentStatus: String? = null,
    val total: Long = 0,
    val status: String = "pending",
    val seller: UserRef? = null,
    val buyer: UserRef? = null,
    val reviewed: Boolean = false
)
data class OrderRequest(
    val shippingMethod: String, val address: String, val recipientName: String,
    val phone: String, val payment: String, val productIds: List<String>
)
data class StatusRequest(val status: String)

data class PaymentUrlRequest(
    val shippingMethod: String, val address: String, val recipientName: String, val phone: String,
    val language: String = "vn", val bankCode: String = ""
)
data class PaymentUrlResponse(val paymentUrl: String, val amount: Long = 0)

data class ReviewRequest(val orderId: String, val rating: Int, val comment: String)
data class ReportRequest(val productId: String, val reason: String, val note: String)

data class Review(val rating: Int = 0, val comment: String? = null, val createdAt: String? = null, val from: UserRef? = null)
data class SellerUser(val username: String? = null, val name: String? = null, val phone: String? = null, val joined: String? = null)
data class SellerProfile(val user: SellerUser, val avg: Double = 0.0, val count: Int = 0, val reviews: List<Review>? = null)

// Bộ lọc trang chủ
data class Filters(
    val sort: String? = null,        // null = mới nhất, "lo" = giá tăng, "hi" = giá giảm
    val condition: String? = null,
    val location: String? = null,
    val min: String = "",
    val max: String = ""
) {
    val activeCount get() = listOf(sort, condition, location, min.ifBlank { null }, max.ifBlank { null }).count { it != null }
}

// Dữ liệu form đăng / sửa tin
data class ProductForm(
    val title: String, val category: String, val price: String, val description: String,
    val condition: String, val percentNew: Int, val location: String, val phone: String
)

fun money(v: Long): String = NumberFormat.getNumberInstance(Locale("vi", "VN")).format(v) + " đ"

val ORDER_STATUS = mapOf(
    "pending" to "Chờ xác nhận", "confirmed" to "Đã xác nhận", "shipping" to "Đang giao",
    "completed" to "Hoàn tất", "cancelled" to "Đã hủy"
)
val PRODUCT_STATUS = mapOf(
    "pending" to "Chờ Admin duyệt", "approved" to "Đang bán", "rejected" to "Bị từ chối",
    "reserved" to "Đang có khách đặt", "sold" to "Đã bán"
)
val SHIPPING_FEE = mapOf("meet" to 0L, "standard" to 30000L, "express" to 50000L)
val SHIPPING_NAME = mapOf("meet" to "Gặp trực tiếp", "standard" to "Giao tiêu chuẩn", "express" to "Giao nhanh")
val PAYMENT_NAME = mapOf("cod" to "Tiền mặt khi nhận hàng", "bank" to "Chuyển khoản", "vnpay" to "VNPAY")
val REPORT_REASONS = listOf("Lừa đảo", "Hàng cấm", "Sai thông tin", "Trùng tin", "Khác")

val VNPAY_MSG = mapOf(
    "00" to "Giao dịch thành công", "05" to "Tài khoản không đủ số dư", "06" to "Sai mật khẩu xác thực (OTP)",
    "07" to "Giao dịch bị nghi ngờ gian lận", "09" to "Thẻ/Tài khoản chưa đăng ký InternetBanking",
    "10" to "Xác thực sai quá 3 lần", "11" to "Đã hết hạn chờ thanh toán", "12" to "Thẻ/Tài khoản bị khóa",
    "24" to "Bạn đã hủy giao dịch", "65" to "Vượt hạn mức giao dịch trong ngày", "75" to "Ngân hàng đang bảo trì",
    "79" to "Nhập sai mật khẩu thanh toán quá số lần", "97" to "Chữ ký không hợp lệ", "99" to "Lỗi khác"
)
