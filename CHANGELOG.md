# Nhật ký thay đổi (Changelog)

## ElementalMine 0.27.2: Thiên Thạch Trọng Lực đẹp hơn, sát mẫu hơn (08/12/2026)
- **Chiêu 6 Thiên Thạch Trọng Lực được làm đẹp lại** cho sát mẫu "Doomsday Meteor" hơn. Thời gian, sát thương và kích thước của chiêu không đổi, màu lửa cam vẫn giữ như mẫu.
  - Thêm 3 hình mới có đổ bóng sẵn (sáng phía trên, tối phía dưới): cụm mây bão, cụm lửa cuộn và tảng đá nhiều mặt.
  - Mây bão giờ là một dải dày gồm nhiều cụm mây nhỏ. Mây ở giữa màu xám xanh, mây ở rìa ửng hồng, mặt dưới hắt ánh lửa đỏ khi thiên thạch tới gần.
  - Thiên thạch là một tảng đá tối có nhiều mặt cắt và gân dung nham đỏ. Mặt dưới nóng chảy và sáng dần khi rơi.
  - Khi chạm đất, một đám bụi tối tím cuộn lên giống mẫu.
  - Cầu lửa là các cụm lửa cuộn có khối: vàng nóng ở chân, cam ở thân, đỏ sẫm ở đỉnh. Nó không còn bị cháy trắng xoá như bản trước.
  - Khói đỏ bốc lên sau vụ nổ cũng dùng cụm lửa cuộn. Khói chuyển từ đỏ lửa sang muội đen khi lên cao.
  - Vòng sóng xung kích và quầng sáng hố cháy được thu gọn quanh hố. Trước đây chúng trải rộng hết vùng chiêu, nhìn từ thấp thành các vệt sáng dài ngang màn hình.
- **Mây vanilla không còn vẽ đè lên hiệu ứng.** Hiệu ứng của mọi nguyên tố giờ được vẽ sau mây và mưa. Lỗi này có từ trước ở mọi nguyên tố.
- Sửa lại số liệu của bản 0.27.1: lớp hạt Lodestone của Trọng Lực sinh tối đa 15 hạt mỗi hiệu ứng mỗi tick (không phải 24) và không sinh hạt khi người chơi ở xa hơn 48 ô (không phải 96). Bản 0.27.1 trên trang tải chưa có giới hạn này, bản 0.27.2 thì có.
- Đã thử trong game (đồ hoạ phần mềm):
  - Xem chiêu 6 ở từng mốc thời gian, từ góc nhìn cao giống mẫu, và so từng khung với mẫu.
  - Hiệu ứng của chiêu thường Trọng Lực vẫn hiện đúng sau khi đổi thứ tự vẽ.
- Chưa thử:
  - Card đồ hoạ thật, shader (Oculus) và chế độ đồ hoạ Fabulous.
  - Chơi nhiều người.
  - Khối đá bay của chiêu Cưỡi Đá sau khi đổi thứ tự vẽ.

## ElementalMine 0.27.1: Thiên Thạch Trọng Lực làm lại, thêm hạt Lodestone cho Trọng Lực (08/12/2026)
- **Chiêu 6 Thiên Thạch Trọng Lực làm lại** theo mẫu "Doomsday Meteor" (three.js, giấy phép MIT, tác giả 00GameDevs). Mình chỉ lấy hình và màu, không chép mã. Màu lửa cam được giữ như mẫu, theo lựa chọn của bạn. Thời gian, sát thương và kích thước của chiêu không đổi.
  - Mây bão tụ lại trên cao và ửng đỏ dần khi thiên thạch tới gần. Trên mặt đất có xoáy gió trắng, còn kẻ địch bị nhấc lên có vòng gió quanh người.
  - Thiên thạch là khối đá tối, mặt dưới nóng chảy và bốc lửa. Khi rơi, nó kéo theo vệt gió và vòng gió trượt dọc thân.
  - Khi chạm đất có chớp sáng, vòng sóng và bụi tối cuộn ra, vết nứt dung nham loang rộng. Khối đá lún xuống rồi nóng đỏ.
  - Khoảng 0,6 giây sau, đá nổ thành cầu lửa vàng cam. Kèm theo đó là các vòng sóng xung kích và đá văng tung.
  - Còn lại một hố dung nham sáng, có khói đỏ bốc lên và tàn lửa bay.
- **Trọng Lực có thêm lớp hạt Lodestone** cho cả 6 chiêu, chạy chồng lên phần hình vẽ cũ. Lớp này luôn bật với Trọng Lực, dù bạn có dùng Photon hay không.
  - Khói mực đen bay theo đường đạn, xoáy quanh quả cầu và tràn ra khi chiêu trúng.
  - Bụi tím xoáy vào tay khi tụ lực, và xoáy vào quả cầu của Giếng và Nghiền Nát.
  - Tia lửa trắng hồng.
  - Tàn lửa bay dọc các cột sáng.
  - Mảnh đá thật, lấy từ khối đất dưới chân, bị hút lên hoặc văng ra.
  - Giếng có cú nổ dồn vào tâm, Ép có cú nện, còn Thiên Thạch có hạt riêng cho lúc rơi, chạm đất, nổ và cháy âm ỉ.
  - Số hạt có giới hạn: tối đa 24 hạt mỗi hiệu ứng mỗi tick, 110 hạt mỗi tick cho cả Trọng Lực, và không sinh hạt xa hơn 96 ô.
- Đã thử trong game (đồ hoạ phần mềm):
  - Xem chiêu 6 từ xa ở từng mốc thời gian: lúc rơi, lúc chạm đất, lúc nổ và lúc cháy âm ỉ.
  - Xem lớp Lodestone của Giếng, Cầu Trọng Lực và Nghiền Nát.
- Chưa thử:
  - Card đồ hoạ thật và shader.
  - Chơi nhiều người.
  - Ép Trọng Lực và Cưỡi Đá với lớp Lodestone mới.
- Mây vanilla của Minecraft vẫn có thể vẽ đè lên hiệu ứng ở trên cao. Lỗi này có sẵn ở mọi nguyên tố và chưa được sửa.

## ElementalMine 0.27.0: VFX Trọng Lực làm lại theo mẫu Dark Gravity Sphere (08/12/2026)
- **Cả 6 chiêu Trọng Lực có hiệu ứng mới**, dựa theo file mẫu "Dark Gravity Sphere" (three.js, giấy phép MIT, tác giả 00GameDevs). Mình chỉ lấy họa tiết, màu và cách dựng hình làm mẫu, không chép mã. Kích thước, bán kính và độ dày của các hiệu ứng giữ như cũ.
  - **Bảng màu mới**: tím chính, viền hồng đỏ rực, lõi trắng ánh tím, chàm lạnh và nền gần như đen.
  - **Họa tiết chung** dùng lại cho mọi chiêu:
    - Vòng phép trên đất: ngôi sao năm cánh đỏ, vòng chữ rune và các cột sáng tím.
    - Quả cầu tối: lõi đen, viền hồng, sét trắng chẻ nhánh bên trong và vòng xoáy bồi tụ.
    - Mảnh đá bị hút xoắn vào tâm.
    - Tia sét nối quả cầu xuống đất.
    - Cột sáng tím bắn lên trời khi sụp.
    - Hố nứt có vết nứt hồng phát sáng và phiến đá bật lên.
  - Atlas hiệu ứng có thêm 5 hình (ngôi sao năm cánh, vòng rune, lưới sét, vết nứt, mây mực) và nét hơn (ô 128 px thay vì 64 px).
- **Từng chiêu**:
  - **Cầu Trọng Lực**: một quả cầu tối nhỏ bay đi, kéo theo vệt khói và mảnh đá. Khi trúng thì để lại vòng phép và hố nứt.
  - **Giếng Trọng Lực**: vòng phép lan ra, quả cầu lớn dần và hút mảnh đá. Lúc nổ có cột sáng trời và hố nứt.
  - **Cưỡi Đá Trọng Lực**: vòng phép nhỏ dưới khối đá đang cưỡi.
  - **Ép Trọng Lực**: vòng phép, một tấm ấn phù rơi xuống, rồi hố nứt.
  - **Trọng Lực Nghiền Nát**: quả cầu tối lớn trên cao, có cánh mây mực, sét đánh xuống vòng phép và đá bị hút vào.
  - **Thiên Thạch Trọng Lực**: sét nâng kẻ địch lên, rồi quả cầu tối rơi xuống. Khi chạm đất có cột sáng, vòng sóng, đá văng và hố nứt hồng.
- Khiên, lướt, bẫy và hạt bụi chung của Trọng Lực cũng đổi sang bảng màu mới. Hạt bụi cũ màu gần đen, khi bay sát camera hiện thành ô vuông tối.
- Màu nguyên tố trên HUD và bảng K không đổi.
- Đã thử trong game (đồ hoạ phần mềm):
  - Cả 6 chiêu, nhìn từ trên cao.
  - Cầu Trọng Lực và Cưỡi Đá còn được xem ở góc thứ nhất và thứ ba.
- Đã sửa sau khi thử:
  - Lõi quả cầu từng bị ửng hồng thay vì đen.
  - Quầng sáng lúc Thiên Thạch chạm đất từng cắt vào địa hình thành mảng chữ nhật.
- Chưa thử:
  - Card đồ hoạ thật và shader.
  - Chơi nhiều người, máy chủ riêng.
  - Các nguyên tố khác chưa được xem lại trong game. Chúng dùng chung atlas mới; hình cũ giữ nguyên nét vẽ, chỉ có độ phân giải cao hơn.

## ElementalMine 0.26.0: Lãnh Địa, chiêu thứ 7 (08/12/2026)
- **Lãnh Địa** là chiêu thứ 7 (phím 7 khi bật chế độ chiến đấu). Chiêu này mở khi bạn có ít nhất một nguyên tố đạt bậc **Siêu Việt**.
  - Bấm 7: một quả cầu bán kính 12 ô dựng lên quanh bạn trong 1,5 giây (bạn bị chậm trong lúc dựng), rồi tồn tại 15 giây. Tốn 80 năng lượng, hồi 4 phút. Thông thạo và bậc thức tỉnh vẫn giảm năng lượng và hồi chiêu như các chiêu khác.
  - Kẻ địch bên trong bị **nhốt**: chạm vách thì bị đẩy vào, dùng ngọc Ender hay dịch chuyển ra xa thì bị kéo lại.
  - Mỗi giây, mọi kẻ địch bên trong trúng một **đòn chắc chắn trúng** kèm hiệu ứng của nguyên tố. Cứ 3 giây có một **đòn đặc trưng** mạnh gấp đôi. Các đòn này không hất văng. Đòn trúng người chơi chỉ gây nửa sát thương, để người bị nhốt còn kịp đánh trả kẻ mở Lãnh Địa.
  - Bạn gây thêm 20% sát thương chiêu khi đứng trong Lãnh Địa của mình. Nếu bạn bước ra ngoài, Lãnh Địa sụp đổ.
  - Khi hai Lãnh Địa chạm nhau, cái yếu hơn vỡ tan. Độ mạnh tính theo thông thạo, bậc thức tỉnh và độ hiếm. Hai cái bằng nhau thì cùng vỡ.
- **Mỗi nguyên tố có Lãnh Địa riêng**, gồm tên riêng, cảnh quan, màu trời và hiệu ứng riêng:
  - Sàn bên trong đổi thành cảnh quan của nguyên tố (dùng chung bảng khối với đảo cổng), rồi trả lại như cũ khi Lãnh Địa kết thúc. Chỉ khối đặc thường mới bị đổi; rương, lò và các khối có dữ liệu không bị đụng tới.
  - Quả cầu tối màu theo nguyên tố, có vân sáng xoay chậm, viền sáng sát mặt đất và đốm sao lấp lánh. Đứng bên trong thì sương mù khép lại tới vách, nên bên trong giống một thế giới riêng.
  - Ví dụ: Hoả Ngục Vô Tận (Lửa: đốt cháy, cột lửa hất tung), Đáy Biển Thẳm (Nước: làm chậm, xoáy nước kéo về phía bạn), Khu Vườn Nuốt Chửng (Cỏ: rễ trói chân, siết và hồi máu cho bạn), Trời Sấm Phán Xử (Bão Sét: sét đánh và làm choáng), Cánh Đồng Băng Lặng (Băng: đông cứng), Hư Không Nuốt Sao (Hư Không: hút kẻ địch về phía bạn), Màn Đêm Không Đáy (Bóng Tối: mù và héo mòn), Đồng Hồ Ngưng Đọng (Thời Gian: đứng hình 1 giây), Thư Viện Vạn Phép (nguyên tố bí thuật: mỗi lần tung đòn đặc trưng của một nguyên tố ngẫu nhiên). Có tổng cộng 17 kiểu.
- **Chọn nguyên tố cho Lãnh Địa**: ở tab Thông Thạo, nguyên tố đã Siêu Việt có thẻ Lãnh Địa và nút "Chọn làm Lãnh Địa". Nút này thành "✓ Đang dùng" khi đã chọn. Nếu bạn chưa chọn thì dùng nguyên tố dẫn đầu bộ chiêu (nếu đã Siêu Việt), không thì dùng nguyên tố Siêu Việt đầu tiên trong bộ.
- **Thanh chiêu (HUD)** có ô tròn thứ 7 sau một vạch ngăn. Ô có 4 trạng thái:
  - Sẵn sàng: vòng vàng và tím với 4 hạt xoay.
  - Đang hồi: quạt tối quét dần, kèm "m:ss".
  - Đang mở: cung vàng đếm thời gian còn lại, kèm số giây.
  - Chưa mở khoá: xám với ổ khoá. Bấm 7 lúc này sẽ hiện dòng chữ đỏ.
  Khi hồi xong có tiếng "ting". Thanh năng lượng dài ra cho vừa ô mới.
- **Bảng K, tab Nguyên Tố**:
  - Hàng VII hiện Lãnh Địa của nguyên tố đang xem; rê chuột để xem hiệu ứng bên trong. Nguyên tố chưa Siêu Việt thì hàng này mờ và ghi "Cần bậc Siêu Việt".
  - Bộ chiêu có ô 7 cố định (không kéo thả được) và nút Quay dời sang phải.
  - Dòng hướng dẫn kéo thả được chuyển vào chú thích khi rê chuột lên chữ "Bộ chiêu".
- Cẩm Nang có chương mới "Lãnh Địa". Lệnh mới: `/elm domain pick <id>`, `/elm domain close`; cho admin: `/elm domain open [id]` (mở thử miễn phí, nguyên tố nào cũng được), `/elm domain resetcd`.
- Đã thử trong game (đồ hoạ phần mềm, tiếng Anh):
  - Bấm 7 mở Lãnh Địa Bão Sét. Husk bị nhốt và bị hạ.
  - Sàn đổi khối rồi trả lại đúng như cũ.
  - Các trạng thái của ô HUD.
  - Xem Lãnh Địa Lửa, Nước, Cỏ, Băng, Hư Không, Bóng Tối, Ánh Sáng, Dung Nham từ trong và ngoài quả cầu.
  - Bảng K: hàng VII, ô 7, thẻ Lãnh Địa, nút "Chọn làm Lãnh Địa".
- Đã sửa sau khi thử:
  - Phím 7 từng bị chặn ("không thể dùng chiêu lúc này").
  - Đòn Lãnh Địa từng hất quái bay lơ lửng sát vách.
  - Vân quả cầu từng không thấy được từ bên ngoài.
- Chưa thử:
  - Hai Lãnh Địa va nhau.
  - Nhốt người chơi thật và chơi nhiều người.
  - 9 kiểu Lãnh Địa còn lại.
  - Máy chủ riêng, card đồ hoạ thật, shader.
  - Giao diện tiếng Việt trong game.
  - Mức sát thương có thể cần chỉnh sau khi bạn chơi.
- Protocol mạng đổi thành "20": máy chơi và máy chủ phải cùng là 0.26.0. File jar là `elementalmine-0.26.0.jar`; nhớ xoá jar cũ.

