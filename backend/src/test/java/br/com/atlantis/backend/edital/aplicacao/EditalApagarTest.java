package br.com.atlantis.backend.edital.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import br.com.atlantis.backend.edital.infraestrutura.EditalVersaoRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EditalApagarTest {

    private final PreparacaoRepository preparacoes = mock(PreparacaoRepository.class);
    private final EditalVersaoRepository editais = mock(EditalVersaoRepository.class);
    private final EditalService service = new EditalService(preparacoes, editais);
    private final EditalVersao versao = mock(EditalVersao.class);

    private void existeVersao(long contagemAprovadas) {
        when(preparacoes.findById(anyLong())).thenReturn(Optional.of(mock(Preparacao.class)));
        when(editais.findByPreparacaoIdAndNumero(anyLong(), any())).thenReturn(Optional.of(versao));
        when(versao.getId()).thenReturn(10L);
        when(editais.contarExtracoesAprovadas(10L)).thenReturn(contagemAprovadas);
    }

    @Test
    void versaoSemEstruturaAprovada_eApagada() {
        existeVersao(0);

        service.apagarVersao(1L, 2);

        verify(editais).delete(versao);
    }

    @Test
    void versaoComEstruturaAprovada_naoEApagada() {
        existeVersao(1);

        assertThatThrownBy(() -> service.apagarVersao(1L, 2))
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(ErroNegocio.Categoria.CONFLITO));
        verify(editais, never()).delete(any(EditalVersao.class));
    }

    @Test
    void versaoInexistente_retornaNaoEncontrado() {
        when(preparacoes.findById(anyLong())).thenReturn(Optional.of(mock(Preparacao.class)));
        when(editais.findByPreparacaoIdAndNumero(anyLong(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.apagarVersao(1L, 9))
                .isInstanceOf(ErroNegocio.class);
        verify(editais, never()).delete(any(EditalVersao.class));
    }
}
