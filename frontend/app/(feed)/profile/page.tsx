'use client';

import { useEffect, useState } from 'react';
import Navbar from '@/components/Navbar';
import Profile from '@/components/Profile';
import PostContainer from '@/components/PostContainer';
import ModerationNotice from '@/components/ModerationNotice';
import { useCurrentUser } from '@/lib/useCurrentUser'; 

type Tab = 'published' | 'upvoted' | 'deleted';

type ProfileIdea = {
  id: number;
  titre: string;
  description: string | null;
  categorie: string | null;
  anneeConcernee: string | null;
  statut: string | null;
  dateCreation: string | null;
  scoreUp: number;
  scoreDown: number;
  monVote?: number | null;
  reactions?: Record<string, number>;
  imageUrl?: string | null;
  deleteReason?: string | null;
  deleteDate?: string | null;
  authorPseudo?: string | null;
};


// Données de démonstration (à remplacer par les appels à l'API)
/* const UPVOTED_POSTS = [
  {
    id: 3,
    username: 'Tech_Bruxelles',
    academicyear: 'MA1',
    pubtag: 'Vie étudiante',
    pubdate: 'Il y a 2 jours',
    pubtitle: 'Ouvrir la bibliothèque jusqu’à 22h pendant le blocus',
    pubcontent:
      'Pendant les sessions, les places manquent en soirée. Une ouverture prolongée avec un système de réservation éviterait de devoir réviser dans les couloirs.',
    initialVotes: 87,
    initialReactions: { like: 21, light: 12 },
    commentsCount: 9,
  },
];

*/
/* const TABS: { id: Tab | 'deleted'; label: string; shortLabel: string; count: number; icon: string }[] = [
  {
    id: 'published',
    label: 'Mes idées publiées',
    shortLabel: 'Mes idées',
    count: 0,
    icon: 'M9.663 17h4.673M12 3v1m6.364 1.636l-.707.707M21 12h-1M4 12H3m3.343-5.657l-.707-.707m2.828 9.9a5 5 0 117.072 0l-.548.547A3.374 3.374 0 0014 18.469V19a2 2 0 11-4 0v-.531c0-.895-.356-1.754-.988-2.386l-.548-.547z',
  },
  {
    id: 'upvoted',
    label: 'Idées votées (Upvotes)',
    shortLabel: 'Votées',
    count: 18,
    icon: 'M14 10h4.764a2 2 0 011.789 2.894l-3.5 7A2 2 0 0115.263 21h-4.017c-.163 0-.326-.02-.485-.06L7 20m7-10V5a2 2 0 00-2-2h-.095c-.5 0-.905.405-.905.905 0 .714-.211 1.412-.608 2.006L7 11v9m7-10h-2M7 20H5a2 2 0 01-2-2v-6a2 2 0 012-2h2.5',
  },
  {
    id: 'deleted',
    label: 'Mes idées supprimées',
    shortLabel: 'Supprimées',
    count: 0,
    icon: 'M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16',
  },
];
*/
const VISIBLE_TABS: { id: Tab; label: string; shortLabel: string; icon: string }[] = [
  {
    id: 'published',
    label: 'Mes idées publiées',
    shortLabel: 'Mes idées',
    icon: 'M9.663 17h4.673M12 3v1m6.364 1.636l-.707.707M21 12h-1M4 12H3m3.343-5.657l-.707-.707m2.828 9.9a5 5 0 117.072 0l-.548.547A3.374 3.374 0 0014 18.469V19a2 2 0 11-4 0v-.531c0-.895-.356-1.754-.988-2.386l-.548-.547z',
  },
  {
    id: 'upvoted',
    label: 'Mes idées votées',
    shortLabel: 'Votées',
    icon: 'M14 10h4.764a2 2 0 011.789 2.894l-3.5 7A2 2 0 0115.263 21h-4.017c-.163 0-.326-.02-.485-.06L7 20m7-10V5a2 2 0 00-2-2h-.095c-.5 0-.905.405-.905.905 0 .714-.211 1.412-.608 2.006L7 11v9m7-10h-2M7 20H5a2 2 0 01-2-2v-6a2 2 0 012-2h2.5',
  },
  {
    id: 'deleted',
    label: 'Mes idées supprimées',
    shortLabel: 'Supprimées',
    icon: 'M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16',
  },
];

