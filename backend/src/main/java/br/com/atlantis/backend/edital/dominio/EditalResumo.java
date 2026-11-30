package br.com.atlantis.backend.edital.dominio;

import java.time.Instant;

/**
 * Dados de uma versão do edital sem o conteúdo do PDF.
 * Usado nas listagens, para não carregar o arquivo inteiro.
 */
public record EditalResumo(Long id, int numero, String nomeArquivo,
                           long tamanhoBytes, String sha256, Instant enviadoEm) {
}
