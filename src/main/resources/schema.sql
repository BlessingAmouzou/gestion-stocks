CREATE TABLE IF NOT EXISTS stocks(
    code_produit VARCHAR(30) NOT NULL,
    succursale VARCHAR(80) NOT NULL,
    quantite INTEGER NOT NULL CHECK (quantite >= 0),
    PRIMARY KEY (code_produit, succursale));