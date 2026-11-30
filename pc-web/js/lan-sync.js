// Casaceram POS — Local Network / Phone Hotspot Bidirectional Live Sync Client
// Connects directly to the Casaceram Android App's embedded HTTP LAN Server (default port 8787)
// over Phone Wi-Fi Hotspot or local Wi-Fi — IP + 4-digit pairing code, zero cloud/internet required!

const STORAGE_KEY = "casaceram_lan_sync_cfg_v1";
const DIRTY_STORAGE_KEY = "casaceram_lan_sync_dirty_v2";

export function loadLanSyncConfig() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return { phoneUrl: "", pairingCode: "", autoSync: true };
    const parsed = JSON.parse(raw);
    return {
      phoneUrl: normalizePhoneBaseUrl(parsed.phoneUrl || ""),
      pairingCode: String(parsed.pairingCode || "").replace(/\D/g, "").slice(0, 6),
      autoSync: parsed.autoSync !== false,
    };
  } catch {
    return { phoneUrl: "", pairingCode: "", autoSync: true };
  }
}

export function saveLanSyncConfig(cfg) {
  try {
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        phoneUrl: normalizePhoneBaseUrl(cfg.phoneUrl || ""),
        pairingCode: String(cfg.pairingCode || "").replace(/\D/g, "").slice(0, 6),
        autoSync: cfg.autoSync !== false,
      })
    );
  } catch {
    // ignore storage quota errors
  }
}

export function normalizePhoneBaseUrl(raw) {
  let s = String(raw || "").trim();
  if (!s) return "";
  if (!/^https?:\/\//i.test(s)) {
    s = `http://${s}`;
  }
  s = s.replace(/\/+$/, "");
  // If user typed just an IP without port, default to :8787
  try {
    const u = new URL(s);
    if (!u.port) u.port = "8787";
    return `${u.protocol}//${u.hostname}:${u.port}`;
  } catch {
    return "";
  }
}

function parseTs(val) {
  if (typeof val === "number" && Number.isFinite(val)) return val;
  const t = Date.parse(String(val || ""));
  return Number.isFinite(t) ? t : 0;
}

