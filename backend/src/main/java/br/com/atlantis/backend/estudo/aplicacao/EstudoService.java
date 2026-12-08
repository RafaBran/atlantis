package br.com.atlantis.backend.estudo.aplicacao;

import java.time.LocalDate;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.estudo.aplicacao.EstudoRespostas.EstudoItem;
import br.com.atlantis.backend.estudo.aplicacao.EstudoRespostas.MaterialResposta;
import br.com.atlantis.backend.estudo.aplicacao.EstudoRespostas.RascunhoResposta;
import br.com.atlantis.backend.estudo.dominio.MaterialEstudo;
import br.com.atlantis.backend.estudo.dominio.NotaEstudo;
import br.com.atlantis.backend.estudo.dominio.RascunhoEstudo;
import br.com.atlantis.backend.estudo.dominio.SituacaoRascunho;
import br.com.atlantis.backend.estudo.infraestrutura.MaterialEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.NotaEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.RascunhoEstudoRepository;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import br.com.atlantis.backend.extracao.dominio.SituacaoOcorrencia;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import br.com.atlantis.backend.ia.dominio.ProvedorIa.RequisicaoFerramenta;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;

/**
 * Estudo de um item vinculado à preparação: anotações, materiais, marcação de "estudado" e
 * rascunhos gerados pela IA. Rascunho nunca vira anotação sem a aceitação do responsável.
 */
@Service
public class EstudoService {

    static final String NOME_FERRAMENTA = "registrar_rascunho_estudo";
    static final String DESCRICAO_FERRAMENTA = "Registra o rascunho de estudo sobre o item informado.";
    static final int MAX_TEXTO = 20_000;
    static final int MAX_TITULO = 200;
    static final int MAX_URL = 2000;
    static final int MAX_OBSERVACAO = 1000;

    static final String INSTRUCOES = """
            Você ajuda a estudar para concursos públicos brasileiros. Escreva um rascunho de estudo sobre o item indicado,
            com foco no que costuma ser cobrado em prova.
            Regras obrigatórias:
            1. Use como referência principal o texto do edital, quando ele for fornecido.
            2. Não invente leis, números, datas, nomes de normas ou decisões judiciais.
            3. Quando o conteúdo depender de legislação específica ou de algo que pode ter mudado, diga claramente
               que deve ser conferido na fonte oficial.
            4. Organize em: conceitos principais, pontos de atenção para prova, e o que conferir na fonte oficial.
            5. Escreva em português, de forma objetiva.
            6. Responda somente chamando a ferramenta registrar_rascunho_estudo.
            """;

    static final String SCHEMA = """
            {
              "type": "object",
              "properties": {
                "texto": {"type": "string"}
              },
              "required": ["texto"]
            }
            """;

    private final VinculoConteudoRepository vinculos;
    private final NotaEstudoRepository notas;
    private final MaterialEstudoRepository materiais;
    private final RascunhoEstudoRepository rascunhos;
    private final OcorrenciaEditalRepository ocorrencias;
    private final ProvedorIa provedor;
    private final ObjectMapper mapper;

