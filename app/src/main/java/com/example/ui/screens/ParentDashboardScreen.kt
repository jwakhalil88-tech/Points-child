package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.NotificationHelper
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.RewardItem
import com.example.ui.theme.JawaEmmaTheme
import com.example.ui.theme.ParentPrimary
import com.example.ui.viewmodel.ParentViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentDashboardScreen(
    viewModel: ParentViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val familyState by viewModel.familyState.collectAsStateWithLifecycle()
    val childrenState by viewModel.childrenState.collectAsStateWithLifecycle()
    val security by viewModel.securityState.collectAsStateWithLifecycle()
    val pointLogs by viewModel.pointLogs.collectAsStateWithLifecycle()
    val rewards by viewModel.rewards.collectAsStateWithLifecycle()
    val discounts by viewModel.discounts.collectAsStateWithLifecycle()
    val dailyTasks by viewModel.dailyTasks.collectAsStateWithLifecycle()
    val completions by viewModel.taskCompletions.collectAsStateWithLifecycle()
    val redemptions by viewModel.redemptions.collectAsStateWithLifecycle()
    val joinRequests by viewModel.joinRequests.collectAsStateWithLifecycle()
    val previewChildId by viewModel.previewChildId.collectAsStateWithLifecycle()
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

    // Forward live pending requests to real OS Notifications on Father's phone
    LaunchedEffect(Unit) {
        viewModel.notificationEvents.collect { evt ->
            NotificationHelper.notifyParent(context, evt.id, evt.title, evt.message)
        }
    }

    // Previewing a daughter's pink screen (ONLY available inside Father's unlocked dashboard)
    val previewId = previewChildId
    if (previewId != null) {
        BackHandler { viewModel.closeChildPreview() }
        val child = (childrenState as? UiState.Success)?.data?.firstOrNull { it.childId == previewId }
        val childLogs = pointLogs.filter { it.childId == previewId }
        val childRewards = rewards.filter { it.available && (it.targetChild == "all" || it.targetChild == previewId) }
        val childDiscounts = discounts.filter { it.active && (it.targetChild == "all" || it.targetChild == previewId) }
        val childTasks = dailyTasks.filter { it.active && (it.targetChild == "all" || it.targetChild == previewId) }
        val childCompletions = completions.filter { it.childId == previewId }
        val childOrders = redemptions.filter { it.childId == previewId }

        JawaEmmaTheme(isParentMode = false) {
            ChildHomeContent(
                childProfile = child,
                pointLogs = childLogs,
                rewards = childRewards,
                discounts = childDiscounts,
                dailyTasks = childTasks,
                taskCompletions = childCompletions,
                redemptions = childOrders,
                isParentPreview = true,
                onExitPreview = { viewModel.closeChildPreview() },
                onCompleteTask = {},
                onRedeemGift = { _, _, _ -> },
                onSignOut = null,
                snackbarHostState = snackbarHostState
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var adjustTarget by remember { mutableStateOf<Pair<ChildProfile, Boolean>?>(null) }
    var showRewardDialog by remember { mutableStateOf(false) }
    var editingReward by remember { mutableStateOf<RewardItem?>(null) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val pendingCount = remember(joinRequests, redemptions, completions) {
        joinRequests.count { it.status == "pending" } +
            redemptions.count { it.status == "pending" || it.status == "approved" } +
            completions.count { it.status == "pending" }
    }

    val family = (familyState as? UiState.Success)?.data
    val children = (childrenState as? UiState.Success)?.data.orEmpty()

    val tabTitles = listOf("الرئيسية", "الطلبات", "المتجر", "المهام")

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = family?.familyName ?: "لوحة الأب",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "حساب الأب المحمي • مزامنة مباشرة",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.lockDashboard() },
                            modifier = Modifier.testTag("lock_now_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = "قفل لوحة الأب", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ParentPrimary)
                )
            },
            bottomBar = {
                if (!isWide) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            label = { Text(tabTitles[0]) },
                            modifier = Modifier.testTag("parent_tab_home")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                BadgedBox(badge = { if (pendingCount > 0) Badge { Text("$pendingCount") } }) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = null)
                                }
                            },
                            label = { Text(tabTitles[1]) },
                            modifier = Modifier.testTag("parent_tab_inbox")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                            label = { Text(tabTitles[2]) },
                            modifier = Modifier.testTag("parent_tab_store")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            label = { Text(tabTitles[3]) },
                            modifier = Modifier.testTag("parent_tab_tasks")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                            label = { Text(tabTitles[0]) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = {
                                BadgedBox(badge = { if (pendingCount > 0) Badge { Text("$pendingCount") } }) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = null)
                                }
                            },
                            label = { Text(tabTitles[1]) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                            label = { Text(tabTitles[2]) }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            label = { Text(tabTitles[3]) }
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
                        when {
                            familyState is UiState.Loading || childrenState is UiState.Loading -> {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            family == null -> {
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("جاري تحميل بيانات العائلة...")
                                }
                            }
                            else -> when (selectedTab) {
                                0 -> ParentHomeTab(
                                    family = family,
                                    children = children,
                                    pointLogs = pointLogs,
                                    onAdjustPoints = { child, isPos -> adjustTarget = child to isPos },
                                    onPreviewChild = { cid -> viewModel.openChildPreview(cid) }
                                )
                                1 -> ParentInboxTab(
                                    family = family,
                                    children = children,
                                    joinRequests = joinRequests,
                                    redemptions = redemptions,
                                    completions = completions,
                                    onApproveJoin = { viewModel.approveJoin(family, it) },
                                    onRejectJoin = { viewModel.rejectJoin(it) },
                                    onResolveOrder = { order, child, status -> viewModel.resolveOrder(order, child, status) },
                                    onResolveTask = { comp, child, approve -> viewModel.resolveTask(comp, child, approve) }
                                )
                                2 -> ParentStoreTab(
                                    rewards = rewards,
                                    discounts = discounts,
                                    onAddReward = { editingReward = null; showRewardDialog = true },
                                    onEditReward = { editingReward = it; showRewardDialog = true },
                                    onDeleteReward = { viewModel.deleteReward(it.id) },
                                    onAddDiscount = { showDiscountDialog = true },
                                    onToggleDiscount = { d, active -> viewModel.toggleDiscount(d.id, active) },
                                    onDeleteDiscount = { viewModel.deleteDiscount(it.id) }
                                )
                                else -> ParentTasksAndSettingsTab(
                                    tasks = dailyTasks,
                                    biometricEnabled = security?.biometricEnabled ?: true,
                                    onAddTask = { editingTask = null; showTaskDialog = true },
                                    onSeedStarters = { viewModel.seedStarterTasks(family) },
                                    onEditTask = { editingTask = it; showTaskDialog = true },
                                    onDeleteTask = { viewModel.deleteDailyTask(it.id) },
                                    onToggleBiometric = { viewModel.toggleBiometricSetting(it) },
                                    onChangePassword = { showPasswordDialog = true },
                                    onLockDashboard = { viewModel.lockDashboard() },
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    adjustTarget?.let { (child, isPos) ->
        AdjustPointsDialog(
            child = child,
            initialPositive = isPos,
            onDismiss = { adjustTarget = null },
            onConfirm = { delta, reason ->
                viewModel.adjustPoints(child, delta, reason)
                adjustTarget = null
            }
        )
    }

    if (showRewardDialog && family != null) {
        RewardEditorDialog(
            existing = editingReward,
            onDismiss = { showRewardDialog = false },
            onSave = { title, desc, price, iconKey, target, available ->
                viewModel.saveReward(family, editingReward?.id, title, desc, price, iconKey, target, available)
                showRewardDialog = false
            }
        )
    }

    if (showDiscountDialog && family != null) {
        DiscountEditorDialog(
            onDismiss = { showDiscountDialog = false },
            onSave = { title, percent, startKey, endKey, target, occasion ->
                viewModel.saveDiscount(family, title, percent, startKey, endKey, target, occasion)
                showDiscountDialog = false
            }
        )
    }

    if (showTaskDialog && family != null) {
        TaskEditorDialog(
            existing = editingTask,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, points, iconKey, target, active ->
                viewModel.saveDailyTask(family, editingTask?.id, title, desc, points, iconKey, target, active)
                showTaskDialog = false
            }
        )
    }

    if (showPasswordDialog) {
        ChangePasswordDialog(
            onDismiss = { showPasswordDialog = false },
            onConfirm = { newPass ->
                viewModel.changePassword(newPass)
                showPasswordDialog = false
            }
        )
    }
}
