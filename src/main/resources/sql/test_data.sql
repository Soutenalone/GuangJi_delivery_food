-- =====================================================
-- 广记叉烧外卖 - 测试数据插入脚本
-- 数据库: shopping_platform
-- 版本: 1.0.0
-- 日期: 2026-05-07
-- =====================================================
-- 注意：此文件仅包含INSERT语句，依赖create_table.sql已执行
-- 插入顺序：按外键依赖关系，从父表到子表
-- 密码统一使用 BCrypt 加密，原始密码均为: 123
-- BCrypt hash: $2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi
-- =====================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 清空现有数据（按依赖顺序倒序）
DELETE FROM ai_chat_message;
DELETE FROM ai_chat_session;
DELETE FROM ai_faq;
DELETE FROM order_item;
DELETE FROM review;
DELETE FROM cart;
DELETE FROM collect;
DELETE FROM address;
DELETE FROM appointment;
DELETE FROM pet;
DELETE FROM message;
DELETE FROM goods_sku;
DELETE FROM spec_template;
DELETE FROM time_slot;
DELETE FROM activity;
DELETE FROM `order`;
DELETE FROM goods;
DELETE FROM category;
DELETE FROM banner;
DELETE FROM role_permission;
DELETE FROM role;
DELETE FROM admin;
DELETE FROM `user`;

-- 重置自增
ALTER TABLE ai_chat_message AUTO_INCREMENT = 1;
ALTER TABLE ai_chat_session AUTO_INCREMENT = 1;
ALTER TABLE ai_faq AUTO_INCREMENT = 1;
ALTER TABLE order_item AUTO_INCREMENT = 1;
ALTER TABLE review AUTO_INCREMENT = 1;
ALTER TABLE cart AUTO_INCREMENT = 1;
ALTER TABLE collect AUTO_INCREMENT = 1;
ALTER TABLE address AUTO_INCREMENT = 1;
ALTER TABLE `order` AUTO_INCREMENT = 1;
ALTER TABLE goods AUTO_INCREMENT = 1;
ALTER TABLE category AUTO_INCREMENT = 1;
ALTER TABLE banner AUTO_INCREMENT = 1;
ALTER TABLE role_permission AUTO_INCREMENT = 1;
ALTER TABLE role AUTO_INCREMENT = 1;
ALTER TABLE admin AUTO_INCREMENT = 1;
ALTER TABLE `user` AUTO_INCREMENT = 1;

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 1. 角色表
-- =====================================================
INSERT INTO `role` (`id`, `role_name`, `role_key`, `description`, `status`, `version`, `deleted`) VALUES
(1, '超级管理员', 'SUPER_ADMIN', '拥有所有权限', 1, 1, 0),
(2, '普通管理员', 'ADMIN', '一般管理权限', 1, 1, 0),
(3, '订单管理员', 'ORDER_ADMIN', '订单相关权限', 1, 1, 0),
(4, '商品管理员', 'GOODS_ADMIN', '商品相关权限', 1, 1, 0),
(5, '访客管理员', 'GUEST_ADMIN', '除角色权限修改外的所有权限', 1, 1, 0);

