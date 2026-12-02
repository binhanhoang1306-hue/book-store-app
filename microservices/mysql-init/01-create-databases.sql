CREATE DATABASE IF NOT EXISTS nookbook_users CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS nookbook_catalog CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS nookbook_cart CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS nookbook_orders CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS nookbook_engagement CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON nookbook_users.* TO 'user'@'%';
GRANT ALL PRIVILEGES ON nookbook_catalog.* TO 'user'@'%';
GRANT ALL PRIVILEGES ON nookbook_cart.* TO 'user'@'%';
GRANT ALL PRIVILEGES ON nookbook_orders.* TO 'user'@'%';
GRANT ALL PRIVILEGES ON nookbook_engagement.* TO 'user'@'%';
FLUSH PRIVILEGES;
