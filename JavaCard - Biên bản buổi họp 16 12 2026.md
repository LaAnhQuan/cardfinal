# JavaCard – Biên bản buổi họp 16/12/2026

Dec 16, 2026 · @vu

## Mốc thời gian

Có hai mốc chính: thi trắc nghiệm ngày Dec 28, 2026 (cô sẽ chốt lại) và báo cáo kết thúc học phần ngày Jan 4, 2027. Muộn nhất tối nay cô sẽ gửi lại toàn bộ mốc và yêu cầu cho cả lớp.

| Thời gian | Việc | Ghi chú |
| --- | --- | --- |
| Tối 16/12 | Cô gửi lại các mốc, yêu cầu và timeline | Gồm cả yêu cầu báo cáo: độ dài, nội dung cần thể hiện |
| Thứ 4, Dec 23, 2026 | Cô gửi yêu cầu nộp **bài báo cáo điều kiện** | Hạn nộp rất ngắn. Tuần sau không cần lên lớp |
| Thứ 2, Dec 28, 2026 | **Thi trắc nghiệm** tại trường | Lớp chọn 28/12 thay cho 30/12, chờ cô chốt. Khoảng 30 phút, khoảng 40 câu |
| Thứ 2, Jan 4, 2027 | **Báo cáo kết thúc học phần** | Ban đầu là 2/1 nhưng trùng nghỉ Tết nên dời sang 4/1. Bắt đầu đúng 7h |

**Lưu ý về thi trắc nghiệm:**

- Phải dùng **wifi của trường** mới vào được hệ thống. Cô sẽ gửi mật khẩu trước để test; nhóm tự chủ động nhờ người ở trường test giúp.
- Không làm bài trắc nghiệm thì **không đủ điều kiện báo cáo**.
- Cô sẽ báo sớm các ca thi. Cần đổi ca vì lý do bất khả kháng thì phải báo trước, không để sát ngày.
- Thi sớm cũng phải qua, trượt thì mất luôn quyền báo cáo.

**Lưu ý về buổi báo cáo:** đúng 7h nhóm đầu tiên phải sẵn sàng, cô không chờ. Mỗi nhóm chậm 5–10 phút sẽ kéo theo các nhóm và các lớp sau.

## Yêu cầu project JavaCard cô nhắc

Điều cô nhấn mạnh nhất: mỗi nhóm phải tự hiểu và giải thích được luồng của mình. Buổi trước nhiều nhóm có luồng giống hệt nhau nhưng không giải thích được, vì luồng do người khác tạo hộ. Nếu nhờ ai tạo, phải hỏi cho ra vì sao làm như vậy.

### 1. Xác thực thẻ (challenge – response)

1. Khi khởi tạo thẻ: thẻ sinh cặp khóa (RSA hoặc ECC). **Private key giữ trên thẻ**, gửi **ID thẻ + public key** lên host để lưu vào CSDL.
2. Mỗi lần cắm thẻ: host gửi một **challenge** (thử thách) xuống thẻ.
3. Thẻ **ký** lên challenge bằng private key rồi gửi chữ ký về.
4. Host **verify** chữ ký bằng public key đã lưu. Đúng thì cho đăng nhập, sai thì từ chối.

Dùng RSA hay ECDSA đều được. Cô không bắt buộc thuật toán nào, miễn hợp lý và giải thích được.

### 2. Mã hóa dữ liệu trên thẻ

- Dữ liệu trên thẻ được mã hóa (AES) bằng **master key**.
- Master key cũng phải được **bọc (mã hóa bằng AES)**. Khóa dùng để bọc master key được **dẫn xuất từ mã PIN**.
- Khi nhập PIN: dẫn xuất khóa từ PIN, mở master key, rồi dùng master key giải mã dữ liệu.
- Phải xem kỹ **hàm dẫn xuất khóa (KDF)**: dùng **Argon2** hoặc **PBKDF2**, chọn số vòng lặp phù hợp với tài nguyên của thẻ. Cô sẽ hỏi nhóm dùng loại nào và dùng như thế nào.
- Khi cô hỏi "mã hóa dữ liệu bằng khóa nào", phải trả lời đúng trọng tâm: dữ liệu mã hóa bằng master key, còn khóa sinh từ PIN chỉ dùng để bọc master key.
- Sinh master key ngẫu nhiên là được, nhưng phải có bước bảo vệ (bọc) khóa đó.

### 3. Mã PIN

- Khi cấp thẻ: đặt sẵn một **PIN mặc định** (ví dụ 111111). Không bắt người cấp tự nhập PIN, cũng không sinh PIN ngẫu nhiên.
- **Lần đầu cắm thẻ, bắt buộc đổi PIN.** Lý do: nhiều hệ thống dùng mật khẩu mặc định mà không ép đổi, nên người khác có thể vào tài khoản và dùng quyền của người đó.
- Người dùng phải **tự đổi được PIN**, không phải chỉ admin mới đổi được.

### 4. ID thẻ

