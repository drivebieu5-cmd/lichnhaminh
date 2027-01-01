# Lịch Nhà Mình

Ứng dụng Android Kotlin hỗ trợ bản tin gia đình buổi sáng.

## Tính năng trong mã nguồn
- Bản tin đọc bằng Android Text-to-Speech, liệt kê các giọng tiếng Việt có sẵn trên thiết bị và cho nghe thử.
- Điều chỉnh giọng, tốc độ, cao độ và âm lượng.
- Dự báo thời tiết nhiều ngày, tìm địa điểm, lưu dữ liệu gần nhất và cập nhật nền theo cấu hình.
- Lịch âm/dương Việt Nam.
- Thời khóa biểu riêng cho hai hồ sơ học sinh.
- Lịch đọc buổi sáng mặc định 06:20, có thể tùy chỉnh và khôi phục sau khi khởi động lại.
- Giao diện Compose tiếng Việt.

## Build
Mở dự án bằng Android Studio hoặc chạy:

```bash
./gradlew assembleDebug
```

APK debug đầu ra: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions workflow **Android APK** sẽ build APK khi có commit lên nhánh `main` hoặc khi được chạy thủ công. Artifact được đặt tên `lichnhaminh1.apk`.

## Lưu ý
- Danh sách giọng đọc phụ thuộc engine TTS và dữ liệu giọng đã cài trên điện thoại.
- Thời tiết cần Internet để cập nhật; khi mất mạng ứng dụng dùng dữ liệu đã lưu gần nhất.
- Cần cấp quyền thông báo và quyền báo thức chính xác nếu Android yêu cầu. MIUI có thể cần cho phép tự khởi động/chạy nền để bảo đảm lịch đọc đúng giờ.
