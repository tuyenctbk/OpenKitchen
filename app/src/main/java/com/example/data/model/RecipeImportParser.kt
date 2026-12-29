package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class RecipeImportSourceType {
    URL,
    TEXT;

    companion object {
        fun fromStored(raw: String): RecipeImportSourceType =
            if (raw.equals("URL", ignoreCase = true)) URL else TEXT
    }
}

enum class ImportConfidence {
    HIGH,
    MEDIUM,
    LOW
}

data class ImportedRecipeDraft(
    val recipe: Recipe,
    val sourceType: RecipeImportSourceType,
    val sourceUrl: String?,
    val sourceDomain: String,
    val rawExcerpt: String,
    val confidence: ImportConfidence
)

/**
 * Pure-Kotlin offline parser for importing recipes from:
 * 1. Web pages containing JSON-LD schema.org/Recipe markup (with HTML meta/text fallback)
 * 2. Plain pasted recipe text (notes, emails, chat messages, blogs)
 *
 * Also validates external recipe URLs to reject non-HTTP(S) schemes and private/loopback hosts.
 */
object RecipeImportParser {
    const val DEFAULT_RECIPE_TITLE = "Imported Recipe"

    private val KNOWN_UNITS = setOf(
        "cup", "cups", "c",
        "tbsp", "tbsps", "tbs", "tablespoon", "tablespoons",
        "tsp", "tsps", "teaspoon", "teaspoons",
        "oz", "ounce", "ounces",
        "lb", "lbs", "pound", "pounds",
        "g", "gram", "grams",
        "kg", "kilogram", "kilograms",
        "ml", "milliliter", "milliliters", "millilitre", "millilitres",
        "l", "liter", "liters", "litre", "litres",
        "pt", "pint", "pints", "qt", "quart", "quarts", "gal", "gallon", "gallons",
        "pinch", "pinches", "dash", "dashes", "clove", "cloves",
        "slice", "slices", "piece", "pieces", "can", "cans", "jar", "jars",
        "pkg", "package", "packages", "pack", "packs", "bag", "bags",
        "bunch", "bunches", "sprig", "sprigs", "stalk", "stalks",
        "head", "heads", "stick", "sticks", "handful", "handfuls",
        "small", "medium", "large", "whole", "fillet", "fillets",
        "drop", "drops", "bottle", "bottles", "box", "boxes", "strip", "strips"
    )

