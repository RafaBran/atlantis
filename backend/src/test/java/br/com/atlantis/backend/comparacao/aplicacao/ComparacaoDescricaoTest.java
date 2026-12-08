package br.com.atlantis.backend.comparacao.aplicacao;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ComparacaoDescricaoTest {

    @Test
    void removeNumeracaoEmeNomeRepetidoNoInicio() {
        String texto = "4. Conceitos básicos sobre computador e seus componentes: Definição dos componentes de hardware.";
        assertThat(ComparacaoService.limparDescricao(texto, "Conceitos básicos sobre computador e seus componentes"))
                .isEqualTo("Definição dos componentes de hardware.");
    }

    @Test
    void comparaNomeSemDistinguirMaiusculas() {
        assertThat(ComparacaoService.limparDescricao("3) CONCEITOS BÁSICOS: texto", "conceitos básicos"))
                .isEqualTo("texto");
    }

    @Test
    void mantemTextoQueNaoComecaComONome() {
        assertThat(ComparacaoService.limparDescricao("Legislação aplicada.", "Conceitos básicos"))
                .isEqualTo("Legislação aplicada.");
    }

    @Test
    void textoVazioViraNulo() {
        assertThat(ComparacaoService.limparDescricao("  ", "Nome")).isNull();
        assertThat(ComparacaoService.limparDescricao("1. Nome", "Nome")).isNull();
    }
}
