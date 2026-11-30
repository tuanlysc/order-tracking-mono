-- =====================================================================
--  ORDER TRACKING SYSTEM - DATABASE SCHEMA (MySQL 8.0.16+)
-- =====================================================================
--  Quy ước chung (theo đặc tả) - áp dụng cho MỌI bảng:
--    id          VARCHAR(36)  : UUID (khuyến nghị UUID v7 sinh ở tầng ứng dụng)
--    created_at, created_by, updated_at, updated_by : 4 trường auditing
--    deleted     TINYINT(1)   : xóa mềm (0 = còn, 1 = đã xóa)
--
--  Quyết định thiết kế:
--    * Không dùng ENUM của MySQL. Trạng thái lưu VARCHAR, ứng dụng map bằng
--      @Enumerated(EnumType.STRING) và kiểm soát luồng ở State Machine (service).
--    * Tiền tệ: DECIMAL(15,2)  <->  BigDecimal trong Java.
--    * UNIQUE + xóa mềm: dùng generated column (IF(deleted=0, giá_trị, NULL))
--      để bản ghi đã xóa không chiếm chỗ giá trị unique.
--    * created_by / updated_by KHÔNG đặt FK (tránh vòng phụ thuộc, cho phép
--      NULL = hệ thống tự động).
--    * 1 đơn hàng thuộc 1 seller. Checkout giỏ nhiều shop => tách nhiều đơn.
--    * Bảng order_tracking_logs là append-only: vẫn có đủ cột theo quy ước
--      nhưng ứng dụng không UPDATE/DELETE (nên REVOKE UPDATE, DELETE cho app user).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS order_tracking
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
USE order_tracking;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS notification_queue;
DROP TABLE IF EXISTS order_tracking_logs;
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS carrier_rates;
DROP TABLE IF EXISTS carriers;
DROP TABLE IF EXISTS promotions;
DROP TABLE IF EXISTS cart_items;
DROP TABLE IF EXISTS carts;
DROP TABLE IF EXISTS inventory_reservations;
DROP TABLE IF EXISTS inventories;
DROP TABLE IF EXISTS product_variants;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS addresses;
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS password_reset_tokens;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================================
-- 1. NHÓM NGƯỜI DÙNG & XÁC THỰC
-- =====================================================================

