# Dino Music · Đối chiếu chuyển động Android

Nguồn tham khảo và mã chuyển thể theo GPL-3.0 từ [Mochy Music của realidkroo](https://github.com/realidkroo/Mochy-Music/tree/483fca24dc3ed8040af360103171cd839e2f8eec/app/src/main). Dino Music do FALLENzx phát triển từ SimpMusic. Giữ giấy phép và thông tin tác giả ban đầu khi phân phối.

## Cách đọc danh mục

[Tải bảng CSV](mochy-motion.csv) để lọc theo màn hình, tệp, hàm, số dòng và API. Quét 1.384 tệp Kotlin trong app/src/main và hai XML animation của widget bằng `python3 tools/mochy_motion.py /path/to/Mochy-Music`. Bảng liệt kê 4.049 vị trí trong 423 tệp. Mỗi dòng là một kết quả tìm mẫu trong mã. Một hiệu ứng có thể dùng nhiều API, một lệnh vẽ có thể là tĩnh. Tên hàm là khai báo gần nhất phía trên. Cần xem tệp nguồn để biết nơi gọi các thành phần dùng chung và các giá trị truyền qua biến. Hiệu ứng tự vẽ bằng đồng hồ hoặc shader riêng có thể không được nhận diện.

## Các phần đã chuyển

Thông số spring được ghi theo thứ tự dampingRatio và stiffness. Các mốc thời gian tính bằng mili giây. Chưa đo trên máy thật.

| Màn hình | Nguồn Mochy | Tệp Dino | Phần đã áp dụng |
|---|---|---|---|
| Thanh điều hướng | NavPill.kt | LiquidGlassAppBottomNavigationBar.android.kt | Hai mép 0.82/700 và 0.82/320, nâng 0.55/420, hạ 0.7/300, nghỉ 450. Kính dùng Kyant sẵn có. |
| MiniPlayer | MorphingCover.kt | LiquidGlassAppBottomNavigationBar.android.kt | Bìa cao 48 dp, video rộng 85 dp, chuyển bìa 350, nút 19 dp. |
| Trang chủ | HeroCarousel.kt, PageWipe.kt | HomeSpotlight.kt | Đổi ảnh sau 5500, trượt 1150 với đường cong (0.32, 0, 0.15, 1), chuyển độ cong 260. Mép mềm 0.55, độ trễ 0.25. Dùng mặt nạ Compose. |
| Thẻ và chip | Press3D.kt | Press3D.kt, SmokedGlass.kt | Độ nghiêng tối đa 7°, co còn 97%, spring không nảy với độ cứng 420. |
| Trình phát | ProgressiveBlur.kt, AgslShader.kt, GlassKit.kt | ProgressiveBlur.android.kt, AgslShader.android.kt, CoverFeather.kt | Mờ tăng dần theo chiều dọc, hai lượt shader trên ảnh tĩnh Android 13+. Chất lượng chọn theo phiên bản hệ điều hành. |
| Phát và chuyển bài | flagship/TransportIcons.kt, transport_play.xml, transport_skip.xml | TransportIcons.kt, PhoneTransport.kt | Chuyển vector thành Path, co còn 50% trong 110, bật lại 0.34/420. Tam giác chuyển bài 0.6/320. |
| Nút lặp và yêu thích | FlagshipTransport.kt, LikeBurst.kt | ImmersivePlayer.kt | Nhấn 0.54/720. Xoay 28° trong 120 rồi trả 0.4/260. Tim nảy 0.3/360, hạt 620. Chưa có đường bay về nút. |
| Lời đồng bộ | LyricsScreen.kt, LyricsStagger.kt | LyricsView.kt, PhoneLyricsStagger.kt | Cuộn 950 với đường cong (0.42, 0, 0.16, 1), độ trễ 55 mỗi dòng tối đa 9 dòng, nghỉ đọc 3500. |
| Lời và hàng đợi | PlayerBottomCardStack.kt, MiniLyricsTicker.kt | PlayerPageCards.kt | Kéo 70 dp, ngưỡng 35%, vận tốc 1.8, trả 0.78/340. Dòng xem trước dùng 0.86/StiffnessLow. |

## Giới hạn

Bộ chọn Android có Flagship, Poster, Timeline, Lyrics, Turntable, iPod, Video, Bedside, Bedside Tiles, Module và Floating. Các bố cục dùng cùng luồng dữ liệu và điều khiển hiện tại. Video cần nguồn video có sẵn. iPod cung cấp vòng điều khiển, Module cung cấp thẻ hàng đợi, Bedside cung cấp đồng hồ. Chưa chuyển hệ menu và Cover Flow của iPod, trình sửa skin Module, chế độ màn hình khóa, hiệu ứng gacha, tất cả hoạt ảnh karaoke, widget hoặc toàn bộ màn hình cài đặt. Các mục còn lại trong CSV là danh mục tham khảo, chưa xác nhận tương đương. Người dùng đã chọn biểu tượng Android thay thế vẫn giữ lựa chọn đó.