## ElementalMine 0.25.0: Cổng Nguyên Tố (08/12/2026)
- **Cổng Nguyên Tố** xuất hiện quanh người chơi ở Overworld:
  - Cứ 10 phút có một đợt, mỗi người chơi được 2 đến 3 cổng, cách 20 đến 40 ô, mỗi cổng tồn tại 10 phút. Chat báo số cổng, hướng (Bắc, Đông Nam...) và khoảng cách.
  - Khoảng 5 phút trước mỗi đợt có thông báo ẩn danh "Không khí rung lên...", không nói nguyên tố nào.
  - Cổng là vòng sáng đứng theo màu nguyên tố: vòng xoáy 3 nhánh xoay chậm bên trong, biểu tượng nguyên tố lơ lửng ở giữa, hạt bay theo nguyên tố (cổng Lửa có lửa và tro bay, cổng Băng có tuyết...), cột sáng mờ lên trời để nhìn thấy từ xa. Cổng mở ra trong 1,5 giây và sụp lại khi hết giờ hoặc khi có người thắng.
  - Nguyên tố bạn chưa có được chọn trước. Nguyên tố càng hiếm càng ít gặp (tỉ lệ 50 / 30 / 15 / 6 theo bậc).
- **Cõi riêng bên trong cổng**: bước vào vòng sáng là tới một hòn đảo lơ lửng giữa hư không, mỗi người một đảo.
  - Đảo mang địa hình của nguyên tố: Lửa là đá địa ngục và đá magma, Nước là prismarine và cát, Băng là băng và tuyết, Bão Sét là đá sâu và cột đồng, Gió là đá trắng, Đất là đá và sỏi, Cỏ là cỏ, hoa và cây, Ánh Sáng là thạch anh và vàng, Bóng Tối là đá đen và tháp hắc diện thạch, Hư Không là đá End. Có bầu trời màu riêng và thời tiết riêng (tro, tuyết, bong bóng, lá rơi...).
  - Môi trường cũng tấn công: cứ vài giây có một vòng màu đánh dấu chỗ bạn đứng, 1,5 giây sau giáng xuống với hiệu ứng theo nguyên tố (cháy, chậm, hất lên, sét...). Hãy di chuyển liên tục.
- **Đấu với cái bóng của chính bạn** mang nguyên tố của cổng (dùng lại Bóng Nguyên Tố của 0.24.0, mắt và màu theo nguyên tố). Nguyên tố càng hiếm thì Bóng càng mạnh và trâu.
  - Thắng: bạn sở hữu nguyên tố đó ngay (nếu đã có thì nhận 3 Kim Cương và 30 Mảnh), được đưa về chỗ cũ và cổng sụp.
  - Thua (hết máu, rơi khỏi đảo, quá 3 phút, thoát game): bị đẩy về chỗ cũ, **không chết, không mất đồ**, nhưng cổng đó không cho bạn vào lại.
  - Trong trận bạn chịu tối đa 1,2 / 1,7 / 2,2 máu mỗi giây tuỳ độ mạnh của Bóng (tính cả chiêu, lửa cháy và môi trường), chỉ chịu 40% lực đẩy, và đòn hất văng không đẩy bạn qua mép đảo (tự đi ra mép thì vẫn rơi). Không phá hay đặt khối được trong cõi. Đang đấu cổng thì không bắt đầu thử thách thức tỉnh được.
  - Giới hạn sát thương mỗi giây cũng áp dụng cho thử thách thức tỉnh: trước đây Bóng Lửa có thể hạ người đứng yên trong 5 giây vì lửa cháy cộng dồn với mỗi đòn.
- Cẩm Nang có chương mới "Cổng Nguyên Tố". Lệnh mới: `/elm gate leave` (rời trận, tính là thua); cho admin `/elm gate open [id]` (mở cổng trước mặt), `/elm gate wave`, `/elm gate warn`, `/elm gate next`. Config máy chủ có mục `gates` (bật/tắt, chu kỳ, thời gian sống, báo trước, số cổng, thời gian đấu).
- Cõi cổng không phải chiều không gian datapack nên **mở thế giới cũ không hiện cảnh báo "Experimental Settings"** và không ghi gì vào level.dat. Gỡ mod thì thế giới vẫn mở bình thường.
- Đã thử trong game (đồ hoạ phần mềm, tiếng Anh): mở cổng Lửa, bước vào tới đảo Lửa, Bóng Lửa ra đòn; thua khi đứng yên (bị đẩy về, không chết, cổng từ chối cho vào lại); thắng cổng Nước (nhận Nước, cổng sụp); xem đảo của Băng, Bão Sét, Gió, Đất, Cỏ, Ánh Sáng, Bóng Tối, Hư Không; đợt cổng tự động và thông báo báo trước; thế giới cũ mở không có cảnh báo. Đã chỉnh sau khi thử: giới hạn sát thương mỗi giây, chặn văng khỏi mép đảo, tắt bỏng chân trên đá magma trong cõi. Chưa thử: một trận thắng thật bằng tay (thắng mới thử bằng lệnh hạ Bóng), 8 kiểu đảo còn lại (Dung Nham, Pha Lê, Âm Thanh, Thời Gian, Axit, Linh Hồn, Bí Thuật...), chơi nhiều người, máy chủ riêng, card đồ hoạ thật, shader. Độ khó có thể cần chỉnh sau khi bạn chơi.
- Protocol mạng đổi thành "19": máy chơi và máy chủ phải cùng là 0.25.0. File jar `elementalmine-0.25.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.24.0: 3 bậc thức tỉnh và thử thách Bóng Nguyên Tố (08/12/2026)
- **3 bậc thức tỉnh cho mỗi nguyên tố** (từ thông thạo cấp 100):
  - **Thức Tỉnh** (10 Kim Cương): +15% sát thương, -10% mana và hồi chiêu.
  - **Giác Ngộ** (25 Kim Cương): +25% sát thương, -15% mana và hồi chiêu.
  - **Siêu Việt** (50 Kim Cương, cần thêm 2 nguyên tố khác đã thức tỉnh): +35% sát thương, -20% mana và hồi chiêu. Bậc này sẽ mở chiêu Lãnh Địa (chiêu thứ 7) ở bản 0.26.0.
  - Nguyên tố đã thức tỉnh từ trước giữ nguyên bậc Thức Tỉnh.
- **Thử thách Bóng Nguyên Tố**: mỗi lần lên bậc, bạn phải thắng trận đấu với chính Bóng của mình.
  - Bấm nút ở tab Thông Thạo, bảng K đóng lại, Kim Cương bị trừ và Bóng hiện ra cách bạn khoảng 7 ô.
  - Bóng mang skin của bạn, tối màu, mắt sáng màu nguyên tố, có thanh máu boss. Nó dùng đúng các chiêu thật của nguyên tố đó (ô 1 đến 4, từ thử thách Giác Ngộ có cả Tối Thượng). Nó tụ lực trước mỗi chiêu, giữ khoảng cách, chém khi bạn lại gần và lướt né sang bên.
  - Máu của Bóng: 120 / 200 / 300 theo bậc, nguyên tố càng hiếm thì càng trâu (cộng tới 40%).
  - Thắng trong 3 phút và ở trong vòng 28 ô. Ra ngoài vòng thì bị kéo về, quá 5 giây là thua. Gục ngã, hết giờ hoặc thoát game cũng là thua.
  - Thua thì nguyên tố đó phải chờ 1 ngày trong game (20 phút) mới thử lại được. Kim Cương không được hoàn lại.
  - Trong thử thách bạn chỉ chịu 40% lực đẩy. Chiêu của Bóng không đào xới địa hình. Người khác không đánh được Bóng của bạn và chiêu của Bóng không trúng người khác.
- **Ngoại hình theo bậc** (khi bật combat mode, người chơi khác cũng thấy): Thức Tỉnh có mắt sáng màu nguyên tố; Giác Ngộ thêm vệt hạt khi di chuyển; Siêu Việt thêm hào quang bốc lên và vòng sáng dưới chân. Nguyên tố hiện ra là nguyên tố chính của bộ chiêu (nếu đã thức tỉnh), không thì nguyên tố có bậc cao nhất trong bộ chiêu.
- **Tab Thông Thạo**: 3 ngôi sao bậc và tên bậc cạnh tên nguyên tố, sao trong danh sách nguyên tố, nút đổi theo bậc kế tiếp (Thức tỉnh / Giác ngộ / Siêu việt) kèm giá. Rê chuột lên nút để xem luật thử thách, thưởng của bậc và lý do chưa thử được (kể cả thời gian chờ còn lại).
- Cẩm Nang chương Thông Thạo có thêm phần thử thách. Lệnh mới cho admin: `/elm awaken <id> [bậc]`, `/elm trial <id>` (không tốn Kim Cương), `/elm trial reset`.
- Đã thử trong game (đồ hoạ phần mềm, tiếng Anh): Bóng Bão Sét tụ lực và đánh bằng chiêu thật (sét chuỗi, tia, Tối Thượng ở bậc 2); thắng (hạ Bóng) lên Giác Ngộ; thua (gục ngã) bị chờ 1 ngày và nút báo thời gian còn lại; mắt sáng bậc 1 và hào quang bậc 3; nút và gợi ý ở tab Thông Thạo; điều kiện Siêu Việt. Đã giảm sát thương của Bóng sau lần thử đầu (đứng yên không đánh lại thì chết sau khoảng 13 giây). Chưa thử: một trận đấu thật từ đầu tới cuối bằng tay, Bóng của các nguyên tố khác ngoài Bão Sét, chơi nhiều người, card đồ hoạ thật, shader. Độ khó có thể cần chỉnh sau khi bạn chơi.
- Protocol mạng đổi thành "18": máy chơi và máy chủ phải cùng là 0.24.0. File jar `elementalmine-0.24.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.23.0: Bảng K làm lại, tab Cài Đặt, sửa tay lắc khi tung chiêu (08/12/2026)
- **Bảng K làm lại theo ảnh mẫu đã duyệt:**
  - Khung viền vàng vát góc. 5 tab có biểu tượng, vạch vàng trượt theo tab bạn chọn. Đổi tab thì nội dung trượt ngang và hiện dần (0,2 giây), có tiếng lật trang. Tab có việc cần làm (còn điểm Chỉ Số, còn tầng kỹ năng chưa chọn) có chấm xanh. Ví Kim Cương và Mảnh nằm ở góc phải thanh tab.
  - Nút mới: vàng cho hành động chính (Quay, Lưu), viền cho hành động phụ (Dung hợp, Đặt lại vị trí), đỏ cho Đặt lại, tím cho Thức tỉnh, nút tròn "+" cho Chỉ Số. Mỗi nút có trạng thái rê chuột, nhấn và khoá. Khi bấm, nút lún xuống, có vòng sáng lan ra kèm tia lấp lánh và tiếng click riêng.
  - **Nguyên Tố**: 34 nguyên tố xếp theo hàng bậc, có bộ lọc Tất cả / Đã có / Ghép được. Thẻ nguyên tố lớn có cấp thông thạo. 6 thẻ chiêu hiện mana, hồi chiêu và ô đang lắp. Kéo thả chiêu vào bộ chiêu như cũ, ô đích sáng lên khi kéo tới.
  - **Chỉ Số**: biểu đồ radar 6 trục (Mana, Sức mạnh, Máu, Hồi mana, Thông thạo cao nhất, Bộ sưu tập). Rê chuột lên nút + thì thấy trước hình mới khi cộng 1 điểm.
  - **Thông Thạo**: mỗi nguyên tố có vòng cấp, vòng cấp lớn cho nguyên tố đang chọn, cây kỹ năng nối nhánh (nhánh đã chọn sáng vàng).
  - **Cài Đặt (mới)**: chỉnh HUD chiến đấu ngay trong game, không cần sửa file nữa. Có chọn kiểu Ngang hoặc Dọc, thanh trượt cỡ từ x0,5 đến x2, 3 màu khung và 4 công tắc: "ting" khi hồi xong, banner Ultra, tối màn + rung, cảnh khi bật combat. Ô xem trước là cả màn hình thu nhỏ, kéo HUD tới chỗ bạn muốn: HUD tự hít về giữa khi gần và luôn nằm trong màn hình. "Đặt lại vị trí" đưa HUD về chỗ gốc. Thay đổi có hiệu lực ngay, được lưu khi bấm Lưu hoặc khi đóng bảng.
  - Màn hình nhỏ (ví dụ 1280x720 ở cỡ giao diện 3) thì cả bảng tự thu nhỏ cho vừa, không bị cắt mất phần dưới như trước.
