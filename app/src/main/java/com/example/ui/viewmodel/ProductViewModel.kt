package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.ProductEntity
import com.example.data.remote.FirebaseSyncManager
import com.example.data.repository.ProductRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.util.SoundManager

class ProductViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val firebaseSyncManager = FirebaseSyncManager(application)
    private val repository = ProductRepository(db.productDao(), firebaseSyncManager)

    val allProducts: StateFlow<List<ProductEntity>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingSyncCount: StateFlow<Int> = repository.pendingUploadCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val isLoggedIn = MutableStateFlow(false)
    val isLoadingAuth = MutableStateFlow(false)
    val currentShop = MutableStateFlow("ร้านโชเป้")
    val currentUser = MutableStateFlow("Chawalit (EMP-01)")
    val currentUsername = MutableStateFlow("chawalit.bu")
    val userRole = MutableStateFlow("พนักงานรับส่งพัสดุ")
    val availableShops = MutableStateFlow(
        listOf(
            "ร้านโชเป้"
        )
    )

    fun loginWithFirebase(
        usernameInput: String,
        passwordInput: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            isLoadingAuth.value = true
            val result = firebaseSyncManager.authenticateUser(usernameInput, passwordInput)
            isLoadingAuth.value = false

            if (result.isSuccess) {
                val profile = result.getOrNull()
                if (profile != null) {
                    currentUsername.value = profile.username
                    val displayName = if (profile.firstName.isNotBlank()) "${profile.firstName} ${profile.lastName}".trim() else profile.username
                    currentUser.value = if (profile.empId.isNotBlank()) "$displayName (${profile.empId})" else displayName
                    currentShop.value = profile.workplace
                    userRole.value = if (profile.username.lowercase() == "admin") "ผู้ดูแลระบบ (Admin)" else "พนักงานรับส่งพัสดุ"

                    if (profile.allowedShops.isNotEmpty()) {
                        availableShops.value = profile.allowedShops
                    }
                    isLoggedIn.value = true
                    onResult(true, null)
                } else {
                    onResult(false, "เกิดข้อผิดพลาดในการอ่านข้อมูลผู้ใช้")
                }
            } else {
                // Fallback demo account login for convenience if offline/testing
                if (usernameInput.equals("admin", ignoreCase = true) && passwordInput == "1234") {
                    loginUser("ADMIN-01", "admin", "ร้านสาขาพระราม 9", "ผู้ดูแลระบบ (Admin)")
                    onResult(true, null)
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "เข้าสู่ระบบไม่สำเร็จ"
                    onResult(false, errorMsg)
                }
            }
        }
    }

    fun loginUser(empId: String, name: String, shop: String, role: String = "พนักงานรับส่งพัสดุ") {
        currentUsername.value = name.lowercase().trim()
        currentUser.value = "$name ($empId)"
        currentShop.value = shop
        userRole.value = role
        isLoggedIn.value = true
    }

    fun logoutUser() {
        isLoggedIn.value = false
    }

    val activeSessionParcels = MutableStateFlow<List<ProductEntity>>(emptyList())

    val dashStartDate = MutableStateFlow("")
    val dashEndDate = MutableStateFlow("")
    val dashShopFilter = MutableStateFlow("All")
    val dashUserFilter = MutableStateFlow("All")
    val dashKeyword = MutableStateFlow("")
    val selectedShopDetail = MutableStateFlow<String?>(null)

    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All")
    val isOnlineMode = MutableStateFlow(true)
    val isAutoSaveOnScan = MutableStateFlow(true)
    val isSyncing = MutableStateFlow(false)
    val lastScanMessage = MutableStateFlow<String?>(null)
    val scanErrorAlert = MutableStateFlow<String?>(null)
    val showCodeViewerModal = MutableStateFlow(false)
    val showShopSelectDialog = MutableStateFlow(false)
    val editingProduct = MutableStateFlow<ProductEntity?>(null)

    val filteredProducts: StateFlow<List<ProductEntity>> = combine(
        allProducts,
        searchQuery,
        selectedCategory
    ) { products, query, category ->
        products.filter { product ->
            val matchesQuery = query.isBlank() ||
                    product.name.contains(query, ignoreCase = true) ||
                    product.barcode.contains(query, ignoreCase = true) ||
                    product.category.contains(query, ignoreCase = true) ||
                    (product.notes?.contains(query, ignoreCase = true) == true)

            val matchesCategory = category == "All" || product.category.equals(category, ignoreCase = true)

            matchesQuery && matchesCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            allProducts.collect { products ->
                val shopsFromProducts = products.mapNotNull {
                    val s = it.shop?.ifBlank { null } ?: it.category.ifBlank { null }
                    if (s != "General") s else null
                }
                val current = availableShops.value
                val combined = (current + shopsFromProducts).distinct().filter { it.isNotBlank() }
                if (combined.isNotEmpty() && combined != current) {
                    availableShops.value = combined
                }
            }
        }
    }

    fun addBarcodeToActiveSession(barcode: String): Boolean {
        val cleanBarcode = barcode.trim()
        if (cleanBarcode.isBlank()) return false

        // Check 1: Is barcode already in current active scan session?
        val isDuplicateInSession = activeSessionParcels.value.any {
            it.barcode.equals(cleanBarcode, ignoreCase = true)
        }

        if (isDuplicateInSession) {
            SoundManager.playError()
            val errorMsg = "⚠️ บาร์โค้ดซ้ำ! [$cleanBarcode] ถูกสแกนในรอบนี้ไปแล้ว"
            lastScanMessage.value = errorMsg
            scanErrorAlert.value = errorMsg
            return false
        }

        // Check 2: Is barcode already saved in database / Firestore?
        val isDuplicateInDatabase = allProducts.value.any {
            it.barcode.equals(cleanBarcode, ignoreCase = true)
        }

        if (isDuplicateInDatabase) {
            SoundManager.playError()
            val errorMsg = "⚠️ บาร์โค้ดซ้ำ! [$cleanBarcode] เคยบันทึกในฐานข้อมูลแล้ว"
            lastScanMessage.value = errorMsg
            scanErrorAlert.value = errorMsg
            return false
        }

        // Success: Sound Beep and add to list
        SoundManager.playBeep()
        scanErrorAlert.value = null
        val shop = currentShop.value
        val emp = currentUser.value
        val username = currentUsername.value
        val nowMillis = System.currentTimeMillis()

        val item = ProductEntity(
            barcode = cleanBarcode,
            name = "พัสดุ $cleanBarcode",
            category = shop,
            price = 0.0,
            quantity = 1,
            scannedAt = nowMillis,
            notes = "รับฝากแล้ว โดย $emp",
            batchId = nowMillis.toString(),
            shop = shop,
            thpStatus = "accepted",
            user = username
        )
        activeSessionParcels.value = listOf(item) + activeSessionParcels.value
        lastScanMessage.value = "✅ สแกนพัสดุ $cleanBarcode สำเร็จ (${activeSessionParcels.value.size} รายการ)"
        return true
    }

    fun clearScanErrorAlert() {
        scanErrorAlert.value = null
    }

    fun removeActiveSessionItem(index: Int) {
        val list = activeSessionParcels.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            activeSessionParcels.value = list
        }
    }

    fun clearActiveSession() {
        activeSessionParcels.value = emptyList()
    }

    fun saveActiveSession() {
        val itemsToSave = activeSessionParcels.value
        if (itemsToSave.isEmpty()) return

        viewModelScope.launch {
            for (item in itemsToSave) {
                repository.saveProductEntity(
                    product = item,
                    isOnline = isOnlineMode.value
                )
            }
            lastScanMessage.value = "บันทึกพัสดุจำนวน ${itemsToSave.size} รายการ ลงฐานข้อมูลเรียบร้อยแล้ว!"
            activeSessionParcels.value = emptyList()
        }
    }

    fun onBarcodeScanned(
        barcode: String,
        suggestedName: String = "",
        category: String = "General",
        price: Double = 0.0,
        quantity: Int = 1
    ) {
        viewModelScope.launch {
            val existing = repository.findProductByBarcode(barcode)
            val name = when {
                existing != null -> existing.name
                suggestedName.isNotBlank() -> suggestedName
                else -> "สินค้าบาร์โค้ด $barcode"
            }

            val cat = if (existing != null) existing.category else category
            val pr = if (existing != null) existing.price else price

            val saved = repository.saveProduct(
                barcode = barcode,
                name = name,
                category = cat,
                price = pr,
                quantity = quantity,
                isOnline = isOnlineMode.value
            )

            lastScanMessage.value = if (isOnlineMode.value) {
                "บันทึกแล้ว: ${saved.name} (รหัส: ${saved.barcode})"
            } else {
                "บันทึกแบบออฟไลน์: ${saved.name} (จะซิงค์เมื่อออนไลน์)"
            }
        }
    }

    fun saveCustomProduct(
        barcode: String,
        name: String,
        category: String,
        price: Double,
        quantity: Int,
        notes: String?
    ) {
        viewModelScope.launch {
            repository.saveProduct(
                barcode = barcode,
                name = name,
                category = category,
                price = price,
                quantity = quantity,
                notes = notes,
                isOnline = isOnlineMode.value
            )
            lastScanMessage.value = "บันทึกข้อมูลสินค้า $name เรียบร้อยแล้ว"
        }
    }

    fun updateProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.updateProduct(product, isOnline = isOnlineMode.value)
            editingProduct.value = null
            lastScanMessage.value = "อัปเดตข้อมูลสินค้า ${product.name} สำเร็จ"
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product, isOnline = isOnlineMode.value)
            lastScanMessage.value = "ลบสินค้า ${product.name} แล้ว"
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isSyncing.value = true
            val count = repository.syncPendingWithFirebase()
            isSyncing.value = false
            lastScanMessage.value = if (count > 0) {
                "ซิงค์ข้อมูลเข้าสู่ Firebase สำเร็จ $count รายการ"
            } else {
                "ข้อมูลเป็นปัจจุบันแล้ว (ไม่มีรายการค้างซิงค์)"
            }
        }
    }

    fun clearLastMessage() {
        lastScanMessage.value = null
    }
}
