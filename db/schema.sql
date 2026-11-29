-- ============================================================
-- 校园二手交易系统 数据库建表脚本
-- 数据库: 2024011448  字符集: utf8mb4
-- 执行方式: mysql --default-character-set=utf8mb4 -uroot -p 2024011448 < schema.sql
-- 然后执行种子数据: mysql --default-character-set=utf8mb4 -uroot -p 2024011448 < data.sql
-- 注意: Windows 下必须加 --default-character-set=utf8mb4，否则中文会因 GBK 误读报错
-- ============================================================

DROP TABLE IF EXISTS wallets;
DROP TABLE IF EXISTS complaint;
DROP TABLE IF EXISTS return_apply;
DROP TABLE IF EXISTS escrow;
DROP TABLE IF EXISTS comment;
DROP TABLE IF EXISTS cart;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS banner;
DROP TABLE IF EXISTS products;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS users;

-- 用户表（普通用户/管理员/商家）
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(100) NOT NULL COMMENT '密码(bcrypt加密)',
  `name` varchar(50) NOT NULL COMMENT '姓名',
  `phone` varchar(20) NOT NULL COMMENT '手机号',
  `email` varchar(50) DEFAULT NULL COMMENT '邮箱',
  `city` varchar(50) DEFAULT NULL COMMENT '城市',
  `gender` tinyint DEFAULT NULL COMMENT '性别 0女 1男',
  `bank_account` varchar(16) DEFAULT NULL COMMENT '16位银行卡号',
  `role` tinyint NOT NULL COMMENT '角色 1普通用户 2管理员 3商家',
  `audit_status` tinyint NOT NULL DEFAULT '0' COMMENT '审核状态 0待审核 1审核通过 2拒绝',
  `wallet_balance` decimal(10,2) DEFAULT '0.00' COMMENT '钱包余额',
  `points` int DEFAULT '0' COMMENT '积分',
  `merchant_level` tinyint DEFAULT NULL COMMENT '商家等级1~5(普通用户null)',
  `merchant_rate` decimal(5,4) DEFAULT NULL COMMENT '商家费率(小数: 0.001=0.1%)',
  `shop_name` varchar(100) DEFAULT NULL COMMENT '店铺名称',
  `shop_status` tinyint DEFAULT '1' COMMENT '店铺状态 1营业 0歇业下架',
  `id_card_img` varchar(255) DEFAULT NULL COMMENT '身份证图片地址',
  `license_img` varchar(255) DEFAULT NULL COMMENT '营业执照图片地址',
  `ban_publish_until` datetime DEFAULT NULL COMMENT '禁发商品截止时间(惩罚)',
  `force_close_until` datetime DEFAULT NULL COMMENT '强制关店截止时间(惩罚)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- 商品分类表
CREATE TABLE `category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_name` varchar(50) NOT NULL COMMENT '分类名称',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品分类表';

-- 商品表
CREATE TABLE `products` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `merchant_id` bigint NOT NULL COMMENT '商家id',
  `product_name` varchar(100) NOT NULL COMMENT '商品名称',
  `category_id` bigint DEFAULT NULL COMMENT '分类id',
  `original_price` decimal(10,2) NOT NULL COMMENT '原价',
  `discount_price` decimal(10,2) NOT NULL COMMENT '折扣售价',
  `size` varchar(50) DEFAULT NULL COMMENT '尺寸规格',
  `img_urls` text COMMENT '多张图片地址(逗号分隔)',
  `description` text COMMENT '使用说明/描述',
  `allow_bargain` tinyint DEFAULT '0' COMMENT '是否允许议价 0否 1是',
  `stock` int NOT NULL DEFAULT '0' COMMENT '库存数量',
  `old_degree` varchar(20) DEFAULT NULL COMMENT '新旧程度(全新/九成新/八成新等)',
  `sales` int DEFAULT '0' COMMENT '历史销量',
  `audit_status` tinyint NOT NULL DEFAULT '0' COMMENT '审核状态 0待审核 1通过 2拒绝',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '商品状态 0下架 1在售 2售罄',
  `off_by_shop` int NOT NULL DEFAULT '0' COMMENT '歇业时被下架的标记 1是 0否',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_merchant` (`merchant_id`),
  KEY `idx_category` (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';

-- 购物车表
CREATE TABLE `cart` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户id',
  `product_id` bigint NOT NULL COMMENT '商品id',
  `num` int NOT NULL DEFAULT '1' COMMENT '数量',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车表';

-- 订单表
CREATE TABLE `orders` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_no` varchar(50) NOT NULL COMMENT '订单号',
  `buyer_id` bigint NOT NULL COMMENT '买家id',
  `merchant_id` bigint NOT NULL COMMENT '商家id',
  `product_id` bigint NOT NULL COMMENT '商品id',
  `product_num` int NOT NULL COMMENT '购买数量',
  `total_amount` decimal(10,2) NOT NULL COMMENT '订单总金额',
  `use_points` int DEFAULT '0' COMMENT '抵扣积分',
  `real_pay` decimal(10,2) NOT NULL COMMENT '实付金额',
  `status` tinyint NOT NULL DEFAULT '1' COMMENT '订单状态 1待收货 2已完成 3退货申请中 4已退货退款',
  `is_auto_confirm` tinyint DEFAULT '0' COMMENT '是否7天自动确认 0否 1是',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认收货时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';

