// Pure domain logic, constants, RBAC permissions, TileCalculatorMath, and
// firestore.rules-compliant payload builders shared between browser & Node tests.

export const FIREBASE_PROJECT_ID = "ace-project-498620";
export const FIRESTORE_DATABASE_ID = "ai-studio-android-82d1216f-37fc-468a-a33f-aa7c2903aaec";

export const DEFAULT_FIREBASE_CONFIG = {
  apiKey: "AIzaSyBvkIb4L_uvGUVRGcQyvipQc9gOUdv6Ox0",
  authDomain: "ace-project-498620.firebaseapp.com",
  projectId: "ace-project-498620",
};

export const SITES = ["Depot", "Magasin Ihab", "Magasin Zohir"];

export const ALL_TABS = [
  "pos",
  "stock",
  "zero_stock",
  "invoices",
  "dashboard",
  "customers",
  "suppliers",
  "caisse",
  "settings",
  "calculator",
];

export const FINISH_OPTIONS = [
  { key: "mat", label: "Mat" },
  { key: "lisse", label: "Lisse" },
  { key: "brillant", label: "Brillant" },
  { key: "semi_mat", label: "Semi-Mat" },
  { key: "rectifie", label: "Rectifié" },
  { key: "polie", label: "Polie" },
  { key: "extra_polie", label: "Extra Polie" },
  { key: "relief", label: "Relief" },
  { key: "3d", label: "3D" },
  { key: "facade", label: "Façade" },
];

export const POS_COLOR_OPTIONS = [
  { label: "Blanc", hex: "#F8FAFC" },
  { label: "Blanc Marbre", hex: "#E2E8F0" },
  { label: "Blanc Doré", hex: "#FEF3C7" },
  { label: "Noir", hex: "#111827" },
  { label: "Noir Marbre", hex: "#1F2937" },
  { label: "Noir Doré", hex: "#3B2F1E" },
  { label: "Crème", hex: "#FFFBEB" },
  { label: "Beige Clair", hex: "#F5E6C8" },
  { label: "Beige", hex: "#D6B78D" },
  { label: "Beige Foncé", hex: "#A17F55" },
  { label: "Marron", hex: "#7C4A27" },
  { label: "Gris Clair", hex: "#CBD5E1" },
  { label: "Gris", hex: "#94A3B8" },
  { label: "Gris Foncé", hex: "#475569" },
  { label: "Jaune", hex: "#EAB308" },
  { label: "Vert", hex: "#16A34A" },
  { label: "Bleu", hex: "#2563EB" },
  { label: "Rouge", hex: "#DC2626" },
  { label: "Mauve", hex: "#9333EA" },
  { label: "Rose", hex: "#EC4899" },
  { label: "Colorado", hex: "#B45309" },
];

export const PLINTHE_DIMENSIONS = ["8/60", "8/45", "9/45", "8/33"];
export const FRISE_DIMENSIONS = ["10/60", "15/60", "10/30", "7/60"];
export const COURDON_MODELS = ["Simple", "Dam3a", "Versaci", "Sansla", "Pinasa", "Dolars", "Acaro", "4 Point"];
export const MOTIF_KINDS = ["Cuisine", "Douche", "Mosaïque", "Dessin 3D", "Relief"];
export const MOTIF_ELIGIBLE_DIMENSIONS = ["45/90", "30/60", "25/60", "25/70", "30/90", "25/75"];

export function isMotifEligibleDimension(dimension) {
  const d = normalizeDimensionKey(dimension).replace(/×/g, "/");
  if (!d) return false;
  if (MOTIF_ELIGIBLE_DIMENSIONS.includes(d)) return true;
  const parts = d.split("/");
  if (parts.length === 2) {
    return MOTIF_ELIGIBLE_DIMENSIONS.includes(`${parts[1]}/${parts[0]}`);
  }
  return false;
}

export function resolveAllowedPlintheDimsForDimension(dimension) {
  const d = normalizeDimensionKey(dimension).replace(/×/g, "/");
  if (d === "60/60") return ["8/60"];
  if (d === "45/45") return ["8/45", "9/45"];
  return [];
}

export function resolveDuoToneDefaultsForColor(colorName = "", productName = "", fallbackHex = "") {
  const raw = normalizeTextFr(`${colorName || ""} ${productName || ""}`);
  if (raw.includes("gris") || raw.includes("grise") || raw.includes("grey") || raw.includes("gray") || raw.includes("anthracite") || raw.includes("perle") || raw.includes("argent")) {
    return { tone1Name: "Gris Clair", tone1Hex: "#CBD5E1", tone2Name: "Gris Foncé", tone2Hex: "#475569" };
  }
  if (raw.includes("bleu") || raw.includes("blue") || raw.includes("azur") || raw.includes("marine") || raw.includes("turquoise") || raw.includes("cyan")) {
    return { tone1Name: "Bleu Clair", tone1Hex: "#93C5FD", tone2Name: "Bleu Foncé", tone2Hex: "#1D4ED8" };
  }
  if (raw.includes("vert") || raw.includes("green") || raw.includes("olive") || raw.includes("emeraude") || raw.includes("sauge")) {
    return { tone1Name: "Vert Clair", tone1Hex: "#86EFAC", tone2Name: "Vert Foncé", tone2Hex: "#15803D" };
  }
  if (raw.includes("marron") || raw.includes("chocolat") || raw.includes("wenge") || raw.includes("bois") || raw.includes("chene") || raw.includes("noyer") || raw.includes("miel") || raw.includes("caramel") || raw.includes("colorado") || raw.includes("tabac")) {
    return { tone1Name: "Marron Clair", tone1Hex: "#C08457", tone2Name: "Marron Foncé", tone2Hex: "#5C3317" };
  }
  if (raw.includes("rose") || raw.includes("pink") || raw.includes("corail") || raw.includes("saumon")) {
    return { tone1Name: "Rose Clair", tone1Hex: "#FBCFE8", tone2Name: "Rose Foncé", tone2Hex: "#BE185D" };
  }
  if (raw.includes("mauve") || raw.includes("violet") || raw.includes("lilas") || raw.includes("prune")) {
    return { tone1Name: "Mauve Clair", tone1Hex: "#DDD6FE", tone2Name: "Mauve Foncé", tone2Hex: "#6D28D9" };
  }
  if (raw.includes("rouge") || raw.includes("red") || raw.includes("bordeaux") || raw.includes("terracotta")) {
    return { tone1Name: "Rouge Clair", tone1Hex: "#FCA5A5", tone2Name: "Rouge Foncé", tone2Hex: "#B91C1C" };
  }
  if (raw.includes("jaune") || raw.includes("yellow") || raw.includes("dore") || raw.includes("gold") || raw.includes("ocre")) {
    return { tone1Name: "Jaune Clair", tone1Hex: "#FEF08A", tone2Name: "Jaune Foncé", tone2Hex: "#CA8A04" };
  }
  if (raw.includes("noir") || raw.includes("black")) {
    return { tone1Name: "Gris Clair", tone1Hex: "#94A3B8", tone2Name: "Noir", tone2Hex: "#111827" };
  }
  if (raw.includes("creme") || raw.includes("ivoire")) {
    return { tone1Name: "Crème Clair", tone1Hex: "#FFFBEB", tone2Name: "Crème Foncé", tone2Hex: "#E5C99B" };
  }
  if (raw.includes("blanc") || raw.includes("white")) {
    return { tone1Name: "Blanc", tone1Hex: "#F8FAFC", tone2Name: "Gris Clair", tone2Hex: "#CBD5E1" };
  }
  if (raw.includes("beige") || raw.includes("sable") || raw.includes("taupe")) {
    return { tone1Name: "Beige Clair", tone1Hex: "#F5E6C8", tone2Name: "Beige Foncé", tone2Hex: "#A17F55" };
  }
  const cleanColor = String(colorName || "").replace(/\b(clair|claire|fonce|foncee|foncé|foncée)\b/gi, "").trim();
  if (cleanColor) {
    return {
      tone1Name: `${cleanColor} Clair`,
      tone1Hex: fallbackHex || "#E2E8F0",
      tone2Name: `${cleanColor} Foncé`,
      tone2Hex: fallbackHex || "#475569",
    };
  }
  return { tone1Name: "Ton Clair", tone1Hex: "#E2E8F0", tone2Name: "Ton Foncé", tone2Hex: "#64748B" };
}

export const FACTORY_DIMENSIONS_MATRIX = {
  BATI: ["120/60", "60/60", "45/45", "30/65", "30/30", "20/75"],
  BCRAM: ["120/60", "60/60", "45/90", "45/45", "33/33", "20/75"],
  NOVA: ["60/60", "45/45", "30/65", "30/60", "25/75", "25/60"],
  BORDJ: ["30/60", "25/60"],
  FCM: ["30/60", "30/65", "25/70"],
  NCM: ["60/60", "45/45", "30/60"],
  ROYAL: ["120/60", "80/80", "60/60", "45/90", "30/60"],
  FC: ["60/60", "45/45", "33/33"],
  CMC: ["45/45", "30/60"],
  CBM: ["45/45"],
  CORSO: ["45/45"],
  DJEMILA: ["120/60", "45/45"],
  ALCERAM: ["45/45"],
  INOVA: ["60/60"],
  SITC: ["15/60"],
  "CERAM DECOR": ["45/90"],
  ZETCHI: ["34/34"],
  VIVA: ["120/60", "90/90", "80/80"],
};

export const FACTORY_TOKENS_ORDER = Object.keys(FACTORY_DIMENSIONS_MATRIX);

export function dimensionsForFactoryToken(usine) {
  const key = canonicalDesktopUsine(usine);
  if (!key) return [];
  if (FACTORY_DIMENSIONS_MATRIX[key]) return FACTORY_DIMENSIONS_MATRIX[key];
  const n = normalizeTextFr(key).replace(/\s+/g, "");
  for (const [k, dims] of Object.entries(FACTORY_DIMENSIONS_MATRIX)) {
    if (normalizeTextFr(k).replace(/\s+/g, "") === n) return dims;
  }
  return [];
}

export function isPlinthe8x45(dimension) {
  const d = normalizeDimensionKey(dimension).replace(/×/g, "/");
  return d === "8/45" || d === "45/8" || d === "9/45" || d === "45/9";
}

export function isPlinthe9x45(dimension) {
  const d = normalizeDimensionKey(dimension).replace(/×/g, "/");
  return d === "9/45" || d === "45/9";
}

export function isPlintheCartonDimension(dimension) {
  return isPlinthe8x45(dimension) || isPlinthe9x45(dimension);
}

export function resolveFactoryDimM2(usine, dimension) {
  const u = normalizeTextFr(usine).replace(/\s+/g, "");
  const d = normalizeDimensionKey(dimension).replace(/×/g, "/");
  if (d === "60/60") return 1.44;
  if (d === "120/60" || d === "60/120" || d === "80/80" || d === "90/90") return 1.0;
  if (d === "45/90" || d === "90/45") return 1.21;
  if (d === "20/75" || d === "75/20") return 1.2;
  if (d === "25/70" || d === "70/25") return 1.4;
  if (d === "25/75" || d === "75/25") return 1.5;
  if (d === "34/34") return 1.0;
  if (d === "15/60" || d === "60/15") return 1.0;
  if (d === "45/45") {
    if (u.includes("cbm")) return 1.45;
    if (u.includes("corso") || u.includes("djemila") || u.includes("cmc")) return 1.0;
    return 1.42;
  }
  if (d === "25/60") return 1.5;
  if (d === "30/60") {
    if (u.includes("fcm") || u.includes("royal")) return 1.08;
    if (u.includes("ncm")) return 1.26;
    return 1.44;
  }
  if (d === "30/65") {
    if (u.includes("fcm")) return 1.17;
    if (u.includes("nova") || u.includes("bati")) return 1.56;
    return 1.56;
  }
  if (d === "30/30") {
    if (u.includes("bati")) return 0.75;
    return 1.0;
  }
  if (d === "33/33") {
    if (u.includes("bcram") || u.includes("bceram") || u === "fc" || u.includes("fc ")) return 0.76;
    if (u.includes("corso") || u.includes("cmc")) return 1.0;
    return 0.76;
  }
  if (isPlintheCartonDimension(d)) return 1.0;
  return 1.44;
}

