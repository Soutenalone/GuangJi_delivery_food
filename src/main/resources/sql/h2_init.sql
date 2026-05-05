-- H2兼容的建表脚本 (开发测试用)
-- 使用下划线命名以匹配MyBatis-Plus驼峰转换

DROP TABLE IF EXISTS `role_permission`;
DROP TABLE IF EXISTS `role`;
DROP TABLE IF EXISTS `admin`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `cart`;
DROP TABLE IF EXISTS `goods`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `sys_user_address`;
DROP TABLE IF EXISTS `sys_user_favorite`;
DROP TABLE IF EXISTS `biz_banner`;

CREATE TABLE `role` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `role_name` VARCHAR(50) NOT NULL,
    `role_key` VARCHAR(50) NOT NULL,
    `description` VARCHAR(200),
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `role_permission` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `role_id` BIGINT NOT NULL,
    `module` VARCHAR(50) NOT NULL,
    `permission` VARCHAR(50) NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `admin` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL,
    `password` VARCHAR(200) NOT NULL,
    `real_name` VARCHAR(50),
    `avatar` VARCHAR(200),
    `role_id` BIGINT NOT NULL,
    `status` TINYINT NOT NULL DEFAULT 1,
    `last_login_time` TIMESTAMP,
    `last_login_ip` VARCHAR(50),
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `sys_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `nickname` VARCHAR(50) NOT NULL,
    `email` VARCHAR(100),
    `phone` VARCHAR(20),
    `password` VARCHAR(200),
    `avatar` VARCHAR(200),
    `member_level` VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    `order_count` INT NOT NULL DEFAULT 0,
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `category` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `category_name` VARCHAR(50) NOT NULL,
    `icon` VARCHAR(200) DEFAULT NULL,
    `sort_order` INT NOT NULL DEFAULT 0,
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `goods` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `goods_code` VARCHAR(20) NOT NULL,
    `goods_name` VARCHAR(100) NOT NULL,
    `description` VARCHAR(500),
    `category_id` BIGINT NOT NULL,
    `price` DECIMAL(10,2) NOT NULL,
    `stock` INT NOT NULL DEFAULT 0,
    `monthly_sales` INT NOT NULL DEFAULT 0,
    `image_url` VARCHAR(500),
    `status` TINYINT NOT NULL DEFAULT 1,
    `sort_order` INT NOT NULL DEFAULT 0,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `orders` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_no` VARCHAR(30) NOT NULL,
    `user_id` BIGINT NOT NULL,
    `total_amount` DECIMAL(10,2) NOT NULL,
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    `remark` VARCHAR(500),
    `address_id` BIGINT,
    `recipient_name` VARCHAR(50),
    `recipient_phone` VARCHAR(20),
    `recipient_address` VARCHAR(500),
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `order_item` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `goods_name` VARCHAR(100) NOT NULL,
    `price` DECIMAL(10,2) NOT NULL,
    `quantity` INT NOT NULL DEFAULT 1,
    `subtotal` DECIMAL(10,2) NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `cart` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `quantity` INT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `review` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `order_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `rating` TINYINT NOT NULL,
    `content` VARCHAR(1000),
    `images` VARCHAR(1000),
    `reply` VARCHAR(500),
    `reply_time` TIMESTAMP,
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `biz_banner` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `title` VARCHAR(100) NOT NULL,
    `image_url` VARCHAR(500) NOT NULL,
    `link_url` VARCHAR(500) DEFAULT NULL,
    `sort_order` INT NOT NULL DEFAULT 0,
    `status` TINYINT NOT NULL DEFAULT 1,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `sys_user_address` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `name` VARCHAR(50) NOT NULL,
    `phone` VARCHAR(20) NOT NULL,
    `province` VARCHAR(50) DEFAULT NULL,
    `city` VARCHAR(50) DEFAULT NULL,
    `district` VARCHAR(50) DEFAULT NULL,
    `detail` VARCHAR(200) NOT NULL,
    `is_default` TINYINT NOT NULL DEFAULT 0,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE `sys_user_favorite` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL,
    `goods_id` BIGINT NOT NULL,
    `create_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `version` INT NOT NULL DEFAULT 1,
    `deleted` TINYINT NOT NULL DEFAULT 0
);

-- 二级索引
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_order_no ON orders(order_no);
CREATE INDEX idx_cart_user_id ON cart(user_id);
CREATE INDEX idx_cart_goods_id ON cart(goods_id);
CREATE INDEX idx_goods_category_id ON goods(category_id);
CREATE INDEX idx_goods_goods_code ON goods(goods_code);
CREATE INDEX idx_order_item_order_id ON order_item(order_id);
CREATE INDEX idx_order_item_goods_id ON order_item(goods_id);
CREATE INDEX idx_sys_user_phone ON sys_user(phone);
CREATE INDEX idx_sys_user_address_user_id ON sys_user_address(user_id);
CREATE INDEX idx_sys_user_favorite_user_id ON sys_user_favorite(user_id);
CREATE INDEX idx_sys_user_favorite_goods_id ON sys_user_favorite(goods_id);
CREATE INDEX idx_review_user_id ON review(user_id);
CREATE INDEX idx_review_order_id ON review(order_id);
CREATE INDEX idx_review_goods_id ON review(goods_id);
CREATE INDEX idx_role_permission_role_id ON role_permission(role_id);
CREATE INDEX idx_admin_role_id ON admin(role_id);
CREATE INDEX idx_admin_username ON admin(username);

