package br.com.atlantis.backend.compartilhado.erro;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converte erros de negócio em respostas HTTP no formato application/problem+json.
 * Único ponto do sistema que mapeia categoria de erro para status HTTP.
 */
@RestControllerAdvice
public class TratadorErros {

    @ExceptionHandler(ErroNegocio.class)
    public ResponseEntity<ProblemDetail> tratar(ErroNegocio erro) {
        HttpStatus status = switch (erro.getCategoria()) {
            case INVALIDO -> HttpStatus.BAD_REQUEST;
            case NAO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case CONFLITO -> HttpStatus.CONFLICT;
            case SERVICO_EXTERNO -> HttpStatus.BAD_GATEWAY;
            case SERVICO_INDISPONIVEL -> HttpStatus.SERVICE_UNAVAILABLE;
        };
        return ResponseEntity.status(status)
                .body(ProblemDetail.forStatusAndDetail(status, erro.getMessage()));
    }
}