export const MANAGER_TABS = [...ALL_TABS];
export const SELLER_TABS = ["pos", "stock", "zero_stock", "invoices", "customers", "calculator"];
export const VALID_ROLES = ["admin", "gerant", "vendeur"];

export const DEFAULT_ROLE_POLICIES = [
  {
    roleId: "admin",
    displayName: "Admin",
    description: "Accès complet : stock, prix d'achat, marges, tarifs et gestion équipe",
    canViewPrixAchat: true,
    canModifyPrices: true,
    canModifyStock: true,
    canEditInvoices: true,
    canDeleteInvoices: true,
    canViewSuppliers: true,
    canViewCaisse: true,
    canManageUsers: true,
    allowedTabs: [...ALL_TABS],
  },
  {
    roleId: "gerant",
    displayName: "Manager (Owner & Gérant)",
    description: "Gestion commerciale : stock, prix d'achat, tarifs, caisse et usines",
    canViewPrixAchat: true,
    canModifyPrices: true,
    canModifyStock: true,
    canEditInvoices: true,
    canDeleteInvoices: true,
    canViewSuppliers: true,
    canViewCaisse: true,
    canManageUsers: false,
    allowedTabs: [...MANAGER_TABS],
  },
  {
    roleId: "vendeur",
    displayName: "Seller (Vendeur)",
    description: "Vente au comptoir & devis : prix d'achat masqué, tarifs et stock verrouillés",
    canViewPrixAchat: false,
    canModifyPrices: false,
    canModifyStock: false,
    canEditInvoices: true,
    canDeleteInvoices: false,
    canViewSuppliers: false,
    canViewCaisse: false,
    canManageUsers: false,
    allowedTabs: [...SELLER_TABS],
  },
];

export const DEFAULT_INVOICE_WA_RECIPIENTS = [
  { name: "Bureau / Kader (0676754124)", phone: "0676754124" },
];

export const DEFAULT_DISPO_WA_RECIPIENTS = [
  { name: "Bureau / Kader (0676754124)", phone: "0676754124" },
];

export const DEFAULT_STORE_INFO = {
  nom: "CASACERAM",
  nomArabe: "كازاسيرام — بيع الخزف وبلاط الأرضيات",
  slogan: "Dalle de Sol, Faïence Murale, Parquet Céramique & Accessoires de Pose",
  adresse: "ZONE INDUSTRIELLE REMCHI المنطقة الصناعية",
  tel: "0676754124",
  tel2: "0676754124",
  email: "",
  rc: "",
  nif: "",
  nis: "",
  ai: "",
  invoiceWaRecipients: DEFAULT_INVOICE_WA_RECIPIENTS,
  dispoWaRecipients: DEFAULT_DISPO_WA_RECIPIENTS,
};

export const DEFAULT_SETTINGS = {
  printFormat: "A4",
  a5Density: "compact",
  hideBainTeinteFacture: true,
  colorTheme: "obsidian_vivid",
  touchFriendlyMode: true,
  activeStore: "Depot",
  enableSoundAlerts: true,
  deviceSellerName: "Kader",
  deviceSellerPhone: "0676754124",
};

export const DEFAULT_USERS = [
  {
    id: "u_kader",
    name: "Kader",
    role: "admin",
    pin: "1234",
    magasin: "Depot",
    allowedTabs: [...ALL_TABS],
    canEditInvoices: true,
    canDeleteInvoices: true,
    canModifyStock: true,
    canViewSuppliers: true,
    canViewCaisse: true,
    canManageUsers: true,
    active: true,
    phone: "0676754124",
    canViewPrixAchat: true,
    canModifyPrices: true,
  },
];
// Single admin Kader (Depot) configured above.

export const PRINCIPAL_FAVORITE_CUSTOMERS = [
  {
    id: "c_showroom_ihab",
    nom: "Showroom Ihab",
    tel: "",
    adresse: "Magasin Ihab",
    dette: 0,
    totalAchats: 0,
    isFavorite: true,
    tier: "Showroom",
  },
  {
    id: "c_showroom_zohir",
    nom: "Showroom Zohir",
    tel: "",
    adresse: "Magasin Zohir",
    dette: 0,
    totalAchats: 0,
    isFavorite: true,
    tier: "Showroom",
  },
  {
    id: "c_rev_revendeur",
    nom: "REV (Revendeur)",
    tel: "",
    adresse: "Client Revendeur",
    dette: 0,
    totalAchats: 0,
    isFavorite: true,
    tier: "Revendeur",
  },
];

export const DEFAULT_CUSTOMERS = [...PRINCIPAL_FAVORITE_CUSTOMERS];

export function isClientComptoir(clientOrNom, id = null) {
  const rawId = typeof clientOrNom === "object" && clientOrNom !== null ? clientOrNom.id : id;
  const rawNom = typeof clientOrNom === "object" && clientOrNom !== null ? clientOrNom.nom : clientOrNom;
  const cleanId = String(rawId || "").trim().toLowerCase();
  if (cleanId === "client_comptoir" || cleanId === "c_comptoir") return true;
  const cleanNom = String(rawNom || "").trim().toLowerCase().replace(/\s+/g, " ");
  return (
    !cleanNom ||
    cleanNom === "client comptoir" ||
    cleanNom === "comptoir" ||
    cleanNom === "client de passage" ||
    cleanNom === "passage"
  );
}

export const DEFAULT_SUPPLIERS = [];

export const DIVERS_PRESETS = [
  { designation: "Colle Céramique C1 (25kg)", unite: "sac", prix: 750 },
  { designation: "Colle Porcelaine C2 Haute Adhérence (25kg)", unite: "sac", prix: 1250 },
  { designation: "Joint de Carrelage Hydrofuge (5kg)", unite: "sac", prix: 450 },
  { designation: "Croisillons 2mm (Paquet 200u)", unite: "u", prix: 600 },
  { designation: "Baguette Aluminium Chrome 2.5m", unite: "u", prix: 850 },
  { designation: "Forfait Livraison & Transport Camion", unite: "forfait", prix: 3000 },
  { designation: "Main d'Œuvre / Manutention Déchargement", unite: "forfait", prix: 2000 },
];

export const WHATSAPP_MANAGEMENT = "213676754124";
export const WHATSAPP_DEPOT = "213676754124";

export const round2 = (v) => Math.round((Number(v) || 0) * 100) / 100;
export const round4 = (v) => Math.round((Number(v) || 0) * 10000) / 10000;

export function formatDa(amount) {
  const n = Math.round(Number(amount) || 0);
  const formatted = n.toString().replace(/\B(?=(\d{3})+(?!\d))/g, " ");
  return `${formatted} DA`;
}

export function formatNumber(amount) {
  const n = Math.round(Number(amount) || 0);
  return n.toString().replace(/\B(?=(\d{3})+(?!\d))/g, " ");
}

export function formatM2(m2) {
  const clean = Math.round((Number(m2) || 0) * 100) / 100;
  return String(clean);
}