- **Sửa tay và thân lắc trái phải khi tung chiêu ở góc nhìn thứ nhất**: trước đây thân nhân vật xoay trễ sau hướng nhìn nên tay trong hoạt ảnh tung chiêu trượt qua lại. Giờ thân bám theo hướng nhìn trong lúc tung chiêu.
- Chú thích nút Thức tỉnh đã sửa thành "cần cấp 100" cho đúng luật 0.21.0.
- Đã thử trong game (đồ hoạ phần mềm, tiếng Việt và tiếng Anh): đủ 5 tab; lọc nguyên tố; cộng điểm Chỉ Số (radar đổi theo); chọn tầng kỹ năng "Tiết Kiệm" (vòng lan khi bấm, nút sáng vàng, nút Đặt lại mở); kéo HUD trong ô xem trước ở kiểu Ngang và Dọc, đổi cỡ, màu khung, tắt và bật công tắc. HUD thật đổi theo, file config đổi theo, "Đặt lại vị trí" về 0. Tung chiêu ở góc nhìn thứ nhất và quay chuột: tay đứng yên hai bên. Chưa thử: tiếng click (máy thử không có loa ảo), chơi nhiều người, card đồ hoạ thật, shader.
- Không đổi gói mạng (protocol vẫn "17"): máy chủ 0.22.0 vẫn vào được, nhưng nên cập nhật cả hai. File jar `elementalmine-0.23.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.22.0: HUD chiến đấu mới, banner Ultra, màn bật combat, thế giới phản ứng với chiêu (07/12/2026)
- **HUD chiến đấu làm lại** (chỉ hiện khi bật combat mode, thay hotbar và thanh kinh nghiệm):
  - 6 ô chiêu khung kim loại có ngọc và rune theo màu nguyên tố của từng chiêu. Chiêu 5 và 6 có thêm vương miện nhỏ.
  - Hồi chiêu dạng quạt tròn có viền sáng chạy theo, hiện số giây khi còn dưới 3 giây. Hồi xong thì ô chớp sáng, có vòng lan ra và tiếng "ting" nhẹ (chỉ với chiêu hồi từ 5 giây trở lên).
  - Thanh mana dạng chất lỏng: mặt sóng gợn, phần mana vừa mất tụt chậm phía sau, chớp sáng khi đầy. Bấm chiêu mà thiếu mana thì ô rung đỏ, có tiếng trầm và vạch báo lượng mana cần.
  - Bấm phím 1 đến 6 thì ô nảy lên và có vòng sáng. Bật hoặc tắt combat thì HUD trượt và mờ dần vào hoặc ra.
  - Chọn kiểu **ngang** (giữa dưới màn hình) hoặc **dọc** (cạnh phải), cỡ, vị trí và màu khung (theo nguyên tố, vàng, hắc thạch) trong file `config/elementalbg-client.toml`. Tab Cài Đặt của bảng K sẽ có ở 0.23.0.
- **Banner Ultra Ultimate**: khi bạn tung chiêu 6, một dải nghiêng gọn ở 1/3 trên màn hình hiện nhãn "ULTRA ULTIMATE", tên chiêu, nguyên tố và tên bạn, kèm ảnh mặt nhân vật của bạn. Dải lấy màu nguyên tố của chiêu.
- **Tung Ultimate và Ultra**: màn hình tối nhẹ có viền tối và rung camera (Ultra mạnh hơn). Người chơi đứng gần trong 20 ô thấy màn tối nhẹ hơn.
- **Màn bật combat mode**: nhân vật giơ tay tụ lực gần 1 giây (ánh sáng hút vào người, ấn dưới chân lớn dần), bùng nổ, rồi một cảnh pixel lớn bán kính khoảng 6 ô hiện quanh bạn trong 3 giây và tan thành khối pixel bay lên. 17 cảnh theo nguyên tố chính của bộ chiêu, ví dụ: Cỏ mọc đồng hoa và cây nhỏ, hoa khép lại rồi cánh hoa bay đi; Bão Sét kéo mây giông, sét đánh xuống nhiều điểm quanh bạn, có mưa; Lửa có vòng lửa và cột lửa; Dung Nham có núi lửa nhỏ phun khối dung nham; Băng có bông tuyết lớn dưới đất, gai băng và tuyết rơi; Đất dựng cột khối đá rồi đổ sập; Bóng Tối có xúc tu và con mắt trên cao. Mỗi người cách nhau ít nhất 3 giây mới hiện lại.
- **Thế giới phản ứng với chiêu** (cần `terrainEffects = true`, mọi thay đổi đều tự hồi lại):
  - Chiêu Băng (và Cực Quang) đóng băng mặt nước quanh chỗ trúng trong 20 giây, đi lên được. Bộ chiêu có Băng thì khi bật combat, nước dưới chân bạn đóng băng khi đi qua.
  - Chiêu Lửa (và Phượng Hoàng, Rồng, Bộc Phá, Dung Nham) trúng chỗ có cỏ thì lửa lan ra trên cỏ trong 8 giây, đốt cỏ nhỏ và hoa (mọc lại sau 30 giây) và đốt kẻ địch đứng trên cỏ trong vòng lửa. Không đặt block lửa nên không cháy lan ra rừng hay nhà.
  - Chiêu Bão Sét (và Plasma, Công Nghệ) mạnh hơn x1,25 khi trời mưa và x1,4 khi có giông, thỉnh thoảng có thêm tia sét đánh xuống mục tiêu.
  - Chiêu Đất dựng một bức tường 5x3 sau lưng kẻ địch bị trúng trong 8 giây (mỗi 3 giây một lần), không đè lên người hay quái.
- **Âm thanh riêng từng nguyên tố**: mỗi kiểu nguyên tố có âm khi tung, khi trúng, khi chém và khi bật combat, chồng thêm lên âm chung (ví dụ Băng nghe tiếng pha lê vỡ, Bão Sét nghe tiếng sét, Bóng Tối nghe tiếng sculk).
- **Nhát chém nguyên tố**: khi bật combat mode, đánh thường trúng mục tiêu thì có lưỡi chém hình trăng khuyết màu nguyên tố, đổi hướng chéo mỗi nhát, rắc biểu tượng nguyên tố dọc lưỡi chém.
- Tắt được từng phần trong `elementalbg-client.toml`: `ultraBanner`, `ultimateDim` (tắt cả tối màn lẫn rung camera), `powerUpScene`, `readySound`.
- Đã thử trong game (đồ hoạ phần mềm, không có âm thanh): HUD ngang và dọc, hồi chiêu và chớp khi hồi xong, thanh mana; cảnh Cỏ và Bão Sét khi bật combat; banner Ultra "World Tree"; lửa cháy cỏ (cỏ nhỏ mất quanh chỗ trúng), băng đóng quanh mục tiêu đứng trong hồ, tường đất sau lưng zombie; nhát chém Cỏ. Chưa thử: nghe âm thanh (máy thử không có loa ảo), chơi nhiều người, card đồ hoạ thật, shader, 15 cảnh còn lại (đã viết, chưa xem từng cảnh).
- Protocol mạng đổi thành "17": máy chơi và máy chủ phải cùng là 0.22.0. File jar `elementalmine-0.22.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.21.0: Cân bằng lại, thông thạo cấp 100, 3 nguyên tố khởi đầu, linh thể không che tầm nhìn (07/12/2026)
- **Hồi chiêu chuẩn theo ô** cho cả 34 nguyên tố: chiêu 1 là 2 giây, chiêu 2 là 7 giây, chiêu 3 (di chuyển) là 5 giây, chiêu 4 là 10 giây, Ultimate là 50 giây, Ultra Ultimate là 85 giây. Không nguyên tố nào mạnh hơn chỉ vì tung chiêu nhanh hơn. Cây kỹ năng, thức tỉnh và cộng hưởng vẫn giảm hồi chiêu như cũ.
- **Cân bằng sát thương bằng số đo thật**: đo lại cả 204 chiêu bằng `/elm bench` (bia 1000 máu, không tính thông thạo và linh thể). Mỗi chiêu có một hệ số riêng từ x0,55 đến x1,8, để cùng một ô chiêu gây sát thương gần bằng nhau giữa các nguyên tố. Bậc hiếm cao hơn mạnh hơn một chút: Khởi Đầu x1,00, Cơ Bản x1,05, Dung Hợp x1,12, Hiếm x1,20, Thượng Phẩm x1,30. Chiêu vùng vẫn mạnh hơn khi đánh nhiều mục tiêu. Ultra giờ mạnh hơn Ultimate khoảng 40%. Chiêu di chuyển và chiêu khiên chỉ bị giảm nếu quá mạnh, không được tăng. Bảng số liệu đầy đủ nằm trong `balance-0.21.0.md`.
- **Thông thạo tối đa cấp 100** (trước là cấp 10). Mỗi cấp +0,2% sát thương, nên cấp 100 vẫn là +20%. Cấp đầu lên nhanh, cấp cao lâu dần: cấp 10 cần 1 265 điểm, cấp 50 cần 14 142, cấp 100 cần 40 000. Điểm cũ giữ nguyên giá trị, ví dụ cấp 10 cũ thành khoảng cấp 21.
  - Cây kỹ năng mở ở cấp 20, 50 và 80. Thức tỉnh cần cấp 100 và 10 Kim Cương.
  - **Mốc mở khóa**: chiêu 1 đến 6 của một nguyên tố cần thông thạo cấp 0, 3, 8, 15, 30 và 50 (vẫn tốn Mảnh). Dung hợp cần cả hai nguyên tố gốc đạt cấp 15. Quay ra nguyên tố Hiếm cần tổng cấp thông thạo 40, Thượng Phẩm cần 120. Chế độ sáng tạo bỏ qua các mốc này.
  - Tab Thông Thạo hiện mốc tiếp theo. Bảng chiêu hiện "Lv X" màu cam cho chiêu chưa đủ cấp.
  - Lõi Nguyên Tố cho +4 000 điểm thông thạo (trước là 800). Lệnh `/elm mastery` nhận cấp 0 đến 100.
- **Ultimate và Ultra lâu hơn**: thời gian tồn tại x2 với chiêu 5 và x2,5 với chiêu 6 (trước là x1,4 và x1,6). Hóa Thân của Ultra ở 65 giây, của Ultimate ở 45 giây.
- **VFX dày hơn**: đạn to hơn 40% (đạn hình thú 15%), tia to hơn 55%. Mỗi đạn và tia có thêm một lớp hào quang mờ bên ngoài. Lớp hào quang vẽ chung một lần với VFX cũ, không sinh thêm thực thể.
- **3 nguyên tố khởi đầu ngẫu nhiên**: người chơi mới vào thế giới được 3 nguyên tố khác nhau trong nhóm Khởi Đầu và Cơ Bản, mỗi nguyên tố có sẵn chiêu 1 và được lắp vào ô 1 đến 3. Người chơi cũ không bị đổi gì.
- **Linh thể bay hai bên, không che tầm nhìn**: linh thể xếp đội hình hai bên vai theo hướng nhìn, cao thấp theo vai trò (khống chế thấp, hỗ trợ giữa, tấn công cao), lượn hình số 8 nhẹ. Hóa Thân bay sau vai phải. Linh thể nằm gần tâm ngắm sẽ tự mờ đi.
- Cẩm Nang cập nhật theo luật mới (thông thạo, mốc mở khóa, hồi chiêu).
- Lúc đo `/elm bench`, thông thạo không tăng và không gọi linh thể, để số đo sạch.
- Đã thử trong game (đồ hoạ phần mềm): thế giới mới cho 3 nguyên tố (Cỏ, Nước, Đất), linh thể đứng hai bên ở góc nhìn thứ nhất và thứ ba, chạy đo đủ 204 chiêu. Đo lại sau khi cân bằng: chiêu Đất tăng đúng hệ số (ví dụ chiêu 5 từ 87 lên 143 sát thương lên bia chính). Bảng K hiện "Lv 30" và "Lv 50" cho chiêu 5 và 6 khi Bão Sét ở cấp 23, chiêu 3 hồi 5 giây; tab Thông Thạo hiện cấp trên 100, mốc tiếp theo và tầng kỹ năng 20/50/80. Đã biết: Lửa giảm ít hơn bảng vì phần lớn sát thương của Lửa trên bia là cháy theo thời gian, phần này chưa nhân hệ số. Chưa thử: chơi nhiều người, card đồ hoạ thật, shader.
- Protocol mạng đổi thành "16": máy chơi và máy chủ phải cùng là 0.21.0. File jar `elementalmine-0.21.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.20.0: Làm lại chiêu (to hơn, triệu hồi, hậu quả, cộng hưởng địa hình) và tab Cẩm Nang (02/12/2026)
- **Chiêu to hơn**: mọi chiêu to hơn khoảng 20% so với 0.19.0. Chiêu 5 (Ultimate) và chiêu 6 (Ultra Ultimate) to hơn nhiều: bán kính khoảng x1,5 và x1,57 so với 0.19.0, giới hạn bán kính nâng từ 30/36 lên 40/48 ô. Vùng thường tối đa 22 ô (trước 18).
- **Ultimate và Ultra Ultimate kéo dài hơn**: thời gian tồn tại x1,4 (chiêu 5) và x1,6 (chiêu 6).
- **Mọi chiêu đều triệu hồi** một linh thú bay quanh người dùng. Linh thú chỉ đánh quái thù địch, kẻ đánh bạn hoặc bị bạn đánh, không đánh thú nuôi hay dân làng:
  - **Tinh linh tấn công** (chiêu đạn, chiêu tia): mỗi giây bắn 1 tia vào kẻ địch gần nhất trong 14 ô (30% sát thương chiêu). Ở 18 giây.
  - **Cột khống chế** (chiêu vùng): mỗi 1,5 giây phát sóng bán kính 7: làm chậm, kéo vào giữa, gây hiệu ứng nguyên tố lên tối đa 10 kẻ địch. Ở 18 giây.
  - **Hộ vệ hỗ trợ** (chiêu di chuyển, chiêu thủ): mỗi 2 giây hồi 2 máu, +4 mana và ban phúc theo nguyên tố (kháng lửa, tốc độ, kháng sát thương, hồi máu, sức mạnh, hấp thụ...), đồng đội cùng đội gần đó cũng được. Ở 24 giây.
  - **Hóa thân** (chiêu 5 và 6): linh thú lớn có cánh bay sau lưng, làm cả ba việc (bắn 3 mục tiêu, sóng bán kính 10, hồi 3 máu). Ultimate ở 35 giây, Ultra ở 50 giây.
  - Tối đa 4 linh thú nhỏ và 1 hóa thân mỗi người. Dùng lại cùng chiêu thì làm mới linh thú của chiêu đó; con thứ 5 thay con cũ nhất. Lệnh `/elm summons clear` gọi về hết.
- **VFX 4 giai đoạn theo đặc tính tự nhiên của nguyên tố**: Tụ lực (giờ có thêm ấn nguyên tố dưới chân lớn dần) - Tấn công - Trúng đích - **Hậu quả** (mới). Hậu quả là dấu nguyên tố để lại trên mặt đất chỗ chiêu trúng, gây sát thương mỗi 0,5 giây cho tối đa 8 kẻ địch đứng trong đó: 3,5 giây với chiêu thường, 7,5 giây với Ultimate, 10 giây với Ultra (vùng cũng rộng hơn). 17 kiểu theo nguyên tố: đất cháy (Lửa, Phượng Hoàng, Rồng, Bộc Phá), hồ dung nham sủi bọt (Dung Nham), vũng nước gợn sóng (Nước), gai cây và lá (Cỏ, Thiên Nhiên, Sáng Tạo), lốc xoáy (Gió), điện dư chạy trên đất (Bão Sét, Plasma, Công Nghệ), đất nứt và gai đá (Đất, Trọng Lực), băng giá và gai băng (Băng, Cực Quang), pha lê mọc (Pha Lê, Quang Phổ), vòng âm thanh (Âm Thanh), cột sáng thánh (Ánh Sáng, Thiên Thần, Mặt Trời), vũng bóng tối có xúc tu (Bóng Tối, Ác Mộng, Tử Thần), khe hư không hút vào (Hư Vô, Không Gian), mặt đồng hồ (Thời Gian), chất độc sủi bọt (Axit, Slime), linh hồn bay vòng (Linh Hồn), cổ tự huyền bí (Hỗn Mang, Ảo Ảnh). Mỗi kiểu còn có hiệu ứng nhỏ riêng (đốt, đóng băng dần, làm chậm, làm yếu, hất lên).
- **Cộng hưởng địa hình** (chỉ khi nguyên tố đã thức tỉnh và nằm trong bộ chiêu): đứng trên địa hình cùng thuộc tính thì nguyên tố mạnh lên, cấp I hoặc II. Ví dụ Dung Nham gặp dung nham và magma, Cỏ trên block cỏ ở đồng bằng hay rừng, Thiên Nhiên trong rừng, Băng trên tuyết, Nước khi mưa hay ở biển, Bão Sét khi giông, Ánh Sáng giữa ban ngày, Bóng Tối chỗ tối, Không Gian ở End... đủ 34 nguyên tố. Mỗi cấp: +12,5% sát thương, -7,5% hồi chiêu, linh thú ở lâu hơn 15%, vùng hậu quả rộng hơn 15%. Khi bật: thông báo, cột sáng và vòng tròn nguyên tố, dòng "Cộng hưởng" trên thanh mana. Lệnh `/elm resonance` cho biết cấp hiện tại và nơi cộng hưởng của từng nguyên tố.
- **Tab mới "Cẩm Nang" trong bảng K** (bảng K rộng hơn để đủ 4 tab): 11 chương bên trái, nội dung cuộn bằng con lăn bên phải: Bắt đầu, Điều khiển, Chiêu & 4 giai đoạn, **Bách khoa chiêu** (chọn 1 trong 34 nguyên tố, xem 6 chiêu với số liệu thật: sát thương, hồi chiêu, mana, bán kính, linh thú triệu hồi, hậu quả), Triệu hồi, Cộng hưởng địa hình (kèm danh sách nơi cộng hưởng của cả 34 nguyên tố và cấp hiện tại), Combo & khắc chế, Thông thạo & thức tỉnh, **Tài nguyên** (Mảnh, Kim Cương, Lõi, Ngọc, Cuộn Phép, Chỉ Số: lấy ở đâu, tốn bao nhiêu), **Đền & Boss** (tìm đền, gọi Hộ Vệ, máu, đòn đánh, cách đánh, đồ rơi, boss vanilla), Lệnh.
- Lệnh mới: `/elm resonance`, `/elm summons clear` (mọi người chơi), `/elm awaken <nguyên tố>` (op, để thử).
- Hiệu năng: mỗi linh thú là 1 thực thể duy nhất (không sinh thêm), vị trí trên máy chơi tính theo người dùng nên không gửi vị trí liên tục; mỗi lần bắn/sóng/ban phúc gửi 1 gói nhỏ. Quét mục tiêu giãn nhịp (1 đến 3 giây một lần), tối đa 3/10 mục tiêu. Hậu quả không phải thực thể: tối đa 128 cái cả thế giới, 6 cái mỗi người, quét mỗi 10 tick, tối đa 8 mục tiêu, sát thương của linh thú và hậu quả không sinh thêm hậu quả hay vụ nổ dây chuyền. Cộng hưởng quét 196 block mỗi giây và chỉ khi có nguyên tố thức tỉnh trong bộ chiêu, gửi gói khi đổi. VFX mới vẽ chung một lần vẽ, dùng bảng sin/cos tính sẵn, xóa khi thoát thế giới.
- Đã thử trong game (đồ hoạ phần mềm): linh thú tấn công bắn trúng bia zombie (200 máu còn 161 sau khoảng 10 giây, gồm cả hậu quả), cột khống chế, hộ vệ hỗ trợ (có cánh, tia nối hồi máu) và hóa thân hiện đúng quanh người chơi; hậu quả hiện đúng kiểu cho Lửa, Nước, Cỏ, Bão Sét, Băng, Đất, Dung Nham, Bóng Tối, Linh Hồn; Lửa thức tỉnh đứng trên magma ra cộng hưởng cấp II, dòng "Cộng hưởng" hiện trên thanh mana và `/elm resonance` báo đúng; tab Cẩm Nang mở được, Bách khoa chiêu hiện đủ số liệu. Không có lỗi của mod trong log. Chưa thử: chơi nhiều người, card đồ hoạ thật, shader, đủ 34 nguyên tố trong trận thật.
- Protocol mạng đổi thành "15": máy chơi và máy chủ phải cùng là 0.20.0. Dữ liệu người chơi cũ giữ nguyên. File jar `elementalmine-0.20.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.19.0: Khám phá (boss nguyên tố, đền, vật phẩm hiếm) (02/12/2026)
- **Đền Nguyên Tố**: đền 13x13 sinh ngẫu nhiên trên đất khô ở Overworld (khoảng mỗi vùng 380 ô có một chỗ thử đặt đền). Nguyên tố của đền theo biome: sa mạc là Lửa, vùng tuyết là Băng, đầm lầy và bờ sông là Nước, rừng tối là Bóng Tối, núi là Đất hoặc Gió, rừng là Thiên Nhiên, đồng bằng là Bão Sét hoặc Ánh Sáng; thỉnh thoảng ra nguyên tố bất kỳ. Mỗi hệ xây bằng vật liệu riêng (Hỏa: đá đen và magma, Thủy: prismarine, Huyền: purpur...). Có 8 cột, đèn trên đỉnh cột, bệ đá với Tế Đàn ở giữa và 2 rương báu. Tìm bằng `/locate structure elementalbg:elemental_temple`.
- **Tế Đàn Nguyên Tố**: chuột phải để đánh thức Hộ Vệ của đền. Hộ Vệ còn sống thì không gọi thêm được; sau mỗi lần gọi, tế đàn nghỉ 1 ngày Minecraft (20 phút). Tế đàn không phá được ở chế độ sinh tồn.
- **Hộ Vệ Nguyên Tố** (boss, 10 loại: Lửa, Nước, Băng, Bão Sét, Đất, Gió, Thiên Nhiên, Ánh Sáng, Bóng Tối, Không Gian): 400 máu, giáp 10, thanh máu boss màu theo hệ, mắt và hoa văn phát sáng. Mang hệ của nguyên tố, nên bảng khắc chế và combo dùng được lên nó. Đòn đánh:
  - đấm tay (10 sát thương);
  - **Giáng Đòn**: vẽ vòng tròn dưới chân tối đa 3 người chơi, 0,9 giây sau chiêu tối thượng của nguyên tố đó giáng xuống (9 sát thương);
  - **Sóng Nổ** quanh mình (10 sát thương, bán kính 7, hất văng);
  - **Tia Nối** bắn thẳng vào mục tiêu (7 sát thương);
  - mỗi đòn phép kèm hiệu ứng theo hệ (đốt, làm chậm, đóng băng, choáng, trói, mù, héo, chóng mặt...);
  - dưới 50% máu thì ra đòn nhanh hơn.
