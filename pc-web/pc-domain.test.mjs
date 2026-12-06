import test from "node:test";
import assert from "node:assert/strict";
import {
  ALL_TABS,
  SELLER_TABS,
  DEFAULT_CUSTOMERS,
  isClientComptoir,
  isPlinthe8x45,
  TileCalculatorMath,
  computeSaleCommitPlan,
  computeDeleteInvoicePlan,
} from "./js/pos-domain.js";
import { mergeLanSyncState } from "./js/lan-sync.js";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import {
  DEFAULT_INVOICE_TEMPLATE,
  INVOICE_TEMPLATE_PRESETS,
  SAMPLE_PREVIEW_INVOICE,
  normalizeInvoiceTemplate,
  renderCustomInvoiceSheetHtml,
  buildCustomPrintableDocumentHtml,
} from "./js/invoice-template.js";

const __dirname = path.dirname(fileURLToPath(import.meta.url));

test("Principal 4 clients & Zero Stock tab configured on PC Web", () => {
  assert.ok(ALL_TABS.includes("zero_stock"));
  assert.ok(SELLER_TABS.includes("zero_stock"));
  assert.ok(DEFAULT_CUSTOMERS.some((c) => c.nom === "Showroom Ihab" && c.isFavorite));
  assert.ok(DEFAULT_CUSTOMERS.some((c) => c.nom === "Showroom Zohir" && c.isFavorite));
  assert.ok(DEFAULT_CUSTOMERS.some((c) => c.nom.includes("REV") && c.isFavorite));
});

test("Plinthe 8/45 and 9/45 sold by carton, SITC 15/60 = 1m2/crt", () => {
  assert.equal(isPlinthe8x45("8/45"), true);
  assert.equal(isPlinthe8x45("9/45"), true);
  assert.equal(isPlinthe8x45("8/60"), false);
  const sitc = TileCalculatorMath.calculateCartItemTotals(5, 0, 1.0, 11, 1900, 0);
  assert.equal(sitc.m2Total, 5);
  assert.equal(sitc.sousTotal, 9500);
});

test("Client Comptoir credit shows on own invoice, never links customer or carries over balance", () => {
  assert.equal(isClientComptoir("Client Comptoir"), true);
  assert.equal(isClientComptoir("Showroom Ihab", "c_showroom_ihab"), false);

  const products = [
    { id: "p1", name: "Arbero Bleu", dimension: "60/60", usine: "BCRAM", m2Carton: 1.44, pcs: 4, prix: 1500, stock: 1 },
  ];
  const cart = [
    {
      id: "ci1",
      productId: "p1",
      name: "Arbero Bleu",
      dimension: "60/60",
      usine: "BCRAM",
      cartons: 3,
      pieces: 0,
      m2Carton: 1.44,
      pcs: 4,
      m2Total: 4.32,
      prixUnitaire: 1500,
      prixPiece: 0,
      sousTotal: 6480,
      isSoldByPiece: false,
    },
  ];

  // Sale 1: Client Comptoir pays only 4000 DA -> 2480 DA credit shown on invoice, NO customer created/updated
  const plan1 = computeSaleCommitPlan({
    cart,
    freeLines: [],
    products,
    customers: DEFAULT_CUSTOMERS,
    client: { id: null, nom: "Client Comptoir", tel: "" },
    remise: 0,
    montantPaye: 4000,
    modePaiement: "Espèces",
    notes: "",
    sellerName: "Kader",
    magasin: "Depot",
    editingInvoice: null,
  });
  assert.equal(plan1.invoice.resteAPayer, 2480);
  assert.equal(plan1.invoice.statut, "Partiel");
  assert.equal(plan1.createdCustomer, null);
  assert.equal(plan1.updatedCustomer, null);

  // Sale 2: Registered client Showroom Ihab DOES accumulate running debt
  const plan2 = computeSaleCommitPlan({
    cart,
    freeLines: [],
    products,
    customers: DEFAULT_CUSTOMERS,
    client: { id: "c_showroom_ihab", nom: "Showroom Ihab", tel: "" },
    remise: 0,
    montantPaye: 2000,
    modePaiement: "Espèces",
    notes: "",
    sellerName: "Kader",
    magasin: "Depot",
    editingInvoice: null,
  });
  assert.equal(plan2.updatedCustomer?.id, "c_showroom_ihab");
  assert.equal(plan2.updatedCustomer?.dette, 4480);

  // Modifying a previously Paid invoice to Credit updates statut and resteAPayer properly
  const paidInv = {
    ...plan2.invoice,
    montantPaye: 6480,
    resteAPayer: 0,
    statut: "Payé",
  };
  const editToCredit = computeSaleCommitPlan({
    cart,
    freeLines: [],
    products,
    customers: DEFAULT_CUSTOMERS,
    client: { id: "c_showroom_ihab", nom: "Showroom Ihab", tel: "" },
    remise: 0,
    montantPaye: 0,
    modePaiement: "À Terme",
    notes: "",
    sellerName: "Kader",
    magasin: "Depot",
    editingInvoice: paidInv,
  });
  assert.equal(editToCredit.invoice.statut, "Crédit");
  assert.equal(editToCredit.invoice.resteAPayer, 6480);

  // Deleting invoice restores stock and reverses debt for registered client
  const delPlan = computeDeleteInvoicePlan({
    invoice: plan2.invoice,
    customers: [plan2.updatedCustomer],
  });
  assert.equal(delPlan.updatedCustomer?.dette, 0);
});

