// Casaceram POS — Local Network / Phone Hotspot Bidirectional Live Sync Client
// Connects directly to the Casaceram Android App's embedded HTTP LAN Server (default port 8787)
// over Phone Wi-Fi Hotspot or local Wi-Fi — zero cloud/internet required!

const STORAGE_KEY = "casaceram_lan_sync_cfg_v1";
const DIRTY_STORAGE_KEY = "casaceram_lan_sync_dirty_v1";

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

export function normalizeProductMatchKey(name, dimension) {
  return `${String(name || "")}|${String(dimension || "")}`
    .toLowerCase()
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/[×/]/g, "x")
    .replace(/\s+/g, " ")
    .trim();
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
 * Deterministic, clock-skew-immune bidirectional merge between PC state and Phone snapshot.
 * Synchronizes ALL product fields (prix, prixPiece, prixAchat, stock, m2Carton, pcs, name,
 * usine, dimension, finition, color, pricingUnit, categorie, image, deletions),
 * customers (including debt/name/tel updates), invoices, and caisseMovements.
 */
export function mergeLanSyncState(
  localState,
  remotePayload,
  {
    preferRemoteStock = false,
    localDirtyProductIds = [],
    localDirtyCustomerIds = [],
    localDeletedProductIds = {},
    nowMs = Date.now(),
  } = {}
) {
  const remote = remotePayload && typeof remotePayload === "object" ? remotePayload : {};
  const dirtyProdSet = new Set(Array.isArray(localDirtyProductIds) ? localDirtyProductIds.map(String) : []);
  const dirtyCustSet = new Set(Array.isArray(localDirtyCustomerIds) ? localDirtyCustomerIds.map(String) : []);
  const localDeleted = localDeletedProductIds && typeof localDeletedProductIds === "object" ? localDeletedProductIds : {};

  // Clock skew compensation: translate Phone timestamps into PC clock domain
  const remoteServerNowMs = Number(remote.serverNowMs || 0);
  const clockOffsetMs = remoteServerNowMs > 0 ? nowMs - remoteServerNowMs : 0;

  let changedProducts = 0;
  let changedCustomers = 0;
  let changedInvoices = 0;
  let changedCaisse = 0;

  // 1. Index local products by id AND normalized (name|dimension)
  const localProducts = Array.isArray(localState.products) ? localState.products : [];
  const remoteProducts = Array.isArray(remote.products) ? remote.products : [];
  const byId = new Map();
  const keyToId = new Map();
  for (const lp of localProducts) {
    if (!lp || !lp.id) continue;
    const id = String(lp.id);
    byId.set(id, { ...lp });
    const k = normalizeProductMatchKey(lp.name, lp.dimension);
    if (k && !keyToId.has(k)) keyToId.set(k, id);
  }

  // 1a. Apply remote deletions (unless PC edited the product more recently)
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
        keyToId.delete(normalizeProductMatchKey(existing.name, existing.dimension));
        changedProducts += 1;
      }
    }
  }

  // 1b. Merge remote products (ALL fields: price, piece price, stock, colisage, name, factory, finish, etc.)
  for (const rp of remoteProducts) {
    if (!rp || !rp.id) continue;
    const incomingId = String(rp.id);
    const matchKey = normalizeProductMatchKey(rp.name, rp.dimension);
    const targetId = byId.has(incomingId) ? incomingId : (keyToId.get(matchKey) || incomingId);
    const existing = byId.get(targetId);

    // Skip products deleted locally on PC that haven't been synced yet
    if (localDeleted[incomingId] || localDeleted[targetId]) continue;

    const rawRemoteTs = Math.max(parseTs(rp.stockUpdatedAt), parseTs(rp.updatedAt));
    const adjRemoteTs = rawRemoteTs > 0 ? rawRemoteTs + clockOffsetMs : 0;
    const normalizedStamp = adjRemoteTs > 0 ? new Date(Math.min(adjRemoteTs, nowMs)).toISOString() : undefined;

    if (!existing) {
      const added = {
        ...rp,
        id: incomingId,
        m2Carton: Number(rp.m2Carton ?? rp.m2_carton ?? 1) || 1,
        stock: Math.max(0, Math.trunc(Number(rp.stock) || 0)),
        updatedAt: normalizedStamp || rp.updatedAt || null,
        stockUpdatedAt: normalizedStamp || rp.stockUpdatedAt || rp.updatedAt || null,
      };
      byId.set(incomingId, added);
      if (matchKey) keyToId.set(matchKey, incomingId);
      changedProducts += 1;
      continue;
    }

    // Never clobber an unpushed local PC edit
    if (dirtyProdSet.has(existing.id) || dirtyProdSet.has(incomingId)) continue;

    const localTs = Math.max(parseTs(existing.stockUpdatedAt), parseTs(existing.updatedAt));
    const remoteStock = Math.max(0, Math.trunc(Number(rp.stock) || 0));
    const remoteM2 = Number(rp.m2Carton ?? rp.m2_carton ?? existing.m2Carton ?? 1) || existing.m2Carton || 1;

    const hasRemoteDiff = productFieldsChanged(existing, { ...rp, stock: remoteStock, m2Carton: remoteM2 });
    const remoteIsNewer =
      (adjRemoteTs > 0 && (localTs === 0 || adjRemoteTs > localTs)) ||
      (preferRemoteStock && hasRemoteDiff && adjRemoteTs >= localTs && adjRemoteTs > 0);

    if (remoteIsNewer) {
      const nextFinition = rp.finition !== undefined && rp.finition !== null ? String(rp.finition) : existing.finition;
      const nextFinitions =
        Array.isArray(rp.finitions) && rp.finitions.length > 0
          ? rp.finitions
          : nextFinition
          ? String(nextFinition)
              .split(/[,/+]+/)
              .map((s) => s.trim())
              .filter(Boolean)
          : existing.finitions;

      const merged = {
        ...existing,
        ...rp,
        id: existing.id, // keep canonical local ID if matched by name+dim
        m2Carton: remoteM2,
        m2_carton: remoteM2,
        image: rp.image || existing.image || "",
        finition: nextFinition,
        finitions: nextFinitions,
        stock: remoteStock,
        prix: rp.prix !== undefined && rp.prix !== null ? Math.max(0, Number(rp.prix) || 0) : existing.prix,
        prixPiece:
          rp.prixPiece !== undefined && rp.prixPiece !== null ? Math.max(0, Number(rp.prixPiece) || 0) : existing.prixPiece,
        prixAchat:
          rp.prixAchat !== undefined && rp.prixAchat !== null && Number(rp.prixAchat) > 0
            ? Number(rp.prixAchat)
            : existing.prixAchat,
        updatedAt: normalizedStamp || existing.updatedAt,
        stockUpdatedAt: normalizedStamp || existing.stockUpdatedAt,
      };
      if (productFieldsChanged(existing, merged)) {
        changedProducts += 1;
      }
      byId.set(existing.id, merged);
      const nextKey = normalizeProductMatchKey(merged.name, merged.dimension);
      if (nextKey) keyToId.set(nextKey, existing.id);
    }
  }

  // 2. Merge Customers by id (preserve local isFavorite flag, sync debt/name/tel/adresse/totalAchats)
  const custMap = new Map();
  for (const c of Array.isArray(localState.customers) ? localState.customers : []) {
    if (c && c.id) custMap.set(String(c.id), { ...c });
  }
  for (const rc of Array.isArray(remote.customers) ? remote.customers : []) {
    if (!rc || !rc.id) continue;
    const id = String(rc.id);
    if (dirtyCustSet.has(id)) continue;
    const existing = custMap.get(id);
    const rawRcTs = parseTs(rc.updatedAt);
    const adjRcTs = rawRcTs > 0 ? rawRcTs + clockOffsetMs : 0;
    const localCustTs = existing ? parseTs(existing.updatedAt) : 0;

    if (!existing) {
      custMap.set(id, {
        ...rc,
        updatedAt: adjRcTs > 0 ? new Date(Math.min(adjRcTs, nowMs)).toISOString() : rc.updatedAt || null,
      });
      changedCustomers += 1;
    } else if (adjRcTs > 0 && (localCustTs === 0 || adjRcTs > localCustTs)) {
      const mergedCust = {
        ...existing,
        ...rc,
        isFavorite: existing.isFavorite ?? rc.isFavorite ?? false,
        updatedAt: new Date(Math.min(adjRcTs, nowMs)).toISOString(),
      };
      if (
        mergedCust.nom !== existing.nom ||
        mergedCust.tel !== existing.tel ||
        mergedCust.adresse !== existing.adresse ||
        Number(mergedCust.dette || 0) !== Number(existing.dette || 0) ||
        Number(mergedCust.totalAchats || 0) !== Number(existing.totalAchats || 0)
      ) {
        changedCustomers += 1;
      }
      custMap.set(id, mergedCust);
    }
  }

  // 3. Merge Invoices by id (add new OR apply newer payment settlement)
  const invMap = new Map();
  for (const inv of Array.isArray(localState.invoices) ? localState.invoices : []) {
    if (inv && inv.id) invMap.set(String(inv.id), inv);
  }
  for (const rInv of Array.isArray(remote.invoices) ? remote.invoices : []) {
    if (!rInv || !rInv.id) continue;
    const id = String(rInv.id);
    const existing = invMap.get(id);
    if (!existing) {
      invMap.set(id, rInv);
      changedInvoices += 1;
    } else {
      const remotePaid = Number(rInv.montantPaye || 0);
      const localPaid = Number(existing.montantPaye || 0);
      if (
        remotePaid > localPaid + 0.01 ||
        parseTs(rInv.updatedAt) + clockOffsetMs > parseTs(existing.updatedAt || existing.date)
      ) {
        invMap.set(id, { ...existing, ...rInv });
        changedInvoices += 1;
      }
    }
  }
  const mergedInvoices = Array.from(invMap.values()).sort((a, b) => parseTs(b.date) - parseTs(a.date));

  // 4. Merge Caisse Movements by id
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

  // 5. Merge Suppliers by id
  let changedSuppliers = 0;
  const supMap = new Map();
  for (const s of Array.isArray(localState.suppliers) ? localState.suppliers : []) {
    if (s && s.id) supMap.set(String(s.id), { ...s });
  }
  for (const rs of Array.isArray(remote.suppliers) ? remote.suppliers : []) {
    if (!rs || !rs.id) continue;
    const id = String(rs.id);
    const existing = supMap.get(id);
    if (!existing) {
      supMap.set(id, { ...rs });
      changedSuppliers += 1;
    } else if (
      rs.nom !== existing.nom ||
      rs.tel !== existing.tel ||
      Number(rs.soldeDette || 0) !== Number(existing.soldeDette || 0)
    ) {
      supMap.set(id, { ...existing, ...rs });
      changedSuppliers += 1;
    }
  }

  return {
    products: Array.from(byId.values()),
    customers: Array.from(custMap.values()),
    suppliers: Array.from(supMap.values()),
    invoices: mergedInvoices,
    caisseMovements: mergedCaisse,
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
      changedCaisse > 0,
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
    this.deletedProductIds = { ...dirty.deletedProductIds };
  }

  loadDirtyQueue() {
    try {
      const raw = localStorage.getItem(DIRTY_STORAGE_KEY);
      if (!raw) return { dirtyProductIds: [], dirtyCustomerIds: [], deletedProductIds: {} };
      const parsed = JSON.parse(raw);
      return {
        dirtyProductIds: Array.isArray(parsed.dirtyProductIds) ? parsed.dirtyProductIds : [],
        dirtyCustomerIds: Array.isArray(parsed.dirtyCustomerIds) ? parsed.dirtyCustomerIds : [],
        deletedProductIds:
          parsed.deletedProductIds && typeof parsed.deletedProductIds === "object" ? parsed.deletedProductIds : {},
      };
    } catch {
      return { dirtyProductIds: [], dirtyCustomerIds: [], deletedProductIds: {} };
    }
  }

  saveDirtyQueue() {
    try {
      localStorage.setItem(
        DIRTY_STORAGE_KEY,
        JSON.stringify({
          dirtyProductIds: Array.from(this.dirtyProductIds),
          dirtyCustomerIds: Array.from(this.dirtyCustomerIds),
          deletedProductIds: this.deletedProductIds,
        })
      );
    } catch {
      // ignore storage quota errors
    }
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

  markCustomerDirty(id) {
    if (!id) return;
    this.dirtyCustomerIds.add(String(id));
    this.saveDirtyQueue();
  }

  getDirtySnapshot() {
    return {
      dirtyProductIds: Array.from(this.dirtyProductIds),
      dirtyCustomerIds: Array.from(this.dirtyCustomerIds),
      deletedProductIds: { ...this.deletedProductIds },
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
        this.dirtyProductIds.size + this.dirtyCustomerIds.size + Object.keys(this.deletedProductIds).length,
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
    // Standard Android Hotspot / USB Tethering / iOS / Windows Hotspot gateway IPs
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
    const sentDeletedProds = { ...this.deletedProductIds };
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
            deletedProductIds: sentDeletedProds,
            ...payload,
          }),
        },
        9000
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
      // Remove only the exact dirty items we just pushed successfully
      for (const id of sentDirtyProds) this.dirtyProductIds.delete(id);
      for (const id of sentDirtyCusts) this.dirtyCustomerIds.delete(id);
      for (const id of Object.keys(sentDeletedProds)) delete this.deletedProductIds[id];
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
        Object.keys(this.deletedProductIds).length > 0;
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
      return { ok: true, files: Array.isArray(data.files) ? data.files : [] };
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
