"use client";

import { useEffect, useRef, useState } from "react";
import { IdeeValidee } from "@/lib/validatedIdeas";

interface ValidatedIdeaFormModalProps {
  ideeInitiale?: IdeeValidee | null;
  onClose: () => void;
  onSuccess: (message: string) => void;
}

function versInputDateTime(dateIso?: string | null): string {
  if (!dateIso) return "";
  return dateIso.slice(0, 16);
}

function versBackendDateTime(valeurInput: string): string | null {
  if (!valeurInput) return null;
  return valeurInput.length === 16 ? `${valeurInput}:00` : valeurInput;
}

export default function ValidatedIdeaFormModal({
  ideeInitiale = null,
  onClose,
  onSuccess,
}: ValidatedIdeaFormModalProps) {
  const isEdit = Boolean(ideeInitiale);

  const [titre, setTitre] = useState(ideeInitiale?.titre ?? "");
  const [description, setDescription] = useState(
    ideeInitiale?.description ?? "",
  );
  const [lieu, setLieu] = useState(ideeInitiale?.lieu ?? "");
  const [dateDebut, setDateDebut] = useState(
    versInputDateTime(ideeInitiale?.dateDebut),
  );
  const [dateFin, setDateFin] = useState(
    versInputDateTime(ideeInitiale?.dateFin),
  );
  const [imageFile, setImageFile] = useState<File | null>(null);
  const [apercuImage, setApercuImage] = useState<string | null>(
    ideeInitiale?.imageUrl ?? null,
  );
  const [erreur, setErreur] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const inputImageRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    return () => {
      if (apercuImage && apercuImage.startsWith("blob:")) {
        URL.revokeObjectURL(apercuImage);
      }
    };
  }, [apercuImage]);

  function handleImageChange(e: React.ChangeEvent<HTMLInputElement>) {
    const fichier = e.target.files?.[0] ?? null;
    if (!fichier) return;

    const typesAutorises = [
      "image/png",
      "image/jpeg",
      "image/jpg",
      "image/webp",
    ];
    if (!typesAutorises.includes(fichier.type)) {
      setErreur("Format invalide. Utilisez une image PNG, JPG ou WEBP.");
      e.target.value = "";
      return;
    }

    setErreur(null);
    setImageFile(fichier);
    setApercuImage(URL.createObjectURL(fichier));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setErreur(null);

    if (!titre.trim() || !description.trim()) {
      setErreur("Le titre et la description sont obligatoires.");
      return;
    }
    if (!dateDebut && dateFin) {
      setErreur("Impossible de définir une date de fin sans date de début.");
      return;
    }
    if (dateDebut && dateFin && new Date(dateFin) < new Date(dateDebut)) {
      setErreur(
        "La date de fin ne peut pas être antérieure à la date de début.",
      );
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        titre: titre.trim(),
        description: description.trim(),
        lieu: lieu.trim() || null,
        dateDebut: versBackendDateTime(dateDebut),
        dateFin: versBackendDateTime(dateFin),
      };

      const url = isEdit
        ? `/api/idees-validees/${ideeInitiale!.id}`
        : "/api/idees-validees";
      const method = isEdit ? "PUT" : "POST";

      const res = await fetch(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });

      if (!res.ok) {
        const brut = await res.text();
        let messageErreur = "Erreur lors de l'enregistrement.";
        try {
          const json = JSON.parse(brut);
          messageErreur = json.message || messageErreur;
        } catch {
          if (brut) messageErreur = brut;
        }
        throw new Error(messageErreur);
      }

      const enregistree: IdeeValidee = await res.json();

      // Upload optionnel de l'image si l'admin a choisi un fichier
      if (imageFile) {
        const formData = new FormData();
        formData.append("file", imageFile);

        const imgRes = await fetch(
          `/api/idees-validees/${enregistree.id}/image`,
          {
            method: "POST",
            body: formData,
          },
        );

        if (!imgRes.ok) {
          throw new Error(
            "L'idée a été enregistrée, mais l'envoi de l'image a échoué.",
          );
        }
      }

      onSuccess(
        isEdit
          ? "L'idée a été mise à jour."
          : "Nouvelle idée validée ajoutée et publiée !",
      );
    } catch (err) {
      setErreur(
        err instanceof Error ? err.message : "Une erreur est survenue.",
      );
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      className="fixed inset-0 z-50 bg-slate-900/50 backdrop-blur-xs flex items-center justify-center p-4 overflow-y-auto"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-xl bg-white rounded-2xl border border-ecam-gray shadow-xl overflow-hidden text-slate-900 my-auto"
      >
        {/* En-tête */}
        <div className="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
          <h2 className="text-lg font-bold text-slate-900">
            {isEdit ? "Modifier l'idée" : "Ajouter une idée validée"}
          </h2>

          <button
            type="button"
            onClick={onClose}
            aria-label="Fermer"
            className="w-8 h-8 rounded-lg border border-slate-200 text-slate-500 hover:bg-slate-50 hover:text-slate-700 flex items-center justify-center transition-colors cursor-pointer"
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

        {/* Formulaire */}
        <form
          id="validated-idea-form"
          onSubmit={handleSubmit}
          className="p-6 space-y-4 max-h-[75vh] overflow-y-auto"
        >
          {erreur && (
            <div className="p-3.5 bg-red-50 border border-red-200 rounded-xl text-sm font-medium text-red-700">
              {erreur}
            </div>
          )}

          <div>
            <label
              htmlFor="vi-titre"
              className="block text-sm font-semibold text-slate-900 mb-1.5"
            >
              Titre <span className="text-red-500">*</span>
            </label>
            <input
              id="vi-titre"
              type="text"
              required
              value={titre}
              onChange={(e) => setTitre(e.target.value)}
              placeholder="Ex: Tournoi inter-promotions ou rénovation cafétéria"
              className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-ecam-gray rounded-xl focus:outline-none focus:ring-2 focus:ring-ecam-blue"
            />
          </div>

          <div>
            <label
              htmlFor="vi-description"
              className="block text-sm font-semibold text-slate-900 mb-1.5"
            >
              Description <span className="text-red-500">*</span>
            </label>
            <textarea
              id="vi-description"
              required
              rows={4}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Détails de l'événement ou du projet validé..."
              className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-ecam-gray rounded-xl focus:outline-none focus:ring-2 focus:ring-ecam-blue resize-y"
            />
          </div>

          {/* Dates optionnelles */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label
                htmlFor="vi-date-debut"
                className="block text-sm font-semibold text-slate-900 mb-1.5"
              >
                Date de début (optionnel)
              </label>
              <input
                id="vi-date-debut"
                type="datetime-local"
                value={dateDebut}
                onChange={(e) => {
                  const val = e.target.value;
                  setDateDebut(val);
                  if (!val) setDateFin("");
                }}
                className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-ecam-gray rounded-xl focus:outline-none focus:ring-2 focus:ring-ecam-blue"
              />
            </div>

            <div>
              <label
                htmlFor="vi-date-fin"
                className="block text-sm font-semibold text-slate-900 mb-1.5"
              >
                Date de fin (optionnel)
              </label>
              <input
                id="vi-date-fin"
                type="datetime-local"
                value={dateFin}
                disabled={!dateDebut}
                onChange={(e) => setDateFin(e.target.value)}
                className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-ecam-gray rounded-xl focus:outline-none focus:ring-2 focus:ring-ecam-blue disabled:bg-slate-100 disabled:text-slate-400 disabled:cursor-not-allowed"
              />
            </div>
          </div>

          <div>
            <label
              htmlFor="vi-lieu"
              className="block text-sm font-semibold text-slate-900 mb-1.5"
            >
              Lieu (optionnel)
            </label>
            <input
              id="vi-lieu"
              type="text"
              value={lieu}
              onChange={(e) => setLieu(e.target.value)}
              placeholder="Ex: Hall principal, Bloc B..."
              className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-ecam-gray rounded-xl focus:outline-none focus:ring-2 focus:ring-ecam-blue"
            />
          </div>

          {/* Image optionnelle */}
          <div>
            <label className="block text-sm font-semibold text-slate-900 mb-1.5">
              Image (optionnel)
            </label>

            <input
              ref={inputImageRef}
              type="file"
              accept=".png,.jpg,.jpeg,.webp,image/png,image/jpeg,image/webp"
              onChange={handleImageChange}
              className="hidden"
            />

            {!apercuImage ? (
              <div
                onClick={() => inputImageRef.current?.click()}
                className="w-full p-5 bg-[#F8FAFC] hover:bg-[#EEF2FF]/50 border-2 border-dashed border-slate-300 hover:border-ecam-blue rounded-xl flex flex-col items-center justify-center text-center cursor-pointer transition-colors"
              >
                <p className="text-sm font-semibold text-slate-700">
                  Cliquez pour ajouter une photo
                </p>
                <p className="text-xs text-slate-500 mt-0.5">
                  PNG, JPG ou WEBP
                </p>
              </div>
            ) : (
              <div className="p-3 bg-[#F8FAFC] border border-slate-200 rounded-xl space-y-2.5">
                <div className="w-full bg-white rounded-lg border border-slate-200/80 overflow-hidden flex items-center justify-center">
                  <img
                    src={apercuImage}
                    alt="Aperçu"
                    className="w-full max-h-52 object-contain"
                  />
                </div>
                <div className="flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => inputImageRef.current?.click()}
                    className="px-3 py-1.5 text-xs font-semibold text-ecam-blue bg-white hover:bg-[#EEF2FF] border border-slate-200 rounded-lg cursor-pointer"
                  >
                    Changer d&apos;image
                  </button>
                  {imageFile && (
                    <button
                      type="button"
                      onClick={() => {
                        setImageFile(null);
                        setApercuImage(ideeInitiale?.imageUrl ?? null);
                        if (inputImageRef.current) {
                          inputImageRef.current.value = "";
                        }
                      }}
                      className="px-3 py-1.5 text-xs font-semibold text-red-600 bg-white hover:bg-red-50 border border-red-200 rounded-lg cursor-pointer"
                    >
                      Annuler le changement
                    </button>
                  )}
                </div>
              </div>
            )}
          </div>
        </form>

        {/* Pied */}
        <div className="px-6 py-4 bg-[#F8FAFC] border-t border-slate-200/80 flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            disabled={submitting}
            className="px-4 py-2 text-sm font-semibold text-slate-700 bg-white hover:bg-slate-50 border border-ecam-gray rounded-xl transition-colors cursor-pointer"
          >
            Annuler
          </button>
          <button
            type="submit"
            form="validated-idea-form"
            disabled={submitting}
            className="px-5 py-2 text-sm font-semibold text-white bg-ecam-blue hover:bg-ecam-blue-dark rounded-xl transition-colors cursor-pointer disabled:opacity-50"
          >
            {submitting
              ? "Enregistrement..."
              : isEdit
                ? "Enregistrer les modifications"
                : "Publier l'idée validée"}
          </button>
        </div>
      </div>
    </div>
  );
}
