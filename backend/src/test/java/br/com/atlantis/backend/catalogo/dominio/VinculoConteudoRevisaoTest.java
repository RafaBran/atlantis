package br.com.atlantis.backend.catalogo.dominio;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class VinculoConteudoRevisaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 7);

    private static VinculoConteudo estudado() {
        VinculoConteudo v = VinculoConteudo.deDisciplina(null, null);
        v.marcarEstudado(true, HOJE);
        return v;
    }

    @Test
    void primeiroEstudo_agendaRevisaoParaODiaSeguinte() {
        VinculoConteudo v = estudado();

        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(1));
        assertThat(v.getEtapaRevisao()).isZero();
    }

    @Test
    void marcarDeNovoComoEstudado_naoReiniciaAAgenda() {
        VinculoConteudo v = estudado();
        v.registrarRevisao(DificuldadeRevisao.MEDIO, HOJE.plusDays(1));

        v.marcarEstudado(true, HOJE.plusDays(3));

        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(8));
    }

    @Test
    void desmarcar_limpaAAgenda() {
        VinculoConteudo v = estudado();

        v.marcarEstudado(false, HOJE);

        assertThat(v.getEstudadoEm()).isNull();
        assertThat(v.getProximaRevisao()).isNull();
    }

    @Test
    void facil_pulaDuasEtapas() {
        VinculoConteudo v = estudado();

        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);

        assertThat(v.getEtapaRevisao()).isEqualTo(2);
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(15));
    }

    @Test
    void medio_avancaUmaEtapa() {
        VinculoConteudo v = estudado();

        v.registrarRevisao(DificuldadeRevisao.MEDIO, HOJE);

        assertThat(v.getEtapaRevisao()).isEqualTo(1);
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(7));
    }

    @Test
    void dificil_voltaUmaEtapa_semPassarDeZero() {
        VinculoConteudo v = estudado();
        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);

        v.registrarRevisao(DificuldadeRevisao.DIFICIL, HOJE);
        assertThat(v.getEtapaRevisao()).isEqualTo(1);
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(7));

        v.registrarRevisao(DificuldadeRevisao.DIFICIL, HOJE);
        v.registrarRevisao(DificuldadeRevisao.DIFICIL, HOJE);
        assertThat(v.getEtapaRevisao()).isZero();
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(1));
    }

    @Test
    void intervaloNaoPassaDeTrintaDias() {
        VinculoConteudo v = estudado();

        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);
        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);
        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);

        assertThat(v.getEtapaRevisao()).isEqualTo(3);
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(30));
    }

    @Test
    void anteciparRevisao_nuncaAdiaAData() {
        VinculoConteudo v = estudado();
        v.registrarRevisao(DificuldadeRevisao.FACIL, HOJE);

        v.anteciparRevisao(HOJE.plusDays(1));
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(1));

        v.anteciparRevisao(HOJE.plusDays(10));
        assertThat(v.getProximaRevisao()).isEqualTo(HOJE.plusDays(1));
    }
}
