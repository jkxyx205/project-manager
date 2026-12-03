-- t_customer_contact 增加「首选项联系人」列 —— 对应实体 CustomerContact.primary
-- primary 是 MySQL 保留字，框架生成 SQL 不加反引号，故物理列名统一为 is_primary
-- 执行前请确认数据库连接（product-manager 库）

-- 情况一：列已按 `primary` 建出 → 重命名
ALTER TABLE t_customer_contact CHANGE COLUMN `primary` is_primary bit NULL COMMENT '首选项联系人';

-- 情况二：列尚不存在 → 新增
-- ALTER TABLE t_customer_contact ADD COLUMN is_primary bit NULL COMMENT '首选项联系人';

-- 存量回填：客户只有一条联系人时，默认即首选项
UPDATE t_customer_contact ct
JOIN (
    SELECT instance_id
    FROM t_customer_contact
    WHERE is_deleted = 0
    GROUP BY instance_id
    HAVING COUNT(*) = 1
) only_one ON only_one.instance_id = ct.instance_id
SET ct.is_primary = 1
WHERE ct.is_deleted = 0;
