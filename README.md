Logo à inserer ici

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
* [Organisation du dépôt](#organisation-du-dépôt)
* [Dépannage](#dépannage)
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

*À compléter...*

## Parcours utilisateur

*À compléter...*

## Base de données

*À compléter...*

## Architecture et flux

*À compléter...*

## Prérequis au bon fonctionnement du site

Avant de lancer l'application localement, assurez-vous de disposer des environnements suivants sur votre machine :

* **Docker & Docker Compose** (recommandé pour orchestrer l'ensemble des services)
* **Java** (pour le backend Spring Boot)
* **Node.js** & **npm** (pour le frontend Next.js et le service de traitement)

### Installation des dépendances du service IA (LLM & traitement d'images)
Si vous installez les dépendances manuellement en dehors de Docker, exécutez les commandes suivantes dans votre terminal :

#### 1. Dépendances Python
```bash
pip install groq
python -m pip install fastapi uvicorn groq
```

#### 2. Dépendances Node.js
```bash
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

*À compléter...*

## Organisation du dépôt

*À compléter...*

## Dépannage

*À compléter...*

## Recommandations d'amélioration

*À compléter...*

## Notre équipe

| Nom | Rôle |
| :--- | :--- |
| Ayoub Aberkane | Backend (database) |
| Manar El Kadi | Backend (algo et image) |
| Nomena Ramarojaona Iandry | Frontend |
| Charlotte Tassin | Backend (algo de similarité) |
| Saâdi Kenza | Backend (LLM) |
