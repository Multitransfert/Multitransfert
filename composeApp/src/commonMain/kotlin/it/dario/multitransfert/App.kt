package it.dario.multitransfert

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.vinceglb.filekit.compose.rememberFileKitPickerLauncher
import io.github.vinceglb.filekit.core.PickerType
import it.dario.multitransfert.models.FileMetadata
import it.dario.multitransfert.services.GithubService
import it.dario.multitransfert.services.SupabaseService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    MaterialTheme {
        val scope = rememberCoroutineScope()
        val uriHandler = LocalUriHandler.current
        val githubService = remember { GithubService() }
        val supabaseService = remember { SupabaseService() }
        
        var files by remember { mutableStateOf(emptyList<FileMetadata>()) }
        var isUploading by remember { mutableStateOf(false) }

        // Configurazione del selettore file universale
        val launcher = rememberFileKitPickerLauncher(type = PickerType.File()) { file ->
            file?.let { platformFile ->
                scope.launch {
                    isUploading = true
                    try {
                        val bytes = platformFile.readBytes()
                        val githubResponse = githubService.uploadAsset(platformFile.name, bytes)
                        
                        if (githubResponse != null) {
                            val metadata = FileMetadata(
                                name = platformFile.name,
                                size = bytes.size.toLong(),
                                githubAssetId = githubResponse.id,
                                downloadUrl = githubResponse.browser_download_url,
                                senderId = "device-${(0..1000).random()}" 
                            )
                            supabaseService.saveFileMetadata(metadata)
                            files = supabaseService.getFiles()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        isUploading = false
                    }
                }
            }
        }

        // Caricamento iniziale dei file
        LaunchedEffect(Unit) {
            try {
                files = supabaseService.getFiles()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("MultiTransfert EPICO") },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { launcher.launch() }) {
                    Icon(Icons.Default.Add, contentDescription = "Carica file")
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (isUploading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("Caricamento su GitHub Storage...", modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                }
                
                if (files.isEmpty() && !isUploading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Nessun file condiviso. Inizia caricandone uno!", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(files) { file ->
                            ListItem(
                                headlineContent = { Text(file.name) },
                                supportingContent = { Text("${file.size / 1024} KB") },
                                trailingContent = {
                                    IconButton(onClick = {
                                        file.downloadUrl?.let { uriHandler.openUri(it) }
                                    }) {
                                        Icon(Icons.Default.Download, contentDescription = "Scarica")
                                    }
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}