- Hạ Hộ Vệ rơi: 1 **Lõi Nguyên Tố**, 3 đến 5 Kim Cương Nguyên Tố, 10 đến 20 Mảnh, 25% có **Ngọc Cộng Hưởng**; được +150 điểm thông thạo như hạ boss.
- **Lõi Nguyên Tố**: chuột phải để mở khóa nguyên tố đó kèm đủ chiêu. Nếu đã có nguyên tố đó thì được +800 điểm thông thạo.
- **Ngọc Cộng Hưởng**: cầm ở tay trái thì +10% sát thương mọi chiêu. Có trong rương đền (khoảng 1/7 mỗi rương) và từ Hộ Vệ.
- Rương đền: Mảnh và Kim Cương Nguyên Tố, vàng, thạch anh tím, chai kinh nghiệm, ngọc ender, táo vàng, kim cương.
- Lệnh thử `/elm boss <nguyên tố>` (op). Trứng Hộ Vệ, Tế Đàn, Ngọc và 10 loại Lõi có trong tab sáng tạo.
- Đã thử trong game (đồ hoạ phần mềm, thế giới thường mới): đền sinh ra trong thế giới (đã thấy 3 đền: 2 Bóng Tối, 1 Không Gian); chuột phải tế đàn gọi được Hộ Vệ Bóng Tối, thanh máu boss hiện; Hộ Vệ đuổi đánh, Sóng Nổ hất người chơi xuống nước, đòn Bóng Tối gây héo; lần chuột phải sau báo "đang nghỉ (17 phút)"; hạ Hộ Vệ rơi đủ Lõi, Kim Cương, Mảnh, Ngọc; dùng Lõi mở khóa Bóng Tối, Lõi thứ hai +800 điểm (lên cấp 4); Ngọc ở tay trái tăng sát thương đúng 10% (5,85 lên 6,44); đủ 10 loại Hộ Vệ hiện đúng màu; bảng loot rương chạy được. Chưa thử: đánh boss thật đến hết máu bằng chiêu, chơi nhiều người, card đồ hoạ thật, shader.
- Đã biết: cây mọc sau khi đền được đặt nên đôi khi lá cây chồi vào đền; đền trên sườn dốc có móng cột cao bên dưới.
- Không thêm gói mạng mới, protocol vẫn "14". Thế giới cũ vẫn dùng được, nhưng đền chỉ xuất hiện ở vùng đất chưa khám phá. File jar `elementalmine-0.19.0.jar`.

## ElementalMine 0.18.0: Phát triển nhân vật (thông thạo, cây kỹ năng, thức tỉnh) (02/12/2026)
- **Cấp thông thạo nguyên tố** (0 đến 10, mỗi nguyên tố riêng): lên cấp khi đánh trúng bằng chiêu của nguyên tố đó, hạ gục kẻ địch (+15 điểm, boss +150) và gây combo (+4). Mỗi cấp +2% sát thương cho chiêu của nguyên tố đó (cấp 10: +20%). Lên cấp có thông báo và âm thanh.
- **Cây kỹ năng** 3 tầng, mở ở cấp 3, 6 và 9. Mỗi tầng chọn 1 trong 2:
  - Tầng 1: **Tiết Kiệm** (-20% mana) hoặc **Nhanh Tay** (-15% hồi chiêu).
  - Tầng 2: **Cường Lực** (+10% sát thương) hoặc **Xúc Tác** (combo do nguyên tố này gây ra mạnh hơn 50%, dấu hệ giữ 8 giây thay vì 5).
  - Tầng 3: **Bạo Kích** (20% khả năng gây x1,6 sát thương) hoặc **Hút Máu** (hồi máu bằng 5% sát thương gây ra).
  - Chọn miễn phí; muốn chọn lại thì nút Đặt Lại tốn 2 Kim Cương.
- **Thức tỉnh** ở cấp 10, tốn 10 Kim Cương: +15% sát thương, -10% mana và -10% hồi chiêu cho mọi chiêu của nguyên tố đó. Có hiệu ứng nổ lúc thức tỉnh và dấu ★ cạnh tên.
- **Tab mới "Thông Thạo" trong bảng K**: danh sách nguyên tố bạn có kèm cấp (chấm xanh = còn tầng kỹ năng chưa chọn), thanh điểm, mức tăng sát thương, 3 tầng kỹ năng, nút Đặt Lại và Thức Tỉnh. Lăn chuột để cuộn danh sách.
- Lệnh thử `/elm mastery <nguyên tố> <cấp>` (op).
- **Sửa lỗi**: cú dậm xuống khi tiếp đất của các chiêu 3 kiểu nhảy (Đất, Cỏ và các nguyên tố khác dùng kiểu nhảy) không xảy ra ở chế độ sáng tạo, vì game không báo sự kiện rơi cho người chơi bay được. Giờ dậm xuống ở cả chế độ sáng tạo lẫn sinh tồn.
- Đã thử trong game (đồ hoạ phần mềm): cú dậm của Đất và Cỏ trúng bia ở chế độ sáng tạo và sinh tồn; tab Thông Thạo hiện đúng cấp, chọn 3 kỹ năng, thức tỉnh Lửa (trừ 10 Kim Cương, sát thương hiện +35%); bắn Nước vào bia cộng điểm thông thạo (700 lên 722). Chưa thử: sát thương thật của từng kỹ năng trong trận, chơi nhiều người.
- Protocol vẫn "14" (không thêm gói mạng mới), nhưng máy chơi và máy chủ phải cùng là 0.18.0 vì bảng K cần dữ liệu thông thạo. Dữ liệu cũ giữ nguyên, mọi nguyên tố bắt đầu ở cấp 0. File jar `elementalmine-0.18.0.jar`.

## ElementalMine 0.17.0: Phối hợp nguyên tố (01/12/2026)
- **10 hệ nguyên tố**: 34 nguyên tố chia thành Hỏa, Thủy, Băng, Lôi, Thổ, Phong, Mộc, Quang, Ám, Huyền. Ví dụ Lửa, Dung Nham, Phượng Hoàng là Hỏa; Bão Sét, Plasma, Công Nghệ là Lôi; Thời Gian, Không Gian, Ảo Ảnh, Hỗn Mang là Huyền. Gõ `/elm combo` để xem đủ.
- **Combo (phản ứng nguyên tố)**: trúng chiêu thì kẻ địch mang dấu hệ của chiêu đó trong 5 giây. Đánh tiếp bằng chiêu hệ khác sẽ gây phản ứng. Có 15 phản ứng, ví dụ:
  - Nước rồi Sét: **Điện Giật Lan**: +30% sát thương, choáng, điện lan sang 5 kẻ địch gần đó.
  - Lửa với Băng: **Hơi Nước**: +50% sát thương, đám hơi nước làm mù và chậm kẻ địch xung quanh, rã băng và dập lửa.
  - Nước với Băng: **Đóng Băng** 2,5 giây. Lửa với Sét: **Nổ Plasma** hất văng xung quanh. Đất với Nước: **Bùn Lầy**. Lửa với Cỏ: **Cháy Rừng** lan lửa. Ánh Sáng với Bóng Tối: **Nhật Thực** +80% sát thương. Gió với hệ khác: **Lốc Cuốn** cuốn hệ đó sang kẻ địch gần đó. Hệ Huyền với bất kỳ hệ nào: **Cộng Hưởng** +35% và giữ dấu.
  - Khi combo nổ, hai vụ nổ màu của hai hệ hiện ra và tên combo bay lên trên đầu mục tiêu. Mỗi mục tiêu combo tối đa một lần mỗi 0,75 giây, nên chiêu tia hay chiêu vùng đánh liên tục không nổ combo liên tục.
  - Bảng đủ 15 combo có trong lệnh `/elm combo` và README.
- **Bảng khắc chế**: chiêu đánh vào hệ mà nó khắc thì x1,25 sát thương, bị khắc thì x0,8. Hỏa khắc Băng, Mộc. Thủy khắc Hỏa, Thổ. Băng khắc Thủy, Phong. Lôi khắc Thủy, Phong. Thổ khắc Hỏa, Lôi. Phong khắc Thổ. Mộc khắc Thủy, Thổ. Quang và Ám khắc nhau. Huyền khắc Quang, Ám.
  - Hệ của người chơi là hệ của chiêu vừa dùng trong 10 giây gần nhất, nên đổi chiêu là đổi thế phòng thủ. Một số quái có hệ sẵn: blaze, ghast là Hỏa; stray là Băng; drowned, guardian là Thủy; enderman, shulker là Huyền; quái undead (zombie, skeleton...) là Ám.
- Lệnh mới `/elm combo` (mọi người chơi): xem danh sách combo, bảng khắc chế, hệ của từng nguyên tố và hệ của bạn lúc này.
- Bia của `/elm bench` đổi từ husk sang pillager (không thuộc hệ nào), để bảng khắc chế không làm lệch số đo.
- Hiệu năng: dấu hệ lưu trên chính thực thể, không có bảng tĩnh. Mỗi combo gửi đúng một gói mạng. Chiêu lan của combo giới hạn 5 mục tiêu.
- Đã thử trong game (đồ hoạ phần mềm): Nước rồi Sét ra Điện Giật Lan trên cả 3 bia, Lửa rồi Băng ra Hơi Nước, Nước rồi Đất ra Bùn Lầy, tên combo hiện trên đầu bia, chiêu Sét vào drowned (Thủy) gây đúng 1,25 lần sát thương so với vào pillager (7,5 so với 6,0), lệnh `/elm combo` in đủ bảng. Không có lỗi của mod trong log. Chưa thử: 12 combo còn lại (cùng một đoạn code), đấu người thật, chơi nhiều người, card đồ hoạ thật, shader.
- Protocol mạng đổi thành "14": máy chơi và máy chủ phải cùng là 0.17.0. File jar `elementalmine-0.17.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.16.0: Cân bằng chiêu, animation chỉ giơ tay, sửa văng game khi giữ chiêu 3 (01/12/2026)
- **Sửa lỗi văng game khi dùng chiêu 3 (di chuyển)** ở bản 0.15.0 (lỗi "Pose stack not empty"). Lỗi đến từ phần xoay và nghiêng cả người khi giữ phím bay, lướt, nhảy, cưỡi đá: nếu một mod khác (ví dụ mod đổi kích thước hay đổi model nhân vật) vẽ nhân vật theo cách riêng thì phần xoay không được trả lại và game văng. Phần xoay người đã bị bỏ hẳn nên lỗi này không còn.
- **Animation chỉ còn cử động tay, model nhân vật không xoay** (theo yêu cầu): khi dùng chiêu, nhân vật chỉ giơ và vung tay (ném, đẩy tới, giơ lên trời, đập xuống, khoanh tay thủ). Thân, đầu và chân không còn cúi, nghiêng hay xoay. Khi giữ phím di chuyển, nhân vật đứng thẳng, không bước chân, chỉ giơ tay (bay: một tay giơ lên; lướt: dang tay).
- **Cân bằng sát thương cả 204 chiêu**, dựa trên số đo thật trong game thay vì ước lượng:
  - Lệnh mới `/elm bench` (chỉ op): tự dùng từng chiêu vào 5 bia đứng yên (husk 1000 máu) và ghi sát thương vào `elm_bench.csv` trong thư mục game.
  - Mỗi chiêu được so với các chiêu cùng ô (đạn với đạn, Ultimate với Ultimate...) theo sát thương mỗi giây hồi chiêu, rồi nhân theo hạng nguyên tố (Khởi đầu 1, Cơ bản 1,08, Dung hợp 1,18, Hiếm 1,3, Thượng 1,45). Chiêu lệch quá 25 đến 33% được chỉnh, đo lại, rồi chỉnh thêm một lượt.
  - Kết quả: trước đây chỉ 40 trên 160 chiêu gây sát thương nằm trong khoảng hợp lý, giờ là 132 trên 160. Độ lệch điển hình so với mức chuẩn giảm từ khoảng 99% xuống 15%.
  - 119 chiêu đổi sát thương gốc: 57 tăng, 62 giảm. Giảm mạnh nhất là các Ultimate vốn mạnh gấp 3 đến 4 lần chiêu cùng hạng, ví dụ Lôi Thần Phán Quyết (storm:5), Hư Vô Nuốt Chửng (void:4), Pháo Plasma (technology:1). Tăng mạnh nhất là chiêu vốn quá yếu như Sóng Thần (water:4), Mưa Sao Băng (space:4), Rễ Cây Trói (grass:1) và các chiêu đạn đuổi (Bầy Hạt Giống...). Chiêu hồi máu chỉ được giảm, không tăng. Chiêu di chuyển và chiêu khiên không đổi. Mana và hồi chiêu không đổi.
  - Bảng đầy đủ từng chiêu: `balance-0.16.0.md`.
- Sửa lỗi: chiêu vùng ngắm vào kẻ địch (ví dụ Mưa Thiên Thạch) giờ rơi đúng chỗ kẻ địch đứng. Trước đây tâm ngắm chỉ dừng ở mặt đất nên khi ngắm vào ngực kẻ địch thì chiêu rơi xuống sau lưng nó, có khi xa tới 20 khối.
- Giới hạn của việc đo: bia không di chuyển, không né, không có giáp; chiêu có sát thương ngẫu nhiên (Hỗn Mang) dao động nhiều giữa các lần đo; các chiêu có phần cháy hay độc kéo dài (Hỏa Cầu Nổ, Dung Nham...) đo ra hơi cao vì phần kéo dài không đổi theo sát thương gốc. Cân bằng khi đấu người thật, nhiều người chơi, card đồ hoạ thật và shader thì bạn cần thử.
- Đã thử trong game (đồ hoạ phần mềm): đo cả 204 chiêu 3 lần; giữ chiêu 3 mỗi lần 8 giây với 17 nguyên tố (bay, lướt, nhảy, dịch chuyển, cưỡi đá, tua ngược...) ở góc nhìn thứ nhất và thứ ba, không văng, log không có lỗi của mod; animation dùng chiêu và khi bay chỉ cử động tay, người đứng thẳng. Lỗi văng ở 0.15.0 không tái hiện được khi chỉ có mod này (nó cần thêm mod khác vẽ lại nhân vật), nên phần sửa dựa trên log lỗi của bạn.
- Không đổi gói mạng (protocol vẫn "13"). Nên cập nhật cả máy chủ lên 0.16.0 vì sát thương tính ở máy chủ. File jar `elementalmine-0.16.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.15.0: Sửa VFX mất khi nhìn lên và khi ở xa, animation, combat mode (01/12/2026)
- **Sửa VFX bị mất**: trước đây hiệu ứng của chiêu chỉ được vẽ khi game coi "thực thể chiêu" (một điểm nhỏ ở mặt đất) là đang thấy được, và chỉ trong khoảng 64 đến 96 khối. Vì vậy hào quang trên trời biến mất khi đứng dưới nhìn lên (điểm ở mặt đất ra khỏi màn hình), và mọi chiêu biến mất khi freecam ra xa. Giờ hệ VFX tự chọn chiêu để vẽ dựa vào cả vùng hiệu ứng (gồm phần hào quang trên mây), xa tới tầm nhìn bạn đặt trong game (ít nhất 128, tối đa 512 khối). Cách này không phụ thuộc Embeddium hay Entity Culling nữa.
  - Hiệu ứng nổ, tia giáng, vụ nổ khi trúng địch: hiện trong 160 khối (trước là 64). Hạt hiệu ứng: 96 khối (trước là 48). Máy chủ gửi hiệu ứng cho người chơi trong 128 khối (trước là 64), và theo dõi thực thể chiêu xa hơn (8 đến 10 chunk thay vì 6).
  - Lưu ý về freecam: máy chủ chỉ gửi chiêu ở gần nhân vật thật của bạn. Nếu đưa camera tới chỗ cách nhân vật hơn khoảng 128 đến 160 khối thì chiêu ở đó vẫn không hiện được, vì máy chơi không nhận được dữ liệu.
