"use client";

import { useState, useEffect } from "react";
import Navbar from "@/components/Navbar";
import PostContainer from "@/components/PostContainer";
import CreatePost from "@/components/CreatePost";
import DeletePost from "@/components/DeletePost";
import ProfilePage from "@/components/Profile";
import { useCurrentUser } from "@/lib/useCurrentUser";

type Idee = {
  id: number;
  titre: string;
  description: string | null;
  categorie: string | null;
  anneeConcernee: string | null;
  dateCreation: string;
  scoreUp: number;
  scoreDown: number;
  auteur: { email: string };
  imageUrl?: string | null;
};

export default function Home() {
  const [showCreate, setShowCreate] = useState(false);
  const [ideeASupprimer, setIdeeASupprimer] = useState<Idee | null>(null);
  const [showProfile, setShowProfile] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const [idees, setIdees] = useState<Idee[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const {user, isAdmin} = useCurrentUser();

    function chargerIdees(recherche = "") {
        const url = recherche ? `/api/idees?q=${encodeURIComponent(recherche)}` : "/api/idees";
        fetch(url).then((res) => res.json()).then(setIdees);
    }

    useEffect(() => {
        const timer = setTimeout(() => chargerIdees(searchQuery.trim()), 300);
        return () => clearTimeout(timer);
    }, [searchQuery]);

  return (
    <>
        <Navbar
            username={user?.pseudo}
            initials="IA"
            role={user?.role}
            searchQuery={searchQuery}
            onSearchChange={setSearchQuery}
            onOpenCreateModal={() => setShowCreate(true)}
        />

      <main className="min-h-screen bg-[#F8FAFC] p-6 space-y-6 max-w-7xl mx-auto">
        {message && (
          <div className="p-3.5 bg-green-50 border border-green-200 rounded-xl text-sm font-semibold text-green-800">
            {message}
          </div>
        )}
        {idees.map((idee) => (
          <PostContainer
            key={idee.id}
            username={idee.auteur.email}
            pubdate={new Date(idee.dateCreation).toLocaleDateString("fr-BE")}
            academicyear={idee.anneeConcernee ?? "Tous"}
            pubtag={idee.categorie ?? "Sans catégorie"}
            pubtitle={idee.titre}
            pubcontent={idee.description ?? ""}
            initialVotes={idee.scoreUp - idee.scoreDown}
            imageUrl={idee.imageUrl ?? undefined}
            isAdmin={isAdmin}
            onDelete={() => setIdeeASupprimer(idee)}
          />
        ))}

        {/* Boutons de test en bas */}
        <div className="flex flex-wrap items-center gap-3 pt-4">
          <button
            type="button"
            onClick={() => setShowCreate(true)}
            className="px-4 py-2 text-xs font-semibold text-white bg-[#253e84] hover:bg-[#1d3169] rounded-lg cursor-pointer"
          >
            Tester : Créer une idée
          </button>

          <button
            type="button"
            onClick={() =>
              setIdeeASupprimer(
                idees[0] ?? {
                  id: 8942,
                  titre: "Idée de test",
                  description: null,
                  categorie: null,
                  anneeConcernee: null,
                  dateCreation: new Date().toISOString(),
                  scoreUp: 0,
                  scoreDown: 0,
                  auteur: { email: "test@ecam.be" },
                }
              )
            }
            className="px-4 py-2 text-xs font-semibold text-white bg-[#DC2626] hover:bg-red-700 rounded-lg cursor-pointer"
          >
            Tester : Supprimer une idée
          </button>

          <button
            type="button"
            onClick={() => setShowProfile(!showProfile)}
            className="px-4 py-2 text-xs font-semibold text-slate-800 bg-white hover:bg-slate-50 border border-[#d5d7d8] rounded-lg cursor-pointer"
          >
            {showProfile ? "Masquer : Profil" : "Tester : Profil"}
          </button>
        </div>

        {/* Affichage du composant Profile sous les boutons */}
        {showProfile && (
          <div className="pt-4">
            <ProfilePage />
          </div>
        )}

        {/* Affichage conditionnel des modales */}
        {showCreate && (
          <CreatePost
            username="usertest"
            onClose={() => setShowCreate(false)}
            onSuccess={() => {
              setShowCreate(false);
              setMessage("Ton idée a été publiée !");
              chargerIdees();
              setTimeout(() => setMessage(null), 4000);
            }}
          />
        )}
          {ideeASupprimer && (
              <DeletePost
                  postId={`#PUB-${ideeASupprimer.id}`}
                  ideeId={ideeASupprimer.id}
                  postTitle={ideeASupprimer.titre}
                  username={ideeASupprimer.auteur.email}
                  onClose={() => setIdeeASupprimer(null)}
                  onSuccess={() => {
                      setIdeeASupprimer(null);
                      setMessage("L'idée a été supprimée.");
                      chargerIdees(searchQuery);
                      setTimeout(() => setMessage(null), 4000);
                  }}
              />
          )}
      </main>
    </>
  );
}
