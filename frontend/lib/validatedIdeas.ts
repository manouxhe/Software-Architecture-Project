export type IdeeValidee = {
  id: number;
  titre: string;
  description: string;
  cheminImage?: string | null;
  imageUrl?: string | null;
  dateDebut?: string | null;
  dateFin?: string | null;
  statut: "EN_ATTENTE" | "VALIDEE" | string;
  scoreFinal?: number | null;
  lieu?: string | null;
  dateValidation?: string | null;
};

export function formaterDate(dateIso: string): string {
  const date = new Date(dateIso);
  if (Number.isNaN(date.getTime())) return dateIso;

  return date.toLocaleString("fr-BE", {
    day: "2-digit",
    month: "long",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

/**
 * Retourne :
 * - "Du ... au ..." si début ET fin
 * - "Le ..." si uniquement début
 * - null si aucune date
 */
export function formaterPlageDates(
  dateDebut?: string | null,
  dateFin?: string | null
): string | null {
  if (dateDebut && dateFin) {
    return `Du ${formaterDate(dateDebut)} au ${formaterDate(dateFin)}`;
  }
  if (dateDebut) {
    return `Le ${formaterDate(dateDebut)}`;
  }
  return null;
}