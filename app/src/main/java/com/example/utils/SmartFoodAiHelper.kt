package com.example.utils

import com.example.data.CustomFoodInput
import com.example.data.FOOD_CATEGORIES
import com.squareup.moshi.Moshi
import java.net.URLDecoder
import java.util.Locale

sealed class SmartFoodParseResult {
    data class Success(val foods: List<CustomFoodInput>) : SmartFoodParseResult()
    data class Error(val messageFa: String, val messageEn: String) : SmartFoodParseResult()
}

/**
 * Offline Smart AI Food Import helper.
 *
 * Workflow:
 * 1) User pastes a nutrition webpage link (e.g. https://fitamin.ir/mag/foods/calories/...)
 *    -> [buildExtractionPrompt] builds a ready-to-copy structured prompt for any external AI.
 * 2) User copies the AI's response and pastes it back into the app
 *    -> [parseAiFoodOutput] extracts structured [CustomFoodInput] items reliably from JSON,
 *       markdown code blocks, arrays, or Persian/English key-value text.
 */
object SmartFoodAiHelper {

    private val moshi = Moshi.Builder().build()
    private val anyAdapter = moshi.adapter(Any::class.java).lenient()

    private val validCategories: List<String> = FOOD_CATEGORIES.drop(1) // Exclude "همه"

    /**
     * Decodes percent-encoded Persian/English URL slugs to suggest the food name automatically.
     * Example:
     * "https://fitamin.ir/mag/foods/calories/%D9%BE%D8%B3%D8%AA%D9%87-%D8%AA%D8%A7%D8%B2%D9%87/"
     * -> "پسته تازه"
     */
    fun extractFoodNameHintFromUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return ""
        val withoutQuery = trimmed.substringBefore('?').substringBefore('#').trimEnd('/')
        val lastSegment = withoutQuery.substringAfterLast('/')
        if (lastSegment.isBlank() || lastSegment.contains('.') && !lastSegment.endsWith(".html") && !lastSegment.endsWith(".htm")) {
            return ""
        }
        val decoded = try {
            URLDecoder.decode(lastSegment, "UTF-8")
        } catch (_: Exception) {
            lastSegment
        }
        val cleaned = decoded
            .removeSuffix(".html")
            .removeSuffix(".htm")
            .removeSuffix(".php")
            .replace('-', ' ')
            .replace('_', ' ')
            .replace('+', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()

        // Ignore generic URL path segments like "calories", "foods", "mag"
        val lower = cleaned.lowercase(Locale.ROOT)
        if (lower in setOf("calories", "foods", "food", "mag", "nutrition", "index", "article")) {
            return ""
        }
        return cleaned
    }

