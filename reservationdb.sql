-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Hôte : 127.0.0.1:3309
-- Généré le : ven. 27 nov. 2026 à 11:29
-- Version du serveur : 8.2.0
-- Version de PHP : 8.2.13

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de données : `reservationdb`
--

-- --------------------------------------------------------

--
-- Structure de la table `reservation`
--

DROP TABLE IF EXISTS `reservation`;
CREATE TABLE IF NOT EXISTS `reservation` (
  `id` int NOT NULL AUTO_INCREMENT,
  `idUtilisateur` int NOT NULL,
  `idSalle` int NOT NULL,
  `date` date NOT NULL,
  `heureDebut` time NOT NULL,
  `heureFin` time NOT NULL,
  `motif` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `statut` enum('CONFIRMEE','ANNULEE') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'CONFIRMEE',
  PRIMARY KEY (`id`),
  KEY `fk_reservation_utilisateur` (`idUtilisateur`),
  KEY `idx_reservation_creneau` (`idSalle`,`date`,`statut`,`heureDebut`)
) ;

--
-- Déchargement des données de la table `reservation`
--

INSERT INTO `reservation` (`id`, `idUtilisateur`, `idSalle`, `date`, `heureDebut`, `heureFin`, `motif`, `statut`) VALUES
(1, 2, 1, '2026-12-10', '10:00:00', '12:00:00', 'Révision Java', 'CONFIRMEE'),
(2, 2, 1, '2026-12-10', '12:00:00', '13:00:00', 'Présentation', 'CONFIRMEE'),
(4, 1, 1, '2026-11-27', '09:00:00', '10:00:00', 'jjj', 'ANNULEE');

-- --------------------------------------------------------

--
-- Structure de la table `salle`
--

DROP TABLE IF EXISTS `salle`;
CREATE TABLE IF NOT EXISTS `salle` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nom` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `capacite` int NOT NULL,
  `disponible` tinyint(1) NOT NULL DEFAULT '1',
  PRIMARY KEY (`id`),
  UNIQUE KEY `nom` (`nom`)
) ;

--
-- Déchargement des données de la table `salle`
--

INSERT INTO `salle` (`id`, `nom`, `type`, `capacite`, `disponible`) VALUES
(1, 'Salle A', 'Cours', 40, 1),
(2, 'Salle B', 'Réunion', 12, 1),
(3, 'Labo Info', 'Informatique', 25, 0);

-- --------------------------------------------------------

--
-- Structure de la table `utilisateur`
--

DROP TABLE IF EXISTS `utilisateur`;
CREATE TABLE IF NOT EXISTS `utilisateur` (
  `id` int NOT NULL AUTO_INCREMENT,
  `nom` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `email` varchar(150) COLLATE utf8mb4_unicode_ci NOT NULL,
  `motDePasse` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role` enum('ADMIN','UTILISATEUR') COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'UTILISATEUR',
  PRIMARY KEY (`id`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Déchargement des données de la table `utilisateur`
--

INSERT INTO `utilisateur` (`id`, `nom`, `email`, `motDePasse`, `role`) VALUES
(1, 'Administrateur', 'admin@ensa.test', '$2a$12$iks1gI9O1.a1QNjr9Ftxle.jyihQerdOc.5I74wpIn0XhmOQ88fIW', 'ADMIN'),
(2, 'Walid Moumni', 'walid@ensa.test', '$2a$12$HB9EcAAzA794EhLExr4UtOHB4J8YRDgGTUawLyxC5uRBQwVN5i.EK', 'UTILISATEUR'),
(3, 'Sara', 'sara@ensa.test', '$2a$12$T4UrzdWIHkyAHlJYTc6e/.kQAFbaB9SdkFevE92Gh68pvglWPnN5i', 'UTILISATEUR');

--
-- Contraintes pour les tables déchargées
--

--
-- Contraintes pour la table `reservation`
--
ALTER TABLE `reservation`
  ADD CONSTRAINT `fk_reservation_salle` FOREIGN KEY (`idSalle`) REFERENCES `salle` (`id`),
  ADD CONSTRAINT `fk_reservation_utilisateur` FOREIGN KEY (`idUtilisateur`) REFERENCES `utilisateur` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
