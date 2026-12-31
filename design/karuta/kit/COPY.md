# Copy rules (clarify)

Voice: gọn, trung tính. No jokes, exclamation marks, praise inflation or "nhé". Address the learner as "bạn" only when a sentence needs a subject. Each idea is said once. Sentence case everywhere. The picture carries the fun.

## Màn hình không chứa ghi chú về bản xem thử
No text such as "Bản xem thử không thu âm", "Mô phỏng" or "Kết quả mẫu" in the UI: the design shows the finished app. What is simulated is documented in HANDOFF.md. `build.py` reports these phrases as `PROTOTYPE NOTE`.

## One word per concept
| Concept | Use | Do not use |
|---|---|---|
| Review item | thẻ | mục, từ (when it means a card) |
| Lesson part | phần | mục, chặng |
| Exam section | phần thi | phần này |
| Practice exam | bài thi thử | đề, bài kiểm tra |
| On'yomi / kun'yomi | âm On / âm Kun (tight tiles may shorten to On / Kun) | âm on, âm kun |
| Listen to audio | Nghe | Phát |
| Slow audio | Nghe chậm | Chậm |
| Submit an answer | Kiểm tra | Trả lời, Gửi |
| Next step | Tiếp tục | Tiếp, OK |
| Undo | Hoàn tác | Hoàn tác lần chấm trước |
| Put in review deck | Thêm vào thẻ ôn / Đã thêm vào thẻ ôn | Thêm vào ôn tập |
| Mark part learned | Đánh dấu đã học | Hoàn thành |
| Result | ước tính (always next to the figure) | điểm JLPT |

## Per screen
- S01: heading "Chuẩn bị". Voice missing: "Chưa có giọng đọc tiếng Nhật. Phần Nghe tạm khóa cho đến khi cài." Recognition missing: "Chưa có gói nhận dạng tiếng Nhật. Vẫn ghi âm và nghe lại được." Actions: "Mở cài đặt", "Vào bài 1", "Ôn kana trước", "Khôi phục từ bản sao lưu".
- S05: "Đã hiểu, làm bài tập".
- S06: false friend: "Dễ nhầm: 勉強 nghĩa là học tập, không phải miễn cưỡng."
- S07 on second miss: "Nét 2 chưa đúng. Kéo thẳng xuống rồi rẽ phải, liền một nét." Buttons: "Gợi ý", "Xem thứ tự nét", "Viết lại chữ". Modes, only for a single character: "Tô theo mẫu", "Viết từ trí nhớ". The lesson's Viết part is from memory: no modes, and "Xem thứ tự nét" only after the last stroke.
- S06 kanji: heading "Tô theo mẫu" over the box; after the last stroke "Đã tô xong chữ này."
- S08: result "Nhận ra 4/5 từ"; missed word labelled "chưa nhận ra". Button "Nói lại". Self rating: "Ổn", "Cần luyện thêm". Note: "Chỉ so từ nhận ra được, không chấm cao độ."
- S09, S13, S14: "Đúng" / "Chưa đúng"; correct option labelled "Đáp án đúng", the learner's own "Bạn chọn".
- S09 after checking: button "Nghe câu đúng", "Đang phát" while it plays.
- S10: "Từ này nghĩa là gì?" / "Từ tiếng Nhật là gì?"; kanji buttons "Gợi ý", "Viết lại chữ", "Không nhớ"; after the answer "Tiếp tục", "Hoàn tác" and when the card returns: "Gặp lại trong phiên này." or "Ôn lại sau 3 ngày."
- S12 switch: "Âm thanh hiệu ứng".
- S13: "Xem bản dịch" / "Ẩn bản dịch". S14: "Lời thoại hiện sau khi kiểm tra."
- S11: "Đoán âm On từ âm Hán Việt. Đây là xu hướng, có ngoại lệ." Buttons: "Thử đoán" / "Hiện âm On"; hidden reading: "Chạm để xem".
- S12 restore: "Khôi phục sẽ thay toàn bộ tiến độ hiện tại." Buttons: "Xuất bản sao lưu", "Khôi phục".
- S15: "Các thẻ này vào lịch ôn từ ngày mai." Only next to the mark button and right after marking; a part finished earlier says only that it is learned.
- S16 N4 notice: "Bài học hiện chỉ đến N5. Đề N4 có nội dung chưa học." Note: "Câu hỏi tự soạn theo kiểu JLPT. Kết quả là ước tính."
- S17 leave dialog: title "Rời bài thi?", text "Đồng hồ vẫn chạy khi bạn rời đi. Bỏ bài thi thì không lưu kết quả." Actions in order: "Làm tiếp" (primary), "Nộp phần thi", "Bỏ bài thi". Submit dialog: title "Nộp phần thi?", text states the number of blank questions ("Còn 16 câu trống, tính là sai. Nộp rồi không mở lại được."), actions "Nộp phần thi", "Làm tiếp".
- S18: "Ước tính: đạt". Note: "Điểm JLPT thật có thể chênh lệch đáng kể." Filters: "Tất cả", "Sai", "Bỏ trống", "Đánh dấu".

Improve other copy by the same rules. Keep facts, numbers and Japanese content as in the old project unless they are wrong.
