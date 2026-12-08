package br.com.atlantis.backend.painel.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.ContagemConteudos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PainelServiceTest {

    @Test
    void contar_separaPorNivelETotal() {
        Disciplina d = new Disciplina("Ecologia");
        var preparacao = new br.com.atlantis.backend.cadastro.dominio.Preparacao(null, null);
        List<VinculoConteudo> vinculos = List.of(
                VinculoConteudo.deDisciplina(preparacao, d),
                VinculoConteudo.deDisciplina(preparacao, new Disciplina("Português")),
                VinculoConteudo.deSubtopico(preparacao, null));

        ContagemConteudos c = PainelService.contar(vinculos);

        assertThat(c.disciplinas()).isEqualTo(2);
        assertThat(c.topicos()).isZero();
        assertThat(c.subtopicos()).isEqualTo(1);
        assertThat(c.total()).isEqualTo(3);
    }

    @Test
    void contar_semVinculos_zeraTudo() {
        ContagemConteudos c = PainelService.contar(List.of());

        assertThat(c.total()).isZero();
    }

    @Test
    void proximasAcoes_semConteudo_pedeVinculo() {
        assertThat(PainelService.proximasAcoes(new ContagemConteudos(0, 0, 0, 0)))
                .singleElement()
                .asString()
                .contains("Vincule conteúdos");
    }

    @Test
    void proximasAcoes_comConteudo_pedeRevisao() {
        assertThat(PainelService.proximasAcoes(new ContagemConteudos(1, 0, 0, 1)))
                .singleElement()
                .asString()
                .contains("Revise");
    }

    @Test
    void situacao_preEdital_semEdital_informaNaoAnexado() {
        assertThat(PainelService.situacao(br.com.atlantis.backend.cadastro.dominio.Modalidade.PRE_EDITAL, false))
                .contains("edital ainda não anexado");
    }

    @Test
    void situacao_preEdital_comEdital_informaAnexado() {
        assertThat(PainelService.situacao(br.com.atlantis.backend.cadastro.dominio.Modalidade.PRE_EDITAL, true))
                .isEqualTo("Pré-edital (edital anexado)");
    }

    @Test
    void contar_nivelNaoUsadoNaoQuebra() {
        assertThat(PainelService.contar(List.of()).subtopicos()).isZero();
        assertThat(NivelConteudo.values()).hasSize(3);
    }
}
