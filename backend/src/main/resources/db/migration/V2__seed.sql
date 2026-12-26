-- Demo data. The accounts are public: they are listed in the README and must not exist in production.
-- Ids are left to the identity columns so that new rows do not collide with these.
INSERT INTO users (email, password_hash, name, role) VALUES
    ('admin@blossom.demo', '$2a$10$UUhjZGbx.sY/XC2HS1ZPRuFPQ5N9tSjLvNTGfFIHDma3LLkdRhZOG', 'Demo Admin', 'ADMIN'),
    ('customer@blossom.demo', '$2a$10$ICwFkiDwsrY4ta4HoSl9YO/44s1bdTCBKe6c3YKkk/pHvqS9jXVSS', 'Demo Customer', 'CUSTOMER');

INSERT INTO products (type, name, description, category, price, stock, weight, download_url) VALUES
    ('PHYSICAL', 'Wireless Mechanical Keyboard', 'Compact 75% keyboard with hot-swappable switches and Bluetooth.', 'ELECTRONICS', 89.90, 25, 0.820, NULL),
    ('PHYSICAL', 'Noise Cancelling Headphones', 'Over-ear headphones with active noise cancelling and 30-hour battery.', 'ELECTRONICS', 199.00, 12, 0.265, NULL),
    ('PHYSICAL', '27-inch 4K Monitor', 'IPS panel with USB-C input and height adjustable stand.', 'ELECTRONICS', 329.99, 0, 6.100, NULL),
    ('PHYSICAL', 'Designing Data-Intensive Systems', 'Paperback guide to storage, replication and distributed processing.', 'BOOKS', 42.50, 40, 0.910, NULL),
    ('DIGITAL', 'Practical REST APIs (E-book)', 'A hands-on e-book about designing clear and stable HTTP APIs.', 'BOOKS', 18.00, NULL, NULL, 'https://downloads.blossom.demo/practical-rest-apis.epub'),
    ('PHYSICAL', 'Organic Cotton T-Shirt', 'Unisex crew neck t-shirt made of certified organic cotton.', 'CLOTHING', 19.95, 120, 0.180, NULL),
    ('PHYSICAL', 'Waterproof Rain Jacket', 'Lightweight packable jacket with sealed seams and adjustable hood.', 'CLOTHING', 74.00, 18, 0.390, NULL),
    ('PHYSICAL', 'Ceramic Pour-Over Coffee Set', 'Dripper, carafe and two cups in matte stoneware.', 'HOME', 54.90, 15, 1.450, NULL),
    ('PHYSICAL', 'LED Desk Lamp', 'Dimmable lamp with three colour temperatures and a USB charging port.', 'HOME', 34.50, 33, 0.960, NULL),
    ('DIGITAL', 'Photo Editor Pro License', 'Perpetual single-user license for desktop photo editing.', 'SOFTWARE', 59.00, NULL, NULL, 'https://downloads.blossom.demo/photo-editor-pro.zip'),
    ('DIGITAL', 'Password Manager (1-Year)', 'One-year subscription with encrypted sync across five devices.', 'SOFTWARE', 29.99, NULL, NULL, 'https://downloads.blossom.demo/password-manager.zip'),
    ('DIGITAL', 'Home Budget Planner Templates', 'Spreadsheet templates to plan monthly expenses and savings goals.', 'HOME', 7.50, NULL, NULL, 'https://downloads.blossom.demo/budget-planner.zip');
