package com.casaceram.clients.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "credit_clients")
data class CreditClientEntity(
    @PrimaryKey val id: String,
    val nom: String,
    val chantier: String,
    val contact: String,
    val tel: String,
    val contact2: String,
    val tel2: String,
    val contact3: String,
    val tel3: String,
    val soldeCredit: Double,
    val totalMarchandise: Double
)

@Entity(tableName = "client_movements")
data class ClientMovementEntity(
    @PrimaryKey val id: String,
    val clientId: String,
    val date: String,
    val type: String,
    val montant: Double,
    val motif: String,
    val bonRef: String?,
    val photoPath: String?,
    val auteur: String
)

fun CreditClient.toEntity() = CreditClientEntity(
    id = id,
    nom = nom,
    chantier = chantier,
    contact = contact,
    tel = tel,
    contact2 = contact2,
    tel2 = tel2,
    contact3 = contact3,
    tel3 = tel3,
    soldeCredit = soldeCredit,
    totalMarchandise = totalMarchandise
)

fun CreditClientEntity.toModel() = CreditClient(
    id = id,
    nom = nom,
    chantier = chantier,
    contact = contact,
    tel = tel,
    contact2 = contact2,
    tel2 = tel2,
    contact3 = contact3,
    tel3 = tel3,
    soldeCredit = soldeCredit,
    totalMarchandise = totalMarchandise
)

fun ClientMovement.toEntity() = ClientMovementEntity(
    id = id,
    clientId = clientId,
    date = date,
    type = type,
    montant = montant,
    motif = motif,
    bonRef = bonRef,
    photoPath = photoPath,
    auteur = auteur
)

fun ClientMovementEntity.toModel() = ClientMovement(
    id = id,
    clientId = clientId,
    date = date,
    type = type,
    montant = montant,
    motif = motif,
    bonRef = bonRef,
    photoPath = photoPath,
    auteur = auteur
)

@Dao
interface ClientCreditDao {
    @Query("SELECT * FROM credit_clients ORDER BY nom COLLATE NOCASE ASC")
    fun observeClients(): Flow<List<CreditClientEntity>>

    @Query("SELECT * FROM credit_clients ORDER BY nom COLLATE NOCASE ASC")
    suspend fun getClientsSnapshot(): List<CreditClientEntity>

    @Query("SELECT * FROM credit_clients WHERE id = :id LIMIT 1")
    suspend fun getClientById(id: String): CreditClientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClient(client: CreditClientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClients(clients: List<CreditClientEntity>)

    @Query("DELETE FROM credit_clients WHERE id = :id")
    suspend fun deleteClientById(id: String)

    @Query("DELETE FROM credit_clients")
    suspend fun clearClients()

    @Query("SELECT * FROM client_movements ORDER BY date DESC")
    fun observeMovements(): Flow<List<ClientMovementEntity>>

    @Query("SELECT * FROM client_movements ORDER BY date DESC")
    suspend fun getMovementsSnapshot(): List<ClientMovementEntity>

    @Query("SELECT * FROM client_movements WHERE id = :id LIMIT 1")
    suspend fun getMovementById(id: String): ClientMovementEntity?

    @Query("SELECT * FROM client_movements WHERE clientId = :clientId")
    suspend fun getMovementsForClient(clientId: String): List<ClientMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovement(movement: ClientMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovements(movements: List<ClientMovementEntity>)

    @Query("DELETE FROM client_movements WHERE id = :id")
    suspend fun deleteMovementById(id: String)

    @Query("DELETE FROM client_movements WHERE clientId = :clientId")
    suspend fun deleteMovementsByClient(clientId: String)

    @Query("DELETE FROM client_movements")
    suspend fun clearMovements()
}

@Database(
    entities = [CreditClientEntity::class, ClientMovementEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ClientCreditDatabase : RoomDatabase() {
    abstract fun dao(): ClientCreditDao

    companion object {
        @Volatile
        private var INSTANCE: ClientCreditDatabase? = null

        fun getInstance(context: Context): ClientCreditDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClientCreditDatabase::class.java,
                    "clients_credit_private.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
