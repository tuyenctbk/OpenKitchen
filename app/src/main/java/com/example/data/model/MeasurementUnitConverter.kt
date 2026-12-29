package com.example.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

enum class MeasurementSystem {
    METRIC,
    IMPERIAL;

    companion object {
        private val IMPERIAL_REGIONS = setOf("US", "LR", "MM")

        fun defaultForLocale(locale: Locale = Locale.getDefault()): MeasurementSystem {
            return if (locale.country.uppercase(Locale.US) in IMPERIAL_REGIONS) {
                IMPERIAL
            } else {
                METRIC
            }
        }
    }
}

object MeasurementUnitConverter {

    private enum class Dimension { MASS, VOLUME, LENGTH }

    private data class UnitSpec(
        val canonical: String,
        val system: MeasurementSystem,
        val dimension: Dimension,
        val toBaseFactor: Double,
        val aliases: List<String>
    )

    // Base units: Mass -> grams, Volume -> milliliters, Length -> centimeters
    private val UNIT_SPECS: List<UnitSpec> = listOf(
        // Volume - Imperial (multi-word & longer aliases first)
        UnitSpec("fl oz", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 29.5735, listOf("fluid ounces", "fluid ounce", "fl. oz.", "fl. oz", "fl oz.", "fl oz", "floz")),
        UnitSpec("tbsp", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 14.7868, listOf("tablespoons", "tablespoon", "tbsp.", "tbsp", "tbs.", "tbs")),
        UnitSpec("tsp", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 4.92892, listOf("teaspoons", "teaspoon", "tsp.", "tsp")),
        UnitSpec("cup", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 236.588, listOf("cups", "cup")),
        UnitSpec("pt", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 473.176, listOf("pints", "pint", "pts.", "pts", "pt.", "pt")),
        UnitSpec("qt", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 946.353, listOf("quarts", "quart", "qts.", "qts", "qt.", "qt")),
        UnitSpec("gal", MeasurementSystem.IMPERIAL, Dimension.VOLUME, 3785.41, listOf("gallons", "gallon", "gal.", "gal")),
        // Volume - Metric
        UnitSpec("ml", MeasurementSystem.METRIC, Dimension.VOLUME, 1.0, listOf("milliliters", "milliliter", "millilitres", "millilitre", "ml.", "ml")),
        UnitSpec("cl", MeasurementSystem.METRIC, Dimension.VOLUME, 10.0, listOf("centiliters", "centiliter", "centilitres", "centilitre", "cl.", "cl")),
        UnitSpec("dl", MeasurementSystem.METRIC, Dimension.VOLUME, 100.0, listOf("deciliters", "deciliter", "decilitres", "decilitre", "dl.", "dl")),
        UnitSpec("L", MeasurementSystem.METRIC, Dimension.VOLUME, 1000.0, listOf("liters", "liter", "litres", "litre", "l.", "l")),
        // Mass - Imperial
        UnitSpec("lb", MeasurementSystem.IMPERIAL, Dimension.MASS, 453.59237, listOf("pounds", "pound", "lbs.", "lbs", "lb.", "lb")),
        UnitSpec("oz", MeasurementSystem.IMPERIAL, Dimension.MASS, 28.349523125, listOf("ounces", "ounce", "oz.", "oz")),
        // Mass - Metric
        UnitSpec("kg", MeasurementSystem.METRIC, Dimension.MASS, 1000.0, listOf("kilograms", "kilogram", "kgs.", "kgs", "kg.", "kg")),
        UnitSpec("mg", MeasurementSystem.METRIC, Dimension.MASS, 0.001, listOf("milligrams", "milligram", "mg.", "mg")),
        UnitSpec("g", MeasurementSystem.METRIC, Dimension.MASS, 1.0, listOf("grams", "gram", "gms.", "gms", "gm.", "gm", "g.", "g")),
        // Length - Imperial & Metric
        UnitSpec("in", MeasurementSystem.IMPERIAL, Dimension.LENGTH, 2.54, listOf("inches", "inch", "in.", "in")),
        UnitSpec("cm", MeasurementSystem.METRIC, Dimension.LENGTH, 1.0, listOf("centimeters", "centimeter", "centimetres", "centimetre", "cm.", "cm")),
        UnitSpec("mm", MeasurementSystem.METRIC, Dimension.LENGTH, 0.1, listOf("millimeters", "millimeter", "millimetres", "millimetre", "mm.", "mm"))
    )

