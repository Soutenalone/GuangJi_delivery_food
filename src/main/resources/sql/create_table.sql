-- =====================================================
-- 广记叉烧外卖 - 数据库建表脚本
-- 数据库: shopping_platform
-- 字符集: utf8mb4
-- 引擎: InnoDB
-- 版本: 1.0.0
-- 日期: 2026-05-07
-- =====================================================
-- 注意：此文件仅包含纯表结构，无任何INSERT/UPDATE/DELETE数据语句
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =====================================================
-- 1. 管理员表
-- =====================================================
DROP TABLE IF EXISTS `admin`;
CREATE TABLE `admin` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '管理员 ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码（加密存储）',
  `nickname` varchar(50) DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像 URL',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `role_id` int DEFAULT '1',
  `status` tinyint DEFAULT '1' COMMENT '状态 0-禁用 1-正常',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  KEY `idx_username` (`username`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员表';

-- =====================================================
-- 2. 角色表
-- =====================================================
DROP TABLE IF EXISTS `role`;
CREATE TABLE `role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_name` varchar(50) NOT NULL COMMENT '角色名称',
  `role_key` varchar(50) NOT NULL COMMENT '角色标识',
  `description` varchar(255) DEFAULT NULL COMMENT '描述',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态 1启用 0禁用',
  `version` int NOT NULL DEFAULT '1' COMMENT '乐观锁',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_key` (`role_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色表';

-- =====================================================
-- 3. 角色权限关联表
-- =====================================================
DROP TABLE IF EXISTS `role_permission`;
CREATE TABLE `role_permission` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `module` varchar(50) NOT NULL DEFAULT '',
  `action` varchar(50) NOT NULL DEFAULT '',
  `permission_key` varchar(100) NOT NULL COMMENT '权限标识',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色权限关联表';

-- =====================================================
-- 4. 用户表
-- =====================================================
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '用户 ID',
  `username` varchar(50) DEFAULT NULL COMMENT '用户名（第三方登录时为空）',
  `password` varchar(100) DEFAULT NULL COMMENT '密码（加密存储，第三方登录为空）',
  `nickname` varchar(50) NOT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像 URL',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `vip_level` tinyint DEFAULT '0' COMMENT '会员等级 0-普通会员 1-白银 2-黄金 3-钻石',
  `points` int DEFAULT '0' COMMENT '当前积分',
  `balance` decimal(10,2) DEFAULT '0.00' COMMENT '账户余额',
  `login_type` tinyint DEFAULT '0' COMMENT '登录方式 0-手机号 1-微信 2-苹果',
  `last_login_time` datetime DEFAULT NULL COMMENT '最后登录时间',
  `status` tinyint DEFAULT '0' COMMENT '用户状态 0-正常 1-禁用 2-未实名认证',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) NOT NULL DEFAULT '0' COMMENT '逻辑删除：0-未删除，1-已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_phone` (`phone`),
  KEY `idx_status` (`status`),
  KEY `idx_vip_level` (`vip_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- =====================================================
-- 5. 地址表
-- =====================================================
DROP TABLE IF EXISTS `address`;
CREATE TABLE `address` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '地址 ID',
  `user_id` int NOT NULL COMMENT '用户 ID',
  `name` varchar(50) NOT NULL COMMENT '收货人姓名',
  `phone` varchar(20) NOT NULL COMMENT '收货人电话',
  `province` varchar(50) NOT NULL COMMENT '省份',
  `city` varchar(50) NOT NULL COMMENT '城市',
  `district` varchar(50) NOT NULL COMMENT '区县',
  `detail` varchar(255) NOT NULL COMMENT '详细地址',
  `is_default` tinyint DEFAULT '0' COMMENT '是否默认地址 0-否 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_is_default` (`is_default`),
  CONSTRAINT `fk_address_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='地址表';

-- =====================================================
-- 6. 商品分类表
-- =====================================================
DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '分类 ID',
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `parent_id` int DEFAULT '0' COMMENT '父分类 ID 0-一级分类',
  `path` varchar(255) DEFAULT NULL COMMENT '分类路径',
  `icon` varchar(255) DEFAULT NULL COMMENT '分类图标',
  `sort` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态 0-禁用 1-启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` int NOT NULL DEFAULT '1' COMMENT '乐观锁版本号',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类表';

-- =====================================================
-- 7. 商品表
-- =====================================================
DROP TABLE IF EXISTS `goods`;
CREATE TABLE `goods` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '商品 ID',
  `goods_code` varchar(20) DEFAULT NULL COMMENT '商品编码',
  `name` varchar(200) NOT NULL COMMENT '商品名称',
  `image` varchar(255) DEFAULT NULL COMMENT '商品主图',
  `images` json DEFAULT NULL COMMENT '商品轮播图列表 [{"url":"", "sort":0}]',
  `category_id` int DEFAULT NULL COMMENT '分类 ID',
  `origin_price` decimal(10,2) NOT NULL COMMENT '原价',
  `promotion_price` decimal(10,2) DEFAULT NULL COMMENT '促销价 无活动为 NULL',
  `has_promotion` tinyint DEFAULT '0' COMMENT '是否有促销活动 0-否 1-是',
  `stock` int DEFAULT '0' COMMENT '库存数量',
  `sales_count` int DEFAULT '0' COMMENT '销量',
  `min_purchase` int DEFAULT '1' COMMENT '最小起购量',
  `max_purchase` int DEFAULT '999' COMMENT '最大限购量',
  `activity_id` varchar(50) DEFAULT NULL COMMENT '促销活动 ID',
  `spec_template_id` int DEFAULT NULL COMMENT '规格模板 ID',
  `detail` text COMMENT '商品详情富文本',
  `sort_order` int NOT NULL DEFAULT '0' COMMENT '排序权重',
  `status` tinyint DEFAULT '1' COMMENT '商品状态 0-下架 1-上架 2-售罄',
  `is_hot` tinyint DEFAULT '0' COMMENT '是否热门推荐 0-否 1-是',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `version` int NOT NULL DEFAULT '1' COMMENT '乐观锁版本号',
  `deleted` tinyint NOT NULL DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_status` (`status`),
  KEY `idx_sales` (`sales_count`),
  KEY `idx_price` (`promotion_price`),
  CONSTRAINT `fk_goods_category` FOREIGN KEY (`category_id`) REFERENCES `category` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';

-- =====================================================
-- 8. 商品规格模板表
-- =====================================================
DROP TABLE IF EXISTS `spec_template`;
CREATE TABLE `spec_template` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '规格模板 ID',
  `goods_id` int NOT NULL COMMENT '所属商品 ID',
  `specs` json DEFAULT NULL COMMENT '规格定义列表 [{"specKey":"", "specValues":[]}]',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_goods_id` (`goods_id`),
  CONSTRAINT `fk_spec_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品规格模板表';

-- =====================================================
-- 9. 商品SKU表
-- =====================================================
DROP TABLE IF EXISTS `goods_sku`;
CREATE TABLE `goods_sku` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT 'SKU ID',
  `goods_id` int NOT NULL COMMENT '商品 ID',
  `spec_template_id` int DEFAULT NULL COMMENT '规格模板 ID',
  `spec_combination` json DEFAULT NULL COMMENT '规格组合 [{"specKey":"", "specValue":""}]',
  `price` decimal(10,2) NOT NULL COMMENT '价格',
  `stock` int DEFAULT '0' COMMENT '库存',
  `image` varchar(255) DEFAULT NULL COMMENT 'SKU 图片',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_goods_id` (`goods_id`),
  KEY `idx_spec_template_id` (`spec_template_id`),
  CONSTRAINT `fk_sku_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_sku_spec_template` FOREIGN KEY (`spec_template_id`) REFERENCES `spec_template` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品 SKU 表';

-- =====================================================
-- 10. 订单表
-- =====================================================
DROP TABLE IF EXISTS `order`;
CREATE TABLE `order` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '订单 ID',
  `order_no` varchar(50) NOT NULL COMMENT '订单编号',
  `user_id` int NOT NULL COMMENT '用户 ID',
  `order_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '订单时间',
  `total_amount` decimal(10,2) NOT NULL COMMENT '订单总金额',
  `freight_amount` decimal(10,2) DEFAULT '0.00' COMMENT '运费金额',
  `discount_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠抵扣金额',
  `status` tinyint NOT NULL DEFAULT '10' COMMENT '订单状态 10-待付款 20-待发货 30-待收货 40-已完成 50-已取消 60-售后申请中 61-售后已完成',
  `pay_status` tinyint DEFAULT '0' COMMENT '支付状态 0-未支付 1-支付成功 2-支付失败 9-无需支付',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `cancel_time` datetime DEFAULT NULL COMMENT '订单取消时间',
  `ship_time` datetime DEFAULT NULL COMMENT '发货时间',
  `finish_time` datetime DEFAULT NULL COMMENT '订单完成时间',
  `receive_name` varchar(50) DEFAULT NULL COMMENT '收货人姓名',
  `receive_phone` varchar(20) DEFAULT NULL COMMENT '收货人电话',
  `receive_province` varchar(50) DEFAULT NULL COMMENT '收货省份',
  `receive_city` varchar(50) DEFAULT NULL COMMENT '收货城市',
  `receive_district` varchar(50) DEFAULT NULL COMMENT '收货区县',
  `receive_detail` varchar(255) DEFAULT NULL COMMENT '收货详细地址',
  `logistics_company` varchar(50) DEFAULT NULL COMMENT '物流公司名称',
  `logistics_tracking_no` varchar(100) DEFAULT NULL COMMENT '物流单号',
  `logistics_status` tinyint DEFAULT '0' COMMENT '物流状态 0-无物流 1-运输中 2-已签收',
  `logistics_status_text` varchar(50) DEFAULT NULL COMMENT '物流状态描述',
  `logistics_update_time` datetime DEFAULT NULL COMMENT '物流更新时间',
  `evaluate_status` tinyint DEFAULT '0' COMMENT '评价状态 0-未评价 1-已评价',
  `remark` varchar(500) DEFAULT NULL COMMENT '用户备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `order_no` (`order_no`),
  KEY `idx_order_no` (`order_no`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_pay_status` (`pay_status`),
  KEY `idx_order_time` (`order_time`),
  CONSTRAINT `fk_order_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';

-- =====================================================
-- 11. 订单商品表
-- =====================================================
DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '订单商品项 ID',
  `order_id` int NOT NULL COMMENT '所属订单 ID',
  `goods_id` int NOT NULL COMMENT '商品 ID',
  `goods_name` varchar(200) NOT NULL COMMENT '下单时商品名称',
  `goods_image` varchar(255) DEFAULT NULL COMMENT '下单时商品主图',
  `spec_snapshot` json DEFAULT NULL COMMENT '规格信息快照 {"specText":"", "priceDelta":0}',
  `price` decimal(10,2) NOT NULL COMMENT '下单时商品单价',
  `quantity` int NOT NULL COMMENT '购买数量',
  `subtotal` decimal(10,2) NOT NULL COMMENT '商品小计',
  `pet_id` int DEFAULT NULL COMMENT '关联的宠物 ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `version` int NOT NULL DEFAULT '1',
  `deleted` tinyint NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_goods_id` (`goods_id`),
  CONSTRAINT `fk_order_item_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_order_item_order` FOREIGN KEY (`order_id`) REFERENCES `order` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单商品表';

-- =====================================================
-- 12. 购物车表
-- =====================================================
DROP TABLE IF EXISTS `cart`;
CREATE TABLE `cart` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '购物车项 ID',
  `user_id` int NOT NULL COMMENT '用户 ID',
  `goods_id` int NOT NULL COMMENT '商品 ID',
  `quantity` int NOT NULL DEFAULT '1' COMMENT '购买数量',
  `checked` tinyint DEFAULT '1' COMMENT '选中状态 0-未选中 1-选中',
  `snapshot_price` decimal(10,2) NOT NULL COMMENT '加入购物车时的单价',
  `snapshot_name` varchar(200) NOT NULL COMMENT '加入购物车时的商品名称',
  `snapshot_image` varchar(255) DEFAULT NULL COMMENT '加入购物车时的商品主图',
  `selected_specs` json DEFAULT NULL COMMENT '选中规格列表 [{"specKey":"", "specValue":"", "priceDelta":0}]',
  `add_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_goods_id` (`goods_id`),
  KEY `idx_checked` (`checked`),
  CONSTRAINT `fk_cart_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车表';

-- =====================================================
-- 13. 评价表
-- =====================================================
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL COMMENT '用户ID',
  `order_id` int DEFAULT NULL COMMENT '订单ID（可为空，支持无订单评价）',
  `goods_id` int NOT NULL COMMENT '商品ID',
  `goods_name` varchar(200) DEFAULT NULL COMMENT '商品名称',
  `goods_image` varchar(255) DEFAULT NULL COMMENT '商品图片',
  `rating` tinyint NOT NULL DEFAULT '5' COMMENT '评分1-5',
  `content` text COMMENT '评价内容',
  `images` json DEFAULT NULL COMMENT '评价图片',
  `reply_content` text COMMENT '商家回复',
  `reply_time` datetime DEFAULT NULL COMMENT '回复时间',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '状态：0-隐藏 1-显示',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_goods_id` (`goods_id`),
  KEY `idx_status` (`status`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品评价表';

-- =====================================================
-- 14. 收藏表
-- =====================================================
DROP TABLE IF EXISTS `collect`;
CREATE TABLE `collect` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '收藏 ID',
  `user_id` int NOT NULL COMMENT '用户 ID',
  `goods_id` int NOT NULL COMMENT '商品 ID',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_goods` (`user_id`,`goods_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_goods_id` (`goods_id`),
  CONSTRAINT `fk_collect_goods` FOREIGN KEY (`goods_id`) REFERENCES `goods` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_collect_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收藏表';

-- =====================================================
-- 15. 轮播图表
-- =====================================================
DROP TABLE IF EXISTS `banner`;
CREATE TABLE `banner` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '轮播图 ID',
  `title` varchar(100) DEFAULT NULL COMMENT '轮播图标题',
  `image` varchar(255) NOT NULL COMMENT '图片 URL',
  `target_url` varchar(255) DEFAULT NULL COMMENT '跳转链接',
  `sort` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态 0-禁用 1-启用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轮播图表';

-- =====================================================
-- 16. 消息表
-- =====================================================
DROP TABLE IF EXISTS `message`;
CREATE TABLE `message` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '消息 ID',
  `user_id` int DEFAULT NULL COMMENT '用户 ID，NULL 表示系统广播消息',
  `title` varchar(200) NOT NULL COMMENT '消息标题',
  `content` text NOT NULL COMMENT '消息内容',
  `type` varchar(50) DEFAULT 'system' COMMENT '消息类型 system-系统通知 order-订单消息 appointment-预约消息',
  `is_read` tinyint DEFAULT '0' COMMENT '是否已读 0-未读 1-已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_type` (`type`),
  KEY `idx_is_read` (`is_read`),
  CONSTRAINT `fk_message_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表';

-- =====================================================
-- 17. 促销活动表
-- =====================================================
DROP TABLE IF EXISTS `activity`;
CREATE TABLE `activity` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '活动 ID',
  `name` varchar(100) NOT NULL COMMENT '活动名称',
  `type` tinyint NOT NULL COMMENT '活动类型 1-秒杀 2-满减 3-折扣',
  `start_time` datetime NOT NULL COMMENT '活动开始时间',
  `end_time` datetime NOT NULL COMMENT '活动结束时间',
  `description` varchar(500) DEFAULT NULL COMMENT '活动描述',
  `status` tinyint DEFAULT '0' COMMENT '活动状态 0-未开始 1-进行中 2-已结束',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`),
  KEY `idx_time` (`start_time`,`end_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='促销活动表';

-- =====================================================
-- 18. 宠物表
-- =====================================================
DROP TABLE IF EXISTS `pet`;
CREATE TABLE `pet` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '宠物 ID',
  `user_id` int NOT NULL COMMENT '所属用户 ID',
  `name` varchar(50) NOT NULL COMMENT '宠物名称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '宠物头像',
  `age` int DEFAULT NULL COMMENT '宠物年龄',
  `gender` tinyint DEFAULT '2' COMMENT '宠物性别 0-公 1-母 2-未知',
  `breed` varchar(50) DEFAULT NULL COMMENT '宠物品种',
  `birth_date` date DEFAULT NULL COMMENT '出生日期',
  `weight` decimal(5,2) DEFAULT NULL COMMENT '宠物体重（kg）',
  `status` tinyint DEFAULT '0' COMMENT '宠物状态 0-正常 1-已归档',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_pet_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='宠物表';

-- =====================================================
-- 19. 预约表
-- =====================================================
DROP TABLE IF EXISTS `appointment`;
CREATE TABLE `appointment` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '预约 ID',
  `user_id` int NOT NULL COMMENT '用户 ID',
  `pet_id` int NOT NULL COMMENT '宠物 ID',
  `service` varchar(100) NOT NULL COMMENT '服务项目',
  `date` date NOT NULL COMMENT '预约日期',
  `time_slot` varchar(50) NOT NULL COMMENT '预约时段',
  `status` varchar(20) DEFAULT 'pending' COMMENT '预约状态 pending-待处理 confirmed-已确认 cancelled-已取消',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_date` (`date`),
  KEY `idx_status` (`status`),
  KEY `fk_appointment_pet` (`pet_id`),
  CONSTRAINT `fk_appointment_pet` FOREIGN KEY (`pet_id`) REFERENCES `pet` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_appointment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预约表';

-- =====================================================
-- 20. 时段管理表
-- =====================================================
DROP TABLE IF EXISTS `time_slot`;
CREATE TABLE `time_slot` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT '时段 ID',
  `start_time` time NOT NULL COMMENT '开始时间',
  `end_time` time NOT NULL COMMENT '结束时间',
  `time_name` varchar(50) DEFAULT NULL COMMENT '时段名称',
  `enabled` tinyint DEFAULT '1' COMMENT '是否启用 0-禁用 1-启用',
  `sort` int DEFAULT '0' COMMENT '排序',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_enabled` (`enabled`),
  KEY `idx_sort` (`sort`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='时段管理表';

-- =====================================================
-- 21. AI客服FAQ知识库
-- =====================================================
DROP TABLE IF EXISTS `ai_faq`;
CREATE TABLE `ai_faq` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT 'FAQ ID',
  `question` varchar(500) NOT NULL COMMENT '问题',
  `answer` text NOT NULL COMMENT '答案',
  `category` varchar(50) DEFAULT 'general' COMMENT '分类 general-一般商品-商品 order-订单 delivery-配送 other-其他',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` tinyint DEFAULT '1' COMMENT '状态 0-禁用 1-启用',
  `version` int DEFAULT '1' COMMENT '乐观锁版本号',
  `is_deleted` tinyint DEFAULT '0' COMMENT '逻辑删除 0-正常 1-已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category`),
  KEY `idx_status` (`status`),
  KEY `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI客服FAQ知识库';

-- =====================================================
-- 22. AI聊天会话表
-- =====================================================
DROP TABLE IF EXISTS `ai_chat_session`;
CREATE TABLE `ai_chat_session` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT 'auto id',
  `session_id` varchar(64) NOT NULL COMMENT 'session UUID',
  `user_id` int DEFAULT '0' COMMENT 'user id 0-guest',
  `title` varchar(100) DEFAULT NULL COMMENT 'session title',
  `status` tinyint DEFAULT '1' COMMENT 'status 0-closed 1-active',
  `version` int DEFAULT '1' COMMENT 'optimistic lock version',
  `is_deleted` tinyint DEFAULT '0' COMMENT 'logical delete 0-normal 1-deleted',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'create time',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'update time',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_id` (`session_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI chat session';

-- =====================================================
-- 23. AI聊天消息表
-- =====================================================
DROP TABLE IF EXISTS `ai_chat_message`;
CREATE TABLE `ai_chat_message` (
  `id` int NOT NULL AUTO_INCREMENT COMMENT 'message id',
  `session_id` varchar(64) NOT NULL COMMENT 'session id',
  `role` varchar(20) NOT NULL COMMENT 'role user/assistant/system',
  `content` text NOT NULL COMMENT 'message content',
  `version` int DEFAULT '1' COMMENT 'optimistic lock version',
  `is_deleted` tinyint DEFAULT '0' COMMENT 'logical delete 0-normal 1-deleted',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT 'create time',
  PRIMARY KEY (`id`),
  KEY `idx_session_id` (`session_id`),
  KEY `idx_role` (`role`),
  KEY `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI chat message';

-- =====================================================
-- 26. 验证码表
-- =====================================================
DROP TABLE IF EXISTS `captcha`;
CREATE TABLE `captcha` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `captcha_id` varchar(64) NOT NULL COMMENT '验证码唯一标识',
  `code` varchar(10) NOT NULL COMMENT '验证码内容',
  `expire_time` datetime NOT NULL COMMENT '过期时间',
  `status` tinyint DEFAULT '1' COMMENT '状态 1-有效 0-无效',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_captcha_id` (`captcha_id`),
  KEY `idx_expire_time` (`expire_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='验证码';

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 24. 优惠券表
-- =====================================================
DROP TABLE IF EXISTS `coupon`;
CREATE TABLE `coupon` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL COMMENT '优惠券名称',
  `type` TINYINT NOT NULL DEFAULT 1 COMMENT '类型：1满减 2折扣',
  `discount_value` DECIMAL(10,2) NOT NULL COMMENT '优惠金额或折扣率',
  `min_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '最低消费金额',
  `total_count` INT NOT NULL DEFAULT 0 COMMENT '发放总量(0=不限)',
  `used_count` INT NOT NULL DEFAULT 0 COMMENT '已使用数量',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0禁用 1启用',
  `start_time` DATETIME COMMENT '生效时间',
  `end_time` DATETIME COMMENT '过期时间',
  `version` INT DEFAULT 1,
  `is_deleted` TINYINT DEFAULT 0,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

-- =====================================================
-- 25. 用户优惠券领取记录
-- =====================================================
DROP TABLE IF EXISTS `user_coupon`;
CREATE TABLE `user_coupon` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `user_id` INT NOT NULL,
  `coupon_id` INT NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0未使用 1已使用 2已过期',
  `use_time` DATETIME COMMENT '使用时间',
  `order_id` INT COMMENT '关联订单ID',
  `is_deleted` TINYINT DEFAULT 0,
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_coupon_id` (`coupon_id`),
  CONSTRAINT `fk_uc_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_uc_coupon` FOREIGN KEY (`coupon_id`) REFERENCES `coupon` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券领取记录';

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 建表脚本结束
-- 版本: 1.3.0
-- 日期: 2026-05-10
-- 修改记录:
--   1.0.0 (2026-05-07) - 初始版本，基于数据库实际结构生成
--   1.1.0 (2026-05-07) - 新增验证码表(captcha)，支持MySQL+Redis双存储
--   1.2.0 (2026-05-08) - 新增优惠券表(coupon)、用户优惠券领取记录表(user_coupon)
--   1.3.0 (2026-05-10) - user表新增email字段，支持邮箱验证码注册
-- =====================================================