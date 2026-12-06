package com.casaceram.depot.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "stores")
data class StoreEntity(
    @PrimaryKey val id: String,
    val name: String,
    val managerName: String,
    val colorHex: String,
    val sortOrder: Int
)

@Entity(
    tableName = "bons_achat",
    indices = [Index("storeId"), Index("bonDate"), Index("pickupDate")]
)
data class BonAchatEntity(
    @PrimaryKey val id: String,
    val storeId: String,
    val montant: Double,
    val bonDate: String,
    val pickupDate: String,
    val reference: String,
    val clientName: String,
    val deliveryStatus: String,
    val note: String,
    val photoPath: String?,
    val createdAt: Long
)

@Entity(
    tableName = "caisse_adjustments",
    indices = [Index("storeId"), Index("entryDate")]
)
data class CaisseAdjustmentEntity(
    @PrimaryKey val id: String,
    val storeId: String,
    val entryDate: String,
    val direction: String,
    val category: String,
    val montant: Double,
    val note: String,
    val createdAt: Long
)

@Entity(tableName = "depot_meta")
data class DepotMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface DepotDao {
    @Query("SELECT * FROM stores ORDER BY sortOrder ASC, name ASC")
    fun observeStores(): Flow<List<StoreEntity>>

    @Query("SELECT * FROM stores ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllStoresOnce(): List<StoreEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStore(entity: StoreEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStores(entities: List<StoreEntity>)

    @Query("DELETE FROM stores WHERE id = :storeId")
    suspend fun deleteStore(storeId: String)

    @Query("SELECT * FROM bons_achat ORDER BY bonDate DESC, createdAt DESC")
    fun observeAllBons(): Flow<List<BonAchatEntity>>

    @Query("SELECT * FROM bons_achat ORDER BY bonDate DESC, createdAt DESC")
    suspend fun getAllBonsOnce(): List<BonAchatEntity>

    @Query("SELECT * FROM bons_achat WHERE id = :id LIMIT 1")
    suspend fun getBonById(id: String): BonAchatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBon(entity: BonAchatEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBons(entities: List<BonAchatEntity>)

    @Query("DELETE FROM bons_achat WHERE id = :id")
    suspend fun deleteBon(id: String)

    @Query("DELETE FROM bons_achat")
    suspend fun clearBons()

    @Query("SELECT * FROM caisse_adjustments ORDER BY entryDate DESC, createdAt DESC")
    fun observeAllAdjustments(): Flow<List<CaisseAdjustmentEntity>>

    @Query("SELECT * FROM caisse_adjustments ORDER BY entryDate DESC, createdAt DESC")
    suspend fun getAllAdjustmentsOnce(): List<CaisseAdjustmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdjustment(entity: CaisseAdjustmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdjustments(entities: List<CaisseAdjustmentEntity>)

    @Query("DELETE FROM caisse_adjustments WHERE id = :id")
    suspend fun deleteAdjustment(id: String)

    @Query("DELETE FROM caisse_adjustments")
    suspend fun clearAdjustments()

    @Query("DELETE FROM stores")
    suspend fun clearStores()

    @Query("SELECT * FROM depot_meta")
    fun observeMeta(): Flow<List<DepotMetaEntity>>

    @Query("SELECT value FROM depot_meta WHERE `key` = :key LIMIT 1")
    suspend fun getMeta(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setMeta(entity: DepotMetaEntity)
}

@Database(
    entities = [
        StoreEntity::class,
        BonAchatEntity::class,
        CaisseAdjustmentEntity::class,
        DepotMetaEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DepotDatabase : RoomDatabase() {
    abstract fun depotDao(): DepotDao

    companion object {
        @Volatile
        private var INSTANCE: DepotDatabase? = null

        fun getInstance(context: Context): DepotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DepotDatabase::class.java,
                    "depot_caisse_private.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

fun StoreEntity.toModel() = StoreInfo(id, name, managerName, colorHex, sortOrder)
fun StoreInfo.toEntity() = StoreEntity(id, name, managerName, colorHex, sortOrder)

fun BonAchatEntity.toModel() = BonAchat(
    id = id,
    storeId = storeId,
    montant = montant,
    bonDate = bonDate,
    pickupDate = pickupDate,
    reference = reference,
    clientName = clientName,
    deliveryStatus = deliveryStatus,
    note = note,
    photoPath = photoPath,
    createdAt = createdAt
)

fun BonAchat.toEntity() = BonAchatEntity(
    id = id,
    storeId = storeId,
    montant = round2(montant),
    bonDate = bonDate,
    pickupDate = pickupDate,
    reference = reference.trim(),
    clientName = clientName.trim(),
    deliveryStatus = deliveryStatus,
    note = note.trim(),
    photoPath = photoPath,
    createdAt = createdAt
)

fun CaisseAdjustmentEntity.toModel() = CaisseAdjustment(
    id = id,
    storeId = storeId,
    entryDate = entryDate,
    direction = direction,
    category = category,
    montant = montant,
    note = note,
    createdAt = createdAt
)

fun CaisseAdjustment.toEntity() = CaisseAdjustmentEntity(
    id = id,
    storeId = storeId,
    entryDate = entryDate,
    direction = direction,
    category = category,
    montant = round2(montant),
    note = note.trim(),
    createdAt = createdAt
)
