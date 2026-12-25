# Gestion de stock multisite

API REST développée en Java avec Spring Boot pour suivre le stock de montures de lunettes d’un commerce fictif à Montréal et à Laval. Chaque succursale possède son compte et peut enregistrer des sorties sur son propre stock.

Projet personnel de Blessing Amouzou, étudiante en génie logiciel à l’ÉTS.

**Fonctionnalités**

- Consultation des quantités par produit et par succursale.
- Enregistrement des sorties et refus des quantités nulles, négatives ou supérieures au stock disponible.
- Conservation des stocks dans PostgreSQL après un redémarrage.
- Authentification HTTP Basic et mots de passe hachés avec BCrypt.
- Autorisation des retraits selon la succursale du compte connecté.
- Protection CSRF des demandes de modification.
- Tests automatisés du service de stock et workflow GitHub Actions.

**Technologies**

| Usage | Technologie |
|---|---|
| API | Java 21, Spring Boot |
| Sécurité | Spring Security |
| Accès aux données | Spring JDBC, JdbcClient |
| Base de l’application | PostgreSQL 17 dans Docker |
| Base des tests | H2 en mode PostgreSQL |
| Tests et construction | JUnit Jupiter, Maven Wrapper |
| Intégration continue | GitHub Actions |

**Préparer le projet**

Installer un JDK 21 et Docker Desktop, puis démarrer Docker Desktop. Ouvrir PowerShell dans le dossier contenant `pom.xml`, `mvnw.cmd` et `src`.

Les commandes ci-dessous ciblent Windows PowerShell. Le workflow GitHub Actions utilise le script `mvnw` sous Linux.

Au premier lancement, définir le mot de passe local de PostgreSQL et créer le conteneur.

powershell
$env:STOCK_DB_PASSWORD = Read-Host "Choisis le mot de passe PostgreSQL"

docker run -d --name gestion-stock-db `
  -p 127.0.0.1:5433:5432 `
  -e POSTGRES_DB=gestion_stock `
  -e POSTGRES_USER=stock_app `
  -e "POSTGRES_PASSWORD=$env:STOCK_DB_PASSWORD" `
  -v gestion-stock-data:/var/lib/postgresql/data `
  postgres:17


Vérifier que PostgreSQL accepte les connexions.

powershell
docker exec gestion-stock-db pg_isready -h 127.0.0.1 -U stock_app -d gestion_stock


Le résultat attendu contient `accepting connections`. Le volume `gestion-stock-data` conserve les données. Pour un conteneur déjà créé, utiliser `docker start gestion-stock-db` lors des lancements suivants.

Dans la même fenêtre PowerShell, définir les mots de passe des comptes de démonstration et démarrer l’application.

powershell
$env:STOCK_MONTREAL_PASSWORD = Read-Host "Choisis le mot de passe du compte montreal"
$env:STOCK_LAVAL_PASSWORD = Read-Host "Choisis le mot de passe du compte laval"

.\mvnw.cmd spring-boot:run


L’API est accessible à http://localhost:8080.

Les variables d’environnement sont valables pour la fenêtre PowerShell courante. Dans une nouvelle fenêtre, définir les trois variables avant de démarrer l’application. Pour `STOCK_DB_PASSWORD`, reprendre le mot de passe utilisé lors de la création de la base.

| Variable | Utilisation |
|---|---|
| STOCK_DB_PASSWORD' | Connexion de l’application à PostgreSQL |
| `STOCK_MONTREAL_PASSWORD` | Connexion du compte `montreal` |
| `STOCK_LAVAL_PASSWORD` | Connexion du compte `laval` |

Les fichiers de configuration principaux référencent ces variables. Les mots de passe présents dans la configuration H2 servent aux tests.

**Données et comptes de démonstration**

Au premier démarrage sur une base vide, les scripts `schema.sql` et `data.sql` créent la table et ces données.

| Produit | Succursale | Quantité initiale |
|---|---|---:|
| `LUN-001` | Montréal | 12 |
| `LUN-001` | Laval | 5 |

Les démarrages suivants préservent les quantités enregistrées.

| Compte | Consultation | Retraits autorisés |
|---|---|---|
| `montreal` | Toutes les succursales | Montréal |
| `laval` | Toutes les succursales | Laval |

Le mot de passe de chaque compte correspond à la variable définie au lancement du serveur.

**Utiliser l’API**

| Méthode | Route | Fonction |
|---|---|---|
| `GET` | `/api/stocks` | Consulter les quantités |
| `GET` | `/api/csrf` | Obtenir un jeton CSRF pour la session |
| `POST` | `/api/stocks/sorties` | Enregistrer un retrait |

Ces routes demandent une authentification. Pour une sortie, envoyer aussi le jeton CSRF et le cookie de session associés.

Ouvrir une deuxième fenêtre PowerShell pendant que le serveur tourne. Se connecter au compte Montréal et obtenir le jeton.

powershell
$motDePasse = Read-Host "Entre le mot de passe du compte montreal"

$identifiants = [Convert]::ToBase64String(
    [Text.Encoding]::UTF8.GetBytes("montreal:$motDePasse")
)

$entetes = @{
    Authorization = "Basic $identifiants"
}