-- =====================================================
-- 2. 角色权限关联
-- =====================================================
INSERT INTO `role_permission` (`role_id`, `module`, `action`, `permission_key`) VALUES
-- 超级管理员 (role_id=1): 所有模块所有权限
(1, 'dashboard', 'view', 'dashboard:view'),
(1, 'goods', 'list', 'goods:list'),
(1, 'goods', 'add', 'goods:add'),
(1, 'goods', 'edit', 'goods:edit'),
(1, 'goods', 'delete', 'goods:delete'),
(1, 'order', 'list', 'order:list'),
(1, 'order', 'detail', 'order:detail'),
(1, 'order', 'accept', 'order:accept'),
(1, 'order', 'cancel', 'order:cancel'),
(1, 'order', 'status', 'order:status'),
(1, 'order', 'edit', 'order:edit'),
(1, 'user', 'list', 'user:list'),
(1, 'user', 'edit', 'user:edit'),
(1, 'user', 'delete', 'user:delete'),
(1, 'review', 'list', 'review:list'),
(1, 'review', 'reply', 'review:reply'),
(1, 'review', 'delete', 'review:delete'),
(1, 'system', 'list', 'system:list'),
(1, 'system', 'add', 'system:add'),
(1, 'system', 'edit', 'system:edit'),
(1, 'system', 'delete', 'system:delete'),
(1, 'system', 'tree', 'system:tree'),
(1, 'ai', 'list', 'ai:list'),
(1, 'ai', 'add', 'ai:add'),
(1, 'ai', 'edit', 'ai:edit'),
(1, 'ai', 'delete', 'ai:delete'),
-- 普通管理员 (role_id=2): goods+order+user+review 全权限
(2, 'dashboard', 'view', 'dashboard:view'),
(2, 'goods', 'list', 'goods:list'),
(2, 'goods', 'add', 'goods:add'),
(2, 'goods', 'edit', 'goods:edit'),
(2, 'goods', 'delete', 'goods:delete'),
(2, 'order', 'list', 'order:list'),
(2, 'order', 'detail', 'order:detail'),
(2, 'order', 'accept', 'order:accept'),
(2, 'order', 'cancel', 'order:cancel'),
(2, 'order', 'status', 'order:status'),
(2, 'order', 'edit', 'order:edit'),
(2, 'user', 'list', 'user:list'),
(2, 'user', 'edit', 'user:edit'),
(2, 'user', 'delete', 'user:delete'),
(2, 'review', 'list', 'review:list'),
(2, 'review', 'reply', 'review:reply'),
(2, 'review', 'delete', 'review:delete'),
(2, 'ai', 'list', 'ai:list'),
-- 订单管理员 (role_id=3): 仅 order 模块
(3, 'dashboard', 'view', 'dashboard:view'),
(3, 'order', 'list', 'order:list'),
(3, 'order', 'detail', 'order:detail'),
(3, 'order', 'accept', 'order:accept'),
(3, 'order', 'cancel', 'order:cancel'),
(3, 'order', 'status', 'order:status'),
(3, 'order', 'edit', 'order:edit'),
(3, 'ai', 'list', 'ai:list'),
-- 商品管理员 (role_id=4): 仅 goods 模块
(4, 'dashboard', 'view', 'dashboard:view'),
(4, 'goods', 'list', 'goods:list'),
(4, 'goods', 'add', 'goods:add'),
(4, 'goods', 'edit', 'goods:edit'),
(4, 'goods', 'delete', 'goods:delete'),
(4, 'ai', 'list', 'ai:list'),
-- 访客管理员 (role_id=5): 除 system 模块外的所有权限
(5, 'dashboard', 'view', 'dashboard:view'),
(5, 'goods', 'list', 'goods:list'),
(5, 'goods', 'add', 'goods:add'),
(5, 'goods', 'edit', 'goods:edit'),
(5, 'goods', 'delete', 'goods:delete'),
(5, 'order', 'list', 'order:list'),
(5, 'order', 'detail', 'order:detail'),
(5, 'order', 'accept', 'order:accept'),
(5, 'order', 'cancel', 'order:cancel'),
(5, 'order', 'status', 'order:status'),
(5, 'order', 'edit', 'order:edit'),
(5, 'user', 'list', 'user:list'),
(5, 'user', 'edit', 'user:edit'),
(5, 'user', 'delete', 'user:delete'),
(5, 'review', 'list', 'review:list'),
(5, 'review', 'reply', 'review:reply'),
(5, 'review', 'delete', 'review:delete'),
(5, 'ai', 'list', 'ai:list');

-- =====================================================
-- 3. 管理员表 (密码: 123)
-- =====================================================
INSERT INTO `admin` (`id`, `username`, `password`, `nickname`, `phone`, `email`, `role_id`, `status`) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '超级管理员', '13800138000', 'admin@example.com', 1, 1),
(2, 'guest', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '访客管理员', '13800138001', 'guest@example.com', 5, 1);

