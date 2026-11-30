package br.com.atlantis.backend.catalogo.api;

import br.com.atlantis.backend.catalogo.dominio.NivelConteudo;

/** Contratos de entrada da API do catálogo. */
public final class CatalogoDtos {

    private CatalogoDtos() {
    }

    public record NomeRequest(String nome) {
    }

    public record TopicoRequest(String nome, String descricao) {
    }

    public record VinculoRequest(NivelConteudo nivel, Long itemId) {
    }
}
