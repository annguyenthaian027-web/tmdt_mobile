package com.example.chodocu

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.io.IOException
import java.lang.reflect.Type

interface ApiService {
    // --- tài khoản ---
    @POST("auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse
    @POST("auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @PUT("me") suspend fun updateMe(@Body body: ProfileRequest): User
    @GET("users/{username}") suspend fun userProfile(@Path("username") username: String): SellerProfile

    // --- sản phẩm ---
    @GET("categories") suspend fun categories(): CategoriesResponse
    @GET("products") suspend fun products(
        @Query("q") q: String? = null,
        @Query("category") category: String? = null,
        @Query("location") location: String? = null,
        @Query("condition") condition: String? = null,
        @Query("min") min: Long? = null,
        @Query("max") max: Long? = null,
        @Query("sort") sort: String? = null,
        @Query("seller") seller: String? = null,
        @Query("page") page: Int = 1
    ): ProductsResponse
    @GET("products/{id}") suspend fun product(@Path("id") id: String): ProductDetail
    @GET("my/products") suspend fun myProducts(): List<Product>

    @Multipart @POST("products")
    suspend fun createProduct(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part images: List<MultipartBody.Part>
    ): ResponseBody
    @Multipart @PUT("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part images: List<MultipartBody.Part>
    ): ResponseBody
    @DELETE("products/{id}") suspend fun deleteProduct(@Path("id") id: String): OkResponse
    @PATCH("products/{id}/sold") suspend fun markSold(@Path("id") id: String): ResponseBody
    @POST("products/{id}/vip") suspend fun boost(@Path("id") id: String, @Body body: VipRequest): ResponseBody

    // --- giỏ hàng / đơn hàng ---
    @GET("cart") suspend fun cart(): List<Product>
    @POST("cart/{id}") suspend fun addToCart(@Path("id") id: String): OkResponse
    @DELETE("cart/{id}") suspend fun removeFromCart(@Path("id") id: String): OkResponse
    @POST("orders") suspend fun createOrder(@Body body: OrderRequest): ResponseBody
    @POST("orders/create_payment_url") suspend fun createPayment(@Body body: PaymentUrlRequest): PaymentUrlResponse
    @GET("orders") suspend fun orders(@Query("role") role: String): List<Order>
    @PATCH("orders/{id}/status") suspend fun updateOrderStatus(@Path("id") id: String, @Body body: StatusRequest): ResponseBody

    // --- đánh giá / báo cáo ---
    @POST("reviews") suspend fun review(@Body body: ReviewRequest): ResponseBody
    @POST("reports") suspend fun report(@Body body: ReportRequest): ResponseBody
}

// Chấp nhận cả "seller": "abc123" lẫn "seller": { "_id": "...", "name": "..." }
private class UserRefDeserializer : JsonDeserializer<UserRef> {
    private fun JsonObject.str(k: String): String? = get(k)?.takeIf { !it.isJsonNull }?.asString
    override fun deserialize(json: JsonElement, t: Type, c: JsonDeserializationContext): UserRef =
        if (json.isJsonObject) json.asJsonObject.let { UserRef(it.str("_id"), it.str("username"), it.str("name"), it.str("phone")) }
        else UserRef(id = json.asString)
}

val gson: Gson = GsonBuilder().registerTypeAdapter(UserRef::class.java, UserRefDeserializer()).create()

object ApiClient {
    @Volatile var token: String? = null

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val b = chain.request().newBuilder()
            token?.let { b.addHeader("Authorization", "Bearer $it") }
            chain.proceed(b.build())
        }
        .build()

    val service: ApiService = Retrofit.Builder()
        .baseUrl("$BASE_URL/api/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(ApiService::class.java)
}

// Đổi lỗi kỹ thuật thành thông báo tiếng Việt để hiện cho người dùng
fun Throwable.friendly(): String = when (this) {
    is HttpException -> try {
        JSONObject(response()?.errorBody()?.string() ?: "").optString("message").ifBlank { "Lỗi ${code()}" }
    } catch (e: Exception) { "Lỗi ${code()}" }
    is IOException -> "Không kết nối được máy chủ. Hãy chắc chắn server đang chạy (npm run dev)."
    else -> message ?: "Đã có lỗi xảy ra"
}
