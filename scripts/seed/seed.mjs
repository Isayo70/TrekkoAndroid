import { readFileSync } from "node:fs";
import { resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import { initializeApp, cert, applicationDefault } from "firebase-admin/app";
import { getFirestore, FieldValue } from "firebase-admin/firestore";

const __dirname = dirname(fileURLToPath(import.meta.url));
const dataPath = resolve(__dirname, "seed_data.json");
const seedData = JSON.parse(readFileSync(dataPath, "utf-8"));

function initFirebase() {
  const keyPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
  if (keyPath) {
    const serviceAccount = JSON.parse(readFileSync(resolve(keyPath), "utf-8"));
    initializeApp({ credential: cert(serviceAccount) });
  } else {
    initializeApp({ credential: applicationDefault() });
  }
}

async function seedCollection(db, collectionName, items, includeTimestamps = false) {
  const batch = db.batch();
  for (const item of items) {
    const { id, ...fields } = item;
    const ref = db.collection(collectionName).doc(id);
    const payload = includeTimestamps
      ? {
          ...fields,
          creadoEn: FieldValue.serverTimestamp(),
          actualizadoEn: FieldValue.serverTimestamp(),
        }
      : fields;
    batch.set(ref, payload, { merge: true });
  }
  await batch.commit();
  console.log(`[OK] ${collectionName}:${items.length} documentos sincronizados.`);
}

async function main() {
  initFirebase();
  const db = getFirestore();

  await seedCollection(db, "municipalities", seedData.municipalities, false);
  await seedCollection(db, "categories", seedData.categories, false);
  await seedCollection(db, "pois", seedData.pois, true);
  await seedCollection(db, "routes", seedData.routes, true);

  console.log("Seed idempotente de Trekko completado.");
}

main().catch((err) => {
  console.error("Error ejecutando seed:", err);
  process.exit(1);
});