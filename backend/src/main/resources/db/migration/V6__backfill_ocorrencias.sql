-- Preenche as ocorrências das extrações já aprovadas antes da criação da tabela ocorrencia_edital.
-- Segue a mesma regra da aprovação: cada item vira ocorrência ligada à preparação.
-- Executada em três níveis (disciplina, tópico, subtópico) para que o pai exista antes do filho.
-- É idempotente: só copia itens que ainda não têm ocorrência na extração.
-- A ligação pai-filho usa a ordem do item, que é única dentro de cada extração.

INSERT INTO ocorrencia_edital (preparacao_id, extracao_id, pai_id, nivel, nome, texto_original, pagina, escopo, cargo, ordem)
SELECT ev.preparacao_id, e.id, NULL, i.nivel, i.nome, i.texto_original, i.pagina, i.escopo, i.cargo, i.ordem
FROM item_extraido i
JOIN extracao_edital e ON e.id = i.extracao_id AND e.status = 'APROVADA'
JOIN edital_versao ev ON ev.id = e.edital_versao_id
WHERE i.nivel = 'DISCIPLINA'
  AND NOT EXISTS (SELECT 1 FROM ocorrencia_edital o WHERE o.extracao_id = e.id AND o.ordem = i.ordem);

INSERT INTO ocorrencia_edital (preparacao_id, extracao_id, pai_id, nivel, nome, texto_original, pagina, escopo, cargo, ordem)
SELECT ev.preparacao_id, e.id, po.id, i.nivel, i.nome, i.texto_original, i.pagina, i.escopo, i.cargo, i.ordem
FROM item_extraido i
JOIN item_extraido pi ON pi.id = i.pai_id
JOIN extracao_edital e ON e.id = i.extracao_id AND e.status = 'APROVADA'
JOIN edital_versao ev ON ev.id = e.edital_versao_id
JOIN ocorrencia_edital po ON po.extracao_id = e.id AND po.ordem = pi.ordem
WHERE i.nivel = 'TOPICO'
  AND NOT EXISTS (SELECT 1 FROM ocorrencia_edital o WHERE o.extracao_id = e.id AND o.ordem = i.ordem);

INSERT INTO ocorrencia_edital (preparacao_id, extracao_id, pai_id, nivel, nome, texto_original, pagina, escopo, cargo, ordem)
SELECT ev.preparacao_id, e.id, po.id, i.nivel, i.nome, i.texto_original, i.pagina, i.escopo, i.cargo, i.ordem
FROM item_extraido i
JOIN item_extraido pi ON pi.id = i.pai_id
JOIN extracao_edital e ON e.id = i.extracao_id AND e.status = 'APROVADA'
JOIN edital_versao ev ON ev.id = e.edital_versao_id
JOIN ocorrencia_edital po ON po.extracao_id = e.id AND po.ordem = pi.ordem
WHERE i.nivel = 'SUBTOPICO'
  AND NOT EXISTS (SELECT 1 FROM ocorrencia_edital o WHERE o.extracao_id = e.id AND o.ordem = i.ordem);
