INSERT INTO stocks (code_produit, succursale, quantite)
VALUES ('LUN-001', 'Montréal', 12),
       ('LUN-001', 'Laval', 5)
ON CONFLICT DO NOTHING;