ID thẻ **không sinh ngẫu nhiên** mà theo format, giống thẻ nhân viên hay thẻ sinh viên. Thứ tự gồm: **đơn vị cấp + ngày cấp + số thứ tự cấp**.

### 5. Demo chức năng theo đề tài

Ngoài lưu trữ, mã hóa và xác thực, mỗi đề tài phải **demo nghiệp vụ thật** của thẻ, không chỉ một nút "Thanh toán".

- Ví dụ quản lý thư viện: chọn sách, bấm mượn sách, khi mượn thì chạy xác thực.
- Ví dụ sân pickleball: chọn dịch vụ (thuê sân, thuê vợt, nước uống...) rồi thanh toán.
- **Nạp tiền:** cô không quá coi trọng. Mô phỏng được là điểm cộng; tự bấm nạp 500 nghìn hay 1 triệu cô vẫn chấp nhận.

### 6. Giao diện admin và app

- **Bắt buộc có giao diện admin trên máy tính.** Làm web hay desktop app đều được. Làm admin trên di động thì cô không đồng ý.
- Thêm app di động cho người dùng là điểm cộng, ví dụ xem số dư, quẹt thẻ mỗi lần chơi trò ở khu vui chơi.

### 7. Tạo nhiều thẻ trên trình giả lập

- Nếu chỉ có một cổng giả lập, tạo thẻ mới sẽ **ghi đè thẻ cũ**. CSDL vẫn lưu ID và public key của mọi thẻ, nhưng chỉ xác thực được thẻ mới nhất.
- Muốn có nhiều thẻ thì mở thêm cổng giả lập cho mỗi thẻ mới. Cô không bắt buộc việc này.

### 8. Câu hỏi cô để các nhóm tự nghĩ: quên mã PIN

Nếu người dùng quên PIN thì không mở được master key, nên dữ liệu không giải mã được. Các nhóm phải tự thiết kế:

- Luồng phía **admin**: admin làm cách nào để lấy lại được master key cho người dùng?
- Khi **đổi PIN**: giải mã rồi mã hóa lại như thế nào?

Cô **không trả lời trước** và sẽ hỏi trong buổi báo cáo. Cô không muốn tất cả các nhóm trả lời theo cùng một kiểu.

### 9. Trình bày và báo cáo

- **Không cần làm slide.** Nhóm trình bày trực tiếp, cô kiểm tra lướt chức năng (đã xem buổi trước) rồi hỏi ngay trên project.
- **Phân công phải rõ ràng.** Ai làm phần nào thì trả lời chi tiết phần đó, nhưng mọi thành viên phải nắm cơ bản cả project. Không được nói "phần này em không làm nên không biết".
- **Cả nhóm phải thống nhất trước buổi báo cáo.** Tránh lặp lại chuyện buổi trước: người này nói có 5 quyền, người kia nói 2 quyền.
- **Báo cáo viết:** không cần in bản cứng, nhưng bản mềm phải trình bày đẹp như đồ án. Độ dài và nội dung cần có, cô sẽ ghi trong yêu cầu gửi sau.

### Ngoài lề: đồ án tốt nghiệp

- Tự kiểm tra kỹ điều kiện làm đồ án (tỷ lệ tín chỉ, GPA từ 1.9 trở lên). Phần mềm đang trục trặc nên danh sách phòng đào tạo gửi có thể sai; thấy thiếu hoặc nhầm thì chủ động phản hồi ngay.
- Thắc mắc về việc xét theo tín chỉ tích lũy khi đã đổi điểm tiếng Anh: cô sẽ hỏi chung giúp cả lớp.

## Câu hỏi cần chuẩn bị và nhận xét từng nhóm

Cô nói rõ là kiểu gì cũng sẽ hỏi những câu dưới đây khi báo cáo. Nhóm nào trả lời được hết thì cô cho 10 điểm.

- [ ] Thẻ tạo cặp khóa như thế nào? Gửi gì lên host, giữ lại gì trên thẻ, lưu vào CSDL ra sao?
- [ ] Luồng challenge – response: ai gửi challenge, thẻ ký thế nào, host verify thế nào?
- [ ] Mã hóa dữ liệu bằng khóa nào? Master key được bảo vệ ra sao?
- [ ] Dùng hàm dẫn xuất khóa nào (Argon2 hay PBKDF2), bao nhiêu vòng lặp, vì sao?
- [ ] Người dùng quên PIN thì admin lấy lại master key bằng cách nào?
- [ ] Đổi PIN thì giải mã rồi mã hóa lại như thế nào?
- [ ] ID thẻ được sinh theo format nào?
- [ ] Demo nghiệp vụ của đề tài chạy xác thực ở bước nào?

**Nhận xét riêng cho từng nhóm trong buổi:**

