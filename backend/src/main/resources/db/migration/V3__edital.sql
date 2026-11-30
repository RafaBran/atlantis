-- Etapa 5: edital em PDF, guardado no banco, com versões por preparação.
-- Cada envio cria uma nova versão; nenhuma versão anterior é apagada.

CREATE TABLE edital_versao (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    preparacao_id  BIGINT       NOT NULL REFERENCES preparacao (id),
    numero         INTEGER      NOT NULL,
    nome_arquivo   VARCHAR(255) NOT NULL,
    tamanho_bytes  BIGINT       NOT NULL,
    sha256         CHAR(64)     NOT NULL,
    conteudo       BYTEA        NOT NULL,
    enviado_em     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_edital_preparacao_numero UNIQUE (preparacao_id, numero),
    CONSTRAINT ck_edital_tamanho CHECK (tamanho_bytes > 0 AND tamanho_bytes = octet_length(conteudo)),
    CONSTRAINT ck_edital_numero CHECK (numero > 0)
);

CREATE INDEX ix_edital_preparacao_id ON edital_versao (preparacao_id);
CREATE INDEX ix_edital_sha256 ON edital_versao (preparacao_id, sha256);
