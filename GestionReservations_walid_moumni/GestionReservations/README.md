# RESERVA — Gestion des réservations V2

Version améliorée du projet Java fourni. Java 21, Swing, Maven, JDBC/MySQL, sockets TCP 5000, un thread par client, sérialisation Java. Aucun framework graphique ajouté.

## Démarrage sous IntelliJ IDEA

1. Décompresser le ZIP dans un nouveau dossier et ouvrir `pom.xml` comme projet Maven (JDK 21). Recharger Maven pour télécharger MySQL Connector/J et jBCrypt.
2. Démarrer MySQL. Sur une nouvelle base, exécuter `database/reservationdb.sql` dans MySQL Workbench ou phpMyAdmin. Ce script crée les tables InnoDB et des comptes de démonstration sans supprimer de tables ni modifier les comptes existants. Si vous avez déjà votre base fonctionnelle, conservez-la : le script ne migre pas un schéma existant (vérifier les colonnes, index et valeurs des ENUM avant d'insérer les comptes de démo).
3. Dans la configuration Run du serveur, renseigner si nécessaire les variables d'environnement :
   - `RESERVATION_DB_URL` : par défaut `jdbc:mysql://localhost:3309/reservationdb` (adapter à 3306 si nécessaire)
   - `RESERVATION_DB_USER` : par défaut `root`
   - `RESERVATION_DB_PASSWORD` : par défaut vide
4. Exécuter `ma.ensa.reservation.server.ReservationServer`.
5. Exécuter `ma.ensa.reservation.client.ReservationClient`. Adresse serveur par défaut : `127.0.0.1`.

Comptes de démonstration (après import sur une nouvelle base) :

| Email | Mot de passe | Rôle |
|---|---|---|
| admin@reserva.test | Admin123! | ADMIN |
| user@reserva.test | User123! | USER |
| test@reserva.test | User123! | USER |

Ces comptes sont réservés à la démonstration. Les mots de passe sont stockés sous forme de hash BCrypt. Le protocole TCP n'est pas chiffré : utiliser localhost ou un réseau de test de confiance, ne pas exposer le serveur sur Internet. Pour deux PC sur le même réseau, VM option serveur `-Dreservation.bind=0.0.0.0`, autoriser le port 5000 dans le pare-feu sur le réseau privé et saisir l'IP locale du serveur dans le client. MySQL reste côté serveur.

## Fonctionnement

- Dashboard : salles en service, réservations confirmées/annulées, total visible et prochaines réservations. Pour un utilisateur non admin, les réservations sont limitées à son compte.
- Réservations : création, modification, annulation, suppression, recherche et filtres combinables par date et statut. Export CSV et sauvegarde portent sur toutes les réservations visibles du compte, pas uniquement les lignes filtrées. La lecture d'archive n'écrit pas en base.
- Salles : liste, vérification de disponibilité d'un créneau et CRUD administrateur. La vérification préalable est indicative ; la création et la modification revérifient dans une transaction.
- Concurrence : `ReservationDAO` verrouille la ligne de salle via `SELECT ... FOR UPDATE` dans une transaction InnoDB READ COMMITTED, puis contrôle `heureDebut < nouvelleFin AND heureFin > nouveauDebut` pour les réservations confirmées et commit/rollback. Toutes les écritures de réservation doivent utiliser cette logique : une écriture SQL directe externe qui la contourne n'est pas protégée contre un chevauchement par le seul schéma.
- Réseau : `ClientHandler implements Runnable`, `Request` et `Response implements Serializable`, ObjectInputStream/ObjectOutputStream, filtres de désérialisation. SwingWorker pour le réseau et les fichiers. Une rupture détectée au prochain échange ramène à la connexion ; pas de renvoi automatique d'une opération dont le résultat serait incertain.
- `logs.txt` est généré par le serveur dans son répertoire de travail dès qu'une requête est traitée. Chaque ligne : date, utilisateur, opération, résultat. Pas de mot de passe journalisé.

## Validation

Les classes de validation contiennent des méthodes `main`, à lancer directement depuis IntelliJ (ce ne sont pas des tests JUnit exécutés automatiquement par `mvn test`).

- `src/test/java/.../ValidationLocale.java` : CSV, sérialisation binaire, échange TCP avec serveur simulé, perte de connexion.
- `src/test/java/.../ValidationIntegration.java` : démarrer le vrai serveur avec la base de démonstration ; vérifie authentification, droits, CRUD des salles/réservations, trois clients simultanés, concurrence (un succès et deux refus), annulation et libération du créneau. Crée et nettoie ses données de test. Ne pas utiliser une base de production.
- Les anciennes classes de test sont conservées ; certaines utilisent les comptes et données du projet initial (ex. `walid@ensa.test`).
- Pour une validation manuelle Swing : ouvrir trois clients (option « Allow multiple instances » dans la configuration IntelliJ), se connecter avec les comptes de démo, tenter le même créneau, exporter CSV et BIN, relire le BIN, vérifier `logs.txt`, arrêter le serveur puis actualiser le client et se reconnecter.

### Vérifications réalisées lors de la préparation de la V2
Compilation Java 21 des sources et des classes de validation avec une signature temporaire de BCrypt (dépendance Maven indisponible dans l'environnement de préparation ; cette signature n'est pas dans le ZIP). Les quatre contrôles de ValidationLocale ont réussi. La validation d'intégration réelle MySQL/BCrypt et les tests interactifs sur votre installation restent à exécuter. Aucun JAR exécutable autonome n'est fourni.
