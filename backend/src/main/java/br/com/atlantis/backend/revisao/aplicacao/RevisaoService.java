package br.com.atlantis.backend.revisao.aplicacao;

import br.com.atlantis.backend.catalogo.dominio.DificuldadeRevisao;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.revisao.aplicacao.RevisaoRespostas.ItemRevisao;
import br.com.atlantis.backend.revisao.aplicacao.RevisaoRespostas.ResultadoRevisao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/** Revisões espaçadas: lista o que está devido e registra cada revisão feita. */
@Service
public class RevisaoService {

    private final VinculoConteudoRepository vinculos;

    public RevisaoService(VinculoConteudoRepository vinculos) {
        this.vinculos = vinculos;
    }

    /** Itens com revisão devida até a data (inclusive), do mais atrasado para o mais recente. */
    @Transactional(readOnly = true)
    public List<ItemRevisao> devidasAte(LocalDate data) {
        LocalDate hoje = LocalDate.now();
        return vinculos.findAllByProximaRevisaoLessThanEqualOrderByProximaRevisaoAsc(data).stream()
                .map(v -> new ItemRevisao(
                        v.getId(),
                        v.getPreparacao().getId(),
                        v.getPreparacao().getCargo().getNome(),
                        v.nome(),
                        v.caminho(),
                        v.getProximaRevisao(),
                        v.getProximaRevisao().isBefore(hoje)))
                .toList();
    }

    @Transactional
    public ResultadoRevisao registrar(Long vinculoId, DificuldadeRevisao dificuldade) {
        VinculoConteudo v = vinculos.findById(vinculoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Item vinculado não encontrado."));
        if (v.getEstudadoEm() == null) {
            throw ErroNegocio.conflito("Marque o item como estudado antes de registrar revisões.");
        }
        if (dificuldade == null) {
            throw ErroNegocio.invalido("Informe a dificuldade: fácil, médio ou difícil.");
        }
        v.registrarRevisao(dificuldade, LocalDate.now());
        return new ResultadoRevisao(v.getId(), v.getProximaRevisao());
    }
}
