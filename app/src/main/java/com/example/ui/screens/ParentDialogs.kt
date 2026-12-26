package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.FamilyUtils
import com.example.data.ChildProfile
import com.example.data.DailyTask
import com.example.data.RewardItem
import com.example.ui.components.REWARD_AND_TASK_ICONS
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdjustPointsDialog(
    child: ChildProfile,
    initialPositive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (delta: Long, reason: String) -> Unit
) {
    var isPositive by remember { mutableStateOf(initialPositive) }
    var amountText by remember { mutableStateOf("100") }
    var reasonText by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val quickAmounts = listOf("50", "100", "250", "500")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isPositive) "منح نقاط لـ ${child.name}" else "خصم نقاط من ${child.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = isPositive,
                        onClick = { isPositive = true },
                        label = { Text("مكافأة (+)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = !isPositive,
                        onClick = { isPositive = false },
                        label = { Text("خصم (−)") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickAmounts.forEach { preset ->
                        FilterChip(
                            selected = amountText == preset,
                            onClick = { amountText = preset },
                            label = { Text(preset) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("قيمة النقاط") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("points_amount_input")
                )
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { reasonText = it },
                    label = { Text(if (isPositive) "سبب المكافأة" else "سبب الخصم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("points_reason_input")
                )
                localError?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amountText.toLongOrNull()
                    if (value == null || value <= 0L || value > 100_000L) {
                        localError = "أدخل عدداً صحيحاً بين 1 و 100000"
                    } else {
                        onConfirm(if (isPositive) value else -value, reasonText)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPositive) SuccessGreen else DangerRed
                ),
                modifier = Modifier.testTag("confirm_points_button")
            ) {
                Text(if (isPositive) "منح النقاط" else "خصم النقاط")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RewardEditorDialog(
    existing: RewardItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, price: Long, iconKey: String, target: String, available: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var priceText by remember { mutableStateOf(existing?.pricePoints?.toString() ?: "500") }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "gift") }
    var target by remember { mutableStateOf(existing?.targetChild ?: "all") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "إضافة هدية جديدة" else "تعديل الهدية") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم الهدية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("reward_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter(Char::isDigit) },
                    label = { Text("السعر بالنقاط") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("reward_price_input")
                )
                Text("لمن هذه الهدية؟", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("all" to "كلاهما", FamilyUtils.CHILD_JAWA to "جوى", FamilyUtils.CHILD_EMMA to "إيما").forEach { (id, label) ->
                        FilterChip(
                            selected = target == id,
                            onClick = { target = id },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                Text("أيقونة الهدية", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    REWARD_AND_TASK_ICONS.take(8).forEach { opt ->
                        FilterChip(
                            selected = iconKey == opt.key,
                            onClick = { iconKey = opt.key },
                            label = { Text(opt.label) },
                            leadingIcon = { Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                localError?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull()
                    when {
                        title.isBlank() -> localError = "يرجى كتابة اسم الهدية"
                        price == null || price <= 0L -> localError = "أدخل سعراً صحيحاً بالنقاط"
                        else -> onSave(title, desc, price, iconKey, target, existing?.available ?: true)
                    }
                },
                modifier = Modifier.testTag("save_reward_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun DiscountEditorDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, percent: Long, startKey: String, endKey: String, target: String, occasion: String) -> Unit
) {
    val today = remember { FamilyUtils.todayDateKey() }
    var title by remember { mutableStateOf("") }
    var percentText by remember { mutableStateOf("20") }
    var startKey by remember { mutableStateOf(today) }
    var endKey by remember { mutableStateOf(today) }
    var target by remember { mutableStateOf("all") }
    var occasion by remember { mutableStateOf("special") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("إضافة عرض خصم أو مناسبة") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("اختصار سريع لأعياد الميلاد:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = occasion == "birthday" && target == FamilyUtils.CHILD_JAWA,
                        onClick = {
                            val (s, e) = FamilyUtils.upcomingBirthdayDateRange(FamilyUtils.CHILD_JAWA)
                            title = "خصم عيد ميلاد جوى 🎂"
                            percentText = "30"
                            startKey = s; endKey = e
                            target = FamilyUtils.CHILD_JAWA
                            occasion = "birthday"
                        },
                        label = { Text("عيد جوى") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = occasion == "birthday" && target == FamilyUtils.CHILD_EMMA,
                        onClick = {
                            val (s, e) = FamilyUtils.upcomingBirthdayDateRange(FamilyUtils.CHILD_EMMA)
                            title = "خصم عيد ميلاد إيما 🎂"
                            percentText = "30"
                            startKey = s; endKey = e
                            target = FamilyUtils.CHILD_EMMA
                            occasion = "birthday"
                        },
                        label = { Text("عيد إيما") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الخصم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("discount_title_input")
                )
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it.filter(Char::isDigit) },
                    label = { Text("نسبة الخصم % (1 إلى 90)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("discount_percent_input")
                )
                OutlinedTextField(
                    value = startKey,
                    onValueChange = { startKey = it },
                    label = { Text("من تاريخ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endKey,
                    onValueChange = { endKey = it },
                    label = { Text("إلى تاريخ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("all" to "الجميع", FamilyUtils.CHILD_JAWA to "جوى", FamilyUtils.CHILD_EMMA to "إيما").forEach { (id, label) ->
                        FilterChip(
                            selected = target == id,
                            onClick = { target = id },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                localError?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pct = percentText.toLongOrNull()
                    val dateRe = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
                    when {
                        title.isBlank() -> localError = "أدخل عنوان العرض"
                        pct == null || pct !in 1L..90L -> localError = "النسبة بين 1 و 90"
                        !startKey.matches(dateRe) || !endKey.matches(dateRe) || startKey > endKey ->
                            localError = "صيغة التاريخ غير صحيحة"
                        else -> onSave(title, pct, startKey, endKey, target, occasion)
                    }
                },
                modifier = Modifier.testTag("save_discount_button")
            ) { Text("تفعيل الخصم") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    existing: DailyTask?,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, points: Long, iconKey: String, target: String, active: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var pointsText by remember { mutableStateOf(existing?.points?.toString() ?: "100") }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "star") }
    var target by remember { mutableStateOf(existing?.targetChild ?: "all") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (existing == null) "مهمة يومية متكررة" else "تعديل المهمة") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("اسم المهمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("تفاصيل (اختياري)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pointsText,
                    onValueChange = { pointsText = it.filter(Char::isDigit) },
                    label = { Text("قيمة النقاط عند الإنجاز") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("task_points_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("all" to "الجميع", FamilyUtils.CHILD_JAWA to "جوى", FamilyUtils.CHILD_EMMA to "إيما").forEach { (id, label) ->
                        FilterChip(
                            selected = target == id,
                            onClick = { target = id },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    REWARD_AND_TASK_ICONS.drop(6).forEach { opt ->
                        FilterChip(
                            selected = iconKey == opt.key,
                            onClick = { iconKey = opt.key },
                            label = { Text(opt.label) },
                            leadingIcon = { Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                localError?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = pointsText.toLongOrNull()
                    when {
                        title.isBlank() -> localError = "أدخل اسم المهمة"
                        pts == null || pts !in 1L..10_000L -> localError = "النقاط بين 1 و 10000"
                        else -> onSave(title, desc, pts, iconKey, target, existing?.active ?: true)
                    }
                },
                modifier = Modifier.testTag("save_task_button")
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
fun ChangePasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var pass1 by remember { mutableStateOf("") }
    var pass2 by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("تغيير كلمة مرور الأب") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pass1,
                    onValueChange = { pass1 = it },
                    label = { Text("كلمة المرور الجديدة") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pass2,
                    onValueChange = { pass2 = it },
                    label = { Text("تأكيد كلمة المرور") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = DangerRed, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    pass1.length < 6 -> err = "كلمة المرور يجب أن تكون 6 أحرف على الأقل"
                    pass1 != pass2 -> err = "كلمتا المرور غير متطابقتين"
                    else -> onConfirm(pass1)
                }
            }) { Text("تحديث") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
