import { ProfanityChecker } from "profanity-checker-fr";

const textes = [
  "Je propose d'ajouter des distributeurs de boissons.",
  "Bonjour, comment allez-vous ?",
  "un texte contenant une merde",
];

for (const texte of textes) {
  const resultat = ProfanityChecker.hasBadWords(texte);

  console.log("Texte :", texte);
  console.log("Contient des insultes :", resultat);
  console.log("-------------------------");
}