-- 托管资金表(中间账户)
CREATE TABLE `escrow` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '订单id',
  `amount` decimal(10,2) NOT NULL COMMENT '托管金额',
  `status` tinyint NOT NULL COMMENT '0待结算 1已结算给商家',
  `fee` decimal(10,2) DEFAULT '0.00' COMMENT '平台手续费',
  `settle_time` datetime DEFAULT NULL COMMENT '结算时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='托管资金表';

-- 退货申请表
CREATE TABLE `return_apply` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '订单id',
  `reason` text COMMENT '退货原因',
  `status` tinyint NOT NULL DEFAULT '0' COMMENT '0待商家审核 1同意退货 2拒绝',
  `apply_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退货申请表';

-- 评价表(同一订单一行: 买家评商品/商家 + 商家评买家)
CREATE TABLE `comment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL COMMENT '订单id',
  `product_id` bigint NOT NULL,
  `buyer_id` bigint NOT NULL,
  `merchant_id` bigint NOT NULL,
  `product_score` tinyint DEFAULT NULL COMMENT '商品星级1-5',
  `merchant_score` tinyint DEFAULT NULL COMMENT '商家服务星级1-5',
  `buyer_score` tinyint DEFAULT NULL COMMENT '商家对买家评价1-5',
  `product_content` text COMMENT '买家对商品的评价',
  `merchant_content` text COMMENT '买家对商家的评价',
  `buyer_content` text COMMENT '商家对买家的评价',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_product` (`product_id`),
  KEY `idx_merchant` (`merchant_id`),
  KEY `idx_buyer` (`buyer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评价表';

-- 钱包流水表
CREATE TABLE `wallets` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL COMMENT '用户id',
  `type` tinyint NOT NULL COMMENT '类型 1充值 2消费 3退款 4货款收入',
  `change_amount` decimal(10,2) NOT NULL COMMENT '变动金额(正入负出)',
  `remark` varchar(200) DEFAULT NULL COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='钱包流水表';

-- 首页轮播图表
CREATE TABLE `banner` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `img_url` varchar(255) NOT NULL COMMENT '图片地址',
  `product_id` bigint DEFAULT NULL COMMENT '跳转商品id',
  `sort` int DEFAULT '0' COMMENT '排序(小在前)',
  `status` tinyint DEFAULT '1' COMMENT '1启用 0停用',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='轮播图表';

-- 聊天消息表（买家和商家约定线下交易用）
CREATE TABLE `chat_message` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `sender_id` bigint NOT NULL COMMENT '发送人id',
  `receiver_id` bigint NOT NULL COMMENT '接收人id',
  `content` varchar(500) NOT NULL COMMENT '消息内容',
  `is_read` tinyint DEFAULT '0' COMMENT '0未读 1已读',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_sender` (`sender_id`),
  KEY `idx_receiver` (`receiver_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='聊天消息表';

-- 投诉表（买家对商家的投诉）
CREATE TABLE `complaint` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint DEFAULT NULL COMMENT '关联订单id(可空)',
  `buyer_id` bigint NOT NULL COMMENT '投诉人(买家)id',
  `merchant_id` bigint NOT NULL COMMENT '被投诉商家id',
  `content` text NOT NULL COMMENT '投诉内容',
  `evidence_img` varchar(1000) DEFAULT NULL COMMENT '证据图片URL(逗号分隔)',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审核 1审核通过 2驳回',
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '驳回原因',
  `confirm_status` tinyint DEFAULT NULL COMMENT 'null未确认 1确认投诉 0取消投诉',
  `confirm_time` datetime DEFAULT NULL COMMENT '确认/取消时间',
  `expire_time` datetime DEFAULT NULL COMMENT '7天处理截止时间(审核通过时+7天)',
  `expired` tinyint NOT NULL DEFAULT 0 COMMENT '1=已过处理时间',
  `acknowledged` tinyint NOT NULL DEFAULT 0 COMMENT '1=管理员已确认超时提示',
  `report_status` tinyint DEFAULT NULL COMMENT 'null未提交 0待审核 1通过 2驳回',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_merchant` (`merchant_id`),
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='投诉表';

-- 投诉处理结果报告表（商家7天处理期内提交，管理员审核）
CREATE TABLE `complaint_report` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `complaint_id` bigint NOT NULL COMMENT '投诉id',
  `merchant_id` bigint NOT NULL COMMENT '商家id',
  `content` text NOT NULL COMMENT '处理陈述',
  `img` varchar(1000) DEFAULT NULL COMMENT '证据图片URL(逗号分隔)',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2驳回',
  `reject_reason` varchar(500) DEFAULT NULL COMMENT '驳回原因',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  `audit_time` datetime DEFAULT NULL COMMENT '审核时间',
  PRIMARY KEY (`id`),
  KEY `idx_complaint` (`complaint_id`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='投诉处理结果报告表';

-- 黑名单表（恶意购买者拉黑：merchant_id 为空 = 平台拉黑，否则为某商家拉黑）
CREATE TABLE `blacklist` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `buyer_id` bigint NOT NULL COMMENT '被拉黑买家id',
  `merchant_id` bigint DEFAULT NULL COMMENT '拉黑商家id(空=平台拉黑)',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_buyer` (`buyer_id`),
  KEY `idx_merchant` (`merchant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='黑名单表';
