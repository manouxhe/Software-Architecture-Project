<p align="center">
  <img src="frontend/public/logo.png" alt="ClickUp ECAM" width="420">
</p>

## ClickUp
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-red.svg?style=for-the-badge)](./LICENSE)

## Fonctionnalités :

L'application s'articule autour de **deux espaces distincts** selon le profil de l'utilisateur :

### Espace Étudiant (Utilisateur standard)
- **Soumission et enrichissement d'idées :** Création de nouvelles propositions avec la possibilité d'y associer une image illustrative.
- **Consultation et recherche :** Affichage dynamique de l'ensemble des idées publiées, accompagné d'une barre de recherche pour filtrer et retrouver facilement les propositions.
- **Interactions et engagement communautaire :** Système de vote (*upvote* / *downvote*) et de réactions permettant d'évaluer la pertinence des idées.
- **Espace profil personnalisé :** Suivi individuel regroupant les idées publiées par l'étudiant ainsi que l'historique des propositions soutenues (*upvotées*).

### Espace Modération (Accès privilégié)
- **Interface dédiée :** Vue spécifique réservée aux modérateurs avec des contrôles d'administration adaptés.
- **Suppression et régulation :** Droit de supprimer une idée publiée (avec sélection d'un motif de modération) afin de garantir la pertinence et le respect des règles de la plateforme.

### Autre fonctionnalité
- **Synthèse et notifications par e-mail :** Envoi automatisé d'un récapitulatif périodique présentant les idées soumises et leur indice de popularité.
---

## Table des matières
* [Objectif](#objectif)
* [Vue d'ensemble](#vue-densemble)
* [Fonctionnement du site](#fonctionnement-du-site)
* [Parcours utilisateur](#parcours-utilisateur)
* [Base de données](#base-de-données)
* [Architecture et flux](#architecture-et-flux)
* [Prérequis au bon fonctionnement du site](#prérequis-au-bon-fonctionnement-du-site)
* [Installation locale](#installation-locale)
* [Obtention des clés API](#obtention-des-clés-api)
* [Lancer le site web](#lancer-le-site-web)
* [Comptes de test](#comptes-de-test)
* [Sécurité et gestion des droits](#sécurité-et-gestion-des-droits)
* [Organisation du dépôt](#organisation-du-dépôt)
* [Recommandations d'amélioration](#recommandations-damélioration)
* [Notre équipe](#notre-équipe)

## Objectif

L'objectif de ce projet est de concevoir une plateforme collaborative centralisée permettant aux étudiants de proposer, partager et prioriser des idées d'amélioration pour la vie étudiante, tout en garantissant la qualité des échanges grâce à un filtrage automatisé par intelligence artificielle et un espace de modération dédié.

## Vue d'ensemble

**ClickUp** repose sur une architecture découpée en plusieurs services, orchestrés via **Docker Compose** pour faciliter le déploiement :

| Composant | Technologies | Rôle et responsabilités |
| :--- | :--- | :--- |
| **Frontend** | Next.js, TypeScript, React | Application réactive offrant deux expériences distinctes (espace étudiant et interface de modération). |
| **Backend** | Spring Boot, Java, SQLite | Cœur métier de la plateforme chargé de la gestion des utilisateurs, de la persistance des données et du lien avec les services d'IA. |
| **Services d'Intelligence Artificielle** | LLM & Python | Services dédiés à la modération automatique du contenu (filtrage des propos inappropriés et validation des idées et de l'image associée) ainsi qu'au calcul de similarité pour détecter les doublons avant publication. |

### Documentation technique détaillée

* 📄 **[Documentation Frontend](./frontend/README.md)**
* ⚙️ **[Documentation Backend](./backend/README.md)** 

## Fonctionnement du site

L'application repose sur un ensemble de règles garantissant la qualité des propositions et la sécurité des accès :

- **Contrôle d'accès :** L'accès aux fonctionnalités d'administration est strictement restreint aux comptes disposant du rôle de modérateur.
- **Pipeline de validation avant publication :** Lorsqu'une idée est soumise, le backend applique 5 étapes de vérification successives avant toute sauvegarde en base de données :
  1. **Limitation de fréquence :** Un utilisateur est limité à un nombre maximal de publications par semaine.
  2. **Modération par algorithme :** Comparaison algorithmique pour s'assurer qu'aucun propos vulgaire ne soit présent.
  3. **Modération par LLM :** Le texte est analysé via Groq (avec basculement vers Gemini en cas d'indisponibilité) pour filtrer les propos inappropriés et catégoriser l'idée.
  4. **Modération visuelle :** Si une image est jointe, elle est analysée via Gemini afin de valider sa conformité avant stockage.
  5. **Détection des doublons :** Le texte est converti en vecteur et comparé par similarité aux idées existantes. Si un doublon dépasse le seuil défini, la publication est bloquée et les idées similaires sont renvoyées à l'utilisateur (sauf s'il force explicitement la publication).
- **Classement et popularité :** Chaque idée dispose d'un score calculé à partir des votes positifs et négatifs (`upvote` et `downvote`) ainsi que des réactions de la communauté. Cela permet de trier le fil d'actualité des idées les mieux votées aux moins votées.
- **Envoi d'un rapport périodique automatisé :** L'application génère un rapport PDF récapitulatif des idées soumises et l'expédie automatiquement par e-mail au responsable.


## Parcours utilisateur

### Parcours Etudiant
1. **Connexion :** L'étudiant se connecte pour accéder à la plateforme.
2. **Exploration du fil d'actualité :** Depuis l'accueil, il consulte les propositions existantes, utilise la barre de recherche ou les filtres et soutient les idées pertinentes via les votes et réactions.
3. **Soumission d'une idée :** Il remplit le formulaire de proposition (titre, public visé, description et image optionnelle).
4. **Suivi sur le profil :** Depuis son espace personnel, il retrouve l'ensemble de ses propres publications ainsi que la liste des idées qu'il a soutenues.

### Parcours Modérateur
1. **Accès à l'espace modération :** Le modérateur se connecte avec un compte privilégié et accède à l'interface de gestion dédiée.
2. **Contrôle et suppression :** Il passe en revue les idées publiées et peut retirer tout contenu inapproprié ou hors sujet en sélectionnant un motif de modération.

## Base de données
1. Choix de base de donnée
2. les entités métier (utilisateurs, idées,...)
3. Lien avec Docker (conservation de données)
*À compléter...*

## Architecture et flux
L'application repose sur une architecture découpée en microservices, où le backend joue le rôle de chef d'orchestre entre l'interface utilisateur, la base de données et les services d'intelligence artificielle.

### Schéma d'architecture
```mermaid
flowchart LR
    User(["Étudiant / Modérateur"]) --> Front["Frontend<br/>Next.js / React"]
    Front <-->|"API REST"| Back["Backend<br/>Spring Boot"]
    Back <-->|"SQL"| DB[("SQLite")]
    Back <-->|"HTTP POST "| LLM["Groq / Gemini"]
    Back <-->|"HTTP POST"| EmbeddingService["Service Similarité<br/>Python "]
    Back -->|"PDF"| Mail(["Responsable ECAM"])
```

## Prérequis au bon fonctionnement du site

Avant de lancer l'application localement, assurez-vous de disposer des environnements suivants sur votre machine :

* **Docker & Docker Compose** (recommandé pour orchestrer l'ensemble des services)
* **Java** (pour le backend Spring Boot)
* **Node.js** & **npm** (pour le frontend Next.js et le service de traitement)

### Installation des dépendances des services IA (LLM, images & similarité)

Si vous installez les dépendances manuellement en dehors de Docker, exécutez les commandes suivantes dans votre terminal : :

1. Dépendances Python

```
python -m pip install fastapi uvicorn groq sentence-transformers
```

2. Dépendances Node.js

```
npm install express
npm install @google/genai
npm install sharp
npm install -D @types/sharp
```


## Installation locale

```bash
git clone https://github.com/manouxhe/Software-Architecture-Project.git
```

## Obtention des clés API

Pour activer le filtrage automatique des idées et le traitement d'images par intelligence artificielle, vous devez générer deux clés API gratuites et les renseigner dans votre fichier **.env**.

### 1. Configuration dans le projet
À la racine du projet ,créez un fichier `.env`

### 2. Clé API Groq (Modération textuelle via LLM)
1. Rendez-vous sur la console **[Groq](https://console.groq.com/login)** et connectez-vous avec votre compte.
2. Dans le menu, ouvrez l'onglet **API Keys**
3. Cliquez sur le bouton **Create API Key**,attribuez un nom à votre clé (par exemple: ClickUp-LLM) et validez.
4. Copiez immédiatement la clé générée (attention: elle ne sera plus affichée par la suite)
5. Allez dans le fichier **.env** crée et ajouter votre clé en respectant cette règle d'écriture

```env
GROQ_API_KEY=votre_cle_groq_ici
```

### 3. Clé API Google Gemini (Fallback pour la modération textuelle et modération pour les images)
1. Accédez à **[Google AI Studio](https://aistudio.google.com/)** et connectez-vous avec votre compte Google.
2. Cliquez sur **Get API key** dans le menu de gauche.
3. Sélectionnez **Create API key** (en l'associant à un projet Google Cloud existant ou en en créant un nouveau).
4. Copiez la clé générée
5. Allez dans le fichier **.env** crée et ajouter votre clé en respectant cette règle d'écriture

```env
GEMINI_API_KEY=votre_cle_gemini_ici
```

### .env final
Le **.env** est censé ressembler à ceci:

```env
GROQ_API_KEY=votre_cle_groq_ici
GEMINI_API_KEY=votre_cle_gemini_ici
```

## Lancer le site web
Une fois le fichier `.env` configuré à la racine du projet, vous pouvez démarrer le site en faisant un lancement avec Docker Compose.  
Cette méthode démarre automatiquement l'ensemble des conteneurs (Frontend, Backend et services IA):
1. Ouvrez un terminal à la racine du projet.
2. Lancez les services :
  ```bash
   docker compose up --build
  ```
Une fois tous les services démarrés, accédez à l'application sur http://localhost:3000.  
Pour arrêter l'application, exécutez la commande suivante dans un terminal à la racine du projet :
  ```bash
   docker compose down
  ```

## Comptes de test

Créés automatiquement au premier démarrage si la table des utilisateurs est vide (`DatabaseSeeder.java`).

| E-mail | Mot de passe | Rôle | Pseudo |
| :--- | :--- | :--- | :--- |
| `27000@ecam.be` | `admin123` | **ADMIN** | ADMIN_CLICKUP |
| `23346@ecam.be` | `manar123` | ELEVE | MAN |
| `25458@ecam.be` | `charlotte123` | ELEVE | CHA |
| `23268@ecam.be` | `kenza123` | ELEVE | KZ |
| `22336@ecam.be` | `nomena123` | ELEVE | NM |
| `23218@ecam.be` | `ayoub123` | ELEVE | AY |

> **Important :** ces comptes sont destinés à la démonstration. Ils doivent être supprimés avant toute mise en production.

## Sécurité et gestion des droits

### Authentification
- **Session côté serveur :** à la connexion (`POST /api/auth/login`), le backend vérifie l'e-mail et le mot de passe puis enregistre l'identifiant de l'utilisateur dans une session HTTP Spring. Le navigateur reçoit uniquement un cookie de session nommé `token`.
- **Cookie protégé :** le cookie est `HttpOnly` (inaccessible au JavaScript, ce qui limite le vol de session par XSS) et `SameSite=Lax` (limite les requêtes cross-site).
- **Déconnexion :** `POST /api/auth/logout` invalide la session côté serveur et fait expirer le cookie dans le navigateur.
- **Mots de passe :** ils sont hachés avec **BCrypt** avant d'être stockés et ne sont jamais renvoyés par l'API (champ en écriture seule dans le modèle `Utilisateur`).

### Protection des routes
| Couche | Mécanisme | Comportement |
| :--- | :--- | :--- |
| Frontend | `proxy.ts` (Next.js) | Sans cookie `token`, toute page redirige vers `/login`. Un utilisateur déjà connecté qui ouvre `/login` est renvoyé vers l'accueil. |
| Backend | `AuthInterceptor` | Toutes les routes `/api/**` exigent une session valide, sinon réponse `401`. Seules la connexion, la déconnexion et l'inscription restent publiques. |
| Services | `verifierAdmin()` | Chaque action d'administration vérifie le rôle en base, sinon réponse `403`. |

Le frontend ne fait qu'adapter l'affichage selon le rôle : la décision finale est toujours prise par le backend, un étudiant qui appellerait directement une route d'administration est donc refusé.

### Rôles et droits
Deux rôles existent : **ELEVE** (attribué automatiquement à l'inscription, impossible de le choisir soi-même) et **ADMIN**.

| Action | ELEVE | ADMIN |
| :--- | :---: | :---: |
| Consulter, rechercher et filtrer les idées | Oui | Oui |
| Publier une idée, voter et réagir | Oui | Oui |
| Modifier son pseudo et son année d'études | Oui | Oui |
| Consulter les idées supprimées | Les siennes | Toutes |
| Supprimer une idée (avec motif) | Non | Oui |
| Modifier la catégorie d'une idée | Non | Oui |
| Voir les idées validées | Statut VALIDEE uniquement | Tous les statuts (EN_ATTENTE et VALIDEE) |
| Créer, valider, modifier ou supprimer une idée validée | Non | Oui |
| Transférer le Top 3 et prévisualiser le rapport PDF | Non | Oui |

### Autres mesures
- **Clés et secrets :** les clés API (Groq, Gemini) et les identifiants SMTP sont lus depuis le fichier `.env`, qui ne doit pas être versionné.
- **Suppression logique :** une idée supprimée par un modérateur n'est pas effacée de la base mais passe au statut `SUPPRIMEE`, ce qui garde une trace de la modération.
- **Mode développement :** la variable `AUTH_ENABLED=false` désactive l'authentification (l'utilisateur d'id 1 est alors simulé). Elle ne doit jamais être utilisée en production.

## Organisation du dépôt
```text
Software-Architecture-Project/
├── frontend/               
├── backend/                
├── LLM/     
├── embedding-service/
├── profanity-checker-fr-main/ 
├── docker-compose.yml                  
└── README.md               
```

## Recommandations d'amélioration

Bien que l'architecture actuelle réponde aux besoins fonctionnels du prototype, plusieurs évolutions techniques permettraient de préparer l'application à un déploiement à grande échelle au sein de l'école :

- **Authentification institutionnelle :** Connecter l'application au système d'authentification de l'ECAM (SSO) afin de simplifier la connexion des étudiants et sécuriser l'accès.
- **Gestion des quotas des appels IA :** L'utilisation actuelle de deux clés API gratuites limite le traitement à environ 10 requêtes par minute. Pour absorber des pics d'utilisation simultanée, il serait pertinent de passer à des plans payants avec des plafonds plus élevés ou de mettre en place une file d'attente dans l'étape de modération.

## Notre équipe

| Nom | Rôle |
| :--- | :--- |
| Ayoub Aberkane | Backend (database) |
| Manar El Kadi | Backend (algo et image) |
| Nomena Ramarojaona Iandry | Frontend |
| Charlotte Tassin | Backend (algo de similarité) |
| Saâdi Kenza | Backend (LLM) |
