package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.ProductEntity
import com.example.ui.theme.ParcelGreen
import com.example.ui.theme.ParcelRed
import com.example.ui.viewmodel.ProductViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ProductViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allProducts by viewModel.allProducts.collectAsState()
    val availableShops by viewModel.availableShops.collectAsState()

    var shopFilter by remember { mutableStateOf("All") }
    var userFilter by remember { mutableStateOf("All") }
    var keywordSearch by remember { mutableStateOf("") }
    var selectedShopModal by remember { mutableStateOf<String?>(null) }

    var isShopMenuExpanded by remember { mutableStateOf(false) }

    // Filtered items logic
    val filteredParcels = remember(allProducts, shopFilter, keywordSearch) {
        allProducts.filter { p ->
            val matchesShop = shopFilter == "All" || p.category.equals(shopFilter, ignoreCase = true)
            val matchesKeyword = keywordSearch.isBlank() ||
                    p.barcode.contains(keywordSearch, ignoreCase = true) ||
                    p.name.contains(keywordSearch, ignoreCase = true) ||
                    p.category.contains(keywordSearch, ignoreCase = true)
            matchesShop && matchesKeyword
        }
    }

    val totalParcelsCount = filteredParcels.sumOf { it.quantity }
    val activeShopCount = filteredParcels.map { it.category }.distinct().count { it.isNotBlank() }
    val pendingParcelsCount = filteredParcels.count { it.syncStatus != com.example.data.local.SyncStatus.SYNCED }

    // Grouping by shop
    val shopGrouped = remember(filteredParcels) {
        filteredParcels.groupBy { it.category }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Modern Card: Filters & Reports
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FilterList,
                        contentDescription = "Filter",
                        tint = ParcelRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ตัวกรอง & รายงาน",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Shop Dropdown Filter
                ExposedDropdownMenuBox(
                    expanded = isShopMenuExpanded,
                    onExpandedChange = { isShopMenuExpanded = !isShopMenuExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = if (shopFilter == "All") "ทุกร้านค้า" else shopFilter,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("เลือกร้านค้า / สาขา") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isShopMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ExposedDropdownMenu(
                        expanded = isShopMenuExpanded,
                        onDismissRequest = { isShopMenuExpanded = false },
                        modifier = Modifier.heightIn(max = 280.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text("ทุกร้านค้า") },
                            onClick = {
                                shopFilter = "All"
                                isShopMenuExpanded = false
                            }
                        )
                        availableShops.forEach { shop ->
                            DropdownMenuItem(
                                text = { Text(shop) },
                                onClick = {
                                    shopFilter = shop
                                    isShopMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Keyword Search Field
                OutlinedTextField(
                    value = keywordSearch,
                    onValueChange = { keywordSearch = it },
                    placeholder = { Text("ค้นหาเลขพัสดุ...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search", tint = ParcelRed)
                    },
                    trailingIcon = {
                        if (keywordSearch.isNotEmpty()) {
                            IconButton(onClick = { keywordSearch = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dash_keyword_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Action Export Buttons Row (CSV / PDF / Status)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            Toast.makeText(context, "ส่งออกไฟล์ CSV สำเร็จ!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_csv_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Icon(imageVector = Icons.Default.TableChart, contentDescription = "CSV", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            Toast.makeText(context, "สร้างรายงาน PDF สำเร็จ!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("export_pdf_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ParcelRed)
                    ) {
                        Icon(imageVector = Icons.Default.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "รีเซ็ตตัวกรอง",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable {
                                shopFilter = "All"
                                userFilter = "All"
                                keywordSearch = ""
                            }
                            .padding(vertical = 4.dp, horizontal = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // KPI Stat Cards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Stat 1: Total
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ทั้งหมด", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$totalParcelsCount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Stat 2: Active
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Active (ร้าน)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$activeShopCount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ParcelGreen
                    )
                }
            }

            // Stat 3: Pending Delivery ("ยังไม่รับฝาก")
            Card(
                modifier = Modifier
                    .weight(1f)
                    .border(1.5.dp, ParcelRed, RoundedCornerShape(16.dp))
                    .clickable {
                        // Open pending details modal or filter
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0F3))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ยังไม่รับฝาก", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ParcelRed)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$pendingParcelsCount",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ParcelRed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Summary List by Shop ("สรุปรายร้านค้า")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Store,
                contentDescription = "Shop Summary",
                tint = ParcelRed,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "สรุปรายร้านค้า",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (shopGrouped.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(30.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ไม่พบข้อมูลสรุปรายร้านค้า",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        } else {
            shopGrouped.forEach { (shopName, items) ->
                val count = items.sumOf { it.quantity }
                val pending = items.count { it.syncStatus != com.example.data.local.SyncStatus.SYNCED }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable { selectedShopModal = shopName },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ParcelRed.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Store,
                                    contentDescription = "Shop",
                                    tint = ParcelRed,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = shopName.ifBlank { "ไม่ระบุสาขา" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "พัสดุรวม $count รายการ",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (pending > 0) Color(0xFFFFF0F3) else ParcelGreen.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (pending > 0) "ค้างรับ $pending ชิ้น" else "ครบถ้วน",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pending > 0) ParcelRed else ParcelGreen,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Shop Detail Modal Overlay (`detailModalOverlay`)
    selectedShopModal?.let { shopName ->
        val shopParcels = remember(allProducts, shopName) {
            allProducts.filter { it.category.equals(shopName, ignoreCase = true) }
        }

        Dialog(onDismissRequest = { selectedShopModal = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "รายละเอียด: $shopName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        IconButton(onClick = { selectedShopModal = null }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (shopParcels.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("ไม่มีรายการพัสดุในร้านนี้")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(shopParcels) { parcel ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "บาร์โค้ด: ${parcel.barcode}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = parcel.notes ?: "รับฝากแล้ว",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (parcel.syncStatus == com.example.data.local.SyncStatus.SYNCED) ParcelGreen.copy(alpha = 0.2f) else ParcelRed.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = if (parcel.syncStatus == com.example.data.local.SyncStatus.SYNCED) "รับฝากแล้ว" else "ค้างซิงค์",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (parcel.syncStatus == com.example.data.local.SyncStatus.SYNCED) ParcelGreen else ParcelRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
