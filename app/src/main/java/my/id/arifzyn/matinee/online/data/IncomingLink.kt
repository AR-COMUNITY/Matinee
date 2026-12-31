package my.id.arifzyn.matinee.online.data

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A link another app shared, until the Online screen takes it. */
@Singleton
class IncomingLink @Inject constructor() {

    private val _url = MutableStateFlow<String?>(null)
    val url: StateFlow<String?> = _url.asStateFlow()

    fun offer(url: String) {
        _url.value = url
    }

    fun taken() {
        _url.value = null
    }
}
