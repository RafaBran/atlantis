package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.VinculoResposta;
import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Supplier;

/**
 * Liga itens do catálogo a uma preparação.
 *
 * O vínculo referencia o item, não copia o texto: o mesmo subtópico pode estar em duas
 * preparações, e o progresso de cada uma será independente (seção 3.5).
 */
@Service
public class VinculoService {

    private final PreparacaoRepository preparacoes;
    private final DisciplinaRepository disciplinas;
    private final TopicoRepository topicos;
    private final SubtopicoRepository subtopicos;
    private final VinculoConteudoRepository vinculos;

    public VinculoService(PreparacaoRepository preparacoes,
                          DisciplinaRepository disciplinas,
                          TopicoRepository topicos,
                          SubtopicoRepository subtopicos,
                          VinculoConteudoRepository vinculos) {
        this.preparacoes = preparacoes;
        this.disciplinas = disciplinas;
        this.topicos = topicos;
        this.subtopicos = subtopicos;
        this.vinculos = vinculos;
    }

    @Transactional
    public VinculoConteudo vincular(Long preparacaoId, NivelConteudo nivel, Long itemId) {
        if (nivel == null) {
            throw ErroNegocio.invalido("O nível do conteúdo é obrigatório (DISCIPLINA, TOPICO ou SUBTOPICO).");
        }
        if (itemId == null) {
            throw ErroNegocio.invalido("O item do catálogo é obrigatório.");
        }
        Preparacao preparacao = buscarPreparacao(preparacaoId);

        return switch (nivel) {
            case DISCIPLINA -> {
                Disciplina d = disciplinas.findById(itemId)
                        .orElseThrow(() -> ErroNegocio.naoEncontrado("Disciplina não encontrada."));
                if (vinculos.existsByPreparacaoIdAndDisciplinaId(preparacaoId, d.getId())) {
                    throw jaVinculado();
                }
                yield gravar(() -> vinculos.save(VinculoConteudo.deDisciplina(preparacao, d)));
            }
            case TOPICO -> {
                Topico t = topicos.findById(itemId)
                        .orElseThrow(() -> ErroNegocio.naoEncontrado("Tópico não encontrado."));
                if (vinculos.existsByPreparacaoIdAndTopicoId(preparacaoId, t.getId())) {
                    throw jaVinculado();
                }
                yield gravar(() -> vinculos.save(VinculoConteudo.deTopico(preparacao, t)));
            }
            case SUBTOPICO -> {
                Subtopico s = subtopicos.findById(itemId)
                        .orElseThrow(() -> ErroNegocio.naoEncontrado("Subtópico não encontrado."));
                if (vinculos.existsByPreparacaoIdAndSubtopicoId(preparacaoId, s.getId())) {
                    throw jaVinculado();
                }
                yield gravar(() -> vinculos.save(VinculoConteudo.deSubtopico(preparacao, s)));
            }
        };
    }

    @Transactional
    public void desvincular(Long preparacaoId, Long vinculoId) {
        VinculoConteudo vinculo = vinculos.findByIdAndPreparacaoId(vinculoId, preparacaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Vínculo não encontrado nesta preparação."));
        vinculos.delete(vinculo);
    }

    @Transactional(readOnly = true)
    public List<VinculoResposta> listar(Long preparacaoId) {
        buscarPreparacao(preparacaoId);
        return vinculos.findAllByPreparacaoIdOrderByIdAsc(preparacaoId).stream()
                .map(VinculoService::paraResposta)
                .toList();
    }

    // ---------------------------------------------------------------- auxiliares

    private Preparacao buscarPreparacao(Long id) {
        return preparacoes.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Preparação não encontrada."));
    }

    private static ErroNegocio jaVinculado() {
        return ErroNegocio.conflito("Este conteúdo já está vinculado a esta preparação.");
    }

    private VinculoConteudo gravar(Supplier<VinculoConteudo> operacao) {
        try {
            return operacao.get();
        } catch (DataIntegrityViolationException e) {
            throw jaVinculado();
        }
    }

    /** Monta o caminho completo do item, ex.: "Ecologia › Ciclos biogeoquímicos › Ciclo do carbono". */
    private static VinculoResposta paraResposta(VinculoConteudo v) {
        return switch (v.getNivel()) {
            case DISCIPLINA -> new VinculoResposta(v.getId(), v.getNivel(),
                    v.getDisciplina().getId(), v.getDisciplina().getNome(),
                    v.getDisciplina().getNome(), v.getCriadoEm());
            case TOPICO -> {
                Topico t = v.getTopico();
                String caminho = t.getDisciplina().getNome() + " › " + t.getNome();
                yield new VinculoResposta(v.getId(), v.getNivel(), t.getId(), t.getNome(),
                        caminho, v.getCriadoEm());
            }
            case SUBTOPICO -> {
                Subtopico s = v.getSubtopico();
                Topico t = s.getTopico();
                String caminho = t.getDisciplina().getNome() + " › " + t.getNome() + " › " + s.getNome();
                yield new VinculoResposta(v.getId(), v.getNivel(), s.getId(), s.getNome(),
                        caminho, v.getCriadoEm());
            }
        };
    }
}
