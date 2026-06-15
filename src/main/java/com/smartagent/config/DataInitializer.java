package com.smartagent.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbc;

    public DataInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS products (
                id INT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                price DECIMAL(10,2) NOT NULL,
                stock INT NOT NULL
            )
        """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS users (
                id INT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(50) NOT NULL,
                email VARCHAR(100),
                phone VARCHAR(20)
            )
        """);
        jdbc.execute("""
            CREATE TABLE IF NOT EXISTS orders (
                id INT AUTO_INCREMENT PRIMARY KEY,
                user_name VARCHAR(50) NOT NULL,
                product_name VARCHAR(100) NOT NULL,
                quantity INT NOT NULL,
                total DECIMAL(10,2) NOT NULL,
                status VARCHAR(20) NOT NULL
            )
        """);

        // 只在空表时插入示例数据
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        if (count != null && count == 0) {
            jdbc.update("INSERT INTO products (name, price, stock) VALUES (?, ?, ?)", "机械键盘", 299.00, 150);
            jdbc.update("INSERT INTO products (name, price, stock) VALUES (?, ?, ?)", "无线鼠标", 89.00, 300);
            jdbc.update("INSERT INTO products (name, price, stock) VALUES (?, ?, ?)", "27寸显示器", 1899.00, 50);
            jdbc.update("INSERT INTO products (name, price, stock) VALUES (?, ?, ?)", "USB-C扩展坞", 159.00, 200);
            jdbc.update("INSERT INTO products (name, price, stock) VALUES (?, ?, ?)", "机械键盘Pro", 499.00, 80);
        }

        count = jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class);
        if (count != null && count == 0) {
            jdbc.update("INSERT INTO users (name, email, phone) VALUES (?, ?, ?)", "张三", "zhangsan@example.com", "13800001111");
            jdbc.update("INSERT INTO users (name, email, phone) VALUES (?, ?, ?)", "李四", "lisi@example.com", "13800002222");
            jdbc.update("INSERT INTO users (name, email, phone) VALUES (?, ?, ?)", "王五", "wangwu@example.com", "13800003333");
        }

        count = jdbc.queryForObject("SELECT COUNT(*) FROM orders", Integer.class);
        if (count != null && count == 0) {
            jdbc.update("INSERT INTO orders (user_name, product_name, quantity, total, status) VALUES (?, ?, ?, ?, ?)", "张三", "机械键盘", 1, 299.00, "已发货");
            jdbc.update("INSERT INTO orders (user_name, product_name, quantity, total, status) VALUES (?, ?, ?, ?, ?)", "李四", "无线鼠标", 2, 178.00, "待发货");
            jdbc.update("INSERT INTO orders (user_name, product_name, quantity, total, status) VALUES (?, ?, ?, ?, ?)", "王五", "27寸显示器", 1, 1899.00, "已完成");
            jdbc.update("INSERT INTO orders (user_name, product_name, quantity, total, status) VALUES (?, ?, ?, ?, ?)", "张三", "USB-C扩展坞", 1, 159.00, "已发货");
        }
    }
}
