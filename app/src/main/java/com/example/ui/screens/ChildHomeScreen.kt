package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DiscountedPrice
import com.example.core.FamilyUtils
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.DiscountCampaign
import com.example.data.PointLog
import com.example.data.RedemptionOrder
import com.example.data.RewardItem
import com.example.data.TaskCompletion
import com.example.ui.components.BirthdayBanner
import com.example.ui.components.ChildAvatar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GirlsWallpaperBackground
import com.example.ui.components.LevelProgressCard
import com.example.ui.components.PeriodStatsRow
import com.example.ui.components.iconForKey
import com.example.ui.theme.DangerRed
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer
import com.example.ui.viewmodel.ChildViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun ChildHomeScreen(
    viewModel: ChildViewModel,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.childProfileState.collectAsStateWithLifecycle()
    val pointLogs by viewModel.pointLogs.collectAsStateWithLifecycle()
    val rewards by viewModel.rewards.collectAsStateWithLifecycle()
    val discounts by viewModel.discounts.collectAsStateWithLifecycle()
    val dailyTasks by viewModel.dailyTasks.collectAsStateWithLifecycle()
    val completions by viewModel.taskCompletions.collectAsStateWithLifecycle()
    val redemptions by viewModel.redemptions.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val errorMsg by viewModel.errorBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg, errorMsg) {
        val msg = toastMsg ?: errorMsg
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            GirlsWallpaperBackground {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RosePrimary)
                }
            }
        }
        is UiState.Error -> {
            GirlsWallpaperBackground {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    EmptyStateCard(
                        icon = Icons.Rounded.Star,
                        title = "تعذر تحميل صفحتك",
                        subtitle = state.message
                    )
                }
            }
        }
        is UiState.Success -> {
            val profile = state.data
            val reserved = redemptions.filter { it.status == "pending" }.sumOf { it.finalPoints }
            val available = ((profile?.totalPoints ?: 0L) - reserved).coerceAtLeast(0L)
            ChildHomeContent(
                childProfile = profile,
                pointLogs = pointLogs,
                rewards = rewards,
                discounts = discounts,
                dailyTasks = dailyTasks,
                taskCompletions = completions,
                redemptions = redemptions,
                isParentPreview = false,
                onExitPreview = null,
                onCompleteTask = { task ->
                    profile?.let { viewModel.completeTask(it.parentUid, task) }
                },
                onRedeemGift = { reward, price, _ ->
                    profile?.let { viewModel.redeemGift(it.parentUid, reward, price, available) }
                },
                onSignOut = onSignOut,
                snackbarHostState = snackbarHostState
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildHomeContent(
    childProfile: ChildProfile?,
    pointLogs: List<PointLog>,
    rewards: List<RewardItem>,
    discounts: List<DiscountCampaign>,
    dailyTasks: List<DailyTask>,
    taskCompletions: List<TaskCompletion>,
    redemptions: List<RedemptionOrder>,
    isParentPreview: Boolean,
    onExitPreview: (() -> Unit)?,
    onCompleteTask: (DailyTask) -> Unit,
    onRedeemGift: (RewardItem, DiscountedPrice, Long) -> Unit,
    onSignOut: (() -> Unit)?,
    snackbarHostState: SnackbarHostState
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val todayKey = remember { FamilyUtils.todayDateKey() }
    val weekKey = remember { FamilyUtils.currentWeekKey() }
    val monthKey = remember { FamilyUtils.currentMonthKey() }

    val child = childProfile ?: ChildProfile(
        childId = FamilyUtils.CHILD_JAWA,
        name = "جوى",
        birthDateIso = FamilyUtils.JAWA_BIRTH_ISO
    )
    val reservedPoints = remember(redemptions) {
        redemptions.filter { it.status == "pending" }.sumOf { it.finalPoints }
    }
    val availablePoints = (child.totalPoints - reservedPoints).coerceAtLeast(0L)
    val level = remember(child.totalPoints) { FamilyUtils.calculateLevel(child.totalPoints.toInt()) }
    val ageInfo = remember(child.birthDateIso) { FamilyUtils.calculateAgeAndBirthday(child.birthDateIso) }
    val activeDiscounts = remember(discounts, todayKey) {
        discounts.filter { it.active && todayKey >= it.startDateKey && todayKey <= it.endDateKey }
    }

    GirlsWallpaperBackground(overlayAlpha = 0.14f) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White.copy(alpha = 0.72f)),
                    navigationIcon = {
                        if (isParentPreview && onExitPreview != null) {
                            IconButton(onClick = onExitPreview) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع للوحة الأب")
                            }
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ChildAvatar(childId = child.childId, size = 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isParentPreview) "معاينة صفحة ${child.name}" else "أهلاً يا ${child.name} 💖",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${level.current.title} ${level.current.badgeSymbol} • $availablePoints نقطة متاحة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RosePrimary
                                )
                            }
                        }
                    },
                    actions = {
                        if (!isParentPreview && onSignOut != null) {
                            IconButton(onClick = onSignOut) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "تسجيل الخروج",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White.copy(alpha = 0.94f)) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.TaskAlt, contentDescription = null) },
                        label = { Text("مهامي") },
                        modifier = Modifier.testTag("child_tab_tasks")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                        label = { Text("المتجر") },
                        modifier = Modifier.testTag("child_tab_store")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                        label = { Text("إنجازاتي") },
                        modifier = Modifier.testTag("child_tab_badges")
                    )
                }
            }
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()
                ) {
                    if (isParentPreview) {
                        item {
                            Surface(
                                color = GoldContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        "وضع المعاينة من جهاز الأب",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OnGoldContainer
                                    )
                                    onExitPreview?.let {
                                        TextButton(onClick = it) { Text("عودة") }
                                    }
                                }
                            }
                        }
                    }

                    // Header hero card
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BirthdayBanner(child.name, ageInfo)
                            LevelProgressCard(level, child.totalPoints)
                            if (reservedPoints > 0L) {
                                Surface(
                                    color = WarningContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "لديك $reservedPoints نقطة محجوزة لهدايا بانتظار موافقة بابا • الرصيد المتاح للشراء: $availablePoints نقطة",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WarningAmber,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            item {
                                val todayPts = pointLogs.filter { it.dateKey == todayKey && it.delta > 0 }.sumOf { it.delta }
                                val weekPts = pointLogs.filter { it.weekKey == weekKey && it.delta > 0 }.sumOf { it.delta }
                                val monthPts = pointLogs.filter { it.monthKey == monthKey && it.delta > 0 }.sumOf { it.delta }
                                PeriodStatsRow(todayPts, weekPts, monthPts)
                            }
                            item {
                                Text("مهامي اليومية المتكررة ✨", style = MaterialTheme.typography.titleLarge)
                            }
                            if (dailyTasks.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.TaskAlt,
                                        title = "لا توجد مهام مضافة اليوم",
                                        subtitle = "عندما يضيف بابا مهام يومية ستظهر لكِ هنا لتجمعي منها النقاط!"
                                    )
                                }
                            } else {
                                items(dailyTasks, key = { it.id }) { task ->
                                    val todayComp = taskCompletions.firstOrNull {
                                        it.taskId == task.id && it.dateKey == todayKey
                                    }
                                    Card(
                                        shape = RoundedCornerShape(20.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                                        ) {
                                            Surface(
                                                color = RoseContainer,
                                                shape = CircleShape,
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    iconForKey(task.iconKey),
                                                    contentDescription = null,
                                                    tint = RosePrimary,
                                                    modifier = Modifier.padding(11.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(task.title, style = MaterialTheme.typography.titleMedium)
                                                if (task.description.isNotBlank()) {
                                                    Text(
                                                        task.description,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    "+${task.points} نقطة",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = SuccessGreen
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            when (todayComp?.status) {
                                                "approved" -> Surface(color = SuccessContainer, shape = RoundedCornerShape(50)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("تمت!", color = SuccessGreen, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                "pending" -> Surface(color = WarningContainer, shape = RoundedCornerShape(50)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.HourglassTop, null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("بانتظار بابا", color = WarningAmber, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                                else -> Button(
                                                    onClick = { onCompleteTask(task) },
                                                    enabled = !isParentPreview,
                                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.height(48.dp).testTag("complete_task_${task.id}")
                                                ) {
                                                    Text("أنجزتها!")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            if (activeDiscounts.isNotEmpty()) {
                                items(activeDiscounts, key = { it.id }) { disc ->
                                    Surface(
                                        color = GoldContainer,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(14.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = GoldTertiary)
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = "عرض اليوم: ${disc.title} — خصم ${disc.percent}% على المتجر! 🎉",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = OnGoldContainer
                                            )
                                        }
                                    }
                                }
                            }

                            item { Text("متجر الهدايا 🎁", style = MaterialTheme.typography.titleLarge) }
                            if (rewards.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Rounded.CardGiftcard,
                                        title = "المتجر ينتظر هداياك الجميلة",
                                        subtitle = "عندما يضيف بابا الهدايا يمكنكِ استبدال نقاطك بها هنا!"
                                    )
                                }
                            } else {
                                items(rewards, key = { it.id }) { reward ->
                                    val price = FamilyUtils.computeBestDiscount(child.childId, reward, discounts, todayKey)
                                    val canAfford = availablePoints >= price.finalPoints
                                    Card(
                                        shape = RoundedCornerShape(22.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f))
                                    ) {
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(16.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    color = RoseContainer,
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.size(54.dp)
                                                ) {
                                                    Icon(
                                                        iconForKey(reward.iconKey),
                                                        contentDescription = null,
                                                        tint = RosePrimary,
                                                        modifier = Modifier.padding(13.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(reward.title, style = MaterialTheme.typography.titleMedium)
                                                    if (reward.description.isNotBlank()) {
                                                        Text(
                                                            reward.description,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                if (price.discountPercent > 0) {
                                                    Surface(color = GoldContainer, shape = RoundedCornerShape(50)) {
                                                        Text(
                                                            "-${price.discountPercent}%",
                                                            color = OnGoldContainer,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        "${price.finalPoints} نقطة",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RosePrimary
                                                    )
                                                    if (price.discountPercent > 0) {
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            "${price.originalPoints}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            textDecoration = TextDecoration.LineThrough
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = { onRedeemGift(reward, price, availablePoints) },
                                                    enabled = canAfford && !isParentPreview,
                                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                                    shape = RoundedCornerShape(14.dp),
                                                    modifier = Modifier.height(48.dp).testTag("redeem_reward_${reward.id}")
                                                ) {
                                                    Text(if (canAfford) "استبدال الآن" else "تحتاجين نقاطاً أكثر")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (redemptions.isNotEmpty()) {
                                item { Text("طلباتي السابقة", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
                                items(redemptions.take(10), key = { it.id }) { order ->
                                    val (label, bg, fg) = when (order.status) {
                                        "approved" -> Triple("قيد التجهيز", SuccessContainer, SuccessGreen)
                                        "delivered" -> Triple("تم التسليم 🎉", RoseContainer, RosePrimary)
                                        "rejected" -> Triple("مرفوض", MaterialTheme.colorScheme.errorContainer, DangerRed)
                                        else -> Triple("بانتظار بابا", WarningContainer, WarningAmber)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(order.rewardTitle, style = MaterialTheme.typography.titleMedium)
                                                Text("${order.finalPoints} نقطة", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Surface(color = bg, shape = RoundedCornerShape(50)) {
                                                Text(label, color = fg, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            item { Text("رحلة المستويات والنجوم 👑", style = MaterialTheme.typography.titleLarge) }
                            items(FamilyUtils.LEVEL_TIERS, key = { it.index }) { tier ->
                                val reached = child.totalPoints >= tier.minPoints
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (reached) Color.White else Color.White.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        width = if (level.current.index == tier.index) 2.dp else 1.dp,
                                        color = if (level.current.index == tier.index) RosePrimary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(tier.badgeSymbol, style = MaterialTheme.typography.headlineSmall)
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(tier.title, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    text = if (tier.maxPoints != null) "من ${tier.minPoints} إلى ${tier.maxPoints} نقطة" else "أكثر من 25,000 نقطة",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        if (reached) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = "تم الوصول", tint = SuccessGreen)
                                        }
                                    }
                                }
                            }

                            if (pointLogs.isNotEmpty()) {
                                item { Text("سجل نقاطي الخاص", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp)) }
                                items(pointLogs.take(15), key = { it.id }) { log ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.94f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(log.reason, style = MaterialTheme.typography.bodyLarge)
                                                Text(log.dateKey, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(
                                                if (log.delta > 0) "+${log.delta}" else "${log.delta}",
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
                }
            }
        }
    }
}