-- 初始化角色
INSERT INTO `role` (`id`, `role_name`, `role_key`, `description`, `status`) VALUES
(1, '超级管理员', 'SUPER_ADMIN', '全模块操作权限', 1),
(2, '普通管理员', 'ADMIN', '商品/订单基础权限', 1),
(3, '订单管理员', 'ORDER_ADMIN', '仅订单模块操作权限', 1),
(4, '商品管理员', 'GOODS_ADMIN', '仅商品模块操作权限', 1);

-- 初始化角色权限(超级管理员)
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(1, 'goods', 'view'), (1, 'goods', 'add'), (1, 'goods', 'edit'), (1, 'goods', 'delete'),
(1, 'order', 'view'), (1, 'order', 'add'), (1, 'order', 'edit'), (1, 'order', 'delete'),
(1, 'user', 'view'), (1, 'user', 'add'), (1, 'user', 'edit'), (1, 'user', 'delete'),
(1, 'review', 'view'), (1, 'review', 'add'), (1, 'review', 'edit'), (1, 'review', 'delete'),
(1, 'system', 'view'), (1, 'system', 'add'), (1, 'system', 'edit'), (1, 'system', 'delete');

-- 初始化角色权限(普通管理员)
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(2, 'goods', 'view'), (2, 'goods', 'edit'),
(2, 'order', 'view'), (2, 'order', 'edit'),
(2, 'user', 'view'),
(2, 'review', 'view'),
(2, 'system', 'view');

-- 初始化角色权限(订单管理员)
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(3, 'goods', 'view'),
(3, 'order', 'view'), (3, 'order', 'add'), (3, 'order', 'edit'), (3, 'order', 'delete'),
(3, 'user', 'view'),
(3, 'review', 'view');

-- 初始化角色权限(商品管理员)
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(4, 'goods', 'view'), (4, 'goods', 'add'), (4, 'goods', 'edit'), (4, 'goods', 'delete'),
(4, 'order', 'view');

-- 默认管理员 (password: 123)
INSERT INTO `admin` (`id`, `username`, `password`, `real_name`, `role_id`, `status`) VALUES
(1, 'admin', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', '超级管理员', 1, 1);

-- 初始化分类
INSERT INTO `category` (`id`, `category_name`, `icon`, `sort_order`, `status`) VALUES
(1, '叉烧类', 'chashao', 1, 1),
(2, '配菜类', 'peicai', 2, 1),
(3, '汤品类', 'tangpin', 3, 1),
(4, '套餐类', 'taocan', 4, 1);

-- 初始化商品
INSERT INTO `goods` (`id`, `goods_code`, `goods_name`, `description`, `category_id`, `price`, `stock`, `monthly_sales`, `status`, `sort_order`) VALUES
(1, 'G001', '秘制蜜汁叉烧', '精选梅头肉，炭火慢烤2小时', 1, 48.00, 156, 1256, 1, 1),
(2, 'G002', '招牌脆皮叉烧', '外酥里嫩，酥脆爽口', 1, 58.00, 89, 892, 1, 2),
(3, 'G003', '黑椒牛柳叉烧', '黑椒微辣，口感丰富', 1, 52.00, 67, 456, 1, 3),
(4, 'G004', '白灼生菜', '新鲜时令蔬菜，清爽解腻', 2, 12.00, 320, 2341, 1, 4),
(5, 'G005', '老火例汤', '慢火熬制3小时，营养丰富', 3, 8.00, 200, 3120, 1, 5),
(6, 'G006', '叉烧饭套餐', '叉烧+米饭+例汤+小菜', 4, 38.00, 180, 3567, 1, 6);

-- 初始化轮播图
INSERT INTO `biz_banner` (`id`, `title`, `image_url`, `sort_order`, `status`) VALUES
(1, '传承三十年 · 正宗广式烧腊', 'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=1200&h=400&fit=crop', 1, 1),
(2, '现烧现卖 · 新鲜直达', 'https://images.unsplash.com/photo-1544025162-d76694265947?w=1200&h=400&fit=crop', 2, 1),
(3, '新用户专享 · 满50减10元', 'https://images.unsplash.com/photo-1555126634-323283e090fa?w=1200&h=400&fit=crop', 3, 1);

-- 初始化用户
INSERT INTO `sys_user` (`id`, `nickname`, `email`, `phone`, `password`, `member_level`, `total_amount`, `order_count`, `status`) VALUES
(1, '张三', 'zhangsan@email.com', '13800008888', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'GOLD', 12580.00, 156, 1),
(2, '李四', 'lisi@email.com', '13900006666', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'SILVER', 6320.00, 82, 1),
(3, '王五', 'wangwu@email.com', '13700003333', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'NORMAL', 1200.00, 18, 1),
(4, '赵六', 'zhaoliu@email.com', '13600009999', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'GOLD', 28900.00, 320, 0),
(5, '孙七', 'sunqi@email.com', '13500005555', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'NORMAL', 580.00, 5, 1);

-- 初始化用户地址
INSERT INTO `sys_user_address` (`id`, `user_id`, `name`, `phone`, `province`, `city`, `district`, `detail`, `is_default`) VALUES
(1, 1, '张三', '13800008888', '广东省', '广州市', '天河区', '天河路385号太古汇商场B座2201室', 1);
