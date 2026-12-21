package com.example.utils

import com.example.data.FoodItem
import com.example.data.FoodLogEntity
import com.example.data.Gender
import com.example.data.MacroPer100g
import com.example.data.MicronutrientTotals
import kotlin.math.round

enum class NutrientGroup {
    SALT,
    MINERAL,
    VITAMIN
}

data class MicronutrientTarget(
    val key: String,
    val labelFa: String,
    val labelEn: String,
    val unitFa: String,
    val unitEn: String,
    val dailyNeed: Double,
    val decimals: Int,
    val group: NutrientGroup,
    val isUpperLimit: Boolean = false,
    val selector: (MicronutrientTotals) -> Double
)

data class DailyNeedsFulfillmentSummary(
    val avgFulfillmentPercent: Int,
    val metTargetCount: Int,
    val totalEssentialCount: Int,
    val saltRatio: Double,
    val sodiumRatio: Double,
    val hasData: Boolean
)

/**
 * Daily micronutrient & salt reference targets (RDA/AI for adults, WHO upper limit for salt/sodium)
 * plus shared helpers for summing, rounding, and backfilling legacy meal logs.
 */
object MicronutrientHelper {

    fun summarizeFulfillment(
        totals: MicronutrientTotals,
        gender: Gender,
        age: Int = 30
    ): DailyNeedsFulfillmentSummary {
        val targets = dailyTargets(gender, age)
        val essential = targets.filter { !it.isUpperLimit }
        val hasData = totals.hasAnyMicronutrients() || totals.saltG > 0.0
        val avgPct = if (hasData && essential.isNotEmpty()) {
            val avgRatio = essential.map { t ->
                (t.selector(totals) / t.dailyNeed.coerceAtLeast(0.001)).coerceIn(0.0, 1.0)
            }.average()
            (avgRatio * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val metCount = if (hasData) {
            essential.count { t ->
                (t.selector(totals) / t.dailyNeed.coerceAtLeast(0.001)) >= 0.80
            }
        } else 0
        val saltTarget = targets.firstOrNull { it.key == "salt" }
        val sodiumTarget = targets.firstOrNull { it.key == "sodium" }
        val saltRatio = if (saltTarget != null && saltTarget.dailyNeed > 0.0) {
            saltTarget.selector(totals) / saltTarget.dailyNeed
        } else 0.0
        val sodiumRatio = if (sodiumTarget != null && sodiumTarget.dailyNeed > 0.0) {
            sodiumTarget.selector(totals) / sodiumTarget.dailyNeed
        } else 0.0
        return DailyNeedsFulfillmentSummary(
            avgFulfillmentPercent = avgPct,
            metTargetCount = metCount,
            totalEssentialCount = essential.size,
            saltRatio = saltRatio,
            sodiumRatio = sodiumRatio,
            hasData = hasData
        )
    }

    fun dailyTargets(gender: Gender, age: Int = 30): List<MicronutrientTarget> {
        val isMale = gender == Gender.MALE
        val isOlder = age >= 51
        return listOf(
            // Salt & Sodium (Upper limits — WHO recommends <5g salt / <2000mg sodium)
            MicronutrientTarget(
                key = "salt", labelFa = "نمک", labelEn = "Salt",
                unitFa = "گرم", unitEn = "g", dailyNeed = 5.0, decimals = 2,
                group = NutrientGroup.SALT, isUpperLimit = true, selector = { it.saltG }
            ),
            // Minerals (11)
            MicronutrientTarget(
                key = "calcium", labelFa = "کلسیم", labelEn = "Calcium",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (!isMale && isOlder) 1200.0 else if (age >= 71) 1200.0 else 1000.0,
                decimals = 0, group = NutrientGroup.MINERAL, selector = { it.calciumMg }
            ),
            MicronutrientTarget(
                key = "iron", labelFa = "آهن", labelEn = "Iron",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale || isOlder) 8.0 else 18.0,
                decimals = 1, group = NutrientGroup.MINERAL, selector = { it.ironMg }
            ),
            MicronutrientTarget(
                key = "magnesium", labelFa = "منیزیم", labelEn = "Magnesium",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) (if (age >= 31) 420.0 else 400.0) else (if (age >= 31) 320.0 else 310.0),
                decimals = 0, group = NutrientGroup.MINERAL, selector = { it.magnesiumMg }
            ),
            MicronutrientTarget(
                key = "phosphorus", labelFa = "فسفر", labelEn = "Phosphorus",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = 700.0,
                decimals = 0, group = NutrientGroup.MINERAL, selector = { it.phosphorusMg }
            ),
            MicronutrientTarget(
                key = "potassium", labelFa = "پتاسیم", labelEn = "Potassium",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 3400.0 else 2600.0,
                decimals = 0, group = NutrientGroup.MINERAL, selector = { it.potassiumMg }
            ),
            MicronutrientTarget(
                key = "sodium", labelFa = "سدیم", labelEn = "Sodium",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = 2000.0,
                decimals = 0, group = NutrientGroup.MINERAL, isUpperLimit = true, selector = { it.sodiumMg }
            ),
            MicronutrientTarget(
                key = "zinc", labelFa = "روی (زینک)", labelEn = "Zinc",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 11.0 else 8.0,
                decimals = 1, group = NutrientGroup.MINERAL, selector = { it.zincMg }
            ),
            MicronutrientTarget(
                key = "copper", labelFa = "مس", labelEn = "Copper",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = 0.9,
                decimals = 2, group = NutrientGroup.MINERAL, selector = { it.copperMg }
            ),
            MicronutrientTarget(
                key = "manganese", labelFa = "منگنز", labelEn = "Manganese",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 2.3 else 1.8,
                decimals = 2, group = NutrientGroup.MINERAL, selector = { it.manganeseMg }
            ),
            MicronutrientTarget(
                key = "selenium", labelFa = "سلنیوم", labelEn = "Selenium",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = 55.0,
                decimals = 1, group = NutrientGroup.MINERAL, selector = { it.seleniumMcg }
            ),
            MicronutrientTarget(
                key = "iodine", labelFa = "ید", labelEn = "Iodine",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = 150.0,
                decimals = 0, group = NutrientGroup.MINERAL, selector = { it.iodineMcg }
            ),
            // Vitamins (13)
            MicronutrientTarget(
                key = "vitaminA", labelFa = "ویتامین A", labelEn = "Vitamin A",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = if (isMale) 900.0 else 700.0,
                decimals = 0, group = NutrientGroup.VITAMIN, selector = { it.vitaminAMcg }
            ),
            MicronutrientTarget(
                key = "vitaminC", labelFa = "ویتامین C", labelEn = "Vitamin C",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 90.0 else 75.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminCMg }
            ),
            MicronutrientTarget(
                key = "vitaminD", labelFa = "ویتامین D", labelEn = "Vitamin D",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = if (age >= 71) 20.0 else 15.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminDMcg }
            ),
            MicronutrientTarget(
                key = "vitaminE", labelFa = "ویتامین E", labelEn = "Vitamin E",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = 15.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminEMg }
            ),
            MicronutrientTarget(
                key = "vitaminK", labelFa = "ویتامین K", labelEn = "Vitamin K",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = if (isMale) 120.0 else 90.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminKMcg }
            ),
            MicronutrientTarget(
                key = "vitaminB1", labelFa = "تیامین (B1)", labelEn = "Vitamin B1",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 1.2 else 1.1,
                decimals = 2, group = NutrientGroup.VITAMIN, selector = { it.vitaminB1Mg }
            ),
            MicronutrientTarget(
                key = "vitaminB2", labelFa = "ریبوفلاوین (B2)", labelEn = "Vitamin B2",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 1.3 else 1.1,
                decimals = 2, group = NutrientGroup.VITAMIN, selector = { it.vitaminB2Mg }
            ),
            MicronutrientTarget(
                key = "vitaminB3", labelFa = "نیاسین (B3)", labelEn = "Vitamin B3",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isMale) 16.0 else 14.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminB3Mg }
            ),
            MicronutrientTarget(
                key = "vitaminB5", labelFa = "پانتوتنیک (B5)", labelEn = "Vitamin B5",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = 5.0,
                decimals = 2, group = NutrientGroup.VITAMIN, selector = { it.vitaminB5Mg }
            ),
            MicronutrientTarget(
                key = "vitaminB6", labelFa = "ویتامین B6", labelEn = "Vitamin B6",
                unitFa = "میلی‌گرم", unitEn = "mg", dailyNeed = if (isOlder) (if (isMale) 1.7 else 1.5) else 1.3,
                decimals = 2, group = NutrientGroup.VITAMIN, selector = { it.vitaminB6Mg }
            ),
            MicronutrientTarget(
                key = "vitaminB7", labelFa = "بیوتین (B7)", labelEn = "Biotin (B7)",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = 30.0,
                decimals = 1, group = NutrientGroup.VITAMIN, selector = { it.vitaminB7Mcg }
            ),
            MicronutrientTarget(
                key = "vitaminB9", labelFa = "فولات (B9)", labelEn = "Folate (B9)",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = 400.0,
                decimals = 0, group = NutrientGroup.VITAMIN, selector = { it.vitaminB9Mcg }
            ),
            MicronutrientTarget(
                key = "vitaminB12", labelFa = "ویتامین B12", labelEn = "Vitamin B12",
                unitFa = "میکروگرم", unitEn = "mcg", dailyNeed = 2.4,
                decimals = 2, group = NutrientGroup.VITAMIN, selector = { it.vitaminB12Mcg }
            )
        )
    }

    fun fromLog(log: FoodLogEntity): MicronutrientTotals = MicronutrientTotals(
        saltG = log.salt,
        calciumMg = log.calciumMg,
        ironMg = log.ironMg,
        magnesiumMg = log.magnesiumMg,
        phosphorusMg = log.phosphorusMg,
        potassiumMg = log.potassiumMg,
        sodiumMg = log.sodiumMg,
        zincMg = log.zincMg,
        copperMg = log.copperMg,
        manganeseMg = log.manganeseMg,
        seleniumMcg = log.seleniumMcg,
        iodineMcg = log.iodineMcg,
        vitaminAMcg = log.vitaminAMcg,
        vitaminCMg = log.vitaminCMg,
        vitaminDMcg = log.vitaminDMcg,
        vitaminEMg = log.vitaminEMg,
        vitaminKMcg = log.vitaminKMcg,
        vitaminB1Mg = log.vitaminB1Mg,
        vitaminB2Mg = log.vitaminB2Mg,
        vitaminB3Mg = log.vitaminB3Mg,
        vitaminB5Mg = log.vitaminB5Mg,
        vitaminB6Mg = log.vitaminB6Mg,
        vitaminB7Mcg = log.vitaminB7Mcg,
        vitaminB9Mcg = log.vitaminB9Mcg,
        vitaminB12Mcg = log.vitaminB12Mcg
    )

    fun sumLogs(logs: List<FoodLogEntity>): MicronutrientTotals {
        var acc = MicronutrientTotals()
        for (log in logs) {
            acc += fromLog(log)
        }
        return acc
    }

    /**
     * Checks if a stored log has zero micronutrients across all 24 fields.
     */
    fun hasNoMicronutrients(log: FoodLogEntity): Boolean = !fromLog(log).hasAnyMicronutrients()

    /**
     * Computes a food log enriched with salt (if currently 0) and all 24 micronutrients
     * scaled from a [MacroPer100g] source using `gramsPerUnit * quantity / 100.0`.
     */
    fun applyMicronutrientsFromFood(log: FoodLogEntity, food: FoodItem): FoodLogEntity {
        val factor = (log.gramsPerUnit * log.quantity) / 100.0
        val p = food.per100g
        val newSalt = if (log.salt <= 0.0 && p.salt > 0.0) round2(p.salt * factor) else log.salt
        val newSugar = if (log.sugar <= 0.0 && p.sugar > 0.0) round1(p.sugar * factor) else log.sugar
        val newTrans = if (log.transFat <= 0.0 && p.transFat > 0.0) round2(p.transFat * factor) else log.transFat
        return log.copy(
            sugar = newSugar,
            salt = newSalt,
            transFat = newTrans,
            calciumMg = round2(p.calciumMg * factor),
            ironMg = round2(p.ironMg * factor),
            magnesiumMg = round2(p.magnesiumMg * factor),
            phosphorusMg = round2(p.phosphorusMg * factor),
            potassiumMg = round2(p.potassiumMg * factor),
            sodiumMg = round2(p.sodiumMg * factor),
            zincMg = round2(p.zincMg * factor),
            copperMg = round3(p.copperMg * factor),
            manganeseMg = round3(p.manganeseMg * factor),
            seleniumMcg = round2(p.seleniumMcg * factor),
            iodineMcg = round2(p.iodineMcg * factor),
            vitaminAMcg = round2(p.vitaminAMcg * factor),
            vitaminCMg = round2(p.vitaminCMg * factor),
            vitaminDMcg = round2(p.vitaminDMcg * factor),
            vitaminEMg = round2(p.vitaminEMg * factor),
            vitaminKMcg = round2(p.vitaminKMcg * factor),
            vitaminB1Mg = round3(p.vitaminB1Mg * factor),
            vitaminB2Mg = round3(p.vitaminB2Mg * factor),
            vitaminB3Mg = round3(p.vitaminB3Mg * factor),
            vitaminB5Mg = round3(p.vitaminB5Mg * factor),
            vitaminB6Mg = round3(p.vitaminB6Mg * factor),
            vitaminB7Mcg = round2(p.vitaminB7Mcg * factor),
            vitaminB9Mcg = round2(p.vitaminB9Mcg * factor),
            vitaminB12Mcg = round2(p.vitaminB12Mcg * factor)
        )
    }

    /**
     * Scales a log's micronutrients when the user changes its logged quantity.
     */
    fun scaleLogMicronutrients(log: FoodLogEntity, ratio: Double): FoodLogEntity = log.copy(
        calciumMg = round2(log.calciumMg * ratio),
        ironMg = round2(log.ironMg * ratio),
        magnesiumMg = round2(log.magnesiumMg * ratio),
        phosphorusMg = round2(log.phosphorusMg * ratio),
        potassiumMg = round2(log.potassiumMg * ratio),
        sodiumMg = round2(log.sodiumMg * ratio),
        zincMg = round2(log.zincMg * ratio),
        copperMg = round3(log.copperMg * ratio),
        manganeseMg = round3(log.manganeseMg * ratio),
        seleniumMcg = round2(log.seleniumMcg * ratio),
        iodineMcg = round2(log.iodineMcg * ratio),
        vitaminAMcg = round2(log.vitaminAMcg * ratio),
        vitaminCMg = round2(log.vitaminCMg * ratio),
        vitaminDMcg = round2(log.vitaminDMcg * ratio),
        vitaminEMg = round2(log.vitaminEMg * ratio),
        vitaminKMcg = round2(log.vitaminKMcg * ratio),
        vitaminB1Mg = round3(log.vitaminB1Mg * ratio),
        vitaminB2Mg = round3(log.vitaminB2Mg * ratio),
        vitaminB3Mg = round3(log.vitaminB3Mg * ratio),
        vitaminB5Mg = round3(log.vitaminB5Mg * ratio),
        vitaminB6Mg = round3(log.vitaminB6Mg * ratio),
        vitaminB7Mcg = round2(log.vitaminB7Mcg * ratio),
        vitaminB9Mcg = round2(log.vitaminB9Mcg * ratio),
        vitaminB12Mcg = round2(log.vitaminB12Mcg * ratio)
    )

    fun foodHasMicronutrients(p: MacroPer100g): Boolean =
        p.calciumMg > 0.0 || p.ironMg > 0.0 || p.magnesiumMg > 0.0 || p.phosphorusMg > 0.0 ||
            p.potassiumMg > 0.0 || p.sodiumMg > 0.0 || p.zincMg > 0.0 || p.copperMg > 0.0 ||
            p.manganeseMg > 0.0 || p.seleniumMcg > 0.0 || p.iodineMcg > 0.0 ||
            p.vitaminAMcg > 0.0 || p.vitaminCMg > 0.0 || p.vitaminDMcg > 0.0 || p.vitaminEMg > 0.0 ||
            p.vitaminKMcg > 0.0 || p.vitaminB1Mg > 0.0 || p.vitaminB2Mg > 0.0 || p.vitaminB3Mg > 0.0 ||
            p.vitaminB5Mg > 0.0 || p.vitaminB6Mg > 0.0 || p.vitaminB7Mcg > 0.0 || p.vitaminB9Mcg > 0.0 ||
            p.vitaminB12Mcg > 0.0

    /**
     * Backfills a list of logs using exact foodId match first, then normalized Persian foodName.
     * Returns only the logs that were actually updated.
     */
    fun computeBackfilledLogs(
        logs: List<FoodLogEntity>,
        allFoods: List<FoodItem>
    ): List<FoodLogEntity> {
        if (logs.isEmpty() || allFoods.isEmpty()) return emptyList()
        val foodsWithMicro = allFoods.filter { foodHasMicronutrients(it.per100g) }
        if (foodsWithMicro.isEmpty()) return emptyList()

        val byId = foodsWithMicro.associateBy { it.id }
        val byNormName = foodsWithMicro.associateBy { PersianTextUtils.normalizePersian(it.name) }

        return logs.mapNotNull { log ->
            if (log.isQuickAdd || !hasNoMicronutrients(log)) return@mapNotNull null
            val matched = byId[log.foodId]
                ?: byNormName[PersianTextUtils.normalizePersian(log.foodName)]
                ?: return@mapNotNull null
            val updated = applyMicronutrientsFromFood(log, matched)
            if (updated != log) updated else null
        }
    }

    private fun round1(v: Double): Double = round(v * 10.0) / 10.0
    private fun round2(v: Double): Double = round(v * 100.0) / 100.0
    private fun round3(v: Double): Double = round(v * 1000.0) / 1000.0
}
