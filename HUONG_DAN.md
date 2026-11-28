# App Android (Kotlin + Jetpack Compose) – Chợ Đồ Cũ  (bản đầy đủ)

App gọi trực tiếp API của server trong project TMDT, không cần sửa server.

## Các phần đã làm
| Phần | Chức năng | File chính |
|---|---|---|
| 0 | Đăng nhập, đăng ký, xem sản phẩm, giỏ hàng, đặt hàng COD/chuyển khoản, đơn mua/bán | AccountScreens, CartScreens, OrdersScreen |
| 1 | Tìm kiếm + lọc (sắp xếp, tình trạng, khu vực, khoảng giá) + cuộn tải thêm (phân trang) | HomeScreen |
| 2 | Đăng tin bán: chọn tối đa 5 ảnh từ máy, tự nén ảnh, upload multipart; sửa tin | SellScreens, Upload.kt |
| 3 | Tin đăng của tôi: xem trạng thái + lý do bị từ chối, sửa, xóa, đánh dấu đã bán, đẩy tin VIP 7/15 ngày | SellScreens |
| 4 | Đánh giá người bán (sau khi đơn hoàn tất), báo cáo tin vi phạm, trang người bán (điểm sao, review, tin đang bán), tin liên quan, gọi điện người bán | DetailScreen, OrdersScreen, AccountScreens |
| 5 | Sửa thông tin cá nhân (PUT /me) | AccountScreens |
| 6 | Thanh toán VNPAY trong WebView, tự bắt kết quả và hiện màn hình thành công/thất bại | CartScreens |

## Bước 1 — Chạy server
```
cd server
npm install
npm run dev        # cần MongoDB đang chạy; server ở http://localhost:5000
```
Tài khoản mẫu: `nguoidung / 123456` hoặc `admin / admin123`.
(Tin do người dùng thường đăng cần admin duyệt: đăng nhập admin trên web http://localhost:5173/admin.html để duyệt,
hoặc đăng nhập `admin` trong app để tin được duyệt ngay.)

## Bước 2 — Tạo project trong Android Studio
1. New Project → **Empty Activity** (loại Compose).
2. Name `ChoDoCu`, **Package name `com.example.chodocu`**, Kotlin, Minimum SDK **API 26**.
3. Xóa `MainActivity.kt` mặc định.
4. Copy **toàn bộ 13 file `.kt`** trong `src/com/example/chodocu/` vào `app/src/main/java/com/example/chodocu/`.
   (Nếu bạn đã dùng bản trước: xóa hết file cũ trong thư mục đó rồi copy lại, vì có file đổi tên/gộp.)

## Bước 3 — Thư viện (`app/build.gradle.kts`, khối `dependencies`)
```kotlin
implementation("com.squareup.retrofit2:retrofit:2.11.0")
implementation("com.squareup.retrofit2:converter-gson:2.11.0")
implementation("com.squareup.okhttp3:okhttp:4.12.0")
implementation("io.coil-kt:coil-compose:2.7.0")
implementation("io.coil-kt:coil-svg:2.7.0")
implementation("androidx.navigation:navigation-compose:2.8.4")
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
```
Bấm **Sync Now**. (Bản này không cần thêm thư viện mới so với bản trước.)

## Bước 4 — AndroidManifest.xml
```xml
<uses-permission android:name="android.permission.INTERNET" />

<application
    android:usesCleartextTraffic="true"
    ... >
```

## Bước 5 — Chạy
Tạo máy ảo (Tools → Device Manager) rồi bấm Run ▶. Máy ảo gọi server qua `10.0.2.2:5000` (đã đặt trong `Config.kt`).
Điện thoại thật: đổi `BASE_URL` thành `http://IP-máy-tính:5000`, cùng Wi-Fi, mở cổng 5000 trên Firewall.

## Cấu hình VNPAY (phần 6)
1. Đăng ký tài khoản sandbox: https://sandbox.vnpayment.vn/devreg/ → nhận `TMN Code` và `Hash Secret` qua email.
2. Điền vào `server/.env`:
   ```
   VNP_TMN_CODE=...
   VNP_HASH_SECRET=...
   ```
   (không cần đổi `VNP_RETURN_URL`; app tự đổi `localhost` thành `10.0.2.2` khi VNPAY chuyển hướng về.)
3. Khởi động lại server. Trong app: Đặt hàng → chọn **VNPAY** → thanh toán bằng thẻ test ngân hàng NCB mà VNPAY cung cấp
   trong tài liệu sandbox.
4. Nếu chưa cấu hình, app sẽ báo: "Chưa cấu hình VNP_TMN_CODE / VNP_HASH_SECRET trong server/.env".
Lưu ý: số tiền VNPAY phải từ 5.000đ trở lên; đơn chờ thanh toán quá 15 phút sẽ tự hủy và hàng quay lại giỏ.

## Cách thử nhanh từng phần
- Phần 1: Trang chủ → nút **Lọc** → chọn "Giá thấp → cao" → Áp dụng; cuộn xuống cuối để tải thêm.
- Phần 2: Trang chủ → **Đăng bán** → chọn ảnh, điền form → Đăng tin.
- Phần 3: Tài khoản → **Tin đăng của tôi**. Đăng nhập `admin` để tin tự được duyệt và thử "Đẩy tin", "Đã bán".
- Phần 4: Đăng nhập 2 tài khoản (mua / bán). Người bán xác nhận → giao hàng → hoàn tất; người mua bấm **Đánh giá**.
- Phần 5: Tài khoản → Sửa thông tin cá nhân.
- Phần 6: xem mục cấu hình VNPAY ở trên.

## Lỗi thường gặp
- "Không kết nối được máy chủ": server/MongoDB chưa chạy hoặc sai `BASE_URL`.
- Ảnh không hiện: thiếu `coil-svg` (ảnh mẫu là SVG).
- `Cleartext HTTP traffic not permitted`: thiếu `usesCleartextTraffic="true"`.
- Chọn ảnh xong đăng lỗi: server giới hạn 5 ảnh, mỗi ảnh ≤ 5MB (app đã tự nén).
- "Không thể đẩy tin này": chỉ đẩy được tin đang ở trạng thái **Đang bán**.

## Cấu trúc code
| File | Vai trò |
|---|---|
| Config.kt | BASE_URL, danh sách khu vực, sửa link ảnh localhost |
| Models.kt | Data class khớp JSON server + bảng nhãn tiếng Việt |
| Api.kt | Retrofit (tất cả endpoint), JWT, dịch lỗi |
| Upload.kt | Thu nhỏ + nén ảnh, dựng multipart |
| AppViewModel.kt | Toàn bộ trạng thái + logic gọi API |
| Components.kt | Img, ProductCard, ChipRow, Dropdown, StarRow, ConfirmDialog |
| HomeScreen / DetailScreen / CartScreens / OrdersScreen / SellScreens / AccountScreens | Các màn hình |
| MainActivity.kt | Điều hướng + thanh tab |
