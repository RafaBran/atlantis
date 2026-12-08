package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Regras de escrita do catálogo.
 *
 * Nomes são únicos dentro do seu escopo: disciplina no catálogo inteiro, tópico dentro da
 * disciplina e subtópico dentro do tópico. Duas disciplinas com o mesmo nome NÃO são
 * fundidas automaticamente; o usuário precisa escolher nomes distintos (seção 3.5).
 */
@Service
public class CatalogoService {

    static final int TAMANHO_NOME = 200;
    static final int TAMANHO_DESCRICAO = 1000;

    private final DisciplinaRepository disciplinas;
    private final TopicoRepository topicos;
    private final SubtopicoRepository subtopicos;
    private final VinculoConteudoRepository vinculos;
    private final OcorrenciaEditalRepository ocorrencias;

    public CatalogoService(DisciplinaRepository disciplinas,
                           TopicoRepository topicos,
                           SubtopicoRepository subtopicos,
                           VinculoConteudoRepository vinculos,
                           OcorrenciaEditalRepository ocorrencias) {
        this.disciplinas = disciplinas;
        this.topicos = topicos;
        this.subtopicos = subtopicos;
        this.vinculos = vinculos;
        this.ocorrencias = ocorrencias;
    }

    @Transactional
    public Disciplina criarDisciplina(String nome) {
        String n = normalizarNome(nome, "disciplina");
        if (disciplinas.existsByNome(n)) {
            throw ErroNegocio.conflito("Já existe uma disciplina com este nome no catálogo.");
        }
        return gravar(() -> disciplinas.save(new Disciplina(n)),
                "Já existe uma disciplina com este nome no catálogo.");
    }

