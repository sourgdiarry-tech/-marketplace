package com.marketplace.performance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class MesurePerformance {
    private static final String ENTETE_CSV = "run_id,mode,date_debut_utc,threads,"
            + "duree_mesuree_s,think_time_ms,operations,erreurs,debit_ops_s,"
            + "min_ms,moyenne_ms,p50_ms,p95_ms,p99_ms,max_ms,echantillons,premiere_erreur\n";

    public record Resultat(
            String runId,
            String mode,
            Instant dateDebut,
            int threads,
            double dureeMesureeSecondes,
            int thinkTimeMillis,
            long operations,
            long erreurs,
            double debitOperationsSeconde,
            double latenceMinMs,
            double latenceMoyenneMs,
            double latenceP50Ms,
            double latenceP95Ms,
            double latenceP99Ms,
            double latenceMaxMs,
            int nombreEchantillons,
            String premiereErreur) {}

    private MesurePerformance() {}

    public static Resultat calculer(
            String runId,
            String mode,
            Instant dateDebut,
            int threads,
            long dureeNanos,
            int thinkTimeMillis,
            long operations,
            long erreurs,
            List<Long> latencesNanos,
            String premiereErreur) {
        Objects.requireNonNull(latencesNanos, "Les latences ne peuvent pas etre null");
        long dureeSure = Math.max(1, dureeNanos);
        List<Long> triees = new ArrayList<>(latencesNanos);
        triees.sort(Comparator.naturalOrder());

        double moyenneMs = triees.isEmpty() ? 0
                : triees.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0;
        double minimumMs = triees.isEmpty() ? 0 : triees.get(0) / 1_000_000.0;
        double maximumMs = triees.isEmpty() ? 0
                : triees.get(triees.size() - 1) / 1_000_000.0;
        double dureeSecondes = dureeSure / 1_000_000_000.0;

        return new Resultat(
                runId,
                mode,
                dateDebut,
                threads,
                dureeSecondes,
                thinkTimeMillis,
                operations,
                erreurs,
                operations / dureeSecondes,
                minimumMs,
                moyenneMs,
                percentileMs(triees, 0.50),
                percentileMs(triees, 0.95),
                percentileMs(triees, 0.99),
                maximumMs,
                triees.size(),
                premiereErreur);
    }

    public static void ajouterAuCsv(Path destination, Resultat resultat) throws IOException {
        Objects.requireNonNull(destination, "La destination ne peut pas etre null");
        Objects.requireNonNull(resultat, "Le resultat ne peut pas etre null");
        Path fichier = destination.toAbsolutePath();
        Path dossier = fichier.getParent();
        if (dossier != null) {
            Files.createDirectories(dossier);
        }
        boolean nouvelEntete = !Files.exists(fichier) || Files.size(fichier) == 0;
        String ligne = String.join(",",
                csv(resultat.runId()),
                csv(resultat.mode()),
                csv(resultat.dateDebut().toString()),
                Integer.toString(resultat.threads()),
                decimal(resultat.dureeMesureeSecondes()),
                Integer.toString(resultat.thinkTimeMillis()),
                Long.toString(resultat.operations()),
                Long.toString(resultat.erreurs()),
                decimal(resultat.debitOperationsSeconde()),
                decimal(resultat.latenceMinMs()),
                decimal(resultat.latenceMoyenneMs()),
                decimal(resultat.latenceP50Ms()),
                decimal(resultat.latenceP95Ms()),
                decimal(resultat.latenceP99Ms()),
                decimal(resultat.latenceMaxMs()),
                Integer.toString(resultat.nombreEchantillons()),
                csv(resultat.premiereErreur())) + "\n";

        if (nouvelEntete) {
            Files.writeString(fichier, ENTETE_CSV + ligne, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        } else {
            Files.writeString(fichier, ligne, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    private static double percentileMs(List<Long> triees, double percentile) {
        if (triees.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(percentile * triees.size()) - 1;
        return triees.get(Math.max(0, index)) / 1_000_000.0;
    }

    private static String decimal(double valeur) {
        return String.format(Locale.ROOT, "%.3f", valeur);
    }

    private static String csv(String valeur) {
        if (valeur == null) {
            return "\"\"";
        }
        return "\"" + valeur.replace("\"", "\"\"") + "\"";
    }
}