export function formatDateTimeFr(iso) {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleString("fr-FR", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export function nowIso() {
  return new Date().toISOString();
}

export function sanitizeRuleId(raw, fallback = "doc_1") {
  const clean = String(raw || "")
    .replace(/[^a-zA-Z0-9_\-]/g, "_")
    .slice(0, 120);
  return clean.length > 0 ? clean : fallback;
}

export function makeId(prefix = "id") {
  const rand = Math.random().toString(36).slice(2, 8);
  return sanitizeRuleId(`${prefix}_${Date.now()}_${rand}`, `${prefix}_${Date.now()}`);
}

export function toDzWhatsAppDigits(rawPhone) {
  const digits = String(rawPhone || "").replace(/\D/g, "");
  if (!digits) return null;
  if (digits.startsWith("213")) return digits;
  if (digits.startsWith("0")) return "213" + digits.slice(1);
  return "213" + digits;
}

// --- Tile Calculator Math (mirrors TileCalculatorMath.kt) ---

export const TileCalculatorMath = {
  MARGIN_PRESETS: [0, 5, 10, 15],
  TILE_FORMAT_PRESETS: [
    { label: "60×60", lengthCm: 60, widthCm: 60, piecesPerCarton: 4 },
    { label: "45×45", lengthCm: 45, widthCm: 45, piecesPerCarton: 7 },
    { label: "30×60", lengthCm: 30, widthCm: 60, piecesPerCarton: 6 },
    { label: "80×80", lengthCm: 80, widthCm: 80, piecesPerCarton: 3 },
    { label: "120×60", lengthCm: 120, widthCm: 60, piecesPerCarton: 2 },
  ],

  calculateFromSurface(surfaceM2, marginPercent, m2PerCarton, pcsPerCarton, prixPerM2) {
    const cleanSurface = Math.max(0, Number(surfaceM2) || 0);
    const safeM2Ctn = Math.max(0.01, Number(m2PerCarton) || 1);
    const safePcsCtn = Math.max(1, Math.trunc(Number(pcsPerCarton) || 1));
    const cleanMargin = Math.min(50, Math.max(0, Math.trunc(Number(marginPercent) || 0)));
    const m2Piece = safeM2Ctn / safePcsCtn;
    const targetM2 = cleanSurface * (1 + cleanMargin / 100);
    const cartons = targetM2 <= 0.0001 ? 0 : Math.max(1, Math.ceil(targetM2 / safeM2Ctn - 1e-9));
    const delivered = round2(cartons * safeM2Ctn);
    const surplus = round2(Math.max(0, delivered - cleanSurface));
    const total = round2(delivered * Math.max(0, Number(prixPerM2) || 0));

    return {
      requestedM2: round2(cleanSurface),
      marginPercent: cleanMargin,
      targetM2WithMargin: round2(targetM2),
      cartons,
      loosePieces: 0,
      deliveredM2: delivered,
      surplusM2: surplus,
      totalDa: total,
      m2PerCarton: safeM2Ctn,
      pcsPerCarton: safePcsCtn,
      m2PerPiece: round2(m2Piece),
      prixParPiece: 0,
      piecesTotalDa: 0,
    };
  },

  calculateFromDimensions(lengthMeters, widthMeters, marginPercent, m2PerCarton, pcsPerCarton, prixPerM2) {
    const area = Math.max(0, Number(lengthMeters) || 0) * Math.max(0, Number(widthMeters) || 0);
    return this.calculateFromSurface(area, marginPercent, m2PerCarton, pcsPerCarton, prixPerM2);
  },

  calculateFromCartonsAndPieces(cartons, loosePieces, m2PerCarton, pcsPerCarton, prixPerM2, prixParPiece = 0) {
    const safeM2Ctn = Math.max(0.01, Number(m2PerCarton) || 1);
    const safePcsCtn = Math.max(1, Math.trunc(Number(pcsPerCarton) || 1));
    const cleanCartons = Math.max(0, Math.trunc(Number(cartons) || 0));
    const cleanPieces = Math.max(0, Math.trunc(Number(loosePieces) || 0));
    const cleanPrixM2 = Math.max(0, Number(prixPerM2) || 0);
    const cleanPrixPiece = Math.max(0, Number(prixParPiece) || 0);
    const m2Piece = safeM2Ctn / safePcsCtn;
    // Main cartons m² stays untouched when adding loose pieces as a sub-branch!
    const cartonsM2 = round2(cleanCartons * safeM2Ctn);
    const cartonsDa = round2(cartonsM2 * cleanPrixM2);
    const effectivePiecePrice = cleanPrixPiece > 0 ? cleanPrixPiece : Math.round(cleanPrixM2 * m2Piece);
    const piecesDa = cleanPieces > 0 ? round2(cleanPieces * effectivePiecePrice) : 0;
    const total = round2(cartonsDa + piecesDa);

    return {
      requestedM2: cartonsM2,
      marginPercent: 0,
      targetM2WithMargin: cartonsM2,
      cartons: cleanCartons,
      loosePieces: cleanPieces,
      deliveredM2: cartonsM2,
      surplusM2: 0,
      cartonsTotalDa: cartonsDa,
      totalDa: total,
      m2PerCarton: safeM2Ctn,
      pcsPerCarton: safePcsCtn,
      m2PerPiece: round2(m2Piece),
      prixParPiece: effectivePiecePrice,
      piecesTotalDa: piecesDa,
    };
  },

  calculateCartItemTotals(cartons, pieces, m2PerCarton, pcsPerCarton, prixPerM2, prixParPiece = 0) {
    const res = this.calculateFromCartonsAndPieces(cartons, pieces, m2PerCarton, pcsPerCarton, prixPerM2, prixParPiece);
    return {
      m2Total: res.deliveredM2,
      cartonsTotalDa: res.cartonsTotalDa,
      piecesTotalDa: res.piecesTotalDa,
      prixParPiece: res.prixParPiece,
      sousTotal: res.totalDa,
    };
  },

  calculateFromPiecesOnly(pieces, m2PerCarton, pcsPerCarton, prixParPiece, prixPerM2 = 0) {
    const safeM2Ctn = Math.max(0.01, Number(m2PerCarton) || 1);
    const safePcsCtn = Math.max(1, Math.trunc(Number(pcsPerCarton) || 1));
    const cleanPieces = Math.max(0, Math.trunc(Number(pieces) || 0));
    const m2Piece = safeM2Ctn / safePcsCtn;
    const delivered = round2(cleanPieces * m2Piece);
    const effPiecePrice = (Number(prixParPiece) || 0) > 0 ? Number(prixParPiece) : Math.max(0, Number(prixPerM2) || 0) * m2Piece;
    const piecesDa = round2(cleanPieces * effPiecePrice);
    return {
      requestedM2: delivered,
      marginPercent: 0,
      targetM2WithMargin: delivered,
      cartons: 0,
      loosePieces: cleanPieces,
      deliveredM2: delivered,
      surplusM2: 0,
      totalDa: piecesDa,
      m2PerCarton: safeM2Ctn,
      pcsPerCarton: safePcsCtn,
      m2PerPiece: round2(m2Piece),
      prixParPiece: effPiecePrice,
      piecesTotalDa: piecesDa,
    };
  },

  calculateRoomTilePlan(roomLengthM, roomWidthM, tileLength, tileWidth, tileUnit, m2PerCarton, marginPercent = 0) {
    const cleanRoomL = Math.max(0, Number(roomLengthM) || 0);
    const cleanRoomW = Math.max(0, Number(roomWidthM) || 0);
    const cleanTileL = Math.max(0, Number(tileLength) || 0);
    const cleanTileW = Math.max(0, Number(tileWidth) || 0);
    const cleanM2PerCarton = Math.max(0, Number(m2PerCarton) || 0);
    const cleanMargin = Math.min(50, Math.max(0, Math.trunc(Number(marginPercent) || 0)));

    const totalArea = cleanRoomL * cleanRoomW;
    const targetArea = totalArea * (1 + cleanMargin / 100);
    const tileLM = tileUnit === "cm" ? cleanTileL / 100 : cleanTileL;
    const tileWM = tileUnit === "cm" ? cleanTileW / 100 : cleanTileW;
    const singleTileArea = tileLM * tileWM;

    const tilesNeeded =
      singleTileArea <= 0.00001 || targetArea <= 0.00001
        ? 0
        : Math.max(1, Math.ceil(targetArea / singleTileArea - 1e-9));

    const cartonsNeeded =
      cleanM2PerCarton <= 0.00001 || targetArea <= 0.00001
        ? 0
        : Math.max(1, Math.ceil(targetArea / cleanM2PerCarton - 1e-9));

    const deliveredArea = cartonsNeeded * cleanM2PerCarton;
    const surplusArea = Math.max(0, deliveredArea - totalArea);

    return {
      roomLengthM: round2(cleanRoomL),
      roomWidthM: round2(cleanRoomW),
      totalAreaM2: round2(totalArea),
      marginPercent: cleanMargin,
      targetAreaWithMarginM2: round2(targetArea),
      tileAreaM2: round4(singleTileArea),
      tilesNeeded,
      m2PerCarton: round4(cleanM2PerCarton),
      cartonsNeeded,
      deliveredAreaM2: round2(deliveredArea),
      surplusAreaM2: round2(surplusArea),
    };
  },
};

// --- RBAC Permissions (mirrors PosSeeds.resolveEffectivePermissions) ---

export function defaultPolicyForRole(role) {
  return DEFAULT_ROLE_POLICIES.find((p) => p.roleId === role) || DEFAULT_ROLE_POLICIES[2];
}

export function resolveEffectivePermissions(user, policies = DEFAULT_ROLE_POLICIES) {
  if (!user) {
    return {
      roleId: "vendeur",
      canViewPrixAchat: false,
      canModifyPrices: false,
      canModifyStock: false,
      canEditInvoices: false,
      canDeleteInvoices: false,
      canViewSuppliers: false,
      canViewCaisse: false,
      canManageUsers: false,
      canHideInvoicePrices: false,
      allowedTabs: ["pos", "calculator"],
    };
  }
  const policy = (policies || []).find((p) => p.roleId === user.role) || defaultPolicyForRole(user.role);
  if (user.role === "admin") {
    return {
      roleId: "admin",
      canViewPrixAchat: true,
      canModifyPrices: true,
      canModifyStock: true,
      canEditInvoices: true,
      canDeleteInvoices: true,
      canViewSuppliers: true,
      canViewCaisse: true,
      canManageUsers: true,
      canHideInvoicePrices: true,
      allowedTabs: [...ALL_TABS],
    };
  }
  const policyTabs =
    policy.allowedTabs && policy.allowedTabs.length > 0
      ? policy.allowedTabs
      : user.role === "gerant"
      ? MANAGER_TABS
      : SELLER_TABS;
  const baseUserTabs = user.allowedTabs && user.allowedTabs.length > 0 ? user.allowedTabs : policyTabs;
  const filtered = baseUserTabs.filter((t) => policyTabs.includes(t));
  const resolvedTabs = Array.from(new Set([...filtered, "calculator"]));
  const canViewCost = Boolean(policy.canViewPrixAchat) && Boolean(user.canViewPrixAchat);

  return {
    roleId: user.role,
    canViewPrixAchat: canViewCost,
    canModifyPrices: Boolean(policy.canModifyPrices) && Boolean(user.canModifyPrices),
    canModifyStock: Boolean(policy.canModifyStock) && Boolean(user.canModifyStock),
    canEditInvoices: Boolean(policy.canEditInvoices) && Boolean(user.canEditInvoices),
    canDeleteInvoices: Boolean(policy.canDeleteInvoices) && Boolean(user.canDeleteInvoices),
    canViewSuppliers: Boolean(policy.canViewSuppliers) && Boolean(user.canViewSuppliers),
    canViewCaisse: Boolean(policy.canViewCaisse) && Boolean(user.canViewCaisse),
    canManageUsers: Boolean(policy.canManageUsers) && Boolean(user.canManageUsers),
    canHideInvoicePrices: canViewCost,
    allowedTabs: resolvedTabs.length > 0 ? resolvedTabs : ["pos", "calculator"],
  };
}

// --- Firebase Web Config Paste Parser ---

export function parseFirebaseConfigInput(rawText) {
  const text = String(rawText || "").trim();
  if (!text) return { ok: false, error: "Collez la configuration Firebase Web." };

  let objText = text;
  const braceStart = text.indexOf("{");
  const braceEnd = text.lastIndexOf("}");
  if (braceStart !== -1 && braceEnd > braceStart) {
    objText = text.slice(braceStart, braceEnd + 1);
  }

  let parsed = null;
  try {
    parsed = JSON.parse(objText);
  } catch {
    // Support JS object literal format copied directly from Firebase Console
    try {
      const jsonified = objText
        .replace(/\/\/.*$/gm, "")
        .replace(/\/\*[\s\S]*?\*\//g, "")
        .replace(/,\s*([}\]])/g, "$1")
        .replace(/([{,]\s*)([a-zA-Z0-9_]+)\s*:/g, '$1"$2":');
      parsed = JSON.parse(jsonified);
    } catch {
      return {
        ok: false,
        error: "Format invalide. Copiez le bloc firebaseConfig = { ... } depuis Firebase Console.",
      };
    }
  }

  if (!parsed || typeof parsed !== "object") {
    return { ok: false, error: "Configuration vide ou invalide." };
  }

  const required = ["apiKey", "authDomain", "projectId"];
  const missing = required.filter((k) => !parsed[k] || String(parsed[k]).trim() === "");
  if (missing.length > 0) {
    return { ok: false, error: `Champs manquants : ${missing.join(", ")}` };
  }

  const config = {
    apiKey: String(parsed.apiKey).trim(),
    authDomain: String(parsed.authDomain).trim(),
    projectId: String(parsed.projectId).trim(),
    storageBucket: parsed.storageBucket ? String(parsed.storageBucket).trim() : "",
    messagingSenderId: parsed.messagingSenderId ? String(parsed.messagingSenderId).trim() : "",
    appId: parsed.appId ? String(parsed.appId).trim() : "",
  };

  return {
    ok: true,
    config,
    projectMismatch: config.projectId !== FIREBASE_PROJECT_ID,
  };
}

// --- Strict firestore.rules Payload Builders ---

const clip = (v, max) => String(v ?? "").slice(0, max);
const clipNonEmpty = (v, max, fallback) => {
  const s = clip(v, max).trim();
  return s.length > 0 ? s : clip(fallback, max);
};
const nonNegNum = (v) => Math.max(0, Number(v) || 0);
const numOrZero = (v) => (Number.isFinite(Number(v)) ? Number(v) : 0);

export function buildUserAccountPayload(userId, email, displayName, serverTs, existingCreatedAt = null) {
  return {
    uid: clipNonEmpty(userId, 128, "user"),
    email: email == null ? null : clip(email, 256),
    displayName: displayName == null ? null : clip(displayName, 200),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildProductPayload(product, serverTs, existingCreatedAt = null) {
  const finStr =
    Array.isArray(product.finitions) && product.finitions.length > 0
      ? product.finitions.join(", ")
      : product.finition || "";
  return {
    name: clipNonEmpty(product.name, 200, "Article Sans Nom"),
    usine: clip(product.usine || "", 120),
    dimension: clipNonEmpty(product.dimension, 40, "60/60"),
    m2Carton: Math.max(0, Math.min(100, Number(product.m2Carton ?? product.m2_carton) || 1)),
    pcs: Math.max(0, Math.min(1000, Math.trunc(Number(product.pcs) || 1))),
    prix: nonNegNum(product.prix),
    prixAchat: nonNegNum(product.prixAchat),
    prixGros: nonNegNum(product.prixGros),
    stock: Math.trunc(Number(product.stock) || 0),
    color: clip(product.color || "#94a3b8", 32),
    colorName: clip(product.colorName || "", 80),
    image: clip(product.image || "", 450000),
    finition: clip(finStr, 200),
    choix: clip(product.choix || "1er Choix", 60),
    categorie: clip(product.categorie || "sol", 60),
    description: clip(product.description || "", 1000),
    pricingUnit: product.pricingUnit === "piece" ? "piece" : "carton",
    prixPiece: nonNegNum(product.prixPiece),
    unitsPerPalette: Math.max(0, Math.trunc(Number(product.unitsPerPalette) || 0)),
    hasDuoTone: Boolean(product.hasDuoTone),
    tone1Name: clip(product.tone1Name || "", 80),
    tone1Hex: clip(product.tone1Hex || "", 32),
    tone2Name: clip(product.tone2Name || "", 80),
    tone2Hex: clip(product.tone2Hex || "", 32),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildInvoicePayload(invoice, serverTs, existingCreatedAt = null) {
  const validStatut = ["Payé", "Partiel", "Crédit", "Annulée"].includes(invoice.statut) ? invoice.statut : "Payé";
  return {
    reference: clipNonEmpty(invoice.reference, 60, `CRM-${Date.now()}`),
    date: clipNonEmpty(invoice.date, 60, nowIso()),
    vendeur: clip(invoice.vendeur, 80),
    vendeurTel: clip(invoice.vendeurTel || "", 40),
    magasin: clip(invoice.magasin || "Depot Remchi", 80),
    client: {
      id: invoice.client?.id ? clip(invoice.client.id, 128) : null,
      nom: clipNonEmpty(invoice.client?.nom, 120, "Client Comptoir"),
      tel: clip(invoice.client?.tel || "", 40),
      adresse: clip(invoice.client?.adresse || "", 200),
    },
    articles: (invoice.articles || []).slice(0, 200).map((a) => ({
      id: clip(a.id || makeId("ci"), 128),
      productId: clip(a.productId, 128),
      name: clip(a.name, 160),
      usine: clip(a.usine, 80),
      dimension: clip(a.dimension, 40),
      m2Carton: Math.max(0.01, Number(a.m2Carton) || 1),
      pcs: Math.max(1, Math.trunc(Number(a.pcs) || 1)),
      prixUnitaire: nonNegNum(a.prixUnitaire),
      prixAchat: nonNegNum(a.prixAchat),
      cartons: Math.max(0, Math.trunc(Number(a.cartons) || 0)),
      pieces: Math.max(0, Math.trunc(Number(a.pieces) || 0)),
      m2Total: nonNegNum(a.m2Total),
      sousTotal: nonNegNum(a.sousTotal),
      bain: clip(a.bain || "", 40),
      calibre: clip(a.calibre || "", 40),
      color: clip(a.color || "#94a3b8", 32),
      colorName: clip(a.colorName || "", 80),
      image: clip(a.image || "", 500),
      prixPiece: nonNegNum(a.prixPiece),
      pricingUnit: a.pricingUnit === "piece" ? "piece" : "carton",
    })),
    lignesLibres: (invoice.lignesLibres || []).slice(0, 100).map((l) => ({
      id: clip(l.id || makeId("fl"), 128),
      designation: clip(l.designation, 160),
      quantite: nonNegNum(l.quantite),
      unite: clip(l.unite || "u", 24),
      prixUnitaire: nonNegNum(l.prixUnitaire),
      sousTotal: nonNegNum(l.sousTotal),
    })),
    totalBrut: nonNegNum(invoice.totalBrut),
    remise: nonNegNum(invoice.remise),
    totalNet: nonNegNum(invoice.totalNet),
    montantPaye: nonNegNum(invoice.montantPaye),
    resteAPayer: nonNegNum(invoice.resteAPayer),
    modePaiement: clip(invoice.modePaiement || "Espèces", 40),
    statut: validStatut,
    notes: clip(invoice.notes || "", 500),
    hidePrices: Boolean(invoice.hidePrices),
    whatsappSentBeforePrint: Boolean(invoice.whatsappSentBeforePrint),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildCustomerPayload(customer, serverTs, existingCreatedAt = null) {
  const fav = Boolean(customer.isFavorite ?? customer.favorite);
  return {
    nom: clipNonEmpty(customer.nom, 160, "Client"),
    tel: clip(customer.tel || "", 60),
    adresse: clip(customer.adresse || "", 300),
    dette: nonNegNum(customer.dette),
    totalAchats: nonNegNum(customer.totalAchats),
    tier: clip(customer.tier || "standard", 40),
    isFavorite: fav,
    favorite: fav,
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildSupplierPayload(supplier, serverTs, existingCreatedAt = null) {
  return {
    nom: clipNonEmpty(supplier.nom, 140, "Fournisseur"),
    contact: clip(supplier.contact || "", 120),
    tel: clip(supplier.tel || "", 40),
    adresse: clip(supplier.adresse || "", 200),
    usineRepresentee: clip(supplier.usineRepresentee || "", 80),
    soldeDette: round2(numOrZero(supplier.soldeDette)),
    totalAchats: nonNegNum(supplier.totalAchats),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildSupplierMovementPayload(mov, serverTs, existingCreatedAt = null) {
  return {
    supplierId: sanitizeRuleId(mov.supplierId, "f1"),
    date: clipNonEmpty(mov.date, 60, nowIso()),
    type: mov.type === "achat" ? "achat" : "versement",
    montant: Math.max(0.01, Number(mov.montant) || 0.01),
    motif: clip(mov.motif || "", 300),
    pieceJointeRef: mov.pieceJointeRef ? clip(mov.pieceJointeRef, 120) : null,
    auteur: clip(mov.auteur || "Gérant", 80),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildCaisseMovementPayload(mov, serverTs, existingCreatedAt = null) {
  return {
    date: clipNonEmpty(mov.date, 60, nowIso()),
    type: mov.type === "sortie" ? "sortie" : "entree",
    motif: clip(mov.motif || "", 300),
    montant: Math.max(0.01, Number(mov.montant) || 0.01),
    auteur: clip(mov.auteur || "Gérant", 80),
    referenceFacture: mov.referenceFacture ? clip(mov.referenceFacture, 120) : null,
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildDailyCaisseCountPayload(cnt, serverTs, existingCreatedAt = null) {
  return {
    date: clipNonEmpty(cnt.date, 60, nowIso()),
    magasin: clip(cnt.magasin || "Depot Remchi", 80),
    auteur: clip(cnt.auteur || "Gérant", 80),
    fondOuverture: numOrZero(cnt.fondOuverture),
    ventesEspecesJour: numOrZero(cnt.ventesEspecesJour),
    entreesDiversJour: numOrZero(cnt.entreesDiversJour),
    sortiesJour: numOrZero(cnt.sortiesJour),
    theorique: numOrZero(cnt.theorique),
    compteReel: numOrZero(cnt.compteReel),
    ecart: numOrZero(cnt.ecart),
    notes: clip(cnt.notes || "", 500),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildStaffUserPayload(user, serverTs, existingCreatedAt = null) {
  const role = VALID_ROLES.includes(user.role) ? user.role : "vendeur";
  const isAdmin = role === "admin";
  return {
    name: clipNonEmpty(user.name, 100, "Utilisateur"),
    role,
    pin: clipNonEmpty(user.pin, 12, "0000"),
    magasin: clip(user.magasin || "Depot Remchi", 80),
    allowedTabs: (isAdmin ? ALL_TABS : user.allowedTabs || SELLER_TABS).slice(0, 20).map((t) => String(t)),
    canEditInvoices: isAdmin ? true : Boolean(user.canEditInvoices),
    canDeleteInvoices: isAdmin ? true : Boolean(user.canDeleteInvoices),
    canModifyStock: isAdmin ? true : Boolean(user.canModifyStock),
    canViewSuppliers: isAdmin ? true : Boolean(user.canViewSuppliers),
    canViewCaisse: isAdmin ? true : Boolean(user.canViewCaisse),
    canManageUsers: isAdmin ? true : Boolean(user.canManageUsers),
    active: user.active !== false,
    phone: clip(user.phone || "", 40),
    canViewPrixAchat: isAdmin ? true : Boolean(user.canViewPrixAchat),
    canModifyPrices: isAdmin ? true : Boolean(user.canModifyPrices),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildRolePolicyPayload(policy, serverTs, existingCreatedAt = null) {
  const roleId = VALID_ROLES.includes(policy.roleId) ? policy.roleId : "vendeur";
  const isAdmin = roleId === "admin";
  return {
    roleId,
    displayName: clipNonEmpty(policy.displayName, 80, roleId),
    description: clip(policy.description || "", 300),
    canViewPrixAchat: isAdmin ? true : Boolean(policy.canViewPrixAchat),
    canModifyPrices: isAdmin ? true : Boolean(policy.canModifyPrices),
    canModifyStock: isAdmin ? true : Boolean(policy.canModifyStock),
    canEditInvoices: isAdmin ? true : Boolean(policy.canEditInvoices),
    canDeleteInvoices: isAdmin ? true : Boolean(policy.canDeleteInvoices),
    canViewSuppliers: isAdmin ? true : Boolean(policy.canViewSuppliers),
    canViewCaisse: isAdmin ? true : Boolean(policy.canViewCaisse),
    canManageUsers: isAdmin ? true : Boolean(policy.canManageUsers),
    allowedTabs: (isAdmin ? ALL_TABS : policy.allowedTabs || SELLER_TABS).slice(0, 20).map((t) => String(t)),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildDepotNotificationPayload(notif, serverTs, existingCreatedAt = null) {
  return {
    invoiceId: sanitizeRuleId(notif.invoiceId, "inv_0"),
    reference: clipNonEmpty(notif.reference, 60, "[INFO]"),
    date: clipNonEmpty(notif.date, 60, nowIso()),
    vendeur: clip(notif.vendeur || "", 80),
    magasin: clip(notif.magasin || "", 80),
    client: clip(notif.client || "", 120),
    clientTel: clip(notif.clientTel || "", 40),
    totalNet: nonNegNum(notif.totalNet),
    m2Total: nonNegNum(notif.m2Total),
    cartonsTotal: Math.max(0, Math.trunc(Number(notif.cartonsTotal) || 0)),
    articlesSummary: clip(notif.articlesSummary || "", 1000),
    read: Boolean(notif.read),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildStoreInfoPayload(info, serverTs, existingCreatedAt = null) {
  const mapRecipients = (list) =>
    (list || [])
      .slice(0, 20)
      .map((r) => ({ name: clip(r.name || "", 80), phone: clip(r.phone || "", 40) }));
  return {
    nom: clipNonEmpty(info.nom, 120, "CERAMICA"),
    nomArabe: clip(info.nomArabe || "", 160),
    slogan: clip(info.slogan || "", 200),
    adresse: clip(info.adresse || "", 200),
    tel: clip(info.tel || "", 40),
    tel2: clip(info.tel2 || "", 40),
    email: clip(info.email || "", 160),
    rc: clip(info.rc || "", 80),
    nif: clip(info.nif || "", 80),
    nis: clip(info.nis || "", 80),
    ai: clip(info.ai || "", 80),
    invoiceWaRecipients: mapRecipients(info.invoiceWaRecipients || DEFAULT_INVOICE_WA_RECIPIENTS),
    dispoWaRecipients: mapRecipients(info.dispoWaRecipients || DEFAULT_DISPO_WA_RECIPIENTS),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

export function buildAppSettingsPayload(settings, serverTs, existingCreatedAt = null) {
  return {
    printFormat: clipNonEmpty(settings.printFormat, 16, "A4"),
    a5Density: clipNonEmpty(settings.a5Density, 24, "compact"),
    hideBainTeinteFacture: Boolean(settings.hideBainTeinteFacture ?? true),
    colorTheme: clipNonEmpty(settings.colorTheme, 40, "ceramica_showroom"),
    touchFriendlyMode: Boolean(settings.touchFriendlyMode ?? true),
    activeStore: clipNonEmpty(settings.activeStore, 80, "Depot Remchi"),
    enableSoundAlerts: Boolean(settings.enableSoundAlerts ?? true),
    deviceSellerName: clip(settings.deviceSellerName || "", 80),
    deviceSellerPhone: clip(settings.deviceSellerPhone || "", 40),
    createdAt: existingCreatedAt || serverTs,
    updatedAt: serverTs,
  };
}

// --- Transaction Plan Builders (mirrors PosRepository & PosViewModel) ---

export function itemStockCartons(item) {
  const c = Math.trunc(Number(item.cartons) || 0);
  if (c > 0) return c;
  const p = Math.trunc(Number(item.pieces) || 0);
  if (p > 0) {
    return Math.max(1, Math.ceil(p / Math.max(1, Math.trunc(Number(item.pcs) || 1))));
  }
  return 0;
}

export function computeSaleCommitPlan({
  cart,
  freeLines,
  client,
  remise,
  montantPaye,
  modePaiement,
  notes,
  editingInvoice = null,
  existingInvoicesCount = 0,
  sellerName = "Vendeur",
  sellerPhone = "",
  magasin = "Depot Remchi",
  canModifyPrices = true,
  products = [],
  customers = [],
}) {
  const articles = cart || [];
  const libres = freeLines || [];
  const ceramicTotalBrut = round2(articles.reduce((s, a) => s + nonNegNum(a.sousTotal), 0));
  const freeLinesTotal = round2(libres.reduce((s, l) => s + nonNegNum(l.sousTotal), 0));
  const totalBrut = round2(ceramicTotalBrut + freeLinesTotal);
  const requestedRemise = canModifyPrices ? nonNegNum(remise) : nonNegNum(editingInvoice?.remise);
  const cleanRemise = Math.min(totalBrut, Math.max(0, requestedRemise));
  const totalNet = round2(Math.max(0, totalBrut - cleanRemise));
  const isAutonomousFreeOnly = articles.length === 0 && libres.length > 0;
  const ceramicNet = round2(Math.max(0, ceramicTotalBrut - Math.min(ceramicTotalBrut, cleanRemise)));
  const isCreditMode = modePaiement === "Crédit" || modePaiement === "À Terme" || modePaiement === "Credit" || modePaiement === "A Terme";
  const cleanPaye = isCreditMode ? 0 : Math.min(totalNet, Math.max(0, nonNegNum(montantPaye)));
  const ceramicPaid = isAutonomousFreeOnly ? 0 : round2(Math.min(cleanPaye, ceramicNet));
  const reste = round2(Math.max(0, totalNet - cleanPaye));
  const statut = isCreditMode ? "Crédit" : reste <= 0.01 ? "Payé" : cleanPaye > 0 ? "Partiel" : "Crédit";

  const d = new Date();
  const dateCode =
    String(d.getFullYear()).slice(-2) +
    String(d.getMonth() + 1).padStart(2, "0") +
    String(d.getDate()).padStart(2, "0");
  const seq = String(existingInvoicesCount + 1).padStart(3, "0");
  const now = nowIso();

  // Resolve or auto-create registered customer; NEVER link or carry over debt for Client Comptoir!
  const isWalkInComptoir = isClientComptoir(client);
  let resolvedClient = isWalkInComptoir
    ? { id: null, nom: "Client Comptoir", tel: (client?.tel || "").trim(), adresse: "" }
    : client;
  let updatedCustomer = null;
  let createdCustomer = null;
  if (!isWalkInComptoir && client?.id) {
    const existingCust = customers.find((c) => c.id === client.id);
    if (existingCust && !isClientComptoir(existingCust)) {
      if (editingInvoice && editingInvoice.client?.id === client.id) {
        const debtDelta = reste - nonNegNum(editingInvoice.resteAPayer);
        const totalDelta = totalNet - nonNegNum(editingInvoice.totalNet);
        updatedCustomer = {
          ...existingCust,
          dette: round2(Math.max(0, nonNegNum(existingCust.dette) + debtDelta)),
          totalAchats: round2(Math.max(0, nonNegNum(existingCust.totalAchats) + totalDelta)),
        };
      } else {
        updatedCustomer = {
          ...existingCust,
          dette: round2(nonNegNum(existingCust.dette) + reste),
          totalAchats: round2(nonNegNum(existingCust.totalAchats) + totalNet),
        };
      }
    }
  } else if (!isWalkInComptoir && (client?.nom || "").trim() && (reste > 0.01 || isCreditMode)) {
    const newCustId = makeId("c");
    createdCustomer = {
      id: newCustId,
      nom: client.nom.trim(),
      tel: (client.tel || "").trim(),
      adresse: (client.adresse || "").trim(),
      dette: reste,
      totalAchats: totalNet,
    };
    updatedCustomer = createdCustomer;
    resolvedClient = {
      id: newCustId,
      nom: createdCustomer.nom,
      tel: createdCustomer.tel,
      adresse: createdCustomer.adresse,
    };
  }

  const invoice = editingInvoice
    ? {
        ...editingInvoice,
        vendeur: editingInvoice.vendeur || sellerName,
        vendeurTel: editingInvoice.vendeurTel || sellerPhone,
        magasin: magasin || editingInvoice.magasin || "Depot",
        client: resolvedClient,
        articles,
        lignesLibres: libres,
        totalBrut,
        freeLinesTotal,
        ceramicNet,
        caisseImpactDa: ceramicPaid,
        isAutonomousFreeOnly,
        remise: cleanRemise,
        totalNet,
        montantPaye: cleanPaye,
        resteAPayer: reste,
        modePaiement,
        statut,
        notes: notes || "",
      }
    : {
        id: makeId("inv"),
        reference: `CRM-${dateCode}-${seq}`,
        date: now,
        vendeur: sellerName,
        vendeurTel: sellerPhone,
        magasin,
        client: resolvedClient,
        articles,
        lignesLibres: libres,
        totalBrut,
        freeLinesTotal,
        ceramicNet,
        caisseImpactDa: ceramicPaid,
        isAutonomousFreeOnly,
        remise: cleanRemise,
        totalNet,
        montantPaye: cleanPaye,
        resteAPayer: reste,
        modePaiement,
        statut,
        notes: notes || "",
        hidePrices: false,
        printMode: "complet",
        whatsappSentBeforePrint: false,
      };

  // Compute stock deltas (Plinthes, Frises & Articles Libres NEVER deduct stock; stock never goes < 0)
  const stockDeltas = {};
  const prodById = new Map((products || []).map((p) => [p.id, p]));
  if (editingInvoice) {
    for (const oldItem of editingInvoice.articles || []) {
      const refProd = prodById.get(oldItem.productId) || oldItem;
      if (isNoStockTrackedProduct(refProd)) continue;
      const c = itemStockCartons(oldItem);
      if (oldItem.productId && c > 0) {
        stockDeltas[oldItem.productId] = (stockDeltas[oldItem.productId] || 0) + c;
      }
    }
  }
  for (const newItem of articles) {
    const refProd = prodById.get(newItem.productId) || newItem;
    if (isNoStockTrackedProduct(refProd)) continue;
    const c = itemStockCartons(newItem);
    if (newItem.productId && c > 0) {
      stockDeltas[newItem.productId] = (stockDeltas[newItem.productId] || 0) - c;
    }
  }

  // Caisse movement ONLY for catalog articles (Articles Libres are autonomous & NEVER touch caisse)
  let caisseMovement = null;
  const prevCaisseImpact = editingInvoice
    ? nonNegNum(
        editingInvoice.caisseImpactDa !== undefined
          ? editingInvoice.caisseImpactDa
          : editingInvoice.isAutonomousFreeOnly
          ? 0
          : editingInvoice.montantPaye
      )
    : 0;
  const paymentDelta = editingInvoice ? round2(ceramicPaid - prevCaisseImpact) : ceramicPaid;
  if (paymentDelta > 0) {
    caisseMovement = {
      id: makeId("caisse"),
      date: now,
      type: "entree",
      magasin: invoice.magasin || "Depot",
      motif: editingInvoice
        ? `Complément Facture #${invoice.reference} (${invoice.client.nom})`
        : `Vente Facture #${invoice.reference} (${invoice.client.nom})`,
      montant: paymentDelta,
      auteur: invoice.vendeur || sellerName,
      referenceFacture: invoice.reference,
    };
  }

  const m2Total = round2(articles.reduce((s, a) => s + nonNegNum(a.m2Total), 0));
  const cartonsTotal = articles.reduce((s, a) => s + Math.max(0, Math.trunc(Number(a.cartons) || 0)), 0);
  const summaryParts = [
    ...articles.map((a) => `${a.name} (${a.cartons} crt / ${formatM2(a.m2Total)} m²)`),
    ...libres.map((l) => `${l.designation} (x${l.quantite} — Libre)`),
  ];

  const mainNotification = {
    id: makeId("notif"),
    invoiceId: invoice.id,
    reference: (editingInvoice ? `[MODIF] ${invoice.reference}` : `[VENTE] ${invoice.reference}`).slice(0, 60),
    date: now,
    vendeur: invoice.vendeur,
    magasin: invoice.magasin,
    client: invoice.client.nom,
    clientTel: invoice.client.tel || "",
    totalNet: invoice.totalNet,
    m2Total,
    cartonsTotal,
    articlesSummary: summaryParts.join(" • ").slice(0, 980),
    read: false,
  };

  const extraNotifications = [];

  return {
    invoice,
    stockDeltas,
    updatedCustomer,
    createdCustomer,
    caisseMovement,
    notifications: [mainNotification, ...extraNotifications],
    isEdit: Boolean(editingInvoice),
  };
}

export function computeDeleteInvoicePlan({ invoice, actorName = "Admin", customers = [] }) {
  const alreadyCancelled =
    String(invoice?.statut || "").toLowerCase().startsWith("annul") ||
    Boolean(invoice?.isDevis);
  const restoredStockDeltas = {};
  if (!alreadyCancelled) {
    for (const item of invoice.articles || []) {
      const c = itemStockCartons(item);
      if (item.productId && c > 0) {
        restoredStockDeltas[item.productId] = (restoredStockDeltas[item.productId] || 0) + c;
      }
    }
  }
  let updatedCustomer = null;
  if (!alreadyCancelled && invoice.client?.id && !isClientComptoir(invoice.client)) {
    const existingCust = customers.find((c) => c.id === invoice.client.id);
    if (existingCust && !isClientComptoir(existingCust)) {
      updatedCustomer = {
        ...existingCust,
        dette: round2(Math.max(0, nonNegNum(existingCust.dette) - nonNegNum(invoice.resteAPayer))),
        totalAchats: round2(Math.max(0, nonNegNum(existingCust.totalAchats) - nonNegNum(invoice.totalNet))),
      };
    }
  }
  const m2Total = round2((invoice.articles || []).reduce((s, a) => s + nonNegNum(a.m2Total), 0));
  const cartonsTotal = (invoice.articles || []).reduce(
    (s, a) => s + Math.max(0, Math.trunc(Number(a.cartons) || 0)),
    0
  );
  const notification = {
    id: makeId("notif"),
    invoiceId: sanitizeRuleId(invoice.id, "del_inv"),
    reference: `[SUPPR] ${invoice.reference}`.slice(0, 60),
    date: nowIso(),
    vendeur: String(actorName || "Admin").slice(0, 80),
    magasin: String(invoice.magasin || "").slice(0, 80),
    client: String(invoice.client?.nom || "").slice(0, 120),
    clientTel: String(invoice.client?.tel || "").slice(0, 40),
    totalNet: nonNegNum(invoice.totalNet),
    m2Total,
    cartonsTotal,
    articlesSummary: `Facture #${invoice.reference} supprimée par ${actorName}${alreadyCancelled ? "" : " (Stock restitué)"}`.slice(0, 980),
    read: false,
  };
  return { restoredStockDeltas, updatedCustomer, notification, alreadyCancelled };
}

// --- Casaceram Shade-Aware Ceramic Color Palette & Intelligent Cascading Facets ---

export const CASACERAM_COLOR_SPECS = [
  { key: "blanc", label: "Blanc", aliases: ["blanc", "blanche", "white", "bianco", "ivoire"], cardBg: "#F1F5F9", cardBorder: "#CBD5E1", railColor: "#94A3B8", isLightCard: true, sortOrder: 1 },
  { key: "creme", label: "Crème", aliases: ["creme", "cream", "crema", "vanille"], cardBg: "#F5ECD7", cardBorder: "#D4BE8D", railColor: "#C5A86E", isLightCard: true, sortOrder: 2 },
  { key: "beige", label: "Beige", aliases: ["beige", "sable", "sand", "camel", "perla"], cardBg: "#E3C79D", cardBorder: "#C29E6B", railColor: "#B38A52", isLightCard: true, sortOrder: 3 },
  { key: "mouchete", label: "Moucheté", aliases: ["mouchete", "mouchetee", "terrazzo", "granito", "tachete"], cardBg: "#D8CEC1", cardBorder: "#A69884", railColor: "#8C7D68", isLightCard: true, sortOrder: 4 },
  { key: "jaune", label: "Jaune", aliases: ["jaune", "yellow", "citron", "moutarde", "ocre"], cardBg: "#FCE488", cardBorder: "#D99E08", railColor: "#CA8A04", isLightCard: true, sortOrder: 5 },
  { key: "dore", label: "Doré", aliases: ["dore", "doree", "gold", "or", "golden"], cardBg: "#EEC968", cardBorder: "#C88A09", railColor: "#B45309", isLightCard: true, sortOrder: 6 },
  { key: "marron", label: "Marron", aliases: ["marron", "brown", "chocolat", "wenge", "noyer", "bois", "miel", "tabac", "cacao", "caramel", "taupe"], cardBg: "#4F2B16", cardBorder: "#D98A4E", railColor: "#D98A4E", isLightCard: false, sortOrder: 7 },
  { key: "gris", label: "Gris", aliases: ["gris", "grise", "grey", "gray", "anthracite", "argent", "silver", "ciment", "beton", "plomb"], cardBg: "#3B4759", cardBorder: "#94A3B8", railColor: "#94A3B8", isLightCard: false, sortOrder: 8 },
  { key: "noir", label: "Noir", aliases: ["noir", "noire", "black", "nero", "ebene", "charbon"], cardBg: "#0B1120", cardBorder: "#64748B", railColor: "#94A3B8", isLightCard: false, sortOrder: 9 },
  { key: "bleu", label: "Bleu", aliases: ["bleu", "bleue", "blue", "azul", "marine", "turquoise", "cyan", "petrole"], cardBg: "#0E376B", cardBorder: "#38BDF8", railColor: "#38BDF8", isLightCard: false, sortOrder: 10 },
  { key: "vert", label: "Vert", aliases: ["vert", "verte", "green", "verde", "olive", "emeraude", "menthe"], cardBg: "#0F4A2D", cardBorder: "#4ADE80", railColor: "#4ADE80", isLightCard: false, sortOrder: 11 },
  { key: "rouge", label: "Rouge", aliases: ["rouge", "red", "bordeaux", "grenat", "terracotta", "corail", "brique"], cardBg: "#6A1420", cardBorder: "#F87171", railColor: "#F87171", isLightCard: false, sortOrder: 12 },
  { key: "rose", label: "Rose", aliases: ["rose", "pink", "saumon", "fuchsia"], cardBg: "#6B1A48", cardBorder: "#F472B6", railColor: "#F472B6", isLightCard: false, sortOrder: 13 },
  { key: "mauve", label: "Mauve", aliases: ["mauve", "violet", "violette", "purple", "lilas", "prune"], cardBg: "#451B6E", cardBorder: "#C084FC", railColor: "#C084FC", isLightCard: false, sortOrder: 14 },
];

const SHADE_OVERRIDES = {
  beige: {
    clair: { label: "Beige Clair", cardBg: "#F6E9D2", cardBorder: "#D6BC92", railColor: "#C9A978", isLightCard: true },
    fonce: { label: "Beige Foncé", cardBg: "#7D5933", cardBorder: "#D9B07E", railColor: "#D9B07E", isLightCard: false },
  },
  gris: {
    clair: { label: "Gris Clair", cardBg: "#CBD5E1", cardBorder: "#94A3B8", railColor: "#64748B", isLightCard: true },
    fonce: { label: "Gris Foncé", cardBg: "#1E293B", cardBorder: "#94A3B8", railColor: "#94A3B8", isLightCard: false },
  },
  marron: {
    clair: { label: "Marron Clair", cardBg: "#9A5B2C", cardBorder: "#F0B98B", railColor: "#E59F67", isLightCard: false },
    fonce: { label: "Marron Foncé", cardBg: "#361A0A", cardBorder: "#D98A4E", railColor: "#D98A4E", isLightCard: false },
  },
  bleu: {
    clair: { label: "Bleu Clair", cardBg: "#0284C7", cardBorder: "#7DD3FC", railColor: "#7DD3FC", isLightCard: false },
    fonce: { label: "Bleu Foncé", cardBg: "#0A234E", cardBorder: "#38BDF8", railColor: "#38BDF8", isLightCard: false },
  },
  vert: {
    clair: { label: "Vert Clair", cardBg: "#15803D", cardBorder: "#86EFAC", railColor: "#86EFAC", isLightCard: false },
    fonce: { label: "Vert Foncé", cardBg: "#082F1B", cardBorder: "#4ADE80", railColor: "#4ADE80", isLightCard: false },
  },
  rose: {
    clair: { label: "Rose Clair", cardBg: "#FBCFE8", cardBorder: "#EC4899", railColor: "#DB2777", isLightCard: true },
    fonce: { label: "Rose Foncé", cardBg: "#6B1A48", cardBorder: "#F472B6", railColor: "#F472B6", isLightCard: false },
  },
  creme: {
    clair: { label: "Crème Clair", cardBg: "#FAF4E6", cardBorder: "#DEC89A", railColor: "#C5A86E", isLightCard: true },
    fonce: { label: "Crème Foncé", cardBg: "#9C7E4C", cardBorder: "#E6CFA0", railColor: "#E6CFA0", isLightCard: false },
  },
};

export function normalizeTextFr(value) {
  return String(value || "")
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9/]+/g, " ")
    .trim();
}

export function normalizeFinitionLabel(raw) {
  const n = normalizeTextFr(raw);
  if (!n) return "";
  if (n.includes("extra") && n.includes("poli")) return "Extra Polie";
  if (n.includes("semi") && n.includes("mat")) return "Semi-Mat";
  if (n.includes("rectif")) return "Rectifié";
  if (n.includes("brill")) return "Brillant";
  if (n.includes("liss")) return "Lisse";
  if (n.includes("poli")) return "Polie";
  if (n.includes("relief")) return "Relief";
  if (n === "3d" || n.includes(" 3d")) return "3D";
  if (n.includes("facad")) return "Façade";
  if (n === "mat") return "Mat";
  const clean = String(raw || "").trim();
  return clean ? clean.charAt(0).toUpperCase() + clean.slice(1) : "";
}

export function parseProductFinitions(product) {
  if (!product) return [];
  const rawTokens = [];
  if (Array.isArray(product.finitions)) {
    rawTokens.push(...product.finitions);
  }
  if (product.finition) {
    rawTokens.push(...String(product.finition).split(/[,+&|;/]+/));
  }
  const out = [];
  const seen = new Set();
  for (const tok of rawTokens) {
    const lbl = normalizeFinitionLabel(tok);
    if (!lbl) continue;
    const key = normalizeTextFr(lbl);
    if (!seen.has(key)) {
      seen.add(key);
      out.push(lbl);
    }
  }
  return out;
}

export function normalizeDimensionKey(dimension) {
  const raw = String(dimension || "").trim();
  if (!raw) return "";
  const m = raw.match(/(\d+(?:[.,]\d+)?)\s*[×xX*\/]\s*(\d+(?:[.,]\d+)?)/);
  if (m) {
    return `${m[1].replace(",", ".")}×${m[2].replace(",", ".")}`;
  }
  return normalizeTextFr(raw).replace(/\s+/g, "");
}

export function isSafeImageDataUrl(src) {
  const s = String(src || "").trim();
  if (!s) return false;
  if (/^data:image\/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=\s]+$/i.test(s)) return true;
  if (/^(\.\/|\/)?assets\/[A-Za-z0-9._/-]+\.(png|jpg|jpeg|webp)$/i.test(s)) return true;
  return false;
}

export function isMotifProduct(product) {
  if (!product) return false;
  const n = normalizeTextFr(`${product.name || ""} ${product.categorie || ""} ${product.description || ""}`);
  return n.includes("motif") || n.includes("decor");
}

export function isTile120x60(dimension) {
  const d = normalizeDimensionKey(dimension);
  return d === "120×60" || d === "60×120" || /120\s*[×x\/]\s*60|60\s*[×x\/]\s*120/i.test(String(dimension || ""));
}

export function isLargeFormatPieceDimension(dimension) {
  const d = normalizeDimensionKey(dimension);
  return (
    d === "120×60" ||
    d === "60×120" ||
    d === "80×80" ||
    d === "90×90" ||
    /120\s*[×x\/]\s*60|60\s*[×x\/]\s*120|80\s*[×x\/]\s*80|90\s*[×x\/]\s*90/i.test(String(dimension || ""))
  );
}

export function isAccessoryProduct(product) {
  if (!product) return false;
  const cat = normalizeTextFr(product.categorie || "");
  if (cat === "plinthe" || cat === "frise" || cat === "courdon" || cat === "listel") return true;
  const n = normalizeTextFr(`${product.name || ""} ${product.categorie || ""} ${product.dimension || ""}`);
  const dim = normalizeDimensionKey(product.dimension || "");
  return (
    n.includes("plinthe") ||
    n.includes("pleinthe") ||
    n.includes("frise") ||
    n.includes("frize") ||
    n.includes("friza") ||
    n.includes("courdon") ||
    n.includes("cordon") ||
    n.includes("listel") ||
    n.includes("baguette") ||
    dim === "8×60" ||
    dim === "8×45" ||
    dim === "8×33" ||
    dim === "9×45" ||
    dim === "10×60" ||
    dim === "2×60" ||
    dim === "3×60" ||
    dim === "2×30"
  );
}

export function isNoStockTrackedProduct(product) {
  return isAccessoryProduct(product);
}

export function isPieceOnlyProduct(product) {
  if (!product) return false;
  // Plinthe 8/45 & 9/45 are sold by carton (20 pcs/crt, default 800 DA), NEVER forced to piece
  if (isPlintheCartonDimension(product.dimension)) return false;
  if (String(product.pricingUnit || "").toLowerCase() === "piece") return true;
  if (isLargeFormatPieceDimension(product.dimension)) return true;
  if (isAccessoryProduct(product)) return true;
  if (isMotifProduct(product)) return true;
  const n = normalizeTextFr(`${product.name || ""} ${product.categorie || ""}`);
  return (
    n.includes("marche") ||
    n.includes("contre marche")
  );
}

export function canonicalDesktopUsine(raw) {
  const norm = normalizeTextFr(raw);
  if (!norm) return "";
  if (
    norm === "nest" ||
    norm === "divers" ||
    norm.includes("plinthe") ||
    norm.includes("pleinthe") ||
    norm.includes("frise") ||
    norm.includes("courdon") ||
    norm.includes("accessoire") ||
    norm === "n/a" ||
    norm === "autre"
  ) {
    return "";
  }
  if (norm === "fcm" || norm === "fcm maleh" || norm === "fc maleh" || norm === "fcm el maleh") {
    return "FCM";
  }
  return String(raw || "").trim().toUpperCase();
}

export function resolveDesktopTileColorSpec(product) {
  const rawName = normalizeTextFr(product?.name || "");
  const rawColor = normalizeTextFr(product?.colorName || "");
  const hay = ` ${rawName} ${rawColor} `;
  let baseSpec = null;
  for (const spec of CASACERAM_COLOR_SPECS) {
    for (const alias of spec.aliases) {
      if (hay.includes(` ${alias} `)) {
        baseSpec = spec;
        break;
      }
    }
    if (baseSpec) break;
  }
  if (!baseSpec) return null;

  const isFonce =
    hay.includes(" fonce ") ||
    hay.includes(" foncee ") ||
    hay.includes(" dark ") ||
    hay.includes(" profond ") ||
    hay.includes(" anthracite ") ||
    hay.includes(" intenso ") ||
    hay.includes(" b/f ") ||
    hay.includes(" g/f ") ||
    hay.includes(" f ");
  const isClair =
    !isFonce &&
    (hay.includes(" clair ") ||
      hay.includes(" claire ") ||
      hay.includes(" light ") ||
      hay.includes(" pale ") ||
      hay.includes(" b/c ") ||
      hay.includes(" g/c ") ||
      hay.includes(" c "));

  const override = SHADE_OVERRIDES[baseSpec.key]?.[isFonce ? "fonce" : isClair ? "clair" : ""];
  if (override) {
    return {
      ...baseSpec,
      ...override,
      baseLabel: baseSpec.label,
      shade: isFonce ? "fonce" : "clair",
    };
  }
  return { ...baseSpec, baseLabel: baseSpec.label, shade: "normal" };
}

export function computeDesktopCascadingFacets(
  products,
  { search = "", usine = "Toutes", dimension = "Toutes", color = "Toutes", finitions = [], finition = "Toutes", motifOnly = false }
) {
  const q = normalizeTextFr(search);
  const qTokens = q ? q.split(" ").filter(Boolean) : [];
  const targetDimKey = dimension !== "Toutes" ? normalizeDimensionKey(dimension) : "";
  const selectedFins = Array.isArray(finitions) && finitions.length > 0
    ? finitions.map((f) => normalizeFinitionLabel(f)).filter(Boolean)
    : finition && finition !== "Toutes"
    ? [normalizeFinitionLabel(finition)].filter(Boolean)
    : [];

  const matchesBase = (p, skip) => {
    if (motifOnly && !isMotifProduct(p)) return false;
    const pFins = parseProductFinitions(p);
    if (qTokens.length > 0) {
      const dimSlash = String(p.dimension || "").replace(/[×xX]/g, "/");
      const hay = normalizeTextFr(
        `${p.name} ${p.usine} ${p.dimension} ${dimSlash} ${p.colorName || ""} ${p.categorie || ""} ${pFins.join(" ")}`
      );
      if (!qTokens.every((tok) => hay.includes(tok))) return false;
    }
    const pUsine = isAccessoryProduct(p) ? "" : canonicalDesktopUsine(p.usine);
    if (skip !== "usine" && usine !== "Toutes") {
      if (usine === "ACCESSOIRES") {
        if (!isAccessoryProduct(p)) return false;
      } else if (pUsine !== canonicalDesktopUsine(usine)) {
        return false;
      }
    }
    if (skip !== "dimension" && targetDimKey) {
      const pDimKey = normalizeDimensionKey(p.dimension);
      const pNameDim = normalizeDimensionKey(p.name);
      if (pDimKey !== targetDimKey && !pNameDim.includes(targetDimKey)) return false;
    }
    if (skip !== "color" && color !== "Toutes") {
      const spec = resolveDesktopTileColorSpec(p);
      if (!spec || (spec.baseLabel !== color && spec.label !== color)) return false;
    }
    if (skip !== "finition" && selectedFins.length > 0) {
      const pFinKeys = new Set(pFins.map((f) => normalizeTextFr(f)));
      const matchesAll = selectedFins.every((req) => {
        const rk = normalizeTextFr(req);
        if (pFinKeys.has(rk)) return true;
        if (rk === "rectifie poli" && pFinKeys.has("rectifie") && pFinKeys.has("poli")) return true;
        if ((rk === "rectifie" || rk === "poli") && pFinKeys.has("rectifie poli")) return true;
        return false;
      });
      if (!matchesAll) return false;
    }
    return true;
  };

  // Canonical sets (deduplicating 30/60 vs 30×60)
  const usineCounts = new Map();
  const dimByKey = new Map();
  const dimCounts = new Map();
  let accessoryCount = 0;

  const baseForFacets = products.filter((p) => {
    if (motifOnly && !isMotifProduct(p)) return false;
    return true;
  });

  for (const p of baseForFacets) {
    if (isAccessoryProduct(p)) {
      accessoryCount += 1;
    } else {
      const u = canonicalDesktopUsine(p.usine);
      if (u) usineCounts.set(u, (usineCounts.get(u) || 0) + 1);
    }
    const dk = normalizeDimensionKey(p.dimension);
    if (dk) {
      if (!dimByKey.has(dk)) dimByKey.set(dk, dk);
      dimCounts.set(dk, (dimCounts.get(dk) || 0) + 1);
    }
  }
  // Seed all 18 factory tokens + factory-scoped dimension tokens so jetons are always ready
  for (const uTok of FACTORY_TOKENS_ORDER) {
    if (!usineCounts.has(uTok)) usineCounts.set(uTok, 0);
  }
  const activeFactoryDims = usine !== "Toutes" && usine !== "ACCESSOIRES"
    ? dimensionsForFactoryToken(usine)
    : [];
  if (activeFactoryDims.length > 0) {
    dimByKey.clear();
    dimCounts.clear();
    for (const dRaw of activeFactoryDims) {
      const dk = normalizeDimensionKey(dRaw);
      if (dk && !dimByKey.has(dk)) {
        dimByKey.set(dk, dk);
        dimCounts.set(dk, 0);
      }
    }
    for (const p of baseForFacets) {
      if (canonicalDesktopUsine(p.usine) === canonicalDesktopUsine(usine)) {
        const dk = normalizeDimensionKey(p.dimension);
        if (dk) {
          dimByKey.set(dk, dk);
          dimCounts.set(dk, (dimCounts.get(dk) || 0) + 1);
        }
      }
    }
  } else {
    for (const dimsList of Object.values(FACTORY_DIMENSIONS_MATRIX)) {
      for (const dRaw of dimsList) {
        const dk = normalizeDimensionKey(dRaw);
        if (dk && !dimByKey.has(dk)) {
          dimByKey.set(dk, dk);
          dimCounts.set(dk, 0);
        }
      }
    }
    for (const p of products) {
      if (!isAccessoryProduct(p)) {
        const u = canonicalDesktopUsine(p.usine);
        if (u && !usineCounts.has(u)) usineCounts.set(u, 0);
      }
      const dk = normalizeDimensionKey(p.dimension);
      if (dk && !dimByKey.has(dk)) {
        dimByKey.set(dk, dk);
        dimCounts.set(dk, 0);
      }
    }
  }

  const allFinsOrdered = [...FINISH_OPTIONS.map((f) => f.label)];
  const allFinsSeen = new Set(allFinsOrdered.map((f) => normalizeTextFr(f)));
  for (const p of products) {
    for (const f of parseProductFinitions(p)) {
      const k = normalizeTextFr(f);
      if (k && !allFinsSeen.has(k)) {
        allFinsSeen.add(k);
        allFinsOrdered.push(f);
      }
    }
  }

  const matchesQueryText = (label) => {
    if (qTokens.length === 0) return false;
    const normLbl = normalizeTextFr(String(label || "").replace(/[×xX]/g, "/"));
    const normLblRaw = normalizeTextFr(String(label || ""));
    return qTokens.some(
      (tok) =>
        tok.length >= 2 &&
        (normLbl.includes(tok) || normLblRaw.includes(tok) || tok.includes(normLblRaw))
    );
  };

  const rawUsines = Array.from(usineCounts.keys()).sort((a, b) => {
    const am = matchesQueryText(a) ? 0 : 1;
    const bm = matchesQueryText(b) ? 0 : 1;
    if (am !== bm) return am - bm;
    return a.localeCompare(b, "fr");
  });
  const usines = ["Toutes", ...rawUsines, ...(accessoryCount > 0 ? ["ACCESSOIRES"] : [])];

  const rawDims = Array.from(dimByKey.values()).sort((a, b) => {
    const am = matchesQueryText(a) ? 0 : 1;
    const bm = matchesQueryText(b) ? 0 : 1;
    if (am !== bm) return am - bm;
    return a.localeCompare(b, "fr", { numeric: true });
  });
  const dims = ["Toutes", ...rawDims];

  const colorPool = products.filter((p) => matchesBase(p, "color"));
  const colorSet = new Set();
  const orderedColors = [];
  const pushColorLabel = (lbl) => {
    const clean = String(lbl || "").trim();
    if (!clean) return;
    const k = normalizeTextFr(clean);
    if (!k || colorSet.has(k)) return;
    colorSet.add(k);
    orderedColors.push(clean);
  };
  for (const c of POS_COLOR_OPTIONS) pushColorLabel(c.label);
  for (const p of colorPool) {
    if (p.colorName) pushColorLabel(p.colorName);
    if (p.hasDuoTone) {
      if (p.tone1Name) pushColorLabel(p.tone1Name);
      if (p.tone2Name) pushColorLabel(p.tone2Name);
    }
  }
  const rawColors = orderedColors.sort((a, b) => {
    const am = matchesQueryText(a) ? 0 : 1;
    const bm = matchesQueryText(b) ? 0 : 1;
    return am - bm;
  });
  const colors = ["Toutes", ...rawColors];

  const availableFinitions = [...allFinsOrdered].sort((a, b) => {
    const am = matchesQueryText(a) ? 0 : 1;
    const bm = matchesQueryText(b) ? 0 : 1;
    return am - bm;
  });

  const filtered = products.filter((p) => matchesBase(p, null));

  // Build unified Smart Jetons bar (sticky single row) where search matches ALWAYS jump to index 0!
  const smartChips = [];
  const pushChip = (chip) => {
    if (!smartChips.some((c) => c.kind === chip.kind && c.value === chip.value)) {
      smartChips.push(chip);
    }
  };

  // 1) Matched chips from search (e.g. typing "bati" pins 🏭 BATI right at position 0!)
  if (qTokens.length > 0) {
    for (const u of rawUsines) {
      if (matchesQueryText(u)) {
        pushChip({ kind: "usine", value: u, label: u, icon: "🏭", matched: true, active: usine === u, count: usineCounts.get(u) || 0 });
      }
    }
    if (matchesQueryText("plinthe frise courdon accessoire") && accessoryCount > 0) {
      pushChip({ kind: "usine", value: "ACCESSOIRES", label: "Accessoires", icon: "🧰", matched: true, active: usine === "ACCESSOIRES", count: accessoryCount });
    }
    for (const d of rawDims) {
      if (matchesQueryText(d)) {
        pushChip({ kind: "dim", value: d, label: d, icon: "📐", matched: true, active: targetDimKey === normalizeDimensionKey(d), count: dimCounts.get(d) || 0 });
      }
    }
    for (const f of availableFinitions) {
      if (matchesQueryText(f)) {
        pushChip({ kind: "fin", value: f, label: f, icon: "✨", matched: true, active: selectedFins.includes(f) });
      }
    }
    for (const c of rawColors) {
      if (matchesQueryText(c)) {
        const cSpec = CASACERAM_COLOR_SPECS.find((s) => s.label === c);
        pushChip({ kind: "color", value: c, label: c, icon: "🎨", dot: cSpec?.cardBg, matched: true, active: color === c });
      }
    }
  }

  // 2) Active filter chips stay pinned right after matched chips
  if (usine !== "Toutes") {
    pushChip({
      kind: "usine",
      value: usine,
      label: usine === "ACCESSOIRES" ? "Accessoires" : usine,
      icon: usine === "ACCESSOIRES" ? "🧰" : "🏭",
      matched: false,
      active: true,
    });
  }
  if (dimension !== "Toutes") {
    pushChip({ kind: "dim", value: dimension, label: dimension, icon: "📐", matched: false, active: true });
  }
  for (const f of selectedFins) {
    pushChip({ kind: "fin", value: f, label: f, icon: "✨", matched: false, active: true });
  }
  if (color !== "Toutes") {
    const cSpec = CASACERAM_COLOR_SPECS.find((s) => s.label === color);
    pushChip({ kind: "color", value: color, label: color, icon: "🎨", dot: cSpec?.cardBg, matched: false, active: true });
  }

  // 3) Top frequent Usines & Dimensions for instant 1-tap access
  const topUsines = [...rawUsines].sort((a, b) => (usineCounts.get(b) || 0) - (usineCounts.get(a) || 0));
  for (const u of topUsines) {
    pushChip({ kind: "usine", value: u, label: u, icon: "🏭", matched: false, active: usine === u, count: usineCounts.get(u) || 0 });
  }
  if (accessoryCount > 0) {
    pushChip({ kind: "usine", value: "ACCESSOIRES", label: "Accessoires", icon: "🧰", matched: false, active: usine === "ACCESSOIRES", count: accessoryCount });
  }
  const topDims = [...rawDims].sort((a, b) => (dimCounts.get(b) || 0) - (dimCounts.get(a) || 0));
  for (const d of topDims.slice(0, 10)) {
    pushChip({ kind: "dim", value: d, label: d, icon: "📐", matched: false, active: targetDimKey === normalizeDimensionKey(d), count: dimCounts.get(d) || 0 });
  }

  return { usines, dims, colors, finitions: availableFinitions, smartChips, filtered };
}

// --- Robust French/Decimal Number Parser & Guided Article Libre Designation ---

export function parseFrNumber(value, fallback = 0) {
  if (typeof value === "number") return Number.isFinite(value) ? value : fallback;
  const cleaned = String(value ?? "")
    .trim()
    .replace(/\s+/g, "")
    .replace(/,/g, ".");
  if (!cleaned) return fallback;
  const n = Number(cleaned);
  return Number.isFinite(n) ? n : fallback;
}

export function formatProductDesignationStrict({
  dimension = "",
  usine = "",
  modelName = "",
  name = "",
  colorName = "",
  finitions = [],
  finition = "",
  categorie = "",
  isAccessory = false,
}) {
  const accFlag =
    Boolean(isAccessory) ||
    ["plinthe", "frise", "courdon"].includes(String(categorie || "").toLowerCase());
  let rawModel = String(modelName || name || "").trim();
  const hasCc = /(^|[\s•/-])c\.?c\.?($|[\s•/-])/i.test(rawModel);
  rawModel = rawModel.replace(/(^|\s)c\.?c\.?(?=\s|$)/gi, " ").replace(/\s+/g, " ").trim();

  const dim = String(dimension || "").trim().replace(/[×xX]/g, "/");
  const u = accFlag ? "" : canonicalDesktopUsine(usine);
  const col = String(colorName || "").trim();
  const finsList = Array.isArray(finitions) && finitions.length > 0
    ? finitions.map((f) => normalizeFinitionLabel(f) || String(f || "").trim()).filter(Boolean)
    : String(finition || "")
        .split(/[,/+]/)
        .map((f) => normalizeFinitionLabel(f) || String(f || "").trim())
        .filter(Boolean);
  const finStr = accFlag ? "" : finsList.join(" ");

  // Strip already-embedded dim / usine / color / finition tokens from rawModel to enforce strict order
  let cleanModel = rawModel;
  const stripToken = (text, token) => {
    const t = String(token || "").trim();
    if (!t) return text;
    const escRe = t.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
    return text.replace(new RegExp(`(^|\\s)${escRe}(?=\\s|$)`, "gi"), " ").replace(/\s+/g, " ").trim();
  };
  if (dim) {
    cleanModel = stripToken(cleanModel, dim);
    cleanModel = stripToken(cleanModel, dim.replace(/\//g, "x"));
    cleanModel = stripToken(cleanModel, dim.replace(/\//g, "×"));
  }
  if (u) cleanModel = stripToken(cleanModel, u);
  if (col) cleanModel = stripToken(cleanModel, col);
  for (const fl of finsList) cleanModel = stripToken(cleanModel, fl);

  // Strict Casaceram 1.1 order: Dimension -> Usine -> Nom article -> Couleur -> Finition -> CC
  const parts = [];
  if (dim) parts.push(dim);
  if (u) parts.push(u);
  if (cleanModel) parts.push(cleanModel);
  if (col) parts.push(col);
  if (finStr) parts.push(finStr);
  if (hasCc) parts.push("CC");

  return parts.join(" ").replace(/\s+/g, " ").trim() || rawModel;
}

export function buildGuidedFreeDesignation({ dimension = "", usine = "", modelName = "", finitions = [], colorName = "" }) {
  return formatProductDesignationStrict({
    dimension,
    usine,
    modelName,
    colorName,
    finitions,
    isAccessory: false,
  });
}

// --- Plinthe & Motif Generators (Strictly Conditional by Dimension) ---

export function resolvePlintheDimForProduct(dimension, explicitDim = "") {
  const allowed = resolveAllowedPlintheDimsForDimension(dimension);
  if (allowed.length === 0) return "";
  if (explicitDim && allowed.includes(explicitDim)) return explicitDim;
  return allowed[0];
}

export function buildAssociatedDdsPlinthe(product, explicitPlintheDim = "") {
  if (!product) return null;
  const cat = normalizeTextFr(product.categorie || "");
  const normName = normalizeTextFr(product.name || "");

  const isExplicitNonPlinthe =
    cat === "plinthe" ||
    cat === "frise" ||
    cat === "courdon" ||
    cat === "motif" ||
    cat === "divers" ||
    normName.includes("plinthe") ||
    normName.includes("pleinthe") ||
    normName.includes("frise") ||
    normName.includes("frize") ||
    normName.includes("courdon") ||
    normName.includes("motif");

  if (isExplicitNonPlinthe) return null;

  // Strict rule: 8/60 ONLY for 60/60; 8/45 & 9/45 ONLY for 45/45
  const plintheDim = resolvePlintheDimForProduct(product.dimension, explicitPlintheDim);
  if (!plintheDim) return null;

  const baseName = String(product.name || "").trim();
  const isCartonPlinthe = isPlintheCartonDimension(plintheDim);

  return {
    id: makeId("p_plinthe"),
    name: formatProductDesignationStrict({
      dimension: plintheDim,
      usine: "",
      modelName: `PLINTHE ${baseName}`,
      colorName: product.colorName || "",
      finitions: [],
      isAccessory: true,
    }),
    usine: "",
    dimension: plintheDim,
    m2Carton: 1,
    pcs: isCartonPlinthe ? 20 : 1,
    prix: isCartonPlinthe ? 800 : 0,
    prixAchat: 0,
    stock: 0,
    color: product.color || "#94a3b8",
    colorName: product.colorName || "",
    image: "",
    finition: "",
    finitions: [],
    choix: product.choix || "1er Choix",
    categorie: "plinthe",
    description: `Plinthe ${plintheDim} du modèle ${baseName}`,
    pricingUnit: isCartonPlinthe ? "carton" : "piece",
    prixPiece: isCartonPlinthe ? 0 : 120,
    updatedAt: nowIso(),
  };
}

export function buildMotifProducts(product, checkedKinds = []) {
  if (!product || !Array.isArray(checkedKinds) || checkedKinds.length === 0) return [];
  const cat = normalizeTextFr(product.categorie || "");
  // Strict rule: DDS (sol) and 120/60 NEVER have motifs; ONLY 45/90, 30/60, 25/60, 25/70, 30/90, 25/75
  if (cat === "sol") return [];
  if (!isMotifEligibleDimension(product.dimension)) return [];

  const baseName = String(product.name || "").trim();
  const validKinds = checkedKinds.filter((k) => MOTIF_KINDS.includes(k));
  const cleanDim = String(product.dimension || "30/60").trim().replace(/[×xX]/g, "/");
  return validKinds.map((kind) => ({
    id: makeId("p_motif"),
    name: formatProductDesignationStrict({
      dimension: cleanDim,
      usine: product.usine || "",
      modelName: `MOTIF ${kind.toUpperCase()} ${baseName}`,
      colorName: product.colorName || "",
      finitions: parseProductFinitions(product),
      isAccessory: false,
    }),
    usine: product.usine || "",
    dimension: cleanDim,
    m2Carton: 1,
    pcs: 1,
    prix: 0,
    prixAchat: 0,
    stock: 0,
    color: product.color || "#94a3b8",
    colorName: product.colorName || "",
    image: "",
    finition: product.finition || "",
    finitions: parseProductFinitions(product),
    choix: product.choix || "1er Choix",
    categorie: "motif",
    description: `Motif ${kind} pour ${baseName}`,
    pricingUnit: "piece",
    prixPiece: Number(product.prixPiece) || 350,
    updatedAt: nowIso(),
  }));
}

// --- Clean Single-Line Invoice Designation (Strict Order: Dimension Usine Nom Couleur Finition [CC]) ---

export function formatCleanInvoiceDesignation(article) {
  if (!article) return "";
  const isAcc = isAccessoryProduct(article);
  return formatProductDesignationStrict({
    dimension: article.dimension || "",
    usine: isAcc ? "" : article.usine || "",
    modelName: article.name || "",
    colorName: article.colorName || "",
    finitions: parseProductFinitions(article),
    finition: article.finition || "",
    isAccessory: isAcc,
  });
}

// --- Android-Grade Faïence + Motif + Courdon Calculator (mirrors FaienceMotifCalculator.kt) ---

export const STANDARD_FAIENCE_FORMATS = [
  { id: "30_60", label: "30/60", heightCm: 30, lengthCm: 60 },
  { id: "25_60", label: "25/60", heightCm: 25, lengthCm: 60 },
  { id: "25_70", label: "25/70", heightCm: 25, lengthCm: 70 },
  { id: "25_75", label: "25/75", heightCm: 25, lengthCm: 75 },
  { id: "30_65", label: "30/65", heightCm: 30, lengthCm: 65 },
  { id: "25_50", label: "25/50", heightCm: 25, lengthCm: 50 },
  { id: "20_60", label: "20/60", heightCm: 20, lengthCm: 60 },
  { id: "30_90", label: "30/90", heightCm: 30, lengthCm: 90 },
  { id: "45_90", label: "45/90", heightCm: 45, lengthCm: 90 },
];

export function calculateFaienceMotifPlan({
  inputMode = "SURFACE_AND_HEIGHT", // "SURFACE_AND_HEIGHT" | "LINEAR_METER"
  totalSurfaceInputM2 = 0,
  wallHeightM = 2.5,
  linearMeterInputMl = 0,
  motifHeightCm = 30,
  motifLengthCm = 60,
  motifRows = 1,
  courdonsPerRow = 2,
  courdonLengthMode = "STANDARD_60CM", // "STANDARD_60CM" | "MATCH_MOTIF"
}) {
  const safeHeightM = Math.max(0, Number(wallHeightM) || 0);
  const safeMotifH = Math.max(0, Number(motifHeightCm) || 0);
  const safeMotifL = Math.max(0, Number(motifLengthCm) || 0);
  const safeRows = Math.min(10, Math.max(0, Math.trunc(Number(motifRows) || 0)));
  const safeCourdonsPerRow = Math.min(4, Math.max(0, Math.trunc(Number(courdonsPerRow) || 0)));

  let linearMetersMl = 0;
  let totalSurfaceM2 = 0;
  let rawMl = 0;

  if (inputMode === "SURFACE_AND_HEIGHT") {
    const cleanSurf = Math.max(0, Number(totalSurfaceInputM2) || 0);
    totalSurfaceM2 = round2(cleanSurf);
    rawMl = cleanSurf > 0 && safeHeightM > 0 ? cleanSurf / safeHeightM : 0;
    linearMetersMl = round2(rawMl);
  } else {
    const cleanMl = Math.max(0, Number(linearMeterInputMl) || 0);
    rawMl = cleanMl;
    linearMetersMl = round2(cleanMl);
    totalSurfaceM2 = cleanMl > 0 && safeHeightM > 0 ? round2(cleanMl * safeHeightM) : 0;
  }

  const motifLengthM = safeMotifL / 100;
  const motifHeightM = safeMotifH / 100;
  const pieceAreaExact = motifHeightM * motifLengthM;
  const motifPieceAreaM2 = round4(pieceAreaExact);

  const motifPiecesPerRow =
    rawMl > 0 && motifLengthM > 0 ? Math.max(1, Math.ceil(rawMl / motifLengthM - 1e-9)) : 0;
  const totalMotifPieces = motifPiecesPerRow * safeRows;
  const motifCoveredM2 = round2(totalMotifPieces * pieceAreaExact);

  const hasNetFaience = totalSurfaceM2 > 0;
  const netFaienceM2 = hasNetFaience ? round2(Math.max(0, totalSurfaceM2 - motifCoveredM2)) : 0;

  const effectiveCourdonLengthCm =
    courdonLengthMode === "MATCH_MOTIF" ? (safeMotifL > 0 ? safeMotifL : 60) : 60;
  const effectiveCourdonLengthM = effectiveCourdonLengthCm / 100;

  const courdonPiecesPerLine =
    rawMl > 0 && effectiveCourdonLengthM > 0 && safeRows > 0 && safeCourdonsPerRow > 0
      ? courdonLengthMode === "MATCH_MOTIF"
        ? motifPiecesPerRow
        : Math.max(1, Math.ceil(rawMl / effectiveCourdonLengthM - 1e-9))
      : 0;
  const totalCourdonPieces = courdonPiecesPerLine * safeCourdonsPerRow * safeRows;

  return {
    inputMode,
    totalSurfaceM2,
    wallHeightM: round2(safeHeightM),
    linearMetersMl,
    motifHeightCm: safeMotifH,
    motifLengthCm: safeMotifL,
    motifPieceAreaM2,
    motifRows: safeRows,
    motifPiecesPerRow,
    totalMotifPieces,
    motifCoveredM2,
    netFaienceM2,
    hasNetFaience,
    courdonsPerRow: safeCourdonsPerRow,
    courdonLengthCm: effectiveCourdonLengthCm,
    courdonPiecesPerLine,
    totalCourdonPieces,
  };
}


