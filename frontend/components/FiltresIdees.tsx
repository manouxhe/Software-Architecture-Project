"use client";

import { CATEGORIES, ANNEES } from "@/lib/constantes";

export type Filtres = {
  categorie: string; // "" = toutes
  annee: string; // "" = toutes
  tri: "score" | "recent";
};

interface FiltresIdeesProps {
  filtres: Filtres;
  onChange: (filtres: Filtres) => void;
}

const selectClass =
  "px-3 py-2 text-sm text-slate-900 bg-white border border-[#d5d7d8] rounded-xl focus:outline-none focus:ring-2 focus:ring-[#253e84] cursor-pointer";

export default function FiltresIdees({ filtres, onChange }: FiltresIdeesProps) {
  const filtresActifs = filtres.categorie !== "" || filtres.annee !== "";

  return (
    <div className="flex flex-wrap items-center gap-3">
      <select
        aria-label="Filtrer par catégorie"
        value={filtres.categorie}
        onChange={(e) => onChange({ ...filtres, categorie: e.target.value })}
        className={selectClass}
      >
        <option value="">Toutes les catégories</option>
        {CATEGORIES.map((c) => (
          <option key={c} value={c}>
            {c}
          </option>
        ))}
      </select>

      <select
        aria-label="Filtrer par année"
        value={filtres.annee}
        onChange={(e) => onChange({ ...filtres, annee: e.target.value })}
        className={selectClass}
      >
        <option value="">Toutes les années</option>
        {ANNEES.map((a) => (
          <option key={a} value={a}>
            {a}
          </option>
        ))}
      </select>

      <select
        aria-label="Trier les idées"
        value={filtres.tri}
        onChange={(e) => onChange({ ...filtres, tri: e.target.value as Filtres["tri"] })}
        className={selectClass}
      >
        <option value="score">Les mieux votées</option>
        <option value="recent">Les plus récentes</option>
      </select>

      {filtresActifs && (
        <button
          type="button"
          onClick={() => onChange({ ...filtres, categorie: "", annee: "" })}
          className="text-sm font-semibold text-[#253e84] hover:underline cursor-pointer"
        >
          Réinitialiser
        </button>
      )}
    </div>
  );
}