- **Tư thế khi giữ phím di chuyển** (trừ chiêu dịch chuyển): nhân vật không còn bước chân mà giữ tư thế riêng suốt lúc di chuyển, thả phím thì về dáng thường.
  - Bay và lướt theo hướng nhìn (lướt lửa, bay, xuyên tường, vồ...): nằm ngang người, một tay vươn ra trước.
  - Trượt trên mặt đất (lướt nước, trượt băng...): đứng nghiêng người như lướt ván, hai tay dang ra.
  - Nhảy: co người, co gối trên không.
  - Cưỡi Đá Trọng Lực: đứng nghiêng giữ thăng bằng trên tảng đá.
- **Animation khi dùng chiêu**, mỗi loại một kiểu: ném (chiêu bắn đạn), hai tay đẩy tới và đứng vững (chiêu tia), giơ tay rồi đập xuống đất (chiêu vùng), giơ tay gọi trời rồi chỉ xuống (chiêu giáng từ trời), khoanh tay rồi dang ra (chiêu khiên). Ultimate giáng từ trời dùng kiểu gọi trời, các Ultimate khác giữ kiểu đập mạnh cũ. Animation thấy được cả ở góc nhìn thứ nhất (tay của nhân vật chuyển động theo).
- **Combat mode giữ nguyên món đồ đang cầm**: món đồ hiện trên tay và dùng được như thường (đánh bằng kiếm, ném, ăn, bắn cung...). Nhưng khi đang bật combat mode thì không đổi được món đồ: cuộn chuột, phím 6 đến 9, phím lấy block (chuột giữa) và phím F đổi tay đều bị khoá. Phím 1 đến 5 vẫn dùng chiêu như cũ. (Bản 0.14.0 thay món đồ bằng tay không; đổi lại theo yêu cầu.)
- Sửa lỗi: chiêu nổ kết thúc giữa không trung (ví dụ người dùng chiêu đang bay) để lại một tảng block hình cái bát lơ lửng trên trời. Giờ lớp viền hố chỉ thay block đất đá có sẵn, không lấp vào chỗ trống, và Ultimate kết thúc khi không có mặt đất trong 48 khối bên dưới thì không tạo hố.
- Hiệu năng: chọn chiêu để vẽ là một vòng lặp nhẹ mỗi khung hình qua danh sách thực thể game vốn đã có, tối đa 128 chiêu. Animation chạy hoàn toàn ở máy chơi, không thêm gói mạng.
- Đã thử trong game (đồ hoạ phần mềm): hào quang Bão Sấm Sét hiện khi nhìn thẳng lên từ giữa vùng, Bão Sấm Sét và Luyện Ngục Bùng Nổ vẫn hiện khi đứng cách 120 đến 150 khối, tư thế bay khi lướt lửa và tư thế lướt ván khi trượt băng, animation dùng chiêu (quay video và chụp từ góc ngang), kiếm hiện trên tay trong combat mode, cuộn chuột, phím 8 và phím F không đổi món đồ, ném được 2 quả cầu tuyết trong combat mode, Ultimate kết thúc trên không không còn để lại block lơ lửng còn trên mặt đất vẫn tạo hố. Không lỗi của mod trong log. Chưa thử: Embeddium, Entity Culling và freecam thật (chỉ thử bằng cách dịch chuyển ra xa), shader pack, card đồ hoạ thật, chơi nhiều người.
- Không đổi gói mạng (protocol vẫn "13"), nhưng nên cập nhật cả máy chủ lên 0.15.0, vì việc dùng món đồ trong combat mode và lỗi hố lơ lửng được sửa ở phía máy chủ. File jar `elementalmine-0.15.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.14.0: Remake (01/12/2026)
- **Kỹ năng 3 (di chuyển) đổi sang giữ phím**: giữ phím để bay, lướt, nhảy hay dịch chuyển liên tục bao lâu cũng được miễn còn mana (mana tụt dần trong lúc giữ), thả phím là dừng. Bấm nhanh rồi thả thì vẫn có một cú lướt ngắn. Hết mana thì tự dừng và báo "Hết mana". Hồi chiêu chỉ bắt đầu khi thả phím. Trong lúc di chuyển vẫn gây sát thương cho kẻ địch dọc đường.
  - Mỗi nguyên tố để lại một vệt VFX riêng phía sau: sét giật giữa các điểm, bóng tối để lại khói, nước và âm thanh tỏa sóng, ánh sáng tỏa tia, cầu vồng đổi màu, thời gian rơi mặt đồng hồ, cộng thêm hình đặc trưng của từng nguyên tố (lửa, lá, bông tuyết, lông vũ...).
  - Các chiêu dịch chuyển (chớp nhoáng, cổng hư không, bước bóng tối...): giữ phím để dịch chuyển liên tiếp, mỗi bước xa hơn trước (tối đa 80 khối), dài hay ngắn theo chỗ tâm ngắm nhìn gần hay xa.
  - Tua Ngược Thời Gian và Hoán Đổi vẫn dùng một lần như cũ, vì giữ phím không hợp với hai chiêu này.
- **Trọng Lực làm lại kỹ năng 3: Cưỡi Đá Trọng Lực.** Giữ phím để nhấc tảng block dưới chân (hoặc ở tâm ngắm) lên và cưỡi nó bay đi, có vệt tím mờ bám theo. Thả phím thì tảng đá đập xuống gây sát thương. Chỗ block bị nhấc để lại hố và tự phục hồi như các hố khác. Không nhấc được block có dữ liệu (rương, lò...) hay block quá cứng so với hạng nguyên tố; khi đó sẽ cưỡi một tảng đá trọng lực tím.
- **Toàn bộ VFX to hơn**: chiêu thường to khoảng 1,5 lần, chiêu vùng 1,75 lần. Ultimate to 2,15 lần (bán kính tối đa 30 khối), Ultra 2,6 lần (tối đa 36 khối), và vùng ảnh hưởng rộng ra theo đúng kích thước đó.
- **Mọi chiêu đều phá được block**: chiêu càng to và hạng nguyên tố càng cao thì phá càng rộng và càng phá được block cứng hơn (hạng thấp chỉ phá đất, đá, gỗ; hạng cao phá được cả obsidian). Đạn tạo hố khi chạm, tia khoét đất ở chỗ tia chạm, chiêu vùng tạo hố.
  - Ultimate và Ultra phá mạnh hơn theo tính chất nguyên tố: loại nổ (lửa, plasma, bộc phá, mặt trời, rồng, phượng hoàng, bão, hỗn mang, công nghệ...) tạo hố tròn lớn; loại quét sạch (nước, gió, băng, âm thanh...) cạo phẳng một vùng rộng; loại đột phá (đất, pha lê, trọng lực, hư không, tử thần, bóng tối...) khoét rãnh sâu kèm hố.
  - Không phá block: Thời Gian, Ảo Ảnh, Ác Mộng, Linh Hồn và Cực Quang (nguyên tố có tính chất đặc biệt).
  - Hố đất vẫn tự phục hồi sau 30 giây như trước. Muốn giữ lâu hơn thì chỉnh `terrainRestoreSeconds` trong config (tối đa 3600 giây).
- **Bắn được mọi góc**: các chiêu hình nón, quạt, nhát chém, khe nứt và tia quét giờ nghiêng theo góc nhìn, nên đứng dưới bắn lên hay đứng trên bắn xuống đều trúng.
- **Vụ nổ khi trúng địch**: mọi chiêu khi trúng kẻ địch tạo một vụ nổ nhỏ mang hình dạng và màu của nguyên tố đó, gây thêm 30% sát thương cho tối đa 4 kẻ địch xung quanh. Vụ nổ to hơn với chiêu tụ lực và Ultra.
- **Chiêu giáng từ trời làm lại**: một vòng hào quang khổng lồ hiện ra ở độ cao mây, phủ kín cả vùng (vòng phù văn, vòng mây nhuộm màu nguyên tố), mở màn bằng một cột sáng lớn rồi các tia giáng xuống to và rõ hơn, màu theo nguyên tố. Áp dụng cho mưa sao băng, mưa thánh quang, bão sét, mặt trời giáng thế, pháo quỹ đạo, thác quang phổ, mưa axit, bom hạt nhân và các chiêu giáng trời khác.
- **Hiện tay khi bật chế độ chiến đấu**: góc nhìn thứ nhất giờ hiện cánh tay thay vì để trống.
- **Lệnh đổi từ /ebg sang /elm**. Thêm 2 lệnh:
  - `/elm resetcd [người chơi]`: xoá hết hồi chiêu (kể cả 4 cây trượng).
  - `/elm gamerule nocooldown [true|false]`: bật hoặc tắt chế độ không hồi chiêu cho cả thế giới. Gõ không kèm giá trị để xem đang bật hay tắt. Đây là gamerule thật (`elmNoCooldown`) nên được lưu theo thế giới.
- Hiệu năng: logic giữ phím chạy ở máy chủ, mỗi lần nhấn/thả chỉ gửi 1 gói tin, sát thương dọc đường kiểm tra mỗi 5 tick. Phá block đi qua hàng đợi như cũ. Vụ nổ khi trúng tối đa 4 mục tiêu, mỗi mục tiêu tối đa 1 lần mỗi 8 tick. Vệt VFX và hào quang trên trời vẽ ở máy chơi, có giới hạn số lượng.
- Đã thử trong game (đồ hoạ phần mềm): giữ phím lướt lửa (đi 42 khối trong 2 giây, mana tụt dần, hết mana thì dừng và báo đúng), giữ phím chớp nhoáng ánh sáng (dịch chuyển liên tiếp 150 khối), cưỡi đá trọng lực (đứng trên tảng cỏ nhấc lên, vệt tím, hố dưới đất), tay hiện khi bật chế độ chiến đấu, đòn hình nón âm thanh ngắm lên trúng husk đứng trên bục cao 6 khối, quả cầu lửa trúng husk tạo vụ nổ và hố đất, hào quang bão sét ở độ cao mây, các lệnh /elm mới. Không lỗi của mod trong log. Chưa thử: card đồ hoạ thật, shader pack, chơi nhiều người, cân bằng khi đánh thật.
- Protocol mạng lên "13" (client và server phải cùng bản 0.14.0). File jar `elementalmine-0.14.0.jar`, nhớ xoá jar cũ.

Ghi đầy đủ mọi phiên bản, mới nhất ở trên. Mỗi lần cập nhật mod sẽ thêm một mục mới vào đầu file.

## ElementalMine 0.13.0: Đợt 4 (14 nguyên tố Thượng Phẩm), hoàn tất cả 34 nguyên tố (01/12/2026)
- **Đợt 4: 14 nguyên tố Thượng Phẩm có đủ 6 chiêu viết riêng, cơ chế riêng** (31 dạng chiêu mới). Đây là đợt cuối: cả 34 nguyên tố giờ đều có bộ chiêu riêng.
  - Hư Không: Thương Hư Không (một phần sát thương bỏ qua giáp), Trường Hư Vô (đạn địch biến mất trong vùng), Cổng Hư Không (dịch chuyển, để lại hai cổng nối nhau dùng được 8 giây), Khe Nứt Hư Không (nuốt đạn, kéo kẻ địch vào), Hư Vô Nuốt Chửng, Ultra Xóa Sổ Hư Không (khối cầu hư vô xóa sổ mọi thứ bên trong bằng sát thương chuẩn).
  - Quang Phổ: Mưa Lăng Kính, Quạt Cầu Vồng (7 tia laser cầu vồng quét hình quạt), Bước Khúc Xạ, Lăng Kính Khuếch Đại (bẻ ngược đạn, tách thành nhiều tia), Bão Quang Phổ, Ultra Thác Quang Phổ (7 cột sáng bảy màu giáng lần lượt rồi hội tụ).
  - Không Gian: Cầu Tinh Tú, Tia Vũ Trụ, Dịch Chuyển Không Gian, Trảm Không Gian (nhát chém xé rách không gian, vết rách tiếp tục hút), Mưa Sao Băng, Ultra Hố Đen (hút mọi sinh vật, vật phẩm và đạn rồi phát nổ).
  - Tử Thần: Lưỡi Hái Linh Hồn (mục tiêu càng mất máu càng đau, khóa hồi máu), Dấu Ấn Tử Thần (đánh dấu cả vùng rồi gặt cùng lúc), U Hồn Xuyên Thấu, Lưỡi Hái Xoáy, Tử Thần Gặt Hái, Ultra Thần Chết (hiện sau lưng bạn, vung hái 3 lần rồi gặt kẻ yếu).
  - Hỗn Mang: Cầu Hỗn Mang và Tia Entropy (mỗi đòn một hiệu ứng ngẫu nhiên), Bước Hỗn Loạn (dịch chuyển chớp nhoáng), Trường Hỗn Mang (nổ ngẫu nhiên), Hỗn Mang Đại Loạn, Ultra Mưa Hủy Diệt.
  - Cực Quang: Tia Cực Quang, Dải Lụa Cực Quang (đánh nhiều nhịp, hồi máu và tăng tốc đồng đội), Lướt Cực Quang, Màn Cực Quang (hào quang hồi máu đi theo bạn), Bão Địa Cực, Ultra Màn Trời Cực Quang (đóng băng kẻ địch, đồng đội hồi máu và chạy nhanh).
  - Bộc Phá: Lựu Đạn, Bom Hẹn Giờ (đếm ngược rồi nổ thành hố), Nhảy Tên Lửa, Bãi Mìn (6 quả mìn cảm ứng), Siêu Bom Megaton, Ultra Bom Hạt Nhân (còi báo động, đầu đạn rơi, chớp sáng, nấm khói, hố lớn).
  - Ảo Ảnh: Đạn Ảo Ảnh, Ảo Giác (gây Mất Phương Hướng), Hoán Đổi (đổi chỗ với kẻ địch ở tâm ngắm, bạn tàng hình), Ảnh Gương (phân thân giả thu hút kẻ địch), Đạo Quân Ảo Ảnh, Ultra Mê Cung Gương (vòng gương nhốt kẻ địch, phân thân đánh từ mọi phía).
  - Axit: Phun Axit (ăn mòn giáp), Vũng Ăn Mòn, Trượt Axit, Phun Axit Diện Rộng, Mưa Axit, Ultra Đại Hồng Thủy Axit.
  - Thiên Thần: Lông Vũ Thánh (tự tìm mục tiêu), Thần Quang, Cánh Thiên Thần (bay tự do lâu), Thanh Tẩy (giải mọi hiệu ứng xấu cho bạn và đồng đội), Mưa Ánh Sáng Thiên Đường, Ultra Thiên Phạt (cột sáng giáng xuống và tiếp tục thiêu đốt).
  - Chất Nhờn: Cục Nhờn (bám dính, chậm cực nặng), Vũng Nhờn Dính, Bật Nảy, Vòm Bật Ngược (đạn bật ngược về kẻ bắn), Đại Hồng Thủy Nhờn, Ultra Slime Khổng Lồ (rơi xuống rồi tách thành nhiều slime nảy ra).
  - Công Nghệ: Tên Lửa Dẫn Đường, Pháo Plasma, Tăng Tốc Phản Lực (bay), Loạt Tên Lửa (khóa mục tiêu, tên lửa lao xuống từ trời), Pháo Quỹ Đạo, Ultra Mạng Vệ Tinh Quỹ Đạo (5 tia laser bám theo kẻ địch rồi hội tụ).
  - Sáng Tạo: Cầu Sáng Thế, Tháp Pháo (tự bắn kẻ địch gần nhất), Bước Sáng Tạo, Tường Thành, Tháp Sáng Thế, Ultra Pháo Đài Chiến Đấu (vòng tường thành với 4 tháp pháo).
  - Mặt Trời: Cầu Lửa Mặt Trời, Tia Mặt Trời, Lướt Thái Dương, Nhật Hoa (chói mắt rồi vòng lửa thiêu kẻ áp sát), Mặt Trời Giáng Thế, Ultra Mặt Trời Nhân Tạo (lơ lửng thiêu đốt rồi sụp đổ thành vụ nổ).
- **Cơ chế mới**: sát thương chuẩn (bỏ qua giáp, kháng và máu ảo), kết liễu (sát thương tăng theo % máu đã mất), hiệu ứng ngẫu nhiên, bám dính, xóa đạn địch, cổng nối, hoán đổi vị trí, vòm bật đạn, thanh tẩy.
- **2 hiệu ứng mới**: Phong Ấn Linh Hồn (không hồi máu được) và Ăn Mòn (giáp mất độ bền và giảm giáp khi còn hiệu ứng). Có icon riêng.
- Sửa lỗi có từ trước: các chiêu dịch chuyển có lúc không đi khi ngắm chéo xuống đất. Giờ luôn tìm được chỗ đứng gần nhất.
- Hiệu năng: như các đợt trước, cơ chế chạy ở máy chủ, kiểm tra theo chu kỳ tick, tối đa 6 đến 20 mục tiêu tuỳ chiêu, xóa tối đa 20 viên đạn mỗi lần, hố đất qua hàng đợi và tự phục hồi. Tháp pháo, tia khóa mục tiêu và dấu ấn vẽ ở máy chơi theo sinh vật gần đó, không thêm gói mạng.
- Đã chạy trong game (đồ hoạ phần mềm): cả 84 chiêu ban ngày, chiêu 2, 4 và Ultra ban đêm. Đã thử bằng lệnh: sát thương chuẩn xuyên qua Kháng Cự V, kết liễu hạ mục tiêu còn 10% máu, Phong Ấn Linh Hồn chặn thuốc hồi máu và hết hạn thì hồi lại được, Ăn Mòn làm giáp mất độ bền và giảm giáp từ 6 còn 4,8, Thanh Tẩy giải độc, chậm và ăn mòn, Vòm Bật Ngược trả mũi tên về bộ xương, Cổng Hư Không dịch chuyển và hiện hai cổng, Hoán Đổi đổi chỗ đúng, Bom Hạt Nhân đủ còi, đầu đạn, chớp, hố và nấm khói. Không lỗi của mod trong log. Chưa thử: card đồ hoạ thật, shader pack, chơi nhiều người (đi qua cổng cùng đồng đội, hoán đổi với người chơi khác), cân bằng sát thương khi đánh nhau thật.
- Protocol mạng lên "12" (client và server phải cùng bản 0.13.0). File jar `elementalmine-0.13.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.12.0: Đợt 3 (7 nguyên tố Hiếm) (30/11/2026)
- **Đợt 3: Gravity, Light, Darkness, Nightmare, Time, Phoenix, Dragon có đủ 6 chiêu viết riêng, cơ chế riêng** (19 dạng chiêu mới, không còn chiêu khiên hay phân thân):
  - Trọng Lực: Cầu Trọng Lực (kéo mọi kẻ địch quanh điểm nổ dồn vào tâm), Giếng Trọng Lực (điểm kỳ dị hút kẻ địch rồi co sập, hất tung lên trời), Nhảy Phản Trọng Lực (nhảy xa hơn, nứt đất khi đáp), Ép Trọng Lực (đè dí kẻ địch xuống đất, trói chân, tạo hố), Trọng Lực Nghiền Nát, Ultra Thiên Thạch Trọng Lực (nhấc mọi kẻ địch lên không trung rồi một thiên thạch giáng xuống, hố lớn).
  - Ánh Sáng: Thương Ánh Sáng (đòn bắn nhanh nhất mod, xuyên 5 mục tiêu, gây Chói Mắt), Tia Quang Minh (gây Chói Mắt), Quang Tốc Bộ (dịch chuyển 26 block), Bùng Chớp (tia chớp làm trắng xóa màn hình mọi người chơi trong vùng), Mưa Phán Xét, Ultra Thương Trời (thương ánh sáng lần lượt lao xuống từng kẻ địch, rồi một tia chớp lóa).
  - Bóng Tối: Cầu Bóng Tối (móc kéo mục tiêu về phía bạn), Sương Đen (mù, Darkness, quái mất dấu bạn, bạn tàng hình khi đứng trong sương), Ảnh Bộ, Hố Bóng Tối (mặt đất sụt thành hố, kéo và nhấn kẻ địch xuống, bóng tối phun trào), Nhật Thực, Ultra Vực Thẳm (mái vòm đêm hút kẻ địch, bàn tay bóng tối đập xuống từng người, sụp đổ khi kết thúc).
  - Ác Mộng: Bầy Khiếp Sợ và Sóng Kinh Hoàng (gây Mất Phương Hướng), Bóng Ma Rình Rập (hiện ra sau lưng kẻ địch ở tâm ngắm, đâm, làm choáng), Phục Kích Bóng Ma (đánh dấu tối đa 6 kẻ địch, bóng ma tấn công 5 lần từ nhiều phía), Ác Mộng Vô Tận, Ultra Cõi Ác Mộng (quanh bạn thành cơn ác mộng: kẻ địch mất phương hướng, bóng ma đánh lần lượt, tiếng thét cuối; bạn tàng hình).
  - Thời Gian: Tia Thời Không (làm chậm di chuyển và đào/đánh), Vùng Chậm (kẻ địch và đạn của chúng chậm hẳn lại), Nhảy Thời Gian, Tua Ngược (quay về chỗ đứng và lượng máu 3 giây trước, chỗ cũ sụp xuống gây sát thương), Ngưng Đọng Thời Gian, Ultra Sụp Đổ Thời Gian (dừng thời gian trong vòng tròn lớn 4 giây, rồi mọi đòn dồn vào cùng lúc với sát thương x3,5).
  - Phượng Hoàng: Lông Vũ Phượng Hoàng (thiêu đốt), Lửa Hồi Sinh (vòng lửa theo bạn: hồi máu đồng đội, thiêu kẻ địch), Phượng Hoàng Lượn (bay lâu hơn), Cánh Lửa (quét lửa hình quạt), Phượng Hoàng Giáng Thế (thêm 15 giây Tái Sinh), Ultra Phượng Hoàng Tái Sinh (30 giây Tái Sinh, hồi máu, 3 đợt sóng lửa).
  - Rồng: Long Hỏa Cầu (nổ phá đất, thiêu), Hơi Thở Rồng, Vồ Vuốt Rồng (vồ tới kẻ địch ở tâm ngắm, 3 nhát vuốt), Tiếng Gầm Rồng (choáng, suy yếu, thổi bay), Cuồng Long Xung Kích, Ultra Hóa Rồng (6 giây thành rồng lao theo hướng nhìn, giẫm đạp, phun lửa, gầm khi hết).
