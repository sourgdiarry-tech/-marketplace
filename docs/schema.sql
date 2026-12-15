CREATE DATABASE IF NOT EXISTS marketplace;
USE marketplace;

CREATE TABLE utilisateur (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  mot_de_passe_hache VARCHAR(255) NOT NULL,
  sel VARCHAR(64) NOT NULL,
  role ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL,
  admin_unique TINYINT GENERATED ALWAYS AS (
    CASE WHEN role = 'ADMIN' THEN 1 ELSE NULL END
  ) STORED,
  telephone VARCHAR(20),
  adresse VARCHAR(255),
  est_actif BOOLEAN DEFAULT TRUE,
  date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_utilisateur_admin_unique (admin_unique)
);

CREATE TABLE categorie (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  description TEXT
);

CREATE TABLE produit (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(150) NOT NULL,
  description TEXT,
  prix DECIMAL(10,2) NOT NULL,
  stock INT DEFAULT 0,
  vendeur_id INT NOT NULL,
  categorie_id INT,
  date_creation DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (vendeur_id) REFERENCES utilisateur(id),
  FOREIGN KEY (categorie_id) REFERENCES categorie(id)
);

CREATE TABLE panier (
  id INT AUTO_INCREMENT PRIMARY KEY,
  client_id INT NOT NULL UNIQUE,
  FOREIGN KEY (client_id) REFERENCES utilisateur(id)
);

CREATE TABLE panier_produit (
  panier_id INT,
  produit_id INT,
  quantite INT DEFAULT 1,
  PRIMARY KEY (panier_id, produit_id),
  FOREIGN KEY (panier_id) REFERENCES panier(id),
  FOREIGN KEY (produit_id) REFERENCES produit(id)
);

CREATE TABLE offre (
  id INT AUTO_INCREMENT PRIMARY KEY,
  produit_id INT NOT NULL,
  acheteur_id INT NOT NULL,
  prix_propose DECIMAL(10,2) NOT NULL,
  statut ENUM('EN_ATTENTE','ACCEPTEE','REFUSEE') DEFAULT 'EN_ATTENTE',
  date_offre DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (produit_id) REFERENCES produit(id),
  FOREIGN KEY (acheteur_id) REFERENCES utilisateur(id)
);

CREATE TABLE commande (
  id INT AUTO_INCREMENT PRIMARY KEY,
  numero VARCHAR(50) NOT NULL UNIQUE,
  date_commande DATETIME DEFAULT CURRENT_TIMESTAMP,
  montant_total DECIMAL(10,2) NOT NULL,
  statut ENUM('EN_ATTENTE','VALIDEE','PAYEE','EXPEDIEE','LIVREE','ANNULEE') DEFAULT 'EN_ATTENTE',
  acheteur_id INT NOT NULL,
  vendeur_id INT NOT NULL,
  FOREIGN KEY (acheteur_id) REFERENCES utilisateur(id),
  FOREIGN KEY (vendeur_id) REFERENCES utilisateur(id)
);

CREATE TABLE paiement (
  id INT AUTO_INCREMENT PRIMARY KEY,
  commande_id INT NOT NULL,
  montant DECIMAL(10,2) NOT NULL,
  methode VARCHAR(50),
  statut ENUM('EN_ATTENTE','REUSSI','ECHEC') DEFAULT 'EN_ATTENTE',
  date_paiement DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (commande_id) REFERENCES commande(id)
);

CREATE TABLE avis (
  id INT AUTO_INCREMENT PRIMARY KEY,
  produit_id INT NOT NULL,
  auteur_id INT NOT NULL,
  note INT CHECK (note BETWEEN 1 AND 5),
  commentaire TEXT,
  date_avis DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (produit_id) REFERENCES produit(id),
  FOREIGN KEY (auteur_id) REFERENCES utilisateur(id)
);