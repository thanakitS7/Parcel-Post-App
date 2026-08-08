package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.DatabaseCodeViewerModal
import com.example.ui.components.ShopSelectDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.SyncDashboardScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ParcelRed
import com.example.ui.theme.PrimaryNavy
import com.example.ui.theme.SyncGreen
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.viewmodel.ProductViewModel

import androidx.compose.material.icons.automirrored.filled.Logout
import com.example.ui.screens.LoginScreen

class MainActivity : ComponentActivity() {

  private val viewModel: ProductViewModel by viewModels()

  @OptIn(ExperimentalMaterial3Api::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        val isLoggedIn by viewModel.isLoggedIn.collectAsState()
        var selectedTab by remember { mutableIntStateOf(0) }
        val pendingCount by viewModel.pendingSyncCount.collectAsState()
        val showCodeModal by viewModel.showCodeViewerModal.collectAsState()
        val currentShop by viewModel.currentShop.collectAsState()
        val currentUser by viewModel.currentUser.collectAsState()
        val isOnline by viewModel.isOnlineMode.collectAsState()
        var showShopDialog by remember { mutableStateOf(false) }

        if (!isLoggedIn) {
          LoginScreen(viewModel = viewModel)
        } else {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
              TopAppBar(
                title = {
                  Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(
                        text = "ระบบรับส่งพัสดุ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(if (isOnline) SyncGreen else SyncPendingAmber)
                      )
                    }
                    Text(
                      text = currentUser,
                      fontSize = 11.sp,
                      color = Color.White.copy(alpha = 0.75f)
                    )
                  }
                },
                actions = {
                  // Shop selector chip (`user-chip`)
                  Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                      .padding(end = 4.dp)
                      .clickable { showShopDialog = true }
                      .testTag("current_shop_chip")
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = "Shop",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                      )
                      Spacer(modifier = Modifier.width(4.dp))
                      Text(
                        text = currentShop,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                      )
                    }
                  }

                  // Code Snippets Button ("ตัวอย่างโค้ดเชื่อม database")
                  IconButton(
                    onClick = { viewModel.showCodeViewerModal.value = true },
                    modifier = Modifier.testTag("top_bar_code_btn")
                  ) {
                    Icon(
                      imageVector = Icons.Default.Code,
                      contentDescription = "Database Code Example",
                      tint = Color.White
                    )
                  }

                  // Logout Button ("ออกจากระบบ / สลับผู้ใช้")
                  IconButton(
                    onClick = { viewModel.logoutUser() },
                    modifier = Modifier.testTag("top_bar_logout_btn")
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Logout,
                      contentDescription = "Logout / Switch User",
                      tint = Color.White
                    )
                  }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                  containerColor = PrimaryNavy
                )
              )
            },
          bottomBar = {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface
            ) {
              NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = {
                  Icon(
                    imageVector = Icons.Default.Home,
                    contentDescription = "Home"
                  )
                },
                label = { Text("หน้าหลัก") },
                modifier = Modifier.testTag("nav_home_tab")
              )

              NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = {
                  Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Scan"
                  )
                },
                label = { Text("สแกนพัสดุ") },
                modifier = Modifier.testTag("nav_scan_tab")
              )

              NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = {
                  Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = "Dashboard"
                  )
                },
                label = { Text("Dashboard") },
                modifier = Modifier.testTag("nav_dashboard_tab")
              )

              NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = {
                  Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = "Parcels"
                  )
                },
                label = { Text("รายการพัสดุ") },
                modifier = Modifier.testTag("nav_inventory_tab")
              )

              NavigationBarItem(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                icon = {
                  if (pendingCount > 0) {
                    BadgedBox(
                      badge = {
                        Badge { Text("$pendingCount") }
                      }
                    ) {
                      Icon(
                        imageVector = Icons.Default.CloudSync,
                        contentDescription = "Sync"
                      )
                    }
                  } else {
                    Icon(
                      imageVector = Icons.Default.CloudSync,
                      contentDescription = "Sync"
                    )
                  }
                },
                label = { Text("ซิงค์ Database") },
                modifier = Modifier.testTag("nav_sync_tab")
              )
            }
          }
        ) { innerPadding ->
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
          ) {
            Crossfade(targetState = selectedTab, label = "tab_fade") { tab ->
              when (tab) {
                0 -> HomeScreen(
                  viewModel = viewModel,
                  onNavigateToScan = { selectedTab = 1 }
                )
                1 -> ScanScreen(viewModel = viewModel)
                2 -> DashboardScreen(viewModel = viewModel)
                3 -> InventoryScreen(viewModel = viewModel)
                4 -> SyncDashboardScreen(viewModel = viewModel)
              }
            }

            // Shop Select Modal Dialog
            if (showShopDialog) {
              ShopSelectDialog(
                viewModel = viewModel,
                onDismiss = { showShopDialog = false }
              )
            }

            // Database Code Viewer Modal
            if (showCodeModal) {
              DatabaseCodeViewerModal(
                onDismissRequest = { viewModel.showCodeViewerModal.value = false }
              )
            }
          }
        }
      }
    }
  }
  }
}