    private val ALIAS_TO_SPEC: List<Pair<String, UnitSpec>> = UNIT_SPECS
        .flatMap { spec -> spec.aliases.map { alias -> alias to spec } }
        .sortedByDescending { it.first.length }

    private val DUAL_SLASH_REGEX = Regex("""^(.+?[a-zA-Z.])\s*/\s*(\d.+)$""")
    private val PAREN_ALT_REGEX = Regex("""^(.+?)\s*\(\s*(\d[^)]*[a-zA-Z.])\s*\)(.*)$""")
    private val QUANTITY_TOKEN = """\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?"""
    private val RANGE_REGEX = Regex("""^($QUANTITY_TOKEN)\s*(?:-|–|to)\s*($QUANTITY_TOKEN)(.*)$""", RegexOption.IGNORE_CASE)
    private val SINGLE_REGEX = Regex("""^($QUANTITY_TOKEN)(.*)$""")

    private val KITCHEN_FRACTIONS: List<Pair<Double, String>> = listOf(
        0.125 to "⅛",
        0.25 to "¼",
        1.0 / 3.0 to "⅓",
        0.375 to "⅜",
        0.5 to "½",
        0.625 to "⅝",
        2.0 / 3.0 to "⅔",
        0.75 to "¾",
        0.875 to "⅞"
    )

    /**
     * Scales an ingredient measurement by [multiplier] and converts convertible culinary units
     * (mass, volume, length) into [targetSystem]. Non-convertible descriptions ("to taste",
     * "2 cloves", "1 pinch") retain their original wording while still scaling numeric counts.
     */
    fun formatMeasure(
        rawMeasure: String,
        multiplier: Float,
        targetSystem: MeasurementSystem
    ): String {
        val trimmed = rawMeasure.trim()
        if (trimmed.isBlank()) return rawMeasure

        // Resolve dual-unit strings like "400g / 14oz" or "1 lb (450g)" by preferring the side
        // matching the target system when both sides parse cleanly.
        val resolvedInput = resolveDualUnitString(trimmed, targetSystem)
        val normalized = normalizeUnicodeFractions(resolvedInput)

        // Check for a numeric range first (e.g., "1-2 cups", "200-250g")
        RANGE_REGEX.find(normalized)?.let { match ->
            val lowVal = parseQuantity(match.groupValues[1])
            val highVal = parseQuantity(match.groupValues[2])
            if (lowVal != null && highVal != null) {
                val remainder = match.groupValues[3]
                val scaledLow = lowVal * multiplier
                val scaledHigh = highVal * multiplier
                val unitMatch = matchLeadingUnit(remainder)
                if (unitMatch != null) {
                    val (spec, trailing) = unitMatch
                    return formatRangeWithUnit(scaledLow, scaledHigh, spec, targetSystem, trailing)
                }
                val formattedLow = formatNumberPlain(scaledLow)
                val formattedHigh = formatNumberPlain(scaledHigh)
                return "$formattedLow-$formattedHigh$remainder"
            }
        }

        // Single quantity + optional unit + optional trailing description
        val singleMatch = SINGLE_REGEX.find(normalized) ?: return trimmed
        val baseValue = parseQuantity(singleMatch.groupValues[1]) ?: return trimmed
        val remainder = singleMatch.groupValues[2]
        val scaledValue = baseValue * multiplier

        val unitMatch = matchLeadingUnit(remainder)
        if (unitMatch != null) {
            val (spec, trailing) = unitMatch
            return formatValueWithUnit(scaledValue, spec, targetSystem, trailing)
        }

        // Non-convertible unit (e.g., "2 cloves", "3 large", "1 can") -> scale number only
        if (multiplier == 1.0f) return resolvedInput
        return "${formatNumberPlain(scaledValue)}$remainder"
    }

