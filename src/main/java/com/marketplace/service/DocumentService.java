package com.marketplace.service;

import java.awt.GraphicsEnvironment;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.printing.PDFPageable;

public class DocumentService {
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final float MARGE_PAGE = 50;
    private static final float TAILLE_POLICE = 11;
    private static final float INTERLIGNE = 15;
    private static final int LIGNES_PAR_PAGE = 48;

    public record LigneDocument(String designation, int quantite, BigDecimal prixUnitaire) {
        public LigneDocument {
            if (designation == null || designation.isBlank()) {
                throw new IllegalArgumentException("La designation est obligatoire");
            }
            if (quantite <= 0) {
                throw new IllegalArgumentException("La quantite doit etre positive");
            }
            Objects.requireNonNull(prixUnitaire, "Le prix unitaire ne peut pas etre null");
            if (prixUnitaire.signum() < 0) {
                throw new IllegalArgumentException("Le prix unitaire ne peut pas etre negatif");
            }
            designation = designation.trim();
        }

        public BigDecimal total() {
            return prixUnitaire.multiply(BigDecimal.valueOf(quantite))
                    .setScale(2, RoundingMode.HALF_UP);
        }
    }

    public String genererFacture(
            String numeroCommande,
            String nomAcheteur,
            String adresse,
            List<LigneDocument> lignes) {
        validerTexte(numeroCommande, "Le numero de commande");
        validerTexte(nomAcheteur, "Le nom de l'acheteur");
        return genererDocument("FACTURE", numeroCommande, nomAcheteur, adresse, lignes, true);
    }

    public Path genererFacturePdf(
            Path destination,
            String numeroCommande,
            String nomAcheteur,
            String adresse,
            List<LigneDocument> lignes) throws IOException {
        return enregistrerPdf(destination,
                creerPdf(genererFacture(numeroCommande, nomAcheteur, adresse, lignes)));
    }

    public String genererBonLivraison(
            String numeroCommande,
            String nomAcheteur,
            String adresse,
            String transporteur,
            String numeroSuivi,
            List<LigneDocument> lignes) {
        validerTexte(numeroCommande, "Le numero de commande");
        validerTexte(nomAcheteur, "Le nom de l'acheteur");
        validerTexte(transporteur, "Le transporteur");
        validerTexte(numeroSuivi, "Le numero de suivi");

        StringBuilder document = new StringBuilder("BON DE LIVRAISON\n");
        ajouterEntete(document, numeroCommande, nomAcheteur, adresse);
        document.append("Transporteur : ").append(transporteur.trim()).append('\n')
                .append("Suivi : ").append(numeroSuivi.trim()).append("\n\n")
                .append("Articles :\n");
        for (LigneDocument ligne : lignesValidees(lignes)) {
            document.append("- ").append(ligne.designation())
                    .append(" x ").append(ligne.quantite()).append('\n');
        }
        return document.toString();
    }

    public Path genererBonLivraisonPdf(
            Path destination,
            String numeroCommande,
            String nomAcheteur,
            String adresse,
            String transporteur,
            String numeroSuivi,
            List<LigneDocument> lignes) throws IOException {
        return enregistrerPdf(destination, creerPdf(genererBonLivraison(
                numeroCommande, nomAcheteur, adresse, transporteur, numeroSuivi, lignes)));
    }

    public boolean imprimerPdf(Path fichierPdf) throws IOException, PrinterException {
        Objects.requireNonNull(fichierPdf, "Le fichier PDF ne peut pas etre null");
        if (!Files.isRegularFile(fichierPdf)) {
            throw new IOException("Fichier PDF introuvable : " + fichierPdf);
        }
        if (GraphicsEnvironment.isHeadless()) {
            throw new PrinterException("L'impression necessite un environnement graphique");
        }

        try (PDDocument document = Loader.loadPDF(fichierPdf.toFile())) {
            PrinterJob imprimante = PrinterJob.getPrinterJob();
            imprimante.setPageable(new PDFPageable(document));
            if (!imprimante.printDialog()) {
                return false;
            }
            imprimante.print();
            return true;
        }
    }

