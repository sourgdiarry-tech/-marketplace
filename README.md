# MARKETPLACE

## 1. Présentation du projet

Marketplace est une plateforme permettant aux utilisateurs de consulter des produits, de passer des commandes et d'effectuer des paiements. Elle facilite également la gestion des produits, des offres et des commandes.

## 2. Membres du binôme

- Khady Diallo
- Dairry Soung

## 3. Prérequis

Pour installer et exécuter le projet, il faut disposer de :

- JDK 21 ou la version utilisée par le projet.
- Apache Maven.
- MySQL Server.
- Un environnement de développement Java (VS Code ).

## 4. Installation du projet

Récupérer le dépôt :

```bash
git clone https://github.com/sourgdiarry-tech/-marketplace.git
cd marketplace
```

## 5. Création de la base de données

Dans MySQL, exécuter les fichiers dans cet ordre :

1. `schema.sql` : création de la base et des tables.
2. `data.sql` : insertion des données de test.

Exemple :

```bash
mysql -u root -p < schema.sql
mysql -u root -p marketplace < data.sql
```

## 6. Configuration de la connexion

Créer le fichier `config.properties` dans `src/main/resources/`.

Exemple :

```properties
db.url=jdbc:mysql://localhost:3306/marketplace
db.user=root
db.password=VOTRE_MOT_DE_PASSE(prive)
```

 Ne jamais publier le vrai mot de passe sur GitHub.

## 7. Compilation

```bash
mvn clean compile
```

## 8. Exécution des tests

```bash
mvn test
```

## 9. Lancement du projet

La commande dépend de la classe principale configurée dans le projet.

Exemple si le projet utilise le plugin Maven Exec :
Nous on'a utiler mvn  

```bash
mvn exec:java
```

Lors de l'inscription, le rôle ADMIN est proposé uniquement si aucun administrateur
n'existe encore dans la base. Aucun identifiant administrateur par défaut n'est intégré
au code. Une fois connecté, le compte ADMIN dispose de l'entrée « Administration » dans
le menu. L'application sérialise les créations de compte ADMIN et la base impose également
une contrainte d'unicité. Les nouveaux mots de passe sont stockés sous forme hachée.
Pour une base créée avant cette modification, vérifier qu'il
n'existe qu'un seul ADMIN puis exécuter `docs/unique-admin-migration.sql` une fois.

## 10. Comptes de test

Les comptes de démonstration sont ceux créés dans `data.sql`.

| Rôle | Identifiant | Mot de passe |
|---|---|---|
| Administrateur | À compléter | À compléter |
| Vendeur | À compléter | À compléter |
| Acheteur | À compléter | À compléter |

## 11. Documentation

Le dossier `docs/` contient :

- Les diagrammes UML.
- Le modèle relationnel.
- Le rapport de performance.
- Les captures d'écran de l'application.

## 12. Répartition du travail

La répartition de nos tâches entre (Khady Diallo et Dairry Soung ) est renseignée selon les réalisations effectives de chaque membre.

## 13. Technologies utilisées

- Java
- JDBC
- Maven
- MySQL
- Git et GitHub

## 14. Auteurs

Projet réalisé en binôme par :

- Khady Diallo
- Dairry Soung

