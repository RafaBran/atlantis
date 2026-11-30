package br.com.atlantis.backend.extracao.infraestrutura;

import br.com.atlantis.backend.compartilhado.erro.ErroNegocio;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Extrai o texto de cada página de um PDF. Não altera o arquivo. */
@Component
public class LeitorPdf {

    public List<String> paginas(byte[] pdf) {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            int total = documento.getNumberOfPages();
            PDFTextStripper leitor = new PDFTextStripper();
            List<String> paginas = new ArrayList<>(total);
            for (int n = 1; n <= total; n++) {
                leitor.setStartPage(n);
                leitor.setEndPage(n);
                paginas.add(leitor.getText(documento).strip());
            }
            return paginas;
        } catch (IOException e) {
            throw ErroNegocio.invalido("Não foi possível ler este PDF. Verifique se ele não está protegido por senha.");
        }
    }
}
