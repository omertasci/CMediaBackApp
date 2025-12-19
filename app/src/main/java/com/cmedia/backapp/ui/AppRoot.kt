package com.cmedia.backapp.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.cmedia.backapp.prefs.AppPrefs
import com.cmedia.backapp.server.FileServerService
import com.cmedia.backapp.server.NetUtil
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(
    onPickFolder: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val sharedUri by AppPrefs.sharedTreeUriFlow(context).collectAsState(initial = null)
    val port by AppPrefs.portFlow(context).collectAsState(initial = 8080)

    var portText by remember(port) { mutableStateOf(port.toString()) }
    var ipText by remember { mutableStateOf("…") }

    LaunchedEffect(Unit) {
        ipText = NetUtil.getLocalIpv4Address() ?: "unknown"
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("HTTP File Server") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Share URL")
                    Text("http://$ipText:${port}/files/")
                }
            }

            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Shared folder")
                    Text(sharedUri ?: "Not selected")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickFolder) { Text("Pick folder") }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    AppPrefs.setSharedTreeUri(context, null)
                                }
                            },
                            enabled = sharedUri != null,
                        ) { Text("Clear") }
                    }
                }
            }

            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Server settings")
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter { ch -> ch.isDigit() }.take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val newPort = portText.toIntOrNull()?.coerceIn(1024, 65535) ?: 8080
                                portText = newPort.toString()
                                coroutineScope.launch {
                                    AppPrefs.setPort(context, newPort)
                                }
                                startServer(context, newPort, sharedUri)
                            },
                            enabled = sharedUri != null,
                        ) { Text("Start") }
                        Button(
                            onClick = { stopServer(context) },
                        ) { Text("Stop") }
                    }
                    Text("Tip: keep the app installed; the server runs as a foreground service with a notification.")
                }
            }
        }
    }
}

private fun startServer(context: Context, port: Int, sharedUri: String?) {
    if (sharedUri == null) {
        Toast.makeText(context, "Please select a folder first", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(context, FileServerService::class.java).apply {
        action = FileServerService.ACTION_START
        putExtra(FileServerService.EXTRA_PORT, port)
        putExtra(FileServerService.EXTRA_TREE_URI, sharedUri)
    }
    ContextCompat.startForegroundService(context, intent)
}

private fun stopServer(context: Context) {
    val intent = Intent(context, FileServerService::class.java).apply {
        action = FileServerService.ACTION_STOP
    }
    context.startService(intent)
}