    private val INGREDIENT_HEADERS = Regex(
        """^(ingredients|what you(?:'|’)?ll need|shopping list|for the .+:)\s*:?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val INSTRUCTION_HEADERS = Regex(
        """^(instructions?|directions?|method|steps?|preparation|how to make(?: it)?|procedure)\s*:?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val NOTES_HEADERS = Regex(
        """^(notes?|tips?|chef(?:'|’)?s notes?|serving suggestions?|storage)\s*:?\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val SERVINGS_LINE_REGEX = Regex(
        """^(?:serves?|servings?|yields?|makes?)\s*:?\s*(\d{1,2})""",
        RegexOption.IGNORE_CASE
    )
    private val TIME_LINE_REGEX = Regex(
        """^(?:prep(?:\s*time)?|cook(?:\s*time)?|total(?:\s*time)?|time)\s*:?\s*(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val BULLET_PREFIX_REGEX = Regex("""^[\s•·▪▫◦●○\-–—*]+""")
    private val STEP_PREFIX_REGEX = Regex("""^(?:step\s*)?\d{1,2}[\.\)\:\-]\s+""", RegexOption.IGNORE_CASE)
    private val JSON_LD_SCRIPT_REGEX = Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val STRIP_NOISE_TAGS_REGEX = Regex(
        """<(script|style|noscript|svg|header|footer|nav|aside)[^>]*>.*?</\1>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    fun normalizeAndValidateUrl(rawInput: String): String? {
        var trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null
        if (!trimmed.contains("://")) {
            trimmed = "https://$trimmed"
        }
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase(Locale.ROOT)?.trim() ?: return null
        if (host.isBlank() || !host.contains(".")) return null
        if (isDisallowedHost(host)) return null
        return uri.toString()
    }

    fun isDisallowedHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase(Locale.ROOT).trim('[', ']')
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "0.0.0.0" || host == "::1" || host == "0:0:0:0:0:0:0:1") return true
        val ipv4Match = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").find(host)
        if (ipv4Match != null) {
            val a = ipv4Match.groupValues[1].toIntOrNull() ?: return true
            val b = ipv4Match.groupValues[2].toIntOrNull() ?: return true
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
            if (a == 169 && b == 254) return true
            if (a == 100 && b in 64..127) return true
        }
        if (host.contains(":") && (host.startsWith("fc") || host.startsWith("fd") || host.startsWith("fe80:"))) return true
        return false
    }

    fun extractDomain(url: String?): String {
        if (url.isNullOrBlank()) return ""
        val host = runCatching { URI(url).host?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
        return host.removePrefix("www.")
    }

    fun parseHtml(
        html: String,
        sourceUrl: String,
        defaultTitle: String = DEFAULT_RECIPE_TITLE
    ): ImportedRecipeDraft? {
        if (html.isBlank()) return null
        val domain = extractDomain(sourceUrl)

        // 1. Prefer structured schema.org/Recipe JSON-LD blocks
        val jsonLdMatches = JSON_LD_SCRIPT_REGEX.findAll(html)
        for (match in jsonLdMatches) {
            val rawJson = decodeHtmlEntities(match.groupValues[1]).trim()
            if (rawJson.isBlank()) continue
            val recipeObj = findRecipeJsonObject(rawJson) ?: continue
            val parsed = parseSchemaRecipeObject(recipeObj, sourceUrl, domain)
            if (parsed != null) return parsed
        }

        // 2. Fallback: extract meta title/image + stripped readable text
        val ogTitle = extractMetaContent(html, "og:title")
            ?: extractTagContent(html, "title")
        val ogImage = extractMetaContent(html, "og:image")
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            .orEmpty()
        val stripped = html
            .replace(STRIP_NOISE_TAGS_REGEX, "\n")
            .replace(Regex("""<(br|p|div|li|h[1-6]|tr)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(HTML_TAG_REGEX, " ")
            .let { decodeHtmlEntities(it) }

        val textDraft = parsePlainText(
            rawText = stripped,
            fallbackTitle = ogTitle?.let { cleanSiteSuffix(decodeHtmlEntities(it)) },
            sourceUrl = sourceUrl,
            thumbnailUrl = ogImage,
            defaultTitle = defaultTitle
        ) ?: return null

        return textDraft.copy(
            sourceType = RecipeImportSourceType.URL,
            sourceUrl = sourceUrl,
            sourceDomain = domain,
            confidence = if (textDraft.recipe.ingredients.size >= 2 && textDraft.recipe.steps.isNotEmpty()) {
                ImportConfidence.MEDIUM
            } else {
                ImportConfidence.LOW
            }
        )
    }

    fun parsePlainText(
        rawText: String,
        fallbackTitle: String? = null,
        sourceUrl: String? = null,
        thumbnailUrl: String = "",
        defaultTitle: String = DEFAULT_RECIPE_TITLE
    ): ImportedRecipeDraft? {
        val normalizedLines = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .map { it.trim().replace(Regex("""\s+"""), " ") }
            .filter { it.isNotBlank() }

        if (normalizedLines.isEmpty()) return null

        var title: String? = null
        var servings = 4
        var prepMinutes = 0
        var cookMinutes = 0
        var totalMinutes = 0
        val ingredientLines = mutableListOf<String>()
        val instructionLines = mutableListOf<String>()
        val noteLines = mutableListOf<String>()

        var section = "preamble"
        for (line in normalizedLines) {
            when {
                INGREDIENT_HEADERS.matches(line) -> {
                    section = "ingredients"
                    continue
                }
                INSTRUCTION_HEADERS.matches(line) -> {
                    section = "instructions"
                    continue
                }
                NOTES_HEADERS.matches(line) -> {
                    section = "notes"
                    continue
                }
            }

            if (section == "preamble") {
                val servingsMatch = SERVINGS_LINE_REGEX.find(line)
                if (servingsMatch != null) {
                    servings = servingsMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 16) ?: servings
                    continue
                }
                val timeMatch = TIME_LINE_REGEX.find(line)
                if (timeMatch != null) {
                    val mins = parseFreeformDurationMinutes(timeMatch.groupValues[1])
                    if (mins > 0) {
                        val lower = line.lowercase(Locale.ROOT)
                        when {
                            lower.startsWith("prep") -> prepMinutes = mins
                            lower.startsWith("cook") -> cookMinutes = mins
                            else -> totalMinutes = mins
                        }
                        continue
                    }
                }
                if (title == null && line.length <= 120) {
                    title = cleanTitleLine(line)
                    continue
                }
                // Heuristic if no explicit headers were pasted
                if (looksLikeIngredientLine(line)) {
                    section = "ingredients"
                    ingredientLines.add(line)
                } else if (STEP_PREFIX_REGEX.containsMatchIn(line) || line.length > 70) {
                    section = "instructions"
                    instructionLines.add(line)
                } else {
                    ingredientLines.add(line)
                }
                continue
            }

            when (section) {
                "ingredients" -> {
                    if (STEP_PREFIX_REGEX.containsMatchIn(line) && ingredientLines.isNotEmpty() && line.length > 45) {
                        section = "instructions"
                        instructionLines.add(line)
                    } else {
                        ingredientLines.add(line)
                    }
                }
                "instructions" -> instructionLines.add(line)
                "notes" -> noteLines.add(line)
            }
        }

        val resolvedTitle = (title ?: fallbackTitle)?.trim().orEmpty()
        if (resolvedTitle.isBlank() && ingredientLines.isEmpty() && instructionLines.isEmpty()) {
            return null
        }

        val parsedIngredients = ingredientLines
            .map { BULLET_PREFIX_REGEX.replace(it, "").trim() }
            .filter { it.isNotBlank() && it.length <= 160 }
            .map { splitIngredientLine(it) }
            .filter { it.name.isNotBlank() }
            .take(50)

        val parsedSteps = instructionLines
            .map { STEP_PREFIX_REGEX.replace(BULLET_PREFIX_REGEX.replace(it, ""), "").trim() }
            .filter { it.isNotBlank() }
            .take(40)

        // Avoid returning completely empty garbage when no usable recipe parts exist
        if (parsedIngredients.isEmpty() && parsedSteps.isEmpty()) {
            return null
        }

        val resolvedMinutes = when {
            totalMinutes > 0 -> totalMinutes
            prepMinutes + cookMinutes > 0 -> prepMinutes + cookMinutes
            parsedIngredients.size > 10 -> 45
            parsedIngredients.size > 6 -> 30
            else -> 20
        }.coerceIn(5, 240)

        val difficulty = when {
            parsedIngredients.size > 11 || parsedSteps.size > 8 -> "Advanced"
            parsedIngredients.size > 6 || parsedSteps.size > 4 -> "Intermediate"
            else -> "Easy"
        }

        val finalTitle = resolvedTitle.ifBlank { defaultTitle }.take(100)
        val instructionsText = parsedSteps.joinToString("\n\n")
        val notesText = noteLines.joinToString("\n").trim().takeIf { it.isNotBlank() }
        val safeId = "${Recipe.CUSTOM_ID_PREFIX}imp_${UUID.randomUUID().toString().take(8)}"

        val recipe = Recipe(
            id = safeId,
            name = finalTitle,
            category = inferCategory(finalTitle, parsedIngredients),
            area = "",
            instructions = instructionsText,
            thumbnailUrl = thumbnailUrl,
            tags = listOf("Imported"),
            youtubeUrl = null,
            sourceUrl = sourceUrl,
            ingredients = parsedIngredients,
            baseServings = servings,
            prepTimeMinutes = resolvedMinutes,
            difficulty = difficulty,
            userNotes = notesText,
            nutrition = null,
            isCustom = true
        )

        val confidence = when {
            parsedIngredients.size >= 2 && parsedSteps.size >= 2 -> ImportConfidence.HIGH
            parsedIngredients.isNotEmpty() && parsedSteps.isNotEmpty() -> ImportConfidence.MEDIUM
            else -> ImportConfidence.LOW
        }

        val sourceDomain = if (!sourceUrl.isNullOrBlank()) extractDomain(sourceUrl) else ""
        return ImportedRecipeDraft(
            recipe = recipe,
            sourceType = if (!sourceUrl.isNullOrBlank()) RecipeImportSourceType.URL else RecipeImportSourceType.TEXT,
            sourceUrl = sourceUrl,
            sourceDomain = sourceDomain,
            rawExcerpt = normalizedLines.take(4).joinToString(" ").take(220),
            confidence = confidence
        )
    }

    private fun parseSchemaRecipeObject(
        obj: JSONObject,
        sourceUrl: String,
        domain: String
    ): ImportedRecipeDraft? {
        val name = decodeHtmlEntities(obj.optString("name", "")).trim()
        if (name.isBlank()) return null

        val ingredients = mutableListOf<IngredientItem>()
        val ingArr = obj.optJSONArray("recipeIngredient") ?: obj.optJSONArray("ingredients")
        if (ingArr != null) {
            for (i in 0 until ingArr.length()) {
                val raw = decodeHtmlEntities(ingArr.optString(i, "")).trim()
                if (raw.isNotBlank()) {
                    ingredients.add(splitIngredientLine(BULLET_PREFIX_REGEX.replace(raw, "").trim()))
                }
            }
        }

        val steps = extractInstructionsFromSchema(obj.opt("recipeInstructions"))
        if (ingredients.isEmpty() && steps.isEmpty()) return null

        val prepMins = parseIsoDurationMinutes(obj.optString("prepTime", ""))
        val cookMins = parseIsoDurationMinutes(obj.optString("cookTime", ""))
        val totalMins = parseIsoDurationMinutes(obj.optString("totalTime", ""))
        val resolvedMinutes = when {
            totalMins > 0 -> totalMins
            prepMins + cookMins > 0 -> prepMins + cookMins
            ingredients.size > 10 -> 45
            else -> 30
        }.coerceIn(5, 240)

        val servings = parseYieldServings(obj.opt("recipeYield")) ?: 4
        val categoryRaw = extractFirstString(obj.opt("recipeCategory")).orEmpty()
        val areaRaw = extractFirstString(obj.opt("recipeCuisine")).orEmpty()
        val imageUrl = extractImageUrl(obj.opt("image"))
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            .orEmpty()
        val nutrition = extractNutrition(obj.optJSONObject("nutrition"))
        val keywordsRaw = extractFirstString(obj.opt("keywords")).orEmpty()
        val tags = (listOf("Imported") + keywordsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() })
            .distinct()
            .take(5)
        val description = decodeHtmlEntities(obj.optString("description", "")).trim().takeIf { it.isNotBlank() }

        val difficulty = when {
            ingredients.size > 11 || steps.size > 8 -> "Advanced"
            ingredients.size > 6 || steps.size > 4 -> "Intermediate"
            else -> "Easy"
        }

        val safeId = "${Recipe.CUSTOM_ID_PREFIX}imp_${UUID.randomUUID().toString().take(8)}"
        val recipe = Recipe(
            id = safeId,
            name = name.take(120),
            category = normalizeCategory(categoryRaw, name, ingredients),
            area = areaRaw.take(40),
            instructions = steps.joinToString("\n\n"),
            thumbnailUrl = imageUrl,
            tags = tags,
            youtubeUrl = null,
            sourceUrl = sourceUrl,
            ingredients = ingredients.take(50),
            baseServings = servings.coerceIn(1, 16),
            prepTimeMinutes = resolvedMinutes,
            difficulty = difficulty,
            userNotes = description?.take(300),
            nutrition = nutrition,
            isCustom = true
        )

        return ImportedRecipeDraft(
            recipe = recipe,
            sourceType = RecipeImportSourceType.URL,
            sourceUrl = sourceUrl,
            sourceDomain = domain,
            rawExcerpt = (description ?: steps.firstOrNull().orEmpty()).take(220),
            confidence = ImportConfidence.HIGH
        )
    }

    private fun findRecipeJsonObject(rawJson: String): JSONObject? {
        val trimmed = rawJson.trim()
        return runCatching {
            when {
                trimmed.startsWith("[") -> findRecipeInArray(JSONArray(trimmed))
                trimmed.startsWith("{") -> findRecipeInObject(JSONObject(trimmed))
                else -> null
            }
        }.getOrNull()
    }

    private fun findRecipeInArray(arr: JSONArray): JSONObject? {
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            val found = when (item) {
                is JSONObject -> findRecipeInObject(item)
                is JSONArray -> findRecipeInArray(item)
                else -> null
            }
            if (found != null) return found
        }
        return null
    }

