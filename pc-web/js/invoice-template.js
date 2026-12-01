// CASACERAM POS Pro — Custom Invoice Visual Template Engine & Studio
// Powers the live Paramètres WYSIWYG editor, invoice preview modal, native print, and PDF exports.

export const DEFAULT_INVOICE_TEMPLATE = {
  version: 2,
  // Page & global typography
  paperSize: "A4", // "A4" | "A5"
  orientation: "portrait", // "portrait" | "landscape"
  marginMm: 10,
  fontFamily: "sans", // "sans" | "serif" | "mono"
  baseFontSize: 12,
  accentColor: "#111827",
  globalScale: 1.0,

  // Logo block
  logoVisible: true,
  logoPlacement: "left", // "left" | "center" | "right"
  logoSizePx: 62,
  logoOffsetX: 0,
  logoOffsetY: 0,
  logoRotation: 0,
  logoOpacity: 1.0,

  // Invoice Number / Reference block
  numberVisible: true,
  numberLabel: "FACTURE",
  numberPrefix: "#",
  numberPlacement: "top-right", // "top-right" | "top-left" | "top-center" | "below-header"
  numberFontSize: 17,
  numberOffsetX: 0,
  numberOffsetY: 0,
  numberRotation: 0,
  numberStyle: "boxed", // "plain" | "boxed" | "badge"

  // Company Header block
  companyVisible: true,
  companyAlign: "left", // "left" | "center" | "right"
  companyFontSize: 20,
  companyOffsetX: 0,
  companyOffsetY: 0,
  companyRotation: 0,
  showArabicName: true,
  showAddress: true,
  showPhones: true,
  showSiteAndSeller: true,
  showContactBadges: true,

  // Client Info block
  clientVisible: true,
  clientAlign: "left", // "left" | "center" | "right"
  clientOffsetX: 0,
  clientOffsetY: 0,
  clientRotation: 0,
  showClientPhone: true,
  showPaymentStatus: true,
  clientBoxBg: "#f3f5f8",

  // Items Table
  tableFontSize: 11.5,
  tableRowPadding: 6,
  tableZebra: true,
  tableBorders: "classic", // "classic" | "grid" | "minimal"
  tableHeaderStyle: "dark", // "dark" | "light" | "accent"
  colShowUsine: true,
  colShowDimension: true,
  colShowM2Carton: true,
  colShowCartons: true,
  colShowSurface: true,
  colShowUnitPrice: true,

  // Totals block
  totalsAlign: "right", // "right" | "left" | "full"
  totalsOffsetX: 0,
  totalsOffsetY: 0,
  totalsRotation: 0,
  totalsFontSize: 13,
  showRemise: true,
  showPaidAndRest: true,

  // Custom Notes & Signatures
  headerNote: "",
  footerNote: "Marchandise vérifiée et livrée conforme. Merci pour votre confiance.",
  footerNoteAlign: "left", // "left" | "center" | "right"
  footerNoteFontSize: 11,
  footerNoteOffsetX: 0,
  footerNoteOffsetY: 0,
  footerNoteRotation: 0,
  showSignatures: true,
  signatureLeftLabel: "Signature Client",
  signatureRightLabel: "Cachet & Signature CASACERAM",

  // Watermark / Stamp
  watermarkText: "",
  watermarkRotation: -30,
  watermarkOpacity: 0.07,
  watermarkFontSize: 56,
};

export const INVOICE_TEMPLATE_PRESETS = {
  classic: {
    label: "Classique Pro",
    patch: {
      paperSize: "A4",
      orientation: "portrait",
      accentColor: "#111827",
      logoPlacement: "left",
      logoSizePx: 62,
      logoOffsetX: 0,
      logoOffsetY: 0,
      logoRotation: 0,
      numberPlacement: "top-right",
      numberStyle: "boxed",
      numberOffsetX: 0,
      numberOffsetY: 0,
      numberRotation: 0,
      companyAlign: "left",
      companyOffsetX: 0,
      companyOffsetY: 0,
      companyRotation: 0,
      clientOffsetX: 0,
      clientOffsetY: 0,
      clientRotation: 0,
      totalsAlign: "right",
      totalsOffsetX: 0,
      totalsOffsetY: 0,
      totalsRotation: 0,
      footerNoteOffsetX: 0,
      footerNoteOffsetY: 0,
      footerNoteRotation: 0,
      tableHeaderStyle: "dark",
      tableBorders: "classic",
    },
  },
  gold_luxury: {
    label: "Or Champagne",
    patch: {
      paperSize: "A4",
      orientation: "portrait",
      accentColor: "#b45309",
      logoPlacement: "center",
      logoSizePx: 72,
      logoOffsetX: 0,
      logoOffsetY: 0,
      logoRotation: 0,
      numberPlacement: "below-header",
      numberStyle: "badge",
      numberOffsetX: 0,
      numberOffsetY: 0,
      numberRotation: 0,
      companyAlign: "center",
      companyOffsetX: 0,
      companyOffsetY: 0,
      companyRotation: 0,
      tableHeaderStyle: "accent",
      tableBorders: "classic",
      showSignatures: true,
    },
  },
  compact_a5: {
    label: "Compact A5",
    patch: {
      paperSize: "A5",
      orientation: "portrait",
      marginMm: 7,
      baseFontSize: 10.5,
      tableFontSize: 10,
      tableRowPadding: 4,
      logoPlacement: "left",
      logoSizePx: 46,
      numberPlacement: "top-right",
      numberFontSize: 14,
      numberStyle: "plain",
      companyFontSize: 16,
      showContactBadges: false,
      showSignatures: false,
    },
  },
  eco_minimal: {
    label: "Éco Encre",
    patch: {
      paperSize: "A4",
      orientation: "portrait",
      accentColor: "#111827",
      tableHeaderStyle: "light",
      tableZebra: false,
      tableBorders: "grid",
      clientBoxBg: "#ffffff",
      numberStyle: "boxed",
      showContactBadges: false,
    },
  },
};

