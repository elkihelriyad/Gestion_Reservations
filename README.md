# Gestion des réservations de salles

Riyad Elkihel

Application Java (Swing, threads, sockets TCP, JDBC, sérialisation, fichiers) en architecture client-serveur.

## Prérequis
- Java 17 ou supérieur
- MySQL ou MariaDB (par exemple XAMPP) démarré sur le port 3306

## Installation
1. Exécuter tout le script `DataBase-exploitee/reservationdb.sql` dans MySQL Workbench ou le client MySQL. Il crée la base `ReservationDB_Riyad` avec les tables et les données de départ.
2. Saisir les identifiants de son propre compte MySQL dans les clés `user` et `password` de `db.properties`. Le dossier `lib` doit rester à côté des JAR.

## Lancement
1. Serveur : `lancer_serveur.bat` (ou `java -jar GestionReservationsServer.jar`), port 5000.
2. Clients : `lancer_client.bat` (ou `java -jar GestionReservationsClient.jar`). Pour un serveur distant : `lancer_client.bat adresse_du_serveur`.
3. Lancer le serveur et les clients depuis le dossier du projet.

## Comptes de test
| Rôle | Email | Mot de passe |
|---|---|---|
| Administrateur | admin@ensa.ma | riyad-admin26 |
| Utilisateur | riyad@ensa.ma | riyad2026 |
| Utilisateur | sara@ensa.ma | sara123 |
| Utilisateur | youssef@ensa.ma | youssef123 |

## Structure
- `src/modele` : Utilisateur, Salle, Reservation
- `src/dao` : DatabaseConnection et opérations JDBC (CRUD, vérification des chevauchements dans une transaction)
- `src/reseau` : ReservationServer, ClientHandler (un thread par client), ReservationClient, Request, Response
- `src/fichiers` : Journal (`logs.txt`), ExportCsv, SauvegardeBinaire
- `src/ui` : fenêtre d'authentification, fenêtre principale (tableau de bord, réservations, salles)
- `src/test` : TestReservations

## Tests
Serveur démarré : `java -cp GestionReservationsServer.jar test.TestReservations`
(authentification, CRUD, trois clients simultanés, réservations concurrentes, fichiers).
Perte de connexion : arrêter le serveur puis cliquer sur « Actualiser » dans un client.

## Remarques
- Les fichiers sources sont en UTF-8.
- Le pilote fourni dans `lib` permet de se connecter à la base depuis le JAR serveur.
- `logs.txt` apparaît après le lancement. Les boutons d’export et de sauvegarde laissent choisir le fichier de destination.