    public EstudoService(VinculoConteudoRepository vinculos,
                         NotaEstudoRepository notas,
                         MaterialEstudoRepository materiais,
                         RascunhoEstudoRepository rascunhos,
                         OcorrenciaEditalRepository ocorrencias,
                         ProvedorIa provedor,
                         ObjectMapper mapper) {
        this.vinculos = vinculos;
        this.notas = notas;
        this.materiais = materiais;
        this.rascunhos = rascunhos;
        this.ocorrencias = ocorrencias;
        this.provedor = provedor;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public EstudoItem detalhe(Long vinculoId) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        Long itemId = itemIdDo(v);
        NivelItem nivel = NivelItem.valueOf(v.getNivel().name());

        OcorrenciaEdital referencia = referenciaDoEdital(v, nivel, itemId);
        String nota = notas.findByVinculoId(vinculoId).map(NotaEstudo::getTexto).orElse(null);

        List<MaterialResposta> mats = materiais.findAllByVinculoIdOrderByIdAsc(vinculoId).stream()
                .map(m -> new MaterialResposta(m.getId(), m.getTitulo(), m.getUrl(), m.getObservacao()))
                .toList();
        List<RascunhoResposta> rascs = rascunhos.findAllByVinculoIdOrderByIdDesc(vinculoId).stream()
                .map(r -> new RascunhoResposta(r.getId(), r.getTexto(), r.getModelo(), r.getSituacao(),
                        r.getGeradoEm(), r.getDecididoEm()))
                .toList();

        return new EstudoItem(v.getId(), nivel, nomeDo(v), caminhoDo(v),
                referencia == null ? null : referencia.getTextoOriginal(),
                referencia == null ? null : referencia.getPagina(),
                v.getEstudadoEm(), nota, mats, rascs);
    }

    // ------------------------------------------------------------ escrita