| Nhóm | Cô nhận xét |
| --- | --- |
| Châu Tùng Dương | Buổi trước triển khai khá tốt. Cần đổi ID thẻ sang dạng có format; đang làm app Android để người dùng tự đổi PIN. Được giao hỗ trợ nhóm Đoàn |
| Nguyễn Duy Trường, Quốc Việt, Tuấn Anh, Doãn Vinh | Demo trên di động chậm; làm admin trên di động là không được, phải chuyển sang máy tính. Trả lời sai câu mã hóa dữ liệu bằng khóa nào; cần nắm lại luồng |
| Phạm Khắc Tú, Trung Anh, Xuân | Đã làm lại giao diện, mã hóa AES, xác thực bằng ECDSA, có demo thanh toán. Chưa bảo vệ master key; cần xem lại hàm dẫn xuất khóa |
| Giang, Đoàn, Quân, Ngọc Bảo | Chưa rõ cách tạo nhiều thẻ khi chỉ có một cổng giả lập; nhóm Dương sẽ hỗ trợ |

## Transcript đã chuẩn hóa

Transcript tự động của Teams đã được sửa chính tả, ngữ pháp và thuật ngữ (ví dụ "canh" thành "các anh", "mã tin" thành "mã PIN", "SCDSA" thành "ECDSA", "Agon 2" thành "Argon2", "Kathy" thành "ca thi"). Các câu liền nhau của cùng một người được gộp lại và bỏ bớt từ đệm. Chỗ nghe không rõ được ghi là \[không rõ\].

**\[00:00\] Cô Cao Thanh Vinh:** Ví dụ như các anh sẽ tạo ra cặp khóa như thế nào? Các anh gửi cái gì đi, giữ lại cái gì, hay vừa gửi đi vừa giữ lại, hay sẽ lưu trên cơ sở dữ liệu như thế nào? Sau đó, mỗi lần cắm thẻ vào thì xác thực bằng cách nào: ở đâu gửi challenge, và thẻ vượt qua challenge đó như thế nào để chứng minh "đúng là tôi đấy, cho tôi đăng nhập hệ thống đi".

Buổi trước, khi cô kiểm tra trực tiếp, cô thấy nhiều bạn để luồng rất giống nhau, và khi cô yêu cầu giải thích thì các bạn không giải thích được, vì luồng đó không phải của các bạn. Luồng đó là "anh bạn" tạo cho các bạn, nhiều khi các bạn không nắm được. Cùng một luồng như thế mà 10 nhóm giải thích theo 10 cách khác nhau, cô thấy không có cách nào hợp lý cả.

Nên lần sau "anh bạn" có tạo ra thì cũng hỏi xem tại sao lại tạo như thế. Các luồng này cô đã nói rất rõ ràng: ví dụ thẻ muốn xác thực với hệ thống thì hệ thống phải đưa ra thử thách, đúng không? Thẻ vượt qua thử thách đó, ví dụ mình sẽ ký lên thử thách như thế nào, gửi lại như thế nào, và trên host sẽ verify như thế nào. Verify OK thì cho đăng nhập, không OK thì thôi. Vậy nên các bạn phải nắm được các luồng đó thì mới thực hiện được.

**\[01:40\] Cô:** Cô yêu cầu: ngoài việc các anh hoàn thiện phần lưu trữ dữ liệu, mã hóa dữ liệu, xác thực, thì tất cả các đề tài phải có demo chức năng cho thẻ. Ví dụ các anh làm quản lý thư viện thì phải demo chức năng mượn sách: tôi chọn sách như thế nào, sau đó bấm mượn sách như thế nào, và khi bấm mượn thì nó chạy xác thực như thế nào. Hay các anh demo thẻ ở sân pickleball chẳng hạn, thì các anh chọn dịch vụ như thế nào: thuê sân, thuê vợt, nước uống, rồi thanh toán như thế nào. Các anh phải có demo chức năng cho thẻ, chứ không phải chỉ bấm "Thanh toán" rồi bảo "em demo đây".

Còn các anh hỏi phần nạp tiền có cần mô phỏng không, thì phần nạp tiền cô không quá coi trọng. Các anh mô phỏng được thì là điểm cộng, còn nếu các anh chỉ bấm vào và tự nạp 500 nghìn hay một triệu thì cô vẫn chấp nhận. Được chưa? Các anh đã hình dung được mong muốn của cô chưa?

**\[03:07\] Cô:** Cô nói ngoài lề một chút về đồ án tốt nghiệp: các bạn phải bám sát rất kỹ, vì đó là quyền lợi của các bạn. Các bạn phải đọc đúng quy định: trên bao nhiêu phần trăm tín chỉ, và GPA từ 1.9 trở lên thì được làm. Nếu bên đào tạo gửi danh sách mà thiếu hay nhầm gì thì các bạn phải chủ động. Phần mềm đang trục trặc một chút, nên danh sách đưa ra không hẳn đã chính xác hoàn toàn. Giờ các phòng ban đều rất bận, nếu mình quên không kiểm tra lại thì lẽ ra được làm đợt một lại phải đợi đến đợt sau. Lúc đó cũng khó kêu ai, nên việc của mình là chủ động xem kỹ, có vấn đề gì thì phản hồi.

