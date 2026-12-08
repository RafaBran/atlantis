package br.com.atlantis.backend.estudo.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.estudo.dominio.RascunhoEstudo;
import br.com.atlantis.backend.estudo.dominio.SituacaoRascunho;
import br.com.atlantis.backend.estudo.infraestrutura.MaterialEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.NotaEstudoRepository;
import br.com.atlantis.backend.estudo.infraestrutura.RascunhoEstudoRepository;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstudoServiceTest {

    @Mock VinculoConteudoRepository vinculos;
    @Mock NotaEstudoRepository notas;
    @Mock MaterialEstudoRepository materiais;
    @Mock RascunhoEstudoRepository rascunhos;
    @Mock OcorrenciaEditalRepository ocorrencias;
    @Mock ProvedorIa provedor;

    @InjectMocks EstudoService service;

    private VinculoConteudo vinculo() {
        return VinculoConteudo.deDisciplina(new Preparacao(null, null), new Disciplina("Ecologia"));
    }

    @Test
    void adicionarMaterial_urlSemProtocolo_geraInvalido() {
        when(vinculos.findById(1L)).thenReturn(Optional.of(vinculo()));

        assertCategoria(() -> service.adicionarMaterial(1L, "Aula", "www.exemplo.com", null),
                ErroNegocio.Categoria.INVALIDO);
        verify(materiais, never()).save(any());
    }

    @Test
    void adicionarMaterial_tituloVazio_geraInvalido() {
        when(vinculos.findById(1L)).thenReturn(Optional.of(vinculo()));

        assertCategoria(() -> service.adicionarMaterial(1L, "   ", "https://exemplo.com", null),
                ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void decidirRascunho_jaDecidido_geraConflito() {
        when(vinculos.findById(1L)).thenReturn(Optional.of(vinculo()));
        RascunhoEstudo ja = new RascunhoEstudo(vinculo(), "texto", "modelo");
        ja.descartar();
        when(rascunhos.findByIdAndVinculoId(2L, 1L)).thenReturn(Optional.of(ja));

        assertCategoria(() -> service.decidirRascunho(1L, 2L, true), ErroNegocio.Categoria.CONFLITO);
        assertThat(ja.getSituacao()).isEqualTo(SituacaoRascunho.DESCARTADO);
    }

    @Test
    void salvarNota_textoGrandeDemais_geraInvalido() {
        when(vinculos.findById(1L)).thenReturn(Optional.of(vinculo()));
        String grande = "x".repeat(EstudoService.MAX_TEXTO + 1);

        assertCategoria(() -> service.salvarNota(1L, grande), ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void vinculoInexistente_geraNaoEncontrado() {
        when(vinculos.findById(9L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.detalhe(9L), ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }
}
