# Gestion des réservations de salles

Application Java Swing client-serveur pour gérer les utilisateurs, les salles et les réservations.
Le serveur utilise JDBC/PostgreSQL et écoute sur TCP/5000.

## Prérequis

- JDK 17 ou supérieur ;
- Maven 3.9 ou supérieur ;
- PostgreSQL 14 ou supérieur (avec l'extension `btree_gist` disponible).

## Préparer PostgreSQL

Créer la base `ReservationDB` et un compte PostgreSQL pour l'application. Le compte qui exécute
`schema.sql` doit pouvoir créer l'extension `btree_gist` (ou l'extension doit être installée au
préalable par un administrateur). Depuis la racine du projet :

```powershell
psql -U postgres -c "CREATE DATABASE ""ReservationDB"";"
psql -U postgres -d ReservationDB -f src\main\resources\schema.sql
```

Le schéma crée `Utilisateur`, `Salle` et `Reservation`, leurs clés, contrôles et index, ainsi que
trois salles de démonstration. La contrainte GiST `reservation_no_active_overlap` interdit en
plus les chevauchements de réservations confirmées sur une même salle.

Copier `config.properties.example` en `config.properties`, puis renseigner dans ce dernier le
compte et le mot de passe PostgreSQL. Le fichier `config.properties` contient aussi les champs
facultatifs du compte administrateur et du compte utilisateur initiaux. Ne jamais placer de vrais
secrets dans `config.properties.example` ni dans le dépôt : `config.properties` est ignoré par Git.
Protéger l'accès au fichier, car son contenu est en clair.

La configuration est chargée depuis le répertoire courant au démarrage du programme. Pour utiliser
un autre emplacement, ajouter `-Dreservation.config=chemin\vers\config.properties` aux options JVM.
Le nom d'hôte serveur côté client est configurable avec `server.host`.

Au démarrage, le serveur crée les comptes initialement configurés s'ils n'existent pas déjà.
Un mot de passe de compte initial doit contenir au moins 12 caractères. Les mots de passe sont
stockés avec PBKDF2-HMAC-SHA256, un sel aléatoire et 210 000 itérations. Aucun identifiant ou
mot de passe de démonstration n'est codé en dur.

## Compiler et lancer

Compiler et exécuter les tests disponibles :

```powershell
mvn test
mvn package
```

La commande `mvn package` crée aussi le JAR autonome du serveur :
`target\reservation-salles-1.0.0-server.jar`. Le pilote PostgreSQL est inclus ; le fichier
`config.properties` reste externe et doit se trouver dans le répertoire courant au lancement.

Dans un premier terminal à la racine du projet, démarrer le serveur depuis son JAR :

```powershell
java -jar target\reservation-salles-1.0.0-server.jar
```

Dans un deuxième terminal depuis ce dossier, démarrer le client Swing :

```powershell
mvn exec:java
```

Le port serveur est `5000`. Une erreur de connexion reste affichée sur l'écran de connexion,
qui peut être réutilisé après le démarrage ou le rétablissement du serveur.

## Concurrence et réservations

La création et la modification suivent une transaction JDBC : verrou `SELECT ... FOR UPDATE`
sur la salle, validation que la salle est réservable, recherche de conflit avec
`début existant < fin demandée AND fin existante > début demandé`, écriture, puis commit.
En cas d'erreur, la transaction est annulée. La réservation modifiée est exclue de son propre
contrôle de conflit. Des intervalles adjacents (par exemple 09:00-10:00 et 10:00-11:00) sont
permis.

Le verrou de la salle sérialise les demandes servies par plusieurs gestionnaires ou plusieurs
instances applicatives partageant la base. La contrainte d'exclusion PostgreSQL fournit une
seconde garantie au niveau de la base : pour deux demandes concurrentes qui se chevauchent,
une transaction est validée et l'autre est refusée comme indisponible. Le serveur traite chaque
socket dans un thread distinct ; les écritures dans `logs.txt` sont synchronisées.

## Fonctionnalités

- Authentification et contrôle des rôles côté serveur ;
- tableau de bord et liste de réservations avec recherche ;
- ajout, modification et annulation de ses réservations (les admins voient toutes les réservations) ;
- gestion des salles par les administrateurs ;
- appels réseau en arrière-plan avec `SwingWorker` ;
- export CSV UTF-8 avec BOM, séparateur point-virgule et échappement des guillemets ;
- sauvegarde `.bin` et consultation d'une sauvegarde sans modifier la base ;
- journalisation des opérations dans `logs.txt`, sans mot de passe.

Les exports sont créés dans `exports\` et les sauvegardes dans `backups\`, sous le répertoire
depuis lequel l'application est lancée.

## Tests

`mvn test` vérifie le hachage de mot de passe, l'export CSV (accents, séparateurs, guillemets et
retours à la ligne) et l'aller-retour des sauvegardes binaires. Le test d'intégration de concurrence
PostgreSQL est activé lorsqu'une base de test est explicitement configurée. Définir alors :

- `RESERVATION_TEST_DB_URL` ;
- `RESERVATION_TEST_DB_USER` ;
- `RESERVATION_TEST_DB_PASSWORD`.

Cette base doit avoir reçu `schema.sql`. Le test crée ses salles et comptes avec des identifiants
uniques, vérifie que deux demandes chevauchantes ne valident qu'une réservation et que deux
créneaux consécutifs sont acceptés, puis supprime les données créées.

Vérification manuelle multi-clients : lancer le serveur, ouvrir au moins trois clients Swing,
les authentifier, puis charger les salles et réservations depuis chacun. Pour la course aux
réservations, soumettre en même temps depuis deux clients la même salle, la même date et des
heures qui se chevauchent : un client doit obtenir une confirmation et l'autre une erreur
d'indisponibilité. Répéter avec des heures adjacentes pour vérifier qu'elles sont toutes deux
acceptées. L'arrêt du serveur doit produire un message d'erreur dans le client plutôt que figer
l'interface.