**\[04:19\] Dương Công Hai:** Cô cho em hỏi, nhóm em hiện tại không xác thực bằng RSA mà xác thực bằng ECDSA thì có được không ạ?

**\[04:28\] Cô:** Cô không quan trọng các anh xác thực bằng gì, miễn là xác thực được. Còn xác thực bằng cái gì thì sau đó cô sẽ hỏi. Miễn là hợp lý, đúng là được, cô không bắt buộc phải dùng RSA để xác thực.

**\[04:51\] Đỗ Thị Thanh Thùy:** Cô ơi, em hỏi về đồ án ạ. Cô Hồng bên kia phản hồi là điều kiện sẽ dựa trên tín chỉ tích lũy, nhưng bọn em có phần đổi điểm tiếng Anh. Ví dụ bạn nào đổi cả 3 môn tiếng Anh thì đã không đăng ký mất 10 tín rồi, nên đương nhiên không đủ tín chỉ tích lũy và không được làm đồ án, trong khi đổi điểm tiếng Anh là hợp lệ. Em cũng không hiểu sao lại dựa trên tín chỉ tích lũy, trong khi có bạn chỉ nợ một môn lại không được làm, còn có bạn nợ 5–6 môn vẫn được làm.

**\[05:21\] Cô:** Cô hiểu rồi, tức là khi đổi điểm tiếng Anh thì họ căn cứ trên số tín đăng ký. Cái này để cô hỏi chung cho các bạn.

**\[05:58\] Cô:** Bây giờ về phần môn học, các anh còn thắc mắc gì nữa không?

**\[06:03\] Châu Tùng Dương:** Qua buổi báo cáo hôm trước, em thấy cô nhắc một vài nhóm là ID của thẻ không được sinh ngẫu nhiên. Cô cho em hỏi vì sao ạ?

**\[06:30\] Cô:** Cô mong muốn là khi cô cấp thẻ cho ông A, ông B, thì mã thẻ đó sẽ theo: thứ nhất là đơn vị cấp, thứ hai là ngày cấp, thứ ba là thứ tự cấp.

**\[06:54\] Cô:** Nhóm này hôm trước cô nhớ là triển khai cũng khá tốt.

**\[07:01\] Châu Tùng Dương:** Bọn em thắc mắc ở chỗ đó thôi, vì trước đó bọn em làm cơ chế sinh ngẫu nhiên, sau đó có kiểm tra chống trùng trong DB rồi. Nhưng em chưa hiểu tại sao lại không được.

**\[07:14\] Cô:** Cô hỏi các anh: các anh đi làm rồi đúng không? Thẻ nhân viên của các anh có sinh ngẫu nhiên hết không?

**\[07:27\] Châu Tùng Dương:** Không ạ, ID thì sẽ có cách đánh riêng.

**\[07:33\] Cô:** Nó có format đúng không? Kể cả thẻ sinh viên của các anh cũng thế. Cô mong muốn các anh làm theo hướng như thế.

**\[07:41\] Cô:** Câu hỏi chung cho tất cả các nhóm: các anh đã hoàn thiện được bao nhiêu phần trăm project rồi? Sau buổi hôm nay, cô sẽ note lại cho các anh các việc cần hoàn thành theo từng mốc. Các anh nhớ là buổi trắc nghiệm thì các anh phải dùng wifi của trường mới vào được hệ thống. Cô sẽ cố gắng sắp xếp và thông báo sớm các ca thi, để ví dụ anh này lỗi thì còn anh kia. Khi cô thông báo trước, nếu các anh có việc bất khả kháng cần đổi ca thi thì phải báo trước, chứ sát ngày mới báo thì sẽ khó xử lý. Các anh không có bài trắc nghiệm thì sẽ không đủ điều kiện để báo cáo nữa. Cô chỉ cho làm trắc nghiệm trong khoảng 30 phút. Nếu các anh làm project và hiểu hết rồi thì trắc nghiệm chắc 15 phút là xong.

**\[09:02\] Đinh Kiệt Vỹ:** Cô ơi, trắc nghiệm bao nhiêu câu ạ?

**\[09:05\] Cô:** Trắc nghiệm tương ứng với thời gian, ví dụ 30 phút thì khoảng 40 câu. Các anh hình dung là cô chỉ cho khoảng 30 phút thôi.

**\[09:22\] Cô:** Cô xem lại các nhóm hôm trước. Nhóm Nguyễn Duy Trường, Quốc Việt, Tuấn Anh, Doãn Vinh có ở đây không?

**\[09:45\] Nguyễn Duy Trường:** Có ạ.

**\[09:46\] Cô:** Nhóm các anh triển khai như thế nào rồi?

**\[09:51\] Nguyễn Duy Trường:** Nhóm em đang làm thêm dashboard quản lý ạ.