-- 1.1 users: toàn bộ người dùng (người mua, người bán, shipper, nhân viên kho, admin)
CREATE TABLE users (
  id              VARCHAR(36)  NOT NULL,
  email           VARCHAR(255) NULL,
  phone           VARCHAR(15)  NULL,
  password_hash   VARCHAR(255) NOT NULL COMMENT 'BCrypt, không lưu plaintext',
  full_name       VARCHAR(100) NOT NULL,
  role            VARCHAR(20)  NOT NULL COMMENT 'CUSTOMER | SELLER | SHIPPER | WAREHOUSE | ADMIN',
  avatar_url      VARCHAR(500) NULL,
  is_active       TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '0 = bị khóa',
  email_verified  TINYINT(1)   NOT NULL DEFAULT 0,
  phone_verified  TINYINT(1)   NOT NULL DEFAULT 0,
  last_login_at   DATETIME     NULL,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by      VARCHAR(36)  NULL,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by      VARCHAR(36)  NULL,
  deleted         TINYINT(1)   NOT NULL DEFAULT 0,
  email_active    VARCHAR(255) GENERATED ALWAYS AS (IF(deleted = 0, email, NULL)) VIRTUAL,
  phone_active    VARCHAR(15)  GENERATED ALWAYS AS (IF(deleted = 0, phone, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_users_email (email_active),
  UNIQUE KEY uq_users_phone (phone_active),
  KEY idx_users_role (role, is_active),
  CONSTRAINT chk_users_contact CHECK (email IS NOT NULL OR phone IS NOT NULL)
) ENGINE=InnoDB COMMENT='Toàn bộ người dùng hệ thống';

-- 1.2 password_reset_tokens: quên mật khẩu / xác thực
CREATE TABLE password_reset_tokens (
  id          VARCHAR(36)  NOT NULL,
  user_id     VARCHAR(36)  NOT NULL,
  token_hash  VARCHAR(255) NOT NULL COMMENT 'Lưu hash của token, không lưu token gốc',
  purpose     VARCHAR(20)  NOT NULL DEFAULT 'RESET_PASSWORD' COMMENT 'RESET_PASSWORD | VERIFY_EMAIL | VERIFY_PHONE',
  expires_at  DATETIME     NOT NULL,
  used_at     DATETIME     NULL COMMENT 'NULL = chưa dùng',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(36)  NULL,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by  VARCHAR(36)  NULL,
  deleted     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_prt_user (user_id, purpose),
  KEY idx_prt_token (token_hash),
  CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB COMMENT='Token quên mật khẩu / xác thực tài khoản';

-- 1.3 refresh_tokens: phiên đăng nhập (xoay vòng token, logout, phát hiện bị đánh cắp)
CREATE TABLE refresh_tokens (
  id          VARCHAR(36)  NOT NULL,
  user_id     VARCHAR(36)  NOT NULL,
  token_hash  VARCHAR(64)  NOT NULL COMMENT 'SHA-256 (hex) của token, không lưu token gốc',
  expires_at  DATETIME     NOT NULL,
  revoked_at  DATETIME     NULL COMMENT 'NULL = còn hiệu lực. Có giá trị = đã thu hồi (logout, xoay vòng, đổi mật khẩu, khóa tài khoản)',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(36)  NULL,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by  VARCHAR(36)  NULL,
  deleted     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_refresh_token_hash (token_hash),
  KEY idx_refresh_user (user_id, revoked_at),
  CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB COMMENT='Refresh token của người dùng. Access token (JWT) không lưu DB';

-- 1.4 addresses: sổ địa chỉ của người dùng
CREATE TABLE addresses (
  id              VARCHAR(36)  NOT NULL,
  user_id         VARCHAR(36)  NOT NULL,
  label           VARCHAR(50)  NULL COMMENT 'Nhà, Công ty...',
  recipient_name  VARCHAR(100) NOT NULL,
  phone           VARCHAR(15)  NOT NULL,
  province        VARCHAR(100) NOT NULL COMMENT 'Bắt buộc: Tỉnh/Thành phố',
  district        VARCHAR(100) NULL,
  ward            VARCHAR(100) NULL,
  detail          VARCHAR(255) NOT NULL COMMENT 'Số nhà, đường, tòa nhà',
  is_default      TINYINT(1)   NOT NULL DEFAULT 0,
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by      VARCHAR(36)  NULL,
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by      VARCHAR(36)  NULL,
  deleted         TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_addr_user (user_id, deleted),
  CONSTRAINT fk_addr_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB COMMENT='Sổ địa chỉ. Khi đặt hàng sẽ snapshot sang orders';

-- =====================================================================
-- 2. NHÓM SẢN PHẨM & KHO
-- =====================================================================

-- 2.1 categories
CREATE TABLE categories (
  id          VARCHAR(36)  NOT NULL,
  parent_id   VARCHAR(36)  NULL,
  name        VARCHAR(100) NOT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(36)  NULL,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by  VARCHAR(36)  NULL,
  deleted     TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_cat_parent (parent_id),
  CONSTRAINT fk_cat_parent FOREIGN KEY (parent_id) REFERENCES categories (id)
) ENGINE=InnoDB COMMENT='Danh mục sản phẩm (hỗ trợ cây cha-con)';

-- 2.2 products: sản phẩm gốc của người bán
CREATE TABLE products (
  id           VARCHAR(36)  NOT NULL,
  seller_id    VARCHAR(36)  NOT NULL COMMENT 'users.role = SELLER',
  category_id  VARCHAR(36)  NULL,
  name         VARCHAR(255) NOT NULL,
  description  TEXT         NULL,
  brand        VARCHAR(100) NULL,
  is_active    TINYINT(1)   NOT NULL DEFAULT 1,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by   VARCHAR(36)  NULL,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by   VARCHAR(36)  NULL,
  deleted      TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_prod_seller (seller_id, deleted),
  KEY idx_prod_category (category_id),
  FULLTEXT KEY ft_prod_name (name),
  CONSTRAINT fk_prod_seller   FOREIGN KEY (seller_id)   REFERENCES users (id),
  CONSTRAINT fk_prod_category FOREIGN KEY (category_id) REFERENCES categories (id)
) ENGINE=InnoDB COMMENT='Sản phẩm gốc, 1 product : N variants';

-- 2.3 product_variants: biến thể (size/màu/SKU) - nơi lưu giá
CREATE TABLE product_variants (
  id           VARCHAR(36)   NOT NULL,
  product_id   VARCHAR(36)   NOT NULL,
  sku          VARCHAR(100)  NOT NULL,
  size         VARCHAR(50)   NULL,
  color        VARCHAR(50)   NULL,
  price        DECIMAL(15,2) NOT NULL COMMENT 'Giá gốc',
  sale_price   DECIMAL(15,2) NULL COMMENT 'Giá khuyến mãi của sản phẩm (NULL = không KM)',
  weight_gram  INT           NOT NULL DEFAULT 0 COMMENT 'Dùng tính phí ship',
  image_url    VARCHAR(500)  NULL,
  is_active    TINYINT(1)    NOT NULL DEFAULT 1,
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by   VARCHAR(36)   NULL,
  updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by   VARCHAR(36)   NULL,
  deleted      TINYINT(1)    NOT NULL DEFAULT 0,
  sku_active   VARCHAR(100)  GENERATED ALWAYS AS (IF(deleted = 0, sku, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_variant_sku (sku_active),
  KEY idx_variant_product (product_id),
  CONSTRAINT fk_variant_product FOREIGN KEY (product_id) REFERENCES products (id),
  CONSTRAINT chk_variant_price  CHECK (price >= 0),
  CONSTRAINT chk_variant_sale   CHECK (sale_price IS NULL OR (sale_price >= 0 AND sale_price <= price)),
  CONSTRAINT chk_variant_weight CHECK (weight_gram >= 0)
) ENGINE=InnoDB COMMENT='Biến thể sản phẩm. Giá là BigDecimal ở Java';

-- 2.4 inventories: tồn kho, 1 record / 1 variant
CREATE TABLE inventories (
  id                   VARCHAR(36) NOT NULL,
  variant_id           VARCHAR(36) NOT NULL,
  quantity_in_stock    INT         NOT NULL DEFAULT 0 COMMENT 'Tồn kho vật lý',
  quantity_reserved    INT         NOT NULL DEFAULT 0 COMMENT 'Đang giữ cho đơn chưa chốt. Khả dụng = in_stock - reserved',
  low_stock_threshold  INT         NOT NULL DEFAULT 10,
  version              BIGINT      NOT NULL DEFAULT 0 COMMENT 'Optimistic lock (@Version)',
  created_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by           VARCHAR(36) NULL,
  updated_at           DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by           VARCHAR(36) NULL,
  deleted              TINYINT(1)  NOT NULL DEFAULT 0,
  variant_active       VARCHAR(36) GENERATED ALWAYS AS (IF(deleted = 0, variant_id, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_inventory_variant (variant_active),
  CONSTRAINT fk_inventory_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id),
  CONSTRAINT chk_inventory_stock    CHECK (quantity_in_stock >= 0),
  CONSTRAINT chk_inventory_reserved CHECK (quantity_reserved >= 0 AND quantity_reserved <= quantity_in_stock)
) ENGINE=InnoDB COMMENT='Tồn kho. Cập nhật bằng SELECT ... FOR UPDATE hoặc @Version';

-- =====================================================================
-- 3. NHÓM GIỎ HÀNG & KHUYẾN MÃI
-- =====================================================================

-- 3.1 carts: 1 user = 1 giỏ đang dùng
CREATE TABLE carts (
  id           VARCHAR(36) NOT NULL,
  user_id      VARCHAR(36) NOT NULL,
  created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by   VARCHAR(36) NULL,
  updated_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by   VARCHAR(36) NULL,
  deleted      TINYINT(1)  NOT NULL DEFAULT 0,
  user_active  VARCHAR(36) GENERATED ALWAYS AS (IF(deleted = 0, user_id, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_cart_user (user_active),
  CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB COMMENT='Giỏ hàng, phục vụ người mua';

-- 3.2 cart_items
CREATE TABLE cart_items (
  id          VARCHAR(36) NOT NULL,
  cart_id     VARCHAR(36) NOT NULL,
  variant_id  VARCHAR(36) NOT NULL,
  quantity    INT         NOT NULL,
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(36) NULL,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by  VARCHAR(36) NULL,
  deleted     TINYINT(1)  NOT NULL DEFAULT 0,
  active_key  VARCHAR(80) GENERATED ALWAYS AS (IF(deleted = 0, CONCAT(cart_id, ':', variant_id), NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_cart_item (active_key),
  KEY idx_cart_item_variant (variant_id),
  CONSTRAINT fk_cart_item_cart    FOREIGN KEY (cart_id)    REFERENCES carts (id),
  CONSTRAINT fk_cart_item_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id),
  CONSTRAINT chk_cart_item_qty CHECK (quantity > 0)
) ENGINE=InnoDB COMMENT='Thêm trùng variant thì cộng dồn quantity (upsert)';

-- 3.3 promotions: chương trình giảm giá / voucher
CREATE TABLE promotions (
  id               VARCHAR(36)   NOT NULL,
  seller_id        VARCHAR(36)   NULL COMMENT 'NULL = khuyến mãi toàn sàn, có giá trị = của shop',
  code             VARCHAR(50)   NOT NULL,
  name             VARCHAR(255)  NOT NULL,
  discount_type    VARCHAR(10)   NOT NULL COMMENT 'PERCENT | FIXED',
  discount_value   DECIMAL(15,2) NOT NULL,
  max_discount     DECIMAL(15,2) NULL COMMENT 'Trần giảm khi PERCENT',
  min_order_value  DECIMAL(15,2) NOT NULL DEFAULT 0,
  start_at         DATETIME      NOT NULL,
  end_at           DATETIME      NOT NULL,
  usage_limit      INT           NULL COMMENT 'NULL = không giới hạn',
  used_count       INT           NOT NULL DEFAULT 0,
  is_active        TINYINT(1)    NOT NULL DEFAULT 1,
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by       VARCHAR(36)   NULL,
  updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by       VARCHAR(36)   NULL,
  deleted          TINYINT(1)    NOT NULL DEFAULT 0,
  code_active      VARCHAR(50)   GENERATED ALWAYS AS (IF(deleted = 0, code, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_promo_code (code_active),
  KEY idx_promo_period (is_active, start_at, end_at),
  CONSTRAINT fk_promo_seller FOREIGN KEY (seller_id) REFERENCES users (id),
  CONSTRAINT chk_promo_value  CHECK (discount_value > 0),
  CONSTRAINT chk_promo_period CHECK (end_at > start_at),
  CONSTRAINT chk_promo_usage  CHECK (usage_limit IS NULL OR used_count <= usage_limit)
) ENGINE=InnoDB COMMENT='Chương trình giảm giá';

-- =====================================================================
-- 4. NHÓM VẬN CHUYỂN
-- =====================================================================

-- 4.1 carriers
CREATE TABLE carriers (
  id            VARCHAR(36)  NOT NULL,
  code          VARCHAR(20)  NOT NULL COMMENT 'GHN | GHTK | VIETTEL_POST | JT',
  name          VARCHAR(100) NOT NULL,
  api_endpoint  VARCHAR(255) NULL,
  is_active     TINYINT(1)   NOT NULL DEFAULT 1,
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by    VARCHAR(36)  NULL,
  updated_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by    VARCHAR(36)  NULL,
  deleted       TINYINT(1)   NOT NULL DEFAULT 0,
  code_active   VARCHAR(20)  GENERATED ALWAYS AS (IF(deleted = 0, code, NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_carrier_code (code_active)
) ENGINE=InnoDB COMMENT='Đơn vị vận chuyển';

-- 4.2 carrier_rates: bảng giá & thời gian giao theo vùng -> dùng để auto-assign carrier và tính ETA
CREATE TABLE carrier_rates (
  id                 VARCHAR(36)   NOT NULL,
  carrier_id         VARCHAR(36)   NOT NULL,
  region             VARCHAR(20)   NOT NULL COMMENT 'Vùng đến: NORTH | CENTRAL | SOUTH',
  base_fee           DECIMAL(15,2) NOT NULL COMMENT 'Phí cơ bản cho base_weight_gram đầu tiên',
  base_weight_gram   INT           NOT NULL DEFAULT 500,
  extra_fee_per_step DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Phụ phí mỗi bước extra_step_gram vượt mức',
  extra_step_gram    INT           NOT NULL DEFAULT 500,
  min_delivery_days  INT           NOT NULL,
  max_delivery_days  INT           NOT NULL,
  created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by         VARCHAR(36)   NULL,
  updated_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by         VARCHAR(36)   NULL,
  deleted            TINYINT(1)    NOT NULL DEFAULT 0,
  active_key         VARCHAR(60)   GENERATED ALWAYS AS (IF(deleted = 0, CONCAT(carrier_id, ':', region), NULL)) VIRTUAL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_carrier_region (active_key),
  CONSTRAINT fk_rate_carrier FOREIGN KEY (carrier_id) REFERENCES carriers (id),
  CONSTRAINT chk_rate_days CHECK (min_delivery_days > 0 AND max_delivery_days >= min_delivery_days)
) ENGINE=InnoDB COMMENT='Phí ship và số ngày giao theo carrier + vùng';

-- =====================================================================
-- 5. NHÓM ĐƠN HÀNG (CORE)
-- =====================================================================

-- 5.1 orders
CREATE TABLE orders (
  id                  VARCHAR(36)   NOT NULL,
  order_code          VARCHAR(30)   NOT NULL COMMENT 'Mã hiển thị, VD: ORD-20261122-000123',
  tracking_number     VARCHAR(50)   NULL COMMENT 'Mã vận đơn, sinh khi gán carrier',
  customer_id         VARCHAR(36)   NOT NULL,
  seller_id           VARCHAR(36)   NOT NULL,
  carrier_id          VARCHAR(36)   NULL,
  shipper_id          VARCHAR(36)   NULL COMMENT 'users.role = SHIPPER, gán khi lấy hàng',
  promotion_id        VARCHAR(36)   NULL,

  status              VARCHAR(30)   NOT NULL DEFAULT 'PENDING'
                      COMMENT 'AWAITING_PAYMENT | PENDING | CONFIRMED | PICKING | SHIPPING | DELIVERED | FAILED | REATTEMPT | RETURNING | RETURNED | CANCELLED',
  payment_method      VARCHAR(20)   NOT NULL COMMENT 'COD | VNPAY | MOMO | STRIPE',
  payment_status      VARCHAR(20)   NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID | PAID | FAILED | REFUNDED',

  -- Giá trị đơn: tính 1 lần lúc tạo đơn, KHÔNG UPDATE sau đó
  subtotal            DECIMAL(15,2) NOT NULL COMMENT 'Tổng tiền hàng (theo giá bán tại thời điểm đặt)',
  discount_total      DECIMAL(15,2) NOT NULL DEFAULT 0,
  shipping_fee        DECIMAL(15,2) NOT NULL DEFAULT 0,
  grand_total         DECIMAL(15,2) NOT NULL COMMENT '= subtotal - discount_total + shipping_fee',
  total_weight_gram   INT           NOT NULL DEFAULT 0,

  -- Snapshot địa chỉ nhận hàng
  ship_recipient_name VARCHAR(100)  NOT NULL,
  ship_phone          VARCHAR(15)   NOT NULL,
  ship_province       VARCHAR(100)  NOT NULL,
  ship_district       VARCHAR(100)  NULL,
  ship_ward           VARCHAR(100)  NULL,
  ship_detail         VARCHAR(255)  NOT NULL,
  ship_region         VARCHAR(20)   NULL COMMENT 'NORTH | CENTRAL | SOUTH, suy ra từ tỉnh để chọn carrier_rates',

  note                VARCHAR(500)  NULL,
  cancel_reason       VARCHAR(500)  NULL,
  delivery_attempts   INT           NOT NULL DEFAULT 0 COMMENT 'Số lần giao thất bại, giới hạn REATTEMPT',
  estimated_delivery  DATE          NULL,
  payment_expires_at  DATETIME      NULL COMMENT 'Hạn thanh toán online, quá hạn thì hủy + nhả hàng',

  confirmed_at        DATETIME      NULL,
  shipped_at          DATETIME      NULL,
  delivered_at        DATETIME      NULL,
  cancelled_at        DATETIME      NULL,

  created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by          VARCHAR(36)   NULL,
  updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by          VARCHAR(36)   NULL,
  deleted             TINYINT(1)    NOT NULL DEFAULT 0,

  PRIMARY KEY (id),
  UNIQUE KEY uq_order_code (order_code),
  UNIQUE KEY uq_order_tracking (tracking_number),
  KEY idx_order_customer (customer_id, created_at),
  KEY idx_order_seller   (seller_id, status, created_at),
  KEY idx_order_shipper  (shipper_id, status),
  KEY idx_order_status   (status, created_at),
  KEY idx_order_awaiting (status, payment_expires_at),
  CONSTRAINT fk_order_customer  FOREIGN KEY (customer_id)  REFERENCES users (id),
  CONSTRAINT fk_order_seller    FOREIGN KEY (seller_id)    REFERENCES users (id),
  CONSTRAINT fk_order_carrier   FOREIGN KEY (carrier_id)   REFERENCES carriers (id),
  CONSTRAINT fk_order_shipper   FOREIGN KEY (shipper_id)   REFERENCES users (id),
  CONSTRAINT fk_order_promotion FOREIGN KEY (promotion_id) REFERENCES promotions (id),
  CONSTRAINT chk_order_money  CHECK (subtotal >= 0 AND discount_total >= 0 AND shipping_fee >= 0 AND grand_total >= 0),
  CONSTRAINT chk_order_total  CHECK (grand_total = subtotal - discount_total + shipping_fee),
  CONSTRAINT chk_order_attempt CHECK (delivery_attempts >= 0)
) ENGINE=InnoDB COMMENT='Đơn hàng. Snapshot địa chỉ, tổng tiền bất biến';

-- 5.2 order_items: snapshot bất biến, không UPDATE sau khi tạo
CREATE TABLE order_items (
  id               VARCHAR(36)   NOT NULL,
  order_id         VARCHAR(36)   NOT NULL,
  variant_id       VARCHAR(36)   NOT NULL COMMENT 'Chỉ để tra cứu, dữ liệu hiển thị lấy từ snapshot',
  product_name     VARCHAR(255)  NOT NULL COMMENT 'Snapshot',
  variant_info     VARCHAR(100)  NULL COMMENT 'Snapshot, VD: Size 42 - Đen',
  sku              VARCHAR(100)  NOT NULL COMMENT 'Snapshot',
  image_url        VARCHAR(500)  NULL COMMENT 'Snapshot',
  weight_gram      INT           NOT NULL DEFAULT 0 COMMENT 'Snapshot',
  original_price   DECIMAL(15,2) NOT NULL COMMENT 'Giá gốc tại thời điểm đặt',
  unit_price       DECIMAL(15,2) NOT NULL COMMENT 'Giá bán thực tế (đã tính sale_price)',
  quantity         INT           NOT NULL,
  discount_amount  DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Phần voucher phân bổ cho dòng này',
  line_total       DECIMAL(15,2) NOT NULL COMMENT '= unit_price * quantity - discount_amount',
  created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by       VARCHAR(36)   NULL,
  updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by       VARCHAR(36)   NULL,
  deleted          TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_item_order (order_id),
  KEY idx_item_variant (variant_id),
  CONSTRAINT fk_item_order   FOREIGN KEY (order_id)   REFERENCES orders (id),
  CONSTRAINT fk_item_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id),
  CONSTRAINT chk_item_qty   CHECK (quantity > 0),
  CONSTRAINT chk_item_price CHECK (original_price >= 0 AND unit_price >= 0 AND discount_amount >= 0),
  CONSTRAINT chk_item_total CHECK (line_total = unit_price * quantity - discount_amount)
) ENGINE=InnoDB COMMENT='Chi tiết đơn hàng, snapshot tên và giá lúc đặt';

-- 5.3 inventory_reservations: giữ hàng theo từng đơn (để hết hạn biết trả lại bao nhiêu cho đơn nào)
CREATE TABLE inventory_reservations (
  id          VARCHAR(36) NOT NULL,
  order_id    VARCHAR(36) NOT NULL,
  variant_id  VARCHAR(36) NOT NULL,
  quantity    INT         NOT NULL,
  status      VARCHAR(15) NOT NULL DEFAULT 'HELD' COMMENT 'HELD | COMMITTED | RELEASED',
  expires_at  DATETIME    NULL COMMENT 'Chỉ có với đơn thanh toán online, COD thì NULL',
  created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by  VARCHAR(36) NULL,
  updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by  VARCHAR(36) NULL,
  deleted     TINYINT(1)  NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_resv_order (order_id),
  KEY idx_resv_expire (status, expires_at),
  KEY idx_resv_variant (variant_id),
  CONSTRAINT fk_resv_order   FOREIGN KEY (order_id)   REFERENCES orders (id),
  CONSTRAINT fk_resv_variant FOREIGN KEY (variant_id) REFERENCES product_variants (id),
  CONSTRAINT chk_resv_qty CHECK (quantity > 0)
) ENGINE=InnoDB COMMENT='Giữ hàng tạm theo từng đơn';

-- =====================================================================
-- 6. NHÓM THANH TOÁN
-- =====================================================================

CREATE TABLE payments (
  id                      VARCHAR(36)   NOT NULL,
  order_id                VARCHAR(36)   NOT NULL,
  amount                  DECIMAL(15,2) NOT NULL,
  method                  VARCHAR(20)   NOT NULL COMMENT 'COD | VNPAY | MOMO | STRIPE',
  status                  VARCHAR(15)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING | SUCCESS | FAILED | REFUNDED',
  gateway_transaction_id  VARCHAR(100)  NULL COMMENT 'Mã GD từ cổng thanh toán, UNIQUE để webhook gọi lặp không tạo trùng',
  gateway_response        JSON          NULL COMMENT 'Toàn bộ payload webhook để đối soát',
  paid_at                 DATETIME      NULL,
  created_at              DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by              VARCHAR(36)   NULL,
  updated_at              DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by              VARCHAR(36)   NULL,
  deleted                 TINYINT(1)    NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_payment_gateway_txn (gateway_transaction_id),
  KEY idx_payment_order (order_id, status),
  CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (id),
  CONSTRAINT chk_payment_amount CHECK (amount > 0)
) ENGINE=InnoDB COMMENT='Nhiều lần thanh toán / 1 đơn';

-- =====================================================================
-- 7. NHÓM TRACKING & THÔNG BÁO
-- =====================================================================

-- 7.1 order_tracking_logs: APPEND-ONLY (dùng cho timeline "Hành trình đơn hàng")
CREATE TABLE order_tracking_logs (
  id           VARCHAR(36)   NOT NULL,
  order_id     VARCHAR(36)   NOT NULL,
  from_status  VARCHAR(30)   NULL,
  to_status    VARCHAR(30)   NOT NULL,
  title        VARCHAR(255)  NULL COMMENT 'Dòng hiển thị trên timeline, VD: Đơn hàng đã rời kho phân loại',
  location     VARCHAR(255)  NULL COMMENT 'Vị trí dạng text, VD: Kho Q.9, Trạm trung chuyển Thủ Đức',
  latitude     DECIMAL(10,8) NULL,
  longitude    DECIMAL(11,8) NULL,
  note         TEXT          NULL COMMENT 'Ghi chú / lý do FAILED, RETURNING...',
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Thời điểm xảy ra sự kiện',
  created_by   VARCHAR(36)   NULL COMMENT 'Ai thay đổi. NULL = hệ thống tự động',
  updated_at   DATETIME      NULL COMMENT 'Luôn NULL, giữ cột để đúng quy ước chung',
  updated_by   VARCHAR(36)   NULL COMMENT 'Luôn NULL',
  deleted      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT 'Luôn 0',
  PRIMARY KEY (id),
  KEY idx_tracking_order (order_id, created_at DESC),
  KEY idx_tracking_created_by (created_by),
  CONSTRAINT fk_tracking_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE=InnoDB COMMENT='Audit trail bất biến. Ghi cùng transaction với việc đổi orders.status';

-- 7.2 notification_queue: hàng đợi cho schedule job (không dùng Kafka)
CREATE TABLE notification_queue (
  id             VARCHAR(36)  NOT NULL,
  order_id       VARCHAR(36)  NOT NULL,
  user_id        VARCHAR(36)  NOT NULL COMMENT 'Người nhận',
  type           VARCHAR(30)  NOT NULL COMMENT 'ORDER_CONFIRMED | ORDER_SHIPPING | ORDER_DELIVERED | ORDER_FAILED | ORDER_CANCELLED',
  channel        VARCHAR(10)  NOT NULL DEFAULT 'EMAIL' COMMENT 'EMAIL | SMS',
  recipient      VARCHAR(255) NOT NULL COMMENT 'Email hoặc số điện thoại tại thời điểm tạo',
  subject        VARCHAR(255) NULL,
  payload        JSON         NULL COMMENT 'Dữ liệu render template (mã đơn, tracking number...)',
  status         VARCHAR(15)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING | PROCESSING | SENT | FAILED',
  retry_count    INT          NOT NULL DEFAULT 0 COMMENT 'Tối đa 3',
  next_retry_at  DATETIME     NULL,
  sent_at        DATETIME     NULL,
  error_message  TEXT         NULL,
  created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  created_by     VARCHAR(36)  NULL,
  updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updated_by     VARCHAR(36)  NULL,
  deleted        TINYINT(1)   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_notif_pick (status, next_retry_at, created_at),
  KEY idx_notif_order (order_id),
  CONSTRAINT fk_notif_order FOREIGN KEY (order_id) REFERENCES orders (id),
  CONSTRAINT fk_notif_user  FOREIGN KEY (user_id)  REFERENCES users (id),
  CONSTRAINT chk_notif_retry CHECK (retry_count >= 0 AND retry_count <= 3)
) ENGINE=InnoDB COMMENT='Job chạy định kỳ: SELECT ... WHERE status IN (PENDING, FAILED) AND retry_count < 3 FOR UPDATE SKIP LOCKED';

-- =====================================================================
-- 8. DỮ LIỆU KHỞI TẠO (SEED)
-- =====================================================================

INSERT INTO carriers (id, code, name) VALUES
  (UUID(), 'GHN',          'Giao Hàng Nhanh'),
  (UUID(), 'GHTK',         'Giao Hàng Tiết Kiệm'),
  (UUID(), 'VIETTEL_POST', 'Viettel Post'),
  (UUID(), 'JT',           'J&T Express');

-- Bảng giá mẫu: 3 vùng cho mỗi carrier (giá và thời gian chỉ mang tính minh họa)
INSERT INTO carrier_rates
  (id, carrier_id, region, base_fee, base_weight_gram, extra_fee_per_step, extra_step_gram, min_delivery_days, max_delivery_days)
SELECT UUID(), c.id, r.region,
       r.base_fee + CASE c.code WHEN 'GHTK' THEN -3000 WHEN 'GHN' THEN 2000 ELSE 0 END,
       500, 5000, 500, r.min_days, r.max_days
FROM carriers c
JOIN (
  SELECT 'SOUTH'   AS region, 22000 AS base_fee, 1 AS min_days, 2 AS max_days
  UNION ALL SELECT 'CENTRAL', 30000, 2, 4
  UNION ALL SELECT 'NORTH',   35000, 3, 5
) r;

-- =====================================================================
-- 9. PHÂN QUYỀN DB (khuyến nghị chạy tay trên môi trường thật)
-- =====================================================================
-- REVOKE UPDATE, DELETE ON order_tracking.order_tracking_logs FROM 'app_user'@'%';
