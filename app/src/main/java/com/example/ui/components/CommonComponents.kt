package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Toys
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AgeInfo
import com.example.core.FamilyUtils
import com.example.core.LevelProgress
import com.example.ui.theme.BlushBackground
import com.example.ui.theme.EmmaAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.JawaAccent
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary

data class IconOption(val key: String, val label: String, val icon: ImageVector)

val REWARD_AND_TASK_ICONS = listOf(
    IconOption("gift", "هدية", Icons.Rounded.CardGiftcard),
    IconOption("star", "نجمة", Icons.Rounded.Star),
    IconOption("palette", "رسم", Icons.Rounded.Palette),
    IconOption("toy", "لعبة", Icons.Rounded.Toys),
    IconOption("icecream", "مثلجات", Icons.Rounded.Icecream),
    IconOption("music", "موسيقى", Icons.Rounded.MusicNote),
    IconOption("book", "قراءة", Icons.Rounded.MenuBook),
    IconOption("cleaning", "ترتيب", Icons.Rounded.CleaningServices),
    IconOption("heart", "مساعدة", Icons.Rounded.Favorite),
    IconOption("moon", "نوم", Icons.Rounded.Bedtime),
    IconOption("crown", "تاج", Icons.Rounded.WorkspacePremium),
    IconOption("sparkle", "إنجاز", Icons.Rounded.AutoAwesome)
)

fun iconForKey(key: String): ImageVector =
    REWARD_AND_TASK_ICONS.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.CardGiftcard

@Composable
fun GirlsWallpaperBackground(
    modifier: Modifier = Modifier,
    overlayAlpha: Float = 0.25f,
    content: @Composable BoxScope.() -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_girls_bg)
    } else null

    Box(modifier = modifier.fillMaxSize().background(BlushBackground)) {
        AsyncImage(
            model = R.drawable.img_girls_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.92f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BlushBackground.copy(alpha = overlayAlpha),
                            Color.White.copy(alpha = overlayAlpha + 0.10f),
                            BlushBackground.copy(alpha = overlayAlpha + 0.05f)
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun ChildAvatar(
    childId: String,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val resId = if (childId == FamilyUtils.CHILD_JAWA) R.drawable.img_avatar_jawa else R.drawable.img_avatar_emma
    val borderColor = if (childId == FamilyUtils.CHILD_JAWA) JawaAccent else EmmaAccent
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(3.dp, borderColor.copy(alpha = 0.7f), CircleShape)
            .background(Color.White)
    ) {
        AsyncImage(
            model = resId,
            contentDescription = "صورة ${FamilyUtils.childDisplayName(childId)}",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().clip(CircleShape)
        )
    }
}

@Composable
fun AppBrandEmblem(size: Dp = 88.dp, modifier: Modifier = Modifier) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_launcher_icon)
    } else null
    AsyncImage(
        model = R.drawable.img_launcher_icon,
        contentDescription = "شعار تطبيق جوى وإيما",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(size * 0.28f))
    )
}

@Composable
fun LevelProgressCard(
    levelProgress: LevelProgress,
    totalPoints: Long,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = levelProgress.progressFraction,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 300f),
        label = "level_progress"
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = GoldContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = levelProgress.current.badgeSymbol,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "المستوى الحالي",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = levelProgress.current.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = OnGoldContainer
                        )
                    }
                }
                Surface(
                    color = RoseContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$totalPoints نقطة",
                        style = MaterialTheme.typography.labelLarge,
                        color = RosePrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(50)),
                color = RosePrimary,
                trackColor = RoseContainer,
                strokeCap = StrokeCap.Round
            )
            Spacer(Modifier.height(8.dp))
            val next = levelProgress.next
            Text(
                text = if (next != null) {
                    "تبقّى ${levelProgress.pointsToNext} نقطة للوصول لمستوى «${next.title}» ${next.badgeSymbol}"
                } else {
                    levelProgress.current.encouragement
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun BirthdayBanner(name: String, ageInfo: AgeInfo, modifier: Modifier = Modifier) {
    val bgColor = if (ageInfo.isBirthdayToday) GoldContainer else Color.White.copy(alpha = 0.88f)
    val contentColor = if (ageInfo.isBirthdayToday) OnGoldContainer else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        tonalElevation = 1.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Cake,
                contentDescription = "عيد الميلاد",
                tint = if (ageInfo.isBirthdayToday) GoldTertiary else RosePrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (ageInfo.isBirthdayToday) {
                    "عيد ميلاد سعيد يا $name! اليوم أتممتِ ${ageInfo.years} سنة 🎉"
                } else {
                    "العمر: ${ageInfo.years} سنة و${ageInfo.months} شهر • متبقّي ${ageInfo.daysUntilNextBirthday} يوم لعيد ميلادك (${ageInfo.birthDisplayArabic})"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (ageInfo.isBirthdayToday) FontWeight.Bold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
fun PeriodStatsRow(
    todayPoints: Long,
    weekPoints: Long,
    monthPoints: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatPill("اليوم", todayPoints, Modifier.weight(1f))
        StatPill("الأسبوع", weekPoints, Modifier.weight(1f))
        StatPill("الشهر", monthPoints, Modifier.weight(1f))
    }
}

@Composable
private fun StatPill(label: String, points: Long, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (points > 0) "+$points" else "$points",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    points > 0 -> com.example.ui.theme.SuccessGreen
                    points < 0 -> com.example.ui.theme.DangerRed
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(24.dp)
        ) {
            Surface(
                color = RoseContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (action != null) {
                Spacer(Modifier.height(14.dp))
                action()
            }
        }
    }
}
