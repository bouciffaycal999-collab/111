package com.casaceram.fournisseurs.data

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

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey val id: String,
    val nom: String,
    val contact: String,
    val tel: String,
    val adresse: String,
    val usineRepresentee: String,
    val soldeDette: Double,
    val totalAchats: Double
)

@Entity(tableName = "supplier_movements")
data class SupplierMovementEntity(
    @PrimaryKey val id: String,
    val supplierId: String,
    val date: String,
    val type: String,
    val montant: Double,
    val motif: String,
    val pieceJointeRef: String?,
    val auteur: String
)

fun Supplier.toEntity() = SupplierEntity(
    id = id,
    nom = nom,
    contact = contact,
    tel = tel,
    adresse = adresse,
    usineRepresentee = usineRepresentee,
    soldeDette = soldeDette,
    totalAchats = totalAchats
)

fun SupplierEntity.toModel() = Supplier(
    id = id,
    nom = nom,
    contact = contact,
    tel = tel,
    adresse = adresse,
    usineRepresentee = usineRepresentee,
    soldeDette = soldeDette,
    totalAchats = totalAchats
)

fun SupplierMovement.toEntity() = SupplierMovementEntity(
    id = id,
    supplierId = supplierId,
    date = date,
    type = type,
    montant = montant,
    motif = motif,
    pieceJointeRef = pieceJointeRef,
    auteur = auteur
)

fun SupplierMovementEntity.toModel() = SupplierMovement(
    id = id,
    supplierId = supplierId,
    date = date,
    type = type,
    montant = montant,
    motif = motif,
    pieceJointeRef = pieceJointeRef,
    auteur = auteur
)

@Dao
interface FournisseurDao {
    @Query("SELECT * FROM suppliers ORDER BY nom COLLATE NOCASE ASC")
    fun observeSuppliers(): Flow<List<SupplierEntity>>

    @Query("SELECT * FROM suppliers ORDER BY nom COLLATE NOCASE ASC")
    suspend fun getSuppliersSnapshot(): List<SupplierEntity>

    @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
    suspend fun getSupplierById(id: String): SupplierEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSupplier(supplier: SupplierEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSuppliers(suppliers: List<SupplierEntity>)

    @Query("DELETE FROM suppliers WHERE id = :id")
    suspend fun deleteSupplierById(id: String)

    @Query("DELETE FROM suppliers")
    suspend fun clearSuppliers()

    @Query("SELECT * FROM supplier_movements ORDER BY date DESC")
    fun observeMovements(): Flow<List<SupplierMovementEntity>>

    @Query("SELECT * FROM supplier_movements ORDER BY date DESC")
    suspend fun getMovementsSnapshot(): List<SupplierMovementEntity>

    @Query("SELECT * FROM supplier_movements WHERE id = :id LIMIT 1")
    suspend fun getMovementById(id: String): SupplierMovementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovement(movement: SupplierMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovements(movements: List<SupplierMovementEntity>)

    @Query("DELETE FROM supplier_movements WHERE id = :id")
    suspend fun deleteMovementById(id: String)

    @Query("DELETE FROM supplier_movements WHERE supplierId = :supplierId")
    suspend fun deleteMovementsBySupplier(supplierId: String)

    @Query("DELETE FROM supplier_movements")
    suspend fun clearMovements()
}

@Database(
    entities = [SupplierEntity::class, SupplierMovementEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FournisseurDatabase : RoomDatabase() {
    abstract fun dao(): FournisseurDao

    companion object {
        @Volatile
        private var INSTANCE: FournisseurDatabase? = null

        fun getInstance(context: Context): FournisseurDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FournisseurDatabase::class.java,
                    "fournisseurs_private.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
