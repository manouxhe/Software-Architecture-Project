import express from "express";
import { analyserIdee } from "./Filter_LLM.js";
import { ProfanityChecker } from "profanity-checker-fr";

const app = express();
app.use(express.json());

app.post("/analyse", async (req, res) => {
  const texte = req.body?.texte;

  if (typeof texte !== "string" || texte.trim() === "") {
    res.status(400).json({ erreur: "Le champ 'texte' est requis" });
    return;
  }

  // Vérification anti-insultes
  if (ProfanityChecker.hasBadWords(texte)) {
    res.status(400).json({
      erreur: "Le texte contient des termes inappropriés.",
    });
    return;
  }

  // Si le texte est accepté, on appelle le LLM
  const resultat = await analyserIdee(texte);
  res.json(resultat);
});

const PORT = 3001;
app.listen(PORT, () =>
  console.log(`Filtre LLM à l'écoute sur le port ${PORT}`),
);
