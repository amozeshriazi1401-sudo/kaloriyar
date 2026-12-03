package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.utils.LocalAppLanguage
import com.example.utils.fmtInt
import com.example.utils.tr
import com.example.viewmodel.AppTab

private data class TourStep(
    val tab: AppTab,
    val icon: ImageVector,
    val badgeFa: String,
    val badgeEn: String,
    val titleFa: String,
    val titleEn: String,
    val bodyFa: String,
    val bodyEn: String,
    val tipFa: String,
    val tipEn: String
)

private val TOUR_STEPS = listOf(
    TourStep(
        tab = AppTab.DASHBOARD,
        icon = Icons.Rounded.Home,
        badgeFa = "بخش خانه (صفحه اصلی)",
        badgeEn = "Home Dashboard",
        titleFa = "خوش آمدید! کنترل روزانه کالری و آب",
        titleEn = "Welcome! Daily Calories & Water",
        bodyFa = "اینجا حلقه کالری باقیمانده کنار کل کالری و مصرف‌شده، نوارهای زنده پروتئین، کربوهیدرات و چربی، سهم هر وعده و ردیاب آب روزانه را یکجا می‌بینید.",
        bodyEn = "Track your remaining calorie ring alongside total & consumed calories, live protein/carbs/fat bars, per-meal budgets, and water intake in one place.",
        tipFa = "نکته: با دکمه‌های + و − می‌توانید سریع لیوان آب اضافه کنید یا برای دیدن جزئیات کالری سوزانده‌شده روی «ورزش» ضربه بزنید.",
        tipEn = "Tip: Tap + / − to log water glasses, or tap Exercise to view your detailed calorie burn breakdown."
    ),
    TourStep(
        tab = AppTab.FOOD,
        icon = Icons.Rounded.RestaurantMenu,
        badgeFa = "بخش ثبت غذا",
        badgeEn = "Food Logger",
        titleFa = "ثبت آسان غذاهای ایرانی و پیشنهاد هوشمند",
        titleEn = "Log Iranian Foods & Smart Picks",
        bodyFa = "بیش از ۷۰۰ غذا، خورشت، میوه و نوشیدنی ایرانی با واحدهای آشنا (قاشق، کفگیر، کف دست، عدد، گرم) همراه با تب «پیشنهاد هوشمند» متناسب با کالری باقیمانده هر وعده آماده است.",
        bodyEn = "Search 700+ foods, stews, fruits & drinks with familiar units, plus Smart Meal Suggestions tailored to your selected meal and remaining calories.",
        tipFa = "نکته: می‌توانید فایل‌های JSON غذا را مستقیم وارد برنامه کنید تا گروهی اضافه شوند، یا از «ثبت هوشمند با AI» استفاده کنید.",
        tipEn = "Tip: Import JSON food files directly in bulk, or use Smart Link Import & Custom Food anytime."
    ),
    TourStep(
        tab = AppTab.ACTIVITY,
        icon = Icons.Rounded.DirectionsWalk,
        badgeFa = "ورزش و قدم‌شمار خودکار",
        badgeEn = "Activity & Auto Pedometer",
        titleFa = "قدم‌شمار خودکار سخت‌افزاری و ثبت ورزش",
        titleEn = "Hardware Auto Step Counter & Workouts",
        bodyFa = "اگر گوشی شما سنسور قدم‌شمار داشته باشد، با دادن مجوز دسترسی در این صفحه قدم‌های روزانه مثل سامسونگ هلث به‌صورت خودکار شمرده و کالری آن ثبت می‌شود.",
        bodyEn = "If your phone has a built-in step sensor, grant Activity Recognition permission here to automatically count daily steps and sync burned calories.",
        tipFa = "نکته: علاوه بر قدم‌شمار خودکار، می‌توانید قدم‌ها را دستی وارد کنید یا از لیست ورزش‌ها با محاسبه دقیق MET استفاده کنید.",
        tipEn = "Tip: You can also log steps manually or pick workouts from the MET exercise catalog."
    ),
    TourStep(
        tab = AppTab.ANALYTICS,
        icon = Icons.Rounded.BarChart,
        badgeFa = "گزارش‌ها و تحلیل هوش مصنوعی",
        badgeEn = "Reports & AI Diet Export",
        titleFa = "روند وزن و گزارش قابل کپی برای هوش مصنوعی",
        titleEn = "Weight Forecast & Copyable AI Reports",
        bodyFa = "وزن خود را ثبت کنید تا نمودار روند و پیش‌بینی تاریخ رسیدن به هدف رسم شود. همچنین می‌توانید گزارش ۷ روزه تا ۶ ماهه را کپی کرده و برای تحلیل به هوش مصنوعی بدهید.",
        bodyEn = "Log your weight to see a 7-day trend forecast, inspect the calendar, and copy structured 7-day to 6-month diet reports for AI review.",
        tipFa = "نکته: در کارت «گزارش متنی جامع»، بازه دلخواه را بزنید و دکمه «کپی گزارش» را لمس کنید.",
        tipEn = "Tip: Pick any period (7d, 10d, 1–6 months) in the AI Diet Report card and tap Copy."
    ),
    TourStep(
        tab = AppTab.SETTINGS,
        icon = Icons.Rounded.Settings,
        badgeFa = "تنظیمات و زبان برنامه",
        badgeEn = "Settings & Language",
        titleFa = "شخصی‌سازی هدف‌ها، پشتیبان‌گیری و زبان",
        titleEn = "Customize Goals, Backup & Language",
        bodyFa = "در تنظیمات می‌توانید پروفایل بدنی، درصد ماکروها، خروجی پشتیبان JSON و زبان برنامه (فارسی یا انگلیسی) را هر زمان تغییر دهید.",
        bodyEn = "Update your body profile, macro targets, JSON backup/restore, switch between Persian and English, or replay this guide anytime.",
        tipFa = "همه چیز آماده است! بزنید روی «شروع استفاده» تا به صفحه امروز برگردید.",
        tipEn = "You're all set! Tap Start Using App to return to your Today dashboard."
    )
)

