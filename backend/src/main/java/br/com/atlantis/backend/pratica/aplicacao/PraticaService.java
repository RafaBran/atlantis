package br.com.atlantis.backend.pratica.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.estudo.dominio.MaterialEstudo;
import br.com.atlantis.backend.estudo.dominio.RascunhoEstudo;
import br.com.atlantis.backend.estudo.dominio.SituacaoRascunho;
import br.com.atlantis.backend.estudo.infraestrutura.MaterialEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.NotaEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.RascunhoEstudoRepository;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import br.com.atlantis.backend.ia.dominio.ProvedorIa.RequisicaoFerramenta;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.AlternativaResposta;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.FlashcardResposta;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.PraticaItem;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.QuestaoResposta;
import br.com.atlantis.backend.pratica.aplicacao.PraticaRespostas.ResultadoTentativa;
import br.com.atlantis.backend.pratica.dominio.AlternativaQuestao;
import br.com.atlantis.backend.pratica.dominio.Flashcard;
import br.com.atlantis.backend.pratica.dominio.Origem;
import br.com.atlantis.backend.pratica.dominio.Questao;
import br.com.atlantis.backend.pratica.dominio.SituacaoFlashcard;
import br.com.atlantis.backend.pratica.dominio.SituacaoQuestao;
import br.com.atlantis.backend.pratica.dominio.TentativaQuestao;
import br.com.atlantis.backend.pratica.dominio.TipoQuestao;
import br.com.atlantis.backend.pratica.infraestrutura.FlashcardRepository;
import br.com.atlantis.backend.pratica.infraestrutura.QuestaoRepository;
import br.com.atlantis.backend.pratica.infraestrutura.TentativaQuestaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Prática de estudo de um item: flashcards e questões. A IA sugere a partir das anotações,
 * dos rascunhos aceitos e dos materiais do item; nada da IA é usado sem a aceitação do responsável.
 */
@Service
public class PraticaService {

    static final int MAX_SUGESTOES = 10;
    static final String FERRAMENTA_FLASHCARDS = "registrar_flashcards";
    static final String FERRAMENTA_QUESTOES = "registrar_questoes";

    static final String INSTRUCOES_FLASHCARDS = """
            Você cria cartões de estudo para concursos públicos brasileiros a partir do material indicado.
            Cada cartão tem uma frente (pergunta curta) e um verso (resposta curta e objetiva).
            Use somente o material fornecido. Não invente leis, números ou datas.
            Crie no máximo %d cartões. Responda somente chamando a ferramenta registrar_flashcards.
            """;

    static final String INSTRUCOES_QUESTOES = """
            Você cria questões de concurso público brasileiro a partir do material indicado.
            Use somente o material fornecido. Não invente leis, números ou datas.
            Tipos: MULTIPLA_ESCOLHA (5 alternativas, letras A a E, exatamente uma correta) ou
            CERTO_ERRADO (duas alternativas, letras C = certo e E = errado, exatamente uma correta).
            Crie no máximo %d questões. Responda somente chamando a ferramenta registrar_questoes.
            """;

    static final String SCHEMA_FLASHCARDS = """
            {"type":"object","properties":{"cartoes":{"type":"array","items":{"type":"object",
            "properties":{"frente":{"type":"string"},"verso":{"type":"string"}},
            "required":["frente","verso"]}}},"required":["cartoes"]}
            """;

    static final String SCHEMA_QUESTOES = """
            {"type":"object","properties":{"questoes":{"type":"array","items":{"type":"object",
            "properties":{"enunciado":{"type":"string"},
            "tipo":{"type":"string","enum":["MULTIPLA_ESCOLHA","CERTO_ERRADO"]},
            "alternativas":{"type":"array","items":{"type":"object",
            "properties":{"letra":{"type":"string"},"texto":{"type":"string"},"correta":{"type":"boolean"}},
            "required":["letra","texto","correta"]}}},
            "required":["enunciado","tipo","alternativas"]}}},"required":["questoes"]}
            """;