function normalizeSyncToken(raw) {
  return String(raw || "")
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[×/]/g, "x")
    .replace(/[^a-z0-9x]+/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

export function normalizeProductMatchKey(name, dimension) {
  return `${normalizeSyncToken(name)}|${normalizeSyncToken(dimension)}`;
}

export function normalizeCanonicalProductKey(name, dimension, usine, colorName, finition) {
  return [
    normalizeSyncToken(name),
    normalizeSyncToken(dimension),
    normalizeSyncToken(usine),
    normalizeSyncToken(colorName),
    normalizeSyncToken(finition),
  ].join("|");
}

function productFieldsChanged(a, b) {
  if (!a || !b) return true;
  return (
    Math.trunc(Number(a.stock) || 0) !== Math.trunc(Number(b.stock) || 0) ||
    Number(a.prix) !== Number(b.prix) ||
    Number(a.prixPiece || 0) !== Number(b.prixPiece || 0) ||
    Number(a.prixAchat || 0) !== Number(b.prixAchat || 0) ||
    Number(a.m2Carton || a.m2_carton || 0) !== Number(b.m2Carton || b.m2_carton || 0) ||
    Math.trunc(Number(a.pcs) || 1) !== Math.trunc(Number(b.pcs) || 1) ||
    Math.trunc(Number(a.unitsPerPalette) || 0) !== Math.trunc(Number(b.unitsPerPalette) || 0) ||
    String(a.name || "") !== String(b.name || "") ||
    String(a.usine || "") !== String(b.usine || "") ||
    String(a.dimension || "") !== String(b.dimension || "") ||
    String(a.finition || "") !== String(b.finition || "") ||
    String(a.colorName || "") !== String(b.colorName || "") ||
    String(a.color || "") !== String(b.color || "") ||
    String(a.pricingUnit || "") !== String(b.pricingUnit || "") ||
    String(a.categorie || "") !== String(b.categorie || "") ||
    String(a.choix || "") !== String(b.choix || "") ||
    String(a.description || "") !== String(b.description || "") ||
    Boolean(a.hasDuoTone) !== Boolean(b.hasDuoTone) ||
    String(a.tone1Name || "") !== String(b.tone1Name || "") ||
    String(a.tone2Name || "") !== String(b.tone2Name || "") ||
    (Boolean(b.image) && String(a.image || "") !== String(b.image || ""))
  );
}

/**
 * Deterministic, duplicate-free, double-deduction-safe merge between PC state and
 * Phone's authoritative merged snapshot across ALL sections:
 * products, customers, suppliers, supplierMovements, invoices, caisseMovements,
 * dailyCaisseCounts, and storeInfo.
 */
export function mergeLanSyncState(
  localState,
  remotePayload,
  {
    preferRemoteStock = true,
    localDirtyProductIds = [],
    localDirtyCustomerIds = [],
    localDirtySupplierIds = [],
    localDeletedProductIds = {},
    localDeletedCustomerIds = {},
    localDeletedSupplierIds = {},
    pendingStockProductIds = [],
    nowMs = Date.now(),
  } = {}
) {
  const remote = remotePayload && typeof remotePayload === "object" ? remotePayload : {};
  const dirtyProdSet = new Set(Array.isArray(localDirtyProductIds) ? localDirtyProductIds.map(String) : []);
  const dirtyCustSet = new Set(Array.isArray(localDirtyCustomerIds) ? localDirtyCustomerIds.map(String) : []);
  const dirtySupSet = new Set(Array.isArray(localDirtySupplierIds) ? localDirtySupplierIds.map(String) : []);
  const pendingStockProdSet = new Set(Array.isArray(pendingStockProductIds) ? pendingStockProductIds.map(String) : []);
  const localDeleted = localDeletedProductIds && typeof localDeletedProductIds === "object" ? localDeletedProductIds : {};
  const localDeletedCust = localDeletedCustomerIds && typeof localDeletedCustomerIds === "object" ? localDeletedCustomerIds : {};
  const localDeletedSup = localDeletedSupplierIds && typeof localDeletedSupplierIds === "object" ? localDeletedSupplierIds : {};

  // Clock skew compensation: translate Phone timestamps into PC clock domain
  const remoteServerNowMs = Number(remote.serverNowMs || 0);
  const clockOffsetMs = remoteServerNowMs > 0 ? nowMs - remoteServerNowMs : 0;

  let changedProducts = 0;
  let changedCustomers = 0;
  let changedSuppliers = 0;
  let changedInvoices = 0;
  let changedCaisse = 0;

  // 1. Index local products by id AND canonical key (zero duplicates!)
  const localProducts = Array.isArray(localState.products) ? localState.products : [];
  const remoteProducts = Array.isArray(remote.products) ? remote.products : [];
  const byId = new Map();
  const canonToId = new Map();
  for (const lp of localProducts) {
    if (!lp || !lp.id) continue;
    const id = String(lp.id);
    byId.set(id, { ...lp });
    const ck = normalizeCanonicalProductKey(lp.name, lp.dimension, lp.usine, lp.colorName, lp.finition);
    if (ck && !canonToId.has(ck)) canonToId.set(ck, id);
  }

  // 1a. Apply remote product deletions (unless PC edited the product locally right now)
  if (remote.deletedProductIds && typeof remote.deletedProductIds === "object") {
    for (const [delIdRaw, delIso] of Object.entries(remote.deletedProductIds)) {
      const delId = String(delIdRaw || "").trim();
      if (!delId || dirtyProdSet.has(delId)) continue;
      const existing = byId.get(delId);
      if (!existing) continue;
      const localTs = Math.max(parseTs(existing.stockUpdatedAt), parseTs(existing.updatedAt));
      const rawDelTs = parseTs(delIso);
      const adjDelTs = rawDelTs > 0 ? rawDelTs + clockOffsetMs : nowMs;
      if (localTs === 0 || adjDelTs >= localTs) {
        byId.delete(delId);
        canonToId.delete(
          normalizeCanonicalProductKey(existing.name, existing.dimension, existing.usine, existing.colorName, existing.finition)
        );
        changedProducts += 1;
      }
    }
  }

  // 1b. Merge remote products (adopt Phone's canonical ID + authoritative reconciled stock)
  for (const rp of remoteProducts) {
    if (!rp || !rp.id) continue;
    const incomingId = String(rp.id);
    const canonKey = normalizeCanonicalProductKey(rp.name, rp.dimension, rp.usine, rp.colorName, rp.finition);
    const matchedLocalId = byId.has(incomingId) ? incomingId : canonToId.get(canonKey) || null;
    const existing = matchedLocalId ? byId.get(matchedLocalId) : null;

    if (localDeleted[incomingId] || (matchedLocalId && localDeleted[matchedLocalId])) continue;

    const rawRemoteTs = Math.max(parseTs(rp.stockUpdatedAt), parseTs(rp.updatedAt));
    const adjRemoteTs = rawRemoteTs > 0 ? rawRemoteTs + clockOffsetMs : 0;
    const normalizedStamp = adjRemoteTs > 0 ? new Date(Math.min(adjRemoteTs, nowMs)).toISOString() : undefined;
    const remoteStock = Math.max(0, Math.trunc(Number(rp.stock) || 0));
    const remoteM2 = Number(rp.m2Carton ?? rp.m2_carton ?? existing?.m2Carton ?? 1) || 1;

    if (!existing) {
      const added = {
        ...rp,
        id: incomingId,
        m2Carton: remoteM2,
        m2_carton: remoteM2,
        stock: remoteStock,
        updatedAt: normalizedStamp || rp.updatedAt || null,
        stockUpdatedAt: normalizedStamp || rp.stockUpdatedAt || rp.updatedAt || null,
      };
      byId.set(incomingId, added);
      if (canonKey) canonToId.set(canonKey, incomingId);
      changedProducts += 1;
      continue;
    }

    // Never clobber an unpushed local edit on PC
    if (dirtyProdSet.has(existing.id) || dirtyProdSet.has(incomingId)) continue;

    const hasPendingStock = pendingStockProdSet.has(existing.id) || pendingStockProdSet.has(incomingId);
    const localTs = Math.max(parseTs(existing.stockUpdatedAt), parseTs(existing.updatedAt));
    const stockDiffers = !hasPendingStock && preferRemoteStock && Math.trunc(Number(existing.stock) || 0) !== remoteStock;
    const metaNewer = adjRemoteTs > 0 && (localTs === 0 || adjRemoteTs >= localTs);

    // If matched by canonical key with a different local ID, align ID to Phone's canonical ID to prevent future duplicates
    const canonicalIdChanged = existing.id !== incomingId;
    if (metaNewer || stockDiffers || canonicalIdChanged) {
      const nextFinition =
        metaNewer && rp.finition !== undefined && rp.finition !== null ? String(rp.finition) : existing.finition;
      const nextFinitions =
        metaNewer && Array.isArray(rp.finitions) && rp.finitions.length > 0
          ? rp.finitions
          : nextFinition
          ? String(nextFinition)
              .split(/[,/+]+/)
              .map((s) => s.trim())
              .filter(Boolean)
          : existing.finitions;

      const merged = {
        ...existing,
        ...(metaNewer ? rp : {}),
        id: incomingId,
        m2Carton: metaNewer ? remoteM2 : existing.m2Carton,
        m2_carton: metaNewer ? remoteM2 : existing.m2_carton,
        image: (metaNewer && rp.image) || existing.image || "",
        finition: nextFinition,
        finitions: nextFinitions,
        stock: hasPendingStock ? existing.stock : preferRemoteStock ? remoteStock : existing.stock,
        prix:
          metaNewer && rp.prix !== undefined && rp.prix !== null
            ? Math.max(0, Number(rp.prix) || 0)
            : existing.prix,
        prixPiece:
          metaNewer && rp.prixPiece !== undefined && rp.prixPiece !== null
            ? Math.max(0, Number(rp.prixPiece) || 0)
            : existing.prixPiece,
        prixAchat:
          metaNewer && rp.prixAchat !== undefined && rp.prixAchat !== null && Number(rp.prixAchat) > 0
            ? Number(rp.prixAchat)
            : existing.prixAchat,
        updatedAt: normalizedStamp || existing.updatedAt,
        stockUpdatedAt: normalizedStamp || existing.stockUpdatedAt,
      };
      if (canonicalIdChanged) {
        byId.delete(existing.id);
      }
      if (productFieldsChanged(existing, merged) || canonicalIdChanged) {
        changedProducts += 1;
      }
      byId.set(incomingId, merged);
      const nextKey = normalizeCanonicalProductKey(
        merged.name,
        merged.dimension,
        merged.usine,
        merged.colorName,
        merged.finition
      );
      if (nextKey) canonToId.set(nextKey, incomingId);
    }
  }

  // 2. Merge Customers (deletions + new + updates + dedup by nom+tel)
  const custMap = new Map();
  const custKeyToId = new Map();
  const makeCustKey = (c) => `${normalizeSyncToken(c?.nom)}|${String(c?.tel || "").replace(/\D/g, "")}`;
  for (const c of Array.isArray(localState.customers) ? localState.customers : []) {
    if (!c || !c.id) continue;
    const id = String(c.id);
    custMap.set(id, { ...c });
    const ck = makeCustKey(c);
    if (ck !== "|" && !custKeyToId.has(ck)) custKeyToId.set(ck, id);
  }
  if (remote.deletedCustomerIds && typeof remote.deletedCustomerIds === "object") {
    for (const [delIdRaw, delIso] of Object.entries(remote.deletedCustomerIds)) {
      const delId = String(delIdRaw || "").trim();
      if (!delId || dirtyCustSet.has(delId)) continue;
      const existing = custMap.get(delId);
      if (!existing) continue;
      const localTs = parseTs(existing.updatedAt);
      const rawDelTs = parseTs(delIso);
      const adjDelTs = rawDelTs > 0 ? rawDelTs + clockOffsetMs : nowMs;
      if (localTs === 0 || adjDelTs >= localTs) {
        custMap.delete(delId);
        custKeyToId.delete(makeCustKey(existing));
        changedCustomers += 1;
      }
    }
  }
  for (const rc of Array.isArray(remote.customers) ? remote.customers : []) {
    if (!rc || !rc.id) continue;
    const id = String(rc.id);
    const ck = makeCustKey(rc);
    const existingId = custMap.has(id) ? id : custKeyToId.get(ck) || null;
    if (dirtyCustSet.has(id) || (existingId && dirtyCustSet.has(existingId))) continue;
    if (localDeletedCust[id] || (existingId && localDeletedCust[existingId])) continue;

    const existing = existingId ? custMap.get(existingId) : null;
    const rawRcTs = parseTs(rc.updatedAt);
    const adjRcTs = rawRcTs > 0 ? rawRcTs + clockOffsetMs : 0;
    const localCustTs = existing ? parseTs(existing.updatedAt) : 0;

    if (!existing) {
      custMap.set(id, {
        ...rc,
        id,
        updatedAt: adjRcTs > 0 ? new Date(Math.min(adjRcTs, nowMs)).toISOString() : rc.updatedAt || null,
      });
      if (ck !== "|") custKeyToId.set(ck, id);
      changedCustomers += 1;
    } else if (adjRcTs === 0 || localCustTs === 0 || adjRcTs >= localCustTs || existingId !== id) {
      const mergedCust = {
        ...existing,
        ...rc,
        id,
        isFavorite: existing.isFavorite ?? rc.isFavorite ?? false,
        updatedAt: adjRcTs > 0 ? new Date(Math.min(adjRcTs, nowMs)).toISOString() : existing.updatedAt,
      };
      if (existingId && existingId !== id) custMap.delete(existingId);
      if (
        existingId !== id ||
        mergedCust.nom !== existing.nom ||
        mergedCust.tel !== existing.tel ||
        mergedCust.adresse !== existing.adresse ||
        Number(mergedCust.dette || 0) !== Number(existing.dette || 0) ||
        Number(mergedCust.totalAchats || 0) !== Number(existing.totalAchats || 0)
      ) {
        changedCustomers += 1;
      }
      custMap.set(id, mergedCust);
      if (ck !== "|") custKeyToId.set(ck, id);
    }
  }

  // 3. Merge Suppliers & Supplier Movements (deletions + new + updates)
  const supMap = new Map();
  const supKeyToId = new Map();
  const makeSupKey = (s) => `${normalizeSyncToken(s?.nom)}|${String(s?.tel || "").replace(/\D/g, "")}`;
  for (const s of Array.isArray(localState.suppliers) ? localState.suppliers : []) {
    if (!s || !s.id) continue;
    const id = String(s.id);
    supMap.set(id, { ...s });
    const sk = makeSupKey(s);
    if (sk !== "|" && !supKeyToId.has(sk)) supKeyToId.set(sk, id);
  }
  if (remote.deletedSupplierIds && typeof remote.deletedSupplierIds === "object") {
    for (const [delIdRaw, delIso] of Object.entries(remote.deletedSupplierIds)) {
      const delId = String(delIdRaw || "").trim();
      if (!delId || dirtySupSet.has(delId)) continue;
      const existing = supMap.get(delId);
      if (!existing) continue;
      const localTs = parseTs(existing.updatedAt);
      const rawDelTs = parseTs(delIso);
      const adjDelTs = rawDelTs > 0 ? rawDelTs + clockOffsetMs : nowMs;
      if (localTs === 0 || adjDelTs >= localTs) {
        supMap.delete(delId);
        supKeyToId.delete(makeSupKey(existing));
        changedSuppliers += 1;
      }
    }
  }
  for (const rs of Array.isArray(remote.suppliers) ? remote.suppliers : []) {
    if (!rs || !rs.id) continue;
    const id = String(rs.id);
    const sk = makeSupKey(rs);
    const existingId = supMap.has(id) ? id : supKeyToId.get(sk) || null;
    if (dirtySupSet.has(id) || (existingId && dirtySupSet.has(existingId))) continue;
    if (localDeletedSup[id] || (existingId && localDeletedSup[existingId])) continue;

    const existing = existingId ? supMap.get(existingId) : null;
    if (!existing) {
      supMap.set(id, { ...rs, id });
      if (sk !== "|") supKeyToId.set(sk, id);
      changedSuppliers += 1;
    } else if (
      existingId !== id ||
      rs.nom !== existing.nom ||
      rs.tel !== existing.tel ||
      Number(rs.soldeDette || 0) !== Number(existing.soldeDette || 0) ||
      Number(rs.totalAchats || 0) !== Number(existing.totalAchats || 0)
    ) {
      if (existingId && existingId !== id) supMap.delete(existingId);
      supMap.set(id, { ...existing, ...rs, id });
      if (sk !== "|") supKeyToId.set(sk, id);
      changedSuppliers += 1;
    }
  }

  const supMovMap = new Map();
  for (const sm of Array.isArray(localState.supplierMovements) ? localState.supplierMovements : []) {
    if (sm && sm.id) supMovMap.set(String(sm.id), sm);
  }
  for (const rsm of Array.isArray(remote.supplierMovements) ? remote.supplierMovements : []) {
    if (rsm && rsm.id && !supMovMap.has(String(rsm.id))) {
      supMovMap.set(String(rsm.id), rsm);
      changedSuppliers += 1;
    }
  }
  const mergedSupMovs = Array.from(supMovMap.values()).sort((a, b) => parseTs(b.date) - parseTs(a.date));

  // 4. Merge Invoices by id AND reference (dedup — Phone invoices appear on PC & vice versa!)
  const invMap = new Map();
  const invRefToId = new Map();
  for (const inv of Array.isArray(localState.invoices) ? localState.invoices : []) {
    if (!inv || !inv.id) continue;
    const id = String(inv.id);
    invMap.set(id, inv);
    const refKey = String(inv.reference || "").trim().toUpperCase();
    if (refKey && !invRefToId.has(refKey)) invRefToId.set(refKey, id);
  }
  for (const rInv of Array.isArray(remote.invoices) ? remote.invoices : []) {
    if (!rInv || !rInv.id) continue;
    const id = String(rInv.id);
    const refKey = String(rInv.reference || "").trim().toUpperCase();
    const existingId = invMap.has(id) ? id : (refKey && invRefToId.get(refKey)) || null;
    const existing = existingId ? invMap.get(existingId) : null;
    if (!existing) {
      invMap.set(id, rInv);
      if (refKey) invRefToId.set(refKey, id);
      changedInvoices += 1;
    } else {
      const remotePaid = Number(rInv.montantPaye || 0);
      const localPaid = Number(existing.montantPaye || 0);
      if (
        remotePaid > localPaid + 0.01 ||
        parseTs(rInv.updatedAt) + clockOffsetMs > parseTs(existing.updatedAt || existing.date)
      ) {
        if (existingId && existingId !== id) invMap.delete(existingId);
        invMap.set(id, { ...existing, ...rInv, id });
        if (refKey) invRefToId.set(refKey, id);
        changedInvoices += 1;
      }
    }
  }
  const mergedInvoices = Array.from(invMap.values()).sort((a, b) => parseTs(b.date) - parseTs(a.date));

  // 5. Merge Caisse Movements & Daily Caisse Counts by id
  const caisseMap = new Map();
  for (const m of Array.isArray(localState.caisseMovements) ? localState.caisseMovements : []) {
    if (m && m.id) caisseMap.set(String(m.id), m);
  }
  for (const rm of Array.isArray(remote.caisseMovements) ? remote.caisseMovements : []) {
    if (rm && rm.id && !caisseMap.has(String(rm.id))) {
      caisseMap.set(String(rm.id), rm);
      changedCaisse += 1;
    }
  }
  const mergedCaisse = Array.from(caisseMap.values()).sort((a, b) => parseTs(b.date) - parseTs(a.date));

  const dailyCountMap = new Map();
  for (const dc of Array.isArray(localState.dailyCaisseCounts) ? localState.dailyCaisseCounts : []) {
    if (dc && dc.id) dailyCountMap.set(String(dc.id), dc);
  }
  for (const rdc of Array.isArray(remote.dailyCaisseCounts) ? remote.dailyCaisseCounts : []) {
    if (rdc && rdc.id && !dailyCountMap.has(String(rdc.id))) {
      dailyCountMap.set(String(rdc.id), rdc);
      changedCaisse += 1;
    }
  }
  const mergedDailyCounts = Array.from(dailyCountMap.values()).sort((a, b) => parseTs(b.date) - parseTs(a.date));

  // 6. StoreInfo (optional remote update)
  let mergedStoreInfo = null;
  if (remote.storeInfo && typeof remote.storeInfo === "object" && remote.storeInfo.nom) {
    const cur = localState.storeInfo || {};
    const next = {
      ...cur,
      nom: remote.storeInfo.nom || cur.nom,
      nomArabe: remote.storeInfo.nomArabe ?? cur.nomArabe,
      slogan: remote.storeInfo.slogan ?? cur.slogan,
      adresse: remote.storeInfo.adresse ?? cur.adresse,
      tel: remote.storeInfo.tel ?? cur.tel,
      tel2: remote.storeInfo.tel2 ?? cur.tel2,
    };
    if (
      next.nom !== cur.nom ||
      next.adresse !== cur.adresse ||
      next.tel !== cur.tel ||
      next.tel2 !== cur.tel2
    ) {
      mergedStoreInfo = next;
    }
  }

  // 7. Informational Zero-Stock Product IDs (union of valid IDs)
  const localZeroIds = Array.isArray(localState.zeroStockProductIds)
    ? localState.zeroStockProductIds.map((x) => String(x || "").trim()).filter(Boolean)
    : [];
  const mergedZeroSet = new Set(localZeroIds.filter((id) => byId.has(id)));
  let changedZeroStock = false;
  if (Array.isArray(remote.zeroStockProductIds)) {
    for (const rawId of remote.zeroStockProductIds) {
      const id = String(rawId || "").trim();
      if (id && byId.has(id) && !mergedZeroSet.has(id)) {
        mergedZeroSet.add(id);
        changedZeroStock = true;
      }
    }
  }
  const mergedZeroStockIds = Array.from(mergedZeroSet);

  return {
    products: Array.from(byId.values()),
    customers: Array.from(custMap.values()),
    suppliers: Array.from(supMap.values()),
    supplierMovements: mergedSupMovs,
    invoices: mergedInvoices,
    caisseMovements: mergedCaisse,
    dailyCaisseCounts: mergedDailyCounts,
    storeInfo: mergedStoreInfo,
    zeroStockProductIds: mergedZeroStockIds,
    changedProducts,
    changedCustomers,
    changedSuppliers,
    changedInvoices,
    changedCaisse,
    hasChanges:
      changedProducts > 0 ||
      changedCustomers > 0 ||
      changedSuppliers > 0 ||
      changedInvoices > 0 ||
      changedCaisse > 0 ||
      changedZeroStock ||
      Boolean(mergedStoreInfo),
  };
}

export class LanSyncClient {
  constructor({ onStatusChange, onRemoteData, getLocalPayload }) {
    this.onStatusChange = onStatusChange || (() => {});
    this.onRemoteData = onRemoteData || (() => {});
    this.getLocalPayload = getLocalPayload || (() => ({}));

    const saved = loadLanSyncConfig();
    this.phoneUrl = saved.phoneUrl;
    this.pairingCode = saved.pairingCode;
    this.autoSync = saved.autoSync;

    this.status = "disconnected"; // "disconnected" | "connecting" | "connected" | "error"
    this.errorMessage = "";
    this.deviceName = "";
    this.lastSyncAt = null;
    this.lastRemoteRev = -1;
    this.pollTimer = null;
    this.pushTimer = null;
    this.inFlight = false;
    this.pendingPushAfterFlight = false;

    const dirty = this.loadDirtyQueue();
    this.dirtyProductIds = new Set(dirty.dirtyProductIds);
    this.dirtyCustomerIds = new Set(dirty.dirtyCustomerIds);
    this.dirtySupplierIds = new Set(dirty.dirtySupplierIds);
    this.deletedProductIds = { ...dirty.deletedProductIds };
    this.deletedCustomerIds = { ...dirty.deletedCustomerIds };
    this.deletedSupplierIds = { ...dirty.deletedSupplierIds };
    this.pendingStockAdjustments = [...dirty.pendingStockAdjustments];
    this.storeInfoDirty = Boolean(dirty.storeInfoDirty);
  }

  loadDirtyQueue() {
    const empty = {
      dirtyProductIds: [],
      dirtyCustomerIds: [],
      dirtySupplierIds: [],
      deletedProductIds: {},
      deletedCustomerIds: {},
      deletedSupplierIds: {},
      pendingStockAdjustments: [],
      storeInfoDirty: false,
    };
    try {
      const raw = localStorage.getItem(DIRTY_STORAGE_KEY);
      if (!raw) return empty;
      const parsed = JSON.parse(raw);
      return {
        dirtyProductIds: Array.isArray(parsed.dirtyProductIds) ? parsed.dirtyProductIds : [],
        dirtyCustomerIds: Array.isArray(parsed.dirtyCustomerIds) ? parsed.dirtyCustomerIds : [],
        dirtySupplierIds: Array.isArray(parsed.dirtySupplierIds) ? parsed.dirtySupplierIds : [],
        deletedProductIds:
          parsed.deletedProductIds && typeof parsed.deletedProductIds === "object" ? parsed.deletedProductIds : {},
        deletedCustomerIds:
          parsed.deletedCustomerIds && typeof parsed.deletedCustomerIds === "object" ? parsed.deletedCustomerIds : {},
        deletedSupplierIds:
          parsed.deletedSupplierIds && typeof parsed.deletedSupplierIds === "object" ? parsed.deletedSupplierIds : {},
        pendingStockAdjustments: Array.isArray(parsed.pendingStockAdjustments) ? parsed.pendingStockAdjustments : [],
        storeInfoDirty: Boolean(parsed.storeInfoDirty),
      };
    } catch {
      return empty;
    }
  }

  saveDirtyQueue() {
    try {
      localStorage.setItem(
        DIRTY_STORAGE_KEY,
        JSON.stringify({
          dirtyProductIds: Array.from(this.dirtyProductIds),
          dirtyCustomerIds: Array.from(this.dirtyCustomerIds),
          dirtySupplierIds: Array.from(this.dirtySupplierIds),
          deletedProductIds: this.deletedProductIds,
          deletedCustomerIds: this.deletedCustomerIds,
          deletedSupplierIds: this.deletedSupplierIds,
          pendingStockAdjustments: this.pendingStockAdjustments.slice(-400),
          storeInfoDirty: this.storeInfoDirty,
        })
      );
    } catch {
      // ignore storage quota errors
    }
  }

  clearAllQueues() {
    this.dirtyProductIds.clear();
    this.dirtyCustomerIds.clear();
    this.dirtySupplierIds.clear();
    this.deletedProductIds = {};
    this.deletedCustomerIds = {};
    this.deletedSupplierIds = {};
    this.pendingStockAdjustments = [];
    this.storeInfoDirty = false;
    this.saveDirtyQueue();
  }

  markProductDirty(id) {
    if (!id) return;
    const key = String(id);
    this.dirtyProductIds.add(key);
    delete this.deletedProductIds[key];
    this.saveDirtyQueue();
  }

  markProductsDirty(ids) {
    if (!Array.isArray(ids) || ids.length === 0) return;
    for (const id of ids) {
      if (!id) continue;
      const key = String(id);
      this.dirtyProductIds.add(key);
      delete this.deletedProductIds[key];
    }
    this.saveDirtyQueue();
  }

  markProductDeleted(id) {
    if (!id) return;
    const key = String(id);
    this.dirtyProductIds.delete(key);
    this.deletedProductIds[key] = new Date().toISOString();
    this.saveDirtyQueue();
  }

  /**
   * Records an idempotent manual stock adjustment (Inventaire, Palette, direct qty edit, or invoice deletion restore).
   * NEVER call this during commitSale — Phone deducts PC sales ONCE via invoice ID to guarantee ZERO double deduction!
   */
  recordStockAdjustment(productId, mode = "set", value = 0) {
    if (!productId) return;
    const pid = String(productId);
    const cleanMode = mode === "delta" ? "delta" : "set";
    const cleanVal = Math.trunc(Number(value) || 0);
    const eventId = `ev_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
    this.pendingStockAdjustments.push({
      eventId,
      productId: pid,
      mode: cleanMode,
      value: cleanVal,
      ts: new Date().toISOString(),
    });
    this.saveDirtyQueue();
  }

  markCustomerDirty(id) {
    if (!id) return;
    const key = String(id);
    this.dirtyCustomerIds.add(key);
    delete this.deletedCustomerIds[key];
    this.saveDirtyQueue();
  }

  markCustomerDeleted(id) {
    if (!id) return;
    const key = String(id);
    this.dirtyCustomerIds.delete(key);
    this.deletedCustomerIds[key] = new Date().toISOString();
    this.saveDirtyQueue();
  }

  markSupplierDirty(id) {
    if (!id) return;
    const key = String(id);
    this.dirtySupplierIds.add(key);
    delete this.deletedSupplierIds[key];
    this.saveDirtyQueue();
  }

  markSupplierDeleted(id) {
    if (!id) return;
    const key = String(id);
    this.dirtySupplierIds.delete(key);
    this.deletedSupplierIds[key] = new Date().toISOString();
    this.saveDirtyQueue();
  }

  markStoreInfoDirty() {
    this.storeInfoDirty = true;
    this.saveDirtyQueue();
  }

  getDirtySnapshot() {
    return {
      dirtyProductIds: Array.from(this.dirtyProductIds),
      dirtyCustomerIds: Array.from(this.dirtyCustomerIds),
      dirtySupplierIds: Array.from(this.dirtySupplierIds),
      deletedProductIds: { ...this.deletedProductIds },
      deletedCustomerIds: { ...this.deletedCustomerIds },
      deletedSupplierIds: { ...this.deletedSupplierIds },
      pendingStockProductIds: this.pendingStockAdjustments.map((a) => a.productId),
    };
  }

  getStatusSnapshot() {
    return {
      phoneUrl: this.phoneUrl,
      pairingCode: this.pairingCode,
      autoSync: this.autoSync,
      status: this.status,
      errorMessage: this.errorMessage,
      lastError: this.errorMessage,
      deviceName: this.deviceName,
      lastSyncAt: this.lastSyncAt,
      lastRemoteRev: this.lastRemoteRev,
      pendingDirtyCount:
        this.dirtyProductIds.size +
        this.dirtyCustomerIds.size +
        this.dirtySupplierIds.size +
        this.pendingStockAdjustments.length +
        Object.keys(this.deletedProductIds).length +
        Object.keys(this.deletedCustomerIds).length +
        Object.keys(this.deletedSupplierIds).length,
    };
  }

  setStatus(status, errorMessage = "") {
    this.status = status;
    this.errorMessage = errorMessage;
    this.onStatusChange(this.getStatusSnapshot());
  }

  configure(phoneUrl, pairingCode, autoSync = true) {
    this.phoneUrl = normalizePhoneBaseUrl(phoneUrl);
    this.pairingCode = String(pairingCode || "").replace(/\D/g, "").slice(0, 6);
    this.autoSync = Boolean(autoSync);
    saveLanSyncConfig({
      phoneUrl: this.phoneUrl,
      pairingCode: this.pairingCode,
      autoSync: this.autoSync,
    });
    this.onStatusChange(this.getStatusSnapshot());
  }

  buildHeaders() {
    const h = { "Content-Type": "application/json" };
    if (this.pairingCode) h["X-Casaceram-Code"] = this.pairingCode;
    return h;
  }

  async fetchWithTimeout(url, options = {}, timeoutMs = 4000) {
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), timeoutMs);
    try {
      return await fetch(url, { ...options, signal: ctrl.signal });
    } finally {
      clearTimeout(timer);
    }
  }

  async ping(baseUrl = this.phoneUrl, code = this.pairingCode, timeoutMs = 2500) {
    const cleanUrl = normalizePhoneBaseUrl(baseUrl);
    if (!cleanUrl) return { ok: false, error: "Adresse IP du téléphone vide ou invalide." };
    try {
      const headers = {};
      if (code) headers["X-Casaceram-Code"] = String(code);
      const res = await this.fetchWithTimeout(`${cleanUrl}/api/ping`, { method: "GET", headers }, timeoutMs);
      if (res.status === 401 || res.status === 403) {
        return { ok: false, authError: true, error: "Code d'appairage (4 chiffres) incorrect." };
      }
      if (!res.ok) {
        return { ok: false, error: `Réponse téléphone HTTP ${res.status}` };
      }
      const data = await res.json();
      if (!data || data.app !== "casaceram-pos") {
        return { ok: false, error: "Cet appareil n'est pas Casaceram Android." };
      }
      return { ok: true, url: cleanUrl, data };
    } catch (err) {
      return {
        ok: false,
        error: err?.name === "AbortError" ? "Délai dépassé (vérifiez le Hotspot)" : "Téléphone injoignable",
      };
    }
  }

  async autoDetectPhone(pairingCode = this.pairingCode, extraIps = []) {
    const candidates = new Set();
    if (this.phoneUrl) candidates.add(this.phoneUrl);
    for (const ip of extraIps || []) {
      const u = normalizePhoneBaseUrl(ip);
      if (u) candidates.add(u);
    }
    for (const ip of [
      "192.168.43.1",
      "192.168.137.1",
      "192.168.42.129",
      "192.168.49.1",
      "192.168.1.1",
      "192.168.0.1",
      "172.20.10.1",
    ]) {
      candidates.add(`http://${ip}:8787`);
    }

    const checks = Array.from(candidates).map((url) =>
      this.ping(url, pairingCode, 1600).then((r) => ({ ...r, url }))
    );
    const results = await Promise.all(checks);
    const hit = results.find((r) => r.ok);
    if (hit) return hit;
    const authHit = results.find((r) => r.authError);
    if (authHit) return authHit;
    return {
      ok: false,
      error: "Aucun téléphone Casaceram détecté automatiquement. Entrez l'IP affichée sur le téléphone.",
    };
  }

  async connectAndSync(phoneUrl = this.phoneUrl, pairingCode = this.pairingCode) {
    this.configure(phoneUrl, pairingCode, true);
    if (!this.phoneUrl) {
      this.setStatus("error", "Entrez l'adresse IP affichée sur votre téléphone.");
      return { ok: false, error: this.errorMessage };
    }
    this.setStatus("connecting", "");
    const p = await this.ping(this.phoneUrl, this.pairingCode, 3500);
    if (!p.ok) {
      this.setStatus("error", p.error);
      return p;
    }
    this.deviceName = p.data.device || "Téléphone Android";
    const syncRes = await this.syncNow({ forceFull: true });
    if (syncRes.ok) {
      this.startPolling();
    }
    return syncRes;
  }

  async pushNow() {
    return this.syncNow({ forceFull: true });
  }

  async syncNow({ forceFull = false } = {}) {
    if (!this.phoneUrl) return { ok: false, error: "Adresse IP non configurée." };
    if (this.inFlight) {
      this.pendingPushAfterFlight = true;
      return { ok: false, skipped: true };
    }
    this.inFlight = true;
    const sentDirtyProds = Array.from(this.dirtyProductIds);
    const sentDirtyCusts = Array.from(this.dirtyCustomerIds);
    const sentDirtySups = Array.from(this.dirtySupplierIds);
    const sentDeletedProds = { ...this.deletedProductIds };
    const sentDeletedCusts = { ...this.deletedCustomerIds };
    const sentDeletedSups = { ...this.deletedSupplierIds };
    const sentStockAdjs = [...this.pendingStockAdjustments];
    const sentStoreInfoDirty = this.storeInfoDirty;
    try {
      const payload = this.getLocalPayload();
      const res = await this.fetchWithTimeout(
        `${this.phoneUrl}/api/sync`,
        {
          method: "POST",
          headers: this.buildHeaders(),
          body: JSON.stringify({
            client: "casaceram-pc",
            sentAt: new Date().toISOString(),
            clientNowMs: Date.now(),
            forceFull,
            dirtyProductIds: sentDirtyProds,
            dirtyCustomerIds: sentDirtyCusts,
            dirtySupplierIds: sentDirtySups,
            deletedProductIds: sentDeletedProds,
            deletedCustomerIds: sentDeletedCusts,
            deletedSupplierIds: sentDeletedSups,
            stockAdjustments: sentStockAdjs,
            storeInfoDirty: sentStoreInfoDirty,
            ...payload,
          }),
        },
        10000
      );
      if (res.status === 401 || res.status === 403) {
        this.stopPolling();
        this.setStatus("error", "Code d'appairage (4 chiffres) refusé par le téléphone.");
        return { ok: false, error: this.errorMessage };
      }
      if (!res.ok) {
        this.setStatus("error", `Erreur synchro HTTP ${res.status}`);
        return { ok: false, error: this.errorMessage };
      }
      const remoteData = await res.json();
      // Remove only the exact dirty items & stock events we just pushed successfully
      for (const id of sentDirtyProds) this.dirtyProductIds.delete(id);
      for (const id of sentDirtyCusts) this.dirtyCustomerIds.delete(id);
      for (const id of sentDirtySups) this.dirtySupplierIds.delete(id);
      for (const id of Object.keys(sentDeletedProds)) delete this.deletedProductIds[id];
      for (const id of Object.keys(sentDeletedCusts)) delete this.deletedCustomerIds[id];
      for (const id of Object.keys(sentDeletedSups)) delete this.deletedSupplierIds[id];
      if (sentStockAdjs.length > 0) {
        const sentEvIds = new Set(sentStockAdjs.map((a) => a.eventId));
        this.pendingStockAdjustments = this.pendingStockAdjustments.filter((a) => !sentEvIds.has(a.eventId));
      }
      if (sentStoreInfoDirty) this.storeInfoDirty = false;
      this.saveDirtyQueue();

      this.lastRemoteRev = Number(remoteData.rev ?? this.lastRemoteRev);
      this.deviceName = remoteData.device || this.deviceName || "Téléphone Android";
      this.lastSyncAt = new Date().toISOString();
      this.setStatus("connected", "");
      this.onRemoteData(remoteData, this.getDirtySnapshot());
      return { ok: true, remoteData };
    } catch (err) {
      this.setStatus(
        "error",
        err?.name === "AbortError" ? "Connexion lente ou interrompue" : "Téléphone hors ligne (vérifiez le Hotspot)"
      );
      return { ok: false, error: this.errorMessage };
    } finally {
      this.inFlight = false;
      if (this.pendingPushAfterFlight) {
        this.pendingPushAfterFlight = false;
        this.schedulePush();
      }
    }
  }

  schedulePush() {
    if (this.status !== "connected" && !this.autoSync) return;
    if (!this.phoneUrl || !this.pairingCode) return;
    clearTimeout(this.pushTimer);
    this.pushTimer = setTimeout(() => {
      this.syncNow({ forceFull: false });
    }, 350);
  }

  startPolling() {
    this.stopPolling();
    if (!this.phoneUrl) return;
    this.pollTimer = setInterval(async () => {
      if (this.inFlight || !this.phoneUrl) return;
      const p = await this.ping(this.phoneUrl, this.pairingCode, 2200);
      if (!p.ok) {
        if (this.status === "connected") {
          this.setStatus("error", p.error || "Connexion perdue");
        }
        return;
      }
      const remoteRev = Number(p.data.rev ?? 0);
      this.deviceName = p.data.device || this.deviceName;
      const hasLocalPending =
        this.dirtyProductIds.size > 0 ||
        this.dirtyCustomerIds.size > 0 ||
        this.dirtySupplierIds.size > 0 ||
        this.pendingStockAdjustments.length > 0 ||
        Object.keys(this.deletedProductIds).length > 0 ||
        Object.keys(this.deletedCustomerIds).length > 0 ||
        Object.keys(this.deletedSupplierIds).length > 0 ||
        this.storeInfoDirty;
      if (this.status !== "connected" || remoteRev !== this.lastRemoteRev || hasLocalPending) {
        await this.syncNow({ forceFull: false });
      }
    }, 2000);
  }

  stopPolling() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
    clearTimeout(this.pushTimer);
  }

  async fetchPhoneArchives() {
    if (!this.phoneUrl) return { ok: false, files: [], error: "Téléphone non connecté en LAN." };
    try {
      const headers = {};
      if (this.pairingCode) headers["X-Casaceram-Code"] = String(this.pairingCode);
      const res = await this.fetchWithTimeout(`${this.phoneUrl}/api/archives`, { method: "GET", headers }, 5000);
      if (!res.ok) return { ok: false, files: [], error: `HTTP ${res.status}` };
      const data = await res.json();
      const files = Array.isArray(data.archives)
        ? data.archives
        : Array.isArray(data.files)
        ? data.files
        : [];
      return { ok: true, files };
    } catch (err) {
      return { ok: false, files: [], error: err?.message || "Impossible de lire les archives du téléphone." };
    }
  }

  getPhoneArchivePdfUrl(relativePath) {
    if (!this.phoneUrl || !relativePath) return "";
    const codeParam = this.pairingCode ? `&code=${encodeURIComponent(this.pairingCode)}` : "";
    return `${this.phoneUrl}/api/archives/pdf?path=${encodeURIComponent(relativePath)}${codeParam}`;
  }

  disconnect() {
    this.stopPolling();
    this.configure(this.phoneUrl, this.pairingCode, false);
    this.setStatus("disconnected", "");
  }
}
