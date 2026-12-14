# Dino Music · Đối chiếu chuyển động Android

Nguồn tham khảo và mã chuyển thể theo GPL-3.0 từ [Mochy Music của realidkroo](https://github.com/realidkroo/Mochy-Music/tree/483fca24dc3ed8040af360103171cd839e2f8eec/app/src/main). Dino Music do FALLENzx phát triển từ SimpMusic. Giữ giấy phép và thông tin tác giả ban đầu khi phân phối.

## Cách đọc danh mục

[Tải bảng CSV](mochy-motion.csv) để lọc theo màn hình, tệp, hàm, số dòng và API. Quét 1.384 tệp Kotlin trong app/src/main và hai XML animation của widget bằng `python3 tools/mochy_motion.py /path/to/Mochy-Music`. Bảng liệt kê 4.049 vị trí trong 423 tệp. Mỗi dòng là một kết quả tìm mẫu trong mã. Một hiệu ứng có thể dùng nhiều API, một lệnh vẽ có thể là tĩnh. Tên hàm là khai báo gần nhất phía trên. Cần xem tệp nguồn để biết nơi gọi các thành phần dùng chung và các giá trị truyền qua biến. Hiệu ứng tự vẽ bằng đồng hồ hoặc shader riêng có thể không được nhận diện.

## Các phần đã chuyển

Thông số spring được ghi theo thứ tự dampingRatio và stiffness. Các mốc thời gian tính bằng mili giây. Chưa đo trên máy thật.

| Màn hình | Nguồn Mochy | Tệp Dino | Phần đã áp dụng |
|---|---|---|---|
| Thanh điều hướng | NavPill.kt | LiquidGlassAppBottomNavigationBar.android.kt | Hai mép 0.82/700 và 0.82/320, nâng 0.55/420, hạ 0.7/300, nghỉ 450. Kính dùng Kyant sẵn có. |
| Kéo MiniPlayer | BottomSheet.kt, MochyMotion.kt | PhonePlayerHost.kt, ImmersivePlayer.kt | Chạm 0.94/240. Kéo 36 dp hoặc 300 dp/s, thả 1.0 với tần số góc 15.5–42. Cắt ảnh theo khung, giữ tỷ lệ. |
| Thanh dưới Flagship | FlagshipBottomBar.kt, PagesPill.kt | FlagshipBar.kt | Nút 0.5/700, âm lượng 0.7/500 và 0.8/380. Dùng bộ điều khiển âm lượng thiết bị của Dino. |
| Menu bài hát | PlayerActionMenu.kt, PlaylistSheetKit.kt | ModalBottomSheet.kt | Lưới thẻ hai cột, góc 18 dp, khoảng cách 10 dp. |
| MiniPlayer | MorphingCover.kt | LiquidGlassAppBottomNavigationBar.android.kt | Bìa cao 48 dp, video rộng 85 dp, chuyển bìa 350, nút 19 dp. |
| Trang chủ | HeroCarousel.kt, PageWipe.kt | HomeSpotlight.kt | Đổi ảnh sau 5500, trượt 1150 với đường cong (0.32, 0, 0.15, 1), chuyển độ cong 260. Mép mềm 0.55, độ trễ 0.25. Dùng mặt nạ Compose. |
| Thẻ và chip | Press3D.kt | Press3D.kt, SmokedGlass.kt | Độ nghiêng tối đa 7°, co còn 97%, spring không nảy với độ cứng 420. |
| Trình phát | ProgressiveBlur.kt, AgslShader.kt, GlassKit.kt | ProgressiveBlur.android.kt, AgslShader.android.kt, CoverFeather.kt | Mờ tăng dần theo chiều dọc, hai lượt shader trên ảnh tĩnh Android 13+. Chất lượng chọn theo phiên bản hệ điều hành. |
| Phát và chuyển bài | flagship/TransportIcons.kt, transport_play.xml, transport_skip.xml | TransportIcons.kt, PhoneTransport.kt | Chuyển vector thành Path, co còn 50% trong 110, bật lại 0.34/420. Tam giác chuyển bài 0.6/320. |
| Nút lặp và yêu thích | FlagshipTransport.kt, LikeBurst.kt | ImmersivePlayer.kt | Nhấn 0.54/720. Xoay 28° trong 120 rồi trả 0.4/260. Tim nảy 0.3/360, hạt 620. FlyingHeart.kt vẽ đường bay vào 460, lơ lửng 640, bay về 540 và bật lại 0.35/520. |
| Lời đồng bộ | LyricsScreen.kt, LyricsStagger.kt | LyricsView.kt, PhoneLyricsStagger.kt | Cuộn 950 với đường cong (0.42, 0, 0.16, 1), độ trễ 55 mỗi dòng tối đa 9 dòng, nghỉ đọc 3500. |
| Lời và hàng đợi | PlayerBottomCardStack.kt, MiniLyricsTicker.kt | PlayerPageCards.kt | Kéo 70 dp, ngưỡng 35%, vận tốc 1.8, trả 0.78/340. Dòng xem trước dùng 0.86/StiffnessLow. |

## Các thao tác bổ sung trên điện thoại

| Vị trí | Thao tác | Nguồn Mochy và phạm vi chuyển |
|---|---|---|
| Trang chủ | Bấm biểu tượng trộn cạnh nút phát khi có ít nhất bốn bài gợi ý. Đóng trước khi dừng để hủy. | HeroCarousel.kt. Quay 3500–9000, chọn ngẫu nhiên một trong tối đa mười bài rồi mở radio của bài đó. |
| Trình phát | Giữ nút trước hoặc sau để nghe chậm hoặc nhanh. Thả tay để trả lại tốc độ. | PlayerControls.kt và FlagshipTransport.kt. Nhân tốc độ hiện tại với 0.5 hoặc 2, giữ cao độ và giới hạn tốc độ từ 0.25 đến 4. |
| Video | Tua ±10 giây trên màn hình từ 340 dp khi có thời lượng xác định. | FlagshipTransport.kt. Xoay 32° trong 120, trả 0.4/260. |
| iPod | Vuốt qua album, chạm bìa để lật, chọn bài hoặc chạm tên album để trở về. | IpodCoverFlow.kt. Trượt 0.85/280 và lật 0.92/140. Nhóm theo ID album trong hàng đợi, bài thiếu ID hiển thị riêng. |
| Bedside | Để đồng hồ nghỉ 15 giây hoặc chạm để đánh thức. | BedsideRest.kt. Giảm sáng 2400, đánh thức 260, dịch tối đa 8 dp mỗi phút trong 4000. |
| Module | Chọn Sửa để đổi độ rộng thẻ và bật tắt tên bài, sau đó Lưu. | Tùy chỉnh thẻ hàng đợi của Dino Music, chưa có bộ biên tập skin tự do của ModuleEditor.kt. |
| Lời bài hát | Các dấu chấm sáng lần lượt khi nhạc dạo. | LyricsInterludeDots.kt. Cách nhau 70, nhấp nhô theo chu kỳ 2600, độ sáng giảm theo thời gian phát. |

## Giới hạn

Các bố cục dùng trình phát và nguồn dữ liệu của Dino Music. Chưa chuyển toàn bộ dịch vụ phát, menu thư viện iPod, màn hình khóa, widget, âm thanh vòng quay, mọi hoạt ảnh karaoke hay toàn bộ màn hình cài đặt. CSV là danh mục tham khảo. Chưa xác nhận tương đương trên thiết bị.

Các biểu tượng dino_flagship_*.png và vector dino_*.xml của thanh phát và menu bài hát (trừ dino_mark) được chuyển từ app/src/main/res/drawable-nodpi và drawable của Mochy Music tại commit ghi ở đầu tài liệu, theo GPL-3.0.
