# Soạn bài mới

Mỗi bài là một tệp văn bản UTF-8. Ứng dụng (hoặc lệnh trên máy tính) tự tách câu, tra nét chữ, âm đọc, âm Hán Việt và báo lỗi theo số dòng. Không cần build lại, không cần mạng.

## Các bước

1. Lấy câu lệnh soạn bài (có sẵn danh sách từ và ngữ pháp đã dạy):
   - Trên máy tính, trong thư mục `android/`: `./gradlew :core:lesson --args="prompt 4"`, câu lệnh được ghi vào `lessons/yeu-cau-bai-04.txt`.
   - Trên điện thoại: nút lấy câu lệnh ở màn hình nạp bài (khi màn hình đó được thêm vào).
2. Dán vào một trợ lý AI, ghi chủ đề và giáo trình của bài, rồi lưu câu trả lời thành tệp `bai-04.txt`. Cũng có thể tự viết theo mẫu dưới đây.
3. Kiểm tra: `./gradlew :core:lesson --args="check lessons/bai-04.txt"`, hoặc dán vào ứng dụng để xem trước.
4. Sửa theo thông báo lỗi. “LỖI” thì chưa nạp được; “Lưu ý” thì nạp được nhưng nên đọc.
5. Nạp vào ứng dụng trên điện thoại, hoặc đóng gói vào bản cài: `./gradlew :core:lesson --args="bundle lessons/bai-04.txt"`.

Trước khi nạp, đọc lại phần tiếng Nhật: máy kiểm tra được định dạng và chữ chưa dạy, không kiểm tra được câu có tự nhiên hay lựa chọn sai có thật sự sai không.

## Cỡ một bài

| | Bài 1-3 | Từ bài 4 |
|---|---|---|
| Từ mới | 14-20 | 14-30, thường khoảng 25 |
| Chữ Hán mới | 5-8 | 4-12 |
| Bài tập | 12 | 12-14 |

Mọi bài: 4-5 điểm ngữ pháp, bài đọc 5-8 câu, bài nghe 6-8 câu, mỗi bài 3 câu hỏi, 5 câu luyện nói.

## Quy tắc chung

- Mỗi dòng một mục, các phần cách nhau bằng `|`.
- Đầu mỗi mục là một dòng chỉ có tên mục: TỪ, CHỮ HÁN, TÊN, NGỮ PHÁP, ĐỌC: tên bài, NGHE: tên bài, NÓI.
- Từ khoá gõ không dấu cũng được (`tu`, `giai thich:`, `dien:`, `hoi:`).
- Dòng bắt đầu bằng `//` và dòng ``` được bỏ qua.
- Số bài phải nối tiếp bài cuối cùng đang có, không nhảy số, không trùng.

## Định dạng qua ví dụ

```
Bài 4: Giờ giấc hằng ngày
Genki: 3
Minna: 4

TỪ
時 | じ | giờ
今 | いま | bây giờ
これ | cái này
大丈夫 | だいじょうぶ | ổn, không sao | hv: đại trượng phu | bẫy: người đàn ông khí phách -> ổn, không sao
ぎんこう | ngân hàng | viết: 銀行 | ghi chú: Đóng cửa sớm.
おきる | thức dậy | viết: 起きる | loại: động 2
行く | いく | đi | loại: động 1
```

- Ba cột: chữ, cách đọc (kana), nghĩa. Từ toàn kana chỉ cần chữ và nghĩa.
- `hv:` âm Hán Việt của cả từ, chỉ cho từ ghép toàn chữ Hán. Âm của từng chữ tự suy ra.
- `bẫy:` điều người Việt dễ tưởng `->` nghĩa thật.
- `viết:` các cách viết khác để nhận giọng nói so khớp (không hiển thị).
- `đọc:` cách đọc từng chữ Hán, chỉ cần khi máy báo không chia được, ví dụ `đọc: じょう ず`.
- `loại:` dành cho động từ và tính từ, xem mục “Dạng chia” bên dưới.
- Từ đã dạy ở bài trước không cần ghi lại. Ghi lại với nghĩa hoặc loại khác là lỗi.

```
CHỮ HÁN
時 | thời | giờ, lúc
間 | gian | khoảng giữa | on: かん | kun: あいだ
```

- Chữ, âm Hán Việt, nghĩa. Bỏ trống âm Hán Việt thì lấy âm đầu tiên trong dữ liệu (có lưu ý nếu chữ có nhiều âm). Bỏ trống nghĩa chỉ được khi có từ gồm đúng chữ đó.
- Âm On, Kun tự điền (ưu tiên âm mà từ trong bài dùng); muốn chọn thì ghi `on:`, `kun:`.
- Chỉ dạy được chữ Hán thường dụng (2136 chữ).

```
TÊN
山田 | やまだ | Yamada (họ người Nhật)
ハー
```

Tên đã dùng ở bài trước (田中, リン, マイ) không cần ghi lại.

```
NGỮ PHÁP

