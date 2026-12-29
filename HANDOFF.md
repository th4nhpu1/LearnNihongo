# Handoff: LearnNihongo

Cập nhật: 30/12/2026. App Android học tiếng Nhật cho một người dùng nói tiếng Việt.

## Tóm tắt

- **Đã chốt:** yêu cầu, use case và phong cách hình ảnh mới (bài karuta và chú mèo).
- **Xong:** 18/18 màn hình theo phong cách mới, đã soát. 108 trạng thái, `build.py` báo 0 lỗi. Người soát độc lập kết luận "ship" cho canvas thiết kế, không phải cho một bản Android.
- **Canvas đã là thiết kế mới.** Thiết kế cũ nằm trong [design/ban-cu/](design/ban-cu/).
- **Nhánh:** `design/karuta-hanviet-spacing`. `main` và GitHub chưa có; chỉ merge khi người dùng đồng ý.
- **Chưa có:** code Android, nội dung bài học, đề thi đầy đủ.

## Đọc trước

| File | Nội dung |
|---|---|
| [PRODUCT.md](PRODUCT.md) | Người dùng, mục tiêu, ràng buộc, giọng văn |
| [docs/use-case-model.md](docs/use-case-model.md) | 19 use case, 18 màn hình, 7 câu hỏi mở. Người dùng đã duyệt |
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
- Yêu cầu dùng skill `impeccable` theo thứ tự init, clarify, polish.

Các mục ghi "(proposed)" trong use case là đề xuất của Claude. Người dùng duyệt tài liệu nói chung, chưa xác nhận từng mục. Bảy câu hỏi mở đang dùng phương án mặc định.

## Tiến độ thiết kế lại

| Bước | Trạng thái |
|---|---|
| Init: PRODUCT.md, chọn phong cách | Xong |
| Bộ thành phần, 8 dáng mèo | Xong, đã duyệt qua ảnh |
| Clarify: bảng câu chữ | Xong |
| Vẽ lại màn hình | 18/18 xong |
| Polish và soát độc lập | Xong, kết luận "ship" (cho canvas) |
| Đăng canvas, viết DESIGN.md | Xong |
| Người dùng dùng thử canvas | Chưa |

**Màn hình** (tên file trong `screens/`): Main (S02), Lesson1 (S04), Review (S10), WordList (S15), Grammar (S05), Detail (S06), Write (S07), Exercise (S09), Artboard-m7k4 (S01), Speak (S08), Reading (S13), Listening (S14), HanViet (S11), Path (S03), Profile (S12), ExamRoom (S16), ExamQuestion (S17), ExamResult (S18). Người dùng đã duyệt riêng Main, Lesson1 và Review; các màn còn lại chờ họ dùng thử.

## Đã kiểm trên canvas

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

## Cần nhớ khi làm app Android

- Chừa chỗ cho thanh trạng thái và thanh cử chỉ. Màn Main không còn chiều cao dư.
- Đóng gói font vào app (chạy offline). Với Google Fonts, chữ "sẽ" trông đậm hơn các chữ bên cạnh, chưa rõ nguyên nhân.
- Hộp thoại phải giữ focus bên trong.
- Thẻ Từ vựng ở Bài 1 phải mở tab từ vựng; bản mẫu luôn mở tab Kanji.
- Chữ mẫu 山 ở màn Viết không thuộc tám kanji của bài 1.
- Thanh tiến độ: màn Viết tô các nét đã xong, màn bài tập tô đến câu hiện tại. Cần chọn một quy tắc.
- Mới viết 5 câu hỏi thi. Chưa có thiết kế cho kết quả thi không đạt.
- Con số 42 thẻ ở Cá nhân là dữ liệu mẫu.
- Chưa thử cỡ chữ hệ thống lớn hơn, giao diện tối và các bề ngang khác.

## Việc tiếp theo

1. Người dùng dùng thử canvas.
2. Người dùng đồng ý thì merge và push.
3. Dựng bài 1 trên điện thoại (Kotlin, Jetpack Compose), thử chữ viết, giọng đọc, nhận dạng tiếng Nhật.
4. Phòng thi làm sau đó.

## Chưa kiểm chứng

- Sơ đồ Mermaid trong use case chưa được render.
- Giờ thi và điểm đạt lấy từ jlpt.jp, nhưng vài trang đang bảo trì nên chưa loại trừ thay đổi gần đây của JLPT.
- Tag chương Genki và Minna của bài 2-5 chưa đối chiếu với sách.
- Âm Hán Việt cần được kiểm tra khi soạn nội dung. Nguồn dự kiến là KANJIDIC2; dữ liệu nét chữ là KanjiVG.
- Số liệu trên màn hình là dữ liệu mẫu.

## Cách làm việc

- Theo CLAUDE.md của người dùng: phiên chính lên kế hoạch và duyệt; viết code giao cho subagent `sonnet`, tìm kiếm giao cho `haiku`. Hai agent không sửa cùng một file.
- Phiên chính tự xem kết quả và chạy kiểm tra trước khi báo xong.
- Người dùng nhắn cả tiếng Việt lẫn tiếng Anh; gần đây dùng tiếng Việt.
