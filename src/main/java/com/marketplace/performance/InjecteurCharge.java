package com.marketplace.performance;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.LongAdder;

import com.marketplace.dao.Connexion;
import com.marketplace.modele.Produit;

public final class InjecteurCharge {
    private static final int THREADS_PAR_DEFAUT = 10;
    private static final int DUREE_SECONDES_PAR_DEFAUT = 60;
    private static final int ECHAUFFEMENT_SECONDES_PAR_DEFAUT = 5;
    private static final int THINK_TIME_MS_PAR_DEFAUT = 100;
    private static final int MAX_THREADS = 10;
    private static final int MAX_DUREE_SECONDES = 60;
    private static final int MAX_ECHAUFFEMENT_SECONDES = 5;
    private static final int MAX_ECHANTILLONS = 250_000;
    private static final String SQL_PRODUITS = "SELECT p.id, p.nom, p.description, p.categorie_id, "
            + "o.prix, o.stock_physique - o.stock_reserve AS stock, "
            + "b.utilisateur_id AS vendeur_id "
            + "FROM produit p JOIN offre o ON o.produit_id = p.id "
            + "JOIN boutique b ON b.id = o.boutique_id WHERE o.actif = 1";

    @FunctionalInterface
    private interface Requete {
        void executer() throws SQLException;
    }

