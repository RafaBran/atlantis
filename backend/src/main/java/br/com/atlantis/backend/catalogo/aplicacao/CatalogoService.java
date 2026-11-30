package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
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

    public CatalogoService(DisciplinaRepository disciplinas,
                           TopicoRepository topicos,
                           SubtopicoRepository subtopicos) {
        this.disciplinas = disciplinas;
        this.topicos = topicos;
        this.subtopicos = subtopicos;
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
