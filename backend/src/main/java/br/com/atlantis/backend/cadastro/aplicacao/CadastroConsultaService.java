package br.com.atlantis.backend.cadastro.aplicacao;

import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.CargoResponse;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.ConcursoResponse;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.NomeResponse;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.PreparacaoResponse;
import br.com.atlantis.backend.cadastro.dominio.Banca;
import br.com.atlantis.backend.cadastro.dominio.Cargo;
import br.com.atlantis.backend.cadastro.dominio.Concurso;
import br.com.atlantis.backend.cadastro.dominio.Orgao;
import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.BancaRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.CargoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.ConcursoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.OrgaoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Leituras do cadastro. Os mapeamentos rodam dentro da transação,
 * então as relações LAZY são lidas sem erro.
 */
@Service
@Transactional(readOnly = true)
public class CadastroConsultaService {

    private final OrgaoRepository orgaos;
    private final BancaRepository bancas;
    private final ConcursoRepository concursos;
    private final CargoRepository cargos;
    private final PreparacaoRepository preparacoes;

    public CadastroConsultaService(OrgaoRepository orgaos,
                                   BancaRepository bancas,
                                   ConcursoRepository concursos,
                                   CargoRepository cargos,
                                   PreparacaoRepository preparacoes) {
        this.orgaos = orgaos;
        this.bancas = bancas;
        this.concursos = concursos;
        this.cargos = cargos;
        this.preparacoes = preparacoes;
    }

    public List<NomeResponse> listarOrgaos() {
        return orgaos.findAll(Sort.by("nome")).stream()
                .map(o -> new NomeResponse(o.getId(), o.getNome()))
                .toList();
    }

    public List<NomeResponse> listarBancas() {
        return bancas.findAll(Sort.by("nome")).stream()
                .map(b -> new NomeResponse(b.getId(), b.getNome()))
                .toList();
    }

    /** Lista todos os concursos, ou só os de um órgão quando {@code orgaoId} é informado. */
    public List<ConcursoResponse> listarConcursos(Long orgaoId) {
        List<Concurso> lista = orgaoId == null
                ? concursos.findAll(Sort.by("nome"))
                : concursos.findAllByOrgaoId(orgaoId);
        return lista.stream().map(CadastroConsultaService::paraConcurso).toList();
    }

    public ConcursoResponse concursoPorId(Long id) {
        return concursos.findById(id)
                .map(CadastroConsultaService::paraConcurso)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Concurso não encontrado."));
    }

    public List<CargoResponse> listarCargos(Long concursoId) {
        if (!concursos.existsById(concursoId)) {
            throw ErroNegocio.naoEncontrado("Concurso não encontrado.");
        }
        return cargos.findAllByConcursoId(concursoId).stream()
                .map(CadastroConsultaService::paraCargo)
                .toList();
    }

    public CargoResponse cargoPorId(Long id) {
        return cargos.findById(id)
                .map(CadastroConsultaService::paraCargo)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Cargo não encontrado."));
    }

    public List<PreparacaoResponse> listarPreparacoes() {
        return preparacoes.findAll(Sort.by("id")).stream()
                .map(CadastroConsultaService::paraPreparacao)
                .toList();
    }

    public PreparacaoResponse preparacaoPorId(Long id) {
        return preparacoes.findById(id)
                .map(CadastroConsultaService::paraPreparacao)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Preparação não encontrada."));
    }

    // ---------------------------------------------------------- mapeamentos

    private static ConcursoResponse paraConcurso(Concurso c) {
        Orgao orgao = c.getOrgao();
        Banca banca = c.getBanca();
        return new ConcursoResponse(
                c.getId(), c.getNome(),
                orgao.getId(), orgao.getNome(),
                banca == null ? null : banca.getId(),
                banca == null ? null : banca.getNome());
    }

    private static CargoResponse paraCargo(Cargo c) {
        return new CargoResponse(
                c.getId(), c.getNome(),
                c.getConcurso().getId(), c.getConcurso().getNome());
    }

    private static PreparacaoResponse paraPreparacao(Preparacao p) {
        Cargo cargo = p.getCargo();
        Concurso concurso = cargo.getConcurso();
        Orgao orgao = concurso.getOrgao();
        return new PreparacaoResponse(
                p.getId(),
                cargo.getId(), cargo.getNome(),
                concurso.getId(), concurso.getNome(),
                orgao.getId(), orgao.getNome(),
                p.getModalidade(),
                p.getCor(),
                p.getCriadaEm());
    }
}