    /**
     * Builds a foolproof Persian prompt that instructs any AI assistant to read the food's
     * nutritional table from the supplied URL and output clean JSON ready for KaloriYar import.
     */
    fun buildExtractionPrompt(
        rawUrl: String,
        optionalFoodName: String = ""
    ): String {
        val cleanUrl = rawUrl.trim()
        val detectedHint = extractFoodNameHintFromUrl(cleanUrl)
        val foodName = optionalFoodName.trim().ifEmpty { detectedHint }
        val categoriesList = validCategories.joinToString(" | ")

        return buildString {
            appendLine("لطفاً اطلاعات ارزش غذایی محصول زیر را دقیقاً استخراج کن و فقط و فقط یک خروجی JSON معتبر مطابق قالب زیر به من بده (بدون متن اضافه، بدون توضیح و بدون تغییر نام کلیدها):")
            appendLine()
            if (cleanUrl.isNotBlank()) {
                appendLine("لینک صفحه اطلاعات غذایی:")
                appendLine(cleanUrl)
            }
            if (foodName.isNotBlank()) {
                appendLine("نام محصول غذایی: $foodName")
            }
            appendLine()
            appendLine("نکات مهم:")
            appendLine("۱. تمام مقادیر درشت‌مغذی‌ها (کالری، پروتئین، کربوهیدرات، چربی، قند، نمک و چربی ترانس) و ریزمغذی‌ها (۱۱ ماده معدنی و ۱۳ ویتامین) را بر اساس هر ۱۰۰ گرم و با اعداد انگلیسی (0-9) بنویس.")
            appendLine("۲. دقت به واحدها الزامی است: فیلدهای دارای Mg بر حسب میلی‌گرم (mg)، فیلدهای دارای Mcg بر حسب میکروگرم (mcg) و درشت‌مغذی‌ها/قند/نمک/ترانس بر حسب گرم (g) باشند. اگر مقداری موجود یا دقیق نبود 0 بگذار.")
            appendLine("۳. اگر در صفحه امکان باز کردن مستقیم لینک نداشتی، بر اساس نام محصول و داده‌های معتبر تغذیه‌ای (مانند فیتامین / USDA) مقادیر دقیق هر ۱۰۰ گرم را پر کن.")
            appendLine("۴. فیلد category را دقیقاً یکی از این دسته‌ها انتخاب کن:")
            appendLine("   $categoriesList")
            appendLine("۵. در unitLabel رایج‌ترین واحد مصرفی آن غذا را بنویس (مثل: عدد، قاشق غذاخوری، لیوان، پیمانه، کف دست، برش، بسته، یا گرم) و در unitGrams وزن یک واحد آن را به گرم بنویس (اگر فقط گرمی است unitLabel را \"گرم\" و unitGrams را 1 بگذار).")
            appendLine("۶. اگر چند محصول یا چند نوع مختلف در لینک بود، می‌توانی به‌صورت آرایه JSON برگردانی.")
            appendLine()
            appendLine("قالب دقیق خروجی JSON (تمام کلیدها را دقیقاً حفظ کن):")
            appendLine("```json")
            appendLine("{")
            appendLine("  \"name\": \"${foodName.ifBlank { "پسته تازه" }}\",")
            appendLine("  \"category\": \"میوه و تنقلات\",")
            appendLine("  \"caloriesPer100g\": 562,")
            appendLine("  \"proteinPer100g\": 20.2,")
            appendLine("  \"carbsPer100g\": 27.2,")
            appendLine("  \"fatPer100g\": 45.3,")
            appendLine("  \"sugarPer100g\": 7.7,")
            appendLine("  \"saltPer100g\": 0.0,")
            appendLine("  \"transFatPer100g\": 0.0,")
            appendLine("  \"calciumMgPer100g\": 105,")
            appendLine("  \"ironMgPer100g\": 3.9,")
            appendLine("  \"magnesiumMgPer100g\": 121,")
            appendLine("  \"phosphorusMgPer100g\": 490,")
            appendLine("  \"potassiumMgPer100g\": 1025,")
            appendLine("  \"sodiumMgPer100g\": 1,")
            appendLine("  \"zincMgPer100g\": 2.2,")
            appendLine("  \"copperMgPer100g\": 1.3,")
            appendLine("  \"manganeseMgPer100g\": 1.2,")
            appendLine("  \"seleniumMcgPer100g\": 7,")
            appendLine("  \"iodineMcgPer100g\": 0,")
            appendLine("  \"vitaminAMcgPer100g\": 26,")
            appendLine("  \"vitaminCMgPer100g\": 5.6,")
            appendLine("  \"vitaminDMcgPer100g\": 0,")
            appendLine("  \"vitaminEMgPer100g\": 2.9,")
            appendLine("  \"vitaminKMcgPer100g\": 13.2,")
            appendLine("  \"vitaminB1MgPer100g\": 0.87,")
            appendLine("  \"vitaminB2MgPer100g\": 0.16,")
            appendLine("  \"vitaminB3MgPer100g\": 1.3,")
            appendLine("  \"vitaminB5MgPer100g\": 0.52,")
            appendLine("  \"vitaminB6MgPer100g\": 1.7,")
            appendLine("  \"vitaminB7McgPer100g\": 0,")
            appendLine("  \"vitaminB9McgPer100g\": 51,")
            appendLine("  \"vitaminB12McgPer100g\": 0,")
            appendLine("  \"unitLabel\": \"عدد\",")
            appendLine("  \"unitGrams\": 1.5")
            appendLine("}")
            appendLine("```")
        }.trim()
    }

