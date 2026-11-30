package br.com.atlantis.backend.painel.api;

import br.com.atlantis.backend.painel.aplicacao.PainelRespostas.PainelResposta;
import br.com.atlantis.backend.painel.aplicacao.PainelService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/preparacoes/{preparacaoId}/painel")
public class PainelController {

    private final PainelService painel;

    public PainelController(PainelService painel) {
        this.painel = painel;
    }

    @GetMapping
    public PainelResposta painel(@PathVariable Long preparacaoId) {
        return painel.montar(preparacaoId);
    }
}
