package top.uxjl.echo.util

object PickupCodeExtractor {
    private val contextHintRegex = Regex(
        """取件码|取货码|提货码|开箱码|取件密码|提取码|驿站|丰巢|菜鸟|兔喜|妈妈驿站|快递柜|自提柜|凭码取件|柜机|代收点|快件已到|包裹已到|快递已到"""
    )

    // Pattern 1a: Explicit keyword + hyphenated shelf/locker codes (12-3-4508, A-12-3, 12-19, 3-15)
    private val explicitShelfCodeRegex = Regex(
        """(?:取件码|取货码|提货码|开箱码|取件密码|提取码|凭码取件|凭码)\s*[:：为是【\[]?\s*((?:[A-Za-z]{1,2}|[A-Za-z]?\d{1,3})(?:[-－–][A-Za-z]?\d{1,5}){1,3})(?![A-Za-z0-9\-－–])"""
    )

    // Pattern 1b: Pure numeric/alphanumeric locker codes with explicit keyword (beats loose "凭")
    private val explicitCodeRegex = Regex(
        """(?:取件码|取货码|提货码|开箱码|取件密码|提取码|凭码取件|凭码)\s*[:：为是【\[]?\s*([A-Za-z]?\d{4,8})(?![A-Za-z0-9\-－–])"""
    )

    // Pattern 2: Loose "凭" prefix (must still reject MM-DD dates and phones)
    private val pingShelfCodeRegex = Regex(
        """凭\s*[:：为是]?\s*((?:[A-Za-z]{1,2}|[A-Za-z]?\d{1,3})(?:[-－–][A-Za-z]?\d{1,5}){1,3})(?![A-Za-z0-9\-－–])"""
    )

    // Pattern 3: Standalone shelf code when context hint matches (e.g. "菜鸟驿站 18-2-3045 到了")
    private val looseShelfRegex = Regex(
        """(?<![A-Za-z0-9\-－–:：])((?:[A-Za-z]{1,2}|[A-Za-z]?\d{1,3})[-－–][A-Za-z]?\d{1,4}(?:[-－–][A-Za-z]?\d{1,5})?)(?![A-Za-z0-9\-－–:：])(?!\s*(?:点|时|元|折|室|号楼|单元|栋))"""
    )

    private val monthDayDateRegex = Regex("""^(?:0?[1-9]|1[0-2])-(?:0?[1-9]|[12]\d|3[01])$""")
    private val yearDatePrefixRegex = Regex("""^(?:201\d|202\d|203\d)-(?:0?[1-9]|1[0-2])(?:-(?:0?[1-9]|[12]\d|3[01]))?$""")
    private val phoneOrHotlineRegex = Regex(
        """^(?:(?:400|800)-\d{3,4}-\d{3,4}|0\d{2,3}-\d{3,4}-\d{4}|0\d{2,3}-\d{4,8}|1[3-9]\d-\d{4}-\d{4})$"""
    )

    private fun normalizeDashes(raw: String): String = raw.replace('－', '-').replace('–', '-')

    private fun isNoiseCandidate(candidate: String, rejectMonthDay: Boolean): Boolean {
        if (yearDatePrefixRegex.matches(candidate)) return true
        if (rejectMonthDay && monthDayDateRegex.matches(candidate)) return true
        if (phoneOrHotlineRegex.matches(candidate)) return true
        return false
    }

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        if (!contextHintRegex.containsMatchIn(combined)) return null

        explicitShelfCodeRegex.find(combined)?.groupValues?.getOrNull(1)?.let { raw ->
            val candidate = normalizeDashes(raw)
            if (!isNoiseCandidate(candidate, rejectMonthDay = false)) {
                return candidate.uppercase()
            }
        }
        explicitCodeRegex.find(combined)?.groupValues?.getOrNull(1)?.let { candidate ->
            if (!yearDatePrefixRegex.matches(candidate)) {
                return candidate.uppercase()
            }
        }
        pingShelfCodeRegex.find(combined)?.groupValues?.getOrNull(1)?.let { raw ->
            val candidate = normalizeDashes(raw)
            if (!isNoiseCandidate(candidate, rejectMonthDay = true)) {
                return candidate.uppercase()
            }
        }
        for (m in looseShelfRegex.findAll(combined)) {
            val candidate = normalizeDashes(m.groupValues[1])
            if (isNoiseCandidate(candidate, rejectMonthDay = true)) continue
            return candidate.uppercase()
        }
        return null
    }
}
