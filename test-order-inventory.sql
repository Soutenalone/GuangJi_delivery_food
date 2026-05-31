-- 测试订单库存校验修复
-- 设置商品1001的库存为1

UPDATE goods SET stock = 1, version = version + 1 WHERE id = 1001;

-- 插入购物车数据（商品1001，数量2，会触发库存不足错误）
INSERT INTO cart (user_id, goods_id, quantity, checked, snapshot_price, snapshot_name, snapshot_image)
VALUES (1, 1001, 2, 1, 29.90, '测试商品', '/images/placeholder-300x300.svg');