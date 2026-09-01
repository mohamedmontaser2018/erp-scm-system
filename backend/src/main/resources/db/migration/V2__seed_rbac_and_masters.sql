-- Seed RBAC (roles/permissions) and minimal master/reference data so the
-- application boots into a usable state and the smoke test has real records
-- to exercise the PR -> PO -> Receipt flow against.

INSERT INTO permissions (code, description) VALUES
    ('PR_CREATE', 'Create purchase requisitions'),
    ('PR_VIEW', 'View purchase requisitions'),
    ('PR_APPROVE', 'Approve or reject purchase requisitions'),
    ('PO_CREATE', 'Convert an approved PR into a purchase order'),
    ('PO_VIEW', 'View purchase orders'),
    ('PO_APPROVE', 'Approve purchase orders'),
    ('RECEIPT_CREATE', 'Post goods receipts against a purchase order'),
    ('RECEIPT_VIEW', 'View goods receipts'),
    ('INVENTORY_VIEW', 'View on-hand inventory'),
    ('INVENTORY_TRANSFER', 'Transfer on-hand inventory between locations'),
    ('ADMIN_USER_MANAGEMENT', 'Manage users, roles and permissions');

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'System administrator'),
    ('REQUESTER', 'Can raise purchase requisitions'),
    ('PROCUREMENT_MANAGER', 'Approves requisitions and purchase orders'),
    ('WAREHOUSE_CLERK', 'Posts goods receipts and manages inventory');

-- ADMIN: everything
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.name = 'ADMIN';

-- REQUESTER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'REQUESTER' AND p.code IN ('PR_CREATE', 'PR_VIEW', 'PO_VIEW', 'INVENTORY_VIEW');

-- PROCUREMENT_MANAGER
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'PROCUREMENT_MANAGER'
  AND p.code IN ('PR_VIEW', 'PR_APPROVE', 'PO_CREATE', 'PO_VIEW', 'PO_APPROVE', 'RECEIPT_VIEW', 'INVENTORY_VIEW');

-- WAREHOUSE_CLERK
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.name = 'WAREHOUSE_CLERK'
  AND p.code IN ('RECEIPT_CREATE', 'RECEIPT_VIEW', 'PO_VIEW', 'INVENTORY_VIEW', 'INVENTORY_TRANSFER');

-- Seed users. Password for all seed users is "Password123!" (bcrypt hash below).
INSERT INTO users (username, email, password_hash, full_name, approval_limit, enabled) VALUES
    ('admin', 'admin@erp-scm.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'System Administrator', 999999999.99, true),
    ('rrequester', 'requester@erp-scm.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Riya Requester', 0, true),
    ('mmanager', 'manager@erp-scm.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Marco Manager', 5000.00, true),
    ('lowlimitmanager', 'lowlimit@erp-scm.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Lee Low-Limit', 100.00, true),
    ('wclerk', 'clerk@erp-scm.local', '$2b$10$XhaHpjspcSArPgfYwpvhq.ItABiKnqSqjUeSsBBJFHFoH71TVtWGO', 'Cara Clerk', 0, true);

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'admin' AND r.name = 'ADMIN';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'rrequester' AND r.name = 'REQUESTER';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username IN ('mmanager', 'lowlimitmanager') AND r.name = 'PROCUREMENT_MANAGER';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'wclerk' AND r.name = 'WAREHOUSE_CLERK';

-- Master data
INSERT INTO categories (code, name) VALUES ('OFFICE', 'Office Supplies'), ('IT', 'IT Equipment');
INSERT INTO uoms (code, name) VALUES ('EA', 'Each'), ('BOX', 'Box');

INSERT INTO items (item_code, description, category_id, uom_id)
SELECT 'ITEM-LAPTOP', '14-inch business laptop', c.id, u.id
FROM categories c, uoms u WHERE c.code = 'IT' AND u.code = 'EA';

INSERT INTO items (item_code, description, category_id, uom_id)
SELECT 'ITEM-A4PAPER', 'A4 printer paper (box of 5 reams)', c.id, u.id
FROM categories c, uoms u WHERE c.code = 'OFFICE' AND u.code = 'BOX';

INSERT INTO suppliers (supplier_code, name, tax_id) VALUES ('SUP-001', 'Northwind Office Supply Co.', 'TAX-0001');
INSERT INTO supplier_sites (supplier_id, site_code, address_line1, city, country)
SELECT s.id, 'MAIN', '1 Industrial Way', 'Cairo', 'EG' FROM suppliers s WHERE s.supplier_code = 'SUP-001';

INSERT INTO warehouses (warehouse_code, name) VALUES ('WH-MAIN', 'Main Distribution Warehouse');
INSERT INTO subinventories (warehouse_id, sub_code, name)
SELECT w.id, 'GENERAL', 'General Stores' FROM warehouses w WHERE w.warehouse_code = 'WH-MAIN';
INSERT INTO locators (subinventory_id, locator_code)
SELECT s.id, 'A-01-01' FROM subinventories s WHERE s.sub_code = 'GENERAL';