    /**
     * Smartly merges two ingredient measurements when consolidating a grocery list.
     * - Same physical dimension (e.g. grams + oz, cups + ml) -> converts to base unit, sums,
     *   and formats in [targetSystem].
     * - Identical non-convertible unit/descriptor (e.g. "2 cloves" + "3 cloves") -> sums count.
     * - Incompatible descriptors -> joins cleanly with " + ".
     */
    fun combineMeasures(
        existingMeasure: String,
        incomingMeasure: String,
        targetSystem: MeasurementSystem
    ): String {
        val a = existingMeasure.trim()
        val b = incomingMeasure.trim()
        if (a.isBlank()) return b
        if (b.isBlank()) return a

        val parsedA = parseSingleMeasure(a, targetSystem)
        val parsedB = parseSingleMeasure(b, targetSystem)

        if (parsedA != null && parsedB != null) {
            // Both have known convertible units of the same physical dimension
            if (parsedA.spec != null && parsedB.spec != null && parsedA.spec.dimension == parsedB.spec.dimension) {
                val combinedBase = (parsedA.value * parsedA.spec.toBaseFactor) +
                    (parsedB.value * parsedB.spec.toBaseFactor)
                return when (targetSystem) {
                    MeasurementSystem.METRIC -> formatToMetricSingle(combinedBase, parsedA.spec.dimension)
                    MeasurementSystem.IMPERIAL -> formatToImperialSingle(combinedBase, parsedA.spec.dimension)
                }
            }
            // Both are plain counts with matching non-convertible unit/label (e.g., "2 cloves" + "3 cloves")
            if (parsedA.spec == null && parsedB.spec == null) {
                val normA = normalizeCountLabel(parsedA.remainder)
                val normB = normalizeCountLabel(parsedB.remainder)
                if (normA == normB) {
                    val sum = parsedA.value + parsedB.value
                    val label = parsedA.remainder.trim().ifBlank { parsedB.remainder.trim() }
                    return if (label.isBlank()) {
                        formatNumberPlain(sum)
                    } else {
                        "${formatNumberPlain(sum)} $label"
                    }
                }
            }
        }

        if (a.equals(b, ignoreCase = true)) return a
        return "$a + $b"
    }

    private data class ParsedMeasure(
        val value: Double,
        val spec: UnitSpec?,
        val remainder: String
    )

    private fun parseSingleMeasure(input: String, targetSystem: MeasurementSystem): ParsedMeasure? {
        val resolved = resolveDualUnitString(input, targetSystem)
        val normalized = normalizeUnicodeFractions(resolved)
        if (RANGE_REGEX.matches(normalized)) return null
        val match = SINGLE_REGEX.find(normalized) ?: return null
        val value = parseQuantity(match.groupValues[1]) ?: return null
        val remainder = match.groupValues[2]
        val unitMatch = matchLeadingUnit(remainder)
        return if (unitMatch != null) {
            ParsedMeasure(value = value, spec = unitMatch.first, remainder = unitMatch.second.trim())
        } else {
            ParsedMeasure(value = value, spec = null, remainder = remainder.trim())
        }
    }

    private fun normalizeCountLabel(label: String): String {
        val cleaned = label.lowercase(Locale.US).trim().trimEnd('.')
        return when {
            cleaned.endsWith("es") && cleaned.length > 3 -> cleaned.dropLast(2)
            cleaned.endsWith("s") && cleaned.length > 2 -> cleaned.dropLast(1)
            else -> cleaned
        }
    }

    private fun resolveDualUnitString(input: String, targetSystem: MeasurementSystem): String {
        DUAL_SLASH_REGEX.find(input)?.let { match ->
            val left = match.groupValues[1].trim()
            val right = match.groupValues[2].trim()
            val leftSpec = detectUnitSpec(left)
            val rightSpec = detectUnitSpec(right)
            if (leftSpec != null && rightSpec != null && leftSpec.dimension == rightSpec.dimension) {
                return when {
                    leftSpec.system == targetSystem -> left
                    rightSpec.system == targetSystem -> right
                    else -> left
                }
            }
        }

        PAREN_ALT_REGEX.find(input)?.let { match ->
            val main = match.groupValues[1].trim()
            val alt = match.groupValues[2].trim()
            val after = match.groupValues[3]
            val mainSpec = detectUnitSpec(main)
            val altSpec = detectUnitSpec(alt)
            if (mainSpec != null && altSpec != null && mainSpec.dimension == altSpec.dimension) {
                val chosen = when {
                    mainSpec.system == targetSystem -> main
                    altSpec.system == targetSystem -> alt
                    else -> main
                }
                return "$chosen$after".trim()
            }
        }

        return input
    }