export const SAMPLE_PREVIEW_INVOICE = {
  id: "sample_preview",
  reference: "CRM-261201-001",
  date: new Date().toISOString(),
  vendeur: "Kader",
  magasin: "Depot",
  client: { id: "c_showroom_ihab", nom: "Showroom Ihab", tel: "0550 12 34 56" },
  statut: "Partiel",
  modePaiement: "Espèces",
  remise: 1500,
  totalBrut: 45920,
  totalNet: 44420,
  montantPaye: 30000,
  resteAPayer: 14420,
  notes: "Livraison camion prévue à 15h00 — vérifier les plinthes assorties.",
  hidePrices: false,
  articles: [
    {
      id: "s1",
      name: "ARBERO BLEU 60/60",
      usine: "BCRAM",
      dimension: "60/60",
      m2Carton: 1.44,
      pcs: 4,
      cartons: 15,
      pieces: 0,
      m2Total: 21.6,
      prixUnitaire: 1450,
      prixPiece: 0,
      sousTotal: 31320,
      pricingUnit: "carton",
    },
    {
      id: "s2",
      name: "ARBERO BLEU 120/60",
      usine: "BCRAM",
      dimension: "120/60",
      m2Carton: 1.44,
      pcs: 2,
      cartons: 0,
      pieces: 4,
      m2Total: 0,
      prixUnitaire: 2450,
      prixPiece: 2450,
      sousTotal: 9800,
      pricingUnit: "piece",
      isSoldByPiece: true,
    },
    {
      id: "s3",
      name: "PLINTHE ARBERO BLEU",
      usine: "",
      dimension: "8/45",
      m2Carton: 1,
      pcs: 20,
      cartons: 6,
      pieces: 0,
      m2Total: 6,
      prixUnitaire: 800,
      prixPiece: 0,
      sousTotal: 4800,
      pricingUnit: "carton",
    },
  ],
  lignesLibres: [],
};

const clampNum = (v, min, max, fallback) => {
  const n = Number(v);
  if (!Number.isFinite(n)) return fallback;
  return Math.min(max, Math.max(min, n));
};

