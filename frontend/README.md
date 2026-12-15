[⬅️ Retour au README principal](../README.md)

# Documentation Frontend — ClickUp

![Next.js](https://img.shields.io/badge/Next.js-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-38B2AC?style=for-the-badge&logo=tailwind-css&logoColor=white)

## Table des matières
- [Arborescence du dossier frontend](#arborescence-du-dossier-frontend)
- [Description des pages](#description-des-pages)
- [Gestion des rôles et de l'état (Étudiant vs Modérateur)](#gestion-des-rôles-et-de-létat-étudiant-vs-modérateur)
- [Lancement en développement isolé](#lancement-en-développement-isolé)
- [Illustration des pages et améliorations](#illustration-des-pages-et-améliorations)

---

## Arborescence du dossier frontend

```text
frontend/
├── app/
│   ├── (auth)/
│   │   ├── login/
│   │   │   ├── LoginForm.tsx
│   │   │   └── page.tsx
│   │   └── register/
│   │       └── page.tsx
│   ├── (feed)/
│   │   ├── idees-validees/
│   │   │   └── page.tsx
│   │   ├── profile/
│   │   │   └── page.tsx
│   │   └── page.tsx
│   ├── globals.css
│   └── layout.tsx
├── components/
│   ├── CreatePost.tsx
│   ├── DeletePost.tsx
│   ├── FeedFilters.tsx
│   ├── FiltresIdees.tsx
│   ├── ModerationNotice.tsx
│   ├── Navbar.tsx
│   ├── PostContainer.tsx
│   ├── Profile.tsx
│   ├── ValidatedIdeaCard.tsx
│   ├── ValidatedIdeaFormModal.tsx
│   └── ValidatedIdeaModal.tsx
├── lib/
│   ├── constantes.ts
│   ├── useCurrentUser.ts
│   └── validatedIdeas.ts
├── public/
├── proxy.ts
├── next.config.ts
├── tsconfig.json
├── package.json
├── Dockerfile
└── README.md
```

## Description des pages

*À compléter...*


## Gestion des rôles et de l'état (Étudiant vs Modérateur)

Précisez comment l'identité et le rôle de l'utilisateur connecté sont stockés côté client et comment l'interface adapte l'affichage (masquage des boutons d'administration pour un étudiant, redirection si accès non autorisé).

A compléter...

## Lancement en développement isolé
Pour travailler uniquement sur l'interface graphique sans reconstruire les conteneurs Docker à chaque modification, vous pouvez lancer en local.
### 1. Désactiver le conteneur frontend dans Docker
* **Si Docker tourne déjà :** arrêtez uniquement le conteneur frontend :
  ```bash
  docker compose stop frontend
  ```
* **Si Docker est arrêté :** Démarrez uniquement les services backend et LLM sans le frontend.
   ```bash
  docker compose up -d --scale frontend=0
  ```
### 2. Lancer le frontend en local
1. Ouvrir le terminal et exécutez ces deux commandes :
   ```bash
      cd frontend
      npm run dev
    ```

## Illustration des pages et améliorations

Captures d'écrans et pistes d'amélioration pour chaque page