    private fun detectUnitSpec(candidate: String): UnitSpec? {
        val normalized = normalizeUnicodeFractions(candidate)
        val match = SINGLE_REGEX.find(normalized) ?: return null
        return matchLeadingUnit(match.groupValues[2])?.first
    }

    private fun normalizeUnicodeFractions(input: String): String {
        return input
            .replace("½", " 1/2")
            .replace("¼", " 1/4")
            .replace("¾", " 3/4")
            .replace("⅓", " 1/3")
            .replace("⅔", " 2/3")
            .replace("⅛", " 1/8")
            .replace("⅜", " 3/8")
            .replace("⅝", " 5/8")
            .replace("⅞", " 7/8")
            .trim()
            .replace(Regex("""\s+"""), " ")
    }

    private fun parseQuantity(numStr: String): Double? {
        val cleaned = numStr.trim()
        return when {
            cleaned.contains(" ") && cleaned.contains("/") -> {
                val parts = cleaned.split(" ")
                val whole = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
                val frac = parts.getOrNull(1)?.split("/") ?: return null
                val num = frac.getOrNull(0)?.toDoubleOrNull() ?: return null
                val den = frac.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: return null
                whole + (num / den)
            }
            cleaned.contains("/") -> {
                val frac = cleaned.split("/")
                val num = frac.getOrNull(0)?.toDoubleOrNull() ?: return null
                val den = frac.getOrNull(1)?.toDoubleOrNull()?.takeIf { it != 0.0 } ?: return null
                num / den
            }
            else -> cleaned.toDoubleOrNull()
        }
    }

    /**
     * Checks whether [remainder] begins with a known measurement unit followed by a word boundary.
     * Returns the matched [UnitSpec] and any remaining trailing text (such as ", chopped").
     */
    private fun matchLeadingUnit(remainder: String): Pair<UnitSpec, String>? {
        val trimmedLeft = remainder.trimStart()
        if (trimmedLeft.isEmpty()) return null
        val lower = trimmedLeft.lowercase(Locale.US)

        for ((alias, spec) in ALIAS_TO_SPEC) {
            if (lower.startsWith(alias)) {
                val endIndex = alias.length
                val nextChar = trimmedLeft.getOrNull(endIndex)
                val isBoundary = nextChar == null || !nextChar.isLetter()
                if (isBoundary) {
                    val trailing = trimmedLeft.substring(endIndex)
                    return spec to trailing
                }
            }
        }
        return null
    }

    private fun formatValueWithUnit(
        value: Double,
        sourceSpec: UnitSpec,
        targetSystem: MeasurementSystem,
        trailing: String
    ): String {
        // Already in the requested system -> scale cleanly without cross-system drift
        if (sourceSpec.system == targetSystem) {
            return formatSameSystemSingle(value, sourceSpec, trailing)
        }

        val baseValue = value * sourceSpec.toBaseFactor
        val formatted = when (targetSystem) {
            MeasurementSystem.METRIC -> formatToMetricSingle(baseValue, sourceSpec.dimension)
            MeasurementSystem.IMPERIAL -> formatToImperialSingle(baseValue, sourceSpec.dimension)
        }
        return appendTrailing(formatted, trailing)
    }