    private fun findRecipeInObject(obj: JSONObject): JSONObject? {
        if (isRecipeType(obj.opt("@type"))) return obj
        val graph = obj.optJSONArray("@graph")
        if (graph != null) {
            val found = findRecipeInArray(graph)
            if (found != null) return found
        }
        return null
    }

    private fun isRecipeType(typeField: Any?): Boolean = when (typeField) {
        is String -> typeField.equals("Recipe", ignoreCase = true) ||
            typeField.endsWith("/Recipe", ignoreCase = true)
        is JSONArray -> (0 until typeField.length()).any { isRecipeType(typeField.opt(it)) }
        else -> false
    }

    private fun extractInstructionsFromSchema(raw: Any?): List<String> {
        val out = mutableListOf<String>()
        fun collect(node: Any?) {
            when (node) {
                is String -> {
                    val cleaned = decodeHtmlEntities(node.replace(HTML_TAG_REGEX, " "))
                        .replace("\r\n", "\n")
                        .trim()
                    cleaned.split(Regex("""\n{1,}"""))
                        .map { STEP_PREFIX_REGEX.replace(it.trim(), "").trim() }
                        .filter { it.isNotBlank() }
                        .forEach { out.add(it) }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        collect(node.opt(i))
                    }
                }
                is JSONObject -> {
                    val text = node.optString("text", "").takeIf { it.isNotBlank() }
                        ?: node.optString("description", "").takeIf { it.isNotBlank() }
                    val items = node.optJSONArray("itemListElement")
                    when {
                        items != null -> collect(items)
                        text != null -> collect(text)
                    }
                }
            }
        }
        collect(raw)
        return out.take(40)
    }

    private fun extractImageUrl(raw: Any?): String? = when (raw) {
        is String -> raw.trim().takeIf { it.isNotBlank() }
        is JSONObject -> raw.optString("url", "").trim().takeIf { it.isNotBlank() }
        is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { extractImageUrl(raw.opt(it)) }
        else -> null
    }

    private fun extractFirstString(raw: Any?): String? = when (raw) {
        is String -> decodeHtmlEntities(raw).trim().takeIf { it.isNotBlank() }
        is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { extractFirstString(raw.opt(it)) }
        else -> null
    }

    private fun parseYieldServings(raw: Any?): Int? {
        val text = when (raw) {
            is Number -> return raw.toInt().takeIf { it in 1..16 }
            is String -> raw
            is JSONArray -> (0 until raw.length()).firstNotNullOfOrNull { raw.opt(it)?.toString() }
            else -> null
        } ?: return null
        return Regex("""(\d{1,2})""").find(text)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 16)
    }

    private fun extractNutrition(obj: JSONObject?): NutritionalBreakdown? {
        if (obj == null) return null
        val calories = parseNutritionNumber(obj.optString("calories", ""))
        val protein = parseNutritionNumber(obj.optString("proteinContent", ""))
        val carbs = parseNutritionNumber(obj.optString("carbohydrateContent", ""))
        val fat = parseNutritionNumber(obj.optString("fatContent", ""))
        val fiber = parseNutritionNumber(obj.optString("fiberContent", "")).takeIf { it > 0 }
        val sodium = parseNutritionNumber(obj.optString("sodiumContent", "")).takeIf { it > 0 }
        if (calories <= 0 && protein <= 0 && carbs <= 0 && fat <= 0) return null
        return NutritionalBreakdown(
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatGrams = fat,
            fiberGrams = fiber,
            sodiumMg = sodium
        )
    }

    private fun parseNutritionNumber(raw: String): Int {
        val match = Regex("""(\d+(?:\.\d+)?)""").find(raw) ?: return 0
        return match.groupValues[1].toDoubleOrNull()?.roundToInt()?.coerceAtLeast(0) ?: 0
    }

    fun parseIsoDurationMinutes(iso: String): Int {
        if (iso.isBlank()) return 0
        val match = Regex(
            """P(?:(\d+)D)?(?:T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?""",
            RegexOption.IGNORE_CASE
        ).find(iso.trim()) ?: return 0
        val days = match.groupValues[1].toIntOrNull() ?: 0
        val hours = match.groupValues[2].toIntOrNull() ?: 0
        val minutes = match.groupValues[3].toIntOrNull() ?: 0
        val seconds = match.groupValues[4].toIntOrNull() ?: 0
        val total = days * 1440 + hours * 60 + minutes + (if (seconds >= 30) 1 else 0)
        return total.coerceAtLeast(0)
    }

    fun parseFreeformDurationMinutes(raw: String): Int {
        val lower = raw.lowercase(Locale.ROOT)
        val hours = Regex("""(\d+(?:\.\d+)?)\s*(?:h|hr|hrs|hour|hours)\b""").find(lower)
            ?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
        val mins = Regex("""(\d+)\s*(?:m|min|mins|minute|minutes)\b""").find(lower)
            ?.groupValues?.get(1)?.toIntOrNull() ?: 0
        if (hours > 0.0 || mins > 0) {
            return (hours * 60.0 + mins).roundToInt().coerceAtLeast(0)
        }
        return Regex("""^\s*(\d+)\s*$""").find(lower)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    }

    fun splitIngredientLine(rawLine: String): IngredientItem {
        val line = rawLine
            .replace("½", "1/2")
            .replace("¼", "1/4")
            .replace("¾", "3/4")
            .replace("⅓", "1/3")
            .replace("⅔", "2/3")
            .replace("⅛", "1/8")
            .trim()
            .replace(Regex("""\s+"""), " ")

        if (line.isBlank()) return IngredientItem(name = "", measure = "")

        val qtyRegex = Regex("""^(\d+\s+\d+/\d+|\d+/\d+|\d+(?:\.\d+)?(?:\s*[-–to]+\s*\d+(?:\.\d+)?)?)\s*(.+)$""")
        val match = qtyRegex.find(line) ?: return IngredientItem(name = line, measure = "")

        val qtyPart = match.groupValues[1].trim()
        val remainder = match.groupValues[2].trim()
        val tokens = remainder.split(" ")
        val firstTokenClean = tokens.firstOrNull().orEmpty()
            .lowercase(Locale.ROOT)
            .trimEnd('.', ',')

        return if (firstTokenClean in KNOWN_UNITS && tokens.size >= 2) {
            val unitToken = tokens.first()
            val namePart = tokens.drop(1).joinToString(" ").trimStart(',', ' ').removePrefix("of ").trim()
            IngredientItem(
                name = namePart.ifBlank { remainder },
                measure = "$qtyPart $unitToken"
            )
        } else if (Regex("""^\d+(?:\.\d+)?[a-zA-Z]+$""").matches(qtyPart)) {
            IngredientItem(name = remainder, measure = qtyPart)
        } else {
            // Check attached metric unit like "400g spaghetti"
            val attachedMatch = Regex("""^(\d+(?:\.\d+)?\s*(?:g|kg|ml|l|oz|lb))\b\s*(.+)$""", RegexOption.IGNORE_CASE).find(line)
            if (attachedMatch != null) {
                IngredientItem(
                    name = attachedMatch.groupValues[2].trim(),
                    measure = attachedMatch.groupValues[1].trim()
                )
            } else {
                IngredientItem(
                    name = remainder.removePrefix("of ").trim().ifBlank { line },
                    measure = qtyPart
                )
            }
        }
    }

    private fun looksLikeIngredientLine(line: String): Boolean {
        if (BULLET_PREFIX_REGEX.containsMatchIn(line)) return true
        return Regex("""^(\d+|½|¼|¾|⅓|⅔)""").containsMatchIn(line) && line.length <= 75
    }

    private fun cleanTitleLine(raw: String): String =
        raw.replace(Regex("""^[#*\s]+"""), "")
            .replace(Regex("""^recipe\s*:\s*""", RegexOption.IGNORE_CASE), "")
            .trim()

    private fun cleanSiteSuffix(raw: String): String =
        raw.split(Regex("""\s+[|\-–—]\s+""")).firstOrNull()?.trim().orEmpty().ifBlank { raw }

    private fun extractMetaContent(html: String, property: String): String? {
        val pattern = Regex(
            """<meta[^>]+(?:property|name)\s*=\s*["']$property["'][^>]+content\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        pattern.find(html)?.let { return it.groupValues[1].trim() }
        val reversed = Regex(
            """<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+(?:property|name)\s*=\s*["']$property["']""",
            RegexOption.IGNORE_CASE
        )
        return reversed.find(html)?.groupValues?.get(1)?.trim()
    }

    private fun extractTagContent(html: String, tag: String): String? {
        val pattern = Regex("""<$tag[^>]*>(.*?)</$tag>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return pattern.find(html)?.groupValues?.get(1)?.replace(HTML_TAG_REGEX, "")?.trim()
    }

    private fun decodeHtmlEntities(input: String): String {
        var result = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
            .replace("&frac12;", "1/2")
            .replace("&frac14;", "1/4")
            .replace("&frac34;", "3/4")
            .replace("&frac13;", "1/3")
            .replace("&frac23;", "2/3")
            .replace("&deg;", "°")
            .replace("&#8217;", "'")
            .replace("&#8216;", "'")
            .replace("&#8220;", "\"")
            .replace("&#8221;", "\"")
            .replace("&#8211;", "-")
            .replace("&#8212;", "—")
        result = Regex("""&#(\d+);""").replace(result) { match ->
            match.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: match.value
        }
        return result
    }

    private fun normalizeCategory(raw: String, title: String, ingredients: List<IngredientItem>): String {
        val known = listOf(
            "Breakfast", "Vegetarian", "Vegan", "Pasta",
            "Seafood", "Chicken", "Beef", "Dessert", "Starter", "Side"
        )
        val match = known.firstOrNull { raw.contains(it, ignoreCase = true) }
        return match ?: inferCategory(title, ingredients)
    }

    private fun inferCategory(title: String, ingredients: List<IngredientItem>): String {
        val text = (title + " " + ingredients.joinToString(" ") { it.name }).lowercase(Locale.ROOT)
        return when {
            listOf("pancake", "waffle", "omelet", "oat", "granola", "breakfast").any { it in text } -> "Breakfast"
            listOf("cake", "cookie", "brownie", "pie", "tart", "dessert", "muffin", "chocolate").any { it in text } -> "Dessert"
            listOf("pasta", "spaghetti", "penne", "linguine", "lasagna", "ramen", "noodle").any { it in text } -> "Pasta"
            listOf("salmon", "shrimp", "fish", "tuna", "prawn", "cod", "crab").any { it in text } -> "Seafood"
            listOf("chicken", "turkey").any { it in text } -> "Chicken"
            listOf("beef", "steak", "brisket", "burger").any { it in text } -> "Beef"
            listOf("salad", "soup").any { it in text } -> "Starter"
            else -> "Vegetarian"
        }
    }
}
