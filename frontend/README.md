[⬅️ Retour au README principal](../README.md)

# Documentation Frontend — ClickUp

![Next.js](https://img.shields.io/badge/Next.js-000000?style=for-the-badge&logo=nextdotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-38B2AC?style=for-the-badge&logo=tailwind-css&logoColor=white)

Le frontend est une application **Next.js (App Router)** écrite en TypeScript et stylisée avec Tailwind CSS. Il est lancé par Docker Compose avec le reste des services (voir le [README principal](../README.md)) et accessible sur http://localhost:3000.

## Table des matières
- [Arborescence du dossier frontend](#arborescence-du-dossier-frontend)
- [Communication avec le backend](#communication-avec-le-backend)
- [Description des pages](#description-des-pages)
- [Gestion des rôles et de l'état (Étudiant vs Modérateur)](#gestion-des-rôles-et-de-létat-étudiant-vs-modérateur)
- [Illustration des pages et améliorations](#illustration-des-pages-et-améliorations)
- [Lancer le frontend en local](#lancer-le-frontend-en-local)

---

## Arborescence du dossier frontend

```text
frontend/
├── app/
│   ├── (auth)/
│   │   └── login/
│   │       ├── LoginForm.tsx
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

Les dossiers `(auth)` et `(feed)` sont des *route groups* Next.js : ils regroupent les pages sans apparaître dans l'URL.

## Communication avec le backend

- Toutes les requêtes partent vers `/api/...`. Le fichier `next.config.ts` les redirige (*rewrite*) vers le backend Spring Boot (`BACKEND_URL`, par défaut `http://localhost:8080`). Le navigateur ne parle donc qu'à une seule origine et le cookie de session est envoyé automatiquement.
- `proxy.ts` protège les pages : sans cookie `token`, l'utilisateur est redirigé vers `/login`.

## Description des pages

| Route | Fichier | Accès | Contenu |
| :--- | :--- | :--- | :--- |
| `/login` | `app/(auth)/login/page.tsx` | Public | Formulaire de connexion (e-mail ECAM et mot de passe). En cas de succès, redirection vers l'accueil. |
| `/` | `app/(feed)/page.tsx` | Connecté | Fil des idées : recherche, filtres (catégorie, année, tri), votes, réactions et bouton de publication d'une idée. Un modérateur dispose en plus de la suppression avec motif et de la modification de catégorie. |
| `/idees-validees` | `app/(feed)/idees-validees/page.tsx` | Connecté | Idées retenues par l'administration. L'étudiant ne voit que les idées validées ; le modérateur voit aussi celles en attente et peut les créer, valider, modifier, supprimer ou importer le Top 3. |
| `/profile` | `app/(feed)/profile/page.tsx` | Connecté | Modification du pseudo et de l'année d'études, puis trois onglets : idées publiées, idées votées et idées supprimées (toutes les idées supprimées pour un modérateur). |

Composants principaux :

| Composant | Rôle |
| :--- | :--- |
| `Navbar` | Navigation, barre de recherche, accès au profil et bouton de création. |
| `PostContainer` | Carte d'une idée (votes, réactions, image, actions selon le rôle). |
| `CreatePost` | Formulaire de publication (titre, public visé, description, image) et affichage des doublons détectés. |
| `DeletePost` / `ModerationNotice` | Suppression avec choix du motif et message de modération. |
| `FiltresIdees` | Filtres et tri du fil d'actualité. |
| `ValidatedIdeaCard` / `ValidatedIdeaModal` / `ValidatedIdeaFormModal` | Affichage, détail et formulaire d'édition des idées validées. |

## Gestion des rôles et de l'état (Étudiant vs Modérateur)

- **Source de vérité :** le hook `lib/useCurrentUser.ts` appelle `GET /api/auth/me` et expose `user` (id, e-mail, pseudo, rôle, année) ainsi que `isAdmin` (`role === 'ADMIN'`). Rien n'est stocké dans le `localStorage` : l'identité est relue depuis la session à chaque chargement.
- **Session expirée :** si l'API renvoie `401`, le hook appelle la déconnexion puis redirige vers `/login`.
- **Affichage conditionnel :** `isAdmin` est passé aux composants (`PostContainer`, `ValidatedIdeaCard`, page des idées validées) pour afficher ou masquer les actions de modération.
- **Sécurité :** ce masquage est uniquement visuel. Les droits sont vérifiés par le backend (voir [Sécurité et gestion des droits](../README.md#sécurité-et-gestion-des-droits)).

## Illustration des pages et améliorations


### Connexion
![Page de connexion](./public/captures/login.png)

### Accueil (fil des idées)
![Page d'accueil](./public/captures/accueil.png)


### Idées validées
![Page des idées validées](./public/captures/idees-validees.png)


### Profil
![Page de profil](./public/captures/profil.png)

### Améliorations 
* Encirichissement des pages
* Rajout de plus d'illustrations

## Lancer le frontend en local

Pour travailler sur l'interface sans reconstruire l'image Docker à chaque modification, on garde les autres services dans Docker et on lance seulement le frontend en local (Node.js requis).

1. Démarrer les services sans le frontend, depuis la racine du projet :
   ```bash
   docker compose up -d --scale frontend=0
   ```
   Si tout tourne déjà, arrêter uniquement le frontend : `docker compose stop frontend`.
2. Lancer le serveur de développement :
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
3. Ouvrir http://localhost:3000. Les appels `/api` sont redirigés vers le backend sur `http://localhost:8080` et les modifications s'affichent à chaud.