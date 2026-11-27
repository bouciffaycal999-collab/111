// Casaceram POS
package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.PosJsonMapper
import com.example.data.model.AppSettings
import com.example.data.model.CaisseMovement
import com.example.data.model.Customer
import com.example.data.model.DailyCaisseCount
import com.example.data.model.HeldCart
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierMovement
import com.example.data.model.TileProduct
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FullBackupPayload(
    val exportedAt: String,
    val appVersion: Int = 1,
    val storeInfo: StoreInfo,
    val settings: AppSettings,
    val products: List<TileProduct>,
    val invoices: List<Invoice>,
    val customers: List<Customer>,
    val suppliers: List<Supplier>,
    val supplierMovements: List<SupplierMovement>,
    val caisseMovements: List<CaisseMovement>,
    val dailyCaisseCounts: List<DailyCaisseCount>,
    val heldCarts: List<HeldCart>
)

object FullBackupEngine {

    private const val BACKUP_FORMAT_TAG = "CERALUX_FULL_BACKUP_V1"

    fun serialize(payload: FullBackupPayload): String {
        val root = JSONObject()
        root.put("format", BACKUP_FORMAT_TAG)
        root.put("version", payload.appVersion)
        root.put("exportedAt", payload.exportedAt)
        root.put("storeInfo", JSONObject(PosJsonMapper.storeInfoToJson(payload.storeInfo)))
        root.put("settings", JSONObject(PosJsonMapper.settingsToJson(payload.settings)))

        root.put("products", JSONArray().apply {
            payload.products.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("usine", p.usine)
                    put("dimension", p.dimension)
                    put("m2Carton", p.m2Carton)
                    put("pcs", p.pcs)
                    put("prix", p.prix)
                    put("prixAchat", p.prixAchat)
                    put("stock", p.stock)
                    put("color", p.color)
                    put("colorName", p.colorName)
                    put("image", p.image)
                    put("finition", p.finition)
                    put("choix", p.choix)
                    put("categorie", p.categorie)
                    put("description", p.description)
                    put("pricingUnit", p.pricingUnit)
                    put("prixPiece", p.prixPiece)
                    put("bain", p.bain)
                    put("calibre", p.calibre)
                    put("prixGros", p.prixGros)
                })
            }
        })

        root.put("invoices", JSONArray().apply {
            payload.invoices.forEach { inv ->
                put(JSONObject().apply {
                    put("id", inv.id)
                    put("reference", inv.reference)
                    put("date", inv.date)
                    put("vendeur", inv.vendeur)
                    put("magasin", inv.magasin)
                    put("clientJson", PosJsonMapper.clientToJson(inv.client, inv.destination, inv.deductionRetour))
                    put("articlesJson", PosJsonMapper.cartItemsToJson(inv.articles))
                    put("lignesLibresJson", PosJsonMapper.freeLinesToJson(inv.lignesLibres))
                    put("totalBrut", inv.totalBrut)
                    put("remise", inv.remise)
                    put("totalNet", inv.totalNet)
                    put("montantPaye", inv.montantPaye)
                    put("resteAPayer", inv.resteAPayer)
                    put("modePaiement", inv.modePaiement)
                    put("statut", inv.statut)
                    put("notes", inv.notes)
                    put("vendeurTel", inv.vendeurTel)
                    put("hidePrices", inv.hidePrices)
                    put("hideDetails", inv.hideDetails)
                    put("whatsappSentBeforePrint", inv.whatsappSentBeforePrint)
                })
            }
        })

        root.put("customers", JSONArray().apply {
            payload.customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("nom", c.nom)
                    put("tel", c.tel)
                    put("adresse", c.adresse)
                    put("dette", c.dette)
                    put("totalAchats", c.totalAchats)
                    put("tier", c.tier)
                })
            }
        })

        root.put("suppliers", JSONArray().apply {
            payload.suppliers.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("nom", s.nom)
                    put("contact", s.contact)
                    put("tel", s.tel)
                    put("adresse", s.adresse)
                    put("usineRepresentee", s.usineRepresentee)
                    put("soldeDette", s.soldeDette)
                    put("totalAchats", s.totalAchats)
                })
            }
        })

        root.put("supplierMovements", JSONArray().apply {
            payload.supplierMovements.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("supplierId", m.supplierId)
                    put("date", m.date)
                    put("type", m.type)
                    put("montant", m.montant)
                    put("motif", m.motif)
                    put("pieceJointeRef", m.pieceJointeRef ?: JSONObject.NULL)
                    put("auteur", m.auteur)
                })
            }
        })

        root.put("caisseMovements", JSONArray().apply {
            payload.caisseMovements.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("date", m.date)
                    put("type", m.type)
                    put("motif", m.motif)
                    put("montant", m.montant)
                    put("auteur", m.auteur)
                    put("referenceFacture", m.referenceFacture ?: JSONObject.NULL)
                })
            }
        })

        root.put("dailyCaisseCounts", JSONArray().apply {
            payload.dailyCaisseCounts.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("date", d.date)
                    put("magasin", d.magasin)
                    put("auteur", d.auteur)
                    put("fondOuverture", d.fondOuverture)
                    put("ventesEspecesJour", d.ventesEspecesJour)
                    put("entreesDiversJour", d.entreesDiversJour)
                    put("sortiesJour", d.sortiesJour)
                    put("theorique", d.theorique)
                    put("compteReel", d.compteReel)
                    put("ecart", d.ecart)
                    put("notes", d.notes)
                })
            }
        })

        root.put("heldCartsJson", PosJsonMapper.heldCartsToJson(payload.heldCarts))
        return root.toString(2)
    }

    fun parse(rawJson: String): FullBackupPayload? {
        return runCatching {
            val root = JSONObject(rawJson)
            if (root.optString("format") != BACKUP_FORMAT_TAG) return null

            val storeInfo = root.optJSONObject("storeInfo")?.toString()
                ?.let { PosJsonMapper.jsonToStoreInfo(it, PosSeeds.DEFAULT_STORE_INFO) }
                ?: PosSeeds.DEFAULT_STORE_INFO
            val settings = root.optJSONObject("settings")?.toString()
                ?.let { PosJsonMapper.jsonToSettings(it, PosSeeds.DEFAULT_SETTINGS) }
                ?: PosSeeds.DEFAULT_SETTINGS

            val productsArr = root.optJSONArray("products") ?: JSONArray()
            val products = buildList {
                for (i in 0 until productsArr.length()) {
                    val o = productsArr.optJSONObject(i) ?: continue
                    add(
                        TileProduct(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            usine = o.optString("usine"),
                            dimension = o.optString("dimension"),
                            m2Carton = o.optDouble("m2Carton", 1.0),
                            pcs = o.optInt("pcs", 1),
                            prix = o.optDouble("prix", 0.0),
                            prixAchat = o.optDouble("prixAchat", 0.0),
                            stock = o.optInt("stock", 0),
                            color = o.optString("color", "#94a3b8"),
                            colorName = o.optString("colorName", ""),
                            image = o.optString("image", ""),
                            finition = o.optString("finition", ""),
                            choix = o.optString("choix", "1er Choix"),
                            categorie = o.optString("categorie", "sol"),
                            description = o.optString("description", ""),
                            pricingUnit = o.optString("pricingUnit", "carton").ifBlank { "carton" },
                            prixPiece = o.optDouble("prixPiece", 0.0),
                            bain = o.optString("bain", ""),
                            calibre = o.optString("calibre", ""),
                            prixGros = o.optDouble("prixGros", 0.0)
                        )
                    )
                }
            }

            val invoicesArr = root.optJSONArray("invoices") ?: JSONArray()
            val invoices = buildList {
                for (i in 0 until invoicesArr.length()) {
                    val o = invoicesArr.optJSONObject(i) ?: continue
                    val clientJson = o.optString("clientJson", "{}")
                    add(
                        Invoice(
                            id = o.optString("id"),
                            reference = o.optString("reference"),
                            date = o.optString("date"),
                            vendeur = o.optString("vendeur"),
                            magasin = o.optString("magasin"),
                            client = PosJsonMapper.jsonToClient(clientJson),
                            articles = PosJsonMapper.jsonToCartItems(o.optString("articlesJson", "[]")),
                            lignesLibres = PosJsonMapper.jsonToFreeLines(o.optString("lignesLibresJson", "[]")),
                            totalBrut = o.optDouble("totalBrut", 0.0),
                            remise = o.optDouble("remise", 0.0),
                            totalNet = o.optDouble("totalNet", 0.0),
                            montantPaye = o.optDouble("montantPaye", 0.0),
                            resteAPayer = o.optDouble("resteAPayer", 0.0),
                            modePaiement = o.optString("modePaiement", "Espèces"),
                            statut = o.optString("statut", "Payé"),
                            notes = o.optString("notes", ""),
                            vendeurTel = o.optString("vendeurTel", ""),
                            hidePrices = o.optBoolean("hidePrices", false),
                            hideDetails = o.optBoolean("hideDetails", false),
                            whatsappSentBeforePrint = o.optBoolean("whatsappSentBeforePrint", false),
                            destination = PosJsonMapper.jsonToDestination(clientJson),
                            deductionRetour = PosJsonMapper.jsonToDeductionRetour(clientJson)
                        )
                    )
                }
            }

            val custArr = root.optJSONArray("customers") ?: JSONArray()
            val customers = buildList {
                for (i in 0 until custArr.length()) {
                    val o = custArr.optJSONObject(i) ?: continue
                    add(
                        Customer(
                            id = o.optString("id"),
                            nom = o.optString("nom"),
                            tel = o.optString("tel"),
                            adresse = o.optString("adresse"),
                            dette = o.optDouble("dette", 0.0),
                            totalAchats = o.optDouble("totalAchats", 0.0),
                            tier = o.optString("tier", "Particulier").ifBlank { "Particulier" }
                        )
                    )
                }
            }

            val supArr = root.optJSONArray("suppliers") ?: JSONArray()
            val suppliers = buildList {
                for (i in 0 until supArr.length()) {
                    val o = supArr.optJSONObject(i) ?: continue
                    add(
                        Supplier(
                            id = o.optString("id"),
                            nom = o.optString("nom"),
                            contact = o.optString("contact"),
                            tel = o.optString("tel"),
                            adresse = o.optString("adresse"),
                            usineRepresentee = o.optString("usineRepresentee"),
                            soldeDette = o.optDouble("soldeDette", 0.0),
                            totalAchats = o.optDouble("totalAchats", 0.0)
                        )
                    )
                }
            }

            val supMovArr = root.optJSONArray("supplierMovements") ?: JSONArray()
            val supplierMovements = buildList {
                for (i in 0 until supMovArr.length()) {
                    val o = supMovArr.optJSONObject(i) ?: continue
                    val ref = if (o.isNull("pieceJointeRef")) null else o.optString("pieceJointeRef").takeIf { it.isNotBlank() }
                    add(
                        SupplierMovement(
                            id = o.optString("id"),
                            supplierId = o.optString("supplierId"),
                            date = o.optString("date"),
                            type = o.optString("type", "achat"),
                            montant = o.optDouble("montant", 0.0),
                            motif = o.optString("motif"),
                            pieceJointeRef = ref,
                            auteur = o.optString("auteur")
                        )
                    )
                }
            }

            val caisseArr = root.optJSONArray("caisseMovements") ?: JSONArray()
            val caisseMovements = buildList {
                for (i in 0 until caisseArr.length()) {
                    val o = caisseArr.optJSONObject(i) ?: continue
                    val ref = if (o.isNull("referenceFacture")) null else o.optString("referenceFacture").takeIf { it.isNotBlank() }
                    add(
                        CaisseMovement(
                            id = o.optString("id"),
                            date = o.optString("date"),
                            type = o.optString("type", "entree"),
                            motif = o.optString("motif"),
                            montant = o.optDouble("montant", 0.0),
                            auteur = o.optString("auteur"),
                            referenceFacture = ref
                        )
                    )
                }
            }

            val countsArr = root.optJSONArray("dailyCaisseCounts") ?: JSONArray()
            val dailyCounts = buildList {
                for (i in 0 until countsArr.length()) {
                    val o = countsArr.optJSONObject(i) ?: continue
                    add(
                        DailyCaisseCount(
                            id = o.optString("id"),
                            date = o.optString("date"),
                            magasin = o.optString("magasin"),
                            auteur = o.optString("auteur"),
                            fondOuverture = o.optDouble("fondOuverture", 0.0),
                            ventesEspecesJour = o.optDouble("ventesEspecesJour", 0.0),
                            entreesDiversJour = o.optDouble("entreesDiversJour", 0.0),
                            sortiesJour = o.optDouble("sortiesJour", 0.0),
                            theorique = o.optDouble("theorique", 0.0),
                            compteReel = o.optDouble("compteReel", 0.0),
                            ecart = o.optDouble("ecart", 0.0),
                            notes = o.optString("notes", "")
                        )
                    )
                }
            }

            val heldCarts = PosJsonMapper.jsonToHeldCarts(root.optString("heldCartsJson", "[]"))
            FullBackupPayload(
                exportedAt = root.optString("exportedAt"),
                appVersion = root.optInt("version", 1),
                storeInfo = storeInfo,
                settings = settings,
                products = products,
                invoices = invoices,
                customers = customers,
                suppliers = suppliers,
                supplierMovements = supplierMovements,
                caisseMovements = caisseMovements,
                dailyCaisseCounts = dailyCounts,
                heldCarts = heldCarts
            )
        }.getOrNull()
    }

    fun writeBackupFile(context: Context, payload: FullBackupPayload): File {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        val file = File(dir, "CASACERAM_Sauvegarde_$stamp.json")
        file.writeText(serialize(payload), Charsets.UTF_8)
        return file
    }

    fun shareBackupFile(context: Context, file: File): Boolean {
        return runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Sauvegarde Complète CASACERAM (${file.name})")
                putExtra(Intent.EXTRA_TEXT, "Sauvegarde complète base de données CASACERAM POS — conserver en lieu sûr.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Enregistrer / Partager Sauvegarde CASACERAM").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }
}
