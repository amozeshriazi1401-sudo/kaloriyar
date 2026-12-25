package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CustomFoodInput
import com.example.data.FOOD_CATEGORIES
import com.example.data.MealType
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.LocalAppLanguage
import com.example.utils.PersianTextUtils
import com.example.utils.SmartFoodAiHelper
import com.example.utils.SmartFoodParseResult
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.localizedLabel
import com.example.utils.tr
import kotlin.math.roundToInt

/**
 * Two-tab Smart AI Food Import Dialog:
 * - Tab 0 ("۱. لینک و پرامپت"): Paste any nutrition webpage URL (e.g. fitamin.ir) -> generates a ready-to-copy
 *   structured prompt for any external AI (ChatGPT, Gemini, etc.).
 * - Tab 1 ("۲. ثبت خروجی AI"): Paste the AI's JSON or structured output -> parses, lets the user review/edit,
 *   and saves directly into KaloriYar's custom food database (with optional immediate meal logging).
 */
@Composable
fun SmartFoodImportDialog(
    selectedMeal: MealType,
    onDismiss: () -> Unit,
    onSaveFoods: (foods: List<CustomFoodInput>, alsoLogToMeal: MealType?) -> Unit,
    onShowMessage: (String) -> Unit,
    initialTab: Int = 0,
    autoLaunchFilePicker: Boolean = false,
    existingNormalizedFoodNames: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val coroutineScope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) } // 0 = Prompt Builder, 1 = File / AI Output Importer

    // Tab 0 state
    var urlInput by remember { mutableStateOf("") }
    var customNameHint by remember { mutableStateOf("") }
    var promptCopied by remember { mutableStateOf(false) }

    val detectedNameFromUrl = remember(urlInput) {
        SmartFoodAiHelper.extractFoodNameHintFromUrl(urlInput)
    }
    val generatedPrompt = remember(urlInput, customNameHint) {
        SmartFoodAiHelper.buildExtractionPrompt(urlInput, customNameHint)
    }
    val canGeneratePrompt = urlInput.isNotBlank() || customNameHint.isNotBlank()

    // Tab 1 state
    var aiOutputText by remember { mutableStateOf("") }
    var loadedFileName by remember { mutableStateOf<String?>(null) }
    var isParsingFile by remember { mutableStateOf(false) }
    var parseError by remember { mutableStateOf<String?>(null) }
    var parsedFoods by remember { mutableStateOf<List<CustomFoodInput>>(emptyList()) }

    // Editable fields for single extracted food review
    var editName by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("میوه و تنقلات") }
    var editCal by remember { mutableStateOf("") }
    var editProtein by remember { mutableStateOf("") }
    var editCarbs by remember { mutableStateOf("") }
    var editFat by remember { mutableStateOf("") }
    var editSugar by remember { mutableStateOf("") }
    var editSalt by remember { mutableStateOf("") }
    var editTransFat by remember { mutableStateOf("") }
    var editUnitLabel by remember { mutableStateOf("") }
    var editUnitGrams by remember { mutableStateOf("") }
    var editMicro by remember { mutableStateOf(MicronutrientDraft()) }

    fun populateEditorFromSingle(item: CustomFoodInput) {
        editName = item.name
        editCategory = item.category
        editCal = item.caloriesPer100g.toString().removeSuffix(".0")
        editProtein = item.proteinPer100g.toString().removeSuffix(".0")
        editCarbs = item.carbsPer100g.toString().removeSuffix(".0")
        editFat = item.fatPer100g.toString().removeSuffix(".0")
        editSugar = if (item.sugarPer100g > 0.0) item.sugarPer100g.toString().removeSuffix(".0") else ""
        editSalt = if (item.saltPer100g > 0.0) item.saltPer100g.toString().removeSuffix(".0") else ""
        editTransFat = if (item.transFatPer100g > 0.0) item.transFatPer100g.toString().removeSuffix(".0") else ""
        editUnitLabel = item.customUnitLabel
        editUnitGrams = if (item.customUnitGrams > 0.0) item.customUnitGrams.toString().removeSuffix(".0") else ""
        editMicro = MicronutrientDraft.fromCustomFoodInput(item)
    }

    fun runParseAsync(raw: String, fromFileName: String? = null) {
        isParsingFile = true
        parseError = null
        coroutineScope.launch {
            val result = withContext(Dispatchers.Default) {
                SmartFoodAiHelper.parseAiFoodOutput(raw)
            }
            isParsingFile = false
            loadedFileName = fromFileName
            when (result) {
                is SmartFoodParseResult.Success -> {
                    parseError = null
                    parsedFoods = result.foods
                    if (result.foods.size == 1) {
                        populateEditorFromSingle(result.foods.first())
                    }
                }
                is SmartFoodParseResult.Error -> {
                    parsedFoods = emptyList()
                    parseError = if (lang.isEnglish) result.messageEn else result.messageFa
                }
            }
        }
    }

    fun resolveDisplayName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val colIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (colIndex >= 0 && cursor.moveToFirst()) {
                    cursor.getString(colIndex)
                } else null
            } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "foods.json"
        } catch (_: Exception) {
            "foods.json"
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        activeTab = 1
        isParsingFile = true
        parseError = null
        coroutineScope.launch {
            val displayName = withContext(Dispatchers.IO) { resolveDisplayName(uri) }
            val rawText = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                } catch (_: Exception) {
                    null
                }
            }
            if (rawText == null) {
                isParsingFile = false
                loadedFileName = null
                parsedFoods = emptyList()
                parseError = if (lang.isEnglish) {
                    "Could not read the selected file. Please choose a valid JSON or text file."
                } else {
                    "خواندن فایل انتخاب‌شده ممکن نشد. لطفاً یک فایل JSON یا متنی معتبر انتخاب کنید."
                }
            } else {
                // Keep raw text box light when importing large files to avoid UI lag
                aiOutputText = if (rawText.length <= 12_000) rawText else ""
                runParseAsync(rawText, fromFileName = displayName)
            }
        }
    }

    LaunchedEffect(autoLaunchFilePicker) {
        if (autoLaunchFilePicker) {
            filePickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }
    }

    fun readClipboardText(): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            return clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        }
        return ""
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = PureWhiteSurface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, WarmBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .widthIn(max = 560.dp)
                .testTag("smart_food_import_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SaffronContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = SaffronAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = tr("ثبت هوشمند و ورود گروهی غذا", "Smart & Batch Food Import"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = tr(
                                    "ورود مستقیم فایل JSON (گروهی) یا استخراج از لینک سایت با هوش مصنوعی",
                                    "Import JSON food files in bulk or extract from nutrition links"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("smart_food_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("بستن", "Close"),
                            tint = InkMuted
                        )
                    }
                }

                // Separate Two-Tab Switcher: 1. Prompt from Link | 2. File / AI Output Import
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmartTabPill(
                        label = tr("۱. لینک و پرامپت", "1. Link & Prompt"),
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_food_tab_prompt")
                    )
                    SmartTabPill(
                        label = tr("۲. فایل JSON / خروجی AI", "2. JSON File / AI"),
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("smart_food_tab_import")
                    )
                }

                // Scrollable Tab Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (activeTab == 0) {
                        // TAB 0: LINK & PROMPT BUILDER
                        Surface(
                            color = SoftCreamVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    "راهنما: لینک صفحه یا نام ماده غذایی را وارد کنید، پرامپت کامل (شامل کالری، ماکروها، نمک، ۱۱ ماده معدنی و ۱۳ ویتامین) را کپی کرده به هوش مصنوعی بدهید و خروجی JSON را در تب ۲ بچسبانید.",
                                    "Enter a URL or food name, copy the full prompt (calories, macros, salt, 11 minerals & 13 vitamins) to your AI, then paste the JSON in Tab 2."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                promptCopied = false
                            },
                            label = {
                                Text(tr("لینک صفحه ماده غذایی (مثلاً fitamin.ir/...)", "Food nutrition page URL"))
                            },
                            placeholder = {
                                Text(
                                    text = "https://fitamin.ir/mag/foods/calories/...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = EmeraldPrimary)
                            },
                            trailingIcon = {
                                Row {
                                    if (urlInput.isNotEmpty()) {
                                        IconButton(onClick = { urlInput = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = tr("پاک کردن", "Clear"))
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                val clip = readClipboardText().trim()
                                                if (clip.isNotEmpty()) {
                                                    urlInput = clip
                                                    promptCopied = false
                                                } else {
                                                    onShowMessage(if (lang.isEnglish) "Clipboard is empty" else "کلیپ‌بورد خالی است")
                                                }
                                            },
                                            modifier = Modifier.testTag("smart_food_paste_url_button")
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentPaste,
                                                contentDescription = tr("چسباندن لینک", "Paste link"),
                                                tint = EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = WarmBorder,
                                focusedContainerColor = PureWhiteSurface,
                                unfocusedContainerColor = PureWhiteSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_food_url_input")
                        )

                        if (detectedNameFromUrl.isNotBlank()) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr(
                                            "نام استخراج‌شده از لینک: $detectedNameFromUrl",
                                            "Detected from link: $detectedNameFromUrl"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnEmeraldContainer
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = customNameHint,
                            onValueChange = {
                                customNameHint = it
                                promptCopied = false
                            },
                            label = {
                                Text(tr("نام غذا (اختیاری؛ برای دقت بیشتر یا وقتی لینک ندارید)", "Food name (optional)"))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = WarmBorder,
                                focusedContainerColor = PureWhiteSurface,
                                unfocusedContainerColor = PureWhiteSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("smart_food_name_hint_input")
                        )

                        // Prompt Preview Box
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = tr("پیش‌نمایش پرامپت آماده برای هوش مصنوعی", "Ready-to-use AI Prompt Preview"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkMuted
                            )
                            Surface(
                                color = SoftCreamVariant,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, WarmBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 100.dp, max = 185.dp)
                            ) {
                                Text(
                                    text = generatedPrompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .verticalScroll(rememberScrollState())
                                        .padding(12.dp)
                                )
                            }
                        }

                        // Copy & Share Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    copyToClipboard("KaloriYar Smart Food Prompt", generatedPrompt)
                                    promptCopied = true
                                    onShowMessage(
                                        if (lang.isEnglish) {
                                            "Prompt copied! Send it to your AI and paste the output in Tab 2."
                                        } else {
                                            "پرامپت کپی شد! آن را به هوش مصنوعی بدهید و خروجی را در تب ۲ بچسبانید."
                                        }
                                    )
                                },
                                enabled = canGeneratePrompt,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("smart_food_copy_prompt_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (promptCopied) tr("کپی شد ✓", "Copied ✓") else tr("کپی پرامپت", "Copy Prompt"),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, generatedPrompt)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            shareIntent,
                                            if (lang.isEnglish) "Send Prompt to AI" else "ارسال پرامپت به هوش مصنوعی"
                                        )
                                    )
                                },
                                enabled = canGeneratePrompt,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, SaffronAccent),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("smart_food_share_prompt_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = SaffronAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(tr("ارسال", "Share"), color = SaffronAccent, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { activeTab = 1 },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("smart_food_go_to_import_tab_button")
                        ) {
                            Text(
                                text = tr("پاسخ هوش مصنوعی را گرفتم ← رفتن به تب ثبت خروجی", "Got AI Output → Go to Import Tab"),
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    } else {
                        // TAB 1: DIRECT JSON FILE BATCH IMPORT OR PASTE AI OUTPUT
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("ورود گروهی مستقیم از فایل JSON", "Direct Batch JSON File Import"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = OnEmeraldContainer
                                        )
                                        Text(
                                            text = tr(
                                                "فایل JSON لیست غذاها را از گوشی انتخاب کنید تا همه غذاهای جدید یکجا اضافه شوند (تکراری‌ها خودکار حذف می‌شوند).",
                                                "Pick a JSON food list file from your phone to bulk-add all new items (duplicates skipped automatically)."
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnEmeraldContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        filePickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    enabled = !isParsingFile,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("smart_food_pick_json_file_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (loadedFileName != null) {
                                            tr("انتخاب فایل JSON دیگر", "Choose Another JSON File")
                                        } else {
                                            tr("انتخاب فایل JSON از گوشی", "Pick JSON File from Phone")
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (isParsingFile) {
                            Surface(
                                color = SoftCreamVariant,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.4.dp,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = tr("در حال خواندن و بررسی غذاهای فایل...", "Reading and validating foods in file..."),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        loadedFileName?.let { fName ->
                            Surface(
                                color = SoftCreamVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, WarmBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = fName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            loadedFileName = null
                                            parsedFoods = emptyList()
                                            aiOutputText = ""
                                            parseError = null
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr("حذف فایل", "Clear file"),
                                            tint = InkMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Manual Paste Section (hidden while a large file is loaded to keep UI clean & fast)
                        if (loadedFileName == null || aiOutputText.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val clip = readClipboardText()
                                        if (clip.isNotBlank()) {
                                            aiOutputText = if (clip.length <= 12_000) clip else ""
                                            val clipLabel = if (lang.isEnglish) "Clipboard" else "کلیپ‌بورد"
                                            runParseAsync(clip, fromFileName = if (clip.length > 12_000) clipLabel else null)
                                        } else {
                                            onShowMessage(if (lang.isEnglish) "Clipboard is empty" else "کلیپ‌بورد خالی است")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.2.dp, EmeraldPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("smart_food_paste_output_button")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("چسباندن متن", "Paste Text"), color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { runParseAsync(aiOutputText, fromFileName = null) },
                                    enabled = aiOutputText.isNotBlank() && !isParsingFile,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronAccent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("smart_food_parse_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("استخراج مشخصات", "Extract Data"), fontWeight = FontWeight.Bold)
                                }
                            }

                            OutlinedTextField(
                                value = aiOutputText,
                                onValueChange = {
                                    aiOutputText = it
                                    loadedFileName = null
                                    if (parseError != null) parseError = null
                                },
                                label = { Text(tr("یا متن خروجی هوش مصنوعی (JSON) را اینجا بچسبانید", "Or paste AI response (JSON) here")) },
                                placeholder = {
                                    Text(tr("پاسخ هوش مصنوعی را اینجا جای‌گذاری کنید...", "Paste the AI response here..."))
                                },
                                minLines = 3,
                                maxLines = 6,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = WarmBorder,
                                    focusedContainerColor = PureWhiteSurface,
                                    unfocusedContainerColor = PureWhiteSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("smart_food_output_input")
                            )
                        }

                        // Parse Error Banner
                        parseError?.let { errMsg ->
                            Surface(
                                color = WarningContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = WarningCrimson,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarningCrimson
                                    )
                                }
                            }
                        }

                        // Parsed Single Food — Editable Preview & Save
                        if (parsedFoods.size == 1) {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr(
                                            "مشخصات با موفقیت استخراج شد! در صورت نیاز ویرایش کرده و ذخیره کنید.",
                                            "Nutrition data extracted! Review or edit before saving."
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OnEmeraldContainer
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = editName,
                                onValueChange = { editName = it },
                                label = { Text(tr("نام ماده غذایی *", "Food Name *")) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(FOOD_CATEGORIES.drop(1)) { cat ->
                                    FilterChip(
                                        selected = editCategory == cat,
                                        onClick = { editCategory = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = EmeraldContainer,
                                            selectedLabelColor = EmeraldPrimary
                                        )
                                    )
                                }
                            }

                            PersianNumericField(
                                value = editCal,
                                onValueChange = { editCal = it },
                                label = tr("کالری در ۱۰۰ گرم *", "Calories / 100g *"),
                                suffix = tr("کالری", "kcal"),
                                allowDecimal = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PersianNumericField(
                                    value = editProtein,
                                    onValueChange = { editProtein = it },
                                    label = tr("پروتئین", "Protein"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                                PersianNumericField(
                                    value = editCarbs,
                                    onValueChange = { editCarbs = it },
                                    label = tr("کربو", "Carbs"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                                PersianNumericField(
                                    value = editFat,
                                    onValueChange = { editFat = it },
                                    label = tr("چربی", "Fat"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PersianNumericField(
                                    value = editSugar,
                                    onValueChange = { editSugar = it },
                                    label = tr("قند", "Sugar"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                                PersianNumericField(
                                    value = editSalt,
                                    onValueChange = { editSalt = it },
                                    label = tr("نمک", "Salt"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                                PersianNumericField(
                                    value = editTransFat,
                                    onValueChange = { editTransFat = it },
                                    label = tr("ترانس", "Trans"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = editUnitLabel,
                                    onValueChange = { editUnitLabel = it },
                                    label = { Text(tr("واحد (مثلاً عدد)", "Unit")) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                PersianNumericField(
                                    value = editUnitGrams,
                                    onValueChange = { editUnitGrams = it },
                                    label = tr("وزن ۱ واحد", "Unit g"),
                                    suffix = tr("گرم", "g"),
                                    allowDecimal = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            MicronutrientFieldsSection(
                                draft = editMicro,
                                onChange = { editMicro = it },
                                initiallyExpanded = editMicro.filledCount() > 0
                            )

                            fun buildEditedInput(): CustomFoodInput? {
                                val cleanName = editName.trim()
                                val cals = PersianTextUtils.parseDoubleOrNull(editCal) ?: -1.0
                                if (cleanName.isBlank() || cals < 0.0) return null
                                val base = CustomFoodInput(
                                    name = cleanName,
                                    category = editCategory,
                                    caloriesPer100g = cals,
                                    proteinPer100g = PersianTextUtils.parseDoubleOrNull(editProtein) ?: 0.0,
                                    carbsPer100g = PersianTextUtils.parseDoubleOrNull(editCarbs) ?: 0.0,
                                    fatPer100g = PersianTextUtils.parseDoubleOrNull(editFat) ?: 0.0,
                                    sugarPer100g = PersianTextUtils.parseDoubleOrNull(editSugar) ?: 0.0,
                                    saltPer100g = PersianTextUtils.parseDoubleOrNull(editSalt) ?: 0.0,
                                    transFatPer100g = PersianTextUtils.parseDoubleOrNull(editTransFat) ?: 0.0,
                                    customUnitLabel = editUnitLabel.trim(),
                                    customUnitGrams = PersianTextUtils.parseDoubleOrNull(editUnitGrams) ?: 0.0
                                )
                                return editMicro.applyTo(base)
                            }

                            val validEdited = editName.isNotBlank() && (PersianTextUtils.parseDoubleOrNull(editCal) ?: -1.0) >= 0.0

                            Button(
                                onClick = {
                                    buildEditedInput()?.let { input ->
                                        onSaveFoods(listOf(input), null)
                                        onDismiss()
                                    }
                                },
                                enabled = validEdited,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("smart_food_save_only_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("ذخیره در لیست غذاهای من", "Save to My Foods"), fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    buildEditedInput()?.let { input ->
                                        onSaveFoods(listOf(input), selectedMeal)
                                        onDismiss()
                                    }
                                },
                                enabled = validEdited,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, SaffronAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("smart_food_save_and_log_button")
                            ) {
                                Text(
                                    text = tr(
                                        "ذخیره و ثبت فوری در ${selectedMeal.label}",
                                        "Save & Log to ${selectedMeal.localizedLabel(lang)}"
                                    ),
                                    color = SaffronAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (parsedFoods.size > 1) {
                            // Multiple Foods Extracted (JSON Array / Batch File)
                            val batchAnalysis = remember(parsedFoods, existingNormalizedFoodNames) {
                                val seen = existingNormalizedFoodNames.toMutableSet()
                                val fresh = mutableListOf<CustomFoodInput>()
                                var dupCount = 0
                                parsedFoods.forEach { item ->
                                    val norm = PersianTextUtils.normalizePersian(item.name)
                                    if (norm.isNotEmpty() && norm in seen) {
                                        dupCount++
                                    } else {
                                        if (norm.isNotEmpty()) seen.add(norm)
                                        fresh.add(item)
                                    }
                                }
                                val catCounts = fresh.groupingBy { it.category }.eachCount()
                                    .entries.sortedByDescending { it.value }
                                Triple(fresh, dupCount, catCounts)
                            }
                            val newFoods = batchAnalysis.first
                            val duplicateCount = batchAnalysis.second
                            val categoryCounts = batchAnalysis.third

                            Surface(
                                color = if (newFoods.isNotEmpty()) EmeraldContainer else SaffronContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = tr(
                                            "${fmtInt(parsedFoods.size)} ماده غذایی شناسایی شد",
                                            "${fmtInt(parsedFoods.size)} foods detected"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (newFoods.isNotEmpty()) OnEmeraldContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            color = PureWhiteSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                text = tr(
                                                    "${fmtInt(newFoods.size)} غذای جدید",
                                                    "${fmtInt(newFoods.size)} new"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        if (duplicateCount > 0) {
                                            Surface(
                                                color = PureWhiteSurface,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, SaffronAccent.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = tr(
                                                        "${fmtInt(duplicateCount)} تکراری (نادیده گرفته می‌شود)",
                                                        "${fmtInt(duplicateCount)} duplicates skipped"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SaffronAccent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (categoryCounts.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(categoryCounts) { (cat, count) ->
                                        Surface(
                                            color = SoftCreamVariant,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, WarmBorder)
                                        ) {
                                            Text(
                                                text = "$cat (${fmtInt(count)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val previewList = remember(newFoods, parsedFoods) {
                                (if (newFoods.isNotEmpty()) newFoods else parsedFoods).take(20)
                            }
                            val remainingHidden = ((if (newFoods.isNotEmpty()) newFoods else parsedFoods).size - previewList.size).coerceAtLeast(0)

                            previewList.forEach { item ->
                                Surface(
                                    color = SoftCreamVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, WarmBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${fmtInt(item.caloriesPer100g.roundToInt())} ${tr("کالری / ۱۰۰گ", "kcal / 100g")}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = EmeraldPrimary
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text("${tr("پ", "P")}: ${fmtDec(item.proteinPer100g, 1)}", style = MaterialTheme.typography.labelSmall, color = ProteinColor, fontWeight = FontWeight.Bold)
                                            Text("${tr("ک", "C")}: ${fmtDec(item.carbsPer100g, 1)}", style = MaterialTheme.typography.labelSmall, color = CarbsColor, fontWeight = FontWeight.Bold)
                                            Text("${tr("چ", "F")}: ${fmtDec(item.fatPer100g, 1)}", style = MaterialTheme.typography.labelSmall, color = FatColor, fontWeight = FontWeight.Bold)
                                            if (item.customUnitLabel.isNotBlank() && item.customUnitGrams > 0.0) {
                                                Text(
                                                    text = "• ۱ ${item.customUnitLabel} = ${fmtDec(item.customUnitGrams, 1)}گ",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = InkMuted
                                                )
                                            }
                                        }
                                        val microFilled = remember(item) { MicronutrientDraft.fromCustomFoodInput(item).filledCount() }
                                        if (microFilled > 0) {
                                            Text(
                                                text = tr(
                                                    "ریزمغذی‌ها: ${fmtInt(microFilled)} از ۲۴ مورد ثبت‌شده",
                                                    "Micronutrients: $microFilled/24 populated"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            if (remainingHidden > 0) {
                                Text(
                                    text = tr(
                                        "و ${fmtInt(remainingHidden)} غذای دیگر آماده افزودن گروهی...",
                                        "And ${fmtInt(remainingHidden)} more foods ready to import..."
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            HorizontalDivider(color = WarmBorder.copy(alpha = 0.6f))

                            Button(
                                onClick = {
                                    onSaveFoods(newFoods, null)
                                    onDismiss()
                                },
                                enabled = newFoods.isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("smart_food_save_all_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (newFoods.isNotEmpty()) {
                                        tr(
                                            "افزودن گروهی ${fmtInt(newFoods.size)} غذای جدید",
                                            "Bulk Import ${fmtInt(newFoods.size)} New Foods"
                                        )
                                    } else {
                                        tr(
                                            "همه غذاهای فایل قبلاً در برنامه موجودند",
                                            "All foods in file already exist"
                                        )
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) EmeraldPrimary else SoftCreamVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) OnBrandWhite else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
