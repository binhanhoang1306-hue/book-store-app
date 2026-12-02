# NookBook Microservices Architecture

Hệ thống NookBook được tách thành **5 Microservices độc lập + 1 API Gateway**, triển khai qua Docker Compose với mô hình **Database-per-Service**.

## Sơ đồ kiến trúc (Service Architecture)

```mermaid
flowchart TB
    Client["Flutter App / Web (Port 3000)"] --> Gateway["API Gateway (Spring Cloud Gateway :8088)"]
    Gateway -->|/api/auth/**, /api/users/**| User["User Service (:8081)"]
    Gateway -->|/api/books/**, /api/categories/**| Catalog["Catalog Service (:8082)"]
    Gateway -->|/api/cart/**| Cart["Cart Service (:8083)"]
    Gateway -->|/api/orders/**, /api/admin/**| Order["Order Service (:8084)"]
    Gateway -->|/api/notifications/**, /api/favorites/**| Engagement["Engagement Service (:8085)"]

    Cart -->|HTTP RestClient| Catalog
    Order -->|HTTP RestClient| Cart
    Order -->|HTTP RestClient| Catalog
    Order -->|HTTP RestClient| Engagement

    User --> DB1[("nookbook_users")]
    Catalog --> DB2[("nookbook_catalog")]
    Cart --> DB3[("nookbook_cart")]
    Order --> DB4[("nookbook_orders")]
    Engagement --> DB5[("nookbook_engagement")]
```

## Danh sách dịch vụ & Cổng (Ports)

| Dịch vụ | Cổng | Database | Tài liệu OpenAPI / Swagger |
| :--- | :---: | :--- | :--- |
| **API Gateway** | `8088` | — | `http://localhost:8088/api/swagger-ui.html` (Tổng hợp cả 5 service) |
| **User Service** | `8081` | `nookbook_users` | `http://localhost:8081/api/swagger-ui.html` |
| **Catalog Service** | `8082` | `nookbook_catalog` | `http://localhost:8082/api/swagger-ui.html` |
| **Cart Service** | `8083` | `nookbook_cart` | `http://localhost:8083/api/swagger-ui.html` |
| **Order Service** | `8084` | `nookbook_orders` | `http://localhost:8084/api/swagger-ui.html` |
| **Engagement Service** | `8085` | `nookbook_engagement` | `http://localhost:8085/api/swagger-ui.html` |

## Hướng dẫn khởi chạy bằng Docker Compose

```powershell
cd d:\book-store-master\book-store-master\microservices
docker compose up -d --build
```

Sau khi các container ở trạng thái `healthy`:
- **API Gateway**: `http://localhost:8088/api`
- **Swagger UI Tổng hợp**: `http://localhost:8088/api/swagger-ui.html`
- **MailHog (Email test)**: `http://localhost:8025`
- **Flutter App**: Chạy `flutter run -d chrome` trong thư mục `nookbook/`, app tự động kết nối tới `http://localhost:8088/api`.
