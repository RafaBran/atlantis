package br.com.atlantis.backend.extracao.aplicacao;

import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import br.com.atlantis.backend.edital.infraestrutura.EditalVersaoRepository;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.ExtracaoDetalhe;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.ExtracaoResumo;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.NoItem;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.OcorrenciasPreparacao;
import br.com.atlantis.backend.extracao.dominio.Escopo;
import br.com.atlantis.backend.extracao.dominio.ExtracaoEdital;
import br.com.atlantis.backend.extracao.dominio.ItemExtraido;
import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.StatusExtracao;
import br.com.atlantis.backend.extracao.dominio.CargoEdital;
import br.com.atlantis.backend.extracao.infraestrutura.CargoEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.ExtracaoEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.ItemExtraidoRepository;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.LeitorPdf;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import br.com.atlantis.backend.ia.dominio.ProvedorIa.RequisicaoFerramenta;
import br.com.atlantis.backend.ia.dominio.ProvedorIa.RespostaFerramenta;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Extração da estrutura do edital por IA, com revisão humana.
 *
 * Fluxo: o PDF vira texto por página; a IA devolve a hierarquia por uma ferramenta de esquema
 * fixo; o backend valida a resposta (ela não é confiável) e grava uma PROPOSTA. Só a aprovação
 * do responsável torna a estrutura de referência. Nada é criado no catálogo automaticamente.
 */
@Service
public class ExtracaoService {

