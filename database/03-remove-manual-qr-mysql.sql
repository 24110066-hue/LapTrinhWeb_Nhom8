-- MySQL 8.x; chay bang root/DB admin co quyen ALTER va DROP.
-- Dung web va sao luu database truoc khi chay. Khong import lai du lieu mau.
-- Don cu giu nguyen ID, trang thai, so tien, tham chieu giao dich va lich su.
-- Don cu chua thanh toan: huy va dat lai COD/VNPAY; khong tu doi sang COD.
USE pcstore_vscode;

SET @pcstore_previous_safe_updates = @@SESSION.SQL_SAFE_UPDATES;
SET SESSION SQL_SAFE_UPDATES = 0;
UPDATE pc_purchase_order SET payment_method='LEGACY'
WHERE payment_method='BANK_TRANSFER';
SET SESSION SQL_SAFE_UPDATES = @pcstore_previous_safe_updates;

-- Ma giao dich cu da duoc luu tai pc_purchase_order.payment_reference.
DROP TABLE IF EXISTS pc_bank_transfer_receipt;

SET @pcstore_cleanup_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
         AND table_name='pc_purchase_order' AND column_name='bank_name'),
  'ALTER TABLE pc_purchase_order DROP COLUMN bank_name', 'SELECT 1');
PREPARE pcstore_cleanup_stmt FROM @pcstore_cleanup_sql;
EXECUTE pcstore_cleanup_stmt;
DEALLOCATE PREPARE pcstore_cleanup_stmt;

SET @pcstore_cleanup_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
         AND table_name='pc_purchase_order' AND column_name='bank_holder'),
  'ALTER TABLE pc_purchase_order DROP COLUMN bank_holder', 'SELECT 1');
PREPARE pcstore_cleanup_stmt FROM @pcstore_cleanup_sql;
EXECUTE pcstore_cleanup_stmt;
DEALLOCATE PREPARE pcstore_cleanup_stmt;

SET @pcstore_cleanup_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
         AND table_name='pc_purchase_order' AND column_name='bank_account'),
  'ALTER TABLE pc_purchase_order DROP COLUMN bank_account', 'SELECT 1');
PREPARE pcstore_cleanup_stmt FROM @pcstore_cleanup_sql;
EXECUTE pcstore_cleanup_stmt;
DEALLOCATE PREPARE pcstore_cleanup_stmt;

SET @pcstore_cleanup_sql = IF(
  EXISTS(SELECT 1 FROM information_schema.columns WHERE table_schema=DATABASE()
         AND table_name='pc_purchase_order' AND column_name='bank_qr'),
  'ALTER TABLE pc_purchase_order DROP COLUMN bank_qr', 'SELECT 1');
PREPARE pcstore_cleanup_stmt FROM @pcstore_cleanup_sql;
EXECUTE pcstore_cleanup_stmt;
DEALLOCATE PREPARE pcstore_cleanup_stmt;

SELECT payment_method, payment_state, COUNT(*) AS order_count
FROM pc_purchase_order GROUP BY payment_method, payment_state;
