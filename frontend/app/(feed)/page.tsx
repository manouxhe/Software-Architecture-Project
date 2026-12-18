"use client";

import { useState, useEffect } from "react";
import Navbar from "@/components/Navbar";
import PostContainer from "@/components/PostContainer";
import CreatePost from "@/components/CreatePost";
import DeletePost from "@/components/DeletePost";
import FiltresIdees, { Filtres } from "@/components/FiltresIdees";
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
    monVote?: number | null;
    //{/*auteur: { email: string };*/}
    imageUrl?: string | null;
    reactions?: Record<string, number>;
};

export default function Home() {
    const [showCreate, setShowCreate] = useState(false);
    const [ideeASupprimer, setIdeeASupprimer] = useState<Idee | null>(null);
    const [searchQuery, setSearchQuery] = useState("");
    const [filtres, setFiltres] = useState<Filtres>({ categorie: "", annee: "", tri: "score" });
    const [idees, setIdees] = useState<Idee[]>([]);
    const [message, setMessage] = useState<string | null>(null);
    const { user, isAdmin } = useCurrentUser();
    const initials = user?.pseudo.trim().charAt(0).toUpperCase() || "?";

    // Construit l'URL à partir de la recherche et des filtres, puis recharge la liste
    function chargerIdees() {
        const params = new URLSearchParams();
        if (searchQuery.trim()) params.set("q", searchQuery.trim());
        if (filtres.categorie) params.set("categorie", filtres.categorie);
        if (filtres.annee) params.set("annee", filtres.annee);
        params.set("tri", filtres.tri);

        fetch(`/api/idees?${params}`)
            .then((res) => res.json())
            .then(setIdees);
    }

    // Recharge dès que la recherche ou un filtre change (avec un petit délai pour la frappe)
    useEffect(() => {
        const timer = setTimeout(chargerIdees, 300);
        return () => clearTimeout(timer);
    }, [searchQuery, filtres]);

    function afficherMessage(texte: string) {
        setMessage(texte);
        setTimeout(() => setMessage(null), 4000);
    }

    return (
        <>
            <Navbar
                username={user?.pseudo}
                initials={initials}
                role={user?.role}
                searchQuery={searchQuery}
                onSearchChange={setSearchQuery}
                onOpenCreateModal={() => setShowCreate(true)}
            />

            <main className="min-h-screen bg-white p-6 space-y-6 max-w-7xl mx-auto">
                <FiltresIdees filtres={filtres} onChange={setFiltres} />

                {message && (
                    <div className="p-3.5 bg-green-50 border border-green-200 rounded-xl text-sm font-semibold text-green-800">
                        {message}
                    </div>
                )}

                {idees.length === 0 && (
                    <p className="text-sm text-slate-500">Aucune idée ne correspond à ces critères.</p>
                )}

                {idees.map((idee) => (
                    <PostContainer
                        key={idee.id}
                        //{/*username={idee.auteur.email}*/}
                        ideeId={idee.id}
                        initialMonVote={idee.monVote}
                        initialReactions={{ like: 0, love: 0, light: 0, party: 0, ...idee.reactions }}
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


                {/* Affichage conditionnel des modales */}
                {showCreate && (
                    <CreatePost
                        username={user?.pseudo ?? ""}
                        onClose={() => setShowCreate(false)}
                        onSuccess={() => {
                            setShowCreate(false);
                            afficherMessage("Ton idée a été publiée !");
                            chargerIdees();
                        }}
                    />
                )}

                {ideeASupprimer && (
                    <DeletePost
                        postId={`#PUB-${ideeASupprimer.id}`}
                        ideeId={ideeASupprimer.id}
                        postTitle={ideeASupprimer.titre}
                        username="l'auteur"
                        onClose={() => setIdeeASupprimer(null)}
                        onSuccess={() => {
                            setIdeeASupprimer(null);
                            afficherMessage("L'idée a été supprimée.");
                            chargerIdees();
                        }}
                    />
                )}
            </main>
        </>
    );
}
