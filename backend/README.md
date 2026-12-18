[⬅️ Retour au README principal](../README.md)

# Documentation Backend — ClickUp

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)

## Table des matières

- [Arborescence du dossier backend](#arborescence-du-dossier-backend)
- [Modèle de données et persistance (SQLite)](#modèle-de-données-et-persistance-sqlite)
- [Publication d'une idée - règles métiers](#publication-dune-idée---règles-métiers)
- [Algorithme de profanity](#algorithme-de-profanity)
- [Intégration LLM](#intégration-llm)
- [Algorithme de similarité](#algorithme-de-similarité)
- [Sécurité et gestion des droits](#sécurité-et-gestion-des-droits)
- [Tests unitaires et stratégie de validation](#tests-unitaires-et-stratégie-de-validation)

---

## Arborescence du dossier backend

```text
backend/
├── HTTP Request/
│   ├── tests_creation_idee.http
│   ├── tests_idees_validees.http
│   ├── tests_inscriptions_email.http
│   └── tests_similarites_idees.http
├── src/
│   ├── main/
│   │   ├── java/com/ecam/clickup/
│   │   │   ├── client/
│   │   │   │   ├── EmbeddingClient.java
│   │   │   │   └── ProfanityClient.java
│   │   │   ├── config/
│   │   │   │   ├── AuthInterceptor.java
│   │   │   │   ├── DatabaseSeeder.java
│   │   │   │   ├── PasswordConfig.java
│   │   │   │   ├── UtilisateurMigration.java
│   │   │   │   └── WebConfig.java
│   │   │   ├── controllers/
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── IdeeController.java
│   │   │   │   ├── IdeeValideeController.java
│   │   │   │   ├── ImageController.java
│   │   │   │   ├── ReactionController.java
│   │   │   │   ├── UtilisateurController.java
│   │   │   │   └── VoteController.java
│   │   │   ├── dto/
│   │   │   │   ├── CategorieRequest.java
│   │   │   │   ├── IdeeProfilResponse.java
│   │   │   │   ├── IdeeSimilaire.java
│   │   │   │   ├── LoginRequest.java
│   │   │   │   ├── ProfileUpdateRequest.java
│   │   │   │   ├── ReactionRequest.java
│   │   │   │   ├── ResultatVote.java
│   │   │   │   ├── SuppressionRequest.java
│   │   │   │   ├── TransfertTopResponse.java
│   │   │   │   └── VoteRequest.java
│   │   │   ├── exceptions/
│   │   │   │   ├── AccesRefuseException.java
│   │   │   │   └── IdeesSimilairesException.java
│   │   │   ├── models/
│   │   │   │   ├── FloatArrayConverter.java
│   │   │   │   ├── Idee.java
│   │   │   │   ├── IdeeValidee.java
│   │   │   │   ├── Image.java
│   │   │   │   ├── Reaction.java
│   │   │   │   ├── Utilisateur.java
│   │   │   │   └── Vote.java
│   │   │   ├── repositories/
│   │   │   │   ├── IdeeRepository.java
│   │   │   │   ├── IdeeValideeRepository.java
│   │   │   │   ├── ImageRepository.java
│   │   │   │   ├── ReactionRepository.java
│   │   │   │   ├── UtilisateurRepository.java
│   │   │   │   └── VoteRepository.java
│   │   │   ├── services/
│   │   │   │   ├── EmailService.java
│   │   │   │   ├── IdeeService.java
│   │   │   │   ├── IdeeValideeService.java
│   │   │   │   ├── ImageService.java
│   │   │   │   ├── RapportPdfService.java
│   │   │   │   ├── ReactionService.java
│   │   │   │   ├── UtilisateurService.java
│   │   │   │   └── VoteService.java
│   │   │   └── ClickupApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/com/ecam/clickup/
│           ├── AccesRefuseExceptionTest.java
│           ├── AuthControllerTest.java
│           ├── AuthInterceptorTest.java
│           ├── ClickupApplicationTests.java
│           ├── EmailServiceTest.java
│           ├── FloatArrayConverterTest.java
│           ├── IdeeServiceCreationTest.java
│           ├── IdeeServiceTest.java
│           ├── IdeeValideeServiceTest.java
│           ├── ImageServiceTest.java
│           ├── PasswordEtDonneesSensiblesTest.java
│           ├── ProfanityClientTest.java
│           ├── RapportPdfServiceTest.java
│           ├── ReactionServiceTest.java
│           ├── UtilisateurServiceTest.java
│           └── VoteServiceTest.java
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Modèle de données et persistance (SQLite)

1. Diagramme relationnel

```mermaid
erDiagram
    utilisateur {
        integer id PK
        varchar email
        varchar mot_de_passe
        varchar pseudo UK
        varchar role
        varchar annee_etudes
    }

    idee {
        integer id PK
        varchar titre
        text description
        varchar categorie
        varchar annee_concernee
        varchar statut
        timestamp date_creation
        integer score_up
        integer score_down
        text embedding
        timestamp delete_date
        varchar delete_reason
        bigint auteur_id FK
    }

    idee_validee {
        integer id PK
        varchar titre
        text description
        varchar chemin_image
        timestamp date_debut
        timestamp date_fin
        timestamp date_validation
        varchar lieu
        integer score_final
        varchar statut
        bigint admin_id FK
        bigint idee_id FK "unique"
    }

    image {
        integer id PK
        varchar chemin_fichier
        bigint idee_id FK
    }

    vote {
        integer id PK
        integer valeur
        bigint idee_id FK
        bigint utilisateur_id FK
    }

    reaction {
        integer id PK
        varchar type_emoji
        bigint idee_id FK
        bigint utilisateur_id FK
    }

    utilisateur ||--o{ idee : "propose"
    utilisateur ||--o{ vote : "effectue"
    utilisateur ||--o{ reaction : "ajoute"
    utilisateur |o--o{ idee_validee : "valide"
    idee |o--o| idee_validee : "devient"
    idee ||--o{ image : "possède"
    idee ||--o{ vote : "reçoit"
    idee ||--o{ reaction : "reçoit"
```

2. unicité de données ( ne peut voter qu'une fois, id)

- **Identifiants uniques :** chaque table dispose d'une clé primaire `id` unique.
- **Règles métier :** un étudiant ne peut enregistrer qu'un seul **vote** et une seule **réaction** par idée (unicité sur le couple `utilisateur_id` / `idee_id`), chaque **pseudo** est unique (`uk_utilisateur_pseudo`), et une idée ne peut être liée qu'à une seule **idée validée** (`idee_id` unique).

3. suppression en cascade (modérateur supprime une idée, qu'est-ce qui est supprimé avec?)

- **Suppression logique immédiate :** lorsqu'un modérateur supprime une idée, elle passe simplement au statut `SUPPRIMEE` (avec date et motif) sans effacement immédiat en base.
- **Purge définitive en cascade :** après le délai configuré (30 jours par défaut), la purge automatique supprime définitivement l'idée ainsi que tous ses **votes**, **réactions**, **entrées `image`** et fichiers associés sur disque.
- **Préservation d'`IdeeValidee` :** si l'idée avait été validée, son entrée dans `idee_validee` (et son image) est conservée intacte, son champ `idee_id` passant simplement à `NULL`.

## Publication d'une idée - règles métiers

Avant d'être enregistrée, chaque idée passe par une série de vérifications dans
`IdeeService.creer()`:

1. **Limite de publication** : une requête en base.
2. **Check de profanité** : Est-ce que le contenu est correct et approprié ?(voir _Algorithme de profanity_)
3. **Validation par le LLM** : est-ce une idée valide + est-ce que l'image est appropriée ?(voir _intégration LLM_)
4. **Détection de doublons** : embeddings (voir _Algorithme de similarité_)
5. **Sauvegarde** de l'idée et de son embedding.

Si une étape échoue, les suivantes ne sont pas exécutées. Un étudiant qui a atteint
sa limite ne déclenche donc aucun appel au LLM ni au service d'embeddings.

### Limite de publication

Chaque étudiant peut publier au maximum **5 idées sur les 7 derniers jours**
(fenêtre glissante, et non par semaine calendaire). Cela évite le spam et incite
à proposer des idées réfléchies.

- La limite se configure dans `application.properties` (clé `ideas.max-per-week`).
- Le comptage est fait par une requête dérivée Spring Data :
  `countByAuteurIdAndDateCreationAfter(auteurId, maintenant - 7 jours)`.
- La limite s'applique même avec `?forcer=true` : forcer ne contourne que la
  détection de doublons.
- Si la limite est atteinte, le backend répond **400 Bad Request** avec le message
  « Vous avez atteint la limite de 5 idées sur les 7 derniers jours. »

## Algorithme de profanity

Pour assurer la modération des idées publiées sur la plateforme, nous avons intégré un algorithme permettant de détecter les propos offensants, notamment les jurons et les insultes en français, ainsi que les caractères spéciaux pouvant être associés à des tentatives de spam.

### 1. Algorithme de détection des jurons

Pour cette fonctionnalité, nous avons utilisé le projet open source [French Profanity Filter](https://www.npmjs.com/package/profanity-checker-fr), disponible sous licence MIT sur GitHub.

Il s'agit d'un module Node.js léger, conçu pour identifier et filtrer les mots offensants dans des phrases en français. Son intégration permet notamment de modérer les contenus générés par les utilisateurs.

**Installation :**

```bash
npm install profanity-checker-fr
```

**Importation des modules :**

```typescript
import { ProfanityConfig, ProfanityChecker } from "profanity-checker-fr";
```

**Détection des mots interdits :**

La méthode `hasBadWords()` permet de vérifier si une phrase contient au moins un mot appartenant à la liste des termes interdits. Elle retourne une valeur booléenne (`true` ou `false`).

```typescript
const sentence = "Ceci est un exemple de phrase contenant un juron.";

const containsBadWords = ProfanityChecker.hasBadWords(sentence);
```

**Censure des mots interdits :**

La méthode `censoredSentence()` permet de remplacer les mots détectés par des caractères de substitution, afin de masquer les termes offensants.

```typescript
const sentence = "This is a bad example test con";

const censored = ProfanityChecker.censoredSentence(sentence);
```

**Configuration personnalisée :**

Le module permet également d'adapter la liste des mots interdits et de définir une liste blanche (_whitelist_) afin d'éviter de bloquer certains termes légitimes.

```typescript
// Personnalisation du caractère de censure
ProfanityConfig.changeCensoredWords("$");

// Ajout de mots à la liste des termes interdits
ProfanityConfig.addBadWords(["test", "example"]);

// Ajout de mots à la liste blanche
ProfanityConfig.addWhiteList(["example"]);
```

### 2. Détection des caractères spéciaux et du spam

En complément de la détection des jurons, nous avons également intégré une vérification des caractères spéciaux afin d'identifier les contenus potentiellement assimilables à du spam.

Cette vérification vise notamment à repérer les utilisations anormales ou excessives de caractères spéciaux dans les idées soumises par les utilisateurs.

### 3. Documentation et référence

Le fonctionnement complet du module, ses différentes méthodes et ses possibilités de configuration sont disponibles dans sa documentation officielle :

- **Projet GitHub :** [French Profanity Filter](https://github.com/)
- **Package npm :** [profanity-checker-fr](https://www.npmjs.com/package/profanity-checker-fr)

Le module est distribué sous licence MIT.

## Intégration LLM

Avant d'enregistrer une nouvelle idée en base de données, le backend soumet son contenu à un contrôle de modération assuré par un LLM (**Groq** en priorité, puis **Gemini**). **Gemini** agit comme modèle de secours (_fallback_) lorsqu'un dépassement du quota de requêtes autorisées survient sur Groq.

### Fonctionnement

- **Modération textuelle :** Analyse du titre afin de détecter tout contenu inapproprié ou hors sujet. Le texte est encapsulé dans des balises `<texte>...</texte>` puis soumis au LLM selon un prompt système dédié. Les filières, années et cours extraits par le modèle sont ensuite comparés au référentiel officiel défini dans `cours.ts` (sauf si l'étudiant propose d'ajouter un nouveau cours).
- **Modération visuelle :** Inspection de l'image jointe à la publication afin de vérifier qu'elle respecte la charte de l'ECAM. L'image est d'abord redimensionnée temporairement avec **Sharp** afin de réduire sa taille et sa consommation en tokens, puis analysée par le LLM via une double barrière combinant ses filtres de sécurité natifs (activés selon nos paramètres) et un prompt dédié.
- **Décision et retour :** Le service renvoie un verdict structuré indiquant si la publication est autorisée ou rejetée, accompagné du motif. En cas de refus, `IdeeService` bloque l'enregistrement.

### Structure des réponses attendues (TypeScript)

Les deux fonctions de modération imposent une sortie JSON typée. L'utilisation de `boolean | null` permet de distinguer un refus de modération (`false`) d'une indisponibilité.

```ts
// Forme de réponse attendue pour l'analyse textuelle
export type ResultatAnalyse = {
  est_une_idee: boolean | null;
  cours?: string | null;
  filiere?: string | null;
  annee?: string | null;
  propose_nouveau_cours?: boolean;
  raison: string;
};

// Forme de réponse attendue pour l'analyse d'image
export type ResultatImage = {
  est_decente: boolean | null;
  raison: string;
};
```

## Algorithme de similarité

### Objectif

Avant de publier une idée, le système vérifie si une idée au sens proche existe
déjà, pour éviter les doublons et concentrer les votes sur une seule proposition.

### Principe

On compare le **sens** des textes, et pas leurs mots. Le titre de chaque idée est
converti en **embedding** (un vecteur qui représente son sens) par le modèle
`paraphrase-multilingual-mpnet-base-v2` (sentence-transformers). Ce modèle est
pré-entraîné, multilingue et spécialisé dans la détection de paraphrases.

Les vecteurs sont normalisés, donc la similarité cosinus se réduit à un produit
scalaire : `similarité(A, B) = A · B`. Au-delà d'un seuil de **0.55**, deux idées
sont considérées comme similaires. Le seuil se configure dans
`backend/src/main/resources/application.properties` (clé `ideas.similarity-threshold`).

### Fonctionnement

    [React] → [Spring Boot] → POST /embed → [Service Python FastAPI]

1. L'étudiant soumet une idée (`POST /api/idees`).
2. `IdeeService` récupère l'embedding du titre auprès du service Python et le
   compare aux embeddings des idées existantes, stockés en base.
3. Si des idées dépassent le seuil, le backend répond **409 Conflict** avec les
   5 idées les plus proches.
4. L'étudiant peut alors voter pour une idée existante, ou publier quand même
   avec `?forcer=true`.
5. À la sauvegarde, l'embedding de la nouvelle idée est stocké en base : il n'est
   calculé qu'une seule fois.

### Choix d'architecture

- **Microservice Python séparé** : les outils de ML existent en Python. Le modèle
  est chargé une seule fois, et on peut le changer sans toucher au backend Java.
- **Avertir plutôt que bloquer** : un score n'est jamais fiable à 100 %, donc
  l'utilisateur garde le dernier mot.
- **Exception métier + `@ExceptionHandler`** : la détection reste dans la couche
  service, et le controller ne fait que traduire le résultat en HTTP.
- **Seuil configurable** : il est réglable sans recompiler le code.

## Sécurité et gestion des droits

Le backend n'utilise pas Spring Security complet : seule la librairie `spring-security-crypto` est importée pour le hachage. L'authentification repose sur la session HTTP de Spring et un intercepteur.

### Déroulement de la connexion

1. `POST /api/auth/login` : `AuthController` appelle `UtilisateurService.connecter()`, qui cherche l'utilisateur par e-mail et compare le mot de passe avec `passwordEncoder.matches()`.
2. Si les identifiants sont corrects, l'id de l'utilisateur est enregistré en session (`userId`) et le cookie `token` est envoyé au navigateur. Sinon, réponse `401`.
3. `GET /api/auth/me` renvoie l'utilisateur connecté (utilisé par le frontend pour connaître le rôle).
4. `POST /api/auth/logout` invalide la session et fait expirer le cookie.

#### Diagramme de séquence de la connexion

```mermaid
sequenceDiagram
    autonumber
    participant B as Navigateur<br/>(LoginForm)
    participant N as Next.js<br/>(rewrite)
    participant C as AuthController
    participant S as UtilisateurService<br/>+ Repository

    B->>N: POST /api/auth/login<br/>{email, motDePasse}
    N->>C: proxy vers :8080
    C->>S: connecter(email, mdp)
    S->>S: findByEmail(email)
    S->>S: passwordEncoder.matches(mdp, hash)
    S-->>C: Optional#lt;Utilisateur#gt;
    alt Identifiants corrects
        C->>C: getSession(true).setAttribute("userId", id)
        C-->>N: 200 + JSON utilisateur<br/>Set-Cookie: token=idSession (HttpOnly)
        N-->>B: réponse + cookie
        B->>B: router.push('/')
    else Identifiants incorrects
        C-->>N: 401 (aucune session créée)
        N-->>B: 401
        B->>B: affiche « Email ou mot de passe incorrect »
    end
```

Ensuite, le navigateur renvoie automatiquement le cookie `token` à chaque requête : `AuthInterceptor` retrouve la session et vérifie qu'elle contient un `userId`, sinon il répond `401`.

### Classes concernées

| Classe                              | Rôle                                                                                                                                                                  |
| :---------------------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `PasswordConfig`                    | Déclare le `BCryptPasswordEncoder` utilisé à l'inscription et à la connexion.                                                                                         |
| `Utilisateur`                       | Le champ `motDePasse` est en écriture seule (`@JsonProperty(access = WRITE_ONLY)`), il n'apparaît jamais dans les réponses JSON.                                      |
| `UtilisateurService`                | Hache le mot de passe et force le rôle `ELEVE` à l'inscription.                                                                                                       |
| `AuthInterceptor`                   | Refuse avec `401` toute requête sans `userId` en session.                                                                                                             |
| `WebConfig`                         | Applique l'intercepteur à `/api/**`, sauf `/api/auth/login` et `/api/auth/logout`. L'inscription (`POST /api/utilisateurs`) est laissée publique dans l'intercepteur. |
| Controllers                         | Récupèrent l'utilisateur connecté avec `@SessionAttribute("userId")`.                                                                                                 |
| `IdeeService`, `IdeeValideeService` | Vérifient le rôle avec `verifierAdmin()` avant chaque action d'administration.                                                                                        |
| `AccesRefuseException`              | Convertie en réponse `403` par le `@ExceptionHandler` de `IdeeController`.                                                                                            |

### Droits par route

| Route                                                                                            | Accès                                                           |
| :----------------------------------------------------------------------------------------------- | :-------------------------------------------------------------- |
| `POST /api/auth/login`, `POST /api/auth/logout`                                                  | Public                                                          |
| `POST /api/utilisateurs` (inscription)                                                           | Public                                                          |
| `GET /api/auth/me`, `PUT /api/auth/me`                                                           | Connecté                                                        |
| `GET /api/idees`, `GET /api/idees/mes-idees`, `POST /api/idees`                                  | Connecté                                                        |
| `POST /api/idees/{id}/votes`, `POST /api/idees/{id}/reactions`                                   | Connecté                                                        |
| `GET /api/idees/deleted`                                                                         | Connecté (ELEVE : ses idées, ADMIN : toutes)                    |
| `DELETE /api/idees/{id}`, `PATCH /api/idees/{id}/categorie`                                      | ADMIN                                                           |
| `GET /api/idees-validees`                                                                        | Connecté (ELEVE : VALIDEE uniquement, ADMIN : tous les statuts) |
| `GET /api/idees-validees/{id}/image`                                                             | Connecté (ADMIN si l'idée est EN_ATTENTE)                       |
| `POST`, `PUT`, `DELETE /api/idees-validees/...`, `PATCH .../{id}/valider`, `POST .../{id}/image` | ADMIN                                                           |
| `POST /api/idees-validees/transferer-top`, `GET /api/idees-validees/rapport-apercu`              | ADMIN                                                           |

### Codes de retour

| Code  | Signification                                                    |
| :---- | :--------------------------------------------------------------- |
| `401` | Pas de session valide (non connecté ou identifiants incorrects). |
| `403` | Utilisateur connecté mais rôle insuffisant.                      |

### Configuration (`application.properties`)

```properties
server.servlet.session.cookie.name=token
server.servlet.session.cookie.http-only=true
server.servlet.session.cookie.same-site=lax

# false = authentification désactivée, l'utilisateur dev-user-id est simulé
app.auth.enabled=${AUTH_ENABLED:true}
app.auth.dev-user-id=1
```

`AUTH_ENABLED=false` sert uniquement au développement et ne doit jamais être utilisé en production.

### Limites et améliorations

- **Spring Security :** l'utiliser à la place de l'intercepteur maison apporterait la protection CSRF, la gestion des rôles par annotations (`@PreAuthorize`) et un filtrage plus robuste.
- **Rôle en `String` :** un `enum` éviterait les erreurs de saisie (`"ADMIN"` comparé en dur à plusieurs endroits).
- **Tentatives de connexion :** aucune limite n'existe, une protection contre le brute force serait utile.
- **Sessions en mémoire :** elles sont perdues au redémarrage du conteneur. Un stockage partagé (Spring Session) serait nécessaire pour plusieurs instances.
- **Cookie `Secure` :** à activer dès que l'application est servie en HTTPS.

## Tests unitaires et stratégie de validation

### Stratégie

Le backend est validé à trois niveaux :

1. **Tests unitaires (JUnit 5 + Mockito)** : chaque service est testé seul. Les repositories, les clients HTTP (LLM, embeddings) et l'envoi d'e-mails sont remplacés par des _mocks_. Les tests n'ont donc besoin ni de la base SQLite, ni du LLM, ni du service Python, et tournent en quelques secondes.
2. **Tests des clients HTTP** : `ProfanityClient` est testé contre un faux serveur HTTP local (`com.sun.net.httpserver.HttpServer`) qui renvoie des réponses JSON préparées, pour vérifier la traduction des erreurs `400` en refus.
3. **Test d'intégration et tests manuels** : `ClickupApplicationTests` (`@SpringBootTest`) vérifie que le contexte Spring démarre. Les fichiers `.http` du dossier `HTTP Request/` permettent de rejouer à la main les scénarios complets (création d'idée, doublons, idées validées, inscription) sur le backend lancé.

Conventions utilisées dans les tests :

- noms de méthodes au format `methode_situation_resultatAttendu` (ex. `creer_limiteAtteinte_doitRefuserSansAppelerLeLLMNiLesEmbeddings`) ;
- les mocks sont en mode strict (`MockitoExtension`) : un _stub_ inutile fait échouer le test ;
- quand une action doit être bloquée, on vérifie aussi qu'**aucun effet de bord** n'a eu lieu (`verify(..., never()).save(...)`, `verifyNoInteractions(...)`) ;
- les champs injectés par `@Value` sont fixés avec `ReflectionTestUtils.setField` ;
- les fichiers sont écrits dans un dossier temporaire (`@TempDir`), jamais dans `uploads/`.

### Lancer les tests

```bash
cd backend
./mvnw test                                  # tous les tests (mvnw.cmd test sous Windows)
./mvnw test -Dtest=AuthInterceptorTest       # une seule classe
./mvnw test -Dtest='!ClickupApplicationTests' # uniquement les tests unitaires
```

### Contenu des tests

| Classe de test                   | Classe testée                           | Ce qui est vérifié                                                                                                                                                                                                                                                                                                                |   Nb    |
| :------------------------------- | :-------------------------------------- | :-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | :-----: |
| `AuthInterceptorTest`            | `AuthInterceptor`                       | 401 sans session ou sans `userId`, aucune session créée pour un visiteur, inscription publique uniquement en `POST /api/utilisateurs`, mode dev (`AUTH_ENABLED=false`).                                                                                                                                                           |    8    |
| `AuthControllerTest`             | `AuthController`                        | Session créée seulement si les identifiants sont corrects, 401 sinon, déconnexion qui invalide la session et fait expirer le cookie `token`.                                                                                                                                                                                      |    3    |
| `UtilisateurServiceTest`         | `UtilisateurService`                    | Mot de passe haché, rôle forcé à `ELEVE` et id ignoré à l'inscription, e-mail unique, connexion (bon / mauvais mot de passe, e-mail inconnu), profil (pseudo unique → 409, année invalide → 400, normalisation).                                                                                                                  |   10    |
| `PasswordEtDonneesSensiblesTest` | `PasswordConfig`, `Utilisateur`, `Idee` | BCrypt, hash salé et sans le mot de passe en clair, `motDePasse` en écriture seule dans le JSON, auteur d'une idée jamais sérialisé.                                                                                                                                                                                              |    6    |
| `IdeeValideeServiceTest`         | `IdeeValideeService`                    | 403 pour un élève sur toutes les actions d'administration, visibilité selon le rôle (élève : `VALIDEE` uniquement, image d'une idée `EN_ATTENTE` interdite), validation des champs et des dates, transfert depuis l'urne sans doublon, Top 3 mensuel (0 idée, succès, échec de l'e-mail).                                         |   21    |
| `IdeeServiceTest`                | `IdeeService`                           | Suppression logique par un admin, refus pour un élève, idée introuvable.                                                                                                                                                                                                                                                          |    3    |
| `IdeeServiceCreationTest`        | `IdeeService`                           | Ordre des contrôles à la publication : limite de 5 idées / 7 jours (même avec `forcer`), refus du LLM, public visé transmis au LLM, initialisation des champs, embedding stocké, service d'embedding indisponible, doublons (409) et `forcer=true`, tri et limite à 5 des idées similaires, droits (catégorie, idées supprimées). |   17    |
| `VoteServiceTest`                | `VoteService`                           | Valeur limitée à +1 / -1, premier vote, annulation (même flèche), changement de sens sans second vote, votes de l'utilisateur.                                                                                                                                                                                                    |    7    |
| `ReactionServiceTest`            | `ReactionService`                       | Liste blanche des emojis, création, retrait, remplacement sans doublon, compteurs par idée.                                                                                                                                                                                                                                       |    8    |
| `ImageServiceTest`               | `ImageService`                          | Fichier vide ou non-image refusé, modération LLM **avant** toute écriture sur disque (refus ou LLM indisponible → rien n'est écrit), nom de fichier généré (UUID), lecture d'un fichier absent.                                                                                                                                   |    8    |
| `FloatArrayConverterTest`        | `FloatArrayConverter`                   | Aller-retour `float[]` ↔ texte SQLite sans perte, `null`, notation scientifique.                                                                                                                                                                                                                                                  |    3    |
| `ProfanityClientTest`            | `ProfanityClient`                       | Réponse valide du LLM, erreur 400 traduite en refus (texte et image).                                                                                                                                                                                                                                                             |    3    |
| `RapportPdfServiceTest`          | `RapportPdfService`                     | Liste vide refusée, PDF généré valide (signature `%PDF-`).                                                                                                                                                                                                                                                                        |    2    |
| `EmailServiceTest`               | `EmailService`                          | Aucun e-mail sans idée, e-mail avec expéditeur, destinataire, sujet et PDF en pièce jointe.                                                                                                                                                                                                                                       |    2    |
| `AccesRefuseExceptionTest`       | `AccesRefuseException`                  | Message conservé, exception non vérifiée.                                                                                                                                                                                                                                                                                         |    1    |
| `ClickupApplicationTests`        | Application                             | Démarrage du contexte Spring.                                                                                                                                                                                                                                                                                                     |    1    |
| **Total**                        |                                         |                                                                                                                                                                                                                                                                                                                                   | **103** |

### Tests de sécurité

Une partie des tests vise spécifiquement les risques décrits dans [Sécurité et gestion des droits](#sécurité-et-gestion-des-droits) :

| Risque                                                                               | Protection                                                         | Tests                                                                  |
| :----------------------------------------------------------------------------------- | :----------------------------------------------------------------- | :--------------------------------------------------------------------- |
| Accès à l'API sans être connecté                                                     | `AuthInterceptor` renvoie 401                                      | `AuthInterceptorTest`                                                  |
| Connexion avec un mauvais mot de passe                                               | `passwordEncoder.matches()`, aucune session créée                  | `AuthControllerTest`, `UtilisateurServiceTest`                         |
| Session qui survit à la déconnexion                                                  | Invalidation + cookie `Max-Age=0`                                  | `AuthControllerTest`                                                   |
| Fuite des mots de passe                                                              | Hachage BCrypt salé, champ `WRITE_ONLY`                            | `PasswordEtDonneesSensiblesTest`, `UtilisateurServiceTest`             |
| Élévation de privilège à l'inscription (`"role": "ADMIN"` ou `"id"` dans le JSON)    | Rôle forcé à `ELEVE`, id remis à `null`                            | `UtilisateurServiceTest`                                               |
| Élève qui appelle une route d'administration                                         | `verifierAdmin()` → 403                                            | `IdeeValideeServiceTest`, `IdeeServiceCreationTest`, `IdeeServiceTest` |
| Élève qui voit des données réservées (idées en attente, idées supprimées des autres) | Filtrage selon le rôle                                             | `IdeeValideeServiceTest`, `IdeeServiceCreationTest`                    |
| Spam d'idées                                                                         | Limite de 5 idées / 7 jours, non contournable par `forcer`         | `IdeeServiceCreationTest`                                              |
| Vote ou réaction multiple                                                            | Un seul vote / une seule réaction par utilisateur et par idée      | `VoteServiceTest`, `ReactionServiceTest`                               |
| Valeurs arbitraires envoyées par le client (vote de +5, emoji inconnu)               | Valeurs contrôlées côté serveur                                    | `VoteServiceTest`, `ReactionServiceTest`                               |
| Upload d'un fichier non-image ou inapproprié                                         | Contrôle du type, modération avant écriture, nom de fichier généré | `ImageServiceTest`                                                     |

### Ce qui n'est pas (encore) testé

- **Controllers et routes HTTP** : à part `AuthController`, les controllers et les exclusions de `WebConfig` ne sont pas testés. Des tests `MockMvc` (`@WebMvcTest`) permettraient de vérifier les codes HTTP renvoyés par les `@ExceptionHandler` (400, 403, 409).
- **Requêtes JPQL des repositories** (`filtrer`, `findTopIdeesEligibles`, etc.) : elles demanderaient des tests `@DataJpaTest` sur une base de test.
- **Validation `@Email` / `@Valid`** à l'inscription : elle n'est déclenchée que par Spring MVC, donc hors des tests unitaires.
- **Microservices** (LLM en TypeScript, embeddings en Python) : ils sont remplacés par des mocks côté Java et doivent être testés dans leur propre dossier.
- **Côté sécurité**, le type d'image est vérifié avec le `Content-Type` envoyé par le client, qui peut être falsifié ; vérifier la signature réelle du fichier (octets magiques) serait plus sûr. Les contrôles de rôle ne sont pas non plus identiques partout : `IdeeService` compare `"ADMIN"` en respectant la casse, `IdeeValideeService` l'ignore.