- **3 hiệu ứng mới**: Chói Mắt (màn hình trắng xoá, mờ dần trong 2 giây cuối; quái mất mục tiêu), Mất Phương Hướng (phím di chuyển bị đảo ngược, viền màn hình đỏ tím; quái đi lung tung), Tái Sinh (chết thì sống lại với nửa máu, nổ lửa quanh mình, dùng 1 lần). Có icon riêng.
- Hiệu năng: cơ chế mới chạy ở máy chủ, kiểm tra theo chu kỳ 2 đến 10 tick, tối đa 6 đến 20 mục tiêu tuỳ chiêu, hố đất qua hàng đợi và tự phục hồi. Lịch sử cho Tua Ngược là 16 mẫu trong bộ nhớ (không lưu, không gửi mạng). Lớp phủ Chói Mắt / Mất Phương Hướng chỉ đọc hiệu ứng có sẵn, không thêm gói mạng.
- Đã chạy trong game (đồ hoạ phần mềm): cả 42 chiêu ban ngày, chiêu 2, 4 và Ultra ban đêm. Đã thử bằng lệnh: lớp phủ Chói Mắt và Mất Phương Hướng hiện đúng, Tái Sinh cứu khỏi 500 sát thương (còn nửa máu) và lần sau thì chết thật, Tua Ngược đưa về đúng chỗ 3 giây trước, Bóng Ma Rình Rập đặt người ra sau lưng mục tiêu, Hóa Rồng chạy khoảng 16 block/giây, Ultra Phượng Hoàng cho hiệu ứng Tái Sinh. Không lỗi của mod trong log. Chưa thử: card đồ hoạ thật, shader pack, chơi nhiều người (đảo phím khi bị người chơi khác đánh), cân bằng sát thương khi đánh nhau thật.
- Protocol mạng lên "11" (client và server phải cùng bản 0.12.0). File jar `elementalmine-0.12.0.jar`, nhớ xoá jar cũ.

## ElementalMine 0.11.0: Đợt 2 (6 nguyên tố Dung Hợp), tab Chỉ Số, icon 3D (30/11/2026)
- **Đợt 2: Lava, Ice, Nature, Plasma, Crystal, Spirit có đủ 6 chiêu viết riêng, cơ chế riêng** (18 dạng chiêu mới):
  - Dung Nham: Cầu Dung Nham, Hồ Dung Nham (hồ làm chậm mạnh và thiêu đốt kẻ đứng trong), Lướt Nham Thạch, Mạch Phun Núi Lửa (chuỗi 5 mạch phun dọc mặt đất theo hướng nhìn, hất tung và thiêu, mạch cuối tạo hố), Núi Lửa Thịnh Nộ, Ultra Đại Hồng Thủy Dung Nham (biển dung nham lan rộng, bom núi lửa rơi tạo hố nhỏ, phun trào cuối).
  - Băng: Mảnh Băng, Ngục Băng (đóng băng cứng mục tiêu trong khối băng, không cử động được, vỡ ra khi hết), Trượt Băng (trượt dài trên đường băng tự tạo, hất văng kẻ chắn đường; băng tự tan sau 10 giây), Bão Tuyết (làm chậm, tích băng tới khi đóng cứng), Độ Không Tuyệt Đối, Ultra Kỷ Băng Hà (vòng băng lan ra, đóng băng toàn vùng rồi vỡ vụn).
  - Thiên Nhiên: Bầy Hạt Giống, Dây Leo Tích Điện (dây leo trói, kéo kẻ địch rồi phóng điện choáng), Nhảy Hoang Dã, Hào Quang Sự Sống (đi theo người dùng: hồi máu và tăng tốc đồng đội, gai làm chậm kẻ địch), Cơn Thịnh Nộ Gaia, Ultra Mạng Dây Leo Sấm Sét (bắt mọi kẻ địch, hồi máu đồng đội, nổ sét cuối).
  - Plasma: Giáo Plasma (laser tốc độ cao xuyên 8 mục tiêu), Tia Plasma, Lướt Ion, Bộc Phá Nhiệt (tích nhiệt làm chậm rồi nổ tung tạo hố), Siêu Tân Tinh Plasma, Ultra Tia Hủy Diệt Plasma (tia plasma khổng lồ quét hình quạt 110 độ, để lại vệt cháy xém).
  - Pha Lê: Mảnh Pha Lê (vỡ tách, bắn lan sang 3 kẻ địch gần), Lồng Pha Lê (nhốt mục tiêu, lồng vỡ gây sát thương lan), Bước Pha Lê, Gương Lăng Kính (phản lại đạn thường, xoá đạn phép của kẻ địch, bắn tia khúc xạ vào 3 kẻ địch), Đại Họa Pha Lê, Ultra Thánh Đường Pha Lê (3 vòng tháp pha lê mọc lên, nhốt kẻ địch, vỡ vụn cuối).
  - Linh Hồn: Bầy Ma Trơi (đạn tự dẫn đường), Sóng Linh Hồn (hút máu), Bước Hồn Ma (lướt tàng hình xuyên qua vật cản), Xích Linh Hồn (xích tối đa 3 kẻ địch, hút máu và mana của chúng), Bão Linh Hồn, Ultra Đạo Quân Linh Hồn (linh hồn liên tục lao xuống kẻ địch, hút máu).
- **Bảng Chỉ Số gộp vào bảng Nguyên Tố thành tab**: hai tab "Nguyên Tố [K]" và "Chỉ Số [J]" ở đầu bảng. Phím J mở thẳng tab Chỉ Số, phím K mở tab Nguyên Tố; nhấn phím của tab kia để chuyển tab, nhấn lại phím của tab đang mở để đóng. Tab Chỉ Số hiện số điểm chưa dùng, mỗi chỉ số có thanh, hiệu lực hiện tại và mô tả.
- **Icon 3D cho cả 34 nguyên tố**: thay vòng tròn 2 chữ cái (FI, WA...) bằng quả cầu thủy tinh có biểu tượng nổi của nguyên tố (ngọn lửa, giọt nước, bông tuyết, tia sét, đồng hồ cát, lưỡi hái...) và viền kim loại theo màu bậc. Dùng trong bảng nguyên tố, danh sách chiêu và thanh chiêu.
- Sửa lỗi hình: mây và khói lớn không còn hiện vệt kẻ mảnh trên trời.
- Hiệu năng: cơ chế mới chạy ở máy chủ, kiểm tra theo chu kỳ tick, tối đa 3 đến 20 mục tiêu tuỳ chiêu, đổi khối (đường băng, hố) theo hàng đợi. Vùng phép bám theo người (hào quang, xích, tia quét, đạo quân, ngục băng) không gửi vị trí mỗi tick; dây leo, xích và tia khúc xạ vẽ ở máy chơi theo sinh vật gần đó, không thêm gói mạng.
- Đã chạy trong game (đồ hoạ phần mềm): cả 36 chiêu Đợt 2 ban ngày, chiêu 1 và Ultra ban đêm, chạy lại hồ dung nham, bão tuyết và các Ultra sau khi sửa; không lỗi của mod trong log. Đã thử tab Chỉ Số: chuyển tab bằng chuột và phím K/J, cộng điểm Power, J đóng và mở lại. Chưa thử: card đồ hoạ thật, shader pack, chơi nhiều người, cân bằng sát thương khi đánh nhau thật, gương phản đạn với mũi tên của người chơi khác.
- Protocol mạng lên "10" (client và server phải cùng bản 0.11.0). Như 0.10.1: file jar tên `elementalmine-0.11.0.jar`, nhớ xoá file `elementalbg-*.jar` và `elementalmine-0.10.1.jar` cũ.

## ElementalMine 0.10.1: Đổi tên mod thành ElementalMine (30/11/2026)
- Tên chung của mod đổi từ Elemental Battlegrounds sang **ElementalMine**: tên trong danh sách Mods, tab vật phẩm sáng tạo, mục phím tắt (Tùy chọn > Điều khiển > Phím tắt > ElementalMine), README.
- File jar đổi tên thành `elementalmine-0.10.1.jar`. Nhớ xoá file `elementalbg-*.jar` cũ trong thư mục mods, vì hai file cùng mã mod sẽ báo lỗi trùng.
- Mã mod bên trong vẫn là `elementalbg` (mod id, package, assets, file config `elementalbg-common.toml`), nên thế giới, vật phẩm, tiến trình nguyên tố và cấu hình cũ giữ nguyên.
- Lối chơi, chiêu và hiệu ứng giống hệt 0.10.0. Protocol mạng không đổi, nhưng máy chơi và máy chủ vẫn nên cùng bản.

## Elemental Battlegrounds 0.10.0: Đợt 1 (7 nguyên tố), Ultra Ultimate, bảng Stats (30/11/2026)
- **Mọi chiêu của cả 34 nguyên tố mạnh và to hơn**:
  - Kích cỡ: chiêu cuối x1,7, Ultra Ultimate x2, chiêu diện rộng x1,5, tia x1,25, các chiêu khác x1,3.
  - Tầm: đạn và tia bắn xa hơn x1,5, đạn bay nhanh hơn x1,25. Chiêu di chuyển đi xa hơn x1,6.
  - Thời gian: vùng phép, chiêu cuối và tia tồn tại lâu hơn x1,5; hiệu ứng lên mục tiêu (cháy, chậm, choáng...) kéo dài x1,5.
  - Lực hất khi trúng mạnh gấp đôi. Nhiều chiêu đánh vỡ địa hình hơn (hố tối đa bán kính 8 block).