* N は いくらですか | N giá bao nhiêu
mẫu: N(món hàng) は(đọc “wa”) いくら(bao nhiêu tiền) ですか(câu hỏi)
giải thích: いくら hỏi giá.
このくつはいくらですか。 | Đôi giày này giá bao nhiêu?
千円です。 | Một nghìn yên.
điền: このくつは(いくら)ですか。 | どこ だれ 何 | Đôi giày này giá bao nhiêu? | vì: Hỏi giá dùng いくら.
xếp: このパンはいくらですか。 | Cái bánh mì này giá bao nhiêu? | vì: このパン đứng trước は.
chọn: Một trăm yên. | *百円です。 | 千円です。 | 百国です。 | vì: Một trăm là 百.
```

- `*` mở một điểm ngữ pháp: tên mẫu | nghĩa. Ví dụ và bài tập ngay bên dưới thuộc điểm đó.
- `mẫu:` từng phần cách nhau bằng dấu cách, vai trò trong ngoặc. A, B, N, N1 là chỗ trống.
- `mở rộng` (một dòng riêng) đánh dấu điểm ngoài giáo trình.
- `điền:` đáp án trong ngoặc tròn, sau đó là các lựa chọn (cách nhau bằng dấu cách), nghĩa, `vì:`. Nhiều đáp án đúng: `(は/も)`.
- `xếp:` một câu đúng; máy tự cắt mảnh và xáo trộn. Trật tự khác cũng đúng thì thêm `| cũng: câu khác`.
- `chọn:` nghĩa hoặc yêu cầu, rồi các câu, đánh `*` trước câu đúng.

```
ĐỌC: Trước nhà ga
ここは駅です。 | Đây là nhà ga.
あそこはぎんこうです。 | Đằng kia là ngân hàng.
hỏi: Ngân hàng ở đâu? | *Đằng kia | Ngay đây | câu 2 | vì: あそこはぎんこうです.

NGHE: Mua giày
cảnh: Linh xem giày trong cửa hàng.
Linh: このくつはいくらですか。 | Đôi giày này giá bao nhiêu?
Người bán: 千円です。 | Một nghìn yên.
hỏi: Giá bao nhiêu? | *1.000 yên | 100 yên | câu 2 | vì: 千円 là một nghìn yên.

NÓI
これをください。 | Cho tôi cái này.
```

- Câu hỏi: nội dung, các đáp án (một đáp án có `*`), `câu N` là câu chứa đáp án (đếm từ 1 trong bài đó), `vì:`.
- Lựa chọn và đáp án được xáo trộn tự động.

## Tách từ và chú giải

Câu tiếng Nhật viết bình thường. Máy tách theo từ của bài này và các bài trước (kể cả dạng chia), trợ từ, です và các dạng của nó, tên người.

| Viết | Nghĩa |
|---|---|
| `この ほん` | dấu cách ép tách tại đó (không hiện ra) |
| `[こんにちは]` | giữ thành một khối |
| `[猫:ねこ]` | chữ chưa dạy, cho biết cách đọc |
| `[猫:ねこ:con mèo]` | thêm nghĩa |
| `[は::nhấn mạnh sự đối lập]` | đổi lời giải thích của một trợ từ |

Gặp thông báo “Từ chưa dạy hoặc chưa tách được”: thêm từ vào mục TỪ, thêm tên vào TÊN, hoặc chú giải ngay trong câu.

## Dạng chia

Động từ và tính từ ghi ở mục TỪ bằng dạng từ điển, kèm `loại:`. Không có `loại:` thì máy chỉ nhận đúng chữ đã ghi.

| `loại:` | Từ | Ví dụ | Dạng được nhận |
|---|---|---|---|
| `động 1` | tận cùng う つ る む ぶ ぬ く ぐ す | 行く, のむ, ある | ます ません ました ませんでした ましょう, たい (và たく たくて たくない たくなかった たかった), て, た, たり, たら, ない なかった ないで なければ なくて, ます bỏ ます thêm に (見に, 買いに) |
| `động 2` | tận cùng る sau âm hàng i hoặc e | 食べる, みる | như trên |
| `động 3` | する, 来る (くる), từ tận cùng する | する, 来る | như trên |
| `tính い` | tận cùng い | 高い, いい | く くて くない くなかった かった かったり かったら |
| `tính な` | không kèm な | しずか | しずかな |

- Gõ không dấu cũng được: `loai: dong 1`, `loai: tinh い`.
- です không thuộc dạng chia: 高くないです gồm 高くない và です. ませんか là ません + か.
- Không nhận thể ます bỏ ます đứng một mình (起き); chỉ nhận khi có に, và không nhận nếu phần trước に là một từ đã dạy (休みに là 休み và に). ても là て và も. Chưa nhận thể khả năng, bị động, ý chí, điều kiện và kính ngữ như くださいます.
- 行く, ある, いい, する, 来る chia bất quy tắc, máy tự xử lý. 来る đọc きます, こない, きて.
- Từ hoặc tên ghi đúng như vậy được ưu tiên hơn dạng chia (下 した hơn した của する). Hai từ cùng một dạng (きる và くる đều cho きます) thì có “Lưu ý”.
- Cách viết sau `viết:` cũng được chia theo, nên bài viết おきます vẫn khớp khi máy nghe ra 起きます.
- Chỉ dùng trong câu những dạng đã dạy; máy không kiểm tra việc này.

## Sửa và thay bài

Nạp lại tệp cùng số bài sẽ thay bài cũ. Mục nào phần tiếng Nhật không đổi thì giữ nguyên mã, nên tiến độ và thẻ ôn vẫn còn. Sửa chữ hoặc cách đọc của một từ thì từ đó được tính là từ mới. Bài có sẵn trong ứng dụng không thay được trên điện thoại.

## Câu lệnh cho trợ lý AI

Câu lệnh đầy đủ (yêu cầu, định dạng, những gì đã dạy) do lệnh `prompt` sinh ra từ nội dung hiện có nên luôn đúng; không chép tay danh sách từ vào đây. Ví dụ cho bài 4:

```
cd android
./gradlew -q :core:lesson --args="prompt 4"
```

Mở tệp `lessons/yeu-cau-bai-04.txt`, sửa dòng “Chủ đề và giáo trình tương ứng của bài” rồi dán toàn bộ vào trợ lý AI. Nếu đã soạn thêm bài chưa đóng gói, liệt kê sau số bài: `--args="prompt 5 lessons/bai-04.txt"`.