export function normalizeInvoiceTemplate(raw) {
  const src = raw && typeof raw === "object" ? raw : {};
  const t = { ...DEFAULT_INVOICE_TEMPLATE, ...src };
  t.paperSize = t.paperSize === "A5" ? "A5" : "A4";
  t.orientation = t.orientation === "landscape" ? "landscape" : "portrait";
  t.marginMm = clampNum(t.marginMm, 4, 30, 10);
  t.fontFamily = ["sans", "serif", "mono"].includes(t.fontFamily) ? t.fontFamily : "sans";
  t.baseFontSize = clampNum(t.baseFontSize, 8.5, 18, 12);
  t.globalScale = clampNum(t.globalScale, 0.7, 1.3, 1.0);
  t.accentColor = /^#[0-9a-fA-F]{3,8}$/.test(String(t.accentColor || "")) ? t.accentColor : "#111827";
  t.clientBoxBg = /^#[0-9a-fA-F]{3,8}$/.test(String(t.clientBoxBg || "")) ? t.clientBoxBg : "#f3f5f8";

  t.logoPlacement = ["left", "center", "right"].includes(t.logoPlacement) ? t.logoPlacement : "left";
  t.logoSizePx = clampNum(t.logoSizePx, 24, 160, 62);
  t.logoOffsetX = clampNum(t.logoOffsetX, -180, 180, 0);
  t.logoOffsetY = clampNum(t.logoOffsetY, -120, 220, 0);
  t.logoRotation = clampNum(t.logoRotation, -180, 180, 0);
  t.logoOpacity = clampNum(t.logoOpacity, 0.15, 1, 1);

  t.numberPlacement = ["top-right", "top-left", "top-center", "below-header"].includes(t.numberPlacement)
    ? t.numberPlacement
    : "top-right";
  t.numberStyle = ["plain", "boxed", "badge"].includes(t.numberStyle) ? t.numberStyle : "boxed";
  t.numberFontSize = clampNum(t.numberFontSize, 10, 32, 17);
  t.numberOffsetX = clampNum(t.numberOffsetX, -180, 180, 0);
  t.numberOffsetY = clampNum(t.numberOffsetY, -120, 220, 0);
  t.numberRotation = clampNum(t.numberRotation, -180, 180, 0);

  t.companyAlign = ["left", "center", "right"].includes(t.companyAlign) ? t.companyAlign : "left";
  t.companyFontSize = clampNum(t.companyFontSize, 12, 32, 20);
  t.companyOffsetX = clampNum(t.companyOffsetX, -180, 180, 0);
  t.companyOffsetY = clampNum(t.companyOffsetY, -120, 220, 0);
  t.companyRotation = clampNum(t.companyRotation, -180, 180, 0);

  t.clientAlign = ["left", "center", "right"].includes(t.clientAlign) ? t.clientAlign : "left";
  t.clientOffsetX = clampNum(t.clientOffsetX, -180, 180, 0);
  t.clientOffsetY = clampNum(t.clientOffsetY, -120, 220, 0);
  t.clientRotation = clampNum(t.clientRotation, -180, 180, 0);

  t.tableFontSize = clampNum(t.tableFontSize, 8.5, 16, 11.5);
  t.tableRowPadding = clampNum(t.tableRowPadding, 2, 14, 6);
  t.tableBorders = ["classic", "grid", "minimal"].includes(t.tableBorders) ? t.tableBorders : "classic";
  t.tableHeaderStyle = ["dark", "light", "accent"].includes(t.tableHeaderStyle) ? t.tableHeaderStyle : "dark";

  t.totalsAlign = ["right", "left", "full"].includes(t.totalsAlign) ? t.totalsAlign : "right";
  t.totalsOffsetX = clampNum(t.totalsOffsetX, -180, 180, 0);
  t.totalsOffsetY = clampNum(t.totalsOffsetY, -120, 220, 0);
  t.totalsRotation = clampNum(t.totalsRotation, -180, 180, 0);
  t.totalsFontSize = clampNum(t.totalsFontSize, 9.5, 20, 13);

  t.footerNoteAlign = ["left", "center", "right"].includes(t.footerNoteAlign) ? t.footerNoteAlign : "left";
  t.footerNoteFontSize = clampNum(t.footerNoteFontSize, 8.5, 18, 11);
  t.footerNoteOffsetX = clampNum(t.footerNoteOffsetX, -180, 180, 0);
  t.footerNoteOffsetY = clampNum(t.footerNoteOffsetY, -120, 220, 0);
  t.footerNoteRotation = clampNum(t.footerNoteRotation, -180, 180, 0);

  t.watermarkRotation = clampNum(t.watermarkRotation, -90, 90, -30);
  t.watermarkOpacity = clampNum(t.watermarkOpacity, 0.02, 0.3, 0.07);
  t.watermarkFontSize = clampNum(t.watermarkFontSize, 24, 110, 56);

  return t;
}

