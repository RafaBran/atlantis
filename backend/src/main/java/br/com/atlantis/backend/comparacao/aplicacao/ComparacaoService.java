package br.com.atlantis.backend.comparacao.aplicacao;

import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoService;
import br.com.atlantis.backend.catalogo.aplicacao.VinculoService;
import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.ItemPlano;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.ResumoPlano;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.Candidato;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.ComparacaoPreparacao;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.ItemComparacao;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.extracao.dominio.ExtracaoEdital;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import br.com.atlantis.backend.extracao.dominio.StatusExtracao;
import br.com.atlantis.backend.extracao.dominio.SituacaoOcorrencia;
import br.com.atlantis.backend.extracao.infraestrutura.ExtracaoEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Comparação das ocorrências do edital aprovado com o catálogo (opção B).
 *
 * O sistema só SUGERE itens do catálogo com o mesmo nome e nível. Nenhum vínculo é criado
 * sem decisão do responsável: reaproveitar um item existente, criar um novo ou ignorar.
 * Um item só pode ser resolvido depois do seu pai, para a hierarquia do catálogo ficar correta.
 */
@Service
public class ComparacaoService {

    public enum Acao {
        USAR_EXISTENTE,
        CRIAR_NOVO,
        IGNORAR
    }

    static final int TAMANHO_DESCRICAO = 1000;

    private final PreparacaoRepository preparacoes;
    private final ExtracaoEditalRepository extracoes;
    private final OcorrenciaEditalRepository ocorrencias;
    private final DisciplinaRepository disciplinas;
    private final TopicoRepository topicos;
    private final SubtopicoRepository subtopicos;
    private final CatalogoService catalogo;
    private final VinculoService vinculos;
    private final VinculoConteudoRepository vinculosDaPreparacao;

    public ComparacaoService(PreparacaoRepository preparacoes,
                             ExtracaoEditalRepository extracoes,
                             OcorrenciaEditalRepository ocorrencias,
                             DisciplinaRepository disciplinas,
                             TopicoRepository topicos,
                             SubtopicoRepository subtopicos,
                             CatalogoService catalogo,
                             VinculoService vinculos,
                             VinculoConteudoRepository vinculosDaPreparacao) {
        this.preparacoes = preparacoes;
        this.extracoes = extracoes;
        this.ocorrencias = ocorrencias;
        this.disciplinas = disciplinas;
        this.topicos = topicos;
        this.subtopicos = subtopicos;
        this.catalogo = catalogo;
        this.vinculos = vinculos;
        this.vinculosDaPreparacao = vinculosDaPreparacao;
    }

    // ------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public ComparacaoPreparacao listar(Long preparacaoId) {
        if (!preparacoes.existsById(preparacaoId)) {
            throw ErroNegocio.naoEncontrado("Preparação não encontrada.");
        }
        var ultima = extracoes.findFirstByEditalVersaoPreparacaoIdAndStatusOrderByAprovadaEmDesc(
                preparacaoId, StatusExtracao.APROVADA);
        if (ultima.isEmpty()) {
            return new ComparacaoPreparacao(null, null, List.of(), null);
        }
        ExtracaoEdital e = ultima.get();
        List<OcorrenciaEdital> lista = ocorrencias.findAllByExtracaoIdOrderByOrdemAsc(e.getId());
        Catalogo cat = Catalogo.carregar(disciplinas, topicos, subtopicos);

