CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(200) NOT NULL,
    description TEXT,
    slug VARCHAR(300) NOT NULL UNIQUE,
    price DECIMAL(10, 2) NOT NULL,
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    sku VARCHAR(50) UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    category_id UUID REFERENCES categories(id),
    created_by VARCHAR(100),
    updated_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP
);

CREATE INDEX idx_product_slug ON products(slug);
CREATE INDEX idx_product_category ON products(category_id);
CREATE INDEX idx_product_created_by ON products(created_by);
