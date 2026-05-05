-- =====================================================
-- 广记叉烧外卖 - 数据库建表脚本
-- 数据库: shopping_platform
-- 字符集: utf8mb4
-- 引擎: InnoDB
-- =====================================================

DROP TABLE IF EXISTS `review`;
DROP TABLE IF EXISTS `order_item`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `cart`;
DROP TABLE IF EXISTS `goods`;
DROP TABLE IF EXISTS `category`;
DROP TABLE IF EXISTS `sys_user`;
DROP TABLE IF EXISTS `admin`;
DROP TABLE IF EXISTS `role_permission`;
DROP TABLE IF EXISTS `role`;

-- =====================================================
-- 1. 角色表 (RBAC基础)
-- =====================================================
CREATE TABLE `role` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称(超级管理员/普通管理员/订单管理员/商品管理员)',
    `role_key` VARCHAR(50) NOT NULL COMMENT '角色标识键(SUPER_ADMIN/ADMIN/ORDER_ADMIN/GOODS_ADMIN)',
    `description` VARCHAR(200) DEFAULT NULL COMMENT '角色描述',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_key` (`role_key`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- =====================================================
-- 2. 权限表 (模块级权限)
-- =====================================================
CREATE TABLE `role_permission` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '权限ID',
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `module` VARCHAR(50) NOT NULL COMMENT '模块名称(goods/order/user/review/system)',
    `permission` VARCHAR(50) NOT NULL COMMENT '权限标识(view/add/edit/delete)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_role_id` (`role_id`),
    INDEX `idx_module` (`module`),
    CONSTRAINT `fk_permission_role_id` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';

