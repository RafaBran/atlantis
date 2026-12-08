-- Etapa 7 (parcial): ocorrências do edital. Ao aprovar uma extração, cada item vira uma
-- ocorrência vinculada à preparação, com texto original, página e cargo. Não entra no catálogo.

CREATE TABLE ocorrencia_edital (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    preparacao_id  BIGINT       NOT NULL REFERENCES preparacao (id),
    extracao_id    BIGINT       NOT NULL REFERENCES extracao_edital (id) ON DELETE CASCADE,
    pai_id         BIGINT       REFERENCES ocorrencia_edital (id) ON DELETE CASCADE,
    nivel          VARCHAR(20)  NOT NULL,
    nome           VARCHAR(200) NOT NULL,
    texto_original TEXT,
    pagina         INTEGER,
    escopo         VARCHAR(20),
    cargo          VARCHAR(200),
    ordem          INTEGER      NOT NULL,
    criada_em      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_ocorrencia_nivel CHECK (nivel IN ('DISCIPLINA', 'TOPICO', 'SUBTOPICO')),
    CONSTRAINT ck_ocorrencia_escopo CHECK (escopo IS NULL OR escopo IN ('COMUM', 'ESPECIFICO')),
    CONSTRAINT ck_ocorrencia_pagina CHECK (pagina IS NULL OR pagina > 0)
);

CREATE INDEX ix_ocorrencia_preparacao ON ocorrencia_edital (preparacao_id);
CREATE INDEX ix_ocorrencia_extracao ON ocorrencia_edital (extracao_id);
CREATE INDEX ix_ocorrencia_pai ON ocorrencia_edital (pai_id);