export default function ProfilePage() {
  const [activeTab, setActiveTab] = useState<Tab>('published');
  const [searchQuery, setSearchQuery] = useState('');
  const [myIdeas, setMyIdeas] = useState<ProfileIdea[]>([]);
  const [ideasLoading, setIdeasLoading] = useState(true);
  const [ideasError, setIdeasError] = useState<string | null>(null);
  const [ideasReloadKey, setIdeasReloadKey] = useState(0);
  const { user, loading, error, retry, updateCurrentUser, isAdmin } = useCurrentUser();
  const currentUserId = user?.id;
  const [votedIdeas, setVotedIdeas] = useState<ProfileIdea[]>([]);
  const [votedLoading, setVotedLoading] = useState(true);
  const [votedError, setVotedError] = useState<string | null>(null);
  const [votedReloadKey, setVotedReloadKey] = useState(0);
  const [deletedIdeas, setDeletedIdeas] = useState<ProfileIdea[]>([]);
  const [deletedLoading, setDeletedLoading] = useState(true);

  // 1) "Mes idées publiées" tab
  useEffect(() => {
    if (loading || currentUserId === undefined) return;
    let cancelled = false;

    async function loadMyIdeas() {
      setIdeasLoading(true);
      setIdeasError(null);
      try {
        const response = await fetch('/api/idees/mes-idees');
        if (!response.ok) throw new Error('Impossible de charger vos idées.');
        const ideas = (await response.json()) as ProfileIdea[];
        if (!cancelled) setMyIdeas(ideas);
      } catch (loadError) {
        if (!cancelled) {
          setIdeasError(loadError instanceof Error ? loadError.message : 'Une erreur est survenue.');
        }
      } finally {
        if (!cancelled) setIdeasLoading(false);
      }
    }

    void loadMyIdeas();
    return () => {
      cancelled = true;
    };
  }, [loading, currentUserId, ideasReloadKey]);

  useEffect(() => {
    if (loading || currentUserId === undefined) return;
    let cancelled = false;

    async function loadVotedIdeas() {
      setVotedLoading(true);
      setVotedError(null);
      try {
        const response = await fetch('/api/idees?tri=recent');
        if (!response.ok) throw new Error('Impossible de charger les idées votées.');
        const ideas = (await response.json()) as ProfileIdea[];
        if (!cancelled) setVotedIdeas(ideas.filter((idea) => idea.monVote === 1 || idea.monVote === -1));
      } catch (loadError) {
        if (!cancelled) {
          setVotedError(loadError instanceof Error ? loadError.message : 'Une erreur est survenue.');
        }
      } finally {
        if (!cancelled) setVotedLoading(false);
      }
    }

    void loadVotedIdeas();
    return () => {
      cancelled = true;
    };
  }, [loading, currentUserId, votedReloadKey]);

  // 3) "Idées supprimées" tab (admin : toutes les idées supprimées / étudiant : les siennes)
  useEffect(() => {
    if (loading || currentUserId === undefined) return;
    let cancelled = false;

    async function loadDeletedIdeas() {
      setDeletedLoading(true);
      try {
        const response = await fetch('/api/idees/deleted');
        if (!response.ok) throw new Error('Impossible de charger les idées supprimées.');
        const ideas = (await response.json()) as ProfileIdea[];
        if (!cancelled) setDeletedIdeas(ideas);
      } catch {
        if (!cancelled) setDeletedIdeas([]);
      } finally {
        if (!cancelled) setDeletedLoading(false);
      }
    }

    void loadDeletedIdeas();
    return () => {
      cancelled = true;
    };
  }, [loading, currentUserId]);

  if (loading) {
    return <main className="min-h-screen bg-white p-8 text-center text-slate-600">Chargement du profil…</main>;
  }

  if (error || !user) {
    return (
      <main className="min-h-screen bg-white p-8 flex flex-col items-center justify-center gap-3 text-center">
        <p role="alert" className="text-sm text-red-700">{error ?? 'Impossible de récupérer votre profil.'}</p>
        <button type="button" onClick={retry} className="text-sm font-semibold text-[#253e84] underline">
          Réessayer
        </button>
      </main>
    );
  }

  const initials = user.pseudo.trim().charAt(0).toUpperCase() || "?";
  const roleLabel = user.role === 'ADMIN' ? 'Administrateur' : 'Étudiant ECAM';

  return (
    <>
      <Navbar
        username={user.pseudo}
        initials={initials}
        role={roleLabel}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
      />

      <main className="flex-1 w-full bg-white">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-6 sm:py-8 space-y-6">
          {/* En-tête de page */}
          <header className="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4">
            <div className="space-y-2 min-w-0">
              <div className="flex flex-wrap items-center gap-2 text-sm text-slate-500">
                <span className="px-2.5 py-1 rounded-md bg-[#EEF2FF] text-[11px] font-extrabold tracking-wider uppercase text-ecam-blue">
                  Espace privé campus
                </span>
                <span>• ECAM Brussels Engineering School</span>
              </div>
              <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-slate-900">Mon Espace</h1>
              <p className="max-w-2xl text-sm sm:text-base text-slate-500">
                Gérez votre identité anonyme, vos publications et suivez votre impact étudiant sur le campus.
              </p>
            </div>

            <div className="self-start sm:self-auto inline-flex items-center gap-2 px-3.5 py-2 bg-white border border-slate-200 rounded-xl shadow-2xs text-sm font-semibold text-slate-800 shrink-0">
              <span className="w-2 h-2 rounded-full bg-emerald-500" />
              Statut : Compte ECAM Actif
            </div>
          </header>

          {/* Contenu : 1 colonne sur mobile / tablette, 2 colonnes à partir de lg */}
          <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,380px)_minmax(0,1fr)] gap-6 items-start">
            <aside>
              <Profile
                username={user.pseudo}
                initials={initials}
                roleLabel={roleLabel}
                email={user.email}
                academicYear={user.anneeEtudes}
                onSave={updateCurrentUser}
              />
            </aside>

            <section className="min-w-0 space-y-5">
              {/* Onglets */}
              <nav
                aria-label="Sections du profil"
                className="bg-white border border-ecam-gray rounded-2xl p-1.5 shadow-2xs flex gap-1 overflow-x-auto"
              >
                {VISIBLE_TABS.map((tab) => {
                  const isActive = activeTab === tab.id;
                  return (
                    <button
                      key={tab.id}
                      type="button"
                      onClick={() => setActiveTab(tab.id)}
                      aria-current={isActive ? 'page' : undefined}
                      className={`flex items-center gap-2 px-3 sm:px-4 py-2.5 rounded-xl text-sm font-semibold whitespace-nowrap transition-colors cursor-pointer border-b-2 ${
                        isActive
                          ? 'bg-[#EEF2FF] text-ecam-blue border-ecam-blue'
                          : 'text-slate-500 border-transparent hover:bg-slate-50 hover:text-slate-800'
                      }`}
                    >
                      <svg className="w-4 h-4 shrink-0" fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24" aria-hidden="true">
                        <path strokeLinecap="round" strokeLinejoin="round" d={tab.icon} />
                      </svg>
                      <span className="hidden sm:inline">
                        {tab.id === 'deleted' && isAdmin ? 'Idées supprimées' : tab.label}
                      </span>
                      <span className="sm:hidden">{tab.shortLabel}</span>
                      <span
                        className={`min-w-5 px-1.5 py-0.5 rounded-full text-[11px] font-bold text-center ${
                          isActive ? 'bg-ecam-blue text-white' : 'bg-slate-100 text-slate-600'
                        }`}
                      >
                        {tab.id === 'published'
                          ? myIdeas.length
                          : tab.id === 'deleted'
                            ? deletedIdeas.length
                            : votedIdeas.length}
                      </span>
                    </button>
                  );
                })}
              </nav>

              {/* Contenu de l'onglet actif */}
              {activeTab === 'published' && (
                <>
                  {ideasLoading && <p className="p-6 text-sm text-slate-500">Chargement de vos idées…</p>}
                  {ideasError && (
                    <div className="p-4 rounded-xl border border-red-200 bg-red-50 text-sm text-red-700" role="alert">
                      <p>{ideasError}</p>
                      <button
                        type="button"
                        onClick={() => setIdeasReloadKey((key) => key + 1)}
                        className="mt-2 font-semibold underline"
                      >
                        Réessayer
                      </button>
                    </div>
                  )}
                  {!ideasLoading && !ideasError && myIdeas.length === 0 && (
                    <p className="p-6 rounded-xl border border-slate-200 bg-white text-sm text-slate-500">
                      Vous n&apos;avez pas encore publié d&apos;idée.
                    </p>
                  )}
                  {!ideasLoading && !ideasError && myIdeas.map((idea) => (
                    <PostContainer
                      key={idea.id}
                      ideeId={idea.id}
                      initialMonVote={idea.monVote}
                      showAuthor={false}
                      isAdmin={false}
                      isOwner={false}
                      academicyear={idea.anneeConcernee ?? 'Tous'}
                      pubtag={idea.categorie ?? 'Sans catégorie'}
                      pubdate={idea.dateCreation ? new Date(idea.dateCreation).toLocaleDateString('fr-BE') : 'Date inconnue'}
                      pubtitle={idea.titre}
                      pubcontent={idea.description ?? ''}
                      initialVotes={idea.scoreUp - idea.scoreDown}
                      initialReactions={{}}
                      status={idea.statut === 'EN_ATTENTE' ? 'pending' : idea.statut === 'ARCHIVEE' ? 'archived' : 'active'}
                      imageUrl={idea.imageUrl ?? undefined}
                    />
                  ))}
                </>
              )}

              {activeTab === 'upvoted' && (
                <>
                  {votedLoading && <p className="p-6 text-sm text-slate-500">Chargement…</p>}
                  {votedError && (
                    <div className="p-4 rounded-xl border border-red-200 bg-red-50 text-sm text-red-700" role="alert">
                      <p>{votedError}</p>
                      <button
                        type="button"
                        onClick={() => setVotedReloadKey((key) => key + 1)}
                        className="mt-2 font-semibold underline"
                      >
                        Réessayer
                      </button>
                    </div>
                  )}
                  {!votedLoading && !votedError && votedIdeas.length === 0 && (
                    <p className="p-6 rounded-xl border border-slate-200 bg-white text-sm text-slate-500">
                      Vous n&apos;avez pas encore voté pour une idée.
                    </p>
                  )}
                  {!votedLoading && !votedError && votedIdeas.map((idea) => (
                    <PostContainer
                      key={idea.id}
                      ideeId={idea.id}
                      initialMonVote={idea.monVote}
                      onVoteChange={(ideeId, vote) => {
                        if (vote === null) {
                          setVotedIdeas((current) => current.filter((votedIdea) => votedIdea.id !== ideeId));
                        } else {
                          setVotedIdeas((current) => current.map((votedIdea) =>
                            votedIdea.id === ideeId ? { ...votedIdea, monVote: vote } : votedIdea,
                          ));
                        }
                      }}
                      showAuthor={false}
                      academicyear={idea.anneeConcernee ?? 'Tous'}
                      pubtag={idea.categorie ?? 'Sans catégorie'}
                      pubdate={idea.dateCreation ? new Date(idea.dateCreation).toLocaleDateString('fr-BE') : 'Date inconnue'}
                      pubtitle={idea.titre}
                      pubcontent={idea.description ?? ''}
                      initialVotes={idea.scoreUp - idea.scoreDown}
                      initialReactions={idea.reactions ?? {}}
                      status={idea.statut === 'EN_ATTENTE' ? 'pending' : idea.statut === 'ARCHIVEE' ? 'archived' : 'active'}
                      imageUrl={idea.imageUrl ?? undefined}
                    />
                  ))}
                </>
              )}

              {activeTab === 'deleted' && (
                <>
                  {deletedLoading && <p className="p-6 text-sm text-slate-500">Chargement…</p>}
                  {!deletedLoading && deletedIdeas.length === 0 && (
                    <p className="p-6 rounded-xl border border-slate-200 bg-white text-sm text-slate-500">
                      Aucune idée supprimée.
                    </p>
                  )}
                  {!deletedLoading && deletedIdeas.map((idea) => (
                    <div key={idea.id} className="space-y-3">
                      <PostContainer
                        showAuthor={isAdmin}
                        username={idea.authorPseudo ?? undefined}
                        isAdmin={false}
                        isOwner={false}
                        academicyear={idea.anneeConcernee ?? 'Tous'}
                        pubtag={idea.categorie ?? 'Sans catégorie'}
                        pubdate={idea.dateCreation ? new Date(idea.dateCreation).toLocaleDateString('fr-BE') : 'Date inconnue'}
                        pubtitle={idea.titre}
                        pubcontent={idea.description ?? ''}
                        initialVotes={idea.scoreUp - idea.scoreDown}
                        initialReactions={{}}
                        status="deleted"
                        imageUrl={idea.imageUrl ?? undefined}
                      />
                      <ModerationNotice
                        reference={`#IDEE-${idea.id}`}
                        postTitle={idea.titre}
                        reason={idea.deleteReason ?? 'Non précisé'}
                        message={`Idée retirée du fil par un modérateur le ${
                          idea.deleteDate ? new Date(idea.deleteDate).toLocaleDateString('fr-BE') : '—'
                        }.`}
                      />
                    </div>
                  ))}
                </>
              )}
            </section>
          </div>
        </div>
      </main>
    </>
  );
}
