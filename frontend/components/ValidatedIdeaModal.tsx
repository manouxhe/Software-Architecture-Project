"use client";

import { useEffect } from "react";
import { formaterPlageDates, IdeeValidee } from "@/lib/validatedIdeas";

interface ValidatedIdeaModalProps {
  idee: IdeeValidee;
  imageVersion?: number;
  onClose: () => void;
}

export default function ValidatedIdeaModal({
  idee,
  imageVersion,
  onClose,
}: ValidatedIdeaModalProps) {
  const plageDates = formaterPlageDates(idee.dateDebut, idee.dateFin);
  const imageSrc = idee.imageUrl
    ? imageVersion
      ? `${idee.imageUrl}?v=${imageVersion}`
      : idee.imageUrl
    : null;

  useEffect(() => {
    function handleKeyDown(e: KeyboardEvent) {
      if (e.key === "Escape") onClose();
    }
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  return (
    <div
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-labelledby="validated-idea-modal-title"
      className="fixed inset-0 z-50 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 overflow-y-auto"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-2xl bg-white rounded-2xl border border-ecam-gray shadow-xl overflow-hidden text-slate-900 my-auto max-h-[90vh] flex flex-col"
      >
        {/* Image en haut (uniquement si présente) */}
        {imageSrc && (
          <div className="relative w-full bg-slate-100 border-b border-slate-200 flex items-center justify-center max-h-80 overflow-hidden shrink-0">
            <img
              src={imageSrc}
              alt={idee.titre}
              className="w-full max-h-80 object-contain"
            />
            <button
              type="button"
              onClick={onClose}
              aria-label="Fermer"
              className="absolute top-3 right-3 w-9 h-9 rounded-xl bg-white/90 hover:bg-white border border-slate-200 text-slate-700 flex items-center justify-center shadow-xs transition-colors cursor-pointer"
            >
              <svg
                className="w-4 h-4"
                fill="none"
                stroke="currentColor"
                strokeWidth={2}
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  d="M6 18L18 6M6 6l12 12"
                />
              </svg>
            </button>
          </div>
        )}

        {/* Contenu scrollable */}
        <div className="p-6 space-y-4 overflow-y-auto">
          <div className="flex items-start justify-between gap-4">
            <h2
              id="validated-idea-modal-title"
              className="text-xl sm:text-2xl font-extrabold text-slate-900 leading-snug"
            >
              {idee.titre}
            </h2>

            {!imageSrc && (
              <button
                type="button"
                onClick={onClose}
                aria-label="Fermer"
                className="w-8 h-8 rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-50 hover:text-slate-700 flex items-center justify-center shrink-0 transition-colors cursor-pointer"
              >
                <svg
                  className="w-4 h-4"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth={2}
                  viewBox="0 0 24 24"
                >
                  <path
                    strokeLinecap="round"
                    strokeLinejoin="round"
                    d="M6 18L18 6M6 6l12 12"
                  />
                </svg>
              </button>
            )}
          </div>

          {/* Dates, lieu et score éventuel */}
          {(plageDates ||
            idee.lieu ||
            (idee.scoreFinal !== null && idee.scoreFinal !== undefined)) && (
            <div className="flex flex-wrap items-center gap-2 text-xs">
              {plageDates && (
                <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg font-semibold bg-[#EEF2FF] text-ecam-blue border border-blue-200">
                  <svg
                    className="w-3.5 h-3.5 shrink-0"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth={2}
                    viewBox="0 0 24 24"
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
                <span className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg font-semibold bg-[#F1F5F9] text-slate-700 border border-slate-200">
                  <svg
                    className="w-3.5 h-3.5 shrink-0"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth={2}
                    viewBox="0 0 24 24"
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

              {idee.scoreFinal !== null && idee.scoreFinal !== undefined && (
                <span className="inline-flex items-center gap-1 px-3 py-1.5 rounded-lg font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
                  ▲ +{idee.scoreFinal} votes
                </span>
              )}
            </div>
          )}

          {/* Description complète */}
          <div className="pt-2 border-t border-slate-100">
            <p className="text-sm sm:text-base text-slate-700 leading-relaxed whitespace-pre-line">
              {idee.description}
            </p>
          </div>
        </div>

        {/* Pied */}
        <div className="px-6 py-3.5 bg-[#F8FAFC] border-t border-slate-200/80 flex justify-end shrink-0">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 text-sm font-semibold text-white bg-ecam-blue hover:bg-ecam-blue-dark rounded-xl transition-colors cursor-pointer"
          >
            Fermer
          </button>
        </div>
      </div>
    </div>
  );
}
