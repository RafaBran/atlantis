package br.com.atlantis.backend.catalogo.api;

import br.com.atlantis.backend.catalogo.api.CatalogoDtos.VinculoRequest;
import br.com.atlantis.backend.catalogo.aplicacao.CatalogoRespostas.VinculoResposta;
import br.com.atlantis.backend.catalogo.aplicacao.VinculoService;
import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Conteúdos do catálogo vinculados a uma preparação. */
@RestController
@RequestMapping("/api/preparacoes/{preparacaoId}/conteudos")
public class VinculoController {

    private final VinculoService vinculos;

    public VinculoController(VinculoService vinculos) {
        this.vinculos = vinculos;
    }

    @GetMapping
    public List<VinculoResposta> listar(@PathVariable Long preparacaoId) {
        return vinculos.listar(preparacaoId);
    }

    @PostMapping
    public ResponseEntity<VinculoResposta> vincular(@PathVariable Long preparacaoId,
                                                    @RequestBody VinculoRequest request) {
        if (request == null) {
            throw ErroNegocio.invalido("Corpo da requisição obrigatório.");
        }
        var v = vinculos.vincular(preparacaoId, request.nivel(), request.itemId());
        var lista = vinculos.listar(preparacaoId).stream()
                .filter(r -> r.id().equals(v.getId()))
                .findFirst()
                .orElseThrow();
        return ResponseEntity.status(HttpStatus.CREATED).body(lista);
    }

    @DeleteMapping("/{vinculoId}")
    public ResponseEntity<Void> desvincular(@PathVariable Long preparacaoId,
                                            @PathVariable Long vinculoId) {
        vinculos.desvincular(preparacaoId, vinculoId);
        return ResponseEntity.noContent().build();
    }
}
