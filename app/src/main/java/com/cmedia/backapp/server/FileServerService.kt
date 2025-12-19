package com.cmedia.backapp.server

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import com.cmedia.backapp.MainActivity
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.cio.CIO
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.html.respondHtml
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondOutputStream
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.method
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.h1
import kotlinx.html.li
import kotlinx.html.ul
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class FileServerService : Service() {

    private var server: ApplicationEngine? = null

    private val rfc1123Formatter = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("GMT")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val port = intent.getIntExtra(EXTRA_PORT, 8080)
                val treeUriStr = intent.getStringExtra(EXTRA_TREE_URI)
                if (treeUriStr == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                try {
                    val treeUri = Uri.parse(treeUriStr)
                    val rootDocFile = DocumentFile.fromTreeUri(this, treeUri)
                    if (rootDocFile == null || !rootDocFile.canRead()) {
                        stopSelf()
                        return START_NOT_STICKY
                    }

                    server = embeddedServer(CIO, port = port) {
                        routing {
                            get("/") { call.respondRedirect("/files") }

                            route("/files/{remotePath...}") {
                                handleOptions()
                                handlePropfind(rootDocFile)
                                handleGet(rootDocFile)
                            }
                            // Route for the root of /files itself
                            route("/files") {
                                handleOptions()
                                handlePropfind(rootDocFile)
                                handleGet(rootDocFile)
                            }
                        }
                    }
                    server?.start(wait = false)
                    startForeground(1, createNotification())
                    Toast.makeText(this, "Server started on port $port", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e(TAG, "Error starting server", e)
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    stopSelf()
                }
            }
            ACTION_STOP -> {
                server?.stop(1_000, 2_000)
                stopSelf()
                Toast.makeText(this, "Server stopped", Toast.LENGTH_SHORT).show()
            }
        }
        return START_NOT_STICKY
    }

    private fun Route.handleOptions() {
        method(HttpMethod.Options) {
            handle { 
                call.response.header("DAV", "1, 2")
                call.response.header("Allow", "OPTIONS, GET, HEAD, PROPFIND")
                call.respond(HttpStatusCode.OK)
            }
        }
    }

    private fun Route.handlePropfind(rootDocFile: DocumentFile) {
        method(HttpMethod("PROPFIND")) {
            handle { 
                val remotePath = call.parameters.getAll("remotePath")?.joinToString("/") ?: ""
                val currentFile = findFile(rootDocFile, remotePath)

                if (currentFile == null) {
                    call.respondText("Not Found", status = HttpStatusCode.NotFound)
                    return@handle
                }

                val depth = call.request.headers["Depth"] ?: "1"
                // For a directory, WebDAV expects a response for the directory itself, and for its children.
                val filesToList = if (depth == "1" && currentFile.isDirectory) {
                    listOf(currentFile) + currentFile.listFiles()
                } else {
                    listOf(currentFile)
                }

                val responses = filesToList.mapNotNull { file ->
                    var pathSegment = if (remotePath.isEmpty()) file.name else "$remotePath/${file.name}"
                    if (file == currentFile) pathSegment = remotePath // Use the original path for the directory itself

                    var href = "/files/$pathSegment"
                    if (file.isDirectory && !href.endsWith('/')) {
                        href += "/"
                    }
                    createWebDavResponse(file, href)
                }.joinToString("")

                val multiStatusXml = """<?xml version="1.0" encoding="utf-8" ?>
<D:multistatus xmlns:D="DAV:">$responses</D:multistatus>"""
                call.respondText(multiStatusXml, ContentType.parse("application/xml; charset=utf-8"), HttpStatusCode.MultiStatus)
            }
        }
    }

    private fun Route.handleGet(rootDocFile: DocumentFile) {
        get {
            val remotePath = call.parameters.getAll("remotePath")?.joinToString("/") ?: ""
            val currentFile = findFile(rootDocFile, remotePath)

            if (currentFile == null) {
                call.respondText("Not Found", status = HttpStatusCode.NotFound)
                return@get
            }

            if (currentFile.isDirectory) {
                val files = currentFile.listFiles()
                    .filter { it.name != null && !it.name!!.startsWith('.') }
                    .sortedWith(compareBy({ !it.isDirectory }, { it.name?.lowercase() }))

                call.respondHtml {
                    body {
                        h1 { +"Contents of /$remotePath" }
                        ul {
                            if (remotePath.isNotEmpty()) {
                                val parentPath = remotePath.substringBeforeLast('/', "")
                                li { a(href = "/files/$parentPath") { +"../" } }
                            }
                            files.forEach { file ->
                                val fileName = file.name!!
                                val newPath = if (remotePath.isEmpty()) fileName else "$remotePath/$fileName"
                                li { a(href = "/files/$newPath") { if(file.isDirectory) {+"📁 $fileName/"} else {+"📄 $fileName"} } }
                            }
                        }
                    }
                }
            } else {
                val fileSize = currentFile.length()
                call.response.header(HttpHeaders.ContentLength, fileSize.toString())
                val mimeType = contentResolver.getType(currentFile.uri) ?: "application/octet-stream"
                call.respondOutputStream(ContentType.parse(mimeType), HttpStatusCode.OK) {
                    contentResolver.openInputStream(currentFile.uri)?.copyTo(this)
                }
            }
        }
    }

    private fun findFile(root: DocumentFile, path: String): DocumentFile? {
        if (path.isEmpty()) return root
        return path.split('/').filter { it.isNotEmpty() }.fold(root as DocumentFile?) { current, segment ->
            current?.findFile(segment)
        }
    }

    private fun createWebDavResponse(file: DocumentFile, href: String): String {
        val status = "HTTP/1.1 200 OK"
        val resourceType = if (file.isDirectory) "<D:collection/>" else ""
        val lastModified = rfc1123Formatter.format(Date(file.lastModified()))
        val contentLength = if (!file.isDirectory) "<D:getcontentlength>${file.length()}</D:getcontentlength>" else ""
        return """<D:response>
            <D:href>$href</D:href>
            <D:propstat>
                <D:prop>
                    <D:displayname>${file.name}</D:displayname>
                    <D:resourcetype>$resourceType</D:resourcetype>
                    <D:getlastmodified>$lastModified</D:getlastmodified>
                    $contentLength
                </D:prop>
                <D:status>$status</D:status>
            </D:propstat>
        </D:response>"""
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("File Server").setContentText("Serving files")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        .build()

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "File Server", NotificationManager.IMPORTANCE_DEFAULT)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "FileServerService"
        const val ACTION_START = "com.cmedia.backapp.service.action.START"
        const val ACTION_STOP = "com.cmedia.backapp.service.action.STOP"
        const val EXTRA_PORT = "com.cmedia.backapp.service.extra.PORT"
        const val EXTRA_TREE_URI = "com.cmedia.backapp.service.extra.TREE_URI"
        private const val CHANNEL_ID = "FileServerService"
    }
}