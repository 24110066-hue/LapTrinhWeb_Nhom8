USE pcstore_vscode;
SHOW TABLES;
SELECT COUNT(*) AS so_san_pham FROM pc_product;
SELECT COUNT(*) AS so_cua_hang FROM pc_shop;
SELECT email, role, enabled FROM pc_user_account ORDER BY role, email;
SELECT id, status, total FROM pc_purchase_order ORDER BY id DESC LIMIT 20;
