package br.com.atlantis.backend.edital.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.dominio.EditalResumo;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import br.com.atlantis.backend.edital.infraestrutura.EditalVersaoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EditalServiceTest {

    @Mock PreparacaoRepository preparacoes;
    @Mock EditalVersaoRepository editais;

    @InjectMocks EditalService service;

    private static final byte[] PDF = "%PDF-1.4\n%conteudo de teste\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void enviar_arquivoVazio_geraInvalido() {
        assertCategoria(() -> service.enviar(1L, "edital.pdf", new byte[0]), ErroNegocio.Categoria.INVALIDO);
        verify(editais, never()).save(any());
    }

    @Test
    void enviar_quePaseCabecalhoDePdf_geraInvalido() {
        byte[] texto = "isto e um texto, nao um pdf".getBytes(StandardCharsets.US_ASCII);

        assertCategoria(() -> service.enviar(1L, "edital.pdf", texto), ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void enviar_acimaDe50Mb_geraInvalido() {
        byte[] grande = new byte[(int) EditalService.TAMANHO_MAXIMO_BYTES + 1];
        System.arraycopy(PDF, 0, grande, 0, PDF.length);

        assertCategoria(() -> service.enviar(1L, "edital.pdf", grande), ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void enviar_preparacaoInexistente_geraNaoEncontrado() {
        when(preparacoes.findById(7L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.enviar(7L, "edital.pdf", PDF), ErroNegocio.Categoria.NAO_ENCONTRADO);
        verify(editais, never()).save(any());
    }

    @Test
    void enviar_primeiroEnvio_criaVersao1() {
        when(preparacoes.findById(1L)).thenReturn(Optional.of(new Preparacao(null, null)));
        when(editais.findTopByPreparacaoIdOrderByNumeroDesc(1L)).thenReturn(Optional.empty());
        when(editais.save(any(EditalVersao.class))).thenAnswer(i -> i.getArgument(0));

        EditalResumo r = service.enviar(1L, "edital.pdf", PDF);

        assertThat(r.numero()).isEqualTo(1);
        assertThat(r.tamanhoBytes()).isEqualTo(PDF.length);
        assertThat(r.sha256()).hasSize(64);
    }

    @Test
    void enviar_mesmoArquivoDaVersaoAtual_geraConflito() {
        when(preparacoes.findById(1L)).thenReturn(Optional.of(new Preparacao(null, null)));
        String sha = EditalService.sha256(PDF);
        EditalVersao atual = new EditalVersao(new Preparacao(null, null), 2, "edital.pdf", PDF, sha);
        when(editais.findTopByPreparacaoIdOrderByNumeroDesc(1L)).thenReturn(Optional.of(atual));

        assertCategoria(() -> service.enviar(1L, "outro.pdf", PDF), ErroNegocio.Categoria.CONFLITO);
        verify(editais, never()).save(any());
    }

    @Test
    void enviar_depoisDaVersao2_criaVersao3() {
        when(preparacoes.findById(1L)).thenReturn(Optional.of(new Preparacao(null, null)));
        byte[] antigo = "%PDF-1.7 outro".getBytes(StandardCharsets.US_ASCII);
        EditalVersao atual = new EditalVersao(new Preparacao(null, null), 2, "antigo.pdf", antigo,
                EditalService.sha256(antigo));
        when(editais.findTopByPreparacaoIdOrderByNumeroDesc(1L)).thenReturn(Optional.of(atual));
        when(editais.save(any(EditalVersao.class))).thenAnswer(i -> i.getArgument(0));

        EditalResumo r = service.enviar(1L, "novo.pdf", PDF);

        assertThat(r.numero()).isEqualTo(3);
    }

    @Test
    void normalizarNome_removeCaminho() {
        assertThat(EditalService.normalizarNome("C:\\Users\\rafa\\Downloads\\edital.pdf")).isEqualTo("edital.pdf");
        assertThat(EditalService.normalizarNome("   ")).isEqualTo("edital.pdf");
        assertThat(EditalService.normalizarNome(null)).isEqualTo("edital.pdf");
    }

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }
}
