-- 宠物购物商城数据库脚本
-- 数据库: pet_shop_mall

-- 创建数据库
CREATE DATABASE IF NOT EXISTS pet_shop_mall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE pet_shop_mall;

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20),
    real_name VARCHAR(50),
    address VARCHAR(255),
    avatar VARCHAR(255),
    status INT DEFAULT 1 COMMENT '1: 正常, 0: 禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 管理员表
CREATE TABLE IF NOT EXISTS admins (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    phone VARCHAR(20),
    real_name VARCHAR(50),
    role VARCHAR(20) DEFAULT 'ADMIN' COMMENT 'ADMIN: 管理员, SUPER_ADMIN: 超级管理员',
    status INT DEFAULT 1 COMMENT '1: 正常, 0: 禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 商品分类表
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    parent_id BIGINT DEFAULT 0 COMMENT '0: 一级分类, 其他: 父分类ID',
    icon VARCHAR(255),
    sort INT DEFAULT 0 COMMENT '排序',
    status INT DEFAULT 1 COMMENT '1: 启用, 0: 禁用',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 商品表
CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    subtitle VARCHAR(500) COMMENT '副标题',
    main_image VARCHAR(255),
    sub_images TEXT COMMENT '子图片, 逗号分隔',
    detail TEXT COMMENT '商品详情(富文本)',
    price DECIMAL(10, 2) NOT NULL COMMENT '原价',
    promotion_price DECIMAL(10, 2) COMMENT '促销价',
    stock INT NOT NULL DEFAULT 0 COMMENT '库存',
    sales INT DEFAULT 0 COMMENT '销量',
    unit VARCHAR(20) COMMENT '单位, 如: 件, 袋',
    brand VARCHAR(100) COMMENT '品牌',
    spec VARCHAR(200) COMMENT '规格',
    status INT DEFAULT 1 COMMENT '1: 上架, 0: 下架',
    is_hot INT DEFAULT 0 COMMENT '1: 热销, 0: 普通',
    is_new INT DEFAULT 0 COMMENT '1: 新品, 0: 普通',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category_id (category_id),
    INDEX idx_status (status),
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 购物车表
CREATE TABLE IF NOT EXISTS carts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 1 COMMENT '数量',
    selected INT DEFAULT 1 COMMENT '1: 选中, 0: 未选中',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    UNIQUE KEY uk_user_product (user_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订单表
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no VARCHAR(64) NOT NULL UNIQUE COMMENT '订单号',
    user_id BIGINT NOT NULL,
    receiver_name VARCHAR(50) NOT NULL COMMENT '收货人姓名',
    receiver_phone VARCHAR(20) NOT NULL COMMENT '收货人电话',
    receiver_address VARCHAR(255) NOT NULL COMMENT '收货地址',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    pay_amount DECIMAL(10, 2) NOT NULL COMMENT '实际支付金额',
    postage DECIMAL(10, 2) DEFAULT 0 COMMENT '运费',
    status INT DEFAULT 0 COMMENT '0: 待付款, 1: 待发货, 2: 待收货, 3: 已完成, 4: 已取消, 5: 售后中',
    payment_type INT DEFAULT 1 COMMENT '1: 支付宝, 2: 微信, 3: 银行卡',
    payment_time DATETIME COMMENT '支付时间',
    send_time DATETIME COMMENT '发货时间',
    receive_time DATETIME COMMENT '收货时间',
    cancel_time DATETIME COMMENT '取消时间',
    remark VARCHAR(500) COMMENT '订单备注',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_order_no (order_no),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订单详情表
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(200) NOT NULL,
    product_image VARCHAR(255),
    current_unit_price DECIMAL(10, 2) NOT NULL COMMENT '购买时单价',
    quantity INT NOT NULL COMMENT '购买数量',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '总金额',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_order_id (order_id),
    INDEX idx_order_no (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 评价表
CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    rating INT NOT NULL DEFAULT 5 COMMENT '评分: 1-5星',
    content TEXT NOT NULL COMMENT '评价内容',
    images TEXT COMMENT '评价图片, 逗号分隔',
    status INT DEFAULT 0 COMMENT '0: 待审核, 1: 已通过, 2: 已拒绝',
    reply TEXT COMMENT '商家回复',
    is_anonymous INT DEFAULT 0 COMMENT '1: 匿名, 0: 实名',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_product_id (product_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 购物车视图(用于展示购物车商品详情)
CREATE OR REPLACE VIEW cart_item_view AS
SELECT 
    c.id,
    c.user_id,
    c.product_id,
    c.quantity,
    c.selected,
    p.name,
    p.main_image,
    p.price,
    p.promotion_price,
    p.stock,
    p.status AS product_status
FROM carts c
JOIN products p ON c.product_id = p.id;

-- 初始化管理员账号 (密码: admin123, 需要使用BCrypt加密)
INSERT INTO admins (username, password, email, real_name, role) VALUES 
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', 'admin@petshop.com', '管理员', 'SUPER_ADMIN');

-- 初始化商品分类
INSERT INTO categories (name, parent_id, sort) VALUES 
('狗狗用品', 0, 1),
('猫咪用品', 0, 2),
('小宠用品', 0, 3),
('宠物食品', 0, 4),
('宠物玩具', 0, 5),
('宠物医疗', 0, 6);

INSERT INTO categories (name, parent_id, sort) VALUES 
('狗粮', 1, 1),
('狗零食', 1, 2),
('狗用品', 1, 3),
('猫粮', 2, 1),
('猫零食', 2, 2),
('猫用品', 2, 3);

-- 初始化商品数据
INSERT INTO products (category_id, name, subtitle, price, promotion_price, stock, sales, unit, brand, status, is_hot, is_new) VALUES 
(7, '皇家狗粮幼犬粮2kg', '适合2-12月龄幼犬，营养均衡，促进生长发育', 168.00, 158.00, 100, 256, '袋', '皇家', 1, 1, 0),
(7, '宝路狗粮成犬粮10kg', '牛肉味，适合所有品种成犬，美毛护肤', 298.00, 268.00, 50, 189, '袋', '宝路', 1, 1, 0),
(10, '渴望猫粮5.4kg', '无谷配方，高蛋白，适合全年龄猫咪', 568.00, 528.00, 30, 156, '袋', '渴望', 1, 1, 1),
(10, '皇家猫粮成猫粮2kg', '室内成猫专用，控制毛球，呵护泌尿系统', 188.00, 178.00, 80, 312, '袋', '皇家', 1, 0, 0),
(4, '狗狗牛肉条500g', '新鲜牛肉制作，训练奖励零食，磨牙洁齿', 38.00, 32.00, 200, 568, '袋', '麦富迪', 1, 1, 0),
(11, '猫罐头85g*12罐', '金枪鱼白肉，营养补水，猫咪爱吃', 88.00, 78.00, 150, 423, '盒', '希宝', 1, 1, 0),
(9, '狗狗牵引绳套装', '可调节牵引绳+胸背带，舒适安全，适合中小型犬', 58.00, 48.00, 100, 178, '套', '多尼斯', 1, 0, 0),
(12, '猫砂盆大号', '全封闭除臭猫砂盆，防外溅，易清洁', 98.00, 88.00, 80, 98, '个', '爱丽思', 1, 0, 1),
(5, '宠物玩具球套装', '耐咬发声玩具球，狗狗解闷神器，磨牙洁齿', 45.00, 38.00, 120, 234, '套', '宜特', 1, 1, 0),
(6, '宠物驱虫药体内外同驱', '犬猫通用，安全有效，每月一次', 128.00, 108.00, 60, 145, '盒', '大宠爱', 1, 0, 0);

-- 初始化普通用户 (密码: 123456)
INSERT INTO users (username, password, email, phone, real_name, address) VALUES 
('user1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', 'user1@example.com', '13800138001', '张三', '北京市朝阳区某某街道123号'),
('user2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5E', 'user2@example.com', '13800138002', '李四', '上海市浦东新区某某路456号');