- **Bỏ hết chiêu giáp/khiên.** Ở 27 nguyên tố chưa làm lại, chiêu khiên tự đổi thành sóng xung kích hoặc vùng sát thương có hất văng và hiệu ứng. Ở 7 nguyên tố Đợt 1 là chiêu tấn công, khống chế mới.
- **Chiêu thứ 6: Ultra Ultimate** cho cả 34 nguyên tố (phím 6 trong chế độ chiến đấu). Tụ lực lâu hơn chiêu cuối, sát thương x1,6, hồi chiêu 75 giây, mở khoá bằng 120 điểm. 7 nguyên tố Đợt 1 có Ultra riêng; 27 nguyên tố còn lại tạm dùng bản Ultra của chiêu cuối.
- **Bảng Stats (phím J, hoặc nút Stats trong bảng nguyên tố)**: 4 chỉ số, mỗi chỉ số tối đa 50 điểm.
  - Mana: +10 sức chứa mỗi điểm. Power: +3% sát thương nguyên tố mỗi điểm. HP: +2 máu (1 tim) mỗi điểm. Recovery: hồi mana nhanh hơn 12% mỗi điểm.
  - Mỗi lần lên 1 cấp XP vanilla được 2 điểm (cấp đã có sẵn khi vào thế giới cũng được tính). Cấp bị mất khi chết phải vượt qua cấp cao nhất cũ mới được thêm điểm, để không cày điểm bằng cách chết. Lệnh `/ebg stats points <n>` và `/ebg stats reset` cho admin.
- **Mana chỉ tụt khi dùng chiêu**: nhảy đôi không còn tốn mana.
- **Đợt 1: 7 nguyên tố Khởi Đầu và Cơ Bản, đủ 6 chiêu mỗi nguyên tố, cơ chế riêng**:
  - Lửa: Hỏa Cầu Nổ (nổ phá đất, đốt cháy kéo dài), Hỏa Long Phun, Hỏa Tốc, Mưa Thiên Thạch, Luyện Ngục Bùng Nổ, Ultra Thiên Thạch Diệt Thế (thiên thạch khổng lồ rơi chéo từ trời, nổ để lại hố lửa). Hiệu ứng "Thiêu Đốt" gây sát thương lửa theo thời gian.
  - Nước: Bong Bóng Giam (nhốt địch trong bong bóng nổi lên, không đánh và không dùng chiêu được), Thác Lũ, Lướt Sóng (cưỡi sóng theo hướng nhìn, cuốn địch trên đường), Xoáy Nước (hút địch vào tâm rồi phun cột nước), Sóng Thần, Ultra Đại Hải Xoáy.
  - Cỏ: Mưa Gai, Rễ Cây Trói (trói đứng yên), Nhảy Dây Leo (đáp xuống trói địch), Bào Tử Độc (mây độc gây độc và chậm), Rừng Gai, Ultra Cây Thế Giới (cây khổng lồ kéo địch vào gốc, rễ trói và gây độc, hồi máu đồng minh).
  - Gió: Phong Nhận, Hất Tung Liên Hoàn (nhấc địch lên rồi đập xuống), Thuận Phong (lướt bay), Lốc Xoáy (đi theo hướng ném, cuốn địch), Vòi Rồng, Ultra Siêu Bão (3 vòi rồng xoay quanh tâm bão).
  - Sét: Sét Chuỗi (nhảy sang tối đa 5 địch), Lôi Quang, Dịch Chuyển Tia Chớp (gây sát thương dọc đường), Thiên Lôi (3 tia sét giáng xuống), Bão Sấm Sét, Ultra Lôi Thần Phán Quyết (sét liên tục rồi một cột sét phán quyết cực lớn).
  - Đất: Ném Tảng Đá (hất địch lên), Gai Đá (hàng gai đá trồi lên theo hướng nhìn), Địa Chấn Bộ (đáp xuống tạo hố), Tường Đất (dựng tường chắn đạn, hất văng địch đứng trên đường dựng), Đại Địa Chấn, Ultra Địa Liệt (mặt đất nứt toác thành rãnh dài, hất tung và làm choáng địch, sau đó thêm 2 đợt dư chấn).
  - Âm thanh: Sóng Âm Xuyên Thấu (xuyên tường), Cộng Hưởng Nổ (choáng diện rộng), Bước Vọng, Âm Bạo (nón sóng âm phía trước), Giao Hưởng Điếc Tai, Ultra Giao Hưởng Hủy Diệt (4 nhịp sóng rồi một đợt nổ cuối).
- **Hiệu ứng nhẹ trên người mục tiêu theo nguyên tố** (máy chơi, không thêm gói mạng): khi trúng chiêu, mục tiêu mang dấu hiệu của nguyên tố trong suốt thời gian hiệu ứng: lửa cháy và tàn lửa, giọt nước, rễ quấn chân, gió xoáy quanh người, tia điện chớp, sỏi đá quanh chân, nốt nhạc và sao choáng; các nguyên tố khác có hào quang theo màu và hình của nguyên tố. Tối đa 48 mục tiêu cùng lúc, chỉ vẽ trong 48 block, không vẽ lên chính mình ở góc nhìn thứ nhất.
- Gộp bản sửa chế độ chiến đấu: cầm kiếm trong chế độ chiến đấu thì kiếm được ẩn, cuộn chuột và phím 7-9 không đổi ô, chuột phải không dùng vật phẩm (vẫn mở cửa được).
- Hiệu năng: mọi cơ chế mới chạy ở máy chủ, kiểm tra theo chu kỳ tick, tối đa 15-20 mục tiêu, đổi khối theo hàng đợi. Lướt sóng, lướt và bay gửi 1 gói nhỏ mỗi lần dùng. Vùng phép bám theo mục tiêu (bong bóng, sóng) không gửi vị trí mỗi tick.
- Đã chạy trong game (đồ hoạ phần mềm): cả 42 chiêu của 7 nguyên tố Đợt 1 ban ngày, chiêu 1 và Ultra ban đêm, không lỗi của mod trong log. Đã thử bảng Stats (cộng điểm, máu và mana giữ nguyên sau khi chết, lên cấp được điểm), ô 6 trên thanh chiêu, và chế độ chiến đấu: kiếm ẩn ở góc nhìn thứ nhất và thứ ba, cuộn chuột và phím 8, 9 không đổi ô, chuột phải không ném cầu tuyết. Chưa thử: mở cửa bằng chuột phải trong chế độ chiến đấu, card đồ hoạ thật, shader pack, chơi nhiều người, cân bằng sát thương khi đánh nhau thật.
- Protocol mạng lên "9" (client và server phải cùng bản 0.10.0). Vẫn cần Photon, GeckoLib, PlayerAnimator, Lodestone như 0.8.x.

## Elemental Battlegrounds 0.9.0: Mỗi nguyên tố một hình thù riêng (30/11/2026)
- **Mỗi nguyên tố có vật thể riêng, không còn chỉ khác màu.** Đạn, tụ lực trên tay, tia, va chạm, khiên, lướt và vùng phép của cả 34 nguyên tố được vẽ lại bằng hình khối riêng:
  - Lửa: quả cầu lửa có đuôi lửa, súng phun lửa, vòng lửa và cột lửa khi nổ. Mặt Trời: quả cầu mặt trời có tai lửa, vành nhật hoa.
  - Nước: quả cầu nước có dòng xoáy bên trong, cột nước xoắn, vương miện nước bắn tung, lướt trên con sóng, vòm bong bóng.
  - Gió (xanh nhạt): lưỡi gió hình lưỡi liềm, lốc xoáy nhỏ ở chỗ trúng, vòng gió quanh người.
  - Sét (đổi sang xanh điện): giáo sét, tia sét giáng từ trời xuống mỗi lần trúng địch, đám mây giông.
  - Đất / Dung nham: tảng đá bay, gai đá trồi lên, vết nứt; dung nham là bom magma nứt đỏ.
  - Băng: mũi băng, gai băng, bông tuyết. Pha lê / Quang phổ: kim pha lê, lăng kính, tam giác cầu vồng.
  - Thời gian: đồng hồ cát và mặt đồng hồ. Trọng lực: vòng tròn tím và quả cầu có vành. Hư vô: kim đen và vết nứt không gian.
  - Âm thanh: vòng sóng âm và nốt nhạc. Phượng hoàng / Thiên thần / Rồng: lông vũ, đôi cánh khi bay. Tử thần: lưỡi hái và đầu lâu. Ác mộng: con mắt. Công nghệ: tia laser, lục giác, bánh răng, tâm ngắm. Axit / Chất nhờn: khối nhầy và bong bóng. Cực quang: dải lụa sáng. Vũ trụ: hành tinh có vành, thiên hà. Nổ: quả lựu đạn và đám mây hình nấm.
  - Thêm 17 hình mới vào bộ sprite (bông tuyết, tia sét, mắt, đầu lâu, nốt nhạc, bong bóng, cánh hoa, mây, bánh răng, mặt trời, đồng hồ cát, xoắn ốc, mũi tên, cánh, đồng hồ, vết nứt, tam giác).
- **9 chiêu cuối có cơ chế mới**:
  - Nước "Sóng Thần" và Chất nhờn "Đại Hồng Thủy Nhờn": một con sóng khổng lồ cao hơn 10 block lăn về phía trước, cuốn và đẩy địch theo.
  - Gió "Vòi Rồng": lốc xoáy cao khoảng 20 block đi chậm về phía trước, hút, nhấc bổng và xoay địch, cuối cùng hất văng.
  - Sét "Bão Sấm Sét": đám mây giông, cứ 0,4 giây sét đánh trúng tối đa 3 địch gần nhất và làm chậm.
  - Mặt Trời "Mặt Trời Giáng Thế": mặt trời từ trên cao rơi dần xuống, đốt cháy mọi thứ bên dưới rồi nổ tung khi chạm đất.
  - Dung nham "Núi Lửa Thịnh Nộ": núi lửa trồi lên, phun cột dung nham và ném bom magma khắp vùng.
  - Đất "Đại Địa Chấn" và Âm thanh "Giao Hưởng Điếc Tai": 3 đợt chấn động lan rộng dần; đất hất tung địch đang đứng trên mặt đất (nhảy lên thì né được), âm thanh đẩy lùi và gây choáng.
  - Plasma "Siêu Tân Tinh Plasma": ngôi sao co lại, hút địch vào rồi nổ.
  - Công nghệ "Pháo Quỹ Đạo": tâm ngắm khoá mục tiêu và làm chậm 1,2 giây, sau đó cột laser từ quỹ đạo bắn xuống.
  - Vũ trụ "Mưa Sao Băng": thiên hà trên trời và mưa sao băng (thay cho Hố Đen, để không trùng với Hư Vô).
  - Các chiêu cuối khác có thêm hình riêng: đồng hồ cát khổng lồ (Thời gian), vòng trọng lực (Trọng lực), nhật thực (Bóng tối), con mắt khổng lồ (Ác mộng), lăng kính bắn tia cầu vồng (Quang phổ), cây cổ thụ (Tự nhiên), bão tuyết và bông tuyết (Băng), mưa axit, linh hồn bay lên, cực quang, cánh thiên thần.
- **Mọi chiêu to hơn**: bán kính chiêu cuối x1,45, chiêu diện rộng x1,3, khiên x1,2, các chiêu khác x1,15; tia và đạn to hơn, vụ nổ lớn hơn.
- Đã chạy trong game (đồ hoạ phần mềm, ngày và đêm): cả 170 chiêu thi triển được, không lỗi trong log. Chưa thử: card đồ hoạ thật, shader pack, chơi nhiều người.
- Hiệu năng giữ nguyên quy tắc cũ: sóng thần và lốc xoáy di chuyển bằng phép tính giống nhau ở máy chủ và máy chơi (không gửi gói mỗi tick, không thêm thực thể), máy chủ kiểm tra mỗi 4 tick, tối đa 20 mục tiêu; mỗi tia sét là một gói nhỏ.
- Protocol mạng lên "8" (client và server phải cùng bản 0.9.0). Vẫn cần Photon, GeckoLib, PlayerAnimator, Lodestone như 0.8.x.

## Elemental Battlegrounds 0.8.1: Sửa lỗi hiển thị khi bật shader Oculus (30/11/2026)
- **Sửa màn hình trắng xoá khi bật shader pack**: bloom của Photon chồng lên bloom của shader pack làm cả màn hình trắng mờ mỗi khi có chiêu. Nay mod tự tắt bloom của Photon khi shader pack đang bật và tự bật lại khi tắt shader, không cần chỉnh cấu hình.
- **Sửa VFX bị vẽ thành các mảng tam giác màu phẳng khi bật shader**: Oculus thay shader vẽ của mod bằng chương trình của nó với thứ tự dữ liệu đỉnh khác, nên màu bị đọc thành toạ độ ảnh. Đổi sang định dạng đỉnh mà Oculus hỗ trợ.
- Khi bật shader, VFX vẽ theo kiểu hạt sáng tối đa nên không bị shader làm tối đi; ban đêm vẫn phát sáng rõ. Khi không bật shader, VFX giữ nguyên như 0.8.0.
- Đã chạy thử trên Forge 47.2.0 bản thật cùng Embeddium 0.3.31, Oculus 1.8.0 (shader Complementary Reimagined r5.10), Dynamic FPS 3.11.4, BadOptimizations 3.0.1, Entity Culling 1.12.2: không crash, không lỗi trong log.
- Không đổi protocol mạng (vẫn "7"), chơi chung được với máy chủ 0.8.0.

## Elemental Battlegrounds 0.8.0: VFX bằng Photon, bỏ thanh Thể lực (30/11/2026)
- **Cần cài thêm Photon** (Forge 1.20.1, bản 1.1.17 trở lên). Photon đã gói sẵn LDLib bên trong nên không phải tải LDLib riêng (cài LDLib bản mới hơn cũng được). Mod chỉ bắt buộc Photon ở máy chơi, nhưng nên cài cả ở máy chủ giống 3 thư viện kia. Vẫn cần GeckoLib, PlayerAnimator, Lodestone như 0.7.0.
- **Hạt VFX mới bằng Photon cho cả 34 nguyên tố**, thay hạt Lodestone ở cả 3 bước của mọi chiêu:
  - Tụ lực: hạt bị hút từ một vỏ cầu vào tay, lõi sáng nhấp nháy trong tay; chiêu cuối có thêm vòng rune nằm trên mặt đất; nguyên tố sét có tia sao giật quanh tay.
  - Bắn ra: chớp sáng và chùm tia lửa có vệt đuôi (trail) bay theo hướng ngắm; chiêu cuối nổ tia ra mọi hướng kèm sóng xung kích tròn lan trên mặt đất.
  - Trúng địch: chớp sáng, tia lửa có vệt đuôi rơi theo trọng lực, vòng sóng lan, hạt nguyên tố, khói (khói đen cho nguyên tố bóng tối).
  - Đạn bay để lại vệt hạt, vùng phép có hạt chuyển động theo nguyên tố, sét lan có chuỗi tia sao giữa các mục tiêu.
  - Mỗi nguyên tố có màu và kiểu hạt riêng: lửa bốc lên, giọt nước rơi, lá bay lả tả, mảnh tinh thể, sao lấp lánh, linh hồn xoay vòng, khói đen trôi, trọng lực và hư vô co về tâm. Có hiệu ứng bloom phát sáng.
  - Cấu hình mới mục `vfx`: `usePhoton` (tắt để dùng lại hạt Lodestone cũ), `photonBloom` (tắt bloom cho máy yếu hoặc khi shader pack đã có bloom).
- **Bỏ thanh Thể lực (Stamina)**, chỉ còn thanh Mana:
  - HUD chỉ còn thanh Mana.
  - Chiêu lướt, nhảy xa, bay, dịch chuyển trước tốn Mana + Thể lực, nay đổi hết sang Mana (25 thể lực = 10 mana). Ví dụ chiêu lướt từ 6 mana + 25 thể lực thành 16 mana, chiêu bay từ 8 mana + 40 thể lực thành 24 mana.
  - Nhảy kép khi chiến đấu tốn 8 Mana (cấu hình `doubleJumpMana`), không còn tốn thể lực.
  - Bỏ các cấu hình `baseMaxStamina`, `staminaRegenPerSecond`, `staminaRegenDelayTicks`, `doubleJumpStamina`. Gói đồng bộ chỉ số còn 8 byte (chỉ mana).
  - Với mod khác: `IElementalBGHooks.consumeStamina` vẫn còn để code cũ biên dịch được nhưng không còn được gọi.
