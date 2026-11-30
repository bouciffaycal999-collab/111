// Casaceram POS — Real-Time Firebase Firestore Cloud Sync & Google Credential Manager Auth
package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.PosDao
import com.example.data.local.PosJsonMapper
import com.example.data.local.PosJsonMapper.toEntity
import com.example.data.local.PosJsonMapper.toModel
import com.example.data.model.CaisseMovement
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.DailyCaisseCount
import com.example.data.model.FactoryDimPackaging
import com.example.data.model.FreeLineItem
import com.example.data.model.Invoice
import com.example.data.model.InvoiceClient
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierMovement
import com.example.data.model.TileProduct
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
): Nothing {
    val auth = Firebase.auth
    val user = auth.currentUser
    val providers = JSONArray().apply {
        user?.providerData?.forEach { info ->
            put(
                JSONObject().apply {
                    put("providerId", info.providerId)
                    put("displayName", info.displayName ?: JSONObject.NULL)
                    put("email", info.email ?: JSONObject.NULL)
                    put("photoUrl", info.photoUrl?.toString() ?: JSONObject.NULL)
                }
            )
        }
    }
    val errJson = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.value)
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
                put("isAnonymous", user?.isAnonymous ?: false)
                put("providerInfo", providers)
            }
        )
    }.toString()
    Log.e("FirestoreError", errJson, error)
    throw RuntimeException(errJson, error)
}

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { ex ->
        if (cont.isActive) cont.resumeWithException(ex)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

object GoogleAuthHelper {
    private const val TAG = "GoogleAuthHelper"

    suspend fun attemptAutoSignIn(activityContext: Context): GoogleSignInOutcome {
        val auth = Firebase.auth
        auth.currentUser?.let { return GoogleSignInOutcome.Success(it) }
        val webClientId = activityContext.getString(R.string.default_web_client_id).trim()
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Error("Identifiant Google non configuré")
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = credentialManager.getCredential(activityContext, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authRes = auth.signInWithCredential(firebaseCred).awaitTask()
                val user = authRes.user
                if (user != null) GoogleSignInOutcome.Success(user) else GoogleSignInOutcome.Cancelled
            } else {
                GoogleSignInOutcome.Cancelled
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            GoogleSignInOutcome.Cancelled
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (e: Exception) {
            Log.d(TAG, "Silent auto sign-in skipped: ${e.message}")
            GoogleSignInOutcome.Cancelled
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): GoogleSignInOutcome {
        val webClientId = activityContext.getString(R.string.default_web_client_id).trim()
        if (webClientId.isBlank()) {
            return GoogleSignInOutcome.Error("Identifiant client Google manquant")
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            val response = credentialManager.getCredential(activityContext, request)
            val cred = response.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authRes = Firebase.auth.signInWithCredential(firebaseCred).awaitTask()
                val user = authRes.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Error("Connexion Google incomplète")
                }
            } else {
                GoogleSignInOutcome.Error("Type d'identifiant non reconnu")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Google sign-in failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Connexion Google interrompue")
        } catch (e: Exception) {
            Log.w(TAG, "Firebase sign-in failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Erreur d'authentification")
        }
    }

    suspend fun signOut(activityContext: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(activityContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            }
            Firebase.auth.signOut()
        }
    }
}

data class CloudSyncUiState(
    val isSignedIn: Boolean = false,
    val isConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val userEmail: String? = null,
    val userId: String? = null,
    val lastSyncTime: String? = null,
    val errorMessage: String? = null
)

/**
 * Bidirectional real-time Firebase Firestore sync manager for Casaceram POS.
 * Shares exact collection paths `/users/{uid}/...` with `pc-web/js/firebase-sync.js`
 * so Phone and PC stay live-synchronized over the Internet in real time.
 */
class CloudPosSyncManager(
    private val context: Context,
    private val dao: PosDao,
    private val onPackagingRuleSynced: suspend (String, FactoryDimPackaging) -> Unit = { _, _ -> },
    private val onStoreInfoSynced: suspend (StoreInfo) -> Unit = {}
) {
    private val db: FirebaseFirestore by lazy {
        val dbId = context.getString(R.string.firestore_database_id).trim()
        FirebaseFirestore.getInstance(dbId)
    }
    private val auth: FirebaseAuth get() = Firebase.auth

    private val _state = MutableStateFlow(CloudSyncUiState())
    val state: StateFlow<CloudSyncUiState> = _state.asStateFlow()

    private var syncScope: CoroutineScope? = null
    private val registrations = mutableListOf<ListenerRegistration>()
    @Volatile
    private var activeUid: String? = null

    fun startForUser(user: FirebaseUser) {
        val uid = user.uid
        if (activeUid == uid && registrations.isNotEmpty()) return
        stop()
        activeUid = uid
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        syncScope = scope

        _state.update {
            it.copy(
                isSignedIn = true,
                isSyncing = true,
                userEmail = user.email,
                userId = uid,
                errorMessage = null
            )
        }

        scope.launch {
            ensureUserProfileDocument(user)
            attachRealtimeListeners(uid, scope)
            bootstrapLocalToCloudIfRemoteEmpty(uid)
        }
    }

    fun stop() {
        registrations.forEach { runCatching { it.remove() } }
        registrations.clear()
        syncScope?.cancel()
        syncScope = null
        activeUid = null
        _state.value = CloudSyncUiState()
    }

    private fun userRoot(uid: String): DocumentReference = db.collection("users").document(uid)

    private fun sanitizeDocId(raw: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return clean.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private suspend fun ensureUserProfileDocument(user: FirebaseUser) {
        val ref = userRoot(user.uid)
        val path = "users/${user.uid}"
        runCatching {
            val snap = ref.get().awaitTask()
            val base = hashMapOf<String, Any?>(
                "uid" to user.uid,
                "email" to (user.email ?: "").take(256),
                "displayName" to (user.displayName ?: "Casaceram").take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                ref.update(base).awaitTask()
            } else {
                base["createdAt"] = FieldValue.serverTimestamp()
                ref.set(base).awaitTask()
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Profile ensure failed ($path): ${err.message}")
        }
    }

    private fun markSyncedNow() {
        val time = SimpleDateFormat("HH:mm:ss", Locale.FRANCE).format(Date())
        _state.update {
            it.copy(
                isConnected = true,
                isSyncing = false,
                lastSyncTime = time,
                errorMessage = null
            )
        }
    }

    private fun recordSyncError(op: OperationType, path: String, err: Throwable) {
        if (err is FirebaseFirestoreException) {
            Log.w(TAG, "Firestore ${op.value} error on $path: ${err.code} ${err.message}")
        } else {
            Log.w(TAG, "Sync error on $path: ${err.message}")
        }
        _state.update {
            it.copy(
                isSyncing = false,
                errorMessage = err.localizedMessage ?: "Erreur synchro cloud"
            )
        }
    }

    private fun attachRealtimeListeners(uid: String, scope: CoroutineScope) {
        val root = userRoot(uid)

        // 1. Products
        registrations += root.collection("products").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/products", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<TileProduct>()
                    val toDelete = mutableListOf<String>()
                    for (change in snap.documentChanges) {
                        when (change.type) {
                            DocumentChange.Type.REMOVED -> toDelete += change.document.id
                            DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                                parseProduct(change.document)?.let { toUpsert += it }
                            }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertProducts(toUpsert.map { it.toEntity() })
                    toDelete.forEach { dao.deleteProductById(it) }
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "Product listener merge err", it) }
            }
        }

        // 2. Invoices
        registrations += root.collection("invoices").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/invoices", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<Invoice>()
                    val toDelete = mutableListOf<String>()
                    for (change in snap.documentChanges) {
                        when (change.type) {
                            DocumentChange.Type.REMOVED -> toDelete += change.document.id
                            DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                                parseInvoice(change.document)?.let { toUpsert += it }
                            }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertInvoices(toUpsert.map { it.toEntity() })
                    toDelete.forEach { dao.deleteInvoiceById(it) }
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "Invoice listener merge err", it) }
            }
        }

        // 3. Customers
        registrations += root.collection("customers").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/customers", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<Customer>()
                    val toDelete = mutableListOf<String>()
                    for (change in snap.documentChanges) {
                        when (change.type) {
                            DocumentChange.Type.REMOVED -> toDelete += change.document.id
                            DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                                parseCustomer(change.document)?.let { toUpsert += it }
                            }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertCustomers(toUpsert.map { it.toEntity() })
                    toDelete.forEach { dao.deleteCustomerById(it) }
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "Customer listener merge err", it) }
            }
        }

        // 4. Suppliers
        registrations += root.collection("suppliers").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/suppliers", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<Supplier>()
                    val toDelete = mutableListOf<String>()
                    for (change in snap.documentChanges) {
                        when (change.type) {
                            DocumentChange.Type.REMOVED -> toDelete += change.document.id
                            DocumentChange.Type.ADDED, DocumentChange.Type.MODIFIED -> {
                                parseSupplier(change.document)?.let { toUpsert += it }
                            }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertSuppliers(toUpsert.map { it.toEntity() })
                    toDelete.forEach { dao.deleteSupplierById(it) }
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "Supplier listener merge err", it) }
            }
        }

        // 5. Supplier Movements
        registrations += root.collection("supplier_movements").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/supplier_movements", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<SupplierMovement>()
                    for (change in snap.documentChanges) {
                        if (change.type != DocumentChange.Type.REMOVED) {
                            parseSupplierMovement(change.document)?.let { toUpsert += it }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertSupplierMovements(toUpsert.map { it.toEntity() })
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "SupplierMovement listener err", it) }
            }
        }

        // 6. Caisse Movements
        registrations += root.collection("caisse_movements").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/caisse_movements", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<CaisseMovement>()
                    for (change in snap.documentChanges) {
                        if (change.type != DocumentChange.Type.REMOVED) {
                            parseCaisseMovement(change.document)?.let { toUpsert += it }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertCaisseMovements(toUpsert.map { it.toEntity() })
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "Caisse listener err", it) }
            }
        }

        // 7. Daily Caisse Counts
        registrations += root.collection("daily_caisse_counts").addSnapshotListener { snap, err ->
            if (err != null) {
                recordSyncError(OperationType.LIST, "users/$uid/daily_caisse_counts", err)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    val toUpsert = mutableListOf<DailyCaisseCount>()
                    for (change in snap.documentChanges) {
                        if (change.type != DocumentChange.Type.REMOVED) {
                            parseDailyCaisseCount(change.document)?.let { toUpsert += it }
                        }
                    }
                    if (toUpsert.isNotEmpty()) dao.insertDailyCaisseCounts(toUpsert.map { it.toEntity() })
                    markSyncedNow()
                }.onFailure { if (it !is CancellationException) Log.w(TAG, "DailyCaisse listener err", it) }
            }
        }

        // 8. Factory Packaging Rules
        registrations += root.collection("factory_packaging").addSnapshotListener { snap, err ->
            if (err != null) return@addSnapshotListener
            if (snap == null) return@addSnapshotListener
            scope.launch {
                runCatching {
                    for (change in snap.documentChanges) {
                        if (change.type != DocumentChange.Type.REMOVED) {
                            val d = change.document
                            val ruleKey = d.getString("ruleKey").orEmpty()
                            val m2 = d.getDouble("m2Carton") ?: 0.0
                            if (ruleKey.isNotBlank() && m2 > 0.0) {
                                onPackagingRuleSynced(
                                    ruleKey,
                                    FactoryDimPackaging(
                                        m2Carton = m2,
                                        pcsPerCarton = (d.getLong("pcsPerCarton") ?: 0L).toInt(),
                                        unitsPerPalette = (d.getLong("unitsPerPalette") ?: 0L).toInt(),
                                        fromUserMemory = true
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun bootstrapLocalToCloudIfRemoteEmpty(uid: String) {
        val root = userRoot(uid)
        runCatching {
            val remoteProds = root.collection("products").limit(1).get().awaitTask()
            if (remoteProds.isEmpty) {
                dao.getProductsSnapshot().map { it.toModel() }.forEach { pushProduct(it) }
            }
            val remoteCusts = root.collection("customers").limit(1).get().awaitTask()
            if (remoteCusts.isEmpty) {
                dao.getCustomersSnapshot().map { it.toModel() }.forEach { pushCustomer(it) }
            }
            val remoteSups = root.collection("suppliers").limit(1).get().awaitTask()
            if (remoteSups.isEmpty) {
                dao.getSuppliersSnapshot().map { it.toModel() }.forEach { pushSupplier(it) }
            }
            val remoteInvs = root.collection("invoices").limit(1).get().awaitTask()
            if (remoteInvs.isEmpty) {
                dao.getInvoicesSnapshot().map { it.toModel() }.take(150).forEach { pushInvoice(it) }
            }
            markSyncedNow()
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.w(TAG, "Initial cloud bootstrap skipped: ${err.message}")
        }
    }

    // --- SAFE CLOUD WRITES (PRESERVE createdAt, USE serverTimestamp) ---

    private suspend fun upsertDocumentPreservingCreatedAt(
        ref: DocumentReference,
        path: String,
        fields: MutableMap<String, Any?>
    ): Result<Unit> {
        return try {
            val existingSnap = ref.get().awaitTask()
            fields["updatedAt"] = FieldValue.serverTimestamp()
            if (existingSnap.exists()) {
                val existingCreatedAt = existingSnap.getTimestamp("createdAt")
                if (existingCreatedAt != null) {
                    fields["createdAt"] = existingCreatedAt
                    ref.set(fields).awaitTask()
                } else {
                    fields["createdAt"] = FieldValue.serverTimestamp()
                    ref.set(fields, SetOptions.merge()).awaitTask()
                }
            } else {
                fields["createdAt"] = FieldValue.serverTimestamp()
                ref.set(fields).awaitTask()
            }
            markSyncedNow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordSyncError(OperationType.WRITE, path, e)
            Result.failure(e)
        }
    }

    suspend fun pushProduct(product: TileProduct): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(product.id)
        val path = "users/$uid/products/$docId"
        val safeImage = if (product.image.length <= 450_000) product.image else ""
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "name" to product.name.trim().ifBlank { "Article" }.take(200),
            "usine" to product.usine.trim().take(120),
            "dimension" to product.dimension.trim().ifBlank { "60/60" }.take(40),
            "m2Carton" to product.m2Carton.coerceIn(0.0, 100.0),
            "pcs" to product.pcs.coerceIn(0, 1000),
            "prix" to product.prix.coerceIn(0.0, 10_000_000.0),
            "prixAchat" to product.prixAchat.coerceAtLeast(0.0),
            "stock" to product.stock.coerceIn(-1_000_000, 10_000_000),
            "color" to product.color.take(32),
            "colorName" to product.colorName.take(80),
            "image" to safeImage,
            "finition" to product.finition.take(200),
            "choix" to product.choix.take(60),
            "categorie" to product.categorie.take(60),
            "description" to product.description.take(1000),
            "pricingUnit" to if (product.pricingUnit == "piece") "piece" else "carton",
            "prixPiece" to product.prixPiece.coerceAtLeast(0.0),
            "bain" to product.bain.take(60),
            "calibre" to product.calibre.take(60),
            "prixGros" to product.prixGros.coerceAtLeast(0.0),
            "unitsPerPalette" to product.unitsPerPalette.coerceAtLeast(0),
            "hasDuoTone" to product.hasDuoTone,
            "tone1Name" to product.tone1Name.take(80),
            "tone1Hex" to product.tone1Hex.take(32),
            "tone2Name" to product.tone2Name.take(80),
            "tone2Hex" to product.tone2Hex.take(32)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("products").document(docId), path, data)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(productId)
        val path = "users/$uid/products/$docId"
        return try {
            userRoot(uid).collection("products").document(docId).delete().awaitTask()
            markSyncedNow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordSyncError(OperationType.DELETE, path, e)
            Result.failure(e)
        }
    }

    suspend fun pushInvoice(invoice: Invoice): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(invoice.id)
        val path = "users/$uid/invoices/$docId"
        val clientMap = hashMapOf<String, Any?>(
            "id" to (invoice.client.id ?: ""),
            "nom" to invoice.client.nom.take(160),
            "tel" to invoice.client.tel.take(60),
            "adresse" to invoice.client.adresse.take(300)
        )
        val articlesList = invoice.articles.take(200).map { item ->
            hashMapOf<String, Any?>(
                "id" to item.id,
                "productId" to item.productId,
                "name" to item.name,
                "usine" to item.usine,
                "dimension" to item.dimension,
                "m2Carton" to item.m2Carton,
                "pcs" to item.pcs,
                "prixUnitaire" to item.prixUnitaire,
                "prixAchat" to item.prixAchat,
                "cartons" to item.cartons,
                "pieces" to item.pieces,
                "m2Total" to item.m2Total,
                "sousTotal" to item.sousTotal,
                "bain" to item.bain,
                "calibre" to item.calibre,
                "color" to item.color,
                "colorName" to item.colorName,
                "prixPiece" to item.prixPiece,
                "pricingUnit" to item.pricingUnit,
                "choix" to item.choix,
                "deliveredCartons" to item.deliveredCartons,
                "returnedCartons" to item.returnedCartons
            )
        }
        val freeList = invoice.lignesLibres.take(200).map { line ->
            hashMapOf<String, Any?>(
                "id" to line.id,
                "designation" to line.designation,
                "quantite" to line.quantite,
                "unite" to line.unite,
                "prixUnitaire" to line.prixUnitaire,
                "sousTotal" to line.sousTotal
            )
        }
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "reference" to invoice.reference.ifBlank { docId }.take(80),
            "date" to invoice.date.ifBlank { SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()) }.take(60),
            "vendeur" to invoice.vendeur.take(120),
            "magasin" to invoice.magasin.take(120),
            "client" to clientMap,
            "articles" to articlesList,
            "lignesLibres" to freeList,
            "totalBrut" to invoice.totalBrut,
            "remise" to invoice.remise,
            "totalNet" to invoice.totalNet,
            "montantPaye" to invoice.montantPaye,
            "resteAPayer" to invoice.resteAPayer,
            "modePaiement" to invoice.modePaiement.take(60),
            "statut" to invoice.statut.ifBlank { "Payé" }.take(40),
            "notes" to invoice.notes.take(2000),
            "vendeurTel" to invoice.vendeurTel.take(60),
            "hidePrices" to invoice.hidePrices,
            "hideDetails" to invoice.hideDetails,
            "whatsappSentBeforePrint" to invoice.whatsappSentBeforePrint,
            "destination" to invoice.destination.take(200),
            "deductionRetour" to invoice.deductionRetour
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("invoices").document(docId), path, data)
    }

    suspend fun deleteInvoice(invoiceId: String): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(invoiceId)
        val path = "users/$uid/invoices/$docId"
        return try {
            userRoot(uid).collection("invoices").document(docId).delete().awaitTask()
            markSyncedNow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordSyncError(OperationType.DELETE, path, e)
            Result.failure(e)
        }
    }

    suspend fun pushCustomer(customer: Customer): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(customer.id)
        val path = "users/$uid/customers/$docId"
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "nom" to customer.nom.trim().ifBlank { "Client" }.take(160),
            "tel" to customer.tel.trim().take(60),
            "adresse" to customer.adresse.trim().take(300),
            "dette" to customer.dette,
            "totalAchats" to customer.totalAchats,
            "tier" to customer.tier.take(40),
            "isFavorite" to customer.isFavorite,
            "favorite" to customer.isFavorite
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("customers").document(docId), path, data)
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(customerId)
        val path = "users/$uid/customers/$docId"
        return try {
            userRoot(uid).collection("customers").document(docId).delete().awaitTask()
            markSyncedNow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordSyncError(OperationType.DELETE, path, e)
            Result.failure(e)
        }
    }

    suspend fun pushSupplier(supplier: Supplier): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(supplier.id)
        val path = "users/$uid/suppliers/$docId"
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "nom" to supplier.nom.trim().ifBlank { "Fournisseur" }.take(160),
            "contact" to supplier.contact.trim().take(160),
            "tel" to supplier.tel.trim().take(60),
            "adresse" to supplier.adresse.trim().take(300),
            "usineRepresentee" to supplier.usineRepresentee.trim().take(160),
            "soldeDette" to supplier.soldeDette,
            "totalAchats" to supplier.totalAchats
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("suppliers").document(docId), path, data)
    }

    suspend fun deleteSupplier(supplierId: String): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(supplierId)
        val path = "users/$uid/suppliers/$docId"
        return try {
            userRoot(uid).collection("suppliers").document(docId).delete().awaitTask()
            markSyncedNow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            recordSyncError(OperationType.DELETE, path, e)
            Result.failure(e)
        }
    }

    suspend fun pushSupplierMovement(movement: SupplierMovement): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(movement.id)
        val path = "users/$uid/supplier_movements/$docId"
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "supplierId" to movement.supplierId.take(128),
            "date" to movement.date.take(60),
            "type" to if (movement.type == "versement") "versement" else "achat",
            "montant" to movement.montant.coerceAtLeast(0.0),
            "motif" to movement.motif.take(400),
            "pieceJointeRef" to (movement.pieceJointeRef ?: "").take(120),
            "auteur" to movement.auteur.take(120)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("supplier_movements").document(docId), path, data)
    }

    suspend fun pushCaisseMovement(movement: CaisseMovement): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(movement.id)
        val path = "users/$uid/caisse_movements/$docId"
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "date" to movement.date.take(60),
            "type" to if (movement.type == "sortie") "sortie" else "entree",
            "motif" to movement.motif.take(400),
            "montant" to movement.montant.coerceAtLeast(0.0),
            "auteur" to movement.auteur.take(120),
            "referenceFacture" to (movement.referenceFacture ?: "").take(120)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("caisse_movements").document(docId), path, data)
    }

    suspend fun pushDailyCaisseCount(count: DailyCaisseCount): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(count.id)
        val path = "users/$uid/daily_caisse_counts/$docId"
        val data = hashMapOf<String, Any?>(
            "id" to docId,
            "date" to count.date.take(60),
            "magasin" to count.magasin.take(120),
            "auteur" to count.auteur.take(120),
            "fondOuverture" to count.fondOuverture,
            "ventesEspecesJour" to count.ventesEspecesJour,
            "entreesDiversJour" to count.entreesDiversJour,
            "sortiesJour" to count.sortiesJour,
            "theorique" to count.theorique,
            "compteReel" to count.compteReel,
            "ecart" to count.ecart,
            "notes" to count.notes.take(1000)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("daily_caisse_counts").document(docId), path, data)
    }

    suspend fun pushFactoryPackaging(
        ruleKey: String,
        usine: String,
        dimension: String,
        m2Carton: Double,
        pcs: Int,
        unitsPerPalette: Int
    ): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val docId = sanitizeDocId(ruleKey)
        val path = "users/$uid/factory_packaging/$docId"
        val data = hashMapOf<String, Any?>(
            "ruleKey" to ruleKey.take(120),
            "usine" to usine.take(120),
            "dimension" to dimension.take(40),
            "m2Carton" to m2Carton.coerceIn(0.01, 100.0),
            "pcsPerCarton" to pcs.coerceAtLeast(0),
            "unitsPerPalette" to unitsPerPalette.coerceAtLeast(0)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("factory_packaging").document(docId), path, data)
    }

    suspend fun pushStoreInfo(info: StoreInfo): Result<Unit> {
        val uid = activeUid ?: auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid/store_info/main"
        val data = hashMapOf<String, Any?>(
            "nom" to info.nom.take(200),
            "adresse" to info.adresse.take(300),
            "tel" to info.tel.take(60),
            "tel2" to info.tel2.take(60),
            "slogan" to info.slogan.take(300)
        )
        return upsertDocumentPreservingCreatedAt(userRoot(uid).collection("store_info").document("main"), path, data)
    }

    // --- SNAPSHOT PARSERS ---

    private fun parseProduct(doc: DocumentSnapshot): TileProduct? {
        val name = doc.getString("name")?.trim().orEmpty()
        if (name.isBlank()) return null
        return TileProduct(
            id = doc.id,
            name = name,
            usine = doc.getString("usine").orEmpty(),
            dimension = doc.getString("dimension").orEmpty().ifBlank { "60/60" },
            m2Carton = (doc.getDouble("m2Carton") ?: doc.getDouble("m2_carton") ?: 1.0).coerceAtLeast(0.01),
            pcs = (doc.getLong("pcs") ?: 1L).toInt().coerceAtLeast(1),
            prix = (doc.getDouble("prix") ?: 0.0).coerceAtLeast(0.0),
            prixAchat = (doc.getDouble("prixAchat") ?: 0.0).coerceAtLeast(0.0),
            stock = (doc.getLong("stock") ?: 0L).toInt(),
            color = doc.getString("color").orEmpty().ifBlank { "#94a3b8" },
            colorName = doc.getString("colorName").orEmpty(),
            image = doc.getString("image").orEmpty(),
            finition = doc.getString("finition").orEmpty(),
            choix = doc.getString("choix").orEmpty().ifBlank { "1er Choix" },
            categorie = doc.getString("categorie").orEmpty().ifBlank { "sol" },
            description = doc.getString("description").orEmpty(),
            pricingUnit = if (doc.getString("pricingUnit") == "piece") "piece" else "carton",
            prixPiece = (doc.getDouble("prixPiece") ?: 0.0).coerceAtLeast(0.0),
            bain = doc.getString("bain").orEmpty(),
            calibre = doc.getString("calibre").orEmpty(),
            prixGros = (doc.getDouble("prixGros") ?: 0.0).coerceAtLeast(0.0),
            unitsPerPalette = (doc.getLong("unitsPerPalette") ?: 0L).toInt().coerceAtLeast(0),
            hasDuoTone = doc.getBoolean("hasDuoTone") ?: false,
            tone1Name = doc.getString("tone1Name").orEmpty(),
            tone1Hex = doc.getString("tone1Hex").orEmpty(),
            tone2Name = doc.getString("tone2Name").orEmpty(),
            tone2Hex = doc.getString("tone2Hex").orEmpty()
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseInvoice(doc: DocumentSnapshot): Invoice? {
        val ref = doc.getString("reference")?.trim().orEmpty()
        if (ref.isBlank()) return null
        val clientRaw = doc.get("client") as? Map<String, Any?>
        val client = InvoiceClient(
            id = (clientRaw?.get("id") as? String)?.takeIf { it.isNotBlank() },
            nom = (clientRaw?.get("nom") as? String).orEmpty().ifBlank { "Client Comptoir" },
            tel = (clientRaw?.get("tel") as? String).orEmpty(),
            adresse = (clientRaw?.get("adresse") as? String).orEmpty()
        )
        val articlesRaw = doc.get("articles") as? List<Map<String, Any?>> ?: emptyList()
        val articles = articlesRaw.mapIndexed { idx, m ->
            CartItem(
                id = (m["id"] as? String).orEmpty().ifBlank { "item_${doc.id}_$idx" },
                productId = (m["productId"] as? String).orEmpty(),
                name = (m["name"] as? String).orEmpty(),
                usine = (m["usine"] as? String).orEmpty(),
                dimension = (m["dimension"] as? String).orEmpty(),
                m2Carton = (m["m2Carton"] as? Number)?.toDouble() ?: (m["m2_carton"] as? Number)?.toDouble() ?: 1.0,
                pcs = (m["pcs"] as? Number)?.toInt() ?: 1,
                prixUnitaire = (m["prixUnitaire"] as? Number)?.toDouble() ?: 0.0,
                prixAchat = (m["prixAchat"] as? Number)?.toDouble() ?: 0.0,
                cartons = (m["cartons"] as? Number)?.toInt() ?: 0,
                pieces = (m["pieces"] as? Number)?.toInt() ?: 0,
                m2Total = (m["m2Total"] as? Number)?.toDouble() ?: 0.0,
                sousTotal = (m["sousTotal"] as? Number)?.toDouble() ?: 0.0,
                bain = (m["bain"] as? String).orEmpty(),
                calibre = (m["calibre"] as? String).orEmpty(),
                color = (m["color"] as? String).orEmpty().ifBlank { "#94a3b8" },
                colorName = (m["colorName"] as? String).orEmpty(),
                prixPiece = (m["prixPiece"] as? Number)?.toDouble() ?: 0.0,
                pricingUnit = (m["pricingUnit"] as? String).orEmpty().ifBlank { "carton" },
                choix = (m["choix"] as? String).orEmpty(),
                deliveredCartons = (m["deliveredCartons"] as? Number)?.toInt() ?: -1,
                returnedCartons = (m["returnedCartons"] as? Number)?.toInt() ?: 0
            )
        }
        val freeRaw = doc.get("lignesLibres") as? List<Map<String, Any?>> ?: emptyList()
        val freeLines = freeRaw.mapIndexed { idx, m ->
            FreeLineItem(
                id = (m["id"] as? String).orEmpty().ifBlank { "free_${doc.id}_$idx" },
                designation = (m["designation"] as? String).orEmpty(),
                quantite = (m["quantite"] as? Number)?.toDouble() ?: 1.0,
                unite = (m["unite"] as? String).orEmpty().ifBlank { "u" },
                prixUnitaire = (m["prixUnitaire"] as? Number)?.toDouble() ?: 0.0,
                sousTotal = (m["sousTotal"] as? Number)?.toDouble() ?: 0.0
            )
        }
        return Invoice(
            id = doc.id,
            reference = ref,
            date = doc.getString("date").orEmpty(),
            vendeur = doc.getString("vendeur").orEmpty(),
            magasin = doc.getString("magasin").orEmpty().ifBlank { "Depot Remchi" },
            client = client,
            articles = articles,
            lignesLibres = freeLines,
            totalBrut = doc.getDouble("totalBrut") ?: 0.0,
            remise = doc.getDouble("remise") ?: 0.0,
            totalNet = doc.getDouble("totalNet") ?: 0.0,
            montantPaye = doc.getDouble("montantPaye") ?: 0.0,
            resteAPayer = doc.getDouble("resteAPayer") ?: 0.0,
            modePaiement = doc.getString("modePaiement").orEmpty().ifBlank { "Espèces" },
            statut = doc.getString("statut").orEmpty().ifBlank { "Payé" },
            notes = doc.getString("notes").orEmpty(),
            vendeurTel = doc.getString("vendeurTel").orEmpty(),
            hidePrices = doc.getBoolean("hidePrices") ?: false,
            hideDetails = doc.getBoolean("hideDetails") ?: false,
            whatsappSentBeforePrint = doc.getBoolean("whatsappSentBeforePrint") ?: false,
            destination = doc.getString("destination").orEmpty(),
            deductionRetour = doc.getDouble("deductionRetour") ?: 0.0
        )
    }

    private fun parseCustomer(doc: DocumentSnapshot): Customer? {
        val nom = doc.getString("nom")?.trim().orEmpty()
        if (nom.isBlank()) return null
        val fav = (doc.getBoolean("isFavorite") == true) || (doc.getBoolean("favorite") == true)
        return Customer(
            id = doc.id,
            nom = nom,
            tel = doc.getString("tel").orEmpty(),
            adresse = doc.getString("adresse").orEmpty(),
            dette = doc.getDouble("dette") ?: 0.0,
            totalAchats = doc.getDouble("totalAchats") ?: 0.0,
            tier = doc.getString("tier").orEmpty().ifBlank { "Particulier" },
            isFavorite = fav
        )
    }

    private fun parseSupplier(doc: DocumentSnapshot): Supplier? {
        val nom = doc.getString("nom")?.trim().orEmpty()
        if (nom.isBlank()) return null
        return Supplier(
            id = doc.id,
            nom = nom,
            contact = doc.getString("contact").orEmpty(),
            tel = doc.getString("tel").orEmpty(),
            adresse = doc.getString("adresse").orEmpty(),
            usineRepresentee = doc.getString("usineRepresentee").orEmpty(),
            soldeDette = doc.getDouble("soldeDette") ?: 0.0,
            totalAchats = doc.getDouble("totalAchats") ?: 0.0
        )
    }

    private fun parseSupplierMovement(doc: DocumentSnapshot): SupplierMovement? {
        val supplierId = doc.getString("supplierId").orEmpty()
        if (supplierId.isBlank()) return null
        return SupplierMovement(
            id = doc.id,
            supplierId = supplierId,
            date = doc.getString("date").orEmpty(),
            type = doc.getString("type").orEmpty().ifBlank { "achat" },
            montant = doc.getDouble("montant") ?: 0.0,
            motif = doc.getString("motif").orEmpty(),
            pieceJointeRef = doc.getString("pieceJointeRef")?.takeIf { it.isNotBlank() },
            auteur = doc.getString("auteur").orEmpty()
        )
    }

    private fun parseCaisseMovement(doc: DocumentSnapshot): CaisseMovement? {
        val date = doc.getString("date").orEmpty()
        if (date.isBlank()) return null
        return CaisseMovement(
            id = doc.id,
            date = date,
            type = doc.getString("type").orEmpty().ifBlank { "entree" },
            motif = doc.getString("motif").orEmpty(),
            montant = doc.getDouble("montant") ?: 0.0,
            auteur = doc.getString("auteur").orEmpty(),
            referenceFacture = doc.getString("referenceFacture")?.takeIf { it.isNotBlank() }
        )
    }

    private fun parseDailyCaisseCount(doc: DocumentSnapshot): DailyCaisseCount? {
        val date = doc.getString("date").orEmpty()
        if (date.isBlank()) return null
        return DailyCaisseCount(
            id = doc.id,
            date = date,
            magasin = doc.getString("magasin").orEmpty(),
            auteur = doc.getString("auteur").orEmpty(),
            fondOuverture = doc.getDouble("fondOuverture") ?: 0.0,
            ventesEspecesJour = doc.getDouble("ventesEspecesJour") ?: 0.0,
            entreesDiversJour = doc.getDouble("entreesDiversJour") ?: 0.0,
            sortiesJour = doc.getDouble("sortiesJour") ?: 0.0,
            theorique = doc.getDouble("theorique") ?: 0.0,
            compteReel = doc.getDouble("compteReel") ?: 0.0,
            ecart = doc.getDouble("ecart") ?: 0.0,
            notes = doc.getString("notes").orEmpty()
        )
    }

    companion object {
        private const val TAG = "CloudPosSyncManager"
    }
}
