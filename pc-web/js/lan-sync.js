// Casaceram POS — Local Network / Phone Hotspot Bidirectional Live Sync Client
// Connects directly to the Casaceram Android App's embedded HTTP LAN Server (default port 8787)
// over Phone Wi-Fi Hotspot or local Wi-Fi — zero cloud/internet required!

const STORAGE_KEY = "casaceram_lan_sync_cfg_v1";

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

/**
 * Deterministic bidirectional merge between PC state and Phone snapshot.
 * - Stock quantities: whichever side updated the product stock most recently wins
 *   (and when Phone explicitly has a newer stock/revision, Phone updates PC immediately).
 * - Products, Customers, Invoices, Suppliers, CaisseMovements: merged by `id` with latest timestamp winning.
 */
export function mergeLanSyncState(localState, remotePayload, { preferRemoteStock = false } = {}) {
  const remote = remotePayload && typeof remotePayload === "object" ? remotePayload : {};
  let changedProducts = 0;
  let changedCustomers = 0;
  let changedInvoices = 0;

  // 1. Merge Products by id (fallback: normalized name match for seed parity)
  const localProducts = Array.isArray(localState.products) ? localState.products : [];
  const remoteProducts = Array.isArray(remote.products) ? remote.products : [];
  const byId = new Map();
  for (const lp of localProducts) {
    if (lp && lp.id) byId.set(String(lp.id), { ...lp });
  }
  for (const rp of remoteProducts) {
    if (!rp || !rp.id) continue;
    const id = String(rp.id);
    const existing = byId.get(id);
    if (!existing) {
      byId.set(id, { ...rp });
      changedProducts += 1;
      continue;
    }
    const localTs = Math.max(parseTs(existing.stockUpdatedAt), parseTs(existing.updatedAt));
    const remoteTs = Math.max(parseTs(rp.stockUpdatedAt), parseTs(rp.updatedAt));
    const remoteStock = Math.max(0, Math.trunc(Number(rp.stock) || 0));
    const localStock = Math.max(0, Math.trunc(Number(existing.stock) || 0));

    if (remoteTs > localTs || (preferRemoteStock && remoteTs === localTs && remoteStock !== localStock)) {
      const merged = {
        ...existing,
        ...rp,
        // Preserve local uploaded photo if phone didn't send one
        image: rp.image || existing.image || "",
        // Preserve finitions array if present
        finitions: Array.isArray(rp.finitions) && rp.finitions.length > 0 ? rp.finitions : existing.finitions,
        stock: remoteStock,
        updatedAt: rp.updatedAt || existing.updatedAt,
        stockUpdatedAt: rp.stockUpdatedAt || rp.updatedAt || existing.stockUpdatedAt,
      };
      if (
        merged.stock !== existing.stock ||
        merged.prix !== existing.prix ||
        merged.m2Carton !== existing.m2Carton ||
        merged.name !== existing.name
      ) {
        changedProducts += 1;
      }
      byId.set(id, merged);
    }
  }

  // 2. Merge Customers by id
  const custMap = new Map();
  for (const c of Array.isArray(localState.customers) ? localState.customers : []) {
    if (c && c.id) custMap.set(String(c.id), { ...c });
  }
  for (const rc of Array.isArray(remote.customers) ? remote.customers : []) {
    if (!rc || !rc.id) continue;
    const id = String(rc.id);
    const existing = custMap.get(id);
    if (!existing || parseTs(rc.updatedAt) > parseTs(existing.updatedAt)) {
      custMap.set(id, { ...(existing || {}), ...rc });
      changedCustomers += 1;
    }
  }

  // 3. Merge Invoices by id (newest date/updatedAt)
  const invMap = new Map();
  for (const inv of Array.isArray(localState.invoices) ? localState.invoices : []) {
    if (inv && inv.id) invMap.set(String(inv.id), inv);
  }
  for (const rInv of Array.isArray(remote.invoices) ? remote.invoices : []) {
    if (!rInv || !rInv.id) continue;
    const id = String(rInv.id);
    const existing = invMap.get(id);
    if (!existing || parseTs(rInv.updatedAt || rInv.date) > parseTs(existing.updatedAt || existing.date)) {
      invMap.set(id, rInv);
      changedInvoices += 1;
    }
  }
  const mergedInvoices = Array.from(invMap.values()).sort(
    (a, b) => parseTs(b.date) - parseTs(a.date)
  );

  // 4. Merge Caisse Movements by id
  const caisseMap = new Map();
  for (const m of Array.isArray(localState.caisseMovements) ? localState.caisseMovements : []) {
    if (m && m.id) caisseMap.set(String(m.id), m);
  }
  for (const rm of Array.isArray(remote.caisseMovements) ? remote.caisseMovements : []) {
    if (rm && rm.id && !caisseMap.has(String(rm.id))) {
      caisseMap.set(String(rm.id), rm);
    }
  }
  const mergedCaisse = Array.from(caisseMap.values()).sort(
    (a, b) => parseTs(b.date) - parseTs(a.date)
  );

  return {
    products: Array.from(byId.values()),
    customers: Array.from(custMap.values()),
    invoices: mergedInvoices,
    caisseMovements: mergedCaisse,
    changedProducts,
    changedCustomers,
    changedInvoices,
    hasChanges: changedProducts > 0 || changedCustomers > 0 || changedInvoices > 0,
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
  }

  getStatusSnapshot() {
    return {
      phoneUrl: this.phoneUrl,
      pairingCode: this.pairingCode,
      autoSync: this.autoSync,
      status: this.status,
      errorMessage: this.errorMessage,
      deviceName: this.deviceName,
      lastSyncAt: this.lastSyncAt,
      lastRemoteRev: this.lastRemoteRev,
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

  async fetchWithTimeout(url, options = {}, timeoutMs = 3500) {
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
      return { ok: false, error: err?.name === "AbortError" ? "Délai dépassé (vérifiez le Hotspot)" : "Téléphone injoignable" };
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
    return { ok: false, error: "Aucun téléphone Casaceram détecté automatiquement. Entrez l'IP affichée sur le téléphone." };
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

  async syncNow({ forceFull = false } = {}) {
    if (!this.phoneUrl || this.inFlight) return { ok: false, skipped: true };
    this.inFlight = true;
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
            forceFull,
            ...payload,
          }),
        },
        7000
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
      this.lastRemoteRev = Number(remoteData.rev ?? this.lastRemoteRev);
      this.deviceName = remoteData.device || this.deviceName || "Téléphone Android";
      this.lastSyncAt = new Date().toISOString();
      this.setStatus("connected", "");
      this.onRemoteData(remoteData);
      return { ok: true, remoteData };
    } catch (err) {
      this.setStatus("error", err?.name === "AbortError" ? "Connexion lente ou interrompue" : "Téléphone hors ligne (vérifiez le Hotspot)");
      return { ok: false, error: this.errorMessage };
    } finally {
      this.inFlight = false;
    }
  }

  schedulePush() {
    if (this.status !== "connected" && !this.autoSync) return;
    if (!this.phoneUrl || !this.pairingCode) return;
    clearTimeout(this.pushTimer);
    this.pushTimer = setTimeout(() => {
      this.syncNow({ forceFull: false });
    }, 400);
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
      if (this.status !== "connected" || remoteRev !== this.lastRemoteRev) {
        await this.syncNow({ forceFull: false });
      }
    }, 2500);
  }

  stopPolling() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
    }
    clearTimeout(this.pushTimer);
  }

  disconnect() {
    this.stopPolling();
    this.configure(this.phoneUrl, this.pairingCode, false);
    this.setStatus("disconnected", "");
  }
}
