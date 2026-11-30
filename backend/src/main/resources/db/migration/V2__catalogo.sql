-- Etapa 3: catálogo hierárquico (disciplina → tópico → subtópico) e vínculos com a preparação.

CREATE TABLE disciplina (
    id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nome  VARCHAR(200) NOT NULL,
    CONSTRAINT uk_disciplina_nome UNIQUE (nome)
);

CREATE TABLE topico (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    disciplina_id BIGINT       NOT NULL REFERENCES disciplina (id),
    nome          VARCHAR(200) NOT NULL,
    descricao     VARCHAR(1000),
    CONSTRAINT uk_topico_disciplina_nome UNIQUE (disciplina_id, nome)
);

CREATE TABLE subtopico (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topico_id BIGINT       NOT NULL REFERENCES topico (id),
    nome      VARCHAR(200) NOT NULL,
    CONSTRAINT uk_subtopico_topico_nome UNIQUE (topico_id, nome)
);

-- Vínculo entre uma preparação e UM item do catálogo, em qualquer nível.
-- Só um dos três campos de item é preenchido, conforme o nível.
CREATE TABLE vinculo_conteudo (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    preparacao_id  BIGINT      NOT NULL REFERENCES preparacao (id),
    nivel          VARCHAR(20) NOT NULL,
    disciplina_id  BIGINT      REFERENCES disciplina (id),
    topico_id      BIGINT      REFERENCES topico (id),
    subtopico_id   BIGINT      REFERENCES subtopico (id),
    criado_em      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_vinculo_nivel CHECK (nivel IN ('DISCIPLINA', 'TOPICO', 'SUBTOPICO')),
    CONSTRAINT ck_vinculo_item CHECK (
        (nivel = 'DISCIPLINA' AND disciplina_id IS NOT NULL AND topico_id IS NULL AND subtopico_id IS NULL) OR
        (nivel = 'TOPICO'     AND topico_id IS NOT NULL     AND disciplina_id IS NULL AND subtopico_id IS NULL) OR
        (nivel = 'SUBTOPICO'  AND subtopico_id IS NOT NULL  AND disciplina_id IS NULL AND topico_id IS NULL)
    )
);

-- Um mesmo item não se repete dentro da mesma preparação.
CREATE UNIQUE INDEX uk_vinculo_preparacao_disciplina ON vinculo_conteudo (preparacao_id, disciplina_id) WHERE disciplina_id IS NOT NULL;
CREATE UNIQUE INDEX uk_vinculo_preparacao_topico     ON vinculo_conteudo (preparacao_id, topico_id)     WHERE topico_id IS NOT NULL;
CREATE UNIQUE INDEX uk_vinculo_preparacao_subtopico  ON vinculo_conteudo (preparacao_id, subtopico_id)  WHERE subtopico_id IS NOT NULL;

CREATE INDEX ix_topico_disciplina_id ON topico (disciplina_id);
CREATE INDEX ix_subtopico_topico_id  ON subtopico (topico_id);
CREATE INDEX ix_vinculo_preparacao_id ON vinculo_conteudo (preparacao_id);
