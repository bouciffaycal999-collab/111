// CASACERAM POS Pro — Interactive Invoice Visual Studio UI (Paramètres)
import {
  DEFAULT_INVOICE_TEMPLATE,
  INVOICE_TEMPLATE_PRESETS,
  SAMPLE_PREVIEW_INVOICE,
  normalizeInvoiceTemplate,
  renderCustomInvoiceSheetHtml,
} from "./invoice-template.js";

const STUDIO_TABS = [
  { id: "page", label: "📄 Page" },
  { id: "logo", label: "🖼️ Logo" },
  { id: "number", label: "#️⃣ Numéro" },
  { id: "company", label: "🏢 En-tête" },
  { id: "client", label: "👤 Client" },
  { id: "table", label: "📊 Tableau" },
  { id: "totals", label: "💰 Totaux" },
  { id: "note", label: "📝 Note & Cachet" },
];

const ACCENT_SWATCHES = [
  { hex: "#111827", label: "Obsidienne" },
  { hex: "#b45309", label: "Or Champagne" },
  { hex: "#0f766e", label: "Émeraude" },
  { hex: "#1d4ed8", label: "Bleu Royal" },
  { hex: "#991b1b", label: "Bordeaux" },
  { hex: "#334155", label: "Ardoise" },
];

const esc = (s) =>
  String(s ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");

function rangeRow(key, label, value, min, max, step = 1, unit = "") {
  return `
    <div class="tpl-control-row">
      <div class="tpl-control-inline">
        <label class="field-label" style="margin:0">${label}</label>
        <span class="tpl-range-val" data-tpl-val-for="${key}">${value}${unit}</span>
      </div>
      <div class="tpl-range-wrap">
        <input type="range" data-tpl-range="${key}" data-tpl-unit="${esc(unit)}" min="${min}" max="${max}" step="${step}" value="${value}" />
      </div>
    </div>`;
}

function rotationControls(key, label, value) {
  return `
    <div class="tpl-control-row">
      <div class="tpl-control-inline">
        <label class="field-label" style="margin:0">${label}</label>
        <span class="tpl-range-val" data-tpl-val-for="${key}">${value}°</span>
      </div>
      <div class="tpl-range-wrap">
        <input type="range" data-tpl-range="${key}" data-tpl-unit="°" min="-180" max="180" step="1" value="${value}" />
      </div>
      <div style="display:flex;gap:5px;flex-wrap:wrap">
        ${[-90, -15, 0, 15, 90]
          .map(
            (deg) =>
              `<button type="button" class="pill-tab" style="padding:3px 8px;font-size:11px" data-tpl-set-key="${key}" data-tpl-set-val="${deg}">${deg > 0 ? `+${deg}°` : `${deg}°`}</button>`
          )
          .join("")}
      </div>
    </div>`;
}

function positionControls(prefix, xVal, yVal) {
  return `
    ${rangeRow(`${prefix}OffsetX`, "Position Horizontale (X)", xVal, -140, 140, 1, " mm")}
    ${rangeRow(`${prefix}OffsetY`, "Position Verticale (Y)", yVal, -90, 180, 1, " mm")}
    <button type="button" class="btn btn-secondary btn-sm" data-tpl-reset-pos="${prefix}" style="align-self:flex-start">↺ Centrer / Remettre X=0, Y=0, Rot=0°</button>
  `;
}

function renderInspectorBody(t, activeTab) {
  if (activeTab === "page") {
    return `
      <div class="tpl-control-row">
        <label class="field-label">Format Papier</label>
        <div style="display:flex;gap:6px">
          <button type="button" class="pill-tab ${t.paperSize === "A4" ? "active" : ""}" data-tpl-set-key="paperSize" data-tpl-set-val="A4">📄 A4</button>
          <button type="button" class="pill-tab ${t.paperSize === "A5" ? "active" : ""}" data-tpl-set-key="paperSize" data-tpl-set-val="A5">📑 A5</button>
        </div>
      </div>
      <div class="tpl-control-row">
        <label class="field-label">Orientation</label>
        <div style="display:flex;gap:6px">
          <button type="button" class="pill-tab ${t.orientation === "portrait" ? "active" : ""}" data-tpl-set-key="orientation" data-tpl-set-val="portrait">📄 Portrait (Vertical)</button>
          <button type="button" class="pill-tab ${t.orientation === "landscape" ? "active" : ""}" data-tpl-set-key="orientation" data-tpl-set-val="landscape">🖼️ Paysage (Horizontal)</button>
        </div>
      </div>
      <div class="tpl-control-row">
        <label class="field-label">Police d'écriture</label>
        <select class="select" data-tpl-select="fontFamily">
          <option value="sans" ${t.fontFamily === "sans" ? "selected" : ""}>Moderne (Segoe UI / Arial)</option>
          <option value="serif" ${t.fontFamily === "serif" ? "selected" : ""}>Classique (Georgia / Times)</option>
          <option value="mono" ${t.fontFamily === "mono" ? "selected" : ""}>Technique (Consolas Mono)</option>
        </select>
      </div>
      ${rangeRow("marginMm", "Marges de page", t.marginMm, 4, 25, 1, " mm")}
      ${rangeRow("baseFontSize", "Taille texte global", t.baseFontSize, 9, 16, 0.5, " px")}
      ${rangeRow("globalScale", "Échelle globale", t.globalScale, 0.75, 1.25, 0.05, "x")}
      <div class="tpl-control-row">
        <label class="field-label">Couleur d'accentuation</label>
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap">
          ${ACCENT_SWATCHES.map(
            (s) =>
              `<button type="button" class="tpl-color-swatch ${t.accentColor.toLowerCase() === s.hex ? "active" : ""}" style="background:${s.hex}" title="${s.label}" data-tpl-set-key="accentColor" data-tpl-set-val="${s.hex}"></button>`
          ).join("")}
          <input type="color" data-tpl-color="accentColor" value="${esc(t.accentColor)}" style="width:34px;height:28px;border:none;background:none;cursor:pointer" title="Couleur personnalisée" />
        </div>
      </div>
    `;
  }

  if (activeTab === "logo") {
    return `
      <label style="display:flex;align-items:center;gap:8px;font-weight:800;cursor:pointer">
        <input type="checkbox" data-tpl-check="logoVisible" ${t.logoVisible ? "checked" : ""} /> Afficher le Logo CASACERAM
      </label>
      <div class="tpl-control-row">
        <label class="field-label">Emplacement du Logo</label>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <button type="button" class="pill-tab ${t.logoPlacement === "left" ? "active" : ""}" data-tpl-set-key="logoPlacement" data-tpl-set-val="left">⬅️ Gauche</button>
          <button type="button" class="pill-tab ${t.logoPlacement === "center" ? "active" : ""}" data-tpl-set-key="logoPlacement" data-tpl-set-val="center">⬆️ Centre</button>
          <button type="button" class="pill-tab ${t.logoPlacement === "right" ? "active" : ""}" data-tpl-set-key="logoPlacement" data-tpl-set-val="right">➡️ Droite</button>
        </div>
      </div>
      ${rangeRow("logoSizePx", "Taille du Logo", t.logoSizePx, 28, 150, 2, " px")}
      ${rangeRow("logoOpacity", "Opacité", t.logoOpacity, 0.2, 1, 0.05, "")}
      ${rotationControls("logoRotation", "Rotation du Logo", t.logoRotation)}
      ${positionControls("logo", t.logoOffsetX, t.logoOffsetY)}
    `;
  }

  if (activeTab === "number") {
    return `
      <label style="display:flex;align-items:center;gap:8px;font-weight:800;cursor:pointer">
        <input type="checkbox" data-tpl-check="numberVisible" ${t.numberVisible ? "checked" : ""} /> Afficher le Bloc Numéro de Facture
      </label>
      <div class="tpl-control-row">
        <label class="field-label">Emplacement du Numéro</label>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <button type="button" class="pill-tab ${t.numberPlacement === "top-right" ? "active" : ""}" data-tpl-set-key="numberPlacement" data-tpl-set-val="top-right">↗️ Haut Droite</button>
          <button type="button" class="pill-tab ${t.numberPlacement === "top-left" ? "active" : ""}" data-tpl-set-key="numberPlacement" data-tpl-set-val="top-left">↖️ Haut Gauche</button>
          <button type="button" class="pill-tab ${t.numberPlacement === "top-center" ? "active" : ""}" data-tpl-set-key="numberPlacement" data-tpl-set-val="top-center">⬆️ Haut Centre</button>
          <button type="button" class="pill-tab ${t.numberPlacement === "below-header" ? "active" : ""}" data-tpl-set-key="numberPlacement" data-tpl-set-val="below-header">⬇️ Sous En-tête</button>
        </div>
      </div>
      <div class="tpl-control-row">
        <label class="field-label">Style du Bloc Numéro</label>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <button type="button" class="pill-tab ${t.numberStyle === "boxed" ? "active" : ""}" data-tpl-set-key="numberStyle" data-tpl-set-val="boxed">▢ Encadré</button>
          <button type="button" class="pill-tab ${t.numberStyle === "badge" ? "active" : ""}" data-tpl-set-key="numberStyle" data-tpl-set-val="badge">■ Badge Couleur</button>
          <button type="button" class="pill-tab ${t.numberStyle === "plain" ? "active" : ""}" data-tpl-set-key="numberStyle" data-tpl-set-val="plain">Aa Simple</button>
        </div>
      </div>
      <div class="form-grid">
        <div>
          <label class="field-label">Titre (ex: FACTURE, BON)</label>
          <input class="input" data-tpl-text="numberLabel" value="${esc(t.numberLabel)}" />
        </div>
        <div>
          <label class="field-label">Préfixe (ex: #, N° )</label>
          <input class="input" data-tpl-text="numberPrefix" value="${esc(t.numberPrefix)}" />
        </div>
      </div>
      ${rangeRow("numberFontSize", "Taille Numéro", t.numberFontSize, 11, 28, 1, " px")}
      ${rotationControls("numberRotation", "Rotation du Numéro", t.numberRotation)}
      ${positionControls("number", t.numberOffsetX, t.numberOffsetY)}
    `;
  }

  if (activeTab === "company") {
    return `
      <label style="display:flex;align-items:center;gap:8px;font-weight:800;cursor:pointer">
        <input type="checkbox" data-tpl-check="companyVisible" ${t.companyVisible ? "checked" : ""} /> Afficher les coordonnées Entreprise
      </label>
      <div class="tpl-control-row">
        <label class="field-label">Alignement</label>
        <div style="display:flex;gap:6px">
          <button type="button" class="pill-tab ${t.companyAlign === "left" ? "active" : ""}" data-tpl-set-key="companyAlign" data-tpl-set-val="left">⬅️ Gauche</button>
          <button type="button" class="pill-tab ${t.companyAlign === "center" ? "active" : ""}" data-tpl-set-key="companyAlign" data-tpl-set-val="center">↔️ Centre</button>
          <button type="button" class="pill-tab ${t.companyAlign === "right" ? "active" : ""}" data-tpl-set-key="companyAlign" data-tpl-set-val="right">➡️ Droite</button>
        </div>
      </div>
      ${rangeRow("companyFontSize", "Taille Nom Commercial", t.companyFontSize, 13, 30, 1, " px")}
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:8px">
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showArabicName" ${t.showArabicName ? "checked" : ""} /> Nom Arabe</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showAddress" ${t.showAddress ? "checked" : ""} /> Adresse</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showPhones" ${t.showPhones ? "checked" : ""} /> Téléphones</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showSiteAndSeller" ${t.showSiteAndSeller ? "checked" : ""} /> Site &amp; Vendeur</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px;grid-column:1/-1"><input type="checkbox" data-tpl-check="showContactBadges" ${t.showContactBadges ? "checked" : ""} /> Badges WhatsApp &amp; Dépôt</label>
      </div>
      ${rotationControls("companyRotation", "Rotation En-tête", t.companyRotation)}
      ${positionControls("company", t.companyOffsetX, t.companyOffsetY)}
    `;
  }

  if (activeTab === "client") {
    return `
      <label style="display:flex;align-items:center;gap:8px;font-weight:800;cursor:pointer">
        <input type="checkbox" data-tpl-check="clientVisible" ${t.clientVisible ? "checked" : ""} /> Afficher le Bloc Client
      </label>
      <div class="tpl-control-row">
        <label class="field-label">Alignement</label>
        <div style="display:flex;gap:6px">
          <button type="button" class="pill-tab ${t.clientAlign === "left" ? "active" : ""}" data-tpl-set-key="clientAlign" data-tpl-set-val="left">⬅️ Gauche</button>
          <button type="button" class="pill-tab ${t.clientAlign === "center" ? "active" : ""}" data-tpl-set-key="clientAlign" data-tpl-set-val="center">↔️ Centre</button>
          <button type="button" class="pill-tab ${t.clientAlign === "right" ? "active" : ""}" data-tpl-set-key="clientAlign" data-tpl-set-val="right">➡️ Droite</button>
        </div>
      </div>
      <div style="display:flex;gap:14px;flex-wrap:wrap">
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showClientPhone" ${t.showClientPhone ? "checked" : ""} /> Tél Client</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showPaymentStatus" ${t.showPaymentStatus ? "checked" : ""} /> Statut Paiement</label>
      </div>
      <div class="tpl-control-inline">
        <label class="field-label" style="margin:0">Fond du cadre Client</label>
        <input type="color" data-tpl-color="clientBoxBg" value="${esc(t.clientBoxBg)}" style="width:42px;height:28px;border:none;background:none;cursor:pointer" />
      </div>
      ${rotationControls("clientRotation", "Rotation Bloc Client", t.clientRotation)}
      ${positionControls("client", t.clientOffsetX, t.clientOffsetY)}
    `;
  }

  if (activeTab === "table") {
    return `
      ${rangeRow("tableFontSize", "Taille texte tableau", t.tableFontSize, 9, 15, 0.5, " px")}
      ${rangeRow("tableRowPadding", "Hauteur / Espacement lignes", t.tableRowPadding, 2, 12, 1, " px")}
      <div class="tpl-control-row">
        <label class="field-label">Style En-tête Tableau</label>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <button type="button" class="pill-tab ${t.tableHeaderStyle === "dark" ? "active" : ""}" data-tpl-set-key="tableHeaderStyle" data-tpl-set-val="dark">Noir</button>
          <button type="button" class="pill-tab ${t.tableHeaderStyle === "accent" ? "active" : ""}" data-tpl-set-key="tableHeaderStyle" data-tpl-set-val="accent">Couleur Accent</button>
          <button type="button" class="pill-tab ${t.tableHeaderStyle === "light" ? "active" : ""}" data-tpl-set-key="tableHeaderStyle" data-tpl-set-val="light">Clair (Éco)</button>
        </div>
      </div>
      <div class="tpl-control-row">
        <label class="field-label">Bordures</label>
        <div style="display:flex;gap:6px;flex-wrap:wrap">
          <button type="button" class="pill-tab ${t.tableBorders === "classic" ? "active" : ""}" data-tpl-set-key="tableBorders" data-tpl-set-val="classic">Classique</button>
          <button type="button" class="pill-tab ${t.tableBorders === "grid" ? "active" : ""}" data-tpl-set-key="tableBorders" data-tpl-set-val="grid">Grille complète</button>
          <button type="button" class="pill-tab ${t.tableBorders === "minimal" ? "active" : ""}" data-tpl-set-key="tableBorders" data-tpl-set-val="minimal">Minimal</button>
        </div>
      </div>
      <label style="display:flex;align-items:center;gap:8px;font-size:12.5px;font-weight:700"><input type="checkbox" data-tpl-check="tableZebra" ${t.tableZebra ? "checked" : ""} /> Lignes alternées (Zebra)</label>
      <div class="tpl-control-row">
        <label class="field-label">Colonnes visibles</label>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:7px;font-size:12.5px">
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowUsine" ${t.colShowUsine ? "checked" : ""} /> Usine</label>
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowDimension" ${t.colShowDimension ? "checked" : ""} /> Dimension</label>
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowM2Carton" ${t.colShowM2Carton ? "checked" : ""} /> m² / crt</label>
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowCartons" ${t.colShowCartons ? "checked" : ""} /> Cartons / Qté</label>
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowSurface" ${t.colShowSurface ? "checked" : ""} /> Surface m²</label>
          <label style="display:flex;align-items:center;gap:6px"><input type="checkbox" data-tpl-check="colShowUnitPrice" ${t.colShowUnitPrice ? "checked" : ""} /> Prix Unitaire</label>
        </div>
      </div>
    `;
  }

  if (activeTab === "totals") {
    return `
      <div class="tpl-control-row">
        <label class="field-label">Position du Bloc Totaux</label>
        <div style="display:flex;gap:6px">
          <button type="button" class="pill-tab ${t.totalsAlign === "left" ? "active" : ""}" data-tpl-set-key="totalsAlign" data-tpl-set-val="left">⬅️ Gauche</button>
          <button type="button" class="pill-tab ${t.totalsAlign === "right" ? "active" : ""}" data-tpl-set-key="totalsAlign" data-tpl-set-val="right">➡️ Droite</button>
          <button type="button" class="pill-tab ${t.totalsAlign === "full" ? "active" : ""}" data-tpl-set-key="totalsAlign" data-tpl-set-val="full">↔️ Pleine Largeur</button>
        </div>
      </div>
      ${rangeRow("totalsFontSize", "Taille texte Totaux", t.totalsFontSize, 10, 18, 0.5, " px")}
      <div style="display:flex;gap:14px;flex-wrap:wrap">
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showRemise" ${t.showRemise ? "checked" : ""} /> Afficher Remise</label>
        <label style="display:flex;align-items:center;gap:6px;font-size:12.5px"><input type="checkbox" data-tpl-check="showPaidAndRest" ${t.showPaidAndRest ? "checked" : ""} /> Afficher Payé &amp; Reste</label>
      </div>
      ${rotationControls("totalsRotation", "Rotation Bloc Totaux", t.totalsRotation)}
      ${positionControls("totals", t.totalsOffsetX, t.totalsOffsetY)}
    `;
  }

  // "note" tab
  return `
    <div class="tpl-control-row">
      <label class="field-label">Note en haut du tableau (optionnelle)</label>
      <textarea class="input" rows="2" data-tpl-text="headerNote" placeholder="Ex : Marchandise à vérifier avant chargement...">${esc(t.headerNote)}</textarea>
    </div>
    <div class="tpl-control-row">
      <label class="field-label">Note par défaut en bas de TOUTES les factures</label>
      <textarea class="input" rows="3" data-tpl-text="footerNote" placeholder="Ex : Merci pour votre confiance • Aucun retour après 48h">${esc(t.footerNote)}</textarea>
    </div>
    <div class="tpl-control-row">
      <label class="field-label">Alignement de la Note</label>
      <div style="display:flex;gap:6px">
        <button type="button" class="pill-tab ${t.footerNoteAlign === "left" ? "active" : ""}" data-tpl-set-key="footerNoteAlign" data-tpl-set-val="left">⬅️ Gauche</button>
        <button type="button" class="pill-tab ${t.footerNoteAlign === "center" ? "active" : ""}" data-tpl-set-key="footerNoteAlign" data-tpl-set-val="center">↔️ Centre</button>
        <button type="button" class="pill-tab ${t.footerNoteAlign === "right" ? "active" : ""}" data-tpl-set-key="footerNoteAlign" data-tpl-set-val="right">➡️ Droite</button>
      </div>
    </div>
    ${rangeRow("footerNoteFontSize", "Taille Note", t.footerNoteFontSize, 9, 16, 0.5, " px")}
    ${rotationControls("footerNoteRotation", "Rotation Note", t.footerNoteRotation)}
    ${positionControls("footerNote", t.footerNoteOffsetX, t.footerNoteOffsetY)}
    <hr style="border:none;border-top:1px solid var(--border);margin:4px 0" />
    <label style="display:flex;align-items:center;gap:8px;font-weight:800;cursor:pointer">
      <input type="checkbox" data-tpl-check="showSignatures" ${t.showSignatures ? "checked" : ""} /> Afficher zone Signatures &amp; Cachet
    </label>
    <div class="form-grid">
      <div><label class="field-label">Signature Gauche</label><input class="input" data-tpl-text="signatureLeftLabel" value="${esc(t.signatureLeftLabel)}" /></div>
      <div><label class="field-label">Signature Droite</label><input class="input" data-tpl-text="signatureRightLabel" value="${esc(t.signatureRightLabel)}" /></div>
    </div>
    <hr style="border:none;border-top:1px solid var(--border);margin:4px 0" />
    <div class="tpl-control-row">
      <label class="field-label">Filigrane / Cachet en arrière-plan (ex: CASACERAM, PAYÉ)</label>
      <input class="input" data-tpl-text="watermarkText" value="${esc(t.watermarkText)}" placeholder="Laisser vide pour désactiver" />
    </div>
    ${rangeRow("watermarkFontSize", "Taille Filigrane", t.watermarkFontSize, 28, 100, 2, " px")}
    ${rangeRow("watermarkRotation", "Rotation Filigrane", t.watermarkRotation, -90, 90, 5, "°")}
    ${rangeRow("watermarkOpacity", "Transparence Filigrane", t.watermarkOpacity, 0.03, 0.25, 0.01, "")}
  `;
}

export function renderInvoiceStudioCard({ draftTemplate, activeTab = "logo", storeInfo, helpers }) {
  const t = normalizeInvoiceTemplate(draftTemplate);
  const paperCls = `${t.paperSize === "A5" ? "paper-a5" : ""} ${t.orientation === "landscape" ? "paper-landscape" : ""}`.trim();
  const sheetHtml = renderCustomInvoiceSheetHtml({
    invoice: SAMPLE_PREVIEW_INVOICE,
    storeInfo,
    template: t,
    printMode: "complet",
    interactive: true,
    selectedBlock: activeTab,
    helpers,
  });

  return `
    <div class="card" id="invoice-studio-card" style="border:1.5px solid rgba(240,180,41,0.45)">
      <div class="card-header" style="flex-wrap:wrap;gap:10px">
        <div>
          <h2 class="card-title" style="color:#f7ca5c">🎨 Studio Modèle de Facture (Éditeur Visuel)</h2>
          <div style="font-size:12.5px;color:var(--ink-muted);margin-top:2px">
            Personnalisez l'emplacement du logo, du numéro, les rotations, les colonnes et vos notes. <strong>Cliquez ou glissez directement un bloc sur la facture</strong>, puis enregistrez pour l'appliquer à toutes vos futures factures.
          </div>
        </div>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <button type="button" id="tpl-reset-all-btn" class="btn btn-secondary btn-sm">↺ Par défaut</button>
          <button type="button" id="tpl-test-pdf-btn" class="btn btn-secondary btn-sm">🖨️ Tester PDF</button>
          <button type="button" id="tpl-save-btn" class="btn btn-primary">💾 Enregistrer ce modèle</button>
        </div>
      </div>

      <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:14px;padding:8px 10px;background:#0e131d;border:1px solid var(--border);border-radius:10px">
        <span style="font-size:11.5px;font-weight:800;color:#f7ca5c;text-transform:uppercase">Modèles rapides :</span>
        ${Object.entries(INVOICE_TEMPLATE_PRESETS)
          .map(
            ([pid, preset]) =>
              `<button type="button" class="pill-tab" style="padding:4px 10px;font-size:12px" data-tpl-preset="${pid}">✨ ${esc(preset.label)}</button>`
          )
          .join("")}
      </div>

      <div class="tpl-studio-grid">
        <div class="tpl-controls-panel">
          <div class="tpl-section-tabs">
            ${STUDIO_TABS.map(
              (tab) =>
                `<button type="button" class="pill-tab ${activeTab === tab.id ? "active" : ""}" style="padding:5px 9px;font-size:12px" data-tpl-tab="${tab.id}">${tab.label}</button>`
            ).join("")}
          </div>
          <div id="tpl-inspector-body" style="display:flex;flex-direction:column;gap:11px;margin-top:4px">
            ${renderInspectorBody(t, activeTab)}
          </div>
        </div>

        <div class="tpl-preview-stage">
          <div style="width:100%;display:flex;justify-content:space-between;align-items:center;font-size:12px;color:#cbd5e1;flex-wrap:wrap;gap:6px">
            <span>👁️ <strong>Aperçu en direct</strong> — ${t.paperSize} ${t.orientation === "landscape" ? "Paysage" : "Portrait"}</span>
            <span style="color:#f7ca5c">💡 Glissez le Logo, le Numéro, le Client, les Totaux ou la Note avec la souris</span>
          </div>
          <div id="tpl-live-paper" class="tpl-paper-frame ${paperCls}">
            ${sheetHtml}
          </div>
        </div>
      </div>
    </div>
  `;
}

/**
 * Attaches all live interactive listeners (tabs, sliders, text inputs, presets, and mouse drag-to-move)
 * without triggering a full app re-render on every mousemove/input tick!
 */
export function bindInvoiceStudioHandlers({
  getDraft,
  setDraft,
  getActiveTab,
  setActiveTab,
  storeInfo,
  helpers,
  onSaveTemplate,
  onTestPrint,
  onConfirmReset,
}) {
  const card = document.getElementById("invoice-studio-card");
  if (!card) return;

  const refreshLivePreview = () => {
    const paper = document.getElementById("tpl-live-paper");
    if (!paper) return;
    const t = normalizeInvoiceTemplate(getDraft());
    paper.className = `tpl-paper-frame ${t.paperSize === "A5" ? "paper-a5" : ""} ${t.orientation === "landscape" ? "paper-landscape" : ""}`.trim();
    paper.innerHTML = renderCustomInvoiceSheetHtml({
      invoice: SAMPLE_PREVIEW_INVOICE,
      storeInfo,
      template: t,
      printMode: "complet",
      interactive: true,
      selectedBlock: getActiveTab(),
      helpers,
    });
    attachPaperDragHandlers();
  };

  const refreshInspector = () => {
    const body = document.getElementById("tpl-inspector-body");
    if (!body) return;
    const t = normalizeInvoiceTemplate(getDraft());
    body.innerHTML = renderInspectorBody(t, getActiveTab());
    card.querySelectorAll("[data-tpl-tab]").forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.tplTab === getActiveTab());
    });
    bindInspectorInputs();
  };

  const updateKey = (key, val, rerenderInspector = false) => {
    const next = normalizeInvoiceTemplate({ ...getDraft(), [key]: val });
    setDraft(next);
    refreshLivePreview();
    if (rerenderInspector) {
      refreshInspector();
    }
  };

  const bindInspectorInputs = () => {
    const body = document.getElementById("tpl-inspector-body");
    if (!body) return;

    body.querySelectorAll("[data-tpl-range]").forEach((el) => {
      el.addEventListener("input", () => {
        const key = el.dataset.tplRange;
        const unit = el.dataset.tplUnit || "";
        const val = Number(el.value);
        const badge = body.querySelector(`[data-tpl-val-for="${key}"]`);
        if (badge) badge.textContent = `${val}${unit}`;
        updateKey(key, val, false);
      });
    });

    body.querySelectorAll("[data-tpl-set-key]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const key = btn.dataset.tplSetKey;
        const rawVal = btn.dataset.tplSetVal;
        const numVal = Number(rawVal);
        const val = key.includes("Rotation") || key.includes("Offset") ? numVal : rawVal;
        updateKey(key, val, true);
      });
    });

    body.querySelectorAll("[data-tpl-check]").forEach((cb) => {
      cb.addEventListener("change", () => {
        updateKey(cb.dataset.tplCheck, Boolean(cb.checked), false);
      });
    });

    body.querySelectorAll("[data-tpl-select]").forEach((sel) => {
      sel.addEventListener("change", () => {
        updateKey(sel.dataset.tplSelect, sel.value, false);
      });
    });

    body.querySelectorAll("[data-tpl-color]").forEach((inp) => {
      inp.addEventListener("input", () => {
        updateKey(inp.dataset.tplColor, inp.value, false);
      });
    });

    body.querySelectorAll("[data-tpl-text]").forEach((inp) => {
      inp.addEventListener("input", () => {
        updateKey(inp.dataset.tplText, inp.value, false);
      });
    });

    body.querySelectorAll("[data-tpl-reset-pos]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const p = btn.dataset.tplResetPos;
        const next = normalizeInvoiceTemplate({
          ...getDraft(),
          [`${p}OffsetX`]: 0,
          [`${p}OffsetY`]: 0,
          [`${p}Rotation`]: 0,
        });
        setDraft(next);
        refreshInspector();
        refreshLivePreview();
      });
    });
  };

  const blockToPrefix = {
    logo: "logo",
    number: "number",
    company: "company",
    client: "client",
    totals: "totals",
    note: "footerNote",
  };

  const attachPaperDragHandlers = () => {
    const paper = document.getElementById("tpl-live-paper");
    if (!paper) return;
    paper.querySelectorAll("[data-tpl-block]").forEach((el) => {
      el.addEventListener("mousedown", (ev) => {
        ev.preventDefault();
        const blockId = el.dataset.tplBlock;
        const prefix = blockToPrefix[blockId];
        if (!prefix) return;

        if (getActiveTab() !== blockId) {
          setActiveTab(blockId);
          refreshInspector();
        }
        paper.querySelectorAll(".tpl-draggable").forEach((d) => d.classList.remove("tpl-selected"));
        el.classList.add("tpl-selected");

        const startX = ev.clientX;
        const startY = ev.clientY;
        const startDraft = normalizeInvoiceTemplate(getDraft());
        const baseOffX = Number(startDraft[`${prefix}OffsetX`]) || 0;
        const baseOffY = Number(startDraft[`${prefix}OffsetY`]) || 0;
        const rot = Number(startDraft[`${prefix}Rotation`]) || 0;
        // Approx 3.78 px per mm on standard 96dpi desktop monitor
        const pxPerMm = 3.78;

        const onMove = (moveEv) => {
          const dxMm = Math.round((moveEv.clientX - startX) / pxPerMm);
          const dyMm = Math.round((moveEv.clientY - startY) / pxPerMm);
          const nextX = Math.max(-140, Math.min(140, baseOffX + dxMm));
          const nextY = Math.max(-90, Math.min(180, baseOffY + dyMm));
          el.style.transform = `translate(${nextX}mm, ${nextY}mm) rotate(${rot}deg)`;
          el.style.transformOrigin = "center center";

          const cur = normalizeInvoiceTemplate({
            ...getDraft(),
            [`${prefix}OffsetX`]: nextX,
            [`${prefix}OffsetY`]: nextY,
          });
          setDraft(cur);

          const xRange = card.querySelector(`[data-tpl-range="${prefix}OffsetX"]`);
          const yRange = card.querySelector(`[data-tpl-range="${prefix}OffsetY"]`);
          const xValEl = card.querySelector(`[data-tpl-val-for="${prefix}OffsetX"]`);
          const yValEl = card.querySelector(`[data-tpl-val-for="${prefix}OffsetY"]`);
          if (xRange) xRange.value = String(nextX);
          if (yRange) yRange.value = String(nextY);
          if (xValEl) xValEl.textContent = `${nextX} mm`;
          if (yValEl) yValEl.textContent = `${nextY} mm`;
        };

        const onUp = () => {
          window.removeEventListener("mousemove", onMove);
          window.removeEventListener("mouseup", onUp);
        };

        window.addEventListener("mousemove", onMove);
        window.addEventListener("mouseup", onUp);
      });
    });
  };

  card.querySelectorAll("[data-tpl-tab]").forEach((btn) => {
    btn.addEventListener("click", () => {
      setActiveTab(btn.dataset.tplTab);
      refreshInspector();
      refreshLivePreview();
    });
  });

  card.querySelectorAll("[data-tpl-preset]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const preset = INVOICE_TEMPLATE_PRESETS[btn.dataset.tplPreset];
      if (!preset) return;
      const next = normalizeInvoiceTemplate({ ...getDraft(), ...preset.patch });
      setDraft(next);
      refreshInspector();
      refreshLivePreview();
    });
  });

  document.getElementById("tpl-save-btn")?.addEventListener("click", () => {
    onSaveTemplate(normalizeInvoiceTemplate(getDraft()));
  });

  document.getElementById("tpl-test-pdf-btn")?.addEventListener("click", () => {
    onTestPrint(normalizeInvoiceTemplate(getDraft()));
  });

  document.getElementById("tpl-reset-all-btn")?.addEventListener("click", async () => {
    const ok = await onConfirmReset();
    if (!ok) return;
    setDraft(normalizeInvoiceTemplate(DEFAULT_INVOICE_TEMPLATE));
    refreshInspector();
    refreshLivePreview();
  });

  bindInspectorInputs();
  attachPaperDragHandlers();
}