    static final String NOME_FERRAMENTA = "registrar_estrutura_edital";
    static final String DESCRICAO_FERRAMENTA =
            "Registra a estrutura de conteúdo do edital extraída do texto fornecido.";
    static final int MAX_ITENS = 3000;
    static final int TAMANHO_NOME = 200;

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ExtracaoService.class);

    static final String INSTRUCOES = """
            Você extrai a estrutura do conteúdo programático de um edital de concurso público brasileiro.
            Regras obrigatórias:
            1. Use apenas o texto fornecido. Não invente disciplinas, tópicos nem subtópicos.
            2. Preserve o texto original de cada item no campo texto_original, sem resumir nem reescrever.
            3. Informe em pagina o número da página onde o item aparece, conforme os marcadores [PÁGINA n].
            4. Para cada disciplina, use escopo COMUM se ela vale para todos os cargos, ou ESPECIFICO se vale
               só para um cargo; nesse caso, informe o nome do cargo em cargo.
            5. Respeite a hierarquia do edital. Cada item de uma lista do conteúdo vira um subtópico, mesmo sem
               numeração: separe os itens por ponto final, ponto e vírgula, quebra de linha ou marcador (•, -, letra).
               Cada subtópico recebe em texto_original apenas o trecho que lhe corresponde. Não separe abreviações
               nem números como 9.985. Um tópico sem subtópicos só vale quando o edital traz um único item.
            6. Responda somente chamando a ferramenta registrar_estrutura_edital.
            7. O texto pode trazer os itens numerados dentro de um mesmo parágrafo (ex.: "1. ... 2. ... 3. ...").
               Separe cada item numerado como um tópico próprio, com o texto correspondente.
            8. Os títulos das disciplinas podem trazer quantidade de questões (ex.: "- 10 QUESTÕES"). Não inclua
               essa quantidade no nome da disciplina.
            """;

    static final String SCHEMA = """
            {
              "type": "object",
              "properties": {
                "disciplinas": {
                  "type": "array",
                  "items": {
                    "type": "object",
                    "properties": {
                      "nome": {"type": "string"},
                      "texto_original": {"type": "string"},
                      "pagina": {"type": "integer"},
                      "escopo": {"type": "string", "enum": ["COMUM", "ESPECIFICO"]},
                      "cargo": {"type": ["string", "null"]},
                      "topicos": {
                        "type": "array",
                        "items": {
                          "type": "object",
                          "properties": {
                            "nome": {"type": "string"},
                            "texto_original": {"type": "string"},
                            "pagina": {"type": "integer"},
                            "subtopicos": {
                              "type": "array",
                              "items": {
                                "type": "object",
                                "properties": {
                                  "nome": {"type": "string"},
                                  "texto_original": {"type": "string"},
                                  "pagina": {"type": "integer"}
                                },
                                "required": ["nome"]
                              }
                            }
                          },
                          "required": ["nome"]
                        }
                      }
                    },
                    "required": ["nome", "escopo"]
                  }
                }
              },
              "required": ["disciplinas"]
            }
            """;

    private final EditalVersaoRepository editais;
    private final PreparacaoRepository preparacoes;
    private final ExtracaoEditalRepository extracoes;
    private final ItemExtraidoRepository itens;
    private final OcorrenciaEditalRepository ocorrencias;
    private final LeitorPdf leitor;
    private final ProvedorIa provedor;
    private final ObjectMapper mapper;
    private final CargoEditalRepository cargosEdital;

    public ExtracaoService(EditalVersaoRepository editais,
                           PreparacaoRepository preparacoes,
                           ExtracaoEditalRepository extracoes,
                           ItemExtraidoRepository itens,
                           OcorrenciaEditalRepository ocorrencias,
                           LeitorPdf leitor,
                           ProvedorIa provedor,
                           ObjectMapper mapper,
                           CargoEditalRepository cargosEdital) {
        this.cargosEdital = cargosEdital;
        this.editais = editais;
        this.preparacoes = preparacoes;
        this.extracoes = extracoes;
        this.itens = itens;
        this.ocorrencias = ocorrencias;
        this.leitor = leitor;
        this.provedor = provedor;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------ extração

    @Transactional
    public ExtracaoDetalhe extrair(Long editalVersaoId, String cargoAlvo) {
        EditalVersao versao = editais.findById(editalVersaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Versão do edital não encontrada."));

        List<String> paginas = leitor.paginas(versao.getConteudo());
        if (paginas.stream().allMatch(String::isBlank)) {
            throw ErroNegocio.invalido("Não encontrei texto neste PDF. Arquivos digitalizados (imagem) "
                    + "não podem ser lidos automaticamente.");
        }

        RespostaFerramenta resposta = provedor.chamarFerramenta(new RequisicaoFerramenta(
                instrucoes(cargoAlvo), montarTexto(paginas), NOME_FERRAMENTA, DESCRICAO_FERRAMENTA, SCHEMA));

        Raiz raiz = interpretar(resposta.jsonEntrada());
        ExtracaoEdital extracao = extracoes.save(new ExtracaoEdital(
                versao, resposta.modelo(), descricaoDoPrompt(paginas.size(), cargoAlvo), resposta.jsonEntrada()));
        gravarItens(extracao, raiz, paginas.size());
        return detalhe(extracao.getId());
    }

    // ------------------------------------------------------------ cargos do edital

    static final String FERRAMENTA_CARGOS = "registrar_cargos";
    static final int MAX_CARGOS = 100;
    static final int TAMANHO_CARGO = 200;

    static final String INSTRUCOES_CARGOS = """
            Você identifica os cargos (vagas) de um concurso público no texto de um edital.
            Liste somente os nomes dos cargos que aparecem no edital, sem repetir, escritos como no texto.
            Não inclua disciplinas, órgãos, bancas nem datas. Responda somente chamando a ferramenta registrar_cargos.
            """;

    static final String SCHEMA_CARGOS = """
            {"type":"object","properties":{"cargos":{"type":"array","items":{"type":"string"}}},"required":["cargos"]}
            """;

    /** Cargos já identificados para a versão, sem chamar a IA. */
    @Transactional(readOnly = true)
    public List<String> cargosSalvos(Long editalVersaoId) {
        if (!editais.existsById(editalVersaoId)) {
            throw ErroNegocio.naoEncontrado("Versão do edital não encontrada.");
        }
        return cargosEdital.findAllByEditalVersaoIdOrderByOrdemAsc(editalVersaoId).stream()
                .map(CargoEdital::getNome)
                .toList();
    }

    /**
     * Devolve os cargos salvos. Se não houver, ou se {@code novamente} for verdadeiro, lê o edital
     * com a IA e substitui a lista salva pelo resultado.
     */
    @Transactional
    public List<String> identificarCargos(Long editalVersaoId, boolean novamente) {
        if (!novamente) {
            List<String> salvos = cargosSalvos(editalVersaoId);
            if (!salvos.isEmpty()) {
                return salvos;
            }
        }
        EditalVersao versao = editais.findById(editalVersaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Versão do edital não encontrada."));
        List<String> nomes = consultarCargosNoEdital(versao);
        cargosEdital.deleteAllByEditalVersaoId(editalVersaoId);
        cargosEdital.flush();
        int ordem = 0;
        for (String nome : nomes) {
            cargosEdital.save(new CargoEdital(versao, nome, ordem++));
        }
        return nomes;
    }

    /** Lê o texto do edital e pergunta à IA quais cargos ele menciona. */
    private List<String> consultarCargosNoEdital(EditalVersao versao) {
        List<String> paginas = leitor.paginas(versao.getConteudo());
        if (paginas.stream().allMatch(String::isBlank)) {
            throw ErroNegocio.invalido("Não encontrei texto neste PDF. Arquivos digitalizados (imagem) "
                    + "não podem ser lidos automaticamente.");
        }
        RespostaFerramenta resposta = provedor.chamarFerramenta(new RequisicaoFerramenta(
                INSTRUCOES_CARGOS, montarTexto(paginas), FERRAMENTA_CARGOS, "Registra os cargos do edital.",
                SCHEMA_CARGOS));
        JsonNode lista;
        try {
            lista = mapper.readTree(resposta.jsonEntrada()).path("cargos");
        } catch (Exception e) {
            throw ErroNegocio.servicoExterno("A IA devolveu dados em formato inválido. Tente de novo.");
        }
        if (!lista.isArray()) {
            throw ErroNegocio.servicoExterno("A IA não devolveu a lista de cargos. Tente de novo.");
        }
        java.util.LinkedHashSet<String> nomes = new java.util.LinkedHashSet<>();
        for (JsonNode n : lista) {
            String nome = n.asString("").strip().replaceAll("\\s+", " ");
            if (!nome.isEmpty() && nome.length() <= TAMANHO_CARGO) {
                nomes.add(nome);
            }
            if (nomes.size() >= MAX_CARGOS) {
                break;
            }
        }
        return List.copyOf(nomes);
    }

    // ------------------------------------------------------------ consultas

    @Transactional(readOnly = true)
    public List<ExtracaoResumo> listarDaPreparacao(Long preparacaoId) {
        if (!preparacoes.existsById(preparacaoId)) {
            throw ErroNegocio.naoEncontrado("Preparação não encontrada.");
        }
        return extracoes.findAllByEditalVersaoPreparacaoIdOrderByIdDesc(preparacaoId).stream()
                .map(e -> new ExtracaoResumo(e.getId(), e.getEditalVersao().getId(),
                        e.getEditalVersao().getNumero(), e.getStatus(), e.getModelo(),
                        e.getCriadaEm(), e.getAprovadaEm()))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExtracaoDetalhe detalhe(Long extracaoId) {
        ExtracaoEdital e = buscar(extracaoId);
        List<ItemExtraido> todos = itens.findAllByExtracaoIdOrderByOrdemAsc(extracaoId);

        Map<Long, List<ItemExtraido>> filhosPorPai = new HashMap<>();
        List<ItemExtraido> raizes = new ArrayList<>();
        for (ItemExtraido item : todos) {
            if (item.getPai() == null) {
                raizes.add(item);
            } else {
                filhosPorPai.computeIfAbsent(item.getPai().getId(), k -> new ArrayList<>()).add(item);
            }
        }
        List<NoItem> disciplinas = raizes.stream().map(i -> no(i, filhosPorPai)).toList();

        return new ExtracaoDetalhe(e.getId(), e.getStatus(), e.getModelo(),
                e.getEditalVersao().getNumero(), e.getEditalVersao().getNomeArquivo(),
                e.getCriadaEm(), e.getAprovadaEm(), disciplinas);
    }

    // ------------------------------------------------------------ revisão

    @Transactional
    public ExtracaoDetalhe renomearItem(Long extracaoId, Long itemId, String novoNome) {
        ExtracaoEdital e = buscar(extracaoId);
        exigirProposta(e);
        ItemExtraido item = buscarItem(extracaoId, itemId);
        item.renomear(normalizarNome(novoNome));
        return detalhe(extracaoId);
    }

    /** Remove o item e tudo que está abaixo dele (a exclusão em cascata é feita pelo banco). */
    @Transactional
    public void removerItem(Long extracaoId, Long itemId) {
        exigirProposta(buscar(extracaoId));
        itens.delete(buscarItem(extracaoId, itemId));
    }

    /**
     * Cria subtópicos a partir de um tópico, depois dos que ele já tem. Usado quando o texto do tópico
     * traz vários itens que a extração deixou juntos.
     */
    @Transactional
    public ExtracaoDetalhe criarSubtopicos(Long extracaoId, Long itemId, List<String> nomes) {
        exigirProposta(buscar(extracaoId));
        ItemExtraido topico = buscarItem(extracaoId, itemId);
        if (topico.getNivel() != NivelItem.TOPICO) {
            throw ErroNegocio.invalido("Só é possível criar subtópicos a partir de um tópico.");
        }
        List<String> limpos = nomes == null ? List.of() : nomes.stream()
                .filter(n -> n != null && !n.isBlank())
                .map(ExtracaoService::normalizarNome)
                .toList();
        if (limpos.isEmpty()) {
            throw ErroNegocio.invalido("Informe ao menos um subtópico.");
        }
        int proxima = proximaOrdem(filhosDe(extracaoId, topico));
        for (String nome : limpos) {
            itens.save(new ItemExtraido(topico.getExtracao(), topico, NivelItem.SUBTOPICO, nome,
                    null, topico.getPagina(), null, null, proxima++));
        }
        return detalhe(extracaoId);
    }

    /**
     * Mescla o item com o irmão anterior do mesmo nível. O nome e o texto do item vão para o anterior,
     * e os filhos do item passam para ele. Disciplinas não são mescladas, porque têm escopo próprio.
     */
    @Transactional
    public ExtracaoDetalhe mesclarComAnterior(Long extracaoId, Long itemId) {
        exigirProposta(buscar(extracaoId));
        ItemExtraido item = buscarItem(extracaoId, itemId);
        if (item.getNivel() == NivelItem.DISCIPLINA || item.getPai() == null) {
            throw ErroNegocio.invalido("Só tópicos e subtópicos podem ser mesclados.");
        }
        List<ItemExtraido> irmaos = filhosDe(extracaoId, item.getPai());
        int posicao = irmaos.indexOf(item);
        if (posicao <= 0) {
            throw ErroNegocio.invalido("Não há item anterior do mesmo nível para mesclar.");
        }
        ItemExtraido anterior = irmaos.get(posicao - 1);
        anterior.acrescentarTexto(item.getNome());
        anterior.acrescentarTexto(item.getTextoOriginal());

        int proxima = proximaOrdem(filhosDe(extracaoId, anterior));
        for (ItemExtraido filho : filhosDe(extracaoId, item)) {
            filho.mudarPai(anterior, proxima++);
            itens.save(filho);
        }
        itens.delete(item);
        return detalhe(extracaoId);
    }

    /** Filhos diretos do item, na ordem da estrutura. */
    private List<ItemExtraido> filhosDe(Long extracaoId, ItemExtraido pai) {
        return itens.findAllByExtracaoIdOrderByOrdemAsc(extracaoId).stream()
                .filter(i -> i.getPai() != null && pai.getId().equals(i.getPai().getId()))
                .toList();
    }

    private static int proximaOrdem(List<ItemExtraido> filhos) {
        return filhos.stream().mapToInt(ItemExtraido::getOrdem).max().orElse(-1) + 1;
    }

    @Transactional
    public ExtracaoDetalhe aprovar(Long extracaoId) {
        ExtracaoEdital e = buscar(extracaoId);
        exigirProposta(e);
        if (itens.findAllByExtracaoIdOrderByOrdemAsc(extracaoId).isEmpty()) {
            throw ErroNegocio.invalido("Não há itens nesta estrutura para aprovar.");
        }
        e.aprovar(Instant.now());
        copiarParaOcorrencias(e);
        return detalhe(extracaoId);
    }

    @Transactional
    public ExtracaoDetalhe descartar(Long extracaoId) {
        ExtracaoEdital e = buscar(extracaoId);
        exigirProposta(e);
        e.descartar();
        return detalhe(extracaoId);
    }

    /** Estrutura de referência da preparação: a extração aprovada mais recente. */
    @Transactional(readOnly = true)
    public OcorrenciasPreparacao ocorrenciasDaPreparacao(Long preparacaoId) {
        if (!preparacoes.existsById(preparacaoId)) {
            throw ErroNegocio.naoEncontrado("Preparação não encontrada.");
        }
        var ultima = extracoes.findFirstByEditalVersaoPreparacaoIdAndStatusOrderByAprovadaEmDesc(
                preparacaoId, StatusExtracao.APROVADA);
        if (ultima.isEmpty()) {
            return new OcorrenciasPreparacao(null, null, null, List.of());
        }
        ExtracaoEdital e = ultima.get();
        Map<Long, List<OcorrenciaEdital>> filhosPorPai = new HashMap<>();
        List<OcorrenciaEdital> raizes = new ArrayList<>();
        for (OcorrenciaEdital o : ocorrencias.findAllByExtracaoIdOrderByOrdemAsc(e.getId())) {
            if (o.getPai() == null) {
                raizes.add(o);
            } else {
                filhosPorPai.computeIfAbsent(o.getPai().getId(), k -> new ArrayList<>()).add(o);
            }
        }
        List<NoItem> disciplinas = raizes.stream().map(o -> noOcorrencia(o, filhosPorPai)).toList();
        return new OcorrenciasPreparacao(e.getId(), e.getEditalVersao().getNumero(),
                e.getAprovadaEm(), disciplinas);
    }

    /** Ao aprovar, cada item da extração vira uma ocorrência ligada à preparação (cópia, sem catálogo). */
    private void copiarParaOcorrencias(ExtracaoEdital e) {
        var preparacao = e.getEditalVersao().getPreparacao();
        Map<Long, OcorrenciaEdital> copias = new HashMap<>();
        for (ItemExtraido item : itens.findAllByExtracaoIdOrderByOrdemAsc(e.getId())) {
            OcorrenciaEdital pai = item.getPai() == null ? null : copias.get(item.getPai().getId());
            OcorrenciaEdital copia = ocorrencias.save(new OcorrenciaEdital(
                    preparacao, e, pai, item.getNivel(), item.getNome(), item.getTextoOriginal(),
                    item.getPagina(), item.getEscopo(), item.getCargo(), item.getOrdem()));
            copias.put(item.getId(), copia);
        }
    }

    private NoItem noOcorrencia(OcorrenciaEdital o, Map<Long, List<OcorrenciaEdital>> filhosPorPai) {
        List<NoItem> filhos = filhosPorPai.getOrDefault(o.getId(), List.of()).stream()
                .map(f -> noOcorrencia(f, filhosPorPai))
                .toList();
        return new NoItem(o.getId(), o.getNivel(), o.getNome(), o.getTextoOriginal(),
                o.getPagina(), o.getEscopo(), o.getCargo(), filhos);
    }

    // ------------------------------------------------------------ interpretação da IA

    /** Estrutura devolvida pela IA. Os nomes seguem o esquema SCHEMA. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Raiz(List<Disciplina> disciplinas) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Disciplina(String nome,
                      @JsonProperty("texto_original") String textoOriginal,
                      Integer pagina, String escopo, String cargo, List<Topico> topicos) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Topico(String nome,
                  @JsonProperty("texto_original") String textoOriginal,
                  Integer pagina, List<Subtopico> subtopicos) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Subtopico(String nome,
                     @JsonProperty("texto_original") String textoOriginal,
                     Integer pagina) {
    }

    Raiz interpretar(String json) {
        Raiz raiz;
        try {
            raiz = mapper.readValue(json, Raiz.class);
        } catch (Exception e) {
            throw ErroNegocio.servicoExterno("A IA devolveu dados em formato inválido. Tente extrair de novo.");
        }
        if (raiz.disciplinas() == null || raiz.disciplinas().isEmpty()) {
            // Diagnóstico: guarda a resposta bruta da IA para entender por que veio sem disciplinas.
            LOG.warn("IA devolveu sem disciplinas. Resposta bruta ({} caracteres): {}",
                    json.length(), json.length() > 8000 ? json.substring(0, 8000) + "..." : json);
            throw ErroNegocio.servicoExterno("A IA não encontrou disciplinas para este cargo no texto do edital. Confira o cargo escolhido e se o programa dele está no PDF enviado.");
        }
        return raiz;
    }

    private void gravarItens(ExtracaoEdital extracao, Raiz raiz, int totalPaginas) {
        int[] contador = {0};
        int total = 0;
        for (Disciplina d : raiz.disciplinas()) {
            total += 1 + contarFilhos(d);
        }
        if (total > MAX_ITENS) {
            throw ErroNegocio.servicoExterno("A estrutura devolvida tem itens demais para revisar de uma vez.");
        }

        for (Disciplina d : raiz.disciplinas()) {
            Escopo escopo = escopoDe(d.escopo());
            String cargo = escopo == Escopo.ESPECIFICO ? normalizarOpcional(d.cargo()) : null;
            if (escopo == Escopo.ESPECIFICO && cargo == null) {
                throw ErroNegocio.servicoExterno("A IA marcou uma disciplina como específica sem informar o cargo.");
            }
            ItemExtraido disciplina = itens.save(new ItemExtraido(extracao, null, NivelItem.DISCIPLINA,
                    normalizarNome(d.nome()), normalizarTexto(d.textoOriginal()),
                    paginaValida(d.pagina(), totalPaginas), escopo, cargo, contador[0]++));

            for (Topico t : nuloParaVazio(d.topicos())) {
                ItemExtraido topico = itens.save(new ItemExtraido(extracao, disciplina, NivelItem.TOPICO,
                        normalizarNome(t.nome()), normalizarTexto(t.textoOriginal()),
                        paginaValida(t.pagina(), totalPaginas), null, null, contador[0]++));

                for (Subtopico s : nuloParaVazio(t.subtopicos())) {
                    itens.save(new ItemExtraido(extracao, topico, NivelItem.SUBTOPICO,
                            normalizarNome(s.nome()), normalizarTexto(s.textoOriginal()),
                            paginaValida(s.pagina(), totalPaginas), null, null, contador[0]++));
                }
            }
        }
    }

    static int contarFilhos(Disciplina d) {
        int n = 0;
        for (Topico t : nuloParaVazio(d.topicos())) {
            n += 1 + nuloParaVazio(t.subtopicos()).size();
        }
        return n;
    }

    static <T> List<T> nuloParaVazio(List<T> lista) {
        return lista == null ? List.of() : lista;
    }

    static Escopo escopoDe(String valor) {
        if (valor == null) {
            throw ErroNegocio.servicoExterno("A IA não informou o escopo de uma disciplina.");
        }
        try {
            return Escopo.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw ErroNegocio.servicoExterno("A IA informou um escopo desconhecido: " + valor);
        }
    }

    // ------------------------------------------------------------ auxiliares

    private ExtracaoEdital buscar(Long extracaoId) {
        return extracoes.findById(extracaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Extração não encontrada."));
    }

    private ItemExtraido buscarItem(Long extracaoId, Long itemId) {
        return itens.findByIdAndExtracaoId(itemId, extracaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Item não encontrado nesta extração."));
    }

    private static void exigirProposta(ExtracaoEdital e) {
        if (e.getStatus() != StatusExtracao.PROPOSTA) {
            throw ErroNegocio.conflito("Esta extração já foi aprovada ou descartada.");
        }
    }

    private NoItem no(ItemExtraido item, Map<Long, List<ItemExtraido>> filhosPorPai) {
        List<NoItem> filhos = filhosPorPai.getOrDefault(item.getId(), List.of()).stream()
                .map(f -> no(f, filhosPorPai))
                .toList();
        return new NoItem(item.getId(), item.getNivel(), item.getNome(), item.getTextoOriginal(),
                item.getPagina(), item.getEscopo(), item.getCargo(), filhos);
    }

    static String instrucoes(String cargoAlvo) {
        if (cargoAlvo == null || cargoAlvo.isBlank()) {
            return INSTRUCOES;
        }
        return INSTRUCOES + "\nCargo alvo: " + cargoAlvo.strip()
                + ". Extraia somente as disciplinas comuns a todos os cargos e as específicas deste cargo.\n"
                + "Ignore os programas dos demais cargos.\n";
    }

    static String montarTexto(List<String> paginas) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paginas.size(); i++) {
            sb.append("[PÁGINA ").append(i + 1).append("]\n")
                    .append(paginas.get(i)).append("\n\n");
        }
        return sb.toString();
    }

    static String descricaoDoPrompt(int totalPaginas, String cargoAlvo) {
        return INSTRUCOES.strip() + "\n\n[Texto do edital enviado: " + totalPaginas + " página(s).]";
    }

    static String normalizarNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw ErroNegocio.servicoExterno("A IA devolveu um item sem nome.");
        }
        String n = nome.strip();
        return n.length() > TAMANHO_NOME ? n.substring(0, TAMANHO_NOME) : n;
    }

    static String normalizarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String v = valor.strip();
        return v.length() > TAMANHO_NOME ? v.substring(0, TAMANHO_NOME) : v;
    }

    static String normalizarTexto(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    /** Página fora do intervalo do PDF é descartada: a IA não é fonte confiável para isso. */
    static Integer paginaValida(Integer pagina, int totalPaginas) {
        if (pagina == null || pagina < 1 || pagina > totalPaginas) {
            return null;
        }
        return pagina;
    }
}