$jeton = Invoke-RestMethod `
    -Uri http://localhost:8080/api/csrf `
    -Headers $entetes `
    -SessionVariable sessionStock

$entetes[$jeton.headerName] = $jeton.token


Consulter le stock, puis retirer une monture à Montréal.

powershell
Invoke-RestMethod -Uri http://localhost:8080/api/stocks -Headers $entetes

Invoke-RestMethod `
    -Uri http://localhost:8080/api/stocks/sorties `
    -Method Post `
    -Headers $entetes `
    -WebSession $sessionStock `
    -ContentType 'application/json; charset=utf-8' `
    -Body '{"codeProduit":"LUN-001","succursale":"Montréal","quantite":1}'


La réponse contient la quantité restante. Sur les données initiales, Montréal passe de 12 à 11 et Laval reste à 5. Chaque nouvel envoi réussi enregistre un retrait supplémentaire.

Avec le compte Montréal, envoyer la même demande avec `"succursale":"Laval"` provoque un `403 Forbidden`. Une nouvelle consultation permet de vérifier que le stock de Laval reste intact.

| Statut | Signification |
|---|---|
| `200 OK` | Consultation ou retrait réussi |
| `400 Bad Request` | Quantité nulle ou négative |
| `401 Unauthorized` | Authentification absente ou incorrecte |
| `403 Forbidden` | Droit de retrait absent pour la succursale, ou jeton CSRF absent ou incorrect |
| `404 Not Found` | Produit ou succursale introuvable après autorisation |
| `409 Conflict` | Stock insuffisant |

Le retrait utilise une transaction et un verrou SQL `FOR UPDATE` sur la ligne concernée pendant la vérification et la modification.

**Tests et intégration continue**

Depuis le dossier contenant `pom.xml`, exécuter l’ensemble des tests et construire le projet.

powershell
.\mvnw.cmd verify


Pour lancer uniquement les tests de `StockService`, utiliser cette commande.

powershell
.\mvnw.cmd '-Dtest=StockServiceTest' test


La configuration de `src/test/resources/application.properties` utilise H2. Les tests du service vérifient qu’un retrait de 3 montures fait passer Montréal de 12 à 9 et laisse Laval à 5, puis qu’une demande supérieure au stock est refusée avec conservation des quantités.

Les droits par succursale et la persistance après redémarrage ont également été vérifiés manuellement avec PowerShell et PostgreSQL.

Le workflow `.github/workflows/tests.yml` exécute `verify` avec Java 21 sur GitHub à chaque push et pull request. Les résultats sont disponibles dans l’onglet Actions du dépôt.

**Organisation du code**

| Fichier | Rôle |
|---|---|
| `StockController.java` | Routes HTTP, contrôle des droits et jeton CSRF |
| `StockService.java` | Validation des retraits, lecture SQL et mise à jour transactionnelle |
| `SecuriteConfig.java` | Comptes, permissions et configuration Spring Security |
| `schema.sql` et `data.sql` | Création de la table et des données de démonstration |
| `StockServiceTest.java` | Tests automatisés des règles de stock |

L’application se lance localement avec des comptes de démonstration conservés en mémoire et les stocks enregistrés dans PostgreSQL.

## Déploiement AWS

L’application est déployée sur une instance Amazon Lightsail
Ubuntu 24.04 avec 1 Go de mémoire.

API : https://18.190.174.187/api/stocks

### Architecture

Caddy reçoit les requêtes HTTPS et les transmet à l’API Spring Boot.
L’API utilise PostgreSQL pour conserver les stocks.

- Terraform décrit le serveur, la clé publique SSH, l’IP fixe
  et les règles du pare-feu.
- Docker Compose lance l’application, PostgreSQL et Caddy.
- Les données PostgreSQL et les certificats utilisent des volumes persistants.
- Caddy obtient et renouvelle le certificat TLS pour l’adresse IP.
- SSH est limité à l’adresse IP de l’administrateur.
- PostgreSQL reste accessible dans le réseau Docker.
- Les mots de passe sont conservés dans un fichier `.env` privé
  sur le serveur.

### Authentification et autorisations

L’API utilise HTTP Basic sur HTTPS.

Les comptes `montreal` et `laval` disposent d’autorisations
de modification limitées à leur succursale.
Les opérations de modification nécessitent également un jeton CSRF.

Vérifications réalisées sur AWS :

- Sans authentification : HTTP 401.
- Consultation authentifiée : HTTP 200.
- Connexion HTTPS vérifiée depuis un ordinateur externe.

### Construction et publication

GitHub Actions exécute les tests et publie l’image Docker
dans GitHub Container Registry.

Image : `ghcr.io/blessingamouzou/gestion-stocks`

La publication de l’image est automatique.
Le déploiement sur le serveur est actuellement manuel.
La version déployée est fixée par son digest dans `STOCK_APP_IMAGE`.

### Exploitation

Sur le serveur, depuis `~/gestion-stock` :

```bash
# Demarrer les services
sudo docker compose -f compose.yaml -f compose.https.yaml up -d

# Consulter leur etat
sudo docker compose -f compose.yaml -f compose.https.yaml ps

# Consulter les logs de l’application
sudo docker compose -f compose.yaml -f compose.https.yaml logs --tail 50 app
```

Les fichiers de configuration du déploiement sont dans `deploy/`.

