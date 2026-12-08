-- Etapa 7 (opção B): comparação das ocorrências do edital com o catálogo.
-- Cada ocorrência tem uma situação: PENDENTE, RESOLVIDA (ligada a um item do catálogo) ou IGNORADA.
-- Nada é vinculado sem decisão do responsável.

ALTER TABLE ocorrencia_edital
    ADD COLUMN situacao VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',
    ADD COLUMN item_catalogo_nivel VARCHAR(20),
    ADD COLUMN item_catalogo_id BIGINT,
    ADD CONSTRAINT ck_ocorrencia_situacao CHECK (situacao IN ('PENDENTE', 'RESOLVIDA', 'IGNORADA')),
    ADD CONSTRAINT ck_ocorrencia_item_catalogo CHECK (
        (situacao = 'RESOLVIDA' AND item_catalogo_id IS NOT NULL AND item_catalogo_nivel IS NOT NULL)
        OR (situacao <> 'RESOLVIDA' AND item_catalogo_id IS NULL AND item_catalogo_nivel IS NULL)
    ),
    ADD CONSTRAINT ck_ocorrencia_item_nivel CHECK (
        item_catalogo_nivel IS NULL OR item_catalogo_nivel IN ('DISCIPLINA', 'TOPICO', 'SUBTOPICO')
    );

CREATE INDEX ix_ocorrencia_situacao ON ocorrencia_edital (preparacao_id, situacao);