**\[09:55\] Cô:** Hôm trước các anh demo trên di động chậm quá. Hôm trước anh nào nghỉ nhỉ? Anh Doãn Vinh đâu, cô chưa thấy anh Vinh. Hôm nay anh ấy có đi không? Hoa Nhi xem giúp cô bạn này có đi học không?

**\[10:27\] Phạm Hoa Nhi:** Hôm nay bạn Vinh vắng, nhưng bình thường bạn ấy điểm danh đủ, chỉ vắng mỗi hôm nay thôi ạ.

**\[10:43\] Cô:** Hôm trước báo cáo anh này cũng vắng. Mà các anh đang làm admin quản lý trên di động thì cô không đồng ý đâu nhé. Nhóm triển khai lại như thế nào rồi, anh Trường?

**\[10:57\] Nguyễn Duy Trường:** Bọn em đang xây dựng thêm các chức năng trên web ạ.

**\[11:04\] Cô:** Hôm trước cô cũng đã note cho nhóm. Đủ hết các chức năng chưa? Xử lý ảnh trước chưa?

**\[11:19\] Nguyễn Duy Trường:** Đã có thể upload ảnh lên hồ sơ ạ.

**\[11:24\] Cô:** Đọc được hồ sơ, các thông tin rồi mã hóa làm xong chưa? Xác thực xong chưa? Mã hóa có đúng luồng không? Các anh mã hóa bằng khóa nào?

**\[11:42\] Nguyễn Duy Trường:** Cái PIN thì vẫn bằng RSA ạ.

**\[11:46\] Cô:** PIN là RSA là thế nào? Cô đang hỏi cách, chú ý nhé, các anh trả lời đúng trọng tâm câu hỏi của cô. Ví dụ câu hỏi: để mã hóa dữ liệu, các anh dùng khóa nào?

**\[12:06\] Nguyễn Duy Trường:** Dữ liệu thì mã hóa bằng AES ạ.

**\[12:16\] Cô:** Thế khóa của AES là khóa nào?

**\[12:25\] Nguyễn Duy Trường:** Khóa sẽ sinh ra từ mã PIN ạ.

**\[12:33\] Cô:** Không đúng. Cô vừa nói từ nãy mà anh không nghe rồi. Cô vừa nói lúc nãy xong mà bây giờ lại bảo là nó sinh ra từ mã PIN. Tóm lại các anh hình dung được cách cô hỏi rồi đúng không? Không có gì cả, nếu các anh tự làm thì 10 điểm. Nhóm này cũng lưu ý nhé.

**\[13:08\] Cô:** Xem tiếp nhóm anh Tú, Trung Anh, Xuân. Hôm nay thế nào rồi em?

**\[13:21\] Phạm Khắc Tú:** Hôm nay phần giao diện nhóm em đã làm lại và kết nối. Phần mã hóa dữ liệu thì em dùng AES, còn khóa thì em sinh ngẫu nhiên. Hiện tại phần bảo vệ khóa thì em chưa làm, tí nữa em triển khai.

**\[13:45\] Cô:** Cô hiểu rồi, tức là bây giờ mình sinh khóa ra và mang khóa đó đi mã hóa dữ liệu, nhưng chưa bảo vệ khóa đó đúng không?

**\[13:53\] Phạm Khắc Tú:** Dạ vâng, em chưa làm.

**\[13:54\] Cô:** Thế còn xác thực thì sao?

**\[14:00\] Phạm Khắc Tú:** Có ạ, em dùng ECDSA.

**\[14:12\] Cô:** Phần xác thực đúng không? Thế còn các chức năng demo như thanh toán được chưa?

**\[14:22\] Phạm Khắc Tú:** Được rồi ạ.

**\[14:24\] Cô:** Cô lưu ý với các anh: phần xác thực các anh có thể dùng RSA hoặc ECC như cô nói hồi trước. ECDSA của các anh là thuật toán chữ ký số dựa trên đường cong elliptic, cô hay gọi là ECC. Tóm lại các anh dùng cái gì cũng được, miễn là thể hiện được "tôi đã xác thực". Tuy nhiên các anh phải chú ý hàm dẫn xuất khóa: dẫn xuất khóa từ mã PIN để được khóa bọc master key, master key là khóa các anh mang đi mã hóa dữ liệu. Phần hàm dẫn xuất khóa thì như cô đã nói, các anh hoàn toàn có thể dùng loại mới như Argon2, hoặc PBKDF2. Các anh xem số vòng lặp các thứ sao cho phù hợp với tài nguyên trên thẻ.

**\[15:44\] Cô:** Thế còn nhóm anh Giang, anh Đoàn, anh Quân và anh Ngọc Bảo thì sao? Nhóm này thế nào rồi em?

**\[15:56\] Phạm Văn Đoàn:** Sau báo cáo về thì nhóm em vẫn đang tiếp tục cải thiện. Có một phần bọn em chưa hiểu lắm là phần tạo thêm thẻ cô bảo. Trên trình giả lập thì bọn em chưa biết phương án nào để thêm một thẻ cho một người dùng khác, vì trên một máy bọn em chỉ có một cổng giả lập thôi.

