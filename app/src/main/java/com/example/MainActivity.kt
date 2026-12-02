package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.GuidedTourOverlay
import com.example.ui.components.SamsungHealthWeightDialog
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FoodLoggerScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.KaloriYarTheme
import com.example.ui.theme.LocalKaloriYarColors
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.PureWhiteSurface
import com.example.utils.AppLanguage
import com.example.utils.BiweeklyWeightReminderManager
import com.example.utils.JalaliCalendar
import com.example.utils.localizedLabel
import com.example.utils.tr
import com.example.utils.trLang
import com.example.viewmodel.AppTab
import com.example.viewmodel.KaloriYarViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchedFromWeightNotification =
            intent?.getBooleanExtra(BiweeklyWeightReminderManager.EXTRA_OPEN_WEIGH_IN, false) == true
        setContent {
            KaloriYarApp(launchedFromWeightNotification = launchedFromWeightNotification)
        }
    }
}

private data class NavItemSpec(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavItemSpec(AppTab.DASHBOARD, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(AppTab.FOOD, Icons.Rounded.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    NavItemSpec(AppTab.ACTIVITY, Icons.Rounded.DirectionsRun, Icons.Outlined.DirectionsRun),
    NavItemSpec(AppTab.ANALYTICS, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    NavItemSpec(AppTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun KaloriYarApp(
    viewModel: KaloriYarViewModel = viewModel(),
    launchedFromWeightNotification: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val pendingMeal by viewModel.pendingMealFilter.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val showGuidedTour by viewModel.showGuidedTour.collectAsStateWithLifecycle()
    val autoStepState by viewModel.autoStepState.collectAsStateWithLifecycle()
    val biweeklySchedule by viewModel.biweeklySchedule.collectAsStateWithLifecycle()
    var showManualWeightDialog by remember { mutableStateOf(launchedFromWeightNotification) }

    // Ensure onboarding is always strictly Persian & RTL on first open
    val activeThemeLanguage = if (uiState.needsOnboarding) AppLanguage.FA else language

    KaloriYarTheme(language = activeThemeLanguage, themeMode = themeMode) {
        val snackbarHostState = remember { SnackbarHostState() }
        val coroutineScope = rememberCoroutineScope()
        val context = LocalContext.current

        // Toast / Snackbar observer
        LaunchedEffect(Unit) {
            viewModel.toastMessages.collect { msg ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg)
            }
        }

        // SAF JSON Export Launcher
        val exportLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        val json = viewModel.exportBackupJson()
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        }
                        viewModel.emitToast(
                            trLang(language, "فایل پشتیبان با موفقیت ذخیره شد!", "Backup file saved successfully!")
                        )
                    } catch (_: Exception) {
                        viewModel.emitToast(
                            trLang(language, "خطا در ذخیره فایل پشتیبان", "Error saving backup file")
                        )
                    }
                }
            }
        }

        // SAF JSON Import Launcher
        val importLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        val json = context.contentResolver.openInputStream(uri)
                            ?.bufferedReader(Charsets.UTF_8)
                            ?.use { it.readText() }
                        if (!json.isNullOrBlank()) {
                            viewModel.importBackupJson(json)
                        } else {
                            viewModel.emitToast(
                                trLang(language, "فایل انتخاب‌شده خالی است", "Selected file is empty")
                            )
                        }
                    } catch (_: Exception) {
                        viewModel.emitToast(
                            trLang(language, "خطا در خواندن فایل پشتیبان", "Error reading backup file")
                        )
                    }
                }
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = EmeraldPrimary)
            }
            return@KaloriYarTheme
        }

        if (uiState.needsOnboarding) {
            OnboardingScreen(
                onComplete = { name, gender, age, height, currentWeight, targetWeight, pace, activity, weighInWeekday ->
                    viewModel.completeOnboarding(
                        name = name,
                        gender = gender,
                        age = age,
                        heightCm = height,
                        currentWeightKg = currentWeight,
                        targetWeightKg = targetWeight,
                        weeklyPace = pace,
                        activityLevel = activity,
                        weighInWeekday = weighInWeekday
                    )
                }
            )
            return@KaloriYarTheme
        }

        // Return to Dashboard when pressing back from secondary tabs
        BackHandler(enabled = !showGuidedTour && activeTab != AppTab.DASHBOARD) {
            viewModel.selectTab(AppTab.DASHBOARD)
        }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            containerColor = CreamBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = EmeraldHeroEnd,
                        contentColor = OnBrandWhite,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = PureWhiteSurface,
                        tonalElevation = 4.dp
                    ) {
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            val tabLabel = item.tab.localizedLabel(language)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = PureWhiteSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = tr("کالری‌یار", "KaloriYar"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        navItems.forEach { item ->
                            val selected = activeTab == item.tab
                            val tabLabel = item.tab.localizedLabel(language)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("rail_tab_${item.tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        label = "main_tab_transition"
                    ) { tab ->
                        when (tab) {
                            AppTab.DASHBOARD -> {
                                val isCurrentlyDark = LocalKaloriYarColors.current.isDark
                                DashboardScreen(
                                    uiState = uiState,
                                    autoStepState = autoStepState,
                                    biweeklySchedule = biweeklySchedule,
                                    isDarkTheme = isCurrentlyDark,
                                    onToggleDarkMode = { viewModel.toggleQuickDarkMode(isCurrentlyDark) },
                                    onShiftDate = viewModel::shiftDate,
                                    onSelectDate = viewModel::selectDate,
                                    onJumpToday = viewModel::jumpToToday,
                                    onAdjustWater = viewModel::adjustWater,
                                    onOpenFoodLogger = viewModel::openFoodLoggerForMeal,
                                    onOpenActivityLogger = { viewModel.selectTab(AppTab.ACTIVITY) },
                                    onOpenWeightChart = { viewModel.selectTab(AppTab.ANALYTICS) },
                                    onLogWeight = viewModel::logWeight,
                                    onQuickLogFood = viewModel::logFood,
                                    onEditFoodLog = viewModel::updateFoodLogQuantity,
                                    onDeleteFoodLog = viewModel::deleteFoodLog,
                                    onDeleteActivityLog = viewModel::deleteActivityLog
                                )
                            }

                            AppTab.FOOD -> FoodLoggerScreen(
                                uiState = uiState,
                                selectedMeal = pendingMeal,
                                onSelectMeal = viewModel::setPendingMeal,
                                onLogFood = viewModel::logFood,
                                onLogQuickAdd = viewModel::logQuickAdd,
                                onSaveCustomFood = viewModel::saveCustomFood,
                                onDeleteCustomFood = viewModel::deleteCustomFood,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onCopyFromYesterday = viewModel::copyMealFromYesterday
                            )

                            AppTab.ACTIVITY -> ActivityScreen(
                                uiState = uiState,
                                autoStepState = autoStepState,
                                needsStepRuntimePermission = viewModel.needsStepRuntimePermission(),
                                onStepPermissionResult = viewModel::onStepPermissionResult,
                                onToggleAutoSteps = viewModel::setAutoStepsEnabled,
                                onLogActivity = viewModel::logActivity,
                                onLogManualMovement = viewModel::logManualMovement,
                                onLogCustomActivity = viewModel::logCustomActivity,
                                onDeleteActivityLog = viewModel::deleteActivityLog
                            )

                            AppTab.ANALYTICS -> AnalyticsScreen(
                                uiState = uiState,
                                biweeklySchedule = biweeklySchedule,
                                needsNotificationRuntimePermission = viewModel.needsNotificationRuntimePermission(),
                                onSelectWeighInWeekday = viewModel::setBiweeklyWeighInWeekday,
                                onToggleWeighInEnabled = viewModel::setBiweeklyWeighInEnabled,
                                onNotificationPermissionResult = viewModel::onNotificationPermissionResult,
                                onSendTestWeightNotification = viewModel::sendTestWeightNotification,
                                onLogWeight = viewModel::logWeight,
                                onDeleteWeight = viewModel::deleteWeightEntry,
                                onOpenDateInDashboard = { dateKey ->
                                    viewModel.selectDate(dateKey)
                                    viewModel.selectTab(AppTab.DASHBOARD)
                                },
                                onShowMessage = viewModel::emitToast
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                currentLanguage = language,
                                currentThemeMode = themeMode,
                                biweeklySchedule = biweeklySchedule,
                                needsNotificationRuntimePermission = viewModel.needsNotificationRuntimePermission(),
                                onSelectWeighInWeekday = viewModel::setBiweeklyWeighInWeekday,
                                onToggleWeighInEnabled = viewModel::setBiweeklyWeighInEnabled,
                                onNotificationPermissionResult = viewModel::onNotificationPermissionResult,
                                onSendTestWeightNotification = viewModel::sendTestWeightNotification,
                                onOpenLogWeight = { showManualWeightDialog = true },
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onReplayGuidedTour = viewModel::replayGuidedTour,
                                onSaveProfile = viewModel::updateProfile,
                                onExportJsonClick = {
                                    exportLauncher.launch("kaloriyar-backup.json")
                                },
                                onImportJsonClick = {
                                    importLauncher.launch(arrayOf("application/json", "*/*"))
                                },
                                onClearAllData = viewModel::clearAllData
                            )
                        }
                    }
                }
            }
        }

        // Interactive Step-by-Step Guided Tour (auto-launches in Persian right after onboarding, replayable from Settings)
        if (showGuidedTour) {
            GuidedTourOverlay(
                onPreviewTab = viewModel::selectTab,
                onFinish = viewModel::dismissGuidedTour
            )
        }

        // Mandatory Biweekly Weigh-In Gate (Samsung Health-style interactive ruler dialog, non-dismissible when due)
        val shouldShowMandatoryWeighIn = !showGuidedTour && biweeklySchedule.isDueNow
        if (shouldShowMandatoryWeighIn || (!showGuidedTour && showManualWeightDialog)) {
            val sortedWeights = remember(uiState.weightEntries) {
                uiState.weightEntries.sortedBy { it.dateKey }
            }
            val latestW = sortedWeights.lastOrNull()?.weightKg ?: uiState.profile?.currentWeightKg ?: 70.0
            val targetW = uiState.profile?.targetWeightKg ?: latestW
            val heightCm = uiState.profile?.heightCm ?: 168.0
            val scheduledDayLabel = if (language.isEnglish) {
                biweeklySchedule.englishWeekdayName
            } else {
                biweeklySchedule.persianWeekdayName
            }
            SamsungHealthWeightDialog(
                initialWeightKg = latestW,
                previousWeightKg = sortedWeights.lastOrNull()?.weightKg,
                targetWeightKg = targetW,
                heightCm = heightCm,
                initialDateKey = JalaliCalendar.getTodayDateKey(),
                isMandatory = shouldShowMandatoryWeighIn,
                scheduledWeekdayLabel = scheduledDayLabel,
                onDismiss = { showManualWeightDialog = false },
                onSave = { dateKey, weightKg, note ->
                    viewModel.logWeight(dateKey, weightKg, note)
                    showManualWeightDialog = false
                }
            )
        }
    }
    }
}