-- =====================================================
-- 3. 管理员表 (后台用户)
-- =====================================================
CREATE TABLE `admin` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
    `username` VARCHAR(50) NOT NULL COMMENT '账号',
    `password` VARCHAR(200) NOT NULL COMMENT '密码(加密)',
    `real_name` VARCHAR(50) DEFAULT NULL COMMENT '真实姓名',
    `avatar` VARCHAR(200) DEFAULT NULL COMMENT '头像URL',
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
    `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(50) DEFAULT NULL COMMENT '最后登录IP',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    INDEX `idx_role_id` (`role_id`),
    INDEX `idx_status` (`status`),
    CONSTRAINT `fk_admin_role_id` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- =====================================================
-- 4. 用户表 (C端用户/顾客)
-- =====================================================
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `nickname` VARCHAR(50) NOT NULL COMMENT '昵称',
    `email` VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `password` VARCHAR(200) DEFAULT NULL COMMENT '密码(加密)',
    `avatar` VARCHAR(200) DEFAULT NULL COMMENT '头像URL',
    `member_level` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '会员等级(GOLD:金牌 SILVER:银牌 NORMAL:普通)',
    `total_amount` DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '累计消费金额',
    `order_count` INT NOT NULL DEFAULT 0 COMMENT '订单总数',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_email` (`email`),
    UNIQUE KEY `uk_phone` (`phone`),
    INDEX `idx_member_level` (`member_level`),
    INDEX `idx_status` (`status`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- =====================================================
-- 5. 商品分类表
-- =====================================================
CREATE TABLE `category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `category_name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `icon` VARCHAR(200) DEFAULT NULL COMMENT '分类图标(emoji或URL)',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_sort_order` (`sort_order`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

-- =====================================================
-- 6. 商品表
-- =====================================================
CREATE TABLE `goods` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '商品ID',
    `goods_code` VARCHAR(20) NOT NULL COMMENT '商品编码(G001/G002...)',
    `goods_name` VARCHAR(100) NOT NULL COMMENT '商品名称',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '商品描述',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `price` DECIMAL(10,2) NOT NULL COMMENT '售价',
    `stock` INT NOT NULL DEFAULT 0 COMMENT '库存数量',
    `monthly_sales` INT NOT NULL DEFAULT 0 COMMENT '月销量',
    `image_url` VARCHAR(500) DEFAULT NULL COMMENT '商品图片URL',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0下架 1上架)',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_goods_code` (`goods_code`),
    INDEX `idx_category_id` (`category_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_goods_name` (`goods_name`),
    INDEX `idx_create_time` (`create_time`),
    CONSTRAINT `fk_goods_category_id` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- =====================================================
-- 7. 订单表
-- =====================================================
CREATE TABLE `orders` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no` VARCHAR(30) NOT NULL COMMENT '订单编号(#202605021234)',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总金额',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '订单状态(PENDING:待接单 MAKING:制作中 DELIVERING:配送中 COMPLETED:已完成 CANCELLED:已取消)',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_create_time` (`create_time`),
    CONSTRAINT `fk_order_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- =====================================================
-- 8. 订单明细表
-- =====================================================
CREATE TABLE `order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `goods_name` VARCHAR(100) NOT NULL COMMENT '商品名称(快照)',
    `price` DECIMAL(10,2) NOT NULL COMMENT '单价(快照)',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `subtotal` DECIMAL(10,2) NOT NULL COMMENT '小计金额',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_goods_id` (`goods_id`),
    CONSTRAINT `fk_item_order_id` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `fk_item_goods_id` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- =====================================================
-- 9. 购物车表
-- =====================================================
CREATE TABLE `cart` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '购物车ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '数量',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_goods_id` (`goods_id`),
    UNIQUE KEY `uk_user_goods` (`user_id`, `goods_id`),
    CONSTRAINT `fk_cart_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_cart_goods_id` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

-- =====================================================
-- 10. 评价表
-- =====================================================
CREATE TABLE `review` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '评价ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `rating` TINYINT NOT NULL COMMENT '评分(1-5)',
    `content` VARCHAR(1000) DEFAULT NULL COMMENT '评价内容',
    `images` VARCHAR(1000) DEFAULT NULL COMMENT '评价图片URLs(JSON数组)',
    `reply` VARCHAR(500) DEFAULT NULL COMMENT '商家回复',
    `reply_time` DATETIME DEFAULT NULL COMMENT '回复时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0删除 1正常)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_goods_id` (`goods_id`),
    INDEX `idx_rating` (`rating`),
    INDEX `idx_create_time` (`create_time`),
    CONSTRAINT `fk_review_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_review_order_id` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
    CONSTRAINT `fk_review_goods_id` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价表';

-- =====================================================
-- 11. 轮播图表
-- =====================================================
CREATE TABLE `biz_banner` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '轮播图ID',
    `title` VARCHAR(100) NOT NULL COMMENT '标题',
    `image_url` VARCHAR(500) NOT NULL COMMENT '图片URL',
    `link_url` VARCHAR(500) DEFAULT NULL COMMENT '跳转链接',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态(0禁用 1启用)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_sort_order` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图表';

-- =====================================================
-- 12. 用户地址表
-- =====================================================
CREATE TABLE `sys_user_address` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '地址ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `name` VARCHAR(50) NOT NULL COMMENT '收货人姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '收货人手机',
    `province` VARCHAR(50) DEFAULT NULL COMMENT '省',
    `city` VARCHAR(50) DEFAULT NULL COMMENT '市',
    `district` VARCHAR(50) DEFAULT NULL COMMENT '区',
    `detail` VARCHAR(200) NOT NULL COMMENT '详细地址',
    `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认(0否 1是)',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    CONSTRAINT `fk_address_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户地址表';

-- =====================================================
-- 13. 商品收藏表
-- =====================================================
CREATE TABLE `sys_user_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `goods_id` BIGINT NOT NULL COMMENT '商品ID',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `version` INT NOT NULL DEFAULT 1 COMMENT '乐观锁版本号',
    `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除(0未删除 1已删除)',
    PRIMARY KEY (`id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_goods_id` (`goods_id`),
    UNIQUE KEY `uk_user_goods` (`user_id`, `goods_id`),
    CONSTRAINT `fk_favorite_user_id` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_favorite_goods_id` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品收藏表';

-- =====================================================
-- 初始化数据: 角色
-- =====================================================
INSERT INTO `role` (`id`, `role_name`, `role_key`, `description`, `status`) VALUES
(1, '超级管理员', 'SUPER_ADMIN', '全模块操作权限', 1),
(2, '普通管理员', 'ADMIN', '商品/订单基础权限', 1),
(3, '订单管理员', 'ORDER_ADMIN', '仅订单模块操作权限', 1),
(4, '商品管理员', 'GOODS_ADMIN', '仅商品模块操作权限', 1);

-- =====================================================
-- 初始化数据: 角色权限 (超级管理员-全权限)
-- =====================================================
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(1, 'goods', 'view'), (1, 'goods', 'add'), (1, 'goods', 'edit'), (1, 'goods', 'delete'),
(1, 'order', 'view'), (1, 'order', 'add'), (1, 'order', 'edit'), (1, 'order', 'delete'),
(1, 'user', 'view'), (1, 'user', 'add'), (1, 'user', 'edit'), (1, 'user', 'delete'),
(1, 'review', 'view'), (1, 'review', 'add'), (1, 'review', 'edit'), (1, 'review', 'delete'),
(1, 'system', 'view'), (1, 'system', 'add'), (1, 'system', 'edit'), (1, 'system', 'delete');

-- =====================================================
-- 初始化数据: 角色权限 (普通管理员)
-- =====================================================
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(2, 'goods', 'view'), (2, 'goods', 'edit'),
(2, 'order', 'view'), (2, 'order', 'edit'),
(2, 'user', 'view'),
(2, 'review', 'view'),
(2, 'system', 'view');

-- =====================================================
-- 初始化数据: 角色权限 (订单管理员)
-- =====================================================
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(3, 'goods', 'view'),
(3, 'order', 'view'), (3, 'order', 'add'), (3, 'order', 'edit'), (3, 'order', 'delete'),
(3, 'user', 'view'),
(3, 'review', 'view');

-- =====================================================
-- 初始化数据: 角色权限 (商品管理员)
-- =====================================================
INSERT INTO `role_permission` (`role_id`, `module`, `permission`) VALUES
(4, 'goods', 'view'), (4, 'goods', 'add'), (4, 'goods', 'edit'), (4, 'goods', 'delete'),
(4, 'order', 'view');

-- =====================================================
-- 初始化数据: 默认管理员
-- =====================================================
INSERT INTO `admin` (`id`, `username`, `password`, `real_name`, `role_id`, `status`) VALUES
(1, 'admin', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', '超级管理员', 1, 1);

-- =====================================================
-- 初始化数据: 商品分类
-- =====================================================
INSERT INTO `category` (`id`, `category_name`, `sort_order`, `status`) VALUES
(1, '叉烧类', 1, 1),
(2, '配菜类', 2, 1),
(3, '汤品类', 3, 1),
(4, '套餐类', 4, 1);

-- =====================================================
-- 初始化数据: 商品
-- =====================================================
INSERT INTO `goods` (`id`, `goods_code`, `goods_name`, `description`, `category_id`, `price`, `stock`, `monthly_sales`, `status`, `sort_order`) VALUES
(1, 'G001', '秘制蜜汁叉烧', '精选梅头肉，炭火慢烤2小时', 1, 48.00, 156, 1256, 1, 1),
(2, 'G002', '招牌脆皮叉烧', '外酥里嫩，酥脆爽口', 1, 58.00, 89, 892, 1, 2),
(3, 'G003', '黑椒牛柳叉烧', '黑椒微辣，口感丰富', 1, 52.00, 67, 456, 1, 3),
(4, 'G004', '白灼生菜', '新鲜时令蔬菜，清爽解腻', 2, 12.00, 320, 2341, 1, 4),
(5, 'G005', '老火例汤', '慢火熬制3小时，营养丰富', 3, 8.00, 200, 3120, 1, 5),
(6, 'G006', '叉烧饭套餐', '叉烧+米饭+例汤+小菜', 4, 38.00, 180, 3567, 1, 6);

-- =====================================================
-- 初始化数据: 用户
-- =====================================================
INSERT INTO `sys_user` (`id`, `nickname`, `email`, `phone`, `password`, `member_level`, `total_amount`, `order_count`, `status`) VALUES
(1, '张三', 'zhangsan@email.com', '13800008888', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'GOLD', 12580.00, 156, 1),
(2, '李四', 'lisi@email.com', '13900006666', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'SILVER', 6320.00, 82, 1),
(3, '王五', 'wangwu@email.com', '13700003333', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'NORMAL', 1200.00, 18, 1),
(4, '赵六', 'zhaoliu@email.com', '13600009999', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'GOLD', 28900.00, 320, 0),
(5, '孙七', 'sunqi@email.com', '13500005555', '$2a$10$u5iwh2WIWRpQ.QVMn2LQQOaCfX1UWeIUC5QzFbxvu99LG9imEOoYC', 'NORMAL', 580.00, 5, 1);
