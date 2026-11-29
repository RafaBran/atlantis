-- Etapa 2: cadastro de órgãos, bancas, concursos, cargos e preparações (pré-edital).

CREATE TABLE orgao (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome  VARCHAR(200) NOT NULL,
    CONSTRAINT uk_orgao_nome UNIQUE (nome)
);

CREATE TABLE banca (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome  VARCHAR(200) NOT NULL,
    CONSTRAINT uk_banca_nome UNIQUE (nome)
);

CREATE TABLE concurso (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    orgao_id    BIGINT       NOT NULL REFERENCES orgao (id),
    banca_id    BIGINT       REFERENCES banca (id),   -- opcional
    nome        VARCHAR(200) NOT NULL,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_concurso_orgao_nome UNIQUE (orgao_id, nome)
);

CREATE TABLE cargo (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    concurso_id  BIGINT       NOT NULL REFERENCES concurso (id),
    nome         VARCHAR(200) NOT NULL,
    CONSTRAINT uk_cargo_concurso_nome UNIQUE (concurso_id, nome)
);

-- Uma preparação por cargo (regra D13): UNIQUE em cargo_id.
CREATE TABLE preparacao (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cargo_id    BIGINT      NOT NULL REFERENCES cargo (id),
    modalidade  VARCHAR(20) NOT NULL,
    criada_em   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_preparacao_cargo UNIQUE (cargo_id),
    CONSTRAINT ck_preparacao_modalidade CHECK (modalidade IN ('PRE_EDITAL', 'POS_EDITAL'))
);

CREATE INDEX ix_concurso_orgao_id ON concurso (orgao_id);
CREATE INDEX ix_concurso_banca_id ON concurso (banca_id);
CREATE INDEX ix_cargo_concurso_id ON cargo (concurso_id);
