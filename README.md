# Micro-Invest API

Backend d'une appli de micro-investissement : chaque achat est arrondi au dollar supérieur et la différence part sur un compte d'investissement.

Stack : Java 21, Spring Boot 3.5, PostgreSQL 16, Flyway, Spring Security (JWT), Testcontainers.

## Lancer le projet

Il faut Docker.

```bash
cp .env.example .env
```

Remplir `DB_PASSWORD` et `JWT_SECRET` dans `.env` (au moins 32 caractères pour le secret, `openssl rand -hex 32` fait l'affaire), puis :

```bash
docker compose up --build
```

L'API écoute sur le port 8080. Swagger : http://localhost:8080/swagger-ui.html

Pour obtenir un jeton : créer un utilisateur avec `POST /api/v1/users`, puis `POST /api/v1/auth/login`. Le jeton se colle dans le bouton **Authorize** de Swagger.

Pour lancer l'API depuis l'IDE ou avec Maven, ne démarrer que la base :

```bash
docker compose up -d db
export DB_URL=jdbc:postgresql://localhost:15432/microinvest
export DB_PASSWORD=...
export JWT_SECRET=...
mvn spring-boot:run
```

## Tests

```bash
mvn test
```

Les tests d'intégration (`ApiIntegrationTest`, `PurchaseConcurrencyTest`) démarrent un PostgreSQL avec Testcontainers, donc Docker doit tourner. Sans Docker ils sont ignorés et seuls les tests unitaires passent.

## Endpoints

| | | |
|---|---|---|
| `POST` | `/api/v1/users` | inscription |
| `POST` | `/api/v1/auth/login` | connexion, renvoie un JWT |
| `GET` | `/api/v1/users/me` | profil |
| `POST` | `/api/v1/accounts` | créer un compte |
| `GET` | `/api/v1/accounts` | lister ses comptes |
| `GET` | `/api/v1/accounts/{id}/balance` | solde |
| `PUT` | `/api/v1/accounts/{id}/default` | changer le compte par défaut |
| `POST` | `/api/v1/purchases` | enregistrer un achat (et investir l'arrondi) |
| `GET` | `/api/v1/accounts/{id}/transactions?page=0&size=20` | historique paginé |
| `POST` | `/api/v1/accounts/{id}/withdrawals` | retrait |

Tout sauf l'inscription et le login demande un JWT. L'utilisateur vient toujours du jeton ; si on demande le compte de quelqu'un d'autre, on reçoit un 404.

Exemple d'achat :

```bash
curl -X POST http://localhost:8080/api/v1/purchases \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"id":"7f1c2c1e-6a55-4a0e-9c53-0d6f6c1b2a10","description":"Café","amount":3.50}'
```

Pour un retrait, même principe : `{"id":"<uuid>","amount":10.00}`.

Les erreurs sont au format `ProblemDetail` (RFC 9457), avec en plus un champ `code` que le client peut tester (`INSUFFICIENT_FUNDS`, `NO_DEFAULT_ACCOUNT`, `VALIDATION_ERROR`...).

## Choix et hypothèses

**Concurrence.** Un achat verrouille le compte par défaut (`SELECT ... FOR UPDATE`) le temps de la transaction. Deux achats simultanés passent donc l'un après l'autre au lieu d'échouer. Les retraits et les frais mensuels prennent le même verrou. La colonne `version` reste en place pour les autres modifications du compte, qui renvoient un 409 en cas de conflit.

**Atomicité.** L'achat, le crédit du compte et la ligne d'historique sont écrits dans la même transaction et envoyés en base avant d'appeler la source de financement. Si le prélèvement échoue, tout est annulé.

**Doublons.** Pour les achats comme pour les retraits, c'est le client qui génère l'UUID de la requête. S'il la renvoie (timeout, double clic), il reçoit le résultat existant avec un 200, et rien n'est rejoué. Réutiliser le même UUID avec un autre montant renvoie un 409.

**Compte par défaut.** C'est le premier compte créé. On peut le changer.

**Achat rond** (4,00 $) : enregistré, rien n'est investi.

**Frais mensuels.** 1,00 $ le 1er du mois à 2h UTC. Si le solde est inférieur à 1 $, le compte n'est pas prélevé ce mois-là (le solde ne descend jamais sous zéro). Un compte déjà prélevé pour le mois ne l'est pas une seconde fois, donc le job peut être relancé sans risque. En revanche, si l'appli est arrêtée à 2h, il n'y a pas de rattrapage automatique.

**Taxe sur les retraits.** 15 % du montant retiré. Le modèle ne suit pas de valeur de marché, donc il n'y a pas de plus-value calculable à part : je considère tout le montant comme imposable.

**Source de financement.** Simulée, elle accepte tout. C'est une interface (`FundingSource`), donc facile à remplacer.
