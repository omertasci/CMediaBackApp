package com.cmedia.backapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.lifecycleScope
import com.cmedia.backapp.prefs.AppPrefs
import com.cmedia.backapp.ui.AppRoot
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pickFolder =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            if (uri != null) {
                contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                lifecycleScope.launch {
                    AppPrefs.setSharedTreeUri(this@MainActivity, uri.toString())
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppRoot(
                        onPickFolder = { pickFolder.launch(null) },
                    )
                }
            }
        }
    }
}