test("LAN sync merges zeroStockProductIds, prevents duplicate products, and clamps stock >= 0", () => {
  const local = {
    products: [{ id: "p1", name: "Arbero", dimension: "60/60", usine: "BCRAM", stock: 2 }],
    invoices: [],
    customers: [],
    suppliers: [],
    supplierMovements: [],
    caisseMovements: [],
    zeroStockProductIds: ["p1"],
  };
  const remote = {
    products: [
      { id: "p1", name: "Arbero", dimension: "60/60", usine: "BCRAM", stock: 0 },
      { id: "p2", name: "Nova Blanc", dimension: "45/45", usine: "NOVA", stock: 10 },
    ],
    invoices: [],
    customers: [],
    suppliers: [],
    supplierMovements: [],
    caisseMovements: [],
    zeroStockProductIds: ["p2"],
  };
  const merged = mergeLanSyncState(local, remote);
  assert.equal(merged.products.length, 2);
  assert.ok(merged.zeroStockProductIds.includes("p1"));
  assert.ok(merged.zeroStockProductIds.includes("p2"));
  assert.ok(merged.products.every((p) => p.stock >= 0));
});

test("Custom Invoice Template Engine normalizes presets, transforms, rotations, and notes", () => {
  const clamped = normalizeInvoiceTemplate({
    paperSize: "A5",
    orientation: "landscape",
    logoOffsetX: 999,
    logoRotation: -999,
    numberRotation: 45,
    accentColor: "not-a-color",
  });
  assert.equal(clamped.paperSize, "A5");
  assert.equal(clamped.orientation, "landscape");
  assert.equal(clamped.logoOffsetX, 180);
  assert.equal(clamped.logoRotation, -180);
  assert.equal(clamped.numberRotation, 45);
  assert.equal(clamped.accentColor, "#111827");

  for (const preset of Object.values(INVOICE_TEMPLATE_PRESETS)) {
    const norm = normalizeInvoiceTemplate({ ...DEFAULT_INVOICE_TEMPLATE, ...preset.patch });
    assert.ok(["A4", "A5"].includes(norm.paperSize));
    assert.ok(["portrait", "landscape"].includes(norm.orientation));
  }

  const customTpl = normalizeInvoiceTemplate({
    ...DEFAULT_INVOICE_TEMPLATE,
    paperSize: "A5",
    orientation: "landscape",
    logoPlacement: "right",
    logoSizePx: 88,
    logoOffsetX: 12,
    logoOffsetY: -6,
    logoRotation: 15,
    numberPlacement: "top-left",
    numberLabel: "BON DE LIVRAISON",
    numberPrefix: "N° ",
    numberStyle: "badge",
    numberRotation: -10,
    footerNote: "Marchandise ni reprise ni échangée.",
    watermarkText: "ORIGINAL",
    colShowM2Carton: false,
  });

  const interactiveHtml = renderCustomInvoiceSheetHtml({
    invoice: SAMPLE_PREVIEW_INVOICE,
    storeInfo: { nom: "CASACERAM", tel: "0676754124" },
    template: customTpl,
    prePrintNote: "Livraison urgente avant 17h <test>",
    interactive: true,
    selectedBlock: "logo",
  });
  assert.ok(interactiveHtml.includes('data-tpl-block="logo"'));
  assert.ok(interactiveHtml.includes("tpl-selected"));
  assert.ok(interactiveHtml.includes("translate(12mm, -6mm) rotate(15deg)"));
  assert.ok(interactiveHtml.includes("rotate(-10deg)"));
  assert.ok(interactiveHtml.includes("BON DE LIVRAISON N° CRM-261201-001"));
  assert.ok(interactiveHtml.includes("Marchandise ni reprise ni échangée."));
  assert.ok(interactiveHtml.includes("Livraison urgente avant 17h &lt;test&gt;"));
  assert.ok(interactiveHtml.includes("ORIGINAL"));
  assert.ok(!interactiveHtml.includes("m²/crt"));

  const printableDoc = buildCustomPrintableDocumentHtml({
    invoice: SAMPLE_PREVIEW_INVOICE,
    storeInfo: { nom: "CASACERAM" },
    template: customTpl,
    printMode: "bon_depot",
    prePrintNote: "Remettre au chauffeur",
    autoPrint: false,
  });
  assert.ok(printableDoc.includes("@page { size: A5 landscape; margin: 0; }"));
  assert.ok(printableDoc.includes("BON DÉPÔT"));
  assert.ok(printableDoc.includes("Remettre au chauffeur"));
  assert.ok(!printableDoc.includes("window.print();},180"));
});

