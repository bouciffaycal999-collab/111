import {
  FIREBASE_PROJECT_ID,
  FIRESTORE_DATABASE_ID,
  SITES,
  ALL_TABS,
  FINISH_OPTIONS,
  POS_COLOR_OPTIONS,
  PLINTHE_DIMENSIONS,
  FRISE_DIMENSIONS,
  COURDON_MODELS,
  MOTIF_KINDS,
  MOTIF_ELIGIBLE_DIMENSIONS,
  isMotifEligibleDimension,
  resolveAllowedPlintheDimsForDimension,
  resolveDuoToneDefaultsForColor,
  formatProductDesignationStrict,
  FACTORY_DIMENSIONS_MATRIX,
  FACTORY_TOKENS_ORDER,
  dimensionsForFactoryToken,
  resolveFactoryDimM2,
  buildMotifProducts,
  DEFAULT_ROLE_POLICIES,
  DEFAULT_USERS,
  DEFAULT_CUSTOMERS,
  DEFAULT_SUPPLIERS,
  DEFAULT_STORE_INFO,
  DEFAULT_SETTINGS,
  DIVERS_PRESETS,
  TileCalculatorMath,
  resolveEffectivePermissions,
  parseFirebaseConfigInput,
  formatDa,
  formatNumber,
  formatM2,
  formatDateTimeFr,
  nowIso,
  makeId,
  round2,
  toDzWhatsAppDigits,
  computeSaleCommitPlan,
  computeDeleteInvoicePlan,
  CASACERAM_COLOR_SPECS,
  canonicalDesktopUsine,
  resolveDesktopTileColorSpec,
  computeDesktopCascadingFacets,
  normalizeTextFr,
  normalizeDimensionKey,
  normalizeFinitionLabel,
  parseProductFinitions,
  isMotifProduct,
  isAccessoryProduct,
  isPlinthe8x45,
  isPlinthe9x45,
  isPlintheCartonDimension,
  isClientComptoir,
  PRINCIPAL_FAVORITE_CUSTOMERS,
  isPieceOnlyProduct,
  isNoStockTrackedProduct,
  isLargeFormatPieceDimension,
  isSafeImageDataUrl,
  buildAssociatedDdsPlinthe,
  formatCleanInvoiceDesignation,
  STANDARD_FAIENCE_FORMATS,
  calculateFaienceMotifPlan,
  parseFrNumber,
  buildGuidedFreeDesignation,
} from "./pos-domain.js";
import { CATALOG_SEED_V11 } from "./catalog-seed-v11.js";
import {
  LanSyncClient,
  mergeLanSyncState,
} from "./lan-sync.js";
import {
  DEFAULT_INVOICE_TEMPLATE,
  normalizeInvoiceTemplate,
  renderCustomInvoiceSheetHtml,
  buildCustomPrintableDocumentHtml,
  SAMPLE_PREVIEW_INVOICE,
} from "./invoice-template.js";
import {
  renderInvoiceStudioCard,
  bindInvoiceStudioHandlers,
} from "./invoice-studio-ui.js";

// Offline-safe local audio chime & desktop notification (ZERO external CDN imports so PC launches 100% offline!)
function playAlertChime() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = "sine";
    osc.frequency.setValueAtTime(880, ctx.currentTime);
    gain.gain.setValueAtTime(0.08, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.18);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start();
    osc.stop(ctx.currentTime + 0.19);
  } catch {
    // ignore audio restrictions
  }
}

function showBrowserDesktopNotification(notif) {
  try {
    if (!notif || !("Notification" in window) || Notification.permission !== "granted") return;
    new Notification(`CASACERAM — ${notif.reference || "Notification"}`, {
      body: `${notif.client || ""} ${notif.articlesSummary || ""}`.trim().slice(0, 140),
    });
  } catch {
    // ignore
  }
}

function loadSavedFirebaseConfig() { return null; }
function saveFirebaseConfig() {}
function clearFirebaseConfig() {}

// Offline-first safe stub (online cloud sync disabled per user preference; LAN IP + Code sync is active)
const syncClient = {
  isReady: () => false,
  init: async () => false,
  onAuthChange: () => {},
  stopListeners: () => {},
  ensureAccountAndSeedIfEmpty: async () => {},
  startListeners: () => {},
  awaitPendingSync: async () => true,
  signInWithGoogle: async () => {},
  signOutUser: async () => {},
};

const TAB_META = [
  { id: "pos", label: "Vente & Panier", icon: "🛒" },
  { id: "stock", label: "Stock & Catalogue", icon: "📦" },
  { id: "zero_stock", label: "Articles Zéro", icon: "🚫" },
  { id: "invoices", label: "Factures & Bons", icon: "🧾" },
  { id: "customers", label: "Clients & Soldes", icon: "👥" },
  { id: "suppliers", label: "Fournisseurs", icon: "🏭" },
  { id: "calculator", label: "Calculateur m²", icon: "📐" },
  { id: "caisse", label: "Caisse & Clôture", icon: "💰" },
  { id: "dashboard", label: "Statistiques", icon: "📊" },
  { id: "settings", label: "Réglages", icon: "⚙️" },
];

const COLOR_FORM_OPTIONS = POS_COLOR_OPTIONS.map((c) => c.label);

const esc = (s) =>
  String(s ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");

/**
 * Custom non-blocking confirmation dialog.
 * Replaces native window.confirm() which breaks keyboard input focus in Windows Electron!
 */
function showConfirmDialog(message, { title = "Confirmation", confirmLabel = "Confirmer", cancelLabel = "Annuler", danger = false } = {}) {
  return new Promise((resolve) => {
    const root = document.getElementById("confirm-root") || document.body;
    const wrap = document.createElement("div");
    wrap.className = "confirm-backdrop";
    wrap.innerHTML = `
      <div class="confirm-dialog-box" role="dialog" aria-modal="true">
        <h3 class="confirm-dialog-title">${esc(title)}</h3>
        <p class="confirm-dialog-msg">${esc(message)}</p>
        <div class="confirm-dialog-actions">
          <button type="button" class="btn btn-secondary" data-confirm-no>${esc(cancelLabel)}</button>
          <button type="button" class="btn ${danger ? "btn-danger" : "btn-primary"}" data-confirm-yes>${esc(confirmLabel)}</button>
        </div>
      </div>
    `;
    const cleanup = (val) => {
      window.removeEventListener("keydown", onKey);
      wrap.remove();
      resolve(val);
    };
    const onKey = (ev) => {
      if (ev.key === "Escape") {
        ev.preventDefault();
        cleanup(false);
      } else if (ev.key === "Enter") {
        ev.preventDefault();
        cleanup(true);
      }
    };
    wrap.addEventListener("click", (ev) => {
      if (ev.target === wrap) cleanup(false);
    });
    wrap.querySelector("[data-confirm-no]")?.addEventListener("click", () => cleanup(false));
    wrap.querySelector("[data-confirm-yes]")?.addEventListener("click", () => cleanup(true));
    window.addEventListener("keydown", onKey);
    root.appendChild(wrap);
    wrap.querySelector("[data-confirm-yes]")?.focus();
  });
}

const desktopApi = typeof window !== "undefined" ? window.casaceramDesktop || null : null;
const isDesktopApp = Boolean(desktopApi?.isDesktop);
const urlParams = new URLSearchParams(window.location.search);
const useEmulator = urlParams.get("emulator") === "1";

const state = {
  // Mode & Local/LAN Persistence
  firebaseConfig: null,
  firebaseReady: false,
  mode: "local_preview", // Direct operational dashboard in Desktop & Web/LAN
  desktopInfo: null,
  desktopBooted: false,
  desktopLastSavedAt: null,
  webServerAvailable: false,
  lanUrls: [],
  sidebarCollapsed: false,
  googleUser: null,
  isOnline: typeof navigator !== "undefined" ? navigator.onLine !== false : true,
  isSyncing: false,
  cloudError: null,
  statusToast: null,
  invoiceStudioTab: "logo",
  invoiceStudioDraft: null,

  // Phone Hotspot / LAN Live Sync
  lanSync: {
    status: "disconnected",
    phoneUrl: "",
    pairingCode: "",
    autoSync: true,
    deviceName: "",
    lastSyncAt: null,
    errorMessage: "",
  },

  // Data synced with Android
  products: [],
  invoices: [],
  customers: [...DEFAULT_CUSTOMERS],
  suppliers: [...DEFAULT_SUPPLIERS],
  supplierMovements: [],
  caisseMovements: [],
  dailyCaisseCounts: [],
  staffUsers: [...DEFAULT_USERS],
  rolePolicies: [...DEFAULT_ROLE_POLICIES],
  notifications: [],
  storeInfo: { ...DEFAULT_STORE_INFO },
  settings: { ...DEFAULT_SETTINGS },

  // Active UI & POS session (Single Admin Kader • 3 Sites: Depot, Magasin Ihab, Magasin Zohir)
  currentUserId: "u_kader",
  isPinLocked: false,
  selectedPinUserId: "u_kader",
  pinError: "",
  activeTab: "pos",
  activeSaleSite: "Depot",
  selectedCartClientId: null,
  cart: [],
  freeLines: [],
  heldCarts: [],
  editingInvoice: null,
  migrations: {},
  zeroStockProductIds: [],
  zeroStockSearch: "",

  // Filters & Selection
  posSearch: "",
  posUsine: "Toutes",
  posDimension: "Toutes",
  posColor: "Toutes",
  posFinitions: [],
  posMotifOnly: false,
  posFiltersOpen: false,
  posOpenFilterCat: null,
  posSort: "default",
  stockSort: "default",
  stockSearch: "",
  stockSelectedFactory: null, // null = Usine categories grid; string = products inside factory
  stockUsine: "Toutes",
  stockDimension: "Toutes",
  stockFinitions: [],
  stockMotifOnly: false,
  stockFiltersOpen: true,
  invoiceSearch: "",
  invoiceStatusFilter: "Tous",
  invoiceSiteFilter: "Tous",
  invoiceGroupBy: "day", // "day" | "month" | "all"
  invoiceSortDir: "desc", // "desc" | "asc"
  invoiceDateFilter: "",
  invoiceMonthFilter: "",
  invoiceOrientation: "portrait", // "portrait" | "landscape"
  caisseSiteFilter: "Tous",
  partnerReportDate: new Date().toISOString().slice(0, 10),
  statsSiteFilter: "Tous",
  statsTopSort: "ca", // "ca" | "qty"
  customerSearch: "",
  selectedCustomerId: null,
  selectedSupplierId: null,
  statsPeriod: "all", // "today" | "month" | "all"

  // Overlays
  notificationsOpen: false,
  modal: null, // { type, ... }
  knownNotifIds: new Set(),
  initialNotifLoaded: false,

  // Standalone Calculator State (Android Faïence+Motif+Courdon & Sol)
  calcState: {
    calcTab: "faience", // "faience" | "sol"
    inputMode: "SURFACE_AND_HEIGHT", // "SURFACE_AND_HEIGHT" | "LINEAR_METER"
    totalSurfaceM2: 20,
    wallHeightM: 2.5,
    linearMetersMl: 8,
    formatId: "30_60",
    motifHeightCm: 30,
    motifLengthCm: 60,
    motifRows: 1,
    courdonsPerRow: 2,
    courdonLengthMode: "STANDARD_60CM", // "STANDARD_60CM" | "MATCH_MOTIF"
    linkedFaienceId: "",
    linkedMotifId: "",
    courdonPrice: 200,
    roomL: 5,
    roomW: 4,
    tileL: 60,
    tileW: 60,
    tileUnit: "cm",
    m2Carton: 1.44,
    pcsCarton: 4,
    marginPct: 10,
    solCartonDelta: 0,
    linkedProductId: "",
  },
};

let toastTimer = null;
function showToast(msg, durationMs = null) {
  const clean = String(msg || "").trim();
  if (!clean) return;
  const lower = clean.toLowerCase();
  const isError =
    lower.startsWith("erreur") ||
    lower.includes("invalide") ||
    lower.includes("autorisez") ||
    lower.includes("impossible") ||
    lower.includes("obligatoire");
  const isFastCart =
    lower.includes("ajouté au panier") ||
    lower.includes("+1 crt") ||
    lower.includes("+1 pc") ||
    clean.startsWith("🛒");
  const ms = durationMs ?? (isError ? 3000 : isFastCart ? 850 : 1700);
  state.statusToast = clean;
  renderToast();
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    state.statusToast = null;
    renderToast();
  }, ms);
}

function getCurrentUser() {
  const activeUsers = state.staffUsers.filter((u) => u.active !== false);
  return (
    activeUsers.find((u) => u.id === state.currentUserId) ||
    activeUsers[0] ||
    DEFAULT_USERS[0]
  );
}

function getEffectivePermissions() {
  return resolveEffectivePermissions(getCurrentUser(), state.rolePolicies);
}

function ensureValidActiveTab() {
  const perms = getEffectivePermissions();
  if (!perms.allowedTabs.includes(state.activeTab)) {
    state.activeTab = perms.allowedTabs[0] || "pos";
  }
}

// --- Cloud Bootstrap ---

async function initCloudSyncInBackground(config = state.firebaseConfig) {
  if (!config || !config.apiKey || !config.projectId) return;
  try {
    if (!state.firebaseReady) {
      await syncClient.init(config, { useEmulator });
      state.firebaseReady = true;
    }
    syncClient.onAuthChange(async (user) => {
      state.googleUser = user;
      if (!user) {
        syncClient.stopListeners();
        state.isSyncing = false;
        render();
        return;
      }

      state.isSyncing = true;
      state.cloudError = null;
      state.initialNotifLoaded = false;
      render();

      try {
        await syncClient.ensureAccountAndSeedIfEmpty(user);
      } catch (err) {
        state.cloudError = err?.message || String(err);
      }

      syncClient.startListeners(user.uid, {
        onProducts: (list) => {
          state.products = list.map(normalizeProductRecord);
          state.isSyncing = false;
          scheduleDesktopSave(false, { skipLanPush: true });
          render();
        },
        onInvoices: (list) => {
          state.invoices = list;
          scheduleDesktopSave(false, { skipLanPush: true });
          render();
        },
        onCustomers: (list) => {
          state.customers = list;
          scheduleDesktopSave(false, { skipLanPush: true });
          render();
        },
        onSuppliers: (list) => {
          state.suppliers = list;
          scheduleDesktopSave(false, { skipLanPush: true });
          render();
        },
        onSupplierMovements: (list) => {
          state.supplierMovements = list;
          render();
        },
        onCaisseMovements: (list) => {
          state.caisseMovements = list;
          render();
        },
        onDailyCaisseCounts: (list) => {
          state.dailyCaisseCounts = list;
          render();
        },
        onStaffUsers: (list) => {
          if (list.length) state.staffUsers = list;
          ensureValidActiveTab();
          render();
        },
        onRolePolicies: (list) => {
          if (list.length) state.rolePolicies = list;
          ensureValidActiveTab();
          render();
        },
        onNotifications: (list) => {
          handleIncomingNotifications(list);
          state.notifications = list;
          render();
        },
        onStoreInfo: (info) => {
          if (info) state.storeInfo = { ...DEFAULT_STORE_INFO, ...info };
          render();
        },
        onAppSettings: (s) => {
          if (s) state.settings = { ...DEFAULT_SETTINGS, ...s };
          render();
        },
        onError: (msg) => {
          state.cloudError = msg;
          state.isSyncing = false;
          render();
        },
      });
    });
  } catch (err) {
    state.cloudError = err?.message || String(err);
    state.isSyncing = false;
  }
}

async function bootFirebase(config) {
  state.firebaseConfig = config;
  await initCloudSyncInBackground(config);
  render();
}

function mirrorCloudWrite(fn) {
  if (!state.googleUser || !state.firebaseReady) return;
  Promise.resolve()
    .then(fn)
    .catch((err) => {
      state.cloudError = err?.message || String(err);
      render();
    });
}

function handleIncomingNotifications(list) {
  if (!state.initialNotifLoaded) {
    state.initialNotifLoaded = true;
    state.knownNotifIds = new Set(list.map((n) => n.id));
    return;
  }
  const freshUnread = list.filter((n) => !n.read && !state.knownNotifIds.has(n.id));
  for (const n of list) state.knownNotifIds.add(n.id);
  if (freshUnread.length > 0) {
    if (state.settings.enableSoundAlerts) {
      playAlertChime();
    }
    showBrowserDesktopNotification(freshUnread[0]);
    showToast(`Nouvelle alerte Dépôt : ${freshUnread[0].reference}`);
  }
}

async function runCloudWrite(fn, successMsg = null) {
  state.cloudError = null;
  if (!state.googleUser || !state.firebaseReady) {
    if (successMsg) showToast(successMsg);
    render();
    return true;
  }
  try {
    state.isSyncing = true;
    render();
    await fn();
    const ok = await syncClient.awaitPendingSync(12000);
    state.isSyncing = false;
    if (!ok) {
      state.cloudError = "Enregistré localement — synchronisation cloud en attente de réseau.";
    }
    if (successMsg) showToast(successMsg);
    render();
    return true;
  } catch (err) {
    state.isSyncing = false;
    state.cloudError = err?.message || String(err);
    showToast("Erreur Cloud — voir la bannière");
    render();
    return false;
  }
}

async function enterLocalPreviewMode() {
  state.mode = "local_preview";
  state.isPinLocked = false;
  render();
}

function normalizeProductRecord(p) {
  const dim = String(p.dimension || "").trim();
  const isLargePiece = isLargeFormatPieceDimension(dim);
  const dimKey = normalizeDimensionKey(dim);
  const is80 = dimKey === "80×80";
  const is120 = dimKey === "120×60" || dimKey === "60×120";
  const is45x90 = dimKey === "45×90" || dimKey === "90×45";
  const is15x60 = dimKey === "15×60" || dimKey === "60×15";
  const isPl845 = isPlintheCartonDimension(dim);
  const isAcc = isAccessoryProduct(p);
  const pieceOnly = isPl845 ? false : isLargePiece || isAcc || isPieceOnlyProduct(p);
  const finArr = parseProductFinitions(p);
  const safeFinArr = isAcc ? [] : finArr.length > 0 ? finArr : ["Brillant"];

  const explicitM2 = parseFrNumber(p.m2Carton, 0);
  const legacyM2 = parseFrNumber(p.m2_carton, 0);
  const defaultM2 = isPl845 || is15x60 ? 1.0 : is45x90 ? 1.21 : is120 ? 1.44 : is80 ? 1.28 : 1.44;
  const m2Val = isPl845 ? 1.0 : explicitM2 > 0 ? round2(explicitM2) : legacyM2 > 0 ? round2(legacyM2) : defaultM2;

  const explicitPcs = Math.trunc(parseFrNumber(p.pcs, 0));
  const pcsVal = explicitPcs > 0 ? explicitPcs : isPl845 ? 20 : is45x90 ? 3 : is120 || is80 ? 2 : 1;
  const noStock = isNoStockTrackedProduct(p);
  const cleanImage = isSafeImageDataUrl(p.image) ? String(p.image).trim() : "";

  const resolvedUnit = isPl845 ? "carton" : pieceOnly ? "piece" : p.pricingUnit || "carton";
  return {
    ...p,
    usine: isAcc ? "" : String(p.usine || "").trim(),
    m2Carton: m2Val,
    m2_carton: m2Val,
    pcs: pcsVal,
    stock: noStock ? 0 : Math.max(0, Math.trunc(parseFrNumber(p.stock, 0))),
    prix: Math.max(0, parseFrNumber(p.prix, 0)),
    prixAchat: Math.max(0, parseFrNumber(p.prixAchat, 0)),
    finitions: safeFinArr,
    finition: safeFinArr.join(", "),
    pricingUnit: resolvedUnit,
    prixPiece: isPl845
      ? 0
      : Math.max(0, parseFrNumber(p.prixPiece, 0)) || (resolvedUnit === "piece" ? Math.max(0, parseFrNumber(p.prix, 0)) : 0),
    image: cleanImage,
    updatedAt: p.updatedAt || null,
    stockUpdatedAt: p.stockUpdatedAt || p.updatedAt || null,
  };
}

async function fetchSeedProducts() {
  return [];
}

async function loadSeedProductsIntoState() {
  // Catalog starts empty so user enters products cleanly one by one
}

async function mergeMissingSeedProductsIntoState() {
  // No pre-seeded archive products
}

function runOneTimeDataMigrations() {
  if (!state.migrations || typeof state.migrations !== "object") state.migrations = {};
  if (!state.migrations.clearAllSuppliersV2) {
    state.suppliers = [];
    state.supplierMovements = [];
    state.selectedSupplierId = null;
    state.migrations.clearAllSuppliersV2 = true;
    state.migrations.clearDemoSuppliersV1 = true;
  }
  if (!state.migrations.cleanSlateV13) {
    state.products = [];
    state.cart = [];
    state.freeLines = [];
    state.heldCarts = [];
    if (typeof lanSyncClient?.clearAllQueues === "function") {
      lanSyncClient.clearAllQueues();
    }
    state.migrations.cleanSlateV12 = true;
    state.migrations.cleanSlateV13 = true;
  }
  if (!state.migrations.largeFormatPieceV1) {
    state.products = state.products.map(normalizeProductRecord);
    state.migrations.largeFormatPieceV1 = true;
  }
  if (!state.migrations.normalizeAccessoriesV1) {
    state.products = state.products.map(normalizeProductRecord);
    state.migrations.normalizeAccessoriesV1 = true;
  }
  if (!state.migrations.plinthe945SitcFixV1) {
    state.products = state.products.map(normalizeProductRecord);
    state.migrations.plinthe945SitcFixV1 = true;
  }
  if (!state.migrations.catalogRestoredV11) {
    const seedNow = nowIso();
    const restoredList = (Array.isArray(CATALOG_SEED_V11) ? CATALOG_SEED_V11 : []).map((raw) =>
      normalizeProductRecord({
        ...raw,
        updatedAt: seedNow,
        stockUpdatedAt: seedNow,
      })
    );
    const seedById = new Set(restoredList.map((p) => p.id));
    const seedByKey = new Set(
      restoredList.map((p) => `${normalizeTextFr(p.name)}|${normalizeDimensionKey(p.dimension)}`)
    );
    // Preserve any user-created items that do not duplicate the consolidated archive catalog
    const customExtras = (state.products || [])
      .map(normalizeProductRecord)
      .filter(
        (p) =>
          p &&
          !seedById.has(p.id) &&
          !seedByKey.has(`${normalizeTextFr(p.name)}|${normalizeDimensionKey(p.dimension)}`)
      );
    state.products = [...restoredList, ...customExtras];
    state.migrations.catalogRestoredV11 = true;
  }
  if (!state.migrations.seedPrincipalClientsV1) {
    const existingNorm = new Set((state.customers || []).map((c) => normalizeTextFr(c.nom)));
    const existingIds = new Set((state.customers || []).map((c) => c.id));
    for (const pc of PRINCIPAL_FAVORITE_CUSTOMERS) {
      if (!existingIds.has(pc.id) && !existingNorm.has(normalizeTextFr(pc.nom))) {
        state.customers.push({ ...pc });
      }
    }
    state.migrations.seedPrincipalClientsV1 = true;
  }
  state.customers = (state.customers || []).map((c) => ({
    ...c,
    isFavorite: Boolean(c.isFavorite),
  }));
}

function buildDesktopDbSnapshot() {
  return {
    exportedAt: nowIso(),
    migrations: state.migrations,
    products: state.products,
    invoices: state.invoices,
    customers: state.customers,
    suppliers: state.suppliers,
    supplierMovements: state.supplierMovements,
    caisseMovements: state.caisseMovements,
    dailyCaisseCounts: state.dailyCaisseCounts,
    heldCarts: state.heldCarts,
    zeroStockProductIds: state.zeroStockProductIds || [],
    staffUsers: [...DEFAULT_USERS],
    rolePolicies: state.rolePolicies,
    notifications: state.notifications,
    storeInfo: state.storeInfo,
    settings: { ...state.settings, activeStore: state.activeSaleSite || "Depot" },
  };
}

function applySnapshotToState(data) {
  if (!data || typeof data !== "object") return false;
  if (data.migrations && typeof data.migrations === "object") {
    state.migrations = { ...data.migrations };
  }
  if (Array.isArray(data.products) && data.products.length > 0) {
    state.products = data.products.map(normalizeProductRecord);
  }
  if (Array.isArray(data.invoices)) state.invoices = data.invoices;
  if (Array.isArray(data.customers) && data.customers.length > 0) state.customers = data.customers;
  if (Array.isArray(data.suppliers)) state.suppliers = data.suppliers;
  if (Array.isArray(data.supplierMovements)) state.supplierMovements = data.supplierMovements;
  if (Array.isArray(data.caisseMovements)) state.caisseMovements = data.caisseMovements;
  if (Array.isArray(data.dailyCaisseCounts)) state.dailyCaisseCounts = data.dailyCaisseCounts;
  if (Array.isArray(data.heldCarts)) state.heldCarts = data.heldCarts;
  if (Array.isArray(data.zeroStockProductIds)) {
    state.zeroStockProductIds = Array.from(new Set(data.zeroStockProductIds.map((x) => String(x || "").trim()).filter(Boolean)));
  }
  state.staffUsers = [...DEFAULT_USERS];
  state.currentUserId = "u_kader";
  state.isPinLocked = false;
  if (Array.isArray(data.rolePolicies) && data.rolePolicies.length > 0) state.rolePolicies = data.rolePolicies;
  if (Array.isArray(data.notifications)) state.notifications = data.notifications;
  if (data.storeInfo && typeof data.storeInfo === "object") {
    state.storeInfo = { ...DEFAULT_STORE_INFO, ...data.storeInfo, rc: "", nif: "", nis: "", ai: "" };
  }
  if (data.settings && typeof data.settings === "object") {
    const validSite = SITES.includes(data.settings.activeStore) ? data.settings.activeStore : "Depot";
    state.activeSaleSite = validSite;
    state.settings = {
      ...DEFAULT_SETTINGS,
      ...data.settings,
      activeStore: validSite,
      hideBainTeinteFacture: true,
      deviceSellerName: "Kader",
      invoiceTemplate: normalizeInvoiceTemplate(data.settings.invoiceTemplate || state.settings?.invoiceTemplate),
    };
    state.invoiceOrientation = state.settings.invoiceTemplate.orientation || "portrait";
  }
  ensureValidActiveTab();
  return true;
}

const WEB_LOCAL_DB_KEY = "casaceram_pos_web_db_v1";

const lanSyncClient = new LanSyncClient({
  onStatusChange: (snap) => {
    state.lanSync = snap;
    const pill = document.getElementById("top-lan-sync-pill");
    if (pill) {
      pill.className = `sync-pill ${snap.status}`;
      const lbl = pill.querySelector(".sync-pill-text");
      if (lbl) {
        lbl.textContent =
          snap.status === "connected"
            ? `SYNCHRO • ${snap.deviceName || "Téléphone"}`
            : snap.status === "connecting"
            ? "CONNEXION TÉLÉPHONE..."
            : snap.status === "error"
            ? "TÉLÉPHONE HORS LIGNE"
            : "SYNCHRO TÉLÉPHONE";
      }
    }
    if (state.modal?.type === "lan_sync") renderModal();
  },
  getLocalPayload: () => ({
    products: state.products.map((p) => ({
      id: p.id,
      name: p.name,
      usine: p.usine,
      dimension: p.dimension,
      m2Carton: p.m2Carton,
      pcs: p.pcs,
      prix: p.prix,
      prixAchat: p.prixAchat,
      prixPiece: p.prixPiece,
      pricingUnit: p.pricingUnit,
      stock: p.stock,
      color: p.color,
      colorName: p.colorName,
      finition: p.finition,
      finitions: p.finitions,
      choix: p.choix,
      categorie: p.categorie,
      description: p.description,
      unitsPerPalette: p.unitsPerPalette || 0,
      hasDuoTone: Boolean(p.hasDuoTone),
      tone1Name: p.tone1Name || "",
      tone1Hex: p.tone1Hex || "",
      tone2Name: p.tone2Name || "",
      tone2Hex: p.tone2Hex || "",
      image: typeof p.image === "string" && p.image.length <= 180000 ? p.image : "",
      updatedAt: p.updatedAt,
      stockUpdatedAt: p.stockUpdatedAt,
    })),
    customers: state.customers,
    suppliers: state.suppliers,
    supplierMovements: state.supplierMovements.slice(0, 400),
    invoices: state.invoices.slice(0, 400),
    caisseMovements: state.caisseMovements.slice(0, 400),
    dailyCaisseCounts: state.dailyCaisseCounts.slice(0, 120),
    storeInfo: state.storeInfo,
    zeroStockProductIds: state.zeroStockProductIds || [],
  }),
  onRemoteData: (remoteData, dirtySnap) => {
    const merged = mergeLanSyncState(state, remoteData, {
      preferRemoteStock: true,
      localDirtyProductIds: dirtySnap?.dirtyProductIds || [],
      localDirtyCustomerIds: dirtySnap?.dirtyCustomerIds || [],
      localDirtySupplierIds: dirtySnap?.dirtySupplierIds || [],
      localDeletedProductIds: dirtySnap?.deletedProductIds || {},
      localDeletedCustomerIds: dirtySnap?.deletedCustomerIds || {},
      localDeletedSupplierIds: dirtySnap?.deletedSupplierIds || {},
      pendingStockProductIds: dirtySnap?.pendingStockProductIds || [],
    });
    if (merged.hasChanges) {
      state.products = merged.products.map(normalizeProductRecord);
      state.customers = merged.customers;
      if (Array.isArray(merged.suppliers)) state.suppliers = merged.suppliers;
      if (Array.isArray(merged.supplierMovements)) state.supplierMovements = merged.supplierMovements;
      state.invoices = merged.invoices;
      state.caisseMovements = merged.caisseMovements;
      if (Array.isArray(merged.dailyCaisseCounts)) state.dailyCaisseCounts = merged.dailyCaisseCounts;
      if (Array.isArray(merged.zeroStockProductIds)) state.zeroStockProductIds = merged.zeroStockProductIds;
      if (merged.storeInfo) state.storeInfo = merged.storeInfo;
      scheduleDesktopSave(true, { skipLanPush: true });
      const parts = [];
      if (merged.changedProducts > 0) parts.push(`${merged.changedProducts} article(s)`);
      if (merged.changedInvoices > 0) parts.push(`${merged.changedInvoices} facture(s)`);
      if (merged.changedCustomers > 0) parts.push(`${merged.changedCustomers} client(s)`);
      if (merged.changedSuppliers > 0) parts.push(`${merged.changedSuppliers} fournisseur(s)`);
      if (merged.changedCaisse > 0) parts.push(`${merged.changedCaisse} caisse`);
      if (parts.length > 0) {
        showToast(`📡 Synchronisé avec le Téléphone : ${parts.join(", ")}`);
      }
      render();
    }
  },
});
state.lanSync = lanSyncClient.getStatusSnapshot();

let desktopSaveTimer = null;
function scheduleDesktopSave(immediate = false, { skipLanPush = false } = {}) {
  if (!state.desktopBooted || state.mode !== "local_preview") return;
  const persist = async () => {
    const snapshot = buildDesktopDbSnapshot();
    try {
      if (isDesktopApp) {
        const res = await desktopApi.saveDatabase(snapshot);
        if (res?.ok) state.desktopLastSavedAt = nowIso();
      } else if (state.webServerAvailable) {
        const res = await fetch("/api/local-db", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(snapshot),
        });
        if (res.ok) state.desktopLastSavedAt = nowIso();
      } else {
        // Strip heavy images only if localStorage quota is tight
        try {
          localStorage.setItem(WEB_LOCAL_DB_KEY, JSON.stringify(snapshot));
          state.desktopLastSavedAt = nowIso();
        } catch {
          const slim = {
            ...snapshot,
            products: snapshot.products.map((p) => ({ ...p, image: "" })),
          };
          localStorage.setItem(WEB_LOCAL_DB_KEY, JSON.stringify(slim));
          state.desktopLastSavedAt = nowIso();
        }
      }
    } catch {
      // ignore transient errors
    }
  };
  clearTimeout(desktopSaveTimer);
  if (immediate) {
    persist();
  } else {
    desktopSaveTimer = setTimeout(persist, 260);
  }
  if (!skipLanPush) {
    lanSyncClient.schedulePush();
  }
}

async function bootUniversalApp() {
  state.mode = "local_preview";
  state.isPinLocked = false;
  state.staffUsers = [...DEFAULT_USERS];
  state.currentUserId = "u_kader";

  let saved = null;
  if (isDesktopApp) {
    try {
      state.desktopInfo = await desktopApi.getInfo();
    } catch {
      state.desktopInfo = null;
    }
    try {
      saved = await desktopApi.loadDatabase();
    } catch {
      saved = null;
    }
  } else if (window.location.protocol !== "file:") {
    try {
      const infoRes = await fetch("/api/lan-info");
      if (infoRes.ok) {
        const info = await infoRes.json();
        state.webServerAvailable = Boolean(info?.ok);
        state.lanUrls = Array.isArray(info?.lanUrls) ? info.lanUrls : [];
      }
    } catch {
      state.webServerAvailable = false;
    }
    if (state.webServerAvailable) {
      try {
        const dbRes = await fetch("/api/local-db");
        if (dbRes.ok) {
          const parsed = await dbRes.json();
          if (parsed?.data) saved = parsed.data;
        }
      } catch {
        saved = null;
      }
    }
    if (!saved) {
      try {
        const raw = localStorage.getItem(WEB_LOCAL_DB_KEY);
        if (raw) saved = JSON.parse(raw);
      } catch {
        saved = null;
      }
    }
  }

  if (saved) {
    try {
      applySnapshotToState(saved);
    } catch (err) {
      console.error("[CASACERAM] Snapshot restore warning:", err);
      state.products = Array.isArray(state.products) ? state.products : [];
      state.customers = Array.isArray(state.customers) ? state.customers : [];
      state.suppliers = Array.isArray(state.suppliers) ? state.suppliers : [];
    }
  } else {
    state.products = [];
    state.customers = [];
    state.suppliers = [];
  }

  // Load saved custom invoice template (fallback to desktop config file if present)
  if (!state.settings.invoiceTemplate && isDesktopApp && typeof desktopApi?.loadInvoiceTemplate === "function") {
    try {
      const diskTpl = await desktopApi.loadInvoiceTemplate();
      if (diskTpl && typeof diskTpl === "object") {
        state.settings.invoiceTemplate = normalizeInvoiceTemplate(diskTpl);
      }
    } catch {
      // ignore
    }
  }
  state.settings.invoiceTemplate = normalizeInvoiceTemplate(state.settings.invoiceTemplate);
  state.invoiceOrientation = state.settings.invoiceTemplate.orientation || "portrait";

  try {
    runOneTimeDataMigrations();
  } catch (err) {
    console.error("[CASACERAM] Migration warning:", err);
  }
  state.desktopBooted = true;
  scheduleDesktopSave(true, { skipLanPush: true });
  render();
  if (typeof window.__casaceramHideSplash === "function") {
    window.__casaceramHideSplash();
  }

  // Clean numeric input select-all on focus (never erases value so typing stays smooth and reliable!)
  if (!window.__casaceramAutoClearInstalled) {
    window.__casaceramAutoClearInstalled = true;
    const isNumericInput = (el) => {
      if (!el || el.tagName !== "INPUT" || el.readOnly || el.disabled) return false;
      const im = String(el.getAttribute("inputmode") || "").toLowerCase();
      const t = String(el.type || "").toLowerCase();
      return t === "number" || im === "numeric" || im === "decimal";
    };
    document.addEventListener("focusin", (e) => {
      const el = e.target;
      if (!isNumericInput(el)) return;
      if (el.value !== "") {
        requestAnimationFrame(() => {
          try {
            el.select();
          } catch {
            // ignore
          }
        });
      }
    });
  }

  // Auto-reconnect to Phone Hotspot/LAN server (IP + 4-digit Code) if previously configured
  if (lanSyncClient.autoSync && lanSyncClient.phoneUrl && lanSyncClient.pairingCode) {
    lanSyncClient.connectAndSync(lanSyncClient.phoneUrl, lanSyncClient.pairingCode);
  }
}

async function importJsonBackupDesktop() {
  if (isDesktopApp) {
    const res = await desktopApi.importBackup();
    if (!res || res.canceled) return;
    if (!res.ok || !res.data) {
      showToast(res.error || "Fichier de sauvegarde invalide.");
      return;
    }
    const ok = await showConfirmDialog("Remplacer les données locales par cette sauvegarde JSON ?", {
      title: "Importer sauvegarde",
      confirmLabel: "Remplacer",
      danger: true,
    });
    if (!ok) return;
    applySnapshotToState(res.data);
    scheduleDesktopSave(true);
    try {
      state.desktopInfo = await desktopApi.getInfo();
    } catch {
      // ignore
    }
    showToast("Sauvegarde importée et enregistrée sur le PC !");
    render();
    return;
  }

  const input = document.createElement("input");
  input.type = "file";
  input.accept = ".json,application/json";
  input.onchange = async () => {
    const file = input.files?.[0];
    if (!file) return;
    try {
      const text = await file.text();
      const parsed = JSON.parse(text);
      const ok = await showConfirmDialog("Importer cette sauvegarde JSON dans la session actuelle ?", {
        title: "Importer sauvegarde",
        confirmLabel: "Importer",
      });
      if (!ok) return;
      applySnapshotToState(parsed);
      showToast("Sauvegarde JSON importée !");
      render();
    } catch {
      showToast("Fichier JSON invalide.");
    }
  };
  input.click();
}

// --- Business Actions ---

function addOrUpdateCartItemFromModal(product, { cartons, loosePieces, prixUnitaire, prixPiece }) {
  const perms = getEffectivePermissions();
  const pieceOnly = isPieceOnlyProduct(product);
  const rawPiecePrice = perms.canModifyPrices ? Math.max(0, parseFrNumber(prixPiece, 0)) : Number(product.prixPiece) || 0;
  const rawUnitPrice = perms.canModifyPrices ? Math.max(0, parseFrNumber(prixUnitaire, 0)) : Number(product.prix) || 0;
  const unitPrice = pieceOnly ? (rawPiecePrice > 0 ? rawPiecePrice : rawUnitPrice) : rawUnitPrice;
  const cleanCartons = pieceOnly ? 0 : Math.max(0, Math.trunc(parseFrNumber(cartons, 0)));
  const cleanPieces = Math.max(0, Math.trunc(parseFrNumber(loosePieces, 0)));
  if (cleanCartons === 0 && cleanPieces === 0) {
    showToast("Saisissez au moins 1 crt ou 1 pc.");
    return;
  }
  const totals = TileCalculatorMath.calculateCartItemTotals(
    cleanCartons,
    cleanPieces,
    product.m2Carton,
    product.pcs,
    unitPrice,
    rawPiecePrice
  );
  const existingIdx = state.cart.findIndex((c) => c.productId === product.id);
  if (existingIdx >= 0) {
    const prev = state.cart[existingIdx];
    const nextCartons = prev.cartons + cleanCartons;
    const nextPieces = prev.pieces + cleanPieces;
    const effPiecePrice = rawPiecePrice > 0 ? rawPiecePrice : prev.prixPiece || totals.prixParPiece;
    const nextTotals = TileCalculatorMath.calculateCartItemTotals(
      nextCartons,
      nextPieces,
      product.m2Carton,
      product.pcs,
      unitPrice,
      effPiecePrice
    );
    state.cart[existingIdx] = {
      ...prev,
      prixUnitaire: unitPrice,
      prixPiece: nextTotals.prixParPiece,
      cartons: nextCartons,
      pieces: nextPieces,
      m2Total: nextTotals.m2Total,
      cartonsTotalDa: nextTotals.cartonsTotalDa,
      piecesTotalDa: nextTotals.piecesTotalDa,
      sousTotal: nextTotals.sousTotal,
      bain: "",
      calibre: "",
    };
  } else {
    state.cart.push({
      id: makeId("ci"),
      productId: product.id,
      name: product.name,
      usine: product.usine,
      dimension: product.dimension,
      categorie: product.categorie || "sol",
      finition: product.finition || "",
      m2Carton: product.m2Carton,
      pcs: product.pcs,
      prixUnitaire: unitPrice,
      prixAchat: product.prixAchat,
      cartons: cleanCartons,
      pieces: cleanPieces,
      m2Total: totals.m2Total,
      cartonsTotalDa: totals.cartonsTotalDa,
      piecesTotalDa: totals.piecesTotalDa,
      sousTotal: totals.sousTotal,
      bain: "",
      calibre: "",
      color: product.color || "#94a3b8",
      colorName: product.colorName || "",
      image: product.image || "",
      prixPiece: totals.prixParPiece,
      pricingUnit: pieceOnly || (cleanCartons === 0 && cleanPieces > 0) ? "piece" : "carton",
    });
  }
  state.modal = null;
  showToast(`${product.name} ajouté au panier`);
  render();
}

function holdCurrentCart() {
  if (state.cart.length === 0 && state.freeLines.length === 0) {
    showToast("Le panier est vide.");
    return;
  }
  const brut = round2(
    state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
      state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
  );
  const firstLabel = state.cart[0]?.name || state.freeLines[0]?.designation || "Panier";
  const count = state.cart.length + state.freeLines.length;
  state.heldCarts.unshift({
    id: makeId("hold"),
    createdAt: nowIso(),
    label: `${firstLabel}${count > 1 ? ` (+${count - 1})` : ""}`,
    cart: JSON.parse(JSON.stringify(state.cart)),
    freeLines: JSON.parse(JSON.stringify(state.freeLines)),
    totalBrut: brut,
  });
  state.cart = [];
  state.freeLines = [];
  state.editingInvoice = null;
  scheduleDesktopSave(true);
  showToast("Panier mis en attente !");
  render();
}

function resumeHeldCart(holdId) {
  const idx = state.heldCarts.findIndex((h) => h.id === holdId);
  if (idx < 0) return;
  const target = state.heldCarts[idx];
  // Auto-park current active cart so nothing is lost
  if (state.cart.length > 0 || state.freeLines.length > 0) {
    const brut = round2(
      state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
        state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
    );
    const firstLabel = state.cart[0]?.name || state.freeLines[0]?.designation || "Panier";
    const count = state.cart.length + state.freeLines.length;
    state.heldCarts.push({
      id: makeId("hold"),
      createdAt: nowIso(),
      label: `${firstLabel}${count > 1 ? ` (+${count - 1})` : ""}`,
      cart: JSON.parse(JSON.stringify(state.cart)),
      freeLines: JSON.parse(JSON.stringify(state.freeLines)),
      totalBrut: brut,
    });
  }
  state.heldCarts.splice(idx, 1);
  state.cart = target.cart || [];
  state.freeLines = target.freeLines || [];
  state.editingInvoice = null;
  scheduleDesktopSave(true);
  showToast("Panier repris !");
  render();
}

function deleteHeldCart(holdId) {
  state.heldCarts = state.heldCarts.filter((h) => h.id !== holdId);
  scheduleDesktopSave(true);
  showToast("Panier en attente supprimé");
  render();
}

function addFreeLineItem({ designation, quantite, unite, prixUnitaire }) {
  const q = Math.max(0.01, Number(quantite) || 1);
  const p = Math.max(0, Number(prixUnitaire) || 0);
  state.freeLines.push({
    id: makeId("fl"),
    designation: designation || "Article libre",
    quantite: q,
    unite: unite || "u",
    prixUnitaire: p,
    sousTotal: round2(q * p),
    autonomous: true,
  });
  showToast("Article libre autonome ajouté (hors stock & hors caisse)");
  render();
}

async function submitSaleCheckout({ clientId, clientNom, clientTel, clientAdresse, remise, modePaiement, montantPaye, notes, magasin: chosenSite, overrideFreeLines = null, overrideCart = null }) {
  const user = getCurrentUser();
  const perms = getEffectivePermissions();
  const client = clientId
    ? (() => {
        const found = state.customers.find((c) => c.id === clientId);
        return found
          ? { id: found.id, nom: found.nom, tel: found.tel, adresse: found.adresse }
          : { id: null, nom: clientNom || "Client Comptoir", tel: clientTel || "", adresse: clientAdresse || "" };
      })()
    : { id: null, nom: (clientNom || "").trim() || "Client Comptoir", tel: clientTel || "", adresse: clientAdresse || "" };

  const sellerName = (state.settings.deviceSellerName || "").trim() || user.name || "Kader";
  const sellerPhone = (state.settings.deviceSellerPhone || "").trim() || user.phone || "";
  const magasin = chosenSite && SITES.includes(chosenSite) ? chosenSite : state.activeSaleSite || "Depot";

  const activeCart = overrideCart !== null ? overrideCart : state.cart;
  const activeFree = overrideFreeLines !== null ? overrideFreeLines : state.freeLines;

  const plan = computeSaleCommitPlan({
    cart: activeCart,
    freeLines: activeFree,
    client,
    remise,
    montantPaye,
    modePaiement,
    notes,
    editingInvoice: overrideCart !== null ? null : state.editingInvoice,
    existingInvoicesCount: state.invoices.length,
    sellerName,
    sellerPhone,
    magasin,
    canModifyPrices: perms.canModifyPrices,
    products: state.products,
    customers: state.customers,
  });

  if (state.mode === "local_preview") {
    // Deduct local stock immediately for responsive UX; do NOT emit stockAdjustments for sales —
    // Phone deducts this PC invoice ONCE via appliedStockInvoiceIds so stock is NEVER double-deducted!
    if (plan.stockDeltas && Object.keys(plan.stockDeltas).length > 0) {
      const stamp = nowIso();
      state.products = state.products.map((p) => {
        const delta = plan.stockDeltas[p.id];
        if (!delta || isNoStockTrackedProduct(p)) return p;
        const nextStock = Math.max(0, Math.trunc(Number(p.stock) || 0) + delta);
        return { ...p, stock: nextStock, updatedAt: stamp, stockUpdatedAt: stamp };
      });
    }
    if (plan.isEdit) {
      state.invoices = state.invoices.map((i) => (i.id === plan.invoice.id ? plan.invoice : i));
    } else {
      state.invoices = [plan.invoice, ...state.invoices];
    }
    if (plan.createdCustomer) {
      const cWithTs = { ...plan.createdCustomer, updatedAt: nowIso() };
      state.customers = [cWithTs, ...state.customers];
      lanSyncClient.markCustomerDirty(cWithTs.id);
    } else if (plan.updatedCustomer) {
      const cWithTs = { ...plan.updatedCustomer, updatedAt: nowIso() };
      state.customers = state.customers.map((c) => (c.id === cWithTs.id ? cWithTs : c));
      lanSyncClient.markCustomerDirty(cWithTs.id);
    }
    if (plan.caisseMovement) state.caisseMovements = [plan.caisseMovement, ...state.caisseMovements];
    state.notifications = [...plan.notifications, ...state.notifications];
    if (overrideCart === null) {
      state.cart = [];
      state.freeLines = [];
      state.editingInvoice = null;
      state.selectedCartClientId = null;
    }
    scheduleDesktopSave(true);
  } else {
    const ok = await runCloudWrite(() => syncClient.commitSaleBatch(plan));
    if (!ok) return;
    if (overrideCart === null) {
      state.cart = [];
      state.freeLines = [];
      state.editingInvoice = null;
      state.selectedCartClientId = null;
    }
  }

  for (const n of plan.notifications) state.knownNotifIds.add(n.id);
  // Automatically archive a permanent printable/PDF copy of every issued invoice on PC disk
  archiveInvoiceCopyInBackground(plan.invoice);
  state.modal = {
    type: "invoice_preview",
    invoiceId: plan.invoice.id,
    snapshot: plan.invoice,
    printMode: "complet",
    orientation: state.invoiceOrientation || "portrait",
  };
  showToast(
    plan.invoice.isAutonomousFreeOnly
      ? `Bon Article Libre #${plan.invoice.reference} émis (hors stock & hors caisse)`
      : plan.invoice.resteAPayer > 0.01
      ? `Facture #${plan.invoice.reference} (${magasin}) • Reste ${formatDa(plan.invoice.resteAPayer)}`
      : `Facture #${plan.invoice.reference} (${magasin}) enregistrée & archivée`
  );
  render();
}

function getInvoiceRenderHelpers() {
  return {
    formatDa,
    formatM2,
    formatDateTimeFr,
    isPlintheCartonDimension,
    formatCleanInvoiceDesignation,
    resolveArticleFinancials,
  };
}

function getActiveInvoiceTemplate(overrideTpl = null) {
  return normalizeInvoiceTemplate(overrideTpl || state.settings?.invoiceTemplate || DEFAULT_INVOICE_TEMPLATE);
}

function buildPrintableInvoiceHtml(inv, autoPrint = true, opts = {}) {
  const tpl = getActiveInvoiceTemplate(opts.template);
  const effTpl = opts.orientation ? normalizeInvoiceTemplate({ ...tpl, orientation: opts.orientation }) : tpl;
  return buildCustomPrintableDocumentHtml({
    invoice: inv,
    storeInfo: state.storeInfo,
    template: effTpl,
    printMode: opts.printMode || (inv?.hidePrices ? "bon_depot" : "complet"),
    prePrintNote: opts.prePrintNote || "",
    autoPrint,
    helpers: getInvoiceRenderHelpers(),
  });
}

function archiveInvoiceCopyInBackground(inv) {
  if (!inv) return;
  try {
    const day = String(inv.date || new Date().toISOString()).slice(0, 10);
    const safeRef = String(inv.reference || inv.id || "Facture").replace(/[^a-zA-Z0-9_-]/g, "_");
    const tpl = getActiveInvoiceTemplate();
    const html = buildPrintableInvoiceHtml(inv, false, { template: tpl });

    // In installed Windows Desktop logiciel: silently generate a REAL native PDF in Documents\Casaceram\Factures\YYYY-MM-DD\
    if (isDesktopApp && typeof desktopApi?.saveHtmlPdf === "function") {
      desktopApi
        .saveHtmlPdf(html, `Facture_${safeRef}.pdf`, {
          landscape: tpl.orientation === "landscape",
          pageSize: tpl.paperSize,
          subFolder: day,
          silent: true,
          openAfterSave: false,
        })
        .catch(() => {});
      return;
    }

    if (state.webServerAvailable) {
      fetch("/api/archive-invoice", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ day, fileName: `Facture_${safeRef}.html`, html }),
      }).catch(() => {});
    }
  } catch {
    // Non-blocking archival
  }
}

async function openSingleInvoicePdf(inv, opts = {}) {
  if (!inv) return;
  const tpl = getActiveInvoiceTemplate(opts.template);
  const effOrient = opts.orientation || tpl.orientation;
  const html = buildPrintableInvoiceHtml(inv, !isDesktopApp, { ...opts, template: tpl, orientation: effOrient });
  const safeRef = String(inv.reference || inv.id || "Facture").replace(/[^a-zA-Z0-9_-]/g, "_");

  if (isDesktopApp && typeof desktopApi?.saveHtmlPdf === "function") {
    const day = String(inv.date || new Date().toISOString()).slice(0, 10);
    const res = await desktopApi.saveHtmlPdf(html, `Facture_${safeRef}.pdf`, {
      landscape: effOrient === "landscape",
      pageSize: tpl.paperSize,
      subFolder: day,
      silent: false,
      openAfterSave: true,
    });
    if (res?.ok) showToast(`PDF Facture #${inv.reference} enregistré !`);
    return;
  }

  const win = window.open("", "_blank");
  if (!win) return showToast("Autorisez les pop-ups pour télécharger le PDF.");
  win.document.open();
  win.document.write(html);
  win.document.close();
}

async function openAllDailyInvoicesPdf(dayStr) {
  const targetDay = dayStr || new Date().toISOString().slice(0, 10);
  const dayInvs = state.invoices
    .filter((i) => String(i.date || "").startsWith(targetDay) && i.statut !== "Annulée")
    .sort((a, b) => new Date(a.date || 0) - new Date(b.date || 0));
  const storeName = state.storeInfo?.nom || "CASACERAM";
  const totalCa = round2(dayInvs.reduce((s, i) => s + (Number(i.totalNet) || 0), 0));
  const totalRecu = round2(dayInvs.reduce((s, i) => s + (Number(i.montantPaye) || 0), 0));
  const blocks =
    dayInvs.length === 0
      ? `<div style="border:1px dashed #999;padding:24px;text-align:center;color:#555">Aucune facture émise pour le ${esc(targetDay)}.</div>`
      : dayInvs
          .map((inv, idx) => {
            const rows = [
              ...(inv.articles || []).map((a) => {
                const isP = a.isSoldByPiece || a.pricingUnit === "piece" || a.pricingUnit === "m2_piece";
                const qty = isPlintheCartonDimension(a.dimension)
                  ? `${a.cartons || 0} crt`
                  : isP
                  ? `${a.pieces || 0} pcs`
                  : `${a.cartons || 0} crt (${formatM2(a.m2Total)} m²)`;
                return `<tr><td>${esc(a.name)} ${a.dimension ? `(${esc(a.dimension)})` : ""}</td><td style="text-align:center">${esc(qty)}</td><td style="text-align:right;font-weight:700">${formatDa(a.sousTotal)}</td></tr>`;
              }),
              ...(inv.lignesLibres || []).map(
                (l) => `<tr><td>${esc(l.designation)}</td><td style="text-align:center">${esc(l.quantite)} ${esc(l.unite || "u")}</td><td style="text-align:right;font-weight:700">${formatDa(l.sousTotal)}</td></tr>`
              ),
            ].join("");
            return `<div class="inv-blk">
              <div class="inv-hdr"><span><strong>${idx + 1}. Facture #${esc(inv.reference)}</strong> • ${esc(inv.client?.nom || "Client Comptoir")}</span><span>${esc(formatDateTimeFr(inv.date))} • ${esc(inv.statut)}</span></div>
              <table><thead><tr><th>Article</th><th style="width:120px;text-align:center">Qté</th><th style="width:110px;text-align:right">Total</th></tr></thead><tbody>${rows}</tbody></table>
              <div class="inv-ftr"><span>Total Net : <strong>${formatDa(inv.totalNet)}</strong></span><span>Payé : <strong>${formatDa(inv.montantPaye)}</strong>${Number(inv.resteAPayer) > 0.01 ? ` | Reste : <strong>${formatDa(inv.resteAPayer)}</strong>` : ""}</span></div>
            </div>`;
          })
          .join("");

  const docHtml = `<!doctype html><html lang="fr"><head><meta charset="utf-8" /><title>Factures_Jour_${esc(targetDay)}</title>
<style>
  @page { size: A4 portrait; margin: 12mm; }
  * { box-sizing:border-box; }
  body { font-family: 'Segoe UI', Arial, Helvetica, sans-serif; color:#111; background:#fff; margin:0; padding:18px; font-size:12px; }
  .toolbar { display:flex; justify-content:space-between; align-items:center; padding:10px 14px; background:#f1f5f9; border:1px solid #cbd5e1; border-radius:8px; margin-bottom:14px; }
  .toolbar button { padding:8px 14px; background:#0f172a; color:#fff; border:none; border-radius:6px; font-weight:700; cursor:pointer; }
  .hdr { display:flex; justify-content:space-between; align-items:center; border-bottom:2px solid #111; padding-bottom:8px; margin-bottom:12px; }
  .inv-blk { border:1px solid #222; margin-bottom:10px; page-break-inside:avoid; }
  .inv-hdr { display:flex; justify-content:space-between; background:#f4f4f5; border-bottom:1px solid #222; padding:5px 9px; font-size:11.5px; }
  table { width:100%; border-collapse:collapse; }
  th, td { border-bottom:1px solid #e2e8f0; padding:4px 8px; font-size:11px; text-align:left; }
  th { font-size:10px; text-transform:uppercase; background:#fafafa; border-bottom:1px solid #999; }
  .inv-ftr { display:flex; justify-content:space-between; padding:5px 9px; background:#fafafa; border-top:1px solid #999; font-size:11.5px; }
  .grand { border:2px solid #111; padding:10px 12px; margin-top:12px; display:flex; justify-content:space-between; font-weight:900; font-size:14px; }
  @media print { .no-print { display:none !important; } body { padding:0; } }
</style></head><body>
  <div class="toolbar no-print">
    <span><strong>Factures_Jour_${esc(targetDay)}.pdf</strong> (${dayInvs.length} facture(s))</span>
    <button onclick="window.print()">🖨️ Enregistrer toutes les factures en PDF</button>
  </div>
  <div class="hdr">
    <div style="display:flex;align-items:center;gap:10px"><img src="./assets/casaceram-logo-wide.png" alt="CASACERAM" style="height:46px" onerror="this.style.display='none'" /><div><h2 style="margin:0">${esc(storeName)} — FACTURES DU ${esc(targetDay)}</h2><div style="font-size:11px;color:#555">Copie journalière complète des factures émises</div></div></div>
    <div style="text-align:right"><strong>${dayInvs.length} facture(s)</strong></div>
  </div>
  ${blocks}
  <div class="grand"><span>TOTAL JOURNÉE (${esc(targetDay)})</span><span>CA : ${formatDa(totalCa)} &nbsp;|&nbsp; Reçu : ${formatDa(totalRecu)}</span></div>
  ${isDesktopApp ? "" : `<script>window.onload=function(){setTimeout(function(){window.print();},180);};</script>`}
</body></html>`;

  if (isDesktopApp && typeof desktopApi?.saveHtmlPdf === "function") {
    const res = await desktopApi.saveHtmlPdf(docHtml, `Factures_Jour_${targetDay}.pdf`, {
      landscape: false,
      pageSize: "A4",
      subFolder: targetDay,
      silent: false,
      openAfterSave: true,
    });
    if (res?.ok) showToast(`PDF Factures du ${targetDay} enregistré !`);
    return;
  }

  const win = window.open("", "_blank");
  if (!win) return showToast("Autorisez les pop-ups pour télécharger le PDF du jour.");
  win.document.open();
  win.document.write(docHtml);
  win.document.close();
}

async function cancelInvoice(invoice) {
  const perms = getEffectivePermissions();
  if (!perms.canDeleteInvoices && !perms.canEditInvoices) return showToast("Permission requise pour annuler une facture.");
  if (invoice.statut === "Annulée") return showToast("Cette facture est déjà annulée.");
  const ok = await showConfirmDialog(
    `Annuler la facture #${invoice.reference} ?\nLe stock sera restitué, le solde client et la caisse seront ajustés, et la facture restera archivée comme « Annulée ».`,
    { title: "Annuler facture", confirmLabel: "Oui, annuler", danger: true }
  );
  if (!ok) {
    return;
  }

  const user = getCurrentUser();
  const plan = computeDeleteInvoicePlan({
    invoice,
    actorName: user.name,
    customers: state.customers,
  });

  const stamp = nowIso();
  const cancelledInvoice = {
    ...invoice,
    statut: "Annulée",
    montantPaye: 0,
    resteAPayer: 0,
    updatedAt: stamp,
  };

  if (state.mode === "local_preview") {
    state.invoices = state.invoices.map((i) => (i.id === invoice.id ? cancelledInvoice : i));
    if (!plan.alreadyCancelled) {
      state.products = state.products.map((p) => {
        const delta = plan.restoredStockDeltas[p.id];
        if (!delta) return p;
        lanSyncClient.recordStockAdjustment(p.id, "delta", delta);
        return { ...p, stock: p.stock + delta, updatedAt: stamp, stockUpdatedAt: stamp };
      });
      if (plan.updatedCustomer) {
        const cWithTs = { ...plan.updatedCustomer, updatedAt: stamp };
        state.customers = state.customers.map((c) => (c.id === cWithTs.id ? cWithTs : c));
        lanSyncClient.markCustomerDirty(cWithTs.id);
      }
      const paidAmt = round2(Number(invoice.montantPaye) || 0);
      if (paidAmt > 0.01 && !invoice.isAutonomousFreeOnly && !invoice.isDevis) {
        state.caisseMovements = [
          {
            id: makeId("caisse"),
            date: stamp,
            type: "sortie",
            motif: `Annulation Facture #${invoice.reference} (${invoice.client?.nom || "Comptoir"})`,
            montant: paidAmt,
            auteur: user.name || "Kader",
            magasin: invoice.magasin || "Depot",
            referenceFacture: invoice.reference,
          },
          ...state.caisseMovements,
        ];
      }
    }
    state.notifications = [
      {
        ...plan.notification,
        client: `[ANNULÉE] ${invoice.client?.nom || "Client Comptoir"}`,
        articlesSummary: `Facture #${invoice.reference} annulée par ${user.name || "Kader"} — stock & caisse restitués`,
      },
      ...state.notifications,
    ];
    scheduleDesktopSave(true);
    state.modal = null;
    showToast(`Facture #${invoice.reference} annulée (stock & solde restitués)`);
    render();
    return;
  }

  const cloudOk = await runCloudWrite(
    () => syncClient.upsertInvoice ? syncClient.upsertInvoice(cancelledInvoice) : syncClient.commitDeleteInvoiceBatch(invoice.id, plan),
    `Facture #${invoice.reference} annulée`
  );
  if (cloudOk) state.modal = null;
}

async function deleteInvoice(invoice) {
  const perms = getEffectivePermissions();
  if (!perms.canDeleteInvoices) return showToast("Permission suppression requise.");
  const isAlreadyCancelled = invoice.statut === "Annulée";
  const promptMsg = isAlreadyCancelled
    ? `Supprimer définitivement la facture annulée #${invoice.reference} de l'historique ?`
    : `Supprimer définitivement la facture #${invoice.reference} et restituer le stock & la caisse ?`;
  const ok = await showConfirmDialog(promptMsg, { title: "Supprimer facture", confirmLabel: "Supprimer", danger: true });
  if (!ok) return;

  const user = getCurrentUser();
  const plan = computeDeleteInvoicePlan({
    invoice,
    actorName: user.name,
    customers: state.customers,
  });

  if (state.mode === "local_preview") {
    const stamp = nowIso();
    state.invoices = state.invoices.filter((i) => i.id !== invoice.id);
    if (!plan.alreadyCancelled) {
      state.products = state.products.map((p) => {
        const delta = plan.restoredStockDeltas[p.id];
        if (!delta) return p;
        lanSyncClient.recordStockAdjustment(p.id, "delta", delta);
        return { ...p, stock: p.stock + delta, updatedAt: stamp, stockUpdatedAt: stamp };
      });
      if (plan.updatedCustomer) {
        const cWithTs = { ...plan.updatedCustomer, updatedAt: stamp };
        state.customers = state.customers.map((c) => (c.id === cWithTs.id ? cWithTs : c));
        lanSyncClient.markCustomerDirty(cWithTs.id);
      }
      const paidAmt = round2(Number(invoice.montantPaye) || 0);
      if (paidAmt > 0.01 && !invoice.isAutonomousFreeOnly && !invoice.isDevis) {
        state.caisseMovements = [
          {
            id: makeId("caisse"),
            date: stamp,
            type: "sortie",
            motif: `Suppression Facture #${invoice.reference} (${invoice.client?.nom || "Comptoir"})`,
            montant: paidAmt,
            auteur: user.name || "Kader",
            magasin: invoice.magasin || "Depot",
            referenceFacture: invoice.reference,
          },
          ...state.caisseMovements,
        ];
      }
    }
    state.notifications = [plan.notification, ...state.notifications];
    scheduleDesktopSave(true);
    state.modal = null;
    showToast(isAlreadyCancelled ? "Facture annulée supprimée" : "Facture supprimée & stock restitué");
    render();
    return;
  }

  const cloudOk = await runCloudWrite(
    () => syncClient.commitDeleteInvoiceBatch(invoice.id, plan),
    "Facture supprimée & stock restitué"
  );
  if (cloudOk) state.modal = null;
}

async function requestDepotDispo(product) {
  const user = getCurrentUser();
  const site = state.settings.activeStore || user.magasin || "Depot Remchi";
  const m2Stock = Math.max(0, product.stock) * product.m2Carton;
  const notif = {
    id: makeId("notif"),
    invoiceId: product.id,
    reference: `[DISPO] ${product.name}`.slice(0, 60),
    date: nowIso(),
    vendeur: user.name,
    magasin: site,
    client: `Demande Dispo Dépôt • ${product.usine}`,
    clientTel: "",
    totalNet: product.prix,
    m2Total: round2(m2Stock),
    cartonsTotal: Math.max(0, product.stock),
    articlesSummary: `Vérification dépôt demandée par ${user.name} (${site}) pour ${product.name} (${product.dimension}) — Stock actuel: ${product.stock} ctn (${formatM2(m2Stock)} m²)`,
    read: false,
  };
  state.knownNotifIds.add(notif.id);
  if (state.mode === "local_preview") {
    state.notifications = [notif, ...state.notifications];
    showToast("Dispo Dépôt enregistrée");
    render();
    return;
  }
  await runCloudWrite(() => syncClient.createNotification(notif), `Dispo Dépôt envoyée (${product.name})`);
}

function resolveArticleFinancials(a) {
  const pieceOnly = isPieceOnlyProduct(a) || (Number(a.cartons || 0) === 0 && Number(a.pieces || 0) > 0);
  const cartons = Math.max(0, Math.trunc(Number(a.cartons) || 0));
  const pieces = Math.max(0, Math.trunc(Number(a.pieces) || 0));
  const m2Ctn = Math.max(0.01, Number(a.m2Carton) || 1);
  const m2Main = cartons > 0 ? round2(cartons * m2Ctn) : 0;
  const prixM2 = Math.max(0, Number(a.prixUnitaire) || 0);
  const prixPc =
    Number(a.prixPiece) > 0
      ? Number(a.prixPiece)
      : pieceOnly
      ? prixM2
      : Math.round(prixM2 * (m2Ctn / Math.max(1, Number(a.pcs) || 1)));
  const cartonsTotalDa = cartons > 0 ? round2(m2Main * prixM2) : 0;
  const piecesTotalDa = pieces > 0 ? round2(pieces * prixPc) : 0;
  const sousTotal = round2(cartonsTotalDa + piecesTotalDa);
  return {
    pieceOnly,
    cartons,
    pieces,
    m2Ctn,
    m2Main,
    prixM2,
    prixPc,
    cartonsTotalDa,
    piecesTotalDa,
    sousTotal,
    hasPieceBranch: cartons > 0 && pieces > 0,
  };
}

function buildWhatsAppInvoiceText(invoice, store, printMode = "complet") {
  const hidePrices = printMode === "bon_depot" || Boolean(invoice.hidePrices);
  const simpleClient = printMode === "client_simple";
  const lines = [
    `*${store.nom} — ${hidePrices ? "Bon Dépôt" : "Facture"} #${invoice.reference}*`,
    `📅 ${formatDateTimeFr(invoice.date)} | 🏪 ${invoice.magasin || "Depot"}`,
    `👤 Client: ${invoice.client?.nom || "Comptoir"} ${invoice.client?.tel ? `(${invoice.client.tel})` : ""}`,
    `---`,
  ];
  for (const a of invoice.articles || []) {
    const f = resolveArticleFinancials(a);
    const desig = formatCleanInvoiceDesignation(a);
    if (f.pieceOnly) {
      lines.push(`• ${desig}: ${f.pieces} pc${hidePrices ? "" : ` × ${formatDa(f.prixPc)} = ${formatDa(f.piecesTotalDa)}`}`);
    } else if (simpleClient) {
      lines.push(`• ${desig}: ${formatM2(f.m2Main)} m²${hidePrices ? "" : ` = ${formatDa(f.cartonsTotalDa)}`}`);
      if (f.hasPieceBranch) {
        lines.push(`   ↳ + ${f.pieces} pc × ${formatDa(f.prixPc)} = ${formatDa(f.piecesTotalDa)}`);
      }
    } else {
      lines.push(
        `• ${desig}: ${f.cartons} crt (${formatM2(f.m2Ctn)} m²/crt) = ${formatM2(f.m2Main)} m²${
          hidePrices ? "" : ` = ${formatDa(f.cartonsTotalDa)}`
        }`
      );
      if (f.hasPieceBranch) {
        lines.push(`   ↳ + ${f.pieces} pc${hidePrices ? "" : ` × ${formatDa(f.prixPc)} = ${formatDa(f.piecesTotalDa)}`}`);
      }
    }
  }
  for (const l of invoice.lignesLibres || []) {
    lines.push(`• ${l.designation} x${l.quantite} ${l.unite || ""}${hidePrices ? "" : ` = ${formatDa(l.sousTotal)}`}`);
  }
  lines.push(
    hidePrices ? "Bon Dépôt — Quantités uniquement (Sans Prix)" : `*TOTAL NET: ${formatDa(invoice.totalNet)}* (${invoice.statut})`
  );
  return lines.filter(Boolean).join("\n");
}

function renderInvoicePhotoBlob(invoice, store, printMode = "complet") {
  const mode = printMode || (invoice.hidePrices ? "bon_depot" : "complet");
  const hidePrices = mode === "bon_depot";
  const simpleClient = mode === "client_simple";
  const articles = invoice.articles || [];
  const libres = invoice.lignesLibres || [];

  const rows = [];
  for (const a of articles) {
    const f = resolveArticleFinancials(a);
    rows.push({
      isBranch: false,
      title: formatCleanInvoiceDesignation(a),
      m2Ctn: f.pieceOnly ? "" : `${formatM2(f.m2Ctn)}`,
      qty: f.pieceOnly ? `${f.pieces} pc` : `${f.cartons} crt`,
      surface: f.pieceOnly ? "" : `${formatM2(f.m2Main)} m²`,
      simpleQty: f.pieceOnly ? `${f.pieces} pc` : `${formatM2(f.m2Main)} m²`,
      pu: f.pieceOnly ? `${formatDa(f.prixPc)}/pc` : `${formatDa(f.prixM2)}/m²`,
      total: formatDa(f.pieceOnly ? f.piecesTotalDa : f.cartonsTotalDa),
    });
    if (f.hasPieceBranch) {
      rows.push({
        isBranch: true,
        title: `↳ + ${f.pieces} pc (pièces détachées)`,
        m2Ctn: "",
        qty: `${f.pieces} pc`,
        surface: "",
        simpleQty: `${f.pieces} pc`,
        pu: `${formatDa(f.prixPc)}/pc`,
        total: formatDa(f.piecesTotalDa),
      });
    }
  }
  for (const l of libres) {
    const hasCartons = Number(l.cartons) > 0 && Number(l.m2Carton) > 0;
    rows.push({
      isBranch: false,
      title: l.designation,
      m2Ctn: hasCartons ? formatM2(l.m2Carton) : "",
      qty: hasCartons ? `${l.cartons} crt` : `${l.quantite} ${l.unite || ""}`,
      surface: hasCartons ? `${formatM2(l.quantite)} m²` : "",
      simpleQty: hasCartons ? `${formatM2(l.quantite)} m²` : `${l.quantite} ${l.unite || ""}`,
      pu: formatDa(l.prixUnitaire),
      total: formatDa(l.sousTotal),
    });
  }

  const width = 940;
  const headerH = 210;
  const rowH = 48;
  const footerH = 165;
  const height = headerH + 46 + Math.max(1, rows.length) * rowH + footerH;

  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext("2d");

  ctx.fillStyle = "#FFFFFF";
  ctx.fillRect(0, 0, width, height);

  ctx.fillStyle = "#0F172A";
  ctx.fillRect(0, 0, width, 112);

  ctx.fillStyle = "#FFFFFF";
  ctx.font = "900 30px sans-serif";
  ctx.fillText(store.nom || "CASACERAM", 32, 48);
  ctx.fillStyle = "#CBD5E1";
  ctx.font = "bold 15px sans-serif";
  ctx.fillText((store.adresse || "").slice(0, 72), 32, 74);
  ctx.fillText(`Tél: ${store.tel || ""}${store.tel2 ? " / " + store.tel2 : ""}`, 32, 96);

  ctx.textAlign = "right";
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "900 24px monospace";
  ctx.fillText(`${hidePrices ? "BON DÉPÔT" : "FACTURE"} #${invoice.reference}`, width - 32, 48);
  ctx.font = "bold 15px sans-serif";
  ctx.fillStyle = "#67E8F9";
  ctx.fillText(formatDateTimeFr(invoice.date), width - 32, 74);
  ctx.fillStyle = "#FFFFFF";
  ctx.fillText(`${invoice.magasin || "Depot"} • ${invoice.vendeur || "Kader"}`, width - 32, 96);
  ctx.textAlign = "left";

  // Client strip
  ctx.fillStyle = "#F1F5F9";
  ctx.fillRect(28, 126, width - 56, 66);
  ctx.strokeStyle = "#0F172A";
  ctx.lineWidth = 2;
  ctx.strokeRect(28, 126, width - 56, 66);
  ctx.fillStyle = "#000000";
  ctx.font = "900 18px sans-serif";
  ctx.fillText(`Client : ${invoice.client?.nom || "Client Comptoir"}${invoice.client?.tel ? " (" + invoice.client.tel + ")" : ""}`, 44, 155);
  ctx.fillStyle = "#1E293B";
  ctx.font = "bold 14px sans-serif";
  ctx.fillText(`Statut : ${invoice.statut || ""} (${invoice.modePaiement || ""})`, 44, 180);

  // Table header
  let y = headerH;
  ctx.fillStyle = "#0F172A";
  ctx.fillRect(28, y, width - 56, 40);
  ctx.fillStyle = "#FFFFFF";
  ctx.font = "900 14px sans-serif";
  ctx.fillText("DÉSIGNATION", 40, y + 25);
  if (!simpleClient) {
    ctx.fillText("m²/crt", 420, y + 25);
    ctx.fillText("QTÉ", 505, y + 25);
    ctx.fillText("SURFACE", 595, y + 25);
    if (!hidePrices) {
      ctx.textAlign = "right";
      ctx.fillText("P.U", 775, y + 25);
      ctx.fillText("TOTAL", width - 40, y + 25);
      ctx.textAlign = "left";
    }
  } else {
    ctx.textAlign = "right";
    ctx.fillText("QTÉ VENDUE (m² / pc)", width - 40, y + 25);
    ctx.textAlign = "left";
  }
  y += 42;

  rows.forEach((r, idx) => {
    if (r.isBranch) {
      ctx.fillStyle = "#EEF2FF";
      ctx.fillRect(28, y, width - 56, rowH);
    } else if (idx % 2 === 1) {
      ctx.fillStyle = "#F8FAFC";
      ctx.fillRect(28, y, width - 56, rowH);
    }
    ctx.fillStyle = r.isBranch ? "#4C1D95" : "#000000";
    ctx.font = r.isBranch ? "900 15px sans-serif" : "900 16px sans-serif";
    ctx.fillText(String(r.title || "").slice(0, simpleClient ? 56 : 42), r.isBranch ? 56 : 40, y + 30);

    ctx.fillStyle = "#000000";
    ctx.font = "900 15px monospace";
    if (!simpleClient) {
      ctx.fillText(r.m2Ctn, 420, y + 30);
      ctx.fillText(r.qty, 505, y + 30);
      ctx.fillText(r.surface, 595, y + 30);
      if (!hidePrices) {
        ctx.textAlign = "right";
        ctx.font = "bold 14px monospace";
        ctx.fillText(r.pu, 775, y + 30);
        ctx.font = "900 16px monospace";
        ctx.fillText(r.total, width - 40, y + 30);
        ctx.textAlign = "left";
      }
    } else {
      ctx.textAlign = "right";
      ctx.font = "900 17px monospace";
      ctx.fillText(r.simpleQty || r.surface || r.qty, width - 40, y + 30);
      ctx.textAlign = "left";
    }
    ctx.strokeStyle = "#CBD5E1";
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(28, y + rowH);
    ctx.lineTo(width - 28, y + rowH);
    ctx.stroke();
    y += rowH;
  });

  // Footer
  y += 16;
  ctx.strokeStyle = "#0F172A";
  ctx.lineWidth = 2.5;
  ctx.strokeRect(28, y, width - 56, 124);
  const totalM2 = articles.reduce((s, a) => s + resolveArticleFinancials(a).m2Main, 0);
  ctx.fillStyle = "#000000";
  ctx.font = "900 17px sans-serif";
  ctx.fillText(`Surface totale : ${formatM2(totalM2)} m²`, 44, y + 34);
  ctx.font = "bold 14px sans-serif";
  ctx.fillStyle = "#1E293B";
  ctx.fillText(`Opérateur : ${invoice.vendeur || "Kader"} • Depot`, 44, y + 62);
  ctx.fillText("☐ Livraison Complète    ☐ Livraison Partielle", 44, y + 94);

  if (!hidePrices) {
    ctx.textAlign = "right";
    ctx.fillStyle = "#000000";
    ctx.font = "900 24px monospace";
    ctx.fillText(`TOTAL NET : ${formatDa(invoice.totalNet)}`, width - 44, y + 40);
    ctx.font = "bold 16px monospace";
    ctx.fillStyle = "#047857";
    ctx.fillText(`Payé (${invoice.modePaiement || ""}) : ${formatDa(invoice.montantPaye)}`, width - 44, y + 72);
    if (Number(invoice.resteAPayer || 0) > 0.01) {
      ctx.fillStyle = "#DC2626";
      ctx.fillText(`Reste (Solde) : ${formatDa(invoice.resteAPayer)}`, width - 44, y + 102);
    }
    ctx.textAlign = "left";
  }

  return new Promise((resolve) => canvas.toBlob((blob) => resolve(blob), "image/png"));
}

function triggerPngDownload(blob, filename) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = filename;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 4000);
}

async function sendInvoicePhotoToBureauWhatsApp(invoice, phoneDigits, { downloadOnly = false, printMode = "complet" } = {}) {
  const store = state.storeInfo;
  const blob = await renderInvoicePhotoBlob(invoice, store, printMode);
  if (blob) {
    if (downloadOnly) {
      triggerPngDownload(blob, `Facture_${invoice.reference}.png`);
      showToast(`Photo PNG Facture #${invoice.reference} téléchargée !`);
      return;
    }
    let copied = false;
    if (typeof navigator !== "undefined" && navigator.clipboard && window.ClipboardItem) {
      try {
        await navigator.clipboard.write([new ClipboardItem({ "image/png": blob })]);
        copied = true;
      } catch {}
    }
    if (!copied) {
      triggerPngDownload(blob, `Facture_${invoice.reference}.png`);
    }
    showToast(
      copied
        ? "Photo facture copiée ! Collez (Ctrl+V) dans WhatsApp Web."
        : "Photo facture téléchargée — joignez-la dans WhatsApp Web."
    );
  }

  const targetDigits = phoneDigits || "213676754124";
  const url = `https://wa.me/${targetDigits}`;
  window.open(url, "_blank", "noopener");

  state.invoices = state.invoices.map((i) => (i.id === invoice.id ? { ...i, whatsappSentBeforePrint: true } : i));
  if (state.modal?.snapshot && state.modal.snapshot.id === invoice.id) {
    state.modal.snapshot.whatsappSentBeforePrint = true;
  }
  if (state.mode !== "local_preview") {
    await runCloudWrite(() => syncClient.markInvoiceWhatsappSent(invoice.id));
  }
  renderModal();
}

function openWhatsAppInvoice(invoice, phoneDigits) {
  return sendInvoicePhotoToBureauWhatsApp(invoice, phoneDigits);
}

async function exportJsonBackup() {
  const payload = buildDesktopDbSnapshot();
  if (isDesktopApp) {
    const res = await desktopApi.exportBackup(payload);
    if (res?.ok) {
      showToast("Sauvegarde JSON enregistrée sur Windows !");
    }
    return;
  }
  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: "application/json" });
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = `casaceram_backup_${new Date().toISOString().slice(0, 10)}.json`;
  a.click();
  URL.revokeObjectURL(a.href);
  showToast("Sauvegarde JSON téléchargée");
}

// --- Rendering ---

function render() {
  const root = document.getElementById("app-root");
  if (!root) return;

  if (state.mode === "setup") {
    root.innerHTML = renderFirebaseSetupScreen();
    bindSetupHandlers();
    renderModal();
    renderDrawer();
    renderToast();
    return;
  }

  if (state.mode === "auth") {
    root.innerHTML = renderGoogleLoginScreen();
    bindGoogleLoginHandlers();
    renderModal();
    renderDrawer();
    renderToast();
    return;
  }

  if (state.isPinLocked) {
    root.innerHTML = renderPinLockScreen();
    bindPinLockHandlers();
    renderModal();
    renderDrawer();
    renderToast();
    return;
  }

  const user = getCurrentUser();
  const perms = getEffectivePermissions();
  const unreadNotifs = state.notifications.filter((n) => !n.read).length;

  const lan = state.lanSync || {};
  const lanLabel =
    lan.status === "connected"
      ? `SYNCHRO IP • ${lan.deviceName || "Téléphone"}`
      : lan.status === "connecting"
      ? "CONNEXION TÉLÉPHONE..."
      : lan.status === "error"
      ? "SYNCHRO HORS LIGNE"
      : "SYNCHRO TÉLÉPHONE (IP + CODE)";

  root.innerHTML = `
    <div class="app-shell ${state.sidebarCollapsed ? "sidebar-collapsed" : ""}">
      <header class="topbar">
        <div class="topbar-brand">
          <button id="toggle-sidebar-btn" class="btn btn-secondary btn-sm" title="Réduire / Agrandir le menu" style="min-width:34px;padding:0 8px">☰</button>
          <div class="brand-mark">
            <img src="./assets/casaceram-logo.png" alt="Casaceram" style="width:100%;height:100%;object-fit:contain;border-radius:7px" onerror="this.remove();this.parentElement.textContent='CC'" />
          </div>
          <div>
            <div class="brand-title">Casaceram <span style="font-weight:900;background:#ffccf2;color:#00033d;font-size:11px;padding:2px 8px;border-radius:999px;letter-spacing:0.4px;vertical-align:middle">1.1</span></div>
            <div class="brand-sub">Logiciel Showroom &amp; Dépôt • Synchro Instantanée Téléphone ↔ PC</div>
          </div>
        </div>

        <div class="topbar-actions">
          <button id="top-lan-sync-pill" class="sync-pill ${esc(lan.status || "disconnected")}" title="Synchroniser en direct avec votre téléphone via IP + Code (Hotspot / Wi-Fi local)">
            <span class="sync-dot"></span>
            <span class="sync-pill-text">📡 ${esc(lanLabel)}</span>
          </button>

          <button id="top-fullscreen-btn" class="btn btn-secondary btn-sm" title="Basculer Plein Écran (F11)">⛶ Plein écran</button>

          <button id="top-notif-btn" class="btn btn-secondary btn-sm" title="Alertes Dépôt">
            🔔${unreadNotifs > 0 ? ` <span class="nav-badge" style="margin-left:2px">${unreadNotifs}</span>` : ""}
          </button>

          <div class="chip" style="padding:6px 11px;font-size:12px;background:rgba(255,255,255,0.18);color:#ffffff;border:1px solid rgba(255,204,242,0.6)">
            👤 Kader • ADMIN
          </div>
        </div>
      </header>

      <aside class="sidebar">
        ${TAB_META.filter((t) => perms.allowedTabs.includes(t.id))
          .map(
            (t) => `
          <button class="nav-btn ${state.activeTab === t.id ? "active" : ""}" data-tab="${t.id}" title="${esc(t.label)}">
            <span style="font-size:16px">${t.icon}</span>
            <span class="nav-btn-label">${esc(t.label)}</span>
          </button>`
          )
          .join("")}

        <div class="sidebar-footer">
          <div class="sidebar-footer-text" style="font-size:12px;color:var(--ink-muted)">
            <div>📦 ${state.products.length} articles • 🧾 ${state.invoices.length} fact.</div>
          </div>
          <button id="sidebar-lan-sync-btn" class="btn btn-primary btn-sm" title="Synchronisation Téléphone Hotspot/LAN">
            <span>📡</span><span class="sidebar-footer-text">Synchro Téléphone</span>
          </button>
          ${
            isDesktopApp
              ? `<button id="sidebar-open-folder-btn" class="btn btn-secondary btn-sm" title="Dossier Données">
                  <span>📁</span><span class="sidebar-footer-text">Dossier Données</span>
                </button>`
              : ""
          }
        </div>
      </aside>

      <main class="main-area">
        ${
          state.cloudError
            ? `<div class="alert-banner error">
                <span>⚠️ ${esc(state.cloudError)}</span>
                <button id="dismiss-cloud-err" class="btn btn-secondary btn-sm">Fermer</button>
              </div>`
            : ""
        }
        ${renderActiveTab()}
      </main>
    </div>
  `;

  bindAppShellHandlers();
  bindActiveTabHandlers();
  renderModal();
  renderDrawer();
  renderToast();
  if (typeof window.__casaceramHideSplash === "function") {
    window.__casaceramHideSplash();
  }
  scheduleDesktopSave(false, { skipLanPush: true });
}

function renderFirebaseSetupScreen() {
  return `
    <div class="auth-screen">
      <div class="auth-card">
        <div class="brand" style="margin-bottom:18px">
          <div class="brand-mark">CR</div>
          <div>
            <div class="brand-title" style="color:var(--ink-primary);font-size:20px">Casaceram 1.1 — Version Navigateur PC</div>
            <div class="brand-sub" style="color:var(--ink-muted)">Synchronisation temps réel avec l'application Android</div>
          </div>
        </div>

        <div class="alert-banner info" style="margin-bottom:16px">
          <span>Projet Firebase lié : <strong class="mono">${FIREBASE_PROJECT_ID}</strong></span>
        </div>

        <div style="background:var(--bg-canvas);border:1px solid var(--border);border-radius:12px;padding:14px;margin-bottom:16px;font-size:13px">
          <strong>Configuration en 2 étapes (une seule fois sur ce PC) :</strong>
          <ol style="margin:8px 0 6px;padding-left:18px;color:var(--ink-secondary)">
            <li>Ouvrez les paramètres Firebase du projet <code>${FIREBASE_PROJECT_ID}</code> et ajoutez une app <strong>Web (&lt;/&gt;)</strong> si ce n'est pas encore fait.</li>
            <li>Copiez le bloc <code>const firebaseConfig = { ... }</code> et collez-le ci-dessous.</li>
          </ol>
          <a href="https://console.firebase.google.com/project/${FIREBASE_PROJECT_ID}/settings/general" target="_blank" rel="noopener" class="btn btn-secondary btn-sm" style="text-decoration:none;margin-top:4px">
            Ouvrir Firebase Console (${FIREBASE_PROJECT_ID}) ↗
          </a>
        </div>

        <label class="field-label" for="fb-config-input">Coller firebaseConfig (JS ou JSON)</label>
        <textarea id="fb-config-input" class="textarea mono" rows="7" placeholder='const firebaseConfig = {\n  apiKey: "...",\n  authDomain: "${FIREBASE_PROJECT_ID}.firebaseapp.com",\n  projectId: "${FIREBASE_PROJECT_ID}",\n  ...\n};'>${
          state.firebaseConfig ? esc(JSON.stringify(state.firebaseConfig, null, 2)) : ""
        }</textarea>
        <div id="fb-config-err" style="color:var(--rose);font-size:12.5px;font-weight:700;margin-top:6px"></div>

        <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:16px">
          <button id="save-fb-config-btn" class="btn btn-primary" style="flex:1">Enregistrer &amp; Connecter Google</button>
          <button id="enter-local-preview-btn" class="btn btn-secondary">Aperçu Hors-Ligne</button>
        </div>
      </div>
    </div>
  `;
}

function renderGoogleLoginScreen() {
  return `
    <div class="auth-screen">
      <div class="auth-card">
        <div class="brand" style="margin-bottom:16px">
          <div class="brand-mark">CR</div>
          <div>
            <div class="brand-title" style="color:var(--ink-primary);font-size:20px">Connexion Cloud CASACERAM</div>
            <div class="brand-sub" style="color:var(--ink-muted)">Projet : ${esc(state.firebaseConfig?.projectId || FIREBASE_PROJECT_ID)}</div>
          </div>
        </div>

        <p style="color:var(--ink-secondary);margin-top:0">
          Connectez-vous avec <strong>le même compte Google que sur vos appareils Android</strong> pour retrouver en direct tout votre stock, vos factures, vos clients, votre caisse et les alertes dépôt.
        </p>

        ${
          state.cloudError
            ? `<div class="alert-banner error" style="margin-bottom:14px"><span>${esc(state.cloudError)}</span></div>`
            : ""
        }

        <div style="display:flex;flex-direction:column;gap:10px;margin-top:18px">
          <button id="google-signin-btn" class="btn btn-primary" style="min-height:46px;font-size:15px">
            Se connecter avec Google (En Ligne)
          </button>
          <div style="display:flex;gap:10px">
            <button id="edit-fb-config-btn" class="btn btn-secondary" style="flex:1">Modifier Config Firebase</button>
            <button id="enter-local-preview-btn" class="btn btn-secondary" style="flex:1">Aperçu Local</button>
          </div>
        </div>
      </div>
    </div>
  `;
}

function renderPinLockScreen() {
  const users = state.staffUsers.filter((u) => u.active !== false);
  return `
    <div class="auth-screen">
      <div class="auth-card">
        <div class="brand" style="margin-bottom:16px">
          <div class="brand-mark">🔐</div>
          <div>
            <div class="brand-title" style="color:var(--ink-primary);font-size:19px">Poste Verrouillé — Choix Opérateur</div>
            <div class="brand-sub" style="color:var(--ink-muted)">Sélectionnez votre profil et entrez votre code PIN</div>
          </div>
        </div>

        <div class="pin-grid">
          ${users
            .map(
              (u) => `
            <button class="pin-user-btn ${state.selectedPinUserId === u.id ? "selected" : ""}" data-pin-user="${esc(u.id)}">
              <div style="font-weight:800">${esc(u.name)}</div>
              <div style="font-size:11.5px;color:var(--ink-secondary)">${esc(u.role.toUpperCase())} • ${esc(u.magasin)}</div>
            </button>`
            )
            .join("")}
        </div>

        <label class="field-label" for="pin-input">Code PIN</label>
        <input id="pin-input" type="password" inputmode="numeric" class="input mono" placeholder="Ex: 1234" autofocus />
        ${
          state.pinError
            ? `<div style="color:var(--rose);font-weight:700;font-size:12.5px;margin-top:6px">${esc(state.pinError)}</div>`
            : ""
        }
        <button id="pin-unlock-btn" class="btn btn-primary" style="width:100%;margin-top:14px;min-height:44px">
          Déverrouiller Session
        </button>
      </div>
    </div>
  `;
}

function renderActiveTab() {
  switch (state.activeTab) {
    case "pos":
      return renderPosTab();
    case "stock":
      return renderStockTab();
    case "zero_stock":
      return renderZeroStockTab();
    case "invoices":
      return renderInvoicesTab();
    case "dashboard":
      return renderDashboardTab();
    case "customers":
      return renderCustomersTab();
    case "suppliers":
      return renderSuppliersTab();
    case "caisse":
      return renderCaisseTab();
    case "users":
      return renderUsersTab();
    case "settings":
      return renderSettingsTab();
    case "calculator":
      return renderCalculatorTab();
    default:
      return renderPosTab();
  }
}

// --- Tab 1: POS (Vente & Panier) ---

function getFactoryBrandStyle(usineRaw) {
  const u = String(usineRaw || "").trim().toUpperCase();
  const mono = u.replace(/[^A-Z0-9]/g, "").slice(0, 2) || "US";
  if (u.includes("BCRAM") || u.includes("BCERAM")) return { bg: "#0f2c59", fg: "#fde047", border: "#facc15", mono: "BC" };
  if (u.includes("BORDJ")) return { bg: "#7c2d12", fg: "#fed7aa", border: "#fb923c", mono: "BJ" };
  if (u.includes("NOVA")) return { bg: "#064e3b", fg: "#6ee7b7", border: "#34d399", mono: "NV" };
  if (u.includes("BATI")) return { bg: "#4c1d95", fg: "#ddd6fe", border: "#a78bfa", mono: "BT" };
  if (u.includes("FCM")) return { bg: "#831843", fg: "#fbcfe8", border: "#f472b6", mono: "FC" };
  if (u.includes("NCM")) return { bg: "#164e63", fg: "#a5f3fc", border: "#22d3ee", mono: "NC" };
  if (u.includes("CMC")) return { bg: "#713f12", fg: "#fef08a", border: "#eab308", mono: "CM" };
  if (u.includes("ALCERAM")) return { bg: "#1e3a8a", fg: "#bfdbfe", border: "#60a5fa", mono: "AL" };
  if (u.includes("CORSO")) return { bg: "#14532d", fg: "#bbf7d0", border: "#4ade80", mono: "CR" };
  if (u.includes("CBM")) return { bg: "#581c87", fg: "#e9d5ff", border: "#c084fc", mono: "CB" };
  if (u.includes("ROYAL")) return { bg: "#78350f", fg: "#fde68a", border: "#f59e0b", mono: "RY" };
  return { bg: "#1e293b", fg: "#93c5fd", border: "#3b82f6", mono };
}

function renderFactoryBrandBadgeHtml(usineRaw) {
  const clean = String(usineRaw || "").trim();
  if (!clean || clean.toUpperCase() === "DIVERS" || clean.toUpperCase() === "USINE") return "";
  const st = getFactoryBrandStyle(clean);
  return `<span style="display:inline-flex;align-items:center;gap:4px;background:${st.bg};color:${st.fg};border:1.3px solid ${st.border};border-radius:6px;padding:1.5px 6px 1.5px 3px;font-size:10.5px;font-weight:900;letter-spacing:0.3px"><span style="background:${st.border};color:#0a0f1c;border-radius:4px;padding:0.5px 3.5px;font-size:9px;font-weight:900">${esc(st.mono)}</span>${esc(clean.toUpperCase())}</span>`;
}

function extractModelFamilyKey(p) {
  let raw = normalizeTextFr(p.name || "");
  const dimRegex = /\b\d{1,3}\s*[x×\/]\s*\d{1,3}\b/gi;
  raw = raw.replace(dimRegex, " ");
  const u = normalizeTextFr(canonicalDesktopUsine(p.usine) || "");
  if (u) raw = raw.replace(new RegExp(`\\b${u.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}\\b`, "gi"), " ");
  raw = raw.replace(/\b(plinthe|pleinthe|motif|decor|frise|frize|courdon|cordon|cuisine|douche|mosaique|mozaik|relief|3d|dessin|rectifie|brillant|mat|lisse|polie|extra|semi|facade|1er|choix|cc)\b/gi, " ");
  return raw.replace(/\s+/g, " ").trim() || normalizeTextFr(p.name || "");
}

function dimSortRank(dimension) {
  const d = normalizeDimensionKey(dimension || "").replace(/×/g, "/");
  if (d === "120/60" || d === "60/120") return 10;
  if (d === "80/80") return 20;
  if (d === "60/60") return 30;
  if (d === "45/90" || d === "90/45") return 40;
  if (d === "45/45") return 50;
  if (d === "30/65" || d === "65/30") return 60;
  if (d === "30/60" || d === "60/30") return 70;
  if (d === "25/60" || d === "60/25") return 80;
  if (d === "33/33" || d === "34/34") return 90;
  if (d === "30/30") return 100;
  if (d === "8/60" || d === "8/45" || d === "9/45" || d === "8/33") return 200;
  return 150;
}

function sortProductsList(list, sortKey) {
  const arr = [...list];
  const priceOf = (p) => (isPieceOnlyProduct(p) ? Number(p.prixPiece) || Number(p.prix) || 0 : Number(p.prix) || 0);
  if (!sortKey || sortKey === "default") {
    const modelFactory = new Map();
    for (const p of arr) {
      const u = isAccessoryProduct(p) ? "" : canonicalDesktopUsine(p.usine);
      if (u) {
        const key = extractModelFamilyKey(p);
        if (key && !modelFactory.has(key)) modelFactory.set(key, u);
      }
    }
    arr.sort((a, b) => {
      const fa = extractModelFamilyKey(a);
      const fb = extractModelFamilyKey(b);
      const ua = (isAccessoryProduct(a) ? "" : canonicalDesktopUsine(a.usine)) || modelFactory.get(fa) || "ZZZ";
      const ub = (isAccessoryProduct(b) ? "" : canonicalDesktopUsine(b.usine)) || modelFactory.get(fb) || "ZZZ";
      return (
        ua.localeCompare(ub, "fr") ||
        fa.localeCompare(fb, "fr") ||
        dimSortRank(a.dimension) - dimSortRank(b.dimension) ||
        String(a.name || "").localeCompare(String(b.name || ""), "fr")
      );
    });
  } else if (sortKey === "usine") {
    arr.sort(
      (a, b) =>
        (isAccessoryProduct(a) ? "ZZZ" : canonicalDesktopUsine(a.usine) || "ZZY").localeCompare(
          isAccessoryProduct(b) ? "ZZZ" : canonicalDesktopUsine(b.usine) || "ZZY",
          "fr"
        ) || String(a.name || "").localeCompare(String(b.name || ""), "fr")
    );
  } else if (sortKey === "dimension") {
    arr.sort(
      (a, b) =>
        normalizeDimensionKey(a.dimension || "ZZZ").localeCompare(normalizeDimensionKey(b.dimension || "ZZZ"), "fr", {
          numeric: true,
        }) || String(a.name || "").localeCompare(String(b.name || ""), "fr")
    );
  } else if (sortKey === "color") {
    arr.sort((a, b) => {
      const sa = resolveDesktopTileColorSpec(a)?.sortOrder ?? 99;
      const sb = resolveDesktopTileColorSpec(b)?.sortOrder ?? 99;
      return sa !== sb ? sa - sb : String(a.name || "").localeCompare(String(b.name || ""), "fr");
    });
  } else if (sortKey === "price_asc") {
    arr.sort((a, b) => priceOf(a) - priceOf(b));
  } else if (sortKey === "price_desc") {
    arr.sort((a, b) => priceOf(b) - priceOf(a));
  } else if (sortKey === "name") {
    arr.sort((a, b) => String(a.name || "").localeCompare(String(b.name || ""), "fr"));
  }
  return arr;
}

function renderPosTab() {
  const facets = computeDesktopCascadingFacets(state.products, {
    search: state.posSearch,
    usine: state.posUsine,
    dimension: state.posDimension,
    color: state.posColor,
    finitions: state.posFinitions,
    motifOnly: state.posMotifOnly,
  });

  const { usines, dims, colors, finitions, smartChips } = facets;
  const filtered = sortProductsList(facets.filtered, state.posSort);

  const hasActiveFilter =
    Boolean(state.posSearch.trim()) ||
    state.posUsine !== "Toutes" ||
    state.posDimension !== "Toutes" ||
    state.posColor !== "Toutes" ||
    state.posFinitions.length > 0 ||
    state.posMotifOnly;

  const cartBrut = round2(
    state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
      state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
  );
  const totalM2 = round2(state.cart.reduce((s, a) => s + resolveArticleFinancials(a).m2Main, 0));
  const totalCtn = state.cart.reduce((s, a) => s + (Number(a.cartons) || 0), 0);
  const totalPcs = state.cart.reduce((s, a) => s + (Number(a.pieces) || 0), 0);

  return `
    <div class="pos-layout">
      <div style="display:flex;flex-direction:column;gap:12px">
        <div class="pos-sticky-bar">
          <div style="display:flex;gap:8px;align-items:center;flex-wrap:wrap">
            <input id="pos-search-input" class="input" style="flex:1;min-width:210px" placeholder="🔍 Rechercher un modèle, dimension, usine ou couleur..." value="${esc(state.posSearch)}" />
            <select id="pos-sort-select" class="select" style="width:155px" title="Trier le catalogue">
              <option value="default" ${state.posSort === "default" ? "selected" : ""}>Tri : Défaut</option>
              <option value="usine" ${state.posSort === "usine" ? "selected" : ""}>Tri : Usine</option>
              <option value="price_asc" ${state.posSort === "price_asc" ? "selected" : ""}>Tri : Prix ↑</option>
              <option value="price_desc" ${state.posSort === "price_desc" ? "selected" : ""}>Tri : Prix ↓</option>
              <option value="dimension" ${state.posSort === "dimension" ? "selected" : ""}>Tri : Dimension</option>
              <option value="color" ${state.posSort === "color" ? "selected" : ""}>Tri : Couleur</option>
              <option value="name" ${state.posSort === "name" ? "selected" : ""}>Tri : Nom A → Z</option>
            </select>
            ${
              hasActiveFilter
                ? `<button id="pos-reset-filters-btn" class="btn btn-danger btn-sm">✕ Réinit. (${filtered.length})</button>`
                : `<span class="chip chip-ok mono">${filtered.length} articles</span>`
            }
          </div>

          <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap;margin-top:4px">
            <button type="button" class="filter-chip ${state.posOpenFilterCat === "dim" || state.posDimension !== "Toutes" ? "active" : ""}" data-pos-cat-tab="dim">
              📐 ${state.posDimension === "Toutes" ? "Format" : esc(state.posDimension)} ${state.posOpenFilterCat === "dim" ? "▲" : "▾"}
            </button>
            <button type="button" class="filter-chip ${state.posOpenFilterCat === "usine" || (state.posUsine !== "Toutes" && state.posUsine !== "ACCESSOIRES") ? "active" : ""}" data-pos-cat-tab="usine">
              🏭 ${state.posUsine === "Toutes" || state.posUsine === "ACCESSOIRES" ? "Usine" : esc(state.posUsine)} ${state.posOpenFilterCat === "usine" ? "▲" : "▾"}
            </button>
            <button type="button" class="filter-chip ${state.posOpenFilterCat === "color" || state.posColor !== "Toutes" ? "active" : ""}" data-pos-cat-tab="color">
              🎨 ${state.posColor === "Toutes" ? "Couleur" : esc(state.posColor)} ${state.posOpenFilterCat === "color" ? "▲" : "▾"}
            </button>
            <button type="button" class="filter-chip ${state.posOpenFilterCat === "fin" || state.posFinitions.length > 0 ? "fin-active" : ""}" data-pos-cat-tab="fin">
              ✨ ${state.posFinitions.length === 0 ? "Finition" : state.posFinitions.length === 1 ? esc(state.posFinitions[0]) : `Finition (${state.posFinitions.length})`} ${state.posOpenFilterCat === "fin" ? "▲" : "▾"}
            </button>
            <button type="button" id="pos-motif-only-btn" class="filter-chip ${state.posMotifOnly ? "fin-active" : ""}" title="Afficher uniquement les Motifs">
              🧩 Motifs ${state.posMotifOnly ? "✓" : ""}
            </button>
            <button type="button" class="filter-chip ${state.posUsine === "ACCESSOIRES" ? "active" : ""}" data-pos-usine="${state.posUsine === "ACCESSOIRES" ? "Toutes" : "ACCESSOIRES"}">
              🧰 Accessoires ${state.posUsine === "ACCESSOIRES" ? "✓" : ""}
            </button>
          </div>

          ${
            state.posOpenFilterCat === "dim"
              ? `<div class="filter-bands-panel" style="margin-top:6px">
                  <div class="filter-band-row">
                    <span class="filter-band-label">📐 Choisir un Format</span>
                    <div class="filter-band-chips">
                      ${dims
                        .map(
                          (d) => `<button class="filter-chip ${d === state.posDimension ? "active" : ""}" data-pos-dim="${esc(d)}">${esc(d)}</button>`
                        )
                        .join("")}
                    </div>
                  </div>
                </div>`
              : state.posOpenFilterCat === "usine"
              ? `<div class="filter-bands-panel" style="margin-top:6px">
                  <div class="filter-band-row">
                    <span class="filter-band-label">🏭 Choisir une Usine</span>
                    <div class="filter-band-chips">
                      ${usines
                        .map(
                          (u) => `<button class="filter-chip ${u === state.posUsine ? "active" : ""}" data-pos-usine="${esc(u)}">${u === "ACCESSOIRES" ? "🧰 Accessoires" : esc(u)}</button>`
                        )
                        .join("")}
                    </div>
                  </div>
                </div>`
              : state.posOpenFilterCat === "fin"
              ? `<div class="filter-bands-panel" style="margin-top:6px">
                  <div class="filter-band-row">
                    <span class="filter-band-label">✨ Finitions (multi-choix)</span>
                    <div class="filter-band-chips">
                      <button class="filter-chip ${state.posFinitions.length === 0 ? "fin-active" : ""}" data-pos-fin="Toutes">Toutes</button>
                      ${finitions
                        .map((f) => {
                          const isOn = state.posFinitions.includes(f);
                          return `<button class="filter-chip ${isOn ? "fin-active" : ""}" data-pos-fin="${esc(f)}">${isOn ? "✓ " : ""}${esc(f)}</button>`;
                        })
                        .join("")}
                    </div>
                  </div>
                </div>`
              : state.posOpenFilterCat === "color"
              ? `<div class="filter-bands-panel" style="margin-top:6px">
                  <div class="filter-band-row">
                    <span class="filter-band-label">🎨 Choisir une Couleur</span>
                    <div class="filter-band-chips">
                      ${colors
                        .map((c) => {
                          const cSpec = CASACERAM_COLOR_SPECS.find((s) => s.label === c);
                          return `<button class="filter-chip ${c === state.posColor ? "active" : ""}" data-pos-color="${esc(c)}">${
                            cSpec ? `<span class="filter-color-dot" style="background:${esc(cSpec.cardBg)}"></span>` : ""
                          }${esc(c)}</button>`;
                        })
                        .join("")}
                    </div>
                  </div>
                </div>`
              : ""
          }
        </div>

        <div class="product-grid">
          ${
            filtered.length === 0
              ? `<div class="card" style="grid-column:1/-1;text-align:center;color:var(--ink-muted);padding:32px">
                  <div style="margin-bottom:10px">Aucun produit ne correspond à ces filtres. Cliquez un jeton ci-dessus ou réinitialisez.</div>
                  <button id="pos-empty-reset-btn" class="btn btn-primary btn-sm">Afficher tout le catalogue</button>
                </div>`
              : filtered
                  .slice(0, 180)
                  .map((p) => {
                    const spec = resolveDesktopTileColorSpec(p);
                    const toneClass = spec ? (spec.isLightCard ? "tile-card-light" : "tile-card-dark") : "";
                    const cardStyle = spec
                      ? `background:${spec.cardBg};border-color:${spec.cardBorder};border-left-color:${spec.railColor};`
                      : "";
                    const isAcc = isAccessoryProduct(p);
                    const usineBadge = isAcc ? "" : canonicalDesktopUsine(p.usine) || p.usine || "";
                    const finList = parseProductFinitions(p);
                    const pieceOnly = isPieceOnlyProduct(p);
                    const noStock = isNoStockTrackedProduct(p);
                    const isPlCrt = isPlintheCartonDimension(p.dimension);
                    const dispPrice = pieceOnly ? Number(p.prixPiece) || Number(p.prix) || 0 : Number(p.prix) || 0;
                    const unitLbl = isPlCrt ? "/crt" : pieceOnly ? "/pc" : "/m²";
                    const stockVal = Math.max(0, Math.trunc(Number(p.stock) || 0));
                    const hasPhoto = isSafeImageDataUrl(p.image);
                    return `
              <div class="product-card ${toneClass}" style="${cardStyle};cursor:grab" draggable="true" data-drag-prod-id="${esc(p.id)}" data-open-calc="${esc(p.id)}" title="Cliquez pour calculer ou glissez vers le Panier à droite">
                ${hasPhoto ? `<img class="product-card-photo" src="${esc(p.image)}" alt="${esc(p.name)}" loading="lazy" draggable="false" />` : ""}
                <div class="swatch-row">
                  <div style="display:flex;align-items:center;gap:5px;flex-wrap:wrap">
                    <span class="swatch" style="background:${esc(spec?.railColor || p.color || "#94a3b8")}"></span>
                    ${isAcc ? `<span class="chip chip-warn" style="font-size:10px;padding:2px 7px">🧰 Accessoire</span>` : usineBadge ? renderFactoryBrandBadgeHtml(usineBadge) : ""}
                    ${spec ? `<span class="chip chip-neutral">${esc(spec.label)}</span>` : ""}
                  </div>
                  <div style="display:flex;gap:3px;flex-wrap:wrap;justify-content:flex-end">
                    ${finList.slice(0, 2).map((fl) => `<span class="chip chip-neutral" style="font-size:10px;padding:2px 7px">${esc(fl)}</span>`).join("")}
                  </div>
                </div>
                <div class="product-name">${esc(p.name)}</div>
                <div class="product-meta">
                  ${esc(p.dimension || "")}${
                      isPlCrt
                        ? " • Carton (20 pc/crt)"
                        : pieceOnly
                        ? " • Pièce (pc)"
                        : ` • ${formatM2(p.m2Carton)} m²/crt • ${p.pcs} pc/crt`
                    }
                </div>
                <div style="display:flex;justify-content:space-between;align-items:center;margin-top:auto;gap:6px">
                  <span class="product-price mono">${formatDa(dispPrice)}<span style="font-size:11px;font-weight:700;opacity:0.9">${unitLbl}</span></span>
                  <div style="display:flex;gap:4px;align-items:center">
                    ${!noStock ? `<span class="chip chip-neutral mono" style="font-size:10.5px;padding:2px 7px">Stk: ${stockVal}</span>` : ""}
                    ${isMotifProduct(p) ? `<span class="chip chip-violet" style="padding:2px 7px;font-size:10.5px">✨ MOTIF</span>` : ""}
                    <button type="button" class="btn btn-emerald btn-sm" data-quick-add-pos="${esc(p.id)}" title="Ajouter directement au panier (+1)" style="min-height:24px;padding:0 7px;font-size:11px;font-weight:900">+1 🛒</button>
                  </div>
                </div>
              </div>`;
                  })
                  .join("")
          }
        </div>
      </div>

      <aside class="cart-panel" id="pos-cart-dropzone">
        <div class="card-header" style="margin-bottom:0">
          <div>
            <h2 class="card-title" style="color:var(--ink-primary)">${state.editingInvoice ? `Modif. #${esc(state.editingInvoice.reference)}` : "Panier Vente"}</h2>
            <div id="cart-totals-sub" style="font-size:12.5px;color:var(--ink-accent);font-weight:800" class="mono">
              ${totalCtn} crt • ${formatM2(totalM2)} m²${totalPcs > 0 ? ` • +${totalPcs} pc` : ""}
            </div>
          </div>
          <div style="display:flex;gap:5px;flex-wrap:wrap">
            ${
              state.cart.length || state.freeLines.length
                ? `<button id="hold-cart-btn" class="btn btn-secondary btn-sm" title="Mettre ce panier en attente">⏸ Attente</button>`
                : ""
            }
            <button id="open-free-line-btn" class="btn btn-accent btn-sm" title="Article Libre guidé (hors stock &amp; hors caisse)">⚡ Article Libre</button>
            ${
              state.cart.length || state.freeLines.length || state.editingInvoice
                ? `<button id="clear-cart-btn" class="btn btn-danger btn-sm">Vider</button>`
                : ""
            }
          </div>
        </div>

        <div id="cart-drop-hint" style="display:none;background:var(--bg-elevated);border:2px dashed #0033ff;border-radius:10px;padding:10px;text-align:center;font-weight:900;color:var(--ink-accent);font-size:13px">
          ⬇️ Relâchez l'article ici pour l'ajouter directement au Panier
        </div>

        <div style="background:var(--bg-elevated);border:1.5px solid rgba(151,125,255,0.45);border-radius:11px;padding:7px 9px">
          <div style="font-size:10.5px;font-weight:900;color:var(--ink-accent);margin-bottom:5px;text-transform:uppercase">📍 Site / Magasin</div>
          <div style="display:flex;gap:5px;flex-wrap:nowrap">
            ${SITES.map(
              (site) => `<button class="filter-chip ${state.activeSaleSite === site ? "active" : ""}" data-pos-site="${esc(site)}" style="flex:1;justify-content:center">${site === "Depot" ? "🏭 Depot" : `🏪 ${esc(site.replace("Magasin ", ""))}`}</button>`
            ).join("")}
          </div>
        </div>

        ${(() => {
          const rankPrincipal = (c) => {
            const n = normalizeTextFr(c.nom || "");
            if (c.id === "c_showroom_ihab" || n.includes("ihab")) return 0;
            if (c.id === "c_showroom_zohir" || n.includes("zohir")) return 1;
            if (c.id === "c_rev_revendeur" || n.startsWith("rev")) return 2;
            return 3;
          };
          const favClients = state.customers
            .filter((c) => c.isFavorite || rankPrincipal(c) < 3)
            .sort((a, b) => rankPrincipal(a) - rankPrincipal(b) || String(a.nom || "").localeCompare(String(b.nom || ""), "fr"));
          const activeClient = state.customers.find((c) => c.id === state.selectedCartClientId) || null;
          return `
        <div class="fav-clients-bar">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:5px">
            <span style="font-size:10.5px;font-weight:900;color:var(--ink-accent);text-transform:uppercase">⭐ 4 Clients Principaux &amp; Favoris ${activeClient ? `• ${esc(activeClient.nom)}` : ""}</span>
            <button id="cart-manage-fav-clients-btn" style="font-size:11px;font-weight:800;color:#bae6fd;text-decoration:underline">+ Gérer favoris</button>
          </div>
          <div class="fav-clients-scroll">
            <button class="fav-client-chip ${!activeClient ? "active" : ""}" data-cart-fav-client="">👤 Client Comptoir</button>
            ${
              favClients.length === 0
                ? `<span style="font-size:11.5px;color:var(--ink-muted);padding:4px 6px">Étoilez vos clients (⭐) dans Clients pour les choisir ici en 1 clic</span>`
                : favClients
                    .map(
                      (c) => `<button class="fav-client-chip ${state.selectedCartClientId === c.id ? "active" : ""}" data-cart-fav-client="${esc(c.id)}" title="Solde : ${formatDa(c.dette)}">⭐ ${esc(c.nom)}${Number(c.dette) > 0.01 ? ` <span class="mono" style="opacity:0.9;font-size:10.5px">(${formatDa(c.dette)})</span>` : ""}</button>`
                    )
                    .join("")
            }
          </div>
        </div>`;
        })()}

        ${
          state.heldCarts.length > 0
            ? `<div class="held-carts-bar">
                <div style="font-size:11.5px;font-weight:900;color:#5b21b6">⏸ PANIERS EN ATTENTE (${state.heldCarts.length})</div>
                ${state.heldCarts
                  .map(
                    (h) => `
                  <div class="held-cart-item">
                    <div style="min-width:0;flex:1">
                      <div style="font-weight:800;color:var(--ink-primary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(h.label)}</div>
                      <div class="mono" style="font-size:11px;color:var(--ink-accent)">${formatDa(h.totalBrut)} • ${esc(formatDateTimeFr(h.createdAt).slice(11))}</div>
                    </div>
                    <button class="btn btn-emerald btn-sm" data-resume-hold="${esc(h.id)}">Reprendre</button>
                    <button class="btn btn-danger btn-sm" data-del-hold="${esc(h.id)}" style="padding:0 7px">✕</button>
                  </div>`
                  )
                  .join("")}
              </div>`
            : ""
        }

        <div class="cart-items-list">
          ${
            state.cart.length === 0 && state.freeLines.length === 0
              ? `<div style="text-align:center;padding:30px 12px;color:var(--ink-muted);font-size:13.5px;font-weight:600">Cliquez sur un carrelage à gauche pour calculer et l'ajouter au panier (vente possible même à stock 0).</div>`
              : ""
          }
          ${state.cart
            .map((c) => {
              const f = resolveArticleFinancials(c);
              return `
            <div class="cart-line">
              <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px">
                <strong style="font-size:14.5px;color:var(--ink-primary);line-height:1.3">${esc(formatCleanInvoiceDesignation(c))}</strong>
                <button class="btn btn-danger btn-sm" data-remove-cart="${esc(c.id)}" style="min-height:26px;padding:0 8px;flex-shrink:0">✕</button>
              </div>
              <div style="display:flex;justify-content:space-between;align-items:center;font-size:13px;color:var(--ink-secondary);gap:6px;flex-wrap:wrap">
                <span>
                  ${
                    f.pieceOnly
                      ? `<strong class="mono" style="font-size:14px;color:var(--ink-primary)">${f.pieces} pc</strong>`
                      : `<strong class="mono" style="font-size:14px;color:var(--ink-primary)">${f.cartons} crt</strong> <span data-cart-line-m2="${esc(c.id)}" style="color:var(--ink-accent);font-weight:800">(${formatM2(f.m2Main)} m²)</span>`
                  }
                </span>
                <div class="price-adjust-group" title="Saisissez le prix librement ou ajustez ±10 DA">
                  <button type="button" class="price-step-btn" data-cart-price-step="${esc(c.id)}:main:-10">−10</button>
                  <input type="text" inputmode="decimal" class="price-inline-input mono" data-cart-price-input="${esc(c.id)}:main" value="${f.pieceOnly ? f.prixPc : f.prixM2}" />
                  <button type="button" class="price-step-btn" data-cart-price-step="${esc(c.id)}:main:10">+10</button>
                  <span style="font-size:11px;color:var(--ink-muted);font-weight:800">${f.pieceOnly ? "/pc" : "/m²"}</span>
                </div>
                <strong class="mono" data-cart-line-total="${esc(c.id)}:main" style="color:var(--emerald);font-size:15px">${formatDa(f.pieceOnly ? f.piecesTotalDa : f.cartonsTotalDa)}</strong>
              </div>
              ${
                f.hasPieceBranch
                  ? `<div class="cart-piece-branch" style="flex-wrap:wrap;gap:6px">
                      <span>↳ <strong>+${f.pieces} pc</strong></span>
                      <div class="price-adjust-group">
                        <button type="button" class="price-step-btn" data-cart-price-step="${esc(c.id)}:piece:-10">−10</button>
                        <input type="text" inputmode="decimal" class="price-inline-input mono" data-cart-price-input="${esc(c.id)}:piece" value="${f.prixPc}" />
                        <button type="button" class="price-step-btn" data-cart-price-step="${esc(c.id)}:piece:10">+10</button>
                      </div>
                      <strong class="mono" data-cart-line-total="${esc(c.id)}:piece">${formatDa(f.piecesTotalDa)}</strong>
                    </div>`
                  : ""
              }
              <div style="display:flex;align-items:center;justify-content:space-between;gap:6px;margin-top:2px;flex-wrap:wrap">
                ${
                  f.pieceOnly
                    ? `<span style="font-size:11.5px;color:var(--ink-muted);font-weight:700">Article pièce (pc)</span>`
                    : `<label class="cart-m2-inline" title="Modifier le métrage par carton directement dans le panier">
                        <span style="font-size:11px;color:var(--ink-muted);font-weight:800">m²/crt:</span>
                        <input type="text" inputmode="decimal" class="cart-m2-input mono" data-cart-m2-input="${esc(c.id)}" value="${f.m2Ctn}" />
                      </label>`
                }
                <div style="display:flex;gap:6px">
                  <button class="btn btn-secondary btn-sm" data-cart-delta="${esc(c.id)}:-1">${f.pieceOnly ? "−1 pc" : "−1 crt"}</button>
                  <button class="btn btn-secondary btn-sm" data-cart-delta="${esc(c.id)}:+1">${f.pieceOnly ? "+1 pc" : "+1 crt"}</button>
                </div>
              </div>
            </div>`;
            })
            .join("")}
          ${state.freeLines
            .map(
              (l) => `
            <div class="cart-line" style="border-color:rgba(151,125,255,0.75);background:#282285">
              <div style="display:flex;justify-content:space-between;gap:6px;align-items:flex-start">
                <strong style="font-size:13.5px;color:var(--ink-primary);line-height:1.3">${esc(l.designation)}</strong>
                <div style="display:flex;gap:4px;align-items:center;flex-shrink:0">
                  <span class="chip chip-violet" style="font-size:10px;padding:1px 6px">HORS STOCK/CAISSE</span>
                  <button class="btn btn-danger btn-sm" data-remove-free="${esc(l.id)}" style="min-height:24px;padding:0 7px">✕</button>
                </div>
              </div>
              <div style="display:flex;justify-content:space-between;align-items:center;font-size:13px;color:var(--ink-secondary);gap:6px;flex-wrap:wrap">
                <strong class="mono">${l.quantite} ${esc(l.unite)}</strong>
                <div class="price-adjust-group">
                  <button type="button" class="price-step-btn" data-free-price-step="${esc(l.id)}:-10">−10</button>
                  <input type="text" inputmode="decimal" class="price-inline-input mono" data-free-price-input="${esc(l.id)}" value="${l.prixUnitaire}" />
                  <button type="button" class="price-step-btn" data-free-price-step="${esc(l.id)}:10">+10</button>
                </div>
                <strong class="mono" data-free-line-total="${esc(l.id)}" style="color:var(--emerald);font-size:14.5px">${formatDa(l.sousTotal)}</strong>
              </div>
            </div>`
            )
            .join("")}
        </div>

        <div style="border-top:2px solid rgba(151,125,255,0.45);padding-top:12px;display:flex;flex-direction:column;gap:10px">
          <div style="display:flex;justify-content:space-between;align-items:baseline">
            <span style="font-weight:900;color:var(--ink-primary);font-size:14.5px">Total Brut (${esc(state.activeSaleSite)})</span>
            <span id="cart-brut-live" class="mono" style="font-size:25px;font-weight:900;color:var(--ink-accent)">${formatDa(cartBrut)}</span>
          </div>
          <button id="open-checkout-btn" class="btn btn-primary" style="width:100%;min-height:48px;font-size:15.5px" ${
            state.cart.length === 0 && state.freeLines.length === 0 ? "disabled" : ""
          }>
            ${state.editingInvoice ? "Enregistrer Modifications" : `Valider &amp; Facturer • ${esc(state.activeSaleSite)} (F12)`}
          </button>
        </div>
      </aside>
    </div>
  `;
}

// --- Tab 2: Stock & Catalogue (Catégories d'Usines -> Carreaux Produits façon Vente + Saisie Qté Réelle) ---

function renderStockTab() {
  const ACCESSORY_CAT_LABEL = "ACCESSOIRES (Plinthes, Frises, Courdons)";
  const activeFactory = state.stockSelectedFactory;
  const hasSearchOrSubfilter =
    Boolean(state.stockSearch.trim()) ||
    state.stockDimension !== "Toutes" ||
    state.stockFinitions.length > 0 ||
    state.stockMotifOnly;

  const showFactoryCategories = !activeFactory && !hasSearchOrSubfilter;

  const trackedProducts = state.products.filter((p) => !isNoStockTrackedProduct(p));
  const totalCartonsInStock = trackedProducts.reduce((s, p) => s + Math.max(0, Math.trunc(Number(p.stock) || 0)), 0);
  const countedItemsCount = trackedProducts.filter((p) => (Number(p.stock) || 0) > 0).length;
  const noStockCount = state.products.length - trackedProducts.length;

  // Build Factory Categories summary map from ALL products (Accessories separated with no factory)
  const factoryMap = new Map();
  let accessoryEntry = null;
  for (const p of state.products) {
    if (isAccessoryProduct(p)) {
      if (!accessoryEntry) {
        accessoryEntry = {
          name: ACCESSORY_CAT_LABEL,
          isAccessory: true,
          count: 0,
          stockSum: 0,
          counted: 0,
          dims: new Set(),
        };
      }
      accessoryEntry.count += 1;
      if (p.dimension) accessoryEntry.dims.add(String(p.dimension).trim());
      continue;
    }
    const fac = canonicalDesktopUsine(p.usine) || "AUTRES / SANS USINE";
    if (!factoryMap.has(fac)) {
      factoryMap.set(fac, { name: fac, isAccessory: false, count: 0, stockSum: 0, counted: 0, dims: new Set() });
    }
    const entry = factoryMap.get(fac);
    entry.count += 1;
    if (p.dimension) entry.dims.add(String(p.dimension).trim());
    if (!isNoStockTrackedProduct(p)) {
      const sv = Math.max(0, Math.trunc(Number(p.stock) || 0));
      entry.stockSum += sv;
      if (sv > 0) entry.counted += 1;
    }
  }
  const factoryList = Array.from(factoryMap.values()).sort((a, b) => a.name.localeCompare(b.name, "fr"));
  if (accessoryEntry) factoryList.push(accessoryEntry);

  const facetUsine =
    activeFactory === ACCESSORY_CAT_LABEL
      ? "ACCESSOIRES"
      : activeFactory && activeFactory !== "AUTRES / SANS USINE"
      ? activeFactory
      : "Toutes";

  const facets = computeDesktopCascadingFacets(state.products, {
    search: state.stockSearch,
    usine: facetUsine,
    dimension: state.stockDimension,
    finitions: state.stockFinitions,
    motifOnly: state.stockMotifOnly,
  });
  let displayedProducts = facets.filtered;
  if (activeFactory === "AUTRES / SANS USINE") {
    displayedProducts = displayedProducts.filter((p) => !isAccessoryProduct(p) && !canonicalDesktopUsine(p.usine));
  }
  displayedProducts = sortProductsList(displayedProducts, state.stockSort || "usine");

  const dimsForBar = activeFactory
    ? ["Toutes", ...Array.from(new Set(displayedProducts.map((p) => normalizeDimensionKey(p.dimension) || String(p.dimension || "").trim()).filter(Boolean))).sort((a, b) => a.localeCompare(b, "fr", { numeric: true }))]
    : facets.dims;

  return `
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Catalogue Total</div>
        <div class="kpi-value mono" style="color:var(--teal)">${state.products.length}</div>
        <div class="kpi-sub">${factoryList.length} usines &amp; accessoires</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Stock Saisi (Dépôt)</div>
        <div id="stock-kpi-total" class="kpi-value mono" style="color:var(--emerald)">${totalCartonsInStock}</div>
        <div id="stock-kpi-counted" class="kpi-sub">${countedItemsCount} réf. comptées (synchro téléphone)</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Accessoires (Plinthes, Frises, Courdons)</div>
        <div class="kpi-value mono" style="color:var(--amber)">${noStockCount}</div>
        <div class="kpi-sub">Sans usine • Vendus à la pièce (pc)</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Vente à Stock 0</div>
        <div class="kpi-value" style="font-size:17px;color:var(--sky)">✓ Toujours Autorisée</div>
        <div class="kpi-sub">120/60, 80/80, Motifs &amp; Accessoires en pièce (pc)</div>
      </div>
    </div>

    <div class="card">
      <div class="card-header" style="flex-wrap:wrap;gap:8px">
        <div style="display:flex;gap:8px;align-items:center;flex:1;min-width:240px;flex-wrap:wrap">
          ${
            activeFactory || hasSearchOrSubfilter
              ? `<button id="stock-back-factories-btn" class="btn btn-secondary btn-sm">← Toutes les Usines</button>`
              : ""
          }
          <input id="stock-search-input" class="input" style="flex:1;min-width:210px" placeholder="🔍 Rechercher un modèle, une usine ou un accessoire..." value="${esc(state.stockSearch)}" />
          <select id="stock-sort-select" class="select" style="width:170px;min-height:36px" title="Trier le stock">
            <option value="usine" ${(state.stockSort || "usine") === "usine" ? "selected" : ""}>Tri : Usine</option>
            <option value="price_asc" ${state.stockSort === "price_asc" ? "selected" : ""}>Tri : Prix ↑</option>
            <option value="price_desc" ${state.stockSort === "price_desc" ? "selected" : ""}>Tri : Prix ↓</option>
            <option value="dimension" ${state.stockSort === "dimension" ? "selected" : ""}>Tri : Dimension</option>
            <option value="color" ${state.stockSort === "color" ? "selected" : ""}>Tri : Couleur</option>
            <option value="name" ${state.stockSort === "name" ? "selected" : ""}>Tri : Nom A→Z</option>
          </select>
          <button id="stock-motif-only-btn" class="pill-tab ${state.stockMotifOnly ? "motif-active" : ""}">✨ Motifs</button>
          <button id="stock-toggle-filters-btn" class="btn btn-secondary btn-sm">
            ${state.stockFiltersOpen ? "▲ Cacher filtres" : "▼ Filtres"}
          </button>
        </div>
        <div style="display:flex;gap:7px;flex-wrap:wrap">
          <button id="open-eco-inventory-btn" class="btn btn-emerald btn-sm">📋 Inventaire PDF (Écono)</button>
          <button id="reset-all-stock-zero-btn" class="btn btn-secondary btn-sm" title="Remettre toutes les quantités stock à 0">↺ Stock à 0</button>
          <button id="new-product-btn" class="btn btn-primary btn-sm">+ Nouvel Article</button>
        </div>
      </div>

      ${
        state.stockFiltersOpen && !showFactoryCategories
          ? `<div class="filter-bands-panel" style="margin-bottom:14px">
              <div class="filter-band-row">
                <span class="filter-band-label">📐 Format</span>
                <div class="filter-band-chips">
                  ${dimsForBar
                    .map((d) => `<button class="filter-chip ${d === state.stockDimension ? "active" : ""}" data-stock-dim="${esc(d)}">${esc(d)}</button>`)
                    .join("")}
                </div>
              </div>
              <div class="filter-band-row">
                <span class="filter-band-label">✨ Finition</span>
                <div class="filter-band-chips">
                  <button class="filter-chip ${state.stockFinitions.length === 0 ? "fin-active" : ""}" data-stock-fin="Toutes">Toutes</button>
                  ${facets.finitions
                    .map((f) => {
                      const isOn = state.stockFinitions.includes(f);
                      return `<button class="filter-chip ${isOn ? "fin-active" : ""}" data-stock-fin="${esc(f)}">${isOn ? "✓ " : ""}${esc(f)}</button>`;
                    })
                    .join("")}
                </div>
              </div>
            </div>`
          : ""
      }

      ${
        showFactoryCategories
          ? `
        <div style="margin-bottom:12px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px">
          <div style="font-size:14px;font-weight:800;color:var(--teal)">🏭 Choisissez une Usine ou la catégorie Accessoires (${factoryList.length})</div>
          <span style="font-size:12px;color:var(--ink-muted)">Cliquez pour voir les carreaux avec photos et saisir les quantités réelles</span>
        </div>
        <div class="factory-cards-grid">
          ${factoryList
            .map(
              (fac) => `
            <button class="factory-cat-card ${fac.isAccessory ? "accessory-cat" : ""}" data-open-stock-factory="${esc(fac.name)}">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                <span style="font-size:15.5px;font-weight:900;color:var(--ink-primary)">${fac.isAccessory ? "🧰" : "🏭"} ${esc(fac.name)}</span>
                <span class="chip ${fac.isAccessory ? "chip-amber" : "chip-teal"} mono">${fac.count}</span>
              </div>
              <div style="font-size:12px;color:var(--ink-secondary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">
                ${fac.isAccessory ? "Plinthes, Frises &amp; Courdons (désignation &amp; couleur, sans usine)" : Array.from(fac.dims).slice(0, 4).join(" • ") || "Formats divers"}
              </div>
              <div style="display:flex;justify-content:space-between;align-items:center;margin-top:auto;padding-top:6px;border-top:1px solid var(--border);font-size:12px">
                <span style="color:var(--ink-muted)">${fac.isAccessory ? "Sans stock" : `${fac.counted} comptés`}</span>
                <span class="mono" style="font-weight:900;color:${fac.isAccessory ? "var(--amber)" : fac.stockSum > 0 ? "var(--emerald)" : "var(--ink-muted)"}">${fac.isAccessory ? "Pièce (pc)" : `${fac.stockSum} crt/pc`}</span>
              </div>
            </button>`
            )
            .join("")}
        </div>`
          : `
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px">
          <div style="font-size:16px;font-weight:900;color:var(--ink-primary)">
            ${activeFactory === ACCESSORY_CAT_LABEL ? `🧰 ${esc(ACCESSORY_CAT_LABEL)}` : activeFactory ? `🏭 USINE : ${esc(activeFactory)}` : "🔎 Résultats Recherche Stock"}
            <span class="chip chip-teal mono" style="margin-left:8px">${displayedProducts.length} articles</span>
          </div>
          <span style="font-size:12px;color:var(--sky)">Tapez directement la quantité réelle comptée (Entrée → suivant • Synchro auto)</span>
        </div>
        <div class="product-grid">
          ${
            displayedProducts.length === 0
              ? `<div class="card" style="grid-column:1/-1;text-align:center;padding:30px;color:var(--ink-muted)">Aucun article trouvé.</div>`
              : displayedProducts
                  .slice(0, 260)
                  .map((p) => {
                    const spec = resolveDesktopTileColorSpec(p);
                    const toneClass = spec ? (spec.isLightCard ? "tile-card-light" : "tile-card-dark") : "";
                    const cardStyle = spec
                      ? `background:${spec.cardBg};border-color:${spec.cardBorder};border-left-color:${spec.railColor};`
                      : "";
                    const accessory = isAccessoryProduct(p);
                    const usineBadge = accessory ? "" : canonicalDesktopUsine(p.usine) || p.usine || "";
                    const finList = parseProductFinitions(p);
                    const isPlCrt = isPlintheCartonDimension(p.dimension);
                    const pieceOnly = !isPlCrt && isPieceOnlyProduct(p);
                    const noStock = isNoStockTrackedProduct(p);
                    const dispPrice = pieceOnly ? Number(p.prixPiece) || Number(p.prix) || 0 : Number(p.prix) || 0;
                    const unitLbl = isPlCrt ? "/crt" : pieceOnly ? "/pc" : "/m²";
                    const stockVal = Math.max(0, Math.trunc(Number(p.stock) || 0));
                    const hasPhoto = isSafeImageDataUrl(p.image);
                    return `
              <div class="product-card stock-tile-card ${toneClass}" style="${cardStyle}">
                ${hasPhoto ? `<img class="product-card-photo" src="${esc(p.image)}" alt="${esc(p.name)}" loading="lazy" />` : ""}
                <div class="swatch-row">
                  <div style="display:flex;align-items:center;gap:5px;flex-wrap:wrap">
                    <span class="swatch" style="background:${esc(spec?.railColor || p.color || "#94a3b8")}"></span>
                    ${accessory ? `<span class="chip chip-amber" style="font-size:10px;padding:2px 7px">🧰 ACCESSOIRE</span>` : !activeFactory && usineBadge ? `<span class="chip chip-neutral">${esc(usineBadge)}</span>` : ""}
                    ${spec ? `<span class="chip chip-neutral">${esc(spec.label)}</span>` : ""}
                  </div>
                  <div style="display:flex;gap:3px;flex-wrap:wrap;justify-content:flex-end">
                    ${finList.slice(0, 2).map((fl) => `<span class="chip chip-neutral" style="font-size:10px;padding:2px 7px">${esc(fl)}</span>`).join("")}
                  </div>
                </div>
                <div class="product-name">${esc(p.name)}</div>
                <div class="product-meta">
                  ${esc(p.dimension || "")}${
                      isPlCrt
                        ? ` • Par carton (${p.pcs || 20} pc/crt)`
                        : pieceOnly
                        ? ` • Pièce (pc)${p.m2Carton > 0 && isLargeFormatPieceDimension(p.dimension) ? ` • ${formatM2(p.m2Carton)} m²/crt` : ""}`
                        : ` • ${formatM2(p.m2Carton)} m²/crt • ${p.pcs} pc/crt`
                    }
                </div>
                <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                  <span class="product-price mono">${formatDa(dispPrice)}<span style="font-size:11px;font-weight:700;opacity:0.9">${unitLbl}</span></span>
                  ${isMotifProduct(p) ? `<span class="chip chip-violet" style="padding:2px 7px;font-size:10px">✨ MOTIF</span>` : ""}
                </div>
                <div class="stock-tile-controls">
                  ${
                    noStock
                      ? `<span class="chip chip-neutral" style="font-size:10.5px">Sans gestion stock</span>`
                      : `<div style="display:flex;align-items:center;gap:5px;font-size:11.5px;font-weight:900">
                          <button type="button" class="btn btn-secondary btn-sm" style="min-height:30px;padding:0 9px" data-stock-qty-step="${esc(p.id)}:-1">−</button>
                          <input type="text" inputmode="numeric" class="stock-qty-input mono" data-stock-qty-input="${esc(p.id)}" value="${stockVal}" title="Tapez directement la quantité réelle (Entrée → suivant)" />
                          <button type="button" class="btn btn-secondary btn-sm" style="min-height:30px;padding:0 9px" data-stock-qty-step="${esc(p.id)}:+1">+</button>
                          <span style="font-size:11px;opacity:0.85">${pieceOnly ? "pc" : "crt"}</span>
                        </div>`
                  }
                </div>
                <div style="display:flex;gap:5px;margin-top:auto">
                  <button type="button" class="btn btn-primary btn-sm" style="flex:1" data-stock-add-pos="${esc(p.id)}">+ Panier</button>
                  <button type="button" class="btn btn-sm ${(state.zeroStockProductIds || []).includes(p.id) ? "btn-danger" : "btn-secondary"}" data-toggle-zero-stock="${esc(p.id)}" title="Signaler dans Articles Zéro (info équipe uniquement — ne cache pas l'article)" style="padding:0 8px;font-weight:900">${(state.zeroStockProductIds || []).includes(p.id) ? "✓ Zéro" : "0️⃣"}</button>
                  <button type="button" class="btn btn-secondary btn-sm" data-edit-product="${esc(p.id)}" title="Modifier article &amp; photo">✏️</button>
                  <button type="button" class="btn btn-danger btn-sm" data-delete-product="${esc(p.id)}" title="Supprimer article">🗑️</button>
                </div>
              </div>`;
                  })
                  .join("")
          }
        </div>`
      }
    </div>
  `;
}

// --- Tab 2b: Articles Zéro (Indépendant, purement informatif pour l'équipe + Export Photo WhatsApp) ---

function toggleZeroStockProductId(productId) {
  const id = String(productId || "").trim();
  if (!id) return;
  const cur = new Set(state.zeroStockProductIds || []);
  const prod = state.products.find((p) => p.id === id);
  const label = prod ? prod.name : "Article";
  let added = false;
  if (cur.has(id)) {
    cur.delete(id);
  } else {
    cur.add(id);
    added = true;
  }
  state.zeroStockProductIds = Array.from(cur);
  scheduleDesktopSave(true);
  showToast(added ? `🚫 « ${label} » ajouté aux Articles Zéro (info équipe)` : `« ${label} » retiré des Articles Zéro`);
  render();
}

function quickAddProductToCart(prod) {
  if (!prod) return;
  const isPlCrt = isPlintheCartonDimension(prod.dimension);
  const pieceOnly = !isPlCrt && isPieceOnlyProduct(prod);
  const m2Crt = Math.max(0.01, Number(prod.m2Carton) || 1);
  const pcsCrt = Math.max(1, Math.trunc(Number(prod.pcs) || 1));
  const unitPrix = isPlCrt
    ? Number(prod.prix) || 800
    : pieceOnly
    ? Number(prod.prixPiece) || Number(prod.prix) || 0
    : Number(prod.prix) || 0;

  const existing = state.cart.find(
    (c) => c.productId === prod.id && Boolean(isPieceOnlyProduct(c)) === pieceOnly
  );
  if (existing) {
    if (pieceOnly) {
      existing.pieces = (Number(existing.pieces) || 0) + 1;
      existing.sousTotal = round2(existing.pieces * (Number(existing.prixPiece) || Number(existing.prixUnitaire) || unitPrix));
    } else if (isPlCrt) {
      existing.cartons = (Number(existing.cartons) || 0) + 1;
      existing.m2Total = 0;
      existing.sousTotal = round2(existing.cartons * (Number(existing.prixUnitaire) || unitPrix));
    } else {
      existing.cartons = (Number(existing.cartons) || 0) + 1;
      const calc = TileCalculatorMath.calculateCartItemTotals({
        cartons: existing.cartons,
        pieces: Number(existing.pieces) || 0,
        m2PerCarton: Number(existing.m2Carton) || m2Crt,
        pcsPerCarton: Number(existing.pcs) || pcsCrt,
        prixPerM2: Number(existing.prixUnitaire) || unitPrix,
        prixParPiece: Number(existing.prixPiece) || 0,
      });
      existing.m2Total = calc.totalM2;
      existing.sousTotal = calc.totalDa;
    }
  } else {
    const cartons = pieceOnly ? 0 : 1;
    const pieces = pieceOnly ? 1 : 0;
    let m2Total = 0;
    let sousTotal = round2(unitPrix);
    if (!pieceOnly && !isPlCrt) {
      const calc = TileCalculatorMath.calculateCartItemTotals({
        cartons: 1,
        pieces: 0,
        m2PerCarton: m2Crt,
        pcsPerCarton: pcsCrt,
        prixPerM2: unitPrix,
        prixParPiece: Number(prod.prixPiece) || 0,
      });
      m2Total = calc.totalM2;
      sousTotal = calc.totalDa;
    }
    state.cart.push({
      id: makeId("line"),
      productId: prod.id,
      name: prod.name,
      usine: prod.usine || "",
      dimension: prod.dimension || "",
      m2Carton: m2Crt,
      pcs: pcsCrt,
      prixUnitaire: pieceOnly ? Number(prod.prix) || unitPrix : unitPrix,
      prixPiece: pieceOnly ? unitPrix : Number(prod.prixPiece) || 0,
      prixAchat: Number(prod.prixAchat) || 0,
      pricingUnit: isPlCrt ? "carton" : pieceOnly ? "piece" : "carton",
      cartons,
      pieces,
      m2Total,
      sousTotal,
      color: prod.color || "#94a3b8",
      colorName: prod.colorName || "",
      finition: prod.finition || "",
      choix: prod.choix || "",
      categorie: prod.categorie || "",
    });
  }
  showToast(`🛒 Ajouté au panier (${pieceOnly ? "+1 pc" : "+1 crt"}) : ${prod.name}`);
  render();
}

function exportZeroStockPhotoAndWhatsApp() {
  const idSet = new Set(state.zeroStockProductIds || []);
  const items = state.products
    .filter((p) => idSet.has(p.id))
    .sort(
      (a, b) =>
        String(a.usine || "ZZZ").localeCompare(String(b.usine || "ZZZ"), "fr") ||
        String(a.name || "").localeCompare(String(b.name || ""), "fr")
    );
  if (items.length === 0) {
    showToast("Aucun article dans la liste Articles Zéro.");
    return;
  }

  const grouped = new Map();
  for (const p of items) {
    const u = String(canonicalDesktopUsine(p.usine) || p.usine || "AUTRES / DIVERS").toUpperCase();
    if (!grouped.has(u)) grouped.set(u, []);
    grouped.get(u).push(p);
  }

  const W = 1080;
  const M = 44;
  const headerH = 220;
  const grpH = 60;
  const rowH = 82;
  const footerH = 80;
  let totalH = headerH + footerH + 36;
  for (const arr of grouped.values()) totalH += grpH + arr.length * rowH + 22;
  const H = Math.max(480, Math.min(12000, totalH));

  const canvas = document.createElement("canvas");
  canvas.width = W;
  canvas.height = H;
  const ctx = canvas.getContext("2d");

  ctx.fillStyle = "#0b1120";
  ctx.fillRect(0, 0, W, H);
  ctx.fillStyle = "#1e293b";
  ctx.fillRect(0, 0, W, headerH);
  ctx.fillStyle = "#e11d48";
  ctx.fillRect(0, 0, W, 14);

  ctx.fillStyle = "#f8fafc";
  ctx.font = "900 38px Inter, Arial, sans-serif";
  ctx.fillText(`${(state.storeInfo?.nom || "CASACERAM").toUpperCase()}  •  ARTICLES ZÉRO`, M, 74);

  ctx.fillStyle = "#4c0519";
  ctx.fillRect(M, 96, W - M * 2, 58);
  ctx.strokeStyle = "#fb7185";
  ctx.lineWidth = 2.5;
  ctx.strokeRect(M, 96, W - M * 2, 58);
  ctx.fillStyle = "#fda4af";
  ctx.font = "800 25px Inter, Arial, sans-serif";
  ctx.fillText("⚠️ STOCK ZÉRO — NE PAS VENDRE CES ARTICLES (INFO ÉQUIPE)", M + 18, 134);

  const dateStr = new Date().toLocaleString("fr-FR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
  ctx.fillStyle = "#94a3b8";
  ctx.font = "600 22px Inter, Arial, sans-serif";
  ctx.fillText(`Date : ${dateStr}`, M, 194);
  ctx.fillStyle = "#fbbf24";
  ctx.font = "900 23px Inter, Arial, sans-serif";
  const countTxt = `${items.length} article(s) signalé(s)`;
  ctx.fillText(countTxt, W - M - ctx.measureText(countTxt).width, 194);

  let y = headerH + 22;
  for (const [usine, arr] of grouped.entries()) {
    ctx.fillStyle = "#172554";
    ctx.fillRect(M, y, W - M * 2, grpH - 10);
    ctx.strokeStyle = "#38bdf8";
    ctx.lineWidth = 1.6;
    ctx.strokeRect(M, y, W - M * 2, grpH - 10);
    ctx.fillStyle = "#7dd3fc";
    ctx.font = "900 25px Inter, Arial, sans-serif";
    ctx.fillText(`USINE : ${usine} (${arr.length})`, M + 16, y + 34);
    y += grpH;

    arr.forEach((p, idx) => {
      ctx.fillStyle = idx % 2 === 0 ? "#111827" : "#162033";
      ctx.fillRect(M, y, W - M * 2, rowH - 10);
      ctx.strokeStyle = "#334155";
      ctx.lineWidth = 1.2;
      ctx.strokeRect(M, y, W - M * 2, rowH - 10);

      ctx.beginPath();
      ctx.arc(M + 28, y + (rowH - 10) / 2, 14, 0, Math.PI * 2);
      ctx.fillStyle = p.color || "#94a3b8";
      ctx.fill();
      ctx.strokeStyle = "#e2e8f0";
      ctx.stroke();

      ctx.fillStyle = "#f8fafc";
      ctx.font = "800 25px Inter, Arial, sans-serif";
      ctx.fillText(String(p.name || "").slice(0, 36), M + 58, y + 34);

      const sub = [p.colorName, p.finition, p.choix === "CC" ? "CC" : ""].filter(Boolean).join(" • ") || "Rupture signalée";
      ctx.fillStyle = "#94a3b8";
      ctx.font = "500 19px Inter, Arial, sans-serif";
      ctx.fillText(sub.slice(0, 48), M + 58, y + 60);

      ctx.fillStyle = "#9f1239";
      ctx.fillRect(W - M - 116, y + 16, 104, 38);
      ctx.fillStyle = "#ffffff";
      ctx.font = "900 20px Inter, Arial, sans-serif";
      ctx.fillText("ZÉRO", W - M - 92, y + 42);

      const dimTxt = String(p.dimension || "-");
      const dimW = Math.max(96, ctx.measureText(dimTxt).width + 24);
      ctx.fillStyle = "#0f172a";
      ctx.fillRect(W - M - 128 - dimW, y + 16, dimW, 38);
      ctx.strokeStyle = "#f59e0b";
      ctx.strokeRect(W - M - 128 - dimW, y + 16, dimW, 38);
      ctx.fillStyle = "#fcd34d";
      ctx.font = "800 20px Inter, Arial, sans-serif";
      ctx.fillText(dimTxt, W - M - 128 - dimW + 12, y + 42);

      y += rowH;
    });
    y += 16;
  }

  ctx.fillStyle = "#64748b";
  ctx.font = "500 19px Inter, Arial, sans-serif";
  ctx.fillText(`Liste informative interne — ${state.storeInfo?.nom || "CASACERAM"} • ${state.storeInfo?.tel || ""}`, M, H - 30);

  const dateSlug = new Date().toISOString().slice(0, 10);
  const dataUrl = canvas.toDataURL("image/png");
  const link = document.createElement("a");
  link.href = dataUrl;
  link.download = `Articles_Zero_${dateSlug}.png`;
  document.body.appendChild(link);
  link.click();
  link.remove();

  const lines = [
    `⚠️ *LISTE ARTICLES ZÉRO (${items.length}) — NE PAS VENDRE*`,
    `📅 ${dateStr}`,
    "",
  ];
  for (const [usine, arr] of grouped.entries()) {
    lines.push(`🏭 *${usine}*`);
    for (const p of arr) {
      lines.push(`• ${p.name} (${p.dimension || "-"}) ${p.finition ? `— ${p.finition}` : ""}`.trim());
    }
    lines.push("");
  }
  lines.push("📎 Photo PNG téléchargée : joignez *Articles_Zero_" + dateSlug + ".png* dans cette conversation.");

  showToast(`📸 Photo PNG téléchargée (Articles_Zero_${dateSlug}.png) + ouverture WhatsApp`);
  window.open(`https://wa.me/?text=${encodeURIComponent(lines.join("\n"))}`, "_blank");
}

function renderZeroStockTab() {
  const idSet = new Set(state.zeroStockProductIds || []);
  const zeroProducts = state.products
    .filter((p) => idSet.has(p.id))
    .sort(
      (a, b) =>
        String(a.usine || "ZZZ").localeCompare(String(b.usine || "ZZZ"), "fr") ||
        String(a.name || "").localeCompare(String(b.name || ""), "fr")
    );
  const q = normalizeTextFr(state.zeroStockSearch || "");
  const quickMatches =
    q.length >= 2
      ? state.products
          .filter((p) => !idSet.has(p.id) && normalizeTextFr(`${p.name} ${p.usine} ${p.dimension} ${p.finition}`).includes(q))
          .slice(0, 10)
      : [];

  return `
    <div class="card" style="margin-bottom:14px;border-color:rgba(244,63,94,0.6)">
      <div class="card-header" style="flex-wrap:wrap;gap:10px;margin-bottom:8px">
        <div>
          <h2 class="card-title" style="color:#fda4af">🚫 Articles Zéro — Info Équipe (${zeroProducts.length})</h2>
          <div style="font-size:12.5px;color:var(--ink-muted)">
            Section 100% indépendante et informative : les articles ici restent affichés et vendables dans Stock &amp; Vente.
          </div>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button id="zero-stock-wa-photo-btn" class="btn btn-emerald" ${zeroProducts.length === 0 ? "disabled" : ""}>
            📸 Photo PNG + WhatsApp Équipe
          </button>
          ${
            zeroProducts.length > 0
              ? `<button id="zero-stock-clear-all-btn" class="btn btn-danger btn-sm">🗑️ Vider la liste</button>`
              : ""
          }
        </div>
      </div>

      <div style="margin-top:8px">
        <input id="zero-stock-search-input" class="input" placeholder="🔍 Rechercher un article à ajouter aux Articles Zéro..." value="${esc(state.zeroStockSearch || "")}" />
      </div>

      ${
        quickMatches.length > 0
          ? `<div style="margin-top:10px;display:flex;flex-wrap:wrap;gap:6px">
              ${quickMatches
                .map(
                  (p) => `<button type="button" class="filter-chip" data-zero-quick-add="${esc(p.id)}">➕ ${esc(p.name)} (${esc(p.dimension || "-")}) ${p.usine ? `• ${esc(p.usine)}` : ""}</button>`
                )
                .join("")}
            </div>`
          : ""
      }
    </div>

    ${
      zeroProducts.length === 0
        ? `<div class="card" style="text-align:center;padding:36px;color:var(--ink-muted)">
            <div style="font-size:16px;font-weight:800;color:#e2e8f0;margin-bottom:6px">Aucun article signalé dans Articles Zéro</div>
            <div>Cliquez sur le petit bouton <strong>0️⃣</strong> d'un article dans la section <strong>Stock &amp; Catalogue</strong> (ou recherchez ci-dessus) pour le placer ici, puis envoyez la photo PNG à votre équipe sur WhatsApp.</div>
          </div>`
        : `<div class="product-grid">
            ${zeroProducts
              .map((p) => {
                const usineBadge = canonicalDesktopUsine(p.usine) || p.usine || "";
                const hasPhoto = isSafeImageDataUrl(p.image);
                return `
                  <div class="product-card" style="border-color:rgba(244,63,94,0.6);border-left:4px solid #f43f5e">
                    ${hasPhoto ? `<img class="product-card-photo" src="${esc(p.image)}" alt="${esc(p.name)}" loading="lazy" />` : ""}
                    <div class="swatch-row">
                      <div style="display:flex;align-items:center;gap:5px;flex-wrap:wrap">
                        <span class="swatch" style="background:${esc(p.color || "#94a3b8")}"></span>
                        ${usineBadge ? renderFactoryBrandBadgeHtml(usineBadge) : ""}
                      </div>
                      <span class="chip chip-danger" style="font-size:10px;font-weight:900">ZÉRO</span>
                    </div>
                    <div class="product-name">${esc(p.name)}</div>
                    <div class="product-meta">${esc(p.dimension || "-")} ${p.finition ? `• ${esc(p.finition)}` : ""}</div>
                    <div style="display:flex;justify-content:flex-end;margin-top:auto">
                      <button type="button" class="btn btn-danger btn-sm" data-toggle-zero-stock="${esc(p.id)}">✕ Retirer</button>
                    </div>
                  </div>`;
              })
              .join("")}
          </div>`
    }
  `;
}

// --- Tab 3: Factures & Bons (Tri par Jour / Mois + Recherche par Produit Vendu) ---

function findMatchingInvoiceProducts(inv, normQuery) {
  if (!normQuery) return [];
  const tokens = normQuery.split(" ").filter(Boolean);
  const matches = [];
  for (const a of inv.articles || []) {
    const hay = normalizeTextFr(`${a.name} ${a.usine} ${a.dimension}`);
    if (tokens.every((t) => hay.includes(t))) {
      matches.push(formatCleanInvoiceDesignation(a));
    }
  }
  for (const l of inv.lignesLibres || []) {
    const hay = normalizeTextFr(`${l.designation}`);
    if (tokens.every((t) => hay.includes(t))) {
      matches.push(l.designation);
    }
  }
  return matches;
}

function formatDayGroupLabel(ymd) {
  if (!ymd || ymd.length < 10) return ymd || "Sans date";
  const d = new Date(`${ymd}T12:00:00`);
  if (Number.isNaN(d.getTime())) return ymd;
  return d.toLocaleDateString("fr-FR", { weekday: "long", day: "2-digit", month: "long", year: "numeric" });
}

function formatMonthGroupLabel(ym) {
  if (!ym || ym.length < 7) return ym || "Sans mois";
  const d = new Date(`${ym}-15T12:00:00`);
  if (Number.isNaN(d.getTime())) return ym;
  return d.toLocaleDateString("fr-FR", { month: "long", year: "numeric" });
}

function renderInvoicesTab() {
  const perms = getEffectivePermissions();
  const qNorm = normalizeTextFr(state.invoiceSearch);

  const filtered = state.invoices
    .map((inv) => {
      const matchedProducts = findMatchingInvoiceProducts(inv, qNorm);
      return { inv, matchedProducts };
    })
    .filter(({ inv, matchedProducts }) => {
      if (state.invoiceSiteFilter !== "Tous" && (inv.magasin || "Depot") !== state.invoiceSiteFilter) return false;
      if (state.invoiceStatusFilter !== "Tous") {
        if (state.invoiceStatusFilter === "À Terme") {
          if (inv.statut !== "À Terme" && inv.statut !== "Crédit") return false;
        } else if (inv.statut !== state.invoiceStatusFilter) {
          return false;
        }
      }
      const dateStr = String(inv.date || "");
      if (state.invoiceDateFilter && !dateStr.startsWith(state.invoiceDateFilter)) return false;
      if (state.invoiceMonthFilter && !dateStr.startsWith(state.invoiceMonthFilter)) return false;
      if (qNorm) {
        const metaHay = normalizeTextFr(`${inv.reference} ${inv.client?.nom} ${inv.client?.tel} ${inv.vendeur} ${inv.magasin || ""} ${inv.notes || ""}`);
        const metaMatches = qNorm.split(" ").every((tok) => metaHay.includes(tok));
        if (!metaMatches && matchedProducts.length === 0) return false;
      }
      return true;
    })
    .sort((a, b) => {
      const da = new Date(a.inv.date || 0).getTime();
      const db = new Date(b.inv.date || 0).getTime();
      return state.invoiceSortDir === "asc" ? da - db : db - da;
    });

  const totalFilteredDa = round2(
    filtered
      .filter((x) => state.invoiceStatusFilter === "Annulée" || x.inv.statut !== "Annulée")
      .reduce((s, x) => s + (Number(x.inv.totalNet) || 0), 0)
  );

  const renderInvTile = ({ inv, matchedProducts }) => {
    const isCancelled = inv.statut === "Annulée";
    const isCredit = !isCancelled && Number(inv.resteAPayer) > 0.01;
    const borderCol = isCancelled
      ? "rgba(148,163,184,0.5)"
      : isCredit
      ? "rgba(244,63,94,0.65)"
      : "rgba(16,185,129,0.5)";
    const artCount = (inv.articles || []).length + (inv.lignesLibres || []).length;
    return `
      <div style="background:linear-gradient(155deg,#1d2880 0%,#26339c 100%);border:1.5px ${isCancelled ? "dashed" : "solid"} ${borderCol};border-radius:14px;padding:11px;display:flex;flex-direction:column;gap:6px;opacity:${isCancelled ? "0.78" : "1"};box-shadow:0 6px 16px rgba(0,3,61,0.34)">
        <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
          <strong class="mono" style="color:${isCancelled ? "#94a3b8" : "#ffccf2"};font-size:13px;${isCancelled ? "text-decoration:line-through" : ""}">#${esc(inv.reference)}</strong>
          <span class="chip ${isCancelled ? "chip-bad" : inv.statut === "Payé" ? "chip-ok" : inv.statut === "Partiel" ? "chip-warn" : "chip-bad"}" style="font-size:10.5px;padding:1.5px 7px">${isCancelled ? "🚫 ANNULÉE" : esc(inv.statut)}</span>
        </div>
        <div style="font-weight:900;color:var(--ink-primary);font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(inv.client?.nom || "Client Comptoir")}</div>
        <div style="font-size:11.5px;color:var(--ink-muted);display:flex;justify-content:space-between">
          <span class="mono">${esc(formatDateTimeFr(inv.date).slice(0, 10))}</span>
          <span>${artCount} art. • ${esc(inv.magasin || "Depot")}</span>
        </div>
        ${
          matchedProducts.length > 0
            ? `<div style="display:flex;gap:4px;flex-wrap:wrap">${matchedProducts.slice(0, 2).map((mp) => `<span class="chip chip-violet" style="font-size:10px">🔎 ${esc(mp)}</span>`).join("")}</div>`
            : ""
        }
        <div style="display:flex;justify-content:space-between;align-items:baseline;margin-top:2px">
          <strong class="mono" style="color:${isCancelled ? "#94a3b8" : "var(--emerald)"};font-size:15px;${isCancelled ? "text-decoration:line-through" : ""}">${formatDa(inv.totalNet)}</strong>
          ${isCredit ? `<span class="mono" style="color:#fda4af;font-size:11.5px;font-weight:900">Reste: ${formatDa(inv.resteAPayer)}</span>` : ""}
        </div>
        <div style="display:flex;gap:5px;margin-top:auto;padding-top:4px">
          <button class="btn btn-primary btn-sm" style="flex:1" data-view-inv="${esc(inv.id)}">Voir</button>
          <button class="btn btn-emerald btn-sm" data-pdf-inv="${esc(inv.id)}" title="Télécharger copie PDF de cette facture">📄</button>
          ${perms.canEditInvoices && !isCancelled ? `<button class="btn btn-secondary btn-sm" data-edit-inv="${esc(inv.id)}" title="Modifier">✏️</button>` : ""}
          ${(perms.canDeleteInvoices || perms.canEditInvoices) && !isCancelled ? `<button class="btn btn-secondary btn-sm" style="border-color:rgba(251,191,36,0.65);color:#fde68a" data-cancel-inv="${esc(inv.id)}" title="Annuler la facture (garde trace)">🚫</button>` : ""}
          ${perms.canDeleteInvoices ? `<button class="btn btn-danger btn-sm" data-del-inv="${esc(inv.id)}" title="Supprimer définitivement">🗑️</button>` : ""}
        </div>
      </div>`;
  };

  let gridHtml = "";
  if (filtered.length === 0) {
    gridHtml = `<div style="text-align:center;color:var(--ink-muted);padding:32px">Aucune facture trouvée pour ces critères.</div>`;
  } else if (state.invoiceGroupBy === "all") {
    gridHtml = `<div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(225px,1fr));gap:10px">${filtered.map(renderInvTile).join("")}</div>`;
  } else {
    const groups = new Map();
    for (const item of filtered) {
      const iso = String(item.inv.date || "");
      const key = state.invoiceGroupBy === "day" ? iso.slice(0, 10) : iso.slice(0, 7);
      if (!groups.has(key)) groups.set(key, []);
      groups.get(key).push(item);
    }
    const blocks = [];
    for (const [key, items] of groups.entries()) {
      const groupTotal = round2(
        items
          .filter((x) => state.invoiceStatusFilter === "Annulée" || x.inv.statut !== "Annulée")
          .reduce((s, x) => s + (Number(x.inv.totalNet) || 0), 0)
      );
      const label = state.invoiceGroupBy === "day" ? `📅 ${formatDayGroupLabel(key)}` : `📆 ${formatMonthGroupLabel(key)}`;
      blocks.push(`
        <div style="margin-bottom:14px">
          <div style="display:flex;justify-content:space-between;align-items:center;padding:8px 14px;border-radius:11px;background:linear-gradient(90deg,#1f2b8a 0%,#2b36a8 100%);border:1.5px solid rgba(151,125,255,0.55);margin-bottom:8px;font-weight:900;text-transform:capitalize;color:var(--ink-primary)">
            <span>${esc(label)} — ${items.length} facture(s)</span>
            <span class="mono" style="color:var(--emerald)">Total : ${formatDa(groupTotal)}</span>
          </div>
          <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(225px,1fr));gap:10px">
            ${items.map(renderInvTile).join("")}
          </div>
        </div>`);
    }
    gridHtml = blocks.join("");
  }

  return `
    <div class="card">
      <div class="card-header" style="flex-wrap:wrap">
        <div>
          <h2 class="card-title">Historique Factures &amp; Bons (${filtered.length})</h2>
          <div style="font-size:12px;color:var(--ink-accent);font-weight:800" class="mono">Total affiché : ${formatDa(totalFilteredDa)}</div>
        </div>
        <div class="filter-bar">
          <button id="inv-pdf-day-all-btn" class="btn btn-emerald btn-sm" title="Télécharger toutes les factures du jour en un PDF">📥 Factures du Jour (PDF)</button>
          <button id="inv-pdf-ihab-btn" class="btn btn-primary btn-sm" title="Compte Rendu PDF Minimaliste — Ihab">📄 PDF Ihab</button>
          <button id="inv-pdf-zohir-btn" class="btn btn-primary btn-sm" title="Compte Rendu PDF Minimaliste — Zohir">📄 PDF Zohir</button>
          <button id="open-daily-archive-btn" class="btn btn-secondary btn-sm">📦 Archives PDF</button>
          ${[
            ["day", "📅 Par Jour"],
            ["month", "📆 Par Mois"],
            ["all", "📋 Tout"],
          ]
            .map(([g, lbl]) => `<button class="pill-tab ${state.invoiceGroupBy === g ? "active" : ""}" data-inv-group="${g}">${lbl}</button>`)
            .join("")}
          <button id="inv-sort-dir-btn" class="btn btn-secondary btn-sm">
            ${state.invoiceSortDir === "desc" ? "↓ Plus récent" : "↑ Plus ancien"}
          </button>
        </div>
      </div>

      <div class="filter-bar" style="margin-bottom:10px">
        <span style="font-size:11.5px;font-weight:900;color:var(--ink-accent)">SITE :</span>
        ${["Tous", ...SITES]
          .map((s) => `<button class="filter-chip ${state.invoiceSiteFilter === s ? "active" : ""}" data-inv-site="${esc(s)}">${esc(s)}</button>`)
          .join("")}
      </div>

      <div class="filter-bar" style="margin-bottom:14px">
        <input id="inv-search-input" class="input" style="flex:1;min-width:260px" placeholder="🔎 Chercher N° facture, client, site OU produit vendu..." value="${esc(state.invoiceSearch)}" />
        <input id="inv-date-filter" type="date" class="input mono" style="width:155px" title="Filtrer par jour précis" value="${esc(state.invoiceDateFilter)}" />
        <input id="inv-month-filter" type="month" class="input mono" style="width:155px" title="Filtrer par mois" value="${esc(state.invoiceMonthFilter)}" />
        ${
          state.invoiceDateFilter || state.invoiceMonthFilter || state.invoiceSearch || state.invoiceSiteFilter !== "Tous"
            ? `<button id="inv-reset-filter-btn" class="btn btn-danger btn-sm">✕ Réinit.</button>`
            : ""
        }
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          ${["Tous", "Payé", "Partiel", "À Terme", "Annulée"]
            .map((st) => `<button class="pill-tab ${state.invoiceStatusFilter === st ? "active" : ""}" data-inv-status="${st}">${st}</button>`)
            .join("")}
        </div>
      </div>

      ${gridHtml}
    </div>
  `;
}

// --- Tab 4: Statistiques ---

function renderDashboardTab() {
  const perms = getEffectivePermissions();
  const todayPrefix = new Date().toISOString().slice(0, 10);
  const monthPrefix = todayPrefix.slice(0, 7);

  const periodInvoices = state.invoices.filter((i) => {
    if (state.statsPeriod === "today") return String(i.date).startsWith(todayPrefix);
    if (state.statsPeriod === "month") return String(i.date).startsWith(monthPrefix);
    return true;
  });

  const scopedInvoices = periodInvoices.filter((i) => {
    if (state.statsSiteFilter === "Tous") return true;
    return (i.magasin || "Depot") === state.statsSiteFilter;
  });

  const caNet = round2(scopedInvoices.reduce((s, i) => s + (Number(i.totalNet) || 0), 0));
  const encaisse = round2(scopedInvoices.reduce((s, i) => s + (Number(i.montantPaye) || 0), 0));
  const credits = round2(scopedInvoices.reduce((s, i) => s + (Number(i.resteAPayer) || 0), 0));
  const m2Vendus = round2(
    scopedInvoices.reduce((s, i) => s + (i.articles || []).reduce((a, x) => a + resolveArticleFinancials(x).m2Main, 0), 0)
  );
  const margeEstimee = round2(
    scopedInvoices.reduce(
      (s, i) =>
        s +
        (i.articles || []).reduce(
          (a, x) => a + (Number(x.sousTotal) || 0) - (Number(x.prixAchat) || 0) * (Number(x.m2Total) || 0),
          0
        ) -
        (Number(i.remise) || 0),
      0
    )
  );

  // Per-site summary (always shows Depot, Magasin Ihab, Magasin Zohir)
  const siteTotals = {};
  for (const s of SITES) siteTotals[s] = { ca: 0, encaisse: 0, count: 0, m2: 0 };
  for (const inv of periodInvoices) {
    const site = SITES.includes(inv.magasin) ? inv.magasin : "Depot";
    siteTotals[site].ca = round2(siteTotals[site].ca + (Number(inv.totalNet) || 0));
    siteTotals[site].encaisse = round2(siteTotals[site].encaisse + (Number(inv.montantPaye) || 0));
    siteTotals[site].count += 1;
    siteTotals[site].m2 = round2(
      siteTotals[site].m2 + (inv.articles || []).reduce((a, x) => a + resolveArticleFinancials(x).m2Main, 0)
    );
  }

  // Top Most Sold Products for the selected Site & Period
  const topMap = new Map();
  for (const inv of scopedInvoices) {
    for (const a of inv.articles || []) {
      const f = resolveArticleFinancials(a);
      const key = a.productId || a.name;
      const cur = topMap.get(key) || {
        name: formatCleanInvoiceDesignation(a),
        usine: canonicalDesktopUsine(a.usine) || a.usine || "",
        cartons: 0,
        pieces: 0,
        m2: 0,
        ca: 0,
        ventes: 0,
      };
      cur.cartons += f.cartons;
      cur.pieces += f.pieces;
      cur.m2 = round2(cur.m2 + f.m2Main);
      cur.ca = round2(cur.ca + f.sousTotal);
      cur.ventes += 1;
      topMap.set(key, cur);
    }
  }
  const topProducts = Array.from(topMap.values())
    .sort((a, b) =>
      state.statsTopSort === "qty"
        ? b.m2 + b.pieces - (a.m2 + a.pieces) || b.cartons - a.cartons || b.ca - a.ca
        : b.ca - a.ca || b.m2 - a.m2 || b.pieces - a.pieces
    )
    .slice(0, 20);
  const topMaxMetric = topProducts.reduce(
    (mx, tp) => Math.max(mx, state.statsTopSort === "qty" ? tp.m2 + tp.pieces : tp.ca),
    1
  );

  return `
    <div class="card">
      <div class="card-header" style="flex-wrap:wrap">
        <div>
          <h2 class="card-title">Statistiques &amp; Top Ventes ${state.statsSiteFilter !== "Tous" ? `— ${esc(state.statsSiteFilter)}` : "— Tous les Sites"}</h2>
          <div style="font-size:12px;color:var(--ink-accent);font-weight:700">Comparez Depot, Magasin Ihab &amp; Magasin Zohir</div>
        </div>
        <div class="filter-bar">
          ${[
            ["today", "Aujourd'hui"],
            ["month", "Ce Mois"],
            ["all", "Tout l'historique"],
          ]
            .map(([id, label]) => `<button class="pill-tab ${state.statsPeriod === id ? "active" : ""}" data-stats-period="${id}">${label}</button>`)
            .join("")}
        </div>
      </div>

      <div class="filter-bar" style="margin-bottom:14px">
        <span style="font-size:11.5px;font-weight:900;color:var(--ink-accent)">FILTRER PAR SITE :</span>
        ${["Tous", ...SITES]
          .map(
            (site) => `<button class="filter-chip ${state.statsSiteFilter === site ? "active" : ""}" data-stats-site="${esc(site)}">${site === "Tous" ? "📊 Tous les Sites" : site === "Depot" ? "🏭 Depot" : `🏪 ${esc(site)}`}</button>`
          )
          .join("")}
      </div>

      <div class="kpi-grid">
        <div class="kpi-card">
          <div class="kpi-label">Chiffre d'Affaires Net</div>
          <div class="kpi-value mono" style="color:var(--teal)">${formatDa(caNet)}</div>
          <div class="kpi-sub">${scopedInvoices.length} factures • ${formatM2(m2Vendus)} m²</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Montant Encaissé</div>
          <div class="kpi-value mono" style="color:var(--jade)">${formatDa(encaisse)}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">Crédits / À Terme</div>
          <div class="kpi-value mono" style="color:var(--rose)">${formatDa(credits)}</div>
        </div>
        ${
          perms.canViewPrixAchat
            ? `<div class="kpi-card">
                <div class="kpi-label">Marge Brute Estimée</div>
                <div class="kpi-value mono">${formatDa(margeEstimee)}</div>
              </div>`
            : ""
        }
      </div>
    </div>

    <div style="display:grid;grid-template-columns:1fr 1.55fr;gap:16px;align-items:start">
      <div class="card">
        <h3 class="card-title" style="margin-bottom:12px">📍 Répartition par Site (Depot / Ihab / Zohir)</h3>
        ${SITES.map((site) => {
          const st = siteTotals[site];
          const isSel = state.statsSiteFilter === site;
          return `
            <div data-stats-site="${esc(site)}" style="padding:12px 14px;border-radius:12px;border:1.5px solid ${
            isSel ? "#0033ff" : "var(--border-strong)"
          };background:${isSel ? "linear-gradient(135deg,#243199 0%,#35279e 100%)" : "var(--bg-card)"};margin-bottom:10px;cursor:pointer">
              <div style="display:flex;justify-content:space-between;align-items:center">
                <strong style="font-size:14px;color:var(--ink-primary)">${site === "Depot" ? "🏭 Depot" : `🏪 ${esc(site)}`}</strong>
                <span class="mono" style="font-weight:900;color:var(--emerald);font-size:15px">${formatDa(st.ca)}</span>
              </div>
              <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ink-muted);margin-top:5px">
                <span>${st.count} facture(s) • ${formatM2(st.m2)} m²</span>
                <span class="mono">Encaissé : ${formatDa(st.encaisse)}</span>
              </div>
            </div>`;
        }).join("")}
      </div>

      <div class="card">
        <div class="card-header" style="flex-wrap:wrap">
          <h3 class="card-title">🏆 Articles les Plus Vendus (${state.statsSiteFilter === "Tous" ? "Tous les Sites" : esc(state.statsSiteFilter)})</h3>
          <div style="display:flex;gap:6px">
            <button class="pill-tab ${state.statsTopSort === "ca" ? "active" : ""}" data-stats-top-sort="ca">💰 Par CA (DA)</button>
            <button class="pill-tab ${state.statsTopSort === "qty" ? "active" : ""}" data-stats-top-sort="qty">📦 Par Quantité (m²/pc)</button>
          </div>
        </div>
        ${
          topProducts.length === 0
            ? `<div style="color:var(--ink-muted);padding:16px;text-align:center">Aucune vente enregistrée pour ce site sur la période sélectionnée.</div>`
            : `<div class="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>#</th>
                      <th>Article (Most Sold)</th>
                      <th>Quantité Vendue</th>
                      <th>Chiffre d'Affaires</th>
                    </tr>
                  </thead>
                  <tbody>
                    ${topProducts
                      .map((tp, i) => {
                        const metricVal = state.statsTopSort === "qty" ? tp.m2 + tp.pieces : tp.ca;
                        const pct = Math.max(6, Math.min(100, Math.round((metricVal / topMaxMetric) * 100)));
                        return `
                      <tr>
                        <td class="mono" style="font-weight:900;color:${i === 0 ? "#fde68a" : "#c8baff"}">${i === 0 ? "🥇" : i === 1 ? "🥈" : i === 2 ? "🥉" : i + 1}</td>
                        <td>
                          <strong>${esc(tp.name)}</strong>
                          <div style="font-size:11px;color:var(--ink-muted)">${esc(tp.usine)} • ${tp.ventes} vente(s)</div>
                          <div style="height:5px;background:rgba(151,125,255,0.22);border-radius:4px;margin-top:4px;overflow:hidden">
                            <div style="width:${pct}%;height:100%;background:linear-gradient(90deg,#ffccf2,#977dff,#0033ff);border-radius:4px"></div>
                          </div>
                        </td>
                        <td class="mono">
                          ${tp.cartons > 0 ? `<strong>${tp.cartons} crt</strong> (${formatM2(tp.m2)} m²)` : ""}
                          ${tp.pieces > 0 ? `${tp.cartons > 0 ? " + " : ""}<strong>${tp.pieces} pc</strong>` : ""}
                        </td>
                        <td class="mono" style="font-weight:900;color:var(--emerald)">${formatDa(tp.ca)}</td>
                      </tr>`;
                      })
                      .join("")}
                  </tbody>
                </table>
              </div>`
        }
      </div>
    </div>
  `;
}

// --- Tab 5: Clients & Soldes ---

function renderCustomersTab() {
  const q = normalizeTextFr(state.customerSearch);
  const getCustInvoices = (c) =>
    state.invoices.filter((i) => i.client?.id === c.id || (c.nom && normalizeTextFr(i.client?.nom) === normalizeTextFr(c.nom)));
  const getLiveSolde = (c) => {
    const invReste = getCustInvoices(c)
      .filter((i) => i.statut !== "Annulée")
      .reduce((s, i) => s + Math.max(0, Number(i.resteAPayer) || 0), 0);
    return round2(Math.max(Number(c.dette) || 0, invReste));
  };
  const list = state.customers
    .filter((c) => !q || normalizeTextFr(`${c.nom} ${c.tel} ${c.adresse}`).includes(q))
    .sort((a, b) => (b.isFavorite ? 1 : 0) - (a.isFavorite ? 1 : 0) || String(a.nom || "").localeCompare(String(b.nom || ""), "fr"));
  const totalCreances = round2(state.customers.reduce((s, c) => s + getLiveSolde(c), 0));
  const clientsWithDebt = state.customers.filter((c) => getLiveSolde(c) > 0.01).length;
  const favCount = state.customers.filter((c) => c.isFavorite).length;
  const selected = list.find((c) => c.id === state.selectedCustomerId) || list[0] || null;
  const custInvoices = selected ? getCustInvoices(selected).sort((a, b) => String(b.date || "").localeCompare(String(a.date || ""))) : [];
  const selectedSolde = selected ? getLiveSolde(selected) : 0;
  const custVersements = selected
    ? state.caisseMovements.filter(
        (m) =>
          (m.type === "versement" || normalizeTextFr(m.motif).includes("versement") || normalizeTextFr(m.motif).includes("remboursement")) &&
          normalizeTextFr(m.motif).includes(normalizeTextFr(selected.nom))
      )
    : [];

  return `
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Clients Enregistrés</div>
        <div class="kpi-value mono">${state.customers.length}</div>
        <div class="kpi-sub">⭐ ${favCount} client(s) favori(s) dans le Panier</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Clients avec Solde Dû</div>
        <div class="kpi-value mono" style="color:#fb7185">${clientsWithDebt}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Total Soldes Clients (Auto)</div>
        <div class="kpi-value mono" style="color:#fb7185">${formatDa(totalCreances)}</div>
      </div>
    </div>

    <div style="display:grid;grid-template-columns:1.15fr 1fr;gap:16px;align-items:start">
      <div class="card">
        <div class="card-header" style="flex-wrap:wrap">
          <input id="cust-search-input" class="input" style="flex:1;min-width:200px" placeholder="Rechercher client (nom, tél, adresse)..." value="${esc(state.customerSearch)}" />
          <button id="new-customer-btn" class="btn btn-primary">+ Nouveau Client</button>
        </div>

        <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(200px,1fr));gap:9px;max-height:64vh;overflow-y:auto">
          ${
            list.length === 0
              ? `<div style="grid-column:1/-1;text-align:center;padding:24px;color:var(--ink-muted)">Aucun client trouvé.</div>`
              : list
                  .map((c) => {
                    const solde = getLiveSolde(c);
                    const hasDebt = solde > 0.01;
                    const invCount = getCustInvoices(c).length;
                    const isSel = selected?.id === c.id;
                    return `
              <div data-select-cust="${esc(c.id)}" style="padding:11px;border-radius:13px;cursor:pointer;display:flex;flex-direction:column;gap:6px;border:1.5px solid ${
                isSel ? "#0033ff" : c.isFavorite ? "rgba(151,125,255,0.75)" : hasDebt ? "rgba(225,29,72,0.45)" : "var(--border-strong)"
              };background:${isSel ? "linear-gradient(135deg,#243199 0%,#35279e 100%)" : "var(--bg-card)"}">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:6px">
                  <strong style="font-size:13.5px;color:var(--ink-primary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(c.nom)}</strong>
                  <button type="button" class="btn btn-sm ${c.isFavorite ? "btn-emerald" : "btn-secondary"}" data-toggle-fav-cust="${esc(c.id)}" title="${c.isFavorite ? "Retirer favori" : "Mettre en favori"}" style="min-height:26px;padding:0 7px">${c.isFavorite ? "⭐" : "☆"}</button>
                </div>
                <div style="font-size:11.5px;color:var(--ink-muted)">${esc(c.tel || "Sans tél")} • ${invCount} bon(s)</div>
                ${
                  hasDebt
                    ? `<span class="voyant-red mono" style="font-size:12px;text-align:center">SOLDE : ${formatDa(solde)}</span>`
                    : `<span class="voyant-green" style="font-size:11.5px;text-align:center">À JOUR (0 DA)</span>`
                }
                <div style="display:flex;gap:5px;margin-top:auto">
                  ${hasDebt ? `<button class="btn btn-emerald btn-sm" style="flex:1" data-pay-debt="${esc(c.id)}">💵 Verser</button>` : ""}
                  <button class="btn btn-secondary btn-sm" style="flex:1" data-edit-cust="${esc(c.id)}">✏️</button>
                  <button class="btn btn-danger btn-sm" data-delete-cust="${esc(c.id)}" title="Supprimer">🗑️</button>
                </div>
              </div>`;
                  })
                  .join("")
          }
        </div>
      </div>

      <div class="card">
        ${
          selected
            ? `
          <div class="card-header" style="flex-wrap:wrap">
            <div>
              <h2 class="card-title">${selected.isFavorite ? "⭐ " : ""}${esc(selected.nom)}</h2>
              <div style="font-size:12.5px;color:var(--ink-muted);margin-top:3px">📞 ${esc(selected.tel || "—")} • 📍 ${esc(selected.adresse || "—")}</div>
            </div>
            ${
              selectedSolde > 0.01
                ? `<span class="voyant-red mono">SOLDE ACTUEL : ${formatDa(selectedSolde)}</span>`
                : `<span class="voyant-green">COMPTE SOLDÉ</span>`
            }
          </div>

          <div style="margin-bottom:12px">
            <div class="kpi-card">
              <div class="kpi-label">Solde Actuel (Auto)</div>
              <div class="kpi-value mono" style="color:${selectedSolde > 0.01 ? "#fb7185" : "#34d399"}">${formatDa(selectedSolde)}</div>
            </div>
          </div>

          <div style="display:flex;gap:8px;margin-bottom:12px;flex-wrap:wrap">
            <button class="btn ${selected.isFavorite ? "btn-emerald" : "btn-secondary"}" data-toggle-fav-cust="${esc(selected.id)}">
              ${selected.isFavorite ? "⭐ Favori (Panier)" : "☆ Mettre en Favori"}
            </button>
            ${selectedSolde > 0.01 ? `<button class="btn btn-emerald" data-pay-debt="${esc(selected.id)}">💵 Encaisser Versement</button>` : ""}
            <button class="btn btn-secondary" data-edit-cust="${esc(selected.id)}">✏️ Modifier</button>
            <button class="btn btn-danger" data-delete-cust="${esc(selected.id)}">🗑️ Supprimer</button>
          </div>

          <h3 class="card-title" style="font-size:13.5px;margin-bottom:6px">🧾 Bons &amp; Factures (${custInvoices.length})</h3>
          <div class="table-wrap" style="max-height:240px;overflow-y:auto;margin-bottom:12px">
            <table>
              <thead><tr><th>Réf</th><th>Date</th><th>Net</th><th>Reste</th><th></th></tr></thead>
              <tbody>
                ${
                  custInvoices.length === 0
                    ? `<tr><td colspan="5" style="text-align:center;color:var(--ink-muted)">Aucune facture.</td></tr>`
                    : custInvoices
                        .map(
                          (inv) => `
                      <tr>
                        <td class="mono"><strong>${esc(inv.reference)}</strong>${inv.statut === "Annulée" ? ` <span class="chip chip-bad" style="font-size:9px">ANNULÉE</span>` : ""}</td>
                        <td style="font-size:11.5px">${esc(formatDateTimeFr(inv.date).slice(0, 10))}</td>
                        <td class="mono">${formatDa(inv.totalNet)}</td>
                        <td class="mono" style="color:${inv.resteAPayer > 0 ? "#fb7185" : "#34d399"}">${formatDa(inv.resteAPayer)}</td>
                        <td><button class="btn btn-primary btn-sm" data-view-inv="${esc(inv.id)}">Voir</button></td>
                      </tr>`
                        )
                        .join("")
                }
              </tbody>
            </table>
          </div>

          <h3 class="card-title" style="font-size:13.5px;margin-bottom:6px">📒 Journal des Transactions (${custInvoices.length + custVersements.length})</h3>
          <div class="table-wrap" style="max-height:210px;overflow-y:auto">
            <table>
              <thead><tr><th>Date</th><th>Opération</th><th>Montant</th></tr></thead>
              <tbody>
                ${
                  custInvoices.length === 0 && custVersements.length === 0
                    ? `<tr><td colspan="3" style="text-align:center;color:var(--ink-muted)">Aucune transaction.</td></tr>`
                    : [
                        ...custInvoices.map((inv) => ({
                          date: inv.date || "",
                          label: `Facture #${inv.reference} (${inv.statut})`,
                          amt: formatDa(inv.totalNet),
                          col: inv.statut === "Annulée" ? "#94a3b8" : inv.resteAPayer > 0.01 ? "#fb7185" : "#34d399",
                        })),
                        ...custVersements.map((m) => ({
                          date: m.date || "",
                          label: `Versement : ${m.motif}`,
                          amt: `-${formatDa(m.montant)}`,
                          col: "#34d399",
                        })),
                      ]
                        .sort((a, b) => String(b.date).localeCompare(String(a.date)))
                        .map(
                          (row) => `
                      <tr>
                        <td class="mono" style="font-size:11px">${esc(String(row.date).slice(0, 10))}</td>
                        <td style="font-size:12px">${esc(row.label)}</td>
                        <td class="mono" style="font-weight:900;color:${row.col}">${esc(row.amt)}</td>
                      </tr>`
                        )
                        .join("")
                }
              </tbody>
            </table>
          </div>`
            : `<div style="color:var(--ink-muted);padding:20px;text-align:center">Sélectionnez un client à gauche.</div>`
        }
      </div>
    </div>
  `;
}

// --- Tab 6: Fournisseurs (Carreaux + Versement/Chargement Indépendant Caisse + PDF Cumulatif & Photo WA) ---

function formatSupplierSignedBalance(solde) {
  const v = round2(Number(solde) || 0);
  if (v > 0.01) return `-${formatDa(v)} (Dû)`;
  if (v < -0.01) return `+${formatDa(-v)} (Avance)`;
  return "0 DA (Soldé)";
}

function computeSupplierRunningMap(supplierId) {
  const sup = state.suppliers.find((s) => s.id === supplierId);
  const currentSolde = round2(Number(sup?.soldeDette) || 0);
  const asc = state.supplierMovements
    .filter((m) => m.supplierId === supplierId)
    .slice()
    .sort((a, b) => String(a.date || "").localeCompare(String(b.date || "")));
  const netMoves = asc.reduce((sum, m) => sum + (m.type === "versement" ? -(Number(m.montant) || 0) : Number(m.montant) || 0), 0);
  let running = round2(currentSolde - netMoves);
  const afterById = new Map();
  for (const m of asc) {
    running = m.type === "versement" ? round2(running - (Number(m.montant) || 0)) : round2(running + (Number(m.montant) || 0));
    afterById.set(m.id, running);
  }
  return { opening: round2(currentSolde - netMoves), asc, afterById };
}

function openCumulativeSuppliersPdfPrint(filterSupplierId = null) {
  const sups = filterSupplierId ? state.suppliers.filter((s) => s.id === filterSupplierId) : state.suppliers;
  const supMap = new Map(state.suppliers.map((s) => [s.id, s]));
  const movs = (filterSupplierId
    ? state.supplierMovements.filter((m) => m.supplierId === filterSupplierId)
    : state.supplierMovements
  )
    .slice()
    .sort((a, b) => String(a.date || "").localeCompare(String(b.date || "")));
  const running = new Map();
  for (const s of sups) {
    const sm = movs.filter((m) => m.supplierId === s.id);
    const net = sm.reduce((sum, m) => sum + (m.type === "versement" ? -(Number(m.montant) || 0) : Number(m.montant) || 0), 0);
    running.set(s.id, round2((Number(s.soldeDette) || 0) - net));
  }
  const rowsHtml = movs
    .map((m) => {
      const sName = supMap.get(m.supplierId)?.nom || m.supplierId;
      const prev = running.get(m.supplierId) || 0;
      const next = m.type === "versement" ? round2(prev - (Number(m.montant) || 0)) : round2(prev + (Number(m.montant) || 0));
      running.set(m.supplierId, next);
      return `<tr>
        <td>${esc(String(m.date || "").slice(0, 16).replace("T", " "))}</td>
        <td><strong>${esc(sName)}</strong></td>
        <td style="color:${m.type === "versement" ? "#047857" : "#b91c1c"};font-weight:700">${m.type === "versement" ? "VERSEMENT (+)" : "CHARGEMENT (−)"}</td>
        <td>${esc(m.motif || "")}${m.pieceJointeRef ? ` [BL: ${esc(m.pieceJointeRef)}]` : ""}</td>
        <td style="text-align:right;font-weight:700">${m.type === "versement" ? "+" : "−"}${formatDa(m.montant)}</td>
        <td style="text-align:right;font-weight:700;color:${next > 0.01 ? "#b91c1c" : "#047857"}">${esc(formatSupplierSignedBalance(next))}</td>
      </tr>`;
    })
    .join("");
  const summaryHtml = sups
    .map(
      (s) => `<tr>
        <td><strong>${esc(s.nom)}</strong></td>
        <td>${esc(s.usineRepresentee || "—")}</td>
        <td style="text-align:right">${formatDa(s.totalAchats || 0)}</td>
        <td style="text-align:right;font-weight:900;color:${Number(s.soldeDette) > 0.01 ? "#b91c1c" : "#047857"}">${esc(formatSupplierSignedBalance(s.soldeDette))}</td>
      </tr>`
    )
    .join("");
  const buildSupDoc = (autoPrint) => `<!doctype html><html><head><meta charset="utf-8"><title>Suivi Cumulatif Fournisseurs — ${esc(state.storeInfo.nom || "CASACERAM")}</title>
  <style>@page{size:A4 portrait;margin:12mm}body{font-family:Arial,sans-serif;padding:24px;color:#0f172a}h1{margin:0 0 4px}table{width:100%;border-collapse:collapse;margin:12px 0 22px}th,td{border:1px solid #cbd5e1;padding:7px 9px;font-size:12px}th{background:#0f172a;color:#fff;text-align:left}.note{font-size:12px;color:#475569;margin-bottom:14px}</style></head>
  <body>
    <h1>${esc(state.storeInfo.nom || "CASACERAM")} — SUIVI CUMULATIF FOURNISSEURS</h1>
    <div class="note">Édité le ${esc(new Date().toLocaleString("fr-FR"))} • Compte indépendant de la caisse journalière • Suivi continu (solde négatif = somme due)</div>
    <h3>1. Soldes Actifs</h3>
    <table><thead><tr><th>Fournisseur</th><th>Usine</th><th style="text-align:right">Total Chargements</th><th style="text-align:right">Solde Actuel</th></tr></thead><tbody>${summaryHtml}</tbody></table>
    <h3>2. Journal Cumulatif Complet des Transactions (${movs.length})</h3>
    <table><thead><tr><th>Date</th><th>Fournisseur</th><th>Opération</th><th>Note / BL</th><th style="text-align:right">Montant</th><th style="text-align:right">Solde Après</th></tr></thead><tbody>${rowsHtml || '<tr><td colspan="6">Aucune transaction.</td></tr>'}</tbody></table>
    ${autoPrint ? "<script>window.onload=function(){window.print();}</script>" : ""}
  </body></html>`;

  if (isDesktopApp && typeof desktopApi?.saveHtmlPdf === "function") {
    const slug = filterSupplierId ? (supMap.get(filterSupplierId)?.nom || "Fournisseur").replace(/[^a-zA-Z0-9_-]/g, "_") : "Tous";
    desktopApi
      .saveHtmlPdf(buildSupDoc(false), {
        filename: `Suivi_Fournisseurs_${slug}_${todayIso()}.pdf`,
        silent: false,
        openAfterSave: true,
        landscape: false,
        pageSize: "A4",
      })
      .then((res) => {
        if (res?.ok) showToast("📄 PDF Suivi Fournisseurs enregistré.");
      })
      .catch(() => showToast("Erreur lors de la création du PDF fournisseurs."));
    return;
  }
  const win = window.open("", "_blank");
  if (!win) return showToast("Autorisez les pop-ups pour télécharger/imprimer le PDF.");
  win.document.write(buildSupDoc(true));
  win.document.close();
}

function downloadSupplierReceiptPngAndWa({ supplierName, operationType, montant, ancienSolde, nouveauSolde, note, dateIso }) {
  const canvas = document.createElement("canvas");
  canvas.width = 900;
  canvas.height = 560;
  const ctx = canvas.getContext("2d");
  if (!ctx) return;
  const isVers = operationType === "versement";
  ctx.fillStyle = "#ffffff";
  ctx.fillRect(0, 0, 900, 560);
  ctx.fillStyle = "#0f172a";
  ctx.fillRect(0, 0, 900, 108);
  ctx.fillStyle = "#facc15";
  ctx.font = "bold 30px Arial";
  ctx.fillText(state.storeInfo.nom || "CASACERAM", 32, 48);
  ctx.fillStyle = "#e2e8f0";
  ctx.font = "bold 17px Arial";
  ctx.fillText("SUIVI FOURNISSEUR • COMPTE INDÉPENDANT DE LA CAISSE", 32, 82);

  ctx.fillStyle = isVers ? "#ecfdf5" : "#fff1f2";
  ctx.fillRect(32, 130, 836, 78);
  ctx.strokeStyle = isVers ? "#10b981" : "#f43f5e";
  ctx.lineWidth = 3;
  ctx.strokeRect(32, 130, 836, 78);
  ctx.fillStyle = isVers ? "#047857" : "#be123c";
  ctx.font = "bold 28px Arial";
  ctx.fillText(isVers ? "VERSEMENT FOURNISSEUR" : "CHARGEMENT FOURNISSEUR", 52, 178);
  ctx.textAlign = "right";
  ctx.fillText(`${isVers ? "+" : "-"}${formatDa(montant)}`, 846, 178);
  ctx.textAlign = "left";

  ctx.fillStyle = "#0f172a";
  ctx.font = "bold 22px Arial";
  ctx.fillText(`Fournisseur : ${supplierName}`, 36, 250);
  ctx.fillStyle = "#475569";
  ctx.font = "18px Arial";
  ctx.fillText(`Date : ${String(dateIso || "").slice(0, 16).replace("T", " ")}`, 36, 284);
  if (note) ctx.fillText(`Note : ${note}`, 36, 316);

  const fmtSolde = (v) => formatSupplierSignedBalance(v);
  ctx.fillStyle = "#f8fafc";
  ctx.fillRect(32, 345, 836, 145);
  ctx.strokeStyle = "#94a3b8";
  ctx.lineWidth = 2;
  ctx.strokeRect(32, 345, 836, 145);
  ctx.fillStyle = "#334155";
  ctx.font = "bold 22px Arial";
  ctx.fillText("Ancien Solde :", 56, 398);
  ctx.textAlign = "right";
  ctx.fillText(fmtSolde(ancienSolde), 842, 398);
  ctx.textAlign = "left";
  ctx.fillStyle = "#0f172a";
  ctx.font = "bold 28px Arial";
  ctx.fillText("Nouveau Solde :", 56, 456);
  ctx.textAlign = "right";
  ctx.fillStyle = nouveauSolde > 0.01 ? "#b91c1c" : "#047857";
  ctx.fillText(fmtSolde(nouveauSolde), 842, 456);

  const pngUrl = canvas.toDataURL("image/png");
  const a = document.createElement("a");
  a.href = pngUrl;
  a.download = `recu_fournisseur_${String(supplierName).replace(/[^a-z0-9]/gi, "_")}_${Date.now()}.png`;
  a.click();

  const waDigits = String(state.storeInfo.gerantWaPhone || state.storeInfo.tel || "0676754124").replace(/\D/g, "");
  const dzPhone = waDigits.startsWith("0") ? `213${waDigits.slice(1)}` : waDigits;
  const waText = encodeURIComponent(
    `*${state.storeInfo.nom || "CASACERAM"} — ${isVers ? "VERSEMENT" : "CHARGEMENT"} FOURNISSEUR*\nFournisseur : *${supplierName}*\nMontant : *${isVers ? "+" : "-"}${formatDa(montant)}*\nAncien Solde : *${fmtSolde(ancienSolde)}*\nNouveau Solde : *${fmtSolde(nouveauSolde)}*${note ? `\nNote : ${note}` : ""}\n_(Compte indépendant de la caisse)_`
  );
  window.open(`https://wa.me/${dzPhone}?text=${waText}`, "_blank");
}

function renderSuppliersTab() {
  const totalDette = round2(state.suppliers.filter((f) => Number(f.soldeDette) > 0.01).reduce((s, f) => s + (Number(f.soldeDette) || 0), 0));
  const owedCount = state.suppliers.filter((f) => Number(f.soldeDette) > 0.01).length;
  const selected = state.suppliers.find((s) => s.id === state.selectedSupplierId) || state.suppliers[0] || null;
  const movs = selected
    ? state.supplierMovements
        .filter((m) => m.supplierId === selected.id)
        .slice()
        .sort((a, b) => String(b.date || "").localeCompare(String(a.date || "")))
    : [];
  const runningInfo = selected ? computeSupplierRunningMap(selected.id) : { afterById: new Map() };

  return `
    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Fournisseurs / Usines</div>
        <div class="kpi-value mono">${state.suppliers.length}</div>
        <div class="kpi-sub">Indépendant de la caisse journalière</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Fournisseurs À Régler</div>
        <div class="kpi-value mono" style="color:#fb7185">${owedCount}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Solde Total Dû aux Fournisseurs</div>
        <div class="kpi-value mono" style="color:${totalDette > 0 ? "#fb7185" : "#34d399"}">${totalDette > 0.01 ? `-${formatDa(totalDette)}` : "0 DA"}</div>
      </div>
    </div>

    <div style="display:grid;grid-template-columns:1.1fr 1.15fr;gap:16px;align-items:start">
      <div class="card">
        <div class="card-header" style="flex-wrap:wrap">
          <h2 class="card-title">Fournisseurs (Carreaux)</h2>
          <div style="display:flex;gap:6px;flex-wrap:wrap">
            <button id="suppliers-cumulative-pdf-btn" class="btn btn-secondary btn-sm">📄 PDF Suivi Cumulatif</button>
            ${state.suppliers.length > 0 ? `<button id="clear-all-suppliers-btn" class="btn btn-danger btn-sm" title="Supprimer tous les fournisseurs">🗑️</button>` : ""}
            <button id="new-supplier-btn" class="btn btn-primary btn-sm">+ Fournisseur</button>
          </div>
        </div>
        ${
          state.suppliers.length === 0
            ? `<div style="text-align:center;padding:28px 14px;color:var(--ink-muted)">
                <div style="font-size:14px;font-weight:800;color:var(--ink-primary);margin-bottom:6px">Aucun fournisseur enregistré</div>
                <div style="font-size:12.5px;margin-bottom:12px">Ajoutez vos fournisseurs pour suivre vos chargements et versements (indépendant de la caisse).</div>
              </div>`
            : `<div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(195px,1fr));gap:9px">
                ${state.suppliers
                  .map((s) => {
                    const owes = Number(s.soldeDette) > 0.01;
                    const adv = Number(s.soldeDette) < -0.01;
                    const isSel = selected?.id === s.id;
                    return `
              <div style="padding:11px;border:1.5px solid ${
                isSel ? "#0033ff" : owes ? "rgba(225,29,72,0.5)" : "rgba(5,150,105,0.45)"
              };background:${isSel ? "linear-gradient(135deg,#243199 0%,#35279e 100%)" : "var(--bg-card)"};border-radius:13px;cursor:pointer;display:flex;flex-direction:column;gap:6px" data-select-sup="${esc(s.id)}">
                <div style="display:flex;justify-content:space-between;align-items:center;gap:4px">
                  <span class="chip chip-violet" style="font-size:10px;padding:1px 6px">${esc(s.usineRepresentee || "USINE")}</span>
                  <div style="display:flex;gap:3px">
                    <button type="button" class="btn btn-secondary btn-sm" data-edit-sup="${esc(s.id)}" style="min-height:24px;padding:0 6px">✏️</button>
                    <button type="button" class="btn btn-danger btn-sm" data-delete-sup="${esc(s.id)}" style="min-height:24px;padding:0 6px">🗑️</button>
                  </div>
                </div>
                <strong style="font-size:13.5px;color:var(--ink-primary);white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(s.nom)}</strong>
                ${
                  owes
                    ? `<span class="voyant-red mono" style="font-size:12px;text-align:center">${esc(formatSupplierSignedBalance(s.soldeDette))}</span>`
                    : adv
                    ? `<span class="voyant-green mono" style="font-size:12px;text-align:center">${esc(formatSupplierSignedBalance(s.soldeDette))}</span>`
                    : `<span class="voyant-green" style="font-size:11.5px;text-align:center">0 DA (Soldé)</span>`
                }
                <div class="mono" style="font-size:11px;color:var(--ink-muted)">Chg: ${formatDa(s.totalAchats || 0)}</div>
              </div>`;
                  })
                  .join("")}
              </div>`
        }
      </div>

      <div class="card">
        ${
          selected
            ? `
          <div class="card-header" style="flex-wrap:wrap">
            <div>
              <h2 class="card-title">${esc(selected.nom)}</h2>
              <div style="font-size:12px;color:#94a3b8">${esc(selected.usineRepresentee || "")} • Calcul continu (solde négatif = dû)</div>
            </div>
            <div style="display:flex;gap:6px;align-items:center;flex-wrap:wrap">
              <button id="supplier-single-pdf-btn" data-sup-id="${esc(selected.id)}" class="btn btn-secondary btn-sm">📄 PDF Relevé</button>
              ${
                Number(selected.soldeDette) > 0.01
                  ? `<span class="voyant-red mono" style="font-size:13.5px">${esc(formatSupplierSignedBalance(selected.soldeDette))}</span>`
                  : `<span class="voyant-green mono" style="font-size:13.5px">${esc(formatSupplierSignedBalance(selected.soldeDette))}</span>`
              }
            </div>
          </div>

          <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-bottom:16px">
            <div style="background:rgba(244,63,94,0.12);border:1.5px solid rgba(244,63,94,0.45);border-radius:12px;padding:12px">
              <div style="font-weight:900;color:#fda4af;margin-bottom:8px;font-size:13px">📦 CHARGEMENT (− Solde / + Dette)</div>
              <label class="field-label">Montant Chargement (DA)</label>
              <input id="quick-sup-load-amt" type="text" inputmode="decimal" class="input mono" placeholder="Ex: 250000" />
              <label class="field-label" style="margin-top:8px">Note / N° BL (optionnel)</label>
              <input id="quick-sup-load-note" class="input" placeholder="Ex: Camion 60/60 BATI" />
              <button id="quick-sup-load-btn" data-sup-id="${esc(selected.id)}" class="btn btn-danger" style="width:100%;margin-top:10px;font-weight:900">+ Ajouter Chargement</button>
            </div>

            <div style="background:rgba(16,185,129,0.12);border:1.5px solid rgba(16,185,129,0.45);border-radius:12px;padding:12px">
              <div style="font-weight:900;color:#6ee7b7;margin-bottom:8px;font-size:13px">💸 VERSEMENT (+ Solde / − Dette)</div>
              <label class="field-label">Montant Versé (DA)</label>
              <input id="quick-sup-pay-amt" type="text" inputmode="decimal" class="input mono" placeholder="Ex: 100000" />
              <label class="field-label" style="margin-top:8px">Note / Reçu (optionnel)</label>
              <input id="quick-sup-pay-note" class="input" placeholder="Ex: Versement espèces" />
              <button id="quick-sup-pay-btn" data-sup-id="${esc(selected.id)}" class="btn btn-emerald" style="width:100%;margin-top:10px;font-weight:900">✓ Enregistrer Versement</button>
            </div>
          </div>

          <h3 class="card-title" style="font-size:14px;margin-bottom:8px">Suivi Continu Chargements &amp; Versements (${movs.length})</h3>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Date</th><th>Opération</th><th>Note / Réf</th><th>Montant</th><th>Solde Après</th></tr></thead>
              <tbody>
                ${
                  movs.length === 0
                    ? `<tr><td colspan="5" style="text-align:center;color:var(--ink-muted)">Aucun chargement ni versement enregistré.</td></tr>`
                    : movs
                        .map((m) => {
                          const balAfter = runningInfo.afterById.get(m.id);
                          return `
                    <tr>
                      <td style="font-size:12px" class="mono">${esc(formatDateTimeFr(m.date))}</td>
                      <td><span class="chip ${m.type === "versement" ? "chip-ok" : "chip-bad"}">${m.type === "versement" ? "💸 Versement (+)" : "📦 Chargement (−)"}</span></td>
                      <td>${esc(m.motif)} ${m.pieceJointeRef ? `<br><span class="mono" style="font-size:11px">${esc(m.pieceJointeRef)}</span>` : ""}</td>
                      <td class="mono" style="font-weight:900;color:${m.type === "versement" ? "#34d399" : "#fb7185"}">${m.type === "versement" ? "+" : "−"}${formatDa(m.montant)}</td>
                      <td class="mono" style="font-weight:900;color:${balAfter > 0.01 ? "#fb7185" : "#34d399"}">${balAfter !== undefined ? esc(formatSupplierSignedBalance(balAfter)) : "—"}</td>
                    </tr>`;
                        })
                        .join("")
                }
              </tbody>
            </table>
          </div>`
            : `<div style="color:var(--ink-muted)">Sélectionnez un fournisseur à gauche.</div>`
        }
      </div>
    </div>
  `;
}

// --- Minimalist Daily Compte Rendu PDF (Magasins Ihab & Zohir) ---

function getPartnerStoreInvoicesForDate(partnerName, dateStr) {
  const needle = normalizeTextFr(partnerName);
  const targetDate = String(dateStr || new Date().toISOString().slice(0, 10)).slice(0, 10);
  return state.invoices
    .filter((inv) => {
      if (!inv || inv.statut === "Annulée" || inv.isDevis) return false;
      if (!String(inv.date || "").startsWith(targetDate)) return false;
      const clientHay = normalizeTextFr(inv.client?.nom || "");
      const siteHay = normalizeTextFr(inv.magasin || "");
      return clientHay.includes(needle) || siteHay.includes(needle);
    })
    .slice()
    .sort((a, b) => String(a.date || "").localeCompare(String(b.date || "")));
}

function openPartnerStoreDailyPdf(partnerName, dateStr) {
  const targetDate = String(dateStr || new Date().toISOString().slice(0, 10)).slice(0, 10);
  const matching = getPartnerStoreInvoicesForDate(partnerName, targetDate);
  const totalCa = round2(matching.reduce((s, inv) => s + (Number(inv.totalNet) || 0), 0));
  const totalRecu = round2(matching.reduce((s, inv) => s + (Number(inv.montantPaye) || 0), 0));
  const totalReste = round2(Math.max(0, totalCa - totalRecu));
  const storeName = state.storeInfo.nom || "CASACERAM";
  const displayDate = (() => {
    const [y, m, d] = targetDate.split("-");
    return y && m && d ? `${d}/${m}/${y}` : targetDate;
  })();

  const bonsHtml =
    matching.length === 0
      ? `<div style="border:1px solid #cbd5e1;padding:24px;text-align:center;color:#475569;font-size:13px">Aucune facture enregistrée pour <strong>${esc(partnerName)}</strong> le ${esc(displayDate)}.</div>`
      : matching
          .map((inv, idx) => {
            const timePart = String(inv.date || "").slice(11, 16) || "";
            const rows = [
              ...(inv.articles || []).map((a) => {
                const f = resolveArticleFinancials(a);
                const qtyLabel = f.pieceOnly
                  ? `${a.pieces || a.cartons} pc`
                  : `${a.cartons} crt (${formatM2(f.m2Main)} m²)`;
                const unitPrice = f.pieceOnly ? f.prixPc : f.prixM2;
                return `<tr>
                  <td>${esc(formatCleanInvoiceDesignation(a))}</td>
                  <td style="text-align:center;white-space:nowrap">${esc(qtyLabel)}</td>
                  <td style="text-align:right;white-space:nowrap">${formatDa(unitPrice)}</td>
                  <td style="text-align:right;font-weight:700;white-space:nowrap">${formatDa(a.sousTotal)}</td>
                </tr>`;
              }),
              ...(inv.lignesLibres || []).map(
                (l) => `<tr>
                  <td>${esc(l.designation)}</td>
                  <td style="text-align:center;white-space:nowrap">${esc(l.quantite)} ${esc(l.unite || "u")}</td>
                  <td style="text-align:right;white-space:nowrap">${formatDa(l.prixUnitaire)}</td>
                  <td style="text-align:right;font-weight:700;white-space:nowrap">${formatDa(l.sousTotal)}</td>
                </tr>`
              ),
            ].join("");
            const paye = round2(Number(inv.montantPaye) || 0);
            const reste = round2(Number(inv.resteAPayer) || 0);
            return `
              <div class="bon-block">
                <div class="bon-header">
                  <span><strong>BON N° ${idx + 1}</strong> &nbsp;•&nbsp; Réf #${esc(inv.reference)}${inv.client?.nom ? ` &nbsp;•&nbsp; ${esc(inv.client.nom)}` : ""}</span>
                  <span>${esc(displayDate)}${timePart ? ` à ${esc(timePart)}` : ""}</span>
                </div>
                <table>
                  <thead>
                    <tr>
                      <th>Article Vendu</th>
                      <th style="width:110px;text-align:center">Quantité</th>
                      <th style="width:95px;text-align:right">P.U</th>
                      <th style="width:105px;text-align:right">Montant</th>
                    </tr>
                  </thead>
                  <tbody>${rows || '<tr><td colspan="4" style="text-align:center;color:#64748b">Aucun article détaillé</td></tr>'}</tbody>
                </table>
                <div class="bon-footer">
                  <span>Total Facture : <strong>${formatDa(inv.totalNet)}</strong>${Number(inv.remise) > 0.01 ? ` (Remise ${formatDa(inv.remise)})` : ""}</span>
                  <span>Montant Reçu : <strong>${formatDa(paye)}</strong>${reste > 0.01 ? ` &nbsp;|&nbsp; Reste : <strong>${formatDa(reste)}</strong>` : ""}</span>
                </div>
              </div>`;
          })
          .join("");

  const fileSlug = `Compte_Rendu_${partnerName.replace(/[^a-zA-Z0-9]/g, "")}_${targetDate}`;
  const docHtml = `<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8" />
<title>${esc(fileSlug)}</title>
<style>
  @page { size: A4 portrait; margin: 12mm; }
  * { box-sizing: border-box; }
  body { font-family: Arial, Helvetica, sans-serif; color: #111; background: #fff; margin: 0; padding: 18px 22px; font-size: 12px; line-height: 1.35; }
  .toolbar { display:flex; justify-content:space-between; align-items:center; gap:8px; padding:10px 14px; background:#f1f5f9; border:1px solid #cbd5e1; border-radius:8px; margin-bottom:16px; }
  .toolbar button { padding:8px 14px; border:1px solid #0f172a; background:#0f172a; color:#fff; border-radius:6px; font-weight:700; cursor:pointer; font-size:12px; }
  .toolbar button.sec { background:#fff; color:#0f172a; }
  .header { display:flex; justify-content:space-between; align-items:flex-end; border-bottom:2px solid #111; padding-bottom:8px; margin-bottom:12px; }
  .header h1 { margin:0; font-size:18px; letter-spacing:0.4px; text-transform:uppercase; }
  .header .sub { font-size:11px; color:#444; margin-top:2px; }
  .kpi-row { display:grid; grid-template-columns:repeat(3,1fr); gap:8px; margin-bottom:14px; }
  .kpi { border:1px solid #111; padding:8px 10px; }
  .kpi .lbl { font-size:10px; text-transform:uppercase; color:#444; font-weight:700; }
  .kpi .val { font-size:16px; font-weight:900; margin-top:2px; }
  .bon-block { border:1px solid #222; margin-bottom:11px; page-break-inside:avoid; }
  .bon-header { display:flex; justify-content:space-between; background:#f4f4f5; border-bottom:1px solid #222; padding:5px 9px; font-size:11.5px; }
  table { width:100%; border-collapse:collapse; }
  th, td { border-bottom:1px solid #e2e8f0; padding:4px 8px; font-size:11px; text-align:left; }
  th { font-size:10px; text-transform:uppercase; color:#333; background:#fafafa; border-bottom:1px solid #999; }
  .bon-footer { display:flex; justify-content:space-between; padding:5px 9px; background:#fafafa; border-top:1px solid #999; font-size:11.5px; }
  .grand-total { border:2px solid #111; padding:10px 12px; margin-top:14px; display:flex; justify-content:space-between; align-items:center; page-break-inside:avoid; }
  .grand-total .big { font-size:16px; font-weight:900; }
  @media print { .no-print { display:none !important; } body { padding:0; } }
</style>
</head>
<body>
  <div class="toolbar no-print">
    <span><strong>${esc(fileSlug)}.pdf</strong> — Format Minimaliste A4 (Écono Encre)</span>
    <div style="display:flex;gap:8px">
      <button onclick="window.print()">🖨️ Imprimer / Enregistrer en PDF</button>
      <button class="sec" onclick="(function(){var b=new Blob([document.documentElement.outerHTML],{type:'text/html;charset=utf-8'});var a=document.createElement('a');a.href=URL.createObjectURL(b);a.download='${esc(fileSlug)}.html';a.click();})()">💾 Sauvegarder Fichier</button>
    </div>
  </div>
  <div class="header">
    <div>
      <h1>COMPTE RENDU JOURNALIER — ${esc(partnerName.toUpperCase())}</h1>
      <div class="sub">${esc(storeName)}${state.storeInfo.tel ? ` • Tél : ${esc(state.storeInfo.tel)}` : ""} • Récapitulatif fin de journée</div>
    </div>
    <div style="text-align:right">
      <div style="font-weight:900;font-size:13px">Date : ${esc(displayDate)}</div>
      <div class="sub">${matching.length} bon(s)</div>
    </div>
  </div>

  <div class="kpi-row">
    <div class="kpi"><div class="lbl">Chiffre d'Affaires du Jour</div><div class="val">${formatDa(totalCa)}</div></div>
    <div class="kpi"><div class="lbl">Total Montant Reçu</div><div class="val">${formatDa(totalRecu)}</div></div>
    <div class="kpi"><div class="lbl">${totalReste > 0.01 ? "Reste à Payer" : "Bons du Jour"}</div><div class="val">${totalReste > 0.01 ? formatDa(totalReste) : `${matching.length} Bon(s)`}</div></div>
  </div>

  ${bonsHtml}

  <div class="grand-total">
    <div>
      <div style="font-size:10px;text-transform:uppercase;color:#444;font-weight:700">Total Fin de Journée — ${esc(partnerName)} (${esc(displayDate)})</div>
      <div style="font-size:12px;margin-top:2px">${matching.length} facture(s) • Reçu : <strong>${formatDa(totalRecu)}</strong>${totalReste > 0.01 ? ` • Reste : <strong>${formatDa(totalReste)}</strong>` : ""}</div>
    </div>
    <div class="big">CA : ${formatDa(totalCa)}</div>
  </div>
  <script>window.onload=function(){setTimeout(function(){window.print();},180);};</script>
</body>
</html>`;

  if (isDesktopApp && typeof desktopApi?.saveHtmlPdf === "function") {
    const cleanPdfHtml = docHtml
      .replace(/<div class="toolbar">[\s\S]*?<\/div>/, "")
      .replace(/<script>[\s\S]*?<\/script>/, "");
    desktopApi
      .saveHtmlPdf(cleanPdfHtml, {
        filename: `${fileSlug}.pdf`,
        silent: false,
        openAfterSave: true,
        landscape: false,
        pageSize: "A4",
      })
      .then((res) => {
        if (res?.ok) showToast(`📄 Compte rendu ${partnerName} enregistré en PDF.`);
      })
      .catch(() => showToast("Erreur lors de la création du PDF Showroom."));
    return;
  }

  const win = window.open("", "_blank");
  if (!win) return showToast("Autorisez les pop-ups pour imprimer/enregistrer le PDF.");
  win.document.open();
  win.document.write(docHtml);
  win.document.close();
}

// --- Tab 7: Caisse & Clôture ---

function renderCaisseTab() {
  const scopedMovs = state.caisseMovements.filter((m) => {
    if (state.caisseSiteFilter === "Tous") return true;
    return (m.magasin || "Depot") === state.caisseSiteFilter;
  });
  const entrees = round2(scopedMovs.filter((m) => m.type === "entree").reduce((s, m) => s + (Number(m.montant) || 0), 0));
  const sorties = round2(scopedMovs.filter((m) => m.type === "sortie").reduce((s, m) => s + (Number(m.montant) || 0), 0));
  const solde = round2(entrees - sorties);

  const perSiteBalance = SITES.map((site) => {
    const sm = state.caisseMovements.filter((m) => (m.magasin || "Depot") === site);
    const e = round2(sm.filter((m) => m.type === "entree").reduce((s, m) => s + (Number(m.montant) || 0), 0));
    const so = round2(sm.filter((m) => m.type === "sortie").reduce((s, m) => s + (Number(m.montant) || 0), 0));
    return { site, entrees: e, sorties: so, solde: round2(e - so) };
  });

  const reportDate = state.partnerReportDate || new Date().toISOString().slice(0, 10);
  const ihabInvs = getPartnerStoreInvoicesForDate("Ihab", reportDate);
  const zohirInvs = getPartnerStoreInvoicesForDate("Zohir", reportDate);
  const ihabCa = round2(ihabInvs.reduce((s, i) => s + (Number(i.totalNet) || 0), 0));
  const ihabRecu = round2(ihabInvs.reduce((s, i) => s + (Number(i.montantPaye) || 0), 0));
  const zohirCa = round2(zohirInvs.reduce((s, i) => s + (Number(i.totalNet) || 0), 0));
  const zohirRecu = round2(zohirInvs.reduce((s, i) => s + (Number(i.montantPaye) || 0), 0));

  return `
    <div class="card" style="padding:14px 16px;border:1.5px solid rgba(151,125,255,0.58);background:linear-gradient(135deg,#1a247a 0%,#25329c 65%,#31238f 135%)">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:12px">
        <div>
          <h2 class="card-title" style="margin:0;color:var(--ink-accent)">📄 Compte Rendu Fin de Journée — Magasins Ihab &amp; Zohir (PDF Minimaliste)</h2>
          <div style="font-size:12px;color:var(--ink-muted);margin-top:2px">Un PDF épuré par magasin avant clôture : Bon N°1, articles vendus, montant reçu et Chiffre d'Affaires du jour</div>
        </div>
        <div style="display:flex;align-items:center;gap:8px">
          <label style="font-size:12px;font-weight:800;color:var(--ink-accent)">Date :</label>
          <input id="partner-report-date" type="date" class="input mono" style="width:155px" value="${esc(reportDate)}" />
        </div>
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
        <div style="background:var(--bg-card);border:1.5px solid rgba(0,51,255,0.3);border-radius:12px;padding:12px;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;box-shadow:var(--shadow-sm)">
          <div>
            <div style="font-weight:900;font-size:14.5px;color:var(--ink-primary)">🏪 IHAB — ${ihabInvs.length} bon(s)</div>
            <div class="mono" style="font-size:12.5px;color:var(--emerald);margin-top:3px">CA : <strong>${formatDa(ihabCa)}</strong> • Reçu : <strong>${formatDa(ihabRecu)}</strong></div>
          </div>
          <button id="caisse-pdf-ihab-btn" class="btn btn-primary btn-sm" style="font-weight:900">🖨️ PDF Ihab</button>
        </div>
        <div style="background:var(--bg-card);border:1.5px solid rgba(151,125,255,0.5);border-radius:12px;padding:12px;display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap;box-shadow:var(--shadow-sm)">
          <div>
            <div style="font-weight:900;font-size:14.5px;color:var(--ink-primary)">🏪 ZOHIR — ${zohirInvs.length} bon(s)</div>
            <div class="mono" style="font-size:12.5px;color:var(--ink-accent);margin-top:3px">CA : <strong>${formatDa(zohirCa)}</strong> • Reçu : <strong>${formatDa(zohirRecu)}</strong></div>
          </div>
          <button id="caisse-pdf-zohir-btn" class="btn btn-emerald btn-sm" style="font-weight:900">🖨️ PDF Zohir</button>
        </div>
      </div>
    </div>

    <div class="card" style="padding:12px 16px">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px">
        <div class="filter-bar">
          <span style="font-size:11.5px;font-weight:900;color:var(--ink-accent)">CAISSE PAR SITE :</span>
          ${["Tous", ...SITES]
            .map(
              (site) => `<button class="filter-chip ${state.caisseSiteFilter === site ? "active" : ""}" data-caisse-site="${esc(site)}">${site === "Tous" ? "💰 Toutes les Caisses" : site === "Depot" ? "🏭 Depot" : `🏪 ${esc(site)}`}</button>`
            )
            .join("")}
        </div>
        <button id="open-daily-archive-btn" class="btn btn-emerald btn-sm">📦 Sauvegarde PDF du Jour</button>
      </div>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card">
        <div class="kpi-label">Solde Caisse (${esc(state.caisseSiteFilter)})</div>
        <div class="kpi-value mono" style="color:var(--teal)">${formatDa(solde)}</div>
        <div class="kpi-sub">Entrées ${formatDa(entrees)} • Sorties ${formatDa(sorties)}</div>
      </div>
      ${perSiteBalance
        .map(
          (b) => `
        <div class="kpi-card" data-caisse-site="${esc(b.site)}" style="cursor:pointer;border-color:${state.caisseSiteFilter === b.site ? "#22d3ee" : "var(--border-strong)"}">
          <div class="kpi-label">${b.site === "Depot" ? "🏭 Depot" : `🏪 ${esc(b.site)}`}</div>
          <div class="kpi-value mono" style="color:${b.solde >= 0 ? "#34d399" : "#fb7185"}">${formatDa(b.solde)}</div>
          <div class="kpi-sub">+${formatDa(b.entrees)} / −${formatDa(b.sorties)}</div>
        </div>`
        )
        .join("")}
    </div>

    <div class="card">
      <div class="card-header" style="flex-wrap:wrap">
        <h2 class="card-title">Journal des Mouvements de Caisse (${esc(state.caisseSiteFilter)})</h2>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button id="add-caisse-entree-btn" class="btn btn-primary btn-sm">+ Entrée</button>
          <button id="add-caisse-sortie-btn" class="btn btn-danger btn-sm">- Dépense / Sortie</button>
          <button id="open-daily-count-btn" class="btn btn-secondary btn-sm">Pointage Fin de Journée</button>
        </div>
      </div>

      <div class="table-wrap">
        <table>
          <thead><tr><th>Date</th><th>Site</th><th>Type</th><th>Motif</th><th>Auteur</th><th>Montant</th></tr></thead>
          <tbody>
            ${
              scopedMovs.length === 0
                ? `<tr><td colspan="6" style="text-align:center;color:var(--ink-muted);padding:24px">Aucun mouvement de caisse pour ce site.</td></tr>`
                : scopedMovs
                    .map(
                      (m) => `
              <tr>
                <td style="font-size:12px" class="mono">${esc(formatDateTimeFr(m.date))}</td>
                <td><span class="chip chip-teal" style="font-size:10.5px">${esc(m.magasin || "Depot")}</span></td>
                <td><span class="chip ${m.type === "entree" ? "chip-ok" : "chip-bad"}">${m.type === "entree" ? "Entrée" : "Sortie"}</span></td>
                <td>${esc(m.motif)} ${m.referenceFacture ? `<span class="mono">(${esc(m.referenceFacture)})</span>` : ""}</td>
                <td>${esc(m.auteur)}</td>
                <td class="mono" style="font-weight:800;color:${m.type === "entree" ? "var(--jade)" : "var(--rose)"}">${m.type === "entree" ? "+" : "-"}${formatDa(m.montant)}</td>
              </tr>`
                    )
                    .join("")
            }
          </tbody>
        </table>
      </div>
    </div>

    ${
      state.dailyCaisseCounts.length > 0
        ? `
      <div class="card">
        <h3 class="card-title" style="margin-bottom:10px">Historique Clôtures Journalières</h3>
        <div class="table-wrap">
          <table>
            <thead><tr><th>Date</th><th>Site</th><th>Auteur</th><th>Théorique</th><th>Compté Réel</th><th>Écart</th></tr></thead>
            <tbody>
              ${state.dailyCaisseCounts
                .map(
                  (c) => `
                <tr>
                  <td style="font-size:12px">${esc(formatDateTimeFr(c.date))}</td>
                  <td>${esc(c.magasin)}</td>
                  <td>${esc(c.auteur)}</td>
                  <td class="mono">${formatDa(c.theorique)}</td>
                  <td class="mono">${formatDa(c.compteReel)}</td>
                  <td class="mono" style="font-weight:800;color:${c.ecart >= 0 ? "var(--jade)" : "var(--rose)"}">${formatDa(c.ecart)}</td>
                </tr>`
                )
                .join("")}
            </tbody>
          </table>
        </div>
      </div>`
        : ""
    }
  `;
}

// --- Tab 8: Équipe & Droits ---

function renderUsersTab() {
  return `
    <div class="card">
      <div class="card-header">
        <h2 class="card-title">Membres de l'Équipe (${state.staffUsers.length})</h2>
        <button id="new-user-btn" class="btn btn-primary">+ Nouvel Utilisateur</button>
      </div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Nom</th><th>Rôle</th><th>Site</th><th>PIN</th><th>Droits Clés</th><th>Actions</th></tr></thead>
          <tbody>
            ${state.staffUsers
              .map(
                (u) => `
              <tr>
                <td><strong>${esc(u.name)}</strong><br><span style="font-size:11.5px;color:var(--ink-muted)">${esc(u.phone || "")}</span></td>
                <td><span class="chip chip-teal">${esc(u.role.toUpperCase())}</span></td>
                <td>${esc(u.magasin)}</td>
                <td class="mono">••••</td>
                <td style="font-size:11.5px;color:var(--ink-secondary)">
                  ${u.canModifyStock ? "Stock ✓ " : "Stock 🔒 "}
                  ${u.canModifyPrices ? "Prix ✓ " : "Prix 🔒 "}
                  ${u.canViewPrixAchat ? "Achat ✓" : "Achat 🔒"}
                </td>
                <td>
                  <div style="display:flex;gap:6px">
                    <button class="btn btn-secondary btn-sm" data-edit-user="${esc(u.id)}">Modifier</button>
                    ${u.role !== "admin" ? `<button class="btn btn-danger btn-sm" data-del-user="${esc(u.id)}">Suppr.</button>` : ""}
                  </div>
                </td>
              </tr>`
              )
              .join("")}
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <h2 class="card-title">Politiques Globales par Rôle</h2>
      </div>
      <div style="display:grid;grid-template-columns:repeat(auto-fit,minmax(250px,1fr));gap:12px">
        ${state.rolePolicies
          .map(
            (p) => `
          <div style="padding:14px;border:1px solid var(--border);border-radius:12px;background:var(--bg-canvas)">
            <div style="display:flex;justify-content:space-between;align-items:center">
              <strong>${esc(p.displayName)}</strong>
              <span class="chip chip-neutral mono">${esc(p.roleId)}</span>
            </div>
            <p style="font-size:12px;color:var(--ink-secondary)">${esc(p.description)}</p>
            <div style="font-size:12px;color:var(--ink-primary);display:flex;flex-direction:column;gap:3px;margin-bottom:10px">
              <span>• Prix d'achat visible : <strong>${p.canViewPrixAchat ? "Oui" : "Non"}</strong></span>
              <span>• Modifier tarifs / remises : <strong>${p.canModifyPrices ? "Oui" : "Non"}</strong></span>
              <span>• Modifier stock : <strong>${p.canModifyStock ? "Oui" : "Non"}</strong></span>
              <span>• Supprimer factures : <strong>${p.canDeleteInvoices ? "Oui" : "Non"}</strong></span>
            </div>
            ${
              p.roleId !== "admin"
                ? `<button class="btn btn-secondary btn-sm" data-edit-policy="${esc(p.roleId)}">Configurer Rôle</button>`
                : `<span style="font-size:11.5px;color:var(--ink-muted)">Admin protégé</span>`
            }
          </div>`
          )
          .join("")}
      </div>
    </div>
  `;
}

// --- Tab 9: Réglages ---

function renderSettingsTab() {
  const s = state.settings;
  const info = state.storeInfo;
  if (!state.invoiceStudioDraft) {
    state.invoiceStudioDraft = getActiveInvoiceTemplate();
  }
  const studioHtml = renderInvoiceStudioCard({
    draftTemplate: state.invoiceStudioDraft,
    activeTab: state.invoiceStudioTab || "logo",
    storeInfo: info,
    helpers: getInvoiceRenderHelpers(),
  });
  return `
    ${studioHtml}

    <div class="card">
      <div class="card-header">
        <h2 class="card-title">Informations Dépôt &amp; En-tête Facture</h2>
        <button id="save-store-info-btn" class="btn btn-primary">Enregistrer</button>
      </div>
      <div class="form-grid">
        <div><label class="field-label">Nom Commercial</label><input id="si-nom" class="input" value="${esc(info.nom)}" /></div>
        <div><label class="field-label">Nom Arabe</label><input id="si-arabe" class="input" value="${esc(info.nomArabe)}" /></div>
        <div><label class="field-label">Téléphone Principal (WhatsApp)</label><input id="si-tel" class="input" value="${esc(info.tel)}" /></div>
        <div><label class="field-label">Téléphone Dépôt</label><input id="si-tel2" class="input" value="${esc(info.tel2)}" /></div>
        <div style="grid-column:1/-1"><label class="field-label">Adresse</label><input id="si-adresse" class="input" value="${esc(info.adresse)}" /></div>
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <h2 class="card-title">Préférences Poste &amp; Impression</h2>
        <button id="save-settings-btn" class="btn btn-primary">Enregistrer Préférences</button>
      </div>
      <div class="form-grid">
        <div>
          <label class="field-label">Format Impression</label>
          <select id="st-print" class="select">
            <option value="A4" ${s.printFormat === "A4" ? "selected" : ""}>A4 Standard</option>
            <option value="A5" ${s.printFormat === "A5" ? "selected" : ""}>A5 Compact</option>
          </select>
        </div>
        <div>
          <label class="field-label">Site Actif</label>
          <input class="input" value="Depot" disabled />
        </div>
        <div>
          <label class="field-label">Opérateur Principal</label>
          <input id="st-seller-name" class="input" value="${esc(s.deviceSellerName || "Kader")}" />
        </div>
        <div>
          <label class="field-label">Tél Opérateur</label>
          <input id="st-seller-phone" class="input" value="${esc(s.deviceSellerPhone)}" />
        </div>
      </div>
      <div style="display:flex;gap:18px;flex-wrap:wrap;margin-top:14px">
        <label style="display:flex;align-items:center;gap:8px;font-weight:700">
          <input type="checkbox" id="st-sound" ${s.enableSoundAlerts ? "checked" : ""} /> Sons d'alerte Dépôt
        </label>
      </div>
    </div>

    <div class="card">
      <div class="card-header" style="flex-wrap:wrap">
        <div>
          <h2 class="card-title">📡 Synchronisation Téléphone ↔ PC (IP + Code Local)</h2>
          <div style="font-size:12px;color:var(--ink-secondary);margin-top:2px">
            Synchronisation 100% locale entre votre téléphone Android et ce PC via Hotspot ou Wi-Fi (Catalogue, Stock, Factures, Clients, Fournisseurs, Caisse et Articles Zéro).
          </div>
        </div>
        <button id="open-lan-sync-modal-btn" class="btn btn-primary">📡 Configurer / Synchroniser</button>
      </div>
      <div class="alert-banner info" style="margin-bottom:10px">
        <span>
          Statut : <strong>${esc(state.lanSync?.status === "connected" ? "Connecté en direct" : state.lanSync?.status === "syncing" ? "Synchronisation..." : "Non connecté")}</strong>
          ${state.lanSync?.phoneUrl ? ` • Téléphone : <strong class="mono">${esc(state.lanSync.phoneUrl)}</strong>` : ""}
          ${state.lanSync?.lastSyncAt ? ` • Dernière synchro : ${esc(formatDateTimeFr(state.lanSync.lastSyncAt))}` : ""}
        </span>
      </div>
      ${
        state.lanUrls && state.lanUrls.length > 0
          ? `<div style="font-size:12.5px;color:var(--ink-secondary)">
              🌐 Accès Navigateur Réseau Local (Web / Tablette / Autre PC) :
              <div style="display:flex;gap:8px;flex-wrap:wrap;margin-top:6px">
                ${state.lanUrls.map((u) => `<span class="chip chip-teal mono">${esc(u)}</span>`).join("")}
              </div>
            </div>`
          : ""
      }
    </div>

    <div class="card">
      <h2 class="card-title" style="margin-bottom:10px">💾 Logiciel, Stockage Local &amp; Sauvegardes Automatiques</h2>
      ${
        isDesktopApp && state.desktopInfo
          ? `<div class="alert-banner info" style="margin-bottom:12px">
              <span>💾 Logiciel v${esc(state.desktopInfo.version || "2.0.0")} • Base : <strong class="mono">${esc(state.desktopInfo.dbFile)}</strong> • ${state.desktopInfo.backupCount || 0} sauvegardes auto • ${state.desktopInfo.pdfCount || 0} PDF factures archivés</span>
            </div>`
          : state.webServerAvailable
          ? `<div class="alert-banner info" style="margin-bottom:12px">
              <span>🌐 Mode Serveur Local Universel actif — base et archives factures enregistrées sur le disque local.</span>
            </div>`
          : ""
      }
      <div style="display:flex;gap:10px;flex-wrap:wrap">
        <button id="export-json-btn" class="btn btn-primary">💾 Exporter Sauvegarde (.json)</button>
        <button id="import-json-btn" class="btn btn-secondary">📂 Importer Sauvegarde PC/Android (.json)</button>
        ${
          isDesktopApp
            ? `<button id="desktop-manual-backup-btn" class="btn btn-secondary">🛡️ Sauvegarde Immédiate</button>
               <button id="open-invoices-folder-btn" class="btn btn-secondary">🧾 Dossier Factures PDF</button>
               <button id="open-data-folder-btn" class="btn btn-secondary">📁 Dossier Données Casaceram</button>`
            : `<button id="req-browser-notif-btn" class="btn btn-secondary">🔔 Activer Notifications Navigateur</button>`
        }
      </div>
    </div>
  `;
}

// --- Tab 10: Calculateur m² (Faïence + Motifs + Courdons façon Android & Sol) ---

function renderCalculatorTab() {
  const c = state.calcState;
  const isFaience = c.calcTab !== "sol";

  const faiencePlan = calculateFaienceMotifPlan({
    inputMode: c.inputMode,
    totalSurfaceInputM2: c.totalSurfaceM2,
    wallHeightM: c.wallHeightM,
    linearMeterInputMl: c.linearMetersMl,
    motifHeightCm: c.motifHeightCm,
    motifLengthCm: c.motifLengthCm,
    motifRows: c.motifRows,
    courdonsPerRow: c.courdonsPerRow,
    courdonLengthMode: c.courdonLengthMode,
  });

  const linkedFaience = state.products.find((p) => p.id === c.linkedFaienceId) || null;
  const linkedMotif = state.products.find((p) => p.id === c.linkedMotifId) || null;
  const faienceCartons =
    linkedFaience && faiencePlan.netFaienceM2 > 0
      ? Math.max(1, Math.ceil(faiencePlan.netFaienceM2 / Math.max(0.01, linkedFaience.m2Carton) - 1e-9))
      : 0;
  const faienceDeliveredM2 = linkedFaience ? round2(faienceCartons * linkedFaience.m2Carton) : 0;

  const solPlan = TileCalculatorMath.calculateRoomTilePlan(
    c.roomL,
    c.roomW,
    c.tileL,
    c.tileW,
    c.tileUnit,
    c.m2Carton,
    c.marginPct
  );
  const solCartonsAdjusted = Math.max(0, solPlan.cartonsNeeded + (Number(c.solCartonDelta) || 0));
  const solDeliveredM2 = round2(solCartonsAdjusted * (Number(c.m2Carton) || 1));
  const solDiffM2 = round2(solDeliveredM2 - solPlan.totalAreaM2);
  const linkedSol = state.products.find((p) => p.id === c.linkedProductId) || null;
  const estSolTotal = linkedSol ? round2(solDeliveredM2 * linkedSol.prix) : 0;

  const faienceProducts = state.products.filter((p) => !isPieceOnlyProduct(p)).slice(0, 320);
  const motifProducts = state.products.filter(isMotifProduct).slice(0, 220);
  const packDuoDefaults = linkedFaience
    ? resolveDuoToneDefaultsForColor(linkedFaience.colorName, linkedFaience.name, linkedFaience.color)
    : { tone1Name: "Ton Clair", tone2Name: "Ton Foncé" };
  const packTone1Label = (linkedFaience?.tone1Name || "").trim() || packDuoDefaults.tone1Name;
  const packTone2Label = (linkedFaience?.tone2Name || "").trim() || packDuoDefaults.tone2Name;
  const packUseDuoTone = c.packUseDuoTone !== undefined ? Boolean(c.packUseDuoTone) : Boolean(linkedFaience?.hasDuoTone);
  const defaultT1Crt = Math.ceil(faienceCartons / 2);
  const defaultT2Crt = Math.max(0, faienceCartons - defaultT1Crt);
  const packT1Crt = c.packTone1Crt != null && c.packTone1Crt >= 0 ? c.packTone1Crt : defaultT1Crt;
  const packT2Crt = c.packTone2Crt != null && c.packTone2Crt >= 0 ? c.packTone2Crt : defaultT2Crt;

  return `
    <div class="card">
      <div class="card-header" style="flex-wrap:wrap">
        <div>
          <h2 class="card-title">📐 Calculateur Pro — Faïence, Motifs, Courdons &amp; Sol</h2>
          <div style="font-size:12px;color:var(--ink-accent);font-weight:700">Identique à Casaceram 1.1 Android : calcul automatique + Pack 1 Ton ou 2 Tons</div>
        </div>
        <div class="filter-bar">
          <button class="pill-tab ${isFaience ? "active" : ""}" data-calc-tab="faience">🧱 Faïence + Motifs + Courdons</button>
          <button class="pill-tab ${!isFaience ? "active" : ""}" data-calc-tab="sol">⬜ Sol (L × l → Cartons)</button>
        </div>
      </div>

      ${
        isFaience
          ? `
        <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px">
          <button class="pill-tab ${c.inputMode === "SURFACE_AND_HEIGHT" ? "active" : ""}" data-calc-input-mode="SURFACE_AND_HEIGHT">
            📐 Par Surface Totale (m²) + Hauteur
          </button>
          <button class="pill-tab ${c.inputMode === "LINEAR_METER" ? "active" : ""}" data-calc-input-mode="LINEAR_METER">
            📏 Par Mètre Linéaire (ml) + Hauteur
          </button>
        </div>

        <div class="form-grid" style="margin-bottom:14px">
          ${
            c.inputMode === "SURFACE_AND_HEIGHT"
              ? `<div>
                  <label class="field-label">Surface Totale Murale (m²)</label>
                  <input id="fc-surface" type="text" inputmode="decimal" class="input mono" style="font-size:17px;font-weight:900" value="${c.totalSurfaceM2}" />
                </div>`
              : `<div>
                  <label class="field-label">Mètre Linéaire Total / Périmètre (ml)</label>
                  <input id="fc-ml" type="text" inputmode="decimal" class="input mono" style="font-size:17px;font-weight:900" value="${c.linearMetersMl}" />
                </div>`
          }
          <div>
            <label class="field-label">Hauteur Mur (m)</label>
            <input id="fc-height" type="text" inputmode="decimal" class="input mono" style="font-size:17px;font-weight:900" value="${c.wallHeightM}" />
          </div>
          <div>
            <label class="field-label">Rangées de Motifs (0 à 6)</label>
            <input id="fc-rows" type="text" inputmode="numeric" class="input mono" value="${c.motifRows}" />
          </div>
          <div>
            <label class="field-label">Courdons par Rangée</label>
            <select id="fc-courdons-row" class="select">
              <option value="0" ${Number(c.courdonsPerRow) === 0 ? "selected" : ""}>0 (Sans courdon)</option>
              <option value="1" ${Number(c.courdonsPerRow) === 1 ? "selected" : ""}>1 courdon / rangée</option>
              <option value="2" ${Number(c.courdonsPerRow) === 2 ? "selected" : ""}>2 courdons (Haut + Bas)</option>
              <option value="3" ${Number(c.courdonsPerRow) === 3 ? "selected" : ""}>3 courdons / rangée</option>
            </select>
          </div>
        </div>

        <div style="margin-bottom:14px">
          <label class="field-label">Format Faïence / Motif (change automatiquement le nombre de motifs &amp; courdons)</label>
          <div class="filter-bar" style="margin-bottom:10px">
            ${STANDARD_FAIENCE_FORMATS.map(
              (f) => `<button class="pill-tab ${c.formatId === f.id ? "active" : ""}" data-calc-fmt="${f.id}">${f.label} cm</button>`
            ).join("")}
          </div>
          <div class="form-grid">
            <div><label class="field-label">Hauteur Motif (cm)</label><input id="fc-mh" type="text" inputmode="decimal" class="input mono" value="${c.motifHeightCm}" /></div>
            <div><label class="field-label">Longueur Motif (cm)</label><input id="fc-mlen" type="text" inputmode="decimal" class="input mono" value="${c.motifLengthCm}" /></div>
            <div>
              <label class="field-label">Longueur Courdon / Listel</label>
              <select id="fc-courdon-mode" class="select">
                <option value="STANDARD_60CM" ${c.courdonLengthMode === "STANDARD_60CM" ? "selected" : ""}>Standard 60 cm</option>
                <option value="MATCH_MOTIF" ${c.courdonLengthMode === "MATCH_MOTIF" ? "selected" : ""}>Même longueur que le motif (${c.motifLengthCm} cm)</option>
              </select>
            </div>
            <div>
              <label class="field-label">Prix Courdon (DA/pc — modifiable)</label>
              <input id="fc-courdon-prix" type="text" inputmode="decimal" class="input mono" value="${c.courdonPrice}" />
            </div>
          </div>
        </div>

        <div id="calc-faience-results-live" class="calc-result-hero" style="margin-bottom:16px">
          ${renderCalcFaienceResultsInner(c, faiencePlan)}
        </div>

        <div class="card" style="background:linear-gradient(135deg,#1b2680 0%,#26339e 100%);border:1.5px solid rgba(151,125,255,0.55)">
          <div style="font-weight:900;margin-bottom:10px;color:var(--ink-accent)">🛒 Lier aux articles du catalogue &amp; envoyer le Pack au Panier (1 Ton ou 2 Tons)</div>
          <div class="form-grid">
            <div>
              <label class="field-label" id="fc-faience-lbl">Modèle Faïence (${faienceCartons > 0 ? `${faienceCartons} crt = ${formatM2(faienceDeliveredM2)} m²` : "optionnel"})</label>
              <select id="fc-link-faience" class="select">
                <option value="">-- Sélectionner une faïence --</option>
                ${faienceProducts
                  .map(
                    (p) => `<option value="${esc(p.id)}" ${p.id === c.linkedFaienceId ? "selected" : ""}>${esc(p.name)}${p.hasDuoTone ? " ◐ 2 Tons" : ""} (${formatM2(p.m2Carton)} m²/crt • ${formatDa(p.prix)}/m²)</option>`
                  )
                  .join("")}
              </select>
            </div>
            <div>
              <label class="field-label" id="fc-motif-lbl">Modèle Motif (${faiencePlan.totalMotifPieces} pc)</label>
              <select id="fc-link-motif" class="select">
                <option value="">-- Sélectionner un motif --</option>
                ${motifProducts
                  .map(
                    (p) => `<option value="${esc(p.id)}" ${p.id === c.linkedMotifId ? "selected" : ""}>${esc(p.name)} (${formatDa(p.prixPiece || p.prix)}/pc)</option>`
                  )
                  .join("")}
              </select>
            </div>
          </div>

          ${
            linkedFaience && faienceCartons > 0
              ? `
          <div style="margin-top:12px;background:var(--bg-card);border:1.5px solid rgba(151,125,255,0.55);border-radius:12px;padding:12px">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px">
              <div style="font-weight:900;color:var(--ink-accent);font-size:12.5px">🎨 MODE COULEUR DU PACK FAÏENCE (${faienceCartons} crt)</div>
              <div style="display:flex;gap:6px">
                <button type="button" id="fc-tone-1-btn" class="pill-tab ${!packUseDuoTone ? "active" : ""}">● 1 Seul Ton</button>
                <button type="button" id="fc-tone-2-btn" class="pill-tab ${packUseDuoTone ? "active" : ""}">◐ 2 Tons (${esc(packTone1Label)} / ${esc(packTone2Label)})</button>
                ${packUseDuoTone ? `<button type="button" id="fc-tone-5050-btn" class="btn btn-secondary btn-sm">⚖️ 50 / 50</button>` : ""}
              </div>
            </div>
            ${
              packUseDuoTone
                ? `
            <div class="form-grid">
              <div>
                <label class="field-label">Ton 1 : ${esc(packTone1Label)} (crt)</label>
                <input id="fc-tone1-crt" type="text" inputmode="numeric" class="input mono" style="font-weight:900" value="${packT1Crt}" />
              </div>
              <div>
                <label class="field-label">Ton 2 : ${esc(packTone2Label)} (crt)</label>
                <input id="fc-tone2-crt" type="text" inputmode="numeric" class="input mono" style="font-weight:900" value="${packT2Crt}" />
              </div>
            </div>`
                : ""
            }
          </div>`
              : ""
          }

          <div style="display:flex;justify-content:flex-end;margin-top:12px">
            <button id="fc-add-pack-btn" class="btn btn-emerald" ${!linkedFaience && !linkedMotif && faiencePlan.totalCourdonPieces <= 0 ? "disabled" : ""}>
              🛒 Ajouter le Pack Calculé au Panier
            </button>
          </div>
        </div>
      `
          : `
        <div class="form-grid">
          <div><label class="field-label">Longueur pièce (m)</label><input id="calc-rl" type="text" inputmode="decimal" class="input mono" value="${c.roomL}" /></div>
          <div><label class="field-label">Largeur pièce (m)</label><input id="calc-rw" type="text" inputmode="decimal" class="input mono" value="${c.roomW}" /></div>
          <div><label class="field-label">Format Longueur (cm)</label><input id="calc-tl" type="text" inputmode="decimal" class="input mono" value="${c.tileL}" /></div>
          <div><label class="field-label">Format Largeur (cm)</label><input id="calc-tw" type="text" inputmode="decimal" class="input mono" value="${c.tileW}" /></div>
          <div><label class="field-label">m² par Carton (m²/crt)</label><input id="calc-m2c" type="text" inputmode="decimal" class="input mono" value="${c.m2Carton}" /></div>
          <div>
            <label class="field-label">Marge de chute (%)</label>
            <select id="calc-margin" class="select">
              ${TileCalculatorMath.MARGIN_PRESETS.map((m) => `<option value="${m}" ${m === c.marginPct ? "selected" : ""}>+${m}%</option>`).join("")}
            </select>
          </div>
        </div>

        <div style="margin-top:14px">
          <label class="field-label">Lier à un produit Sol du catalogue (pour ajout direct au panier)</label>
          <select id="calc-product-link" class="select">
            <option value="">-- Calcul libre sans produit --</option>
            ${faienceProducts
              .map(
                (p) =>
                  `<option value="${esc(p.id)}" ${p.id === c.linkedProductId ? "selected" : ""}>${esc(p.name)} (${formatM2(p.m2Carton)} m²/crt • ${formatDa(p.prix)}/m²)</option>`
              )
              .join("")}
          </select>
        </div>

        <div id="calc-sol-results-live" class="calc-result-hero" style="margin-top:16px">
          ${renderCalcSolResultsInner({ solCartonsAdjusted, solDeliveredM2, solPlan, solDiffM2, linkedSol, estSolTotal })}
        </div>
      `
      }
    </div>
  `;
}

function renderCalcFaienceResultsInner(c, faiencePlan) {
  return `
    <div class="kpi-grid">
      <div class="kpi-card" style="border-color:#bae6fd">
        <div class="kpi-label">Faïence Nette Nécessaire</div>
        <div class="kpi-value mono" style="color:var(--ink-accent);font-size:28px">${formatM2(faiencePlan.netFaienceM2)} m²</div>
        <div class="kpi-sub">Total mur: ${formatM2(faiencePlan.totalSurfaceM2)} m² − Motifs: ${formatM2(faiencePlan.motifCoveredM2)} m²</div>
      </div>
      <div class="kpi-card" style="border-color:#977dff">
        <div class="kpi-label">Motifs Nécessaires (${c.motifHeightCm}×${c.motifLengthCm})</div>
        <div class="kpi-value mono" style="color:var(--ink-accent);font-size:28px">${faiencePlan.totalMotifPieces} pc</div>
        <div class="kpi-sub">${faiencePlan.motifPiecesPerRow} pc/rangée × ${faiencePlan.motifRows} rangée(s)</div>
      </div>
      <div class="kpi-card" style="border-color:#10b981">
        <div class="kpi-label">Courdons Nécessaires (${faiencePlan.courdonLengthCm} cm)</div>
        <div class="kpi-value mono" style="color:var(--emerald);font-size:28px">${faiencePlan.totalCourdonPieces} pc</div>
        <div class="kpi-sub">${faiencePlan.courdonPiecesPerLine} pc/ligne × ${faiencePlan.courdonsPerRow} × ${faiencePlan.motifRows}</div>
      </div>
      <div class="kpi-card">
        <div class="kpi-label">Mètre Linéaire Calculé</div>
        <div class="kpi-value mono" style="color:var(--ink-primary);font-size:28px">${formatM2(faiencePlan.linearMetersMl)} ml</div>
        <div class="kpi-sub">Hauteur : ${formatM2(faiencePlan.wallHeightM)} m</div>
      </div>
    </div>`;
}

function renderCalcSolResultsInner({ solCartonsAdjusted, solDeliveredM2, solPlan, solDiffM2, linkedSol, estSolTotal }) {
  return `
    <div class="carton-stepper-row">
      <div>
        <div class="kpi-label" style="color:var(--ink-accent)">RÉSULTAT CARTONS &amp; SURFACE</div>
        <div class="mono" style="font-size:30px;font-weight:900;color:var(--ink-primary)">
          ${solCartonsAdjusted} crt <span style="color:#bae6fd">= ${formatM2(solDeliveredM2)} m²</span>
        </div>
        <div style="font-size:13px;color:var(--ink-secondary);margin-top:2px">
          Surface pièce : <strong>${formatM2(solPlan.totalAreaM2)} m²</strong> • Écart : <strong class="mono" style="color:${solDiffM2 >= 0 ? "var(--emerald)" : "#fda4af"}">${solDiffM2 >= 0 ? "+" : ""}${formatM2(solDiffM2)} m²</strong>
        </div>
      </div>
      <div style="display:flex;gap:10px;align-items:center">
        <button type="button" id="sol-minus-crt-btn" class="stepper-big-btn">− 1 crt</button>
        <button type="button" id="sol-plus-crt-btn" class="stepper-big-btn">+ 1 crt</button>
      </div>
    </div>
    ${
      linkedSol
        ? `<div style="display:flex;justify-content:space-between;align-items:center;padding-top:10px;border-top:1.5px solid rgba(151,125,255,0.45)">
            <div class="mono" style="font-size:21px;font-weight:900;color:var(--emerald)">Montant Estimé : ${formatDa(estSolTotal)}</div>
            <button type="button" id="calc-add-cart-btn" class="btn btn-emerald">Ajouter ${solCartonsAdjusted} crt au Panier</button>
          </div>`
        : ""
    }`;
}

// --- Modals & Drawers ---

function renderModal() {
  const mRoot = document.getElementById("modal-root");
  if (!mRoot) return;
  const m = state.modal;
  if (!m) {
    mRoot.innerHTML = "";
    return;
  }

  let html = "";
  const perms = getEffectivePermissions();

  if (m.type === "tile_calc") {
    const p = m.product;
    const pieceOnly = isPieceOnlyProduct(p);
    const defaultPiecePrice =
      Number(p.prixPiece) > 0
        ? Number(p.prixPiece)
        : pieceOnly
        ? Number(p.prix) || 0
        : Math.round((Number(p.prix) || 0) * ((Number(p.m2Carton) || 1) / Math.max(1, Number(p.pcs) || 1)));
    const finLbl = parseProductFinitions(p).join(" • ");
    const duoFallback = resolveDuoToneDefaultsForColor(p.colorName, p.name, p.color);
    const tileTone1Lbl = (p.tone1Name || "").trim() || duoFallback.tone1Name;
    const tileTone2Lbl = (p.tone2Name || "").trim() || duoFallback.tone2Name;

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header">
            <div>
              <h2 class="card-title">${esc(formatCleanInvoiceDesignation(p))}</h2>
              <div style="font-size:12.5px;color:var(--ink-accent);font-weight:800">
                ${
                  pieceOnly
                    ? `Article vendu à la pièce (pc)${isLargeFormatPieceDimension(p.dimension) ? ` • ${formatM2(p.m2Carton)} m²/crt (${p.pcs} pc/crt)` : ""}`
                    : `${formatM2(p.m2Carton)} m²/crt • ${p.pcs} pc/crt`
                }${finLbl ? ` • ${esc(finLbl)}` : ""}
              </div>
            </div>
            <button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button>
          </div>

          ${
            pieceOnly
              ? `
            <div class="form-grid" style="margin-bottom:14px">
              <div>
                <label class="field-label">Quantité en Pièces (pc)</label>
                <input id="mc-pieces" type="text" inputmode="numeric" autocomplete="off" class="input mono" style="font-size:22px;font-weight:900" value="1" autofocus />
              </div>
              <div>
                <label class="field-label" style="color:var(--ink-accent)">💰 Prix Unitaire (DA/pc) — <span style="color:var(--emerald)">PRIX MODIFIABLE</span></label>
                <div style="display:flex;gap:4px;align-items:center;flex-wrap:wrap">
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:-100" style="min-height:42px;padding:0 8px">−100</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:-50" style="min-height:42px;padding:0 8px">−50</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:-10" style="min-height:42px;padding:0 8px">−10</button>
                  <input id="mc-prix-piece" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:20px;font-weight:900;text-align:center;flex:1;min-width:90px;border-color:#bae6fd" value="${defaultPiecePrice}" />
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:10" style="min-height:42px;padding:0 8px">+10</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:50" style="min-height:42px;padding:0 8px">+50</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:100" style="min-height:42px;padding:0 8px">+100</button>
                </div>
              </div>
            </div>
            <input id="mc-cartons" type="hidden" value="0" />
            <input id="mc-prix" type="hidden" value="${defaultPiecePrice}" />
            <div id="mc-summary" class="calc-result-hero" style="margin-bottom:14px"></div>
          `
              : `
            <div class="form-grid" style="margin-bottom:14px">
              <div>
                <label class="field-label" style="color:var(--ink-accent);font-size:13px">📐 MÈTRE VOULU (m²)</label>
                <input id="mc-surface" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:22px;font-weight:900;border-color:#bae6fd" placeholder="Ex: 24.5" autofocus />
              </div>
              <div>
                <label class="field-label">Marge perte (%)</label>
                <select id="mc-margin" class="select" style="min-height:46px;font-weight:800">
                  ${[0, 5, 10, 15].map((pct) => `<option value="${pct}" ${pct === 0 ? "selected" : ""}>+${pct}%</option>`).join("")}
                </select>
              </div>
              <div>
                <label class="field-label">Prix Vente / m² (DA) — PRIX MODIFIABLE</label>
                <div style="display:flex;gap:4px;align-items:center">
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix:-50" style="min-height:40px;padding:0 7px">−50</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix:-10" style="min-height:40px;padding:0 8px">−10</button>
                  <input id="mc-prix" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:18px;font-weight:900;text-align:center" value="${p.prix}" />
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix:10" style="min-height:40px;padding:0 8px">+10</button>
                  <button type="button" class="price-step-btn" data-mc-step="mc-prix:50" style="min-height:40px;padding:0 7px">+50</button>
                </div>
              </div>
              <div>
                <label class="field-label">Nombre de Cartons (crt)</label>
                <input id="mc-cartons" type="text" inputmode="numeric" autocomplete="off" class="input mono" style="font-size:18px;font-weight:900" value="1" />
              </div>
              <div style="grid-column:1/-1">
                <label class="field-label" style="color:#fde68a">📦 Métrage / Carton (m²/crt — modifiable ici en cas d'erreur)</label>
                <input id="mc-m2-crt" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:16px;font-weight:800" value="${formatM2(p.m2Carton)}" />
              </div>
            </div>

            <div class="calc-result-hero" style="margin-bottom:14px">
              <div class="carton-stepper-row">
                <button type="button" id="mc-minus-crt-btn" class="stepper-big-btn">− 1 crt</button>
                <div id="mc-hero-readout" style="text-align:center;flex:1"></div>
                <button type="button" id="mc-plus-crt-btn" class="stepper-big-btn">+ 1 crt</button>
              </div>
            </div>

            ${
              p.hasDuoTone
                ? `
            <div style="background:linear-gradient(135deg,#243199 0%,#35279e 100%);border:1.5px solid rgba(151,125,255,0.65);border-radius:12px;padding:12px;margin-bottom:14px">
              <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;flex-wrap:wrap">
                <label style="display:flex;align-items:center;gap:8px;font-weight:900;color:var(--ink-accent);cursor:pointer;margin:0">
                  <input type="checkbox" id="mc-duotone-enable" checked />
                  <span>🎨 Répartir en 2 Tons (${esc(tileTone1Lbl)} / ${esc(tileTone2Lbl)})</span>
                </label>
                <button type="button" id="mc-duotone-5050-btn" class="btn btn-secondary btn-sm">⚖️ 50 / 50</button>
              </div>
              <div id="mc-duotone-grid" class="form-grid">
                <div>
                  <label class="field-label">Ton 1 : ${esc(tileTone1Lbl)} (crt)</label>
                  <input id="mc-tone1-crt" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="1" />
                </div>
                <div>
                  <label class="field-label">Ton 2 : ${esc(tileTone2Lbl)} (crt)</label>
                  <input id="mc-tone2-crt" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="0" />
                </div>
              </div>
            </div>`
                : ""
            }

            <div style="background:var(--bg-elevated);border:1.5px solid rgba(151,125,255,0.55);border-radius:12px;padding:12px;margin-bottom:14px">
              <div style="font-weight:900;color:var(--ink-accent);font-size:12.5px;margin-bottom:8px">
                ↳ BRANCHE PIÈCES DÉTACHÉES (pc) — Optionnel (n'affecte PAS les m² principaux)
              </div>
              <div class="form-grid">
                <div>
                  <label class="field-label">Pièces en plus (pc)</label>
                  <input id="mc-pieces" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="0" />
                </div>
                <div>
                  <label class="field-label">Prix personnalisé / pc (±10 DA)</label>
                  <div style="display:flex;gap:5px;align-items:center">
                    <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:-10" style="min-height:38px;padding:0 9px">−10</button>
                    <input id="mc-prix-piece" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="text-align:center" value="${defaultPiecePrice}" />
                    <button type="button" class="price-step-btn" data-mc-step="mc-prix-piece:10" style="min-height:38px;padding:0 9px">+10</button>
                  </div>
                </div>
              </div>
              <div id="mc-piece-branch-summary" style="margin-top:8px;font-size:12.5px;color:var(--ink-accent);font-weight:800"></div>
            </div>

            <div id="mc-summary" class="kpi-card" style="margin-bottom:14px;border-color:var(--emerald)"></div>
          `
          }

          <div style="display:flex;gap:10px;justify-content:flex-end">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="mc-confirm-btn" class="btn btn-emerald" style="min-height:44px;font-size:15px">✓ Ajouter au Panier</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "free_line") {
    const flState = m.freeState || {
      dimension: "60×60",
      usine: "",
      finitions: [],
      colorName: "",
      modelName: "",
      saleMode: "carton",
      m2Carton: 1.44,
      cartons: 1,
      pieces: 1,
      prixM2: 1200,
      prixPiece: 500,
    };
    m.freeState = flState;
    const freeDims = [
      "60×60",
      "30×60",
      "45×45",
      "120×60",
      "80×80",
      "25×75",
      "30×90",
      "20×60",
      "25×60",
      "15×60",
      "Plinthe",
      "Frise",
    ];
    const catalogUsines = Array.from(
      new Set(state.products.map((x) => canonicalDesktopUsine(x.usine)).filter(Boolean))
    ).sort((a, b) => a.localeCompare(b, "fr"));

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box wide" style="max-width:760px">
          <div class="card-header" style="margin-bottom:10px">
            <div>
              <h2 class="card-title">⚡ Article Libre Guidé (Usage Unique)</h2>
              <div style="font-size:12px;color:var(--ink-accent);font-weight:800">Ordre facture : Dimension → Usine → Nom → Couleur → Finition (CC à la fin)</div>
            </div>
            <button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button>
          </div>

          <div class="alert-banner info" style="margin-bottom:12px">
            <span>🛡️ <strong>USAGE UNIQUE — HORS STOCK &amp; HORS CAISSE</strong> : cet article n'est jamais ajouté au stock et n'a <strong>aucun impact sur la Caisse</strong>.</span>
          </div>

          <div class="guided-section">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px">
              <label class="field-label" style="margin:0;color:var(--ink-accent)">1. DIMENSION</label>
              <input id="fl-dim-custom" class="input" style="width:160px;padding:5px 9px;font-size:12.5px" placeholder="Autre dim..." value="${esc(freeDims.includes(flState.dimension) ? "" : flState.dimension)}" />
            </div>
            <div class="guided-chips-scroll">
              ${freeDims
                .map(
                  (d) =>
                    `<button type="button" class="filter-chip ${flState.dimension === d ? "active" : ""}" data-fl-dim="${esc(d)}">${esc(d)}</button>`
                )
                .join("")}
            </div>
          </div>

          <div class="guided-section">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:6px">
              <label class="field-label" style="margin:0;color:var(--ink-accent)">2. USINE / MARQUE</label>
              <input id="fl-usine-custom" class="input" style="width:180px;padding:5px 9px;font-size:12.5px" placeholder="Saisir autre usine..." value="${esc(catalogUsines.includes(flState.usine) ? "" : flState.usine)}" />
            </div>
            <div class="guided-chips-scroll">
              <button type="button" class="filter-chip ${!flState.usine ? "active" : ""}" data-fl-usine="">Sans usine</button>
              ${catalogUsines
                .map(
                  (u) =>
                    `<button type="button" class="filter-chip ${flState.usine === u ? "active" : ""}" data-fl-usine="${esc(u)}">${esc(u)}</button>`
                )
                .join("")}
            </div>
          </div>

          <div class="guided-section">
            <label class="field-label" style="margin-bottom:6px;color:var(--ink-accent)">3. FINITION (Multi-choix)</label>
            <div class="guided-chips-scroll">
              ${FINISH_OPTIONS.map((f) => {
                const on = flState.finitions.includes(f.label);
                return `<button type="button" class="filter-chip ${on ? "active" : ""}" data-fl-fin="${esc(f.label)}">${on ? "✓ " : ""}${esc(f.label)}</button>`;
              }).join("")}
            </div>
          </div>

          <div class="guided-section">
            <label class="field-label" style="margin-bottom:6px;color:var(--ink-accent)">4. COULEUR</label>
            <div class="guided-chips-scroll">
              <button type="button" class="filter-chip ${!flState.colorName ? "active" : ""}" data-fl-color="">Sans couleur</button>
              ${COLOR_FORM_OPTIONS.map((cName) => {
                const spec = resolveDesktopTileColorSpec({ name: "", colorName: cName });
                const dot = spec?.railColor || "#94a3b8";
                return `<button type="button" class="filter-chip ${flState.colorName === cName ? "active" : ""}" data-fl-color="${esc(cName)}"><span class="color-dot" style="background:${dot}"></span>${esc(cName)}</button>`;
              }).join("")}
            </div>
          </div>

          <div class="guided-section">
            <label class="field-label" style="color:var(--ink-accent)">5. NOM DU MODÈLE (Saisie manuelle)</label>
            <input id="fl-model-name" class="input" style="font-size:15px;font-weight:800" placeholder="Ex: ARBERO, STATUARIO, MARBRE ROYAL..." value="${esc(flState.modelName)}" autofocus />
            <div style="margin-top:6px;font-size:12.5px;color:var(--ink-muted)">
              Aperçu facture : <strong id="fl-live-desig" style="color:var(--ink-primary)"></strong>
            </div>
          </div>

          <div class="guided-section">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:10px">
              <label class="field-label" style="margin:0;color:var(--ink-accent)">6. MODE DE VENTE &amp; QUANTITÉ</label>
              <div style="display:flex;gap:6px">
                <button type="button" class="pill-tab ${flState.saleMode === "carton" ? "active" : ""}" data-fl-mode="carton">📦 Par Carton (m² / crt)</button>
                <button type="button" class="pill-tab ${flState.saleMode === "piece" ? "active" : ""}" data-fl-mode="piece">🧩 À la Pièce (pc)</button>
              </div>
            </div>

            <div id="fl-carton-box" style="display:${flState.saleMode === "carton" ? "block" : "none"}">
              <div class="form-grid">
                <div>
                  <label class="field-label">Colissage (m² / crt)</label>
                  <input id="fl-m2-crt" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${flState.m2Carton}" />
                </div>
                <div>
                  <label class="field-label" style="color:var(--ink-accent)">📐 Mètre voulu (m²)</label>
                  <input id="fl-surface" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:18px;font-weight:900;border-color:#bae6fd" placeholder="Ex: 20" />
                </div>
                <div>
                  <label class="field-label">Cartons (crt)</label>
                  <div style="display:flex;gap:5px;align-items:center">
                    <button type="button" class="price-step-btn" id="fl-minus-crt" style="min-height:40px;padding:0 10px">−1</button>
                    <input id="fl-cartons" type="text" inputmode="numeric" autocomplete="off" class="input mono" style="text-align:center;font-size:18px;font-weight:900" value="${flState.cartons}" />
                    <button type="button" class="price-step-btn" id="fl-plus-crt" style="min-height:40px;padding:0 10px">+1</button>
                  </div>
                </div>
                <div>
                  <label class="field-label">Prix Vente / m² (DA — PRIX MODIFIABLE)</label>
                  <div style="display:flex;gap:4px;align-items:center">
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix:-50" style="min-height:40px;padding:0 7px">−50</button>
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix:-10" style="min-height:40px;padding:0 8px">−10</button>
                    <input id="fl-prix" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="text-align:center;font-size:17px;font-weight:900" value="${flState.prixM2}" />
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix:10" style="min-height:40px;padding:0 8px">+10</button>
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix:50" style="min-height:40px;padding:0 7px">+50</button>
                  </div>
                </div>
              </div>
            </div>

            <div id="fl-piece-box" style="display:${flState.saleMode === "piece" ? "block" : "none"}">
              <div class="form-grid">
                <div>
                  <label class="field-label">Quantité (pc / u)</label>
                  <input id="fl-pieces" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="font-size:18px;font-weight:900" value="${flState.pieces}" />
                </div>
                <div>
                  <label class="field-label">Prix Unitaire / pc (DA — PRIX MODIFIABLE)</label>
                  <div style="display:flex;gap:4px;align-items:center">
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix-pc:-50" style="min-height:40px;padding:0 7px">−50</button>
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix-pc:-10" style="min-height:40px;padding:0 8px">−10</button>
                    <input id="fl-prix-pc" type="text" inputmode="decimal" autocomplete="off" class="input mono" style="text-align:center;font-size:17px;font-weight:900" value="${flState.prixPiece}" />
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix-pc:10" style="min-height:40px;padding:0 8px">+10</button>
                    <button type="button" class="price-step-btn" data-mc-step="fl-prix-pc:50" style="min-height:40px;padding:0 7px">+50</button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div id="fl-live-summary" class="calc-result-hero" style="margin-bottom:12px"></div>

          <div style="margin-bottom:12px">
            <div style="font-size:11px;font-weight:800;color:var(--ink-muted);margin-bottom:5px;text-transform:uppercase">Raccourcis Divers (1 clic) :</div>
            <div class="guided-chips-scroll">
              ${DIVERS_PRESETS.map(
                (pr, idx) => `<button type="button" class="pill-tab" data-preset-idx="${idx}">${esc(pr.designation)} (${formatDa(pr.prix)})</button>`
              ).join("")}
            </div>
          </div>

          <div style="display:flex;justify-content:flex-end;gap:8px;flex-wrap:wrap">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="fl-direct-issue-btn" class="btn btn-accent">🧾 Émettre Bon Autonome Direct</button>
            <button id="fl-confirm-btn" class="btn btn-emerald" style="min-height:42px;font-size:14.5px">+ Ajouter au Panier</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "checkout") {
    const brut = round2(
      state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
        state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
    );
    const ed = state.editingInvoice;
    const defaultSite = ed?.magasin && SITES.includes(ed.magasin) ? ed.magasin : state.activeSaleSite || "Depot";
    const preClientId = ed?.client?.id || state.selectedCartClientId || "";
    const preClient = preClientId ? state.customers.find((c) => c.id === preClientId) : null;
    const orderedCustomers = [...state.customers].sort(
      (a, b) => (b.isFavorite ? 1 : 0) - (a.isFavorite ? 1 : 0) || String(a.nom || "").localeCompare(String(b.nom || ""), "fr")
    );
    const hasFreeLines = state.freeLines.length > 0;
    const freeOnly = state.cart.length === 0 && hasFreeLines;
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header">
            <h2 class="card-title">${ed ? `Enregistrer Modification #${esc(ed.reference)}` : "Finaliser la Facture"}</h2>
            <button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button>
          </div>
          ${
            hasFreeLines
              ? `<div class="alert-banner info" style="margin-bottom:12px">
                  <span>⚡ ${
                    freeOnly
                      ? "Facture 100% Article Libre Autonome : aucun impact sur le Stock ni sur la Caisse."
                      : "Les articles libres autonomes présents dans ce panier ne toucheront ni le Stock ni la Caisse."
                  }</span>
                </div>`
              : ""
          }
          <div class="form-grid">
            <div style="grid-column:1/-1">
              <label class="field-label">📍 Origine / Site de la Commande (Suivi Caisse &amp; Stats)</label>
              <select id="co-site-select" class="select" style="font-weight:900">
                ${SITES.map(
                  (site) => `<option value="${esc(site)}" ${defaultSite === site ? "selected" : ""}>${site === "Depot" ? "🏭 Depot" : `🏪 ${esc(site)}`}</option>`
                ).join("")}
              </select>
            </div>
            <div style="grid-column:1/-1">
              <label class="field-label">Accès Rapide (4 Clients Principaux &amp; Favoris)</label>
              <div style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:6px">
                <button type="button" class="filter-chip ${!preClientId ? "active" : ""}" data-co-quick-client="">🏪 Client Comptoir</button>
                ${orderedCustomers
                  .filter((c) => c.isFavorite || c.id === "c_showroom_ihab" || c.id === "c_showroom_zohir" || c.id === "c_rev_revendeur")
                  .sort((a, b) => {
                    const rank = (x) => {
                      const n = normalizeTextFr(x.nom || "");
                      if (x.id === "c_showroom_ihab" || n.includes("ihab")) return 0;
                      if (x.id === "c_showroom_zohir" || n.includes("zohir")) return 1;
                      if (x.id === "c_rev_revendeur" || n.startsWith("rev")) return 2;
                      return 3;
                    };
                    return rank(a) - rank(b) || String(a.nom || "").localeCompare(String(b.nom || ""), "fr");
                  })
                  .slice(0, 12)
                  .map(
                    (c) => `<button type="button" class="filter-chip ${preClientId === c.id ? "active" : ""}" data-co-quick-client="${esc(c.id)}">⭐ ${esc(c.nom)}</button>`
                  )
                  .join("")}
              </div>
              <input type="hidden" id="co-client-id" value="${esc(preClientId || "")}" />
              <div id="co-client-link-badge" style="font-size:11.5px;color:var(--ink-accent);font-weight:700">
                ${
                  preClient
                    ? `✓ Client lié : ${esc(preClient.nom)} (Solde: ${formatDa(preClient.dette)})`
                    : "💡 Tapez un nom ci-dessous : les clients existants apparaissent automatiquement"
                }
              </div>
            </div>
            <div style="position:relative">
              <label class="field-label">Nom Client (taper pour chercher ou créer)</label>
              <input id="co-client-nom" class="input" autocomplete="off" value="${esc(ed?.client?.nom || preClient?.nom || "Client Comptoir")}" placeholder="Tapez le nom du client..." />
              <div id="co-client-suggestions" style="display:none;position:absolute;left:0;right:0;top:100%;z-index:40;background:var(--bg-card);border:1.5px solid #977dff;border-radius:10px;max-height:210px;overflow-y:auto;box-shadow:0 12px 26px rgba(6,0,171,0.18);margin-top:4px"></div>
            </div>
            <div><label class="field-label">Téléphone</label><input id="co-client-tel" class="input" value="${esc(ed?.client?.tel || preClient?.tel || "")}" /></div>
            <div>
              <label class="field-label">Mode de Paiement</label>
              <select id="co-mode" class="select">
                ${[
                  ["Espèces", "💵 Espèces (Comptant)"],
                  ["À Terme", "📋 À Terme (Crédit → Ajoute au Solde Client)"],
                  ["Partiel", "🌗 Paiement Partiel (Reste → Solde Client)"],
                ]
                  .map(([val, lbl]) => `<option value="${val}" ${ed?.modePaiement === val ? "selected" : ""}>${lbl}</option>`)
                  .join("")}
              </select>
            </div>
            <div>
              <label class="field-label">Remise (DA)</label>
              <input id="co-remise" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${ed?.remise ?? 0}" />
            </div>
            <div>
              <label class="field-label">Montant Versé Maintenant (DA)</label>
              <input id="co-paye" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${ed ? ed.montantPaye : brut}" />
            </div>
            <div>
              <label class="field-label">Total Net Facture</label>
              <div id="co-net-display" class="mono" style="font-size:22px;font-weight:900;padding-top:4px;color:var(--emerald)">${formatDa(brut)}</div>
            </div>
            <div style="grid-column:1/-1" id="co-solde-preview"></div>
            <div style="grid-column:1/-1">
              <label class="field-label">Notes / Observation livraison</label>
              <input id="co-notes" class="input" value="${esc(ed?.notes || "")}" />
            </div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="co-submit-btn" class="btn btn-emerald" style="min-height:44px;font-size:15px">✓ Valider la Facture</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "invoice_preview") {
    const inv = state.invoices.find((i) => i.id === m.invoiceId) || m.snapshot;
    if (!inv) {
      state.modal = null;
      mRoot.innerHTML = "";
      return;
    }
    const store = state.storeInfo;
    const perms = getEffectivePermissions();
    const isCancelledInv = inv.statut === "Annulée";
    const printMode = m.printMode || (inv.hidePrices ? "bon_depot" : "complet");
    const savedTpl = getActiveInvoiceTemplate();
    const orientation = m.orientation || savedTpl.orientation || "portrait";
    const prePrintNote = m.prePrintNote ?? "";
    document.body.classList.toggle("print-landscape", orientation === "landscape");

    const effTpl = normalizeInvoiceTemplate({ ...savedTpl, orientation });
    const renderedSheetHtml = renderCustomInvoiceSheetHtml({
      invoice: inv,
      storeInfo: store,
      template: effTpl,
      printMode,
      prePrintNote,
      interactive: false,
      helpers: getInvoiceRenderHelpers(),
    });

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box wide">
          <div class="card-header no-print" style="flex-wrap:wrap">
            <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
              <h2 class="card-title">Facture #${esc(inv.reference)}</h2>
              ${isCancelledInv ? `<span class="chip chip-bad">🚫 ANNULÉE</span>` : ""}
            </div>
            <div style="display:flex;gap:7px;flex-wrap:wrap">
              <button id="inv-edit-tpl-btn" class="btn btn-secondary btn-sm" title="Personnaliser le modèle dans Réglages">🎨 Modèle</button>
              <button id="inv-png-btn" class="btn btn-secondary btn-sm">🖼️ Photo PNG</button>
              <button id="inv-pdf-btn" class="btn btn-secondary btn-sm">📄 PDF ${effTpl.paperSize}</button>
              <button id="inv-wa-btn" class="btn btn-accent btn-sm">📸 WhatsApp</button>
              <button id="inv-print-btn" class="btn btn-emerald btn-sm">🖨️ Imprimer (${orientation === "landscape" ? "Paysage" : "Portrait"})</button>
              ${(perms.canDeleteInvoices || perms.canEditInvoices) && !isCancelledInv ? `<button id="inv-cancel-btn" class="btn btn-secondary btn-sm" style="border-color:rgba(251,191,36,0.65);color:#fde68a">🚫 Annuler</button>` : ""}
              ${perms.canDeleteInvoices ? `<button id="inv-delete-btn" class="btn btn-danger btn-sm">🗑️ Supprimer</button>` : ""}
              <button id="modal-close-btn" class="btn btn-secondary btn-sm">Fermer</button>
            </div>
          </div>

          <div class="no-print" style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin-bottom:10px;padding:10px 12px;background:var(--bg-elevated);border:1.5px solid var(--border-strong);border-radius:12px">
            <span style="font-size:12px;font-weight:900;color:var(--ink-accent)">MODE :</span>
            <button class="pill-tab ${printMode === "complet" ? "active" : ""}" data-inv-print-mode="complet">📄 Complet</button>
            <button class="pill-tab ${printMode === "bon_depot" ? "active" : ""}" data-inv-print-mode="bon_depot">📦 Masquer Prix (Dépôt)</button>
            <button class="pill-tab ${printMode === "client_simple" ? "active" : ""}" data-inv-print-mode="client_simple">🧾 Sans crt / m²/crt / P.U</button>
            <span style="width:1px;height:20px;background:rgba(6,0,171,0.18);margin:0 4px"></span>
            <span style="font-size:12px;font-weight:900;color:var(--ink-accent)">ORIENTATION :</span>
            <button class="pill-tab ${orientation === "portrait" ? "active" : ""}" data-inv-orient="portrait">📄 Portrait</button>
            <button class="pill-tab ${orientation === "landscape" ? "active" : ""}" data-inv-orient="landscape">🖼️ Paysage</button>
          </div>

          <div class="no-print" style="margin-bottom:12px;padding:9px 12px;background:var(--bg-elevated);border:1px solid var(--border);border-radius:10px">
            <label class="field-label" style="margin-bottom:4px;color:var(--ink-accent)">📝 Note rapide avant impression (s'affiche sur cette facture imprimée / PDF)</label>
            <input id="inv-preprint-note-input" class="input" placeholder="Tapez une note avant d'imprimer (ex : Livraison chauffeur Ali, reste 2 cartons demain)..." value="${esc(prePrintNote)}" />
          </div>

          <div id="inv-preview-sheet-wrap" class="invoice-sheet" style="padding:0;overflow:hidden">
            ${renderedSheetHtml}
          </div>
        </div>
      </div>`;
  } else if (m.type === "product_edit") {
    const defaultNewUsine =
      state.stockSelectedFactory &&
      state.stockSelectedFactory !== "AUTRES / SANS USINE" &&
      !state.stockSelectedFactory.startsWith("ACCESSOIRES")
        ? state.stockSelectedFactory
        : "";
    const p = m.product || {
      id: makeId("p"),
      name: "",
      usine: defaultNewUsine,
      dimension: "30×60",
      m2Carton: 1.44,
      pcs: 8,
      prix: 1200,
      prixAchat: 900,
      stock: 0,
      color: "#94a3b8",
      colorName: "Blanc",
      finition: "Brillant",
      finitions: ["Brillant"],
      choix: "1er Choix",
      categorie: "faience",
      description: "",
      pricingUnit: "carton",
      prixPiece: 0,
      image: "",
    };
    const isNew = !m.product;
    const selectedFins = m.selectedFinitions || parseProductFinitions(p);
    m.selectedFinitions = [...selectedFins];
    if (m.draftImage === undefined) {
      m.draftImage = isSafeImageDataUrl(p.image) ? p.image : "";
    }
    const isAccCat = isAccessoryProduct(p) || ["plinthe", "frise", "courdon"].includes(String(p.categorie || "").toLowerCase());
    const isPieceBannerShown = isPieceOnlyProduct(p) || isLargeFormatPieceDimension(p.dimension);
    const allowedPlintheDims = resolveAllowedPlintheDimsForDimension(p.dimension);
    const showAutoPlintheInit = isNew && !isAccCat && allowedPlintheDims.length > 0;
    const showAutoMotifInit = isNew && !isAccCat && String(p.categorie || "").toLowerCase() !== "sol" && isMotifEligibleDimension(p.dimension);
    const initDuo = resolveDuoToneDefaultsForColor(p.colorName, p.name, p.color);
    const initTone1 = (p.tone1Name || "").trim() || initDuo.tone1Name;
    const initTone2 = (p.tone2Name || "").trim() || initDuo.tone2Name;
    const tone1Options = Array.from(new Set([initTone1, ...COLOR_FORM_OPTIONS].filter(Boolean)));
    const tone2Options = Array.from(new Set([initTone2, ...COLOR_FORM_OPTIONS].filter(Boolean)));

    const allFinChoices = new Set(FINISH_OPTIONS.map((f) => f.label));
    for (const prod of state.products) {
      for (const fl of parseProductFinitions(prod)) allFinChoices.add(fl);
    }
    for (const fl of selectedFins) allFinChoices.add(fl);

    const existingUsines = Array.from(
      new Set([
        ...FACTORY_TOKENS_ORDER,
        ...state.products.filter((x) => !isAccessoryProduct(x)).map((x) => canonicalDesktopUsine(x.usine)).filter(Boolean),
      ])
    );
    const existingDims = Array.from(new Set(state.products.map((x) => String(x.dimension || "").trim()).filter(Boolean))).sort();
    const initialFacDims = dimensionsForFactoryToken(isAccCat ? "" : p.usine);

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header">
            <h2 class="card-title">${isNew ? "Nouvel Article Catalogue" : "Modifier Produit"}</h2>
            <button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button>
          </div>
          <div id="pe-dds-banner" class="alert-banner info" style="margin-bottom:12px;display:${showAutoPlintheInit ? "flex" : "none"};flex-wrap:wrap;gap:8px;align-items:center;justify-content:space-between">
            <label style="display:flex;align-items:center;gap:8px;cursor:pointer;font-weight:800;margin:0">
              <input type="checkbox" id="pe-auto-plinthe" checked />
              <span id="pe-auto-plinthe-label">✨ Créer la <strong>PLINTHE dédiée</strong> (8/60 pour 60/60 • 8/45 ou 9/45 pour 45/45)</span>
            </label>
            <select id="pe-auto-plinthe-dim" class="select" style="width:110px;min-height:32px;padding:4px 8px">
              ${(allowedPlintheDims.length > 0 ? allowedPlintheDims : ["8/60"]).map((d, idx) => `<option value="${d}" ${idx === 0 ? "selected" : ""}>${d}</option>`).join("")}
            </select>
          </div>
          <div id="pe-motif-auto-box" class="alert-banner info" style="margin-bottom:12px;display:${showAutoMotifInit ? "flex" : "none"};flex-wrap:wrap;gap:10px;align-items:center">
            <span style="font-weight:800">🎨 Créer Motifs associés (pièce pc — 45/90, 30/60, 25/60, 25/70, 30/90, 25/75 uniquement) :</span>
            ${MOTIF_KINDS.map((mk) => `<label style="display:inline-flex;align-items:center;gap:5px;cursor:pointer;font-weight:800;margin:0"><input type="checkbox" class="pe-auto-motif-cb" value="${mk}" /> ${mk}</label>`).join("")}
          </div>
          <div id="pe-acc-banner" class="alert-banner info" style="margin-bottom:12px;display:${isAccCat ? "flex" : "none"}">
            <span>🧰 Accessoire (Plinthe / Frise / Courdon) : <strong>pas d'usine ni finition</strong> — Plinthes 8/45 &amp; 9/45 vendues par <strong>carton (20 pc/crt • 800 DA)</strong>, autres à la pièce (pc).</span>
          </div>
          <div id="pe-piece-dim-banner" class="alert-banner info" style="margin-bottom:12px;display:${isPieceBannerShown ? "flex" : "none"}">
            <span>📐 Article vendu automatiquement à la <strong>Pièce (pc)</strong> (120/60, 80/80, 90/90, Plinthe 8/60·8/33, Motif, Frise, Courdon). 60/60 &amp; 45/45 toujours en m².</span>
          </div>

          <div class="photo-upload-box" style="margin-bottom:14px">
            <div id="pe-photo-preview-wrap">
              ${
                m.draftImage
                  ? `<img id="pe-photo-preview" class="photo-preview-thumb" src="${esc(m.draftImage)}" alt="Photo article" />`
                  : `<div id="pe-photo-preview" class="photo-preview-thumb" style="display:grid;place-items:center;font-size:26px;color:var(--ink-muted)">📷</div>`
              }
            </div>
            <div style="flex:1;min-width:180px">
              <div style="font-size:13px;font-weight:800;color:var(--ink-primary)">Photo de l'article (affichée sur le carreau)</div>
              <div style="font-size:11.5px;color:var(--ink-muted);margin:3px 0 8px">Compressée automatiquement pour une fluidité maximale</div>
              <div style="display:flex;gap:8px;flex-wrap:wrap">
                <label class="btn btn-secondary btn-sm" style="cursor:pointer">
                  📁 Choisir Photo
                  <input type="file" id="pe-photo-file" accept="image/*" style="display:none" />
                </label>
                <button type="button" id="pe-photo-clear-btn" class="btn btn-danger btn-sm" style="${m.draftImage ? "" : "display:none"}">✕ Retirer</button>
              </div>
            </div>
          </div>

          <div class="form-grid">
            <div style="grid-column:1/-1">
              <label class="field-label" style="color:var(--teal)">Type / Catégorie d'Article</label>
              <select id="pe-cat" class="select" style="font-weight:900">
                ${[
                  ["faience", "🧱 Faïence Murale"],
                  ["sol", "⬜ Dalle de Sol (DDS — Plinthe 8/60 si 60/60, 8/45·9/45 si 45/45)"],
                  ["motif", "🎨 Motif / Décor (pièce pc)"],
                  ["plinthe", "📏 Plinthe (8/60, 8/45, 9/45, 8/33 — sans usine/finition)"],
                  ["frise", "〰️ Frise (10/60, 15/60, 10/30, 7/60 — sans usine)"],
                  ["courdon", "➰ Courdon (Simple, Dam3a, Versaci, Sansla, Pinasa, Dolars, Acaro, 4 Point)"],
                  ["divers", "🧰 Divers / Colle"],
                ]
                  .map(([v, lbl]) => `<option value="${v}" ${p.categorie === v ? "selected" : ""}>${lbl}</option>`)
                  .join("")}
              </select>
            </div>
            <div style="grid-column:1/-1"><label class="field-label">Nom / Désignation (Ordre auto : Dim + Usine + Nom + Couleur + Finition + CC)</label><input id="pe-name" class="input" value="${esc(p.name)}" placeholder="Ex: LISHBONA, STORM, LUNA, Dam3a..." autofocus /></div>
            <div id="pe-usine-wrap" style="grid-column:1/-1;display:${isAccCat ? "none" : "block"}">
              <label class="field-label">🏭 Usine / Marque (Jetons rapides — choisissez ou saisissez)</label>
              <div style="display:flex;gap:5px;flex-wrap:wrap;margin-bottom:7px" id="pe-usine-chips">
                ${FACTORY_TOKENS_ORDER.map((u) => {
                  const isOn = normalizeTextFr(u) === normalizeTextFr(isAccCat ? "" : p.usine);
                  return `<button type="button" class="filter-chip ${isOn ? "active" : ""}" style="font-size:11px;padding:3px 8px" data-pe-usine="${esc(u)}">${esc(u)}</button>`;
                }).join("")}
              </div>
              <input id="pe-usine" list="pe-usines-list" class="input" value="${esc(isAccCat ? "" : p.usine)}" placeholder="Saisir ou choisir une usine..." />
              <datalist id="pe-usines-list">${existingUsines.map((u) => `<option value="${esc(u)}"></option>`).join("")}</datalist>
            </div>
            <div style="grid-column:1/-1">
              <label class="field-label">📐 Dimension (Jetons dédiés de l'usine sélectionnée)</label>
              <div style="display:flex;gap:5px;flex-wrap:wrap;margin-bottom:7px" id="pe-dim-chips-wrap">
                ${(initialFacDims.length > 0 ? initialFacDims : ["60/60", "45/45", "30/60", "25/60", "30/65", "45/90", "120/60", "80/80", "90/90", "33/33", "30/30", "34/34"])
                  .map((d) => {
                    const isOn = normalizeDimensionKey(d) === normalizeDimensionKey(p.dimension);
                    return `<button type="button" class="filter-chip ${isOn ? "active" : ""}" style="font-size:11.5px;padding:3px 9px" data-pe-dim="${esc(d)}">${esc(d)}</button>`;
                  })
                  .join("")}
              </div>
              <div id="pe-ncm45-quick" style="display:none;gap:6px;align-items:center;margin-bottom:7px">
                <span style="font-size:11.5px;font-weight:800;color:#fde68a">NCM 45/45 colisage :</span>
                <button type="button" class="btn btn-secondary btn-sm" data-pe-ncm-m2="1.42">1.42 m²/crt</button>
                <button type="button" class="btn btn-secondary btn-sm" data-pe-ncm-m2="1.21">1.21 m²/crt</button>
              </div>
              <input id="pe-dim" list="pe-dims-list" class="input" value="${esc(p.dimension)}" placeholder="Ex: 30/60, 60/60, 45/90, 9/45..." />
              <datalist id="pe-dims-list">${Array.from(new Set(["60/60", "45/45", "30/60", "25/60", "30/65", "25/70", "25/75", "20/75", "45/90", "120/60", "80/80", "90/90", "33/33", "30/30", "34/34", "15/60", ...PLINTHE_DIMENSIONS, ...FRISE_DIMENSIONS, ...existingDims])).map((d) => `<option value="${esc(d)}"></option>`).join("")}</datalist>
            </div>
            <div id="pe-fin-wrap" style="grid-column:1/-1;display:${isAccCat ? "none" : "block"}">
              <label class="field-label">Finitions (Multi-choix — Mat, Lisse, Brillant, Semi-Mat, Rectifié, Polie, Extra Polie, Relief, 3D, Façade)</label>
              <div class="fin-toggle-grid" id="pe-fin-chips">
                ${Array.from(allFinChoices)
                  .map((fl) => {
                    const isOn = selectedFins.includes(fl);
                    return `<button type="button" class="fin-toggle-chip ${isOn ? "selected" : ""}" data-pe-fin="${esc(fl)}">${isOn ? "✓ " : ""}${esc(fl)}</button>`;
                  })
                  .join("")}
              </div>
              <div style="display:flex;gap:6px;margin-top:8px">
                <input id="pe-custom-fin-input" class="input" style="flex:1" placeholder="Ajouter une autre finition (apparaît dans les filtres)..." />
                <button type="button" id="pe-add-fin-btn" class="btn btn-secondary btn-sm">+ Ajouter</button>
              </div>
            </div>
            <div>
              <label class="field-label">Couleur (suit la désignation + adapte les 2 tons)</label>
              <select id="pe-colorname" class="select">
                ${COLOR_FORM_OPTIONS.map((cName) => `<option value="${esc(cName)}" ${normalizeTextFr(cName) === normalizeTextFr(p.colorName) ? "selected" : ""}>${esc(cName)}</option>`).join("")}
              </select>
            </div>
            <div>
              <label class="field-label">Ou Autre Couleur (apparaît dans filtres)</label>
              <input id="pe-custom-color" class="input" placeholder="Laisser vide si choisie à gauche" value="${COLOR_FORM_OPTIONS.some((c) => normalizeTextFr(c) === normalizeTextFr(p.colorName)) ? "" : esc(p.colorName || "")}" />
            </div>
            <div style="grid-column:1/-1;background:linear-gradient(135deg,#243199 0%,#35279e 100%);border:2px solid rgba(151,125,255,0.65);border-radius:12px;padding:12px">
              <div style="font-size:12.5px;font-weight:900;color:var(--ink-accent);margin-bottom:8px;letter-spacing:0.3px">🎨 CONFIGURATION COULEUR DU MODÈLE (1 COULEUR OU 2 TONS — ADAPTÉ À LA COULEUR)</div>
              <input type="hidden" id="pe-duotone" value="${p.hasDuoTone ? "1" : "0"}" />
              <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
                <button type="button" id="pe-tone-single-btn" style="min-height:46px;border-radius:10px;font-weight:900;font-size:13px;cursor:pointer;border:2px solid ${!p.hasDuoTone ? "#34d399" : "rgba(151,125,255,0.45)"};background:${!p.hasDuoTone ? "rgba(16,185,129,0.28)" : "#141c63"};color:${!p.hasDuoTone ? "#ffffff" : "#cbc5fa"}">
                  ● 1 SEULE COULEUR
                </button>
                <button type="button" id="pe-tone-duo-btn" style="min-height:46px;border-radius:10px;font-weight:900;font-size:13px;cursor:pointer;border:2px solid ${p.hasDuoTone ? "#ffccf2" : "rgba(151,125,255,0.45)"};background:${p.hasDuoTone ? "linear-gradient(135deg,#0033ff,#977dff)" : "#141c63"};color:${p.hasDuoTone ? "#ffffff" : "#cbc5fa"}">
                  ◐ 2 TONS (CLAIR + FONCÉ)
                </button>
              </div>
              <div id="pe-duotone-fields" class="form-grid" style="margin-top:10px;display:${p.hasDuoTone ? "grid" : "none"}">
                <div>
                  <label class="field-label">Ton 1 (Clair / Principal)</label>
                  <select id="pe-tone1" class="select">
                    ${tone1Options.map((cName) => `<option value="${esc(cName)}" ${normalizeTextFr(cName) === normalizeTextFr(initTone1) ? "selected" : ""}>${esc(cName)}</option>`).join("")}
                  </select>
                </div>
                <div>
                  <label class="field-label">Ton 2 (Foncé / Associé)</label>
                  <select id="pe-tone2" class="select">
                    ${tone2Options.map((cName) => `<option value="${esc(cName)}" ${normalizeTextFr(cName) === normalizeTextFr(initTone2) ? "selected" : ""}>${esc(cName)}</option>`).join("")}
                  </select>
                </div>
              </div>
            </div>
            <div>
              <label class="field-label">Unité de Vente</label>
              <select id="pe-unit" class="select">
                <option value="carton" ${!isPieceOnlyProduct(p) && p.pricingUnit !== "piece" ? "selected" : ""}>Carton (m² / crt)</option>
                <option value="piece" ${isPieceOnlyProduct(p) || p.pricingUnit === "piece" ? "selected" : ""}>Pièce (pc)</option>
              </select>
            </div>
            <div><label class="field-label">Choix</label><input id="pe-choix" class="input" value="${esc(p.choix)}" /></div>
            <div><label class="field-label">m² / crt (Métrage)</label><input id="pe-m2" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${p.m2Carton}" /></div>
            <div><label class="field-label">pc / crt</label><input id="pe-pcs" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="${p.pcs}" /></div>
            <div><label class="field-label">crt ou pc / Palette</label><input id="pe-palette" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="${Math.max(0, Math.trunc(Number(p.unitsPerPalette) || 0))}" /></div>
            <div><label class="field-label">Prix Vente / m² (DA)</label><input id="pe-prix" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${p.prix}" /></div>
            <div><label class="field-label">Prix Vente / pc (DA)</label><input id="pe-prix-pc" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${p.prixPiece || 0}" /></div>
            <div><label class="field-label">Prix Achat (DA)</label><input id="pe-achat" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${p.prixAchat}" /></div>
            <div><label class="field-label">Stock Réel Initial (crt / pc)</label><input id="pe-stock" type="text" inputmode="numeric" autocomplete="off" class="input mono" value="${Math.max(0, Math.trunc(Number(p.stock) || 0))}" /></div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="pe-save-btn" class="btn btn-emerald">Enregistrer Article</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "eco_inventory") {
    const selectedUsine = m.usine || "Toutes";
    const tracked = state.products.filter((p) => !isNoStockTrackedProduct(p));
    const allUsines = ["Toutes", ...Array.from(new Set(tracked.map((p) => canonicalDesktopUsine(p.usine) || "AUTRES"))).sort((a, b) => a.localeCompare(b, "fr"))];
    const scoped = selectedUsine === "Toutes" ? tracked : tracked.filter((p) => (canonicalDesktopUsine(p.usine) || "AUTRES") === selectedUsine);

    const byFactory = new Map();
    for (const p of scoped) {
      const f = canonicalDesktopUsine(p.usine) || "AUTRES";
      if (!byFactory.has(f)) byFactory.set(f, []);
      byFactory.get(f).push(p);
    }
    const sortedFacs = Array.from(byFactory.entries()).sort((a, b) => a[0].localeCompare(b[0], "fr"));
    for (const [, list] of sortedFacs) {
      list.sort((a, b) => String(a.dimension || "").localeCompare(String(b.dimension || ""), "fr") || String(a.name || "").localeCompare(String(b.name || ""), "fr"));
    }

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box wide" style="max-width:1050px">
          <div class="card-header no-print" style="flex-wrap:wrap;gap:8px">
            <div>
              <h2 class="card-title">📋 Fiche Inventaire Dépôt — Écono &amp; Compact (N&amp;B)</h2>
              <div style="font-size:12px;color:var(--ink-accent);font-weight:700">${scoped.length} articles à compter (Plinthes &amp; Frises exclues automatiquement) • 2 colonnes économie papier/encre</div>
            </div>
            <div style="display:flex;gap:7px;flex-wrap:wrap;align-items:center">
              <select id="eco-inv-usine" class="select" style="width:170px">
                ${allUsines.map((u) => `<option value="${esc(u)}" ${u === selectedUsine ? "selected" : ""}>Usine : ${esc(u)}</option>`).join("")}
              </select>
              ${isDesktopApp ? `<button id="eco-inv-pdf-btn" class="btn btn-emerald btn-sm">💾 Télécharger PDF Écono</button>` : ""}
              <button id="eco-inv-print-btn" class="btn btn-primary btn-sm">🖨️ Imprimer</button>
              <button id="modal-close-btn" class="btn btn-secondary btn-sm">Fermer</button>
            </div>
          </div>

          <div class="eco-inventory-sheet">
            <div style="display:flex;justify-content:space-between;align-items:baseline;border-bottom:2px solid #000;padding-bottom:4px;margin-bottom:8px">
              <strong style="font-size:13px">CASACERAM — FEUILLE DE COMPTAGE DÉPÔT (${esc(selectedUsine)})</strong>
              <span style="font-size:10px">Date : ____/____/20____ &nbsp;|&nbsp; ${scoped.length} réf. (hors plinthes/frises)</span>
            </div>
            <div class="eco-inv-grid">
              ${sortedFacs
                .map(
                  ([fac, items]) => `
                <div class="eco-factory-block">
                  <div class="eco-factory-title">${esc(fac)} (${items.length})</div>
                  <table class="eco-table">
                    <thead>
                      <tr>
                        <th>Modèle</th>
                        <th style="width:44px;text-align:center">Fmt</th>
                        <th style="width:24px;text-align:center">U</th>
                        <th class="eco-qty-box">Qté</th>
                      </tr>
                    </thead>
                    <tbody>
                      ${items
                        .map((p) => {
                          const unit = isPieceOnlyProduct(p) ? "pc" : "crt";
                          return `
                        <tr>
                          <td>${esc(formatCleanInvoiceDesignation(p))}</td>
                          <td style="text-align:center">${esc(p.dimension || "")}</td>
                          <td style="text-align:center">${unit}</td>
                          <td class="eco-qty-box">&nbsp;</td>
                        </tr>`;
                        })
                        .join("")}
                    </tbody>
                  </table>
                </div>`
                )
                .join("")}
            </div>
          </div>
        </div>
      </div>`;
  } else if (m.type === "daily_archive") {
    const targetDate = m.date || new Date().toISOString().slice(0, 10);
    const dayInvoices = state.invoices
      .filter((i) => String(i.date || "").startsWith(targetDate))
      .sort((a, b) => new Date(a.date || 0) - new Date(b.date || 0));
    const dayCaisse = state.caisseMovements
      .filter((x) => String(x.date || "").startsWith(targetDate))
      .sort((a, b) => new Date(a.date || 0) - new Date(b.date || 0));
    const daySupMovs = state.supplierMovements
      .filter((x) => String(x.date || "").startsWith(targetDate))
      .sort((a, b) => new Date(a.date || 0) - new Date(b.date || 0));

    const totalCa = round2(dayInvoices.reduce((s, i) => s + (Number(i.totalNet) || 0), 0));
    const totalPaye = round2(dayInvoices.reduce((s, i) => s + (Number(i.montantPaye) || 0), 0));
    const totalReste = round2(dayInvoices.reduce((s, i) => s + (Number(i.resteAPayer) || 0), 0));
    const totalEntrees = round2(dayCaisse.filter((x) => x.type === "entree").reduce((s, x) => s + (Number(x.montant) || 0), 0));
    const totalSorties = round2(dayCaisse.filter((x) => x.type === "sortie").reduce((s, x) => s + (Number(x.montant) || 0), 0));
    const soldeJour = round2(totalEntrees - totalSorties);

    const perSite = SITES.map((site) => {
      const sInv = dayInvoices.filter((i) => (i.magasin || "Depot") === site);
      const sCai = dayCaisse.filter((x) => (x.magasin || "Depot") === site);
      const e = round2(sCai.filter((x) => x.type === "entree").reduce((s, x) => s + (Number(x.montant) || 0), 0));
      const so = round2(sCai.filter((x) => x.type === "sortie").reduce((s, x) => s + (Number(x.montant) || 0), 0));
      return {
        site,
        invCount: sInv.length,
        ca: round2(sInv.reduce((s, i) => s + (Number(i.totalNet) || 0), 0)),
        solde: round2(e - so),
      };
    });

    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box wide" style="max-width:1020px">
          <div class="card-header no-print" style="flex-wrap:wrap;gap:8px">
            <div>
              <h2 class="card-title">📦 Sauvegarde PDF du Jour — Factures &amp; Versements</h2>
              <div style="font-size:12px;color:var(--ink-accent);font-weight:700">Archive sécurisée &amp; double papier/PDF pour le ${esc(targetDate)}</div>
            </div>
            <div style="display:flex;gap:7px;flex-wrap:wrap;align-items:center">
              <input id="archive-date-input" type="date" class="input mono" style="width:165px" value="${esc(targetDate)}" />
              ${isDesktopApp ? `<button id="archive-pdf-btn" class="btn btn-emerald btn-sm">💾 Télécharger PDF Sauvegarde</button>` : ""}
              <button id="archive-print-btn" class="btn btn-primary btn-sm">🖨️ Imprimer / PDF</button>
              <button id="modal-close-btn" class="btn btn-secondary btn-sm">Fermer</button>
            </div>
          </div>

          <div class="invoice-sheet">
            <div class="invoice-sheet-header">
              <div>
                <h1 style="margin:0;font-size:22px;font-weight:900;color:#000000">${esc(state.storeInfo.nom || "CASACERAM")} — ARCHIVE JOURNALIÈRE</h1>
                <div style="font-size:13px;font-weight:800;color:#1e293b">Journée du : ${esc(formatDayGroupLabel(targetDate))} (${esc(targetDate)})</div>
              </div>
              <div style="text-align:right;font-size:12.5px;font-weight:800">
                <div>Factures : ${dayInvoices.length} • Mouvements Caisse : ${dayCaisse.length}</div>
                <div class="mono" style="font-size:15px;font-weight:900;margin-top:2px">Solde Net Caisse Jour : ${formatDa(soldeJour)}</div>
              </div>
            </div>

            <div style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin-bottom:14px">
              ${perSite
                .map(
                  (ps) => `
                <div style="border:1.5px solid #0f172a;border-radius:6px;padding:7px 10px;background:#f8fafc">
                  <div style="font-size:11.5px;font-weight:900">${esc(ps.site)}</div>
                  <div class="mono" style="font-size:12px">${ps.invCount} fact. • CA : ${formatDa(ps.ca)}</div>
                  <div class="mono" style="font-size:12px;font-weight:900">Caisse : ${formatDa(ps.solde)}</div>
                </div>`
                )
                .join("")}
            </div>

            <h3 style="margin:10px 0 6px;font-size:14px;font-weight:900;border-bottom:2px solid #000;padding-bottom:3px">1. FACTURES ÉMISES (${dayInvoices.length}) — CA : ${formatDa(totalCa)} | Encaissé : ${formatDa(totalPaye)} | Crédit : ${formatDa(totalReste)}</h3>
            <table style="margin-bottom:14px">
              <thead>
                <tr>
                  <th>Réf</th>
                  <th>Heure</th>
                  <th>Site</th>
                  <th>Client</th>
                  <th>Articles</th>
                  <th style="text-align:right">Total Net</th>
                  <th style="text-align:right">Payé</th>
                  <th style="text-align:right">Reste</th>
                </tr>
              </thead>
              <tbody>
                ${
                  dayInvoices.length === 0
                    ? `<tr><td colspan="8" style="text-align:center">Aucune facture émise à cette date.</td></tr>`
                    : dayInvoices
                        .map(
                          (inv) => `
                      <tr>
                        <td class="mono">${esc(inv.reference)}</td>
                        <td class="mono" style="font-size:12px">${esc(formatDateTimeFr(inv.date).slice(11))}</td>
                        <td>${esc(inv.magasin || "Depot")}</td>
                        <td>${esc(inv.client?.nom || "Comptoir")}</td>
                        <td style="font-size:11.5px">${[
                          ...(inv.articles || []).map((a) => `${formatCleanInvoiceDesignation(a)} (${a.cartons > 0 ? `${a.cartons}crt` : `${a.pieces}pc`})`),
                          ...(inv.lignesLibres || []).map((l) => `${l.designation} (Libre)`),
                        ].join(" ; ")}</td>
                        <td class="mono" style="text-align:right">${formatDa(inv.totalNet)}</td>
                        <td class="mono" style="text-align:right">${formatDa(inv.montantPaye)}</td>
                        <td class="mono" style="text-align:right">${formatDa(inv.resteAPayer)}</td>
                      </tr>`
                        )
                        .join("")
                }
              </tbody>
            </table>

            <h3 style="margin:10px 0 6px;font-size:14px;font-weight:900;border-bottom:2px solid #000;padding-bottom:3px">2. VERSEMENTS &amp; MOUVEMENTS CAISSE (${dayCaisse.length}) — Entrées : +${formatDa(totalEntrees)} | Sorties : −${formatDa(totalSorties)}</h3>
            <table style="margin-bottom:14px">
              <thead>
                <tr>
                  <th>Heure</th>
                  <th>Site</th>
                  <th>Type</th>
                  <th>Motif / Référence</th>
                  <th style="text-align:right">Montant</th>
                </tr>
              </thead>
              <tbody>
                ${
                  dayCaisse.length === 0
                    ? `<tr><td colspan="5" style="text-align:center">Aucun mouvement de caisse à cette date.</td></tr>`
                    : dayCaisse
                        .map(
                          (c) => `
                      <tr>
                        <td class="mono" style="font-size:12px">${esc(formatDateTimeFr(c.date).slice(11))}</td>
                        <td>${esc(c.magasin || "Depot")}</td>
                        <td>${c.type === "entree" ? "Entrée (+)" : "Sortie (−)"}</td>
                        <td>${esc(c.motif)}${c.referenceFacture ? ` (${esc(c.referenceFacture)})` : ""}</td>
                        <td class="mono" style="text-align:right">${c.type === "entree" ? "+" : "−"}${formatDa(c.montant)}</td>
                      </tr>`
                        )
                        .join("")
                }
              </tbody>
            </table>

            ${
              daySupMovs.length > 0
                ? `
              <h3 style="margin:10px 0 6px;font-size:14px;font-weight:900;border-bottom:2px solid #000;padding-bottom:3px">3. CHARGEMENTS &amp; VERSEMENTS FOURNISSEURS (${daySupMovs.length})</h3>
              <table>
                <thead><tr><th>Heure</th><th>Fournisseur</th><th>Opération</th><th>Motif</th><th style="text-align:right">Montant</th></tr></thead>
                <tbody>
                  ${daySupMovs
                    .map((sm) => {
                      const sup = state.suppliers.find((s) => s.id === sm.supplierId);
                      return `
                    <tr>
                      <td class="mono" style="font-size:12px">${esc(formatDateTimeFr(sm.date).slice(11))}</td>
                      <td>${esc(sup?.nom || sm.supplierId)}</td>
                      <td>${sm.type === "versement" ? "Versement (−)" : "Chargement (+)"}</td>
                      <td>${esc(sm.motif)}</td>
                      <td class="mono" style="text-align:right">${formatDa(sm.montant)}</td>
                    </tr>`;
                    })
                    .join("")}
                </tbody>
              </table>`
                : ""
            }
            <h3 style="margin:14px 0 6px;font-size:14px;font-weight:900;border-bottom:2px solid #000;padding-bottom:3px">4. ÉTAT DES SOLDES CLIENTS &amp; FOURNISSEURS</h3>
            <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px">
              <div>
                <div style="font-weight:800;font-size:12px;margin-bottom:4px">Clients à Solde (${state.customers.filter((c) => Number(c.dette) > 0.01).length}) — Total : ${formatDa(state.customers.reduce((s, c) => s + (Number(c.dette) || 0), 0))}</div>
                <table>
                  <thead><tr><th>Client</th><th style="text-align:right">Solde Dû</th></tr></thead>
                  <tbody>
                    ${
                      state.customers.filter((c) => Number(c.dette) > 0.01).length === 0
                        ? `<tr><td colspan="2" style="text-align:center">Aucun crédit client</td></tr>`
                        : state.customers
                            .filter((c) => Number(c.dette) > 0.01)
                            .map((c) => `<tr><td>${esc(c.nom)}</td><td class="mono" style="text-align:right">${formatDa(c.dette)}</td></tr>`)
                            .join("")
                    }
                  </tbody>
                </table>
              </div>
              <div>
                <div style="font-weight:800;font-size:12px;margin-bottom:4px">Fournisseurs à Solde (${state.suppliers.filter((f) => Number(f.soldeDette) > 0.01).length}) — Total : ${formatDa(state.suppliers.reduce((s, f) => s + (Number(f.soldeDette) || 0), 0))}</div>
                <table>
                  <thead><tr><th>Fournisseur</th><th style="text-align:right">Solde Dû</th></tr></thead>
                  <tbody>
                    ${
                      state.suppliers.filter((f) => Number(f.soldeDette) > 0.01).length === 0
                        ? `<tr><td colspan="2" style="text-align:center">Aucun solde fournisseur</td></tr>`
                        : state.suppliers
                            .filter((f) => Number(f.soldeDette) > 0.01)
                            .map((f) => `<tr><td>${esc(f.nom)}</td><td class="mono" style="text-align:right">${formatDa(f.soldeDette)}</td></tr>`)
                            .join("")
                    }
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div class="no-print" style="margin-top:14px;padding:12px;border-radius:12px;border:1px solid var(--border-strong);background:var(--bg-elevated)">
            <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px">
              <strong style="color:var(--ink-accent)">📱 Archives PDF Automatiques du Téléphone (Hotspot/LAN)</strong>
              <button type="button" id="archive-load-phone-btn" class="btn btn-secondary btn-sm">🔄 Actualiser Archives Téléphone</button>
            </div>
            <div id="archive-phone-list" style="font-size:12.5px;color:var(--ink-muted)">
              ${
                m.phoneArchivesLoading
                  ? "Chargement des archives PDF du téléphone..."
                  : Array.isArray(m.phoneArchives) && m.phoneArchives.length > 0
                  ? m.phoneArchives
                      .map(
                        (f) =>
                          `<div style="display:flex;justify-content:space-between;align-items:center;padding:5px 0;border-bottom:1px solid rgba(6,0,171,0.1)">
                            <span class="mono">${esc(f.date || "")} • ${esc(f.name || f.path)}</span>
                            <a href="${esc(lanSyncClient.getPhoneArchivePdfUrl(f.path))}" target="_blank" rel="noopener" class="btn btn-primary btn-sm" style="text-decoration:none">📄 Ouvrir PDF</a>
                          </div>`
                      )
                      .join("")
                  : m.phoneArchivesError
                  ? esc(m.phoneArchivesError)
                  : "Cliquez sur « Actualiser Archives Téléphone » lorsque votre téléphone est connecté en Hotspot/LAN."
              }
            </div>
          </div>
        </div>
      </div>`;
  } else if (m.type === "customer_edit") {
    const c = m.customer || { id: makeId("c"), nom: "", tel: "", adresse: "", dette: 0, totalAchats: 0, isFavorite: false };
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">${m.customer ? "Modifier Client" : "Nouveau Client"}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div style="grid-column:1/-1"><label class="field-label">Nom complet</label><input id="ce-nom" class="input" value="${esc(c.nom)}" autofocus /></div>
            <div><label class="field-label">Téléphone</label><input id="ce-tel" class="input" value="${esc(c.tel)}" /></div>
            <div><label class="field-label">Adresse</label><input id="ce-addr" class="input" value="${esc(c.adresse)}" /></div>
            <div><label class="field-label">Dette actuelle (DA)</label><input id="ce-dette" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${c.dette}" /></div>
            <div style="display:flex;align-items:center;padding-top:18px">
              <label style="display:flex;align-items:center;gap:8px;cursor:pointer;font-weight:800;color:var(--ink-accent)">
                <input type="checkbox" id="ce-fav" ${c.isFavorite ? "checked" : ""} />
                <span>⭐ Client Favori (accès rapide Panier)</span>
              </label>
            </div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="ce-save-btn" class="btn btn-primary">Enregistrer Client</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "pay_debt") {
    const c = m.customer;
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">Encaisser Crédit — ${esc(c.nom)}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <p>Dette actuelle : <strong class="mono">${formatDa(c.dette)}</strong></p>
          <div class="form-grid">
            <div>
              <label class="field-label">Montant encaissé (DA)</label>
              <input id="pd-amount" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${c.dette}" autofocus />
            </div>
            <div>
              <label class="field-label">Caisse / Site</label>
              <select id="pd-site" class="select">
                ${SITES.map((s) => `<option value="${esc(s)}" ${s === (state.activeSaleSite || "Depot") ? "selected" : ""}>${esc(s)}</option>`).join("")}
              </select>
            </div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="pd-save-btn" class="btn btn-primary">Encaisser en Caisse</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "supplier_edit") {
    const s = m.supplier || { id: makeId("f"), nom: "", usineRepresentee: "", contact: "", tel: "", adresse: "", soldeDette: 0, totalAchats: 0 };
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">${m.supplier ? "Modifier Fournisseur / Usine" : "Nouveau Fournisseur / Usine"}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div style="grid-column:1/-1"><label class="field-label">Raison Sociale</label><input id="se-nom" class="input" value="${esc(s.nom)}" autofocus /></div>
            <div><label class="field-label">Usine Représentée</label><input id="se-usine" class="input" value="${esc(s.usineRepresentee || "")}" /></div>
            <div><label class="field-label">Contact</label><input id="se-contact" class="input" value="${esc(s.contact || "")}" /></div>
            <div><label class="field-label">Téléphone</label><input id="se-tel" class="input" value="${esc(s.tel || "")}" /></div>
            <div><label class="field-label">Adresse</label><input id="se-addr" class="input" value="${esc(s.adresse || "")}" /></div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="se-save-btn" class="btn btn-primary">Enregistrer</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "supplier_mov") {
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">${m.movType === "versement" ? "Versement Usine (Sortie Caisse)" : "Réception Facture Usine (+ Dette)"}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div><label class="field-label">Montant (DA)</label><input id="sm-montant" type="text" inputmode="decimal" autocomplete="off" class="input mono" autofocus /></div>
            <div><label class="field-label">N° Pièce / BL</label><input id="sm-ref" class="input" /></div>
            <div style="grid-column:1/-1"><label class="field-label">Motif</label><input id="sm-motif" class="input" value="${m.movType === "versement" ? "Acompte règlement usine" : "Réception lot carrelage"}" /></div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="sm-save-btn" class="btn btn-primary">Valider</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "caisse_mov") {
    const defaultCaisseSite = state.caisseSiteFilter !== "Tous" ? state.caisseSiteFilter : state.activeSaleSite || "Depot";
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">${m.movType === "entree" ? "Nouvelle Entrée de Caisse" : "Enregistrer Dépense / Sortie"}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div style="grid-column:1/-1">
              <label class="field-label">Caisse / Site concerné</label>
              <select id="cm-site" class="select">
                ${SITES.map((s) => `<option value="${esc(s)}" ${s === defaultCaisseSite ? "selected" : ""}>${s === "Depot" ? "🏭 Depot" : `🏪 ${esc(s)}`}</option>`).join("")}
              </select>
            </div>
            <div><label class="field-label">Montant (DA)</label><input id="cm-montant" type="text" inputmode="decimal" autocomplete="off" class="input mono" autofocus /></div>
            <div><label class="field-label">Motif</label><input id="cm-motif" class="input" placeholder="Ex: Transport, Frais, Apport..." /></div>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="cm-save-btn" class="btn btn-primary">Valider Mouvement</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "daily_count") {
    const todayPrefix = new Date().toISOString().slice(0, 10);
    const todaySales = round2(
      state.invoices
        .filter((i) => i.statut !== "Annulée" && !i.isDevis && String(i.date).startsWith(todayPrefix))
        .reduce((s, i) => s + (Number(i.montantPaye) || 0), 0)
    );
    const todayOut = round2(
      state.caisseMovements.filter((x) => x.type === "sortie" && String(x.date).startsWith(todayPrefix)).reduce((s, x) => s + x.montant, 0)
    );
    const theo = round2(todaySales - todayOut);
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">Pointage Caisse Fin de Journée</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div><label class="field-label">Fond d'ouverture (DA)</label><input id="dc-fond" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="0" /></div>
            <div><label class="field-label">Espèces comptées réel (DA)</label><input id="dc-reel" type="text" inputmode="decimal" autocomplete="off" class="input mono" value="${theo}" /></div>
            <div style="grid-column:1/-1"><label class="field-label">Notes clôture</label><input id="dc-notes" class="input" /></div>
          </div>
          <p style="font-size:12.5px;color:var(--ink-secondary)">Ventes encaissées aujourd'hui : <strong class="mono">${formatDa(todaySales)}</strong> • Sorties : <strong class="mono">${formatDa(todayOut)}</strong></p>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:12px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="dc-save-btn" class="btn btn-primary">Sauvegarder Clôture</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "user_edit") {
    const u = m.user || {
      id: makeId("u"),
      name: "",
      role: "vendeur",
      pin: "0000",
      magasin: "Depot",
      phone: "",
      canViewPrixAchat: false,
      canModifyPrices: false,
      canModifyStock: false,
      canEditInvoices: true,
      canDeleteInvoices: false,
      canViewSuppliers: false,
      canViewCaisse: false,
      canManageUsers: false,
      active: true,
    };
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">${m.user ? "Modifier Utilisateur" : "Nouvel Utilisateur"}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div class="form-grid">
            <div><label class="field-label">Nom</label><input id="ue-name" class="input" value="${esc(u.name)}" /></div>
            <div>
              <label class="field-label">Rôle</label>
              <select id="ue-role" class="select">
                <option value="vendeur" ${u.role === "vendeur" ? "selected" : ""}>Vendeur</option>
                <option value="gerant" ${u.role === "gerant" ? "selected" : ""}>Gérant / Manager</option>
                <option value="admin" ${u.role === "admin" ? "selected" : ""}>Admin</option>
              </select>
            </div>
            <div><label class="field-label">PIN</label><input id="ue-pin" class="input mono" value="${esc(u.pin)}" /></div>
            <div>
              <label class="field-label">Magasin</label>
              <select id="ue-mag" class="select">
                ${SITES.map((s) => `<option value="${esc(s)}" ${u.magasin === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
              </select>
            </div>
            <div><label class="field-label">Téléphone</label><input id="ue-phone" class="input" value="${esc(u.phone || "")}" /></div>
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:12px">
            <label><input type="checkbox" id="ue-p-achat" ${u.canViewPrixAchat ? "checked" : ""} /> Voir Prix Achat</label>
            <label><input type="checkbox" id="ue-p-prix" ${u.canModifyPrices ? "checked" : ""} /> Modifier Prix / Remise</label>
            <label><input type="checkbox" id="ue-p-stock" ${u.canModifyStock ? "checked" : ""} /> Modifier Stock</label>
            <label><input type="checkbox" id="ue-p-del" ${u.canDeleteInvoices ? "checked" : ""} /> Supprimer Factures</label>
            <label><input type="checkbox" id="ue-p-sup" ${u.canViewSuppliers ? "checked" : ""} /> Accès Usines</label>
            <label><input type="checkbox" id="ue-p-cai" ${u.canViewCaisse ? "checked" : ""} /> Accès Caisse</label>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="ue-save-btn" class="btn btn-primary">Enregistrer Compte</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "policy_edit") {
    const p = m.policy;
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header"><h2 class="card-title">Politique Rôle : ${esc(p.displayName)}</h2><button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button></div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px">
            <label><input type="checkbox" id="rp-achat" ${p.canViewPrixAchat ? "checked" : ""} /> Voir Prix d'Achat</label>
            <label><input type="checkbox" id="rp-prix" ${p.canModifyPrices ? "checked" : ""} /> Modifier Tarifs &amp; Remises</label>
            <label><input type="checkbox" id="rp-stock" ${p.canModifyStock ? "checked" : ""} /> Modifier Stock</label>
            <label><input type="checkbox" id="rp-edit" ${p.canEditInvoices ? "checked" : ""} /> Modifier Factures</label>
            <label><input type="checkbox" id="rp-del" ${p.canDeleteInvoices ? "checked" : ""} /> Supprimer Factures</label>
            <label><input type="checkbox" id="rp-sup" ${p.canViewSuppliers ? "checked" : ""} /> Accès Usines</label>
            <label><input type="checkbox" id="rp-cai" ${p.canViewCaisse ? "checked" : ""} /> Accès Caisse</label>
          </div>
          <div style="display:flex;justify-content:flex-end;gap:10px;margin-top:16px">
            <button id="modal-close-btn-2" class="btn btn-secondary">Annuler</button>
            <button id="rp-save-btn" class="btn btn-primary">Appliquer Politique</button>
          </div>
        </div>
      </div>`;
  } else if (m.type === "lan_sync") {
    const lan = lanSyncClient.getStatusSnapshot();
    const isConn = lan.status === "connected" || lan.status === "syncing";
    html = `
      <div class="modal-backdrop" id="modal-backdrop">
        <div class="modal-box">
          <div class="card-header">
            <h2 class="card-title">📡 Synchro Téléphone ↔ PC (Hotspot / Réseau Local)</h2>
            <button class="btn btn-secondary btn-sm" id="modal-close-btn">✕</button>
          </div>
          <div class="alert-banner ${isConn ? "info" : "warning"}" style="margin-bottom:14px">
            <span>
              ${
                isConn
                  ? `✅ Connecté à <strong>${esc(lan.deviceName || "Téléphone Android")}</strong> • Synchro auto (prix, quantités, fiches, clients, factures)`
                  : lan.errorMessage || lan.lastError
                  ? `⚠️ ${esc(lan.errorMessage || lan.lastError)}`
                  : "📱 Ouvrez l'app Android Casaceram → icône 📡 Synchro PC en haut, puis recopiez l'adresse IP et le code à 4 chiffres."
              }
            </span>
          </div>

          <div class="form-grid" style="margin-bottom:14px">
            <div>
              <label class="field-label">Adresse IP du Téléphone (Hotspot / Wi-Fi)</label>
              <input id="ls-phone-url" class="input mono" value="${esc(lan.phoneUrl || "192.168.43.1:8787")}" placeholder="Ex: 192.168.43.1:8787" />
            </div>
            <div>
              <label class="field-label">Code d'appairage (4 chiffres sur Android)</label>
              <input id="ls-code" class="input mono" maxlength="6" value="${esc(lan.pairingCode || "")}" placeholder="Ex: 4829" style="font-size:18px;font-weight:900;letter-spacing:3px;text-align:center" />
            </div>
          </div>

          <div id="ls-feedback" style="font-size:12.5px;color:var(--sky);min-height:18px;margin-bottom:10px"></div>

          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:16px">
            <button type="button" id="ls-connect-btn" class="btn btn-primary" style="flex:1">🔗 Connecter &amp; Synchroniser</button>
            <button type="button" id="ls-autodetect-btn" class="btn btn-secondary">🔍 Auto-détecter Hotspot</button>
            ${
              isConn
                ? `<button type="button" id="ls-sync-now-btn" class="btn btn-emerald">🔄 Synchro Maintenant</button>
                   <button type="button" id="ls-disconnect-btn" class="btn btn-danger">Déconnecter</button>`
                : ""
            }
          </div>

          <div style="background:var(--bg-elevated);border:1px solid var(--border);border-radius:12px;padding:12px;font-size:12.5px;color:var(--ink-secondary);line-height:1.5">
            <strong style="color:var(--ink-primary)">Comment ça marche avec votre partage de connexion (Hotspot) :</strong>
            <ol style="margin:6px 0 0 18px;padding:0">
              <li>Activez le <strong>Point d'accès mobile (Hotspot)</strong> sur votre téléphone et connectez votre PC dessus.</li>
              <li>Sur l'application téléphone Casaceram, appuyez sur <strong>📡 Synchro PC</strong> en haut à droite pour voir l'IP et le code 4 chiffres.</li>
              <li>Entrez-les ci-dessus (ou cliquez sur <strong>Auto-détecter</strong>). Chaque changement de stock sur le téléphone met immédiatement à jour le PC !</li>
            </ol>
          </div>
        </div>
      </div>`;
  }

  mRoot.innerHTML = html;
  bindModalHandlers();
}

function renderDrawer() {
  const dRoot = document.getElementById("drawer-root");
  if (!dRoot) return;
  if (!state.notificationsOpen) {
    dRoot.innerHTML = "";
    return;
  }

  dRoot.innerHTML = `
    <div class="drawer-backdrop" id="drawer-backdrop">
      <div class="drawer-panel">
        <div class="card-header" style="margin-bottom:4px">
          <h2 class="card-title">Alertes Dépôt en Direct (${state.notifications.length})</h2>
          <button id="drawer-close-btn" class="btn btn-secondary btn-sm">✕</button>
        </div>
        <button id="mark-all-read-btn" class="btn btn-primary btn-sm">Tout marquer comme lu</button>
        ${
          state.notifications.length === 0
            ? `<div style="color:var(--ink-muted);text-align:center;padding:30px">Aucune notification.</div>`
            : state.notifications
                .map(
                  (n) => `
              <div style="padding:10px 12px;border-radius:10px;border:1px solid ${n.read ? "var(--border)" : "var(--terracotta)"};background:${n.read ? "var(--bg-canvas)" : "var(--terracotta-soft)"}">
                <div style="display:flex;justify-content:space-between;gap:8px">
                  <strong style="font-size:12.5px">${esc(n.reference)}</strong>
                  <span style="font-size:11px;color:var(--ink-muted)">${esc(formatDateTimeFr(n.date))}</span>
                </div>
                <div style="font-size:12px;margin-top:4px">${esc(n.articlesSummary)}</div>
                <div style="font-size:11px;color:var(--ink-secondary);margin-top:4px">${esc(n.vendeur)} • ${esc(n.magasin)}</div>
              </div>`
                )
                .join("")
        }
      </div>
    </div>
  `;

  document.getElementById("drawer-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "drawer-backdrop") {
      state.notificationsOpen = false;
      renderDrawer();
    }
  });
  document.getElementById("drawer-close-btn")?.addEventListener("click", () => {
    state.notificationsOpen = false;
    renderDrawer();
  });
  document.getElementById("mark-all-read-btn")?.addEventListener("click", async () => {
    const unreadIds = state.notifications.filter((n) => !n.read).map((n) => n.id);
    if (!unreadIds.length) return;
    if (state.mode === "local_preview") {
      state.notifications = state.notifications.map((n) => ({ ...n, read: true }));
      renderDrawer();
      render();
      return;
    }
    await runCloudWrite(() => syncClient.markAllNotificationsRead(unreadIds), "Notifications marquées lues");
  });
}

function renderToast() {
  const tRoot = document.getElementById("toast-root");
  if (!tRoot) return;
  tRoot.innerHTML = state.statusToast ? `<div class="toast">${esc(state.statusToast)}</div>` : "";
}

// --- Event Bindings ---

function bindSetupHandlers() {
  document.getElementById("save-fb-config-btn")?.addEventListener("click", async () => {
    const raw = document.getElementById("fb-config-input")?.value || "";
    const parsed = parseFirebaseConfigInput(raw);
    const errEl = document.getElementById("fb-config-err");
    if (!parsed.ok) {
      if (errEl) errEl.textContent = parsed.error;
      return;
    }
    if (parsed.projectMismatch) {
      const ok = await showConfirmDialog(
        `Attention : projectId est "${parsed.config.projectId}" alors que l'app Android utilise "${FIREBASE_PROJECT_ID}". Continuer quand même ?`,
        { title: "Projet différent", confirmLabel: "Continuer" }
      );
      if (!ok) return;
    }
    saveFirebaseConfig(parsed.config);
    state.firebaseConfig = parsed.config;
    await bootFirebase(parsed.config);
  });
  document.getElementById("enter-local-preview-btn")?.addEventListener("click", enterLocalPreviewMode);
}

function bindGoogleLoginHandlers() {
  document.getElementById("google-signin-btn")?.addEventListener("click", async () => {
    try {
      state.cloudError = null;
      await syncClient.signInWithGoogle();
    } catch (err) {
      state.cloudError = err?.message || String(err);
      render();
    }
  });
  document.getElementById("edit-fb-config-btn")?.addEventListener("click", () => {
    state.mode = "setup";
    render();
  });
  document.getElementById("enter-local-preview-btn")?.addEventListener("click", enterLocalPreviewMode);
}

function bindPinLockHandlers() {
  document.querySelectorAll("[data-pin-user]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedPinUserId = btn.dataset.pinUser;
      state.pinError = "";
      render();
    });
  });
  const tryUnlock = () => {
    const pin = document.getElementById("pin-input")?.value || "";
    const target = state.staffUsers.find((u) => u.id === state.selectedPinUserId);
    if (!target) return;
    if (target.pin === pin) {
      state.currentUserId = target.id;
      state.isPinLocked = false;
      state.pinError = "";
      ensureValidActiveTab();
      render();
    } else {
      state.pinError = "Code PIN incorrect.";
      render();
    }
  };
  document.getElementById("pin-unlock-btn")?.addEventListener("click", tryUnlock);
  document.getElementById("pin-input")?.addEventListener("keydown", (e) => {
    if (e.key === "Enter") tryUnlock();
  });
}

function bindAppShellHandlers() {
  document.querySelectorAll("[data-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.activeTab = btn.dataset.tab;
      render();
    });
  });

  document.getElementById("toggle-sidebar-btn")?.addEventListener("click", () => {
    state.sidebarCollapsed = !state.sidebarCollapsed;
    render();
  });

  const openLanSync = () => {
    state.modal = { type: "lan_sync" };
    renderModal();
  };
  document.getElementById("top-lan-sync-pill")?.addEventListener("click", openLanSync);
  document.getElementById("sidebar-lan-sync-btn")?.addEventListener("click", openLanSync);

  document.getElementById("top-fullscreen-btn")?.addEventListener("click", async () => {
    if (isDesktopApp && typeof desktopApi?.toggleFullscreen === "function") {
      await desktopApi.toggleFullscreen();
      return;
    }
    try {
      if (!document.fullscreenElement) {
        await document.documentElement.requestFullscreen();
      } else {
        await document.exitFullscreen();
      }
    } catch {
      showToast("Appuyez sur F11 pour basculer le mode plein écran.");
    }
  });

  document.getElementById("top-store-select")?.addEventListener("change", (e) => {
    const nextSettings = { ...state.settings, activeStore: e.target.value };
    state.settings = nextSettings;
    if (state.mode !== "local_preview") {
      runCloudWrite(() => syncClient.saveAppSettings(nextSettings));
    }
    render();
  });

  document.getElementById("top-cloud-pill")?.addEventListener("click", async () => {
    if (isDesktopApp && state.mode === "local_preview") {
      scheduleDesktopSave(true);
      await desktopApi.openDataFolder();
      showToast("Sauvegardé sur disque — dossier Casaceram ouvert !");
      return;
    }
    if (state.mode === "local_preview") {
      scheduleDesktopSave(true);
      showToast(state.webServerAvailable ? "Sauvegardé sur le serveur local !" : "Sauvegardé localement dans le navigateur !");
      return;
    }
    await runCloudWrite(() => syncClient.awaitPendingSync(10000), "Synchronisation à jour !");
  });

  document.getElementById("top-notif-btn")?.addEventListener("click", () => {
    state.notificationsOpen = !state.notificationsOpen;
    renderDrawer();
  });

  document.getElementById("top-lock-btn")?.addEventListener("click", () => {
    state.selectedPinUserId = state.currentUserId;
    state.pinError = "";
    state.isPinLocked = true;
    render();
  });

  document.getElementById("sidebar-signout-btn")?.addEventListener("click", () => syncClient.signOutUser());
  document.getElementById("sidebar-open-folder-btn")?.addEventListener("click", async () => {
    if (isDesktopApp) {
      scheduleDesktopSave(true);
      await desktopApi.openDataFolder();
    }
  });
  document.getElementById("sidebar-connect-cloud-btn")?.addEventListener("click", () => {
    state.mode = state.firebaseConfig ? "auth" : "setup";
    render();
  });
  document.getElementById("banner-setup-cloud")?.addEventListener("click", () => {
    state.mode = state.firebaseConfig ? "auth" : "setup";
    render();
  });
  document.getElementById("dismiss-cloud-err")?.addEventListener("click", () => {
    state.cloudError = null;
    render();
  });
}

function bindActiveTabHandlers() {
  if (state.activeTab === "pos") {
    const sInput = document.getElementById("pos-search-input");
    sInput?.addEventListener("input", (e) => {
      state.posSearch = e.target.value;
      render();
      const again = document.getElementById("pos-search-input");
      if (again) {
        again.focus();
        again.setSelectionRange(again.value.length, again.value.length);
      }
    });
    document.querySelectorAll("[data-pos-cat-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const cat = btn.dataset.posCatTab;
        state.posOpenFilterCat = state.posOpenFilterCat === cat ? null : cat;
        render();
      });
    });
    document.getElementById("pos-motif-only-btn")?.addEventListener("click", () => {
      state.posMotifOnly = !state.posMotifOnly;
      render();
    });
    document.querySelectorAll("[data-pos-usine]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.posUsine = btn.dataset.posUsine;
        state.posOpenFilterCat = null;
        render();
      });
    });
    document.querySelectorAll("[data-pos-dim]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.posDimension = btn.dataset.posDim;
        state.posOpenFilterCat = null;
        render();
      });
    });
    document.querySelectorAll("[data-pos-fin]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const val = btn.dataset.posFin;
        if (val === "Toutes") {
          state.posFinitions = [];
          state.posOpenFilterCat = null;
        } else if (state.posFinitions.includes(val)) {
          state.posFinitions = state.posFinitions.filter((f) => f !== val);
        } else {
          state.posFinitions = [...state.posFinitions, val];
        }
        render();
      });
    });
    document.querySelectorAll("[data-pos-color]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.posColor = btn.dataset.posColor;
        state.posOpenFilterCat = null;
        render();
      });
    });
    document.querySelectorAll("[data-pos-site]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.activeSaleSite = btn.dataset.posSite;
        render();
      });
    });
    document.getElementById("pos-sort-select")?.addEventListener("change", (e) => {
      state.posSort = e.target.value;
      render();
    });
    const resetPosFilters = () => {
      state.posSearch = "";
      state.posUsine = "Toutes";
      state.posDimension = "Toutes";
      state.posColor = "Toutes";
      state.posFinitions = [];
      state.posMotifOnly = false;
      render();
    };
    document.getElementById("pos-reset-filters-btn")?.addEventListener("click", resetPosFilters);
    document.getElementById("pos-empty-reset-btn")?.addEventListener("click", resetPosFilters);
    document.querySelectorAll("[data-open-calc]").forEach((card) => {
      card.addEventListener("click", (e) => {
        if (e.target.closest("[data-quick-add-pos]")) return;
        const prod = state.products.find((p) => p.id === card.dataset.openCalc);
        if (prod) {
          state.modal = { type: "tile_calc", product: prod };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-quick-add-pos]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        const prod = state.products.find((p) => p.id === btn.dataset.quickAddPos);
        if (prod) quickAddProductToCart(prod);
      });
    });
    // Native HTML5 Drag-and-Drop from POS product cards into the Cart panel
    const cartDropZone = document.getElementById("pos-cart-dropzone");
    const cartDropHint = document.getElementById("cart-drop-hint");
    document.querySelectorAll("[data-drag-prod-id]").forEach((el) => {
      el.addEventListener("dragstart", (e) => {
        const pid = el.dataset.dragProdId;
        if (e.dataTransfer) {
          e.dataTransfer.setData("text/plain", pid);
          e.dataTransfer.effectAllowed = "copy";
        }
        el.style.opacity = "0.55";
        if (cartDropHint) cartDropHint.style.display = "block";
      });
      el.addEventListener("dragend", () => {
        el.style.opacity = "";
        if (cartDropZone) cartDropZone.style.outline = "";
        if (cartDropHint) cartDropHint.style.display = "none";
      });
    });
    if (cartDropZone) {
      cartDropZone.addEventListener("dragover", (e) => {
        e.preventDefault();
        if (e.dataTransfer) e.dataTransfer.dropEffect = "copy";
        cartDropZone.style.outline = "2.5px dashed #34d399";
        if (cartDropHint) cartDropHint.style.display = "block";
      });
      cartDropZone.addEventListener("dragleave", (e) => {
        if (!cartDropZone.contains(e.relatedTarget)) {
          cartDropZone.style.outline = "";
        }
      });
      cartDropZone.addEventListener("drop", (e) => {
        e.preventDefault();
        cartDropZone.style.outline = "";
        if (cartDropHint) cartDropHint.style.display = "none";
        const pid = e.dataTransfer?.getData("text/plain");
        const prod = state.products.find((p) => p.id === pid);
        if (prod) quickAddProductToCart(prod);
      });
    }
    document.getElementById("hold-cart-btn")?.addEventListener("click", holdCurrentCart);
    document.querySelectorAll("[data-resume-hold]").forEach((btn) => {
      btn.addEventListener("click", () => resumeHeldCart(btn.dataset.resumeHold));
    });
    document.querySelectorAll("[data-del-hold]").forEach((btn) => {
      btn.addEventListener("click", () => deleteHeldCart(btn.dataset.delHold));
    });
    document.querySelectorAll("[data-remove-cart]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.cart = state.cart.filter((c) => c.id !== btn.dataset.removeCart);
        render();
      });
    });
    document.querySelectorAll("[data-cart-fav-client]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.selectedCartClientId = btn.dataset.cartFavClient || null;
        render();
      });
    });
    document.getElementById("cart-manage-fav-clients-btn")?.addEventListener("click", () => {
      state.activeTab = "customers";
      render();
    });
    const refreshCartBrutLive = () => {
      const brut = round2(
        state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
          state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
      );
      const brutEl = document.getElementById("cart-brut-live");
      if (brutEl) brutEl.textContent = formatDa(brut);
    };
    const updateCartLinePrice = (id, kind, nextPrice, shouldRender = true) => {
      const cleanPrice = Math.max(0, round2(parseFrNumber(nextPrice, 0)));
      let updatedItem = null;
      state.cart = state.cart.map((c) => {
        if (c.id !== id) return c;
        const pieceOnly = isPieceOnlyProduct(c) || (c.cartons === 0 && c.pieces > 0);
        const nextPrixM2 = kind === "main" && !pieceOnly ? cleanPrice : c.prixUnitaire;
        const nextPrixPc = kind === "piece" || (kind === "main" && pieceOnly) ? cleanPrice : c.prixPiece;
        const t = TileCalculatorMath.calculateCartItemTotals(
          c.cartons,
          c.pieces,
          c.m2Carton,
          c.pcs,
          nextPrixM2,
          nextPrixPc
        );
        updatedItem = {
          ...c,
          prixUnitaire: pieceOnly ? nextPrixPc : nextPrixM2,
          prixPiece: nextPrixPc,
          m2Total: t.m2Total,
          cartonsTotalDa: t.cartonsTotalDa,
          piecesTotalDa: t.piecesTotalDa,
          sousTotal: t.sousTotal,
        };
        return updatedItem;
      });
      if (shouldRender) {
        render();
      } else if (updatedItem) {
        const f = resolveArticleFinancials(updatedItem);
        const lineEl = document.querySelector(`[data-cart-line-total="${id}:${kind}"]`);
        if (lineEl) {
          lineEl.textContent = formatDa(kind === "piece" ? f.piecesTotalDa : f.pieceOnly ? f.piecesTotalDa : f.cartonsTotalDa);
        }
        refreshCartBrutLive();
      }
    };
    document.querySelectorAll("[data-cart-price-step]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const [id, kind, dStr] = btn.dataset.cartPriceStep.split(":");
        const delta = Number(dStr) || 0;
        const item = state.cart.find((c) => c.id === id);
        if (!item) return;
        const f = resolveArticleFinancials(item);
        const cur = kind === "piece" || f.pieceOnly ? f.prixPc : f.prixM2;
        updateCartLinePrice(id, kind, Math.max(0, cur + delta), true);
      });
    });
    document.querySelectorAll("[data-cart-price-input]").forEach((inp) => {
      const [id, kind] = inp.dataset.cartPriceInput.split(":");
      inp.addEventListener("input", (e) => {
        updateCartLinePrice(id, kind, e.target.value, false);
      });
      inp.addEventListener("blur", (e) => {
        const clean = Math.max(0, round2(parseFrNumber(e.target.value, 0)));
        e.target.value = clean;
        updateCartLinePrice(id, kind, clean, false);
      });
      inp.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          inp.blur();
        }
      });
    });
    document.querySelectorAll("[data-cart-m2-input]").forEach((inp) => {
      const id = inp.dataset.cartM2Input;
      const syncCartM2 = (raw, normalizeField = false) => {
        const parsed = parseFrNumber(raw, NaN);
        if (!Number.isFinite(parsed) || parsed <= 0) return;
        const nextM2 = Math.max(0.01, round2(parsed));
        if (normalizeField) inp.value = String(nextM2);
        let updatedItem = null;
        state.cart = state.cart.map((c) => {
          if (c.id !== id) return c;
          const t = TileCalculatorMath.calculateCartItemTotals(
            c.cartons,
            c.pieces,
            nextM2,
            c.pcs,
            c.prixUnitaire,
            c.prixPiece
          );
          updatedItem = {
            ...c,
            m2Carton: nextM2,
            m2_carton: nextM2,
            m2Total: t.m2Total,
            cartonsTotalDa: t.cartonsTotalDa,
            piecesTotalDa: t.piecesTotalDa,
            sousTotal: t.sousTotal,
          };
          return updatedItem;
        });
        if (updatedItem) {
          const f = resolveArticleFinancials(updatedItem);
          const m2El = document.querySelector(`[data-cart-line-m2="${id}"]`);
          if (m2El) m2El.textContent = `(${formatM2(f.m2Main)} m²)`;
          const lineEl = document.querySelector(`[data-cart-line-total="${id}:main"]`);
          if (lineEl) lineEl.textContent = formatDa(f.cartonsTotalDa);
          refreshCartBrutLive();
        }
      };
      inp.addEventListener("input", (e) => syncCartM2(e.target.value, false));
      inp.addEventListener("blur", (e) => syncCartM2(e.target.value, true));
      inp.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          inp.blur();
        }
      });
    });
    document.querySelectorAll("[data-free-price-step]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const [id, dStr] = btn.dataset.freePriceStep.split(":");
        const delta = Number(dStr) || 0;
        state.freeLines = state.freeLines.map((l) => {
          if (l.id !== id) return l;
          const nextP = Math.max(0, round2((Number(l.prixUnitaire) || 0) + delta));
          return { ...l, prixUnitaire: nextP, sousTotal: round2((Number(l.quantite) || 1) * nextP) };
        });
        render();
      });
    });
    document.querySelectorAll("[data-free-price-input]").forEach((inp) => {
      const id = inp.dataset.freePriceInput;
      const syncFreePrice = (raw) => {
        const nextP = Math.max(0, round2(parseFrNumber(raw, 0)));
        let nextSub = 0;
        state.freeLines = state.freeLines.map((l) => {
          if (l.id !== id) return l;
          nextSub = round2((Number(l.quantite) || 1) * nextP);
          return { ...l, prixUnitaire: nextP, sousTotal: nextSub };
        });
        const lineEl = document.querySelector(`[data-free-line-total="${id}"]`);
        if (lineEl) lineEl.textContent = formatDa(nextSub);
        refreshCartBrutLive();
      };
      inp.addEventListener("input", (e) => syncFreePrice(e.target.value));
      inp.addEventListener("blur", (e) => {
        const clean = Math.max(0, round2(parseFrNumber(e.target.value, 0)));
        e.target.value = clean;
        syncFreePrice(clean);
      });
      inp.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          inp.blur();
        }
      });
    });
    document.querySelectorAll("[data-cart-delta]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const [id, dStr] = btn.dataset.cartDelta.split(":");
        const delta = parseInt(dStr, 10);
        state.cart = state.cart
          .map((c) => {
            if (c.id !== id) return c;
            const pieceOnly = isPieceOnlyProduct(c) || (c.cartons === 0 && c.pieces > 0);
            const nextCtn = pieceOnly ? 0 : Math.max(0, c.cartons + delta);
            const nextPcs = pieceOnly ? Math.max(0, c.pieces + delta) : c.pieces;
            if (nextCtn === 0 && nextPcs === 0) return null;
            const t = TileCalculatorMath.calculateCartItemTotals(
              nextCtn,
              nextPcs,
              c.m2Carton,
              c.pcs,
              c.prixUnitaire,
              c.prixPiece
            );
            return {
              ...c,
              cartons: nextCtn,
              pieces: nextPcs,
              m2Total: t.m2Total,
              cartonsTotalDa: t.cartonsTotalDa,
              piecesTotalDa: t.piecesTotalDa,
              sousTotal: t.sousTotal,
            };
          })
          .filter(Boolean);
        render();
      });
    });
    document.querySelectorAll("[data-remove-free]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.freeLines = state.freeLines.filter((l) => l.id !== btn.dataset.removeFree);
        render();
      });
    });
    document.getElementById("open-free-line-btn")?.addEventListener("click", () => {
      state.modal = { type: "free_line" };
      renderModal();
    });
    document.getElementById("clear-cart-btn")?.addEventListener("click", () => {
      state.cart = [];
      state.freeLines = [];
      state.editingInvoice = null;
      state.selectedCartClientId = null;
      render();
    });
    document.getElementById("open-checkout-btn")?.addEventListener("click", () => {
      state.modal = { type: "checkout" };
      renderModal();
    });
  } else if (state.activeTab === "stock") {
    const sInput = document.getElementById("stock-search-input");
    sInput?.addEventListener("input", (e) => {
      state.stockSearch = e.target.value;
      render();
      const again = document.getElementById("stock-search-input");
      if (again) {
        again.focus();
        again.setSelectionRange(again.value.length, again.value.length);
      }
    });
    document.querySelectorAll("[data-open-stock-factory]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.stockSelectedFactory = btn.dataset.openStockFactory;
        state.stockDimension = "Toutes";
        state.stockFinitions = [];
        render();
      });
    });
    document.getElementById("stock-back-factories-btn")?.addEventListener("click", () => {
      state.stockSelectedFactory = null;
      state.stockSearch = "";
      state.stockDimension = "Toutes";
      state.stockFinitions = [];
      state.stockMotifOnly = false;
      render();
    });
    document.getElementById("stock-toggle-filters-btn")?.addEventListener("click", () => {
      state.stockFiltersOpen = !state.stockFiltersOpen;
      render();
    });
    document.querySelectorAll("[data-stock-usine]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.stockUsine = btn.dataset.stockUsine;
        render();
      });
    });
    document.querySelectorAll("[data-stock-dim]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.stockDimension = btn.dataset.stockDim;
        render();
      });
    });
    document.querySelectorAll("[data-stock-fin]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const val = btn.dataset.stockFin;
        if (val === "Toutes") {
          state.stockFinitions = [];
        } else if (state.stockFinitions.includes(val)) {
          state.stockFinitions = state.stockFinitions.filter((f) => f !== val);
        } else {
          state.stockFinitions = [...state.stockFinitions, val];
        }
        render();
      });
    });
    document.getElementById("stock-sort-select")?.addEventListener("change", (e) => {
      state.stockSort = e.target.value;
      render();
    });
    document.getElementById("stock-motif-only-btn")?.addEventListener("click", () => {
      state.stockMotifOnly = !state.stockMotifOnly;
      render();
    });
    document.getElementById("open-eco-inventory-btn")?.addEventListener("click", () => {
      state.modal = { type: "eco_inventory", usine: state.stockSelectedFactory || state.stockUsine || "Toutes" };
      renderModal();
    });
    document.getElementById("reset-all-stock-zero-btn")?.addEventListener("click", async () => {
      const ok = await showConfirmDialog("Remettre toutes les quantités de stock à 0 pour repartir sur un inventaire propre ?", {
        title: "Remise à zéro du stock",
        confirmLabel: "Remettre à 0",
        danger: true,
      });
      if (!ok) return;
      const stamp = nowIso();
      state.products = state.products.map((p) => {
        if (!isNoStockTrackedProduct(p) && (Number(p.stock) || 0) !== 0) {
          lanSyncClient.recordStockAdjustment(p.id, "set", 0);
        }
        return { ...p, stock: 0, updatedAt: stamp, stockUpdatedAt: stamp };
      });
      scheduleDesktopSave(true);
      showToast("Tous les stocks ont été remis à 0.");
      render();
    });
    document.getElementById("new-product-btn")?.addEventListener("click", () => {
      state.modal = { type: "product_edit", product: null };
      renderModal();
    });
    const refreshStockKpisLive = () => {
      const tracked = state.products.filter((p) => !isNoStockTrackedProduct(p));
      const totalCrt = tracked.reduce((s, p) => s + Math.max(0, Math.trunc(Number(p.stock) || 0)), 0);
      const counted = tracked.filter((p) => (Number(p.stock) || 0) > 0).length;
      const totEl = document.getElementById("stock-kpi-total");
      const cntEl = document.getElementById("stock-kpi-counted");
      if (totEl) totEl.textContent = String(totalCrt);
      if (cntEl) cntEl.textContent = `${counted} réf. comptées (synchro téléphone)`;
    };
    const applyRowStock = (pid, nextQty, notify = false) => {
      const safeQty = Math.max(0, Math.trunc(nextQty));
      const target = state.products.find((x) => x.id === pid);
      if (!target || target.stock === safeQty) return;
      const stamp = nowIso();
      const updated = { ...target, stock: safeQty, updatedAt: stamp, stockUpdatedAt: stamp };
      state.products = state.products.map((x) => (x.id === pid ? updated : x));
      lanSyncClient.recordStockAdjustment(pid, "set", safeQty);
      refreshStockKpisLive();
      scheduleDesktopSave(notify);
      if (notify) showToast(`Stock enregistré : ${updated.name} = ${safeQty}`);
    };
    document.querySelectorAll("[data-stock-qty-step]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const raw = btn.dataset.stockQtyStep || "";
        const idxColon = raw.lastIndexOf(":");
        if (idxColon <= 0) return;
        const pid = raw.slice(0, idxColon);
        const delta = parseInt(raw.slice(idxColon + 1), 10) || 0;
        const target = state.products.find((x) => x.id === pid);
        if (!target) return;
        const nextQty = Math.max(0, Math.trunc(Number(target.stock) || 0) + delta);
        const inp = document.querySelector(`[data-stock-qty-input="${CSS.escape(pid)}"]`);
        if (inp) inp.value = String(nextQty);
        applyRowStock(pid, nextQty, false);
      });
    });
    const qtyInputs = Array.from(document.querySelectorAll("[data-stock-qty-input]"));
    qtyInputs.forEach((inp, idx) => {
      let saveTimer = null;
      const commitRowStock = (notify = false, normalizeField = false) => {
        const pid = inp.dataset.stockQtyInput;
        const nextQty = Math.max(0, Math.trunc(parseFrNumber(inp.value, 0)));
        if (normalizeField) inp.value = String(nextQty);
        applyRowStock(pid, nextQty, notify);
      };
      inp.addEventListener("input", () => {
        clearTimeout(saveTimer);
        saveTimer = setTimeout(() => commitRowStock(false, false), 260);
      });
      inp.addEventListener("change", () => {
        clearTimeout(saveTimer);
        commitRowStock(true, true);
      });
      inp.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          clearTimeout(saveTimer);
          commitRowStock(true, true);
          const nextInp = qtyInputs[idx + 1];
          if (nextInp) {
            nextInp.focus();
            nextInp.select();
          }
        }
      });
    });
    document.querySelectorAll("[data-stock-add-pos]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const p = state.products.find((x) => x.id === btn.dataset.stockAddPos);
        if (p) {
          state.modal = { type: "tile_calc", product: p };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-edit-product]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const p = state.products.find((x) => x.id === btn.dataset.editProduct);
        if (p) {
          state.modal = { type: "product_edit", product: p };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-toggle-zero-stock]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        toggleZeroStockProductId(btn.dataset.toggleZeroStock);
      });
    });
    document.querySelectorAll("[data-delete-product]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const p = state.products.find((x) => x.id === btn.dataset.deleteProduct);
        if (!p) return;
        const ok = await showConfirmDialog(`Supprimer définitivement « ${p.name} » du catalogue ?`, {
          title: "Supprimer article",
          confirmLabel: "Supprimer",
          danger: true,
        });
        if (!ok) return;
        state.products = state.products.filter((x) => x.id !== p.id);
        state.zeroStockProductIds = (state.zeroStockProductIds || []).filter((id) => id !== p.id);
        lanSyncClient.markProductDeleted(p.id);
        if (state.mode === "local_preview") {
          scheduleDesktopSave(true);
          mirrorCloudWrite(() => syncClient.deleteProduct(p.id));
          showToast(`Article supprimé : ${p.name}`);
          render();
          return;
        }
        if (typeof syncClient.deleteProduct === "function") {
          await runCloudWrite(() => syncClient.deleteProduct(p.id), `Article supprimé : ${p.name}`);
        } else {
          render();
        }
      });
    });
  } else if (state.activeTab === "zero_stock") {
    document.getElementById("zero-stock-search-input")?.addEventListener("input", (e) => {
      state.zeroStockSearch = e.target.value;
      render();
      const again = document.getElementById("zero-stock-search-input");
      if (again) {
        again.focus();
        again.setSelectionRange(again.value.length, again.value.length);
      }
    });
    document.querySelectorAll("[data-zero-quick-add]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.zeroStockSearch = "";
        toggleZeroStockProductId(btn.dataset.zeroQuickAdd);
      });
    });
    document.querySelectorAll("[data-toggle-zero-stock]").forEach((btn) => {
      btn.addEventListener("click", () => toggleZeroStockProductId(btn.dataset.toggleZeroStock));
    });
    document.getElementById("zero-stock-clear-all-btn")?.addEventListener("click", async () => {
      const ok = await showConfirmDialog("Vider la liste Articles Zéro ? (Vos articles restent intacts dans Stock et Vente)", {
        title: "Vider Articles Zéro",
        confirmLabel: "Vider",
        danger: true,
      });
      if (!ok) return;
      state.zeroStockProductIds = [];
      scheduleDesktopSave(true);
      showToast("Liste Articles Zéro vidée");
      render();
    });
    document.getElementById("zero-stock-wa-photo-btn")?.addEventListener("click", exportZeroStockPhotoAndWhatsApp);
  } else if (state.activeTab === "invoices") {
    document.getElementById("inv-search-input")?.addEventListener("input", (e) => {
      state.invoiceSearch = e.target.value;
      render();
      const again = document.getElementById("inv-search-input");
      if (again) {
        again.focus();
        again.setSelectionRange(again.value.length, again.value.length);
      }
    });
    document.getElementById("open-daily-archive-btn")?.addEventListener("click", () => {
      state.modal = { type: "daily_archive", date: state.invoiceDateFilter || new Date().toISOString().slice(0, 10) };
      renderModal();
    });
    document.querySelectorAll("[data-inv-site]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.invoiceSiteFilter = btn.dataset.invSite;
        render();
      });
    });
    document.querySelectorAll("[data-inv-group]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.invoiceGroupBy = btn.dataset.invGroup;
        render();
      });
    });
    document.getElementById("inv-sort-dir-btn")?.addEventListener("click", () => {
      state.invoiceSortDir = state.invoiceSortDir === "desc" ? "asc" : "desc";
      render();
    });
    document.getElementById("inv-date-filter")?.addEventListener("change", (e) => {
      state.invoiceDateFilter = e.target.value;
      if (e.target.value) state.invoiceMonthFilter = "";
      render();
    });
    document.getElementById("inv-month-filter")?.addEventListener("change", (e) => {
      state.invoiceMonthFilter = e.target.value;
      if (e.target.value) state.invoiceDateFilter = "";
      render();
    });
    document.getElementById("inv-reset-filter-btn")?.addEventListener("click", () => {
      state.invoiceSearch = "";
      state.invoiceDateFilter = "";
      state.invoiceMonthFilter = "";
      state.invoiceStatusFilter = "Tous";
      state.invoiceSiteFilter = "Tous";
      render();
    });
    document.querySelectorAll("[data-inv-status]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.invoiceStatusFilter = btn.dataset.invStatus;
        render();
      });
    });
    document.querySelectorAll("[data-view-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.viewInv);
        if (inv) {
          state.modal = { type: "invoice_preview", invoiceId: inv.id, snapshot: inv, printMode: "complet" };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-edit-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.editInv);
        if (inv) {
          state.cart = [...(inv.articles || [])];
          state.freeLines = [...(inv.lignesLibres || [])];
          state.editingInvoice = inv;
          state.activeSaleSite = inv.magasin && SITES.includes(inv.magasin) ? inv.magasin : "Depot";
          state.activeTab = "pos";
          showToast(`Modification de #${inv.reference}`);
          render();
        }
      });
    });
    document.querySelectorAll("[data-pdf-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.pdfInv);
        if (inv) openSingleInvoicePdf(inv);
      });
    });
    document.getElementById("inv-pdf-day-all-btn")?.addEventListener("click", () => {
      openAllDailyInvoicesPdf(state.invoiceDateFilter || new Date().toISOString().slice(0, 10));
    });
    document.getElementById("inv-pdf-ihab-btn")?.addEventListener("click", () => {
      openPartnerStoreDailyPdf("Ihab", state.invoiceDateFilter || state.partnerReportDate || new Date().toISOString().slice(0, 10));
    });
    document.getElementById("inv-pdf-zohir-btn")?.addEventListener("click", () => {
      openPartnerStoreDailyPdf("Zohir", state.invoiceDateFilter || state.partnerReportDate || new Date().toISOString().slice(0, 10));
    });
    document.querySelectorAll("[data-cancel-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.cancelInv);
        if (inv) cancelInvoice(inv);
      });
    });
    document.querySelectorAll("[data-del-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.delInv);
        if (inv) deleteInvoice(inv);
      });
    });
  } else if (state.activeTab === "dashboard") {
    document.querySelectorAll("[data-stats-period]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.statsPeriod = btn.dataset.statsPeriod;
        render();
      });
    });
    document.querySelectorAll("[data-stats-site]").forEach((el) => {
      el.addEventListener("click", () => {
        state.statsSiteFilter = el.dataset.statsSite;
        render();
      });
    });
    document.querySelectorAll("[data-stats-top-sort]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.statsTopSort = btn.dataset.statsTopSort;
        render();
      });
    });
  } else if (state.activeTab === "customers") {
    document.getElementById("cust-search-input")?.addEventListener("input", (e) => {
      state.customerSearch = e.target.value;
      render();
      const again = document.getElementById("cust-search-input");
      if (again) {
        again.focus();
        again.setSelectionRange(again.value.length, again.value.length);
      }
    });
    document.getElementById("new-customer-btn")?.addEventListener("click", () => {
      state.modal = { type: "customer_edit", customer: null };
      renderModal();
    });
    document.querySelectorAll("[data-toggle-fav-cust]").forEach((btn) => {
      btn.addEventListener("click", async (e) => {
        e.stopPropagation();
        const cid = btn.dataset.toggleFavCust;
        const c = state.customers.find((x) => x.id === cid);
        if (!c) return;
        const updated = { ...c, isFavorite: !c.isFavorite };
        state.customers = state.customers.map((x) => (x.id === cid ? updated : x));
        if (state.mode === "local_preview") {
          scheduleDesktopSave(true);
          showToast(updated.isFavorite ? `⭐ ${updated.nom} ajouté aux Favoris du Panier` : `${updated.nom} retiré des Favoris`);
          render();
          return;
        }
        await runCloudWrite(() => syncClient.upsertCustomer(updated), updated.isFavorite ? "Ajouté aux favoris" : "Retiré des favoris");
      });
    });
    document.querySelectorAll("[data-select-cust]").forEach((el) => {
      el.addEventListener("click", (e) => {
        if (e.target.closest("button")) return;
        state.selectedCustomerId = el.dataset.selectCust;
        render();
      });
    });
    document.querySelectorAll("[data-edit-cust]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const c = state.customers.find((x) => x.id === btn.dataset.editCust);
        if (c) {
          state.modal = { type: "customer_edit", customer: c };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-delete-cust]").forEach((btn) => {
      btn.addEventListener("click", async (e) => {
        e.stopPropagation();
        const cid = btn.dataset.deleteCust;
        const c = state.customers.find((x) => x.id === cid);
        if (!c) return;
        const debtWarn = Number(c.dette) > 0.01 ? `\nAttention : ce client a un solde de ${formatDa(c.dette)}.` : "";
        const ok = await showConfirmDialog(`Supprimer définitivement le client « ${c.nom} » ?${debtWarn}`, {
          title: "Supprimer client",
          confirmLabel: "Supprimer",
          danger: true,
        });
        if (!ok) return;
        state.customers = state.customers.filter((x) => x.id !== cid);
        if (state.selectedCustomerId === cid) state.selectedCustomerId = state.customers[0]?.id || null;
        if (state.selectedCartClientId === cid) state.selectedCartClientId = null;
        lanSyncClient.markCustomerDeleted(cid);
        scheduleDesktopSave(true);
        showToast(`Client « ${c.nom} » supprimé.`);
        render();
      });
    });
    document.querySelectorAll("[data-pay-debt]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const c = state.customers.find((x) => x.id === btn.dataset.payDebt);
        if (c) {
          state.modal = { type: "pay_debt", customer: c };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-view-inv]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const inv = state.invoices.find((i) => i.id === btn.dataset.viewInv);
        if (inv) {
          state.modal = { type: "invoice_preview", invoiceId: inv.id, snapshot: inv, printMode: "complet" };
          renderModal();
        }
      });
    });
  } else if (state.activeTab === "suppliers") {
    document.querySelectorAll("[data-select-sup]").forEach((el) => {
      el.addEventListener("click", (e) => {
        if (e.target.closest("button")) return;
        state.selectedSupplierId = el.dataset.selectSup;
        render();
      });
    });
    document.querySelectorAll("[data-edit-sup]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        const sup = state.suppliers.find((s) => s.id === btn.dataset.editSup);
        if (sup) {
          state.modal = { type: "supplier_edit", supplier: sup };
          renderModal();
        }
      });
    });
    document.querySelectorAll("[data-delete-sup]").forEach((btn) => {
      btn.addEventListener("click", async (e) => {
        e.stopPropagation();
        const sid = btn.dataset.deleteSup;
        const sup = state.suppliers.find((s) => s.id === sid);
        if (!sup) return;
        const ok = await showConfirmDialog(`Supprimer le fournisseur « ${sup.nom} » et son historique ?`, {
          title: "Supprimer fournisseur",
          confirmLabel: "Supprimer",
          danger: true,
        });
        if (!ok) return;
        state.suppliers = state.suppliers.filter((s) => s.id !== sid);
        state.supplierMovements = state.supplierMovements.filter((m) => m.supplierId !== sid);
        if (state.selectedSupplierId === sid) state.selectedSupplierId = state.suppliers[0]?.id || null;
        lanSyncClient.markSupplierDeleted(sid);
        scheduleDesktopSave(true);
        showToast(`Fournisseur ${sup.nom} supprimé.`);
        render();
      });
    });
    document.getElementById("clear-all-suppliers-btn")?.addEventListener("click", async () => {
      const ok = await showConfirmDialog("Supprimer TOUS les fournisseurs existants pour repartir à zéro ?", {
        title: "Vider fournisseurs",
        confirmLabel: "Tout supprimer",
        danger: true,
      });
      if (!ok) return;
      state.suppliers = [];
      state.supplierMovements = [];
      state.selectedSupplierId = null;
      scheduleDesktopSave(true);
      showToast("Liste des fournisseurs vidée (repartir à zéro).");
      render();
    });
    document.getElementById("new-supplier-btn")?.addEventListener("click", () => {
      state.modal = { type: "supplier_edit" };
      renderModal();
    });
    document.getElementById("suppliers-cumulative-pdf-btn")?.addEventListener("click", () => {
      openCumulativeSuppliersPdfPrint(null);
    });
    document.getElementById("supplier-single-pdf-btn")?.addEventListener("click", (e) => {
      openCumulativeSuppliersPdfPrint(e.currentTarget.dataset.supId || null);
    });
    const commitQuickSupplierOp = async (supId, isVers, amtInputId, noteInputId) => {
      const sup = state.suppliers.find((s) => s.id === supId);
      if (!sup) return;
      const amt = Math.max(0, parseFrNumber(document.getElementById(amtInputId)?.value, 0));
      if (amt <= 0) return showToast("Saisissez un montant valide (> 0 DA)");
      const note = (document.getElementById(noteInputId)?.value || "").trim();
      const author = getCurrentUser().name || "Kader";
      const ancienSolde = round2(Number(sup.soldeDette) || 0);
      const nouveauSolde = isVers ? round2(ancienSolde - amt) : round2(ancienSolde + amt);
      const updatedSup = {
        ...sup,
        soldeDette: nouveauSolde,
        totalAchats: isVers ? Number(sup.totalAchats) || 0 : round2((Number(sup.totalAchats) || 0) + amt),
      };
      const stamp = nowIso();
      const supMov = {
        id: makeId("sup_mov"),
        supplierId: sup.id,
        date: stamp,
        type: isVers ? "versement" : "achat",
        montant: amt,
        motif: note || (isVers ? "Versement fournisseur" : "Chargement reçu"),
        pieceJointeRef: null,
        auteur: author,
      };
      // Supplier balances are 100% independent from daily Caisse
      if (state.mode === "local_preview") {
        state.suppliers = state.suppliers.map((x) => (x.id === sup.id ? updatedSup : x));
        state.supplierMovements.unshift(supMov);
        scheduleDesktopSave(true);
        downloadSupplierReceiptPngAndWa({
          supplierName: sup.nom,
          operationType: isVers ? "versement" : "achat",
          montant: amt,
          ancienSolde,
          nouveauSolde,
          note: supMov.motif,
          dateIso: stamp,
        });
        showToast(
          isVers
            ? `Versement +${formatDa(amt)} enregistré • Nouveau solde : ${formatSupplierSignedBalance(nouveauSolde)}`
            : `Chargement −${formatDa(amt)} ajouté • Nouveau solde : ${formatSupplierSignedBalance(nouveauSolde)}`
        );
        render();
        return;
      }
      await runCloudWrite(() => syncClient.commitSupplierMovement(updatedSup, supMov, null), "Solde fournisseur mis à jour");
    };
    const loadBtn = document.getElementById("quick-sup-load-btn");
    const payBtn = document.getElementById("quick-sup-pay-btn");
    loadBtn?.addEventListener("click", (e) => {
      commitQuickSupplierOp(e.currentTarget.dataset.supId, false, "quick-sup-load-amt", "quick-sup-load-note");
    });
    payBtn?.addEventListener("click", (e) => {
      commitQuickSupplierOp(e.currentTarget.dataset.supId, true, "quick-sup-pay-amt", "quick-sup-pay-note");
    });
    document.getElementById("quick-sup-load-amt")?.addEventListener("keydown", (e) => {
      if (e.key === "Enter" && loadBtn) {
        e.preventDefault();
        commitQuickSupplierOp(loadBtn.dataset.supId, false, "quick-sup-load-amt", "quick-sup-load-note");
      }
    });
    document.getElementById("quick-sup-pay-amt")?.addEventListener("keydown", (e) => {
      if (e.key === "Enter" && payBtn) {
        e.preventDefault();
        commitQuickSupplierOp(payBtn.dataset.supId, true, "quick-sup-pay-amt", "quick-sup-pay-note");
      }
    });
  } else if (state.activeTab === "caisse") {
    document.getElementById("partner-report-date")?.addEventListener("change", (e) => {
      state.partnerReportDate = e.target.value || new Date().toISOString().slice(0, 10);
      render();
    });
    document.getElementById("caisse-pdf-ihab-btn")?.addEventListener("click", () => {
      openPartnerStoreDailyPdf("Ihab", state.partnerReportDate || new Date().toISOString().slice(0, 10));
    });
    document.getElementById("caisse-pdf-zohir-btn")?.addEventListener("click", () => {
      openPartnerStoreDailyPdf("Zohir", state.partnerReportDate || new Date().toISOString().slice(0, 10));
    });
    document.querySelectorAll("[data-caisse-site]").forEach((el) => {
      el.addEventListener("click", () => {
        state.caisseSiteFilter = el.dataset.caisseSite;
        render();
      });
    });
    document.getElementById("open-daily-archive-btn")?.addEventListener("click", () => {
      state.modal = { type: "daily_archive", date: new Date().toISOString().slice(0, 10) };
      renderModal();
    });
    document.getElementById("add-caisse-entree-btn")?.addEventListener("click", () => {
      state.modal = { type: "caisse_mov", movType: "entree" };
      renderModal();
    });
    document.getElementById("add-caisse-sortie-btn")?.addEventListener("click", () => {
      state.modal = { type: "caisse_mov", movType: "sortie" };
      renderModal();
    });
    document.getElementById("open-daily-count-btn")?.addEventListener("click", () => {
      state.modal = { type: "daily_count" };
      renderModal();
    });
  } else if (state.activeTab === "settings") {
    bindInvoiceStudioHandlers({
      getDraft: () => state.invoiceStudioDraft || getActiveInvoiceTemplate(),
      setDraft: (next) => {
        state.invoiceStudioDraft = next;
      },
      getActiveTab: () => state.invoiceStudioTab || "logo",
      setActiveTab: (tab) => {
        state.invoiceStudioTab = tab;
      },
      storeInfo: state.storeInfo,
      helpers: getInvoiceRenderHelpers(),
      onSaveTemplate: async (savedTpl) => {
        state.invoiceStudioDraft = savedTpl;
        state.settings = {
          ...state.settings,
          printFormat: savedTpl.paperSize,
          invoiceTemplate: savedTpl,
        };
        state.invoiceOrientation = savedTpl.orientation;
        scheduleDesktopSave(true);
        if (isDesktopApp && typeof desktopApi?.saveInvoiceTemplate === "function") {
          desktopApi.saveInvoiceTemplate(savedTpl).catch(() => {});
        }
        showToast("🎨 Modèle de facture enregistré ! Toutes les prochaines factures l'utiliseront.");
      },
      onTestPrint: (draftTpl) => {
        openSingleInvoicePdf(SAMPLE_PREVIEW_INVOICE, { template: draftTpl, orientation: draftTpl.orientation });
      },
      onConfirmReset: () =>
        showConfirmDialog("Réinitialiser tout le modèle de facture aux réglages par défaut ?", {
          title: "Réinitialiser le modèle",
          confirmLabel: "Réinitialiser",
          danger: true,
        }),
    });
    document.getElementById("save-store-info-btn")?.addEventListener("click", async () => {
      const next = {
        ...state.storeInfo,
        nom: document.getElementById("si-nom")?.value || "CASACERAM",
        nomArabe: document.getElementById("si-arabe")?.value || "",
        tel: document.getElementById("si-tel")?.value || "0676754124",
        tel2: document.getElementById("si-tel2")?.value || "0676754124",
        adresse: document.getElementById("si-adresse")?.value || "",
        email: "",
        rc: "",
        nif: "",
        nis: "",
        ai: "",
      };
      state.storeInfo = next;
      lanSyncClient.markStoreInfoDirty();
      scheduleDesktopSave(true);
      showToast(isDesktopApp ? "Magasin enregistré sur le PC !" : "Enregistré localement");
      render();
    });
    document.getElementById("save-settings-btn")?.addEventListener("click", async () => {
      const chosenPrint = document.getElementById("st-print")?.value || "A4";
      const curTpl = getActiveInvoiceTemplate();
      const nextTpl = normalizeInvoiceTemplate({ ...curTpl, paperSize: chosenPrint });
      state.invoiceStudioDraft = nextTpl;
      const next = {
        ...state.settings,
        printFormat: chosenPrint,
        invoiceTemplate: nextTpl,
        activeStore: "Depot",
        deviceSellerName: document.getElementById("st-seller-name")?.value || "Kader",
        deviceSellerPhone: document.getElementById("st-seller-phone")?.value || "",
        enableSoundAlerts: Boolean(document.getElementById("st-sound")?.checked),
        hideBainTeinteFacture: true,
      };
      state.settings = next;
      scheduleDesktopSave(true);
      showToast("Préférences enregistrées");
    });
    document.getElementById("open-lan-sync-modal-btn")?.addEventListener("click", () => {
      state.modal = { type: "lan_sync" };
      renderModal();
    });
    document.getElementById("req-browser-notif-btn")?.addEventListener("click", async () => {
      if (!("Notification" in window)) return showToast("Notifications non supportées par ce navigateur.");
      const perm = await Notification.requestPermission();
      showToast(perm === "granted" ? "Notifications Bureau activées !" : "Permission refusée dans le navigateur.");
    });
    document.getElementById("export-json-btn")?.addEventListener("click", exportJsonBackup);
    document.getElementById("import-json-btn")?.addEventListener("click", importJsonBackupDesktop);
    document.getElementById("desktop-manual-backup-btn")?.addEventListener("click", async () => {
      if (!isDesktopApp || typeof desktopApi?.createManualBackup !== "function") return;
      scheduleDesktopSave(true, { skipLanPush: true });
      const res = await desktopApi.createManualBackup();
      if (res?.ok) {
        state.desktopInfo = await desktopApi.getInfo().catch(() => state.desktopInfo);
        showToast("🛡️ Sauvegarde immédiate créée !");
        render();
      } else {
        showToast(res?.error || "Échec de la sauvegarde.");
      }
    });
    document.getElementById("open-invoices-folder-btn")?.addEventListener("click", async () => {
      if (isDesktopApp && typeof desktopApi?.openInvoicesFolder === "function") {
        await desktopApi.openInvoicesFolder();
      }
    });
    document.getElementById("open-data-folder-btn")?.addEventListener("click", async () => {
      if (isDesktopApp) await desktopApi.openDataFolder();
    });
  } else if (state.activeTab === "calculator") {
    document.querySelectorAll("[data-calc-tab]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.calcState.calcTab = btn.dataset.calcTab;
        render();
      });
    });
    document.querySelectorAll("[data-calc-input-mode]").forEach((btn) => {
      btn.addEventListener("click", () => {
        state.calcState.inputMode = btn.dataset.calcInputMode;
        render();
      });
    });
    document.querySelectorAll("[data-calc-fmt]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const fmt = STANDARD_FAIENCE_FORMATS.find((f) => f.id === btn.dataset.calcFmt);
        if (fmt) {
          state.calcState.formatId = fmt.id;
          state.calcState.motifHeightCm = fmt.heightCm;
          state.calcState.motifLengthCm = fmt.lengthCm;
          render();
        }
      });
    });
    const refreshFaienceCalcLive = () => {
      const c = state.calcState;
      const fp = calculateFaienceMotifPlan({
        inputMode: c.inputMode,
        totalSurfaceInputM2: c.totalSurfaceM2,
        wallHeightM: c.wallHeightM,
        linearMeterInputMl: c.linearMetersMl,
        motifHeightCm: c.motifHeightCm,
        motifLengthCm: c.motifLengthCm,
        motifRows: c.motifRows,
        courdonsPerRow: c.courdonsPerRow,
        courdonLengthMode: c.courdonLengthMode,
      });
      const resBox = document.getElementById("calc-faience-results-live");
      if (resBox) resBox.innerHTML = renderCalcFaienceResultsInner(c, fp);
      const lf = state.products.find((p) => p.id === c.linkedFaienceId);
      const faienceCartons = lf && fp.netFaienceM2 > 0 ? Math.max(1, Math.ceil(fp.netFaienceM2 / Math.max(0.01, lf.m2Carton) - 1e-9)) : 0;
      const faienceDeliveredM2 = lf ? round2(faienceCartons * lf.m2Carton) : 0;
      const fLbl = document.getElementById("fc-faience-lbl");
      if (fLbl) fLbl.textContent = `Modèle Faïence (${faienceCartons > 0 ? `${faienceCartons} crt = ${formatM2(faienceDeliveredM2)} m²` : "optionnel"})`;
      const mLbl = document.getElementById("fc-motif-lbl");
      if (mLbl) mLbl.textContent = `Modèle Motif (${fp.totalMotifPieces} pc)`;
      if (lf && faienceCartons > 0 && c.packUseDuoTone) {
        const t1 = Math.ceil(faienceCartons / 2);
        const t2 = Math.max(0, faienceCartons - t1);
        c.packTone1Crt = t1;
        c.packTone2Crt = t2;
        const t1Inp = document.getElementById("fc-tone1-crt");
        const t2Inp = document.getElementById("fc-tone2-crt");
        if (t1Inp) t1Inp.value = String(t1);
        if (t2Inp) t2Inp.value = String(t2);
      }
    };

    const bindSolResultButtons = () => {
      document.getElementById("sol-minus-crt-btn")?.addEventListener("click", () => {
        state.calcState.solCartonDelta = (state.calcState.solCartonDelta || 0) - 1;
        refreshSolCalcLive();
      });
      document.getElementById("sol-plus-crt-btn")?.addEventListener("click", () => {
        state.calcState.solCartonDelta = (state.calcState.solCartonDelta || 0) + 1;
        refreshSolCalcLive();
      });
      document.getElementById("calc-add-cart-btn")?.addEventListener("click", () => {
        const p = state.products.find((x) => x.id === state.calcState.linkedProductId);
        if (!p) return;
        const plan = TileCalculatorMath.calculateRoomTilePlan(
          state.calcState.roomL,
          state.calcState.roomW,
          state.calcState.tileL,
          state.calcState.tileW,
          "cm",
          state.calcState.m2Carton,
          state.calcState.marginPct
        );
        const finalCrt = Math.max(1, plan.cartonsNeeded + (state.calcState.solCartonDelta || 0));
        addOrUpdateCartItemFromModal(p, {
          cartons: finalCrt,
          loosePieces: 0,
          prixUnitaire: p.prix,
          prixPiece: p.prixPiece,
        });
        state.activeTab = "pos";
        render();
      });
    };

    const refreshSolCalcLive = () => {
      const c = state.calcState;
      const solPlan = TileCalculatorMath.calculateRoomTilePlan(c.roomL, c.roomW, c.tileL, c.tileW, "cm", c.m2Carton, c.marginPct);
      const solCartonsAdjusted = Math.max(1, solPlan.cartonsNeeded + (c.solCartonDelta || 0));
      const solDeliveredM2 = round2(solCartonsAdjusted * Math.max(0.01, Number(c.m2Carton) || 1.44));
      const solDiffM2 = round2(solDeliveredM2 - solPlan.totalAreaM2);
      const linkedSol = state.products.find((p) => p.id === c.linkedProductId);
      const estSolTotal = linkedSol ? round2(solDeliveredM2 * linkedSol.prix) : 0;
      const box = document.getElementById("calc-sol-results-live");
      if (box) {
        box.innerHTML = renderCalcSolResultsInner({
          solCartonsAdjusted,
          solDeliveredM2,
          solPlan,
          solDiffM2,
          linkedSol,
          estSolTotal,
        });
        bindSolResultButtons();
      }
    };

    const syncCalc = (id, key, group = "faience", resetSolDelta = false) => {
      document.getElementById(id)?.addEventListener("input", (e) => {
        state.calcState[key] = parseFrNumber(e.target.value, 0);
        if (resetSolDelta) state.calcState.solCartonDelta = 0;
        if (group === "sol") {
          refreshSolCalcLive();
        } else {
          refreshFaienceCalcLive();
        }
      });
    };
    syncCalc("fc-surface", "totalSurfaceM2", "faience");
    syncCalc("fc-ml", "linearMetersMl", "faience");
    syncCalc("fc-height", "wallHeightM", "faience");
    syncCalc("fc-rows", "motifRows", "faience");
    syncCalc("fc-mh", "motifHeightCm", "faience");
    syncCalc("fc-mlen", "motifLengthCm", "faience");
    syncCalc("fc-courdon-prix", "courdonPrice", "faience");
    document.getElementById("fc-courdons-row")?.addEventListener("change", (e) => {
      state.calcState.courdonsPerRow = parseInt(e.target.value, 10) || 0;
      refreshFaienceCalcLive();
    });
    document.getElementById("fc-courdon-mode")?.addEventListener("change", (e) => {
      state.calcState.courdonLengthMode = e.target.value;
      refreshFaienceCalcLive();
    });
    document.getElementById("fc-link-faience")?.addEventListener("change", (e) => {
      state.calcState.linkedFaienceId = e.target.value;
      const lf = state.products.find((p) => p.id === e.target.value);
      state.calcState.packUseDuoTone = Boolean(lf?.hasDuoTone);
      state.calcState.packTone1Crt = null;
      state.calcState.packTone2Crt = null;
      render();
    });
    document.getElementById("fc-link-motif")?.addEventListener("change", (e) => {
      state.calcState.linkedMotifId = e.target.value;
      refreshFaienceCalcLive();
    });
    document.getElementById("fc-tone-1-btn")?.addEventListener("click", () => {
      state.calcState.packUseDuoTone = false;
      render();
    });
    document.getElementById("fc-tone-2-btn")?.addEventListener("click", () => {
      state.calcState.packUseDuoTone = true;
      state.calcState.packTone1Crt = null;
      state.calcState.packTone2Crt = null;
      render();
    });
    document.getElementById("fc-tone-5050-btn")?.addEventListener("click", () => {
      const c = state.calcState;
      const lf = state.products.find((p) => p.id === c.linkedFaienceId);
      if (!lf) return;
      const fp = calculateFaienceMotifPlan({
        inputMode: c.inputMode,
        totalSurfaceInputM2: c.totalSurfaceM2,
        wallHeightM: c.wallHeightM,
        linearMeterInputMl: c.linearMetersMl,
        motifHeightCm: c.motifHeightCm,
        motifLengthCm: c.motifLengthCm,
        motifRows: c.motifRows,
        courdonsPerRow: c.courdonsPerRow,
        courdonLengthMode: c.courdonLengthMode,
      });
      const totalCrt = fp.netFaienceM2 > 0 ? Math.max(1, Math.ceil(fp.netFaienceM2 / Math.max(0.01, lf.m2Carton) - 1e-9)) : 1;
      const t1 = Math.ceil(totalCrt / 2);
      const t2 = Math.max(0, totalCrt - t1);
      c.packTone1Crt = t1;
      c.packTone2Crt = t2;
      const t1Inp = document.getElementById("fc-tone1-crt");
      const t2Inp = document.getElementById("fc-tone2-crt");
      if (t1Inp) t1Inp.value = String(t1);
      if (t2Inp) t2Inp.value = String(t2);
    });
    document.getElementById("fc-tone1-crt")?.addEventListener("input", (e) => {
      state.calcState.packTone1Crt = Math.max(0, Math.trunc(parseFrNumber(e.target.value, 0)));
    });
    document.getElementById("fc-tone2-crt")?.addEventListener("input", (e) => {
      state.calcState.packTone2Crt = Math.max(0, Math.trunc(parseFrNumber(e.target.value, 0)));
    });
    document.getElementById("fc-add-pack-btn")?.addEventListener("click", () => {
      const c = state.calcState;
      const fp = calculateFaienceMotifPlan({
        inputMode: c.inputMode,
        totalSurfaceInputM2: c.totalSurfaceM2,
        wallHeightM: c.wallHeightM,
        linearMeterInputMl: c.linearMetersMl,
        motifHeightCm: c.motifHeightCm,
        motifLengthCm: c.motifLengthCm,
        motifRows: c.motifRows,
        courdonsPerRow: c.courdonsPerRow,
        courdonLengthMode: c.courdonLengthMode,
      });
      const lf = state.products.find((p) => p.id === c.linkedFaienceId);
      const lm = state.products.find((p) => p.id === c.linkedMotifId);
      if (lf && fp.netFaienceM2 > 0) {
        const crt = Math.max(1, Math.ceil(fp.netFaienceM2 / Math.max(0.01, lf.m2Carton) - 1e-9));
        const useDuo = c.packUseDuoTone !== undefined ? Boolean(c.packUseDuoTone) : Boolean(lf.hasDuoTone);
        if (useDuo) {
          const duoDef = resolveDuoToneDefaultsForColor(lf.colorName, lf.name, lf.color);
          const t1Lbl = (lf.tone1Name || "").trim() || duoDef.tone1Name;
          const t2Lbl = (lf.tone2Name || "").trim() || duoDef.tone2Name;
          const t1Crt = Math.max(0, Math.trunc(parseFrNumber(document.getElementById("fc-tone1-crt")?.value, Math.ceil(crt / 2))));
          const t2Crt = Math.max(0, Math.trunc(parseFrNumber(document.getElementById("fc-tone2-crt")?.value, Math.max(0, crt - Math.ceil(crt / 2)))));
          if (t1Crt > 0 && t2Crt > 0) {
            addOrUpdateCartItemFromModal(
              { ...lf, id: `${lf.id}_t1`, name: `${lf.name} (${t1Lbl})` },
              { cartons: t1Crt, loosePieces: 0, prixUnitaire: lf.prix, prixPiece: lf.prixPiece }
            );
            addOrUpdateCartItemFromModal(
              { ...lf, id: `${lf.id}_t2`, name: `${lf.name} (${t2Lbl})` },
              { cartons: t2Crt, loosePieces: 0, prixUnitaire: lf.prix, prixPiece: lf.prixPiece }
            );
          } else if (t1Crt > 0 || t2Crt > 0) {
            const lbl = t1Crt > 0 ? t1Lbl : t2Lbl;
            addOrUpdateCartItemFromModal(
              { ...lf, name: `${lf.name} (${lbl})` },
              { cartons: Math.max(t1Crt, t2Crt), loosePieces: 0, prixUnitaire: lf.prix, prixPiece: lf.prixPiece }
            );
          }
        } else {
          addOrUpdateCartItemFromModal(lf, { cartons: crt, loosePieces: 0, prixUnitaire: lf.prix, prixPiece: lf.prixPiece });
        }
      }
      if (lm && fp.totalMotifPieces > 0) {
        addOrUpdateCartItemFromModal(lm, {
          cartons: 0,
          loosePieces: fp.totalMotifPieces,
          prixUnitaire: lm.prix,
          prixPiece: lm.prixPiece || lm.prix,
        });
      }
      if (fp.totalCourdonPieces > 0) {
        addFreeLineItem({
          designation: `Courdon / Listel ${fp.courdonLengthCm} cm`,
          quantite: fp.totalCourdonPieces,
          unite: "pc",
          prixUnitaire: parseFrNumber(c.courdonPrice, 200),
        });
      }
      state.activeTab = "pos";
      showToast("Pack Faïence + Motifs + Courdons ajouté au panier !");
      render();
    });

    syncCalc("calc-rl", "roomL", "sol", true);
    syncCalc("calc-rw", "roomW", "sol", true);
    syncCalc("calc-tl", "tileL", "sol", true);
    syncCalc("calc-tw", "tileW", "sol", true);
    syncCalc("calc-m2c", "m2Carton", "sol", true);
    document.getElementById("calc-margin")?.addEventListener("change", (e) => {
      state.calcState.marginPct = parseInt(e.target.value, 10) || 0;
      state.calcState.solCartonDelta = 0;
      refreshSolCalcLive();
    });
    document.getElementById("calc-product-link")?.addEventListener("change", (e) => {
      const p = state.products.find((x) => x.id === e.target.value);
      state.calcState.linkedProductId = e.target.value;
      if (p) {
        state.calcState.m2Carton = p.m2Carton;
        const m2Input = document.getElementById("calc-m2c");
        if (m2Input) m2Input.value = String(p.m2Carton);
      }
      state.calcState.solCartonDelta = 0;
      refreshSolCalcLive();
    });
    bindSolResultButtons();
  }
}

function bindModalHandlers() {
  const m = state.modal;
  if (!m) return;
  const close = () => {
    document.body.classList.remove("print-landscape");
    state.modal = null;
    renderModal();
  };
  document.getElementById("modal-backdrop")?.addEventListener("click", (e) => {
    if (e.target.id === "modal-backdrop") close();
  });
  document.getElementById("modal-close-btn")?.addEventListener("click", close);
  document.getElementById("modal-close-btn-2")?.addEventListener("click", close);

  if (m.type === "tile_calc") {
    const p = m.product;
    const pieceOnly = isPieceOnlyProduct(p);
    const surfEl = document.getElementById("mc-surface");
    const marginEl = document.getElementById("mc-margin");
    const ctnEl = document.getElementById("mc-cartons");
    const m2CrtEl = document.getElementById("mc-m2-crt");
    const pcsEl = document.getElementById("mc-pieces");
    const prixEl = document.getElementById("mc-prix");
    const prixPieceEl = document.getElementById("mc-prix-piece");
    const duoEnableEl = document.getElementById("mc-duotone-enable");
    const duoGridEl = document.getElementById("mc-duotone-grid");
    const tone1El = document.getElementById("mc-tone1-crt");
    const tone2El = document.getElementById("mc-tone2-crt");
    const heroEl = document.getElementById("mc-hero-readout");
    const branchEl = document.getElementById("mc-piece-branch-summary");
    const sumEl = document.getElementById("mc-summary");

    const getActiveM2Crt = () => Math.max(0.01, parseFrNumber(m2CrtEl?.value, p.m2Carton || 1));

    const splitDuoTone5050 = (totalCrt) => {
      if (!p.hasDuoTone || !tone1El || !tone2El) return;
      const t1 = Math.ceil(totalCrt / 2);
      const t2 = Math.max(0, totalCrt - t1);
      tone1El.value = String(t1);
      tone2El.value = String(t2);
    };

    const updateSummary = () => {
      const activeM2 = getActiveM2Crt();
      const crt = pieceOnly ? 0 : Math.max(0, Math.trunc(parseFrNumber(ctnEl?.value, 0)));
      const pcs = Math.max(0, Math.trunc(parseFrNumber(pcsEl?.value, 0)));
      const pxM2 = Math.max(0, parseFrNumber(prixEl?.value, 0));
      const pxPc = Math.max(0, parseFrNumber(prixPieceEl?.value, 0));
      const res = TileCalculatorMath.calculateFromCartonsAndPieces(crt, pcs, activeM2, p.pcs, pxM2, pxPc);

      if (pieceOnly) {
        if (sumEl) {
          sumEl.innerHTML = `
            <div style="display:flex;justify-content:space-between;align-items:center">
              <div>
                <div class="kpi-label">Quantité Pièces</div>
                <div class="mono" style="font-size:28px;font-weight:900;color:var(--ink-primary)">${pcs} pc</div>
              </div>
              <div style="text-align:right">
                <div class="kpi-label">Total à Payer</div>
                <div class="mono" style="font-size:28px;font-weight:900;color:var(--emerald)">${formatDa(res.totalDa)}</div>
              </div>
            </div>`;
        }
        return;
      }

      const wantedSurf = parseFrNumber(surfEl?.value, 0);
      const diff = wantedSurf > 0 ? round2(res.deliveredM2 - wantedSurf) : null;
      if (heroEl) {
        heroEl.innerHTML = `
          <div style="font-size:11.5px;font-weight:900;color:var(--ink-accent);letter-spacing:0.5px">RÉSULTAT CARTONS (${formatM2(activeM2)} m²/crt)</div>
          <div class="mono" style="font-size:30px;font-weight:900;color:var(--ink-primary);line-height:1.15">
            ${crt} crt <span style="color:#bae6fd">= ${formatM2(res.deliveredM2)} m²</span>
          </div>
          ${
            diff !== null
              ? `<div style="font-size:13px;font-weight:800;margin-top:4px;color:${diff >= 0 ? "var(--emerald)" : "#fda4af"}">
                  ${diff >= 0 ? `+${formatM2(diff)} m² au-dessus` : `${formatM2(diff)} m² en-dessous`} de ${formatM2(wantedSurf)} m² voulus
                </div>`
              : `<div style="font-size:12px;color:var(--ink-muted);margin-top:3px">Utilisez − 1 crt ou + 1 crt pour ajuster</div>`
          }`;
      }
      if (branchEl) {
        branchEl.innerHTML =
          pcs > 0
            ? `↳ Branche : <strong>+${pcs} pc × ${formatDa(res.prixParPiece)}/pc = ${formatDa(res.piecesTotalDa)}</strong> (Surface principale reste ${formatM2(res.deliveredM2)} m²)`
            : `Aucune pièce détachée ajoutée.`;
      }
      if (sumEl) {
        sumEl.innerHTML = `
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px">
            <div>
              <div style="font-size:12.5px;color:var(--ink-muted)">Principal : <strong class="mono" style="color:var(--ink-primary)">${crt} crt (${formatM2(res.deliveredM2)} m²) = ${formatDa(res.cartonsTotalDa)}</strong></div>
              ${pcs > 0 ? `<div style="font-size:12.5px;color:var(--ink-accent)">↳ + ${pcs} pc = <strong class="mono">${formatDa(res.piecesTotalDa)}</strong></div>` : ""}
            </div>
            <div style="text-align:right">
              <div class="kpi-label">TOTAL LIGNE</div>
              <div class="mono" style="color:var(--emerald);font-size:24px;font-weight:900">${formatDa(res.totalDa)}</div>
            </div>
          </div>`;
      }
    };

    const recalcFromSurface = () => {
      const s = parseFrNumber(surfEl?.value, 0);
      if (s > 0 && ctnEl) {
        const res = TileCalculatorMath.calculateFromSurface(
          s,
          parseFrNumber(marginEl?.value, 0),
          getActiveM2Crt(),
          p.pcs,
          parseFrNumber(prixEl?.value, 0)
        );
        ctnEl.value = String(res.cartons);
        splitDuoTone5050(res.cartons);
      }
      updateSummary();
    };

    const confirmTileCalc = () => {
      const activeM2 = getActiveM2Crt();
      const prodWithM2 = { ...p, m2Carton: activeM2, m2_carton: activeM2 };
      const pxPc = Math.max(0, parseFrNumber(prixPieceEl?.value, 0));
      const pxM2 = Math.max(0, parseFrNumber(prixEl?.value, 0));
      const totalCrt = pieceOnly ? 0 : Math.max(0, Math.trunc(parseFrNumber(ctnEl?.value, 0)));
      const loosePcs = Math.max(0, Math.trunc(parseFrNumber(pcsEl?.value, 0)));

      if (!pieceOnly && p.hasDuoTone && duoEnableEl?.checked) {
        const duoDef = resolveDuoToneDefaultsForColor(p.colorName, p.name, p.color);
        const t1Label = (p.tone1Name || "").trim() || duoDef.tone1Name;
        const t2Label = (p.tone2Name || "").trim() || duoDef.tone2Name;
        const t1Crt = Math.max(0, Math.trunc(parseFrNumber(tone1El?.value, 0)));
        const t2Crt = Math.max(0, Math.trunc(parseFrNumber(tone2El?.value, 0)));
        if (t1Crt > 0 && t2Crt > 0) {
          addOrUpdateCartItemFromModal(
            { ...prodWithM2, id: `${p.id}_t1`, name: `${p.name} (${t1Label})` },
            { cartons: t1Crt, loosePieces: loosePcs, prixUnitaire: pxM2, prixPiece: pxPc }
          );
          addOrUpdateCartItemFromModal(
            { ...prodWithM2, id: `${p.id}_t2`, name: `${p.name} (${t2Label})` },
            { cartons: t2Crt, loosePieces: 0, prixUnitaire: pxM2, prixPiece: pxPc }
          );
          return;
        }
        if (t1Crt > 0 || t2Crt > 0) {
          const singleToneName = t1Crt > 0 ? t1Label : t2Label;
          addOrUpdateCartItemFromModal(
            { ...prodWithM2, name: `${p.name} (${singleToneName})` },
            { cartons: Math.max(t1Crt, t2Crt), loosePieces: loosePcs, prixUnitaire: pxM2, prixPiece: pxPc }
          );
          return;
        }
      }

      addOrUpdateCartItemFromModal(prodWithM2, {
        cartons: totalCrt,
        loosePieces: loosePcs,
        prixUnitaire: pieceOnly ? pxPc : pxM2,
        prixPiece: pxPc,
      });
    };

    surfEl?.addEventListener("input", recalcFromSurface);
    marginEl?.addEventListener("change", recalcFromSurface);
    m2CrtEl?.addEventListener("input", () => {
      if (parseFrNumber(surfEl?.value, 0) > 0) recalcFromSurface();
      else updateSummary();
    });
    ctnEl?.addEventListener("input", () => {
      splitDuoTone5050(Math.max(0, Math.trunc(parseFrNumber(ctnEl.value, 0))));
      updateSummary();
    });
    duoEnableEl?.addEventListener("change", () => {
      if (duoGridEl) duoGridEl.style.display = duoEnableEl.checked ? "grid" : "none";
    });
    document.getElementById("mc-duotone-5050-btn")?.addEventListener("click", () => {
      splitDuoTone5050(Math.max(0, Math.trunc(parseFrNumber(ctnEl?.value, 0))));
    });
    pcsEl?.addEventListener("input", updateSummary);
    prixEl?.addEventListener("input", updateSummary);
    prixPieceEl?.addEventListener("input", updateSummary);
    [surfEl, ctnEl, m2CrtEl, pcsEl, prixEl, prixPieceEl].forEach((el) => {
      el?.addEventListener("keydown", (e) => {
        if (e.key === "Enter") {
          e.preventDefault();
          confirmTileCalc();
        }
      });
    });
    document.querySelectorAll("[data-mc-step]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const [targetId, dStr] = btn.dataset.mcStep.split(":");
        const inp = document.getElementById(targetId);
        if (!inp) return;
        const nextVal = Math.max(0, round2(parseFrNumber(inp.value, 0) + (Number(dStr) || 0)));
        inp.value = String(nextVal);
        updateSummary();
      });
    });
    document.getElementById("mc-minus-crt-btn")?.addEventListener("click", () => {
      if (!ctnEl) return;
      const nextCrt = Math.max(0, Math.trunc(parseFrNumber(ctnEl.value, 0)) - 1);
      ctnEl.value = String(nextCrt);
      splitDuoTone5050(nextCrt);
      updateSummary();
    });
    document.getElementById("mc-plus-crt-btn")?.addEventListener("click", () => {
      if (!ctnEl) return;
      const nextCrt = Math.max(0, Math.trunc(parseFrNumber(ctnEl.value, 0)) + 1);
      ctnEl.value = String(nextCrt);
      splitDuoTone5050(nextCrt);
      updateSummary();
    });
    splitDuoTone5050(Math.max(0, Math.trunc(parseFrNumber(ctnEl?.value, 1))));
    updateSummary();

    document.getElementById("mc-confirm-btn")?.addEventListener("click", confirmTileCalc);
  } else if (m.type === "free_line") {
    const fl = m.freeState;
    const dimCustomEl = document.getElementById("fl-dim-custom");
    const usineCustomEl = document.getElementById("fl-usine-custom");
    const modelEl = document.getElementById("fl-model-name");
    const liveDesigEl = document.getElementById("fl-live-desig");
    const liveSumEl = document.getElementById("fl-live-summary");
    const cartonBox = document.getElementById("fl-carton-box");
    const pieceBox = document.getElementById("fl-piece-box");
    const m2CrtEl = document.getElementById("fl-m2-crt");
    const surfEl = document.getElementById("fl-surface");
    const crtEl = document.getElementById("fl-cartons");
    const prixM2El = document.getElementById("fl-prix");
    const pcsEl = document.getElementById("fl-pieces");
    const prixPcEl = document.getElementById("fl-prix-pc");

    const setSaleMode = (nextMode) => {
      fl.saleMode = nextMode === "piece" ? "piece" : "carton";
      if (cartonBox) cartonBox.style.display = fl.saleMode === "carton" ? "block" : "none";
      if (pieceBox) pieceBox.style.display = fl.saleMode === "piece" ? "block" : "none";
      document.querySelectorAll("[data-fl-mode]").forEach((b) => {
        b.classList.toggle("active", b.dataset.flMode === fl.saleMode);
      });
      updateFreePreview();
    };

    const readFreeLinePayload = () => {
      const desig = buildGuidedFreeDesignation({
        dimension: fl.dimension,
        usine: fl.usine,
        modelName: fl.modelName,
        finitions: fl.finitions,
        colorName: fl.colorName,
      });
      if (fl.saleMode === "carton") {
        const m2Crt = Math.max(0.01, parseFrNumber(m2CrtEl?.value, 1.44));
        const crt = Math.max(1, Math.trunc(parseFrNumber(crtEl?.value, 1)));
        const qtyM2 = round2(crt * m2Crt);
        const prixM2 = Math.max(0, parseFrNumber(prixM2El?.value, 0));
        return {
          id: makeId("fl"),
          designation: desig,
          quantite: qtyM2,
          unite: "m²",
          cartons: crt,
          m2Carton: m2Crt,
          prixUnitaire: prixM2,
          sousTotal: round2(qtyM2 * prixM2),
          autonomous: true,
        };
      }
      const qty = Math.max(0.01, parseFrNumber(pcsEl?.value, 1));
      const prixPc = Math.max(0, parseFrNumber(prixPcEl?.value, 0));
      return {
        id: makeId("fl"),
        designation: desig,
        quantite: qty,
        unite: "pc",
        cartons: 0,
        m2Carton: 0,
        prixUnitaire: prixPc,
        sousTotal: round2(qty * prixPc),
        autonomous: true,
      };
    };

    const updateFreePreview = () => {
      const line = readFreeLinePayload();
      if (liveDesigEl) liveDesigEl.textContent = line.designation;
      if (liveSumEl) {
        liveSumEl.innerHTML =
          fl.saleMode === "carton"
            ? `<div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px">
                <div>
                  <div class="kpi-label" style="color:var(--ink-accent);font-size:12px">RÉSULTAT MÉTRAGE &amp; CARTONS (ARTICLE LIBRE)</div>
                  <div class="mono" style="font-size:32px;font-weight:900;color:var(--ink-primary);line-height:1.15;margin-top:2px">
                    ${line.cartons} crt <span style="color:#bae6fd">= ${formatM2(line.quantite)} m²</span>
                  </div>
                  <div style="font-size:13px;color:var(--ink-secondary);font-weight:700;margin-top:3px">${formatM2(line.m2Carton)} m²/crt × ${formatDa(line.prixUnitaire)}/m²</div>
                </div>
                <div style="text-align:right">
                  <div class="kpi-label" style="color:var(--emerald)">TOTAL AUTONOME</div>
                  <div class="mono" style="font-size:30px;font-weight:900;color:var(--emerald);line-height:1.15">${formatDa(line.sousTotal)}</div>
                </div>
              </div>`
            : `<div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px">
                <div>
                  <div class="kpi-label" style="color:var(--ink-accent);font-size:12px">QUANTITÉ PIÈCE (ARTICLE LIBRE)</div>
                  <div class="mono" style="font-size:32px;font-weight:900;color:var(--ink-primary);line-height:1.15;margin-top:2px">${line.quantite} ${esc(line.unite)}</div>
                  <div style="font-size:13px;color:var(--ink-secondary);font-weight:700;margin-top:3px">${formatDa(line.prixUnitaire)} / ${esc(line.unite)}</div>
                </div>
                <div style="text-align:right">
                  <div class="kpi-label" style="color:var(--emerald)">TOTAL AUTONOME</div>
                  <div class="mono" style="font-size:30px;font-weight:900;color:var(--emerald);line-height:1.15">${formatDa(line.sousTotal)}</div>
                </div>
              </div>`;
      }
    };

    document.querySelectorAll("[data-fl-dim]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const d = btn.dataset.flDim;
        fl.dimension = d;
        if (dimCustomEl) dimCustomEl.value = "";
        document.querySelectorAll("[data-fl-dim]").forEach((b) => b.classList.toggle("active", b.dataset.flDim === d));
        const low = d.toLowerCase();
        if (low.includes("plinthe") || low.includes("frise") || isLargeFormatPieceDimension(d)) {
          setSaleMode("piece");
        } else {
          if (d === "45×45" && m2CrtEl) m2CrtEl.value = "1.62";
          else if ((d === "60×60" || d === "30×60") && m2CrtEl) m2CrtEl.value = "1.44";
          setSaleMode("carton");
        }
      });
    });
    dimCustomEl?.addEventListener("input", (e) => {
      fl.dimension = e.target.value.trim();
      document.querySelectorAll("[data-fl-dim]").forEach((b) => b.classList.remove("active"));
      updateFreePreview();
    });

    document.querySelectorAll("[data-fl-usine]").forEach((btn) => {
      btn.addEventListener("click", () => {
        fl.usine = btn.dataset.flUsine;
        if (usineCustomEl) usineCustomEl.value = "";
        document.querySelectorAll("[data-fl-usine]").forEach((b) => b.classList.toggle("active", b.dataset.flUsine === fl.usine));
        updateFreePreview();
      });
    });
    usineCustomEl?.addEventListener("input", (e) => {
      fl.usine = e.target.value.trim();
      document.querySelectorAll("[data-fl-usine]").forEach((b) => b.classList.remove("active"));
      updateFreePreview();
    });

    document.querySelectorAll("[data-fl-fin]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const val = btn.dataset.flFin;
        if (fl.finitions.includes(val)) {
          fl.finitions = fl.finitions.filter((x) => x !== val);
          btn.classList.remove("active");
          btn.textContent = val;
        } else {
          fl.finitions = [...fl.finitions, val];
          btn.classList.add("active");
          btn.textContent = `✓ ${val}`;
        }
        updateFreePreview();
      });
    });

    document.querySelectorAll("[data-fl-color]").forEach((btn) => {
      btn.addEventListener("click", () => {
        fl.colorName = btn.dataset.flColor;
        document.querySelectorAll("[data-fl-color]").forEach((b) => b.classList.toggle("active", b.dataset.flColor === fl.colorName));
        updateFreePreview();
      });
    });

    modelEl?.addEventListener("input", (e) => {
      fl.modelName = e.target.value;
      updateFreePreview();
    });

    document.querySelectorAll("[data-fl-mode]").forEach((btn) => {
      btn.addEventListener("click", () => setSaleMode(btn.dataset.flMode));
    });

    surfEl?.addEventListener("input", () => {
      const s = parseFrNumber(surfEl.value, 0);
      const m2c = Math.max(0.01, parseFrNumber(m2CrtEl?.value, 1.44));
      if (s > 0 && crtEl) {
        crtEl.value = String(Math.max(1, Math.ceil(s / m2c - 1e-9)));
      }
      updateFreePreview();
    });
    m2CrtEl?.addEventListener("input", updateFreePreview);
    crtEl?.addEventListener("input", updateFreePreview);
    prixM2El?.addEventListener("input", updateFreePreview);
    pcsEl?.addEventListener("input", updateFreePreview);
    prixPcEl?.addEventListener("input", updateFreePreview);

    document.getElementById("fl-minus-crt")?.addEventListener("click", () => {
      if (!crtEl) return;
      crtEl.value = String(Math.max(1, Math.trunc(parseFrNumber(crtEl.value, 1)) - 1));
      updateFreePreview();
    });
    document.getElementById("fl-plus-crt")?.addEventListener("click", () => {
      if (!crtEl) return;
      crtEl.value = String(Math.max(1, Math.trunc(parseFrNumber(crtEl.value, 1)) + 1));
      updateFreePreview();
    });

    document.querySelectorAll("[data-mc-step]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const [targetId, dStr] = btn.dataset.mcStep.split(":");
        const inp = document.getElementById(targetId);
        if (!inp) return;
        inp.value = String(Math.max(0, round2(parseFrNumber(inp.value, 0) + (Number(dStr) || 0))));
        updateFreePreview();
      });
    });

    document.querySelectorAll("[data-preset-idx]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const pr = DIVERS_PRESETS[parseInt(btn.dataset.presetIdx, 10)];
        if (!pr) return;
        fl.dimension = "";
        fl.usine = "";
        fl.finitions = [];
        fl.colorName = "";
        fl.modelName = pr.designation;
        if (modelEl) modelEl.value = pr.designation;
        if (dimCustomEl) dimCustomEl.value = "";
        if (usineCustomEl) usineCustomEl.value = "";
        document.querySelectorAll("[data-fl-dim],[data-fl-usine],[data-fl-fin],[data-fl-color]").forEach((b) => b.classList.remove("active"));
        if (pcsEl) pcsEl.value = "1";
        if (prixPcEl) prixPcEl.value = String(pr.prix);
        setSaleMode("piece");
      });
    });

    updateFreePreview();

    document.getElementById("fl-confirm-btn")?.addEventListener("click", () => {
      const line = readFreeLinePayload();
      addFreeLineItem(line);
      close();
    });
    document.getElementById("fl-direct-issue-btn")?.addEventListener("click", async () => {
      const line = readFreeLinePayload();
      await submitSaleCheckout({
        clientId: null,
        clientNom: "Client Comptoir",
        clientTel: "",
        clientAdresse: "",
        remise: 0,
        modePaiement: "Espèces",
        montantPaye: line.sousTotal,
        notes: "Article Libre Autonome (Hors Stock & Hors Caisse)",
        magasin: state.activeSaleSite || "Depot",
        overrideCart: [],
        overrideFreeLines: [line],
      });
    });
  } else if (m.type === "checkout") {
    const brut = round2(
      state.cart.reduce((s, a) => s + (Number(a.sousTotal) || 0), 0) +
        state.freeLines.reduce((s, l) => s + (Number(l.sousTotal) || 0), 0)
    );
    const clientIdEl = document.getElementById("co-client-id");
    const linkBadgeEl = document.getElementById("co-client-link-badge");
    const nomEl = document.getElementById("co-client-nom");
    const suggEl = document.getElementById("co-client-suggestions");
    const telEl = document.getElementById("co-client-tel");
    const remiseEl = document.getElementById("co-remise");
    const modeEl = document.getElementById("co-mode");
    const payeEl = document.getElementById("co-paye");
    const netEl = document.getElementById("co-net-display");
    const soldePreviewEl = document.getElementById("co-solde-preview");

    const setLinkedClient = (c, customLabel = null) => {
      if (clientIdEl) clientIdEl.value = c ? c.id : "";
      document.querySelectorAll("[data-co-quick-client]").forEach((b) => {
        b.classList.toggle("active", b.dataset.coQuickClient === (c ? c.id : ""));
      });
      if (linkBadgeEl) {
        if (c) {
          linkBadgeEl.innerHTML = `✓ Client lié : <strong>${esc(c.nom)}</strong> (Solde: ${formatDa(c.dette)})`;
          linkBadgeEl.style.color = "#6ee7b7";
        } else if (customLabel) {
          linkBadgeEl.textContent = customLabel;
          linkBadgeEl.style.color = "#fde68a";
        } else {
          linkBadgeEl.textContent = "💡 Tapez un nom ci-dessous : les clients existants apparaissent automatiquement";
          linkBadgeEl.style.color = "#ffccf2";
        }
      }
      updateSoldePreview();
    };

    const updateSoldePreview = () => {
      const rem = Math.min(brut, Math.max(0, parseFrNumber(remiseEl?.value, 0)));
      const net = round2(brut - rem);
      const paye = Math.min(net, Math.max(0, parseFrNumber(payeEl?.value, 0)));
      const reste = round2(Math.max(0, net - paye));
      const c = state.customers.find((x) => x.id === clientIdEl?.value) || null;
      const oldSolde = c ? Number(c.dette) || 0 : 0;
      const nextSolde = round2(oldSolde + reste);
      if (!soldePreviewEl) return;
      if (reste > 0.01 || modeEl?.value === "À Terme" || modeEl?.value === "Partiel") {
        soldePreviewEl.innerHTML = `
          <div style="background:rgba(225,29,72,0.08);border:1.5px solid rgba(225,29,72,0.45);border-radius:10px;padding:10px 12px;font-size:13px">
            <div style="font-weight:900;color:#fda4af">📋 CALCUL SOLDE CLIENT (À TERME)</div>
            <div class="mono" style="margin-top:4px;color:var(--ink-primary)">
              Ancien Solde : <strong>${formatDa(oldSolde)}</strong> + Reste Facture : <strong style="color:#fb7185">${formatDa(reste)}</strong> = Nouveau Solde : <strong style="color:#fda4af;font-size:15px">${formatDa(nextSolde)}</strong>
            </div>
            ${!c ? `<div style="font-size:11.5px;color:var(--ink-muted);margin-top:3px">💡 Si vous saisissez un nom de client ci-dessus, sa fiche &amp; son solde seront créés automatiquement dans Clients.</div>` : ""}
          </div>`;
      } else {
        soldePreviewEl.innerHTML = "";
      }
    };

    const renderClientSuggestions = () => {
      if (!suggEl || !nomEl) return;
      const raw = nomEl.value.trim();
      const q = normalizeTextFr(raw);
      if (!q || q === "client comptoir") {
        suggEl.style.display = "none";
        suggEl.innerHTML = "";
        return;
      }
      const matches = state.customers
        .filter((c) => normalizeTextFr(`${c.nom} ${c.tel}`).includes(q))
        .sort((a, b) => (b.isFavorite ? 1 : 0) - (a.isFavorite ? 1 : 0) || String(a.nom || "").localeCompare(String(b.nom || ""), "fr"))
        .slice(0, 8);

      const itemsHtml = [
        ...matches.map(
          (c) => `
          <button type="button" data-co-pick-existing="${esc(c.id)}" style="width:100%;text-align:left;padding:9px 12px;background:transparent;border:none;border-bottom:1px solid rgba(151,125,255,0.22);color:var(--ink-primary);cursor:pointer;display:flex;justify-content:space-between;align-items:center;gap:8px">
            <span><strong>${c.isFavorite ? "⭐ " : ""}${esc(c.nom)}</strong> <span style="font-size:11px;color:var(--ink-muted)">${esc(c.tel || "")}</span></span>
            <span class="mono" style="font-size:11px;font-weight:800;color:${Number(c.dette) > 0.01 ? "#fda4af" : "#6ee7b7"}">${Number(c.dette) > 0.01 ? formatDa(c.dette) : "0 DA"}</span>
          </button>`
        ),
        `<button type="button" id="co-pick-new-same-name" style="width:100%;text-align:left;padding:9px 12px;background:var(--bg-elevated);border:none;color:var(--ink-accent);font-weight:800;cursor:pointer;font-size:12px">
          ➕ Autre client « ${esc(raw)} » (nouveau, même nom)
        </button>`,
      ].join("");

      suggEl.innerHTML = itemsHtml;
      suggEl.style.display = "block";

      suggEl.querySelectorAll("[data-co-pick-existing]").forEach((btn) => {
        btn.addEventListener("mousedown", (e) => {
          e.preventDefault();
          const c = state.customers.find((x) => x.id === btn.dataset.coPickExisting);
          if (c) {
            nomEl.value = c.nom;
            if (telEl) telEl.value = c.tel || "";
            setLinkedClient(c);
          }
          suggEl.style.display = "none";
        });
      });
      document.getElementById("co-pick-new-same-name")?.addEventListener("mousedown", (e) => {
        e.preventDefault();
        setLinkedClient(null, `🆕 Nouveau client indépendant : « ${raw} » (ne fusionne pas avec un existant)`);
        suggEl.style.display = "none";
      });
    };

    document.querySelectorAll("[data-co-quick-client]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const cid = btn.dataset.coQuickClient;
        if (!cid) {
          if (nomEl) nomEl.value = "Client Comptoir";
          if (telEl) telEl.value = "";
          setLinkedClient(null);
        } else {
          const c = state.customers.find((x) => x.id === cid);
          if (c) {
            if (nomEl) nomEl.value = c.nom;
            if (telEl) telEl.value = c.tel || "";
            setLinkedClient(c);
          }
        }
        if (suggEl) suggEl.style.display = "none";
      });
    });

    nomEl?.addEventListener("input", () => {
      const linked = state.customers.find((x) => x.id === clientIdEl?.value);
      if (linked && normalizeTextFr(linked.nom) !== normalizeTextFr(nomEl.value)) {
        setLinkedClient(null);
      }
      renderClientSuggestions();
    });
    nomEl?.addEventListener("focus", () => {
      if (nomEl.value.trim().toLowerCase() === "client comptoir") {
        nomEl.select();
      } else {
        renderClientSuggestions();
      }
    });
    nomEl?.addEventListener("blur", () => {
      setTimeout(() => {
        if (suggEl) suggEl.style.display = "none";
      }, 160);
    });

    const refreshNet = () => {
      const rem = Math.min(brut, Math.max(0, parseFrNumber(remiseEl.value, 0)));
      const net = round2(brut - rem);
      if (netEl) netEl.textContent = formatDa(net);
      if (modeEl.value === "Espèces") payeEl.value = String(net);
      if (modeEl.value === "À Terme" || modeEl.value === "Crédit") payeEl.value = "0";
      updateSoldePreview();
    };
    remiseEl?.addEventListener("input", refreshNet);
    modeEl?.addEventListener("change", refreshNet);
    payeEl?.addEventListener("input", updateSoldePreview);
    updateSoldePreview();

    document.getElementById("co-submit-btn")?.addEventListener("click", async () => {
      const c = state.customers.find((x) => x.id === clientIdEl?.value) || null;
      const nom = (nomEl.value || "").trim();
      const modeVal = modeEl.value;
      const isCreditSelected = modeVal === "À Terme" || modeVal === "Crédit";
      const payeVal = isCreditSelected ? 0 : parseFrNumber(payeEl.value, 0);
      const remVal = parseFrNumber(remiseEl.value, 0);
      const isComptoir = isClientComptoir(nom, clientIdEl?.value);
      const chosenSite = document.getElementById("co-site-select")?.value || state.activeSaleSite || "Depot";
      state.activeSaleSite = chosenSite;
      await submitSaleCheckout({
        clientId: isComptoir ? null : clientIdEl?.value || null,
        clientNom: isComptoir ? "Client Comptoir" : nom || "Client Comptoir",
        clientTel: telEl.value,
        clientAdresse: isComptoir ? "" : c?.adresse || "",
        remise: remVal,
        modePaiement: modeVal,
        montantPaye: payeVal,
        notes: document.getElementById("co-notes")?.value || "",
        magasin: chosenSite,
      });
      if (state.cart.length === 0 && state.freeLines.length === 0) {
        state.selectedCartClientId = null;
      }
    });
  } else if (m.type === "invoice_preview") {
    const inv = state.invoices.find((i) => i.id === m.invoiceId) || m.snapshot;
    const activePrintMode = m.printMode || (inv.hidePrices ? "bon_depot" : "complet");
    const savedTpl = getActiveInvoiceTemplate();
    const activeOrient = m.orientation || savedTpl.orientation || "portrait";

    document.getElementById("inv-edit-tpl-btn")?.addEventListener("click", () => {
      state.modal = null;
      state.activeTab = "settings";
      state.invoiceStudioDraft = getActiveInvoiceTemplate();
      render();
    });

    document.getElementById("inv-preprint-note-input")?.addEventListener("input", (e) => {
      m.prePrintNote = e.target.value;
      const wrap = document.getElementById("inv-preview-sheet-wrap");
      if (wrap) {
        const effTpl = normalizeInvoiceTemplate({
          ...getActiveInvoiceTemplate(),
          orientation: m.orientation || activeOrient,
        });
        wrap.innerHTML = renderCustomInvoiceSheetHtml({
          invoice: inv,
          storeInfo: state.storeInfo,
          template: effTpl,
          printMode: m.printMode || activePrintMode,
          prePrintNote: m.prePrintNote || "",
          interactive: false,
          helpers: getInvoiceRenderHelpers(),
        });
      }
    });

    document.querySelectorAll("[data-inv-print-mode]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const nextMode = btn.dataset.invPrintMode;
        m.printMode = nextMode;
        const hideP = nextMode === "bon_depot";
        state.invoices = state.invoices.map((i) => (i.id === inv.id ? { ...i, hidePrices: hideP, printMode: nextMode } : i));
        if (m.snapshot) {
          m.snapshot.hidePrices = hideP;
          m.snapshot.printMode = nextMode;
        }
        renderModal();
      });
    });
    document.querySelectorAll("[data-inv-orient]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const nextOrient = btn.dataset.invOrient === "landscape" ? "landscape" : "portrait";
        m.orientation = nextOrient;
        state.invoiceOrientation = nextOrient;
        document.body.classList.toggle("print-landscape", nextOrient === "landscape");
        renderModal();
      });
    });
    document.getElementById("inv-print-btn")?.addEventListener("click", async () => {
      const curOrient = m.orientation || activeOrient;
      const curMode = m.printMode || activePrintMode;
      const curNote = m.prePrintNote || "";
      const tpl = getActiveInvoiceTemplate();
      const htmlDoc = buildPrintableInvoiceHtml(inv, false, {
        template: tpl,
        orientation: curOrient,
        printMode: curMode,
        prePrintNote: curNote,
      });
      if (isDesktopApp && typeof desktopApi?.printHtml === "function") {
        await desktopApi.printHtml(htmlDoc, { landscape: curOrient === "landscape", pageSize: tpl.paperSize });
      } else {
        const win = window.open("", "_blank");
        if (win) {
          win.document.open();
          win.document.write(buildPrintableInvoiceHtml(inv, true, { template: tpl, orientation: curOrient, printMode: curMode, prePrintNote: curNote }));
          win.document.close();
        } else {
          window.print();
        }
      }
    });
    document.getElementById("inv-pdf-btn")?.addEventListener("click", async () => {
      const curOrient = m.orientation || activeOrient;
      const curMode = m.printMode || activePrintMode;
      const curNote = m.prePrintNote || "";
      await openSingleInvoicePdf(inv, { orientation: curOrient, printMode: curMode, prePrintNote: curNote });
    });
    document.getElementById("inv-png-btn")?.addEventListener("click", () => {
      sendInvoicePhotoToBureauWhatsApp(inv, null, { downloadOnly: true, printMode: activePrintMode });
    });
    document.getElementById("inv-wa-btn")?.addEventListener("click", () => {
      sendInvoicePhotoToBureauWhatsApp(inv, "213676754124", { printMode: activePrintMode });
    });
    document.getElementById("inv-cancel-btn")?.addEventListener("click", () => {
      cancelInvoice(inv);
    });
    document.getElementById("inv-delete-btn")?.addEventListener("click", () => {
      deleteInvoice(inv);
    });
  } else if (m.type === "product_edit") {
    const isNew = !m.product;
    const usineEl = document.getElementById("pe-usine");
    const usineWrap = document.getElementById("pe-usine-wrap");
    const dimEl = document.getElementById("pe-dim");
    const dimChipsWrap = document.getElementById("pe-dim-chips-wrap");
    const ncm45Quick = document.getElementById("pe-ncm45-quick");
    const catEl = document.getElementById("pe-cat");
    const unitEl = document.getElementById("pe-unit");
    const m2El = document.getElementById("pe-m2");
    const pcsEl = document.getElementById("pe-pcs");
    const prixEl = document.getElementById("pe-prix");
    const ddsBanner = document.getElementById("pe-dds-banner");
    const motifBox = document.getElementById("pe-motif-auto-box");
    const accBanner = document.getElementById("pe-acc-banner");
    const finWrap = document.getElementById("pe-fin-wrap");
    const pieceDimBanner = document.getElementById("pe-piece-dim-banner");
    const duoValEl = document.getElementById("pe-duotone");
    const duoFields = document.getElementById("pe-duotone-fields");
    const toneSingleBtn = document.getElementById("pe-tone-single-btn");
    const toneDuoBtn = document.getElementById("pe-tone-duo-btn");

    const tone1Select = document.getElementById("pe-tone1");
    const tone2Select = document.getElementById("pe-tone2");
    const colorNameSelect = document.getElementById("pe-colorname");
    const customColorInput = document.getElementById("pe-custom-color");
    const nameInputEl = document.getElementById("pe-name");
    let tonesManuallyEdited = Boolean(m.product?.hasDuoTone && (m.product?.tone1Name || m.product?.tone2Name));

    const ensureSelectValue = (sel, val) => {
      if (!sel || !val) return;
      let opt = Array.from(sel.options).find((o) => normalizeTextFr(o.value) === normalizeTextFr(val));
      if (!opt) {
        opt = document.createElement("option");
        opt.value = val;
        opt.textContent = val;
        sel.insertBefore(opt, sel.firstChild);
      }
      sel.value = opt.value;
    };

    const syncDynamicDuoTones = (force = false) => {
      if (tonesManuallyEdited && !force) return;
      const curColor = (customColorInput?.value || "").trim() || colorNameSelect?.value || "";
      const curName = (nameInputEl?.value || "").trim();
      const duo = resolveDuoToneDefaultsForColor(curColor, curName, m.product?.color || "");
      ensureSelectValue(tone1Select, duo.tone1Name);
      ensureSelectValue(tone2Select, duo.tone2Name);
    };

    tone1Select?.addEventListener("change", () => {
      tonesManuallyEdited = true;
    });
    tone2Select?.addEventListener("change", () => {
      tonesManuallyEdited = true;
    });
    colorNameSelect?.addEventListener("change", () => syncDynamicDuoTones(false));
    customColorInput?.addEventListener("input", () => syncDynamicDuoTones(false));
    nameInputEl?.addEventListener("input", () => syncDynamicDuoTones(false));

    const setDuoToneMode = (isDuo) => {
      if (duoValEl) duoValEl.value = isDuo ? "1" : "0";
      if (duoFields) duoFields.style.display = isDuo ? "grid" : "none";
      if (isDuo) syncDynamicDuoTones(false);
      if (toneSingleBtn) {
        toneSingleBtn.style.borderColor = !isDuo ? "#34d399" : "rgba(151,125,255,0.45)";
        toneSingleBtn.style.background = !isDuo ? "rgba(16,185,129,0.28)" : "#141c63";
        toneSingleBtn.style.color = !isDuo ? "#ffffff" : "#cbc5fa";
      }
      if (toneDuoBtn) {
        toneDuoBtn.style.borderColor = isDuo ? "#ffccf2" : "rgba(151,125,255,0.45)";
        toneDuoBtn.style.background = isDuo ? "linear-gradient(135deg,#0033ff,#977dff)" : "#141c63";
        toneDuoBtn.style.color = isDuo ? "#ffffff" : "#cbc5fa";
      }
    };
    toneSingleBtn?.addEventListener("click", () => setDuoToneMode(false));
    toneDuoBtn?.addEventListener("click", () => setDuoToneMode(true));

    const isAccessoryCat = (catVal) => ["plinthe", "frise", "courdon"].includes(String(catVal || "").toLowerCase());
    const isPieceCat = (catVal, dimVal) => {
      if (isPlintheCartonDimension(dimVal)) return false;
      return (
        isAccessoryCat(catVal) ||
        String(catVal || "").toLowerCase() === "motif" ||
        isLargeFormatPieceDimension(dimVal)
      );
    };

    const renderDimChipsForCurrentFactory = () => {
      if (!dimChipsWrap) return;
      const c = catEl?.value || "faience";
      const u = usineEl?.value || "";
      let list;
      if (c === "plinthe") list = PLINTHE_DIMENSIONS;
      else if (c === "frise") list = FRISE_DIMENSIONS;
      else {
        const facDims = dimensionsForFactoryToken(u);
        list = facDims.length > 0 ? facDims : ["60/60", "45/45", "30/60", "25/60", "30/65", "45/90", "120/60", "80/80", "90/90", "33/33", "30/30", "34/34"];
      }
      const curNorm = normalizeDimensionKey(dimEl?.value || "");
      dimChipsWrap.innerHTML = list
        .map((d) => {
          const isOn = normalizeDimensionKey(d) === curNorm;
          return `<button type="button" class="filter-chip ${isOn ? "active" : ""}" style="font-size:11.5px;padding:3px 9px" data-pe-dim="${esc(d)}">${esc(d)}</button>`;
        })
        .join("");
      dimChipsWrap.querySelectorAll("[data-pe-dim]").forEach((btn) => {
        btn.addEventListener("click", () => {
          if (dimEl) dimEl.value = btn.dataset.peDim;
          refreshDimHint();
        });
      });
    };

    document.querySelectorAll("[data-pe-usine]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (usineEl) usineEl.value = btn.dataset.peUsine;
        document.querySelectorAll("[data-pe-usine]").forEach((b) => {
          b.classList.toggle("active", b === btn);
        });
        const facDims = dimensionsForFactoryToken(btn.dataset.peUsine);
        if (isNew && facDims.length > 0 && dimEl && !facDims.some((d) => normalizeDimensionKey(d) === normalizeDimensionKey(dimEl.value))) {
          dimEl.value = facDims[0];
        }
        refreshDimHint();
      });
    });

    document.querySelectorAll("[data-pe-ncm-m2]").forEach((btn) => {
      btn.addEventListener("click", () => {
        if (m2El) m2El.value = btn.dataset.peNcmM2;
      });
    });

    const refreshCategoryUi = () => {
      const c = catEl?.value || "faience";
      const acc = isAccessoryCat(c);
      const rawDim = dimEl?.value || "";
      const normD = normalizeDimensionKey(rawDim).replace(/×/g, "/");
      const isPlCrt = isPlintheCartonDimension(rawDim);
      const allowedPlinthes = resolveAllowedPlintheDimsForDimension(rawDim);
      if (ddsBanner && isNew) {
        const showPlinthe = !acc && allowedPlinthes.length > 0;
        ddsBanner.style.display = showPlinthe ? "flex" : "none";
        const plSel = document.getElementById("pe-auto-plinthe-dim");
        if (showPlinthe && plSel) {
          const curVal = plSel.value;
          plSel.innerHTML = allowedPlinthes.map((d) => `<option value="${d}">${d}</option>`).join("");
          plSel.value = allowedPlinthes.includes(curVal) ? curVal : allowedPlinthes[0];
        }
        const plLbl = document.getElementById("pe-auto-plinthe-label");
        if (showPlinthe && plLbl) {
          plLbl.innerHTML =
            normD === "60/60"
              ? `✨ Créer la <strong>PLINTHE dédiée 8/60</strong> (pièce pc, sans usine/finition)`
              : `✨ Créer la <strong>PLINTHE dédiée 8/45 ou 9/45</strong> (carton 20 pc • 800 DA)`;
        }
      }
      if (motifBox && isNew) {
        const showMotif = !acc && c !== "sol" && isMotifEligibleDimension(rawDim);
        motifBox.style.display = showMotif ? "flex" : "none";
        if (!showMotif) {
          document.querySelectorAll(".pe-auto-motif-cb").forEach((cb) => {
            cb.checked = false;
          });
        }
      }
      if (accBanner) accBanner.style.display = acc ? "flex" : "none";
      if (usineWrap) usineWrap.style.display = acc ? "none" : "block";
      if (finWrap) finWrap.style.display = acc ? "none" : "block";
      if (acc && usineEl) usineEl.value = "";
      const pieceForced = isPieceCat(c, rawDim);
      if (pieceDimBanner) pieceDimBanner.style.display = pieceForced ? "flex" : "none";
      if (isPlCrt && unitEl) {
        unitEl.value = "carton";
      } else if (pieceForced && unitEl) {
        unitEl.value = "piece";
      }
      if (ncm45Quick) {
        const isNcm45 = normalizeTextFr(usineEl?.value || "").includes("ncm") && normD === "45/45";
        ncm45Quick.style.display = isNcm45 ? "flex" : "none";
      }
      renderDimChipsForCurrentFactory();
    };

    const refreshDimHint = () => {
      const dimVal = dimEl?.value || "";
      const usineVal = usineEl?.value || "";
      const normD = normalizeDimensionKey(dimVal).replace(/×/g, "/");
      const isLarge = isLargeFormatPieceDimension(dimVal);
      const isPlCrt = isPlintheCartonDimension(dimVal);
      refreshCategoryUi();
      if (isNew && m2El) {
        if (isPlCrt) {
          m2El.value = "1";
          if (pcsEl) pcsEl.value = "20";
          if (prixEl && (!parseFrNumber(prixEl.value, 0) || parseFrNumber(prixEl.value, 0) === 1200)) {
            prixEl.value = "800";
          }
        } else {
          const autoM2 = resolveFactoryDimM2(usineVal, dimVal);
          if (autoM2 > 0) m2El.value = String(autoM2);
          if (normD === "45/90" && pcsEl) pcsEl.value = "3";
        }
      }
      if (isLarge && unitEl) {
        unitEl.value = "piece";
        if (isNew && pcsEl) {
          pcsEl.value = "2";
        }
      }
    };

    catEl?.addEventListener("change", () => {
      refreshCategoryUi();
      if (isNew && unitEl) {
        const c = catEl.value;
        if (isPieceCat(c, dimEl?.value || "") || c === "divers") {
          unitEl.value = "piece";
        } else {
          unitEl.value = "carton";
        }
        if (c === "sol" && dimEl && dimEl.value === "30×60") {
          dimEl.value = "60/60";
          if (pcsEl) pcsEl.value = "4";
        } else if (c === "faience" && dimEl && dimEl.value === "60×60") {
          dimEl.value = "30/60";
          if (pcsEl) pcsEl.value = "8";
        } else if (c === "plinthe" && dimEl) {
          dimEl.value = "8/60";
        } else if (c === "frise" && dimEl) {
          dimEl.value = "10/60";
        }
        refreshDimHint();
      }
    });
    dimEl?.addEventListener("input", refreshDimHint);
    usineEl?.addEventListener("input", () => {
      const curU = normalizeTextFr(usineEl.value);
      document.querySelectorAll("[data-pe-usine]").forEach((b) => {
        b.classList.toggle("active", normalizeTextFr(b.dataset.peUsine) === curU);
      });
      refreshDimHint();
    });
    refreshCategoryUi();

    // Photo file upload & automatic canvas compression (max 420px JPEG)
    const photoInput = document.getElementById("pe-photo-file");
    const photoClearBtn = document.getElementById("pe-photo-clear-btn");
    const updatePhotoPreview = (dataUrl) => {
      m.draftImage = isSafeImageDataUrl(dataUrl) ? dataUrl : "";
      const wrap = document.getElementById("pe-photo-preview-wrap");
      if (wrap) {
        wrap.innerHTML = m.draftImage
          ? `<img id="pe-photo-preview" class="photo-preview-thumb" src="${esc(m.draftImage)}" alt="Photo article" />`
          : `<div id="pe-photo-preview" class="photo-preview-thumb" style="display:grid;place-items:center;font-size:26px;color:var(--ink-muted)">📷</div>`;
      }
      if (photoClearBtn) photoClearBtn.style.display = m.draftImage ? "" : "none";
    };
    photoInput?.addEventListener("change", (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          const maxSide = 420;
          const scale = Math.min(1, maxSide / Math.max(img.width || 1, img.height || 1));
          const w = Math.max(1, Math.round((img.width || 1) * scale));
          const h = Math.max(1, Math.round((img.height || 1) * scale));
          const canvas = document.createElement("canvas");
          canvas.width = w;
          canvas.height = h;
          const ctx = canvas.getContext("2d");
          ctx.drawImage(img, 0, 0, w, h);
          const compressed = canvas.toDataURL("image/jpeg", 0.78);
          updatePhotoPreview(compressed);
        };
        img.src = String(reader.result || "");
      };
      reader.readAsDataURL(file);
    });
    photoClearBtn?.addEventListener("click", () => {
      if (photoInput) photoInput.value = "";
      updatePhotoPreview("");
    });

    const bindFinChip = (btn) => {
      btn.addEventListener("click", () => {
        const fl = btn.dataset.peFin;
        if (!fl) return;
        const list = Array.isArray(m.selectedFinitions) ? [...m.selectedFinitions] : [];
        if (list.includes(fl)) {
          m.selectedFinitions = list.filter((x) => x !== fl);
          btn.classList.remove("selected");
          btn.textContent = fl;
        } else {
          m.selectedFinitions = [...list, fl];
          btn.classList.add("selected");
          btn.textContent = `✓ ${fl}`;
        }
      });
    };
    document.querySelectorAll("[data-pe-fin]").forEach(bindFinChip);

    const addCustomFin = () => {
      const inp = document.getElementById("pe-custom-fin-input");
      const raw = (inp?.value || "").trim();
      if (!raw) return;
      const norm = normalizeFinitionLabel(raw) || raw;
      if (!m.selectedFinitions.includes(norm)) {
        m.selectedFinitions = [...m.selectedFinitions, norm];
      }
      const container = document.getElementById("pe-fin-chips");
      if (container) {
        const existingBtn = Array.from(container.querySelectorAll("[data-pe-fin]")).find(
          (b) => normalizeTextFr(b.dataset.peFin) === normalizeTextFr(norm)
        );
        if (existingBtn) {
          existingBtn.classList.add("selected");
          existingBtn.textContent = `✓ ${existingBtn.dataset.peFin}`;
        } else {
          const btn = document.createElement("button");
          btn.type = "button";
          btn.className = "fin-toggle-chip selected";
          btn.dataset.peFin = norm;
          btn.textContent = `✓ ${norm}`;
          bindFinChip(btn);
          container.appendChild(btn);
        }
      }
      if (inp) inp.value = "";
    };
    document.getElementById("pe-add-fin-btn")?.addEventListener("click", addCustomFin);
    document.getElementById("pe-custom-fin-input")?.addEventListener("keydown", (e) => {
      if (e.key === "Enter") {
        e.preventDefault();
        addCustomFin();
      }
    });

    document.getElementById("pe-save-btn")?.addEventListener("click", async () => {
      const base = m.product || {
        id: makeId("p"),
        color: "#94a3b8",
        image: "",
        description: "",
        stock: 0,
      };
      const customColor = (document.getElementById("pe-custom-color")?.value || "").trim();
      const colorName = customColor || document.getElementById("pe-colorname")?.value || "Blanc";
      const posColorObj = POS_COLOR_OPTIONS.find((c) => normalizeTextFr(c.label) === normalizeTextFr(colorName));
      const spec = resolveDesktopTileColorSpec({ name: "", colorName });
      const dimVal = document.getElementById("pe-dim").value.trim();
      const catVal = document.getElementById("pe-cat")?.value || "faience";
      const acc = isAccessoryCat(catVal);
      const chosenFins = acc
        ? []
        : Array.isArray(m.selectedFinitions) && m.selectedFinitions.length > 0
        ? m.selectedFinitions
        : ["Brillant"];
      const unitVal = isPieceCat(catVal, dimVal) ? "piece" : document.getElementById("pe-unit")?.value || "carton";
      const m2Val = Math.max(0.01, round2(parseFrNumber(document.getElementById("pe-m2").value, 1)));
      const pcsVal = Math.max(1, Math.trunc(parseFrNumber(document.getElementById("pe-pcs").value, 1)));
      const palVal = Math.max(0, Math.trunc(parseFrNumber(document.getElementById("pe-palette")?.value, 0)));
      const hasDuoTone = document.getElementById("pe-duotone")?.value === "1";
      const tone1Name = hasDuoTone ? document.getElementById("pe-tone1")?.value || "" : "";
      const tone2Name = hasDuoTone ? document.getElementById("pe-tone2")?.value || "" : "";
      const tone1Hex = POS_COLOR_OPTIONS.find((c) => c.label === tone1Name)?.hex || "";
      const tone2Hex = POS_COLOR_OPTIONS.find((c) => c.label === tone2Name)?.hex || "";
      const stamp = nowIso();
      const rawNameInput = document.getElementById("pe-name").value.trim();
      const usineValClean = acc ? "" : document.getElementById("pe-usine").value.trim();
      const duoResolved = hasDuoTone
        ? resolveDuoToneDefaultsForColor(colorName, rawNameInput, posColorObj?.hex || spec?.railColor || "")
        : null;
      const finalTone1Name = hasDuoTone ? (tone1Name || duoResolved?.tone1Name || "") : "";
      const finalTone2Name = hasDuoTone ? (tone2Name || duoResolved?.tone2Name || "") : "";
      const finalTone1Hex = hasDuoTone ? (tone1Hex || duoResolved?.tone1Hex || "") : "";
      const finalTone2Hex = hasDuoTone ? (tone2Hex || duoResolved?.tone2Hex || "") : "";
      const draftProd = {
        ...base,
        name: rawNameInput,
        usine: usineValClean,
        dimension: dimVal,
        finitions: chosenFins,
        finition: acc ? "" : chosenFins.join(", "),
        colorName,
        color: posColorObj?.hex || spec?.railColor || base.color || "#94a3b8",
        categorie: catVal,
        pricingUnit: unitVal,
        m2Carton: m2Val,
        m2_carton: m2Val,
        pcs: pcsVal,
        unitsPerPalette: palVal,
        hasDuoTone,
        tone1Name: finalTone1Name,
        tone1Hex: finalTone1Hex,
        tone2Name: finalTone2Name,
        tone2Hex: finalTone2Hex,
        prix: Math.max(0, parseFrNumber(document.getElementById("pe-prix").value, 0)),
        prixPiece: Math.max(0, parseFrNumber(document.getElementById("pe-prix-pc")?.value, 0)),
        prixAchat: Math.max(0, parseFrNumber(document.getElementById("pe-achat").value, 0)),
        stock: Math.max(0, Math.trunc(parseFrNumber(document.getElementById("pe-stock")?.value, 0))),
        choix: document.getElementById("pe-choix").value.trim() || "1er Choix",
        image: m.draftImage !== undefined ? m.draftImage : base.image || "",
        updatedAt: stamp,
        stockUpdatedAt: stamp,
      };
      if (!rawNameInput) return showToast("Le nom de l'article est obligatoire.");
      const formattedName = formatProductDesignationStrict(draftProd) || rawNameInput;
      const prod = normalizeProductRecord({ ...draftProd, name: formattedName });

      const allowedPl = resolveAllowedPlintheDimsForDimension(dimVal);
      const wantAutoPlinthe = isNew && !acc && allowedPl.length > 0 && Boolean(document.getElementById("pe-auto-plinthe")?.checked);
      const explicitPlintheDim = document.getElementById("pe-auto-plinthe-dim")?.value || allowedPl[0] || "";
      const autoPlinthe = wantAutoPlinthe ? buildAssociatedDdsPlinthe(prod, explicitPlintheDim) : null;
      const checkedMotifKinds =
        isNew && !acc && catVal !== "sol" && isMotifEligibleDimension(dimVal)
          ? Array.from(document.querySelectorAll(".pe-auto-motif-cb:checked")).map((cb) => cb.value)
          : [];
      const autoMotifs = buildMotifProducts(prod, checkedMotifKinds);
      const extras = [...(autoPlinthe ? [autoPlinthe] : []), ...autoMotifs];

      if (state.mode === "local_preview") {
        const idx = state.products.findIndex((x) => x.id === prod.id);
        if (idx >= 0) {
          const prevStock = Math.trunc(Number(state.products[idx]?.stock) || 0);
          state.products[idx] = prod;
          if (prod.stock !== prevStock) {
            lanSyncClient.recordStockAdjustment(prod.id, "set", prod.stock);
          }
        } else {
          for (const ex of extras) {
            const exNorm = normalizeProductRecord({ ...ex, updatedAt: stamp, stockUpdatedAt: stamp });
            state.products.unshift(exNorm);
            lanSyncClient.markProductDirty(exNorm.id);
          }
          state.products.unshift(prod);
        }
        lanSyncClient.markProductDirty(prod.id);
        scheduleDesktopSave(true);
        showToast(
          extras.length > 0
            ? `Article + ${extras.length} élément(s) associé(s) créés !`
            : `Article enregistré (${formatM2(prod.m2Carton)} m²/crt) !`
        );
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(async () => {
        await syncClient.upsertProduct(prod);
        for (const ex of extras) await syncClient.upsertProduct(ex);
      }, extras.length > 0 ? `Article + ${extras.length} associé(s) créés !` : "Article enregistré");
      if (ok) close();
    });
  } else if (m.type === "eco_inventory") {
    document.getElementById("eco-inv-usine")?.addEventListener("change", (e) => {
      m.usine = e.target.value;
      renderModal();
    });
    document.getElementById("eco-inv-print-btn")?.addEventListener("click", async () => {
      if (isDesktopApp) {
        await desktopApi.printPage({ landscape: false });
      } else {
        window.print();
      }
    });
    document.getElementById("eco-inv-pdf-btn")?.addEventListener("click", async () => {
      if (!isDesktopApp) return;
      const slug = (m.usine || "Toutes").replace(/[^a-zA-Z0-9_-]+/g, "_");
      const res = await desktopApi.savePdf(`Casaceram_Inventaire_Econo_${slug}_${new Date().toISOString().slice(0, 10)}.pdf`, { landscape: false });
      if (res?.ok) showToast("Fiche Inventaire Écono PDF enregistrée !");
    });
  } else if (m.type === "daily_archive") {
    document.getElementById("archive-date-input")?.addEventListener("change", (e) => {
      m.date = e.target.value || new Date().toISOString().slice(0, 10);
      renderModal();
    });
    document.getElementById("archive-load-phone-btn")?.addEventListener("click", async () => {
      m.phoneArchivesLoading = true;
      m.phoneArchivesError = "";
      renderModal();
      const res = await lanSyncClient.fetchPhoneArchives();
      m.phoneArchivesLoading = false;
      if (res.ok) {
        m.phoneArchives = res.files;
      } else {
        m.phoneArchives = [];
        m.phoneArchivesError = res.error || "Téléphone non connecté en Hotspot/LAN.";
      }
      renderModal();
    });
    document.getElementById("archive-print-btn")?.addEventListener("click", async () => {
      if (isDesktopApp) {
        await desktopApi.printPage({ landscape: false });
      } else {
        window.print();
      }
    });
    document.getElementById("archive-pdf-btn")?.addEventListener("click", async () => {
      const d = m.date || new Date().toISOString().slice(0, 10);
      if (isDesktopApp) {
        const res = await desktopApi.savePdf(`Casaceram_Sauvegarde_${d}.pdf`, { landscape: false });
        if (res?.ok) showToast(`Sauvegarde PDF du ${d} enregistrée !`);
      } else {
        openAllDailyInvoicesPdf(d);
      }
    });
  } else if (m.type === "customer_edit") {
    document.getElementById("ce-save-btn")?.addEventListener("click", async () => {
      const base = m.customer || { id: makeId("c"), totalAchats: 0 };
      const cust = {
        ...base,
        nom: document.getElementById("ce-nom").value.trim(),
        tel: document.getElementById("ce-tel").value.trim(),
        adresse: document.getElementById("ce-addr").value.trim(),
        dette: Math.max(0, parseFrNumber(document.getElementById("ce-dette").value, 0)),
        isFavorite: Boolean(document.getElementById("ce-fav")?.checked),
        updatedAt: nowIso(),
      };
      if (!cust.nom) return showToast("Nom client obligatoire.");
      if (state.mode === "local_preview") {
        const idx = state.customers.findIndex((x) => x.id === cust.id);
        if (idx >= 0) state.customers[idx] = cust;
        else state.customers.push(cust);
        lanSyncClient.markCustomerDirty(cust.id);
        scheduleDesktopSave(true);
        mirrorCloudWrite(() => syncClient.upsertCustomer(cust));
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.upsertCustomer(cust), "Client enregistré");
      if (ok) close();
    });
  } else if (m.type === "pay_debt") {
    document.getElementById("pd-save-btn")?.addEventListener("click", async () => {
      const amt = Math.max(0, parseFrNumber(document.getElementById("pd-amount").value, 0));
      if (amt <= 0) return showToast("Saisissez un montant > 0 DA");
      const site = document.getElementById("pd-site")?.value || state.activeSaleSite || "Depot";
      const updatedCust = { ...m.customer, dette: round2(Math.max(0, m.customer.dette - amt)), updatedAt: nowIso() };
      const caisseMov = {
        id: makeId("caisse"),
        date: nowIso(),
        type: "entree",
        motif: `Remboursement crédit client - ${m.customer.nom}`,
        montant: amt,
        auteur: getCurrentUser().name,
        magasin: site,
        referenceFacture: null,
      };
      if (state.mode === "local_preview") {
        state.customers = state.customers.map((x) => (x.id === updatedCust.id ? updatedCust : x));
        state.caisseMovements.unshift(caisseMov);
        lanSyncClient.markCustomerDirty(updatedCust.id);
        scheduleDesktopSave(true);
        mirrorCloudWrite(() => syncClient.payCustomerDebt(updatedCust, caisseMov));
        showToast(`Remboursement ${formatDa(amt)} encaissé (${site})`);
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.payCustomerDebt(updatedCust, caisseMov), "Remboursement encaissé");
      if (ok) close();
    });
  } else if (m.type === "supplier_edit") {
    document.getElementById("se-save-btn")?.addEventListener("click", async () => {
      const base = m.supplier || { id: makeId("f"), soldeDette: 0, totalAchats: 0 };
      const sup = {
        ...base,
        nom: document.getElementById("se-nom").value.trim(),
        usineRepresentee: document.getElementById("se-usine").value.trim(),
        contact: document.getElementById("se-contact").value.trim(),
        tel: document.getElementById("se-tel").value.trim(),
        adresse: document.getElementById("se-addr").value.trim(),
      };
      if (!sup.nom) return showToast("Nom usine obligatoire.");
      if (state.mode === "local_preview") {
        const idx = state.suppliers.findIndex((x) => x.id === sup.id);
        if (idx >= 0) state.suppliers[idx] = sup;
        else state.suppliers.push(sup);
        state.selectedSupplierId = sup.id;
        lanSyncClient.markSupplierDirty(sup.id);
        scheduleDesktopSave(true);
        showToast(`Fournisseur ${sup.nom} enregistré`);
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.upsertSupplier(sup), "Fournisseur enregistré");
      if (ok) close();
    });
  } else if (m.type === "supplier_mov") {
    document.getElementById("sm-save-btn")?.addEventListener("click", async () => {
      const amt = Math.max(0, parseFrNumber(document.getElementById("sm-montant").value, 0));
      if (amt <= 0) return showToast("Montant invalide");
      const motif = document.getElementById("sm-motif").value.trim();
      const ref = document.getElementById("sm-ref").value.trim() || null;
      const sup = state.suppliers.find((x) => x.id === m.supplier?.id) || m.supplier;
      if (!sup) return;
      const author = getCurrentUser().name;
      const isVers = m.movType === "versement";
      const ancienSolde = round2(Number(sup.soldeDette) || 0);
      const nouveauSolde = isVers ? round2(ancienSolde - amt) : round2(ancienSolde + amt);
      const updatedSup = {
        ...sup,
        soldeDette: nouveauSolde,
        totalAchats: isVers ? Number(sup.totalAchats) || 0 : round2((Number(sup.totalAchats) || 0) + amt),
      };
      const stamp = nowIso();
      const supMov = {
        id: makeId("sup_mov"),
        supplierId: sup.id,
        date: stamp,
        type: isVers ? "versement" : "achat",
        montant: amt,
        motif: motif || (isVers ? "Versement usine" : "Chargement reçu"),
        pieceJointeRef: ref,
        auteur: author,
      };
      // Supplier balances are 100% independent from daily Caisse
      if (state.mode === "local_preview") {
        state.suppliers = state.suppliers.map((x) => (x.id === sup.id ? updatedSup : x));
        state.supplierMovements.unshift(supMov);
        scheduleDesktopSave(true);
        downloadSupplierReceiptPngAndWa({
          supplierName: sup.nom,
          operationType: isVers ? "versement" : "achat",
          montant: amt,
          ancienSolde,
          nouveauSolde,
          note: supMov.motif,
          dateIso: stamp,
        });
        showToast(
          isVers
            ? `Versement +${formatDa(amt)} • Nouveau solde : ${formatSupplierSignedBalance(nouveauSolde)}`
            : `Chargement −${formatDa(amt)} • Nouveau solde : ${formatSupplierSignedBalance(nouveauSolde)}`
        );
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.commitSupplierMovement(updatedSup, supMov, null), "Mouvement usine validé");
      if (ok) close();
    });
  } else if (m.type === "caisse_mov") {
    document.getElementById("cm-save-btn")?.addEventListener("click", async () => {
      const amt = Math.max(0, parseFrNumber(document.getElementById("cm-montant").value, 0));
      if (amt <= 0) return showToast("Montant > 0 requis");
      const site = document.getElementById("cm-site")?.value || "Depot";
      const mov = {
        id: makeId("caisse"),
        date: nowIso(),
        type: m.movType,
        motif: document.getElementById("cm-motif").value.trim() || (m.movType === "entree" ? "Entrée diverse" : "Dépense"),
        montant: amt,
        auteur: getCurrentUser().name,
        magasin: site,
        referenceFacture: null,
      };
      if (state.mode === "local_preview") {
        state.caisseMovements.unshift(mov);
        scheduleDesktopSave(true);
        showToast(`Mouvement caisse enregistré (${site})`);
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.createCaisseMovement(mov), "Mouvement caisse enregistré");
      if (ok) close();
    });
  } else if (m.type === "daily_count") {
    document.getElementById("dc-save-btn")?.addEventListener("click", async () => {
      const todayPrefix = new Date().toISOString().slice(0, 10);
      const fond = parseFrNumber(document.getElementById("dc-fond").value, 0);
      const reel = parseFrNumber(document.getElementById("dc-reel").value, 0);
      const ventes = round2(
        state.invoices
          .filter((i) => i.statut !== "Annulée" && !i.isDevis && String(i.date).startsWith(todayPrefix))
          .reduce((s, i) => s + (Number(i.montantPaye) || 0), 0)
      );
      const sorties = round2(state.caisseMovements.filter((x) => x.type === "sortie" && String(x.date).startsWith(todayPrefix)).reduce((s, x) => s + x.montant, 0));
      const theo = round2(fond + ventes - sorties);
      const cnt = {
        id: makeId("count"),
        date: nowIso(),
        magasin: state.caisseSiteFilter !== "Tous" ? state.caisseSiteFilter : "Depot",
        auteur: getCurrentUser().name,
        fondOuverture: fond,
        ventesEspecesJour: ventes,
        entreesDiversJour: 0,
        sortiesJour: sorties,
        theorique: theo,
        compteReel: reel,
        ecart: round2(reel - theo),
        notes: document.getElementById("dc-notes").value.trim(),
      };
      if (state.mode === "local_preview") {
        state.dailyCaisseCounts.unshift(cnt);
        scheduleDesktopSave(true);
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.createDailyCaisseCount(cnt), "Clôture enregistrée");
      if (ok) close();
    });
  } else if (m.type === "user_edit") {
    document.getElementById("ue-save-btn")?.addEventListener("click", async () => {
      const role = document.getElementById("ue-role").value;
      const base = m.user || { id: makeId("u"), active: true };
      const u = {
        ...base,
        name: document.getElementById("ue-name").value.trim(),
        role,
        pin: document.getElementById("ue-pin").value.trim() || "0000",
        magasin: document.getElementById("ue-mag").value,
        phone: document.getElementById("ue-phone").value.trim(),
        canViewPrixAchat: document.getElementById("ue-p-achat").checked,
        canModifyPrices: document.getElementById("ue-p-prix").checked,
        canModifyStock: document.getElementById("ue-p-stock").checked,
        canDeleteInvoices: document.getElementById("ue-p-del").checked,
        canViewSuppliers: document.getElementById("ue-p-sup").checked,
        canViewCaisse: document.getElementById("ue-p-cai").checked,
        canEditInvoices: true,
        canManageUsers: role === "admin",
        allowedTabs: role === "admin" ? ALL_TABS : ALL_TABS.filter((t) => t !== "users"),
      };
      if (!u.name) return showToast("Nom obligatoire.");
      if (state.mode === "local_preview") {
        const idx = state.staffUsers.findIndex((x) => x.id === u.id);
        if (idx >= 0) state.staffUsers[idx] = u;
        else state.staffUsers.push(u);
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.upsertStaffUser(u), `Profil ${u.name} enregistré`);
      if (ok) close();
    });
  } else if (m.type === "policy_edit") {
    document.getElementById("rp-save-btn")?.addEventListener("click", async () => {
      const next = {
        ...m.policy,
        canViewPrixAchat: document.getElementById("rp-achat").checked,
        canModifyPrices: document.getElementById("rp-prix").checked,
        canModifyStock: document.getElementById("rp-stock").checked,
        canEditInvoices: document.getElementById("rp-edit").checked,
        canDeleteInvoices: document.getElementById("rp-del").checked,
        canViewSuppliers: document.getElementById("rp-sup").checked,
        canViewCaisse: document.getElementById("rp-cai").checked,
      };
      if (state.mode === "local_preview") {
        state.rolePolicies = state.rolePolicies.map((x) => (x.roleId === next.roleId ? next : x));
        close();
        render();
        return;
      }
      const ok = await runCloudWrite(() => syncClient.upsertRolePolicy(next), "Politique mise à jour");
      if (ok) close();
    });
  } else if (m.type === "lan_sync") {
    const fb = document.getElementById("ls-feedback");
    const setFb = (txt, isErr = false) => {
      if (!fb) return;
      fb.textContent = txt;
      fb.style.color = isErr ? "#fb7185" : "#38bdf8";
    };
    document.getElementById("ls-connect-btn")?.addEventListener("click", async () => {
      const urlVal = document.getElementById("ls-phone-url")?.value?.trim() || "";
      const codeVal = document.getElementById("ls-code")?.value?.trim() || "";
      if (!urlVal) return setFb("Entrez l'adresse IP affichée sur votre téléphone.", true);
      if (!codeVal) return setFb("Entrez le code d'appairage à 4 chiffres affiché sur votre téléphone.", true);
      setFb("Connexion au téléphone en cours...");
      const res = await lanSyncClient.connectAndSync(urlVal, codeVal);
      if (res.ok) {
        showToast("📡 Téléphone connecté & synchronisé en direct !");
        renderModal();
        render();
      } else {
        setFb(res.error || "Connexion impossible. Vérifiez que le Hotspot est actif.", true);
      }
    });
    document.getElementById("ls-autodetect-btn")?.addEventListener("click", async () => {
      const codeVal = document.getElementById("ls-code")?.value?.trim() || "";
      if (!codeVal) return setFb("Entrez d'abord le code à 4 chiffres affiché sur votre téléphone.", true);
      setFb("🔍 Recherche automatique du téléphone sur votre Hotspot / Wi-Fi...");
      let gateways = [];
      try {
        if (isDesktopApp && typeof desktopApi?.getNetworkInfo === "function") {
          const info = await desktopApi.getNetworkInfo();
          if (Array.isArray(info?.gateways)) gateways = info.gateways;
        }
      } catch {}
      const found = await lanSyncClient.autoDetectPhone(codeVal, gateways);
      if (found.ok && found.url) {
        const inp = document.getElementById("ls-phone-url");
        if (inp) inp.value = found.url;
        setFb(`✅ Téléphone détecté sur ${found.url} ! Synchronisation...`);
        const res = await lanSyncClient.connectAndSync(found.url, codeVal);
        if (res.ok) {
          showToast(`📡 Connecté automatiquement (${found.url}) !`);
          renderModal();
          render();
        } else {
          setFb(res.error || "Détecté mais échec de synchro.", true);
        }
      } else {
        setFb("Aucun téléphone détecté automatiquement. Recopiez l'IP affichée sur Android (ex: 192.168.43.1:8787).", true);
      }
    });
    document.getElementById("ls-sync-now-btn")?.addEventListener("click", async () => {
      setFb("🔄 Synchronisation complète en cours...");
      const res = await lanSyncClient.syncNow({ forceFull: true });
      if (res.ok) {
        setFb("✅ Prix, quantités, fiches, clients & factures synchronisés !");
        showToast("Synchronisation Téléphone ↔ PC terminée !");
      } else {
        setFb(res.error || "Échec de synchronisation.", true);
      }
    });
    document.getElementById("ls-disconnect-btn")?.addEventListener("click", () => {
      lanSyncClient.disconnect();
      showToast("Synchronisation téléphone déconnectée.");
      renderModal();
      render();
    });
  }
}

// --- Network status & Startup ---

window.addEventListener("online", () => {
  state.isOnline = true;
  render();
});
window.addEventListener("offline", () => {
  state.isOnline = false;
  render();
});

window.addEventListener("keydown", (e) => {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
    e.preventDefault();
    const searchEl =
      document.getElementById("pos-search-input") ||
      document.getElementById("stock-search-input") ||
      document.getElementById("inv-search-input") ||
      document.getElementById("cust-search-input");
    if (searchEl) {
      searchEl.focus();
      searchEl.select();
    }
  } else if (e.key === "F12") {
    if (state.activeTab === "pos" && (state.cart.length > 0 || state.freeLines.length > 0) && !state.modal) {
      e.preventDefault();
      state.modal = { type: "checkout" };
      renderModal();
    }
  } else if (e.key === "Escape") {
    if (state.modal) {
      e.preventDefault();
      document.body.classList.remove("print-landscape");
      state.modal = null;
      renderModal();
    } else if (state.drawer) {
      e.preventDefault();
      state.drawer = null;
      renderDrawer();
    }
  }
});

if (isDesktopApp || window.location.protocol !== "file:") {
  bootUniversalApp();
}