**\[16:27\] Cô:** Một cổng giả lập đúng không? Bây giờ anh tạo một thẻ mới thì nó tạo luôn cặp khóa RSA hoặc ECC. Anh tạo cặp khóa RSA thì anh gửi ID của thẻ với public key lên host, đúng không? Cô nói rồi, nó chỉ xác thực được tại thẻ đó thôi. Tí nữa em lại khởi tạo một thẻ mới thì nó lại đẩy ID thẻ mới với public key mới lên, tức là trên cơ sở dữ liệu của em sẽ lưu được ID và public key của tất cả các thẻ. Tuy nhiên để xác thực thì nó chỉ xác thực được thẻ cuối cùng thôi. Em bảo là em không có cơ chế nào để lưu lại các thẻ kia, em tạo thẻ mới thì thẻ trước mất rồi, có phải ý em như thế không?

**\[17:25\] Phạm Văn Đoàn:** Ý của em là muốn tạo thêm một thẻ khác thì phần đó xử lý thế nào ạ?

**\[17:33\] Cô:** Bây giờ em tạo mới bình thường một thẻ thì thẻ cũ em chỉ lưu được lên cơ sở dữ liệu ID và public key của thẻ đó, đúng chưa?

**\[17:50\] Phạm Văn Đoàn:** Thế thì trong thẻ bọn em sẽ phải lưu cả hai người, hay là sẽ xóa người cũ đi ạ?

**\[17:58\] Cô:** Anh Dương ơi, anh giải thích cách nhóm anh làm cho bạn ấy xem, có khi dễ hiểu hơn.

**\[18:06\] Châu Tùng Dương:** Sao Đoàn không mở thêm port nữa để giả lập? Tạo thêm thẻ thì coi như tạo thêm một trình giả lập nữa thôi. Sửa code để mỗi lần tạo thẻ mới thì mở thêm một port. Như vậy là hai thẻ giả lập ở hai vùng khác nhau.

**\[18:28\] Cô:** Hôm trước cô có nói là có nhóm thêm giả lập, có nhóm không. Cô không yêu cầu bắt buộc phải thêm, nhưng thêm thì dễ rồi, như nhóm anh Dương và mấy nhóm khác. Còn nếu em không thêm thì gần như em sẽ ghi đè lên thẻ cũ, vì nó chỉ có một cổng thôi. Ghi đè dẫn tới việc em chỉ xác thực được thẻ mới nhất. Thông tin các thẻ cũ chỉ còn lưu trên DB thôi, còn thẻ nào nữa đâu, trừ khi em giả lập thêm.

**\[19:17\] Cô:** Có vẻ bạn ấy vẫn chưa hiểu lắm. Thôi trao đổi thêm với nhóm anh Dương nhé, nhóm anh Dương hỗ trợ.

**\[19:33\] Châu Tùng Dương:** Dạ vâng ạ.

**\[20:02\] Cô:** Nhóm anh Dương hôm trước sao cô lại note là cần để người dùng tự đổi mã PIN nhỉ? Mã PIN các anh đang để bình thường chỉ admin mới đổi được đúng không?

**\[20:13\] Châu Tùng Dương:** Dạ vâng, nhưng bọn em đang sửa rồi ạ. Bọn em triển khai để người dùng có app trên Android và có cơ chế đổi mã PIN. Khi sinh thẻ thì bọn em cho mã PIN mặc định, sau đó người dùng sẽ đổi lại.

**\[20:32\] Cô:** Đúng rồi. Cô nói với tất cả các nhóm nhé: khi sinh thẻ, cô thấy nhiều nhóm hoặc đặt ngẫu nhiên, hoặc cứ phải nhập mã PIN. Tức là khi cô cung cấp cho anh A một thẻ thì các anh lại nhập mã PIN của anh A. Tại sao phần này các anh không fix sẵn mã PIN đi? Ví dụ mã PIN cung cấp là 6 số 1, và lần đầu tiên cắm thẻ vào thì yêu cầu đầu tiên là bắt buộc phải đổi mã PIN. Cái này chỉ là luồng logic thôi, nhưng hoàn toàn hợp lý. Vì có những hệ thống tạo mật khẩu mặc định cho mình nhưng khi đăng nhập lại không yêu cầu đổi. Người đổi thì không sao, người quên không đổi thì mã PIN của cô cũng giống mã PIN của em. Nhiều khi cô vào được tài khoản của em, dẫn tới những sự cố ngoài mong muốn: tôi vào tài khoản của ông A, ông B để thực hiện các quyền với vai trò của ông A, ông B, rất nguy hiểm. Nên cô yêu cầu tất cả các bạn: khi cấp thẻ thì tạo cho họ một mã PIN mặc định, và lần đầu tiên họ cắm thẻ thì yêu cầu đầu tiên là bắt buộc phải đổi mã PIN. Được chưa?

