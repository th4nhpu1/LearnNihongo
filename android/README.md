# LearnNihongo cho Android

Kiến trúc: [docs/android-architecture.md](../docs/android-architecture.md). Giao diện: [DESIGN.md](../DESIGN.md).

## Cần có

- Android Studio (dùng JDK đi kèm, JDK 21).
- Android SDK: platform 36, build-tools 36.
- Lần build đầu cần mạng để Gradle tải thư viện. Ứng dụng không dùng mạng (không có quyền `INTERNET`).

## Build

Mở thư mục `android/` bằng Android Studio như một dự án riêng. Android Studio tự tạo `local.properties`.

Nếu build bằng dòng lệnh, trỏ `JAVA_HOME` vào thư mục `jbr` trong thư mục cài Android Studio (JDK mới hơn 21 có thể làm Gradle lỗi), và đặt `ANDROID_HOME` hoặc ghi `sdk.dir=...` vào `local.properties`. Ví dụ với PowerShell:

```powershell
$env:JAVA_HOME = "<thư mục Android Studio>\jbr"
.\gradlew.bat :app:assembleDebug
```

File cài đặt: `app/build/outputs/apk/debug/app-debug.apk`.

## Cài lên điện thoại

1. Trên điện thoại (Android 13 trở lên): Cài đặt, Giới thiệu, Thông tin phần mềm, bấm "Số bản dựng" 7 lần để bật Tùy chọn nhà phát triển, rồi bật "Gỡ lỗi USB".
2. Cắm cáp, chọn "Cho phép" khi điện thoại hỏi.
3. Chạy `.\gradlew.bat :app:installDebug`, hoặc `adb install -r app\build\outputs\apk\debug\app-debug.apk`.

Không có cáp: chép file APK vào điện thoại, mở file và cho phép cài từ nguồn đó. Trên Samsung có thể phải tắt "Trình chặn tự động" (Auto Blocker) trong lúc cài.

## Bản debug có thêm hai biểu tượng

- **Kiểm tra máy**: giọng đọc và nhận dạng tiếng Nhật trên máy. Chạy trước tiên trên điện thoại mới, bấm "Sao chép kết quả" để gửi lại.
  - Nếu chưa có giọng đọc: bấm "Cài giọng đọc", cài tiếng Nhật, rồi "Kiểm tra lại".
  - Nếu chưa có gói nhận dạng: bấm "Tải gói nhận dạng tiếng Nhật".
- **Thư viện thành phần**: mọi thành phần giao diện, và nút mở ứng dụng với dữ liệu mẫu (mất khi ứng dụng bị đóng).

## Widget màn hình chính

Widget 2x2 hiện chuỗi ngày học (lửa cháy khi hôm nay đã học, tắt khi chưa), số thẻ cần ôn (mèo núp sau chồng thẻ, hoặc ngủ khi hết thẻ) và bài đang học. Thêm widget bằng cách giữ tay trên màn hình chính, chọn Widget, tìm LearnNihongo.

- Số thẻ và bài lấy từ cùng chỗ với màn Hôm nay (`todayState`). Chuỗi ngày đếm các ngày có dấu vết học, giống "Ngày đã học" ở Cá nhân (`BackupData.studyDays`), theo luật trong `StudyStreak` của `:core`.
- Widget được vẽ thành ảnh (`WidgetPainter`) để dùng được font và chú mèo của ứng dụng. Vẽ lại khi tiến độ đổi lúc ứng dụng đang chạy, lúc 4 giờ sáng (ngày học mới), khi đổi giờ hoặc múi giờ.
- Chạm phần trên mở Hôm nay, chạm thẻ mở Ôn tập (nếu có thẻ đến hạn), chạm dòng dưới mở phần học tiếp.
- `:app:testDebugUnitTest` vẽ mọi trạng thái của widget vào `app/build/screens/widget/` để so với thiết kế.

## Kiểm thử

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

- `:core:test` kiểm tra luật học và cả nội dung trong `app/src/main/assets/content/` (bỏ qua nếu chưa có file).
- `:app:testDebugUnitTest` chạy trên máy tính bằng Robolectric, không cần điện thoại.

Chạy hằng ngày thì thêm `-Pquick` để bỏ qua các test chụp màn hình (`*ScreenshotTest`), phần tốn nhiều thời gian nhất:

```powershell
.\gradlew.bat :core:test :app:testDebugUnitTest -Pquick
```

Trước khi merge hoặc sau khi sửa một màn hình, hãy chạy lệnh đầy đủ ở trên.

## Cấu trúc

| Thư mục | Nội dung |
|---|---|
| `core/` | Kotlin thuần: mô hình nội dung, kiểm tra nội dung, luật học |
| `app/src/main/java/app/learnnihongo/ui/theme` | Màu, chữ, bo góc, chuyển động |
| `app/src/main/java/app/learnnihongo/ui/components` | Thành phần dùng chung |
| `app/src/main/java/app/learnnihongo/ui/<màn hình>` | Từng màn hình và view model |
| `app/src/main/java/app/learnnihongo/data` | Đọc nội dung, lưu tiến độ (Room, DataStore), bài nạp thêm, sao lưu |
| `app/src/main/java/app/learnnihongo/reminder` | Nhắc học hằng ngày |
| `app/src/main/java/app/learnnihongo/widget` | Widget 2x2 trên màn hình chính |
| `app/src/debug` | Kiểm tra máy, thư viện thành phần |

File nguồn của các bài nằm ở `lessons/` trong thư mục gốc, xem [cách soạn bài](../docs/soan-bai-moi.md).

`CatPoses.kt` và `IconData.kt` được sinh từ `design/karuta/kit/cat.py` và `kit.py`; không sửa tay.

## Phông chữ

Baloo 2, Be Vietnam Pro và Klee One lấy từ [google/fonts](https://github.com/google/fonts/tree/main/ofl), giấy phép SIL OFL 1.1 trong `app/src/main/assets/licenses/`.
