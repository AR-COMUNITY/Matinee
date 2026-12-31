package my.id.arifzyn.matinee.core.playback

import java.io.Closeable
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** A minimal HTTP server for the files in resources/media, with byte ranges and forced failures. */
class MediaServer : Closeable {

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))

    /** Answers every request with this status when set. */
    @Volatile var forcedStatus: Int? = null

    /** Drops every connection when true, like a lost network. */
    @Volatile var offline = false

    /** Refuses requests without this header when set. */
    @Volatile var requiredHeader: Pair<String, String>? = null

    /** Paths that serve a file under another name, with the content type to send. */
    val aliases = ConcurrentHashMap<String, Pair<String, String>>()

    /** Answers requests for these files with this status. */
    val statuses = ConcurrentHashMap<String, Int>()

    /** Drops the connection after this many bytes of a file when set. */
    @Volatile var cutAfter: Int? = null

    /** Requests for these files wait until the name is removed. */
    val held: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** Every request so far. */
    val requests = CopyOnWriteArrayList<Request>()

    class Request(val path: String, val headers: Map<String, String>)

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
        val headers = lines.drop(1).associate { it.substringBefore(':').lowercase() to it.substringAfter(':').trim() }
        requests += Request(name, headers)
        while (name in held && !socket.isClosed) Thread.sleep(5)
        val (file, contentType) = aliases[name] ?: (name to null)
        val body = javaClass.getResource("/media/$file")?.readBytes()
        val out = client.getOutputStream()
        val refused = requiredHeader?.let { (key, value) -> headers[key.lowercase()] != value } == true
        val status = forcedStatus ?: statuses[name] ?: if (refused) 403 else if (body == null) 404 else null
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
        val type = contentType?.let { "Content-Type: $it\r\n" }.orEmpty()
        out.write((head + type + "Accept-Ranges: bytes\r\nContent-Length: ${end - start + 1}\r\nConnection: close\r\n\r\n").toByteArray())
        val cut = cutAfter?.takeIf { it < end - start + 1 }
        out.write(body, start, cut ?: (end - start + 1))
        if (cut != null) {
            // Let the client read it first. Closing with this option then resets the connection.
            Thread.sleep(50)
            client.setSoLinger(true, 0)
        }
    }
}