**\[22:01\] Cô:** Nhóm này khả năng là cũng tương đối ổn. Chưa có giao diện admin. Giao diện đó cơ bản là cô vẫn mong muốn các nhóm phải có admin, và admin thì chỉ trên máy tính thôi. Các anh làm app desktop hay làm web thì cô không quan tâm, miễn là trên máy tính. Các anh có thể làm thêm app di động thì khá ổn, ví dụ thông báo số dư, mở app lên để quẹt vào cái này cái kia, ví dụ khu vui chơi thì mỗi lần chơi trò sẽ quẹt thẻ như thế nào.

**\[22:49\] Cô:** Có những note chung như thế thì cô sẽ note chung với các bạn, rồi gửi lại timeline một lần nữa để chốt báo cáo luôn nhé. Thứ 4 ngày 30 tháng 12 thi trắc nghiệm, đến mùng 2 tháng 1 cô cho báo cáo kết thúc học phần luôn, ổn chưa?

**\[23:25\] Phạm Văn Đoàn:** Ngày bao nhiêu ạ? Hôm đó cô không nghỉ Tết ạ?

**\[23:35\] Cô:** Mùng 2 là Tết à? Ừ nhỉ, mùng 1 là Tết, cô quên. Các anh có về quê không? Dạo này cô cứ xuyên mải việc nên quên mất Tết luôn. Các anh có phải về quê thì cô đẩy lùi lịch cho các anh. Để cô chốt lịch của cô trước, rồi cô trao đổi với cô Thanh Vân để cô Thanh Vân tránh lịch ra. Các anh đã có lịch thi chưa? Chưa có đúng không? Thế thì mình cứ báo cáo sớm cho hoàn thành. Thế thì mùng 4 tháng 1 nhé.

**\[24:32\] Cô:** Chốt: 30 tháng 12 và mùng 4 tháng 1. Các anh nghe kỹ: trong tuần sau, cô sẽ gửi cho các anh yêu cầu nộp bài báo cáo điều kiện giữa kỳ và thời hạn sẽ rất ngắn. Tuần sau các anh không cần lên lớp nữa, hôm nay đã trao đổi rõ phần mã hóa, giải mã cuối cùng rồi. Cô sẽ gửi đúng vào thứ 4, và chỉ cho nộp trong một khoảng thời gian nhất định thôi. Cô sẽ gửi lại các mốc này cho các anh muộn nhất là trong tối nay để không quên. Các anh còn thắc mắc gì không?

**\[25:27\] Phạm Khắc Tú:** Cô cho em hỏi: nếu user quên mã PIN, thì theo nghiệp vụ là user thông báo lên admin, admin xác thực tài khoản và thẻ rồi reset mã PIN, sau đó user dùng mã đó để đổi thành mã PIN của mình. Hướng xử lý đó có tốt không, hay mình phải làm cách tốt hơn ạ?

**\[25:58\] Cô:** Đây chính là điều cô đang muốn, cô vừa định làm thành câu hỏi cho các anh. Bây giờ cô chỉ gợi ý thôi. Các anh hình dung: khi user quên mã PIN thì dữ liệu trên thẻ đang ở dạng mã hóa, đúng không? Khi user nhập mã PIN vào thì nó mới giải mã được master key, có master key thì mới giải mã được dữ liệu trên thẻ. Vậy nếu user quên mã PIN, thì có phải thẻ đó coi như mất không? Không phải. Lúc này phải cần đến admin. Nên hôm trước cô mới nói là không biết các anh xử lý phần admin như thế nào: admin phải làm thế nào để giải mã được, admin phải nhập cái gì. Luồng này cô sẽ không trả lời nữa, để cô hỏi xem các anh suy nghĩ thế nào cho hợp lý. Nếu bây giờ cô trả lời thì đến hôm sau tất cả các nhóm đều trả lời theo một mô típ, như thế không được.

Cô chỉ gợi ra câu hỏi thôi. Bình thường bây giờ các anh mã hóa và giải mã dữ liệu trên thẻ. Muốn giải mã được thì phải có master key, mà master key cũng được bọc bằng AES. Khóa để mã hóa master key đó sinh ra từ mã PIN. Vậy nếu tôi quên mã PIN thì tôi không mở được master key, không mở được master key thì dữ liệu của tôi không giải mã được. Thế thì có phải hết, coi như dữ liệu trên thẻ không giải mã được nữa không? Các anh suy nghĩ cho cô luồng bên admin: làm sao để admin lấy lại được master key cho tôi? Và cơ chế khi tôi đổi mã PIN thì nó sẽ giải mã rồi mã hóa lại như thế nào? Cái này cô sẽ không trả lời, Tú ạ. Cô sẽ hỏi ngay, lẽ ra không ai lại đi nêu trước câu hỏi như thế này. Đây là hướng xử lý của các anh nhé.

