-- ERP SCM initial schema
-- Naming convention: snake_case tables/columns, BIGSERIAL surrogate keys.
-- Every business table carries: id, created_at, created_by, updated_at, updated_by, status, version.

-- =========================================================================
-- RBAC
-- =========================================================================
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(200) NOT NULL,
    approval_limit  NUMERIC(18,2) NOT NULL DEFAULT 0,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE roles (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(300),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE permissions (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(300),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE user_roles (
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- =========================================================================
-- Item master / inventory structure
-- =========================================================================
CREATE TABLE categories (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE uoms (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(20) NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE items (
    id              BIGSERIAL PRIMARY KEY,
    item_code       VARCHAR(50) NOT NULL UNIQUE,
    description     VARCHAR(300) NOT NULL,
    category_id     BIGINT NOT NULL REFERENCES categories(id),
    uom_id          BIGINT NOT NULL REFERENCES uoms(id),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE suppliers (
    id              BIGSERIAL PRIMARY KEY,
    supplier_code   VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    tax_id          VARCHAR(50),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE supplier_sites (
    id              BIGSERIAL PRIMARY KEY,
    supplier_id     BIGINT NOT NULL REFERENCES suppliers(id),
    site_code       VARCHAR(50) NOT NULL,
    address_line1   VARCHAR(300),
    city            VARCHAR(100),
    country         VARCHAR(100),
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (supplier_id, site_code)
);

CREATE TABLE warehouses (
    id              BIGSERIAL PRIMARY KEY,
    warehouse_code  VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(200) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE subinventories (
    id              BIGSERIAL PRIMARY KEY,
    warehouse_id    BIGINT NOT NULL REFERENCES warehouses(id),
    sub_code        VARCHAR(50) NOT NULL,
    name            VARCHAR(200) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (warehouse_id, sub_code)
);

CREATE TABLE locators (
    id              BIGSERIAL PRIMARY KEY,
    subinventory_id BIGINT NOT NULL REFERENCES subinventories(id),
    locator_code    VARCHAR(50) NOT NULL,
    status          VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    version         BIGINT NOT NULL DEFAULT 0,
    UNIQUE (subinventory_id, locator_code)
);

-- =========================================================================
-- Procurement: Purchase Requisition -> Purchase Order -> Receipt
-- =========================================================================
CREATE TABLE purchase_requisitions (
    id                  BIGSERIAL PRIMARY KEY,
    pr_number           VARCHAR(50) NOT NULL UNIQUE,
    requester_id        BIGINT NOT NULL REFERENCES users(id),
    justification       VARCHAR(500),
    total_amount        NUMERIC(18,2) NOT NULL DEFAULT 0,
    status              VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    approved_by         BIGINT REFERENCES users(id),
    approved_at         TIMESTAMPTZ,
    rejection_reason    VARCHAR(500),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE purchase_requisition_lines (
    id                      BIGSERIAL PRIMARY KEY,
    purchase_requisition_id BIGINT NOT NULL REFERENCES purchase_requisitions(id) ON DELETE CASCADE,
    line_number             INT NOT NULL,
    item_id                 BIGINT NOT NULL REFERENCES items(id),
    quantity                NUMERIC(18,4) NOT NULL,
    uom_id                  BIGINT NOT NULL REFERENCES uoms(id),
    unit_price              NUMERIC(18,2) NOT NULL,
    line_amount             NUMERIC(18,2) NOT NULL,
    status                  VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0,
    UNIQUE (purchase_requisition_id, line_number)
);

CREATE TABLE purchase_orders (
    id                      BIGSERIAL PRIMARY KEY,
    po_number               VARCHAR(50) NOT NULL UNIQUE,
    source_pr_id            BIGINT NOT NULL REFERENCES purchase_requisitions(id),
    supplier_id             BIGINT NOT NULL REFERENCES suppliers(id),
    supplier_site_id        BIGINT REFERENCES supplier_sites(id),
    warehouse_id            BIGINT NOT NULL REFERENCES warehouses(id),
    total_amount            NUMERIC(18,2) NOT NULL DEFAULT 0,
    status                  VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE purchase_order_lines (
    id                      BIGSERIAL PRIMARY KEY,
    purchase_order_id       BIGINT NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    line_number             INT NOT NULL,
    source_pr_line_id       BIGINT REFERENCES purchase_requisition_lines(id),
    item_id                 BIGINT NOT NULL REFERENCES items(id),
    ordered_quantity        NUMERIC(18,4) NOT NULL,
    received_quantity       NUMERIC(18,4) NOT NULL DEFAULT 0,
    uom_id                  BIGINT NOT NULL REFERENCES uoms(id),
    unit_price              NUMERIC(18,2) NOT NULL,
    line_amount             NUMERIC(18,2) NOT NULL,
    status                  VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0,
    UNIQUE (purchase_order_id, line_number),
    CONSTRAINT chk_po_line_not_over_received CHECK (received_quantity <= ordered_quantity)
);

CREATE TABLE receipts (
    id                      BIGSERIAL PRIMARY KEY,
    receipt_number          VARCHAR(50) NOT NULL UNIQUE,
    purchase_order_id       BIGINT NOT NULL REFERENCES purchase_orders(id),
    received_by             BIGINT NOT NULL REFERENCES users(id),
    received_at             TIMESTAMPTZ NOT NULL DEFAULT now(),
    status                  VARCHAR(30) NOT NULL DEFAULT 'POSTED',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE receipt_lines (
    id                      BIGSERIAL PRIMARY KEY,
    receipt_id              BIGINT NOT NULL REFERENCES receipts(id) ON DELETE CASCADE,
    purchase_order_line_id  BIGINT NOT NULL REFERENCES purchase_order_lines(id),
    item_id                 BIGINT NOT NULL REFERENCES items(id),
    quantity_received       NUMERIC(18,4) NOT NULL CHECK (quantity_received > 0),
    subinventory_id         BIGINT NOT NULL REFERENCES subinventories(id),
    locator_id              BIGINT NOT NULL REFERENCES locators(id),
    inspection_status       VARCHAR(30) NOT NULL DEFAULT 'ACCEPTED',
    status                  VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0
);

-- =========================================================================
-- Inventory
-- =========================================================================
CREATE TABLE inventory_transactions (
    id                      BIGSERIAL PRIMARY KEY,
    item_id                 BIGINT NOT NULL REFERENCES items(id),
    warehouse_id            BIGINT NOT NULL REFERENCES warehouses(id),
    subinventory_id         BIGINT NOT NULL REFERENCES subinventories(id),
    locator_id              BIGINT NOT NULL REFERENCES locators(id),
    transaction_type        VARCHAR(30) NOT NULL,
    quantity                NUMERIC(18,4) NOT NULL,
    source_type             VARCHAR(30) NOT NULL,
    source_id               BIGINT,
    status                  VARCHAR(30) NOT NULL DEFAULT 'COMPLETED',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE onhand_quantities (
    id                      BIGSERIAL PRIMARY KEY,
    item_id                 BIGINT NOT NULL REFERENCES items(id),
    warehouse_id            BIGINT NOT NULL REFERENCES warehouses(id),
    subinventory_id         BIGINT NOT NULL REFERENCES subinventories(id),
    locator_id              BIGINT NOT NULL REFERENCES locators(id),
    quantity                NUMERIC(18,4) NOT NULL DEFAULT 0,
    status                  VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    version                 BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_onhand_item_location UNIQUE (item_id, subinventory_id, locator_id)
);

-- =========================================================================
-- Audit
-- =========================================================================
CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users(id),
    entity          VARCHAR(100) NOT NULL,
    entity_id       BIGINT NOT NULL,
    action          VARCHAR(50) NOT NULL,
    old_value       TEXT,
    new_value       TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_pr_status ON purchase_requisitions(status);
CREATE INDEX idx_po_status ON purchase_orders(status);
CREATE INDEX idx_po_line_po ON purchase_order_lines(purchase_order_id);
CREATE INDEX idx_receipt_po ON receipts(purchase_order_id);
CREATE INDEX idx_inv_txn_item ON inventory_transactions(item_id);
CREATE INDEX idx_audit_entity ON audit_logs(entity, entity_id);
