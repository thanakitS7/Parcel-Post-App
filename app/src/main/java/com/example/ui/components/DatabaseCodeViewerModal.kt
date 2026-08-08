package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun DatabaseCodeViewerModal(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableStateOf(0) }

    val snippets = listOf(
        CodeSnippet(
            title = "1. Firebase Firestore Offline Setup",
            description = "โค้ดการเชื่อมต่อ Firebase Firestore พร้อมเปิดใช้งาน Offline Persistence Cache",
            code = """
// --- 1. Firebase Firestore Offline Configuration ---
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

fun setupFirebaseFirestore(): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance()
    
    // ตั้งค่าเปิดใช้ Offline Persistence ใน Firestore
    val settings = firestoreSettings {
        setLocalCacheSettings(persistentCacheSettings {
            // Firestore จะบันทึกข้อมูลไว้ใน Cache ท้องถิ่นอัตโนมัติเมื่อออฟไลน์
        })
    }
    db.firestoreSettings = settings
    return db
}

// โค้ดบันทึกสินค้าลง Firebase Firestore
fun saveProductToFirestore(db: FirebaseFirestore, product: Product) {
    val data = hashMapOf(
        "barcode" to product.barcode,
        "name" to product.name,
        "category" to product.category,
        "price" to product.price,
        "quantity" to product.quantity,
        "updatedAt" to System.currentTimeMillis()
    )
    
    // หากไม่มีเน็ต Firestore จะคิวงานไว้ และส่งขึ้นคลาวด์ให้อัตโนมัติเมื่อออนไลน์
    db.collection("products")
      .document(product.barcode)
      .set(data)
      .addOnSuccessListener { Log.d("Firebase", "Saved successfully!") }
      .addOnFailureListener { Log.e("Firebase", "Saved offline cache") }
}
            """.trimIndent()
        ),
        CodeSnippet(
            title = "2. Room Database Local Storage",
            description = "โครงสร้าง Room Database เพื่อเก็บข้อมูลออฟไลน์ 100% บนเครื่อง",
            code = """
// --- 2. Local Room Database Entity & DAO ---
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String,
    val name: String,
    val price: Double,
    val quantity: Int,
    val syncStatus: String = "PENDING_UPLOAD" // "SYNCED" หรือ "PENDING_UPLOAD"
)

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id DESC")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity): Long

    @Query("UPDATE products SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, status: String)
}

@Database(entities = [ProductEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
            """.trimIndent()
        ),
        CodeSnippet(
            title = "3. Offline Auto-Sync Manager",
            description = "โลจิกสแกนบันทึกลง Room ทันที แล้วซิงค์เข้า Firebase เมื่อออนไลน์",
            code = """
// --- 3. Offline Repository & Auto-Sync Logic ---
class ProductRepository(
    private val dao: ProductDao,
    private val firestore: FirebaseFirestore
) {
    // 1. สแกนสินค้าและบันทึกลง Local Database ทันที (รองรับออฟไลน์)
    suspend fun scanAndSaveProduct(barcode: String, name: String, isOnline: Boolean) {
        val localProduct = ProductEntity(
            barcode = barcode,
            name = name,
            price = 0.0,
            quantity = 1,
            syncStatus = if (isOnline) "SYNCED" else "PENDING_UPLOAD"
        )
        val id = dao.insertProduct(localProduct)

        // 2. ถ้ามีอินเทอร์เน็ต ส่งข้อมูลขึ้น Firebase
        if (isOnline) {
            try {
                firestore.collection("products").document(barcode).set(localProduct).await()
                dao.updateSyncStatus(id, "SYNCED")
            } catch (e: Exception) {
                dao.updateSyncStatus(id, "PENDING_UPLOAD")
            }
        }
    }
}
            """.trimIndent()
        )
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .testTag("database_code_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storage,
                            contentDescription = "Code",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ตัวอย่างโค้ดเชื่อม Database & Offline",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.LightGray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable Tabs
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = Color(0xFF1E293B),
                    contentColor = Color(0xFF38BDF8),
                    edgePadding = 0.dp
                ) {
                    snippets.forEachIndexed { index, snippet ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = snippet.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedTabIndex == index) Color(0xFF38BDF8) else Color.LightGray
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val currentSnippet = snippets[selectedTabIndex]

                Text(
                    text = currentSnippet.description,
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Code Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF020617))
                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    SelectionContainer {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = currentSnippet.code,
                                color = Color(0xFF38BDF8),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Copy Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Kotlin Code", currentSnippet.code)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "คัดลอกโค้ดเรียบร้อยแล้ว!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("คัดลอกโค้ดนี้")
                    }
                }
            }
        }
    }
}

private data class CodeSnippet(
    val title: String,
    val description: String,
    val code: String
)
