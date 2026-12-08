-- Etapa 10: revisões espaçadas. A agenda fica no próprio vínculo (uma próxima data por item).
-- etapa_revisao é o índice do próximo intervalo em {1, 7, 15, 30} dias.

ALTER TABLE vinculo_conteudo
    ADD COLUMN etapa_revisao INT NOT NULL DEFAULT 0,
    ADD COLUMN proxima_revisao DATE;

CREATE INDEX ix_vinculo_proxima_revisao ON vinculo_conteudo (proxima_revisao);

-- Itens já marcados como estudados começam a agenda no dia seguinte ao estudo.
UPDATE vinculo_conteudo
SET proxima_revisao = (estudado_em AT TIME ZONE 'America/Sao_Paulo')::date + 1
WHERE estudado_em IS NOT NULL;
