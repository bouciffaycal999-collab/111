package com.casaceram.fournisseurs.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.casaceram.fournisseurs.data.FournisseurRepository
import com.casaceram.fournisseurs.data.PrivateAppSettings
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.SupplierOperationReceipt
import com.casaceram.fournisseurs.util.SupplierDocuments
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class UiBannerMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isError: Boolean = false
)

class FournisseursViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FournisseurRepository(application)

    val suppliers: StateFlow<List<Supplier>> = repository.suppliersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<SupplierMovement>> = repository.movementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<PrivateAppSettings> = repository.settingsFlow

    private val _isLocked = MutableStateFlow(repository.settingsFlow.value.pinEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lastReceipt = MutableStateFlow<SupplierOperationReceipt?>(null)
    val lastReceipt: StateFlow<SupplierOperationReceipt?> = _lastReceipt.asStateFlow()

    private val _banner = MutableStateFlow<UiBannerMessage?>(null)
    val banner: StateFlow<UiBannerMessage?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    private fun showBanner(text: String, isError: Boolean = false) {
        _banner.value = UiBannerMessage(text = text, isError = isError)
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = repository.verifyPin(pin)
        if (ok) _isLocked.value = false
        return ok
    }

    fun lockNow() {
        if (settings.value.pinEnabled) {
            _isLocked.value = true
        }
    }

    fun enablePin(pin4: String) {
        repository.enablePin(pin4)
        showBanner("Code PIN privé activé ✓")
    }

    fun disablePin() {
        repository.disablePin()
        _isLocked.value = false
        showBanner("Code PIN désactivé")
    }

    fun updateSettings(next: PrivateAppSettings) {
        repository.updateSettings(next)
        showBanner("Paramètres enregistrés ✓")
    }

    fun saveSupplier(supplier: Supplier) {
        viewModelScope.launch {
            repository.upsertSupplier(supplier)
            showBanner("Fournisseur « ${supplier.nom} » enregistré ✓")
        }
    }

    fun deleteSupplier(supplierId: String) {
        viewModelScope.launch {
            repository.deleteSupplier(supplierId)
            showBanner("Fournisseur supprimé")
        }
    }

    fun recordVersement(supplierId: String, amount: Double, motif: String, blRef: String?) {
        viewModelScope.launch {
            val receipt = repository.recordVersement(supplierId, amount, motif, blRef)
            if (receipt != null) {
                _lastReceipt.value = receipt
            } else {
                showBanner("Erreur lors de l'enregistrement du versement", isError = true)
            }
        }
    }

    fun recordChargement(
        supplierId: String,
        amount: Double,
        motif: String,
        blRef: String?,
        paidNow: Double,
        photoUri: Uri? = null
    ) {
        viewModelScope.launch {
            val receipt = repository.recordChargement(supplierId, amount, motif, blRef, paidNow, photoUri)
            if (receipt != null) {
                _lastReceipt.value = receipt
            } else {
                showBanner("Erreur lors de l'enregistrement du chargement", isError = true)
            }
        }
    }

    fun deleteMovement(movementId: String) {
        viewModelScope.launch {
            repository.deleteMovement(movementId)
            showBanner("Mouvement supprimé et solde recalculé ✓")
        }
    }

    fun dismissReceipt() {
        _lastReceipt.value = null
    }

    fun shareExistingMovementReceipt(
        supplier: Supplier,
        movement: SupplierMovement,
        balanceAfter: Double,
        targetPhone: String? = null
    ) {
        viewModelScope.launch {
            val receipt = repository.regenerateReceiptPngForMovement(supplier, movement, balanceAfter)
            val path = receipt.receiptPngPath
            if (!path.isNullOrBlank()) {
                val f = File(path)
                if (f.exists()) {
                    val phone = targetPhone?.takeIf { it.isNotBlank() }
                        ?: supplier.primaryPhone().ifBlank { settings.value.ownerWhatsAppPhone }
                    SupplierDocuments.shareReceiptPngToWhatsApp(getApplication(), f, phone, receipt)
                }
            }
        }
    }

    fun downloadCumulativePdf(filterSupplierId: String? = null) {
        viewModelScope.launch {
            val pdf = repository.generateCumulativePdf(filterSupplierId)
            if (pdf != null && pdf.exists()) {
                SupplierDocuments.shareOrOpenFile(
                    context = getApplication(),
                    file = pdf,
                    mimeType = "application/pdf",
                    chooserTitle = "Relevé PDF Fournisseurs"
                )
            } else {
                showBanner("Impossible de générer le PDF", isError = true)
            }
        }
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            runCatching { repository.exportBackupFile() }
                .onSuccess { file ->
                    showBanner("Sauvegarde créée : ${file.name}")
                    SupplierDocuments.shareOrOpenFile(
                        context = getApplication(),
                        file = file,
                        mimeType = "application/json",
                        chooserTitle = "Sauvegarde Fournisseurs (.json)"
                    )
                }
                .onFailure {
                    showBanner("Échec export sauvegarde : ${it.message}", isError = true)
                }
        }
    }

    fun importBackupFromUri(uri: Uri, replaceAll: Boolean) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: throw IllegalStateException("Fichier illisible")
                }
                repository.importBackupJson(raw, replaceAll)
            }.onSuccess { summary ->
                if (summary.suppliersImported == 0 && summary.movementsImported == 0) {
                    showBanner("Aucun fournisseur trouvé dans ce fichier JSON", isError = true)
                } else {
                    showBanner("Importé : ${summary.suppliersImported} fournisseur(s), ${summary.movementsImported} mouvement(s) ✓")
                }
            }.onFailure {
                showBanner("Erreur import JSON : ${it.message}", isError = true)
            }
        }
    }
}
