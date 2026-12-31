package my.id.arifzyn.matinee.online

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.mutableStateListOf
import my.id.arifzyn.matinee.online.data.HeadersCheck
import my.id.arifzyn.matinee.online.data.SavedLink
import my.id.arifzyn.matinee.online.data.checkHeaders

/** One extra header the user added. */
class HeaderField(name: String = "", value: String = "") {
    val name = TextFieldState(name)
    val value = TextFieldState(value)
}

/** The text fields of the Online form. */
class LinkFormState {
    val url = TextFieldState()
    val referer = TextFieldState()
    val userAgent = TextFieldState()
    val extraHeaders = mutableStateListOf<HeaderField>()

    val headerCount: Int
        get() = listOf(referer, userAgent).count { it.text.isNotBlank() } +
            extraHeaders.count { it.name.text.isNotBlank() }

    fun checkHeaders(): HeadersCheck = checkHeaders(
        buildList {
            if (referer.text.isNotBlank()) add(REFERER to referer.text.toString())
            if (userAgent.text.isNotBlank()) add(USER_AGENT to userAgent.text.toString())
            extraHeaders.forEach { add(it.name.text.toString() to it.value.text.toString()) }
        },
    )

    fun fill(link: SavedLink) {
        clear()
        url.setTextAndPlaceCursorAtEnd(link.url)
        link.headers.forEach { (name, value) ->
            when {
                name.equals(REFERER, ignoreCase = true) -> referer.setTextAndPlaceCursorAtEnd(value)
                name.equals(USER_AGENT, ignoreCase = true) -> userAgent.setTextAndPlaceCursorAtEnd(value)
                else -> extraHeaders += HeaderField(name, value)
            }
        }
    }

    fun clear() {
        url.clearText()
        clearHeaders()
    }

    fun clearHeaders() {
        referer.clearText()
        userAgent.clearText()
        extraHeaders.clear()
    }

    private companion object {
        const val REFERER = "Referer"
        const val USER_AGENT = "User-Agent"
    }
}
