-- Cada preparação tem uma cor, usada para identificar a origem dos itens do catálogo.
ALTER TABLE preparacao ADD COLUMN cor VARCHAR(20);

-- Preparações já existentes recebem cores em sequência.
UPDATE preparacao p
SET cor = v.cor
FROM (
    SELECT id,
           (ARRAY['OCEANO','CORAL','MAR','VIOLETA','AMBAR','ARDOSIA','ROSA','TURQUESA'])
               [((ROW_NUMBER() OVER (ORDER BY id)) - 1) % 8 + 1] AS cor
    FROM preparacao
) v
WHERE p.id = v.id;

ALTER TABLE preparacao
    ALTER COLUMN cor SET NOT NULL,
    ADD CONSTRAINT ck_preparacao_cor CHECK (cor IN ('OCEANO','CORAL','MAR','VIOLETA','AMBAR','ARDOSIA','ROSA','TURQUESA'));
