package com.junkfood.seal.ui.page.downloadv2

import android.content.Intent
import android.net.Uri
import android.text.Html
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.junkfood.seal.R
import com.junkfood.seal.util.makeToast
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NeravaSearchDialog(onDismiss: () -> Unit, onOpenAudio: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val settings = remember { NeravaSearchSettings(context.applicationContext) }
    var custom by remember { mutableStateOf(settings.customProviders()) }
    val providers = custom
    var openAudioEnabled by remember { mutableStateOf(settings.openAudioEnabled()) }
    var selected by rememberSaveable { mutableStateOf("") } // empty = native YouTube
    var query by rememberSaveable { mutableStateOf("") }
    var key by remember { mutableStateOf(settings.loadYouTubeKey()) }
    var officialApi by remember { mutableStateOf(settings.useOfficialApi() && key.isNotBlank()) }
    var showSettings by remember { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf("") }
    var request by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var errorCode by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(emptyList<NeravaVideo>()) }

    fun openExternal(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { error = true }
    }

    fun selectProvider(template: String) {
        selected = template
        request = null
        results = emptyList()
        submitted = ""
        error = false
        loading = false
    }

    val submit: () -> Unit = {
        if (query.isNotBlank()) {
            keyboard?.hide()
            if (selected.isNotEmpty()) {
                providers.firstOrNull { it.template == selected }?.let { openExternal(it.url(query)) }
            } else if (!officialApi || key.isBlank()) {
                openExternal(NeravaYouTube.searchUrl(query))
            } else {
                submitted = query.trim()
                revision++
                request = submitted to revision
            }
        }
    }

    LaunchedEffect(request, officialApi) {
        val job = request ?: return@LaunchedEffect
        loading = true
        error = false
        errorCode = 0
        results = emptyList()
        try {
            results = if (officialApi && key.isNotBlank()) NeravaYouTubeNative.search(job.first, key)
                else emptyList()
        } catch (canceled: CancellationException) {
            throw canceled
        } catch (failure: NeravaYouTubeNative.SearchException) {
            errorCode = failure.status
            error = true
        } catch (_: Exception) {
            error = true
        } finally {
            loading = false
        }
    }

    if (showSettings) {
        NeravaProvidersDialog(
            custom = custom,
            openAudioEnabled = openAudioEnabled,
            onOpenAudioEnabled = { value ->
                openAudioEnabled = value
                settings.setOpenAudioEnabled(value)
            },
            hasKey = key.isNotBlank(),
            officialApi = officialApi,
            onChangeMode = { value ->
                officialApi = value
                settings.setOfficialApi(value)
                request = null
                results = emptyList()
                submitted = ""
                error = false
                loading = false
            },
            onSaveKey = { entered ->
                if (settings.saveYouTubeKey(entered)) {
                    key = entered.trim()
                    if (key.isBlank()) {
                        officialApi = false
                        settings.setOfficialApi(false)
                    }
                    true
                } else false
            },
            onChangeProviders = { changed ->
                custom = changed
                settings.saveProviders(changed)
                if (selected.isNotEmpty() && changed.none { it.template == selected })
                    selectProvider("")
            },
            onDismiss = { showSettings = false },
        )
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Image(painterResource(R.drawable.nerava_mark), null, Modifier.size(32.dp))
                        Text(stringResource(R.string.nerava_discover))
                    }
                },
                navigationIcon = { IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.nerava_close))
                } },
                actions = { IconButton(onClick = { showSettings = true }) {
                    Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.nerava_providers))
                } },
            )
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selected.isEmpty(), onClick = { selectProvider("") }, label = { Text("YouTube") })
                    if (openAudioEnabled) FilterChip(selected = false, onClick = onOpenAudio,
                        label = { Text(stringResource(R.string.nerava_free_audio)) })
                    providers.forEach { provider ->
                        FilterChip(selected = selected == provider.template,
                            onClick = { selectProvider(provider.template) }, label = { Text(provider.name) })
                    }
                }
                OutlinedTextField(
                    value = query, onValueChange = { query = it.take(160) },
                    label = { Text(stringResource(R.string.nerava_query)) },
                    singleLine = true,
                    trailingIcon = { IconButton(onClick = submit, enabled = query.isNotBlank() && !loading) {
                        Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.nerava_search))
                    } },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (!loading) submit() }),
                )

                if (selected.isNotEmpty()) {
                    Text(stringResource(R.string.nerava_external_provider), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = submit, enabled = query.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.nerava_search))
                    }
                } else {
                    Text(stringResource(R.string.nerava_native_explanation), style = MaterialTheme.typography.bodySmall)
                    if (!officialApi || key.isBlank()) {
                        Text(stringResource(R.string.nerava_key_needed))
                        Button(onClick = { showSettings = true }) { Text(stringResource(R.string.nerava_key_configure)) }
                        if (query.isNotBlank()) TextButton(onClick = {
                            openExternal(NeravaYouTube.searchUrl(query))
                        }) { Text(stringResource(R.string.nerava_external)) }
                    } else if (loading) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else if (error) {
                        Text(
                            if (errorCode == 403 || errorCode == 429) stringResource(R.string.nerava_key_error)
                            else stringResource(R.string.nerava_load_error),
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = { openExternal(NeravaYouTube.searchUrl(query)) }) {
                            Text(stringResource(R.string.nerava_external))
                        }
                    } else if (results.isNotEmpty()) {
                        LazyColumn(Modifier.weight(1f)) {
                            items(results, key = { it.id }) { video ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        Modifier.weight(1f).clickable { openExternal(video.watchUrl) },
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                    AsyncImage(model = video.thumbnail, contentDescription = null,
                                        modifier = Modifier.size(112.dp, 64.dp), contentScale = ContentScale.Crop)
                                    Column(Modifier.weight(1f)) {
                                        Text(Html.fromHtml(video.title, Html.FROM_HTML_MODE_LEGACY).toString(),
                                            style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(Html.fromHtml(video.channel, Html.FROM_HTML_MODE_LEGACY).toString(),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        val duration = video.durationSeconds?.let { seconds ->
                                            "%d:%02d".format(seconds / 60, seconds % 60)
                                        }
                                        Text(listOfNotNull("YouTube", duration).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    }
                                    // Copy only the canonical public watch URL; no player launch or download action.
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(video.watchUrl))
                                        context.makeToast(R.string.link_copied)
                                    }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.copy_link))
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    } else if (submitted.isNotBlank()) {
                        Text(stringResource(R.string.open_audio_empty))
                    } else {
                        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.nerava_empty))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeravaProvidersDialog(
    custom: List<NeravaProvider>,
    openAudioEnabled: Boolean,
    onOpenAudioEnabled: (Boolean) -> Unit,
    hasKey: Boolean,
    officialApi: Boolean,
    onChangeMode: (Boolean) -> Unit,
    onSaveKey: (String) -> Boolean,
    onChangeProviders: (List<NeravaProvider>) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var keyError by remember { mutableStateOf(false) }
    var apiKey by remember { mutableStateOf("") } // never placed in saved instance state
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.nerava_providers)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.nerava_provider_add), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.nerava_provider_help), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = name, onValueChange = { name = it.take(60); error = false },
                    singleLine = true, label = { Text(stringResource(R.string.nerava_provider_name)) })
                OutlinedTextField(value = address, onValueChange = { address = it.take(2000); error = false },
                    label = { Text(stringResource(R.string.nerava_provider_url)) }, minLines = 1, maxLines = 3)
                Button(onClick = {
                    val provider = NeravaProvider.make(name, address)
                    error = provider == null || custom.any { it.template == provider.template } || custom.size >= 30
                    if (!error && provider != null) {
                        onChangeProviders(custom + provider); name = ""; address = ""
                    }
                }, enabled = name.isNotBlank() && address.isNotBlank()) { Text(stringResource(R.string.nerava_save)) }
                if (error) Text(stringResource(R.string.nerava_provider_invalid), color = MaterialTheme.colorScheme.error)
                Text(stringResource(R.string.orca_provider_suggestions), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.orca_provider_opt_in), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Openverse")
                        Text(stringResource(R.string.nerava_free_audio), style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = openAudioEnabled, onCheckedChange = onOpenAudioEnabled)
                }
                NeravaProvider.presets.forEach { preset ->
                    val enabled = custom.any { it.template == preset.template }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(preset.name, Modifier.weight(1f))
                        Switch(checked = enabled, enabled = enabled || custom.size < 30, onCheckedChange = {
                            onChangeProviders(NeravaProvider.changePreset(custom, preset, it))
                        })
                    }
                }
                custom.filterNot { provider -> NeravaProvider.presets.any { it.template == provider.template } }.forEach { provider ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(provider.name)
                            Text(provider.template, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        TextButton(onClick = { onChangeProviders(custom.filterNot { it.template == provider.template }) }) {
                            Text(stringResource(R.string.nerava_remove))
                        }
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.orca_official_mode), Modifier.weight(1f))
                    Switch(checked = officialApi, onCheckedChange = onChangeMode, enabled = hasKey)
                }
                Text(stringResource(R.string.orca_public_mode_help), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.nerava_key_configure), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.nerava_key_help), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://console.cloud.google.com/apis/library/youtube.googleapis.com"))) }
                }) { Text(stringResource(R.string.nerava_key_console)) }
                OutlinedTextField(value = apiKey, onValueChange = { apiKey = it.take(150) },
                    singleLine = true, label = { Text(if (hasKey) stringResource(R.string.nerava_key_saved)
                        else stringResource(R.string.nerava_key_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        keyError = !onSaveKey(apiKey)
                        if (!keyError) apiKey = ""
                    }, enabled = apiKey.isNotBlank()) { Text(stringResource(R.string.nerava_save)) }
                    if (hasKey) TextButton(onClick = {
                        keyError = !onSaveKey("")
                        if (!keyError) apiKey = ""
                    }) { Text(stringResource(R.string.nerava_remove)) }
                }
                if (keyError) Text(stringResource(R.string.nerava_secure_error), color = MaterialTheme.colorScheme.error)
                HorizontalDivider()
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.nerava_close)) } },
    )
}
