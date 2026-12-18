"use client";
import { useState, useRef, useEffect } from "react";
import { CATEGORIES, ANNEES, TOUS_LES_ELEVES } from "@/lib/constantes";

interface CreatePostProps {
  username: string;
  onClose: () => void;
  onSuccess: () => void;
  blocYear?: string[];
  categories?: string[];
}

export default function CreatePost({
  username,
  onClose,
  onSuccess,

  //l'opératuer ... est un opé qui met le contenu du tableau annee dans ce tableau -> sans qu'il yait [,...,...]
  blocYear = [...ANNEES, TOUS_LES_ELEVES],
  categories = CATEGORIES,
}: CreatePostProps) {
  const [title, setTitle] = useState("");
  const [targetYear, setTargetYear] = useState(blocYear[0]);
  const [selectedFiliere, setSelectedFiliere] = useState("Toutes les filières");
  const [category, setCategory] = useState(categories[0]);
  const [content, setContent] = useState("");
  const [erreur, setErreur] = useState<string | null>(null);
  const [similaires, setSimilaires] = useState<any[]>([]);
  const [image, setImage] = useState<File | null>(null);
  const [apercuImage, setApercuImage] = useState<string | null>(null);
  const inputImageRef = useRef<HTMLInputElement>(null);
  const [erreurImageUniquement, setErreurImageUniquement] = useState(false);
  const [enCours, setEnCours] = useState(false);
  const [enCoursForce, setEnCoursForce] = useState(false);
  {/* Verification des caracteres */ }
  const regexCaracteresInterdits = /[@#$%^&*]/;
  const messageCaractereInterdit =
    "Les caractères spéciaux (@, #, $, %, ^, &, *) ne sont pas autorisés.";
  function contientCaracteresInterdits(texte: string) {
    return regexCaracteresInterdits.test(texte);
  }
  const filieresParAnnee: Record<string, string[]> = {
    BA3: ["Toutes les filières", "3BC", "3BE", "3BM", "3BS"],
    MA1: ["Toutes les filières", "4MAU", "4MCO", "4MEM", "4MEO", "4MGA", "4MIN", "4MIS"],
    MA2: ["Toutes les filières", "5MAU", "5MCO", "5MEM", "5MEO", "5MGA", "5MIN", "5MIS"],
  };
  {/* Verification du format de l image */ }
  const formatsImageAutorises = ["image/png", "image/jpeg", "image/jpg", "image/webp"];
  const extensionsImageAutorisees = [".png", ".jpg", ".jpeg", ".webp"];
  const messageFormatImageInvalide =
    "Format d'image non valide. Veuillez choisir une image au format PNG, JPG ou WEBP.";

  function estImageValide(fichier: File) {
    const nomMinuscule = fichier.name.toLowerCase();
    const extensionOk = extensionsImageAutorisees.some((ext) =>
      nomMinuscule.endsWith(ext)
    );
    const typeOk =
      fichier.type !== "" && formatsImageAutorises.includes(fichier.type);

    return extensionOk && typeOk;
  }

  const optionsFiliere = filieresParAnnee[targetYear];
  const publicFinal =
    optionsFiliere && selectedFiliere !== "Toutes les filières"
      ? selectedFiliere
      : targetYear;
  useEffect(() => {
    return () => {
      if (apercuImage) {
        URL.revokeObjectURL(apercuImage);
      }
    };
  }, [apercuImage]);
  async function envoyer(forcer: boolean, ignorerImage = false) {
    if (enCours) return;
    setErreur(null);
    setErreurImageUniquement(false);

    // Si ce n'est pas un clic sur "Publier quand même", on efface l'ancien cadre jaune
    if (!forcer) {
      setSimilaires([]);
    }
    //cas quand rien est écrit
    if (!title.trim()) {
      setErreur("Veuillez renseigner un titre pour votre idée.");
      return;
    }

    if (
      contientCaracteresInterdits(title) ||
      contientCaracteresInterdits(content)
    ) {
      setErreur(messageCaractereInterdit);
      return;
    }
    setEnCours(true);
    setEnCoursForce(forcer);
    try {
      const res = await fetch(`/api/idees?forcer=${forcer}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          titre: title,
          anneeConcernee: publicFinal,
          categorie: category,
          description: content,
        }),
      });

      if (res.status === 409) {
        setSimilaires(await res.json());
        return;
      }

      if (res.status === 429) {
        setSimilaires([]);
        setErreur(await res.text());
        return;
      }

      if (!res.ok) {
        setSimilaires([]); // Un refus du texte/modération efface tout cadre jaune
        setErreur("Votre idée a été refusée par la modération.");
        return;
      }

      const ideeCreee = await res.json();

      if (image && !ignorerImage) {
        const formData = new FormData();
        formData.append("file", image);
        formData.append("ideeId", String(ideeCreee.id));

        const imageRes = await fetch("/api/images/upload", {
          method: "POST",
          body: formData,
        });

        if (!imageRes.ok) {
          await fetch(`/api/idees/${ideeCreee.id}`, { method: "DELETE" });
          setSimilaires([]);
          setErreurImageUniquement(true);
          setErreur("L'image n'a pas été retenue par la modération. Voulez-vous partager votre idée sans photo ?");
          return;
        }
      }

      onSuccess();
    } finally {
      setEnCours(false);
      setEnCoursForce(false);
    }
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    envoyer(false);
  }

  return (
    <div className="fixed inset-0 z-50 bg-slate-900/45 backdrop-blur-xs flex items-center justify-center p-4 overflow-y-auto">
      <div className="relative w-full max-w-xl bg-white rounded-2xl border border-[#d5d7d8] shadow-xl overflow-hidden text-slate-900 my-auto">
        {enCours && !enCoursForce && (
          <div className="absolute inset-0 z-40 bg-white/80 backdrop-blur-[1px] flex flex-col items-center justify-center gap-3">
            <div className="w-10 h-10 border-4 border-[#EEF2FF] border-t-[#253e84] rounded-full animate-spin" />
            <p className="text-sm font-semibold text-[#253e84]">
              Vérification par la modération en cours...
            </p>
          </div>
        )}
        {/* En-tête de la modale */}
        <div className="px-6 py-4 border-b border-slate-100 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-[#EEF2FF] text-[#253e84] flex items-center justify-center shrink-0">
              <svg
                className="w-5 h-5"
                fill="none"
                stroke="currentColor"
                strokeWidth={2}
                viewBox="0 0 24 24"
              >
                <path
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  d="M20 13V6a2 2 0 00-2-2H6a2 2 0 00-2 2v7m16 0v5a2 2 0 01-2 2H6a2 2 0 01-2-2v-5m16 0h-2.586a1 1 0 00-.707.293l-2.414 2.414a1 1 0 01-.707.293h-3.172a1 1 0 01-.707-.293l-2.414-2.414A1 1 0 006.586 13H4"
                />
              </svg>
            </div>

            <h1 className="text-lg font-bold text-slate-900">
              Déposer une idée dans l&apos;urne
            </h1>
          </div>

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

        {erreur && (
          <div className="mx-6 mt-4 p-3.5 bg-red-50 border border-red-200 rounded-xl text-sm text-red-900 space-y-2">
            <p className="font-semibold">{erreur}</p>

            {erreurImageUniquement && (
              <button
                type="button"
                onClick={() => {
                  setImage(null);
                  setApercuImage(null);
                  envoyer(true, true);
                }}
                className="px-3 py-1.5 text-xs font-semibold text-white bg-red-600 hover:bg-red-700 rounded-lg cursor-pointer"
              >
                Publier
              </button>
            )}
          </div>
        )}

        {similaires.length > 0 && !erreur && (
          <div className="p-3.5 bg-amber-50 border border-amber-200 rounded-xl text-sm text-amber-900 space-y-2">
            <p className="font-semibold">
              Des idées similaires existent déjà :
            </p>

            <ul className="list-disc pl-5">
              {similaires.map((s, i) => (
                <li key={i}>{s.titre}</li>
              ))}
            </ul>

            <button
              type="button"
              onClick={() => envoyer(true)}
              className="px-3 py-1.5 text-xs font-semibold text-white bg-amber-600 hover:bg-amber-700 rounded-lg cursor-pointer"
            >
              Publier quand même
            </button>
          </div>
        )}

        {/* Corps du formulaire */}
        <form
          id="create-post-form"
          onSubmit={handleSubmit}
          className="p-6 space-y-5"
        >
          {/* Titre de l'idée avec infobulle (i) au survol */}
          <div>
            <div className="flex items-center gap-1.5 mb-1.5">
              <label
                htmlFor="post-title"
                className="text-sm font-semibold text-slate-900"
              >
                Titre de l&apos;idée <span className="text-red-500">*</span>
              </label>

              {/* Icône (i) + Tooltip au survol */}
              <div className="relative group flex items-center">
                <span
                  tabIndex={0}
                  aria-label="Règles d'écriture"
                  className="w-4 h-4 rounded-full bg-slate-100 hover:bg-[#EEF2FF] text-slate-500 hover:text-[#253e84] border border-slate-300 flex items-center justify-center text-[11px] font-bold cursor-help transition-colors"
                >
                  i
                </span>

                {/* Bulle qui apparaît uniquement quand on passe la souris sur le (i) */}
                <div className="hidden group-hover:block group-focus-within:block absolute left-0 top-full mt-2 w-72 sm:w-80 p-3 bg-slate-800 text-white text-xs rounded-xl shadow-lg z-30 pointer-events-none leading-relaxed">
                  {/* Petite flèche vers le haut pointant sur le (i) */}
                  <div className="absolute left-1.5 bottom-full border-4 border-transparent border-b-slate-800" />
                  <ul className="list-disc pl-4 space-y-1.5">
                    <li>
                      Les caractères spéciaux non autorisés (@, #, $, %, ^,
                      &amp;, *) sont bloqués.
                    </li>
                    <li>
                      Si votre suggestion concerne un cours, veuillez préciser
                      votre année à travers la section public visé.
                    </li>
                    <li>
                      Veuillez rédiger l'intitulé complet des cours concernés, sans abréviations ni fautes d'orthographe.
                    </li>
                  </ul>
                </div>
              </div>
            </div>

            <input
              id="post-title"
              type="text"
              value={title}
              onChange={(e) => {
                const valeur = e.target.value;
                setTitle(valeur);

                if (
                  contientCaracteresInterdits(valeur) ||
                  contientCaracteresInterdits(content)
                ) {
                  setErreur(messageCaractereInterdit);
                } else if (erreur === messageCaractereInterdit || erreur === "Veuillez renseigner un titre pour votre idée.") {
                  setErreur(null);
                }
              }}
              placeholder="Ex: Ajouter des prises électriques dans les salles de TP informatique"
              className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#253e84] focus:border-transparent"
            />
          </div>

          {/* Sélecteurs côte à côte sur PC, empilés sur mobile */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label
                htmlFor="year-select"
                className="block text-sm font-semibold text-slate-900 mb-1.5"
              >
                Public visé
              </label>

              <select
                id="year-select"
                value={targetYear}
                onChange={(e) => {
                  setTargetYear(e.target.value);
                  setSelectedFiliere("Toutes les filières");
                }}
                className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl focus:outline-none focus:ring-2 focus:ring-[#253e84] focus:border-transparent cursor-pointer"
              >
                {blocYear.map((blocy, index) => (
                  <option key={index} value={blocy}>
                    {blocy}
                  </option>
                ))}
              </select>
            </div>

            {optionsFiliere && (
              <div>
                <label
                  htmlFor="filiere-select"
                  className="block text-sm font-semibold text-slate-900 mb-1.5"
                >
                  Filière
                </label>

                <select
                  id="filiere-select"
                  value={selectedFiliere}
                  onChange={(e) => setSelectedFiliere(e.target.value)}
                  className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl focus:outline-none focus:ring-2 focus:ring-[#253e84] focus:border-transparent cursor-pointer"
                >
                  {optionsFiliere.map((fil, index) => (
                    <option key={index} value={fil}>
                      {fil}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className={optionsFiliere ? "sm:col-span-2" : ""}>
              <label
                htmlFor="category-select"
                className="block text-sm font-semibold text-slate-900 mb-1.5"
              >
                Catégorie &amp; Sous-catégorie
              </label>

              <select
                id="category-select"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full px-3.5 py-2.5 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl focus:outline-none focus:ring-2 focus:ring-[#253e84] focus:border-transparent cursor-pointer"
              >
                {categories.map((category, index) => (
                  <option key={index} value={category}>
                    {category}
                  </option>
                ))}
              </select>
            </div>
          </div>

          {/* Contenu détaillé */}
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label
                htmlFor="post-content"
                className="text-sm font-semibold text-slate-900"
              >
                Contenu détaillé de la proposition
              </label>
            </div>

            <div className="relative">
              <textarea
                id="post-content"
                value={content}
                onChange={(e) => {
                  const valeur = e.target.value;
                  setContent(valeur);

                  if (
                    contientCaracteresInterdits(title) ||
                    contientCaracteresInterdits(valeur)
                  ) {
                    setErreur(messageCaractereInterdit);
                  } else if (erreur === messageCaractereInterdit) {
                    setErreur(null);
                  }
                }}
                rows={4}
                maxLength={500}
                placeholder="Décrivez votre proposition en détail..."
                className="w-full px-3.5 py-2.5 pb-8 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-[#253e84] focus:border-transparent resize-y"
              />

              <span className="absolute bottom-2.5 right-3 text-[11px] font-semibold text-[#253e84] bg-[#EEF2FF] px-2 py-0.5 rounded-md pointer-events-none">
                {content.length} / 500 caractères
              </span>
            </div>
          </div>
          {/* Sélection d'une image */}
          <div>
            <label className="block text-sm font-semibold text-slate-900 mb-1.5">
              Ajouter une image (facultatif)
            </label>

            <input
              ref={inputImageRef}
              type="file"
              accept=".png,.jpg,.jpeg,.webp,image/png,image/jpeg,image/webp"
              onChange={(e) => {
                const fichier = e.target.files?.[0] || null;
                if (!fichier) {
                  setImage(null);
                  setApercuImage(null);
                  return;
                }

                // Vérification stricte du format (extension ET type MIME)
                if (!estImageValide(fichier)) {
                  setImage(null);
                  setApercuImage(null);
                  e.target.value = "";
                  setErreur(messageFormatImageInvalide);
                  return;
                }

                if (erreur === messageFormatImageInvalide) {
                  setErreur(null);
                }

                setImage(fichier);
                setApercuImage(URL.createObjectURL(fichier));
              }}
              className="hidden"
            />

            {!apercuImage ? (
              /* Case grise cliquable tant qu'aucune image n'est sélectionnée */
              <div
                onClick={() => inputImageRef.current?.click()}
                className="w-full p-5 bg-[#F8FAFC] hover:bg-[#EEF2FF]/50 border-2 border-dashed border-slate-300 hover:border-[#253e84] rounded-xl flex flex-col items-center justify-center text-center cursor-pointer transition-colors group"
              >
                <div className="w-10 h-10 rounded-full bg-white border border-slate-200 text-slate-500 group-hover:text-[#253e84] group-hover:border-[#253e84]/30 flex items-center justify-center mb-2 transition-colors">
                  <svg
                    className="w-5 h-5"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth={2}
                    viewBox="0 0 24 24"
                  >
                    <path
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z"
                    />
                  </svg>
                </div>

                <p className="text-sm font-semibold text-slate-700 group-hover:text-[#253e84]">
                  Cliquez pour choisir une image
                </p>
                <p className="text-xs text-slate-500 mt-0.5">
                  PNG, JPG ou WEBP
                </p>
              </div>
            ) : (
              /* Carte grise avec un grand aperçu centré sans le nom du fichier */
              <div className="p-3.5 bg-[#F8FAFC] border border-slate-200 rounded-xl space-y-3">
                <div className="w-full bg-white rounded-lg border border-slate-200/80 overflow-hidden flex items-center justify-center">
                  <img
                    src={apercuImage}
                    alt="Aperçu de l'image"
                    className="w-full max-h-64 object-contain"
                  />
                </div>

                <div className="flex items-center justify-end gap-2">
                  <button
                    type="button"
                    onClick={() => inputImageRef.current?.click()}
                    className="px-3 py-1.5 text-xs font-semibold text-[#253e84] bg-white hover:bg-[#EEF2FF] border border-slate-200 rounded-lg cursor-pointer transition-colors"
                  >
                    Changer d&apos;image
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      setImage(null);
                      setApercuImage(null);
                      if (inputImageRef.current) {
                        inputImageRef.current.value = "";
                      }
                    }}
                    className="px-3 py-1.5 text-xs font-semibold text-red-600 bg-white hover:bg-red-50 border border-red-200 rounded-lg cursor-pointer transition-colors"
                  >
                    Retirer
                  </button>
                </div>
              </div>
            )}
          </div>
          {erreur === messageFormatImageInvalide && (
            <p className="mt-2 text-xs font-medium text-red-600">
              {messageFormatImageInvalide}
            </p>
          )}
          {/* Encadré rappel de confidentialité */}
          <div className="flex items-start sm:items-center gap-3 p-3.5 bg-[#F8FAFC] border border-slate-200/80 rounded-xl text-xs text-slate-600 leading-relaxed">
            <div className="w-7 h-7 rounded-lg bg-white border border-slate-200 flex items-center justify-center text-[#253e84] shrink-0 mt-0.5 sm:mt-0">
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
                  d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z"
                />
              </svg>
            </div>

            <p>
              Rappel de confidentialité : Votre publication sera enregistrée
              sous votre pseudo anonyme{" "}
              <span className="inline-block bg-white border border-slate-200 text-[#253e84] font-bold px-2 py-0.5 rounded-md mx-0.5">
                {username}
              </span>
              .
            </p>
          </div>
        </form>

        {/* Pied de la modale avec boutons */}
        <div className="px-6 py-4 bg-[#F8FAFC] border-t border-slate-200/80 flex items-center justify-end gap-3">
          <button
            type="button"
            onClick={onClose}
            disabled={enCours}
            className="px-4 py-2.5 text-sm font-semibold text-slate-700 bg-white hover:bg-slate-50 border border-[#d5d7d8] rounded-xl transition-colors cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
          >
            Annuler
          </button>

          <button
            type="submit"
            form="create-post-form"
            disabled={enCours}
            className="px-5 py-2.5 text-sm font-semibold text-white bg-[#253e84] hover:bg-[#1d3169] rounded-xl transition-colors flex items-center gap-2 cursor-pointer disabled:bg-slate-400 disabled:cursor-not-allowed"
          >
            {enCours ? (
              <>
                <span className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                Analyse en cours...
              </>
            ) : (
              <>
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
                    d="M12 19l9 2-9-18-9 18 9-2zm0 0v-8"
                  />
                </svg>
                Soumettre l&apos;idée
              </>
            )}
          </button>
        </div>
      </div >
    </div >
  );
}