        List<ItemComparacao> itens = new ArrayList<>();
        for (OcorrenciaEdital o : lista) {
            itens.add(paraItem(o, cat));
        }
        return new ComparacaoPreparacao(e.getId(), e.getEditalVersao().getNumero(), itens,
                resumoDoPlano(preparacaoId, lista));
    }

    // ------------------------------------------------------------ decisão

    /** Registra a decisão do responsável para uma ocorrência e devolve a comparação atualizada. */
    @Transactional
    public ComparacaoPreparacao decidir(Long preparacaoId, Long ocorrenciaId, Acao acao, Long itemCatalogoId) {
        OcorrenciaEdital o = ocorrencias.findById(ocorrenciaId)
                .filter(x -> x.getPreparacao().getId().equals(preparacaoId))
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Item do edital não encontrado nesta preparação."));
        if (o.getSituacao() != SituacaoOcorrencia.PENDENTE) {
            throw ErroNegocio.conflito("Este item já foi tratado.");
        }
        OcorrenciaEdital pai = o.getPai();
        if (pai != null && pai.getSituacao() == SituacaoOcorrencia.IGNORADA) {
            throw ErroNegocio.conflito("O item acima dele foi ignorado. Trate este item como ignorado também.");
        }
        if (pai != null && pai.getSituacao() != SituacaoOcorrencia.RESOLVIDA) {
            throw ErroNegocio.conflito("Resolva primeiro o item acima: \"" + pai.getNome() + "\".");
        }

        if (acao == Acao.IGNORAR) {
            o.ignorar();
            return listar(preparacaoId);
        }

        Long catalogoId = switch (acao) {
            case USAR_EXISTENTE -> escolherExistente(o, itemCatalogoId);
            case CRIAR_NOVO -> criarNovo(o);
            case IGNORAR -> throw new IllegalStateException("tratado acima");
        };
        vincularSemDuplicar(preparacaoId, o.getNivel(), catalogoId);
        o.resolverCom(o.getNivel(), catalogoId);
        return listar(preparacaoId);
    }

    // ------------------------------------------------------------ auxiliares

    private Long escolherExistente(OcorrenciaEdital o, Long itemId) {
        if (itemId == null) {
            throw ErroNegocio.invalido("Escolha o item do catálogo a reaproveitar.");
        }
        Long paiCatalogoId = o.getPai() == null ? null : o.getPai().getItemCatalogoId();
        switch (o.getNivel()) {
            case DISCIPLINA -> {
                if (!disciplinas.existsById(itemId)) {
                    throw ErroNegocio.naoEncontrado("Disciplina do catálogo não encontrada.");
                }
            }
            case TOPICO -> {
                Topico t = topicos.findById(itemId)
                        .orElseThrow(() -> ErroNegocio.naoEncontrado("Tópico do catálogo não encontrado."));
                if (paiCatalogoId != null && !t.getDisciplina().getId().equals(paiCatalogoId)) {
                    throw ErroNegocio.invalido("Este tópico não pertence à disciplina desta ocorrência.");
                }
            }
            case SUBTOPICO -> {
                Subtopico s = subtopicos.findById(itemId)
                        .orElseThrow(() -> ErroNegocio.naoEncontrado("Subtópico do catálogo não encontrado."));
                if (paiCatalogoId != null && !s.getTopico().getId().equals(paiCatalogoId)) {
                    throw ErroNegocio.invalido("Este subtópico não pertence ao tópico desta ocorrência.");
                }
            }
        }
        return itemId;
    }

    private Long criarNovo(OcorrenciaEdital o) {
        Long paiCatalogoId = o.getPai() == null ? null : o.getPai().getItemCatalogoId();
        return switch (o.getNivel()) {
            case DISCIPLINA -> catalogo.criarDisciplina(o.getNome()).getId();
            case TOPICO -> catalogo.criarTopico(paiCatalogoId, o.getNome(), descricaoDe(o)).getId();
            case SUBTOPICO -> catalogo.criarSubtopico(paiCatalogoId, o.getNome()).getId();
        };
    }

    private static String descricaoDe(OcorrenciaEdital o) {
        return limparDescricao(o.getTextoOriginal(), o.getNome());
    }

    /**
     * Descrição do tópico a partir do texto do edital. Tira a numeração do edital ("4.") e o nome do tópico
     * quando o texto o repete no início, porque o nome já aparece no catálogo.
     */
    static String limparDescricao(String texto, String nomeTopico) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        String t = texto.strip().replaceFirst("^\\d+[.)]\\s*", "");
        if (nomeTopico != null && !nomeTopico.isBlank()) {
            String nome = nomeTopico.strip();
            if (t.regionMatches(true, 0, nome, 0, nome.length())) {
                t = t.substring(nome.length()).replaceFirst("^\\s*[:.\\-–]\\s*", "");
            }
        }
        t = t.strip();
        if (t.isEmpty()) {
            return null;
        }
        return t.length() > TAMANHO_DESCRICAO ? t.substring(0, TAMANHO_DESCRICAO) : t;
    }

    /** Vincula à preparação; se o item já estiver vinculado, mantém o vínculo existente. */
    private void vincularSemDuplicar(Long preparacaoId, NivelItem nivel, Long catalogoId) {
        // Verifica antes de vincular: capturar a exceção de conflito dentro da mesma transação
        // a marcaria como rollback-only.
        boolean jaVinculado = switch (nivel) {
            case DISCIPLINA -> vinculosDaPreparacao.existsByPreparacaoIdAndDisciplinaId(preparacaoId, catalogoId);
            case TOPICO -> vinculosDaPreparacao.existsByPreparacaoIdAndTopicoId(preparacaoId, catalogoId);
            case SUBTOPICO -> vinculosDaPreparacao.existsByPreparacaoIdAndSubtopicoId(preparacaoId, catalogoId);
        };
        if (!jaVinculado) {
            vinculos.vincular(preparacaoId, NivelConteudo.valueOf(nivel.name()), catalogoId);
        }
    }

    private ItemComparacao paraItem(OcorrenciaEdital o, Catalogo cat) {
        List<Candidato> candidatos = new ArrayList<>();
        if (o.getSituacao() == SituacaoOcorrencia.PENDENTE) {
            Long paiCatalogoId = o.getPai() == null ? null : o.getPai().getItemCatalogoId();
            candidatos = cat.candidatos(o.getNivel(), o.getNome(), paiCatalogoId);
        }
        boolean podeResolver = o.getSituacao() == SituacaoOcorrencia.PENDENTE
                && (o.getPai() == null || o.getPai().getSituacao() == SituacaoOcorrencia.RESOLVIDA);
        return new ItemComparacao(o.getId(), o.getNivel(), o.getNome(), caminho(o),
                o.getPagina(), o.getEscopo(), o.getCargo(), o.getSituacao(), podeResolver,
                o.getItemCatalogoId(), o.getItemCatalogoNivel(), candidatos);
    }

    /** Confronta os vínculos da preparação com as ocorrências do edital aprovado. */
    private ResumoPlano resumoDoPlano(Long preparacaoId, List<OcorrenciaEdital> ocs) {
        List<ItemPlano> confirmados = new ArrayList<>();
        List<ItemPlano> conferir = new ArrayList<>();
        List<ItemPlano> naoConstam = new ArrayList<>();
        for (VinculoConteudo v : vinculosDaPreparacao.findAllByPreparacaoIdOrderByIdAsc(preparacaoId)) {
            NivelItem nivel = NivelItem.valueOf(v.getNivel().name());
            Long itemId;
            String nome;
            String caminho;
            if (v.getDisciplina() != null) {
                itemId = v.getDisciplina().getId();
                nome = v.getDisciplina().getNome();
                caminho = nome;
            } else if (v.getTopico() != null) {
                itemId = v.getTopico().getId();
                nome = v.getTopico().getNome();
                caminho = v.getTopico().getDisciplina().getNome() + " › " + nome;
            } else {
                itemId = v.getSubtopico().getId();
                nome = v.getSubtopico().getNome();
                caminho = v.getSubtopico().getTopico().getDisciplina().getNome() + " › "
                        + v.getSubtopico().getTopico().getNome() + " › " + nome;
            }
            ItemPlano item = new ItemPlano(v.getId(), nivel, nome, caminho);
            boolean confirmado = ocs.stream().anyMatch(o -> o.getSituacao() == SituacaoOcorrencia.RESOLVIDA
                    && o.getItemCatalogoNivel() == nivel && itemId.equals(o.getItemCatalogoId()));
            boolean mesmoNome = ocs.stream().anyMatch(o -> o.getNivel() == nivel
                    && chave(o.getNome()).equals(chave(nome)));
            if (confirmado) {
                confirmados.add(item);
            } else if (mesmoNome) {
                conferir.add(item);
            } else {
                naoConstam.add(item);
            }
        }
        return new ResumoPlano(confirmados, conferir, naoConstam);
    }

    /** Caminho completo da ocorrência no edital, ex.: "Ecologia › Ciclos › Carbono". */
    static String caminho(OcorrenciaEdital o) {
        List<String> partes = new ArrayList<>();
        for (OcorrenciaEdital atual = o; atual != null; atual = atual.getPai()) {
            partes.add(0, atual.getNome());
        }
        return String.join(" › ", partes);
    }

    /**
     * Chave de comparação: sem acentos, sem maiúsculas, sem pontuação e com espaços normalizados.
     * Duas formas do mesmo nome ("Língua  Portuguesa") geram a mesma chave.
     */
    public static String chave(String nome) {
        if (nome == null) {
            return "";
        }
        String semAcento = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    /** Snapshot do catálogo para montar sugestões e caminhos. O catálogo é pequeno. */
    private static final class Catalogo {
        private final Map<Long, Disciplina> disc = new HashMap<>();
        private final Map<Long, Topico> top = new HashMap<>();
        private final List<Disciplina> listaDisc;
        private final List<Topico> listaTop;
        private final List<Subtopico> listaSub;

        private Catalogo(List<Disciplina> d, List<Topico> t, List<Subtopico> s) {
            this.listaDisc = d;
            this.listaTop = t;
            this.listaSub = s;
            d.forEach(x -> disc.put(x.getId(), x));
            t.forEach(x -> top.put(x.getId(), x));
        }

        static Catalogo carregar(DisciplinaRepository d, TopicoRepository t, SubtopicoRepository s) {
            return new Catalogo(d.findAll(), t.findAll(), s.findAll());
        }

        List<Candidato> candidatos(NivelItem nivel, String nome, Long paiCatalogoId) {
            String alvo = chave(nome);
            List<Candidato> saida = new ArrayList<>();
            switch (nivel) {
                case DISCIPLINA -> listaDisc.stream()
                        .filter(x -> chave(x.getNome()).equals(alvo))
                        .forEach(x -> saida.add(new Candidato(x.getId(), NivelItem.DISCIPLINA,
                                x.getNome(), x.getNome())));
                case TOPICO -> listaTop.stream()
                        .filter(x -> chave(x.getNome()).equals(alvo))
                        .filter(x -> paiCatalogoId == null || x.getDisciplina().getId().equals(paiCatalogoId))
                        .forEach(x -> saida.add(new Candidato(x.getId(), NivelItem.TOPICO, x.getNome(),
                                x.getDisciplina().getNome() + " › " + x.getNome())));
                case SUBTOPICO -> listaSub.stream()
                        .filter(x -> chave(x.getNome()).equals(alvo))
                        .filter(x -> paiCatalogoId == null || x.getTopico().getId().equals(paiCatalogoId))
                        .forEach(x -> saida.add(new Candidato(x.getId(), NivelItem.SUBTOPICO, x.getNome(),
                                x.getTopico().getDisciplina().getNome() + " › " + x.getTopico().getNome()
                                        + " › " + x.getNome())));
            }
            return saida;
        }
    }
}
