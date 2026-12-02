-- liquibase formatted sql

-- changeset nookbook:17-seed-users
INSERT IGNORE INTO users (email, password, first_name, last_name, shipping_address, phone, auth_provider)
VALUES ('admin@bookapp.com', '$2a$10$50mtJjNLXIidJyIMCtqk0e5sQl6g7pNr1JYnxKPiCM7FPe.iHlUCe', 'Quản trị', 'NookBook', 'Trụ sở NookBook, Quận 1, TP.HCM', '0901234567', 'LOCAL');

INSERT IGNORE INTO users_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.email = 'admin@bookapp.com' AND r.role = 'ADMIN';

INSERT IGNORE INTO users (email, password, first_name, last_name, shipping_address, phone, auth_provider)
VALUES ('user@bookapp.com', '$2a$10$50mtJjNLXIidJyIMCtqk0e5sQl6g7pNr1JYnxKPiCM7FPe.iHlUCe', 'Minh Anh', 'Nguyễn', '28 Nguyễn Trãi, Bến Thành, Quận 1, TP.HCM', '0987654321', 'LOCAL');

INSERT IGNORE INTO users_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.email = 'user@bookapp.com' AND r.role = 'USER';

-- changeset nookbook:17-seed-categories
INSERT IGNORE INTO categories (id, name, description) VALUES
(1, 'Văn học', 'Những tác phẩm kinh điển nuôi dưỡng tâm hồn và mở rộng thế giới quan.'),
(2, 'Phát triển bản thân', 'Kỹ năng sống, tư duy tích cực và khai phá tiềm năng cá nhân.'),
(3, 'Kinh tế & Kinh doanh', 'Kiến thức tài chính, quản trị doanh nghiệp và khởi nghiệp đổi mới.'),
(4, 'Thiếu nhi', 'Truyện tranh, cổ tích và truyện giáo dục nuôi dưỡng tuổi thơ.'),
(5, 'Lịch sử & Triết học', 'Khám phá dòng chảy lịch sử nhân loại và chiều sâu triết lý sống.'),
(6, 'Nghệ thuật & Thiết kế', 'Hội họa, kiến trúc, nhiếp ảnh và nghệ thuật thị giác đương đại.'),
(7, 'Khoa học & Công nghệ', 'Vũ trụ, công nghệ thông tin, trí tuệ nhân tạo và khoa học tự nhiên.'),
(8, 'Tâm lý học', 'Thấu hiểu hành vi con người, cảm xúc và cơ chế tâm lý.');

