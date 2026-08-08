package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.ProductEntity
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.HashMap

data class UserProfile(
    val username: String,
    val empId: String,
    val firstName: String,
    val lastName: String,
    val workplace: String,
    val allowedShops: List<String>,
    val status: String
)

class FirebaseSyncManager(private val context: Context) {

    private val tag = "FirebaseSyncManager"

    private val isFirebaseConfigured: Boolean
        get() = try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }

    private val firestore: FirebaseFirestore?
        get() = if (isFirebaseConfigured) {
            try {
                FirebaseFirestore.getInstance()
            } catch (e: Exception) {
                Log.w(tag, "FirebaseFirestore instance error: ${e.message}")
                null
            }
        } else null

    /**
     * Authenticate against Firestore "Users" collection.
     * Documents are keyed by Username (or queried by Username / EmpId).
     */
    suspend fun authenticateUser(usernameInput: String, passwordInput: String): Result<UserProfile> {
        val db = firestore ?: return Result.failure(Exception("FirebaseFirestore ไม่พร้อมใช้งาน"))

        return try {
            val queryDoc = db.collection("Users").document(usernameInput.trim()).get().await()

            val userDoc = if (queryDoc.exists()) {
                queryDoc
            } else {
                // Try query by Username field or EmpId field
                val queryByUsername = db.collection("Users")
                    .whereEqualTo("Username", usernameInput.trim())
                    .get().await()

                if (!queryByUsername.isEmpty) {
                    queryByUsername.documents.first()
                } else {
                    val queryByEmpId = db.collection("Users")
                        .whereEqualTo("EmpId", usernameInput.trim())
                        .get().await()
                    if (!queryByEmpId.isEmpty) queryByEmpId.documents.first() else null
                }
            }

            if (userDoc == null || !userDoc.exists()) {
                return Result.failure(Exception("ไม่พบชื่อผู้ใช้งานนี้ในระบบ"))
            }

            fun getDocString(field: String): String? {
                val raw = userDoc.get(field) ?: return null
                return when (raw) {
                    is String -> raw
                    is List<*> -> raw.joinToString(", ")
                    else -> raw.toString()
                }
            }

            val dbPassword = getDocString("Password") ?: ""
            if (dbPassword != passwordInput) {
                return Result.failure(Exception("รหัสผ่านไม่ถูกต้อง"))
            }

            val rawAllowedShops = userDoc.get("AllowedShops")
            val shopList: List<String> = when (rawAllowedShops) {
                is List<*> -> rawAllowedShops.mapNotNull { it?.toString()?.trim() }.filter { it.isNotBlank() }
                is String -> rawAllowedShops.split(",").map { it.trim() }.filter { it.isNotBlank() }
                else -> emptyList()
            }

            val workplaceVal = getDocString("Workplace") ?: "ร้านโชเป้"
            val combinedShops = (shopList + workplaceVal).distinct().filter { it.isNotBlank() }

            val profile = UserProfile(
                username = getDocString("Username") ?: usernameInput,
                empId = getDocString("EmpId") ?: "",
                firstName = getDocString("FirstName") ?: "",
                lastName = getDocString("LastName") ?: "",
                workplace = workplaceVal,
                allowedShops = if (combinedShops.isNotEmpty()) combinedShops else listOf(workplaceVal),
                status = getDocString("Status") ?: "อนุมัติแล้ว"
            )

            Result.success(profile)
        } catch (e: Exception) {
            Log.e(tag, "Auth error: ${e.message}")
            Result.failure(Exception("เชื่อมต่อฐานข้อมูลล้มเหลว: ${e.localizedMessage}"))
        }
    }

    /**
     * Fetch available shops from Settings collection if present.
     */
    suspend fun fetchShopsFromSettings(): List<String> {
        val db = firestore ?: return emptyList()
        return try {
            val snapshot = db.collection("Settings").get().await()
            val shopsList = mutableListOf<String>()
            for (doc in snapshot.documents) {
                val shops = doc.get("shops") as? List<*>
                shops?.forEach { shop ->
                    if (shop is String && shop.isNotBlank()) {
                        shopsList.add(shop)
                    }
                }
            }
            shopsList.distinct()
        } catch (e: Exception) {
            Log.e(tag, "Fetch shops error: ${e.message}")
            emptyList()
        }
    }

    /**
     * Helper to format timeMillis into Thai BE format e.g. "3/8/2569 10:53:25"
     */
    private fun formatThaiDisplayTime(timeMillis: Long): String {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = timeMillis
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val yearBE = cal.get(java.util.Calendar.YEAR) + 543
        val hour = String.format("%02d", cal.get(java.util.Calendar.HOUR_OF_DAY))
        val min = String.format("%02d", cal.get(java.util.Calendar.MINUTE))
        val sec = String.format("%02d", cal.get(java.util.Calendar.SECOND))
        return "$day/$month/$yearBE $hour:$min:$sec"
    }

    /**
     * Uploads a scanned parcel log to Firebase Firestore collection "Data_Logs".
     */
    suspend fun uploadProduct(product: ProductEntity): String? {
        val db = firestore ?: return null

        return try {
            val displayTimeFormatted = if (!product.displayTime.isNullOrBlank()) {
                product.displayTime
            } else {
                formatThaiDisplayTime(product.scannedAt)
            }

            val batchIdVal = if (!product.batchId.isNullOrBlank()) {
                product.batchId
            } else {
                product.scannedAt.toString()
            }

            val latVal = if (product.lat != 0.0) product.lat else 16.4935435
            val lngVal = if (product.lng != 0.0) product.lng else 102.8893672
            val mapLinkVal = "https://www.google.com/maps?q=$latVal,$lngVal"

            val shopVal = when {
                !product.shop.isNullOrBlank() -> product.shop
                product.category.isNotBlank() && product.category != "General" -> product.category
                else -> "ร้านโชเป้"
            }

            val userVal = when {
                !product.user.isNullOrBlank() -> product.user
                else -> "chawalit.bu"
            }

            val thpStatusVal = if (!product.thpStatus.isNullOrBlank()) product.thpStatus else "accepted"

            val productData = HashMap<String, Any?>().apply {
                put("barcode", product.barcode)
                put("batchId", batchIdVal)
                put("displayTime", displayTimeFormatted)
                put("lat", latVal)
                put("lng", lngVal)
                put("mapLink", mapLinkVal)
                put("shop", shopVal)
                put("thpStatus", thpStatusVal)
                put("timestamp", com.google.firebase.Timestamp(java.util.Date(product.scannedAt)))
                put("user", userVal)
            }

            val existingDocId = product.firebaseDocId
            val docRef = if (!existingDocId.isNullOrBlank()) {
                db.collection("Data_Logs").document(existingDocId)
            } else {
                db.collection("Data_Logs").document()
            }

            docRef.set(productData, SetOptions.merge()).await()
            Log.d(tag, "Uploaded parcel log to Data_Logs ID: ${docRef.id}")
            docRef.id
        } catch (e: Exception) {
            Log.e(tag, "Failed to upload to Data_Logs: ${e.message}")
            null
        }
    }

    /**
     * Deletes a parcel log from Data_Logs.
     */
    suspend fun deleteProduct(docId: String): Boolean {
        val db = firestore ?: return false
        return try {
            db.collection("Data_Logs").document(docId).delete().await()
            Log.d(tag, "Deleted document $docId from Data_Logs")
            true
        } catch (e: Exception) {
            Log.e(tag, "Failed to delete from Data_Logs: ${e.message}")
            false
        }
    }
}