- Hiệu năng: mỗi bộ phát hạt tối đa 15 hạt mỗi tick, không tạo hạt xa hơn 48 block, tối đa 72 bộ phát và khoảng 900 hạt cùng lúc; bộ phát bám theo người, đạn, vùng phép tự tắt khi nguồn biến mất (sau 3 tick) hoặc sau 30 giây; xoá sạch khi thoát thế giới.
- Protocol mạng lên "7" (client và server phải cùng bản 0.8.0).

## Elemental Battlegrounds 0.7.0: Thư viện hình ảnh, đặc tính nguyên tố, chiêu mạnh hơn (29/11/2026)
- **Cần cài thêm 3 thư viện** (client và server): GeckoLib 4.4.9+, PlayerAnimator 1.0.2-rc1+1.20 trở lên, Lodestone 1.20.1-1.6.2.1+. Không cần Curios.
- **Động tác nhân vật bằng PlayerAnimator**: 5 động tác toàn thân (tụ lực, phóng chiêu, giơ tay tụ chiêu cuối, đập tay khi chiêu cuối nổ, lướt), chuyển mượt, người chơi khác cũng thấy.
- **Hạt phát sáng bằng Lodestone cho cả 34 nguyên tố**: hạt bị hút vào tay khi tụ lực, chùm tia lửa khi phóng, chớp sáng và vòng hạt lan khi trúng, hạt rơi theo đường bay của đạn, hạt trong vùng phép. Mỗi nguyên tố một kiểu: lửa bốc lên, nước rơi, lá bay lả tả, sét giật, sao xoay, bóng tối là khói đen, trọng lực và hư vô co về tâm.
- **Rung màn hình qua Lodestone**: theo vị trí và hướng nhìn, chỉnh hoặc tắt trong cấu hình Lodestone.
- **Rồng và Phượng Hoàng 3D bằng GeckoLib** cho Cuồng Long Xung Kích và Phượng Hoàng Giáng Thế: vỗ cánh, uốn đuôi, hàm đớp, nghiêng theo hướng bay, phát sáng màu nguyên tố.
- **Đặc tính riêng cho từng nguyên tố** khi trúng (boss miễn bị kéo đẩy): Gravity nhấc bổng kẻ địch lên không, treo lơ lửng rồi đập xuống đất (hiệu ứng mới "Mất Trọng Lực"); Space hút về tâm rồi nhấc lên; Void hút về tâm; sét lan sang 3 kẻ địch; lửa lan sang người đứng gần; băng đóng băng rồi vỡ băng thêm 50% sát thương; nước đẩy văng; gió thổi bay lên; đất hất tung và choáng; bóng tối kéo về phía người dùng; ác mộng hất văng; thời gian xóa quán tính; rồng và vụ nổ hất tung; ảo ảnh dịch chuyển kẻ địch; slime nảy cao; spectrum và chaos ngẫu nhiên. Bảng đầy đủ ở README mục 9.
- **Chiêu mạnh hơn, to hơn, lực hơn**: sát thương x1.3, bán kính vùng x1.25, lực đẩy x1.6 (+0.25), vùng chạm của đạn to hơn, hình ảnh VFX to thêm 20%.
- Hiệu năng: tối đa 15 hạt mỗi hiệu ứng mỗi tick, 120 hạt mỗi tick toàn thế giới, không tạo hạt xa hơn 48 block; tia sét lan dùng 1 gói `SpellFxPacket` (loại mới `FX_CHAIN`) cho mỗi tia. Protocol mạng lên "6" (client và server phải cùng bản 0.7.0).

## Elemental Battlegrounds 0.6.0: Giai đoạn 5 (29/11/2026)
- VFX 3 bước cho cả 170 chiêu của 34 nguyên tố: **Tụ lực** (năng lượng tụ ở tay, vòng phép dưới chân, hạt bị hút vào; chiêu cuối có cột rune và lõi năng lượng trên đầu), **Bắn ra** (lóe sáng ở tay rồi thân chiêu bay đi), **Trúng địch** (nổ, sóng xung kích, mảnh vỡ, chớp sáng trên từng mục tiêu bị trúng).
- Mỗi nguyên tố có phong cách riêng: màu, hình hạt (lửa, giọt nước, lá, lông vũ, tinh thể, sao...), kiểu chuyển động, mảnh vỡ 3D, sét, khói, tia sáng, sóng âm, mặt đồng hồ, cầu vồng.
- Thân chiêu vẽ lại toàn bộ: cầu lửa thật sự là cụm lửa, đạn xuyên như mũi tên sáng, mưa đạn, đàn đạn tự tìm, tia laser xoắn ốc, tia rộng, cột trồi, mưa thiên thạch rơi đúng điểm sát thương, bẫy có cọc cảnh báo, vùng hồi máu, bão, lốc xoáy, hố đen, ngưng đọng thời gian, trọng lực nghiền, khiên cầu lục giác, tường đá trồi lên, lướt và dịch chuyển để lại vệt sáng, sinh vật Rồng / Phượng Hoàng có cánh, lưỡi hái tử thần quét vòng cung.
- Mọi chiêu giờ có thời gian vận ngắn để hiện bước tụ lực (đạn 6, tia 7, vùng 8, di chuyển 3, khiên 5 tick). Chỉnh bằng config mới `combat.castWindupScale` (0 = tung ngay như cũ). Chiêu cuối giữ thời gian tụ lực riêng.
- Nhân vật có động tác: tay đưa ra trước khi vận chiêu, giơ cao khi tụ chiêu cuối, đẩy mạnh khi bắn.
- Phân thân và Đạo Quân Ảo Ảnh hiện đúng hình nhân vật của người dùng.
- Rung camera nhẹ khi chiêu cuối nổ hoặc va chạm lớn ở gần.
- Gói mạng mới `SpellHitPacket`: gộp mọi kẻ bị trúng của một chiêu trong 1 tick thành 1 gói. `SpellFxPacket` thêm id người dùng và số tick tụ lực. Protocol mạng lên "5".
- Hiệu năng: cả khung hình chỉ 2 lần vẽ, tối đa 160 hiệu ứng cùng lúc, không vẽ hiệu ứng xa hơn 64 block, khôi phục trạng thái OpenGL cho Embeddium/Sodium/Oculus, xóa sạch khi thoát thế giới.
- Không cần cài thêm thư viện (GeckoLib, PlayerAnimator, Lodestone không dùng tới).
- `/ebg cast <chiêu> instant` giờ vẫn tụ lực để xem đủ 3 bước VFX (vẫn bỏ qua chi phí và hồi chiêu).
- Thêm chế độ demo tự chụp ảnh VFX cho nhà phát triển (chỉ bật bằng cờ JVM, xem README mục 8).

## Elemental Battlegrounds 0.5.0: Giai đoạn 4 (29/11/2026)
- Chế độ chiến đấu: phím Alt trái bật/tắt. Khi bật, phím 1 đến 5 tung 5 chiêu trong bộ chiêu thay vì đổi ô đồ. Client chặn gửi khi chiêu đang hồi hoặc ô trống, khóa 4 tick giữa 2 lần bấm, server vẫn kiểm tra lại tất cả.
- Nhảy kép khi đang chiến đấu: nhấn nhảy lần nữa trên không, tốn 20 Thể lực (chỉnh trong config `combat.doubleJumpStamina`).
- HUD chiến đấu: thanh 5 chiêu thay chỗ thanh công cụ khi đang chiến đấu, mỗi ô có biểu tượng nguyên tố, viền màu theo bậc (chiêu cuối viền vàng), lớp phủ hồi chiêu kèm số giây, ô đỏ khi thiếu mana hoặc thể lực. Thanh Mana và Thể lực luôn hiện khi đang chiến đấu.
- Bảng Nguyên Tố & Dung Hợp (phím K): cây 34 nguyên tố theo 5 bậc, nguyên tố đã có sáng màu, nguyên tố dung hợp được ngay nhấp nháy viền vàng. Nút Quay (Kim Cương), nút Dung Hợp, bấm chiêu bị khóa để mở bằng Mảnh Vỡ, tooltip đầy đủ thông số chiêu.
- Bộ chiêu: kéo chiêu vào 5 ô, kéo giữa các ô để đổi chỗ, chuột phải hoặc kéo ra ngoài để gỡ, Shift+click để lắp vào ô trống đầu tiên, hoặc di chuột lên chiêu rồi nhấn 1 đến 5.
- Server gửi kèm giá quay, dung hợp, mở chiêu, nhảy kép trong gói đồng bộ, nên bảng luôn hiện đúng giá server đang dùng.
- Lệnh `/ebg`: info, combat, unlockall, element, refill, give shards/diamonds, deck, cast (thêm `instant` để bỏ qua chi phí và tụ lực), scroll, reset. Có gợi ý tự động tên nguyên tố và mã chiêu.
- Config mới mục `combat`: `doubleJumpStamina`, `allowPlayerTestCommands` (cho người chơi thường dùng unlockall, element, refill để thử).
- Thêm tên tiếng Việt và tiếng Anh cho 6 kiểu chiêu và 21 hiệu ứng nguyên tố.
- Protocol mạng lên "4" (thêm thao tác nhảy kép vào gói tiến trình).

## Elemental Battlegrounds 0.4.0: Giai đoạn 3 (29/11/2026)
- 170 chiêu viết tay cho đủ 34 nguyên tố, chia thành 4 file dữ liệu: `StarterBasicElements` (35 chiêu), `FusionElements` (30), `RareElements` (35), `SuperiorElements` (70). Mỗi chiêu có tên tiếng Việt và tiếng Anh riêng. Bảng đầy đủ ở `SPELLS.md`.
- Sát thương tăng theo bậc hiếm: Khởi Đầu x1.0, Cơ Bản x1.1, Dung Hợp x1.25, Hiếm x1.4, Thượng Phẩm x1.6.
- 7 cơ chế chiêu cuối mới:
  - Ngưng Đọng Thời Gian (Time): đóng băng kẻ địch và đạn bay quanh người dùng, kẻ địch không thể tấn công, hết giờ thì nhận sát thương dồn.
  - Hố Đen (Space) và Hư Vô Nuốt Chửng (Void): hút quái, người chơi và vật phẩm rơi vào tâm, cuối cùng nổ sập.
  - Trọng Lực Nghiền Nát (Gravity): ghim kẻ địch xuống đất, gây sát thương liên tục, tạo hố.
  - Cuồng Long Xung Kích (Dragon) và Phượng Hoàng Giáng Thế (Phoenix): một sinh vật khổng lồ lao xuyên địa hình và mọi kẻ địch; Phượng Hoàng hồi máu cho người dùng mỗi lần trúng.
  - Đạo Quân Ảo Ảnh (Illusion): 4 phân thân ảo (chỉ 1 thực thể) dụ quái, người dùng tàng hình, hết giờ các phân thân phát nổ.
  - Tử Thần Gặt Hái (Reaper): lưỡi hái quét hình nón phía trước, kết liễu mục tiêu dưới 15% máu (trừ boss), hút máu.
  - Mưa Ánh Sáng (Light, Angel): cột sáng giáng xuống kẻ địch và hồi máu đồng minh trong vùng.
- Kẻ đang bị choáng hoặc ngưng đọng thời gian không thể gây sát thương trực tiếp (chặn cả đòn đánh của quái).
- Bộ chiêu tự sinh của Giai đoạn 2 vẫn giữ làm dự phòng nhưng không còn được dùng, vì cả 170 ô đã có chiêu viết tay.

## Elemental Battlegrounds 0.3.0: Giai đoạn 2 (29/11/2026)
- Thêm `SpellShape`: 21 biến thể chia cho 6 nguyên mẫu chiêu thức (đạn, đạn xuyên, mưa đạn, đạn tự tìm mục tiêu, tia laser, tia rộng, sóng chấn động, cột trồi, mưa thiên thạch, bẫy, lướt, dịch chuyển, nhảy dậm, bay lượn, khiên cầu, tường, vùng hồi máu, phân thân, cùng 3 kiểu chiêu cuối NOVA, TEMPEST, VORTEX).
- `Spell` có thêm tham số: hình dạng, hiệu ứng nguyên tố, tốc độ, đẩy lùi, thời gian hiệu ứng, xuyên thấu, số mục tiêu tối đa (trần 20), hồi máu, có biến đổi địa hình hay không.
- Bộ chiêu tự sinh (`GeneratedSpellKits`) cho mọi nguyên tố chưa có chiêu viết tay, nên cả 170 ô chiêu đều dùng được ngay.
- Pipeline tung chiêu `SpellCaster` ở server: kiểm tra chế độ chiến đấu, hồi chiêu, mana, stamina, rồi tụ lực cho chiêu cuối (bị ngắt khi choáng hoặc chết).
- 6 archetype chạy 100% ở server, va chạm bằng Raycast và AABB, luôn giới hạn số mục tiêu gần nhất.
- 4 thực thể phép: đạn, tia, vùng, kiến tạo. Không lưu xuống đĩa, có culling box đúng kích thước. Mưa đạn chỉ là 1 thực thể, mưa thiên thạch tính bằng toán học.
- Hạt hiệu ứng phía client: bảng sin/cos tính sẵn, tối đa 60 hạt mỗi tick, không vẽ khi xa hơn 48 block, xóa khi thoát thế giới.
- Hàng đợi block theo lô (flag 2, 96 block mỗi tick) và tự khôi phục địa hình bằng SavedData, kể cả sau khi khởi động lại server. Không đè lên công trình người chơi xây sau đó.
- Khiên hấp thụ sát thương và phản 30% đòn, miễn sát thương rơi sau chiêu di chuyển, cú dậm khi tiếp đất.
- Gói tin mới `CastSpellPacket` và `SpellCooldownPacket`, protocol lên "3".
- Config mới mục `terrain` (bật/tắt địa hình, tốc độ xử lý, thời gian khôi phục).
- Build thành công với Forge 47.2.0, chưa chạy thử trong game.

## Elemental Battlegrounds 0.2.0: gộp mod 4 trượng (29/11/2026)
- Đưa 4 trượng của ElementalMine 1.1.0 (Lửa, Băng, Sét, Đất) vào mod Elemental Battlegrounds.
- Thêm bảng chọn nguyên tố, HUD mana và HUD kỹ năng, phím R (thi triển), G (bảng chọn), V (đổi nguyên tố), H (ẩn/hiện HUD).
- Hồi chiêu của trượng lưu chung trong capability tiến trình.
- GeckoLib, PlayerAnimator, Lodestone tạm thành thư viện tùy chọn cho tới Giai đoạn 5.
- Bản đầu tiên của Elemental Battlegrounds build được thành file jar.

## Elemental Battlegrounds 0.1.0: Giai đoạn 1 (29/11/2026)
- Cấu hình build Forge 1.20.1 với GeckoLib 4, PlayerAnimator, Lodestone.
- `ElementalBGRegistries` gom mọi đăng ký: Mảnh Vỡ, Kim Cương, Cuộn Phép, 4 hiệu ứng khống chế, âm thanh, hạt, tab sáng tạo.
- 34 nguyên tố với màu riêng, 5 bậc hiếm và công thức dung hợp.
- `IElementalBGHooks` cùng bản mặc định dùng Mana/Stamina nội bộ.
- `ElementalBGNetwork` với 5 gói tin gọn nhẹ.
- `ElementalProgressionCapability`: nguyên tố, chiêu đã mở, bộ chiêu 5 ô, ví, Mana/Stamina, hồi chiêu; quay nguyên tố, mở chiêu, dung hợp đều do server kiểm tra.
- Quái và boss rơi Mảnh Vỡ, Kim Cương; nhận nguyên tố khởi đầu ngẫu nhiên khi vào thế giới lần đầu.
- Script Python (Pillow) tạo 44 texture, file ngôn ngữ tiếng Việt và tiếng Anh.

## ElementalMine 1.1.0
- Phím R thi triển phép của nguyên tố đang chọn (cần cầm một cây trượng bất kỳ).
- Bảng chọn nguyên tố: giữ G rồi rê chuột và thả, hoặc bấm chuột hay phím 1 đến 4.
- Phím V đổi nhanh sang nguyên tố kế tiếp.
- Phím H bật/tắt bảng thông tin kỹ năng (phép đang chọn, mana, hồi chiêu, phím).

## ElementalMine 1.0
- 4 cây trượng nguyên tố, chuột phải để thi triển: Lửa (Hỏa Long Tức), Băng (Băng Trận), Sét (Lôi Xích), Đất (Địa Chấn).
- Mana 100, hồi 5 mỗi giây, lưu bằng Forge Capability.
- Công thức chế tạo trượng: nguyên liệu nguyên tố, kim cương, que xếp dọc.
- Logic phép chạy ở server bằng AABB/raycast, giới hạn mục tiêu, mỗi lần thi triển gửi 1 gói VFX.
