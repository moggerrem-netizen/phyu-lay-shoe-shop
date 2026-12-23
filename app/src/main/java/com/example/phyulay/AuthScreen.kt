package com.example.phyulay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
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
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(EspressoTop, EspressoDark, EspressoBottom)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-40).dp)
                .size(280.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Gold2.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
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
                    text = "ဆိုင်စီမံခန့်ခွဲမှုစနစ်သို့ ဝင်ရောက်ပါ",
                    color = AuthTextMuted,
                    fontSize = 12.5.sp
                )
            }

            Spacer(Modifier.height(28.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = { Text("အီးမေးလ်") },
                leadingIcon = {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = Gold2)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("စကားဝှက်") },
                leadingIcon = {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Gold2)
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    color = Color(0xFFFB7185),
                    fontSize = 12.5.sp
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                enabled = !loading,
                onClick = {
                    setError(null)
                    if (email.isBlank() || password.isBlank()) {
                        setError("အီးမေးလ်နှင့် စကားဝှက် ထည့်ပါ")
                        return@Button
                    }
                    loading = true
                    scope.launch {
                        try {
                            auth.signInWithEmailAndPassword(email, password).await()
                            onDone()
                        } catch (e: Exception) {
                            setError(e.message ?: "Login မအောင်မြင်ပါ")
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
                        "Login ဝင်မည်",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Text(
                text = "အကောင့်မရှိသေးပါက ဆိုင်ရှင်ထံမှ အကောင့်ဖန်တီးပေးရန် ဆက်သွယ်ပါ။\nဝန်ထမ်းများကို ဆိုင်ရှင်က App ထဲကနေပဲ အကောင့်ဖွင့်ပေးပါမည်။",
                color = AuthTextMuted,
                fontSize = 11.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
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
