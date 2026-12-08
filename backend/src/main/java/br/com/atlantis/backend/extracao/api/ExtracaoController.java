package br.com.atlantis.backend.extracao.api;

import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.ExtracaoDetalhe;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.ExtracaoResumo;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoRespostas.OcorrenciasPreparacao;
import br.com.atlantis.backend.extracao.aplicacao.ExtracaoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Extração da estrutura do edital por IA e revisão humana. A extração nasce como proposta;
 * só a aprovação a torna a estrutura de referência.
 */
@RestController
public class ExtracaoController {

    public record CriarSubtopicosRequest(List<String> nomes) {
    }

    public record RenomearRequest(String nome) {
    }

    private final ExtracaoService extracoes;

    public ExtracaoController(ExtracaoService extracoes) {
        this.extracoes = extracoes;
    }

    /** Cargo cujo programa deve ser extraído. Opcional, mas necessário quando o edital tem vários cargos. */
    public record ExtrairRequest(String cargo) {
    }

    @PostMapping("/api/editais/{editalId}/extracoes")
    public ResponseEntity<ExtracaoDetalhe> extrair(@PathVariable Long editalId,
                                                   @RequestBody(required = false) ExtrairRequest request) {
        String cargo = request == null ? null : request.cargo();
        return ResponseEntity.status(HttpStatus.CREATED).body(extracoes.extrair(editalId, cargo));
    }

    @GetMapping("/api/editais/{editalId}/cargos")
    public List<String> cargosSalvos(@PathVariable Long editalId) {
        return extracoes.cargosSalvos(editalId);
    }

    /** Usa os cargos salvos; com novamente=true, relê o edital com a IA e atualiza a lista. */
    @PostMapping("/api/editais/{editalId}/cargos/identificar")
    public List<String> identificarCargos(@PathVariable Long editalId,
                                          @RequestParam(defaultValue = "false") boolean novamente) {
        return extracoes.identificarCargos(editalId, novamente);
    }

    @GetMapping("/api/preparacoes/{preparacaoId}/extracoes")
    public List<ExtracaoResumo> listar(@PathVariable Long preparacaoId) {
        return extracoes.listarDaPreparacao(preparacaoId);
    }

    @GetMapping("/api/preparacoes/{preparacaoId}/ocorrencias")
    public OcorrenciasPreparacao ocorrencias(@PathVariable Long preparacaoId) {
        return extracoes.ocorrenciasDaPreparacao(preparacaoId);
    }

    @GetMapping("/api/extracoes/{id}")
    public ExtracaoDetalhe detalhe(@PathVariable Long id) {
        return extracoes.detalhe(id);
    }

    @PatchMapping("/api/extracoes/{id}/itens/{itemId}")
    public ExtracaoDetalhe renomear(@PathVariable Long id, @PathVariable Long itemId,
                                    @RequestBody RenomearRequest request) {
        return extracoes.renomearItem(id, itemId, request == null ? null : request.nome());
    }

    @PostMapping("/api/extracoes/{id}/itens/{itemId}/subtopicos")
    public ExtracaoDetalhe criarSubtopicos(@PathVariable Long id, @PathVariable Long itemId,
                                           @RequestBody CriarSubtopicosRequest request) {
        return extracoes.criarSubtopicos(id, itemId, request == null ? null : request.nomes());
    }

    @PostMapping("/api/extracoes/{id}/itens/{itemId}/mesclar-anterior")
    public ExtracaoDetalhe mesclarComAnterior(@PathVariable Long id, @PathVariable Long itemId) {
        return extracoes.mesclarComAnterior(id, itemId);
    }

    @DeleteMapping("/api/extracoes/{id}/itens/{itemId}")
    public ResponseEntity<Void> remover(@PathVariable Long id, @PathVariable Long itemId) {
        extracoes.removerItem(id, itemId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/extracoes/{id}/aprovar")
    public ExtracaoDetalhe aprovar(@PathVariable Long id) {
        return extracoes.aprovar(id);
    }

    @PostMapping("/api/extracoes/{id}/descartar")
    public ExtracaoDetalhe descartar(@PathVariable Long id) {
        return extracoes.descartar(id);
    }
}
