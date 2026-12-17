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
│           ├── ClickupApplicationTests.java
│           ├── EmailServiceTest.java
│           ├── IdeeServiceTest.java
│           ├── ProfanityClientTest.java
│           └── RapportPdfServiceTest.java
├── Dockerfile
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

## Modèle de données et persistance (SQLite)
1. Diagramme relationnel
2. unicité de données ( ne peut voter qu'une fois, id)
3. suppression en cascade (modérateur supprime une idée, qu'est-ce qui est supprimé avec?
4. Comment les images sont stockés

## Publication d'une idée - règles métiers
Avant d'être enregistrée, chaque idée passe par une série de vérifications dans
`IdeeService.creer()`:
1. **Limite de publication** : une requête en base.
2. **Check de profanité** : Est-ce que le contenu est correct et approprié ?(voir *Algorithme de profanity*)
2. **Validation par le LLM** : est-ce une idée valide + est-ce que l'image est appropriée ?(voir *intégration LLM*)
3. **Détection de doublons** : embeddings (voir *Algorithme de similarité*)
4. **Sauvegarde** de l'idée et de son embedding.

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

A modifier...


## Intégration LLM

Avant d'enregistrer une nouvelle idée en base de données, le backend soumet son contenu à un contrôle de modération assuré par un LLM (**Groq** en priorité, puis **Gemini**). **Gemini** agit comme modèle de secours (*fallback*) lorsqu'un dépassement du quota de requêtes autorisées survient sur Groq.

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

### Classes concernées
| Classe | Rôle |
| :--- | :--- |
| `PasswordConfig` | Déclare le `BCryptPasswordEncoder` utilisé à l'inscription et à la connexion. |
| `Utilisateur` | Le champ `motDePasse` est en écriture seule (`@JsonProperty(access = WRITE_ONLY)`), il n'apparaît jamais dans les réponses JSON. |
| `UtilisateurService` | Hache le mot de passe et force le rôle `ELEVE` à l'inscription. |
| `AuthInterceptor` | Refuse avec `401` toute requête sans `userId` en session. |
| `WebConfig` | Applique l'intercepteur à `/api/**`, sauf `/api/auth/login` et `/api/auth/logout`. L'inscription (`POST /api/utilisateurs`) est laissée publique dans l'intercepteur. |
| Controllers | Récupèrent l'utilisateur connecté avec `@SessionAttribute("userId")`. |
| `IdeeService`, `IdeeValideeService` | Vérifient le rôle avec `verifierAdmin()` avant chaque action d'administration. |
| `AccesRefuseException` | Convertie en réponse `403` par le `@ExceptionHandler` de `IdeeController`. |

### Droits par route
| Route | Accès |
| :--- | :--- |
| `POST /api/auth/login`, `POST /api/auth/logout` | Public |
| `POST /api/utilisateurs` (inscription) | Public |
| `GET /api/auth/me`, `PUT /api/auth/me` | Connecté |
| `GET /api/idees`, `GET /api/idees/mes-idees`, `POST /api/idees` | Connecté |
| `POST /api/idees/{id}/votes`, `POST /api/idees/{id}/reactions` | Connecté |
| `GET /api/idees/deleted` | Connecté (ELEVE : ses idées, ADMIN : toutes) |
| `DELETE /api/idees/{id}`, `PATCH /api/idees/{id}/categorie` | ADMIN |
| `GET /api/idees-validees` | Connecté (ELEVE : VALIDEE uniquement, ADMIN : tous les statuts) |
| `GET /api/idees-validees/{id}/image` | Connecté (ADMIN si l'idée est EN_ATTENTE) |
| `POST`, `PUT`, `DELETE /api/idees-validees/...`, `PATCH .../{id}/valider`, `POST .../{id}/image` | ADMIN |
| `POST /api/idees-validees/transferer-top`, `GET /api/idees-validees/rapport-apercu` | ADMIN |

### Codes de retour
| Code | Signification |
| :--- | :--- |
| `401` | Pas de session valide (non connecté ou identifiants incorrects). |
| `403` | Utilisateur connecté mais rôle insuffisant. |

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
A modifier...
