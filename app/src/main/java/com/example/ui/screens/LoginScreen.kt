package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ParcelRed
import com.example.ui.theme.ParcelRedAlert
import com.example.ui.theme.PrimaryNavy
import com.example.ui.viewmodel.ProductViewModel

@Composable
fun LoginScreen(
    viewModel: ProductViewModel,
    modifier: Modifier = Modifier
) {
    var usernameInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var alertError by remember { mutableStateOf<String?>(null) }
    var isRegisterMode by remember { mutableStateOf(false) }

    val blueAccent = Color(0xFF0066FF)
    val inputBackground = Color(0xFFEEF4FA)
    val inputBorderColor = Color(0xFFD6E3F2)

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            DarkSurfaceVariant,
            DarkBackground
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .verticalScroll(rememberScrollState())
                .testTag("auth_box"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Delivery Truck Icon (Blue)
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = "Parcel Post Logo",
                    tint = blueAccent,
                    modifier = Modifier.size(68.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Title: Parcel Post
                Text(
                    text = "Parcel Post",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF2B3467)
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Subtitle: ระบบรับส่งพัสดุ
                Text(
                    text = "ระบบรับส่งพัสดุ",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Error alert if any
                AnimatedVisibility(visible = alertError != null) {
                    alertError?.let { error ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF0F3),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ParcelRedAlert)
                        ) {
                            Text(
                                text = error,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ParcelRedAlert,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // Label 1: ชื่อใช้งาน
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "ชื่อใช้งาน",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = {
                            usernameInput = it
                            alertError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBackground,
                            unfocusedContainerColor = inputBackground,
                            disabledContainerColor = inputBackground,
                            focusedBorderColor = blueAccent,
                            unfocusedBorderColor = inputBorderColor,
                            focusedTextColor = Color(0xFF1E293B),
                            unfocusedTextColor = Color(0xFF1E293B)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Label 2: รหัสผ่าน
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "รหัสผ่าน",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            alertError = null
                        },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color(0xFF64748B)
                                )
                            }
                        },
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBackground,
                            unfocusedContainerColor = inputBackground,
                            disabledContainerColor = inputBackground,
                            focusedBorderColor = blueAccent,
                            unfocusedBorderColor = inputBorderColor,
                            focusedTextColor = Color(0xFF1E293B),
                            unfocusedTextColor = Color(0xFF1E293B)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

    val isLoadingAuth by viewModel.isLoadingAuth.collectAsState()

    // Main Button: เข้าสู่ระบบ
    Button(
        onClick = {
            if (usernameInput.isBlank()) {
                alertError = "กรุณาระบุชื่อใช้งาน"
            } else if (passwordInput.isBlank()) {
                alertError = "กรุณาระบุรหัสผ่าน"
            } else {
                viewModel.loginWithFirebase(
                    usernameInput = usernameInput,
                    passwordInput = passwordInput
                ) { success, error ->
                    if (!success) {
                        alertError = error ?: "เข้าสู่ระบบไม่สำเร็จ"
                    }
                }
            }
        },
        enabled = !isLoadingAuth,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("login_submit_btn"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ParcelRed),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
    ) {
        if (isLoadingAuth) {
            androidx.compose.material3.CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = if (isRegisterMode) "สมัครสมาชิก" else "เข้าสู่ระบบ",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }

                Spacer(modifier = Modifier.height(18.dp))

                // Link: ยังไม่มีบัญชี? สมัครสมาชิก
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clickable {
                            isRegisterMode = !isRegisterMode
                            usernameInput = ""
                            passwordInput = ""
                        }
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (isRegisterMode) "มีบัญชีอยู่แล้ว? " else "ยังไม่มีบัญชี? ",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = if (isRegisterMode) "เข้าสู่ระบบ" else "สมัครสมาชิก",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = blueAccent
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(
                    color = Color(0xFFE2E8F0),
                    thickness = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Footer label: ผู้ดูแลระบบ (Admin)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = "Admin Login",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ผู้ดูแลระบบ (Admin)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}
