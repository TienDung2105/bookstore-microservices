-- Dữ liệu mẫu cho bản demo (chỉ nạp khi chạy với profile "demo").
INSERT INTO categories (name, slug, description)
VALUES
    ('Văn học', 'van-hoc', 'Sách văn học Việt Nam và thế giới'),
    ('Thiếu nhi', 'thieu-nhi', 'Sách dành cho thiếu nhi'),
    ('Kỹ năng', 'ky-nang', 'Sách kỹ năng và phát triển bản thân'),
    ('Tâm lý học', 'tam-ly-hoc', 'Sách tâm lý học ứng dụng'),
    ('Lịch sử', 'lich-su', 'Sách lịch sử và khảo cứu')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO collections (name, slug, description)
VALUES
    ('Sách nổi bật', 'sach-noi-bat', 'Một số đầu sách tiêu biểu'),
    ('Bán chạy', 'ban-chay', 'Những cuốn sách được độc giả yêu thích nhất'),
    ('Gợi ý cho bạn đọc trẻ', 'goi-y-ban-doc-tre', 'Sách phù hợp với bạn đọc trẻ')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO books (isbn, title, author, publisher, published_year, description, price, list_price, pages, dimensions,
                   initial_stock, age_group, status, category_id)
SELECT v.isbn, v.title, v.author, v.publisher, v.published_year, v.description, v.price, v.list_price, v.pages,
       v.dimensions, v.initial_stock, v.age_group, 'ACTIVE', c.id
FROM (VALUES
    ('9786042399991', 'Dế Mèn phiêu lưu ký', 'Tô Hoài', 'NXB Kim Đồng', 1941, 'Tác phẩm văn học thiếu nhi kinh điển của Việt Nam.', 65000, 75000, 144, '13 x 20.5 cm', 25, '6-12', 'thieu-nhi'),
    ('9786042399992', 'Cho tôi xin một vé đi tuổi thơ', 'Nguyễn Nhật Ánh', 'NXB Trẻ', 2008, 'Tác phẩm về tuổi thơ và tình bạn.', 90000, 100000, 220, '13 x 20 cm', 18, '12+', 'van-hoc'),
    ('9786042399993', 'Rừng Na Uy', 'Haruki Murakami', 'Nhã Nam', 2018, 'Tiểu thuyết về tuổi trẻ, tình yêu và mất mát.', 152000, 190000, 560, '14 x 20.5 cm', 12, '18+', 'van-hoc'),
    ('9786042399994', 'Nhà giả kim', 'Paulo Coelho', 'Nhã Nam', 2020, 'Hành trình theo đuổi giấc mơ của chàng chăn cừu Santiago.', 63200, 79000, 228, '13 x 20.5 cm', 40, '12+', 'van-hoc'),
    ('9786042399995', 'Hoàng tử bé', 'Antoine de Saint-Exupéry', 'Nhã Nam', 2019, 'Câu chuyện triết lý dịu dàng dành cho mọi lứa tuổi.', 60000, 75000, 104, '15 x 20 cm', 0, '8+', 'thieu-nhi'),
    ('9786042399996', 'Tư duy nhanh và chậm', 'Daniel Kahneman', 'NXB Thế Giới', 2021, 'Hai hệ thống tư duy chi phối cách chúng ta ra quyết định.', 199000, 249000, 612, '16 x 24 cm', 9, '18+', 'tam-ly-hoc'),
    ('9786042399997', 'Sapiens: Lược sử loài người', 'Yuval Noah Harari', 'NXB Tri Thức', 2020, 'Lịch sử tiến hóa của loài người từ thời đồ đá.', 239000, 299000, 554, '16 x 24 cm', 15, '16+', 'lich-su'),
    ('9786042399998', 'Đắc nhân tâm', 'Dale Carnegie', 'NXB Tổng hợp TP.HCM', 2016, 'Nghệ thuật thu phục lòng người.', 76000, 86000, 320, '14.5 x 20.5 cm', 60, '16+', 'ky-nang'),
    ('9786042399999', 'Mắt biếc', 'Nguyễn Nhật Ánh', 'NXB Trẻ', 2019, 'Mối tình đơn phương của Ngạn dành cho Hà Lan.', 99000, 110000, 300, '13 x 20 cm', 3, '12+', 'van-hoc'),
    ('9786042399990', 'Kafka bên bờ biển', 'Haruki Murakami', 'Nhã Nam', 2021, 'Hai hành trình song song đầy ẩn dụ.', 172000, 215000, 616, '14 x 20.5 cm', 7, '18+', 'van-hoc')
) AS v(isbn, title, author, publisher, published_year, description, price, list_price, pages, dimensions, initial_stock, age_group, category_slug)
JOIN categories c ON c.slug = v.category_slug
ON CONFLICT (isbn) DO NOTHING;

INSERT INTO book_collections (book_id, collection_id)
SELECT b.id, c.id
FROM books b
JOIN collections c ON (c.slug = 'sach-noi-bat' AND b.isbn IN ('9786042399993', '9786042399994', '9786042399997', '9786042399996'))
                  OR (c.slug = 'ban-chay' AND b.isbn IN ('9786042399998', '9786042399992', '9786042399999', '9786042399994'))
                  OR (c.slug = 'goi-y-ban-doc-tre' AND b.isbn IN ('9786042399991', '9786042399995'))
ON CONFLICT DO NOTHING;

