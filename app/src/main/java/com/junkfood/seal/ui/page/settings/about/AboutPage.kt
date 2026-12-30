package com.junkfood.seal.ui.page.settings.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.UpdateDisabled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.junkfood.seal.App
import com.junkfood.seal.App.Companion.packageInfo
import com.junkfood.seal.R
import com.junkfood.seal.ui.component.BackButton
import com.junkfood.seal.ui.component.ConfirmButton
import com.junkfood.seal.ui.component.PreferenceItem
import com.junkfood.seal.util.ToastUtil

const val weblate = "https://hosted.weblate.org/engage/seal/"
const val YtdlpRepository = "https://github.com/yt-dlp/yt-dlp"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutPage(
    onNavigateBack: () -> Unit,
    onNavigateToCreditsPage: () -> Unit,
    onNavigateToUpdatePage: () -> Unit,
    onNavigateToDonatePage: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.about)) },
                navigationIcon = { BackButton { onNavigateBack() } },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(painterResource(R.drawable.nerava_mark), null, Modifier.size(104.dp))
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge)
                    Text(stringResource(R.string.orca_tagline), style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Text(packageInfo.versionName.orEmpty(), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            item {
                PreferenceItem(title = stringResource(R.string.version), description = packageInfo.versionName,
                    icon = Icons.Outlined.Info) {
                    clipboardManager.setText(AnnotatedString(App.getVersionReport()))
                    ToastUtil.makeToast(R.string.info_copied)
                }
            }
            item {
                PreferenceItem(title = stringResource(R.string.auto_update),
                    description = stringResource(R.string.nerava_local_updates),
                    icon = Icons.Outlined.UpdateDisabled, enabled = false)
            }
            item {
                PreferenceItem(title = stringResource(R.string.credits), description = stringResource(R.string.nerava_about),
                    icon = Icons.Outlined.AutoAwesome) { onNavigateToCreditsPage() }
            }
            item {
                PreferenceItem(title = stringResource(R.string.nerava_upstream), description = stringResource(R.string.readme_desc),
                    icon = Icons.Outlined.Description) { uriHandler.openUri("https://github.com/JunkFood02/Seal") }
            }
            item {
                PreferenceItem(title = "NewPipeExtractor", description = "GPL-3.0-or-later · Search metadata", icon = Icons.Outlined.Description) { uriHandler.openUri("https://github.com/TeamNewPipe/NewPipeExtractor") }
            }
            item {
                PreferenceItem(title = stringResource(R.string.orca_package), description = context.packageName) {
                    clipboardManager.setText(AnnotatedString(context.packageName))
                    ToastUtil.makeToast(R.string.info_copied)
                }
            }
        }
    }
}

@Composable
@Preview
fun AutoUpdateUnavailableDialog(onDismissRequest: () -> Unit = {}) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { ConfirmButton(stringResource(R.string.got_it)) { onDismissRequest() } },
        icon = { Icon(Icons.Outlined.UpdateDisabled, null) },
        title = { Text(stringResource(R.string.feature_unavailable), textAlign = TextAlign.Center) },
        text = { Text(stringResource(R.string.nerava_local_updates)) },
    )
}
