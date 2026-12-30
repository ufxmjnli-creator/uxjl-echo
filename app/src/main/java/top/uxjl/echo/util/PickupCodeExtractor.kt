package top.uxjl.echo.util

object PickupCodeExtractor {
    private val contextHintRegex = Regex(
        """取件码|取货码|提货码|开箱码|驿站|丰巢|菜鸟|兔喜|妈妈驿站|快递柜|自提柜|凭码取件|柜机|代收点|快件已到|包裹已到|快递已到"""
    )

    // Pattern 1: Explicit hyphenated shelf/locker codes like 12-3-4508, A-12-3, A1-2-304, 3-201
    private val shelfCodeRegex = Regex(
        """(?:取件码|取货码|提货码|开箱码|凭码|凭)\s*[:：为是]?\s*((?:[A-Za-z]|[A-Za-z]?\d{1,3})(?:-[A-Za-z]?\d{1,5}){1,3})"""
    )

    // Pattern 2: Standalone shelf code when context hint matches (e.g. "菜鸟驿站 18-2-3045 到了")
    private val looseShelfRegex = Regex(
        """(?<![A-Za-z0-9-])((?:[A-Za-z]|[A-Za-z]?\d{1,3})-[A-Za-z]?\d{1,4}(?:-[A-Za-z]?\d{1,5})?)(?![A-Za-z0-9-])"""
    )

    // Pattern 3: Pure numeric/alphanumeric locker codes (e.g. 丰巢 取件码 847291 / A30582)
    private val explicitCodeRegex = Regex(
        """(?:取件码|取货码|提货码|开箱码|凭码)\s*[:：为是]?\s*([A-Za-z]?\d{4,8})"""
    )

    private val monthDayDateRegex = Regex("""^(?:0?[1-9]|1[0-2])-(?:0?[1-9]|[12]\d|3[01])$""")
    private val yearDatePrefixRegex = Regex("""^(?:201\d|202\d|203\d)-(?:0?[1-9]|1[0-2])(?:-(?:0?[1-9]|[12]\d|3[01]))?$""")

    fun extract(title: String, content: String): String? {
        val combined = "$title $content"
        if (!contextHintRegex.containsMatchIn(combined)) return null

        shelfCodeRegex.find(combined)?.groupValues?.getOrNull(1)?.let { candidate ->
            if (!monthDayDateRegex.matches(candidate) && !yearDatePrefixRegex.matches(candidate)) {
                return candidate.uppercase()
            }
        }
        explicitCodeRegex.find(combined)?.groupValues?.getOrNull(1)?.let { return it.uppercase() }
        for (m in looseShelfRegex.findAll(combined)) {
            val candidate = m.groupValues[1]
            if (yearDatePrefixRegex.matches(candidate)) continue
            if (monthDayDateRegex.matches(candidate)) continue
            return candidate.uppercase()
        }
        return null
    }
}
