package br.com.atlantis.backend.cadastro.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Cargo;
import br.com.atlantis.backend.cadastro.dominio.Concurso;
import br.com.atlantis.backend.cadastro.dominio.Modalidade;
import br.com.atlantis.backend.cadastro.dominio.Orgao;
import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.BancaRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.CargoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.ConcursoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.OrgaoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CadastroServiceTest {

    @Mock OrgaoRepository orgaos;
    @Mock BancaRepository bancas;
    @Mock ConcursoRepository concursos;
    @Mock CargoRepository cargos;
    @Mock PreparacaoRepository preparacoes;

    @InjectMocks CadastroService service;

    // ------------------------------------------------------------ órgão

    @Test
    void criarOrgao_removeEspacosDasPontas() {
        when(orgaos.existsByNome("SANEAGO")).thenReturn(false);
        when(orgaos.save(any(Orgao.class))).thenAnswer(i -> i.getArgument(0));

        Orgao salvo = service.criarOrgao("  SANEAGO  ");

        assertThat(salvo.getNome()).isEqualTo("SANEAGO");
    }

    @Test
    void criarOrgao_nomeDuplicado_geraConflitoSemGravar() {
        when(orgaos.existsByNome("SANEAGO")).thenReturn(true);

        assertCategoria(() -> service.criarOrgao("SANEAGO"), ErroNegocio.Categoria.CONFLITO);
        verify(orgaos, never()).save(any());
    }

    @Test
    void criarOrgao_nomeVazio_geraInvalido() {
        assertCategoria(() -> service.criarOrgao("   "), ErroNegocio.Categoria.INVALIDO);
        assertCategoria(() -> service.criarOrgao(null), ErroNegocio.Categoria.INVALIDO);
        verify(orgaos, never()).save(any());
    }

    @Test
    void criarOrgao_nomeMaiorQueLimite_geraInvalido() {
        String longo = "x".repeat(CadastroService.TAMANHO_MAXIMO_NOME + 1);

        assertCategoria(() -> service.criarOrgao(longo), ErroNegocio.Categoria.INVALIDO);
    }

    @Test
    void criarOrgao_corridaNoBanco_viraConflito() {
        when(orgaos.existsByNome("SANEAGO")).thenReturn(false);
        when(orgaos.save(any(Orgao.class))).thenThrow(new DataIntegrityViolationException("uk_orgao_nome"));

        assertCategoria(() -> service.criarOrgao("SANEAGO"), ErroNegocio.Categoria.CONFLITO);
    }

    // ------------------------------------------------------------ concurso

    @Test
    void criarConcurso_orgaoInexistente_geraNaoEncontrado() {
        when(orgaos.findById(99L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarConcurso(99L, null, "Concurso X"),
                ErroNegocio.Categoria.NAO_ENCONTRADO);
        verify(concursos, never()).save(any());
    }

    @Test
    void criarConcurso_semBanca_eAceito() {
        Orgao orgao = orgaoComId(1L);
        when(orgaos.findById(1L)).thenReturn(Optional.of(orgao));
        when(concursos.existsByOrgaoIdAndNome(1L, "Concurso X")).thenReturn(false);
        when(concursos.save(any(Concurso.class))).thenAnswer(i -> i.getArgument(0));

        Concurso salvo = service.criarConcurso(1L, null, "Concurso X");

        assertThat(salvo.getBanca()).isNull();
        assertThat(salvo.getOrgao()).isSameAs(orgao);
    }

    @Test
    void criarConcurso_bancaInformadaInexistente_geraNaoEncontrado() {
        when(orgaos.findById(1L)).thenReturn(Optional.of(orgaoComId(1L)));
        when(bancas.findById(7L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarConcurso(1L, 7L, "Concurso X"),
                ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    @Test
    void criarConcurso_nomeDuplicadoNoMesmoOrgao_geraConflito() {
        when(orgaos.findById(1L)).thenReturn(Optional.of(orgaoComId(1L)));
        when(concursos.existsByOrgaoIdAndNome(1L, "Concurso X")).thenReturn(true);

        assertCategoria(() -> service.criarConcurso(1L, null, "Concurso X"),
                ErroNegocio.Categoria.CONFLITO);
        verify(concursos, never()).save(any());
    }

    // ------------------------------------------------------------ cargo

    @Test
    void criarCargo_nomeDuplicadoNoMesmoConcurso_geraConflito() {
        when(concursos.findById(5L)).thenReturn(Optional.of(concursoComId(5L)));
        when(cargos.existsByConcursoIdAndNome(5L, "Biólogo")).thenReturn(true);

        assertCategoria(() -> service.criarCargo(5L, "Biólogo"), ErroNegocio.Categoria.CONFLITO);
        verify(cargos, never()).save(any());
    }

    @Test
    void criarCargo_concursoInexistente_geraNaoEncontrado() {
        when(concursos.findById(5L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarCargo(5L, "Biólogo"), ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    // ------------------------------------------------------------ preparação

    @Test
    void criarPreparacao_cargoJaTemPreparacao_geraConflito() {
        when(cargos.findById(3L)).thenReturn(Optional.of(cargoComId(3L)));
        when(preparacoes.existsByCargoId(3L)).thenReturn(true);

        assertCategoria(() -> service.criarPreparacao(3L, Modalidade.PRE_EDITAL),
                ErroNegocio.Categoria.CONFLITO);
        verify(preparacoes, never()).save(any());
    }

    @Test
    void criarPreparacao_modalidadeNula_geraInvalidoSemConsultarBanco() {
        assertCategoria(() -> service.criarPreparacao(3L, null), ErroNegocio.Categoria.INVALIDO);
        verify(cargos, never()).findById(anyLong());
    }

    @Test
    void criarPreparacao_cargoInexistente_geraNaoEncontrado() {
        when(cargos.findById(3L)).thenReturn(Optional.empty());

        assertCategoria(() -> service.criarPreparacao(3L, Modalidade.PRE_EDITAL),
                ErroNegocio.Categoria.NAO_ENCONTRADO);
    }

    @Test
    void criarPreparacao_valida_gravaPreEdital() {
        when(cargos.findById(3L)).thenReturn(Optional.of(cargoComId(3L)));
        when(preparacoes.existsByCargoId(3L)).thenReturn(false);
        when(preparacoes.save(any(Preparacao.class))).thenAnswer(i -> i.getArgument(0));

        Preparacao salva = service.criarPreparacao(3L, Modalidade.PRE_EDITAL);

        assertThat(salva.getModalidade()).isEqualTo(Modalidade.PRE_EDITAL);
    }

    // ------------------------------------------------------------ auxiliares

    private static void assertCategoria(Runnable acao, ErroNegocio.Categoria esperada) {
        assertThatThrownBy(acao::run)
                .isInstanceOfSatisfying(ErroNegocio.class,
                        e -> assertThat(e.getCategoria()).isEqualTo(esperada));
    }

    private static Orgao orgaoComId(Long id) {
        Orgao o = new Orgao("Órgão de teste");
        setId(o, id);
        return o;
    }

    private static Concurso concursoComId(Long id) {
        Concurso c = new Concurso(orgaoComId(1L), null, "Concurso de teste");
        setId(c, id);
        return c;
    }

    private static Cargo cargoComId(Long id) {
        Cargo c = new Cargo(concursoComId(1L), "Cargo de teste");
        setId(c, id);
        return c;
    }

    private static void setId(Object entidade, Long id) {
        try {
            var campo = entidade.getClass().getDeclaredField("id");
            campo.setAccessible(true);
            campo.set(entidade, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
