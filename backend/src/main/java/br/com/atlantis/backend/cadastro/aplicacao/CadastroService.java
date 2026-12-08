package br.com.atlantis.backend.cadastro.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Banca;
import br.com.atlantis.backend.cadastro.dominio.Cargo;
import br.com.atlantis.backend.cadastro.dominio.Concurso;
import br.com.atlantis.backend.cadastro.dominio.Modalidade;
import br.com.atlantis.backend.cadastro.dominio.Orgao;
import br.com.atlantis.backend.cadastro.dominio.CorPreparacao;
import br.com.atlantis.backend.cadastro.dominio.Preparacao;
import br.com.atlantis.backend.cadastro.infraestrutura.BancaRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.CargoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.ConcursoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.OrgaoRepository;
import br.com.atlantis.backend.cadastro.infraestrutura.PreparacaoRepository;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

/**
 * Regras de negócio do cadastro pré-edital (escritas).
 *
 * Cada regra é verificada antes de gravar, para devolver uma mensagem clara.
 * As mesmas regras estão garantidas no banco (UNIQUE/CHECK da V1), como segunda barreira
 * contra concorrência: se duas requisições passarem juntas pela verificação, o banco rejeita
 * a segunda e o serviço converte o erro em conflito.
 */
@Service
public class CadastroService {

    static final int TAMANHO_MAXIMO_NOME = 200;

    private final OrgaoRepository orgaos;
    private final BancaRepository bancas;
    private final ConcursoRepository concursos;
    private final CargoRepository cargos;
    private final PreparacaoRepository preparacoes;