    @Transactional
    public EstudoItem salvarNota(Long vinculoId, String texto) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String t = texto == null ? "" : texto.strip();
        if (t.length() > MAX_TEXTO) {
            throw ErroNegocio.invalido("A anotação pode ter no máximo " + MAX_TEXTO + " caracteres.");
        }
        notas.findByVinculoId(vinculoId).ifPresentOrElse(
                n -> n.substituirTexto(t),
                () -> notas.save(new NotaEstudo(v, t)));
        return detalhe(vinculoId);
    }

    @Transactional
    public EstudoItem marcarEstudado(Long vinculoId, boolean estudado) {
        buscarVinculo(vinculoId).marcarEstudado(estudado, LocalDate.now());
        return detalhe(vinculoId);
    }

    @Transactional
    public EstudoItem adicionarMaterial(Long vinculoId, String titulo, String url, String observacao) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String t = titulo == null ? "" : titulo.strip();
        String u = url == null ? "" : url.strip();
        String o = observacao == null || observacao.isBlank() ? null : observacao.strip();
        if (t.isEmpty()) {
            throw ErroNegocio.invalido("O título do material é obrigatório.");
        }
        if (t.length() > MAX_TITULO) {
            throw ErroNegocio.invalido("O título pode ter no máximo " + MAX_TITULO + " caracteres.");
        }
        if (!(u.startsWith("http://") || u.startsWith("https://"))) {
            throw ErroNegocio.invalido("O endereço do material deve começar com http:// ou https://.");
        }
        if (u.length() > MAX_URL) {
            throw ErroNegocio.invalido("O endereço pode ter no máximo " + MAX_URL + " caracteres.");
        }
        if (o != null && o.length() > MAX_OBSERVACAO) {
            throw ErroNegocio.invalido("A observação pode ter no máximo " + MAX_OBSERVACAO + " caracteres.");
        }
        materiais.save(new MaterialEstudo(v, t, u, o));
        return detalhe(vinculoId);
    }

    @Transactional
    public EstudoItem removerMaterial(Long vinculoId, Long materialId) {
        MaterialEstudo m = materiais.findByIdAndVinculoId(materialId, vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Material não encontrado neste item."));
        materiais.delete(m);
        return detalhe(vinculoId);
    }

    /** Pede à IA um rascunho de estudo para o item. Fica como GERADO até o responsável decidir. */
    @Transactional
    public EstudoItem gerarRascunho(Long vinculoId) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        Long itemId = itemIdDo(v);
        NivelItem nivel = NivelItem.valueOf(v.getNivel().name());
        OcorrenciaEdital referencia = referenciaDoEdital(v, nivel, itemId);
        String nota = notas.findByVinculoId(vinculoId).map(NotaEstudo::getTexto).orElse("(nenhuma)");

        String conteudo = "Item: " + caminhoDo(v) + "\n"
                + "Tipo: " + nivel + "\n"
                + "Texto do edital (referência): "
                + (referencia == null || referencia.getTextoOriginal() == null
                        ? "não disponível para este item"
                        : referencia.getTextoOriginal()) + "\n"
                + "Anotações do responsável: " + nota + "\n";

        var resposta = provedor.chamarFerramenta(new RequisicaoFerramenta(
                INSTRUCOES, conteudo, NOME_FERRAMENTA, DESCRICAO_FERRAMENTA, SCHEMA));
        JsonNode texto = mapper.readTree(resposta.jsonEntrada()).path("texto");
        if (!texto.isString() || texto.asString().isBlank()) {
            throw ErroNegocio.servicoExterno("A IA não devolveu o rascunho no formato esperado.");
        }
        rascunhos.save(new RascunhoEstudo(v, texto.asString().strip(), resposta.modelo()));
        return detalhe(vinculoId);
    }

    /**
     * Decide um rascunho. Aceitar acrescenta o texto às anotações, identificado como gerado por IA.
     * Descartar só marca a decisão. Um rascunho já decidido não muda de situação.
     */
    @Transactional
    public EstudoItem decidirRascunho(Long vinculoId, Long rascunhoId, boolean aceitar) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        RascunhoEstudo r = rascunhos.findByIdAndVinculoId(rascunhoId, vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Rascunho não encontrado neste item."));
        if (r.getSituacao() != SituacaoRascunho.GERADO) {
            throw ErroNegocio.conflito("Este rascunho já foi decidido.");
        }
        if (aceitar) {
            String bloco = "--- Rascunho gerado por IA (" + r.getModelo() + "), aceito em "
                    + Instant.now() + " ---\n" + r.getTexto();
            notas.findByVinculoId(vinculoId).ifPresentOrElse(
                    n -> n.substituirTexto(juntar(n.getTexto(), bloco)),
                    () -> notas.save(new NotaEstudo(v, bloco)));
            r.aceitar();
        } else {
            r.descartar();
        }
        return detalhe(vinculoId);
    }

    // ------------------------------------------------------------ auxiliares

    private VinculoConteudo buscarVinculo(Long vinculoId) {
        return vinculos.findById(vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Item vinculado não encontrado."));
    }

    private static String juntar(String atual, String novo) {
        return atual == null || atual.isBlank() ? novo : atual + "\n\n" + novo;
    }

    private static Long itemIdDo(VinculoConteudo v) {
        if (v.getDisciplina() != null) {
            return v.getDisciplina().getId();
        }
        if (v.getTopico() != null) {
            return v.getTopico().getId();
        }
        return v.getSubtopico().getId();
    }

    private static String nomeDo(VinculoConteudo v) {
        if (v.getDisciplina() != null) {
            return v.getDisciplina().getNome();
        }
        if (v.getTopico() != null) {
            return v.getTopico().getNome();
        }
        return v.getSubtopico().getNome();
    }

    private static String caminhoDo(VinculoConteudo v) {
        if (v.getDisciplina() != null) {
            return v.getDisciplina().getNome();
        }
        if (v.getTopico() != null) {
            return v.getTopico().getDisciplina().getNome() + " › " + v.getTopico().getNome();
        }
        return v.getSubtopico().getTopico().getDisciplina().getNome() + " › "
                + v.getSubtopico().getTopico().getNome() + " › " + v.getSubtopico().getNome();
    }

    /** Ocorrência do edital já ligada a este mesmo item, se houver (texto e página de referência). */
    private OcorrenciaEdital referenciaDoEdital(VinculoConteudo v, NivelItem nivel, Long itemId) {
        return ocorrencias.findAllByPreparacaoIdAndSituacao(v.getPreparacao().getId(), SituacaoOcorrencia.RESOLVIDA)
                .stream()
                .filter(o -> o.getItemCatalogoNivel() == nivel && itemId.equals(o.getItemCatalogoId()))
                .findFirst()
                .orElse(null);
    }
}
