-- ============================================================
-- 校园二手交易系统 种子数据
-- 执行方式: mysql --default-character-set=utf8mb4 -uroot -p 2024011448 < data.sql  (先执行 schema.sql)
-- 注意: Windows 下必须加 --default-character-set=utf8mb4，否则中文会因 GBK 误读报错
-- 演示账号(密码均为 123456):
--   管理员: admin            (role=2)
--   商家:   merchant01       (role=3, 校园数码屋, 3级)
--   商家:   merchant02       (role=3, 学海书店, 1级)
--   买家:   buyer01 / buyer02 (role=1)
--   待审核: pending01(普通) / pending02(商家)  用于演示审核流程
-- ============================================================

-- 用户
INSERT INTO users (id, username, password, name, phone, email, city, gender, bank_account, role, audit_status, wallet_balance, points, merchant_level, merchant_rate, shop_name, shop_status, id_card_img, license_img) VALUES
(1, 'admin',      '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '系统管理员', '13800000000', 'admin@campus.edu.cn', '北京', 1, NULL, 2, 1, 0.00, 0, NULL, NULL, NULL, NULL, NULL, NULL),
(2, 'merchant01', '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '张老板', '13811112222', 'zhang@shop.com', '北京', 1, '6222021111111111', 3, 1, 3161.55, 0, 3, 0.0050, '校园数码屋', 1, '/uploads/idcard1.svg', '/uploads/license1.svg'),
(3, 'merchant02', '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '王老板', '13833334444', 'wang@shop.com', '上海', 1, '6222022222222222', 3, 1, 254.94, 0, 1, 0.0010, '学海书店', 1, '/uploads/idcard2.svg', '/uploads/license2.svg'),
(4, 'buyer01',    '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '小明', '13955556666', 'ming@stu.edu.cn', '北京', 1, '6222023333333333', 1, 1, 1782.00, 2838, NULL, NULL, NULL, NULL, NULL, NULL),
(5, 'buyer02',    '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '小红', '13977778888', 'hong@stu.edu.cn', '上海', 0, '6222024444444444', 1, 1, 445.00, 135, NULL, NULL, NULL, NULL, NULL, NULL),
(6, 'pending01',  '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '待审核同学', '13999990000', 'p1@stu.edu.cn', '广州', 1, '6222025555555555', 1, 0, 0.00, 0, NULL, NULL, NULL, NULL, NULL, NULL),
(7, 'pending02',  '$2a$10$cgacTJOaSpr3O.tGe/rDcO.AMSsp0tr3FN547yikXx7wgfzHsVO36', '待审核商家', '13700001111', 'p2@shop.com', '深圳', 1, '6222026666666666', 3, 0, 0.00, 0, 1, 0.0010, '待开张小铺', 1, '/uploads/idcard3.svg', '/uploads/license3.svg');

-- 分类
INSERT INTO category (id, category_name) VALUES
(1, '数码电子'), (2, '书籍教材'), (3, '生活用品'), (4, '运动户外'), (5, '服饰鞋包'), (6, '其他');

-- 商品(全部已审核通过、在售)
INSERT INTO products (id, merchant_id, product_name, category_id, original_price, discount_price, size, img_urls, description, allow_bargain, stock, old_degree, sales, audit_status, status) VALUES
(1,  2, 'iPad Air 5 平板 64G', 1, 3999.00, 2599.00, '64G WiFi版', '/uploads/prod_1.jpg', '自用一年，无磕碰，电池健康92%，带原装充电器，可小刀。', 1, 3, '九成新', 12, 1, 1),
(2,  2, '罗技K380蓝牙键盘', 1, 199.00, 89.00, '标准', '/uploads/prod_2.jpg', '功能正常，按键无失灵，附电池。', 0, 5, '八成新', 35, 1, 1),
(3,  2, '小米台灯Lite', 3, 99.00, 49.00, '白色', '/uploads/prod_3.jpg', '全新未拆封，宿舍用很合适。', 0, 10, '全新', 8, 1, 1),
(4,  2, '漫步者蓝牙耳机', 1, 299.00, 129.00, '黑色', '/uploads/prod_4.jpg', '九成新，音质好，充电盒配件齐全。', 1, 2, '九成新', 22, 1, 1),
(5,  3, '高等数学(同济第七版)', 2, 45.00, 15.00, '上下册', '/uploads/prod_5.jpg', '八成新，有少量笔记，不影响使用。', 0, 20, '八成新', 60, 1, 1),
(6,  3, '四级词汇闪过', 2, 32.00, 12.00, '单册', '/uploads/prod_6.jpg', '九成新，无笔记，附赠高频词小册子。', 0, 15, '九成新', 41, 1, 1),
(7,  3, '斯伯丁篮球', 4, 89.00, 25.00, '7号', '/uploads/prod_7.jpg', '七成新，弹性良好，表皮轻微磨损。', 1, 3, '七成新', 9, 1, 1),
(8,  3, '羽毛球拍一对', 4, 150.00, 60.00, '标准', '/uploads/prod_8.jpg', '八成新，碳素拍，送两个球。', 0, 4, '八成新', 14, 1, 1),
(9,  2, '李宁运动外套', 5, 129.00, 39.00, 'L码', '/uploads/prod_9.jpg', '九成新，只穿过两次，已洗净。', 1, 6, '九成新', 5, 1, 1),
(10, 3, '帆布单肩包', 5, 59.00, 19.00, '均码', '/uploads/prod_10.jpg', '全新，买多了出一个。', 0, 8, '全新', 3, 1, 1);

-- 示例订单
INSERT INTO orders (id, order_no, buyer_id, merchant_id, product_id, product_num, total_amount, use_points, real_pay, status, is_auto_confirm, confirm_time, create_time) VALUES
(1, '202610280001', 4, 2, 1, 1, 2599.00, 0, 2599.00, 2, 0, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 3 DAY),
(2, '202610290002', 4, 2, 2, 1, 89.00, 0, 89.00, 2, 0, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 2 DAY),
(3, '202610290003', 5, 3, 5, 2, 30.00, 0, 30.00, 2, 0, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 2 DAY),
(4, '202611010004', 4, 2, 4, 1, 129.00, 0, 129.00, 1, 0, NULL, NOW() - INTERVAL 6 HOUR),
(5, '202610310005', 5, 3, 7, 1, 25.00, 0, 25.00, 3, 0, NOW() - INTERVAL 5 HOUR, NOW() - INTERVAL 1 DAY),
(6, '202610270006', 4, 2, 1, 1, 2599.00, 0, 2599.00, 4, 0, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 5 DAY);

-- 托管资金
INSERT INTO escrow (order_id, amount, status, fee, settle_time, create_time) VALUES
(1, 2599.00, 1, 13.00, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 3 DAY),
(2, 89.00, 1, 0.45, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 2 DAY),
(3, 30.00, 1, 0.03, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 2 DAY),
(4, 129.00, 0, 0.00, NULL, NOW() - INTERVAL 6 HOUR),
(5, 25.00, 1, 0.03, NOW() - INTERVAL 5 HOUR, NOW() - INTERVAL 1 DAY),
(6, 2599.00, 1, 13.00, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 5 DAY);

-- 退货申请(订单5待审核、订单6已通过)
INSERT INTO return_apply (order_id, reason, status, apply_time, audit_time) VALUES
(6, '尺寸不合适，想退货', 1, NOW() - INTERVAL 3 DAY, NOW() - INTERVAL 3 DAY),
(5, '篮球有漏气，申请退货', 0, NOW() - INTERVAL 1 HOUR, NULL);

-- 示例评价
INSERT INTO comment (order_id, product_id, buyer_id, merchant_id, product_score, merchant_score, buyer_score, product_content, merchant_content, buyer_content, create_time) VALUES
(1, 1, 4, 2, 5, 5, 5, '机器很新，电池也给力，卖家很靠谱！', '发货快，包装仔细，还送了保护壳', '买家爽快，确认收货很快', NOW() - INTERVAL 2 DAY),
(2, 2, 4, 2, 4, 4, NULL, '键盘手感不错，就是有一点使用痕迹', '回复及时，态度好', NULL, NOW() - INTERVAL 1 DAY),
(3, 5, 5, 3, 4, 3, 4, '书里笔记不多，价格实惠', '回复有点慢，其他还好', '买家有礼貌，交易顺利', NOW() - INTERVAL 1 DAY),
(6, 1, 4, 2, 4, 5, NULL, '功能正常，就是尺寸不合适才退的，服务很好', '退货处理很快，赞', NULL, NOW() - INTERVAL 3 DAY);

-- 钱包流水
INSERT INTO wallets (user_id, type, change_amount, remark, create_time) VALUES
(4, 1, 2000.00, '管理员充值', NOW() - INTERVAL 3 DAY),
(4, 2, -2599.00, '购买商品消费', NOW() - INTERVAL 3 DAY),
(4, 2, -89.00, '购买商品消费', NOW() - INTERVAL 2 DAY),
(4, 2, -2599.00, '购买商品消费', NOW() - INTERVAL 5 DAY),
(4, 3, 2599.00, '订单202610270006退货退款', NOW() - INTERVAL 3 DAY),
(4, 2, -129.00, '购买商品消费', NOW() - INTERVAL 6 HOUR),
(5, 1, 500.00, '管理员充值', NOW() - INTERVAL 2 DAY),
(5, 2, -30.00, '购买商品消费', NOW() - INTERVAL 2 DAY),
(5, 2, -25.00, '购买商品消费', NOW() - INTERVAL 1 DAY),
(2, 1, 500.00, '管理员充值', NOW() - INTERVAL 3 DAY),
(2, 4, 2586.00, '订单202610280001货款收入（平台手续费13.00）', NOW() - INTERVAL 2 DAY),
(2, 4, 88.55, '订单202610290002货款收入（平台手续费0.45）', NOW() - INTERVAL 1 DAY),
(2, 4, 2586.00, '订单202610270006货款收入（平台手续费13.00）', NOW() - INTERVAL 4 DAY),
(2, 3, -2599.00, '订单202610270006退货退款扣款', NOW() - INTERVAL 3 DAY),
(3, 1, 200.00, '管理员充值', NOW() - INTERVAL 2 DAY),
(3, 4, 29.97, '订单202610290003货款收入（平台手续费0.03）', NOW() - INTERVAL 1 DAY),
(3, 4, 24.97, '订单202610310005货款收入（平台手续费0.03）', NOW() - INTERVAL 5 HOUR);

-- 轮播图
INSERT INTO banner (img_url, product_id, sort, status) VALUES
('/uploads/prod_1.jpg', 1, 1, 1),
('/uploads/prod_5.jpg', 5, 2, 1),
('/uploads/prod_8.jpg', 8, 3, 1);
