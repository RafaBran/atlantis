package br.com.atlantis.backend.cadastro.aplicacao;

import br.com.atlantis.backend.cadastro.dominio.Modalidade;

import java.time.Instant;

/**
 * Respostas produzidas pela aplicação. Ficam aqui, e não na camada de entrada,
 * para que a aplicação não dependa de {@code api}.
 */
public final class CadastroRespostas {

    private CadastroRespostas() {
    }

    public record NomeResponse(Long id, String nome) {
    }

    public record ConcursoResponse(Long id, String nome,
                                   Long orgaoId, String orgao,
                                   Long bancaId, String banca) {
    }

    public record CargoResponse(Long id, String nome,
                                Long concursoId, String concurso) {
    }

    public record PreparacaoResponse(Long id,
                                     Long cargoId, String cargo,
                                     Long concursoId, String concurso,
                                     Long orgaoId, String orgao,
                                     Modalidade modalidade,
                                     br.com.atlantis.backend.cadastro.dominio.CorPreparacao cor,
                                     Instant criadaEm) {
    }
}