    public CadastroService(OrgaoRepository orgaos,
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

    @Transactional
    public Orgao criarOrgao(String nome) {
        String n = normalizarNome(nome, "órgão");
        if (orgaos.existsByNome(n)) {
            throw ErroNegocio.conflito("Já existe um órgão com este nome.");
        }
        return gravar(() -> orgaos.save(new Orgao(n)), "Já existe um órgão com este nome.");
    }

    @Transactional
    public Banca criarBanca(String nome) {
        String n = normalizarNome(nome, "banca");
        if (bancas.existsByNome(n)) {
            throw ErroNegocio.conflito("Já existe uma banca com este nome.");
        }
        return gravar(() -> bancas.save(new Banca(n)), "Já existe uma banca com este nome.");
    }

    /**
     * Banca é opcional (decisão D14). Quando informada, precisa existir.
     */
    @Transactional
    public Concurso criarConcurso(Long orgaoId, Long bancaId, String nome) {
        String n = normalizarNome(nome, "concurso");
        Orgao orgao = buscarOrgao(orgaoId);
        Banca banca = bancaId == null ? null : buscarBanca(bancaId);

        if (concursos.existsByOrgaoIdAndNome(orgao.getId(), n)) {
            throw ErroNegocio.conflito("Este órgão já tem um concurso com este nome.");
        }
        return gravar(() -> concursos.save(new Concurso(orgao, banca, n)),
                "Este órgão já tem um concurso com este nome.");
    }

    @Transactional
    public Cargo criarCargo(Long concursoId, String nome) {
        String n = normalizarNome(nome, "cargo");
        Concurso concurso = buscarConcurso(concursoId);

        if (cargos.existsByConcursoIdAndNome(concurso.getId(), n)) {
            throw ErroNegocio.conflito("Este concurso já tem um cargo com este nome.");
        }
        return gravar(() -> cargos.save(new Cargo(concurso, n)),
                "Este concurso já tem um cargo com este nome.");
    }

    /**
     * Uma preparação por cargo (decisão D13).
     */
    @Transactional
    public Preparacao criarPreparacao(Long cargoId, Modalidade modalidade) {
        return criarPreparacao(cargoId, modalidade, null);
    }

    /** Sem cor informada, usa a menos usada entre as preparações, para que fiquem distintas. */
    public Preparacao criarPreparacao(Long cargoId, Modalidade modalidade, CorPreparacao cor) {
        if (modalidade == null) {
            throw ErroNegocio.invalido("A modalidade é obrigatória (PRE_EDITAL ou POS_EDITAL).");
        }
        Cargo cargo = buscarCargo(cargoId);

        if (preparacoes.existsByCargoId(cargo.getId())) {
            throw ErroNegocio.conflito("Este cargo já possui uma preparação.");
        }
        CorPreparacao escolhida = cor != null ? cor : corMenosUsada();
        return gravar(() -> preparacoes.save(new Preparacao(cargo, modalidade, escolhida)),
                "Este cargo já possui uma preparação.");
    }

    /**
     * Edita a preparação: modalidade, cor e nome do cargo. Campos nulos mantêm o valor atual.
     * O cargo pertence a esta preparação, então renomeá-lo não afeta outras preparações.
     */
    @Transactional
    public Preparacao atualizarPreparacao(Long preparacaoId, Modalidade modalidade, CorPreparacao cor,
                                          String nomeCargo) {
        Preparacao preparacao = preparacoes.findById(preparacaoId)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Preparação não encontrada."));
        Modalidade novaModalidade = modalidade != null ? modalidade : preparacao.getModalidade();
        CorPreparacao novaCor = cor != null ? cor : preparacao.getCor();
        preparacao.alterarDados(novaModalidade, novaCor);
        if (nomeCargo != null) {
            String n = normalizarNome(nomeCargo, "cargo");
            Cargo cargo = preparacao.getCargo();
            cargo.renomear(n);
            gravar(() -> cargos.saveAndFlush(cargo), "Já existe um cargo com este nome neste concurso.");
        }
        return preparacao;
    }

    private CorPreparacao corMenosUsada() {
        java.util.Map<CorPreparacao, Long> uso = preparacoes.findAll().stream()
                .collect(java.util.stream.Collectors.groupingBy(Preparacao::getCor,
                        java.util.stream.Collectors.counting()));
        return java.util.Arrays.stream(CorPreparacao.values())
                .min(java.util.Comparator.comparingLong(c -> uso.getOrDefault(c, 0L)))
                .orElse(CorPreparacao.OCEANO);
    }

    // ---------------------------------------------------------------- auxiliares

    /**
     * Remove espaços nas pontas e valida o tamanho. Não altera maiúsculas/minúsculas:
     * "SANEAGO" e "Saneago" são tratados como nomes diferentes, como no banco.
     */
    static String normalizarNome(String nome, String entidade) {
        if (nome == null || nome.isBlank()) {
            throw ErroNegocio.invalido("O nome do " + entidade + " é obrigatório.");
        }
        String n = nome.trim();
        if (n.length() > TAMANHO_MAXIMO_NOME) {
            throw ErroNegocio.invalido("O nome do " + entidade + " pode ter no máximo "
                    + TAMANHO_MAXIMO_NOME + " caracteres.");
        }
        return n;
    }

    private <T> T gravar(Supplier<T> operacao, String mensagemConflito) {
        try {
            return operacao.get();
        } catch (DataIntegrityViolationException e) {
            // Rede de segurança: outra requisição gravou o mesmo dado entre a checagem e o insert.
            throw ErroNegocio.conflito(mensagemConflito);
        }
    }

    /** Renomeia o órgão. O nome é único em todo o sistema; a checagem evita o erro de banco na maioria dos casos. */
    @Transactional
    public Orgao atualizarOrgao(Long orgaoId, String nome) {
        Orgao orgao = buscarOrgao(orgaoId);
        String n = normalizarNome(nome, "órgão");
        if (!n.equals(orgao.getNome()) && orgaos.existsByNome(n)) {
            throw ErroNegocio.conflito("Já existe um órgão com este nome.");
        }
        orgao.renomear(n);
        gravar(() -> orgaos.saveAndFlush(orgao), "Já existe um órgão com este nome.");
        return orgao;
    }

    private Orgao buscarOrgao(Long id) {
        return orgaos.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Órgão não encontrado."));
    }

    private Banca buscarBanca(Long id) {
        return bancas.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Banca não encontrada."));
    }

    /** Renomeia o concurso. O nome é único por órgão; o banco garante e o erro vira conflito. */
    @Transactional
    public Concurso atualizarConcurso(Long concursoId, String nome) {
        Concurso concurso = buscarConcurso(concursoId);
        String n = normalizarNome(nome, "concurso");
        concurso.renomear(n);
        gravar(() -> concursos.saveAndFlush(concurso), "Este órgão já tem um concurso com este nome.");
        return concurso;
    }

    private Concurso buscarConcurso(Long id) {
        return concursos.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Concurso não encontrado."));
    }

    private Cargo buscarCargo(Long id) {
        return cargos.findById(id)
                .orElseThrow(() -> ErroNegocio.naoEncontrado("Cargo não encontrado."));
    }
}
