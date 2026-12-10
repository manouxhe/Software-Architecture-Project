"use client";

import { formaterPlageDates, IdeeValidee } from "@/lib/validatedIdeas";

interface ValidatedIdeaCardProps {
  idee: IdeeValidee;
  isAdmin: boolean;
  imageVersion?: number;
  busy?: boolean;
  onSelect?: (idee: IdeeValidee) => void;
  onValidate?: (idee: IdeeValidee) => void;
  onEdit?: (idee: IdeeValidee) => void;
  onDelete?: (idee: IdeeValidee) => void;
}

export default function ValidatedIdeaCard({
  idee,
  isAdmin,
  imageVersion,
  busy = false,
  onSelect,
  onValidate,
  onEdit,
  onDelete,
}: ValidatedIdeaCardProps) {
  const isPending = idee.statut !== "VALIDEE";

  if (isPending && !isAdmin) {
    return null;
  }

  const plageDates = formaterPlageDates(idee.dateDebut, idee.dateFin);
  const canOpenPopup = !isPending && Boolean(onSelect);
  const imageSrc = idee.imageUrl
    ? imageVersion
      ? `${idee.imageUrl}?v=${imageVersion}`
      : idee.imageUrl
    : null;

  return (
    <article
      onClick={() => {
        if (canOpenPopup) onSelect?.(idee);
      }}
      className={`rounded-2xl border overflow-hidden transition-all ${
        isPending
          ? "bg-slate-100 border-slate-300 text-slate-600"
          : "bg-white border-ecam-gray text-slate-900 shadow-2xs"
      } ${
        canOpenPopup
          ? "cursor-pointer hover:border-ecam-blue/40 hover:shadow-md"
          : ""
      }`}
    >
      <div className="p-4 sm:p-5 flex flex-col sm:flex-row gap-4 sm:gap-5">
        {/* Photo (uniquement si présente) */}
        {imageSrc && (
          <div className="sm:w-56 sm:h-40 w-full h-48 rounded-xl overflow-hidden bg-slate-200/70 border border-slate-200 shrink-0">
            <img
              src={imageSrc}
              alt={idee.titre}
              className={`w-full h-full object-cover ${
                isPending ? "grayscale opacity-70" : ""
              }`}
            />
          </div>
        )}

        {/* Contenu principal */}
        <div className="flex-1 min-w-0 flex flex-col justify-between gap-3">
          <div className="space-y-2">
            {/* Titre + score éventuel */}
            <div className="flex flex-wrap items-start justify-between gap-2">
              <h2
                className={`text-base sm:text-lg font-bold leading-snug ${
                  isPending ? "text-slate-600" : "text-slate-900"
                }`}
              >
                {idee.titre}
              </h2>

              {idee.scoreFinal !== null && idee.scoreFinal !== undefined && (
                <span
                  className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold border shrink-0 ${
                    isPending
                      ? "bg-slate-200/80 text-slate-600 border-slate-300"
                      : "bg-emerald-50 text-emerald-700 border-emerald-200"
                  }`}
                >
                  ▲ +{idee.scoreFinal} votes
                </span>
              )}
            </div>

            {/* Dates & Lieu (uniquement si présents) */}
            {(plageDates || idee.lieu) && (
              <div className="flex flex-wrap items-center gap-2 text-xs">
                {plageDates && (
                  <span
                    className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg font-semibold border ${
                      isPending
                        ? "bg-slate-200/70 text-slate-600 border-slate-300"
                        : "bg-[#EEF2FF] text-ecam-blue border-blue-200"
                    }`}
                  >
                    <svg
                      className="w-3.5 h-3.5 shrink-0"
                      fill="none"
                      stroke="currentColor"
                      strokeWidth={2}
                      viewBox="0 0 24 24"
                      aria-hidden="true"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z"
                      />
                    </svg>
                    {plageDates}
                  </span>
                )}

                {idee.lieu && (
                  <span
                    className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg font-semibold border ${
                      isPending
                        ? "bg-slate-200/70 text-slate-600 border-slate-300"
                        : "bg-[#F1F5F9] text-slate-700 border-slate-200"
                    }`}
                  >
                    <svg
                      className="w-3.5 h-3.5 shrink-0"
                      fill="none"
                      stroke="currentColor"
                      strokeWidth={2}
                      viewBox="0 0 24 24"
                      aria-hidden="true"
                    >
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z"
                      />
                      <path
                        strokeLinecap="round"
                        strokeLinejoin="round"
                        d="M15 11a3 3 0 11-6 0 3 3 0 016 0z"
                      />
                    </svg>
                    {idee.lieu}
                  </span>
                )}
              </div>
            )}

            {/* Description */}
            <p
              className={`text-sm leading-relaxed line-clamp-3 ${
                isPending ? "text-slate-500" : "text-slate-600"
              }`}
            >
              {idee.description}
            </p>
          </div>

          {/* Barre inférieure : actions admin + lien détail */}
          {(isAdmin || canOpenPopup) && (
            <div className="pt-3 border-t border-slate-200/80 flex flex-wrap items-center justify-between gap-2">
              {isAdmin ? (
                <div
                  onClick={(e) => e.stopPropagation()}
                  className="flex flex-wrap items-center gap-2"
                >
                  {isPending && onValidate && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => onValidate(idee)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-white bg-emerald-600 hover:bg-emerald-700 rounded-lg transition-colors cursor-pointer disabled:opacity-50"
                    >
                      <svg
                        className="w-3.5 h-3.5"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth={2.5}
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          d="M5 13l4 4L19 7"
                        />
                      </svg>
                      Valider
                    </button>
                  )}

                  {onEdit && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => onEdit(idee)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-slate-700 bg-white hover:bg-slate-50 border border-slate-300 rounded-lg transition-colors cursor-pointer disabled:opacity-50"
                    >
                      <svg
                        className="w-3.5 h-3.5 text-slate-500"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth={2}
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          d="M11 5H6a2 2 0 00-2 2v11a2 2 0 002 2h11a2 2 0 002-2v-5m-1.414-9.414a2 2 0 112.828 2.828L11.828 15H9v-2.828l8.586-8.586z"
                        />
                      </svg>
                      Éditer
                    </button>
                  )}

                  {onDelete && (
                    <button
                      type="button"
                      disabled={busy}
                      onClick={() => onDelete(idee)}
                      className="inline-flex items-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-red-600 bg-white hover:bg-red-50 border border-red-200 rounded-lg transition-colors cursor-pointer disabled:opacity-50"
                    >
                      <svg
                        className="w-3.5 h-3.5"
                        fill="none"
                        stroke="currentColor"
                        strokeWidth={2}
                        viewBox="0 0 24 24"
                      >
                        <path
                          strokeLinecap="round"
                          strokeLinejoin="round"
                          d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16"
                        />
                      </svg>
                      Supprimer
                    </button>
                  )}
                </div>
              ) : (
                <div />
              )}

              {canOpenPopup && (
                <span className="text-xs font-semibold text-ecam-blue ml-auto">
                  Cliquer pour lire en détail →
                </span>
              )}
            </div>
          )}
        </div>
      </div>
    </article>
  );
}
