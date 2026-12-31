package my.id.arifzyn.matinee.core.playback

import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/** A minimal HTTP server for the files in resources/media, with byte ranges and forced failures. */
class MediaServer : Closeable {

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    /** Answers every request with this status when set. */
    @Volatile var forcedStatus: Int? = null

    /** Drops every connection when true, like a lost network. */
    @Volatile var offline = false

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { runCatching { client.use(::answer) } }
            }
        }
    }

    fun url(path: String) = "http://127.0.0.1:${socket.localPort}/$path"

    override fun close() = socket.close()

    private fun answer(client: Socket) {
        val lines = client.getInputStream().bufferedReader().lineSequence().takeWhile { it.isNotEmpty() }.toList()
        if (offline || lines.isEmpty()) return
        val name = lines.first().split(' ')[1].substringAfterLast('/').substringBefore('?')
        val body = javaClass.getResource("/media/$name")?.readBytes()
        val out = client.getOutputStream()
        val status = forcedStatus ?: if (body == null) 404 else null
        if (status != null || body == null) {
            out.write("HTTP/1.1 $status Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".toByteArray())
            return
        }
        val range = lines.firstOrNull { it.startsWith("Range:", ignoreCase = true) }
            ?.substringAfter("bytes=")?.split('-')
        val start = range?.get(0)?.toInt() ?: 0
        val end = range?.get(1)?.toIntOrNull() ?: body.lastIndex
        val head = if (range == null) {
            "HTTP/1.1 200 OK\r\n"
        } else {
            "HTTP/1.1 206 Partial Content\r\nContent-Range: bytes $start-$end/${body.size}\r\n"
        }
        out.write((head + "Accept-Ranges: bytes\r\nContent-Length: ${end - start + 1}\r\nConnection: close\r\n\r\n").toByteArray())
        out.write(body, start, end - start + 1)
    }
}
