package com.example.phyulay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val role: String = "staff",   // "owner" or "staff"
    val shopId: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { AuthFlow() } }
    }
}

@Composable
fun AuthFlow() {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val scope = rememberCoroutineScope()

    var user by remember { mutableStateOf(auth.currentUser) }
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // ဝင်ပြီးသားဆိုရင် profile ဆွဲယူ
    LaunchedEffect(user) {
        val u = user
        if (u != null) {
            loading = true
            try {
                val doc = db.collection("users").document(u.uid).get().await()
                profile = doc.toObject(UserProfile::class.java)
                    ?: UserProfile(u.uid, u.email ?: "", "staff", "")
            } catch (e: Exception) {
                error = e.message
            }
            loading = false
        } else {
            profile = null
        }
    }

    when {
        loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        user == null -> AuthScreen(
            onDone = { user = auth.currentUser },
            auth = auth, db = db, scope = scope,
            error = error, setError = { error = it }
        )
        else -> HomePlaceholder(profile = profile, onLogout = {
            auth.signOut(); user = null
        })
    }
}

@Composable
fun AuthScreen(
    onDone: () -> Unit,
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    scope: kotlinx.coroutines.CoroutineScope,
    error: String?,
    setError: (String?) -> Unit
) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("staff") }      // owner / staff
    var shopId by remember { mutableStateOf("") }         // staff အတွက်
    var shopName by remember { mutableStateOf("Phyu Lay") } // owner အတွက်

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
            value = email, onValueChange = { email = it.trim() },
            label = { Text("Email") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password") }, singleLine = true,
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
                Text("ဆိုင်ရှင် (Owner)")
                Spacer(Modifier.width(12.dp))
                RadioButton(
                    selected = role == "staff",
                    onClick = { role = "staff" }
                )
                Text("ဝန်ထမ်း (Staff)")
            }

            if (role == "owner") {
                OutlinedTextField(
                    value = shopName, onValueChange = { shopName = it },
                    label = { Text("ဆိုင်နာမည်") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = shopId, onValueChange = { shopId = it.trim() },
                    label = { Text("Shop ID (ဆိုင်ရှင်ထံမှ ရယူပါ)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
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
                                // ဆိုင် document ဖန်တီး
                                val shopRef = db.collection("shops").document()
                                val sid = shopRef.id
                                shopRef.set(mapOf(
                                    "name" to shopName,
                                    "ownerUid" to uid
                                )).await()
                                db.collection("users").document(uid).set(
                                    UserProfile(uid, email, "owner", sid)
                                ).await()
                            } else {
                                // staff: shopId စစ်ဆေး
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
        ) { Text(if (isRegister) "အကောင့်ဖွင့်" else "Login") }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { isRegister = !isRegister; setError(null) }) {
            Text(if (isRegister) "အကောင့်ရှိပြီးသားလား? Login ဝင်မည်"
                 else "အကောင့်မရှိသေးဘူးလား? Register လုပ်မည်")
        }
    }
}

@Composable
fun HomePlaceholder(profile: UserProfile?, onLogout: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Phyu Lay Shoe Shop", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        if (profile == null) {
            CircularProgressIndicator()
        } else {
            Text("Role: ${profile.role}")
            Text("Shop ID: ${profile.shopId}")
            Text("(နောက် Step 2/3 မှာ screen အပြည့်အစုံ လာပါမယ်)")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onLogout) { Text("Logout") }
        }
    }
}
