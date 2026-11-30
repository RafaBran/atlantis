package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VinculoServiceTest {

    @Mock PreparacaoRepository preparacoes;
    @Mock DisciplinaRepository disciplinas;
    @Mock TopicoRepository topicos;
    @Mock SubtopicoRepository subtopicos;
    @Mock VinculoConteudoRepository vinculos;

    @InjectMocks VinculoService service;

    @Test
    void vincular_preparacaoInexistente_geraNaoEncontrado() {
        when(preparacoes.findById(7L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.vincular(7L, NivelConteudo.DISCIPLINA, 1L),
                ErroNegocio.Categoria.NAO_ENCONTRADO);
        verify(vinculos, never()).save(any());
    }

    @Test
    void vincular_nivelNulo_geraInvalidoSemConsultarBanco() {
        assertCategoria(() -> service.vincular(7L, null, 1L), ErroNegocio.Categoria.INVALIDO);
        verify(preparacoes, never()).findById(anyLong());
    }

    @Test
    void vincular_itemNulo_geraInvalido() {
        assertCategoria(() -> service.vincular(7L, NivelConteudo.TOPICO, null), ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void vincular_mesmoItemDuasVezes_geraConflito() {
        when(preparacoes.findById(7L)).thenReturn(Optional.of(new Preparacao(null, null)));
        when(disciplinas.findById(1L)).thenReturn(Optional.of(new Disciplina("Ecologia")));
        when(vinculos.existsByPreparacaoIdAndDisciplinaId(7L, null)).thenReturn(true);

        assertCategoria(() -> service.vincular(7L, NivelConteudo.DISCIPLINA, 1L), ErroNegocio.Categoria.CONFLITO);
        verify(vinculos, never()).save(any());
    }

    @Test
    void vincular_itemDoCatalogoInexistente_geraNaoEncontrado() {
        when(preparacoes.findById(7L)).thenReturn(Optional.of(new Preparacao(null, null)));
        when(subtopicos.findById(3L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.vincular(7L, NivelConteudo.SUBTOPICO, 3L),
                ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }
}
