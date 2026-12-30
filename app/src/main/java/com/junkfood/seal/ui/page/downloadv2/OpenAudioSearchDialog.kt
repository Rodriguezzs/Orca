package com.junkfood.seal.ui.page.downloadv2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.junkfood.seal.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun OpenAudioSearchDialog(onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf("") }
    var revision by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf(emptyList<OpenAudioResult>()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<OpenAudioResult?>(null) }
    var permissionPending by remember { mutableStateOf<OpenAudioResult?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var downloadMessage by remember { mutableStateOf<Int?>(null) }
    fun queue(result: OpenAudioResult) {
        if (downloading) return
        val file = OrcaAuthorizedFile.plan(result) ?: return
        downloading = true
        downloadMessage = null
        scope.launch {
            try {
                if (!OrcaAuthorizedFile.verify(file)) {
                    downloadMessage = R.string.orca_direct_unavailable
                } else {
                    OrcaAuthorizedDownload.enqueue(context, result, file)
                    downloadMessage = R.string.orca_direct_queued
                }
            } catch (canceled: CancellationException) { throw canceled }
              catch (_: Exception) { downloadMessage = R.string.orca_direct_unavailable }
            finally { downloading = false }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val result = permissionPending
        permissionPending = null
        if (granted && result != null) queue(result)
        else downloadMessage = R.string.orca_direct_permission
    }
    pending?.let { chosen ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.orca_direct_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(chosen.title, style = MaterialTheme.typography.titleSmall)
                    Text(chosen.creator.ifBlank { stringResource(R.string.open_audio_unknown) } +
                        " · " + chosen.license.uppercase())
                    Text(stringResource(R.string.orca_direct_verify), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { runCatching { uriHandler.openUri(chosen.source) } }) {
                        Text(stringResource(R.string.open_audio_source))
                    }
                    TextButton(onClick = { runCatching { uriHandler.openUri(chosen.licenseUrl) } }) {
                        Text(stringResource(R.string.orca_direct_license))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(
                            context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        permissionPending = chosen
                        permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else queue(chosen)
                }) { Text(stringResource(R.string.orca_direct_confirm)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.open_audio_close)) } },
        )
    }
    val submit = {
        if (query.isNotBlank()) {
            keyboard?.hide()
            submitted = query.trim()
            revision++
        }
    }
    LaunchedEffect(submitted, revision) {
        if (submitted.isBlank()) return@LaunchedEffect
        loading = true
        error = false
        results = emptyList()
        try {
            results = OpenAudioSearch.search(submitted)
        } catch (canceled: CancellationException) {
            throw canceled
        } catch (_: Exception) {
            error = true
        } finally {
            loading = false
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.open_audio_search)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.open_audio_explanation), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(160) },
                    label = { Text(stringResource(R.string.open_audio_query)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                )
                Button(onClick = submit, enabled = query.isNotBlank() && !loading, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.open_audio_submit))
                }
                if (downloading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                downloadMessage?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall) }
                when {
                    loading -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    error -> Text(stringResource(R.string.open_audio_error))
                    submitted.isNotBlank() && results.isEmpty() -> Text(stringResource(R.string.open_audio_empty))
                    results.isNotEmpty() -> LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(results, key = { it.url }) { result ->
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Text(result.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    result.creator.ifBlank { stringResource(R.string.open_audio_unknown) } +
                                        " · " + result.license.uppercase(),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { runCatching { uriHandler.openUri(result.source) } }) {
                                        Text(stringResource(R.string.open_audio_source))
                                    }
                                    if (OrcaAuthorizedFile.plan(result) != null) {
                                        TextButton(onClick = { pending = result }, enabled = !downloading) {
                                            Text(stringResource(R.string.orca_direct_button))
                                        }
                                    }
                                }
                                if (OrcaAuthorizedFile.plan(result) == null)
                                    Text(stringResource(R.string.orca_direct_unavailable), style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.open_audio_close)) } },
    )
}
