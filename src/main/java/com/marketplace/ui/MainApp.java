package com.marketplace.ui;

import com.marketplace.dao.PanierDAO;
import com.marketplace.dao.ProduitDAO;
import com.marketplace.dao.TableauDeBordDAO;
import com.marketplace.dao.UtilisateurDAO;
import com.marketplace.modele.Panier;
import com.marketplace.modele.Produit;
import com.marketplace.modele.Utilisateur;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.DecimalFormat;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class MainApp extends JFrame {
    private final Color navy = new Color(23, 43, 77);
    private final Color accent = new Color(20, 150, 129);
    private final Color background = new Color(244, 247, 251);
    private final Color borderColor = new Color(224, 231, 239);
    private final Color muted = new Color(99, 115, 129);
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final UtilisateurDAO utilisateurDAO = new UtilisateurDAO();
    private final ProduitDAO produitDAO = new ProduitDAO();
    private final PanierDAO panierDAO = new PanierDAO();
    private final TableauDeBordDAO tableauDeBordDAO = new TableauDeBordDAO();
    private final DecimalFormat money = new DecimalFormat("#,##0.00");

    private Utilisateur utilisateur;
    private Panier panier;

    public MainApp() {
        setTitle("ISEP Marketplace");
        setSize(1100, 700);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        showLogin();
    }

    private void showLogin() {
        utilisateur = null;
        panier = null;

        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(background);
        JPanel form = new JPanel();
        form.setPreferredSize(new Dimension(420, 420));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(34, 45, 32, 45)));
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("ISEP MARKETPLACE");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(navy);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("Connexion à votre compte");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(muted);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField email = field();
        JPasswordField password = passwordField();

        JButton login = primaryButton("Se connecter");
        login.setMaximumSize(new Dimension(320, 46));
        login.setPreferredSize(new Dimension(320, 46));
        login.setAlignmentX(Component.LEFT_ALIGNMENT);
        JButton register = secondaryButton("Créer un compte");
        register.setMaximumSize(new Dimension(320, 44));
        register.setPreferredSize(new Dimension(320, 44));
        register.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(8));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(28));
        form.add(label("Adresse e-mail"));
        form.add(email);
        form.add(Box.createVerticalStrut(12));
        form.add(label("Mot de passe"));
        form.add(password);
        form.add(Box.createVerticalStrut(22));
        form.add(login);
        form.add(Box.createVerticalStrut(10));
        form.add(register);

        login.addActionListener(e -> login(email.getText(), password.getPassword()));
        register.addActionListener(e -> showRegistration());

        page.add(form);
        setContentPane(page);
    }

    private void showRegistration() {
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return utilisateurDAO.adminExiste();
            }

            @Override
            protected void done() {
                try {
                    showRegistrationForm(!get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("La vérification du compte administrateur a été interrompue.");
                } catch (ExecutionException ex) {
                    showError(messageAvecCause(
                            "Impossible de vérifier le compte administrateur.", ex));
                }
            }
        };
        worker.execute();
    }

    private void showRegistrationForm(boolean adminDisponible) {
        JTextField name = field();
        JTextField email = field();
        JPasswordField password = passwordField();
        JComboBox<String> role = adminDisponible
                ? new JComboBox<>(new String[]{"CLIENT", "VENDEUR", "ADMIN"})
                : new JComboBox<>(new String[]{"CLIENT", "VENDEUR"});

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 12));
        form.setBorder(new EmptyBorder(10, 10, 10, 10));
        form.add(label("Nom"));
        form.add(name);
        form.add(label("Adresse e-mail"));
        form.add(email);
        form.add(label("Mot de passe"));
        form.add(password);
        form.add(label("Type de compte"));
        form.add(role);

        int choice = JOptionPane.showConfirmDialog(this, form,
                "Créer un compte",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }
        String accountName = name.getText().trim();
        String accountEmail = email.getText().trim();
        char[] accountPassword = password.getPassword();
        if (accountName.isEmpty() || accountEmail.isEmpty() || accountPassword.length == 0) {
            Arrays.fill(accountPassword, '\0');
            showError("Tous les champs sont obligatoires.");
            return;
        }
        Utilisateur account = new Utilisateur(accountName, accountEmail,
                new String(accountPassword), (String) role.getSelectedItem());
        Arrays.fill(accountPassword, '\0');
        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                return utilisateurDAO.inscrire(account);
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        JOptionPane.showMessageDialog(MainApp.this,
                                "Compte créé. Vous pouvez maintenant vous connecter.");
                    } else {
                        showError("Les informations fournies ne permettent pas de créer le compte.");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("La création du compte a été interrompue.");
                } catch (ExecutionException ex) {
                    showError(messageAvecCause("Impossible de créer le compte.", ex));
                }
            }
        };
        worker.execute();
    }

    private void login(String email, char[] password) {
        if (email.isBlank() || password.length == 0) {
            Arrays.fill(password, '\0');
            showError("Veuillez remplir tous les champs.");
            return;
        }
        SwingWorker<Utilisateur, Void> worker = new SwingWorker<>() {
            @Override
            protected Utilisateur doInBackground() throws Exception {
                try {
                    return utilisateurDAO.authentifier(email, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
            }

            @Override
            protected void done() {
                try {
                    Utilisateur found = get();
                    if (found == null) {
                        showError("E-mail ou mot de passe incorrect.");
                    } else {
                        utilisateur = found;
                        showApplication();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("La connexion a été interrompue.");
                } catch (ExecutionException ex) {
                    showError(messageAvecCause("Connexion impossible.", ex));
                }
            }
        };
        worker.execute();
    }

    private void showApplication() {
        JPanel main = new JPanel(new BorderLayout());
        JPanel menu = new JPanel();
        menu.setPreferredSize(new Dimension(220, 0));
        menu.setBackground(navy);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(new EmptyBorder(25, 15, 20, 15));

        JLabel logo = new JLabel("ISEP MARKETPLACE");
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 17));
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        menu.add(logo);
        menu.add(Box.createVerticalStrut(35));

        addMenuButton(menu, "Tableau de bord", "accueil");
        addMenuButton(menu, "Catalogue", "catalogue");
        addMenuButton(menu, "Mon panier", "panier");
        if ("VENDEUR".equalsIgnoreCase(utilisateur.getRole())
                || "ADMIN".equalsIgnoreCase(utilisateur.getRole())) {
            addMenuButton(menu, "Mes produits", "vendeur");
        }
        if ("ADMIN".equalsIgnoreCase(utilisateur.getRole())) {
            addMenuButton(menu, "Administration", "admin");
        }
        menu.add(Box.createVerticalGlue());

        JButton logout = secondaryButton("Déconnexion");
        logout.setMaximumSize(new Dimension(190, 42));
        logout.addActionListener(e -> showLogin());
        menu.add(logout);

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(Color.WHITE);
        JLabel welcome = new JLabel("Bienvenue, " + utilisateur.getNom());
        welcome.setFont(new Font("Segoe UI", Font.BOLD, 19));
        JLabel role = new JLabel(utilisateur.getRole());
        role.setForeground(accent.darker());
        role.setOpaque(true);
        role.setBackground(new Color(229, 246, 242));
        role.setBorder(new EmptyBorder(6, 12, 6, 12));
        top.add(welcome, BorderLayout.WEST);
        top.add(role, BorderLayout.EAST);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, borderColor),
                new EmptyBorder(15, 25, 15, 25)));

        content.removeAll();
        content.setBackground(background);
        content.add(createDashboard(), "accueil");
        content.add(createCatalog(), "catalogue");
        content.add(createCart(), "panier");
        content.add(createSeller(), "vendeur");
        if ("ADMIN".equalsIgnoreCase(utilisateur.getRole())) {
            content.add(createAdmin(), "admin");
        }

        JPanel center = new JPanel(new BorderLayout());
        center.add(top, BorderLayout.NORTH);
        center.add(content, BorderLayout.CENTER);
        main.add(menu, BorderLayout.WEST);
        main.add(center, BorderLayout.CENTER);
        setContentPane(main);
        cards.show(content, "accueil");
        revalidate();
        repaint();
    }

    private void addMenuButton(JPanel menu, String text, String card) {
        JButton button = new JButton(text);
        button.setMaximumSize(new Dimension(190, 44));
        button.setAlignmentX(Component.CENTER_ALIGNMENT);
        button.setBackground(new Color(32, 54, 86));
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(new Color(43, 70, 108));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(new Color(32, 54, 86));
            }
        });
        button.addActionListener(e -> cards.show(content, card));
        menu.add(button);
        menu.add(Box.createVerticalStrut(8));
    }

    private JPanel createDashboard() {
        JPanel page = page("Tableau de bord");
        JPanel center = new JPanel(new BorderLayout(10, 15));
        center.setBackground(background);

        JLabel greeting = new JLabel(
                "Bonjour " + utilisateur.getNom() + ", voici un résumé de votre espace.");
        greeting.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        JLabel status = new JLabel("Chargement des indicateurs...");
        status.setForeground(new Color(90, 100, 115));

        JPanel cards = new JPanel(new GridLayout(2, 2, 15, 15));
        cards.setBackground(background);
        cards.add(createStatCard("Chargement...", "—", ""));

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        toolbar.setBackground(background);
        JButton refresh = secondaryButton("Actualiser");
        refresh.addActionListener(e -> loadDashboard(cards, status));
        toolbar.add(refresh);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setBackground(background);
        top.add(greeting, BorderLayout.NORTH);
        top.add(status, BorderLayout.SOUTH);
        center.add(top, BorderLayout.NORTH);
        center.add(cards, BorderLayout.CENTER);
        center.add(toolbar, BorderLayout.SOUTH);
        page.add(center, BorderLayout.CENTER);

        loadDashboard(cards, status);
        return page;
    }

    private JPanel createStatCard(String title, String value, String description) {
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createLineBorder(borderColor));
        card.setLayout(new BorderLayout());

        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 14));
        heading.setForeground(muted);
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 28));
        number.setForeground(accent.darker());
        JLabel details = new JLabel(description);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        details.setForeground(muted);

        JPanel body = new JPanel();
        body.setBackground(Color.WHITE);
        body.setBorder(new EmptyBorder(18, 20, 18, 20));
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.add(heading);
        body.add(Box.createVerticalStrut(12));
        body.add(number);
        body.add(Box.createVerticalStrut(6));
        body.add(details);

        JPanel marker = new JPanel();
        marker.setBackground(accent);
        marker.setPreferredSize(new Dimension(5, 0));
        card.add(marker, BorderLayout.WEST);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void loadDashboard(JPanel cards, JLabel status) {
        status.setText("Mise à jour des indicateurs...");
        SwingWorker<List<TableauDeBordDAO.Indicateur>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<TableauDeBordDAO.Indicateur> doInBackground() throws Exception {
                return tableauDeBordDAO.charger(utilisateur.getId(), utilisateur.getRole());
            }

            @Override
            protected void done() {
                try {
                    List<TableauDeBordDAO.Indicateur> indicateurs = get();
                    cards.removeAll();
                    for (TableauDeBordDAO.Indicateur indicateur : indicateurs) {
                        cards.add(createStatCard(indicateur.titre(),
                                String.format("%,d", indicateur.valeur()),
                                indicateur.description()));
                    }
                    status.setText("Données actualisées.");
                    cards.revalidate();
                    cards.repaint();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    status.setText("Actualisation interrompue.");
                } catch (ExecutionException ex) {
                    status.setText(messageAvecCause("Impossible de charger le tableau de bord.", ex));
                }
            }
        };
        worker.execute();
    }

    private JPanel createCatalog() {
        JPanel page = page("Catalogue des produits");
        JTextField search = field();
        search.setMaximumSize(new Dimension(260, 38));
        JButton searchButton = primaryButton("Rechercher");
        JButton addButton = primaryButton("Ajouter au panier");

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.setBackground(background);
        toolbar.add(new JLabel("Produit :"));
        toolbar.add(search);
        toolbar.add(searchButton);
        toolbar.add(addButton);

        String[] columns = {"ID", "Produit", "Prix (FCFA)", "Stock"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styleTable(table);

        searchButton.addActionListener(e -> loadCatalog(model, search.getText().trim()));
        addButton.addActionListener(e -> addSelectedToCart(table, model));
        loadCatalog(model, "");

        page.add(toolbar, BorderLayout.NORTH);
        page.add(tableScrollPane(table), BorderLayout.CENTER);
        return page;
    }

    private void loadCatalog(DefaultTableModel model, String search) {
        model.setRowCount(0);
        SwingWorker<List<Produit>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Produit> doInBackground() throws Exception {
                return produitDAO.listerProduits();
            }

            @Override
            protected void done() {
                try {
                    for (Produit p : get()) {
                        if (search.isEmpty()
                                || p.getNom().toLowerCase().contains(search.toLowerCase())) {
                            model.addRow(new Object[]{
                                    p.getId(), p.getNom(),
                                    money.format(p.getPrix()), p.getStock()
                            });
                        }
                    }
                } catch (Exception ex) {
                    showError("Impossible de charger le catalogue.");
                }
            }
        };
        worker.execute();
    }

    private void addSelectedToCart(JTable table, DefaultTableModel model) {
        int row = table.getSelectedRow();
        if (row < 0) {
            showError("Sélectionnez un produit.");
            return;
        }
        int productId = (Integer) model.getValueAt(row, 0);
        SwingWorker<Panier, Void> worker = new SwingWorker<>() {
            @Override
            protected Panier doInBackground() {
                Panier userCart = panierDAO.getPanierByClient(utilisateur.getId());
                if (userCart != null) {
                    panierDAO.ajouterProduit(userCart.getId(), productId);
                    return panierDAO.getPanierByClient(utilisateur.getId());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    panier = get();
                    if (panier == null) {
                        showError("Impossible d'ajouter le produit au panier.");
                    } else {
                        JOptionPane.showMessageDialog(MainApp.this,
                                "Produit ajouté au panier.");
                    }
                } catch (Exception ex) {
                    showError("Impossible d'ajouter le produit.");
                }
            }
        };
        worker.execute();
    }

    private JPanel createCart() {
        JPanel page = page("Mon panier");
        String[] columns = {"Produit", "Quantité", "Prix unitaire", "Total"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(model);
        styleTable(table);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setBackground(background);
        JButton refresh = secondaryButton("Actualiser");
        JButton remove = secondaryButton("Retirer");
        JButton clear = secondaryButton("Vider");
        actions.add(refresh);
        actions.add(remove);
        actions.add(clear);

        refresh.addActionListener(e -> loadCart(model));
        remove.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                String productName = (String) model.getValueAt(row, 0);
                Produit selected = null;
                if (panier != null) {
                    for (Produit product : panier.getProduits()) {
                        if (product.getNom().equals(productName)) {
                            selected = product;
                            break;
                        }
                    }
                }
                if (selected != null) {
                    removeFromCart(selected.getId(), model);
                } else {
                    showError("Produit introuvable dans le panier.");
                }
            } else {
                showError("Sélectionnez un produit.");
            }
        });
        clear.addActionListener(e -> clearCart(model));
        loadCart(model);

        page.add(actions, BorderLayout.NORTH);
        page.add(tableScrollPane(table), BorderLayout.CENTER);
        return page;
    }

    private void loadCart(DefaultTableModel model) {
        model.setRowCount(0);
        SwingWorker<Panier, Void> worker = new SwingWorker<>() {
            @Override
            protected Panier doInBackground() {
                return panierDAO.getPanierByClient(utilisateur.getId());
            }

            @Override
            protected void done() {
                try {
                    panier = get();
                    if (panier == null) {
                        showError("Impossible de charger le panier.");
                        return;
                    }
                    for (Produit p : panier.getProduits()) {
                        int quantity = panier.getQuantite(p.getId());
                        model.addRow(new Object[]{
                                p.getNom(), quantity,
                                money.format(p.getPrix()) + " FCFA",
                                money.format(p.getPrix() * quantity) + " FCFA"
                        });
                    }
                } catch (Exception ex) {
                    showError("Impossible de charger le panier.");
                }
            }
        };
        worker.execute();
    }

    private void removeFromCart(int productId, DefaultTableModel model) {
        if (panier == null) return;
        if (panierDAO.retirerProduit(panier.getId(), productId)) {
            loadCart(model);
        } else {
            showError("Impossible de retirer le produit.");
        }
    }

    private void clearCart(DefaultTableModel model) {
        if (panier == null) return;
        if (panierDAO.viderPanier(panier.getId())) {
            loadCart(model);
        } else {
            showError("Impossible de vider le panier.");
        }
    }

    private JPanel createSeller() {
        JPanel page = page("Mes produits");
        JLabel text = new JLabel("Gestion des produits réservée aux vendeurs.");
        text.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        text.setBorder(new EmptyBorder(20, 10, 10, 10));
        page.add(text, BorderLayout.CENTER);
        return page;
    }

    private JPanel createAdmin() {
        JPanel page = page("Administration");
        JPanel details = new JPanel(new GridLayout(0, 1, 8, 8));
        details.setBackground(Color.WHITE);
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(24, 24, 24, 24)));
        JLabel status = new JLabel("Session administrateur active");
        status.setFont(new Font("Segoe UI", Font.BOLD, 18));
        status.setForeground(navy);
        details.add(status);
        details.add(new JLabel("Nom : " + utilisateur.getNom()));
        details.add(new JLabel("Adresse e-mail : " + utilisateur.getEmail()));
        details.add(new JLabel("Rôle : " + utilisateur.getRole()));
        page.add(details, BorderLayout.CENTER);
        return page;
    }

    private JPanel page(String title) {
        JPanel panel = new JPanel(new BorderLayout(15, 20));
        panel.setBackground(background);
        panel.setBorder(new EmptyBorder(25, 25, 25, 25));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 24));
        heading.setForeground(navy);
        panel.add(heading, BorderLayout.NORTH);
        return panel;
    }

    private JTextField field() {
        JTextField field = new JTextField();
        field.setMaximumSize(new Dimension(320, 42));
        field.setPreferredSize(new Dimension(320, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(new Color(250, 252, 254));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(8, 10, 8, 10)));
        field.setCaretColor(accent);
        return field;
    }

    private JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        field.setMaximumSize(new Dimension(320, 42));
        field.setPreferredSize(new Dimension(320, 42));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(new Color(250, 252, 254));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(8, 10, 8, 10)));
        field.setCaretColor(accent);
        return field;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 13));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(accent);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 16, 10, 16));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(accent.darker());
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(accent);
            }
        });
        return button;
    }

    private JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(Color.WHITE);
        button.setForeground(navy);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                new EmptyBorder(9, 15, 9, 15)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(38);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(navy);
        table.setSelectionBackground(new Color(224, 243, 239));
        table.setSelectionForeground(navy);
        table.setGridColor(borderColor);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        javax.swing.table.JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setBackground(navy);
        header.setForeground(Color.WHITE);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 40));
        header.setReorderingAllowed(false);
    }

    private JScrollPane tableScrollPane(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(borderColor));
        scrollPane.getViewport().setBackground(Color.WHITE);
        return scrollPane;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Marketplace",
                JOptionPane.ERROR_MESSAGE);
    }

    private String messageAvecCause(String message, Throwable erreur) {
        Throwable cause = erreur;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null
                ? message
                : message + "\n" + cause.getMessage();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainApp().setVisible(true));
    }
}
