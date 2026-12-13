[⬅️ Retour au README principal](../README.md)

# Documentation Backend — ClickUp

![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?style=for-the-badge&logo=sqlite&logoColor=white)

## Table des matières
- [Présentation et architecture en couches](#présentation-et-architecture-en-couches)
- [Arborescence du dossier backend](#arborescence-du-dossier-backend)
- [Modèle de données et persistance (SQLite)](#modèle-de-données-et-persistance-sqlite)
- [Algorithme de profanity](#algorithme-de-profanity)
- [Algorithme de similarité](#algorithme-de-similarité)
- [Règles métier et intégration IA (LLM & Embeddings)](#règles-métier-et-intégration-ia-llm--embeddings)
- [Sécurité et gestion des droits](#sécurité-et-gestion-des-droits)
- [Tests unitaires et stratégie de validation](#tests-unitaires-et-stratégie-de-validation)

---

## Arborescence du dossier backend


## Modèle de données et persistance (SQLite)



## Algorithme de profanity

## Algorithme de similarité 


### Objectif
Avant de publier une idée, le système vérifie si une idée au sens proche existe
déjà, pour éviter les doublons et concentrer les votes sur une seule proposition.

### Principe
On compare le **sens** des textes, et pas leurs mots. Chaque texte est converti en
**embedding** (un vecteur qui représente son sens) par le modèle
`paraphrase-multilingual-mpnet-base-v2` (sentence-transformers). Ce modèle est
pré-entraîné, multilingue et spécialisé dans la détection de paraphrases.

Les vecteurs sont normalisés, donc la similarité cosinus se réduit à un produit
scalaire : `similarité(A, B) = A · B`. Au-delà du seuil de 0.55 (à modifier dans backend/src/main/java/com.ecam.clickup/services/IdeeService), deux idées sont
considérées comme similaires.

### Fonctionnement
    [React] → [Spring Boot] → POST /embed → [Service Python FastAPI]

1. L'étudiant soumet une idée (`POST /api/idees`).
2. `IdeeService` récupère l'embedding auprès du service Python et le compare
   aux idées existantes.
3. Si des idées similaires sont trouvées, le backend répond **409 Conflict** avec
   la liste de ces idées.
4. L'étudiant peut alors voter pour une idée existante, ou publier quand même
   avec `?forcer=true`.

### Choix d'architecture
- **Microservice Python séparé** : les outils de ML existent en Python. Le modèle
  est chargé une seule fois, et on peut le changer sans toucher au backend Java.
- **Avertir plutôt que bloquer** : un score n'est jamais fiable à 100 %, donc
  l'utilisateur garde le dernier mot.
- **Exception métier + `@ExceptionHandler`** : la détection reste dans la couche
  service, et le controller ne fait que traduire le résultat en HTTP.


## Règles métier et intégration IA (LLM & Embeddings)
A modifier

## Sécurité et gestion des droits
parler de l'authentification

## Tests unitaires et stratégie de validation