    @Transactional
    public Topico criarTopico(Long disciplinaId, String nome, String descricao) {
        String n = normalizarNome(nome, "tópico");
        String d = normalizarDescricao(descricao);
        Disciplina disciplina = disciplinas.findById(disciplinaId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Disciplina não encontrada."));

        if (topicos.existsByDisciplinaIdAndNome(disciplina.getId(), n)) {
            throw ErroNegocio.conflito("Esta disciplina já tem um tópico com este nome.");
        }
        return gravar(() -> topicos.save(new Topico(disciplina, n, d)),
                "Esta disciplina já tem um tópico com este nome.");
    }

    @Transactional
    public Subtopico criarSubtopico(Long topicoId, String nome) {
        String n = normalizarNome(nome, "subtópico");
        Topico topico = topicos.findById(topicoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Tópico não encontrado."));

        if (subtopicos.existsByTopicoIdAndNome(topico.getId(), n)) {
            throw ErroNegocio.conflito("Este tópico já tem um subtópico com este nome.");
        }
        return gravar(() -> subtopicos.save(new Subtopico(topico, n)),
                "Este tópico já tem um subtópico com este nome.");
    }

    // ---------------------------------------------------------------- edição

    @Transactional
    public Disciplina renomearDisciplina(Long id, String nome) {
        Disciplina d = disciplinas.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Disciplina não encontrada."));
        String n = normalizarNome(nome, "disciplina");
        if (!n.equals(d.getNome()) && disciplinas.existsByNome(n)) {
            throw ErroNegocio.conflito("Já existe uma disciplina com este nome no catálogo.");
        }
        d.renomear(n);
        gravar(() -> disciplinas.saveAndFlush(d), "Já existe uma disciplina com este nome no catálogo.");
        return d;
    }

    @Transactional
    public Topico renomearTopico(Long id, String nome, String descricao) {
        Topico t = topicos.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Tópico não encontrado."));
        String n = normalizarNome(nome, "tópico");
        if (!n.equals(t.getNome()) && topicos.existsByDisciplinaIdAndNome(t.getDisciplina().getId(), n)) {
            throw ErroNegocio.conflito("Esta disciplina já tem um tópico com este nome.");
        }
        t.renomear(n, normalizarDescricao(descricao));
        gravar(() -> topicos.saveAndFlush(t), "Esta disciplina já tem um tópico com este nome.");
        return t;
    }

    @Transactional
    public Subtopico renomearSubtopico(Long id, String nome) {
        Subtopico s = subtopicos.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Subtópico não encontrado."));
        String n = normalizarNome(nome, "subtópico");
        if (!n.equals(s.getNome()) && subtopicos.existsByTopicoIdAndNome(s.getTopico().getId(), n)) {
            throw ErroNegocio.conflito("Este tópico já tem um subtópico com este nome.");
        }
        s.renomear(n);
        gravar(() -> subtopicos.saveAndFlush(s), "Este tópico já tem um subtópico com este nome.");
        return s;
    }

    /** Preparações afetadas se o item for excluído, junto com tudo que está abaixo dele. */
    @Transactional(readOnly = true)
    public Impacto impacto(NivelConteudo nivel, Long id) {
        Conjunto c = conjunto(nivel, id);
        List<VinculoConteudo> afetados = vinculosAfetados(c);
        Map<Long, String> porPreparacao = new LinkedHashMap<>();
        for (VinculoConteudo v : afetados) {
            var prep = v.getPreparacao();
            porPreparacao.putIfAbsent(prep.getId(),
                    prep.getCargo().getNome() + " · " + prep.getCargo().getConcurso().getNome());
        }
        return new Impacto(List.copyOf(porPreparacao.values()), afetados.size(), c.total());
    }

    /**
     * Exclui o item e tudo que está abaixo dele. Os vínculos com preparações saem junto com o estudo
     * associado, e as ocorrências do edital ligadas a esses itens voltam a pendentes.
     */
    @Transactional
    public void excluir(NivelConteudo nivel, Long id) {
        Conjunto c = conjunto(nivel, id);
        vinculos.deleteAll(vinculosAfetados(c));
        vinculos.flush();

        desligarOcorrencias(NivelItem.DISCIPLINA, c.disciplinaIds());
        desligarOcorrencias(NivelItem.TOPICO, c.topicoIds());
        desligarOcorrencias(NivelItem.SUBTOPICO, c.subtopicoIds());

        subtopicos.deleteAll(subtopicos.findAllById(c.subtopicoIds()));
        subtopicos.flush();
        topicos.deleteAll(topicos.findAllById(c.topicoIds()));
        topicos.flush();
        disciplinas.deleteAll(disciplinas.findAllById(c.disciplinaIds()));
        disciplinas.flush();
    }

    /** Ids do item e dos itens abaixo dele, por nível. */
    private record Conjunto(List<Long> disciplinaIds, List<Long> topicoIds, List<Long> subtopicoIds) {
        int total() {
            return disciplinaIds.size() + topicoIds.size() + subtopicoIds.size();
        }
    }

    private Conjunto conjunto(NivelConteudo nivel, Long id) {
        List<Long> d = new ArrayList<>();
        List<Long> t = new ArrayList<>();
        List<Long> s = new ArrayList<>();
        switch (nivel) {
            case DISCIPLINA -> {
                if (!disciplinas.existsById(id)) {
                    throw ErroNegocio.naoEncontrado("Disciplina não encontrada.");
                }
                d.add(id);
                for (Topico top : topicos.findAllByDisciplinaId(id)) {
                    t.add(top.getId());
                    for (Subtopico sub : subtopicos.findAllByTopicoId(top.getId())) {
                        s.add(sub.getId());
                    }
                }
            }
            case TOPICO -> {
                if (!topicos.existsById(id)) {
                    throw ErroNegocio.naoEncontrado("Tópico não encontrado.");
                }
                t.add(id);
                for (Subtopico sub : subtopicos.findAllByTopicoId(id)) {
                    s.add(sub.getId());
                }
            }
            case SUBTOPICO -> {
                if (!subtopicos.existsById(id)) {
                    throw ErroNegocio.naoEncontrado("Subtópico não encontrado.");
                }
                s.add(id);
            }
        }
        return new Conjunto(d, t, s);
    }

    private List<VinculoConteudo> vinculosAfetados(Conjunto c) {
        Map<Long, VinculoConteudo> porId = new LinkedHashMap<>();
        if (!c.disciplinaIds().isEmpty()) {
            vinculos.findAllByDisciplinaIdIn(c.disciplinaIds()).forEach(v -> porId.put(v.getId(), v));
        }
        if (!c.topicoIds().isEmpty()) {
            vinculos.findAllByTopicoIdIn(c.topicoIds()).forEach(v -> porId.put(v.getId(), v));
        }
        if (!c.subtopicoIds().isEmpty()) {
            vinculos.findAllBySubtopicoIdIn(c.subtopicoIds()).forEach(v -> porId.put(v.getId(), v));
        }
        return new ArrayList<>(porId.values());
    }

    private void desligarOcorrencias(NivelItem nivel, List<Long> ids) {
        if (ids.isEmpty()) {
            return;
        }
        List<OcorrenciaEdital> lista = ocorrencias.findAllByItemCatalogoNivelAndItemCatalogoIdIn(nivel, ids);
        lista.forEach(OcorrenciaEdital::desresolver);
        ocorrencias.saveAll(lista);
    }

    /** O que será afetado pela exclusão, para o usuário confirmar. */
    public record Impacto(List<String> preparacoes, int vinculos, int itens) {
    }

    // ---------------------------------------------------------------- auxiliares

    static String normalizarNome(String nome, String entidade) {
        if (nome == null || nome.isBlank()) {
            throw ErroNegocio.invalido("O nome da " + entidade + " é obrigatório.");
        }
        String n = nome.trim();
        if (n.length() > TAMANHO_NOME) {
            throw ErroNegocio.invalido("O nome da " + entidade + " pode ter no máximo "
                    + TAMANHO_NOME + " caracteres.");
        }
        return n;
    }

    /** Descrição é opcional: vazia vira nulo. */
    static String normalizarDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) {
            return null;
        }
        String d = descricao.trim();
        if (d.length() > TAMANHO_DESCRICAO) {
            throw ErroNegocio.invalido("A descrição pode ter no máximo "
                    + TAMANHO_DESCRICAO + " caracteres.");
        }
        return d;
    }

    private <T> T gravar(Supplier<T> operacao, String mensagemConflito) {
        try {
            return operacao.get();
        } catch (DataIntegrityViolationException e) {
            throw ErroNegocio.conflito(mensagemConflito);
        }
    }
}