@Composable
fun GuidedTourOverlay(
    onPreviewTab: (AppTab) -> Unit,
    onFinish: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TOUR_STEPS[stepIndex]
    val lang = LocalAppLanguage.current
    val isLast = stepIndex == TOUR_STEPS.lastIndex

    // Switch underlying tab live so the user sees the real section being explained
    LaunchedEffect(stepIndex) {
        onPreviewTab(step.tab)
    }

    BackHandler {
        if (stepIndex > 0) {
            stepIndex -= 1
        } else {
            onFinish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // block accidental background clicks during tour
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp)
            .testTag("guided_tour_overlay"),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = PureWhiteSurface,
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 12.dp,
            border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Row: Step badge + Skip button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tr(
                                    "راهنمای مرحله ${fmtInt(stepIndex + 1)} از ${fmtInt(TOUR_STEPS.size)}",
                                    "Guide Step ${fmtInt(stepIndex + 1)} of ${fmtInt(TOUR_STEPS.size)}"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                    }

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("guided_tour_skip_button")
                    ) {
                        Text(
                            text = tr("رد کردن", "Skip"),
                            color = InkMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Animated Step Content
                AnimatedContent(
                    targetState = step,
                    label = "guided_tour_step_content"
                ) { current ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(EmeraldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = current.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (lang.isEnglish) current.badgeEn else current.badgeFa,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronAccent
                                )
                                Text(
                                    text = if (lang.isEnglish) current.titleEn else current.titleFa,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Text(
                            text = if (lang.isEnglish) current.bodyEn else current.bodyFa,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Surface(
                            color = SaffronContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WarmBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (lang.isEnglish) current.tipEn else current.tipFa,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Step Indicator Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TOUR_STEPS.indices.forEach { idx ->
                        val active = idx == stepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (active) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (active) EmeraldPrimary else SoftCreamVariant)
                        )
                    }
                }

                // Navigation Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (stepIndex > 0) {
                        OutlinedButton(
                            onClick = { stepIndex -= 1 },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WarmBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("guided_tour_prev_button")
                        ) {
                            Text(
                                text = tr("قبلی", "Back"),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) {
                                onFinish()
                            } else {
                                stepIndex += 1
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("guided_tour_next_button")
                    ) {
                        if (isLast) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isLast) tr("شروع استفاده", "Start Using App") else tr("مرحله بعدی", "Next"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
