package ma.ensa.reservation.client;

import ma.ensa.reservation.network.Request;
import ma.ensa.reservation.network.Response;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static ma.ensa.reservation.network.Request.Operation.*;

public class FenetreReservation extends JFrame {

    private static final String[] COL_SALLES = {
            "ID", "Nom", "Type", "Capacité", "Disponibilité"
    };

    private ReservationClient client;
    private String role;
    private String nom;
    private String[][] salles = {};
    private String[][] reservations = {};

    private final JTable tableSalles = new JTable();
    private final JTable tableReservations = new JTable();
    private static final Color FOND = new Color(241,245,249), NAV = new Color(15,23,42), ACCENT = new Color(37,99,235), ENCRE = new Color(30,41,59);
    private final JLabel[] chiffres = {new JLabel("0"), new JLabel("0"), new JLabel("0"), new JLabel("0")};
    private final JTable prochaines = new JTable();
    private final JComboBox<String> statut = new JComboBox<>(new String[]{"Tous les statuts", "CONFIRMEE", "ANNULEE"});
    private final JTextField filtreDate = new JTextField(10);
    private final JPanel cartes = new JPanel(new GridLayout(1,4,12,12));
    private final JPanel pages = new JPanel(new CardLayout());
    private final JLabel titrePage = new JLabel("Tableau de bord");
    private final JLabel bilan = new JLabel(" ");
    private final JLabel identite = new JLabel();
    private final JProgressBar occupation = new JProgressBar(0,100);
    private final java.util.List<JButton> navigation = new java.util.ArrayList<>();
    private final JLabel etat = new JLabel(" ");
    private final JTextField recherche = new JTextField(22);
    private TableRowSorter<DefaultTableModel> tri;
    private boolean occupe;

