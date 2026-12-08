-- Cargos identificados em um edital. Guardados por versão do edital para não repetir a leitura pela IA.
CREATE TABLE cargo_edital (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    edital_versao_id BIGINT        NOT NULL REFERENCES edital_versao (id) ON DELETE CASCADE,
    nome             VARCHAR(200)  NOT NULL,
    ordem            INT           NOT NULL,
    identificado_em  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_cargo_edital_nome UNIQUE (edital_versao_id, nome)
);

CREATE INDEX ix_cargo_edital_versao ON cargo_edital (edital_versao_id);
