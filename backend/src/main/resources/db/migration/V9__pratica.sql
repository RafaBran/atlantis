-- Etapa 9: prática de estudo. Flashcards e questões ligados ao vínculo do item.
-- Itens sugeridos pela IA ficam SUGERIDOS até o responsável aceitar; só os aceitos são usados.

CREATE TABLE flashcard (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vinculo_id  BIGINT       NOT NULL REFERENCES vinculo_conteudo (id) ON DELETE CASCADE,
    frente      VARCHAR(500) NOT NULL,
    verso       VARCHAR(1000) NOT NULL,
    origem      VARCHAR(20)  NOT NULL,
    situacao    VARCHAR(20)  NOT NULL,
    criado_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_flashcard_origem CHECK (origem IN ('MANUAL', 'IA')),
    CONSTRAINT ck_flashcard_situacao CHECK (situacao IN ('SUGERIDO', 'ACEITO', 'DESCARTADO'))
);

CREATE INDEX ix_flashcard_vinculo ON flashcard (vinculo_id);

CREATE TABLE questao (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    vinculo_id  BIGINT       NOT NULL REFERENCES vinculo_conteudo (id) ON DELETE CASCADE,
    enunciado   TEXT         NOT NULL,
    tipo        VARCHAR(20)  NOT NULL,
    origem      VARCHAR(20)  NOT NULL,
    situacao    VARCHAR(20)  NOT NULL,
    criada_em   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_questao_tipo CHECK (tipo IN ('MULTIPLA_ESCOLHA', 'CERTO_ERRADO')),
    CONSTRAINT ck_questao_origem CHECK (origem IN ('MANUAL', 'IA')),
    CONSTRAINT ck_questao_situacao CHECK (situacao IN ('SUGERIDA', 'ACEITA', 'DESCARTADA'))
);

CREATE INDEX ix_questao_vinculo ON questao (vinculo_id);

CREATE TABLE alternativa_questao (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    questao_id  BIGINT       NOT NULL REFERENCES questao (id) ON DELETE CASCADE,
    letra       VARCHAR(1)   NOT NULL,
    texto       VARCHAR(1000) NOT NULL,
    correta     BOOLEAN      NOT NULL,
    CONSTRAINT uk_alternativa_questao_letra UNIQUE (questao_id, letra),
    CONSTRAINT ck_alternativa_letra CHECK (letra IN ('A', 'B', 'C', 'D', 'E'))
);

CREATE TABLE tentativa_questao (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    questao_id      BIGINT      NOT NULL REFERENCES questao (id) ON DELETE CASCADE,
    letra_escolhida VARCHAR(1)  NOT NULL,
    acertou         BOOLEAN     NOT NULL,
    respondido_em   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_tentativa_questao ON tentativa_questao (questao_id);