-- Ảnh bìa và giới thiệu chi tiết (cập nhật cả cơ sở dữ liệu đã nạp dữ liệu mẫu trước đó).
UPDATE books b SET image_url = v.image_url, description = v.description
FROM (VALUES
    ('9786042399991', 'https://salt.tikicdn.com/cache/750x750/ts/product/70/4a/98/90a8e9f3276ab4b84165e9fc12d9a0a1.jpg',
     E'Chú Dế Mèn cường tráng nhưng kiêu căng, vì một trò nghịch dại mà gây ra cái chết của Dế Choắt – bài học đầu đời khiến chú day dứt mãi. Từ đó Dế Mèn rời hang, cùng người bạn Dế Trũi bước vào cuộc phiêu lưu qua đồng cỏ, ao hồ và những vùng đất lạ.\n\nTrên đường đi, Dế Mèn gặp đủ loại cư dân của thế giới loài vật: kẻ hiền lành, kẻ gian xảo, có lúc sa cơ, có lúc làm nên chuyện lớn. Mỗi chặng đường là một lần trưởng thành, để rồi chú hiểu ra giá trị của tình bạn, lòng dũng cảm và khát vọng sống hòa thuận giữa muôn loài.\n\nẤn bản minh họa màu, phù hợp cho thiếu nhi đọc cùng cha mẹ.'),
    ('9786042399992', 'https://salt.tikicdn.com/cache/750x750/ts/product/f2/4f/f3/3f2dc3abde375add53c4119d6e56cf0a.jpg',
     E'Người kể chuyện là một người đàn ông trưởng thành, nhìn lại năm tám tuổi của mình cùng đám bạn Hải cò, Tũn, con Tí sún. Họ từng lập ra những trò chơi kỳ quặc, từng đặt lại tên cho mọi thứ trên đời, từng tin rằng người lớn chẳng hiểu gì cả.\n\nBằng giọng văn hóm hỉnh xen lẫn hoài niệm, Nguyễn Nhật Ánh đặt cạnh nhau thế giới trẻ thơ và thế giới người lớn, để người đọc vừa bật cười vừa chợt chạnh lòng khi nhận ra mình đã đánh mất điều gì trên đường lớn lên.\n\nTác phẩm đoạt Giải thưởng Văn học ASEAN năm 2010.'),
    ('9786042399993', 'https://salt.tikicdn.com/cache/750x750/ts/product/07/47/18/c2b4715eb2e56d0e33f4b6788532b182.jpg',
     E'Ở tuổi ba mươi bảy, nghe lại một bản nhạc cũ của The Beatles, Watanabe Toru bị kéo về những năm sinh viên ở Tokyo cuối thập niên 1960. Đó là quãng đời anh gắn bó với Naoko – người con gái mang vết thương từ cái chết của bạn trai cũ – và gặp Midori, cô bạn cùng lớp sôi nổi, thẳng thắn.\n\nGiữa hai người phụ nữ là hai lối sống: một bên níu giữ quá khứ, một bên hướng về hiện tại. Murakami kể câu chuyện tình tay ba bằng giọng văn trầm lặng, giàu cảm xúc, chạm tới nỗi cô đơn, mất mát và hành trình trưởng thành của tuổi trẻ.\n\nSách có một số nội dung dành cho bạn đọc trưởng thành.'),
    ('9786042399994', 'https://salt.tikicdn.com/cache/750x750/ts/product/47/99/5f/0bc665fbd22feb8dc7c63dc84f146abb.jpg',
     E'Santiago, chàng chăn cừu người Andalusia, nhiều lần mơ thấy một kho báu nằm dưới chân Kim Tự Tháp Ai Cập. Nghe theo lời khuyên của một ông vua già bí ẩn, cậu bán đàn cừu, băng qua eo biển, rồi vượt sa mạc Sahara để đi tìm giấc mơ của mình.\n\nTrên hành trình ấy, Santiago gặp người bán pha lê, người Anh say mê giả kim thuật, cô gái Fatima ở ốc đảo và cuối cùng là nhà giả kim. Mỗi cuộc gặp dạy cậu cách đọc những dấu hiệu của cuộc đời và lắng nghe trái tim mình.\n\nMột ngụ ngôn ngắn gọn, dễ đọc về việc dám theo đuổi "vận mệnh" của bản thân.'),
    ('9786042399995', 'https://salt.tikicdn.com/cache/750x750/ts/product/58/66/f4/2ba3d4ed823fcd44af6dbd8925639986.jpg',
     E'Một phi công gặp nạn giữa sa mạc Sahara và bất ngờ gặp một cậu bé tóc vàng đến từ tiểu tinh cầu B612. Cậu kể về bông hồng kiêu kỳ mà cậu chăm sóc, về những hành tinh đã ghé qua với nhà vua, kẻ khoác lác, người nghiện rượu, nhà kinh doanh…\n\nQua cuộc trò chuyện với con cáo, Hoàng tử bé hiểu thế nào là "cảm hóa" và vì sao điều quan trọng thì mắt thường không nhìn thấy được. Câu chuyện giản dị nhưng gợi nhiều suy ngẫm về tình yêu, trách nhiệm và cách người lớn nhìn thế giới.\n\nẤn bản có tranh minh họa màu của chính tác giả.'),
    ('9786042399996', 'https://salt.tikicdn.com/cache/750x750/ts/product/96/7b/e1/2b0d1c8e1de52b36f28c3e6b1db51372.jpg',
     E'Nhà tâm lý học đoạt giải Nobel Kinh tế Daniel Kahneman mô tả tâm trí con người vận hành bằng hai hệ thống: Hệ thống 1 nhanh, trực giác, tự động; Hệ thống 2 chậm, tốn công sức và lý trí hơn. Phần lớn quyết định hằng ngày của chúng ta do Hệ thống 1 đưa ra – và đó cũng là nguồn gốc của nhiều sai lầm.\n\nCuốn sách lần lượt phân tích các thiên kiến nhận thức như hiệu ứng mỏ neo, sự tự tin thái quá, né tránh thua lỗ hay cách cùng một vấn đề được trình bày khác nhau dẫn tới lựa chọn khác nhau, kèm nhiều thí nghiệm để người đọc tự kiểm chứng.\n\nHữu ích cho bất kỳ ai muốn hiểu và cải thiện cách mình phán đoán, đầu tư hay ra quyết định.'),
    ('9786042399997', 'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/54/44/ec/20755ddad37cc1e7477f9a98aed12c77.jpg',
     E'Khoảng 70.000 năm trước, Homo sapiens chỉ là một loài vượn người bình thường ở châu Phi. Yuval Noah Harari kể lại cách loài người vươn lên thống trị Trái Đất qua ba cuộc cách mạng lớn: Cách mạng Nhận thức, Cách mạng Nông nghiệp và Cách mạng Khoa học.\n\nTác giả cho rằng khả năng cùng tin vào những "câu chuyện hư cấu" như tiền tệ, tôn giáo, quốc gia hay công ty chính là thứ giúp hàng triệu người xa lạ hợp tác với nhau. Cuốn sách cũng đặt ra những câu hỏi khó: con người có hạnh phúc hơn theo thời gian không, và chúng ta sẽ đi về đâu khi công nghệ sinh học phát triển.\n\nViết mạch lạc, nhiều góc nhìn mới, phù hợp với bạn đọc yêu lịch sử và khoa học.'),
    ('9786042399998', 'https://salt.tikicdn.com/cache/750x750/ts/product/06/01/f0/fbb01cddafdf4d4c4b5c29da465e7496.jpg',
     E'Xuất bản lần đầu năm 1936, cuốn sách của Dale Carnegie tổng hợp những nguyên tắc ứng xử giúp tạo thiện cảm, gây ảnh hưởng và giải quyết bất đồng mà không làm tổn thương người khác.\n\nNội dung được chia thành các nhóm: kỹ năng căn bản khi đối nhân xử thế, cách khiến người khác quý mến mình, cách thuyết phục người khác nghĩ theo mình và cách thay đổi người khác mà không gây oán giận. Mỗi nguyên tắc đều đi kèm câu chuyện minh họa cụ thể, dễ áp dụng trong học tập, công việc và gia đình.\n\nMột trong những cuốn sách kỹ năng giao tiếp được đọc nhiều nhất tại Việt Nam.'),
    ('9786042399999', 'https://salt.tikicdn.com/cache/750x750/ts/product/09/07/a5/cd8aefde6770aae9613670ceda5bef8b.jpg',
     E'Ngạn lớn lên ở làng Đo Đo yên bình và yêu Hà Lan – cô bạn có đôi mắt biếc – từ những ngày còn đi học chung. Khi Hà Lan lên thành phố, cuộc sống mới cuốn cô đi xa dần khỏi làng quê và khỏi tình cảm lặng lẽ của Ngạn.\n\nNhiều năm sau, Ngạn vẫn ở bên, vẫn chăm sóc cho Hà Lan và cả con gái cô là bé Trà Long. Câu chuyện về một mối tình đơn phương bền bỉ, về sự đổi thay của con người khi rời xa quê hương, được kể bằng giọng văn trong trẻo và buồn man mác.\n\nTác phẩm đã được chuyển thể thành phim điện ảnh năm 2019.'),
    ('9786042399990', 'https://salt.tikicdn.com/cache/750x750/ts/product/36/c9/3c/13538f3424087d76e604699f6b8c127a.jpg',
     E'Vào sinh nhật mười lăm tuổi, Kafka Tamura bỏ nhà ra đi để trốn khỏi một lời nguyền mà người cha đã gieo lên cậu, và tìm đến một thư viện tư nhân yên tĩnh ở Takamatsu. Song song đó, ông lão Nakata – người mất khả năng đọc chữ sau một tai nạn thời thơ ấu nhưng lại nói chuyện được với mèo – cũng bắt đầu một chuyến đi kỳ lạ.\n\nHai hành trình tưởng như không liên quan dần đan vào nhau qua những sự kiện siêu thực: cá rơi từ trên trời, một lối vào thế giới khác, những ký ức bị chôn giấu. Murakami để lại nhiều khoảng trống cho người đọc tự giải mã về số phận, ký ức và bản ngã.\n\nSách có một số nội dung dành cho bạn đọc trưởng thành.')
) AS v(isbn, image_url, description)
WHERE b.isbn = v.isbn;