    private final VinculoConteudoRepository vinculos;
    private final FlashcardRepository flashcards;
    private final QuestaoRepository questoes;
    private final TentativaQuestaoRepository tentativas;
    private final NotaEstudoRepository notas;
    private final RascunhoEstudoRepository rascunhos;
    private final MaterialEstudoRepository materiais;
    private final ProvedorIa provedor;
    private final ObjectMapper mapper;

    public PraticaService(VinculoConteudoRepository vinculos,
                          FlashcardRepository flashcards,
                          QuestaoRepository questoes,
                          TentativaQuestaoRepository tentativas,
                          NotaEstudoRepository notas,
                          RascunhoEstudoRepository rascunhos,
                          MaterialEstudoRepository materiais,
                          ProvedorIa provedor,
                          ObjectMapper mapper) {
        this.vinculos = vinculos;
        this.flashcards = flashcards;
        this.questoes = questoes;
        this.tentativas = tentativas;
        this.notas = notas;
        this.rascunhos = rascunhos;
        this.materiais = materiais;
        this.provedor = provedor;
        this.mapper = mapper;
    }

    // ------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public PraticaItem detalhe(Long vinculoId) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        List<FlashcardResposta> cards = flashcards.findAllByVinculoIdOrderByIdAsc(vinculoId).stream()
                .map(f -> new FlashcardResposta(f.getId(), f.getFrente(), f.getVerso(), f.getOrigem(), f.getSituacao()))
                .toList();
        List<QuestaoResposta> qs = questoes.findAllByVinculoIdOrderByIdAsc(vinculoId).stream()
                .map(this::paraQuestao)
                .toList();
        return new PraticaItem(v.getId(), nivelDe(v), v.nome(), v.caminho(), cards, qs);
    }

    // ------------------------------------------------------------ flashcards

    @Transactional
    public PraticaItem criarFlashcard(Long vinculoId, String frente, String verso) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String f = texto(frente, "A frente do cartão", 500);
        String b = texto(verso, "O verso do cartão", 1000);
        flashcards.save(new Flashcard(v, f, b, Origem.MANUAL, SituacaoFlashcard.ACEITO));
        return detalhe(vinculoId);
    }

    /** A IA sugere cartões a partir do material do item. Ficam SUGERIDOS até a decisão. */
    @Transactional
    public PraticaItem gerarFlashcards(Long vinculoId) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String material = materialDoItem(v);
        var resposta = provedor.chamarFerramenta(new RequisicaoFerramenta(
                String.format(INSTRUCOES_FLASHCARDS, MAX_SUGESTOES), material, FERRAMENTA_FLASHCARDS,
                "Registra cartões de estudo.", SCHEMA_FLASHCARDS));
        JsonNode lista = lerLista(resposta.jsonEntrada(), "cartoes");
        int criados = 0;
        for (JsonNode c : lista) {
            if (criados >= MAX_SUGESTOES) {
                break;
            }
            String frente = c.path("frente").asString("").strip();
            String verso = c.path("verso").asString("").strip();
            if (frente.isEmpty() || verso.isEmpty() || frente.length() > 500 || verso.length() > 1000) {
                continue;
            }
            flashcards.save(new Flashcard(v, frente, verso, Origem.IA, SituacaoFlashcard.SUGERIDO));
            criados++;
        }
        if (criados == 0) {
            throw ErroNegocio.servicoExterno("A IA não devolveu cartões válidos. Tente de novo.");
        }
        return detalhe(vinculoId);
    }

    @Transactional
    public PraticaItem decidirFlashcard(Long vinculoId, Long flashcardId, boolean aceitar) {
        Flashcard f = flashcards.findByIdAndVinculoId(flashcardId, vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Cartão não encontrado neste item."));
        if (f.getSituacao() != SituacaoFlashcard.SUGERIDO) {
            throw ErroNegocio.conflito("Este cartão já foi decidido.");
        }
        if (aceitar) {
            f.aceitar();
        } else {
            f.descartar();
        }
        return detalhe(vinculoId);
    }

    // ------------------------------------------------------------ questões

    @Transactional
    public PraticaItem criarQuestao(Long vinculoId, String enunciado, TipoQuestao tipo,
                                    List<AlternativaResposta> alternativas) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String e = texto(enunciado, "O enunciado", 4000);
        if (tipo == null) {
            throw ErroNegocio.invalido("O tipo da questão é obrigatório.");
        }
        Questao q = new Questao(v, e, tipo, Origem.MANUAL, SituacaoQuestao.ACEITA);
        adicionarAlternativasValidas(q, tipo, alternativas);
        questoes.save(q);
        return detalhe(vinculoId);
    }

    /** A IA sugere questões a partir do material do item. Ficam SUGERIDAS até a decisão. */
    @Transactional
    public PraticaItem gerarQuestoes(Long vinculoId) {
        VinculoConteudo v = buscarVinculo(vinculoId);
        String material = materialDoItem(v);
        var resposta = provedor.chamarFerramenta(new RequisicaoFerramenta(
                String.format(INSTRUCOES_QUESTOES, MAX_SUGESTOES), material, FERRAMENTA_QUESTOES,
                "Registra questões de prova.", SCHEMA_QUESTOES));
        JsonNode lista = lerLista(resposta.jsonEntrada(), "questoes");
        int criadas = 0;
        for (JsonNode n : lista) {
            if (criadas >= MAX_SUGESTOES) {
                break;
            }
            try {
                TipoQuestao tipo = TipoQuestao.valueOf(n.path("tipo").asString("").toUpperCase(Locale.ROOT));
                String enunciado = texto(n.path("enunciado").asString(""), "O enunciado", 4000);
                List<AlternativaResposta> alts = new ArrayList<>();
                for (JsonNode a : n.path("alternativas")) {
                    alts.add(new AlternativaResposta(
                            a.path("letra").asString("").strip().toUpperCase(Locale.ROOT),
                            texto(a.path("texto").asString(""), "A alternativa", 1000),
                            a.path("correta").asBoolean(false)));
                }
                Questao q = new Questao(v, enunciado, tipo, Origem.IA, SituacaoQuestao.SUGERIDA);
                adicionarAlternativasValidas(q, tipo, alts);
                questoes.save(q);
                criadas++;
            } catch (ErroNegocio | IllegalArgumentException ignorada) {
                // Questão mal formada: descartada sem interromper as demais.
            }
        }
        if (criadas == 0) {
            throw ErroNegocio.servicoExterno("A IA não devolveu questões válidas. Tente de novo.");
        }
        return detalhe(vinculoId);
    }

    @Transactional
    public PraticaItem decidirQuestao(Long vinculoId, Long questaoId, boolean aceitar) {
        Questao q = questoes.findByIdAndVinculoId(questaoId, vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Questão não encontrada neste item."));
        if (q.getSituacao() != SituacaoQuestao.SUGERIDA) {
            throw ErroNegocio.conflito("Esta questão já foi decidida.");
        }
        if (aceitar) {
            q.aceitar();
        } else {
            q.descartar();
        }
        return detalhe(vinculoId);
    }

    /** Registra a resposta do responsável. Só questões aceitas podem ser respondidas. */
    @Transactional
    public ResultadoTentativa responder(Long vinculoId, Long questaoId, String letra) {
        Questao q = questoes.findByIdAndVinculoId(questaoId, vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Questão não encontrada neste item."));
        if (q.getSituacao() != SituacaoQuestao.ACEITA) {
            throw ErroNegocio.conflito("Só é possível responder questões aceitas.");
        }
        String escolhida = letra == null ? "" : letra.strip().toUpperCase(Locale.ROOT);
        AlternativaQuestao alt = q.getAlternativas().stream()
                .filter(a -> a.getLetra().equals(escolhida))
                .findFirst()
                .orElseThrow(() -> ErroNegocio.invalido("Alternativa inexistente nesta questão."));
        String correta = q.getAlternativas().stream()
                .filter(AlternativaQuestao::isCorreta)
                .map(AlternativaQuestao::getLetra)
                .findFirst()
                .orElse("?");
        tentativas.save(new TentativaQuestao(q, escolhida, alt.isCorreta()));
        if (!alt.isCorreta()) {
            // Errar traz a revisão deste item para amanhã.
            q.getVinculo().anteciparRevisao(LocalDate.now().plusDays(1));
        }
        return new ResultadoTentativa(alt.isCorreta(), correta);
    }

    // ------------------------------------------------------------ auxiliares

    private QuestaoResposta paraQuestao(Questao q) {
        List<TentativaQuestao> ts = tentativas.findAllByQuestaoId(q.getId());
        int acertos = (int) ts.stream().filter(TentativaQuestao::isAcertou).count();
        List<AlternativaResposta> alts = q.getAlternativas().stream()
                .map(a -> new AlternativaResposta(a.getLetra(), a.getTexto(), a.isCorreta()))
                .toList();
        return new QuestaoResposta(q.getId(), q.getEnunciado(), q.getTipo(), q.getOrigem(),
                q.getSituacao(), alts, ts.size(), acertos);
    }

    /** Aceita só o conjunto de letras previsto para o tipo, com exatamente uma correta. */
    static void adicionarAlternativasValidas(Questao q, TipoQuestao tipo, List<AlternativaResposta> alts) {
        List<String> letrasEsperadas = tipo == TipoQuestao.MULTIPLA_ESCOLHA
                ? List.of("A", "B", "C", "D", "E")
                : List.of("C", "E");
        if (alts == null || alts.size() != letrasEsperadas.size()) {
            throw ErroNegocio.invalido("A questão precisa de " + letrasEsperadas.size() + " alternativas.");
        }
        List<String> letras = alts.stream().map(AlternativaResposta::letra).toList();
        if (!letras.containsAll(letrasEsperadas) || new java.util.HashSet<>(letras).size() != letras.size()) {
            throw ErroNegocio.invalido("As letras devem ser " + String.join(", ", letrasEsperadas) + ".");
        }
        long corretas = alts.stream().filter(AlternativaResposta::correta).count();
        if (corretas != 1) {
            throw ErroNegocio.invalido("A questão precisa de exatamente uma alternativa correta.");
        }
        for (AlternativaResposta a : alts) {
            String texto = texto(a.texto(), "A alternativa", 1000);
            q.adicionarAlternativa(new AlternativaQuestao(q, a.letra(), texto, a.correta()));
        }
    }

    private String materialDoItem(VinculoConteudo v) {
        StringBuilder sb = new StringBuilder();
        sb.append("Item: ").append(v.caminho()).append("\n");
        notas.findByVinculoId(v.getId()).ifPresent(n -> sb.append("Anotações:\n").append(n.getTexto()).append("\n"));
        for (RascunhoEstudo r : rascunhos.findAllByVinculoIdOrderByIdDesc(v.getId())) {
            if (r.getSituacao() == SituacaoRascunho.ACEITO) {
                sb.append("Rascunho aceito:\n").append(r.getTexto()).append("\n");
            }
        }
        for (MaterialEstudo m : materiais.findAllByVinculoIdOrderByIdAsc(v.getId())) {
            sb.append("Material: ").append(m.getTitulo());
            if (m.getObservacao() != null) {
                sb.append(" (").append(m.getObservacao()).append(")");
            }
            sb.append("\n");
        }
        if (sb.toString().split("\n").length <= 1) {
            throw ErroNegocio.invalido("Adicione anotações, rascunhos aceitos ou materiais a este item antes de gerar com IA.");
        }
        return sb.toString();
    }

    private JsonNode lerLista(String json, String campo) {
        JsonNode raiz;
        try {
            raiz = mapper.readTree(json);
        } catch (Exception e) {
            throw ErroNegocio.servicoExterno("A IA devolveu dados em formato inválido. Tente de novo.");
        }
        JsonNode lista = raiz.path(campo);
        if (!lista.isArray()) {
            throw ErroNegocio.servicoExterno("A IA não devolveu a lista esperada. Tente de novo.");
        }
        return lista;
    }

    static String texto(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw ErroNegocio.invalido(campo + " é obrigatório.");
        }
        String t = valor.strip();
        if (t.length() > max) {
            throw ErroNegocio.invalido(campo + " pode ter no máximo " + max + " caracteres.");
        }
        return t;
    }

    private VinculoConteudo buscarVinculo(Long id) {
        return vinculos.findById(id).orElseThrow(() -> ErroNegocio.naoEncontrado("Item vinculado não encontrado."));
    }

    private static NivelItem nivelDe(VinculoConteudo v) {
        return NivelItem.valueOf(v.getNivel().name());
    }


}
