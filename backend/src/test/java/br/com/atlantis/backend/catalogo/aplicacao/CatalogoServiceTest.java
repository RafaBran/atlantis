package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoServiceTest {

    @Mock DisciplinaRepository disciplinas;
    @Mock TopicoRepository topicos;
    @Mock SubtopicoRepository subtopicos;

    @InjectMocks CatalogoService service;

    @Test
    void criarDisciplina_nomeDuplicadoNoCatalogo_geraConflito() {
        when(disciplinas.existsByNome("Ecologia")).thenReturn(true);

        assertCategoria(() -> service.criarDisciplina("Ecologia"), ErroNegocio.Categoria.CONFLITO);
        verify(disciplinas, never()).save(any());
    }

    @Test
    void criarDisciplina_removeEspacos() {
        when(disciplinas.existsByNome("Ecologia")).thenReturn(false);
        when(disciplinas.save(any(Disciplina.class))).thenAnswer(i -> i.getArgument(0));

        Disciplina d = service.criarDisciplina("  Ecologia ");

        assertThat(d.getNome()).isEqualTo("Ecologia");
    }

    @Test
    void criarTopico_disciplinaInexistente_geraNaoEncontrado() {
        when(disciplinas.findById(9L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarTopico(9L, "Ciclos", null), ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    @Test
    void criarTopico_nomeDuplicadoNaMesmaDisciplina_geraConflito() {
        Disciplina d = new Disciplina("Ecologia");
        when(disciplinas.findById(1L)).thenReturn(Optional.of(d));
        when(topicos.existsByDisciplinaIdAndNome(null, "Ciclos")).thenReturn(true);

        assertCategoria(() -> service.criarTopico(1L, "Ciclos", null), ErroNegocio.Categoria.CONFLITO);
    }

    @Test
    void criarTopico_descricaoVaziaViraNula() {
        Disciplina d = new Disciplina("Ecologia");
        when(disciplinas.findById(1L)).thenReturn(Optional.of(d));
        when(topicos.existsByDisciplinaIdAndNome(null, "Ciclos")).thenReturn(false);
        when(topicos.save(any(Topico.class))).thenAnswer(i -> i.getArgument(0));

        Topico t = service.criarTopico(1L, "Ciclos", "   ");

        assertThat(t.getDescricao()).isNull();
    }

    @Test
    void criarSubtopico_topicoInexistente_geraNaoEncontrado() {
        when(topicos.findById(4L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarSubtopico(4L, "Ciclo do carbono"), ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }
}
