package br.com.atlantis.backend.painel.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Cargo;
import br.com.atlantis.backend.cadastro.dominio.Modalidade;
import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.CargoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;
import br.com.atlantis.backend.catalogo.dominio.VinculoConteudo;
import br.com.atlantis.backend.catalogo.infraestrutura.VinculoConteudoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.CargoPainel;
import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.ContagemConteudos;
import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.PainelResposta;
import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.PreparacaoResumo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Monta a tela operacional de uma preparação: situação, conteúdos, cargos do concurso
 * e próximas ações. Não grava nada.
 */
@Service
@Transactional(readOnly = true)
public class PainelService {

    private final PreparacaoRepository preparacoes;
    private final CargoRepository cargos;
    private final VinculoConteudoRepository vinculos;

    public PainelService(PreparacaoRepository preparacoes,
                         CargoRepository cargos,
                         VinculoConteudoRepository vinculos) {
        this.preparacoes = preparacoes;
        this.cargos = cargos;
        this.vinculos = vinculos;
    }

    public PainelResposta montar(Long preparacaoId) {
        Preparacao p = preparacoes.findById(preparacaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Preparação não encontrada."));

        Cargo cargoAtual = p.getCargo();
        var concurso = cargoAtual.getConcurso();

        PreparacaoResumo resumo = new PreparacaoResumo(
                p.getId(),
                cargoAtual.getId(), cargoAtual.getNome(),
                concurso.getId(), concurso.getNome(),
                concurso.getOrgao().getId(), concurso.getOrgao().getNome(),
                p.getModalidade(),
                p.getCriadaEm());

        ContagemConteudos conteudos = contar(vinculos.findAllByPreparacaoIdOrderByIdAsc(preparacaoId));

        return new PainelResposta(
                resumo,
                situacao(p.getModalidade()),
                conteudos,
                cargosDoConcurso(concurso.getId(), cargoAtual.getId()),
                proximasAcoes(conteudos));
    }

    // ---------------------------------------------------------------- auxiliares

    /** Cargos do mesmo concurso, com a preparação de cada um (quando existir). */
    private List<CargoPainel> cargosDoConcurso(Long concursoId, Long cargoAtualId) {
        Map<Long, Long> preparacaoPorCargo = preparacoes.findAllByCargoConcursoId(concursoId).stream()
                .collect(Collectors.toMap(p -> p.getCargo().getId(), Preparacao::getId));

        return cargos.findAllByConcursoId(concursoId).stream()
                .sorted(Comparator.comparing(Cargo::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(c -> new CargoPainel(
                        c.getId(),
                        c.getNome(),
                        preparacaoPorCargo.get(c.getId()),
                        c.getId().equals(cargoAtualId)))
                .toList();
    }

    static ContagemConteudos contar(List<VinculoConteudo> lista) {
        Map<NivelConteudo, Long> porNivel = lista.stream()
                .collect(Collectors.groupingBy(VinculoConteudo::getNivel, Collectors.counting()));
        int d = porNivel.getOrDefault(NivelConteudo.DISCIPLINA, 0L).intValue();
        int t = porNivel.getOrDefault(NivelConteudo.TOPICO, 0L).intValue();
        int s = porNivel.getOrDefault(NivelConteudo.SUBTOPICO, 0L).intValue();
        return new ContagemConteudos(d, t, s, lista.size());
    }

    static String situacao(Modalidade modalidade) {
        return switch (modalidade) {
            case PRE_EDITAL -> "Pré-edital (edital ainda não anexado)";
            case POS_EDITAL -> "Pós-edital";
        };
    }

    static List<String> proximasAcoes(ContagemConteudos conteudos) {
        if (conteudos.total() == 0) {
            return List.of("Vincule conteúdos do catálogo a esta preparação para começar a estudar.");
        }
        return List.of("Revise os conteúdos vinculados e complete o que falta no catálogo.");
    }
}
