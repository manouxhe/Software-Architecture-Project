"use client";

import { useEffect, useState } from "react";
import Navbar from "@/components/Navbar";
import ValidatedIdeaCard from "@/components/ValidatedIdeaCard";
import ValidatedIdeaModal from "@/components/ValidatedIdeaModal";
import ValidatedIdeaFormModal from "@/components/ValidatedIdeaFormModal";
import { useCurrentUser } from "@/lib/useCurrentUser";
import { IdeeValidee } from "@/lib/validatedIdeas";

export default function IdeesValideesPage() {
  const { user, loading: userLoading, isAdmin } = useCurrentUser();
  const [idees, setIdees] = useState<IdeeValidee[]>([]);
  const [loading, setLoading] = useState(true);
  const [erreur, setErreur] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);
  const [transferring, setTransferring] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [imageVersion, setImageVersion] = useState(0);
  const [searchQuery, setSearchQuery] = useState("");

  // Modales
  const [ideeDetail, setIdeeDetail] = useState<IdeeValidee | null>(null);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [ideeAEditer, setIdeeAEditer] = useState<IdeeValidee | null>(null);

  function afficherMessage(texte: string) {
    setMessage(texte);
    setTimeout(() => {
      setMessage((prev) => (prev === texte ? null : prev));
    }, 4500);
  }

  async function chargerIdeesValidees() {
    setLoading(true);
    setErreur(null);
    try {
      const res = await fetch("/api/idees-validees");
      if (!res.ok) {
        throw new Error("Impossible de charger les idées validées.");
      }
      const data: IdeeValidee[] = await res.json();
      setIdees(data);
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Erreur lors du chargement.",
      );
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    chargerIdeesValidees();
  }, []);

  async function handleTransfererTop() {
    setTransferring(true);
    setErreur(null);
    try {
      const res = await fetch("/api/idees-validees/transferer-top", {
        method: "POST",
      });
      if (!res.ok) {
        throw new Error("Impossible de déclencher le transfert du Top 3.");
      }

      const data: {
        ideesTransferees: IdeeValidee[];
        rapportEnvoye: boolean;
        erreurEmail?: string | null;
      } = await res.json();

      if (data.ideesTransferees.length === 0) {
        afficherMessage(
          "Aucune nouvelle idée éligible (score strictement positif requis). Aucun rapport PDF ni email envoyé.",
        );
      } else {
        if (data.rapportEnvoye) {
          afficherMessage(
            `${data.ideesTransferees.length} idée(s) transférée(s) en attente et rapport PDF envoyé par email.`,
          );
        } else {
          afficherMessage(
            `${data.ideesTransferees.length} idée(s) transférée(s) en attente.`,
          );
          setErreur(
            `Le transfert a réussi, mais l'envoi du rapport par email a échoué : ${
              data.erreurEmail ?? "erreur inconnue"
            }`,
          );
        }
        await chargerIdeesValidees();
      }
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Erreur lors du transfert.",
      );
    } finally {
      setTransferring(false);
    }
  }

  async function handleValider(idee: IdeeValidee) {
    setBusyId(idee.id);
    setErreur(null);
    try {
      const res = await fetch(`/api/idees-validees/${idee.id}/valider`, {
        method: "PATCH",
      });
      if (!res.ok) {
        throw new Error("Impossible de valider cette idée.");
      }
      afficherMessage(
        `« ${idee.titre} » est maintenant validée et visible par les élèves.`,
      );
      await chargerIdeesValidees();
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Erreur lors de la validation.",
      );
    } finally {
      setBusyId(null);
    }
  }

  async function handleSupprimer(idee: IdeeValidee) {
    const confirme = window.confirm(
      `Supprimer définitivement « ${idee.titre} » ?`,
    );
    if (!confirme) return;

    setBusyId(idee.id);
    setErreur(null);
    try {
      const res = await fetch(`/api/idees-validees/${idee.id}`, {
        method: "DELETE",
      });
      if (!res.ok) {
        throw new Error("Impossible de supprimer cette idée.");
      }
      setIdees((prev) => prev.filter((item) => item.id !== idee.id));
      afficherMessage(`« ${idee.titre} » a été supprimée.`);
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Erreur lors de la suppression.",
      );
    } finally {
      setBusyId(null);
    }
  }

  const ideesFiltrees = idees.filter((idee) => {
    if (!searchQuery.trim()) return true;
    const q = searchQuery.toLowerCase();
    return (
      idee.titre.toLowerCase().includes(q) ||
      idee.description.toLowerCase().includes(q) ||
      (idee.lieu?.toLowerCase().includes(q) ?? false)
    );
  });

  const initials = user?.pseudo ? user.pseudo.slice(0, 2).toUpperCase() : "IA";

  return (
    <>
      <Navbar
        username={user?.pseudo}
        initials={initials}
        role={user?.role}
        searchQuery={searchQuery}
        onSearchChange={setSearchQuery}
      />

      <main className="flex-1 w-full bg-[#F8FAFC]">
        <div className="max-w-5xl mx-auto px-4 sm:px-6 py-6 sm:py-8 space-y-6">
          {/* En-tête + actions Admin */}
          <header className="flex flex-col sm:flex-row sm:items-end sm:justify-between gap-4">
            <div className="space-y-2">
              <div className="flex flex-wrap items-center gap-2 text-sm text-slate-500">
                <span className="px-2.5 py-1 rounded-md bg-[#EEF2FF] text-[11px] font-extrabold tracking-wider uppercase text-ecam-blue">
                  Décisions de l&apos;administration
                </span>
                <span>• ECAM Brussels Engineering School</span>
              </div>
              <h1 className="text-3xl sm:text-4xl font-extrabold tracking-tight text-slate-900">
                Idées validées
              </h1>
              <p className="max-w-2xl text-sm sm:text-base text-slate-500">
                Retrouvez ici les projets et événements retenus par
                l&apos;administration.
              </p>
            </div>

            {isAdmin && (
              <div className="flex flex-wrap items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={handleTransfererTop}
                  disabled={transferring}
                  className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-semibold text-ecam-blue bg-white hover:bg-[#EEF2FF] border border-ecam-blue/30 rounded-xl shadow-2xs transition-colors cursor-pointer disabled:opacity-50"
                >
                  <svg
                    className="w-4 h-4 shrink-0"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth={2}
                    viewBox="0 0 24 24"
                    aria-hidden="true"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-8l-4-4m0 0L8 8m4-4v12"
                    />
                  </svg>
                  {transferring
                    ? "Transfert en cours..."
                    : "Importer le Top 3 (Test)"}
                </button>

                <button
                  type="button"
                  onClick={() => setShowCreateModal(true)}
                  className="inline-flex items-center gap-2 px-4 py-2.5 text-sm font-semibold text-white bg-ecam-blue hover:bg-ecam-blue-dark rounded-xl shadow-2xs transition-colors cursor-pointer"
                >
                  <svg
                    className="w-4 h-4 shrink-0"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth={2.5}
                    viewBox="0 0 24 24"
                    aria-hidden="true"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      d="M12 4v16m8-8H4"
                    />
                  </svg>
                  Ajouter une idée validée
                </button>
              </div>
            )}
          </header>

          {/* Message de confirmation */}
          {message && (
            <div className="p-4 bg-[#EEF2FF] border border-blue-200 rounded-2xl text-sm font-semibold text-ecam-blue">
              {message}
            </div>
          )}

          {/* Erreur */}
          {erreur && (
            <div className="p-4 bg-red-50 border border-red-200 rounded-2xl text-sm font-semibold text-red-700">
              {erreur}
            </div>
          )}

          {/* Liste des idées l'une après l'autre */}
          {loading || userLoading ? (
            <div className="p-8 bg-white border border-ecam-gray rounded-2xl text-center text-sm text-slate-500">
              Chargement des idées validées...
            </div>
          ) : ideesFiltrees.length === 0 ? (
            <div className="p-10 bg-white border border-ecam-gray rounded-2xl text-center space-y-1">
              <p className="text-base font-bold text-slate-800">
                Aucune idée à afficher pour le moment
              </p>
              <p className="text-sm text-slate-500">
                {searchQuery
                  ? "Aucun résultat ne correspond à votre recherche."
                  : "Les prochaines idées validées par l'administration apparaîtront ici."}
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              {ideesFiltrees.map((idee) => (
                <ValidatedIdeaCard
                  key={idee.id}
                  idee={idee}
                  isAdmin={isAdmin}
                  imageVersion={imageVersion}
                  busy={busyId === idee.id}
                  onSelect={setIdeeDetail}
                  onValidate={handleValider}
                  onEdit={setIdeeAEditer}
                  onDelete={handleSupprimer}
                />
              ))}
            </div>
          )}
        </div>
      </main>

      {/* Popup de lecture détaillée (au clic sur une idée validée) */}
      {ideeDetail && (
        <ValidatedIdeaModal
          idee={ideeDetail}
          imageVersion={imageVersion}
          onClose={() => setIdeeDetail(null)}
        />
      )}

      {/* Modale de création directe par l'admin */}
      {showCreateModal && (
        <ValidatedIdeaFormModal
          onClose={() => setShowCreateModal(false)}
          onSuccess={async (msg) => {
            setShowCreateModal(false);
            setImageVersion((v) => v + 1);
            afficherMessage(msg);
            await chargerIdeesValidees();
          }}
        />
      )}

      {/* Modale d'édition par l'admin */}
      {ideeAEditer && (
        <ValidatedIdeaFormModal
          ideeInitiale={ideeAEditer}
          onClose={() => setIdeeAEditer(null)}
          onSuccess={async (msg) => {
            setIdeeAEditer(null);
            setImageVersion((v) => v + 1);
            afficherMessage(msg);
            await chargerIdeesValidees();
          }}
        />
      )}
    </>
  );
}
