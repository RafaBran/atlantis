-- Apagar uma versão do edital também apaga as extrações PROPOSTAS e DESCARTADAS dela
-- (e seus itens). Extrações APROVADAS não são apagadas: o serviço impede a exclusão nesse caso.

ALTER TABLE extracao_edital
    DROP CONSTRAINT extracao_edital_edital_versao_id_fkey,
    ADD CONSTRAINT extracao_edital_edital_versao_id_fkey
        FOREIGN KEY (edital_versao_id) REFERENCES edital_versao (id) ON DELETE CASCADE;