**\[28:22\] Cô:** Anh Tú còn nghĩ ra được câu hỏi, có khi mấy nhóm khác còn chưa nghĩ đến. Nhưng kiểu gì cũng bị hỏi đấy. Cô nói là buổi cuối sẽ không hỏi cả 3 lớp trong một ngày như hôm trước, mà cô phải tách ngày ra để hỏi. Cô ngồi cả ngày nghe báo cáo thì mới ngồi lâu được, nhưng cơ bản hỏi xong buổi đầu tiên là cô đã biết nhóm nào làm và làm như thế nào rồi. Các anh phải biết báo cáo cho cô. Tóm lại cô sẽ note hết lại cho các anh, các anh cứ theo mốc đó mà làm.

**\[29:10\] Châu Tùng Dương:** Cô ơi, báo cáo có giới hạn độ dài không ạ?

**\[29:13\] Cô:** Có. Cô sẽ viết luôn trong yêu cầu là báo cáo như thế nào. Các anh chú ý: cô không cần in bản cứng, nhưng bản mềm phải làm đẹp như đồ án. Đây cũng là một bước để các anh viết báo cáo tiếp. Không cần in cho tốn kém, nhưng cô sẽ thu bản mềm. Độ dài tối đa, tối thiểu bao nhiêu, cần thể hiện gì trong báo cáo, cô sẽ note hết.

**\[29:51\] Phạm Khắc Tú:** Cô có thể gửi phần note của cô về buổi kiểm tra tiến độ trước và phần bảo mật vào nhóm được không ạ?

**\[30:05\] Cô:** Cô nói từ nãy đến giờ rồi, không note nữa. Có gì cứ hỏi anh Dương, anh Dương hiểu rồi đấy. Cô sẽ không note lại phần bảo mật này nữa, phần này cô sẽ hỏi. Cô chỉ yêu cầu các anh về xem hàm dẫn xuất khóa: các anh dùng loại nào và dùng như thế nào.

**\[30:44\] Cô:** Rút kinh nghiệm từ buổi hôm trước, cô yêu cầu: cô đã chốt 7 giờ báo cáo thì đúng 7 giờ nhóm đầu tiên phải sẵn sàng hết rồi. Đến lúc đó cô chỉ nghe báo cáo thôi, cô không đợi nữa. Mỗi nhóm đợi 5 phút, 10 phút thì kéo theo các nhóm sau và các lớp sau đợi rất khổ, nên cô nhấn mạnh là yêu cầu các anh đúng giờ.

**\[31:51\] Châu Tùng Dương:** Cô ơi, về phần trình bày thì các nhóm vẫn phải làm slide đầy đủ, và mỗi nhóm khoảng bao nhiêu phút ạ?

**\[31:57\] Cô:** Cô không cần các anh làm slide nữa. Cô chỉ yêu cầu các anh trình bày thôi, rút ngắn cho các anh. Ví dụ phần này buổi trước cô xem rồi, thì bây giờ cô kiểm tra lướt lại nhanh chức năng. Sau đó cô hỏi gì thì hỏi trên chính project đó. Còn việc anh nào làm gì, phân công công việc thì phải rõ ràng theo hướng dẫn. Không thể bảo là phần này em không làm nên em không nắm rõ. Trước buổi báo cáo với cô, nhóm các anh phải ngồi với nhau để nắm rõ mình thể hiện những gì. Phần đó mình không đảm nhiệm nhưng vẫn phải nắm được cơ bản; còn chi tiết thì ai làm phần đó sẽ trả lời. Tránh tình trạng như buổi trước: ông A bảo nhóm em có 5 quyền, ông B bảo có 2 quyền; ông A bảo cái này làm thế này, ông B bảo phải làm khác. Như thế thể hiện sự không đồng nhất trong chính nhóm các anh.

**\[33:17\] Cô:** Tí nữa cô sẽ ngồi viết luôn timeline lại cho các anh, các anh cứ theo đó mà làm. Nếu không còn câu hỏi nào nữa thì nghỉ nhé. Các anh bố trí hoàn thiện project, viết quyển báo cáo, chuẩn bị bài điều kiện, và xem lịch: thứ 4 ngày 30 tháng 12 các anh phải lên trường để trắc nghiệm. Các anh muốn lên trường ngày 30 hay ngày 28 tháng 12? Lịch học của các anh là thứ 2 và thứ 4 đúng không? Muốn lên sớm để về nghỉ Tết sớm cũng được.

**\[34:01\] Phạm Khắc Tú, Đỗ Thị Thanh Thùy:** Ngày 28 thì càng tốt ạ.

**\[34:07\] Cô:** Ngày 28 hả? Rồi cô sẽ báo lại lịch chốt cho các anh. Sớm thì được, nhưng sớm mà vẫn phải qua nhé các anh, sớm mà trượt thì mất quyền báo cáo luôn, cũng mệt đấy. Cô nói rồi, các anh phải chủ động: cô sẽ gửi mật khẩu trước để các anh vào test. Còn việc các anh nhờ ai ở trường test thế nào là việc của các anh, vì phải dùng wifi của trường mới được. Cô sẽ chốt lại và gửi muộn nhất trong tối nay cho cả lớp.