    /**
     * Parses AI response text into one or more [CustomFoodInput] objects.
     * Supports:
     * - Raw JSON object `{...}` or array `[{...}, {...}]`
     * - JSON wrapped inside ```json ... ``` markdown fences or surrounding Persian/English prose
     * - Nested `foods` / `items` / `per100g` structures
     * - Persian/Arabic digits (`۰-۹`, `٠-٩`) and Persian decimal separator (`٫`)
     * - Fallback plain-text key-value lines (`نام: ...`, `کالری: ...`, `پروتئین: ...`)
     */
    fun parseAiFoodOutput(rawText: String): SmartFoodParseResult {
        val trimmed = rawText.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) {
            return SmartFoodParseResult.Error(
                messageFa = "لطفاً ابتدا فایل JSON را انتخاب کنید یا خروجی هوش مصنوعی را در کادر بالا جای‌گذاری نمایید.",
                messageEn = "Please pick a JSON file or paste the AI response into the box above first."
            )
        }

        // Normalize Persian/Arabic digits and decimal marks while preserving Persian letters
        val normalized = normalizeDigitsAndQuotes(trimmed)

        // 1. Try JSON extraction first (fenced block or bracketed payload)
        val jsonCandidates = extractJsonCandidates(normalized)
        for (candidate in jsonCandidates) {
            val parsed = tryParseJsonCandidate(candidate)
            if (parsed.isNotEmpty()) {
                return SmartFoodParseResult.Success(parsed)
            }
        }

        // 2. Fallback: plain-text key-value lines (Persian or English)
        val fallbackItem = tryParseKeyValueLines(normalized)
        if (fallbackItem != null) {
            return SmartFoodParseResult.Success(listOf(fallbackItem))
        }

