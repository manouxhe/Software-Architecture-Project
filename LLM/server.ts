import express from "express";
import multer from "multer";
import { analyserIdee, verifierImage } from "./Filter_LLM.js";
import { ProfanityChecker, ProfanityConfig } from "profanity-checker-fr";

// Exceptions aux faux positifs de la liste d'origine (français de Belgique/France).
ProfanityConfig.addWhiteList(["gourde", "gourdes"]);

const app = express();
const upload = multer({ storage: multer.memoryStorage() }); // Garde l'image
app.use(express.json());

// Route 1 : Page création d'idée 
app.post("/analyse", async (req, res) => {
  const texte = req.body?.texte?.trim();
  if (!texte) {
    res.status(400).json({ est_une_idee: false, raison: "Texte manquant." });
    return;
  }

  // Vérification anti-insultes
  if (ProfanityChecker.hasBadWords(texte)) {
    res.status(400).json({
      erreur: "Le texte contient des termes inappropriés.",
    });
    return;
  }

  const resultat = await analyserIdee(texte);
  console.log("[Verdict Texte] :", resultat);
  res.json(resultat);
});

// Route 2 : Image
app.post("/analyse-image", upload.single("image"), async (req, res) => {
  if (!req.file?.buffer) {
    res.status(400).json({ est_decente: false, raison: "Aucune image fournie." });
    return;
  }

  const resultatImage = await verifierImage(req.file.buffer);
  console.log("[Verdict Image] :", resultatImage);
  res.json(resultatImage);
});


const PORT = 3001;
app.listen(PORT, "0.0.0.0", () =>
  console.log(`Filtre LLM à l'écoute sur le port ${PORT}`),
);
