# Guide pratique : tester un backend Spring Boot avec curl

> Documentation en français — commandes essentielles, exemples commentés et scénarios de test.
>
> Les commandes utilisent Bash : terminal Linux, WSL, macOS ou Git Bash. Sous Windows PowerShell, utiliser `curl.exe` pour éviter les éventuels alias et adapter les guillemets ainsi que les continuations de ligne.
>
> **Attention :** POST, PUT, PATCH et DELETE peuvent modifier la base de données. Utiliser un profil de test, des comptes fictifs et une base dédiée. Ne pas exécuter ces exemples sur des données de production.

## Sommaire

1. [Préparer les tests](#1-préparer-les-tests)
2. [Comprendre une commande curl](#2-comprendre-une-commande-curl)
3. [Les options essentielles](#3-les-options-essentielles)
4. [GET et paramètres de recherche](#4-get-et-paramètres-de-recherche)
5. [POST et création de ressource](#5-post-et-création-de-ressource)
6. [PUT, PATCH et DELETE](#6-put-patch-et-delete)
7. [Authentification Basic et Bearer JWT](#7-authentification-basic-et-bearer-jwt)
8. [Parcours adapté au backend back-user](#8-parcours-adapté-au-backend-back-user)
9. [Cookies, session et CSRF](#9-cookies-session-et-csrf)
10. [Formulaires, fichiers et téléchargement](#10-formulaires-fichiers-et-téléchargement)
11. [Lire les réponses et tester les erreurs](#11-lire-les-réponses-et-tester-les-erreurs)
12. [CORS et limites de curl](#12-cors-et-limites-de-curl)
13. [HTTPS, redirections et diagnostic réseau](#13-https-redirections-et-diagnostic-réseau)
14. [Mesurer les performances](#14-mesurer-les-performances)
15. [Automatiser un test simple](#15-automatiser-un-test-simple)
16. [Endpoints spécifiques à Spring Boot](#16-endpoints-spécifiques-à-spring-boot)
17. [Fiche mémo et bonnes pratiques](#17-fiche-mémo-et-bonnes-pratiques)

---

## 1. Préparer les tests

### 1.1 Vérifier curl

```bash
curl --version
```

Certains exemples utilisent `jq`, un outil optionnel permettant de lire et vérifier du JSON :

```bash
jq --version
```

`--fail-with-body` nécessite curl 7.76.0 ou ultérieur. Les exemples JSON emploient `-H` et `--data` plutôt que `--json`, afin de rester compatibles avec curl 7.81.

### 1.2 Démarrer Spring Boot

Avec Maven Wrapper, depuis le dossier contenant `pom.xml` :

```bash
./mvnw spring-boot:run
```

Avec un profil de test **déjà configuré** :

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=test
```

Le nom `test` ne crée pas automatiquement une base isolée. Vérifier la configuration réellement chargée avant toute écriture.

### 1.3 Définir l'adresse de l'API

Dans le code consulté de `back-user`, `server.port` vaut `8081` :

```bash
BASE_URL='http://localhost:8081'
```

Pour un autre backend :

```bash
BASE_URL='http://localhost:8080'
```

Les variables restent disponibles dans le terminal courant. Les guillemets doubles autour de `"$BASE_URL/..."` permettent leur substitution.

Si un contexte est configuré, l'inclure :

```bash
BASE_URL='http://localhost:8081/mon-application'
```

### 1.4 Distinguer les exemples réels des exemples génériques

Cette documentation contient :

- des exemples **adaptés à `back-user`**, qui utilise `/auth/login`, `/api/user` et des JWT Bearer ;
- des exemples **génériques**, par exemple `/api/products`, `/api/files` ou `/api/csrf`, qui exigent des endpoints correspondants dans l'application.

Les commandes illustrent des tests à effectuer ; elles ne constituent pas un compte rendu de tests exécutés sur un serveur.

## 2. Comprendre une commande curl

```bash
curl -i \
  -X POST \
  "$BASE_URL/api/products" \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json' \
  --data '{"name":"Thermomètre","price":19.90}'
```

| Élément | Signification |
|---|---|
| `curl` | Exécute un échange HTTP |
| `-i` | Affiche les en-têtes de réponse avec le corps |
| `-X POST` | Fixe explicitement la méthode |
| URL | Désigne la ressource |
| `-H` | Ajoute un en-tête de requête |
| `Content-Type` | Décrit le format du corps envoyé |
| `Accept` | Indique le format de réponse souhaité |
| `--data` | Envoie un corps de requête et sélectionne POST par défaut |

Le caractère `\` permet de continuer la commande sur la ligne suivante en Bash. Il doit être le dernier caractère de la ligne, sans espace après lui.

### Échange HTTP simplifié

```text
Terminal                  Backend Spring Boot
   |                               |
   | POST /api/products            |
   | Headers + JSON                |
   |------------------------------>|
   |                               | Filtres Spring Security
   |                               | Contrôleur et validation
   |                               | Service et base de données
   | HTTP 201 + JSON               |
   |<------------------------------|
```

Un refus peut survenir dans la chaîne de sécurité avant que le contrôleur ne soit appelé.

## 3. Les options essentielles

| Option | Utilité |
|---|---|
| `-X METHOD` | Définir une méthode, par exemple PUT ou DELETE |
| `-H 'Nom: valeur'` | Ajouter un en-tête |
| `-d`, `--data` | Envoyer des données ; POST par défaut |
| `--data-binary @fichier` | Envoyer le contenu du fichier sans transformations de fin de ligne |
| `--data-urlencode` | Encoder une valeur de formulaire ou un paramètre avec `-G` |
| `-G` | Placer les données dans la query string d'un GET |
| `-i` | Afficher les en-têtes et le corps |
| `-I` | Envoyer une requête HEAD ; ce n'est pas un GET sans affichage du corps |
| `-v` | Afficher les échanges et détails de connexion |
| `-sS` | Masquer la progression, mais conserver les messages d'erreur |
| `--fail-with-body` | Sortir en erreur sur HTTP 400 et plus, en conservant le corps |
| `-o fichier` | Sauvegarder le corps de réponse |
| `-D fichier` | Sauvegarder les en-têtes de réponse |
| `-w 'format'` | Afficher des informations supplémentaires, dont le statut |
| `-u utilisateur` | Authentification Basic avec saisie du mot de passe |
| `-c fichier` | Enregistrer les cookies reçus |
| `-b fichier` | Lire les cookies depuis un fichier |
| `-F 'champ=valeur'` | Construire un formulaire multipart |
| `-L` | Suivre les redirections |
| `--connect-timeout N` | Limiter la phase de connexion à N secondes |
| `--max-time N` | Limiter la durée totale du transfert |
| `--cacert fichier` | Utiliser un certificat d'autorité de confiance |

**Deux styles à distinguer :**

```bash
# Diagnostic manuel : voir aussi les réponses 4xx/5xx.
curl -i "$BASE_URL/api/products"

# Script : échouer si le serveur renvoie une erreur HTTP.
curl -sS --fail-with-body "$BASE_URL/api/products"
```

Par défaut, curl peut sortir avec le code `0` après une réponse HTTP `404` : le transfert a réussi, même si la requête métier a échoué.

## 4. GET et paramètres de recherche

### 4.1 Récupérer une liste

Exemple générique :

```bash
curl -i "$BASE_URL/api/products"
```

GET est la méthode par défaut lorsqu'aucune option ne la change.

### 4.2 Récupérer une ressource par identifiant

```bash
PRODUCT_ID=42

curl -i "$BASE_URL/api/products/$PRODUCT_ID"
```

Si l'endpoint est protégé, ajouter l'authentification nécessaire. Un `401` ne signifie pas que la ressource n'existe pas.

### 4.3 Paramètres simples

```bash
curl -i "$BASE_URL/api/products?page=0&size=10&sort=name,asc"
```

Toujours entourer l'URL de guillemets : `&` possède une signification spéciale pour le shell.

Avec Spring Data, la pagination est souvent indexée à partir de zéro, mais cela dépend du contrat de l'API.

**La présence de Spring Data dans un projet ne signifie pas que tous les contrôleurs acceptent `page`, `size` et `sort`.**

### 4.4 Paramètres encodés

```bash
curl -i -G "$BASE_URL/api/products" \
  --data-urlencode 'name=Gel hydroalcoolique' \
  --data-urlencode 'category=Hygiène & soins'
```

`-G` transforme les données en paramètres d'URL. Sans `-G`, ces options produiraient normalement un POST de formulaire.

### 4.5 Plusieurs valeurs pour un même paramètre

Si le contrôleur accepte une liste :

```bash
curl -i -G "$BASE_URL/api/products" \
  --data-urlencode 'category=medical' \
  --data-urlencode 'category=hygiene'
```

### 4.6 Afficher le JSON lisiblement

Avec `jq` installé :

```bash
set -o pipefail

curl -sS --fail-with-body "$BASE_URL/api/products" | jq .
```

Éviter `-i` dans ce pipeline : les en-têtes HTTP ne sont pas du JSON.

`pipefail` permet de conserver un échec de curl même si la dernière commande du pipeline réussit.

## 5. POST et création de ressource

### 5.1 Envoyer un objet JSON

```bash
curl -i "$BASE_URL/api/products" \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json' \
  --data '{
    "name": "Thermomètre",
    "price": 19.90,
    "stock": 10
  }'
```

`--data` sélectionne POST : `-X POST` est donc facultatif ici.

Un contrôleur Spring MVC peut recevoir ce JSON avec `@RequestBody`. La validation Bean Validation nécessite notamment `@Valid` ou le mécanisme de validation approprié au point d'entrée.

### 5.2 Envoyer le JSON depuis un fichier

Créer `product.json` dans un dossier de travail :

```json
{
  "name": "Thermomètre",
  "price": 19.90,
  "stock": 10
}
```

Puis :

```bash
curl -i "$BASE_URL/api/products" \
  -H 'Content-Type: application/json' \
  --data-binary @product.json
```

`@product.json` signifie « lire le fichier ». Ne pas remplacer accidentellement cela par une chaîne JSON contenant littéralement le nom du fichier.

### 5.3 Envoyer le JSON depuis l'entrée standard

```bash
curl -i "$BASE_URL/api/products" \
  -H 'Content-Type: application/json' \
  --data-binary @- <<'JSON'
{
  "name": "Thermomètre",
  "price": 19.90,
  "stock": 10
}
JSON
```

Le délimiteur cité `<<'JSON'` empêche le shell d'interpréter les variables dans le contenu.

### 5.4 Vérifier le contrat de création

Une création peut renvoyer :

- `201 Created`, éventuellement avec `Location` et la ressource ;
- `200 OK`, selon le contrôleur ;
- un autre statut prévu par le contrat.

Ne pas considérer qu'une création réussie doit toujours répondre `201`. Dans le contrôleur `UserController` consulté de `back-user`, la création renvoie actuellement `200 OK`.

## 6. PUT, PATCH et DELETE

### 6.1 PUT : mise à jour selon le contrat de l'API

```bash
curl -i -X PUT "$BASE_URL/api/products/$PRODUCT_ID" \
  -H 'Content-Type: application/json' \
  --data '{
    "name": "Thermomètre numérique",
    "price": 24.90,
    "stock": 15
  }'
```

PUT est prévu pour remplacer l'état de la ressource ciblée selon sa représentation. Certaines API définissent un contrat de mise à jour spécifique : consulter les champs obligatoires du DTO.

Ne pas supposer que les champs omis seront conservés.

### 6.2 PATCH : modification partielle

Seulement si le backend expose un endpoint PATCH :

```bash
curl -i -X PATCH "$BASE_URL/api/products/$PRODUCT_ID" \
  -H 'Content-Type: application/merge-patch+json' \
  --data '{"stock":20}'
```

Le type de contenu dépend du format accepté :

| Format | Type de contenu courant |
|---|---|
| JSON Merge Patch | `application/merge-patch+json` |
| JSON Patch, liste d'opérations | `application/json-patch+json` |
| DTO partiel propre au projet | Souvent `application/json` |

`@PatchMapping` ne suffit pas à implémenter automatiquement tous ces formats.

### 6.3 DELETE : supprimer une donnée de test

```bash
# Irréversible selon l'application : utiliser uniquement un identifiant de test.
curl -i -X DELETE "$BASE_URL/api/products/$PRODUCT_ID"
```

Une suppression peut renvoyer `204 No Content`. L'absence de corps est alors normale.

Ne pas envoyer ce résultat à `jq` en attendant un objet JSON.

Pour vérifier l'effet, effectuer ensuite un GET et contrôler le statut prévu par l'API, généralement `404` si la ressource n'est plus accessible.

## 7. Authentification Basic et Bearer JWT

### 7.1 HTTP Basic

Uniquement si le backend active cette méthode :

```bash
curl -i -u 'test@example.com' "$BASE_URL/api/products"
```

curl demande le mot de passe dans le terminal.

Basic encode les identifiants en Base64 : **ce n'est pas du chiffrement**. Utiliser HTTPS hors environnement local maîtrisé.

Le `SecurityConfig` consulté de `back-user` configure un Resource Server JWT, pas HTTP Basic : cet exemple n'est donc pas le parcours de connexion de ce module.

### 7.2 Bearer token

Après avoir obtenu un jeton valide :

```bash
read -r -s -p 'Jeton Bearer : ' TOKEN
printf '\n'

curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN"
```

Les guillemets doubles sont nécessaires pour substituer `$TOKEN`.

Piège :

```bash
# Incorrect : transmet littéralement les caractères $TOKEN.
curl "$BASE_URL/api/user" -H 'Authorization: Bearer $TOKEN'
```

### 7.3 Tester l'absence de jeton

```bash
curl -i "$BASE_URL/api/user"
```

Pour une route protégée de ce module, on s'attend normalement à un refus d'authentification, généralement `401`.

### 7.4 Tester un jeton invalide

```bash
curl -i "$BASE_URL/api/user" \
  -H 'Authorization: Bearer invalid-test-token'
```

Un jeton invalide devrait être refusé avant l'accès métier.

### 7.5 Limiter l'exposition des secrets

- Utiliser un compte de test et un jeton à durée de vie courte.
- Éviter les secrets saisis directement dans l'historique du terminal.
- Ne pas publier de sortie `-v` contenant `Authorization`, `Cookie` ou `Set-Cookie`.
- Ne pas enregistrer de jeton dans un fichier versionné.
- Les arguments de processus et la mémoire du terminal peuvent exposer les valeurs : les variables ne sont pas un coffre-fort.

Pour éviter de placer directement la valeur du Bearer dans les arguments de curl, Bash permet aussi :

```bash
curl -i "$BASE_URL/api/user" \
  -H @<(printf 'Authorization: Bearer %s\n' "$TOKEN")
```

Cette substitution de processus est propre à certains shells, dont Bash. Elle limite un canal d'exposition, sans protéger contre un poste compromis.

En fin de session :

```bash
unset TOKEN
```

## 8. Parcours adapté au backend back-user

### 8.1 Routes observées

| Méthode | Route | Corps |
|---|---|---|
| POST | `/auth/login` | `email`, `password` |
| GET | `/api/user` | Aucun |
| GET | `/api/user/{id}` | Aucun |
| POST | `/api/user` | `firstName`, `lastName`, `email`, `password`, `role` |
| PUT | `/api/user/{id}` | `firstName`, `lastName`, `email`, `role` |
| DELETE | `/api/user/{id}` | Aucun |

Le login renvoie un objet contenant `token`. Les routes `/api/user` nécessitent une authentification selon la configuration consultée.

**Il n'y a pas de route `/api/user/login` dans les contrôleurs consultés.**

Les exemples ci-dessous n'impliquent pas une règle d'autorisation par rôle non vérifiée. Le statut final dépend aussi des règles effectivement appliquées et de l'état des données.

### 8.2 Obtenir le JWT

Précondition : disposer d'un compte de test existant. La création d'utilisateur étant protégée, elle ne sert pas à amorcer une base vide sans autre mécanisme prévu par le projet.

Préparer un fichier local `login.test.json`, non versionné et lisible uniquement par son propriétaire :

```json
{
  "email": "compte-test@example.com",
  "password": "REMPLACER_PAR_LE_MOT_DE_PASSE_DU_COMPTE_TEST"
}
```

```bash
chmod 600 login.test.json

curl -i "$BASE_URL/auth/login" \
  -H 'Content-Type: application/json' \
  --data-binary @login.test.json
```

La réponse de succès attendue a cette forme :

```json
{
  "token": "eyJ..."
}
```

Pour capturer le jeton avec `jq` et arrêter cette étape en cas d'erreur :

```bash
set -o pipefail

if ! TOKEN=$(
  curl -sS --fail-with-body "$BASE_URL/auth/login" \
    -H 'Content-Type: application/json' \
    --data-binary @login.test.json |
  jq -er '.token | strings | select(length > 0)'
); then
  printf 'Connexion échouée ou jeton absent : arrêt du scénario.\n' >&2
  unset TOKEN
  # Dans un script autonome, ajouter ici : exit 1
fi
```

Ne pas poursuivre le scénario si cette étape échoue. Ne pas afficher `$TOKEN` inutilement.

### 8.3 Lister les utilisateurs

```bash
curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN"
```

Le contrôleur renvoie actuellement une liste, pas une page Spring Data. Ne pas supposer qu'il prend en charge les paramètres de pagination.

### 8.4 Lire un utilisateur existant

Choisir un identifiant de la base de test :

```bash
USER_ID=123

curl -i "$BASE_URL/api/user/$USER_ID" \
  -H "Authorization: Bearer $TOKEN"
```

### 8.5 Créer un utilisateur fictif

Utiliser une adresse de test unique à chaque création, ou nettoyer les données du scénario précédent.

```bash
curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{
    "firstName": "Alice",
    "lastName": "Test",
    "email": "alice.curl@example.com",
    "password": "Demo-Curl-2026!",
    "role": "USER"
  }'
```

`Demo-Curl-2026!` est une valeur fictive publique, jamais un mot de passe de production.

Les valeurs du rôle observées dans l'enum sont `ADMIN`, `USER` et `PATIENT`. Cela décrit le format, pas une permission pour chaque appelant d'attribuer n'importe quel rôle.

La réponse attendue du contrôleur est `200 OK`, avec les champs :

```json
{
  "id": 123,
  "firstName": "Alice",
  "lastName": "Test",
  "email": "alice.curl@example.com",
  "role": "USER"
}
```

L'identifiant `123` est illustratif : reprendre la valeur réellement renvoyée.

### 8.6 Modifier l'utilisateur créé

```bash
# Remplacer par l'identifiant réellement obtenu à la création.
USER_ID=123

curl -i -X PUT "$BASE_URL/api/user/$USER_ID" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{
    "firstName": "Alice",
    "lastName": "Test Modifié",
    "email": "alice.curl@example.com",
    "role": "USER"
  }'
```

Le DTO de mise à jour consulté ne contient pas de champ `password`. Ne pas déduire qu'un mot de passe envoyé à cet endpoint sera modifié.

### 8.7 Supprimer uniquement l'utilisateur de ce scénario

```bash
# Vérifier USER_ID avant exécution.
curl -i -X DELETE "$BASE_URL/api/user/$USER_ID" \
  -H "Authorization: Bearer $TOKEN"
```

Le contrôleur prévoit `204 No Content` pour une suppression réussie.

### 8.8 Tester la validation du login

```bash
curl -i "$BASE_URL/auth/login" \
  -H 'Content-Type: application/json' \
  --data '{"email":"email-invalide","password":""}'
```

Le login utilise `@Valid` avec `@Email` et `@NotBlank` : une requête invalide doit être refusée, habituellement en `400`, selon la gestion d'erreur.

**Nuance importante :** les méthodes de création et de mise à jour du contrôleur utilisateur consulté ne portent pas `@Valid` sur leur `@RequestBody`. Les contraintes présentes dans leurs DTO ne suffisent donc pas, à elles seules, à garantir un refus MVC en `400`. Définir les attentes à partir du comportement réellement implémenté.

### 8.9 Nettoyer les secrets temporaires

Après utilisation, supprimer uniquement les fichiers de test créés pour ce scénario :

```bash
rm -- login.test.json
unset TOKEN
```

Ne pas utiliser de suppression globale du dossier de travail.

## 9. Cookies, session et CSRF

**Section générique :** le `back-user` consulté utilise un JWT Bearer, une politique stateless et désactive la protection CSRF. Les routes de session et `/api/csrf` présentées ici ne sont pas implémentées par les contrôleurs consultés.

### 9.1 Enregistrer et réutiliser les cookies

Pour une application dont le contrat de connexion accepte du JSON et crée une session :

```bash
umask 077

curl -i -c cookies.test.txt "$BASE_URL/auth/login" \
  -H 'Content-Type: application/json' \
  --data-binary @login.test.json
```

Puis :

```bash
curl -i -b cookies.test.txt -c cookies.test.txt \
  "$BASE_URL/api/me"
```

- `-c` enregistre les cookies reçus.
- `-b` réutilise les cookies du fichier.
- Utiliser les deux permet de conserver une éventuelle rotation de session.

Un formulaire Spring Security standard n'accepte pas nécessairement ce login JSON : voir l'exemple de formulaire plus bas.

Le fichier de cookies contient des secrets de session. Ne pas le versionner ni le partager.

### 9.2 HttpOnly ne bloque pas curl

`HttpOnly` protège l'accès aux cookies par les scripts du document dans un navigateur. Ce n'est pas une restriction empêchant un client HTTP tel que curl de conserver ou de présenter le cookie.

Un cookie HttpOnly peut donc être utilisé via `-b` et `-c`.

### 9.3 Exemple avec un endpoint anti-CSRF JSON

Supposons que l'application expose :

```http
GET /api/csrf

{"token":"..."}
```

La requête suivante obtient le jeton et conserve la session correspondante :

```bash
set -o pipefail
umask 077

if ! CSRF_TOKEN=$(
  curl -sS --fail-with-body \
    -b cookies.test.txt -c cookies.test.txt \
    "$BASE_URL/api/csrf" |
  jq -er '.token | strings | select(length > 0)'
); then
  printf 'Impossible de récupérer le jeton CSRF : arrêt.\n' >&2
  unset CSRF_TOKEN
  # Dans un script autonome, ajouter ici : exit 1
fi
```

Après succès uniquement :

```bash
curl -i "$BASE_URL/api/preferences" \
  -b cookies.test.txt -c cookies.test.txt \
  -H "X-CSRF-Token: $CSRF_TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{"theme":"dark"}'
```

Les noms doivent correspondre à la configuration réelle :

| Configuration courante Spring Security | Nom usuel |
|---|---|
| Jeton de session par défaut | En-tête `X-CSRF-TOKEN` ou paramètre `_csrf` |
| `CookieCsrfTokenRepository` avec conventions usuelles | Cookie `XSRF-TOKEN`, en-tête `X-XSRF-TOKEN` |

Les noms d'en-têtes HTTP ne sont pas sensibles à la casse. Les noms de cookies et de paramètres ne sont pas à traiter comme des noms d'en-têtes.

Le format du jeton exposé peut dépendre de la protection BREACH, du handler CSRF et du chargement différé. Employer le jeton et le mécanisme prévus par l'application plutôt que de recopier aveuglément une valeur.

**Spring Security ne crée pas automatiquement un endpoint `/api/csrf` pour toutes les applications.**

### 9.4 Tester un refus anti-CSRF

Avec une session valide mais sans jeton :

```bash
curl -i "$BASE_URL/api/preferences" \
  -b cookies.test.txt \
  -H 'Content-Type: application/json' \
  --data '{"theme":"light"}'
```

Si l'endpoint exige une preuve CSRF, la requête doit être refusée avant modification, souvent en `403`.

Comparer aussi avec un mauvais jeton. Vérifier l'absence d'effet métier, pas seulement le statut.

### 9.5 Ce que curl ne valide pas

curl ne reproduit pas le contexte d'une page web :

- il n'applique pas SOP et CORS comme un navigateur ;
- il ne constitue pas un test fidèle de `SameSite` ;
- il ne reproduit pas les politiques de cookies tiers ni les iframes ;
- il peut fabriquer librement des en-têtes comme `Origin`.

Pour vérifier `SameSite` et une protection CSRF complète, compléter avec un navigateur réel.

Après les tests :

```bash
rm -- cookies.test.txt
unset CSRF_TOKEN
```

## 10. Formulaires, fichiers et téléchargement

### 10.1 Formulaire URL-encoded

Exemple générique d'un login Spring Security par formulaire :

```bash
curl -i -c cookies.test.txt "$BASE_URL/login" \
  --data-urlencode 'username=compte-test@example.com' \
  --data-urlencode 'password=MotDePasse-De-Demo!'
```

Cela envoie du `application/x-www-form-urlencoded`, pas du JSON.

Si CSRF est activé, obtenir d'abord le jeton et ajouter le champ requis, souvent :

```bash
--data-urlencode "_csrf=$CSRF_TOKEN"
```

La réponse de succès peut être une redirection `302`. Un login formulaire ne se teste donc pas toujours en attendant un `200` JSON.

Le mot de passe inline est fictif ; pour un vrai compte de test, éviter son inscription dans l'historique.

### 10.2 Upload multipart

Si un contrôleur accepte un `MultipartFile` nommé `file` :

```bash
curl -i "$BASE_URL/api/files" \
  -H "Authorization: Bearer $TOKEN" \
  -F 'file=@./document-test.pdf;type=application/pdf' \
  --form-string 'description=Document de test'
```

Laisser curl construire `Content-Type: multipart/form-data` et son `boundary`. Ne pas fixer manuellement un en-tête multipart incomplet.

`@` signifie « envoyer le contenu du fichier ». `--form-string` traite le texte comme une valeur littérale et évite d'interpréter certains préfixes spéciaux.

### 10.3 Corps binaire brut

Si l'API attend un fichier directement dans le corps :

```bash
curl -i -X PUT "$BASE_URL/api/files/test-file/content" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/pdf' \
  --data-binary @document-test.pdf
```

Ce format est différent de multipart.

### 10.4 Télécharger dans un fichier choisi

```bash
curl -sS --fail-with-body \
  "$BASE_URL/api/files/test-file/content" \
  -H "Authorization: Bearer $TOKEN" \
  -o document-recu.pdf
```

`--fail-with-body` conserve aussi le corps d'une réponse d'erreur : si le serveur renvoie une erreur JSON, ce fichier pourrait contenir du JSON au lieu d'un PDF. Contrôler le statut et le type de contenu avant d'utiliser le résultat.

### 10.5 Suivre un flux SSE

Si un endpoint produit `text/event-stream` :

```bash
curl -N --max-time 30 "$BASE_URL/api/events" \
  -H 'Accept: text/event-stream'
```

`-N` désactive le buffering de sortie. Pour un flux qui reste ouvert, la limite de 30 secondes provoquera normalement un arrêt pour timeout.

## 11. Lire les réponses et tester les erreurs

### 11.1 En-têtes et corps

```bash
curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN"
```

Exemple :

```http
HTTP/1.1 200
Content-Type: application/json

[{"id":123,"firstName":"Alice","lastName":"Test","email":"alice.curl@example.com","role":"USER"}]
```

### 11.2 Code HTTP seulement

```bash
curl -sS -o /dev/null \
  -w '%{http_code}\n' \
  "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN"
```

`/dev/null` convient à Bash sous Linux, macOS et WSL. Sous Windows natif, adapter la destination.

Le statut `000` dans une sortie de diagnostic n'est pas une réponse HTTP du serveur : il indique qu'aucun statut HTTP exploitable n'a été reçu.

### 11.3 Sauvegarder séparément le corps et les en-têtes

```bash
umask 077

curl -sS \
  -D response.headers.txt \
  -o response.body.json \
  -w 'HTTP %{http_code}\n' \
  "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN"
```

Les fichiers peuvent contenir des données personnelles et des cookies. Les traiter comme sensibles et les supprimer après analyse.

### 11.4 Principaux statuts

| Statut | Interprétation fréquente |
|---|---|
| `200` | Succès avec représentation ou résultat |
| `201` | Ressource créée |
| `204` | Succès sans corps |
| `301`, `302`, `303`, `307`, `308` | Redirection ; analyser `Location` et la sémantique |
| `400` | Requête invalide, JSON mal formé ou validation rejetée |
| `401` | Authentification absente, invalide ou expirée |
| `403` | Accès refusé, par exemple autorisation ou CSRF |
| `404` | Route ou ressource introuvable selon le contexte |
| `405` | Méthode HTTP non prise en charge |
| `406` | Format de réponse demandé non disponible |
| `409` | Conflit métier, si le projet utilise ce statut |
| `415` | Type de contenu envoyé non pris en charge |
| `429` | Limitation de débit |
| `500` | Erreur interne non traitée correctement |
| `502`, `503`, `504` | Problème de disponibilité ou de passerelle |

Un handler personnalisé peut changer ces correspondances. Toujours examiner le corps et les logs serveur autorisés.

### 11.5 JSON mal formé

Sur une route JSON et avec l'authentification nécessaire :

```bash
curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{"email":'
```

Objectif : vérifier un refus contrôlé, généralement `400`, sans modification de données.

### 11.6 Mauvais Content-Type

```bash
curl -i "$BASE_URL/api/user" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: text/plain' \
  --data 'ceci-n-est-pas-un-objet-JSON'
```

Objectif : vérifier le comportement prévu, souvent `415`.

### 11.7 Mauvaise méthode

```bash
curl -i -X PATCH "$BASE_URL/api/user/123" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  --data '{"firstName":"Alice"}'
```

Le contrôleur consulté n'expose pas PATCH : si la requête passe les filtres de sécurité, un `405` est normalement attendu.

### 11.8 Ressource absente et droits

Ne pas supposer qu'un grand identifiant est forcément absent. Choisir un identifiant connu comme inexistant dans la base de test.

Pour tester un `403` métier, utiliser un compte valide qui ne possède pas le droit requis par une règle réellement définie. Un jeton invalide teste l'authentification, pas l'autorisation.

## 12. CORS et limites de curl

### 12.1 Ajouter une origine

```bash
curl -i "$BASE_URL/api/user" \
  -H 'Origin: http://localhost:3000' \
  -H "Authorization: Bearer $TOKEN"
```

Rechercher notamment :

```http
Access-Control-Allow-Origin: http://localhost:3000
Vary: Origin
```

Cela inspecte la réponse serveur. curl ne bloquera pas lui-même l'accès à la réponse si les en-têtes CORS sont incorrects.

### 12.2 Simuler une pré-vérification

```bash
curl -i -X OPTIONS "$BASE_URL/api/user" \
  -H 'Origin: http://localhost:3000' \
  -H 'Access-Control-Request-Method: POST' \
  -H 'Access-Control-Request-Headers: authorization,content-type'
```

Une réponse autorisant ce scénario doit fournir les permissions adaptées :

```http
Access-Control-Allow-Origin: http://localhost:3000
Access-Control-Allow-Methods: POST
Access-Control-Allow-Headers: authorization,content-type
```

Les valeurs peuvent être plus larges, selon la politique choisie. Si l'échange utilise des cookies avec credentials, vérifier aussi `Access-Control-Allow-Credentials: true`.

La pré-vérification ne porte normalement pas le Bearer de la requête réelle : elle annonce l'en-tête demandé dans `Access-Control-Request-Headers`.

Répéter avec une origine non autorisée : elle ne doit pas obtenir les permissions nécessaires.

### 12.3 Ce que ce test ne prouve pas

```text
curl reçoit une réponse
          |
          +-- ne prouve pas qu'un navigateur autorisera le frontend à la lire
          |
          +-- ne prouve pas que SameSite laissera passer le cookie
          |
          +-- ne prouve pas l'absence de CSRF
```

Compléter avec un test navigateur, particulièrement si frontend et backend utilisent des origines distinctes.

## 13. HTTPS, redirections et diagnostic réseau

### 13.1 Examiner une connexion

```bash
curl -v --connect-timeout 3 --max-time 10 \
  "$BASE_URL/api/user"
```

La sortie détaillée est surtout écrite sur stderr.

Si l'authentification est ajoutée, les traces peuvent contenir le jeton : ne pas les publier sans masquage.

### 13.2 Vérifier un certificat local

Avec une autorité de développement connue :

```bash
curl --cacert ./dev-ca.pem \
  'https://localhost:8443/api/products'
```

Le certificat doit également correspondre au nom d'hôte demandé.

### 13.3 Ne pas généraliser `-k`

```bash
# Diagnostic local exceptionnel uniquement.
curl -k -i 'https://localhost:8443/api/products'
```

`-k`, ou `--insecure`, désactive la vérification du certificat TLS. Le trafic peut être chiffré sans que l'identité du serveur soit correctement vérifiée.

Ne pas utiliser cette option comme correction d'un problème de certificat en production.

### 13.4 Examiner une redirection avant de la suivre

```bash
curl -i "$BASE_URL/ancienne-route"
```

Puis, pour une destination connue :

```bash
curl -L --max-redirs 5 "$BASE_URL/ancienne-route"
```

Pour les POST :

- `301`, `302` et `303` peuvent conduire curl à poursuivre en GET selon le cas ;
- `307` et `308` conservent normalement méthode et corps ;
- `-X` forcé peut perturber le comportement attendu lors des redirections.

Éviter d'associer machinalement `-L` à des commandes de modification ou contenant des secrets. Ne pas utiliser `--location-trusted` sans comprendre le transfert de credentials vers d'autres hôtes.

### 13.5 Codes de sortie curl fréquents

| Code de sortie | Sens fréquent |
|---|---|
| `0` | Transfert réussi ; pas forcément succès HTTP sans option adaptée |
| `6` | Résolution du nom d'hôte impossible |
| `7` | Connexion au serveur impossible |
| `22` | Erreur HTTP avec `--fail` ou `--fail-with-body` |
| `28` | Timeout |
| `35` | Erreur de connexion TLS |
| `60` | Certificat non vérifiable |

Pour inspecter le résultat immédiatement :

```bash
curl -sS --fail-with-body "$BASE_URL/api/user"
printf 'Code de sortie curl : %s\n' "$?"
```

Dans ce dernier exemple, `printf` devient la dernière commande. Pour propager l'échec dans un script, conserver le code et sortir explicitement avec celui-ci.

### 13.6 Ne pas rejouer automatiquement les écritures

`--retry` peut aider pour certaines lectures idempotentes, mais un retry mal choisi sur un POST peut dupliquer une opération si le serveur a traité la requête avant la coupure de connexion.

Ne pas activer de retry global pour une campagne CRUD. Prévoir une stratégie d'idempotence serveur si le besoin existe.

## 14. Mesurer les performances

### 14.1 Durée totale et premier octet

```bash
curl -sS -o /dev/null \
  -H "Authorization: Bearer $TOKEN" \
  -w 'HTTP=%{http_code}\nDNS=%{time_namelookup}s\nConnexion=%{time_connect}s\nPremier_octet=%{time_starttransfer}s\nTotal=%{time_total}s\n' \
  "$BASE_URL/api/user"
```

Ces temps sont mesurés depuis le début de l'opération et ne représentent pas tous des durées de phases indépendantes.

Le temps jusqu'au premier octet inclut notamment le réseau et le traitement serveur. Ce n'est pas uniquement le temps d'exécution de la méthode Java.

### 14.2 Interpréter avec prudence

Les premiers appels peuvent être plus lents à cause de :

- démarrage et initialisation ;
- chargement des classes et JIT ;
- établissement des connexions ;
- caches froids ;
- accès base de données.

curl sert à des mesures ponctuelles et du diagnostic. Pour un test de charge, utiliser un outil dédié et un environnement autorisé.

## 15. Automatiser un test simple

### 15.1 Vérifier statut et structure JSON

Script Bash autonome, à adapter dans un fichier local. Il suppose un backend déjà démarré, `jq` disponible et un JWT valide.

Il ne crée ni ne supprime de ressource.

```bash
#!/usr/bin/env bash
set -euo pipefail
umask 077

BASE_URL="${BASE_URL:-http://localhost:8081}"

command -v curl >/dev/null || {
  printf 'curl est requis.\n' >&2
  exit 1
}

command -v jq >/dev/null || {
  printf 'jq est requis.\n' >&2
  exit 1
}

read -r -s -p 'JWT de test : ' TOKEN
printf '\n'

if [[ -z "$TOKEN" ]]; then
  printf 'Un JWT non vide est requis.\n' >&2
  exit 1
fi

BODY_FILE=$(mktemp)
trap 'rm -f -- "$BODY_FILE"; unset TOKEN' EXIT

if ! HTTP_CODE=$(
  curl -sS \
    --connect-timeout 3 \
    --max-time 15 \
    -H @<(printf 'Authorization: Bearer %s\n' "$TOKEN") \
    -o "$BODY_FILE" \
    -w '%{http_code}' \
    "$BASE_URL/api/user"
); then
  printf 'Échec réseau pendant la lecture des utilisateurs.\n' >&2
  exit 1
fi

if [[ "$HTTP_CODE" != '200' ]]; then
  printf 'Échec : HTTP 200 attendu, reçu %s.\n' "$HTTP_CODE" >&2
  printf 'Corps non affiché pour éviter de divulguer des données.\n' >&2
  exit 1
fi

if ! jq -e '
  type == "array" and
  all(.[];
    type == "object" and
    (.id | type == "number") and
    (.email | type == "string") and
    (has("password") | not)
  )
' "$BODY_FILE" >/dev/null; then
  printf 'Échec : réponse JSON inattendue ou champ password présent.\n' >&2
  exit 1
fi

printf 'OK : HTTP 200, liste JSON et structure minimale conformes.\n'
```

Le script vérifie une structure minimale, pas tout le contrat métier. Une liste vide est acceptée. Adapter les assertions si le scénario exige un compte précis ou une liste non vide.

### 15.2 Ne pas confondre smoke test et tests complets

| Outil | Objectif |
|---|---|
| curl | Explorer l'API et vérifier quelques échanges |
| Script Bash + curl | Smoke tests et vérifications simples de déploiement |
| MockMvc | Tester le comportement web Spring dans un environnement contrôlé |
| Tests d'intégration HTTP | Tester le serveur, la sécurité et ses dépendances selon le périmètre |
| Navigateur automatisé | Vérifier CORS, cookies, SameSite et parcours frontend |

Une campagne utile doit couvrir les succès, les erreurs, les droits et les effets réels en base.

## 16. Endpoints spécifiques à Spring Boot

### 16.1 Actuator

**Uniquement si Actuator est ajouté, exposé et autorisé :**

```bash
curl -i "$BASE_URL/actuator/health"
```

Réponse fréquente :

```json
{
  "status": "UP"
}
```

L'URL et le port de management peuvent être différents de ceux de l'application.

Le `pom.xml` consulté de `back-user` ne contient pas de dépendance Actuator : ne pas supposer que cette route y existe.

Les endpoints de management sensibles ne doivent pas être ouverts publiquement pour faciliter les tests.

### 16.2 OpenAPI et Swagger

Si une intégration telle que springdoc est installée et configurée :

```bash
curl -sS --fail-with-body "$BASE_URL/v3/api-docs" \
  -o openapi.test.json
```

Cette URL est conventionnelle, pas garantie.

Le `pom.xml` consulté ne déclare pas springdoc : cet exemple est générique.

### 16.3 Lire les erreurs Spring

Selon la version et la configuration, les erreurs peuvent être :

- un JSON propre au projet ;
- un objet Problem Details ;
- une réponse de Spring Security ;
- une réponse HTML ;
- une réponse sans corps.

Ne pas coder une assertion sur `.message` ou `.errors` sans avoir vérifié le contrat réel.

## 17. Fiche mémo et bonnes pratiques

### 17.1 Commandes rapides

Dans ce tableau, `/api/items` est un endpoint générique à remplacer.

| Besoin | Commande |
|---|---|
| GET | `curl -i "$BASE_URL/api/items"` |
| GET authentifié | `curl -i "$BASE_URL/api/items" -H "Authorization: Bearer $TOKEN"` |
| Paramètre encodé | `curl -G "$BASE_URL/api/items" --data-urlencode 'name=Test avec espace'` |
| POST JSON | `curl -i "$BASE_URL/api/items" -H 'Content-Type: application/json' --data '{"name":"Test"}'` |
| JSON depuis un fichier | `curl -i "$BASE_URL/api/items" -H 'Content-Type: application/json' --data-binary @item.json` |
| PUT | `curl -i -X PUT "$BASE_URL/api/items/123" -H 'Content-Type: application/json' --data '{"name":"Modifié"}'` |
| DELETE de test | `curl -i -X DELETE "$BASE_URL/api/items/123"` |
| Statut seul | `curl -sS -o /dev/null -w '%{http_code}\n' "$BASE_URL/api/items"` |
| Cookies lus et actualisés | `curl -b cookies.test.txt -c cookies.test.txt "$BASE_URL/api/me"` |
| Timeout | `curl --connect-timeout 3 --max-time 10 "$BASE_URL/api/items"` |
| Erreurs HTTP détectées | `curl -sS --fail-with-body "$BASE_URL/api/items"` |

### 17.2 Checklist avant de conclure qu'un endpoint fonctionne

- [ ] Le bon profil et la bonne base sont utilisés.
- [ ] L'URL, le port et le contexte sont corrects.
- [ ] La méthode correspond au contrôleur.
- [ ] Les en-têtes et le format du corps sont corrects.
- [ ] Le statut est celui prévu par le contrat.
- [ ] Le corps a la bonne structure et ne révèle aucun secret.
- [ ] Les droits sont testés avec plusieurs identités adaptées.
- [ ] L'absence et l'invalidité de l'authentification sont refusées.
- [ ] Les données invalides sont refusées sans effet indésirable.
- [ ] Les effets métier sont vérifiés après les écritures.
- [ ] Les tests de navigateur complètent curl pour CORS et SameSite.
- [ ] Les fichiers de cookies, de login et les réponses sensibles sont nettoyés.

### 17.3 Sources

- [Manuel officiel curl](https://curl.se/docs/manpage.html)
- [Documentation pédagogique Everything curl](https://everything.curl.dev/)
- [Référence Spring Boot](https://docs.spring.io/spring-boot/reference/)
- [Référence Spring Security](https://docs.spring.io/spring-security/reference/)
- [Protection CSRF avec Spring Security](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
- [Intégration CORS avec Spring Security](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html)

**À retenir :** curl permet de construire précisément une requête et d'observer la réponse du backend. Il ne remplace ni les assertions métier, ni les tests d'autorisation, ni le comportement de sécurité d'un navigateur.
