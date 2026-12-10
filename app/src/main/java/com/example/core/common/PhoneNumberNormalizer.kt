package com.example.core.common

enum class PhoneNumberType {
    MOBILE,
    LANDLINE,
    TOLL_FREE,
    PREMIUM_SERVICE,
    VOIP_VIRTUAL,
    SHORTCODE,
    INTERNATIONAL,
    HIDDEN_OR_PRIVATE,
    INVALID
}

data class NormalizedPhoneNumber(
    val raw: String,
    val e164: String,
    val nationalDisplay: String,
    val countryCode: String,
    val regionLabel: String,
    val carrierHint: String?,
    val numberType: PhoneNumberType,
    val isValid: Boolean,
    val isHiddenOrPrivate: Boolean
)

/**
 * Deterministic phone number normalizer supporting Vietnamese numbering plans
 * (mobile 03/05/07/08/09, landlines 02x, 1800/1900 shortcodes, +84/84/0084)
 * and international E.164 normalization.
 */
object PhoneNumberNormalizer {

    private val HIDDEN_MARKERS = setOf(
        "", "private", "restricted", "unknown", "anonymous", "unavailable",
        "withheld", "blocked", "-1", "-2", "-3", "payphone"
    )

    private val VIETTEL_PREFIXES = setOf(
        "32", "33", "34", "35", "36", "37", "38", "39",
        "86", "96", "97", "98"
    )
    private val VINAPHONE_PREFIXES = setOf(
        "81", "82", "83", "84", "85", "88", "91", "94"
    )
    private val MOBIFONE_PREFIXES = setOf(
        "70", "76", "77", "78", "79", "89", "90", "93"
    )
    private val VIETNAMOBILE_PREFIXES = setOf("52", "56", "58", "92")
    private val GMOBILE_PREFIXES = setOf("59", "99")
    private val MVNO_PREFIXES = setOf("55", "87") // Reddi/Wintel, iTel

    private val COUNTRY_CODE_MAP = listOf(
        "84" to "Vietnam",
        "1" to "US / Canada",
        "44" to "United Kingdom",
        "65" to "Singapore",
        "81" to "Japan",
        "82" to "South Korea",
        "86" to "China",
        "61" to "Australia",
        "33" to "France",
        "49" to "Germany",
        "66" to "Thailand",
        "60" to "Malaysia",
        "62" to "Indonesia",
        "63" to "Philippines",
        "855" to "Cambodia",
        "856" to "Laos",
        "886" to "Taiwan",
        "852" to "Hong Kong",
        "91" to "India",
        "7" to "Russia / KZ"
    ).sortedByDescending { it.first.length }

    fun normalize(input: String?, defaultCountryCode: String = "84"): NormalizedPhoneNumber {
        val raw = input?.trim().orEmpty()
        val strippedLower = raw.lowercase()
            .removePrefix("tel:")
            .trim()

        if (strippedLower in HIDDEN_MARKERS) {
            return NormalizedPhoneNumber(
                raw = raw,
                e164 = "HIDDEN",
                nationalDisplay = "Private / Hidden Number",
                countryCode = "",
                regionLabel = "Unavailable",
                carrierHint = null,
                numberType = PhoneNumberType.HIDDEN_OR_PRIVATE,
                isValid = false,
                isHiddenOrPrivate = true
            )
        }

        val cleaned = buildString {
            strippedLower.forEachIndexed { index, ch ->
                when {
                    ch.isDigit() -> append(ch)
                    ch == '+' && isEmpty() -> append('+')
                    index == 0 && ch == '+' -> append('+')
                }
            }
        }

        if (cleaned.isEmpty() || cleaned == "+") {
            return invalidResult(raw)
        }

        // Convert 00 international prefix to +
        val plusNormalized = when {
            cleaned.startsWith("00") && cleaned.length > 4 -> "+${cleaned.drop(2)}"
            else -> cleaned
        }

        // Handle Vietnamese shortcodes (1800xxxx, 1900xxxx, emergency 112/113/114/115)
        if (!plusNormalized.startsWith("+")) {
            if (plusNormalized in setOf("112", "113", "114", "115", "911")) {
                return NormalizedPhoneNumber(
                    raw = raw,
                    e164 = plusNormalized,
                    nationalDisplay = plusNormalized,
                    countryCode = defaultCountryCode,
                    regionLabel = "Emergency Services",
                    carrierHint = "Emergency",
                    numberType = PhoneNumberType.SHORTCODE,
                    isValid = true,
                    isHiddenOrPrivate = false
                )
            }
            if ((plusNormalized.startsWith("1800") || plusNormalized.startsWith("1900")) &&
                plusNormalized.length in 8..10
            ) {
                val isTollFree = plusNormalized.startsWith("1800")
                return NormalizedPhoneNumber(
                    raw = raw,
                    e164 = "+84$plusNormalized",
                    nationalDisplay = formatGrouped(plusNormalized),
                    countryCode = "84",
                    regionLabel = "Vietnam",
                    carrierHint = if (isTollFree) "Toll-Free 1800" else "Service Hotline 1900",
                    numberType = if (isTollFree) PhoneNumberType.TOLL_FREE else PhoneNumberType.PREMIUM_SERVICE,
                    isValid = true,
                    isHiddenOrPrivate = false
                )
            }
        }

        // Normalize Vietnamese numbers
        val candidateE164 = when {
            plusNormalized.startsWith("+840") && plusNormalized.length >= 12 ->
                "+84${plusNormalized.drop(4)}"
            plusNormalized.startsWith("+") -> plusNormalized
            plusNormalized.startsWith("84") && plusNormalized.length in 10..12 ->
                "+$plusNormalized"
            plusNormalized.startsWith("0") && plusNormalized.length in 9..11 && defaultCountryCode == "84" ->
                "+84${plusNormalized.drop(1)}"
            plusNormalized.length in 8..10 && defaultCountryCode == "84" ->
                "+84$plusNormalized"
            plusNormalized.length in 7..15 ->
                "+$plusNormalized"
            else -> return invalidResult(raw)
        }

        val digitsOnly = candidateE164.drop(1)
        if (digitsOnly.length !in 7..15 || !digitsOnly.all { it.isDigit() }) {
            return invalidResult(raw)
        }

        if (candidateE164.startsWith("+84")) {
            return parseVietnamNumber(raw, candidateE164)
        }

        val matchedCountry = COUNTRY_CODE_MAP.firstOrNull { digitsOnly.startsWith(it.first) }
        val countryCode = matchedCountry?.first ?: digitsOnly.take(2)
        val regionLabel = matchedCountry?.second ?: "International (+$countryCode)"

        return NormalizedPhoneNumber(
            raw = raw,
            e164 = candidateE164,
            nationalDisplay = candidateE164,
            countryCode = countryCode,
            regionLabel = regionLabel,
            carrierHint = null,
            numberType = PhoneNumberType.INTERNATIONAL,
            isValid = true,
            isHiddenOrPrivate = false
        )
    }

