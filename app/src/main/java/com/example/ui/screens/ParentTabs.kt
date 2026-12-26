package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FamilyUtils
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.DiscountCampaign
import com.example.data.Family
import com.example.data.JoinRequest
import com.example.data.PointLog
import com.example.data.RedemptionOrder
import com.example.data.RewardItem
import com.example.data.TaskCompletion
import com.example.ui.components.BirthdayBanner
import com.example.ui.components.ChildAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LevelProgressCard
import com.example.ui.components.PeriodStatsRow
import com.example.ui.components.iconForKey
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.ParentPrimary
import com.example.ui.theme.ParentPrimaryContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun ParentHomeTab(
    family: Family,
    children: List<ChildProfile>,
    pointLogs: List<PointLog>,
    onAdjustPoints: (ChildProfile, Boolean) -> Unit,
    onPreviewChild: (String) -> Unit
) {
    val context = LocalContext.current
    val todayKey = FamilyUtils.todayDateKey()
    val weekKey = FamilyUtils.currentWeekKey()
    val monthKey = FamilyUtils.currentMonthKey()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = ParentPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "رمز ربط أجهزة البنات",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = family.inviteCode,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        val linkedText = buildString {
                            append("جوى: ${if (!family.jawaUid.isNullOrBlank()) "مربوطة ✓" else "بانتظار الربط"}")
                            append("  •  ")
                            append("إيما: ${if (!family.emmaUid.isNullOrBlank()) "مربوطة ✓" else "بانتظار الربط"}")
                        }
                        Text(
                            text = linkedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("invite_code", family.inviteCode))
                            Toast.makeText(context, "تم نسخ الرمز: ${family.inviteCode}", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_invite_code_button")
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = CircleShape,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "نسخ رمز العائلة",
                                tint = Color.White,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        items(children, key = { it.childId }) { child ->
            val logs = pointLogs.filter { it.childId == child.childId }
            val todayPts = logs.filter { it.dateKey == todayKey && it.delta > 0 }.sumOf { it.delta }
            val weekPts = logs.filter { it.weekKey == weekKey && it.delta > 0 }.sumOf { it.delta }
            val monthPts = logs.filter { it.monthKey == monthKey && it.delta > 0 }.sumOf { it.delta }
            val level = FamilyUtils.calculateLevel(child.totalPoints.toInt())
            val ageInfo = FamilyUtils.calculateAgeAndBirthday(child.birthDateIso)

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth().testTag("parent_child_card_${child.childId}")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChildAvatar(childId = child.childId, size = 62.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(child.name, style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    text = "${ageInfo.years} سنة و${ageInfo.months} شهر • ${level.current.title} ${level.current.badgeSymbol}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(color = RoseContainer, shape = RoundedCornerShape(50)) {
                            Text(
                                text = "${child.totalPoints} نقطة",
                                style = MaterialTheme.typography.titleMedium,
                                color = RosePrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    BirthdayBanner(child.name, ageInfo)
                    PeriodStatsRow(todayPts, weekPts, monthPts)
                    LevelProgressCard(level, child.totalPoints)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onAdjustPoints(child, true) },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("award_points_${child.childId}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مكافأة")
                        }
                        Button(
                            onClick = { onAdjustPoints(child, false) },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("deduct_points_${child.childId}")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("خصم")
                        }
                        OutlinedButton(
                            onClick = { onPreviewChild(child.childId) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("preview_child_${child.childId}")
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = "معاينة صفحة ${child.name}", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        if (pointLogs.isNotEmpty()) {
            item {
                Text("آخر الحركات", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp))
            }
            items(pointLogs.take(10), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${FamilyUtils.childDisplayName(log.childId)} • ${log.reason}",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = log.dateKey,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (log.delta > 0) "+${log.delta}" else "${log.delta}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (log.delta > 0) SuccessGreen else DangerRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ParentInboxTab(
    family: Family,
    children: List<ChildProfile>,
    joinRequests: List<JoinRequest>,
    redemptions: List<RedemptionOrder>,
    completions: List<TaskCompletion>,
    onApproveJoin: (JoinRequest) -> Unit,
    onRejectJoin: (JoinRequest) -> Unit,
    onResolveOrder: (RedemptionOrder, ChildProfile, String) -> Unit,
    onResolveTask: (TaskCompletion, ChildProfile, Boolean) -> Unit
) {
    val pendingJoins = joinRequests.filter { it.status == "pending" }
    val pendingOrders = redemptions.filter { it.status == "pending" || it.status == "approved" }
    val pendingTasks = completions.filter { it.status == "pending" }
    val childMap = children.associateBy { it.childId }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (pendingJoins.isEmpty() && pendingOrders.isEmpty() && pendingTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "لا توجد طلبات بانتظار المراجعة",
                    subtitle = "عندما تقوم جوى أو إيما بإنجاز مهمة يومية أو استبدال هدية سيصلك إشعار هنا فوراً."
                )
            }
        }

        if (pendingJoins.isNotEmpty()) {
            item { Text("طلبات ربط الأجهزة", style = MaterialTheme.typography.titleLarge) }
            items(pendingJoins, key = { it.id }) { req ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = ParentPrimary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("ربط هاتف «${FamilyUtils.childDisplayName(req.requestedChild)}»", style = MaterialTheme.typography.titleMedium)
                                Text("الحساب: ${req.displayName}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApproveJoin(req) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("موافقة وربط") }
                            OutlinedButton(
                                onClick = { onRejectJoin(req) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("رفض") }
                        }
                    }
                }
            }
        }

        if (pendingOrders.isNotEmpty()) {
            item { Text("طلبات استبدال الهدايا 🎁", style = MaterialTheme.typography.titleLarge) }
            items(pendingOrders, key = { it.id }) { order ->
                val child = childMap[order.childId] ?: return@items
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${child.name} تطلب: ${order.rewardTitle}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (order.discountPercent > 0) {
                                        "السعر بعد خصم ${order.discountPercent}%: ${order.finalPoints} نقطة (الأصل: ${order.originalPoints})"
                                    } else {
                                        "القيمة: ${order.finalPoints} نقطة"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (order.status == "approved") SuccessContainer else GoldContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (order.status == "approved") "قيد التسليم" else "جديد",
                                    color = if (order.status == "approved") SuccessGreen else OnGoldContainer,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (order.status == "pending") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onResolveOrder(order, child, "approved") },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("موافقة وخصم")
                                }
                                OutlinedButton(
                                    onClick = { onResolveOrder(order, child, "rejected") },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("رفض")
                                }
                            }
                        } else {
                            Button(
                                onClick = { onResolveOrder(order, child, "delivered") },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("تأكيد تسليم الهدية 🎉") }
                        }
                    }
                }
            }
        }

        if (pendingTasks.isNotEmpty()) {
            item { Text("مهام يومية بانتظار الاعتماد ⭐", style = MaterialTheme.typography.titleLarge) }
            items(pendingTasks, key = { it.id }) { comp ->
                val child = childMap[comp.childId] ?: return@items
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                        Text("${child.name} أنجزت: ${comp.taskTitle}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "التاريخ: ${comp.dateKey} • المكافأة: +${comp.points} نقطة",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onResolveTask(comp, child, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("اعتماد (+${comp.points})") }
                            OutlinedButton(
                                onClick = { onResolveTask(comp, child, false) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("إرجاع") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentStoreTab(
    rewards: List<RewardItem>,
    discounts: List<DiscountCampaign>,
    onAddReward: () -> Unit,
    onEditReward: (RewardItem) -> Unit,
    onDeleteReward: (RewardItem) -> Unit,
    onAddDiscount: () -> Unit,
    onToggleDiscount: (DiscountCampaign, Boolean) -> Unit,
    onDeleteDiscount: (DiscountCampaign) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("الهدايا المتوفرة (${rewards.size})", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddReward, modifier = Modifier.height(48.dp).testTag("add_reward_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة هدية")
                }
            }
        }

        if (rewards.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "المتجر فارغ حالياً",
                    subtitle = "أضف الهدايا وحدد سعر كل هدية بالنقاط لتظهر فوراً في هاتفي جوى وإيما."
                )
            }
        } else {
            items(rewards, key = { it.id }) { reward ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Surface(color = RoseContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(48.dp)) {
                            Icon(iconForKey(reward.iconKey), contentDescription = null, tint = RosePrimary, modifier = Modifier.padding(11.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reward.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${reward.pricePoints} نقطة • ${FamilyUtils.targetLabel(reward.targetChild)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEditReward(reward) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل ${reward.title}")
                        }
                        IconButton(onClick = { onDeleteReward(reward) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف ${reward.title}", tint = DangerRed)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("أيام الخصومات والمناسبات", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onAddDiscount, modifier = Modifier.height(48.dp).testTag("add_discount_button")) {
                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إضافة خصم")
                }
            }
        }

        if (discounts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalOffer,
                    title = "لا توجد عروض خصم",
                    subtitle = "أضف خصماً بنسبة مئوية لأعياد ميلاد جوى (14/8) أو إيما (10/7) أو أي مناسبة خاصة."
                )
            }
        } else {
            items(discounts, key = { it.id }) { disc ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = GoldContainer.copy(alpha = 0.65f))) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${disc.title} (${disc.percent}%)", style = MaterialTheme.typography.titleMedium, color = OnGoldContainer)
                            Text(
                                text = "من ${disc.startDateKey} إلى ${disc.endDateKey} • ${FamilyUtils.targetLabel(disc.targetChild)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnGoldContainer.copy(alpha = 0.85f)
                            )
                        }
                        Switch(checked = disc.active, onCheckedChange = { onToggleDiscount(disc, it) })
                        IconButton(onClick = { onDeleteDiscount(disc) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف ${disc.title}", tint = DangerRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParentTasksAndSettingsTab(
    tasks: List<DailyTask>,
    biometricEnabled: Boolean,
    onAddTask: () -> Unit,
    onSeedStarters: () -> Unit,
    onEditTask: (DailyTask) -> Unit,
    onDeleteTask: (DailyTask) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onChangePassword: () -> Unit,
    onLockDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("المهام اليومية المتكررة", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddTask, modifier = Modifier.height(48.dp).testTag("add_task_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("مهمة جديدة")
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TaskAlt,
                    title = "لا توجد مهام يومية بعد",
                    subtitle = "أضف مهام متكررة تصل لك إشعاراتها فور إنجازها من جوى أو إيما."
                ) {
                    OutlinedButton(onClick = onSeedStarters, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("إضافة 5 مهام يومية مقترحة")
                    }
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(14.dp)
                    ) {
                        Surface(color = ParentPrimaryContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.size(46.dp)) {
                            Icon(iconForKey(task.iconKey), contentDescription = null, tint = ParentPrimary, modifier = Modifier.padding(10.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "+${task.points} نقطة • ${FamilyUtils.targetLabel(task.targetChild)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEditTask(task) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل ${task.title}")
                        }
                        IconButton(onClick = { onDeleteTask(task) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف ${task.title}", tint = DangerRed)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("أمان حساب الأب", style = MaterialTheme.typography.titleLarge)
        }

        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = ParentPrimary)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("الدخول بالبصمة الحقيقية", style = MaterialTheme.typography.titleMedium)
                                Text("مرتبط ببصمة جهازك المسجّلة فقط", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = biometricEnabled, onCheckedChange = onToggleBiometric)
                    }

                    OutlinedButton(
                        onClick = onChangePassword,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Password, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تغيير كلمة مرور الأب")
                    }

                    OutlinedButton(
                        onClick = onLockDashboard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("قفل لوحة الأب الآن")
                    }

                    TextButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.textButtonColors(contentColor = DangerRed),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الخروج")
                    }
                }
            }
        }
    }
}
