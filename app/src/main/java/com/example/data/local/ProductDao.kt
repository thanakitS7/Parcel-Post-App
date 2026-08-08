package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE syncStatus != 'PENDING_DELETE' ORDER BY scannedAt DESC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE syncStatus IN ('PENDING_UPLOAD', 'PENDING_DELETE')")
    suspend fun getUnsyncedProducts(): List<ProductEntity>

    @Query("SELECT COUNT(*) FROM products WHERE syncStatus = 'PENDING_UPLOAD'")
    fun getPendingUploadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Query("UPDATE products SET syncStatus = :status, firebaseDocId = :docId WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, status: SyncStatus, docId: String? = null)

    @Query("UPDATE products SET syncStatus = 'PENDING_DELETE' WHERE id = :id")
    suspend fun markForDeletion(id: Long)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM products")
    suspend fun clearAll()
}
