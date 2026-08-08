package com.example.data.repository

import com.example.data.local.ProductDao
import com.example.data.local.ProductEntity
import com.example.data.local.SyncStatus
import com.example.data.remote.FirebaseSyncManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ProductRepository(
    private val productDao: ProductDao,
    private val firebaseSyncManager: FirebaseSyncManager
) {

    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val pendingUploadCount: Flow<Int> = productDao.getPendingUploadCount()

    suspend fun findProductByBarcode(barcode: String): ProductEntity? = withContext(Dispatchers.IO) {
        productDao.getProductByBarcode(barcode)
    }

    suspend fun saveProductEntity(
        product: ProductEntity,
        isOnline: Boolean = true
    ): ProductEntity = withContext(Dispatchers.IO) {
        val existing = productDao.getProductByBarcode(product.barcode)

        val productToSave = if (existing != null) {
            existing.copy(
                name = product.name.ifBlank { existing.name },
                category = product.category.ifBlank { existing.category },
                price = if (product.price > 0) product.price else existing.price,
                quantity = existing.quantity + product.quantity,
                scannedAt = product.scannedAt,
                notes = product.notes ?: existing.notes,
                batchId = product.batchId ?: existing.batchId,
                displayTime = product.displayTime ?: existing.displayTime,
                lat = product.lat,
                lng = product.lng,
                shop = product.shop ?: existing.shop,
                thpStatus = product.thpStatus,
                user = product.user ?: existing.user,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
        } else {
            product.copy(syncStatus = SyncStatus.PENDING_UPLOAD)
        }

        val id = if (productToSave.id == 0L) {
            productDao.insertProduct(productToSave)
        } else {
            productDao.updateProduct(productToSave)
            productToSave.id
        }

        val savedProduct = productToSave.copy(id = id)

        if (isOnline) {
            val docId = firebaseSyncManager.uploadProduct(savedProduct)
            if (docId != null) {
                productDao.updateSyncStatus(id, SyncStatus.SYNCED, docId)
                return@withContext savedProduct.copy(syncStatus = SyncStatus.SYNCED, firebaseDocId = docId)
            }
        }

        savedProduct
    }

    suspend fun saveProduct(
        barcode: String,
        name: String,
        category: String,
        price: Double,
        quantity: Int,
        notes: String? = null,
        isOnline: Boolean = true
    ): ProductEntity = withContext(Dispatchers.IO) {
        val nowMillis = System.currentTimeMillis()
        val entity = ProductEntity(
            barcode = barcode,
            name = name,
            category = category,
            price = price,
            quantity = quantity,
            scannedAt = nowMillis,
            notes = notes,
            batchId = nowMillis.toString(),
            shop = if (category.isNotBlank() && category != "General") category else "ร้านโชเป้",
            thpStatus = "accepted",
            user = "chawalit.bu"
        )
        saveProductEntity(entity, isOnline)
    }

    suspend fun updateProduct(product: ProductEntity, isOnline: Boolean = true) = withContext(Dispatchers.IO) {
        val updated = product.copy(syncStatus = SyncStatus.PENDING_UPLOAD)
        productDao.updateProduct(updated)

        if (isOnline) {
            val docId = firebaseSyncManager.uploadProduct(updated)
            if (docId != null) {
                productDao.updateSyncStatus(updated.id, SyncStatus.SYNCED, docId)
            }
        }
    }

    suspend fun deleteProduct(product: ProductEntity, isOnline: Boolean = true) = withContext(Dispatchers.IO) {
        if (product.firebaseDocId != null && isOnline) {
            val deletedRemote = firebaseSyncManager.deleteProduct(product.firebaseDocId)
            if (deletedRemote) {
                productDao.deletePermanently(product.id)
                return@withContext
            }
        }

        // Mark for deletion offline
        productDao.markForDeletion(product.id)
    }

    suspend fun syncPendingWithFirebase(): Int = withContext(Dispatchers.IO) {
        val unsyncedList = productDao.getUnsyncedProducts()
        var syncedCount = 0

        for (item in unsyncedList) {
            when (item.syncStatus) {
                SyncStatus.PENDING_UPLOAD, SyncStatus.FAILED -> {
                    val docId = firebaseSyncManager.uploadProduct(item)
                    if (docId != null) {
                        productDao.updateSyncStatus(item.id, SyncStatus.SYNCED, docId)
                        syncedCount++
                    } else {
                        productDao.updateSyncStatus(item.id, SyncStatus.FAILED, item.firebaseDocId)
                    }
                }
                SyncStatus.PENDING_DELETE -> {
                    if (item.firebaseDocId != null) {
                        val deletedRemote = firebaseSyncManager.deleteProduct(item.firebaseDocId)
                        if (deletedRemote) {
                            productDao.deletePermanently(item.id)
                            syncedCount++
                        }
                    } else {
                        productDao.deletePermanently(item.id)
                        syncedCount++
                    }
                }
                else -> {}
            }
        }

        syncedCount
    }

    suspend fun seedSampleProducts() = withContext(Dispatchers.IO) {
        // No sample products seeded upon app startup
    }
}
