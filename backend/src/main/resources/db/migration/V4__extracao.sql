-- Etapa 6: extração da estrutura do edital por IA, com revisão humana.
-- A extração nasce como PROPOSTA; só vira APROVADA quando o responsável aprova.

CREATE TABLE extracao_edital (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    edital_versao_id  BIGINT       NOT NULL REFERENCES edital_versao (id),
    modelo            VARCHAR(100) NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    prompt            TEXT         NOT NULL,
    resposta_bruta    TEXT         NOT NULL,
    criada_em         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    aprovada_em       TIMESTAMPTZ,
    CONSTRAINT ck_extracao_status CHECK (status IN ('PROPOSTA', 'APROVADA', 'DESCARTADA')),
    CONSTRAINT ck_extracao_aprovada CHECK ((status = 'APROVADA') = (aprovada_em IS NOT NULL))
);

CREATE INDEX ix_extracao_versao ON extracao_edital (edital_versao_id);

CREATE TABLE item_extraido (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    extracao_id    BIGINT       NOT NULL REFERENCES extracao_edital (id) ON DELETE CASCADE,
    pai_id         BIGINT       REFERENCES item_extraido (id) ON DELETE CASCADE,
    nivel          VARCHAR(20)  NOT NULL,
    nome           VARCHAR(200) NOT NULL,
    texto_original TEXT,
    pagina         INTEGER,
    escopo         VARCHAR(20),
    cargo          VARCHAR(200),
    ordem          INTEGER      NOT NULL,
    CONSTRAINT ck_item_nivel CHECK (nivel IN ('DISCIPLINA', 'TOPICO', 'SUBTOPICO')),
    CONSTRAINT ck_item_escopo CHECK (escopo IS NULL OR escopo IN ('COMUM', 'ESPECIFICO')),
    CONSTRAINT ck_item_pagina CHECK (pagina IS NULL OR pagina > 0)
);

CREATE INDEX ix_item_extracao ON item_extraido (extracao_id);
CREATE INDEX ix_item_pai ON item_extraido (pai_id);
