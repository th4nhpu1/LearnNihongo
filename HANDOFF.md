# Handoff: LearnNihongo

Cập nhật: 29/12/2026, buổi tối. App Android học tiếng Nhật cho một người dùng nói tiếng Việt.

## Tóm tắt

- **Đã chốt:** yêu cầu, use case và phong cách hình ảnh mới (bài karuta và chú mèo).
- **Đang làm:** vẽ lại 18 màn hình theo phong cách mới. 3 màn đã duyệt; 15 màn đã có bản nháp nhưng chưa duyệt.
- **Chưa có:** code Android, nội dung bài học, đề thi.
- **Canvas vẫn là bản cũ** (nền trắng, xanh navy). Bản mới chưa được đăng.

## Đọc trước

| File | Nội dung |
|---|---|
| [PRODUCT.md](PRODUCT.md) | Người dùng, mục tiêu, ràng buộc, giọng văn |
| [docs/use-case-model.md](docs/use-case-model.md) | 19 use case, 18 màn hình, 7 câu hỏi mở. Người dùng đã duyệt |
| [.impeccable/surfaces/app-screens.md](.impeccable/surfaces/app-screens.md) | Quy tắc của phong cách mới: màu, chữ, thẻ, mèo, chuyển động |
| [design/karuta/kit/README.md](design/karuta/kit/README.md) | Cách dùng bộ thành phần và thêm màn hình |
| [design/karuta/kit/COPY.md](design/karuta/kit/COPY.md) | Bảng câu chữ bắt buộc (bước clarify) |
| [Canvas](https://claude.ai/artifact/K6aLqfZCMCJJrxZDNG4bNX) | Thiết kế cũ, riêng tư, phiên bản `1798526764-1185` |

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
| Clarify: bảng câu chữ | Đã viết, đang áp dụng vào từng màn |
| Vẽ lại màn hình | 18/18 có file, 3/18 đã duyệt |
| Polish | Chưa bắt đầu |
| Đăng canvas, viết DESIGN.md | Chưa bắt đầu |

**Màn hình** (tên file trong `screens/`):

- **Đã duyệt:** Main (S02), Lesson1 (S04), Review (S10).
- **Nhóm A, bản nháp:** WordList (S15), Grammar (S05), Detail (S06), Write (S07), Exercise (S09).
- **Nhóm B, bản nháp:** Artboard-m7k4 (S01), Speak (S08), Reading (S13), Listening (S14), HanViet (S11).
- **Nhóm C, bản nháp:** Path (S03), Profile (S12), ExamRoom (S16), ExamQuestion (S17), ExamResult (S18).

Ba subagent bị dừng trước khi gửi báo cáo. Phiên chính mới xem trạng thái mặc định của 15 màn này, chưa xem các trạng thái khác và chưa bấm thử.

**Lỗi còn thấy trên ảnh** (trước phiên tối 29/12; tình trạng mới xem mục phiên đó):

- Reading, Listening: khoảng trống lớn ở nửa dưới. Ở Listening, nút "Kiểm tra" nằm quá xa câu hỏi.
- Reading, Speak: các âm Hán Việt đứng sát nhau bị dính ("ĐẠIHỌCSINH", "HỌCSINH").
- WordList, Profile: còn khoảng trống ở cuối trang.

## Mã nguồn thiết kế

- **`design/karuta/`** là bản mới nhất và là nơi làm tiếp. `screens/` là nguồn, `project/` là file sinh ra để đăng lên canvas.
- **Ảnh tổng hợp:** `design/karuta/preview/giao-dien-1-hoc.png` và `giao-dien-2-luyen-va-thi.png`.
- **`design/ban-cu/`** là thiết kế cũ, dùng để đối chiếu nội dung và liên kết.

Cần Python 3 và Microsoft Edge (đường dẫn Edge nằm trong `kit/kit.py`). Chạy từ `design/karuta/`; lệnh tạo màn hình, chụp ảnh bằng Edge và kiểm tra lỗi:

```powershell
python build.py Main
```

## Phiên 29/12/2026, tối (nhánh `design/karuta-hanviet-spacing`)

Phiên này chạy trên máy không có Edge hay Chrome nên chưa chụp được ảnh nào. Đã làm:

- Âm Hán Việt dính nhau: cột của mỗi chữ Hán giờ rộng theo bề ngang thật của nhãn (đo từ font Be Vietnam Pro 700, bảng trong `kit/hvwidth.py`), cách nhãn bên cạnh ít nhất 2px (thử 4px thì câu 田中さんは先生です ở Grammar xuống dòng, nút chính bị cắt 33px). Áp dụng cho Detail, Grammar, Exercise, Speak, Listening, Reading. Mỗi màn khai `kit.Ja(hv_size=..., hv_ls=...)` khớp với CSS của nhãn.
- `build.py` chạy song song (`KARUTA_JOBS`, mặc định 4), tự tìm Edge hoặc Chrome (`KARUTA_BROWSER` để chọn), thêm `--static` (kiểm tra không cần trình duyệt) và `--fit` (đặt lại `height=` vừa trạng thái cao nhất).
- `preview.js` thêm hai kiểm tra: `HV TOUCH` (nhãn Hán Việt chạm nhau) và đo chiều cao cần cho từng trạng thái.
- `project/` của Artboard-m7k4, Listening, Speak trước đó cũ hơn nguồn; đã sinh lại. Nguồn Listening đã bỏ `class="push"` ở nút "Kiểm tra" từ trước.

Sau đó, trên máy có Edge:

- Đã chụp đủ 87 trạng thái của bản vá (khi khoảng cách còn là 4px).
- Ở Nghe, nút "Kiểm tra" đã nằm ngay cạnh câu hỏi.
- `HV_GAP` giờ là 2px vì 4px làm hỏng Grammar. Đã chụp lại 32 trạng thái của 6 màn dùng nhãn này: không còn nhãn nào dính, không phát sinh lỗi mới.
- `--fit` không xoá được khoảng trống ở WordList và Profile, chỉ cắt bớt một chút ở Reading.

Lỗi còn mở, đều có từ trước bản vá:

- Listening, trạng thái "wrong": bị cắt 19px.
- ExamResult, trạng thái "added": bị cắt 6px.
- Path: bị cắt 6px.
- Profile: số 18 chạm vòng kana.

Phần làm thêm cùng phiên (bạn muốn làm tiếp hết rồi duyệt một lượt):

- Soát câu chữ 18 màn theo COPY.md bằng script: chỉ Cá nhân lệch, "Tốc độ đọc" giờ là "Bình thường" / "Nghe chậm" như ở màn Nghe (nút rộng 220px cho vừa chữ).
- Polish phần kiểm được qua mã: màu chữ trên nền đều đạt 4.5:1, riêng chữ phụ #3F4C6B trên nền Hán Việt #FFA08A chỉ 4.33:1 (màn Hán Việt hiện không dùng chữ phụ trên nền này). Vòng kana của Nghe đã dùng #C76A00. S17 không mèo, không chuyển động. Giảm chuyển động tắt mọi animation.
- `--canvas` giờ xếp lại các bảng 4 cột, hàng sau nằm dưới bảng cao nhất của hàng trước; trước đó Path đè Write, Detail đè Review, Listening đè ExamResult.
- Viết `DESIGN.md` (bản nháp, ghi rõ phần chưa kiểm chứng).
- Canvas: chưa đăng. Bản trên canvas vẫn là phiên bản `1798526764-1185` (chưa ai sửa). Sau `--canvas`, đăng `design/karuta/project/` (18 file .dc.html và canvas.json) bằng `publish_files`, mode patch.
- Android bài 1: chưa làm được. Máy này không tải được Android SDK và Google Maven, và bước này cần bạn duyệt thiết kế cùng điện thoại thật để thử chữ viết, giọng đọc, nhận dạng.

## Việc tiếp theo

1. Sửa các lỗi còn thấy ở trên. `build.py` đã chạy song song (`KARUTA_JOBS`).
2. Chạy `python build.py --canvas`, rồi `python build.py`. Kiểm tra các hàng trên canvas không đè nhau.
3. Xem ảnh từng màn và từng trạng thái, so với use case, quy tắc phong cách và COPY.md.
4. Polish theo `reference/polish.md` của skill, rồi chạy bước finish review trong `reference/new-work.md`, mục 7.
5. Đăng bằng `publish_files` lên canvas có sẵn (slug `928bc333-2f25-4827-916a-4c1314c3c430`). Lấy lại phiên bản ngay trước khi đăng, vì người dùng có thể đã sửa.
6. Bấm thử trên canvas thật: lật thẻ, chấm thẻ, hoàn tác, chuyển động và chế độ giảm chuyển động.
7. Viết `DESIGN.md`.
8. Sau khi người dùng duyệt thiết kế, dựng bài 1 đầy đủ tính năng và thử chữ viết, giọng đọc, nhận dạng tiếng Nhật trên điện thoại. Phòng thi làm sau.

## Chưa kiểm chứng

- Tương tác mới chỉ chạy trong bản xem thử, chưa chạy trên canvas. Ở màn Ôn tập, cần xem thẻ kế tiếp có bị lộ mặt sau không.
- Chuyển động mới được xem qua ảnh tĩnh.
- Sơ đồ Mermaid trong use case chưa được render.
- Giờ thi và điểm đạt lấy từ jlpt.jp, nhưng vài trang đang bảo trì nên chưa loại trừ thay đổi gần đây.
- Tag chương Genki và Minna của bài 2-5 chưa đối chiếu với sách.
- Âm Hán Việt cần được kiểm tra khi soạn nội dung. Nguồn dự kiến là KANJIDIC2; dữ liệu nét chữ là KanjiVG.
- Số liệu trên màn hình là dữ liệu mẫu.

## Cách làm việc

- Theo CLAUDE.md của người dùng: phiên chính lên kế hoạch và duyệt; viết code giao cho subagent `sonnet`, tìm kiếm giao cho `haiku`. Hai agent không sửa cùng một file.
- Phiên chính tự xem kết quả và chạy kiểm tra trước khi báo xong.
- Người dùng nhắn cả tiếng Việt lẫn tiếng Anh; gần đây dùng tiếng Việt.
