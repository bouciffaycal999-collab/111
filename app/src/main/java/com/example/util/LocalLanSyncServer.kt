// Casaceram POS — Local Hotspot / Wi-Fi LAN Sync HTTP Server
package com.example.util

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.data.repository.LanSyncMergeSummary
import com.example.data.repository.PosRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

data class LanSyncEndpointInfo(
    val interfaceName: String,
    val ipAddress: String,
    val port: Int,
    val isLikelyHotspot: Boolean
) {
    val displayAddress: String get() = "$ipAddress:$port"
    val fullUrl: String get() = "http://$ipAddress:$port"
}

class LocalLanSyncServer(
    private val repository: PosRepository,
    val port: Int = DEFAULT_PORT,
    private val onPeerSynced: (LanSyncMergeSummary) -> Unit = {},
    private val onError: (String) -> Unit = {},
    private val context: Context? = null
) {
    private var scope: CoroutineScope? = null
    private var acceptJob: Job? = null
    @Volatile
    private var serverSocket: ServerSocket? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    fun start(): Boolean {
        if (isRunning && serverSocket?.isClosed == false) return true
        stop()
        return try {
            val socket = ServerSocket(port)
            socket.reuseAddress = true
            serverSocket = socket
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope = newScope
            isRunning = true
            acceptJob = newScope.launch {
                while (isActive && !socket.isClosed) {
                    try {
                        val client = socket.accept()
                        launch { handleClient(client) }
                    } catch (err: Exception) {
                        if (isActive && !socket.isClosed) {
                            Log.w(TAG, "Accept error: ${err.message}")
                        }
                    }
                }
            }
            true
        } catch (err: Exception) {
            isRunning = false
            serverSocket = null
            onError(err.localizedMessage ?: "Port $port occupé")
            false
        }
    }

    fun stop() {
        isRunning = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        scope?.cancel()
        scope = null
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = SOCKET_TIMEOUT_MS
            val input = BufferedInputStream(client.getInputStream())
            val output = client.getOutputStream()

            val headerBytes = readUntilHeaderEnd(input) ?: return
            val headerText = String(headerBytes, StandardCharsets.ISO_8859_1)
            val lines = headerText.split("\r\n")
            if (lines.isEmpty()) return

            val requestParts = lines[0].split(" ")
            if (requestParts.size < 2) {
                writeJsonResponse(output, 400, "Bad Request", null, """{"ok":false,"error":"Malformed request"}""")
                return
            }
            val method = requestParts[0].uppercase(Locale.US)
            val fullTarget = requestParts[1]
            val rawPath = fullTarget.substringBefore("?")
            val rawQuery = fullTarget.substringAfter("?", "")

            val headers = mutableMapOf<String, String>()
            for (i in 1 until lines.size) {
                val line = lines[i]
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim().lowercase(Locale.US)
                    val value = line.substring(idx + 1).trim()
                    headers[key] = value
                }
            }

            val origin = headers["origin"]
            val allowedOrigin = resolveAllowedCorsOrigin(origin)

            if (method == "OPTIONS") {
                writeCorsPreflight(output, allowedOrigin)
                return
            }

            val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
            if (contentLength < 0 || contentLength > MAX_BODY_BYTES) {
                writeJsonResponse(output, 413, "Payload Too Large", allowedOrigin, """{"ok":false,"error":"Payload too large"}""")
                return
            }

            val bodyString = if (contentLength > 0) {
                val bodyBuf = ByteArray(contentLength)
                var totalRead = 0
                while (totalRead < contentLength) {
                    val read = input.read(bodyBuf, totalRead, contentLength - totalRead)
                    if (read <= 0) break
                    totalRead += read
                }
                String(bodyBuf, 0, totalRead, StandardCharsets.UTF_8)
            } else {
                ""
            }

            // Require valid 4-digit pairing code on every API route
            val expectedCode = repository.getOrCreateLanPairingCode()
            val providedCode = headers["x-casaceram-code"]?.trim().orEmpty()
            if (!constantTimeEquals(expectedCode, providedCode)) {
                writeJsonResponse(
                    output,
                    401,
                    "Unauthorized",
                    allowedOrigin,
                    """{"ok":false,"error":"Code d'appairage incorrect (vérifiez les 4 chiffres sur Android)"}"""
                )
                return
            }

            when {
                method == "GET" && rawPath == "/api/ping" -> {
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("app", "casaceram-pos")
                        put("rev", repository.currentSyncRevision)
                        put("serverNowMs", System.currentTimeMillis())
                        put("device", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                    }.toString()
                    writeJsonResponse(output, 200, "OK", allowedOrigin, resp)
                }

                method == "GET" && rawPath == "/api/state" -> {
                    val snapshotJson = repository.exportLanSyncJson()
                    writeJsonResponse(output, 200, "OK", allowedOrigin, snapshotJson)
                }

                method == "POST" && rawPath == "/api/sync" -> {
                    val summary = if (bodyString.isNotBlank()) {
                        repository.mergeLanSyncJson(bodyString)
                    } else {
                        LanSyncMergeSummary()
                    }
                    onPeerSynced(summary)
                    val freshJson = repository.exportLanSyncJson()
                    writeJsonResponse(output, 200, "OK", allowedOrigin, freshJson)
                }

                method == "GET" && rawPath == "/api/archives" -> {
                    val ctx = context
                    val arr = JSONArray()
                    if (ctx != null) {
                        DailyArchivePdfManager.listArchivedPdfs(ctx).forEach { info ->
                            arr.put(
                                JSONObject().apply {
                                    put("relativePath", info.relativePath)
                                    put("fileName", info.fileName)
                                    put("dayFolder", info.dayFolder)
                                    put("category", info.category)
                                    put("sizeBytes", info.sizeBytes)
                                    put("lastModifiedMs", info.lastModifiedMs)
                                }
                            )
                        }
                    }
                    val resp = JSONObject().apply {
                        put("ok", true)
                        put("archives", arr)
                        put("files", arr)
                    }.toString()
                    writeJsonResponse(output, 200, "OK", allowedOrigin, resp)
                }

                method == "GET" && rawPath == "/api/archives/pdf" -> {
                    val ctx = context
                    val relPath = rawQuery.split("&")
                        .mapNotNull { kv ->
                            val idx = kv.indexOf('=')
                            if (idx > 0 && kv.substring(0, idx) == "path") {
                                runCatching { URLDecoder.decode(kv.substring(idx + 1), "UTF-8") }.getOrNull()
                            } else null
                        }
                        .firstOrNull()
                        .orEmpty()
                    val file = if (ctx != null && relPath.isNotBlank()) {
                        DailyArchivePdfManager.resolveArchiveFile(ctx, relPath)
                    } else null
                    if (file == null) {
                        writeJsonResponse(output, 404, "Not Found", allowedOrigin, """{"ok":false,"error":"Archive PDF introuvable"}""")
                    } else {
                        val bytes = file.readBytes()
                        writeBinaryResponse(output, 200, "OK", "application/pdf", file.name, allowedOrigin, bytes)
                    }
                }

                else -> {
                    writeJsonResponse(output, 404, "Not Found", allowedOrigin, """{"ok":false,"error":"Not found"}""")
                }
            }
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val out = ByteArrayOutputStream(512)
        var state = 0
        while (out.size() < MAX_HEADER_BYTES) {
            val b = input.read()
            if (b == -1) return null
            out.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (state == 4) return out.toByteArray()
        }
        return null
    }

    private fun writeCorsPreflight(output: OutputStream, allowedOrigin: String?) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 204 No Content\r\n")
        if (allowedOrigin != null) {
            sb.append("Access-Control-Allow-Origin: ").append(allowedOrigin).append("\r\n")
            sb.append("Vary: Origin\r\n")
        }
        sb.append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
        sb.append("Access-Control-Allow-Headers: Content-Type, X-Casaceram-Code\r\n")
        sb.append("Access-Control-Max-Age: 600\r\n")
        sb.append("Connection: close\r\n\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        output.flush()
    }

    private fun writeJsonResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        allowedOrigin: String?,
        jsonBody: String
    ) {
        val bytes = jsonBody.toByteArray(StandardCharsets.UTF_8)
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
        sb.append("Content-Type: application/json; charset=utf-8\r\n")
        sb.append("Content-Length: ").append(bytes.size).append("\r\n")
        sb.append("Cache-Control: no-store\r\n")
        if (allowedOrigin != null) {
            sb.append("Access-Control-Allow-Origin: ").append(allowedOrigin).append("\r\n")
            sb.append("Vary: Origin\r\n")
        }
        sb.append("Connection: close\r\n\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        output.write(bytes)
        output.flush()
    }

    private fun writeBinaryResponse(
        output: OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        fileName: String,
        allowedOrigin: String?,
        bytes: ByteArray
    ) {
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
        sb.append("Content-Type: ").append(contentType).append("\r\n")
        sb.append("Content-Disposition: inline; filename=\"").append(safeName).append("\"\r\n")
        sb.append("Content-Length: ").append(bytes.size).append("\r\n")
        sb.append("Cache-Control: no-store\r\n")
        if (allowedOrigin != null) {
            sb.append("Access-Control-Allow-Origin: ").append(allowedOrigin).append("\r\n")
            sb.append("Vary: Origin\r\n")
        }
        sb.append("Connection: close\r\n\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        output.write(bytes)
        output.flush()
    }

    companion object {
        private const val TAG = "LocalLanSyncServer"
        const val DEFAULT_PORT = 8787
        private const val SOCKET_TIMEOUT_MS = 12_000
        private const val MAX_HEADER_BYTES = 16 * 1024
        private const val MAX_BODY_BYTES = 8 * 1024 * 1024

        private fun constantTimeEquals(a: String, b: String): Boolean {
            if (a.isEmpty() || b.isEmpty()) return false
            return MessageDigest.isEqual(
                a.toByteArray(StandardCharsets.UTF_8),
                b.toByteArray(StandardCharsets.UTF_8)
            )
        }

        /**
         * Restrict CORS responses strictly to local/LAN origins and desktop file/null origins.
         */
        fun resolveAllowedCorsOrigin(origin: String?): String? {
            if (origin.isNullOrBlank()) return null
            val trimmed = origin.trim()
            if (trimmed == "null" || trimmed.startsWith("file://")) return trimmed
            val lower = trimmed.lowercase(Locale.US)
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null
            val host = lower.substringAfter("://").substringBefore("/").substringBefore(":")
            val isLocal = host == "localhost" ||
                host == "127.0.0.1" ||
                host.startsWith("192.168.") ||
                host.startsWith("10.") ||
                isPrivate172(host)
            return if (isLocal) trimmed else null
        }

        private fun isPrivate172(host: String): Boolean {
            if (!host.startsWith("172.")) return false
            val parts = host.split(".")
            val second = parts.getOrNull(1)?.toIntOrNull() ?: return false
            return second in 16..31
        }

        fun getDeviceLanEndpoints(port: Int = DEFAULT_PORT): List<LanSyncEndpointInfo> {
            val found = mutableListOf<LanSyncEndpointInfo>()
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
                while (interfaces.hasMoreElements()) {
                    val nif = interfaces.nextElement()
                    if (!nif.isUp || nif.isLoopback) continue
                    val ifaceName = nif.name.orEmpty().lowercase(Locale.US)
                    val addrs = nif.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress.orEmpty()
                            if (ip.isBlank()) continue
                            val isPrivate = ip.startsWith("192.168.") || ip.startsWith("10.") || isPrivate172(ip)
                            if (!isPrivate) continue
                            val likelyHotspot = ifaceName.contains("ap") ||
                                ifaceName.contains("swlan") ||
                                ifaceName.contains("rndis") ||
                                ifaceName.contains("tether") ||
                                ip.startsWith("192.168.43.") ||
                                ip.startsWith("192.168.137.")
                            found.add(
                                LanSyncEndpointInfo(
                                    interfaceName = nif.name.orEmpty(),
                                    ipAddress = ip,
                                    port = port,
                                    isLikelyHotspot = likelyHotspot
                                )
                            )
                        }
                    }
                }
            }
            return found
                .distinctBy { it.ipAddress }
                .sortedWith(
                    compareByDescending<LanSyncEndpointInfo> { it.isLikelyHotspot }
                        .thenBy { it.ipAddress }
                )
        }
    }
}