        return SmartFoodParseResult.Error(
            messageFa = "متن واردشده قابل تشخیص نبود. مطمئن شوید خروجی هوش مصنوعی شامل نام غذا و کالری (ترجیحاً در قالب JSON پرامپت) باشد.",
            messageEn = "Could not parse the AI output. Make sure it includes food name and calories (preferably in the JSON format from the prompt)."
        )
    }

    /**
     * Strict JSON parser used by the in-app Food JSON Editor.
     * Supports flat JSON objects, nested `per100g`/`units` JSON, single-item arrays,
     * markdown ```json``` fences, and Persian/Arabic digits, while rejecting broken JSON syntax.
     */
    fun parseSingleFoodJsonStrict(rawText: String): SmartFoodParseResult {
        val trimmed = rawText.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) {
            return SmartFoodParseResult.Error(
                messageFa = "کادر JSON خالی است. یک JSON معتبر شامل نام و کالری غذا وارد کنید.",
                messageEn = "JSON field is empty. Enter a valid JSON object with food name and calories."
            )
        }
        val normalized = normalizeDigitsAndQuotes(trimmed)
        val candidates = extractJsonCandidates(normalized)
        for (candidate in candidates) {
            val trimmedCand = candidate.trim()
            if (!trimmedCand.startsWith("{") && !trimmedCand.startsWith("[")) continue
            val parsed = tryParseJsonCandidate(trimmedCand)
            if (parsed.isNotEmpty()) {
                return SmartFoodParseResult.Success(listOf(parsed.first()))
            }
        }
        return SmartFoodParseResult.Error(
            messageFa = "ساختار JSON معتبر نیست یا فیلدهای اصلی (name و caloriesPer100g) مقدار صحیح ندارند. ویرگول‌ها و گیومه‌ها را بررسی کنید.",
            messageEn = "Invalid JSON syntax or missing required fields (name and caloriesPer100g). Please check commas and quotes."
        )
    }

    private fun normalizeDigitsAndQuotes(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫' -> sb.append('.')
                '“', '”' -> sb.append('"')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun extractJsonCandidates(text: String): List<String> {
        val results = mutableListOf<String>()

        // 1) Fenced code blocks ```json ... ``` or ``` ... ```
        val fenceRegex = Regex("```(?:json|JSON)?\\s*([\\s\\S]*?)```")
        fenceRegex.findAll(text).forEach { match ->
            val block = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (block.startsWith("{") || block.startsWith("[")) {
                results.add(block)
            }
        }

        // 2) Outermost array [...]
        val firstBracket = text.indexOf('[')
        val lastBracket = text.lastIndexOf(']')
        if (firstBracket >= 0 && lastBracket > firstBracket) {
            results.add(text.substring(firstBracket, lastBracket + 1))
        }

        // 3) Outermost object {...}
        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            results.add(text.substring(firstBrace, lastBrace + 1))
        }

        // 4) Whole text as-is
        results.add(text)
        return results.distinct()
    }

    @Suppress("UNCHECKED_CAST")
    private fun tryParseJsonCandidate(candidate: String): List<CustomFoodInput> {
        val parsedObj = try {
            anyAdapter.fromJson(candidate)
        } catch (_: Exception) {
            null
        } ?: return emptyList()

        return when (parsedObj) {
            is List<*> -> parsedObj.mapNotNull { item ->
                (item as? Map<*, *>)?.let { mapToCustomFoodInput(it) }
            }
            is Map<*, *> -> {
                // Check for wrapper array keys: foods / items / data / results
                val nestedList = (parsedObj["foods"] ?: parsedObj["items"] ?: parsedObj["data"] ?: parsedObj["results"]) as? List<*>
                if (nestedList != null) {
                    nestedList.mapNotNull { item -> (item as? Map<*, *>)?.let { mapToCustomFoodInput(it) } }
                } else {
                    val nestedSingle = (parsedObj["food"] ?: parsedObj["item"]) as? Map<*, *>
                    val targetMap = nestedSingle ?: parsedObj
                    listOfNotNull(mapToCustomFoodInput(targetMap))
                }
            }
            else -> emptyList()
        }
    }

    private fun mapToCustomFoodInput(rawMap: Map<*, *>): CustomFoodInput? {
        // Build case-insensitive & normalized lookup map
        val map = mutableMapOf<String, Any?>()
        rawMap.forEach { (k, v) ->
            if (k != null) {
                map[k.toString().trim().lowercase(Locale.ROOT)] = v
            }
        }
        // Merge nested per100g / nutrition / macros / micronutrients / minerals / vitamins objects if present
        fun mergeNested(obj: Any?) {
            val nested = obj as? Map<*, *> ?: return
            nested.forEach { (k, v) ->
                if (k != null) {
                    val key = k.toString().trim().lowercase(Locale.ROOT)
                    if (!map.containsKey(key)) map[key] = v
                }
            }
        }
        listOf("per100g", "per_100g", "nutrition", "macros", "micronutrients", "micro_nutrients", "minerals", "vitamins").forEach { key ->
            mergeNested(map[key])
        }
        // Also merge nested vitamins/minerals inside per100g if present
        (map["per100g"] as? Map<*, *>)?.let { p100 ->
            mergeNested(p100["micronutrients"])
            mergeNested(p100["minerals"])
            mergeNested(p100["vitamins"])
        }
        // Add underscore-stripped & space-stripped normalized aliases for resilient AI output parsing
        val compactKeys = mutableMapOf<String, Any?>()
        map.forEach { (k, v) ->
            val compact = k.replace("_", "").replace("-", "").replace(" ", "")
            if (compact.isNotEmpty() && !map.containsKey(compact) && !compactKeys.containsKey(compact)) {
                compactKeys[compact] = v
            }
        }
        map.putAll(compactKeys)

        val name = firstString(map, listOf("name", "foodname", "food_name", "title", "label", "نام", "نام غذا", "نام محصول"))
            ?.trim()
            .orEmpty()
        val calories = firstNumber(
            map,
            listOf("caloriesper100g", "calories_per_100g", "calories", "kcal", "energy", "کالری", "انرژی")
        )

        if (name.isBlank() || calories == null || calories < 0.0) return null

        val protein = firstNumber(map, listOf("proteinper100g", "protein_per_100g", "protein", "پروتئین")) ?: 0.0
        val carbs = firstNumber(map, listOf("carbsper100g", "carbs_per_100g", "carbs", "carbohydrates", "carbohydrate", "کربوهیدرات", "کربو")) ?: 0.0
        val fat = firstNumber(map, listOf("fatper100g", "fat_per_100g", "fat", "fats", "چربی")) ?: 0.0
        val sugar = firstNumber(map, listOf("sugarper100g", "sugar_per_100g", "sugar", "sugars", "قند")) ?: 0.0
        val salt = firstNumber(map, listOf("saltper100g", "salt_per_100g", "salt", "نمک")) ?: 0.0
        val transFat = firstNumber(map, listOf("transfatper100g", "trans_fat_per_100g", "transfat", "trans_fat", "چربی ترانس")) ?: 0.0

        val rawCategory = firstString(map, listOf("category", "group", "type", "دسته", "دسته‌بندی")) ?: ""
        val category = matchValidCategory(rawCategory, name)

        // Extract unitLabel and unitGrams (also supports `units: [{label, grams}]`)
        var unitLabel = firstString(
            map,
            listOf("unitlabel", "unit_label", "defaultunit", "default_unit", "servingunit", "serving_unit", "unit", "واحد")
        )?.trim().orEmpty()
        var unitGrams = firstNumber(
            map,
            listOf("unitgrams", "unit_grams", "defaultunitgrams", "default_unit_grams", "servinggrams", "serving_grams", "grams", "وزن واحد", "وزن_واحد")
        ) ?: 0.0

        if (unitLabel.isBlank() || unitGrams <= 0.0) {
            val unitsList = map["units"] as? List<*>
            val firstNonGram = unitsList?.mapNotNull { it as? Map<*, *> }?.firstOrNull { u ->
                val lbl = (u["label"] ?: u["name"])?.toString()?.trim().orEmpty()
                lbl.isNotBlank() && lbl != "گرم"
            }
            if (firstNonGram != null) {
                unitLabel = (firstNonGram["label"] ?: firstNonGram["name"])?.toString()?.trim().orEmpty()
                unitGrams = parseFlexibleDouble(firstNonGram["grams"]) ?: 0.0
            }
        }

        if (unitLabel == "گرم" || unitLabel.equals("gram", ignoreCase = true) || unitLabel.equals("g", ignoreCase = true) || unitGrams <= 0.0) {
            unitLabel = ""
            unitGrams = 0.0
        }

        fun micro(vararg keys: String): Double = (firstNumber(map, keys.toList()) ?: 0.0).coerceAtLeast(0.0)

        return CustomFoodInput(
            name = name,
            category = category,
            caloriesPer100g = round1(calories.coerceIn(0.0, 1200.0)),
            proteinPer100g = round1(protein.coerceIn(0.0, 100.0)),
            carbsPer100g = round1(carbs.coerceIn(0.0, 100.0)),
            fatPer100g = round1(fat.coerceIn(0.0, 100.0)),
            sugarPer100g = round1(sugar.coerceIn(0.0, 100.0)),
            saltPer100g = round2(salt.coerceIn(0.0, 100.0)),
            transFatPer100g = round2(transFat.coerceIn(0.0, 100.0)),
            customUnitLabel = unitLabel,
            customUnitGrams = if (unitLabel.isNotBlank() && unitGrams > 0.0) round1(unitGrams.coerceAtMost(5000.0)) else 0.0,
            calciumMgPer100g = round2(micro("calciummgper100g", "calciummg", "calcium", "کلسیم")),
            ironMgPer100g = round2(micro("ironmgper100g", "ironmg", "iron", "آهن")),
            magnesiumMgPer100g = round2(micro("magnesiummgper100g", "magnesiummg", "magnesium", "منیزیم")),
            phosphorusMgPer100g = round2(micro("phosphorusmgper100g", "phosphorusmg", "phosphorus", "فسفر")),
            potassiumMgPer100g = round2(micro("potassiummgper100g", "potassiummg", "potassium", "پتاسیم")),
            sodiumMgPer100g = round2(micro("sodiummgper100g", "sodiummg", "sodium", "سدیم")),
            zincMgPer100g = round2(micro("zincmgper100g", "zincmg", "zinc", "روی", "زینک")),
            copperMgPer100g = round3(micro("coppermgper100g", "coppermg", "copper", "مس")),
            manganeseMgPer100g = round3(micro("manganesemgper100g", "manganesemg", "manganese", "منگنز")),
            seleniumMcgPer100g = round2(micro("seleniummcgper100g", "seleniummcg", "selenium", "سلنیوم")),
            iodineMcgPer100g = round2(micro("iodinemcgper100g", "iodinemcg", "iodine", "ید")),
            vitaminAMcgPer100g = round2(micro("vitaminamcgper100g", "vitaminamcg", "vitamina", "vita", "ویتامینa", "ویتامینآ")),
            vitaminCMgPer100g = round2(micro("vitamincmgper100g", "vitamincmg", "vitaminc", "vitc", "ویتامینc", "ویتامینث")),
            vitaminDMcgPer100g = round2(micro("vitamindmcgper100g", "vitamindmcg", "vitamind", "vitd", "ویتامینd", "ویتامیندی")),
            vitaminEMgPer100g = round2(micro("vitaminemgper100g", "vitaminemg", "vitamine", "vite", "ویتامینe", "ویتامینای")),
            vitaminKMcgPer100g = round2(micro("vitaminkmcgper100g", "vitaminkmcg", "vitamink", "vitk", "ویتامینk")),
            vitaminB1MgPer100g = round3(micro("vitaminb1mgper100g", "vitaminb1mg", "vitaminb1", "thiamin", "thiamine", "b1", "تیامین", "ویتامینb1")),
            vitaminB2MgPer100g = round3(micro("vitaminb2mgper100g", "vitaminb2mg", "vitaminb2", "riboflavin", "b2", "ریبوفلاوین", "ویتامینb2")),
            vitaminB3MgPer100g = round3(micro("vitaminb3mgper100g", "vitaminb3mg", "vitaminb3", "niacin", "b3", "نیاسین", "ویتامینb3")),
            vitaminB5MgPer100g = round3(micro("vitaminb5mgper100g", "vitaminb5mg", "vitaminb5", "pantothenic", "pantothenicacid", "b5", "پانتوتنیک", "ویتامینb5")),
            vitaminB6MgPer100g = round3(micro("vitaminb6mgper100g", "vitaminb6mg", "vitaminb6", "pyridoxine", "b6", "ویتامینb6")),
            vitaminB7McgPer100g = round2(micro("vitaminb7mcgper100g", "vitaminb7mcg", "vitaminb7", "biotin", "b7", "بیوتین", "ویتامینb7")),
            vitaminB9McgPer100g = round2(micro("vitaminb9mcgper100g", "vitaminb9mcg", "vitaminb9", "folatemcgper100g", "folatemcg", "folate", "folicacid", "b9", "فولات", "ویتامینb9")),
            vitaminB12McgPer100g = round2(micro("vitaminb12mcgper100g", "vitaminb12mcg", "vitaminb12", "b12", "cobalamin", "ویتامینb12"))
        )
    }

    private fun tryParseKeyValueLines(text: String): CustomFoodInput? {
        val kv = mutableMapOf<String, String>()
        text.lines().forEach { line ->
            val clean = line.trim().trimStart('-', '*', '•', '–', '—').trim()
            val sepIdx = clean.indexOf(':').takeIf { it > 0 } ?: clean.indexOf('：').takeIf { it > 0 } ?: -1
            if (sepIdx > 0) {
                val key = clean.substring(0, sepIdx).trim().trim('"', '\'', '*').lowercase(Locale.ROOT)
                val value = clean.substring(sepIdx + 1).trim().trim('"', '\'', ',', '*')
                if (key.isNotBlank() && value.isNotBlank()) {
                    kv[key] = value
                }
            }
        }
        if (kv.isEmpty()) return null
        return mapToCustomFoodInput(kv)
    }

    private fun firstString(map: Map<String, Any?>, keys: List<String>): String? {
        for (key in keys) {
            val v = map[key]
            if (v is String && v.isNotBlank()) return v.trim()
        }
        return null
    }

    private fun firstNumber(map: Map<String, Any?>, keys: List<String>): Double? {
        for (key in keys) {
            val v = map[key] ?: continue
            val parsed = parseFlexibleDouble(v)
            if (parsed != null) return parsed
        }
        return null
    }

    private fun parseFlexibleDouble(value: Any?): Double? {
        return when (value) {
            is Number -> value.toDouble()
            is String -> {
                val norm = PersianTextUtils.toEnglishDigits(value).replace('٫', '.').replace(',', '.')
                Regex("[-+]?\\d+(?:\\.\\d+)?").find(norm)?.value?.toDoubleOrNull()
            }
            else -> null
        }
    }

    fun matchValidCategory(rawCategory: String, foodName: String = ""): String {
        val normCat = PersianTextUtils.normalizePersian(rawCategory)
        if (normCat.isNotBlank()) {
            // Exact or contains match
            validCategories.firstOrNull {
                val normValid = PersianTextUtils.normalizePersian(it)
                normValid == normCat || normValid.contains(normCat) || normCat.contains(normValid)
            }?.let { return it }
        }

        val combined = PersianTextUtils.normalizePersian("$rawCategory $foodName")
        return when {
            combined.containsAny("خورشت", "خورش", "قرمه", "قیمه", "فسنجان") -> "خورشت‌ها"
            combined.containsAny("اش", "سوپ", "حلیم", "ابگوشت") -> "آش و سوپ"
            combined.containsAny("صبحانه", "املت", "تخممرغ", "عدسی", "کره", "عسل", "مربا") -> "صبحانه"
            combined.containsAny("نان", "سنگک", "بربری", "لواش", "پنیر", "شیر", "ماست", "دوغ", "لبنیات") -> "نان و لبنیات"
            combined.containsAny("شیرینی", "کیک", "بیسکویت", "شکلات", "دسر", "بستنی", "حلوا", "بامیه", "زولبیا", "باقلوا") -> "دسر و شیرینی"
            combined.containsAny("نوشیدنی", "چای", "قهوه", "شربت", "ابمیوه", "نوشابه", "اسموتی", "دمنوش") -> "نوشیدنی"
            combined.containsAny("پلو", "برنج", "کباب", "جوجه", "مرغ", "ماهی", "گوشت", "پیتزا", "ساندویچ", "کوکو", "کتلت", "ماکارونی", "غذا") -> "غذاهای اصلی و پلوها"
            combined.containsAny("میوه", "پسته", "بادام", "گردو", "فندق", "اجیل", "مغز", "تخمه", "تنقلات", "سیب", "موز", "خرما", "توت", "انار", "هندوانه", "سبزی") -> "میوه و تنقلات"
            else -> "میوه و تنقلات"
        }
    }

    private fun String.containsAny(vararg tokens: String): Boolean =
        tokens.any { this.contains(PersianTextUtils.normalizePersian(it)) }

    private fun round1(v: Double): Double = kotlin.math.round(v * 10.0) / 10.0
    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0
    private fun round3(v: Double): Double = kotlin.math.round(v * 1000.0) / 1000.0
}
