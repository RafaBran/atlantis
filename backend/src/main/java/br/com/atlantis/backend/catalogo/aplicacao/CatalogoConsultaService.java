package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.DisciplinaArvore;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.ItemResposta;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.TopicoArvore;
import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Leituras do catálogo. Mapeamentos rodam dentro da transação (relações LAZY). */
@Service
@Transactional(readOnly = true)
public class CatalogoConsultaService {

    private final DisciplinaRepository disciplinas;
    private final TopicoRepository topicos;
    private final SubtopicoRepository subtopicos;

    public CatalogoConsultaService(DisciplinaRepository disciplinas,
                                   TopicoRepository topicos,
                                   SubtopicoRepository subtopicos) {
        this.disciplinas = disciplinas;
        this.topicos = topicos;
        this.subtopicos = subtopicos;
    }

    /** Catálogo completo, em árvore: disciplina → tópicos → subtópicos. */
    public List<DisciplinaArvore> listarArvore() {
        return disciplinas.findAll(Sort.by("nome")).stream()
                .map(this::paraArvore)
                .toList();
    }

    private DisciplinaArvore paraArvore(Disciplina d) {
        List<TopicoArvore> topicosDaDisciplina = topicos.findAllByDisciplinaId(d.getId()).stream()
                .sorted((a, b) -> a.getNome().compareToIgnoreCase(b.getNome()))
                .map(this::paraTopicoArvore)
                .toList();
        return new DisciplinaArvore(d.getId(), d.getNome(), topicosDaDisciplina);
    }

    private TopicoArvore paraTopicoArvore(Topico t) {
        List<ItemResposta> subs = subtopicos.findAllByTopicoId(t.getId()).stream()
                .sorted((a, b) -> a.getNome().compareToIgnoreCase(b.getNome()))
                .map(CatalogoConsultaService::paraItem)
                .toList();
        return new TopicoArvore(t.getId(), t.getNome(), t.getDescricao(), subs);
    }

    private static ItemResposta paraItem(Subtopico s) {
        return new ItemResposta(s.getId(), s.getNome());
    }
}
