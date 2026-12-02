package com.nookbook.catalog.config;

import com.nookbook.catalog.model.Book;
import com.nookbook.catalog.model.Category;
import com.nookbook.catalog.repository.BookRepository;
import com.nookbook.catalog.repository.CategoryRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CatalogDataInitializer implements CommandLineRunner {
    private static final Map<String, String> DEFAULT_COVERS = Map.ofEntries(
            Map.entry("9786045888947", "assets/images/nha_gia_kim.png"),
            Map.entry("9786041157958", "assets/images/cay_cam_ngot.png"),
            Map.entry("9780141439518", "https://covers.openlibrary.org/b/isbn/9780141439518-M.jpg"),
            Map.entry("9780140449136", "https://covers.openlibrary.org/b/isbn/9780140449136-M.jpg"),
            Map.entry("9786043359824", "https://covers.openlibrary.org/b/isbn/9780671027032-M.jpg"),
            Map.entry("9786043652246", "https://covers.openlibrary.org/b/isbn/9780060555665-M.jpg"),
            Map.entry("9780132350884", "https://covers.openlibrary.org/b/isbn/9780132350884-M.jpg"),
            Map.entry("9786043448818", "https://covers.openlibrary.org/b/isbn/9780374533557-M.jpg"),
            Map.entry("9786043188721", "https://covers.openlibrary.org/b/isbn/9780062316097-M.jpg"),
            Map.entry("9786041173828", "assets/images/hoang_tu_be.png"),
            Map.entry("9781108457651", "https://covers.openlibrary.org/b/isbn/9781108457651-M.jpg")
    );

    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0 || bookRepository.count() > 0) {
            // Backfill cover images for any existing seeded books missing a coverImage
            List<Book> existing = bookRepository.findAll();
            boolean changed = false;
            for (Book b : existing) {
                if ((b.getCoverImage() == null || b.getCoverImage().isBlank())
                        && DEFAULT_COVERS.containsKey(b.getIsbn())) {
                    b.setCoverImage(DEFAULT_COVERS.get(b.getIsbn()));
                    changed = true;
                }
            }
            if (changed) {
                bookRepository.saveAll(existing);
            }
            return;
        }
        Category c1 = saveCat("Văn học", "Tiểu thuyết, truyện ngắn kinh điển và hiện đại");
        Category c2 = saveCat("Kinh tế", "Quản trị, khởi nghiệp, tài chính cá nhân");
        Category c3 = saveCat("Kỹ năng sống", "Phát triển bản thân và tư duy tích cực");
        Category c4 = saveCat("Công nghệ", "Lập trình, khoa học máy tính và AI");
        Category c5 = saveCat("Tâm lý học", "Khám phá tâm trí và hành vi con người");
        Category c6 = saveCat("Lịch sử", "Lịch sử Việt Nam và thế giới");
        Category c7 = saveCat("Thiếu nhi", "Truyện tranh và sách giáo dục cho trẻ");
        Category c8 = saveCat("Ngoại ngữ", "Sách học tiếng Anh và ngoại ngữ");

        List<Book> seeds = List.of(
                book("Nhà giả kim", "Paulo Coelho", "9786045888947", "129000",
                        "Hành trình theo đuổi ước mơ và lắng nghe tiếng nói trái tim của chàng chăn cừu Santiago.",
                        21, Set.of(c1)),
                book("Cây cam ngọt của tôi", "José Mauro de Vasconcelos", "9786041157958", "110000",
                        "Câu chuyện cảm động về cậu bé Zezé thông minh, tinh nghịch nhưng giàu tình cảm.",
                        18, Set.of(c1)),
                book("Kiêu Hãnh và Định Kiến", "Jane Austen", "9780141439518", "89000",
                        "Tác phẩm kinh điển về tình yêu, gia đình và xã hội nước Anh thế kỷ 19.",
                        15, Set.of(c1)),
                book("Tội Ác và Hình Phạt", "Fyodor Dostoevsky", "9780140449136", "116000",
                        "Kiệt tác văn học Nga khám phá tâm lý con người trước ranh giới đạo đức.",
                        12, Set.of(c1)),
                book("Đắc Nhân Tâm", "Dale Carnegie", "9786043359824", "86000",
                        "Nghệ thuật thu phục lòng người và giao tiếp hiệu quả.",
                        30, Set.of(c3)),
                book("Nhà Đầu Tư Thông Minh", "Benjamin Graham", "9786043652246", "199000",
                        "Cuốn sách kinh điển về đầu tư giá trị dành cho mọi nhà đầu tư.",
                        14, Set.of(c2)),
                book("Clean Code", "Robert C. Martin", "9780132350884", "420000",
                        "Cẩm nang viết mã sạch và thiết kế phần mềm bền vững.",
                        10, Set.of(c4)),
                book("Tư Duy Nhanh và Chậm", "Daniel Kahneman", "9786043448818", "215000",
                        "Hai hệ thống tư duy chi phối mọi quyết định của con người.",
                        16, Set.of(c5)),
                book("Sapiens: Lược Sử Loài Người", "Yuval Noah Harari", "9786043188721", "245000",
                        "Hành trình tiến hóa và phát triển của loài người qua hàng trăm nghìn năm.",
                        19, Set.of(c6)),
                book("Hoàng Tử Bé", "Antoine de Saint-Exupéry", "9786041173828", "75000",
                        "Cuốn sách dành cho trẻ em và những người lớn từng là trẻ em.",
                        25, Set.of(c7, c1)),
                book("English Grammar in Use", "Raymond Murphy", "9781108457651", "260000",
                        "Giáo trình ngữ pháp tiếng Anh phổ biến nhất thế giới.",
                        22, Set.of(c8))
        );
        bookRepository.saveAll(seeds);
    }

    private Category saveCat(String name, String desc) {
        Category c = new Category();
        c.setName(name);
        c.setDescription(desc);
        return categoryRepository.save(c);
    }

    private Book book(String title, String author, String isbn, String price,
                      String desc, int stock, Set<Category> cats) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthor(author);
        b.setIsbn(isbn);
        b.setPrice(new BigDecimal(price));
        b.setDescription(desc);
        b.setCoverImage(DEFAULT_COVERS.get(isbn));
        b.setStock(stock);
        b.setCategories(cats);
        return b;
    }
}
