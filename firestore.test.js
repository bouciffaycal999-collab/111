const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_depot_1";
const BOB_UID = "bob_other_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any POS collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("products").doc("p_1").set({
      name: "Luna",
      dimension: "30/60",
      m2Carton: 1.44,
      pcs: 8,
      prix: 1450,
      stock: 50,
      pricingUnit: "carton",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("suppliers").get());
});

test("Owner can create, update stock, edit duo-tone, and delete products; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const prodRef = alice.collection("users").doc(ALICE_UID).collection("products").doc("p_luna_1");
  await assertSucceeds(
    prodRef.set({
      name: "LUNA BEIGE",
      usine: "BATI",
      dimension: "45/45",
      m2Carton: 1.42,
      pcs: 7,
      prix: 1350,
      prixAchat: 1100,
      prixPiece: 150,
      stock: 40,
      color: "#E2D4C0",
      colorName: "Beige",
      finition: "Mat, Rectifié",
      pricingUnit: "carton",
      unitsPerPalette: 48,
      hasDuoTone: true,
      tone1Name: "Beige Foncé",
      tone1Hex: "#B89B72",
      tone2Name: "Beige Clair",
      tone2Hex: "#F0E6D6",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial stock update preserves createdAt
  await assertSucceeds(
    prodRef.update({
      stock: 34,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    prodRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid pricingUnit
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p_bad").set({
      name: "Bad",
      dimension: "60/60",
      m2Carton: 1.44,
      pcs: 4,
      prix: 1200,
      stock: 5,
      pricingUnit: "palette",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").doc("p_luna_1").delete());

  // Owner delete succeeds
  await assertSucceeds(prodRef.delete());
});

test("Owner can CRUD customers (with favorite), suppliers, invoices, caisse, and factory_packaging", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("customers").doc("c_ihab").set({
      nom: "Magasin Ihab",
      tel: "0550112233",
      adresse: "Alger",
      dette: 0,
      totalAchats: 120000,
      tier: "Revendeur",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("suppliers").doc("s_bati").set({
      nom: "BATI Ceram",
      contact: "Karim",
      tel: "0661001122",
      adresse: "Sétif",
      usineRepresentee: "BATI",
      soldeDette: 250000,
      totalAchats: 900000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_1").set({
      reference: "FAC-2026-001",
      date: "2026-11-29T12:00:00Z",
      vendeur: "Kader",
      magasin: "Dépôt",
      client: { id: "c_ihab", nom: "Magasin Ihab", tel: "0550112233", adresse: "Alger" },
      articles: [{ id: "ci_1", productId: "p_1", name: "LUNA", cartons: 14, m2Total: 19.88, sousTotal: 26838 }],
      lignesLibres: [],
      totalBrut: 26838,
      remise: 0,
      totalNet: 26838,
      montantPaye: 26838,
      resteAPayer: 0,
      modePaiement: "Espèces",
      statut: "Payée",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("caisse_movements").doc("cm_1").set({
      date: "2026-11-29T12:00:00Z",
      type: "entree",
      motif: "Vente FAC-2026-001",
      montant: 26838,
      auteur: "Kader",
      referenceFacture: "FAC-2026-001",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("factory_packaging").doc("bati_45x45").set({
      ruleKey: "bati|45/45",
      usine: "BATI",
      dimension: "45/45",
      m2Carton: 1.42,
      pcsPerCarton: 7,
      unitsPerPalette: 48,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List queries succeed for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("suppliers").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("invoices").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("factory_packaging").get());

  // Delete customer & supplier succeed for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("customers").doc("c_ihab").delete());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("suppliers").doc("s_bati").delete());
});
