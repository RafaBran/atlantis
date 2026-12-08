package br.com.atlantis.backend.catalogo.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.Disciplina;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.dominio.Subtopico;
import br.com.atlantis.backend.catalogo.dominio.Topico;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.DisciplinaRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.SubtopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.TopicoRepository;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.extracao.dominio.NivelItem;
import br.com.atlantis.backend.extracao.dominio.OcorrenciaEdital;
import br.com.atlantis.backend.extracao.infraestrutura.OcorrenciaEditalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Edição e exclusão do catálogo: nomes únicos, vínculos e ocorrências do edital ao excluir. */
class CatalogoEdicaoTest {

    private DisciplinaRepository disciplinas;
    private TopicoRepository topicos;
    private SubtopicoRepository subtopicos;
    private VinculoConteudoRepository vinculos;
    private OcorrenciaEditalRepository ocorrencias;
    private CatalogoService service;

    @BeforeEach
    void preparar() {
        disciplinas = mock(DisciplinaRepository.class);
        topicos = mock(TopicoRepository.class);
        subtopicos = mock(SubtopicoRepository.class);
        vinculos = mock(VinculoConteudoRepository.class);
        ocorrencias = mock(OcorrenciaEditalRepository.class);
        service = new CatalogoService(disciplinas, topicos, subtopicos, vinculos, ocorrencias);
    }

    @Test
    void renomearDisciplina_nomeJaUsadoPorOutra_recusaComConflito() {
        Disciplina d = new Disciplina("Biologia");
        when(disciplinas.findById(1L)).thenReturn(Optional.of(d));
        when(disciplinas.existsByNome("Química")).thenReturn(true);

        assertThatThrownBy(() -> service.renomearDisciplina(1L, "Química"))
                .isInstanceOf(ErroNegocio.class);
    }

    @Test
    void excluirTopico_removeVinculosSubtopicosEDesligaOcorrencias() {
        Topico topico = new Topico(new Disciplina("Biologia"), "Conservação", null);
        ReflectionTestUtils.setField(topico, "id", 10L);
        Subtopico sub = new Subtopico(topico, "In situ");
        ReflectionTestUtils.setField(sub, "id", 11L);
        when(topicos.existsById(10L)).thenReturn(true);
        when(subtopicos.findAllByTopicoId(10L)).thenReturn(List.of(sub));
        VinculoConteudo vinculo = mock(VinculoConteudo.class);
        when(vinculos.findAllByTopicoIdIn(anyCollection())).thenReturn(List.of(vinculo));
        OcorrenciaEdital ocorrencia = mock(OcorrenciaEdital.class);
        when(ocorrencias.findAllByItemCatalogoNivelAndItemCatalogoIdIn(eq(NivelItem.TOPICO), anyCollection()))
                .thenReturn(List.of(ocorrencia));

        service.excluir(NivelConteudo.TOPICO, 10L);

        verify(vinculos).deleteAll(List.of(vinculo));
        verify(ocorrencia).desresolver();
        verify(ocorrencias).saveAll(List.of(ocorrencia));
    }

    @Test
    void excluirItemInexistente_retornaNaoEncontrado() {
        when(subtopicos.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.excluir(NivelConteudo.SUBTOPICO, 99L))
                .isInstanceOf(ErroNegocio.class);
    }
}