    private InjecteurCharge() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 1 && "--help".equals(args[0])) {
            afficherAide();
            return;
        }
        Options options = Options.lire(args);
        String terme = PeuplementBDD.termeRecherche(options.runId());

        try (Connection connection = Connexion.getConnection()) {
            PeuplementBDD.verifierBaseLocale(connection);
            verifierDonnees(connection, options.runId());
        }

        List<Produit> resultatsBaseline = rechercherReference(terme);
        List<Produit> resultatsOptimises = rechercherOptimisee(terme);
        List<Integer> idsBaseline = resultatsBaseline.stream()
                .map(Produit::getId)
                .sorted()
                .toList();
        List<Integer> idsOptimises = resultatsOptimises.stream()
                .map(Produit::getId)
                .sorted()
                .toList();
        if (idsBaseline.isEmpty() || !idsBaseline.equals(idsOptimises)) {
            throw new SQLException("Les resultats de reference et FULLTEXT sont differents.");
        }
        System.out.println("Correspondance pre-volide : " + resultatsBaseline.size()
                + " resultats pour " + terme);

        Requete baseline = () -> rechercherReference(terme);
        Requete optimise = () -> rechercherOptimisee(terme);
        MesurePerformance.Resultat mesureBaseline = mesurer("baseline", options, baseline);
        if (mesureBaseline.erreurs() > 0) {
            throw new SQLException("Erreur pendant la mesure baseline : "
                    + mesureBaseline.premiereErreur());
        }
        MesurePerformance.Resultat mesureOptimisee = mesurer("optimisee", options, optimise);
        if (mesureOptimisee.erreurs() > 0) {
            throw new SQLException("Erreur pendant la mesure optimisee : "
                    + mesureOptimisee.premiereErreur());
        }
        MesurePerformance.ajouterAuCsv(options.fichierCsv(), mesureBaseline);
        MesurePerformance.ajouterAuCsv(options.fichierCsv(), mesureOptimisee);
        afficherResultat(mesureBaseline);
        afficherResultat(mesureOptimisee);
        System.out.println("Mesures CSV : " + options.fichierCsv().toAbsolutePath());
    }

    private static MesurePerformance.Resultat mesurer(
            String mode, Options options, Requete requete) throws Exception {
        int nombreThreads = options.threads();
        ExecutorService executeur = Executors.newFixedThreadPool(nombreThreads);
        CountDownLatch prets = new CountDownLatch(nombreThreads);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicLong debutNanos = new AtomicLong();
        AtomicBoolean arreter = new AtomicBoolean();
        AtomicReference<String> premiereErreur = new AtomicReference<>();
        LongAdder operations = new LongAdder();
        LongAdder erreurs = new LongAdder();
        AtomicInteger nombreEchantillons = new AtomicInteger();
        ConcurrentLinkedQueue<Long> latences = new ConcurrentLinkedQueue<>();
        List<Future<?>> travailleurs = new ArrayList<>();

        for (int index = 0; index < nombreThreads; index++) {
            travailleurs.add(executeur.submit(() -> {
                prets.countDown();
                try {
                    depart.await();
                    long departCommun = debutNanos.get();
                    long debutMesure = departCommun
                            + TimeUnit.SECONDS.toNanos(options.echauffementSecondes());
                    long finMesure = debutMesure
                            + TimeUnit.SECONDS.toNanos(options.dureeSecondes());
                    while (!arreter.get() && System.nanoTime() < debutMesure) {
                        executerUneRequete(requete, false, options, operations,
                                erreurs, latences, nombreEchantillons, premiereErreur, arreter);
                    }
                    while (!arreter.get() && System.nanoTime() < finMesure) {
                        executerUneRequete(requete, true, options, operations,
                                erreurs, latences, nombreEchantillons, premiereErreur, arreter);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    arreter.set(true);
                    erreurs.increment();
                    premiereErreur.compareAndSet(null, "Thread interrompu");
                }
            }));
        }

        Instant dateDebut = Instant.now();
        long dureeNanos;
        try {
            prets.await();
            long debut = System.nanoTime();
            debutNanos.set(debut);
            depart.countDown();
            for (Future<?> travailleur : travailleurs) {
                travailleur.get();
            }
            long debutMesure = debut + TimeUnit.SECONDS.toNanos(options.echauffementSecondes());
            dureeNanos = Math.max(1, System.nanoTime() - debutMesure);
        } finally {
            executeur.shutdownNow();
        }

        String erreur = premiereErreur.get();
        MesurePerformance.Resultat resultat = MesurePerformance.calculer(
                options.runId(), mode, dateDebut, nombreThreads,
                dureeNanos, options.thinkTimeMillis(),
                operations.sum(), erreurs.sum(), new ArrayList<>(latences), erreur);
        return resultat;
    }

    private static void executerUneRequete(
            Requete requete,
            boolean mesurer,
            Options options,
            LongAdder operations,
            LongAdder erreurs,
            ConcurrentLinkedQueue<Long> latences,
            AtomicInteger nombreEchantillons,
            AtomicReference<String> premiereErreur,
            AtomicBoolean arreter) {
        long debut = mesurer ? System.nanoTime() : 0;
        try {
            requete.executer();
            if (mesurer) {
                operations.increment();
                if (nombreEchantillons.get() < MAX_ECHANTILLONS
                        && nombreEchantillons.incrementAndGet() <= MAX_ECHANTILLONS) {
                    latences.add(System.nanoTime() - debut);
                }
            }
        } catch (SQLException | RuntimeException e) {
            erreurs.increment();
            premiereErreur.compareAndSet(null, e.getClass().getSimpleName() + ": " + e.getMessage());
            arreter.set(true);
        }
        if (!arreter.get() && options.thinkTimeMillis() > 0) {
            try {
                Thread.sleep(options.thinkTimeMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                arreter.set(true);
                erreurs.increment();
                premiereErreur.compareAndSet(null, "Thread interrompu");
            }
        }
    }

    private static List<Produit> rechercherReference(String terme) throws SQLException {
        String termeNormalise = terme.toLowerCase(Locale.ROOT);
        List<Produit> resultats = new ArrayList<>();
        try (Connection connection = Connexion.getConnection();
                PreparedStatement statement = connection.prepareStatement(SQL_PRODUITS)) {
            statement.setQueryTimeout(15);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    Produit produit = mapperProduit(result);
                    String nom = produit.getNom() == null
                            ? "" : produit.getNom().toLowerCase(Locale.ROOT);
                    String description = produit.getDescription() == null
                            ? "" : produit.getDescription().toLowerCase(Locale.ROOT);
                    if (nom.contains(termeNormalise) || description.contains(termeNormalise)) {
                        resultats.add(produit);
                    }
                }
            }
        }
        return resultats;
    }

    private static List<Produit> rechercherOptimisee(String terme) throws SQLException {
        String sql = SQL_PRODUITS
                + " AND MATCH(p.nom, p.description) AGAINST (? IN BOOLEAN MODE)";
        List<Produit> resultats = new ArrayList<>();
        try (Connection connection = Connexion.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(15);
            statement.setString(1, "+" + terme + "*");
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    resultats.add(mapperProduit(result));
                }
            }
        }
        return resultats;
    }

    private static Produit mapperProduit(ResultSet result) throws SQLException {
        Produit produit = new Produit();
        produit.setId(result.getInt("id"));
        produit.setNom(result.getString("nom"));
        produit.setDescription(result.getString("description"));
        produit.setCategorieId(result.getInt("categorie_id"));
        produit.setPrix(result.getDouble("prix"));
        produit.setStock(result.getInt("stock"));
        produit.setVendeurId(result.getInt("vendeur_id"));
        return produit;
    }

    private static void verifierDonnees(Connection connection, String runId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM produit WHERE nom LIKE ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(15);
            statement.setString(1, PeuplementBDD.prefixeProduits(runId) + "%");
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                if (result.getLong(1) == 0) {
                    throw new SQLException("Aucune donnee de benchmark pour le run-id " + runId);
                }
            }
        }
    }

    private static void afficherResultat(MesurePerformance.Resultat resultat) {
        System.out.printf(Locale.ROOT,
                "%s : ops=%d, erreurs=%d, debit=%.2f ops/s, p50=%.3f ms, "
                        + "p95=%.3f ms, p99=%.3f ms%n",
                resultat.mode(), resultat.operations(), resultat.erreurs(),
                resultat.debitOperationsSeconde(), resultat.latenceP50Ms(),
                resultat.latenceP95Ms(), resultat.latenceP99Ms());
        if (resultat.premiereErreur() != null) {
            System.err.println("Erreur de charge : " + resultat.premiereErreur());
        }
    }

    private static void afficherAide() {
        System.out.println("Usage: InjecteurCharge --run-id <uuid> --confirm "
                + "[--threads 1..10] [--duration-seconds 1..60] "
                + "[--warmup-seconds 0..5] [--think-time-ms 0..1000] "
                + "[--output target/j4-performance.csv]");
        System.out.println("Le programme compare baseline et FULLTEXT, uniquement sur la base locale marketplace.");
    }

    private record Options(
            String runId,
            int threads,
            int dureeSecondes,
            int echauffementSecondes,
            int thinkTimeMillis,
            java.nio.file.Path fichierCsv) {
        private static Options lire(String[] args) {
            String runId = null;
            int threads = THREADS_PAR_DEFAUT;
            int duree = DUREE_SECONDES_PAR_DEFAUT;
            int echauffement = ECHAUFFEMENT_SECONDES_PAR_DEFAUT;
            int thinkTime = THINK_TIME_MS_PAR_DEFAUT;
            java.nio.file.Path output = java.nio.file.Path.of("target", "j4-performance.csv");
            boolean confirme = false;

            for (int index = 0; index < args.length; index++) {
                String arg = args[index];
                if ("--confirm".equals(arg)) {
                    confirme = true;
                } else {
                    if (index + 1 >= args.length) {
                        throw new IllegalArgumentException("Valeur manquante pour " + arg);
                    }
                    String valeur = args[++index];
                    switch (arg) {
                        case "--run-id" -> runId = valeur;
                        case "--threads" -> threads = Integer.parseInt(valeur);
                        case "--duration-seconds" -> duree = Integer.parseInt(valeur);
                        case "--warmup-seconds" -> echauffement = Integer.parseInt(valeur);
                        case "--think-time-ms" -> thinkTime = Integer.parseInt(valeur);
                        case "--output" -> output = java.nio.file.Path.of(valeur);
                        default -> throw new IllegalArgumentException("Option inconnue : " + arg);
                    }
                }
            }

            if (!confirme) {
                throw new IllegalArgumentException("Ajoutez --confirm pour lancer la charge");
            }
            runId = PeuplementBDD.validerRunId(runId);
            if (threads < 1 || threads > MAX_THREADS) {
                throw new IllegalArgumentException("Le nombre de threads doit etre entre 1 et " + MAX_THREADS);
            }
            if (duree < 1 || duree > MAX_DUREE_SECONDES) {
                throw new IllegalArgumentException("La duree doit etre entre 1 et "
                        + MAX_DUREE_SECONDES + " secondes");
            }
            if (echauffement < 0 || echauffement > MAX_ECHAUFFEMENT_SECONDES) {
                throw new IllegalArgumentException("L'echauffement doit etre entre 0 et "
                        + MAX_ECHAUFFEMENT_SECONDES + " secondes");
            }
            if (thinkTime < 0 || thinkTime > 1000) {
                throw new IllegalArgumentException("Le think-time doit etre entre 0 et 1000 ms");
            }
            return new Options(runId, threads, duree, echauffement, thinkTime, output);
        }
    }
}
