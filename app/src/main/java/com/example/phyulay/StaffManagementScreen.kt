package com.example.phyulay

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffManagementScreen(
    shopId: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }

    var staffList by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var deleteTarget by remember { mutableStateOf<UserProfile?>(null) }
    var deleting by remember { mutableStateOf(false) }

    DisposableEffect(shopId) {
        val reg: ListenerRegistration = db.collection("users")
            .whereEqualTo("shopId", shopId)
            .whereEqualTo("role", "staff")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    staffList = snap.documents.mapNotNull { doc ->
                        doc.toObject(UserProfile::class.java)?.copy(uid = doc.id)
                    }.sortedBy { it.name }
                }
            }
        onDispose { reg.remove() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        // Navy Top Bar with status bar padding
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                "Staff Accounts",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NeatCard(contentPadding = PaddingValues(15.dp)) {
                    Text(
                        "Create New Staff Account",
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Enter name, email and password. Staff can sign in using these credentials.",
                        color = Muted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(13.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Staff Name", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim() },
                        label = { Text("Email", fontSize = 11.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (min 6 chars)", fontSize = 11.sp) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))

                    Button(
                        enabled = !creating,
                        onClick = {
                            if (name.isBlank()) {
                                Toast.makeText(context, "Enter staff name", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (email.isBlank() || !email.contains("@")) {
                                Toast.makeText(context, "Enter a valid email", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (password.length < 6) {
                                Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            creating = true
                            scope.launch {
                                var secondaryApp: FirebaseApp? = null
                                try {
                                    val options = FirebaseOptions.fromResource(context)
                                    if (options == null) {
                                        Toast.makeText(context, "Firebase config not found", Toast.LENGTH_LONG).show()
                                        creating = false
                                        return@launch
                                    }
                                    val appName = "staff-create-${System.currentTimeMillis()}"
                                    secondaryApp = FirebaseApp.initializeApp(context, options, appName)
                                    val secAuth = FirebaseAuth.getInstance(secondaryApp)
                                    val res = secAuth.createUserWithEmailAndPassword(email, password).await()
                                    val newUid = res.user?.uid ?: throw Exception("UID unavailable")

                                    db.collection("users").document(newUid).set(
                                        UserProfile(
                                            uid = newUid,
                                            email = email,
                                            name = name.trim(),
                                            role = "staff",
                                            shopId = shopId
                                        )
                                    ).await()

                                    secAuth.signOut()
                                    name = ""
                                    email = ""
                                    password = ""
                                    Toast.makeText(
                                        context,
                                        "Staff account created — ${res.user?.email}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                } finally {
                                    try { secondaryApp?.delete() } catch (_: Exception) {}
                                    creating = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold2, contentColor = EspressoDark),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (creating) {
                            CircularProgressIndicator(color = EspressoDark, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Create Staff Account", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                        }
                    }
                }
            }

            item {
                Text(
                    "Current Staff (${staffList.size})",
                    fontWeight = FontWeight.ExtraBold,
                    color = Navy,
                    fontSize = 14.sp
                )
            }

            if (staffList.isEmpty()) {
                item {
                    NeatCard {
                        Text("No staff accounts yet", color = Muted, fontSize = 12.sp)
                    }
                }
            } else {
                items(staffList, key = { it.uid }) { st ->
                    NeatCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(Navy),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.name.trim().take(1).uppercase().ifBlank { "S" },
                                    color = Gold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    st.name.ifBlank { "Staff" },
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Navy,
                                    fontSize = 13.5.sp
                                )
                                Text(st.email, color = Muted, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFE4E6)).clickable { deleteTarget = st },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Delete Staff Account?", fontWeight = FontWeight.ExtraBold, color = Navy, fontSize = 16.sp) },
            text = {
                Column {
                    Text("${target.name} · ${target.email}", fontWeight = FontWeight.Bold, color = Navy, fontSize = 12.5.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "This staff member will no longer be able to sign in. Sales history remains intact.",
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = !deleting, onClick = { deleteTarget = null }, shape = RoundedCornerShape(12.dp)) {
                        Text("Cancel", color = Navy, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                try {
                                    db.collection("users").document(target.uid).delete().await()
                                    Toast.makeText(context, "Staff account deleted", Toast.LENGTH_LONG).show()
                                    deleteTarget = null
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                                } finally {
                                    deleting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Rose, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (deleting) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        else Text("Delete", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        )
    }
}