test("PC Web & Electron Desktop offline-first and keyboard-focus safety invariants", () => {
  const indexHtml = fs.readFileSync(path.join(__dirname, "index.html"), "utf8");
  const appJs = fs.readFileSync(path.join(__dirname, "js", "app.js"), "utf8");
  const mainJs = fs.readFileSync(path.join(__dirname, "..", "pc-desktop", "main.js"), "utf8");

  // No external CDN dependencies that can freeze/black-screen offline startup
  assert.ok(!indexHtml.includes("fonts.googleapis.com"), "index.html must not load Google Fonts CDN");
  assert.ok(!indexHtml.includes("gstatic.com"), "index.html must not reference gstatic.com");
  assert.ok(!appJs.includes('from "./firebase-sync.js"'), "app.js must not statically import online firebase-sync.js");
  assert.ok(!appJs.includes("gstatic.com"), "app.js must not reference gstatic.com");
  assert.ok(!appJs.includes("api.qrserver.com"), "app.js must not depend on external qrserver API");

  // No native confirm() calls that break Windows Electron keyboard input focus
  const strippedComments = appJs.replace(/\/\*[\s\S]*?\*\//g, "").replace(/\/\/.*$/gm, "");
  assert.ok(!/\b(?:window\.)?confirm\s*\(/.test(strippedComments), "app.js must use custom showConfirmDialog instead of native confirm()");

  // Electron desktop main.js exposes native PDF/Print, Edit menu, and both LAN gateway fields
  assert.ok(mainJs.includes("desktop:saveHtmlPdf"));
  assert.ok(mainJs.includes("desktop:printHtml"));
  assert.ok(mainJs.includes("desktop:saveInvoiceTemplate"));
  assert.ok(mainJs.includes("Édition"));
  assert.ok(mainJs.includes("gateways") && mainJs.includes("gatewayCandidates:"));
});

test("PC app.js parses as valid ES module and boots cleanly into #app-root", async () => {
  const elements = new Map();
  const makeEl = (id) => ({
    id,
    innerHTML: "",
    textContent: "",
    value: "",
    checked: false,
    style: {},
    dataset: {},
    className: "",
    classList: { add() {}, remove() {}, toggle() {}, contains() { return false; } },
    addEventListener() {},
    removeEventListener() {},
    querySelector() { return null; },
    querySelectorAll() { return []; },
    closest() { return null; },
    appendChild() {},
    remove() {},
    focus() {},
    blur() {},
    setAttribute() {},
    getAttribute() { return null; },
    getBoundingClientRect() { return { left: 0, top: 0, width: 100, height: 40 }; },
  });
  for (const id of ["app-root", "modal-root", "drawer-root", "toast-root", "confirm-root", "boot-loading-splash", "boot-error-box"]) {
    elements.set(id, makeEl(id));
  }
  let splashHidden = false;
  const store = new Map();
  const prevWindow = globalThis.window;
  const prevDocument = globalThis.document;
  const prevLocalStorage = globalThis.localStorage;
  const prevSessionStorage = globalThis.sessionStorage;
  const prevFetch = globalThis.fetch;

  globalThis.window = {
    location: { origin: "http://127.0.0.1:8173", href: "http://127.0.0.1:8173/", protocol: "http:", hostname: "127.0.0.1", search: "", hash: "" },
    addEventListener() {},
    removeEventListener() {},
    __casaceramHideSplash() { splashHidden = true; },
    matchMedia() { return { matches: false, addEventListener() {} }; },
    requestAnimationFrame(fn) { return setTimeout(fn, 0); },
    cancelAnimationFrame(id) { clearTimeout(id); },
    innerWidth: 1360,
    innerHeight: 860,
    scrollTo() {},
    open() { return null; },
    print() {},
    casaceramDesktop: {
      isDesktop: true,
      getInfo: async () => ({ appVersion: "2.0.0", dataDir: "C:/Casaceram", backupDir: "C:/Casaceram/backups" }),
      loadDatabase: async () => null,
      saveDatabase: async () => ({ ok: true }),
      loadInvoiceTemplate: async () => null,
    },
  };
  globalThis.document = {
    readyState: "complete",
    body: makeEl("body"),
    documentElement: makeEl("html"),
    head: makeEl("head"),
    activeElement: null,
    getElementById(id) { return elements.get(id) || null; },
    querySelector(sel) { return sel.startsWith("#") ? elements.get(sel.slice(1)) || null : null; },
    querySelectorAll() { return []; },
    createElement(tag) { return makeEl(tag); },
    addEventListener() {},
    removeEventListener() {},
  };
  globalThis.localStorage = {
    getItem(k) { return store.has(k) ? store.get(k) : null; },
    setItem(k, v) { store.set(k, String(v)); },
    removeItem(k) { store.delete(k); },
    clear() { store.clear(); },
  };
  globalThis.sessionStorage = globalThis.localStorage;
  globalThis.fetch = async () => ({ ok: false, status: 404, json: async () => ({}), text: async () => "" });

  try {
    await import("./js/app.js");
    await new Promise((r) => setTimeout(r, 120));
    assert.equal(splashHidden, true, "Boot splash must be hidden after render()");
    const renderedHtml = elements.get("app-root").innerHTML;
    assert.ok(renderedHtml.toUpperCase().includes("CASACERAM"), "#app-root must render Casaceram 1.1 UI");
    assert.ok(renderedHtml.includes("1.1"), "#app-root must display Casaceram 1.1 version");
  } finally {
    globalThis.window = prevWindow;
    globalThis.document = prevDocument;
    globalThis.localStorage = prevLocalStorage;
    globalThis.sessionStorage = prevSessionStorage;
    globalThis.fetch = prevFetch;
  }
});

test("Casaceram 1.1 catalog seed, strict designation order, conditional plinthe/motif, and dynamic duo-tones", async () => {
  const { CATALOG_SEED_V11 } = await import("./js/catalog-seed-v11.js");
  const {
    isMotifEligibleDimension,
    resolveAllowedPlintheDimsForDimension,
    resolveDuoToneDefaultsForColor,
    formatProductDesignationStrict,
    buildGuidedFreeDesignation,
  } = await import("./js/pos-domain.js");

  assert.equal(CATALOG_SEED_V11.length, 442, "Consolidated archive catalog must have 442 clean products");
  const duoCount = CATALOG_SEED_V11.filter((p) => p.hasDuoTone).length;
  assert.ok(duoCount >= 40, `Expected >=40 consolidated duo-tone models, got ${duoCount}`);

  // Strict designation order: Dimension Usine Nom Couleur Finition [CC]
  const d1 = formatProductDesignationStrict({
    dimension: "60/60",
    usine: "CERAM",
    name: "CC LUNA",
    colorName: "Beige",
    finition: "Brillant",
  });
  assert.equal(d1, "60/60 CERAM LUNA Beige Brillant CC");

  const d2 = buildGuidedFreeDesignation({
    dimension: "30×60",
    usine: "NCM",
    modelName: "STATUARIO",
    colorName: "Blanc",
    finitions: ["Mat", "Rectifié"],
  });
  assert.equal(d2, "30/60 NCM STATUARIO Blanc Mat Rectifié");

  // Conditional Plinthe creation
  assert.deepEqual(resolveAllowedPlintheDimsForDimension("60/60"), ["8/60"]);
  assert.deepEqual(resolveAllowedPlintheDimsForDimension("45/45"), ["8/45", "9/45"]);
  assert.deepEqual(resolveAllowedPlintheDimsForDimension("30/60"), []);
  assert.deepEqual(resolveAllowedPlintheDimsForDimension("120/60"), []);

  // Conditional Motif creation
  for (const okDim of ["45/90", "30/60", "25/60", "25/70", "30/90", "25/75"]) {
    assert.equal(isMotifEligibleDimension(okDim), true, `${okDim} must allow motifs`);
  }
  for (const noDim of ["60/60", "45/45", "33/33", "120/60", "30/65"]) {
    assert.equal(isMotifEligibleDimension(noDim), false, `${noDim} must NOT allow motifs`);
  }

  // Dynamic Duo-Tone colors (not hardcoded Beige)
  const grisDuo = resolveDuoToneDefaultsForColor("Gris");
  assert.equal(grisDuo.tone1Name, "Gris Clair");
  assert.equal(grisDuo.tone2Name, "Gris Foncé");
  const bleuDuo = resolveDuoToneDefaultsForColor("Bleu");
  assert.equal(bleuDuo.tone1Name, "Bleu Clair");
  assert.equal(bleuDuo.tone2Name, "Bleu Foncé");
});

test("Windows NSIS packaging disables differentialPackage blockmap tail & builds multi-size ICO", () => {
  const pkgPath = new URL("../pc-desktop/package.json", import.meta.url);
  const pkg = JSON.parse(fs.readFileSync(pkgPath, "utf8"));
  assert.equal(pkg.build.nsis.differentialPackage, false, "NSIS must disable differentialPackage to prevent CRC tail mismatches");
  assert.equal(pkg.build.compression, "normal", "Compression must be normal for reliable Windows extraction");
  assert.equal(pkg.build.nsis.artifactName, "Casaceram-1.1-Setup.exe");

  const icoPath = new URL("../pc-desktop/assets/icon.ico", import.meta.url);
  assert.ok(fs.existsSync(icoPath), "pc-desktop/assets/icon.ico must exist after prepare-ui");
  const ico = fs.readFileSync(icoPath);
  assert.equal(ico.readUInt16LE(0), 0, "ICO reserved header must be 0");
  assert.equal(ico.readUInt16LE(2), 1, "ICO type must be 1");
  const count = ico.readUInt16LE(4);
  assert.equal(count, 5, "ICO must include 5 frames (16, 32, 48, 64 DIB + 256 PNG)");
  const expectedSizes = [16, 32, 48, 64, 0];
  for (let i = 0; i < count; i++) {
    const off = 6 + i * 16;
    assert.equal(ico[off], expectedSizes[i], `ICO frame ${i} width mismatch`);
    const frameBytes = ico.readUInt32LE(off + 8);
    const frameOffset = ico.readUInt32LE(off + 12);
    assert.ok(frameBytes > 0 && frameOffset + frameBytes <= ico.length, `ICO frame ${i} out of bounds`);
  }
});
