Logo à inserer ici

## ClickUp
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![Next.js](https://img.shields.io/badge/Next.js-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-red.svg?style=for-the-badge)](./LICENSE)

**Fonctionnalités :**

L'application s'articule autour de **deux espaces distincts** selon le profil de l'utilisateur :

### Espace Étudiant (Utilisateur standard)
- **Soumission et enrichissement d'idées :** Création de nouvelles propositions avec la possibilité d'y associer une image illustrative.
- **Consultation et recherche :** Affichage dynamique de l'ensemble des idées publiées, accompagné d'une barre de recherche pour filtrer et retrouver facilement les propositions.
- **Interactions et engagement communautaire :** Système de vote (*upvote* / *downvote*) et de réactions permettant d'évaluer la pertinence des idées.
- **Espace profil personnalisé :** Suivi individuel regroupant les idées publiées par l'étudiant ainsi que l'historique des propositions soutenues (*upvotées*).

### Espace Modération (Accès privilégié)
- **Interface dédiée :** Vue spécifique réservée aux modérateurs avec des contrôles d'administration adaptés.
- **Suppression et régulation :** Droit de supprimer une idée publiée (avec sélection d'un motif de modération) afin de garantir la pertinence et le respect des règles de la plateforme.

### Fonctionnalités transversales
- **Synthèse et notifications par e-mail :** Envoi automatisé d'un récapitulatif périodique présentant les idées soumises et leur indice de popularité.
---

## Table des matières
* [Objectif](#objectif)
* [Vue d'ensemble](#vue-densemble)
* [Installation locale](#installation-locale)
* [Prérequis au bon fonctionnement du site](#prérequis-au-bon-fonctionnement-du-site)
* [Obtention des clés API](#obtention-des-clés-api)
* [Fonctionnement du site](#fonctionnement-du-site)
* [Parcours utilisateur](#parcours-utilisateur)
* [Base de données](#base-de-données)
* [Architecture et flux](#architecture-et-flux)
* [Lancer le site web](#lancer-le-site-web)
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
* ⚙️ **[Documentation Backend ](./backend/README.md)** 


## Installation locale

*À compléter...*

## Prérequis au bon fonctionnement du site

*À compléter...*

## Obtention des clés API

*À compléter...*

## Fonctionnement du site

*À compléter...*

## Parcours utilisateur

*À compléter...*

## Base de données

*À compléter...*

## Architecture et flux

*À compléter...*

## Lancer le site web

*À compléter...*

## Organisation du dépôt

*À compléter...*

## Recommandations d'amélioration

*À compléter...*

## Notre équipe

*À compléter...*