    private fun parseVietnamNumber(raw: String, e164: String): NormalizedPhoneNumber {
        val nationalNoZero = e164.removePrefix("+84")
        if (nationalNoZero.startsWith("1800") || nationalNoZero.startsWith("1900")) {
            val isTollFree = nationalNoZero.startsWith("1800")
            return NormalizedPhoneNumber(
                raw = raw,
                e164 = e164,
                nationalDisplay = formatGrouped(nationalNoZero),
                countryCode = "84",
                regionLabel = "Vietnam",
                carrierHint = if (isTollFree) "Toll-Free 1800" else "Service Hotline 1900",
                numberType = if (isTollFree) PhoneNumberType.TOLL_FREE else PhoneNumberType.PREMIUM_SERVICE,
                isValid = nationalNoZero.length in 8..10,
                isHiddenOrPrivate = false
            )
        }

        val prefix2 = nationalNoZero.take(2)
        val isLandline = nationalNoZero.startsWith("2") && nationalNoZero.length == 10
        val isMobile = !isLandline && nationalNoZero.length == 9
        val isValid = isLandline || isMobile

        val carrierHint = when {
            isLandline && (nationalNoZero.startsWith("24") || nationalNoZero.startsWith("28")) ->
                if (nationalNoZero.startsWith("24")) "Landline (Hanoi)" else "Landline (Ho Chi Minh City)"
            isLandline -> "Landline (Vietnam)"
            prefix2 in VIETTEL_PREFIXES -> "Viettel"
            prefix2 in VINAPHONE_PREFIXES -> "Vinaphone"
            prefix2 in MOBIFONE_PREFIXES -> "MobiFone"
            prefix2 in VIETNAMOBILE_PREFIXES -> "Vietnamobile"
            prefix2 in GMOBILE_PREFIXES -> "Gmobile"
            prefix2 in MVNO_PREFIXES -> "Virtual Mobile (MVNO)"
            else -> "Vietnam Carrier"
        }

        val numberType = when {
            !isValid -> PhoneNumberType.INVALID
            isLandline -> PhoneNumberType.LANDLINE
            prefix2 in MVNO_PREFIXES -> PhoneNumberType.VOIP_VIRTUAL
            else -> PhoneNumberType.MOBILE
        }

        val nationalDisplay = if (nationalNoZero.length >= 9) {
            "0$nationalNoZero"
        } else {
            nationalNoZero
        }

        return NormalizedPhoneNumber(
            raw = raw,
            e164 = e164,
            nationalDisplay = formatVietnamDisplay(nationalDisplay),
            countryCode = "84",
            regionLabel = "Vietnam",
            carrierHint = carrierHint,
            numberType = numberType,
            isValid = isValid,
            isHiddenOrPrivate = false
        )
    }

    private fun formatVietnamDisplay(digits: String): String {
        return when (digits.length) {
            10 -> "${digits.substring(0, 4)} ${digits.substring(4, 7)} ${digits.substring(7, 10)}"
            11 -> "${digits.substring(0, 4)} ${digits.substring(4, 7)} ${digits.substring(7, 11)}"
            else -> digits
        }
    }

    private fun formatGrouped(digits: String): String {
        return if (digits.length >= 8) {
            "${digits.take(4)} ${digits.drop(4)}"
        } else {
            digits
        }
    }

    private fun invalidResult(raw: String) = NormalizedPhoneNumber(
        raw = raw,
        e164 = raw,
        nationalDisplay = raw,
        countryCode = "",
        regionLabel = "Unknown",
        carrierHint = null,
        numberType = PhoneNumberType.INVALID,
        isValid = false,
        isHiddenOrPrivate = false
    )

    fun matchesPrefix(normalizedE164: String, prefixPattern: String): Boolean {
        val cleanPattern = prefixPattern.trim()
        if (cleanPattern.isEmpty()) return false
        val cleanTarget = normalizedE164.trim()
        if (cleanTarget.startsWith(cleanPattern)) return true
        // Also compare national 0-prefixed form for Vietnamese prefixes like "024", "09", "1900"
        if (cleanTarget.startsWith("+84")) {
            val national0 = "0" + cleanTarget.removePrefix("+84")
            val nationalNoZero = cleanTarget.removePrefix("+84")
            if (national0.startsWith(cleanPattern) || nationalNoZero.startsWith(cleanPattern)) {
                return true
            }
        }
        return false
    }
}
