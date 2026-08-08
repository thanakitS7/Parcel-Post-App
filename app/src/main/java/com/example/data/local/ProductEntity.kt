package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SyncStatus {
    SYNCED,
    PENDING_UPLOAD,
    PENDING_DELETE,
    FAILED
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String,
    val name: String = "",
    val category: String = "General",
    val price: Double = 0.0,
    val quantity: Int = 1,
    val scannedAt: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD,
    val firebaseDocId: String? = null,
    val notes: String? = null,
    val batchId: String? = null,
    val displayTime: String? = null,
    val lat: Double = 16.4935435,
    val lng: Double = 102.8893672,
    val shop: String? = null,
    val thpStatus: String = "accepted",
    val user: String? = null
)
