package br.com.atlantis.backend.cadastro.api;

import br.com.atlantis.backend.cadastro.dominio.CorPreparacao;
import br.com.atlantis.backend.cadastro.dominio.Modalidade;

/**
 * Contratos de entrada da API do cadastro (corpo das requisições).
 * As respostas ficam em {@code aplicacao.CadastroRespostas}.
 */
public final class CadastroDtos {

    private CadastroDtos() {
    }

    public record NomeRequest(String nome) {
    }

    public record ConcursoRequest(String nome, Long orgaoId, Long bancaId) {
    }

    public record PreparacaoRequest(Long cargoId, Modalidade modalidade, CorPreparacao cor) {
    }

    /** Campos nulos não são alterados. */
    public record ConcursoAtualizacaoRequest(String nome) {
    }

    public record PreparacaoAtualizacaoRequest(Modalidade modalidade, CorPreparacao cor, String cargo) {
    }
}