    private fun formatRangeWithUnit(
        low: Double,
        high: Double,
        sourceSpec: UnitSpec,
        targetSystem: MeasurementSystem,
        trailing: String
    ): String {
        if (sourceSpec.system == targetSystem) {
            val unitLabel = formatCanonicalUnitLabel(sourceSpec.canonical, high)
            val lowStr = formatInSystemNumber(low, targetSystem)
            val highStr = formatInSystemNumber(high, targetSystem)
            return appendTrailing("$lowStr-$highStr $unitLabel", trailing)
        }

        val lowBase = low * sourceSpec.toBaseFactor
        val highBase = high * sourceSpec.toBaseFactor
        val formatted = when (targetSystem) {
            MeasurementSystem.METRIC -> formatToMetricRange(lowBase, highBase, sourceSpec.dimension)
            MeasurementSystem.IMPERIAL -> formatToImperialRange(lowBase, highBase, sourceSpec.dimension)
        }
        return appendTrailing(formatted, trailing)
    }

    private fun formatSameSystemSingle(
        value: Double,
        spec: UnitSpec,
        trailing: String
    ): String {
        val (displayVal, displayUnit) = when {
            spec.canonical == "g" && value >= 1000.0 -> (value / 1000.0) to "kg"
            spec.canonical == "ml" && value >= 1000.0 -> (value / 1000.0) to "L"
            spec.canonical == "oz" && value >= 16.0 -> (value / 16.0) to "lb"
            else -> value to spec.canonical
        }
        val numText = when {
            spec.system == MeasurementSystem.IMPERIAL &&
                displayUnit in setOf("cup", "tbsp", "tsp", "in", "pt", "qt") -> {
                formatImperialKitchenNumber(displayVal)
            }
            displayUnit in setOf("g", "ml", "mg", "mm") -> formatMetricSmallNumber(displayVal)
            else -> formatNumberPlain(displayVal)
        }
        val unitText = formatCanonicalUnitLabel(displayUnit, displayVal)
        val compactJoin = displayUnit in setOf("g", "kg", "mg", "ml", "cm", "mm")
        val combined = if (compactJoin) "$numText$unitText" else "$numText $unitText"
        return appendTrailing(combined, trailing)
    }

    private fun formatToMetricSingle(baseValue: Double, dimension: Dimension): String {
        return when (dimension) {
            Dimension.MASS -> {
                when {
                    baseValue >= 1000.0 -> "${formatNumberPlain(baseValue / 1000.0)} kg"
                    baseValue < 1.0 -> "${formatMetricSmallNumber(baseValue * 1000.0)} mg"
                    else -> "${formatMetricSmallNumber(baseValue)} g"
                }
            }
            Dimension.VOLUME -> {
                when {
                    baseValue >= 1000.0 -> "${formatNumberPlain(baseValue / 1000.0)} L"
                    else -> "${formatMetricSmallNumber(baseValue)} ml"
                }
            }
            Dimension.LENGTH -> {
                when {
                    baseValue < 1.0 -> "${formatMetricSmallNumber(baseValue * 10.0)} mm"
                    else -> "${formatNumberPlain(baseValue)} cm"
                }
            }
        }
    }

    private fun formatToMetricRange(lowBase: Double, highBase: Double, dimension: Dimension): String {
        return when (dimension) {
            Dimension.MASS -> {
                if (highBase >= 1000.0) {
                    "${formatNumberPlain(lowBase / 1000.0)}-${formatNumberPlain(highBase / 1000.0)} kg"
                } else {
                    "${formatMetricSmallNumber(lowBase)}-${formatMetricSmallNumber(highBase)} g"
                }
            }
            Dimension.VOLUME -> {
                if (highBase >= 1000.0) {
                    "${formatNumberPlain(lowBase / 1000.0)}-${formatNumberPlain(highBase / 1000.0)} L"
                } else {
                    "${formatMetricSmallNumber(lowBase)}-${formatMetricSmallNumber(highBase)} ml"
                }
            }
            Dimension.LENGTH -> {
                "${formatNumberPlain(lowBase)}-${formatNumberPlain(highBase)} cm"
            }
        }
    }