const escHtml = (s) =>
  String(s ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");

function resolveFontStack(fontFamily) {
  if (fontFamily === "serif") return "Georgia, 'Times New Roman', serif";
  if (fontFamily === "mono") return "'Cascadia Mono', Consolas, 'Courier New', monospace";
  return "'Segoe UI', Arial, Helvetica, sans-serif";
}

function makeTransformStyle(offsetX, offsetY, rotation) {
  const tx = Number(offsetX) || 0;
  const ty = Number(offsetY) || 0;
  const rot = Number(rotation) || 0;
  if (tx === 0 && ty === 0 && rot === 0) return "";
  return `transform:translate(${tx}mm, ${ty}mm) rotate(${rot}deg);transform-origin:center center;`;
}

/**
 * Renders the customizable invoice inner sheet HTML.
 * Supports BOTH production print/PDF and interactive WYSIWYG drag/select mode (`interactive: true`).
 */
export function renderCustomInvoiceSheetHtml({
  invoice,
  storeInfo = {},
  template: rawTemplate = {},
  printMode = "complet", // "complet" | "bon_depot" | "client_simple"
  prePrintNote = "",
  interactive = false,
  selectedBlock = null,
  logoSrc = "./assets/casaceram-logo-wide.png",
  helpers = {},
}) {
  const t = normalizeInvoiceTemplate(rawTemplate);
  const inv = invoice || SAMPLE_PREVIEW_INVOICE;
  const store = storeInfo || {};
  const formatDa = helpers.formatDa || ((n) => `${Math.round(Number(n) || 0).toString().replace(/\B(?=(\d{3})+(?!\d))/g, " ")} DA`);
  const formatM2 = helpers.formatM2 || ((n) => String(Math.round((Number(n) || 0) * 100) / 100));
  const formatDateTimeFr = helpers.formatDateTimeFr || ((d) => String(d || "").slice(0, 16).replace("T", " "));
  const isPlintheCarton = helpers.isPlintheCartonDimension || ((dim) => /^0?[89][\/x×]45$/i.test(String(dim || "").trim()));
  const formatDesig = helpers.formatCleanInvoiceDesignation || ((a) => a.name || "");
  const resolveFinancials =
    helpers.resolveArticleFinancials ||
    ((a) => {
      const isP = Boolean(a.isSoldByPiece || a.pricingUnit === "piece");
      const m2Ctn = Number(a.m2Carton) || 1;
      const cartons = Number(a.cartons) || 0;
      const pieces = Number(a.pieces) || 0;
      const m2Main = Number(a.m2Total) || Math.round(cartons * m2Ctn * 100) / 100;
      const prixM2 = Number(a.prixUnitaire) || 0;
      const prixPc = Number(a.prixPiece) > 0 ? Number(a.prixPiece) : prixM2;
      const total = Number(a.sousTotal) || 0;
      return {
        pieceOnly: isP,
        m2Ctn,
        cartons,
        pieces,
        m2Main,
        prixM2,
        prixPc,
        cartonsTotalDa: isP ? 0 : total,
        piecesTotalDa: isP ? total : 0,
        hasPieceBranch: !isP && cartons > 0 && pieces > 0,
      };
    });

  const hidePrices = printMode === "bon_depot" || Boolean(inv.hidePrices);
  const simpleClient = printMode === "client_simple";
  const showLinePrices = !hidePrices && !simpleClient && t.colShowUnitPrice;
  const showSubtotalCol = !hidePrices;

  const dragAttr = (blockId, label) => {
    if (!interactive) return "";
    const isSel = selectedBlock === blockId;
    return `data-tpl-block="${blockId}" title="Cliquer pour éditer ou glisser pour déplacer (${label})" class="tpl-draggable${isSel ? " tpl-selected" : ""}"`;
  };

  // Logo block
  const logoHtml = t.logoVisible
    ? `<div ${dragAttr("logo", "Logo")} style="display:inline-flex;align-items:center;justify-content:center;position:relative;z-index:4;opacity:${t.logoOpacity};${makeTransformStyle(
        t.logoOffsetX,
        t.logoOffsetY,
        t.logoRotation
      )}">
        <img src="${escHtml(logoSrc)}" alt="CASACERAM" style="height:${t.logoSizePx}px;width:auto;max-width:240px;object-fit:contain;display:block;pointer-events:none" onerror="this.style.display='none'" />
      </div>`
    : "";

  // Company block
  const companyHtml = t.companyVisible
    ? `<div ${dragAttr("company", "En-tête Entreprise")} style="text-align:${t.companyAlign};position:relative;z-index:3;${makeTransformStyle(
        t.companyOffsetX,
        t.companyOffsetY,
        t.companyRotation
      )}">
        <div style="font-size:${t.companyFontSize}px;font-weight:900;color:#0b0f17;letter-spacing:0.4px;line-height:1.15">${escHtml(
          store.nom || "CASACERAM"
        )}</div>
        ${t.showArabicName && store.nomArabe ? `<div style="font-size:${Math.max(10, t.companyFontSize - 6)}px;font-weight:800;color:#334155;margin-top:1px">${escHtml(store.nomArabe)}</div>` : ""}
        ${t.showAddress && store.adresse ? `<div style="font-size:${Math.max(9.5, t.baseFontSize - 0.5)}px;font-weight:600;color:#334155;margin-top:2px">${escHtml(store.adresse)}</div>` : ""}
        ${
          t.showPhones && (store.tel || store.tel2)
            ? `<div style="font-size:${Math.max(10, t.baseFontSize)}px;font-weight:800;color:#0b0f17;margin-top:2px">Tél : ${escHtml(store.tel || "")}${
                store.tel2 && store.tel2 !== store.tel ? ` / ${escHtml(store.tel2)}` : ""
              }</div>`
            : ""
        }
        ${
          t.showContactBadges
            ? `<div style="display:inline-flex;gap:6px;flex-wrap:wrap;margin-top:4px;font-size:9.5px;font-weight:800;color:${t.accentColor}">
                <span style="border:1px solid ${t.accentColor};border-radius:4px;padding:1px 6px">WA : ${escHtml(store.tel || "0676754124")}</span>
                <span style="border:1px solid ${t.accentColor};border-radius:4px;padding:1px 6px">Dépôt CASACERAM</span>
              </div>`
            : ""
        }
      </div>`
    : "";

  // Number / Reference block
  const effectiveDocLabel = hidePrices
    ? "BON DÉPÔT"
    : inv.isAutonomousFreeOnly
    ? "BON AUTONOME"
    : t.numberLabel || "FACTURE";
  const numBoxCss =
    t.numberStyle === "badge"
      ? `background:${t.accentColor};color:#ffffff;padding:8px 14px;border-radius:8px;`
      : t.numberStyle === "boxed"
      ? `border:2px solid ${t.accentColor};background:#ffffff;color:#0b0f17;padding:7px 12px;border-radius:6px;`
      : `color:#0b0f17;padding:2px 0;`;
  const numSubColor = t.numberStyle === "badge" ? "rgba(255,255,255,0.88)" : "#334155";
  const numberAlign =
    t.numberPlacement === "top-left" ? "left" : t.numberPlacement === "top-center" || t.numberPlacement === "below-header" ? "center" : "right";
  const numberHtml = t.numberVisible
    ? `<div ${dragAttr("number", "Numéro de Facture")} style="display:inline-block;text-align:${numberAlign};position:relative;z-index:4;${numBoxCss}${makeTransformStyle(
        t.numberOffsetX,
        t.numberOffsetY,
        t.numberRotation
      )}">
        <div style="font-size:${t.numberFontSize}px;font-weight:900;letter-spacing:0.4px;line-height:1.15">${escHtml(effectiveDocLabel)} ${escHtml(
          t.numberPrefix ?? "#"
        )}${escHtml(inv.reference || "")}</div>
        <div style="font-size:${Math.max(9.5, t.baseFontSize - 1)}px;font-weight:700;color:${numSubColor};margin-top:3px">Date : ${escHtml(
          formatDateTimeFr(inv.date)
        )}</div>
        ${
          t.showSiteAndSeller
            ? `<div style="font-size:${Math.max(9.5, t.baseFontSize - 1)}px;font-weight:700;color:${numSubColor}">Site : ${escHtml(
                inv.magasin || "Depot"
              )} • ${escHtml(inv.vendeur || "Kader")}</div>`
            : ""
        }
      </div>`
    : "";

  // Compose header layout based on logoPlacement & numberPlacement
  let headerLayoutHtml = "";
  if (t.logoPlacement === "center" || t.numberPlacement === "below-header") {
    headerLayoutHtml = `
      <div style="display:flex;flex-direction:column;align-items:${
        t.logoPlacement === "left" ? "flex-start" : t.logoPlacement === "right" ? "flex-end" : "center"
      };gap:8px;border-bottom:2px solid ${t.accentColor};padding-bottom:10px;margin-bottom:10px">
        ${logoHtml}
        <div style="width:100%;display:flex;justify-content:${
          t.numberPlacement === "below-header" ? "center" : "space-between"
        };align-items:flex-start;gap:12px;flex-wrap:wrap">
          <div style="flex:1;min-width:180px">${companyHtml}</div>
          ${t.numberPlacement !== "below-header" ? `<div>${numberHtml}</div>` : ""}
        </div>
        ${t.numberPlacement === "below-header" ? `<div style="width:100%;text-align:center;margin-top:4px">${numberHtml}</div>` : ""}
      </div>`;
  } else {
    const brandGroup =
      t.logoPlacement === "right"
        ? `<div style="display:flex;align-items:center;gap:12px;flex:1;min-width:200px">${companyHtml}${logoHtml}</div>`
        : `<div style="display:flex;align-items:center;gap:12px;flex:1;min-width:200px">${logoHtml}${companyHtml}</div>`;
    const isNumLeft = t.numberPlacement === "top-left";
    const isNumCenter = t.numberPlacement === "top-center";
    headerLayoutHtml = `
      <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:12px;border-bottom:2px solid ${t.accentColor};padding-bottom:10px;margin-bottom:10px;flex-wrap:wrap">
        ${isNumLeft ? `<div>${numberHtml}</div>${brandGroup}` : isNumCenter ? `${brandGroup}<div style="flex:0 0 auto;margin:0 auto">${numberHtml}</div>` : `${brandGroup}<div>${numberHtml}</div>`}
      </div>`;
  }

  // Client Block
  const clientHtml = t.clientVisible
    ? `<div ${dragAttr("client", "Bloc Client")} style="background:${t.clientBoxBg};border:1.5px solid ${t.accentColor};border-radius:6px;padding:8px 12px;margin-bottom:10px;display:flex;justify-content:${
        t.clientAlign === "center" ? "center" : t.clientAlign === "right" ? "flex-end" : "space-between"
      };align-items:center;flex-wrap:wrap;gap:8px;position:relative;z-index:3;${makeTransformStyle(
        t.clientOffsetX,
        t.clientOffsetY,
        t.clientRotation
      )}">
        <div style="font-size:${t.baseFontSize + 1}px;font-weight:800;color:#0b0f17">
          Client : ${escHtml(inv.client?.nom || "Client Comptoir")}${
            t.showClientPhone && inv.client?.tel ? ` <span style="font-weight:600;color:#334155">(${escHtml(inv.client.tel)})</span>` : ""
          }
        </div>
        ${
          t.showPaymentStatus
            ? `<div style="font-size:${t.baseFontSize}px;font-weight:800;color:${t.accentColor}">
                Statut : ${escHtml(inv.statut || "Payé")} (${escHtml(inv.modePaiement || "Espèces")})
              </div>`
            : ""
        }
      </div>`
    : "";

  // Optional Header Note
  const headerNoteHtml = t.headerNote?.trim()
    ? `<div style="margin-bottom:8px;padding:6px 10px;border-left:3px solid ${t.accentColor};background:#fafafa;font-size:${t.baseFontSize - 0.5}px;color:#1f2937">${escHtml(
        t.headerNote.trim()
      ).replace(/\n/g, "<br/>")}</div>`
    : "";

  // Table styling
  const thBg =
    t.tableHeaderStyle === "dark" ? "#111827" : t.tableHeaderStyle === "accent" ? t.accentColor : "#f1f5f9";
  const thColor = t.tableHeaderStyle === "light" ? "#0b0f17" : "#ffffff";
  const tdBorder =
    t.tableBorders === "grid"
      ? "border:1px solid #cbd5e1;"
      : t.tableBorders === "minimal"
      ? "border-bottom:1px solid #e5e7eb;"
      : "border-bottom:1px solid #cbd5e1;";

  const showM2Col = !simpleClient && t.colShowM2Carton;
  const showQtyCol = !simpleClient && t.colShowCartons;
  const showSurfaceCol = simpleClient || t.colShowSurface;

  const articlesRows = (inv.articles || [])
    .map((a, idx) => {
      const f = resolveFinancials(a);
      const isPlintheCrt = isPlintheCarton(a.dimension);
      const baseName = formatDesig(a);
      const extraMeta = [
        t.colShowUsine && a.usine ? `[${a.usine}]` : "",
        t.colShowDimension && a.dimension && !baseName.includes(String(a.dimension)) ? a.dimension : "",
      ]
        .filter(Boolean)
        .join(" • ");
      const rowBg = t.tableZebra && idx % 2 === 1 ? "background:#f8fafc;" : "";
      const qtyCell = isPlintheCrt
        ? `${f.cartons} crt`
        : f.pieceOnly
        ? `${f.pieces} pc`
        : `${f.cartons} crt`;
      const surfCell = isPlintheCrt
        ? ""
        : simpleClient
        ? f.pieceOnly
          ? `${f.pieces} pc`
          : `${formatM2(f.m2Main)} m²`
        : f.pieceOnly
        ? ""
        : `${formatM2(f.m2Main)} m²`;

      const mainRow = `<tr style="${rowBg}">
        <td style="${tdBorder}padding:${t.tableRowPadding}px 7px;font-weight:700;color:#0b0f17">${escHtml(baseName)}${
          extraMeta ? ` <span style="font-weight:600;color:#475569;font-size:0.9em">${escHtml(extraMeta)}</span>` : ""
        }</td>
        ${showM2Col ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:center">${f.pieceOnly || isPlintheCrt ? "" : formatM2(f.m2Ctn)}</td>` : ""}
        ${showQtyCol ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:center;font-weight:800;white-space:nowrap">${escHtml(qtyCell)}</td>` : ""}
        ${showSurfaceCol ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:${simpleClient ? "right" : "center"};font-weight:700;white-space:nowrap">${escHtml(surfCell)}</td>` : ""}
        ${
          showLinePrices
            ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:right;white-space:nowrap">${
                f.pieceOnly ? `${formatDa(f.prixPc)}/pc` : isPlintheCrt ? `${formatDa(f.prixM2)}/crt` : formatDa(f.prixM2)
              }</td>`
            : ""
        }
        ${
          showSubtotalCol
            ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 7px;text-align:right;font-weight:800;white-space:nowrap">${formatDa(
                f.pieceOnly ? f.piecesTotalDa : f.cartonsTotalDa
              )}</td>`
            : ""
        }
      </tr>`;

      const branchRow = f.hasPieceBranch
        ? `<tr style="background:#fffbeb">
            <td style="${tdBorder}padding:${Math.max(2, t.tableRowPadding - 2)}px 7px 4px 18px;font-style:italic;color:#334155">↳ + ${f.pieces} pc (pièces détachées)</td>
            ${showM2Col ? `<td style="${tdBorder}"></td>` : ""}
            ${showQtyCol ? `<td style="${tdBorder}padding:3px 6px;text-align:center">${f.pieces} pc</td>` : ""}
            ${showSurfaceCol ? `<td style="${tdBorder}padding:3px 6px;text-align:${simpleClient ? "right" : "center"}">${simpleClient ? `${f.pieces} pc` : ""}</td>` : ""}
            ${showLinePrices ? `<td style="${tdBorder}padding:3px 6px;text-align:right">${formatDa(f.prixPc)}/pc</td>` : ""}
            ${showSubtotalCol ? `<td style="${tdBorder}padding:3px 7px;text-align:right;font-weight:700">${formatDa(f.piecesTotalDa)}</td>` : ""}
          </tr>`
        : "";
      return mainRow + branchRow;
    })
    .join("");

  const freeRows = (inv.lignesLibres || [])
    .map((l) => {
      const hasCartons = Number(l.cartons) > 0 && Number(l.m2Carton) > 0;
      return `<tr>
        <td style="${tdBorder}padding:${t.tableRowPadding}px 7px;font-weight:700;color:#0b0f17">${escHtml(l.designation)}</td>
        ${showM2Col ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:center">${hasCartons ? formatM2(l.m2Carton) : ""}</td>` : ""}
        ${showQtyCol ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:center;font-weight:800">${hasCartons ? `${l.cartons} crt` : `${l.quantite} ${escHtml(l.unite || "u")}`}</td>` : ""}
        ${showSurfaceCol ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:${simpleClient ? "right" : "center"}">${hasCartons ? `${formatM2(l.quantite)} m²` : simpleClient ? `${l.quantite} ${escHtml(l.unite || "u")}` : ""}</td>` : ""}
        ${showLinePrices ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 6px;text-align:right">${formatDa(l.prixUnitaire)}</td>` : ""}
        ${showSubtotalCol ? `<td style="${tdBorder}padding:${t.tableRowPadding}px 7px;text-align:right;font-weight:800">${formatDa(l.sousTotal)}</td>` : ""}
      </tr>`;
    })
    .join("");

  const colCount = 1 + (showM2Col ? 1 : 0) + (showQtyCol ? 1 : 0) + (showSurfaceCol ? 1 : 0) + (showLinePrices ? 1 : 0) + (showSubtotalCol ? 1 : 0);

  const tableHtml = `
    <table style="width:100%;border-collapse:collapse;font-size:${t.tableFontSize}px;margin-top:6px">
      <thead>
        <tr>
          <th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 7px;text-align:left;text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">DÉSIGNATION</th>
          ${showM2Col ? `<th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 6px;text-align:center;text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">m²/crt</th>` : ""}
          ${showQtyCol ? `<th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 6px;text-align:center;text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">QTÉ</th>` : ""}
          ${showSurfaceCol ? `<th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 6px;text-align:${simpleClient ? "right" : "center"};text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">${simpleClient ? "QTÉ VENDUE" : "SURFACE"}</th>` : ""}
          ${showLinePrices ? `<th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 6px;text-align:right;text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">P.U</th>` : ""}
          ${showSubtotalCol ? `<th style="background:${thBg};color:${thColor};padding:${t.tableRowPadding + 1}px 7px;text-align:right;text-transform:uppercase;font-size:${Math.max(8.5, t.tableFontSize - 1)}px;border-bottom:2px solid ${t.accentColor}">SOUS-TOTAL</th>` : ""}
        </tr>
      </thead>
      <tbody>
        ${articlesRows + freeRows || `<tr><td colspan="${colCount}" style="padding:14px;text-align:center;color:#64748b">Aucun article</td></tr>`}
      </tbody>
    </table>`;

  // Totals block
  const totalsJustify = t.totalsAlign === "left" ? "flex-start" : t.totalsAlign === "full" ? "stretch" : "flex-end";
  const totalsBoxWidth = t.totalsAlign === "full" ? "width:100%;" : "min-width:265px;max-width:340px;";
  const totalsHtml = hidePrices
    ? `<div ${dragAttr("totals", "Bloc Bon Dépôt")} style="margin-top:14px;padding:10px 14px;border:2px solid ${t.accentColor};border-radius:6px;font-size:${t.totalsFontSize}px;font-weight:900;color:#0b0f17;display:flex;justify-content:space-between;flex-wrap:wrap;gap:8px;position:relative;z-index:3;${makeTransformStyle(
        t.totalsOffsetX,
        t.totalsOffsetY,
        t.totalsRotation
      )}">
        <span>BON DÉPÔT — QUANTITÉS UNIQUEMENT (SANS PRIX)</span>
        <span>☐ Livraison Complète &nbsp;&nbsp; ☐ Partielle</span>
      </div>`
    : `<div style="margin-top:14px;display:flex;justify-content:${totalsJustify}">
        <div ${dragAttr("totals", "Bloc Totaux")} style="${totalsBoxWidth}border:1.5px solid ${t.accentColor};border-radius:6px;padding:9px 13px;background:#ffffff;display:flex;flex-direction:column;gap:4px;font-size:${t.totalsFontSize}px;font-weight:700;color:#0b0f17;position:relative;z-index:3;${makeTransformStyle(
          t.totalsOffsetX,
          t.totalsOffsetY,
          t.totalsRotation
        )}">
          <div style="display:flex;justify-content:space-between;gap:14px"><span>Total Brut :</span><strong>${formatDa(inv.totalBrut)}</strong></div>
          ${t.showRemise && Number(inv.remise) > 0.01 ? `<div style="display:flex;justify-content:space-between;gap:14px"><span>Remise :</span><strong>−${formatDa(inv.remise)}</strong></div>` : ""}
          <div style="display:flex;justify-content:space-between;gap:14px;font-size:${t.totalsFontSize + 3.5}px;font-weight:900;border-top:2px solid ${t.accentColor};padding-top:6px;margin-top:3px;color:${t.accentColor}"><span>TOTAL NET :</span><span>${formatDa(inv.totalNet)}</span></div>
          ${
            t.showPaidAndRest
              ? `<div style="display:flex;justify-content:space-between;gap:14px;color:#047857"><span>Payé (${escHtml(inv.modePaiement || "Espèces")}) :</span><strong>${formatDa(inv.montantPaye)}</strong></div>
                 ${Number(inv.resteAPayer) > 0.01 ? `<div style="display:flex;justify-content:space-between;gap:14px;color:#b91c1c;font-weight:900"><span>Reste à payer :</span><strong>${formatDa(inv.resteAPayer)}</strong></div>` : ""}`
              : ""
          }
        </div>
      </div>`;

  // Notes (Invoice note + optional Pre-Print Note + Saved Default Footer Note)
  const combinedNotes = [
    inv.notes ? `Note facture : ${inv.notes}` : "",
    prePrintNote && prePrintNote.trim() ? prePrintNote.trim() : "",
    t.footerNote && t.footerNote.trim() ? t.footerNote.trim() : "",
  ].filter(Boolean);

  const footerNoteHtml =
    combinedNotes.length > 0 || interactive
      ? `<div ${dragAttr("note", "Note & Pied de page")} style="margin-top:14px;padding:8px 11px;border:1px dashed #94a3b8;border-radius:6px;background:#f8fafc;text-align:${t.footerNoteAlign};font-size:${t.footerNoteFontSize}px;color:#1e293b;line-height:1.45;position:relative;z-index:3;${makeTransformStyle(
          t.footerNoteOffsetX,
          t.footerNoteOffsetY,
          t.footerNoteRotation
        )}">
          ${
            combinedNotes.length > 0
              ? combinedNotes.map((line) => `<div>${escHtml(line).replace(/\n/g, "<br/>")}</div>`).join("")
              : `<div style="color:#94a3b8;font-style:italic">Zone Note personnalisée (vide)</div>`
          }
        </div>`
      : "";

  const signaturesHtml = t.showSignatures
    ? `<div style="margin-top:20px;display:flex;justify-content:space-between;gap:24px;padding-top:10px;border-top:1px solid #e2e8f0;font-size:${Math.max(9.5, t.baseFontSize - 1)}px;font-weight:800;color:#334155">
        <div style="flex:1;text-align:center"><div style="margin-bottom:32px">${escHtml(t.signatureLeftLabel || "Signature Client")}</div><div style="border-top:1px dotted #94a3b8;width:70%;margin:0 auto"></div></div>
        <div style="flex:1;text-align:center"><div style="margin-bottom:32px">${escHtml(t.signatureRightLabel || "Cachet & Signature")}</div><div style="border-top:1px dotted #94a3b8;width:70%;margin:0 auto"></div></div>
      </div>`
    : "";

  const watermarkHtml = t.watermarkText?.trim()
    ? `<div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none;z-index:1;overflow:hidden">
        <div style="font-size:${t.watermarkFontSize}px;font-weight:900;letter-spacing:6px;color:${t.accentColor};opacity:${t.watermarkOpacity};transform:rotate(${t.watermarkRotation}deg);white-space:nowrap;text-transform:uppercase">${escHtml(
          t.watermarkText.trim()
        )}</div>
      </div>`
    : "";

  const fontStack = resolveFontStack(t.fontFamily);
  const scaleCss = t.globalScale !== 1 ? `zoom:${t.globalScale};` : "";

  return `
    <div class="casaceram-custom-invoice-sheet" style="position:relative;background:#ffffff;color:#0b0f17;font-family:${fontStack};font-size:${t.baseFontSize}px;line-height:1.4;padding:${t.marginMm}mm;overflow:hidden;${scaleCss}">
      ${watermarkHtml}
      <div style="position:relative;z-index:2">
        ${headerLayoutHtml}
        ${clientHtml}
        ${headerNoteHtml}
        ${tableHtml}
        ${totalsHtml}
        ${footerNoteHtml}
        ${signaturesHtml}
      </div>
    </div>`;
}

/**
 * Builds a complete standalone HTML document ready for Electron native print/PDF or browser printing.
 */
export function buildCustomPrintableDocumentHtml({
  invoice,
  storeInfo = {},
  template: rawTemplate = {},
  printMode = "complet",
  prePrintNote = "",
  autoPrint = false,
  logoSrc = "./assets/casaceram-logo-wide.png",
  helpers = {},
}) {
  const t = normalizeInvoiceTemplate(rawTemplate);
  const inv = invoice || SAMPLE_PREVIEW_INVOICE;
  const safeRef = String(inv.reference || inv.id || "Facture").replace(/[^a-zA-Z0-9_-]/g, "_");
  const sheetHtml = renderCustomInvoiceSheetHtml({
    invoice: inv,
    storeInfo,
    template: t,
    printMode,
    prePrintNote,
    interactive: false,
    logoSrc,
    helpers,
  });

  return `<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8" />
<title>Facture_${escHtml(safeRef)}</title>
<style>
  @page { size: ${t.paperSize} ${t.orientation}; margin: 0; }
  * { box-sizing: border-box; }
  html, body { margin: 0; padding: 0; background: #ffffff; color: #0b0f17; -webkit-print-color-adjust: exact; print-color-adjust: exact; }
  .toolbar { display:flex; justify-content:space-between; align-items:center; gap:8px; padding:10px 14px; background:#f1f5f9; border-bottom:1px solid #cbd5e1; font-family:'Segoe UI',Arial,sans-serif; font-size:13px; }
  .toolbar button { padding:7px 14px; border:1px solid #0f172a; background:#0f172a; color:#fff; border-radius:6px; font-weight:700; cursor:pointer; }
  @media print { .no-print { display:none !important; } }
</style>
</head>
<body>
  <div class="toolbar no-print">
    <span><strong>Facture #${escHtml(inv.reference || "")}</strong> — ${t.paperSize} ${t.orientation === "landscape" ? "Paysage" : "Portrait"}</span>
    <button onclick="window.print()">🖨️ Imprimer / Enregistrer en PDF</button>
  </div>
  ${sheetHtml}
  ${autoPrint ? `<script>window.onload=function(){setTimeout(function(){window.print();},180);};</script>` : ""}
</body>
</html>`;
}
