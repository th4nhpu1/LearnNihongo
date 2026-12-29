# Nguồn dữ liệu và giấy phép

Bài học, câu ví dụ, bài tập, bài đọc, bài nghe và phần giải thích tiếng Việt là nội dung tự soạn cho LearnNihongo, không sao chép từ Genki hay Minna no Nihongo. Nghĩa tiếng Việt của chữ Hán và việc chọn cách đọc để dạy cũng do chúng tôi soạn. Phần dữ liệu lấy từ nguồn ngoài được ghi dưới đây.

## Thứ tự nét chữ: KanjiVG

Dữ liệu nét chữ lấy từ KanjiVG, bản quyền © 2009/2010/2011 Ulrich Apel, phát hành theo giấy phép Creative Commons Attribution-Share Alike 3.0.

- Trang dự án: https://kanjivg.tagaini.net
- Mã nguồn: https://github.com/KanjiVG/kanjivg (bản r20260714)
- Giấy phép: https://creativecommons.org/licenses/by-sa/3.0/
- Thay đổi: chỉ giữ dữ liệu đường nét (thuộc tính `d`), theo đúng thứ tự nét, của các chữ trong bài (`strokes.json`) và của 2136 chữ Hán thường dụng để soạn bài trên điện thoại (`kanjidata/jouyou.tsv`, từ tệp `kanjivg-20260714-main.zip`). Hai tệp này được chia sẻ theo cùng giấy phép CC BY-SA 3.0.

## Số nét, cách đọc và âm Hán Việt: KANJIDIC2

Ứng dụng này dùng tệp từ điển KANJIDIC2. Tệp này là tài sản của Electronic Dictionary Research and Development Group (EDRDG) và được dùng theo giấy phép của EDRDG.

This application uses the KANJIDIC2 dictionary file. This file is the property of the Electronic Dictionary Research and Development Group, and is used in conformance with the Group's licence.

- Dự án KANJIDIC: https://www.edrdg.org/wiki/index.php/KANJIDIC_Project
- Giấy phép của EDRDG: https://www.edrdg.org/edrdg/licence.html
- Giấy phép: Creative Commons Attribution-ShareAlike 4.0, https://creativecommons.org/licenses/by-sa/4.0/
- Phiên bản: database 2026-363, ngày 2026-12-29
- Thay đổi: chỉ trích số nét, âm On, âm Kun và âm Hán Việt, không lấy nghĩa tiếng Anh. Trong `kanji.json` và `vocab.json` (các chữ trong bài) âm On đổi sang hiragana và bỏ dấu phân tách okurigana; trong `kanjidata/jouyou.tsv` (2136 chữ Hán thường dụng) âm Kun giữ dấu phân tách, số nét lấy theo dữ liệu nét của KanjiVG (khác KANJIDIC2 ở 9 chữ). Các phần trích này được chia sẻ theo cùng giấy phép CC BY-SA 4.0.

Giấy phép của EDRDG yêu cầu ứng dụng có cách cập nhật dữ liệu định kỳ. Khi phát hành bản mới, chạy lại `tools/extract_kanjidata.py` và `tools/extract_kanji.py` với tệp KANJIDIC2 mới nhất.

## Phông chữ

Ba phông dưới đây được phát hành theo SIL Open Font License, phiên bản 1.1 (https://openfontlicense.org).

- Baloo 2: Copyright 2019 The Baloo 2 Project Authors (https://github.com/EkType/Baloo2)
- Be Vietnam Pro: Copyright 2021 The Be Vietnam Pro Project Authors (https://github.com/bettergui/BeVietnamPro)
- Klee One: Copyright 2020 The Klee Project Authors (https://github.com/fontworks-fonts/Klee)

Dòng bản quyền và toàn văn giấy phép OFL của từng phông được đóng gói trong `app/src/main/assets/licenses/`.

## So sánh giấy phép dữ liệu nét chữ

| Nguồn | Giấy phép | Ghi chú |
|---|---|---|
| KanjiVG (đang dùng) | CC BY-SA 3.0 | Nét vẽ theo dạng chữ Nhật, có thứ tự và hướng nét. Cần ghi công, liên kết, và chia sẻ bản sửa đổi theo cùng giấy phép hoặc giấy phép tương thích. |
| AnimCJK | Arphic Public License cho dữ liệu nét và SVG (trừ kana, bopomofo, nét đơn có thể chọn LGPL); LGPL cho phần còn lại | Dữ liệu chữ Hán dựa trên phông Arphic, điều khoản ít quen thuộc hơn với ứng dụng di động. Không dùng. |

Giấy phép CC BY-SA áp dụng cho dữ liệu trích từ hai nguồn trên, không buộc mã nguồn của ứng dụng phải dùng cùng giấy phép.

## Hiển thị trong ứng dụng

Màn hình "Nguồn dữ liệu" phải nêu các mục trên kèm liên kết. Chỉ ghi ở màn hình khởi động là chưa đủ theo giấy phép của EDRDG.

## Tạo lại dữ liệu

```
python tools/extract_kanjidata.py <kanjidic2.xml.gz> <kanjivg-20260714-main.zip>
python tools/extract_strokes.py <thư mục kanji của KanjiVG>
python tools/extract_kanji.py <kanjidic2.xml.gz>
python tools/validate.py <kanjidic2.xml.gz> <thư mục kanji của KanjiVG>
```

`extract_strokes.py` và `extract_kanji.py` chỉ cập nhật chữ của bài 1; chữ của các bài sau do trình biên dịch bài điền từ `jouyou.tsv` (xem [docs/soan-bai-moi.md](../docs/soan-bai-moi.md)).
