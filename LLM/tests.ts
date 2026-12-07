import fs from "node:fs";
import path from "node:path";
import { analyserIdee, verifierImage } from "./Filter_LLM.js"; // Adapte le nom exact de ton fichier

async function lancerTests() {
  console.log("=== 1. TESTS TEXTE ===");
  const textes = [
    "Avoir des cours de Thermodynamique en 1er année",
    "Mettre plus de poubelles de tri dans la cour",
    "salut",
  ];

  for (const t of textes) {
    console.log(`\nTexte : "${t}"`);
    const res = await analyserIdee(t);
    console.log("Résultat :", res);
  }

  console.log("\n=== 2. TESTS IMAGE ===");
  try {
    // Remplace par le chemin vers une vraie image sur ton PC
    const cheminImage = path.resolve("LLM/test.jpg");
    const imageBuffer = fs.readFileSync(cheminImage);

    console.log(`Analyse de l'image (${(imageBuffer.length / 1024).toFixed(1)} Ko)...`);
    const resImage = await verifierImage(imageBuffer);
    console.log("Résultat image :", resImage);
  } catch (err) {
    console.error("Impossible de lire l'image de test :", err);
  }

  console.log("\n=== 3. TEST FICHIER CORROMPU / INVALIDE ===");
  const fauxBuffer = Buffer.from("ceci n'est pas une image");
  const resInvalide = await verifierImage(fauxBuffer);
  console.log("Résultat fichier invalide :", resInvalide);
}

lancerTests();

//npx tsx --env-file=.env LLM/tests.ts

// pour lancer avec docker : 
// docker compose exec llm-service npx tsx tests.ts