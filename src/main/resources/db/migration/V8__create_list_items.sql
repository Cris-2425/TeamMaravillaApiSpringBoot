CREATE TABLE list_items (
    list_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    product_id VARCHAR(64) COLLATE utf8mb4_0900_bin NOT NULL,
    quantity INT NOT NULL,
    checked BOOLEAN NOT NULL,
    position INT NOT NULL,
    added_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_list_items PRIMARY KEY (list_id, product_id),
    CONSTRAINT uk_list_items_position UNIQUE (list_id, position),
    CONSTRAINT fk_list_items_list FOREIGN KEY (list_id) REFERENCES shopping_lists(id) ON DELETE CASCADE,
    CONSTRAINT fk_list_items_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT ck_list_items_quantity CHECK (quantity >= 1),
    CONSTRAINT ck_list_items_checked CHECK (checked IN (0, 1)),
    CONSTRAINT ck_list_items_position CHECK (position >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_as_ci;
