package com.marketplace.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentServiceTest {
    private final DocumentService service = new DocumentService();

    @Test
    void factureInclutLesLignesEtLeTotal() {
        String facture = service.genererFacture(
                "CMD-001",
                "Awa",
                "Dakar",
                List.of(new DocumentService.LigneDocument(
                        "Livre", 2, new BigDecimal("25.00"))));

        assertTrue(facture.contains("FACTURE"));
        assertTrue(facture.contains("Livre | 2 x 25.00 FCFA = 50.00 FCFA"));
        assertTrue(facture.contains("TOTAL : 50.00 FCFA"));
    }

    @Test
    void bonDeLivraisonInclutLeTransporteurEtLeSuivi() {
        String bon = service.genererBonLivraison(
                "CMD-001",
                "Awa",
                "Dakar",
                "Transporteur",
                "TRK-001",
                List.of(new DocumentService.LigneDocument(
                        "Livre", 1, new BigDecimal("25.00"))));

        assertTrue(bon.contains("Transporteur : Transporteur"));
        assertTrue(bon.contains("Suivi : TRK-001"));
        assertTrue(bon.contains("Livre x 1"));
    }

    @Test
    void genereEtEnregistreUnPdf(@TempDir Path dossier) throws IOException {
        Path destination = dossier.resolve("factures").resolve("CMD-001.pdf");

        Path resultat = service.genererFacturePdf(
                destination,
                "CMD-001",
                "Awa",
                "Dakar",
                List.of(new DocumentService.LigneDocument(
                        "Café de Dakar", 2, new BigDecimal("25.00"))));

        assertTrue(Files.isRegularFile(resultat));
        try (PDDocument document = Loader.loadPDF(resultat.toFile())) {
            String textePdf = new PDFTextStripper().getText(document);
            assertTrue(textePdf.contains("FACTURE"));
            assertTrue(textePdf.contains("Café de Dakar"));
            assertTrue(textePdf.contains("TOTAL : 50.00 FCFA"));
        }
    }
}
