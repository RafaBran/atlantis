package br.com.atlantis.backend.extracao.aplicacao;

import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.edital.dominio.EditalVersao;
import br.com.atlantis.backend.edital.infraestrutura.EditalVersaoRepository;
import br.com.atlantis.backend.extracao.dominio.ExtracaoEdital;
import br.com.atlantis.backend.extracao.dominio.ItemExtraido;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.StatusExtracao;
import br.com.atlantis.backend.extracao.infraestrutura.CargoEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.ExtracaoEditalRepository;
import br.com.atlantis.backend.extracao.infraestrutura.ItemExtraidoRepository;
import br.com.atlantis.backend.extracao.infraestrutura.LeitorPdf;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import br.com.atlantis.backend.ia.dominio.ProvedorIa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Revisão dos itens da extração: criar subtópicos a partir de um tópico e mesclar com o irmão anterior. */
class RevisaoItensTest {

    private static final long EXTRACAO = 1L;

    private ExtracaoEditalRepository extracoes;
    private ItemExtraidoRepository itens;
    private ExtracaoService service;
    private ExtracaoEdital extracao;
    private List<ItemExtraido> todos;

    @BeforeEach
    void preparar() {
        extracoes = mock(ExtracaoEditalRepository.class);
        itens = mock(ItemExtraidoRepository.class);
        extracao = mock(ExtracaoEdital.class);
        when(extracao.getStatus()).thenReturn(StatusExtracao.PROPOSTA);
        when(extracao.getEditalVersao()).thenReturn(mock(EditalVersao.class));
        when(extracoes.findById(EXTRACAO)).thenReturn(Optional.of(extracao));
        when(itens.save(any(ItemExtraido.class))).thenAnswer(i -> {
            ItemExtraido salvo = i.getArgument(0);
            if (salvo.getId() == null) {
                ReflectionTestUtils.setField(salvo, "id", 900L + todos.size());
                todos.add(salvo);
            }
            return salvo;
        });
        todos = new ArrayList<>();
        when(itens.findAllByExtracaoIdOrderByOrdemAsc(EXTRACAO)).thenAnswer(i -> new ArrayList<>(todos));
        service = new ExtracaoService(
                mock(EditalVersaoRepository.class), mock(PreparacaoRepository.class), extracoes, itens,
                mock(OcorrenciaEditalRepository.class), mock(LeitorPdf.class), mock(ProvedorIa.class),
                new ObjectMapper(), mock(CargoEditalRepository.class));
    }

    private ItemExtraido item(long id, NivelItem nivel, ItemExtraido pai, String nome, String texto, int ordem) {
        ItemExtraido i = new ItemExtraido(extracao, pai, nivel, nome, texto, 3, null, null, ordem);
        ReflectionTestUtils.setField(i, "id", id);
        todos.add(i);
        when(itens.findByIdAndExtracaoId(id, EXTRACAO)).thenReturn(Optional.of(i));
        return i;
    }

    @Test
    void criarSubtopicos_acrescentaDepoisDosFilhosExistentes() {
        ItemExtraido disciplina = item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        ItemExtraido topico = item(2L, NivelItem.TOPICO, disciplina, "Conservação", "texto", 1);
        item(3L, NivelItem.SUBTOPICO, topico, "Já existente", null, 5);

        service.criarSubtopicos(EXTRACAO, 2L, List.of("  Conservação in situ  ", "", "Legislação"));

        List<ItemExtraido> filhos = todos.stream().filter(i -> i.getPai() == topico).toList();
        assertThat(filhos).extracting(ItemExtraido::getNome)
                .containsExactly("Já existente", "Conservação in situ", "Legislação");
        assertThat(filhos).extracting(ItemExtraido::getOrdem).containsExactly(5, 6, 7);
        assertThat(filhos.get(1).getNivel()).isEqualTo(NivelItem.SUBTOPICO);
    }

    @Test
    void criarSubtopicos_somenteAPartirDeTopico() {
        ItemExtraido disciplina = item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        assertThatThrownBy(() -> service.criarSubtopicos(EXTRACAO, 1L, List.of("x")))
                .isInstanceOf(ErroNegocio.class);
        verify(itens, org.mockito.Mockito.never()).save(any());
        assertThat(disciplina.getNome()).isEqualTo("Biologia");
    }

    @Test
    void criarSubtopicos_semNomesValidos_recusa() {
        ItemExtraido disciplina = item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        item(2L, NivelItem.TOPICO, disciplina, "Conservação", null, 1);
        assertThatThrownBy(() -> service.criarSubtopicos(EXTRACAO, 2L, List.of(" ", "")))
                .isInstanceOf(ErroNegocio.class);
    }

    @Test
    void mesclarComAnterior_levaTextoEFilhosParaOIrmaoAnterior() {
        ItemExtraido disciplina = item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        ItemExtraido anterior = item(2L, NivelItem.TOPICO, disciplina, "Ecologia", "texto A", 1);
        ItemExtraido mesclado = item(3L, NivelItem.TOPICO, disciplina, "Fauna", "texto B", 2);
        ItemExtraido filho = item(4L, NivelItem.SUBTOPICO, mesclado, "Espécies", "sub", 3);

        service.mesclarComAnterior(EXTRACAO, 3L);

        assertThat(anterior.getTextoOriginal()).isEqualTo("texto A\nFauna\ntexto B");
        assertThat(filho.getPai()).isSameAs(anterior);
        assertThat(filho.getOrdem()).isZero();
        verify(itens).delete(mesclado);
    }

    @Test
    void mesclarComAnterior_primeiroIrmao_recusa() {
        ItemExtraido disciplina = item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        item(2L, NivelItem.TOPICO, disciplina, "Primeiro", null, 1);
        assertThatThrownBy(() -> service.mesclarComAnterior(EXTRACAO, 2L))
                .isInstanceOf(ErroNegocio.class);
    }

    @Test
    void mesclarComAnterior_disciplina_recusa() {
        item(1L, NivelItem.DISCIPLINA, null, "Biologia", null, 0);
        item(2L, NivelItem.DISCIPLINA, null, "Química", null, 1);
        assertThatThrownBy(() -> service.mesclarComAnterior(EXTRACAO, 2L))
                .isInstanceOf(ErroNegocio.class);
    }
}
