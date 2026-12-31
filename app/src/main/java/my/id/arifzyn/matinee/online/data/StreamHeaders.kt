package my.id.arifzyn.matinee.online.data

enum class HeaderProblem { Incomplete, InvalidName, InvalidValue, Duplicate }

sealed interface HeadersCheck {
    class Valid(val headers: Map<String, String>) : HeadersCheck
    class Invalid(val problem: HeaderProblem) : HeadersCheck
}

private val HeaderName = Regex("^[A-Za-z0-9!#$%&'*+.^_`|~-]+$")

/** Checks name and value pairs. Pairs that are completely empty are skipped. */
fun checkHeaders(pairs: List<Pair<String, String>>): HeadersCheck {
    val headers = linkedMapOf<String, String>()
    for ((rawName, rawValue) in pairs) {
        val name = rawName.trim()
        val value = rawValue.trim()
        val problem = when {
            name.isEmpty() && value.isEmpty() -> continue
            name.isEmpty() || value.isEmpty() -> HeaderProblem.Incomplete
            !HeaderName.matches(name) -> HeaderProblem.InvalidName
            // Android refuses to send anything else.
            value.any { it !in ' '..'~' } -> HeaderProblem.InvalidValue
            headers.keys.any { it.equals(name, ignoreCase = true) } -> HeaderProblem.Duplicate
            else -> null
        }
        if (problem != null) return HeadersCheck.Invalid(problem)
        headers[name] = value
    }
    return HeadersCheck.Valid(headers)
}
