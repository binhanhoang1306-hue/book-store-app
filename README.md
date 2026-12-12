# NookBook - Hệ thống thương mại điện tử Bán sách Trực tuyến (Full-Stack)

Dự án NookBook là giải pháp thương mại điện tử hoàn chỉnh gồm **Spring Boot 3.2.3 Monolith RESTful API** (Backend) kết nối với **Flutter Mobile/Web Ứng dụng** (Frontend, 40 màn hình). Tầng nghiệp vụ chính được tổ chức thành 5 service: **User**, **Book**, **Category**, **Shopping Cart** và **Order**. Module **Engagement** xử lý các chức năng hỗ trợ (yêu thích và thông báo), không tính vào 5 service chính.

---

## 1. Kiến trúc Hệ thống (Architecture)

```mermaid
graph TD
    subgraph Client["Frontend Client (Flutter Mobile / Web)"]
        F1["Flutter App (Riverpod + go_router + Dio)"]
    end

    subgraph Security["Security & Authentication"]
        G_OAuth["Google OAuth2 (ID Token)"]
        FB_OAuth["Facebook Graph API (Access Token)"]
        JWT["Spring Security + JJWT (roles, userId, 60m expiry)"]
    end

    subgraph Backend["Spring Boot Monolith Backend (Port 8088 /api)"]
        subgraph CoreServices["Tầng nghiệp vụ chính - 5 service"]
            U_SVC["UserService<br/>(Identity, Profile, OAuth2, Password Reset)"]
            B_SVC["BookService<br/>(Catalog, Search 'q', Stock, New & Recommended)"]
            C_SVC["CategoryService<br/>(Book count, 409 conflict delete check)"]
            SC_SVC["ShoppingCartService<br/>(Real-time stock validation, Clear cart)"]
            O_SVC["OrderService<br/>(Checkout, Shipping fee, Cancel order, Admin stats)"]
        end
        E_SVC["Engagement module (hỗ trợ)<br/>(Favorites, Notifications auto-trigger)"]
    end

    subgraph Infrastructure["Infrastructure & Data Layer"]
        DB[("MySQL 8.0 Database (Liquibase 17 changelogs)")]
        MAIL["MailHog SMTP Server (Port 1025/8025)"]
    end

    F1 -->|HTTP/REST with JWT| Backend
    F1 -.->|OAuth2 Flow| G_OAuth
    F1 -.->|OAuth2 Flow| FB_OAuth
    Backend --> JWT
    Backend --> DB
    U_SVC --> MAIL
    O_SVC -.->|Publish Event| E_SVC
```

---

