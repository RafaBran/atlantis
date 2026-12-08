-- Etapa 8: estudo do item vinculado à preparação. Anotações, materiais, marcação de "estudado"
-- e rascunhos gerados por IA. Tudo fica ligado ao vínculo (o item já está na preparação).

ALTER TABLE vinculo_conteudo
    ADD COLUMN estudado_em TIMESTAMPTZ;

CREATE TABLE nota_estudo (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vinculo_id     BIGINT      NOT NULL REFERENCES vinculo_conteudo (id) ON DELETE CASCADE,
    texto          TEXT        NOT NULL,
    atualizado_em  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_nota_vinculo UNIQUE (vinculo_id)
);

CREATE TABLE material_estudo (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vinculo_id  BIGINT       NOT NULL REFERENCES vinculo_conteudo (id) ON DELETE CASCADE,
    titulo      VARCHAR(200) NOT NULL,
    url         VARCHAR(2000) NOT NULL,
    observacao  VARCHAR(1000),
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX ix_material_vinculo ON material_estudo (vinculo_id);

-- Rascunho gerado por IA: nunca é conteúdo oficial. Só vira anotação se o responsável aceitar.
CREATE TABLE rascunho_estudo (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vinculo_id   BIGINT       NOT NULL REFERENCES vinculo_conteudo (id) ON DELETE CASCADE,
    texto        TEXT         NOT NULL,
    modelo       VARCHAR(100) NOT NULL,
    situacao     VARCHAR(20)  NOT NULL DEFAULT 'GERADO',
    gerado_em    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    decidido_em  TIMESTAMPTZ,
    CONSTRAINT ck_rascunho_situacao CHECK (situacao IN ('GERADO', 'ACEITO', 'DESCARTADO')),
    CONSTRAINT ck_rascunho_decisao CHECK ((situacao = 'GERADO') = (decidido_em IS NULL))
);

CREATE INDEX ix_rascunho_vinculo ON rascunho_estudo (vinculo_id);
