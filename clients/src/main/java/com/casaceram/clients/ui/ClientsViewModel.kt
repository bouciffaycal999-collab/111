package com.casaceram.clients.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.casaceram.clients.data.ClientAppSettings
import com.casaceram.clients.data.ClientCreditRepository
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.ClientOperationSummary
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.util.ClientPrintAndPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ClientBannerMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isError: Boolean = false
)

class ClientsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ClientCreditRepository(application)

    val clients: StateFlow<List<CreditClient>> = repository.clientsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<ClientMovement>> = repository.movementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<ClientAppSettings> = repository.settingsFlow

    private val _isLocked = MutableStateFlow(repository.settingsFlow.value.pinEnabled)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lastOperation = MutableStateFlow<ClientOperationSummary?>(null)
    val lastOperation: StateFlow<ClientOperationSummary?> = _lastOperation.asStateFlow()

    private val _banner = MutableStateFlow<ClientBannerMessage?>(null)
    val banner: StateFlow<ClientBannerMessage?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    private fun showBanner(text: String, isError: Boolean = false) {
        _banner.value = ClientBannerMessage(text = text, isError = isError)
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = repository.verifyPin(pin)
        if (ok) _isLocked.value = false
        return ok
    }

    fun lockNow() {
        if (settings.value.pinEnabled) _isLocked.value = true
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

    fun updateSettings(next: ClientAppSettings) {
        repository.updateSettings(next)
        showBanner("Paramètres enregistrés ✓")
    }

    fun saveClient(client: CreditClient) {
        viewModelScope.launch {
            repository.upsertClient(client)
            showBanner("Client « ${client.nom} » enregistré ✓")
        }
    }

    fun deleteClient(clientId: String) {
        viewModelScope.launch {
            repository.deleteClient(clientId)
            showBanner("Client supprimé")
        }
    }

    fun recordVersement(
        clientId: String,
        amount: Double,
        motif: String,
        bonRef: String?,
        photoUri: Uri? = null
    ) {
        viewModelScope.launch {
            val summary = repository.recordVersement(clientId, amount, motif, bonRef, photoUri)
            if (summary != null) {
                _lastOperation.value = summary
            } else {
                showBanner("Erreur lors de l'enregistrement du versement", isError = true)
            }
        }
    }

    fun recordBonMarchandise(
        clientId: String,
        amount: Double,
        motif: String,
        bonRef: String?,
        paidNow: Double,
        photoUri: Uri? = null
    ) {
        viewModelScope.launch {
            val summary = repository.recordBonMarchandise(clientId, amount, motif, bonRef, paidNow, photoUri)
            if (summary != null) {
                _lastOperation.value = summary
            } else {
                showBanner("Erreur lors de l'enregistrement du bon", isError = true)
            }
        }
    }

    fun deleteMovement(movementId: String) {
        viewModelScope.launch {
            repository.deleteMovement(movementId)
            showBanner("Mouvement supprimé et solde recalculé ✓")
        }
    }

    fun dismissOperationSummary() {
        _lastOperation.value = null
    }

    fun exportBackupJson() {
        viewModelScope.launch {
            runCatching { repository.exportBackupFile() }
                .onSuccess { file ->
                    showBanner("Sauvegarde créée : ${file.name}")
                    ClientPrintAndPhotos.shareBackupFile(getApplication(), file)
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
                if (summary.clientsImported == 0 && summary.movementsImported == 0) {
                    showBanner("Aucun client trouvé dans ce fichier JSON", isError = true)
                } else {
                    showBanner("Importé : ${summary.clientsImported} client(s), ${summary.movementsImported} mouvement(s) ✓")
                }
            }.onFailure {
                showBanner("Erreur import JSON : ${it.message}", isError = true)
            }
        }
    }
}