-- changeset nookbook:17-seed-books
INSERT IGNORE INTO books (id, title, author, isbn, price, stock, description, cover_image) VALUES
(1, 'Nhà giả kim', 'Paulo Coelho', '9786045888947', 129000, 25, 'Hành trình theo đuổi ước mơ và lắng nghe tiếng nói trái tim của chàng chăn cừu Santiago.', 'https://images.unsplash.com/photo-1544947950-fa07a98d237f?auto=format&fit=crop&w=400&q=80'),
(2, 'Cây cam ngọt của tôi', 'José Mauro de Vasconcelos', '9786045688941', 110000, 18, 'Câu chuyện cảm động về cậu bé Zezé 5 tuổi thông minh, giàu tình cảm nhưng thiếu thốn sự ấm áp.', 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&w=400&q=80'),
(3, 'Rừng Na Uy', 'Haruki Murakami', '9786045688942', 145000, 12, 'Tác phẩm nổi tiếng về tuổi trẻ, tình yêu, sự mất mát và những trăn trở của cuộc đời.', 'https://images.unsplash.com/photo-1497633762265-9d179a990aa6?auto=format&fit=crop&w=400&q=80'),
(4, 'Hoàng tử bé', 'Antoine de Saint-Exupéry', '9786045688943', 95000, 30, 'Kiệt tác vượt thời gian dạy ta nhìn cuộc đời bằng trái tim, bởi vì điều cốt lõi vô hình trước mắt.', 'https://images.unsplash.com/photo-1476275466078-4007374efbbe?auto=format&fit=crop&w=400&q=80'),
(5, 'Tuổi trẻ đáng giá bao nhiêu', 'Rosie Nguyễn', '9786045688944', 98000, 22, 'Cẩm nang định hướng cho người trẻ học hỏi, rèn luyện và sống hết mình với đam mê.', 'https://images.unsplash.com/photo-1495446815901-a7297e633e8d?auto=format&fit=crop&w=400&q=80'),
(6, 'Đắc nhân tâm', 'Dale Carnegie', '9786045688945', 125000, 40, 'Nghệ thuật thu phục lòng người, tạo dựng mối quan hệ chân thành và thành công bền vững.', 'https://images.unsplash.com/photo-1544716278-ca5e3f4abd8c?auto=format&fit=crop&w=400&q=80'),
(7, 'Atomic Habits - Thói quen nguyên tử', 'James Clear', '9786045688946', 189000, 35, 'Cách thay đổi những thói quen nhỏ để tạo nên những kết quả phi thường và lâu dài.', 'https://images.unsplash.com/photo-1532012164546-f432f2e3777f?auto=format&fit=crop&w=400&q=80'),
(8, 'Dám bị ghét', 'Koga Fumitake, Kishimi Ichiro', '9786045688948', 119000, 16, 'Triết học Adler giúp bạn tự do khỏi kỳ vọng của người khác và tìm thấy hạnh phúc đích thực.', 'https://images.unsplash.com/photo-1516979187457-637abb4f9353?auto=format&fit=crop&w=400&q=80'),
(9, 'Nghĩ giàu và làm giàu', 'Napoleon Hill', '9786045688949', 135000, 20, '13 nguyên tắc làm giàu kinh điển từ nghiên cứu hơn 500 nhân vật kiệt xuất nhất nước Mỹ.', 'https://images.unsplash.com/photo-1507842229458-7776140035be?auto=format&fit=crop&w=400&q=80'),
(10, 'Tâm lý học về tiền', 'Morgan Housel', '9786045688950', 168000, 28, 'Những bài học vượt thời gian về sự giàu có, lòng tham và hạnh phúc trong quản lý tài chính.', 'https://images.unsplash.com/photo-1554224155-6726b3ff858f?auto=format&fit=crop&w=400&q=80'),
(11, 'Khởi nghiệp tinh gọn', 'Eric Ries', '9786045688951', 179000, 15, 'Phương pháp luận cách tân giúp các doanh nghiệp khởi tạo sản phẩm nhanh và tránh lãng phí.', 'https://images.unsplash.com/photo-1460925895917-afdab827c52f?auto=format&fit=crop&w=400&q=80'),
(12, 'Từ tốt đến vĩ đại', 'Jim Collins', '9786045688952', 199000, 14, 'Tại sao một số công ty tạo bước nhảy vọt thành vĩ đại còn những công ty khác thì không.', 'https://images.unsplash.com/photo-1519389950473-47ba0277781c?auto=format&fit=crop&w=400&q=80'),
(13, 'Dế Mèn phiêu lưu ký', 'Tô Hoài', '9786045688953', 75000, 50, 'Câu chuyện đồng thoại bất hủ của văn học Việt Nam về tình bạn và khát vọng tự do.', 'https://images.unsplash.com/photo-1524995997946-a1c2e315a42f?auto=format&fit=crop&w=400&q=80'),
(14, 'Chuyện con mèo dạy hải âu bay', 'Luis Sepúlveda', '9786045688954', 85000, 25, 'Bài học cảm động và sâu sắc về lòng dũng cảm, sự bao dung và tình thương yêu khác biệt.', 'https://images.unsplash.com/photo-1543002588-bfa74002ed7e?auto=format&fit=crop&w=400&q=80'),
(15, 'Totto-chan bên cửa sổ', 'Tetsuko Kuroyanagi', '9786045688955', 105000, 30, 'Ngôi trường Tomoe mơ ước nơi mọi đứa trẻ được thấu hiểu, tự do học tập và phát triển cá tính.', 'https://images.unsplash.com/photo-1516979187457-637abb4f9353?auto=format&fit=crop&w=400&q=80'),
(16, 'Harry Potter và Hòn đá Phù thủy', 'J.K. Rowling', '9786045688956', 220000, 26, 'Tập đầu tiên mở ra thế giới phù thủy kỳ diệu tại trường Hogwarts cùng cậu bé Harry Potter.', 'https://images.unsplash.com/photo-1534447677768-be436bb09401?auto=format&fit=crop&w=400&q=80'),
(17, 'Việt Nam sử lược', 'Trần Trọng Kim', '9786045688957', 165000, 10, 'Bộ thông sử đầu tiên viết bằng chữ quốc ngữ hệ thống toàn bộ lịch sử dân tộc Việt Nam.', 'https://images.unsplash.com/photo-1461360370896-922624d12aa1?auto=format&fit=crop&w=400&q=80'),
(18, 'Đại Việt sử ký toàn thư', 'Ngô Sĩ Liên', '9786045688958', 350000, 8, 'Bộ quốc sử đồ sộ phản ánh các triều đại dựng nước và giữ nước oai hùng của dân tộc.', 'https://images.unsplash.com/photo-1457369804613-52c61a468e7d?auto=format&fit=crop&w=400&q=80'),
(19, 'Sapiens - Lược sử loài người', 'Yuval Noah Harari', '9786045688959', 239000, 20, 'Góc nhìn đột phá về tiến trình từ loài vượn người trở thành kẻ thống trị địa cầu.', 'https://images.unsplash.com/photo-1476275466078-4007374efbbe?auto=format&fit=crop&w=400&q=80'),
(20, 'Homo Deus - Lược sử tương lai', 'Yuval Noah Harari', '9786045688960', 249000, 18, 'Những dự đoán tương lai về trí tuệ nhân tạo, công nghệ sinh học và số phận loài người.', 'https://images.unsplash.com/photo-1506880018603-83d5b814b5a6?auto=format&fit=crop&w=400&q=80'),
(21, 'Câu chuyện nghệ thuật', 'E.H. Gombrich', '9786045688961', 450000, 7, 'Tác phẩm nhập môn nghệ thuật nổi tiếng nhất thế giới từ tranh hang động đến nghệ thuật đương đại.', 'https://images.unsplash.com/photo-1579783900882-c0d3dad7b119?auto=format&fit=crop&w=400&q=80'),
(22, 'Thiết kế cho người dùng', 'Don Norman', '9786045688962', 185000, 16, 'Nguyên tắc thiết kế sản phẩm lấy trải nghiệm và tâm lý con người làm trọng tâm cốt lõi.', 'https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?auto=format&fit=crop&w=400&q=80'),
(23, 'Lược sử thời gian', 'Stephen Hawking', '9786045688963', 139000, 22, 'Hành trình khám phá vũ trụ, lỗ đen, thuyết tương đối và nguồn gốc không-thời gian.', 'https://images.unsplash.com/photo-1451187580459-43490279c0fa?auto=format&fit=crop&w=400&q=80'),
(24, 'Vũ trụ', 'Carl Sagan', '9786045688964', 215000, 14, 'Tuyệt tác thiên văn học truyền cảm hứng mãnh liệt về vị trí của con người trong vũ trụ bao la.', 'https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86?auto=format&fit=crop&w=400&q=80'),
(25, 'Trí tuệ nhân tạo - Kỷ nguyên mới', 'Kai-Fu Lee', '9786045688965', 175000, 20, 'Tác động sâu rộng của làn sóng AI đối với nền kinh tế thế giới và việc làm tương lai.', 'https://images.unsplash.com/photo-1485827404703-89b55fcc595e?auto=format&fit=crop&w=400&q=80'),
(26, 'Tư duy nhanh và chậm', 'Daniel Kahneman', '9786045688966', 229000, 19, 'Khám phá hai hệ thống tư duy chi phối cách con người nhận định và đưa ra quyết định.', 'https://images.unsplash.com/photo-1507842229458-7776140035be?auto=format&fit=crop&w=400&q=80'),
(27, 'Tâm lý học đám đông', 'Gustave Le Bon', '9786045688967', 105000, 15, 'Nghiên cứu kinh điển giải thích cơ chế hành vi và sự biến đổi tâm lý của cá nhân khi vào tập thể.', 'https://images.unsplash.com/photo-1517486808906-6ca8b3f04846?auto=format&fit=crop&w=400&q=80'),
(28, 'Hiệu ứng chim mồi', 'HBR Guide', '9786045688968', 99000, 32, 'Những đòn bẩy tâm lý tinh tế giúp thấu hiểu hành vi khách hàng trong kinh doanh.', 'https://images.unsplash.com/photo-1553729459-efe14ef6055d?auto=format&fit=crop&w=400&q=80'),
(29, 'Chiến tranh và Hòa bình', 'Leo Tolstoy', '9786045688969', 399000, 9, 'Đại tiểu thuyết sử thi tái hiện nước Nga trong cuộc chiến tranh vệ quốc chống Napoléon.', 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&w=400&q=80'),
(30, 'Tội ác và Trừng phạt', 'Fyodor Dostoevsky', '9786045688970', 185000, 11, 'Kiệt tác tâm lý miêu tả sâu sắc những dằn vặt lương tâm và khát vọng chuộc tội của con người.', 'https://images.unsplash.com/photo-1497633762265-9d179a990aa6?auto=format&fit=crop&w=400&q=80');

-- changeset nookbook:17-seed-book-categories
INSERT IGNORE INTO books_categories (book_id, category_id) VALUES
(1, 1), (2, 1), (3, 1), (4, 1), (29, 1), (30, 1),
(5, 2), (6, 2), (7, 2), (8, 2),
(9, 3), (10, 3), (11, 3), (12, 3),
(13, 4), (14, 4), (15, 4), (16, 4),
(17, 5), (18, 5), (19, 5), (20, 5),
(21, 6), (22, 6),
(23, 7), (24, 7), (25, 7),
(26, 8), (27, 8), (28, 8);

-- changeset nookbook:17-seed-orders
INSERT IGNORE INTO orders (id, user_id, status, total, order_date, shipping_address, receiver_name, phone, payment_method, payment_status, shipping_fee)
SELECT 241108, u.id, 'PROCESSING', 264000, '2026-11-20 09:41:00', '28 Nguyễn Trãi, Bến Thành, Quận 1, TP.HCM', 'Minh Anh', '0987654321', 'COD', 'UNPAID', 25000
FROM users u WHERE u.email = 'user@bookapp.com';

INSERT IGNORE INTO order_items (id, order_id, book_id, quantity, price, book_title, cover_image) VALUES
(1, 241108, 1, 1, 129000, 'Nhà giả kim', 'https://images.unsplash.com/photo-1544947950-fa07a98d237f?auto=format&fit=crop&w=400&q=80'),
(2, 241108, 2, 1, 110000, 'Cây cam ngọt của tôi', 'https://images.unsplash.com/photo-1512820790803-83ca734da794?auto=format&fit=crop&w=400&q=80');

INSERT IGNORE INTO orders (id, user_id, status, total, order_date, shipping_address, receiver_name, phone, payment_method, payment_status, shipping_fee)
SELECT 241102, u.id, 'SHIPPED', 314000, '2026-11-15 14:20:00', '28 Nguyễn Trãi, Bến Thành, Quận 1, TP.HCM', 'Minh Anh', '0987654321', 'BANK_TRANSFER', 'PAID', 0
FROM users u WHERE u.email = 'user@bookapp.com';

INSERT IGNORE INTO order_items (id, order_id, book_id, quantity, price, book_title, cover_image) VALUES
(3, 241102, 7, 1, 189000, 'Atomic Habits - Thói quen nguyên tử', 'https://images.unsplash.com/photo-1476275466078-4007374efbbe?auto=format&fit=crop&w=400&q=80'),
(4, 241102, 6, 1, 125000, 'Đắc nhân tâm', 'https://images.unsplash.com/photo-1495446815901-a7297e633e8d?auto=format&fit=crop&w=400&q=80');

INSERT IGNORE INTO orders (id, user_id, status, total, order_date, shipping_address, receiver_name, phone, payment_method, payment_status, shipping_fee)
SELECT 241020, u.id, 'DELIVERED', 239000, '2026-10-20 10:15:00', '28 Nguyễn Trãi, Bến Thành, Quận 1, TP.HCM', 'Minh Anh', '0987654321', 'COD', 'PAID', 25000
FROM users u WHERE u.email = 'user@bookapp.com';

INSERT IGNORE INTO order_items (id, order_id, book_id, quantity, price, book_title, cover_image) VALUES
(5, 241020, 19, 1, 239000, 'Sapiens - Lược sử loài người', 'https://images.unsplash.com/photo-1476275466078-4007374efbbe?auto=format&fit=crop&w=400&q=80');
