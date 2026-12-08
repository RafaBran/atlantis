package br.com.atlantis.backend.comparacao.aplicacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ComparacaoServiceTest {

    @Test
    void chave_ignoraAcentosCaixaEPontuacao() {
        assertThat(ComparacaoService.chave("Língua  Portuguesa")).isEqualTo("lingua portuguesa");
        assertThat(ComparacaoService.chave("LÍNGUA PORTUGUESA.")).isEqualTo("lingua portuguesa");
        assertThat(ComparacaoService.chave("  Ciclos biogeoquímicos ")).isEqualTo("ciclos biogeoquimicos");
    }

    @Test
    void chave_nomesDiferentesGeramChavesDiferentes() {
        assertThat(ComparacaoService.chave("Ecologia"))
                .isNotEqualTo(ComparacaoService.chave("Ecologia Geral"));
    }

    @Test
    void chave_nuloViraVazio() {
        assertThat(ComparacaoService.chave(null)).isEmpty();
    }
}