    public FenetreReservation() {
        super("walid3334");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 650));
        setSize(1200, 740);
        styliserTable(tableSalles); styliserTable(tableReservations); styliserTable(prochaines);
        statut.addActionListener(e -> filtrer());
        filtreDate.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                fermerConnexion();
            }
        });

        recherche.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filtrer(); }
            public void removeUpdate(DocumentEvent e) { filtrer(); }
            public void changedUpdate(DocumentEvent e) { filtrer(); }
        });

        login();
    }

    private void login() {
        JTextField email = new JTextField(24);
        JPasswordField mdp = new JPasswordField(24);
        JTextField hote = new JTextField(System.getProperty("reservation.host", "127.0.0.1"), 24);
        JPanel formulaire = new JPanel(new GridLayout(0, 1, 8, 8));
        formulaire.setBackground(Color.WHITE);
        formulaire.setBorder(BorderFactory.createEmptyBorder(30,38,30,38));
        JLabel titre = new JLabel("Bienvenue"); titre.setFont(new Font("SansSerif", Font.BOLD, 28));
        formulaire.add(titre); formulaire.add(new JLabel("Connectez-vous à votre espace de réservation."));
        formulaire.add(new JLabel("Adresse du serveur")); formulaire.add(hote);
        formulaire.add(new JLabel("Email")); formulaire.add(email);
        formulaire.add(new JLabel("Mot de passe")); formulaire.add(mdp);
        char masque = mdp.getEchoChar();
        JCheckBox visible = new JCheckBox("Afficher le mot de passe"); visible.setOpaque(false);
        visible.addActionListener(e -> mdp.setEchoChar(visible.isSelected() ? (char)0 : masque));
        formulaire.add(visible);
        JButton entrer = bouton("Se connecter", () -> {
            String adresse = email.getText().trim();
            String secret = new String(mdp.getPassword());
            String serveur = hote.getText().trim();
            if (adresse.isEmpty() || secret.isEmpty() || serveur.isEmpty()) {
                message("Saisissez votre email et votre mot de passe.");
                return;
            }

            travail(() -> {
                if (client == null) {
                    client = new ReservationClient(serveur, 5000);
                }
                return appeler(Request.login(adresse, secret));
            }, reponse -> {
                nom = reponse.message();
                role = reponse.role();
                mdp.setText("");
                accueil();
                actualiser();
            });
        });

        formulaire.add(entrer);
        JPanel centre = new JPanel(new GridBagLayout()); centre.setBackground(FOND);
        centre.add(formulaire);
        JPanel ecran = new JPanel(new GridLayout(1,2));
        JPanel marque = new JPanel(new GridBagLayout()); marque.setBackground(NAV);
        JLabel branding = new JLabel("<html><span style='font-size:30pt;color:white'>walid3334<span style='color:#60a5fa'>.</span></span><br><br><span style='color:#cbd5e1;font-size:13pt'>Gestion intelligente des salles<br>ENSA • Espace de réservation</span></html>");
        marque.add(branding); ecran.add(marque); ecran.add(centre);
        setContentPane(ecran);
        getRootPane().setDefaultButton(entrer);
        revalidate();
        repaint();
    }

    private void accueil() {
        getRootPane().setDefaultButton(null);
        JPanel principal = new JPanel(new BorderLayout()); principal.setBackground(FOND);
        JPanel sidebar = new JPanel(); sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(NAV); sidebar.setPreferredSize(new Dimension(220,0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24,16,20,16));
        JLabel branding = new JLabel("<html><span style='font-size:30pt;color:white'>walid3334<span style='color:#60a5fa'>.</span></span><br><br><span style='color:#cbd5e1;font-size:13pt'>Gestion intelligente des salles<br>ENSA • Espace de réservation</span></html>");
        JLabel marque = new JLabel("walid3334");
        marque.setForeground(Color.WHITE);
        marque.setFont(new Font("SansSerif", Font.BOLD, 28));
        marque.setAlignmentX(Component.LEFT_ALIGNMENT);
        String[] noms = {"Salles en service", "Réservations confirmées", "Réservations annulées", "Total réservations"};
        for (int i=0;i<noms.length;i++) {
            JPanel carte = panneau(); carte.setLayout(new BorderLayout(0,12));
            JLabel label = new JLabel("<html>"+noms[i]+"</html>"); label.setForeground(new Color(71,85,105));
            chiffres[i].setFont(new Font("SansSerif",Font.BOLD,32)); chiffres[i].setForeground(i==2 ? new Color(180,83,9) : ACCENT);
            carte.add(label,BorderLayout.NORTH); carte.add(chiffres[i],BorderLayout.CENTER); cartes.add(carte);
        }
        JPanel dashboard = new JPanel(new BorderLayout(12,16)); dashboard.setOpaque(false);
        JPanel resume = new JPanel(new BorderLayout(0,12)); resume.setOpaque(false);
        resume.add(cartes,BorderLayout.CENTER);
        JPanel graphique = panneau(); graphique.setLayout(new BorderLayout(0,8));
        graphique.add(new JLabel("Taux de salles en service"),BorderLayout.NORTH);
        occupation.setStringPainted(true); occupation.setForeground(ACCENT); graphique.add(occupation,BorderLayout.CENTER);
        graphique.add(bilan,BorderLayout.SOUTH); resume.add(graphique,BorderLayout.SOUTH);
        dashboard.add(resume,BorderLayout.NORTH);
        JPanel aVenir = panneau(); aVenir.setLayout(new BorderLayout(0,12));
        JLabel prochainTitre = new JLabel("Prochaines réservations confirmées"); prochainTitre.setFont(prochainTitre.getFont().deriveFont(Font.BOLD,16f));
        aVenir.add(prochainTitre,BorderLayout.NORTH); aVenir.add(new JScrollPane(prochaines),BorderLayout.CENTER); dashboard.add(aVenir,BorderLayout.CENTER);
        ajouterPage(sidebar,"Tableau de bord",dashboard);
        JPanel panneauReservations = panneau(); panneauReservations.setLayout(new BorderLayout(0,12));
        JPanel barreRecherche = new JPanel(new FlowLayout(FlowLayout.LEFT,8,4)); barreRecherche.setOpaque(false);
        barreRecherche.add(new JLabel("Recherche")); barreRecherche.add(recherche); barreRecherche.add(statut);
        barreRecherche.add(new JLabel("Date")); barreRecherche.add(filtreDate); filtreDate.setToolTipText("AAAA-MM-JJ");
        panneauReservations.add(barreRecherche,BorderLayout.NORTH);
        panneauReservations.add(new JScrollPane(tableReservations),BorderLayout.CENTER);
        JPanel commandes = new JPanel(new GridLayout(2,4,8,8)); commandes.setOpaque(false);
        commandes.add(bouton("Ajouter", () -> formulaireReservation(false)));
        commandes.add(bouton("Modifier", () -> formulaireReservation(true)));
        commandes.add(bouton("Annuler", () -> actionSelection(false, ANNULER_RESERVATION)));
        commandes.add(bouton("Supprimer", () -> actionSelection(false, SUPPRIMER_RESERVATION)));
        commandes.add(bouton("Exporter CSV", () -> fichier("csv")));
        commandes.add(bouton("Sauvegarder", () -> fichier("bin")));
        commandes.add(bouton("Lire sauvegarde", () -> fichier("lire")));
        commandes.add(bouton("Réinitialiser filtres", () -> {recherche.setText(""); statut.setSelectedIndex(0); filtreDate.setText("");}));
        panneauReservations.add(commandes,BorderLayout.SOUTH); ajouterPage(sidebar,"Réservations",panneauReservations);
        JPanel panneauSalles = panneau(); panneauSalles.setLayout(new BorderLayout(0,12));
        panneauSalles.add(new JScrollPane(tableSalles),BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT)); actions.setOpaque(false);
        actions.add(bouton("Vérifier un créneau",this::verifierDisponibilite));
        if ("ADMIN".equals(role)) {
            actions.add(bouton("Ajouter une salle", () -> formulaireSalle(false)));
            actions.add(bouton("Modifier la salle", () -> formulaireSalle(true)));
            actions.add(bouton("Supprimer la salle", () -> actionSelection(true, SUPPRIMER_SALLE)));
        }
        panneauSalles.add(actions,BorderLayout.SOUTH); ajouterPage(sidebar,"Salles",panneauSalles);
        sidebar.add(Box.createVerticalGlue());
        JButton sortie = bouton("Déconnexion", () -> { fermerConnexion(); salles=new String[0][]; reservations=new String[0][]; nom=null; role=null; tri=null; login(); });
        sortie.setAlignmentX(Component.LEFT_ALIGNMENT); sortie.setMaximumSize(new Dimension(Integer.MAX_VALUE,40)); sidebar.add(sortie);
        JPanel contenu = new JPanel(new BorderLayout(0,16)); contenu.setBackground(FOND); contenu.setBorder(BorderFactory.createEmptyBorder(22,24,16,24));
        JPanel haut = new JPanel(new BorderLayout()); haut.setOpaque(false);
        titrePage.setFont(new Font("SansSerif",Font.BOLD,26)); titrePage.setForeground(ENCRE);
        haut.add(titrePage,BorderLayout.WEST);
        JPanel compte = new JPanel(new FlowLayout(FlowLayout.RIGHT,12,0)); compte.setOpaque(false);
        identite.setText(nom+"  |  "+role); compte.add(identite); compte.add(bouton("Actualiser",this::actualiser)); haut.add(compte,BorderLayout.EAST);
        pages.setOpaque(false); contenu.add(haut,BorderLayout.NORTH); contenu.add(pages,BorderLayout.CENTER);
        etat.setText("Connecté au serveur"); etat.setForeground(new Color(71,85,105)); contenu.add(etat,BorderLayout.SOUTH);
        principal.add(sidebar,BorderLayout.WEST); principal.add(contenu,BorderLayout.CENTER);
        setContentPane(principal); afficherPage("Tableau de bord"); revalidate(); repaint();
    }

    private static JPanel panneau() {
        JPanel p = new JPanel(); p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(226,232,240)), BorderFactory.createEmptyBorder(16,16,16,16))); return p;
    }
    private void ajouterPage(JPanel sidebar, String nomPage, JPanel page) {
        pages.add(page,nomPage);
        JButton b=bouton(nomPage,()->afficherPage(nomPage)); b.setHorizontalAlignment(SwingConstants.LEFT); b.setAlignmentX(Component.LEFT_ALIGNMENT); b.setMaximumSize(new Dimension(Integer.MAX_VALUE,44));
        navigation.add(b); sidebar.add(b); sidebar.add(Box.createVerticalStrut(8));
    }
    private void afficherPage(String page) {
        ((CardLayout)pages.getLayout()).show(pages,page); titrePage.setText(page);
        for(JButton b:navigation) b.setBackground(b.getText().equals(page)?ACCENT:new Color(30,41,59));
    }
    private static void styliserTable(JTable t) {
        t.setRowHeight(34); t.setFillsViewportHeight(true); t.setShowGrid(false); t.setIntercellSpacing(new Dimension(0,1));
        t.setSelectionBackground(new Color(219,234,254)); t.setSelectionForeground(ENCRE); t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setReorderingAllowed(false); t.getTableHeader().setBackground(new Color(226,232,240));
        t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable table,Object value,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(table,value,selected,focus,row,col);
                if(!selected){ setBackground(row%2==0?Color.WHITE:new Color(248,250,252)); setForeground(ENCRE); }
                if("CONFIRMEE".equals(value)||"En service".equals(value)) setForeground(new Color(21,128,61));
                if("ANNULEE".equals(value)||"Hors service".equals(value)) setForeground(new Color(185,28,28));
                setBorder(BorderFactory.createEmptyBorder(0,8,0,8)); return this;
            }
        });
    }
    private void verifierDisponibilite() {
        String[] salle=selection(true); if(salle==null)return;
        JTextField date=new JTextField(LocalDate.now().toString()), debut=new JTextField("09:00"), fin=new JTextField("10:00");
        JPanel p=new JPanel(new GridLayout(0,2,8,8)); champ(p,"Date (AAAA-MM-JJ)",date); champ(p,"Début (HH:mm)",debut); champ(p,"Fin (HH:mm)",fin);
        if(!confirmer(p,"Disponibilité : "+salle[1]))return;
        Request r=Request.reservation(DISPONIBILITE,0,Integer.parseInt(salle[0]),date.getText().trim(),debut.getText().trim(),fin.getText().trim(),"");
        travail(()->appeler(r), rep->message(rep.message()));
    }

    private Response appeler(Request demande) throws IOException {
        Response reponse = client.envoyer(demande);
        if (!reponse.succes()) {
            throw new IllegalStateException(reponse.message());
        }
        return reponse;
    }

    private record Donnees(String[][] salles, String[][] reservations) {}

    private Donnees charger() throws IOException {
        return new Donnees(
                appeler(Request.simple(SALLES, 0)).lignes(),
                appeler(Request.simple(RESERVATIONS, 0)).lignes()
        );
    }

    private void actualiser() {
        travail(this::charger, this::afficher);
    }

    private void afficher(Donnees donnees) {
        salles = donnees.salles();
        reservations = donnees.reservations();

        tableSalles.setModel(modele(salles, COL_SALLES));
        tableSalles.setAutoCreateRowSorter(true);

        DefaultTableModel modele = modele(reservations, FichiersReservation.COLONNES);
        tableReservations.setModel(modele);
        tri = new TableRowSorter<>(modele);
        tableReservations.setRowSorter(tri);
        filtrer();

        long actives = Arrays.stream(reservations)
                .filter(r -> "CONFIRMEE".equals(r[7])).count();
        long enService = Arrays.stream(salles)
                .filter(s -> "En service".equals(s[4])).count();

        chiffres[0].setText(enService+" / "+salles.length);
        chiffres[1].setText(String.valueOf(actives)); chiffres[2].setText(String.valueOf(reservations.length-actives)); chiffres[3].setText(String.valueOf(reservations.length));
        occupation.setValue(salles.length==0?0:(int)Math.round(100.0*enService/salles.length));
        bilan.setText("Statistiques des réservations visibles • "+(salles.length-enService)+" salle(s) hors service");
        String[][] futures=Arrays.stream(reservations).filter(r->"CONFIRMEE".equals(r[7]) && (r[3].compareTo(LocalDate.now().toString())>0 || (r[3].equals(LocalDate.now().toString()) && java.time.LocalTime.parse(r[5]).isAfter(java.time.LocalTime.now()))))
            .sorted(java.util.Comparator.<String[],String>comparing(r->r[3]).thenComparing(r->r[4])).limit(12)
            .map(r->new String[]{r[2],r[3],r[4],r[5],r[6]}).toArray(String[][]::new);
        prochaines.setModel(modele(futures,new String[]{"Salle","Date","Début","Fin","Motif"}));
        if(tableReservations.getColumnModel().getColumnCount()==9) tableReservations.removeColumn(tableReservations.getColumnModel().getColumn(8));

    }

    private static DefaultTableModel modele(String[][] lignes, String[] colonnes) {
        return new DefaultTableModel(lignes, colonnes) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void filtrer() {
        if (tri != null) {
            String texte = recherche.getText().trim();
            java.util.List<RowFilter<Object,Object>> filtres=new java.util.ArrayList<>();
            if(!texte.isEmpty()) filtres.add(RowFilter.regexFilter("(?i)"+Pattern.quote(texte),0,1,2,3,4,5,6,7));
            if(statut.getSelectedIndex()>0) filtres.add(RowFilter.regexFilter("^"+statut.getSelectedItem()+"$",7));
            if(!filtreDate.getText().isBlank()) filtres.add(RowFilter.regexFilter(Pattern.quote(filtreDate.getText().trim()),3));
            tri.setRowFilter(filtres.isEmpty()?null:RowFilter.andFilter(filtres));
        }
    }

    private String[] selection(boolean salle) {
        JTable table = salle ? tableSalles : tableReservations;
        int vue = table.getSelectedRow();
        if (vue < 0) {
            message("Sélectionnez d'abord une ligne du tableau.");
            return null;
        }

        int ligne = table.convertRowIndexToModel(vue);
        return salle ? salles[ligne] : reservations[ligne];
    }

    private void formulaireReservation(boolean modifier) {
        String[] ancienne = modifier ? selection(false) : null;
        if (modifier && ancienne == null) return;

        JComboBox<String> choix = new JComboBox<>();
        String[][] disponibles = Arrays.stream(salles)
                .filter(s -> "En service".equals(s[4])).toArray(String[][]::new);

        for (String[] s : disponibles) choix.addItem(s[1]);

        if (disponibles.length == 0) {
            message("Aucune salle en service.");
            return;
        }

        if (modifier) {
            choix.setSelectedIndex(-1);
            for (int i = 0; i < disponibles.length; i++) {
                if (disponibles[i][0].equals(ancienne[8])) choix.setSelectedIndex(i);
            }
        }

        JTextField date = new JTextField(modifier ? ancienne[3] : LocalDate.now().toString());
        JTextField debut = new JTextField(modifier ? ancienne[4] : "09:00");
        JTextField fin = new JTextField(modifier ? ancienne[5] : "10:00");
        JTextField motif = new JTextField(modifier ? ancienne[6] : "");

        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        champ(p, "Salle", choix);
        champ(p, "Date (AAAA-MM-JJ)", date);
        champ(p, "Début (HH:mm)", debut);
        champ(p, "Fin (HH:mm)", fin);
        champ(p, "Motif", motif);

        if (!confirmer(p, modifier ? "Modifier la réservation" : "Nouvelle réservation")) return;
        if (choix.getSelectedIndex() < 0) {
            message("Sélectionnez une salle en service.");
            return;
        }

        int idSalle = Integer.parseInt(disponibles[choix.getSelectedIndex()][0]);
        modifierDonnees(Request.reservation(
                modifier ? MODIFIER_RESERVATION : AJOUTER_RESERVATION,
                modifier ? Integer.parseInt(ancienne[0]) : 0, idSalle,
                date.getText().trim(), debut.getText().trim(), fin.getText().trim(),
                motif.getText().trim()
        ));
    }

    private void formulaireSalle(boolean modifier) {
        String[] ancienne = modifier ? selection(true) : null;
        if (modifier && ancienne == null) return;

        JTextField nomSalle = new JTextField(modifier ? ancienne[1] : "");
        JTextField type = new JTextField(modifier ? ancienne[2] : "");
        int capacite = modifier ? Integer.parseInt(ancienne[3]) : 20;
        JSpinner places = new JSpinner(new SpinnerNumberModel(capacite, 1, Integer.MAX_VALUE, 1));
        JCheckBox disponible = new JCheckBox("En service",
                !modifier || "En service".equals(ancienne[4]));

        JPanel p = new JPanel(new GridLayout(0, 2, 5, 5));
        champ(p, "Nom", nomSalle);
        champ(p, "Type", type);
        champ(p, "Capacité", places);
        champ(p, "Disponibilité", disponible);

        if (!confirmer(p, modifier ? "Modifier la salle" : "Nouvelle salle")) return;

        modifierDonnees(Request.salle(
                modifier ? MODIFIER_SALLE : AJOUTER_SALLE,
                modifier ? Integer.parseInt(ancienne[0]) : 0,
                nomSalle.getText(), type.getText(),
                (Integer) places.getValue(), disponible.isSelected()
        ));
    }

    private void actionSelection(boolean salle, Request.Operation operation) {
        String[] ligne = selection(salle);
        if (ligne == null) return;

        String action = operation == ANNULER_RESERVATION ? "Annuler" : "Supprimer";
        String objet = salle ? "la salle " : "la réservation ";
        if (confirmer(action + " " + objet + "n° " + ligne[0] + " ?", action)) {
            modifierDonnees(Request.simple(operation, Integer.parseInt(ligne[0])));
        }
    }

    private void modifierDonnees(Request demande) {
        travail(() -> appeler(demande), reponse -> {
            etat.setText(reponse.message());
            actualiser();
        });
    }

    private void fichier(String mode) {
        JFileChooser choix = new JFileChooser();
        boolean lecture = "lire".equals(mode);

        if (!lecture) {
            choix.setSelectedFile(new java.io.File("reservations." + mode));
        }

        int decision = lecture ? choix.showOpenDialog(this) : choix.showSaveDialog(this);
        if (decision != JFileChooser.APPROVE_OPTION) return;

        Path chemin = choix.getSelectedFile().toPath();
        if (!lecture && Files.exists(chemin)
                && !confirmer("Remplacer le fichier existant ?", "Confirmation")) return;

        String[][] copie = reservations;
        travail(() -> {
            if (lecture) return FichiersReservation.lire(chemin);

            if ("csv".equals(mode)) {
                FichiersReservation.exporterCsv(chemin, copie);
            } else {
                FichiersReservation.sauvegarder(chemin, copie);
            }
            return new String[0][];
        }, lignes -> {
            if (lecture) {
                JTable archive = new JTable(modele(lignes, FichiersReservation.COLONNES));
                JScrollPane zone = new JScrollPane(archive);
                zone.setPreferredSize(new Dimension(790, 300));
                JOptionPane.showMessageDialog(this, zone, "Lecture de la sauvegarde",
                        JOptionPane.PLAIN_MESSAGE);
            } else {
                etat.setText("Fichier enregistré : " + chemin);
            }
        });
    }

    private <T> void travail(Callable<T> tache, Consumer<T> succes) {
        if (occupe) return;
        occupe = true;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return tache.call();
            }

            @Override
            protected void done() {
                occupe = false;
                setCursor(Cursor.getDefaultCursor());
                if (!isDisplayable()) {
                    fermerConnexion();
                    return;
                }

                try {
                    succes.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (cause instanceof ReservationClient.CommunicationException) {
                        fermerConnexion();
                        login();
                        message("Connexion interrompue. Vérifiez le serveur puis reconnectez-vous.");
                    } else {
                        message(cause.getMessage());
                    }
                }
            }
        }.execute();
    }

    private void fermerConnexion() {
        if (client != null) {
            try {
                client.close();
            } catch (IOException ignored) {
                // La fenêtre ou la connexion est déjà fermée.
            }
            client = null;
        }
    }

    private JButton bouton(String texte, Runnable action) {
        JButton bouton = new JButton(texte);
        bouton.setBackground(ACCENT); bouton.setForeground(Color.WHITE); bouton.setFocusPainted(false); bouton.setOpaque(true);
        bouton.setBorder(BorderFactory.createEmptyBorder(10,14,10,14)); bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bouton.addActionListener(e -> {
            if (!occupe) action.run();
        });
        return bouton;
    }

    private static void champ(JPanel p, String nom, JComponent composant) {
        p.add(new JLabel(nom));
        p.add(composant);
    }

    private boolean confirmer(Object contenu, String titre) {
        return JOptionPane.showConfirmDialog(this, contenu, titre,
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }

    private void message(String texte) {
        JOptionPane.showMessageDialog(this, texte);
    }
}