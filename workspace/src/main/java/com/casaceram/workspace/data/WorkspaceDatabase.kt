package com.casaceram.workspace.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "stores")
data class StoreEntity(
  @PrimaryKey val id: String,
  val name: String,
  val managerOrNote: String = "",
  val colorTag: String = "terracotta",
  val createdAt: String = ""
)

@Entity(
  tableName = "bons_achat",
  foreignKeys = [
    ForeignKey(
      entity = StoreEntity::class,
      parentColumns = ["id"],
      childColumns = ["storeId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("storeId"), Index("bonDate"), Index("pickupDate")]
)
data class BonAchatEntity(
  @PrimaryKey val id: String,
  val storeId: String,
  val amount: Double,
  val bonDate: String,
  val pickupDate: String,
  val bonRef: String = "",
  val clientName: String = "",
  val deliveryStatus: String = DeliveryStatus.COMPLETE,
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = "",
  val updatedAt: String = ""
)

@Entity(
  tableName = "caisse_adjustments",
  foreignKeys = [
    ForeignKey(
      entity = StoreEntity::class,
      parentColumns = ["id"],
      childColumns = ["storeId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("storeId"), Index("dateKey")]
)
data class CaisseAdjustmentEntity(
  @PrimaryKey val id: String,
  val storeId: String,
  val dateKey: String,
  val direction: String,
  val amount: Double,
  val reason: String,
  val note: String = "",
  val createdAt: String = ""
)

@Entity(tableName = "credit_clients")
data class CreditClientEntity(
  @PrimaryKey val id: String,
  val nom: String,
  val chantierOuProjet: String = "",
  val telephone: String = "",
  val telephoneLabel: String = "",
  val telephone2: String = "",
  val telephone2Label: String = "",
  val telephone3: String = "",
  val telephone3Label: String = "",
  val adresse: String = "",
  val notes: String = "",
  val soldeCredit: Double = 0.0,
  val totalMarchandise: Double = 0.0,
  val lastMovementAt: String = "",
  val createdAt: String = ""
)

@Entity(
  tableName = "client_movements",
  foreignKeys = [
    ForeignKey(
      entity = CreditClientEntity::class,
      parentColumns = ["id"],
      childColumns = ["clientId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("clientId"), Index("createdAt")]
)
data class ClientMovementEntity(
  @PrimaryKey val id: String,
  val clientId: String,
  val type: String,
  val amount: Double,
  val paidNow: Double = 0.0,
  val bonRef: String = "",
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = ""
)

@Entity(tableName = "suppliers")
data class SupplierEntity(
  @PrimaryKey val id: String,
  val nom: String,
  val usineRepresentee: String = "",
  val telephone: String = "",
  val telephoneLabel: String = "",
  val telephone2: String = "",
  val telephone2Label: String = "",
  val telephone3: String = "",
  val telephone3Label: String = "",
  val adresse: String = "",
  val notes: String = "",
  val soldeDette: Double = 0.0,
  val totalAchats: Double = 0.0,
  val lastMovementAt: String = "",
  val createdAt: String = ""
)

@Entity(
  tableName = "supplier_movements",
  foreignKeys = [
    ForeignKey(
      entity = SupplierEntity::class,
      parentColumns = ["id"],
      childColumns = ["supplierId"],
      onDelete = ForeignKey.CASCADE
    )
  ],
  indices = [Index("supplierId"), Index("createdAt")]
)
data class SupplierMovementEntity(
  @PrimaryKey val id: String,
  val supplierId: String,
  val type: String,
  val amount: Double,
  val paidNow: Double = 0.0,
  val reference: String = "",
  val note: String = "",
  val photoPath: String = "",
  val createdAt: String = ""
)

@Entity(tableName = "delivery_notes", indices = [Index("isDelivered"), Index("createdAt")])
data class DeliveryNoteEntity(
  @PrimaryKey val id: String,
  val clientName: String,
  val phone: String = "",
  val address: String = "",
  val remainingItems: String,
  val note: String = "",
  val isDelivered: Boolean = false,
  val createdAt: String = "",
  val deliveredAt: String = ""
)

@Entity(tableName = "workspace_meta")
data class WorkspaceMetaEntity(
  @PrimaryKey val key: String,
  val value: String
)

@Dao
interface WorkspaceDao {
  // Stores & Caisse
  @Query("SELECT * FROM stores ORDER BY createdAt ASC")
  fun observeStores(): Flow<List<StoreEntity>>

  @Query("SELECT * FROM stores ORDER BY createdAt ASC")
  suspend fun getAllStores(): List<StoreEntity>

  @Upsert
  suspend fun upsertStore(store: StoreEntity)

  @Query("DELETE FROM stores WHERE id = :id")
  suspend fun deleteStoreById(id: String)

  @Query("SELECT * FROM bons_achat ORDER BY bonDate DESC, createdAt DESC")
  fun observeAllBons(): Flow<List<BonAchatEntity>>

  @Query("SELECT * FROM bons_achat ORDER BY bonDate DESC, createdAt DESC")
  suspend fun getAllBons(): List<BonAchatEntity>

  @Query("SELECT * FROM bons_achat WHERE id = :id LIMIT 1")
  suspend fun getBonById(id: String): BonAchatEntity?

  @Query("SELECT photoPath FROM bons_achat WHERE storeId = :storeId AND photoPath != ''")
  suspend fun getBonPhotosForStore(storeId: String): List<String>

  @Upsert
  suspend fun upsertBon(bon: BonAchatEntity)

  @Query("DELETE FROM bons_achat WHERE id = :id")
  suspend fun deleteBonById(id: String)

  @Query("SELECT * FROM caisse_adjustments ORDER BY dateKey DESC, createdAt DESC")
  fun observeAllAdjustments(): Flow<List<CaisseAdjustmentEntity>>

  @Query("SELECT * FROM caisse_adjustments ORDER BY dateKey DESC, createdAt DESC")
  suspend fun getAllAdjustments(): List<CaisseAdjustmentEntity>

  @Upsert
  suspend fun upsertAdjustment(adj: CaisseAdjustmentEntity)

  @Query("DELETE FROM caisse_adjustments WHERE id = :id")
  suspend fun deleteAdjustmentById(id: String)

  // Clients Crédit
  @Query("SELECT * FROM credit_clients ORDER BY nom COLLATE NOCASE ASC")
  fun observeClients(): Flow<List<CreditClientEntity>>

  @Query("SELECT * FROM credit_clients ORDER BY nom COLLATE NOCASE ASC")
  suspend fun getAllClients(): List<CreditClientEntity>

  @Query("SELECT * FROM credit_clients WHERE id = :id LIMIT 1")
  suspend fun getClientById(id: String): CreditClientEntity?

  @Upsert
  suspend fun upsertClient(client: CreditClientEntity)

  @Query("DELETE FROM credit_clients WHERE id = :id")
  suspend fun deleteClientById(id: String)

  @Query("SELECT * FROM client_movements ORDER BY createdAt DESC")
  fun observeAllClientMovements(): Flow<List<ClientMovementEntity>>

  @Query("SELECT * FROM client_movements ORDER BY createdAt ASC")
  suspend fun getAllClientMovements(): List<ClientMovementEntity>

  @Query("SELECT * FROM client_movements WHERE clientId = :clientId ORDER BY createdAt ASC")
  suspend fun getClientMovementsFor(clientId: String): List<ClientMovementEntity>

  @Query("SELECT * FROM client_movements WHERE id = :id LIMIT 1")
  suspend fun getClientMovementById(id: String): ClientMovementEntity?

  @Upsert
  suspend fun upsertClientMovement(movement: ClientMovementEntity)

  @Query("DELETE FROM client_movements WHERE id = :id")
  suspend fun deleteClientMovementById(id: String)

  // Fournisseurs
  @Query("SELECT * FROM suppliers ORDER BY nom COLLATE NOCASE ASC")
  fun observeSuppliers(): Flow<List<SupplierEntity>>

  @Query("SELECT * FROM suppliers ORDER BY nom COLLATE NOCASE ASC")
  suspend fun getAllSuppliers(): List<SupplierEntity>

  @Query("SELECT * FROM suppliers WHERE id = :id LIMIT 1")
  suspend fun getSupplierById(id: String): SupplierEntity?

  @Upsert
  suspend fun upsertSupplier(supplier: SupplierEntity)

  @Query("DELETE FROM suppliers WHERE id = :id")
  suspend fun deleteSupplierById(id: String)

  @Query("SELECT * FROM supplier_movements ORDER BY createdAt DESC")
  fun observeAllSupplierMovements(): Flow<List<SupplierMovementEntity>>

  @Query("SELECT * FROM supplier_movements ORDER BY createdAt ASC")
  suspend fun getAllSupplierMovements(): List<SupplierMovementEntity>

  @Query("SELECT * FROM supplier_movements WHERE supplierId = :supplierId ORDER BY createdAt ASC")
  suspend fun getSupplierMovementsFor(supplierId: String): List<SupplierMovementEntity>

  @Query("SELECT * FROM supplier_movements WHERE id = :id LIMIT 1")
  suspend fun getSupplierMovementById(id: String): SupplierMovementEntity?

  @Upsert
  suspend fun upsertSupplierMovement(movement: SupplierMovementEntity)

  @Query("DELETE FROM supplier_movements WHERE id = :id")
  suspend fun deleteSupplierMovementById(id: String)

  // Reste à Livrer (Delivery Notes)
  @Query("SELECT * FROM delivery_notes ORDER BY isDelivered ASC, createdAt DESC")
  fun observeDeliveryNotes(): Flow<List<DeliveryNoteEntity>>

  @Query("SELECT * FROM delivery_notes ORDER BY createdAt DESC")
  suspend fun getAllDeliveryNotes(): List<DeliveryNoteEntity>

  @Query("SELECT * FROM delivery_notes WHERE id = :id LIMIT 1")
  suspend fun getDeliveryNoteById(id: String): DeliveryNoteEntity?

  @Upsert
  suspend fun upsertDeliveryNote(note: DeliveryNoteEntity)

  @Query("DELETE FROM delivery_notes WHERE id = :id")
  suspend fun deleteDeliveryNoteById(id: String)

  // Meta / Settings
  @Query("SELECT * FROM workspace_meta")
  fun observeAllMeta(): Flow<List<WorkspaceMetaEntity>>

  @Query("SELECT value FROM workspace_meta WHERE `key` = :key LIMIT 1")
  suspend fun getMeta(key: String): String?

  @Upsert
  suspend fun putMeta(meta: WorkspaceMetaEntity)

  @Query("DELETE FROM workspace_meta WHERE `key` = :key")
  suspend fun deleteMeta(key: String)
}

@Database(
  entities = [
    StoreEntity::class,
    BonAchatEntity::class,
    CaisseAdjustmentEntity::class,
    CreditClientEntity::class,
    ClientMovementEntity::class,
    SupplierEntity::class,
    SupplierMovementEntity::class,
    DeliveryNoteEntity::class,
    WorkspaceMetaEntity::class
  ],
  version = 2,
  exportSchema = false
)
abstract class WorkspaceDatabase : RoomDatabase() {
  abstract fun dao(): WorkspaceDao

  companion object {
    @Volatile private var instance: WorkspaceDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `delivery_notes` (
            `id` TEXT NOT NULL,
            `clientName` TEXT NOT NULL,
            `phone` TEXT NOT NULL DEFAULT '',
            `address` TEXT NOT NULL DEFAULT '',
            `remainingItems` TEXT NOT NULL,
            `note` TEXT NOT NULL DEFAULT '',
            `isDelivered` INTEGER NOT NULL DEFAULT 0,
            `createdAt` TEXT NOT NULL DEFAULT '',
            `deliveredAt` TEXT NOT NULL DEFAULT '',
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_delivery_notes_isDelivered` ON `delivery_notes` (`isDelivered`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_delivery_notes_createdAt` ON `delivery_notes` (`createdAt`)")
      }
    }

    fun get(context: Context): WorkspaceDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          WorkspaceDatabase::class.java,
          "workspace_private.db"
        ).addMigrations(MIGRATION_1_2).build().also { instance = it }
      }
  }
}

// ── Entity <-> Domain Mappers ───────────────────────────────────────────────

fun StoreEntity.toModel() = StoreInfo(id, name, managerOrNote, colorTag, createdAt)
fun StoreInfo.toEntity() = StoreEntity(id, name, managerOrNote, colorTag, createdAt)

fun BonAchatEntity.toModel() = BonAchat(
  id, storeId, amount, bonDate, pickupDate, bonRef, clientName,
  deliveryStatus, note, photoPath, createdAt, updatedAt
)

fun BonAchat.toEntity() = BonAchatEntity(
  id, storeId, amount, bonDate, pickupDate, bonRef, clientName,
  deliveryStatus, note, photoPath, createdAt, updatedAt
)

fun CaisseAdjustmentEntity.toModel() =
  CaisseAdjustment(id, storeId, dateKey, direction, amount, reason, note, createdAt)

fun CaisseAdjustment.toEntity() =
  CaisseAdjustmentEntity(id, storeId, dateKey, direction, amount, reason, note, createdAt)

fun CreditClientEntity.toModel() = CreditClient(
  id, nom, chantierOuProjet, telephone, telephoneLabel, telephone2, telephone2Label,
  telephone3, telephone3Label, adresse, notes, soldeCredit, totalMarchandise,
  lastMovementAt, createdAt
)

fun CreditClient.toEntity() = CreditClientEntity(
  id, nom, chantierOuProjet, telephone, telephoneLabel, telephone2, telephone2Label,
  telephone3, telephone3Label, adresse, notes, soldeCredit, totalMarchandise,
  lastMovementAt, createdAt
)

fun ClientMovementEntity.toModel() =
  ClientMovement(id, clientId, type, amount, paidNow, bonRef, note, photoPath, createdAt)

fun ClientMovement.toEntity() =
  ClientMovementEntity(id, clientId, type, amount, paidNow, bonRef, note, photoPath, createdAt)

fun SupplierEntity.toModel() = Supplier(
  id, nom, usineRepresentee, telephone, telephoneLabel, telephone2, telephone2Label,
  telephone3, telephone3Label, adresse, notes, soldeDette, totalAchats,
  lastMovementAt, createdAt
)

fun Supplier.toEntity() = SupplierEntity(
  id, nom, usineRepresentee, telephone, telephoneLabel, telephone2, telephone2Label,
  telephone3, telephone3Label, adresse, notes, soldeDette, totalAchats,
  lastMovementAt, createdAt
)

fun SupplierMovementEntity.toModel() =
  SupplierMovement(id, supplierId, type, amount, paidNow, reference, note, photoPath, createdAt)

fun SupplierMovement.toEntity() =
  SupplierMovementEntity(id, supplierId, type, amount, paidNow, reference, note, photoPath, createdAt)

fun DeliveryNoteEntity.toModel() =
  DeliveryNote(id, clientName, phone, address, remainingItems, note, isDelivered, createdAt, deliveredAt)

fun DeliveryNote.toEntity() =
  DeliveryNoteEntity(id, clientName, phone, address, remainingItems, note, isDelivered, createdAt, deliveredAt)