    public Path enregistrerDocument(Path destination, String contenu) throws IOException {
        Objects.requireNonNull(destination, "La destination ne peut pas etre null");
        Objects.requireNonNull(contenu, "Le contenu ne peut pas etre null");
        Path cheminAbsolu = destination.toAbsolutePath();
        Path dossier = cheminAbsolu.getParent();
        if (dossier != null) {
            Files.createDirectories(dossier);
        }
        return Files.writeString(
                cheminAbsolu,
                contenu,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
    }

    private String genererDocument(
            String titre,
            String numeroCommande,
            String nomAcheteur,
            String adresse,
            List<LigneDocument> lignes,
            boolean inclurePrix) {
        List<LigneDocument> lignesValidees = lignesValidees(lignes);
        StringBuilder document = new StringBuilder(titre).append('\n');
        ajouterEntete(document, numeroCommande, nomAcheteur, adresse);
        document.append("\nArticles :\n");

        BigDecimal total = BigDecimal.ZERO;
        for (LigneDocument ligne : lignesValidees) {
            BigDecimal sousTotal = ligne.total();
            total = total.add(sousTotal);
            document.append("- ").append(ligne.designation())
                    .append(" | ").append(ligne.quantite()).append(" x ")
                    .append(montant(ligne.prixUnitaire()))
                    .append(" FCFA = ").append(montant(sousTotal)).append(" FCFA\n");
        }
        if (inclurePrix) {
            document.append("\nTOTAL : ").append(montant(total)).append(" FCFA\n");
        }
        return document.toString();
    }

    private void ajouterEntete(
            StringBuilder document, String numeroCommande, String nomAcheteur, String adresse) {
        document.append("Commande : ").append(numeroCommande.trim()).append('\n')
                .append("Acheteur : ").append(nomAcheteur.trim()).append('\n')
                .append("Adresse : ").append(adresse == null || adresse.isBlank()
                        ? "Non renseignee" : adresse.trim()).append('\n')
                .append("Date : ").append(LocalDateTime.now().format(FORMAT_DATE)).append('\n');
    }

    private List<LigneDocument> lignesValidees(List<LigneDocument> lignes) {
        Objects.requireNonNull(lignes, "Les lignes du document ne peuvent pas etre null");
        if (lignes.isEmpty()) {
            throw new IllegalArgumentException("Le document doit contenir au moins une ligne");
        }
        return List.copyOf(lignes);
    }

    private String montant(BigDecimal montant) {
        return montant.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private Path enregistrerPdf(Path destination, byte[] contenu) throws IOException {
        Objects.requireNonNull(destination, "La destination ne peut pas etre null");
        Path cheminAbsolu = destination.toAbsolutePath();
        Path dossier = cheminAbsolu.getParent();
        if (dossier != null) {
            Files.createDirectories(dossier);
        }
        return Files.write(
                cheminAbsolu,
                contenu,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
    }

    private byte[] creerPdf(String contenu) throws IOException {
        try (PDDocument document = new PDDocument();
                ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            PDType1Font police = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            List<String> lignes = preparerLignes(contenu, police);
            for (int debut = 0; debut < lignes.size(); debut += LIGNES_PAR_PAGE) {
                PDPage page = new PDPage(PDRectangle.A4);
                document.addPage(page);
                try (PDPageContentStream flux = new PDPageContentStream(document, page)) {
                    flux.beginText();
                    flux.setFont(police, TAILLE_POLICE);
                    flux.newLineAtOffset(MARGE_PAGE, page.getMediaBox().getHeight() - MARGE_PAGE);
                    int fin = Math.min(debut + LIGNES_PAR_PAGE, lignes.size());
                    for (int index = debut; index < fin; index++) {
                        String ligne = lignes.get(index);
                        if (!ligne.isEmpty()) {
                            flux.showText(ligne);
                        }
                        flux.newLineAtOffset(0, -INTERLIGNE);
                    }
                    flux.endText();
                }
            }
            document.save(sortie);
            return sortie.toByteArray();
        }
    }

    private List<String> preparerLignes(String contenu, PDType1Font police) throws IOException {
        float largeurMax = PDRectangle.A4.getWidth() - 2 * MARGE_PAGE;
        List<String> lignes = new ArrayList<>();
        for (String ligne : contenu.split("\\R", -1)) {
            if (ligne.isEmpty()) {
                lignes.add("");
                continue;
            }
            StringBuilder courante = new StringBuilder();
            for (String mot : ligne.split("\\s+")) {
                String candidate = courante.isEmpty() ? mot : courante + " " + mot;
                if (largeurTexte(police, candidate) * TAILLE_POLICE / 1000 <= largeurMax) {
                    if (!courante.isEmpty()) {
                        courante.append(' ');
                    }
                    courante.append(mot);
                } else {
                    if (!courante.isEmpty()) {
                        lignes.add(courante.toString());
                        courante.setLength(0);
                    }
                    if (largeurTexte(police, mot) * TAILLE_POLICE / 1000 <= largeurMax) {
                        courante.append(mot);
                    } else {
                        ajouterMotLong(lignes, courante, mot, police, largeurMax);
                    }
                }
            }
            lignes.add(courante.toString());
        }
        return lignes;
    }

    private void ajouterMotLong(
            List<String> lignes,
            StringBuilder courante,
            String mot,
            PDType1Font police,
            float largeurMax) throws IOException {
        for (int index = 0; index < mot.length();) {
            int codePoint = mot.codePointAt(index);
            String caractere = new String(Character.toChars(codePoint));
            String candidate = courante + caractere;
            if (!courante.isEmpty()
                    && largeurTexte(police, candidate) * TAILLE_POLICE / 1000 > largeurMax) {
                lignes.add(courante.toString());
                courante.setLength(0);
            }
            courante.append(caractere);
            index += Character.charCount(codePoint);
        }
    }

    private float largeurTexte(PDType1Font police, String texte) throws IOException {
        return police.getStringWidth(texte);
    }

    private void validerTexte(String valeur, String nomChamp) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(nomChamp + " est obligatoire");
        }
    }
}
