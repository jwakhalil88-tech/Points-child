package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BiometricAvailability
import com.example.core.ParentSecurityHelper
import com.example.data.findActivity
import com.example.ui.theme.ParentHeaderEnd
import com.example.ui.theme.ParentHeaderStart
import com.example.ui.theme.ParentPrimary
import com.example.ui.viewmodel.ParentViewModel

@Composable
fun ParentLockScreen(
    viewModel: ParentViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? FragmentActivity }
    val security by viewModel.securityState.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val isVerifying by viewModel.isVerifying.collectAsStateWithLifecycle()
    val needsRebind by viewModel.needsBiometricRebind.collectAsStateWithLifecycle()

    val bioEnabled = security?.biometricEnabled ?: true
    val bioAvailability = remember(context) { ParentSecurityHelper.checkBiometricAvailability(context) }

    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    fun triggerRealBiometric() {
        val act = activity ?: return
        ParentSecurityHelper.launchRealBiometricPrompt(
            activity = act,
            onSuccess = { viewModel.unlockWithBiometricSuccess() },
            onKeyInvalidated = { viewModel.onBiometricInvalidated() },
            onFailedAttempt = {
                viewModel.onBiometricError("البصمة غير مطابقة. يرجى استخدام إصبعك المسجّل في إعدادات الجهاز فقط.")
            },
            onError = { msg -> viewModel.onBiometricError(msg) }
        )
    }

    // Automatically open the REAL OS BiometricPrompt when ready
    LaunchedEffect(bioEnabled, bioAvailability, activity, needsRebind) {
        if (bioEnabled && !needsRebind && bioAvailability == BiometricAvailability.READY && activity != null) {
            triggerRealBiometric()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ParentHeaderStart, ParentHeaderEnd, Color(0xFFF6ECF2))
                )
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 440.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier.size(84.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "حماية حساب الأب",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "بوابة الأب المحمية",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "لا تُفتح إلا ببصمتك الحقيقية المسجّلة على هذا الجهاز أو بكلمة المرور",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))

                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(22.dp)
                    ) {
                        if (bioEnabled && !needsRebind && bioAvailability == BiometricAvailability.READY) {
                            OutlinedButton(
                                onClick = { triggerRealBiometric() },
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("biometric_unlock_button")
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = ParentPrimary)
                                Spacer(Modifier.width(8.dp))
                                Text("الدخول بالبصمة الحقيقية", style = MaterialTheme.typography.titleMedium)
                            }
                        } else if (bioEnabled && bioAvailability != BiometricAvailability.READY) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when (bioAvailability) {
                                        BiometricAvailability.NONE_ENROLLED ->
                                            "تنبيه أمان: لا توجد بصمة مسجلة في إعدادات الهاتف حالياً. أدخل كلمة المرور للدخول."
                                        BiometricAvailability.NO_HARDWARE ->
                                            "هذا الجهاز لا يدعم قارئ البصمة القوي. أدخل كلمة المرور للدخول."
                                        else ->
                                            "مستشعر البصمة غير جاهز حالياً. استخدم كلمة المرور."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("كلمة مرور الأب") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { viewModel.unlockWithPassword(password) }
                            ),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (passwordVisible) "إخفاء كلمة المرور" else "إظهار كلمة المرور"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("parent_password_input")
                        )

                        authError?.let { err ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.unlockWithPassword(password) },
                            enabled = !isVerifying,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("parent_password_submit_button")
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.dp)
                            } else {
                                Text("فتح لوحة الأب", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("lock_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("تسجيل الخروج من الحساب")
                        }
                    }
                }
            }
        }
    }
}
