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
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Navy)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Rounded.ArrowBack,
                    contentDescription = "နောက်သို့",
                    tint = Color.White
                )
            }
            Text(
                "ဝန်ထမ်း အကောင့်များ",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NeatCard(contentPadding = PaddingValues(15.dp)) {
                    Text(
                        "ဝန်ထမ်းအကောင့် အသစ်ဖန်တီးရန်",
                        fontWeight = FontWeight.ExtraBold,
                        color = Navy,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "နာမည်၊ အီးမေးလ်နှင့် စကားဝှက် ထည့်ပါ။ ဝန်ထမ်းက Login မှာ အဲဒါနဲ့ ဝင်နိုင်ပါမည်။",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("ဝန်ထမ်း နာမည်") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.trim() },
                        label = { Text("အီးမေးလ်") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("စကားဝှက် (၆ လုံးအထက်)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))

                    Button(
                        enabled = !creating,
                        onClick = {
                            if (name.isBlank()) {
                                Toast.makeText(context, "ဝန်ထမ်း နာမည် ထည့်ပါ", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (email.isBlank() || !email.contains("@")) {
                                Toast.makeText(context, "အီးမေးလ် မှန်ကန်စွာ ထည့်ပါ", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (password.length < 6) {
                                Toast.makeText(context, "စကားဝှက် ၆ လုံးအထက် ထည့်ပါ", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            creating = true
                            scope.launch {
                                var secondaryApp: FirebaseApp? = null
                                try {
                                    val options = FirebaseOptions.fromResource(context)
                                    if (options == null) {
                                        Toast.makeText(context, "Firebase config မတွေ့ပါ", Toast.LENGTH_LONG).show()
                                        creating = false
                                        return@launch
                                    }
                                    val appName = "staff-create-${System.currentTimeMillis()}"
                                    secondaryApp = FirebaseApp.initializeApp(context, options, appName)
                                    val secAuth = FirebaseAuth.getInstance(secondaryApp)
                                    val res = secAuth.createUserWithEmailAndPassword(email, password).await()
                                    val newUid = res.user?.uid
                                        ?: throw Exception("UID မရပါ")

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
                                        "ဝန်ထမ်းအကောင့် ဖန်တီးပြီးပါပြီ — ${res.user?.email}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } finally {
                                    try {
                                        secondaryApp?.delete()
                                    } catch (_: Exception) {}
                                    creating = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold2,
                            contentColor = EspressoDark
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        if (creating) {
                            CircularProgressIndicator(
                                color = EspressoDark,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("ဝန်ထမ်းအကောင့် ဖန်တီးမည်", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            item {
                Text(
                    "လက်ရှိ ဝန်ထမ်းများ (${staffList.size})",
                    fontWeight = FontWeight.ExtraBold,
                    color = Navy,
                    style = MaterialTheme.typography.titleMedium
                )
            }

            if (staffList.isEmpty()) {
                item {
                    NeatCard {
                        Text(
                            "ဝန်ထမ်း အကောင့် မရှိသေးပါ",
                            color = Muted,
                            style = MaterialTheme.typography.bodySmall
                        )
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
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Navy),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.name.trim().take(1).ifBlank { "S" },
                                    color = Gold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    st.name.ifBlank { "ဝန်ထမ်း" },
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Navy,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    st.email,
                                    color = Muted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFFFE4E6))
                                    .clickable { deleteTarget = st },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "ဖျက်မည်",
                                    tint = Rose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete Confirm
    val target = deleteTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            containerColor = SurfaceWhite,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    "ဝန်ထမ်းအကောင့် ဖျက်မည်လား?",
                    fontWeight = FontWeight.ExtraBold,
                    color = Navy
                )
            },
            text = {
                Column {
                    Text(
                        "${target.name} • ${target.email}",
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "ဖျက်လိုက်ရင် သူ့အကောင့်နဲ့ Login ဝင်၍ မရတော့ပါ။ သူဖြည့်ထားတဲ့ စာရင်းများ မပျက်ပါ။",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !deleting,
                        onClick = { deleteTarget = null },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("မဖျက်တော့ပါ", color = Navy, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = !deleting,
                        onClick = {
                            deleting = true
                            scope.launch {
                                try {
                                    db.collection("users").document(target.uid).delete().await()
                                    Toast.makeText(
                                        context,
                                        "ဝန်ထမ်းအကောင့် ဖျက်ပြီးပါပြီ",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    deleteTarget = null
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "Error: ${e.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                } finally {
                                    deleting = false
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Rose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (deleting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Text("ဖျက်မည်", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        )
    }
}
