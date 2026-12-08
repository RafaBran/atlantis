package br.com.atlantis.backend.comparacao.api;

import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoRespostas.ComparacaoPreparacao;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoService;
import br.com.atlantis.backend.comparacao.aplicacao.ComparacaoService.Acao;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Comparação do edital aprovado com o catálogo: sugestões e decisões do responsável. */
@RestController
@RequestMapping("/api/preparacoes/{preparacaoId}/comparacao")
public class ComparacaoController {

    public record DecisaoRequest(Acao acao, Long itemCatalogoId) {
    }

    private final ComparacaoService comparacao;

    public ComparacaoController(ComparacaoService comparacao) {
        this.comparacao = comparacao;
    }

    @GetMapping
    public ComparacaoPreparacao listar(@PathVariable Long preparacaoId) {
        return comparacao.listar(preparacaoId);
    }

    @PostMapping("/{ocorrenciaId}/decisao")
    public ComparacaoPreparacao decidir(@PathVariable Long preparacaoId,
                                        @PathVariable Long ocorrenciaId,
                                        @RequestBody DecisaoRequest request) {
        if (request == null || request.acao() == null) {
            throw new IllegalArgumentException("A ação é obrigatória.");
        }
        return comparacao.decidir(preparacaoId, ocorrenciaId, request.acao(), request.itemCatalogoId());
    }
}
