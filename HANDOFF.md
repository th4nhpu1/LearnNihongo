# Handoff: LearnNihongo

Cập nhật: 31/12/2026. App Android học tiếng Nhật cho một người dùng nói tiếng Việt.

## Tóm tắt

- **App Android đã chạy được trên máy ảo, chưa thử trên điện thoại thật.** Mọi màn trong thiết kế đều có code, thêm widget 2x2 trên màn hình chính.
- **Nội dung:** đủ 28 bài của lộ trình N5 ([docs/lo-trinh-n5.md](docs/lo-trinh-n5.md)), 602 từ, 156 chữ Hán, sáu đề N5 (67 câu mỗi đề) và sáu đề N4 (85 câu mỗi đề), tổng 912 câu. Bài 14 đến 28 và các đề 2 đến 6 của mỗi cấp soạn ngày 30/12/2026, chưa học thử.
- **Nhánh:** `main` trên GitHub (repo công khai) có đủ thiết kế, code app, 28 bài, 12 đề và widget.
- **Việc cần nhất:** cài lên Galaxy M34 để thử giọng đọc, nhận dạng giọng nói và viết tay, và chạm thử widget.

## Đọc trước

| File | Nội dung |
|---|---|
| [PRODUCT.md](PRODUCT.md) | Người dùng, mục tiêu, ràng buộc, giọng văn |
| [docs/use-case-model.md](docs/use-case-model.md) | 19 use case, 18 màn hình, 7 câu hỏi mở. Người dùng đã duyệt |
| [docs/android-architecture.md](docs/android-architecture.md) | Cấu trúc app và định dạng nội dung |
| [android/README.md](android/README.md) | Build, cài đặt, chạy test |
| [docs/soan-bai-moi.md](docs/soan-bai-moi.md) | Cách soạn và nạp bài mới |
| [docs/lo-trinh-n5.md](docs/lo-trinh-n5.md) | Danh sách 28 bài N5, từ và ngữ pháp từng bài |
| [docs/exam-format.md](docs/exam-format.md) | Định dạng đề thi |
| [DESIGN.md](DESIGN.md) | Hệ thống thiết kế |
| [.impeccable/surfaces/app-screens.md](.impeccable/surfaces/app-screens.md) | Quy tắc của phong cách mới: màu, chữ, thẻ, mèo, chuyển động |
| [design/karuta/kit/README.md](design/karuta/kit/README.md) | Cách dùng bộ thành phần và thêm màn hình |
| [design/karuta/kit/COPY.md](design/karuta/kit/COPY.md) | Bảng câu chữ bắt buộc (bước clarify) |
| [Canvas](https://claude.ai/artifact/K6aLqfZCMCJJrxZDNG4bNX) | Thiết kế mới, riêng tư |

## Quyết định của người dùng

- Một lộ trình N5 gộp Genki I và Minna Shokyuu I. Nội dung tự soạn, không chép sách.
- Offline, miễn phí, không tài khoản. Điện thoại Android 13 trở lên.
- Giải thích bằng tiếng Việt, tận dụng âm Hán Việt.
- Mỗi bài có ngữ pháp, đọc, nghe, nói và viết. Viết được kiểm tra từng nét. Nói là nghe rồi lặp lại.
- Ôn tập bằng lặp lại ngắt quãng.
- Có phòng thi với câu hỏi N5 và N4.
- Giao diện đầu tiên quá nghiêm túc. Muốn màu tươi, chuyển động và nhân vật; câu chữ gọn, trung tính.
- Đã chọn hướng **Bài karuta và chú mèo** trong bốn bản phác.
- Giữ hướng offline, không làm server. Điện thoại là Samsung Galaxy M34.
- Muốn có cách nạp bài mới nhanh.
- Yêu cầu dùng skill `impeccable` theo thứ tự init, clarify, polish.

Các mục ghi "(proposed)" trong use case là đề xuất của Claude. Người dùng duyệt tài liệu nói chung, chưa xác nhận từng mục. Bảy câu hỏi mở đang dùng phương án mặc định.

## App Android

| Phần | Có gì |
|---|---|
| Học bài | Danh sách từ, Ngữ pháp, Bài tập, Đọc, Nghe, Nói, Viết từng nét, Chi tiết từ |
| Ôn tập | Lặp lại ngắt quãng, hoàn tác, tiếp tục sau khi app bị đóng |
| Phòng thi | N5 và N4, tính giờ từng phần, xem lại câu sai, kết quả đạt và chưa đạt |
| Hán Việt | Quy tắc âm, họ từ, từ dễ nhầm, tìm kiếm |
| Ôn kana | Hiragana và katakana, không có phần viết |
| Cá nhân | Tiến độ, cài đặt, sao lưu và khôi phục, nhắc học |
| Nạp bài mới | Chọn tệp hoặc dán nội dung, app kiểm tra và chỉ chỗ sai |
| Widget 2x2 | Chuỗi ngày học, số thẻ cần ôn, bài đang học; chạm để mở Hôm nay, Ôn tập hoặc bài. Xem [android/README.md](android/README.md) |

Quyền: micro, thông báo, đặt lại lịch nhắc sau khi khởi động máy. Không có quyền `INTERNET`.

### Thêm bài mới

Bài mới là một file chữ theo mẫu trong [docs/soan-bai-moi.md](docs/soan-bai-moi.md). Hai cách nạp:

- **Trên điện thoại:** Lộ trình, "Nạp bài mới". Nút "Sao chép yêu cầu soạn bài" tạo sẵn yêu cầu để dán cho một trợ lý AI.
- **Trên máy tính:** đặt file vào `lessons/` ở thư mục gốc, chạy từ `android/`:

```powershell
.\gradlew.bat :core:lesson --args="prompt 14"
.\gradlew.bat :core:lesson --args="check lessons/bai-14.txt"
.\gradlew.bat :core:lesson --args="bundle lessons/bai-14.txt"
```

Sau khi `bundle`, chạy `python tools/align_exam_ids.py` để từ trong đề thi trùng với từ của bài mới chỉ có một thẻ ôn. Không chạy `bundle` cho `bai-01.txt`: lệnh ghi đè dữ liệu gốc và làm hỏng mã từ của bài 2.

Bản sao lưu không chứa bài nạp trên điện thoại, nên cần giữ file bài.

### Đã kiểm tra

- Trên máy tính, ngày 31/12/2026: `:core` 189 test, `:app` 288 test (gồm test chụp màn hình), 0 lỗi. Lint 0 lỗi, 12 cảnh báo. `validate.py` và `validate_exams.py` đạt (`validate_exams.py` trên Windows cần đặt `PYTHONIOENCODING=utf-8`), dùng tệp KANJIDIC2 thật.
- Chạy test hằng ngày: thêm `-Pquick` để bỏ qua test chụp màn hình. Chạy đủ trước khi merge hoặc sau khi sửa màn hình. Máy đang nặng (chơi game chẳng hạn) thì test chậm đi nhiều.
- Bài 4 đến 13: đã đọc lại từng câu, từng đáp án, cách tách từ và cách đọc, xem ảnh các màn chính ở hai cỡ chữ. Chưa học thử trên máy ảo.
- Bài 14 đến 28 (30/12/2026): đã đọc lại từng câu, đáp án và cách tách từ, rồi một lượt soát riêng. Đã sửa: bảy câu xếp nhận thêm trật tự khác cũng đúng, bỏ âm はは của 姉. `check` không còn lưu ý nào ngoài お兄さん. Chưa xem ảnh màn hình của các bài này, chưa học thử.
- Đề N5 số 2 đến 6 và đề N4 số 2 đến 6 (30/12/2026): nội dung tự soạn, đã giải lại cả 760 câu trong một lượt soát riêng, không có đáp án sai. Đã sửa: bốn câu có hai đáp án chấp nhận được, một lời giải thích, một câu sai ngữ pháp, bốn câu nghe của đề N5 số 2 trùng đề số 1. Chưa có người bản ngữ soát, chưa làm thử trên app.
- Widget: đã xem ảnh vẽ của mọi trạng thái (`app/build/screens/widget/`), có test cho số liệu và cách tính vùng chạm. Chưa đặt lên màn hình chính của máy ảo hay điện thoại.
- Dữ liệu `jouyou.tsv`: thêm âm trú cho 住 và đổi âm của 着 thành trước, trứ (KANJIDIC2 ghi khán, là âm của 看). Ba âm này nằm trong `HAND_CHECKED` của `validate.py`.
- Học thử trên máy ảo: cả bài 1 đến khi hoàn thành, ôn ngày hôm sau, tắt app giữa chừng, nạp và gỡ bài, thi N5, Hán Việt, ôn kana, sao lưu, khôi phục, hoàn tác, nhắc học kể cả sau khi khởi động lại. Không có lần nào app bị dừng đột ngột.
- Bài 2 và 3: mở mọi phần, chỉ làm thử vài câu. Đề N4: chỉ mở thử.

### Thay đổi ngày 30/12: giọng nói, đề bài tiếng Nhật, soát lại bài

- **Giọng nói:** hội thoại dùng giọng nữ và giọng nam riêng (`core/speech/VoiceCast.kt`). Đề thi: người nói 1 là nữ, 2 là nam. Bài học: Linh và Mai là hai giọng nữ khác nhau, giữ nguyên ở mọi bài; Tanaka một giọng nam, nhân viên, người bán, bác sĩ một giọng nam khác. Máy có ít giọng hơn số người thì đổi cao độ: giọng nam thấp hơn (pitch 0.8), giọng nữ cao hơn (1.15), người thứ hai cùng giới lệch thêm 0.1.
- **Luyện tập không hiện Hán Việt:** bài tập, đọc, nghe, nói, viết và thẻ ôn chỉ giữ nghĩa tiếng Việt. Màn Hán Việt và chi tiết từ vẫn giữ.
- **Đề bài tiếng Nhật:** câu hỏi thi và bài tập hiện thêm một dòng đề bài tiếng Nhật kiểu JLPT (`QuestionType.japaneseInstruction`, `japaneseTitle`).
- **Soát lại bài 2-28:** mỗi bài một subagent soát, đối chiếu cách dạy của Minna và Genki; đã sửa khoảng 90 dòng (thêm thứ tự xếp câu đúng khác, sửa giải thích, câu dịch). Câu đổi tiếng Nhật thì có ID mới, nên tiến độ ôn của câu đó bắt đầu lại.
- Đã biên dịch, chạy đủ test và lint, xem ảnh các màn Bài tập, Đọc, Nghe, Nói, Viết, Ôn tập và Phòng thi, một số màn ở cả cỡ chữ lớn. Chưa nghe thử giọng trên điện thoại.

### Thay đổi ngày 31/12: âm thanh, tô chữ, ôn thẻ

Đã biên dịch, chạy đủ test và lint, xem ảnh các màn Ôn tập, Viết, Bài tập, Chi tiết chữ Hán và Cá nhân ở cỡ chữ thường và 150%. Chưa nghe thử âm thanh, chưa thử trên điện thoại.

- **Âm thanh hiệu ứng:** đúng, sai, tiếp tục, hoàn thành (`res/raw/sfx_*.wav`, tạo bằng `tools/make_sounds.py`). Công tắc "Âm thanh hiệu ứng" ở Cá nhân. Phòng thi không có âm thanh.
- **Bài tập:** trả lời đúng thì máy đọc cả câu; đúng hay sai đều có nút "Nghe câu đúng".
- **Kanji (Học):** trang chi tiết chữ có ô "Tô theo mẫu".
- **Viết (Luyện tập):** chỉ viết từ trí nhớ, có "Gợi ý". Chỉ kết quả từ trí nhớ mới tính xong phần Viết.
- **Ôn tập:** từ vựng là câu 4 lựa chọn, cả hai chiều: đúng = Được, sai = Quên. Kanji là viết từ trí nhớ: không sai, không gợi ý = Được; tổng lỗi và gợi ý tới 2 = Khó; nhiều hơn hoặc bỏ qua nét = Quên.
- Bản sao lưu có thêm `soundEffects`, `BackupFormat.VERSION` vẫn là 1: bản sao lưu cũ khôi phục được, bản mới mở bằng app cũ sẽ bị báo hỏng.

### Chưa kiểm chứng, cần điện thoại thật

- Giọng đọc tiếng Nhật và phần Nghe. Máy ảo không có giọng tiếng Nhật nên phần Nghe bị khóa.
- Giọng nam và giọng nữ: máy có đủ giọng hay phải đổi cao độ, và app có nhận đúng giọng nam, nữ của Samsung không.
- Âm thanh hiệu ứng: độ to, và câu đọc có bắt đầu gọn sau tiếng báo đúng không.
- Nhận dạng tiếng Nhật ngoại tuyến trên Samsung, nghe lại bản ghi và tự đánh giá.
- Độ khắt khe khi chấm nét viết bằng ngón tay.
- Widget: ba vùng chạm (phụ thuộc kích thước ô mà màn hình chính của Samsung báo), và việc vẽ lại lúc 4 giờ sáng.
- Mở bản debug, vào **Kiểm tra máy** trước tiên.

### Giới hạn đã biết

- Nội dung do Claude soạn và tự soát, chưa có người bản ngữ hay giáo viên kiểm tra.
- Dữ liệu Hán Việt đã sửa 11 chữ, ẩn âm của 23 chữ, có thể còn sót. Chỉ ảnh hưởng chữ ngoài bài học.
- Trong bài điền từ, lựa chọn có chữ Hán (như 飲みません ở bài 7) không kèm cách đọc, chỉ hiện sau khi điền vào câu.
- Bảng so sánh khi khôi phục đếm cả thẻ của bài đã gỡ, còn Cá nhân thì không, nên hai số có thể khác nhau.
- Khi còn câu sai phải làm lại, màn Bài tập ghi "Đang làm dở, 12/12 câu đã trả lời", dễ gây khó hiểu.
- Chưa thử ngắt app đúng lúc đang ghi dữ liệu khôi phục.
- Trong bài điền, đáp án là một trợ từ thì giữ lời giải thích mặc định của trợ từ đó, ví dụ で sau tính từ な ở bài 17 vẫn hiện “nơi hành động”. Trong câu thường thì đã ghi lời giải thích riêng.
- います trong ています trỏ tới từ いる nên hiện nghĩa “có, ở”; ý “đang” chỉ có trong phần ngữ pháp.
- Hai chỗ câu chữ nên sửa, chưa sửa: `n4-5-s2-q21` (前の駅 khó hiểu, つぎの駅 rõ hơn), `n4-6-s2-q13` (やせるでしょうよ nghe xẵng, nên bỏ よ).
- Ôn tập: không còn mức Dễ, nên từ dễ quay lại thường hơn; chọn đoán trúng vẫn tính là nhớ.
- Ôn tập, kết quả viết chữ Hán: ô nhỏ nên nhãn か chạm vào đầu nét của vài chữ, ví dụ 学.
- Widget: mở lại app từ danh sách ứng dụng gần đây có thể lặp lại lần chạm widget trước. Mới suy ra từ code, chưa gặp.

## Thiết kế trên canvas

18/18 màn đã xong và được soát độc lập. Người dùng đã duyệt riêng Main, Lesson1 và Review; các màn còn lại chờ họ dùng thử.

### Đã kiểm trên canvas

- **Đã bấm thử trên canvas thật:** lật thẻ, chấm thẻ, hoàn tác, chuyển tab, cuộn, cuộn đến đáp án ở màn Đọc, đánh dấu kanji đã học, mở hộp thoại khôi phục, chấm một câu bài tập, xem thứ tự nét, nói thử, phát hội thoại, chọn đáp án thi.
- **Chưa bấm trên canvas:** Phòng thi, Kết quả thi, Hán Việt, Chuẩn bị, Ngữ pháp, Chi tiết từ, công tắc Hiện cách đọc và chế độ giảm chuyển động. Những phần này mới chạy trong bản xem thử trên máy.

**Được mô phỏng trong bản mẫu:** phát âm thanh, ghi âm, nhận dạng giọng nói (kết quả cố định 4/5), mở cài đặt Android, xuất và khôi phục bản sao lưu (số liệu cố định).

## Mã nguồn thiết kế

- **`design/karuta/`** là bản mới nhất và là nơi làm tiếp. `screens/` là nguồn, `project/` là file sinh ra để đăng lên canvas.
- **Ảnh tổng hợp:** [giao-dien-1-hoc.png](design/karuta/preview/giao-dien-1-hoc.png) và [giao-dien-2-luyen-va-thi.png](design/karuta/preview/giao-dien-2-luyen-va-thi.png).
- **[design/ban-cu/](design/ban-cu/)** là thiết kế cũ, dùng để đối chiếu nội dung và liên kết.

Cần Python 3 và Microsoft Edge (đường dẫn Edge nằm trong `kit/kit.py`, đổi bằng `KARUTA_BROWSER`). Có Playwright thì dựng và chụp đủ 108 trạng thái mất khoảng 30 giây; không có thì chậm hơn nhiều. Chạy từ `design/karuta/`:

```powershell
python build.py            # tất cả màn hình
python build.py Main       # một màn
python build.py --canvas   # cập nhật canvas.json sau khi đổi chiều cao
```

Đăng lại bằng `publish_files`, mode patch, lên canvas có sẵn (slug `928bc333-2f25-4827-916a-4c1314c3c430`). Lấy lại phiên bản ngay trước khi đăng, vì người dùng có thể đã sửa.

## Việc tiếp theo

1. Cài lên Galaxy M34, chạy Kiểm tra máy, rồi thử Nghe (giọng nam, giọng nữ), Nói, Viết, Ôn tập, âm thanh hiệu ứng và widget.
2. Học thử bài 14 đến 28 và làm thử các đề mới trên máy ảo hoặc điện thoại, rồi sửa theo góp ý.
3. Sửa các điểm còn lại ở mục Giới hạn đã biết.

Chưa được trả lời: ẩn email trong commit, chọn giấy phép cho repo.

## Chưa kiểm chứng

- Sơ đồ Mermaid trong use case chưa được render.
- Giờ thi và điểm đạt lấy từ jlpt.jp, nhưng vài trang đang bảo trì nên chưa loại trừ thay đổi gần đây của JLPT.
- Tag chương Genki và Minna của bài 2-5 chưa đối chiếu với sách.

## Cách làm việc

- Theo CLAUDE.md của người dùng: phiên chính lên kế hoạch và duyệt; viết code giao cho subagent `sonnet`, tìm kiếm giao cho `haiku`. Hai agent không sửa cùng một file.
- Phiên chính tự xem kết quả và chạy kiểm tra trước khi báo xong.
- Người dùng nhắn cả tiếng Việt lẫn tiếng Anh; gần đây dùng tiếng Việt.