-- Bổ sung 30 đầu sách và 3 thể loại để danh mục đa dạng hơn.
INSERT INTO categories (name, slug, description)
VALUES
    ('Kinh tế', 'kinh-te', 'Sách kinh tế, tài chính và quản trị'),
    ('Khoa học', 'khoa-hoc', 'Sách khoa học phổ thông'),
    ('Truyện tranh', 'truyen-tranh', 'Truyện tranh, manga')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO books (isbn, title, author, publisher, published_year, price, list_price, pages, dimensions, initial_stock,
                   age_group, status, category_id, image_url, description)
SELECT v.isbn, v.title, v.author, v.publisher, v.published_year, v.price, v.list_price, v.pages, v.dimensions,
       v.initial_stock, v.age_group, 'ACTIVE', c.id, v.image_url, v.description
FROM (VALUES
    ('9786042400001', 'Tôi thấy hoa vàng trên cỏ xanh', 'Nguyễn Nhật Ánh', 'NXB Trẻ', 2010, 110000, 125000, 378, '13 x 20 cm', 34, '12+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/81/9f/74/5f64c3144d59ac007b344589f12cfc8e.jpg',
     E'Mùa hè ở một làng quê nghèo miền Trung những năm 1980, hai anh em Thiều và Tường lớn lên giữa đồng lúa, ao cá và những trò nghịch ngợm. Thiều mới mười hai tuổi đã biết ghen tị, biết hối hận và lần đầu rung động trước cô bạn Mận.\n\nCâu chuyện xoay quanh tình anh em, tình làng xóm và những bài học về lòng tốt, kể bằng giọng văn trong trẻo mà day dứt. Tác phẩm từng được chuyển thể thành phim năm 2015.'),
    ('9786042400002', 'Số đỏ', 'Vũ Trọng Phụng', 'NXB Văn học', 2018, 52000, 60000, 248, '13 x 20.5 cm', 22, '16+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/6a/14/f8/efe8171950a0fbe2c5a1b5f4d6ff8744.jpg',
     E'Xuân Tóc Đỏ, một gã nhặt bóng quần vợt vô học, nhờ may mắn và mánh khóe mà leo lên tận đỉnh của xã hội thượng lưu Hà Nội thời "Âu hóa" những năm 1930: từ người bán thuốc, nhà cải cách y phục đến "anh hùng cứu quốc".\n\nBằng giọng trào phúng sắc sảo, Vũ Trọng Phụng phơi bày sự lố lăng, giả dối của tầng lớp tư sản thành thị. Đây là một trong những tiểu thuyết châm biếm xuất sắc nhất của văn học Việt Nam hiện đại.'),
    ('9786042400003', 'Chiến binh cầu vồng', 'Andrea Hirata', 'Nhã Nam', 2020, 109000, 129000, 452, '14 x 20.5 cm', 16, '12+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/95/47/b6/cf28d755b06ae15a044d703a47e5cef5.jpg',
     E'Trên đảo Belitong của Indonesia, ngôi trường làng Muhammadiyah chỉ có đúng mười học sinh nghèo và hai thầy cô tận tụy. Mười đứa trẻ tự gọi mình là "Chiến binh cầu vồng" và cùng nhau vượt qua nghèo khó, thiên tai và cả nguy cơ trường bị đóng cửa.\n\nDựa trên tuổi thơ thật của tác giả, cuốn sách ca ngợi sức mạnh của giáo dục, tình bạn và những người thầy dám hy sinh vì học trò.'),
    ('9786042400004', 'Ông già và biển cả', 'Ernest Hemingway', 'NXB Văn học', 2022, 45000, 55000, 128, '13 x 20.5 cm', 27, '12+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/76/de/6b/86102755f1f4c7f759a108892ab7109c.jpg',
     E'Lão ngư phủ Santiago đã tám mươi tư ngày ra khơi mà không bắt được con cá nào. Ngày thứ tám mươi lăm, một mình trên chiếc thuyền nhỏ, lão móc được con cá kiếm khổng lồ và bắt đầu cuộc vật lộn kéo dài ba ngày đêm giữa biển.\n\nTruyện vừa ngắn gọn, vừa giàu ý nghĩa biểu tượng về ý chí và phẩm giá con người trước nghịch cảnh – tác phẩm góp phần đưa Hemingway đến giải Nobel Văn học năm 1954.'),
    ('9786042400005', 'Trăm năm cô đơn', 'Gabriel García Márquez', 'Nhã Nam', 2021, 184000, 230000, 522, '15.5 x 24 cm', 8, '18+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/e6/95/e7/276c30977c682d31dbd32a554b3f2858.jpg',
     E'Bảy thế hệ nhà Buendía sinh ra, yêu thương, chiến đấu và lụi tàn ở thị trấn Macondo – nơi chuyện kỳ ảo như mưa hoa vàng hay người bay lên trời được kể bình thản như chuyện thường ngày.\n\nKiệt tác của chủ nghĩa hiện thực huyền ảo khắc họa vòng lặp của lịch sử, quyền lực và nỗi cô đơn trong mỗi con người, đồng thời là ẩn dụ về lịch sử châu Mỹ Latinh.'),
    ('9786042400006', 'Totto-chan bên cửa sổ', 'Kuroyanagi Tetsuko', 'Nhã Nam', 2019, 79200, 99000, 348, '13 x 20.5 cm', 30, '8+', 'thieu-nhi',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/44/a9/b6/d0338c88f2001ed1ebcc71cc02eb20fd.jpg',
     E'Bị đuổi khỏi trường cũ vì quá hiếu động, cô bé Totto-chan được chuyển đến trường Tomoe, nơi lớp học là những toa tàu cũ và thầy hiệu trưởng Kobayashi luôn kiên nhẫn lắng nghe từng học trò.\n\nNhững mẩu chuyện nhỏ hồn nhiên cho thấy một nền giáo dục tôn trọng cá tính trẻ em – cuốn sách được nhiều thế hệ phụ huynh và giáo viên yêu thích.'),
    ('9786042400007', 'Harry Potter và Hòn đá Phù thủy', 'J.K. Rowling', 'NXB Trẻ', 2022, 150000, 175000, 366, '14 x 20.5 cm', 21, '10+', 'thieu-nhi',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/cb/ea/f1/54614e3e1c9d5de1e7cd6b1be97bbbb4.jpg',
     E'Vào sinh nhật mười một tuổi, cậu bé mồ côi Harry Potter nhận được thư mời nhập học Trường Phù thủy và Pháp sư Hogwarts, và biết rằng mình là một phù thủy nổi tiếng từ khi còn nằm nôi.\n\nỞ Hogwarts, Harry kết bạn với Ron và Hermione, chơi Quidditch và dần khám phá bí mật về Hòn đá Phù thủy được cất giấu trong trường. Tập mở đầu của bộ truyện giả tưởng nổi tiếng nhất thế giới.'),
    ('9786042400008', 'Không gia đình', 'Hector Malot', 'NXB Văn học', 2021, 118000, 138000, 628, '14.5 x 20.5 cm', 11, '10+', 'thieu-nhi',
     'https://salt.tikicdn.com/cache/750x750/ts/product/89/f3/95/5b82db26df0fc84873a5466241588ed6.jpg',
     E'Rémi là đứa trẻ bị bỏ rơi, được một gia đình nông dân nuôi dưỡng rồi bị bán cho cụ Vitalis – một nghệ sĩ hát rong. Cùng chú chó Capi và đoàn thú biểu diễn, Rémi rong ruổi khắp nước Pháp, trải qua đói rét, mất mát và cả những tình thân mới.\n\nHành trình gian khổ dạy cậu lòng tự trọng, sự lao động và niềm tin vào con người, cho đến ngày tìm lại được gia đình thật của mình.'),
    ('9786042400009', 'Pippi Tất Dài', 'Astrid Lindgren', 'Nhã Nam', 2022, 68000, 80000, 212, '13 x 20.5 cm', 0, '6+', 'thieu-nhi',
     'https://salt.tikicdn.com/cache/750x750/ts/product/13/d1/7b/828652954ee632a3e3355483c787945c.jpg',
     E'Pippi chín tuổi, tóc đỏ tết hai bím chĩa ngang, sống một mình trong biệt thự Bát Nháo cùng một con ngựa và một chú khỉ. Cô bé khỏe nhất thế giới này chẳng sợ ai, không chịu đi học và luôn nghĩ ra những trò quậy phá khiến người lớn đau đầu.\n\nTác phẩm thiếu nhi kinh điển của Thụy Điển đề cao trí tưởng tượng, lòng tốt và sự tự do của trẻ em.'),
    ('9786042400010', 'Thay đổi tí hon, hiệu quả bất ngờ (Atomic Habits)', 'James Clear', 'NXB Thế Giới', 2023, 149000, 189000, 320, '14.5 x 20.5 cm', 45, '16+', 'ky-nang',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/10/01/7a/d7d57affcfba13e7f75d74d1e858e41e.jpg',
     E'James Clear cho rằng kết quả lớn không đến từ những thay đổi lớn mà từ việc cải thiện 1% mỗi ngày. Cuốn sách trình bày bốn quy luật để xây dựng thói quen tốt: làm cho nó rõ ràng, hấp dẫn, dễ dàng và thỏa mãn – và đảo ngược chúng để bỏ thói quen xấu.\n\nNhiều ví dụ thực tế từ thể thao, kinh doanh đến đời sống, kèm các kỹ thuật cụ thể như "xếp chồng thói quen" hay "quy tắc hai phút".'),
    ('9786042400011', '7 thói quen hiệu quả', 'Stephen R. Covey', 'NXB Tổng hợp TP.HCM', 2020, 168000, 198000, 476, '15.5 x 24 cm', 14, '16+', 'ky-nang',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/06/6b/5d/f61341e6bf1d194850402fce1f92edc1.jpg',
     E'Stephen Covey đề xuất bảy thói quen giúp một người đi từ phụ thuộc đến độc lập rồi tương hỗ: chủ động, bắt đầu với đích đến trong đầu, ưu tiên điều quan trọng, tư duy cùng thắng, lắng nghe để thấu hiểu, hợp lực và không ngừng "mài giũa cưa".\n\nCuốn sách thiên về xây dựng nguyên tắc sống và tính cách hơn là mẹo vặt, phù hợp cho cả học sinh, sinh viên và người đi làm.'),
    ('9786042400012', 'Tuổi trẻ đáng giá bao nhiêu', 'Rosie Nguyễn', 'Nhã Nam', 2018, 72000, 90000, 288, '13 x 20.5 cm', 38, '16+', 'ky-nang',
     'https://salt.tikicdn.com/cache/750x750/ts/product/97/72/1d/1f04a1ee80bd5eb2effd1dbfeb2ae109.jpg',
     E'Từ trải nghiệm của chính mình, Rosie Nguyễn chia sẻ với người trẻ về việc đọc sách, học tập, đi du lịch, làm việc và sống tử tế. Tác giả khuyến khích bạn đọc dám thử, dám sai và dùng tuổi trẻ để khám phá bản thân.\n\nVăn phong gần gũi như một cuộc trò chuyện, phù hợp với học sinh cuối cấp và sinh viên đang loay hoay định hướng.'),
    ('9786042400013', 'Đi tìm lẽ sống', 'Viktor E. Frankl', 'NXB Tổng hợp TP.HCM', 2022, 70000, 88000, 224, '13 x 20.5 cm', 26, '16+', 'tam-ly-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/a6/d3/d7/a392a68fe6b3eda004259bc9022c8a1e.jpg',
     E'Bác sĩ tâm thần Viktor Frankl kể lại những năm tháng sống sót trong các trại tập trung của Đức Quốc xã, và nhận ra người ta có thể chịu đựng gần như mọi thứ nếu còn tìm thấy ý nghĩa cho sự sống của mình.\n\nPhần thứ hai giới thiệu liệu pháp ý nghĩa (logotherapy) do ông phát triển. Một cuốn sách mỏng nhưng có sức nâng đỡ tinh thần rất lớn.'),
    ('9786042400014', 'Trí tuệ xúc cảm', 'Daniel Goleman', 'NXB Lao động', 2022, 175000, 215000, 568, '15.5 x 24 cm', 9, '16+', 'tam-ly-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/7f/93/03/08a0bfc6d66b8dc8d30e0a0c1be747ef.png',
     E'Vì sao người có chỉ số IQ cao chưa chắc đã thành công? Daniel Goleman cho rằng khả năng nhận biết, kiểm soát cảm xúc và thấu hiểu người khác – trí tuệ cảm xúc – quan trọng không kém trí thông minh.\n\nCuốn sách tổng hợp nghiên cứu về não bộ và tâm lý học, đồng thời gợi ý cách rèn luyện trí tuệ cảm xúc trong gia đình, trường học và nơi làm việc.'),
    ('9786042400015', 'Phi lý trí', 'Dan Ariely', 'NXB Lao động', 2021, 159000, 199000, 416, '14.5 x 20.5 cm', 17, '16+', 'tam-ly-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/f8/46/38/3f8ed61b302c5c11a2ec40a9bf13db87.jpg',
     E'Chúng ta tin rằng mình ra quyết định một cách hợp lý, nhưng Dan Ariely chứng minh điều ngược lại: con người phi lý một cách có hệ thống và có thể dự đoán được – từ việc bị đồ "miễn phí" dẫn dắt đến việc đánh giá đồ của mình cao hơn thực tế.\n\nQua hàng loạt thí nghiệm thú vị, cuốn sách giúp người đọc nhận ra những cái bẫy tâm lý trong mua sắm, công việc và các mối quan hệ.'),
    ('9786042400016', 'Dám bị ghét', 'Kishimi Ichiro, Koga Fumitake', 'NXB Lao động', 2020, 79200, 99000, 336, '14 x 20.5 cm', 52, '16+', 'tam-ly-hoc',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/55/00/f0/c7f56cd8e154a62ef6d0cc2abbfa4dcb.jpg',
     E'Cuốn sách được viết dưới dạng cuộc đối thoại giữa một chàng thanh niên đầy hoài nghi và một triết gia, xoay quanh tâm lý học Adler. Theo đó, mọi phiền não đều bắt nguồn từ các mối quan hệ, và con người có thể tự do lựa chọn cách sống nếu thôi tìm kiếm sự công nhận của người khác.\n\nHình thức đối thoại dễ theo dõi, phù hợp với những ai muốn sống tự tin và nhẹ nhõm hơn.'),
    ('9786042400017', 'Súng, vi trùng và thép', 'Jared Diamond', 'NXB Thế Giới', 2020, 189000, 239000, 644, '16 x 24 cm', 6, '16+', 'lich-su',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/9c/95/7f/a71f7924d478f23707d00e137bd59af8.jpg',
     E'Vì sao chính người châu Âu đi chinh phục châu Mỹ, châu Phi mà không phải điều ngược lại? Jared Diamond lý giải sự chênh lệch giữa các nền văn minh bằng địa lý, khí hậu, cây trồng, vật nuôi và dịch bệnh thay vì sự khác biệt về chủng tộc.\n\nTác phẩm đoạt giải Pulitzer, kết hợp sinh học, khảo cổ học và lịch sử thành một bức tranh rộng lớn về 13.000 năm của loài người.'),
    ('9786042400018', 'Việt Nam sử lược', 'Trần Trọng Kim', 'NXB Văn học', 2021, 210000, 250000, 620, '16 x 24 cm', 10, '16+', 'lich-su',
     'https://salt.tikicdn.com/cache/750x750/ts/product/96/b6/f9/bec5a94d2ce1113125dcd85714be6b61.jpg',
     E'Ra đời năm 1920, đây là một trong những bộ thông sử Việt Nam đầu tiên viết bằng chữ quốc ngữ, trình bày lịch sử dân tộc từ thời Hồng Bàng đến thời Pháp thuộc.\n\nVăn phong giản dị, hệ thống rõ ràng theo từng triều đại, cuốn sách vẫn là tài liệu tham khảo quen thuộc với người muốn tìm hiểu lịch sử nước nhà.'),
    ('9786042400019', 'Homo Deus: Lược sử tương lai', 'Yuval Noah Harari', 'NXB Thế Giới', 2021, 199000, 249000, 520, '16 x 24 cm', 13, '16+', 'lich-su',
     'https://salt.tikicdn.com/cache/750x750/ts/product/f6/c4/c1/37cc7da534a3a25e39e4b5e32bf5f6ba.jpg',
     E'Sau khi phần lớn đã chế ngự được nạn đói, dịch bệnh và chiến tranh, loài người sẽ theo đuổi điều gì tiếp theo? Harari dự đoán những tham vọng mới: sự bất tử, hạnh phúc trường cửu và quyền năng như thần thánh.\n\nTiếp nối Sapiens, cuốn sách bàn về tương lai của chủ nghĩa nhân văn khi trí tuệ nhân tạo và công nghệ sinh học có thể thay đổi chính bản chất con người.'),
    ('9786042400020', 'Dạy con làm giàu – Tập 1: Cha giàu, cha nghèo', 'Robert T. Kiyosaki', 'NXB Trẻ', 2022, 89000, 105000, 248, '13 x 20.5 cm', 41, '14+', 'kinh-te',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/17/02/d1/52dde080f00d414a2d441c544c76d9c9.jpg',
     E'Robert Kiyosaki lớn lên với hai người cha: người cha ruột học thức cao nhưng luôn chật vật về tiền bạc, và người cha của bạn thân – bỏ học sớm nhưng trở thành doanh nhân giàu có. Hai cách nghĩ trái ngược về tiền đã định hình cuộc đời ông.\n\nCuốn sách giải thích sự khác biệt giữa tài sản và tiêu sản, vì sao nên để tiền làm việc cho mình và tầm quan trọng của giáo dục tài chính từ sớm.'),
    ('9786042400021', 'Nhà đầu tư thông minh', 'Benjamin Graham', 'NXB Thế Giới', 2020, 225000, 279000, 708, '16 x 24 cm', 5, '18+', 'kinh-te',
     'https://salt.tikicdn.com/cache/750x750/media/catalog/product/product/8f/cf/6e/2f720a3f161f8bf3baad202af3fe933f.jpg',
     E'Được Warren Buffett gọi là cuốn sách hay nhất về đầu tư từng được viết, tác phẩm của Benjamin Graham đặt nền móng cho trường phái đầu tư giá trị: phân biệt đầu tư với đầu cơ, luôn giữ biên an toàn và không để tâm lý thị trường chi phối.\n\nẤn bản có phần bình luận cập nhật, giúp người đọc áp dụng các nguyên tắc kinh điển vào thị trường hiện đại.'),
    ('9786042400022', 'Từ tốt đến vĩ đại', 'Jim Collins', 'NXB Trẻ', 2021, 120000, 140000, 452, '14.5 x 20.5 cm', 12, '18+', 'kinh-te',
     'https://salt.tikicdn.com/cache/750x750/ts/product/09/41/94/88fa02ddf3f35f04f8223d1a9c9dac1a.jpg',
     E'Nhóm nghiên cứu của Jim Collins theo dõi hàng nghìn công ty trong nhiều thập kỷ để tìm ra vì sao chỉ một số ít doanh nghiệp bình thường có thể bứt phá thành vĩ đại và duy trì thành công lâu dài.\n\nCác khái niệm như "lãnh đạo cấp độ 5", "đúng người lên xe trước" hay "khái niệm con nhím" được minh họa bằng dữ liệu và ví dụ cụ thể, hữu ích cho người quản lý và khởi nghiệp.'),
    ('9786042400023', 'Siêu kinh tế học hài hước', 'Steven D. Levitt, Stephen J. Dubner', 'NXB Lao động', 2018, 95000, 119000, 328, '14 x 20.5 cm', 19, '16+', 'kinh-te',
     'https://salt.tikicdn.com/cache/750x750/ts/product/00/52/99/5eedd12c150d28d0797baabcf34aa754.jpg',
     E'Hai tác giả của Kinh tế học hài hước tiếp tục dùng tư duy kinh tế để trả lời những câu hỏi bất ngờ: vì sao đi bộ khi say lại nguy hiểm hơn lái xe, hay làm sao để giảm hiện tượng nóng lên toàn cầu một cách rẻ tiền.\n\nCuốn sách cho thấy kinh tế học không khô khan mà là cách nhìn thế giới qua động cơ và dữ liệu, viết dí dỏm, dễ đọc.'),
    ('9786042400024', 'Lược sử thời gian', 'Stephen Hawking', 'NXB Trẻ', 2022, 95000, 115000, 276, '14.5 x 20.5 cm', 23, '14+', 'khoa-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/1e/b4/69/b7e60e04db00509e70ffac3ae3bb9803.jpg',
     E'Vũ trụ bắt đầu như thế nào và sẽ kết thúc ra sao? Thời gian có thể chảy ngược không? Stephen Hawking giải thích những ý tưởng lớn của vật lý hiện đại – Vụ Nổ Lớn, lỗ đen, thuyết tương đối và cơ học lượng tử – cho người đọc không chuyên.\n\nMột trong những cuốn sách khoa học phổ thông bán chạy nhất mọi thời đại.'),
    ('9786042400025', 'Vũ trụ: Những thế giới khả hữu', 'Ann Druyan', 'NXB Thế Giới', 2021, 279000, 349000, 392, '19 x 24 cm', 4, '12+', 'khoa-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/49/09/87/c81be6bf4d6cbfd6c03b194217befe97.jpg',
     E'Tiếp nối tinh thần của bộ Cosmos do Carl Sagan khởi xướng, Ann Druyan đưa người đọc đi qua những khám phá khoa học quan trọng – từ vũ trụ bao la đến thế giới vi mô – và câu chuyện của những người đã thực hiện chúng.\n\nẤn bản bìa cứng in màu, nhiều hình ảnh minh họa, vừa truyền cảm hứng vừa đặt câu hỏi về tương lai của loài người trên Trái Đất.'),
    ('9786042400026', 'Tương lai nhân loại', 'Michio Kaku', 'NXB Thế Giới', 2021, 199000, 249000, 468, '16 x 24 cm', 15, '14+', 'khoa-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/e6/a5/02/1c3056ada7c832e9dcb84b801a15b2a0.jpg',
     E'Nhà vật lý Michio Kaku phác họa con đường loài người có thể rời Trái Đất: xây dựng căn cứ trên Mặt Trăng, cải tạo sao Hỏa, du hành giữa các vì sao và thậm chí thoát khỏi một vũ trụ đang chết dần.\n\nDựa trên những tiến bộ khoa học có thật, cuốn sách kết hợp vật lý, công nghệ và trí tưởng tượng một cách hấp dẫn.'),
    ('9786042400027', 'Doraemon chọn lọc – Tập 1', 'Fujiko F. Fujio', 'NXB Kim Đồng', 2023, 32000, 35000, 192, '11.3 x 17.6 cm', 60, '6+', 'truyen-tranh',
     'https://salt.tikicdn.com/cache/750x750/ts/product/0a/23/87/cf8747eb705abaa6cf8e2c9496fcb4d6.jpg',
     E'Tuyển tập những chương truyện ngắn đầu tiên về chú mèo máy Doraemon đến từ thế kỷ 22 để giúp cậu bé Nobita hậu đậu. Từ chiếc cửa thần kỳ đến chong chóng tre, mỗi bảo bối đều kéo theo một rắc rối dở khóc dở cười.\n\nTruyện tranh thiếu nhi gắn bó với nhiều thế hệ độc giả Việt Nam, đề cao tình bạn và lòng tốt.'),
    ('9786042400028', 'Thám tử lừng danh Conan – Tập 1', 'Gosho Aoyama', 'NXB Kim Đồng', 2023, 25000, 25000, 184, '11.3 x 17.6 cm', 48, '10+', 'truyen-tranh',
     'https://salt.tikicdn.com/cache/750x750/ts/product/e3/47/b5/52a095864ab48b5168e69a258bb16e22.jpg',
     E'Thám tử trung học Kudo Shinichi bị ép uống một loại thuốc độc lạ và tỉnh dậy trong hình hài một cậu bé. Lấy tên Edogawa Conan, cậu sống nhờ nhà cô bạn Ran và bí mật phá án để truy lùng tổ chức Áo Đen.\n\nTập mở đầu của bộ truyện trinh thám nổi tiếng với những vụ án logic, nhiều bất ngờ.'),
    ('9786042400029', 'Nỗi buồn chiến tranh', 'Bảo Ninh', 'NXB Trẻ', 2021, 105000, 125000, 340, '14 x 20.5 cm', 7, '18+', 'van-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/7f/d7/9f/4398f5ca494f474292e94cd4b28c0470.jpg',
     E'Sau chiến tranh, cựu binh Kiên trở lại làm nhiệm vụ tìm hài cốt đồng đội và bắt đầu viết tiểu thuyết. Ký ức về chiến trường đan xen với mối tình thời học trò với Phương, không theo trình tự thời gian mà trôi theo dòng hồi tưởng.\n\nCuốn tiểu thuyết nhìn chiến tranh từ góc độ thân phận cá nhân, từng được dịch ra nhiều thứ tiếng và đoạt giải thưởng Hội Nhà văn Việt Nam năm 1991.'),
    ('9786042400030', 'Tâm lý học đám đông', 'Gustave Le Bon', 'NXB Tri Thức', 2022, 99000, 120000, 248, '14 x 20.5 cm', 20, '16+', 'tam-ly-hoc',
     'https://salt.tikicdn.com/cache/750x750/ts/product/58/13/d4/b43bdb523c1ce47f10320e0f5276b4c7.jpg',
     E'Khi hòa vào đám đông, cá nhân dễ đánh mất lý trí, trở nên cả tin và hành động theo cảm xúc chung. Gustave Le Bon phân tích đặc điểm tâm lý của đám đông và cách các lãnh tụ dùng hình ảnh, khẩu hiệu để dẫn dắt họ.\n\nRa đời từ cuối thế kỷ 19 nhưng vẫn giúp lý giải nhiều hiện tượng của thời mạng xã hội ngày nay.')
) AS v(isbn, title, author, publisher, published_year, price, list_price, pages, dimensions, initial_stock, age_group,
       category_slug, image_url, description)
JOIN categories c ON c.slug = v.category_slug
ON CONFLICT (isbn) DO NOTHING;

INSERT INTO book_collections (book_id, collection_id)
SELECT b.id, c.id
FROM books b
JOIN collections c ON (c.slug = 'sach-noi-bat' AND b.isbn IN ('9786042400005', '9786042400017', '9786042400024', '9786042400029'))
                  OR (c.slug = 'ban-chay' AND b.isbn IN ('9786042400010', '9786042400016', '9786042400020', '9786042400001'))
                  OR (c.slug = 'goi-y-ban-doc-tre' AND b.isbn IN ('9786042400006', '9786042400007', '9786042400027', '9786042400028', '9786042400009'))
ON CONFLICT DO NOTHING;
;