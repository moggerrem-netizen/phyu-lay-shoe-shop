package com.example.phyulay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(
    onDone: () -> Unit,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    scope: CoroutineScope,
    error: String?,
    setError: (String?) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("staff") }
    var shopId by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("Phyu Lay") }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        EspressoTop,
                        EspressoDark,
                        EspressoBottom
                    )
                )
            )
    ) {
        // Soft Gold Glow
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-40).dp)
                .size(280.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Gold2.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 48.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "STORE MANAGER",
                    color = Gold2,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 3.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Phyu Lay",
                    color = GoldLight,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isRegister) "အကောင့်အသစ် ဖန်တီးရန်" else "ဆိုင်စီမံခန့်ခွဲမှုစနစ်သို့ ဝင်ရောက်ပါ",
                    color = AuthTextMuted,
                    fontSize = 12.5.sp
                )
            }

            Spacer(Modifier.height(28.dp))

            // Email
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = { Text("အီးမေးလ်") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Email,
                        contentDescription = null,
                        tint = Gold2
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // Password
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("စကားဝှက်") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Gold2
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (isRegister) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "အခန်းကဏ္ဍ ရွေးပါ",
                    color = AuthTextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x14FFFFFF))
                        .border(1.dp, AuthFieldBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RoleTab(
                        title = "ဆိုင်ရှင်",
                        icon = Icons.Rounded.Storefront,
                        selected = role == "owner",
                        onClick = { role = "owner" },
                        modifier = Modifier.weight(1f)
                    )
                    RoleTab(
                        title = "ဝန်ထမ်း",
                        icon = Icons.Rounded.Person,
                        selected = role == "staff",
                        onClick = { role = "staff" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (role == "owner") {
                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("ဆိုင်နာမည်") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Gold2
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = shopId,
                        onValueChange = { shopId = it.trim() },
                        label = { Text("Shop ID (ဆိုင်ရှင်ထံမှ ရယူပါ)") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Gold2
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    color = Color(0xFFFB7185),
                    fontSize = 12.5.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            // Gold Primary Button
            Button(
                enabled = !loading,
                onClick = {
                    setError(null)
                    loading = true
                    scope.launch {
                        try {
                            if (isRegister) {
                                val result = auth.createUserWithEmailAndPassword(email, password).await()
                                val uid = result.user?.uid ?: return@launch
                                if (role == "owner") {
                                    val shopRef = db.collection("shops").document()
                                    val sid = shopRef.id
                                    db.collection("users").document(uid).set(
                                        UserProfile(uid, email, "owner", sid)
                                    ).await()
                                    shopRef.set(mapOf("name" to shopName, "ownerUid" to uid)).await()
                                } else {
                                    if (shopId.isBlank()) {
                                        setError("Shop ID ထည့်ပါ")
                                        return@launch
                                    }
                                    val shop = db.collection("shops").document(shopId).get().await()
                                    if (!shop.exists()) {
                                        setError("Shop ID မမှန်ပါ")
                                        return@launch
                                    }
                                    db.collection("users").document(uid).set(
                                        UserProfile(uid, email, "staff", shopId)
                                    ).await()
                                }
                            } else {
                                auth.signInWithEmailAndPassword(email, password).await()
                            }
                            onDone()
                        } catch (e: Exception) {
                            setError(e.message ?: "Error")
                        } finally {
                            loading = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold2,
                    contentColor = EspressoDark
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = EspressoDark,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        if (isRegister) "အကောင့်ဖွင့်မည်" else "Login ဝင်မည်",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = if (isRegister) "အကောင့်ရှိပြီးသားလား? Login ဝင်မည်"
                       else "အကောင့်မရှိသေးဘူးလား? Register လုပ်မည်",
                color = GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        isRegister = !isRegister
                        setError(null)
                    }
                    .padding(vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RoleTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) Gold2 else Color.Transparent
    val fg = if (selected) EspressoDark else AuthTextMuted
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            title,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color(0xFFF8EFE0),
    focusedContainerColor = AuthFieldBg,
    unfocusedContainerColor = AuthFieldBg,
    focusedBorderColor = Gold2,
    unfocusedBorderColor = AuthFieldBorder,
    focusedLabelColor = GoldLight,
    unfocusedLabelColor = AuthTextMuted,
    cursorColor = Gold2
)
