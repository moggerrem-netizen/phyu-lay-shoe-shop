package com.example.phyulay

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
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

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            if (isRegister) "Phyu Lay — အကောင့်ဖွင့်" else "Phyu Lay — Login",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim() },
            label = { Text("Email") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (isRegister) {
            Spacer(Modifier.height(12.dp))
            Text("အခန်းကဏ္ဍ ရွေးပါ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = role == "owner",
                    onClick = { role = "owner" }
                )
                Text("ဆိုင်ရှင်")
                Spacer(Modifier.width(12.dp))
                RadioButton(
                    selected = role == "staff",
                    onClick = { role = "staff" }
                )
                Text("ဝန်ထမ်း")
            }
            if (role == "owner") {
                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("ဆိုင်နာမည်") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = shopId,
                    onValueChange = { shopId = it.trim() },
                    label = { Text("Shop ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                setError(null)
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
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isRegister) "အကောင့်ဖွင့်" else "Login")
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = {
            isRegister = !isRegister
            setError(null)
        }) {
            Text(if (isRegister) "အကောင့်ရှိပြီးသားလား? Login" else "Register လုပ်မည်")
        }
    }
}
