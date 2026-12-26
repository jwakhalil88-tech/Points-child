package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.FamilyUtils
import com.example.ui.components.AppBrandEmblem
import com.example.ui.components.ChildAvatar
import com.example.ui.components.GirlsWallpaperBackground
import com.example.ui.theme.ParentPrimary
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.SessionViewModel

@Composable
fun FamilySetupScreen(
    viewModel: SessionViewModel,
    userDisplayName: String,
    userEmail: String,
    onSignOut: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorMessage.collectAsStateWithLifecycle()
    val pendingReq by viewModel.myJoinRequest.collectAsStateWithLifecycle()

    var selectedMode by remember { mutableStateOf("parent") } // "parent" | "child"
    var familyName by remember { mutableStateOf("عائلة جوى وإيما") }
    var inviteCode by remember { mutableStateOf("") }
    var chosenChild by remember { mutableStateOf(FamilyUtils.CHILD_JAWA) }

    GirlsWallpaperBackground(overlayAlpha = 0.22f) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.widthIn(max = 500.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "مرحباً $userDisplayName",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("setup_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("خروج")
                    }
                }

                Spacer(Modifier.height(16.dp))
                AppBrandEmblem(size = 80.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "إعداد أجهزة العائلة",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "اختر دور هذا الجهاز لمرة واحدة فقط، وبعدها يفتح مباشرةً",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                if (pendingReq != null && pendingReq?.status == "pending") {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                Icons.Rounded.HourglassTop,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "بانتظار موافقة بابا",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "تم إرسال طلب ربط هذا الهاتف بحساب «${FamilyUtils.childDisplayName(pendingReq!!.requestedChild)}». افتح تطبيق بابا واضغط «موافقة» ليظهر عالمك فوراً!",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    return@Column
                }

                // Role toggle buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = selectedMode == "parent",
                        onClick = { selectedMode = "parent"; viewModel.clearFeedback() },
                        label = { Text("جهاز الأب (رئيسي)") },
                        leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("role_parent_chip")
                    )
                    FilterChip(
                        selected = selectedMode == "child",
                        onClick = { selectedMode = "child"; viewModel.clearFeedback() },
                        label = { Text("جهاز طفلة (فرعي)") },
                        leadingIcon = { Icon(Icons.Rounded.ChildCare, contentDescription = null) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("role_child_chip")
                    )
                }

                Spacer(Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        if (selectedMode == "parent") {
                            Text(
                                text = "إنشاء حساب العائلة (للأب فقط)",
                                style = MaterialTheme.typography.titleLarge,
                                color = ParentPrimary
                            )
                            Text(
                                text = "سيُنشئ التطبيق حساباً باسم جوى (14/8/2015) وإيما (10/7/2017) مع رمز عائلة سري لربط هاتفيهما وحماية صفحتك ببصمتك الحقيقية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = familyName,
                                onValueChange = { familyName = it },
                                label = { Text("اسم العائلة") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("family_name_input")
                            )
                            Button(
                                onClick = { viewModel.createFamily(familyName, userDisplayName) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_family_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("إنشاء العائلة والمتابعة", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        } else {
                            Text(
                                text = "ربط هاتف الطفلة برمز العائلة",
                                style = MaterialTheme.typography.titleLarge,
                                color = RosePrimary
                            )
                            Text(
                                text = "أدخلي الرمز الظاهر في شاشة بابا، ثم اختاري اسمك ليصله إشعار الموافقة.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = inviteCode,
                                onValueChange = { inviteCode = it.uppercase() },
                                label = { Text("رمز العائلة (مثال: JE123456)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("invite_code_input")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ChildChoiceCard(
                                    childId = FamilyUtils.CHILD_JAWA,
                                    selected = chosenChild == FamilyUtils.CHILD_JAWA,
                                    onClick = { chosenChild = FamilyUtils.CHILD_JAWA },
                                    modifier = Modifier.weight(1f).testTag("choose_jawa_card")
                                )
                                ChildChoiceCard(
                                    childId = FamilyUtils.CHILD_EMMA,
                                    selected = chosenChild == FamilyUtils.CHILD_EMMA,
                                    onClick = { chosenChild = FamilyUtils.CHILD_EMMA },
                                    modifier = Modifier.weight(1f).testTag("choose_emma_card")
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.requestJoinFamily(inviteCode, chosenChild, userDisplayName)
                                },
                                enabled = !isBusy && inviteCode.isNotBlank(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_join_button")
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(22.dp), Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("إرسال طلب الربط لبابا", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }

                        statusMsg?.let {
                            Surface(color = SuccessContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(it, color = SuccessGreen, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                            }
                        }
                        errorMsg?.let {
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(it, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildChoiceCard(
    childId: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) RosePrimary else MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            ChildAvatar(childId = childId, size = 56.dp)
            Spacer(Modifier.height(6.dp))
            Text(
                text = FamilyUtils.childDisplayName(childId),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
