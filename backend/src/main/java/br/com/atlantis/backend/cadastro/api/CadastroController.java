package br.com.atlantis.backend.cadastro.api;

import br.com.atlantis.backend.cadastro.aplicacao.CadastroConsultaService;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroService;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.CargoResponse;
import br.com.atlantis.backend.cadastro.api.CadastroDtos.ConcursoRequest;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.ConcursoResponse;
import br.com.atlantis.backend.cadastro.api.CadastroDtos.NomeRequest;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.NomeResponse;
import br.com.atlantis.backend.cadastro.api.CadastroDtos.PreparacaoRequest;
import br.com.atlantis.backend.cadastro.aplicacao.CadastroRespostas.PreparacaoResponse;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CadastroController {

    private final CadastroService cadastro;
    private final CadastroConsultaService consultas;

    public CadastroController(CadastroService cadastro, CadastroConsultaService consultas) {
        this.cadastro = cadastro;
        this.consultas = consultas;
    }

    // ------------------------------------------------------------ órgãos

    @GetMapping("/orgaos")
    public List<NomeResponse> listarOrgaos() {
        return consultas.listarOrgaos();
    }

    @PostMapping("/orgaos")
    public ResponseEntity<NomeResponse> criarOrgao(@RequestBody NomeRequest request) {
        var orgao = cadastro.criarOrgao(request == null ? null : request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new NomeResponse(orgao.getId(), orgao.getNome()));
    }

    // ------------------------------------------------------------ bancas

    @GetMapping("/bancas")
    public List<NomeResponse> listarBancas() {
        return consultas.listarBancas();
    }

    @PostMapping("/bancas")
    public ResponseEntity<NomeResponse> criarBanca(@RequestBody NomeRequest request) {
        var banca = cadastro.criarBanca(request == null ? null : request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new NomeResponse(banca.getId(), banca.getNome()));
    }

    // ------------------------------------------------------------ concursos

    @GetMapping("/concursos")
    public List<ConcursoResponse> listarConcursos(@RequestParam(required = false) Long orgaoId) {
        return consultas.listarConcursos(orgaoId);
    }

    @PostMapping("/concursos")
    public ResponseEntity<ConcursoResponse> criarConcurso(@RequestBody ConcursoRequest request) {
        if (request == null) {
            throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        }
        var concurso = cadastro.criarConcurso(request.orgaoId(), request.bancaId(), request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(consultas.concursoPorId(concurso.getId()));
    }

    // ------------------------------------------------------------ cargos

    @GetMapping("/concursos/{concursoId}/cargos")
    public List<CargoResponse> listarCargos(@PathVariable Long concursoId) {
        return consultas.listarCargos(concursoId);
    }

    @PostMapping("/concursos/{concursoId}/cargos")
    public ResponseEntity<CargoResponse> criarCargo(@PathVariable Long concursoId,
                                                    @RequestBody NomeRequest request) {
        var cargo = cadastro.criarCargo(concursoId, request == null ? null : request.nome());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(consultas.cargoPorId(cargo.getId()));
    }

    // ------------------------------------------------------------ preparações

    @GetMapping("/preparacoes")
    public List<PreparacaoResponse> listarPreparacoes() {
        return consultas.listarPreparacoes();
    }

    @GetMapping("/preparacoes/{id}")
    public PreparacaoResponse preparacaoPorId(@PathVariable Long id) {
        return consultas.preparacaoPorId(id);
    }

    @PostMapping("/preparacoes")
    public ResponseEntity<PreparacaoResponse> criarPreparacao(@RequestBody PreparacaoRequest request) {
        if (request == null) {
            throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        }
        var preparacao = cadastro.criarPreparacao(request.cargoId(), request.modalidade());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(consultas.preparacaoPorId(preparacao.getId()));
    }
}
