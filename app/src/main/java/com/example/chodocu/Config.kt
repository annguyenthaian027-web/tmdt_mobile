package com.example.chodocu

// 10.0.2.2 = "localhost của máy tính" khi chạy trên máy ảo (emulator) Android Studio.
// Điện thoại thật: đổi thành IP LAN của máy tính, ví dụ "http://192.168.1.10:5000"
const val BASE_URL = "http://10.0.2.2:5000"

val LOCS = listOf("TP. Hồ Chí Minh", "Hà Nội", "Đà Nẵng", "Cần Thơ", "Hải Phòng", "Khác")

// Dữ liệu mẫu lưu ảnh dạng http://localhost:5000/uploads/... -> đổi sang BASE_URL để máy ảo tải được
// Ảnh sản phẩm mẫu (seed-<id>-<số>.jpg) đã được gói sẵn trong app: app/src/main/assets/anh/
private val BUNDLED_IMAGES = setOf(
    "seed-1-1.jpg", "seed-1-2.jpg", "seed-2-1.jpg", "seed-2-2.jpg", "seed-3-1.jpg", "seed-4-1.jpg", "seed-4-2.jpg", "seed-5-1.jpg", "seed-6-1.jpg", "seed-6-2.jpg", "seed-7-1.jpg", "seed-7-2.jpg", "seed-8-1.jpg", "seed-8-2.jpg", "seed-9-1.jpg", "seed-10-1.jpg", "seed-11-1.jpg", "seed-12-1.jpg", "seed-13-1.jpg", "seed-14-1.jpg", "seed-15-1.jpg", "seed-16-1.jpg", "seed-16-2.jpg", "seed-17-1.jpg", "seed-18-1.jpg", "seed-19-1.jpg", "seed-20-1.jpg", "seed-21-1.jpg", "seed-22-1.jpg", "seed-23-1.jpg", "seed-23-2.jpg", "seed-24-1.jpg", "seed-25-1.jpg", "seed-26-1.jpg", "seed-27-1.jpg", "seed-27-2.jpg", "seed-28-1.jpg", "seed-28-2.jpg", "seed-29-1.jpg", "seed-30-1.jpg"
)

fun fixUrl(u: String?): String? {
    if (u.isNullOrBlank()) return null
    // Nếu tên file trùng với ảnh đã gói trong app (bất kể đuôi .svg/.jpg/.png...) thì dùng ảnh trong app
    val base = u.substringAfterLast('/').substringBefore('?').substringBeforeLast('.', "")
    if ("$base.jpg" in BUNDLED_IMAGES) return "file:///android_asset/anh/$base.jpg"
    return when {
        u.startsWith("/uploads/") -> BASE_URL + u
        Regex("^https?://(localhost|127\\.0\\.0\\.1)(:\\d+)?/.*").matches(u) ->
            BASE_URL + "/" + u.substringAfter("://").substringAfter("/")
        u.startsWith("http") || u.startsWith("data:") -> u
        else -> "$BASE_URL/assets/" + u.removePrefix("/").removePrefix("assets/")
    }
}

// "2026-11-23T09:39:00.000Z" -> "23/11/2026"
fun formatDate(iso: String?): String =
    if (iso.isNullOrBlank() || iso.length < 10) "" else iso.take(10).split("-").reversed().joinToString("/")