-- =====================================================
-- 4. 用户表 (密码: 123)
-- =====================================================
INSERT INTO `user` (`id`, `username`, `password`, `nickname`, `phone`, `vip_level`, `points`, `balance`, `login_type`, `status`, `deleted`) VALUES
(1, 'user001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '张三', '13900139000', 0, 0, 0.00, 0, 0, 0),
(2, 'user002', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', '李四', '13900139001', 0, 0, 0.00, 0, 0, 0);

-- =====================================================
-- 5. 地址表
-- =====================================================
INSERT INTO `address` (`id`, `user_id`, `name`, `phone`, `province`, `city`, `district`, `detail`, `is_default`) VALUES
(1, 1, '张三', '13900139000', '广东省', '广州市', '天河区', '天河路123号万科大厦A座1201', 1),
(2, 1, '张三(公司)', '13900139000', '广东省', '广州市', '越秀区', '北京路456号', 0),
(3, 2, '李四', '13900139001', '广东省', '广州市', '越秀区', '北京路456号', 1);

-- =====================================================
-- 6. 商品分类表
-- =====================================================
INSERT INTO `category` (`id`, `name`, `parent_id`, `path`, `icon`, `sort`, `status`, `version`, `deleted`) VALUES
(1, '叉烧类', 0, '/chashao', '🍖', 1, 1, 1, 0),
(2, '烧腊类', 0, '/shaola', '🦆', 2, 1, 1, 0),
(3, '卤味类', 0, '/luwei', '🍲', 3, 1, 1, 0),
(4, '饭类', 0, '/fan', '🍚', 4, 1, 1, 0),
(5, '饮品', 0, '/drink', '🧋', 5, 1, 1, 0);

-- =====================================================
-- 7. 商品表
-- =====================================================
INSERT INTO `goods` (`id`, `name`, `image`, `category_id`, `origin_price`, `promotion_price`, `has_promotion`, `stock`, `sales_count`, `min_purchase`, `max_purchase`, `detail`, `sort_order`, `status`, `version`, `deleted`) VALUES
(1, '蜜汁叉烧饭', '/images/placeholder-300x300.svg', 1, 38.00, 29.90, 1, 500, 1200, 1, 10, '精选五花肉，秘制蜜汁腌制，炭火慢烤，外焦里嫩，甜而不腻。', 0, 1, 1, 0),
(2, '脆皮烧鸭饭', '/images/placeholder-300x300.svg', 2, 36.00, NULL, 0, 400, 800, 1, 10, '皮脆肉嫩，油而不腻，传统广式烧腊工艺。', 0, 1, 1, 0),
(3, '白切鸡饭', '/images/placeholder-300x300.svg', 2, 32.00, NULL, 0, 300, 600, 1, 5, '精选走地鸡，白切保留原汁原味，配姜葱蘸料。', 0, 1, 1, 0),
(4, '卤水拼盘', '/images/placeholder-300x300.svg', 3, 48.00, 39.90, 1, 200, 400, 1, 5, '卤水鹅翅、卤水豆腐、卤水蛋拼盘，老卤慢煮入味。', 0, 1, 1, 0),
(5, '叉烧包', '/images/placeholder-300x300.svg', 1, 12.00, NULL, 0, 1000, 2000, 1, 20, '广式早茶经典，蜜汁叉烧馅，松软可口。', 0, 1, 1, 0),
(6, '冻柠檬茶', '/images/placeholder-300x300.svg', 5, 15.00, NULL, 0, 800, 1500, 1, 10, '手打柠檬，红茶底，冰爽解腻。', 0, 1, 1, 0),
(7, '丝袜奶茶', '/images/placeholder-300x300.svg', 5, 18.00, 15.00, 1, 600, 900, 1, 10, '港式经典丝袜奶茶，香浓顺滑。', 0, 1, 1, 0),
(8, '烧味双拼饭', '/images/placeholder-300x300.svg', 2, 42.00, NULL, 0, 350, 700, 1, 5, '叉烧+烧鸭双拼，一次满足两种口味。', 0, 1, 1, 0);

-- =====================================================
-- 8. 轮播图表
-- =====================================================
INSERT INTO `banner` (`id`, `title`, `image`, `target_url`, `sort`, `status`) VALUES
(1, '新用户首单立减5元', '/images/placeholder-800x300.svg', '/activity/newuser', 1, 1),
(2, '满100减10元优惠活动', '/images/placeholder-800x300.svg', '/activity/discount', 2, 1),
(3, '蜜汁叉烧饭限时特价', '/images/placeholder-800x300.svg', '/goods/1', 3, 1);

-- =====================================================
-- 9. AI FAQ 知识库
-- =====================================================
INSERT INTO `ai_faq` (`id`, `question`, `answer`, `category`, `sort_order`, `status`, `version`, `is_deleted`) VALUES
(1, '配送范围是什么？', '配送范围以本店为中心，覆盖周边3-5公里区域。配送时间一般为下单后30-45分钟，具体以实际距离和天气情况为准。满30元免配送费，不足30元收取3元配送费。', '配送', 1, 1, 1, 0),
(2, '如何申请退换货？', '收到商品如有质量问题，请在30分钟内联系客服，我们将无条件退款或重新配送。食品类商品一经售出，非质量问题不支持退换。', '售后', 2, 1, 1, 0),
(3, '有什么优惠活动？', '满100元减10元，满200元减25元。新用户首单立减5元。活动商品页面有标注。', '优惠', 3, 1, 1, 0),
(4, '营业时间是什么？', '每天10:00-22:00营业，节假日正常营业。最后下单时间为21:30。', '营业', 4, 1, 1, 0),
(5, '如何联系客服？', '您可以通过以下方式联系客服：1. 点击首页右下角AI客服气泡进行在线咨询；2. 拨打客服电话 138-0000-8888（营业时间 10:00-22:00）；3. 在订单详情页点击"联系骑手"直接联系配送员。', '客服', 5, 1, 1, 0),
(6, '门店地址在哪里？', '本店位于广州市天河区体育西路，靠近地铁站B出口。到店自取可享受9折优惠，欢迎自提。如需查看门店具体位置，可在地图App搜索"广记叉烧"。', '门店', 6, 1, 1, 0);

-- =====================================================
-- 10. 订单表
-- =====================================================
INSERT INTO `order` (`id`, `order_no`, `user_id`, `total_amount`, `status`, `pay_status`, `receive_name`, `receive_phone`, `receive_province`, `receive_city`, `receive_district`, `receive_detail`, `remark`) VALUES
(1, 'ORD202605050001', 1, 67.90, 10, 0, '张三', '13900139000', '广东省', '广州市', '天河区', '天河路123号', '请尽快配送'),
(2, 'ORD202605050002', 2, 38.00, 40, 0, '李四', '13900139001', '广东省', '广州市', '越秀区', '北京路456号', '');

-- =====================================================
-- 11. 订单商品表
-- =====================================================
INSERT INTO `order_item` (`id`, `order_id`, `goods_id`, `goods_name`, `goods_image`, `price`, `quantity`, `subtotal`) VALUES
(1, 1, 1, '蜜汁叉烧饭', '/images/placeholder-300x300.svg', 29.90, 1, 29.90),
(2, 1, 6, '冻柠檬茶', '/images/placeholder-300x300.svg', 15.00, 1, 15.00),
(3, 1, 5, '叉烧包', '/images/placeholder-300x300.svg', 12.00, 2, 24.00),
(4, 2, 2, '脆皮烧鸭饭', '/images/placeholder-300x300.svg', 36.00, 1, 36.00);

-- =====================================================
-- 12. 购物车表
-- =====================================================
INSERT INTO `cart` (`id`, `user_id`, `goods_id`, `quantity`, `checked`, `snapshot_price`, `snapshot_name`, `snapshot_image`) VALUES
(1, 1, 1, 2, 1, 29.90, '蜜汁叉烧饭', '/images/placeholder-300x300.svg'),
(2, 1, 6, 1, 1, 15.00, '冻柠檬茶', '/images/placeholder-300x300.svg'),
(3, 2, 3, 1, 1, 32.00, '白切鸡饭', '/images/placeholder-300x300.svg');

-- =====================================================
-- 13. 收藏表
-- =====================================================
INSERT INTO `collect` (`id`, `user_id`, `goods_id`) VALUES
(1, 1, 1),
(2, 1, 4),
(3, 2, 2);

-- =====================================================
-- 14. 评价表
-- =====================================================
INSERT INTO `review` (`id`, `user_id`, `order_id`, `goods_id`, `goods_name`, `goods_image`, `rating`, `content`, `reply_content`, `reply_time`, `status`) VALUES
(1, 1, 1, 1, '蜜汁叉烧饭', '/images/placeholder-300x300.svg', 5, '叉烧非常好吃，肉质鲜嫩，蜜汁很香！', '感谢您的好评，欢迎再次光临！', NOW(), 1),
(2, 2, 2, 2, '脆皮烧鸭饭', '/images/placeholder-300x300.svg', 4, '烧鸭皮很脆，就是有点油。', NULL, NULL, 1);

-- =====================================================
-- 15. AI聊天会话表
-- =====================================================
INSERT INTO `ai_chat_session` (`id`, `session_id`, `user_id`, `title`, `status`, `version`, `is_deleted`) VALUES
(1, '5acbe5da59a243a39b44a5751ae0fe6b', 0, 'hello', 1, 1, 0);

-- =====================================================
-- 16. AI聊天消息表
-- =====================================================
INSERT INTO `ai_chat_message` (`id`, `session_id`, `role`, `content`, `version`, `is_deleted`) VALUES
(1, '5acbe5da59a243a39b44a5751ae0fe6b', 'user', 'hello', 1, 0),
(2, '5acbe5da59a243a39b44a5751ae0fe6b', 'assistant', 'Hello! How can I help you today? 😊', 1, 0);

-- =====================================================
-- 26. 优惠券测试数据
-- =====================================================
INSERT INTO `coupon` (`id`, `name`, `type`, `discount_value`, `min_amount`, `total_count`, `used_count`, `status`, `start_time`, `end_time`, `version`, `is_deleted`) VALUES
(1, 'NewUser100-20', 1, 20.00, 100.00, 1000, 0, 1, NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 30 DAY, 1, 0),
(2, '200-50Coupon', 1, 50.00, 200.00, 500, 0, 1, NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 30 DAY, 1, 0),
(3, '10pctOff', 2, 0.90, 0.00, 2000, 0, 1, NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 15 DAY, 1, 0),
(4, '50-10Coupon', 1, 10.00, 50.00, 0, 0, 1, NOW() - INTERVAL 1 DAY, NOW() + INTERVAL 60 DAY, 1, 0);

-- =====================================================
-- 数据插入完成
-- 版本: 1.1.0
-- 日期: 2026-05-08
-- 修改记录:
--   1.0.0 (2026-05-07) - 初始版本
--   1.1.0 (2026-05-08) - 新增优惠券测试数据
-- =====================================================