    private fun formatToImperialSingle(baseValue: Double, dimension: Dimension): String {
        return when (dimension) {
            Dimension.MASS -> {
                val ounces = baseValue / 28.349523125
                if (ounces >= 16.0) {
                    val pounds = ounces / 16.0
                    "${formatNumberPlain(pounds)} lb"
                } else {
                    "${formatNumberPlain(ounces)} oz"
                }
            }
            Dimension.VOLUME -> {
                when {
                    baseValue < 14.0 -> {
                        val tsp = baseValue / 4.92892
                        "${formatImperialKitchenNumber(tsp)} tsp"
                    }
                    baseValue < 58.0 -> {
                        val tbsp = baseValue / 14.7868
                        "${formatImperialKitchenNumber(tbsp)} tbsp"
                    }
                    baseValue < 3785.0 -> {
                        val cups = baseValue / 236.588
                        val label = formatCanonicalUnitLabel("cup", cups)
                        "${formatImperialKitchenNumber(cups)} $label"
                    }
                    else -> {
                        val gal = baseValue / 3785.41
                        "${formatNumberPlain(gal)} gal"
                    }
                }
            }
            Dimension.LENGTH -> {
                val inches = baseValue / 2.54
                "${formatImperialKitchenNumber(inches)} in"
            }
        }
    }

    private fun formatToImperialRange(lowBase: Double, highBase: Double, dimension: Dimension): String {
        return when (dimension) {
            Dimension.MASS -> {
                val lowOz = lowBase / 28.349523125
                val highOz = highBase / 28.349523125
                if (highOz >= 16.0) {
                    "${formatNumberPlain(lowOz / 16.0)}-${formatNumberPlain(highOz / 16.0)} lb"
                } else {
                    "${formatNumberPlain(lowOz)}-${formatNumberPlain(highOz)} oz"
                }
            }
            Dimension.VOLUME -> {
                when {
                    highBase < 14.0 -> {
                        "${formatImperialKitchenNumber(lowBase / 4.92892)}-${formatImperialKitchenNumber(highBase / 4.92892)} tsp"
                    }
                    highBase < 58.0 -> {
                        "${formatImperialKitchenNumber(lowBase / 14.7868)}-${formatImperialKitchenNumber(highBase / 14.7868)} tbsp"
                    }
                    else -> {
                        val lowCups = lowBase / 236.588
                        val highCups = highBase / 236.588
                        val label = formatCanonicalUnitLabel("cup", highCups)
                        "${formatImperialKitchenNumber(lowCups)}-${formatImperialKitchenNumber(highCups)} $label"
                    }
                }
            }
            Dimension.LENGTH -> {
                "${formatImperialKitchenNumber(lowBase / 2.54)}-${formatImperialKitchenNumber(highBase / 2.54)} in"
            }
        }
    }

    private fun formatCanonicalUnitLabel(canonical: String, quantity: Double): String {
        return when (canonical) {
            "cup" -> if (quantity > 1.05) "cups" else "cup"
            else -> canonical
        }
    }

    private fun formatInSystemNumber(value: Double, system: MeasurementSystem): String {
        return if (system == MeasurementSystem.IMPERIAL) {
            formatImperialKitchenNumber(value)
        } else {
            formatNumberPlain(value)
        }
    }

    private fun formatMetricSmallNumber(value: Double): String {
        return if (value >= 10.0) {
            round(value).toInt().toString()
        } else {
            formatNumberPlain(value)
        }
    }

    private fun formatImperialKitchenNumber(value: Double): String {
        if (value <= 0.0) return "0"
        val whole = value.toInt()
        val frac = value - whole

        if (frac < 0.04) {
            return if (whole == 0) formatNumberPlain(value) else whole.toString()
        }
        if (frac > 0.96) {
            return (whole + 1).toString()
        }

        val closest = KITCHEN_FRACTIONS.minByOrNull { abs(it.first - frac) }
        if (closest != null && abs(closest.first - frac) <= 0.045) {
            return if (whole > 0) "$whole ${closest.second}" else closest.second
        }
        return formatNumberPlain(value)
    }

    private fun formatNumberPlain(value: Double): String {
        val rounded = round(value * 10.0) / 10.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    private fun appendTrailing(base: String, trailing: String): String {
        if (trailing.isEmpty()) return base
        val cleanTrailing = trailing.trimEnd()
        return if (cleanTrailing.startsWith(",") || cleanTrailing.startsWith(")") || cleanTrailing.startsWith(" ")) {
            "$base$cleanTrailing"
        } else {
            "$base $cleanTrailing"
        }
    }
}
