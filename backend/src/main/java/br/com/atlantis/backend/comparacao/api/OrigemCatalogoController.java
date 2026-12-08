package br.com.atlantis.backend.comparacao.api;

import br.com.atlantis.backend.comparacao.aplicacao.OrigemCatalogoService;
import br.com.atlantis.backend.comparacao.aplicacao.OrigemCatalogoService.OrigemItem;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Origem dos itens do catálogo: de quais preparações cada item veio. */
@RestController
@RequestMapping("/api/catalogo")
public class OrigemCatalogoController {

    private final OrigemCatalogoService origens;

    public OrigemCatalogoController(OrigemCatalogoService origens) {
        this.origens = origens;
    }

    @GetMapping("/origens")
    public List<OrigemItem> origens() {
        return origens.listar();
    }
}