## 2. Mô hình Thực thể Quan hệ (Mermaid ERD)

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    USERS ||--o{ SHOPPING_CARTS : owns
    USERS ||--o{ FAVORITES : marks
    USERS ||--o{ NOTIFICATIONS : receives
    USERS ||--o{ PASSWORD_RESET_TOKENS : has
    USERS }o--o{ ROLES : assigned

    CATEGORIES ||--o{ BOOKS_CATEGORIES : contains
    BOOKS ||--o{ BOOKS_CATEGORIES : belongs_to
    BOOKS ||--o{ CART_ITEMS : referenced_by
    BOOKS ||--o{ ORDER_ITEMS : ordered_in
    BOOKS ||--o{ FAVORITES : favorited

    SHOPPING_CARTS ||--o{ CART_ITEMS : contains
    ORDERS ||--o{ ORDER_ITEMS : contains

    USERS {
        bigint id PK
        string email UK
        string password "nullable for OAuth"
        string first_name
        string last_name
        string shipping_address
        string phone
        string auth_provider "LOCAL, GOOGLE, FACEBOOK"
        string provider_id
        boolean is_deleted
    }

    BOOKS {
        bigint id PK
        string title
        string author
        string isbn UK
        decimal price
        string description
        string cover_image
        int stock "Quantity in inventory"
        boolean is_deleted
    }

    CATEGORIES {
        bigint id PK
        string name
        string description
        boolean is_deleted
    }

    ORDERS {
        bigint id PK
        bigint user_id FK
        string status "PROCESSING, SHIPPED, DELIVERED, CANCELLED"
        decimal total
        datetime order_date
        string shipping_address
        string receiver_name
        string phone
        string payment_method "COD, BANK_TRANSFER"
        string payment_status "UNPAID, PAID"
        decimal shipping_fee
        string note
        boolean is_deleted
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint book_id FK
        int quantity
        decimal price
        string book_title
        string cover_image
        boolean is_deleted
    }

    CART_ITEMS {
        bigint id PK
        bigint shopping_cart_id FK
        bigint book_id FK
        int quantity
        boolean is_deleted
    }

    FAVORITES {
        bigint id PK
        bigint user_id FK
        bigint book_id FK
        datetime created_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        string title
        string content
        string type "ORDER, PROMOTION, SYSTEM"
        boolean is_read
        datetime created_at
    }

    PASSWORD_RESET_TOKENS {
        bigint id PK
        string token UK
        bigint user_id FK
        datetime expiry_date
    }
```

---

## 3. Danh mục API Chi tiết (REST Endpoints)

Tất cả các API có tiền tố context-path: `/api`.

### 1. Identity & UserService
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/registration` | `permitAll` | Đăng ký tài khoản người dùng thường |
| `POST` | `/auth/login` | `permitAll` | Đăng nhập bằng email/mật khẩu, trả về `{token, roles}` |
| `POST` | `/auth/oauth/google` | `permitAll` | Đăng nhập Google ID token (xác thực `GoogleIdTokenVerifier`) |
| `POST` | `/auth/oauth/facebook` | `permitAll` | Đăng nhập Facebook Access Token (xác thực Facebook Graph API) |
| `POST` | `/auth/forgot-password` | `permitAll` | Yêu cầu khôi phục mật khẩu, gửi email mã token |
| `POST` | `/auth/reset-password` | `permitAll` | Đặt lại mật khẩu mới thông qua token hợp lệ |
| `GET` | `/users/me` | `USER, ADMIN` | Lấy thông tin cá nhân và địa chỉ mặc định |
| `PUT` | `/users/me` | `USER, ADMIN` | Cập nhật thông tin cá nhân (họ tên, SĐT, địa chỉ) |
| `PUT` | `/users/me/password` | `USER, ADMIN` | Đổi mật khẩu (chặn với tài khoản OAuth) |

### 2. BookService (Catalog & Tồn kho)
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `GET` | `/books` | `permitAll` | Lấy danh sách sách có phân trang, lọc theo categoryId & giá |
| `GET` | `/books/{id}` | `permitAll` | Chi tiết sách (kèm số lượng tồn kho `stock`) |
| `GET` | `/books/search` | `permitAll` | Tìm kiếm sách bằng từ khóa `q` (tìm cả tên và tác giả) |
| `GET` | `/books/new-arrivals` | `permitAll` | Lấy danh sách sách mới nhất cho trang chủ |
| `GET` | `/books/recommended` | `permitAll` | Lấy danh sách sách đề xuất/nổi bật cho trang chủ |
| `POST` | `/books` | `ADMIN` | Thêm sách mới |
| `PUT` | `/books/{id}` | `ADMIN` | Cập nhật thông tin sách & tồn kho |
| `DELETE` | `/books/{id}` | `ADMIN` | Xóa sách (soft delete) |

### 3. CategoryService
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `GET` | `/categories` | `permitAll` | Danh sách thể loại (kèm `bookCount` - số lượng sách mỗi loại) |
| `GET` | `/categories/{id}` | `permitAll` | Chi tiết thể loại |
| `GET` | `/categories/{id}/books`| `permitAll` | Danh sách sách theo thể loại (phân trang) |
| `POST` | `/categories` | `ADMIN` | Thêm thể loại mới |
| `PUT` | `/categories/{id}` | `ADMIN` | Cập nhật thể loại |
| `DELETE` | `/categories/{id}` | `ADMIN` | Xóa thể loại (Chặn và trả `409 Conflict` nếu còn sách) |

### 4. ShoppingCartService
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `GET` | `/cart` | `USER` | Lấy giỏ hàng chi tiết (`title, price, coverImage, lineTotal, totalPrice`) |
| `POST` | `/cart` | `USER` | Thêm sách vào giỏ (cộng dồn nếu đã có, kiểm tra tồn kho) |
| `PUT` | `/cart/items/{id}` | `USER` | Cập nhật số lượng mục trong giỏ (kiểm tra tồn kho) |
| `DELETE` | `/cart/items/{id}` | `USER` | Xóa 1 mục khỏi giỏ hàng |
| `DELETE` | `/cart` | `USER` | Dọn sạch giỏ hàng (Clear cart) |

### 5. OrderService & Quản trị
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `POST` | `/orders` | `USER` | Đặt hàng (tính phí ship 25k / freeship >= 300k, trừ kho, chốt giá) |
| `GET` | `/orders` | `USER` | Lịch sử mua hàng của người dùng (phân trang) |
| `GET` | `/orders/{id}/items` | `USER` | Xem các mặt hàng trong đơn hàng |
| `POST` | `/orders/{id}/cancel` | `USER` | Hủy đơn hàng khi còn `PROCESSING` (hoàn trả tồn kho) |
| `GET` | `/orders/admin` | `ADMIN` | Quản trị xem mọi đơn, phân trang, lọc theo status, tìm mã đơn / khách |
| `PATCH` | `/orders/{id}` | `ADMIN` | Đổi trạng thái (`PROCESSING -> SHIPPED -> DELIVERED`) & thanh toán |
| `GET` | `/admin/stats` | `ADMIN` | Thống kê: Doanh thu, số lượng đơn theo status, top bán chạy, 7 ngày gần nhất |

### 6. Module hỗ trợ Engagement (Yêu thích & Thông báo)
Module này bổ trợ cho 5 service nghiệp vụ chính, không tính là service thứ sáu trong danh sách service chính.
| Method | Endpoint | Quyền | Mô tả |
| :--- | :--- | :--- | :--- |
| `GET` | `/favorites` | `USER` | Danh sách sách yêu thích của người dùng |
| `POST` | `/favorites` | `USER` | Thêm sách vào danh sách yêu thích |
| `DELETE` | `/favorites/{bookId}`| `USER` | Xóa sách khỏi danh sách yêu thích |
| `GET` | `/notifications` | `USER` | Danh sách thông báo cá nhân |
| `PATCH` | `/notifications/{id}/read`| `USER`| Đánh dấu đã đọc thông báo |

---

## 4. Hướng dẫn Chạy Ứng dụng

### 4.1 Khởi chạy toàn bộ bằng Docker Compose (không cần `.env`)
Máy mới chỉ cần cài Docker Desktop, clone repository rồi chạy lệnh sau. Compose tự dùng cấu hình mặc định dành cho phát triển local, không cần nhập database password hay JWT secret:

```powershell
docker compose up -d --build
```

- **Flutter Web App**: `http://localhost:3000`
- **Backend API & Swagger**: `http://localhost:8088/api/swagger-ui/index.html`
- **MailHog Web UI**: `http://localhost:8025`

File `.env` là tùy chọn, chỉ cần khi muốn đổi cấu hình mặc định hoặc bật đăng nhập OAuth bằng thông tin ứng dụng của riêng bạn. Đăng nhập email/mật khẩu và dữ liệu mẫu hoạt động mà không cần OAuth; tài khoản mẫu ở mục 5. Các giá trị mặc định trong Compose chỉ dành cho phát triển local, không dùng khi triển khai production.

### 4.2 Khởi chạy Thủ công từng phần

#### Backend (Spring Boot)
1. Tạo `.env` từ `.env.example` nếu muốn dùng các cổng/thông tin cấu hình khác mặc định. Bước này không cần khi chạy theo hướng dẫn Docker Compose ở trên.
2. Khởi động MySQL database (port 3306) và MailHog (port 1025).
3. Chạy lệnh:
```bash
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"  # Windows PowerShell
./mvnw clean spring-boot:run
```

#### Frontend (Flutter App)
Chuyển vào thư mục `nookbook`:
```bash
cd nookbook
flutter pub get

# Chạy trên trình duyệt Web (sử dụng API thật):
flutter run -d chrome

# Chạy trên Android Emulator (tự động trỏ về 10.0.2.2:8088):
flutter run -d emulator-5554

# Hoặc kích hoạt chế độ Mock giả lập nếu không mở backend:
flutter run -d chrome --dart-define=USE_MOCK=true
```

---

## 5. Tài khoản Kiểm thử Mặc định (Seed Data)

Hệ thống đã nạp sẵn dữ liệu mẫu thực tế qua Liquibase changelog 17:
- **Tài khoản Quản trị viên (ADMIN)**:
  - Email: `admin@bookapp.com`
  - Mật khẩu: `password`
- **Tài khoản Khách hàng (USER)**:
  - Email: `user@bookapp.com`
  - Mật khẩu: `password`
- **Dữ liệu mẫu nạp sẵn**:
  - 8 danh mục thể loại phong phú
  - 30 cuốn sách kinh điển có bìa ảnh thật, giá tiền, và số lượng tồn kho
  - Đơn hàng mẫu ở các trạng thái `PROCESSING`, `SHIPPED`, `DELIVERED`

---

## 6. Hướng dẫn Cấu hình Đăng nhập OAuth2 (Google)

OAuth là tùy chọn, không bắt buộc để chạy ứng dụng hoặc đăng nhập bằng tài khoản mẫu. Muốn dùng OAuth, mỗi môi trường cần tự cấu hình thông tin ứng dụng tương ứng; không commit client secret vào repository. Frontend Docker Compose mặc định chỉ phục vụ HTTP để chạy ngay sau khi clone. Nếu cần HTTPS, hãy tự cấu hình HTTPS/reverse proxy riêng.

### Google Sign-In
1. Truy cập **Google Cloud Console** -> **APIs & Services** -> **Credentials**.
2. Tạo **OAuth 2.0 Client ID**:
   - Web application: Thêm đúng origin đang chạy, ví dụ `http://localhost` hoặc `http://localhost:3000` (không dùng wildcard).
   - Android application: Đăng ký package name `com.example.nookbook` và mã SHA-1 fingerprint từ máy phát triển.
3. Cập nhật `GOOGLE_CLIENT_ID` vào file `.env` (Backend) và thẻ `<meta name="google-signin-client_id" content="...">` trong `nookbook/web/index.html`.
4. Cập nhật `GOOGLE_CLIENT_SECRET` vào `.env` để backend đổi mã đăng nhập với Google. Không đưa Client Secret vào frontend hoặc chia sẻ công khai.

---

## 7. Kiểm thử Tự động (Testing)

### Chạy Backend Unit Tests:
```bash
./mvnw test -Dtest=UserServiceTest,OrderServiceTest,EngagementServiceTest,CategoryServiceTest,BookServiceTest
```

### Chạy Frontend Tests:
```bash
cd nookbook
flutter analyze
flutter test
```

### Chạy Kịch bản E2E Toàn diện:
Khi Backend đang chạy tại `http://localhost:8088/api`, thực thi script PowerShell kiểm thử trọn vẹn luồng từ Đăng ký -> Tìm sách -> Giỏ hàng -> Đặt hàng -> Admin xử lý -> Thông báo -> Hủy đơn:
```bash
./e2e_test.ps1
```
