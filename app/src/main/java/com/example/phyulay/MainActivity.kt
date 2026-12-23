package com.example.phyulay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            PhyuLayTheme {
                AppRootWithSplash()
            }
        }
    }
}

@Composable
fun AppRootWithSplash() {
    val auth = remember { FirebaseAuth.getInstance() }
    val isLoggedIn = remember { auth.currentUser != null }

    AppLaunchWithAnimation(isLoggedIn = isLoggedIn) {
        AuthFlow()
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

    val view = LocalView.current
    SideEffect {
        val window = (view.context as? ComponentActivity)?.window ?: return@SideEffect
        val inShop = user != null && profile != null
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightNavigationBars = inShop
        controller.isAppearanceLightStatusBars = false
    }

    LaunchedEffect(user) {
        val u = user
        if (u != null) {
            loading = true
            try {
                val doc = db.collection("users").document(u.uid).get().await()
                profile = doc.toObject(UserProfile::class.java)
                    ?: UserProfile(u.uid, u.email ?: "", "", "staff", "")
            } catch (e: Exception) {
                error = e.message
            }
            loading = false
        } else {
            profile = null
        }
    }

    when {
        loading -> Box(
            modifier = Modifier.fillMaxSize().background(EspressoDark),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Gold2)
        }

        user == null -> AuthScreen(
            onDone = { user = auth.currentUser },
            auth = auth,
            db = db,
            scope = scope,
            error = error,
            setError = { error = it }
        )

        else -> {
            val p = profile
            if (p == null) {
                Box(
                    modifier = Modifier.fillMaxSize().background(EspressoDark),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Gold2)
                }
            } else {
                ShopMainScreen(profile = p, onLogout = {
                    auth.signOut()
                    user = null
                })
            }
        }
    }
}
