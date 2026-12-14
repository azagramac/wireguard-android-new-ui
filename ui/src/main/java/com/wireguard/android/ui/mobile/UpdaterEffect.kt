/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.R
import com.wireguard.android.updater.Updater
import com.wireguard.android.util.ErrorMessages
import com.wireguard.android.util.QuantityFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.seconds

/** Equivalente Compose de SnackbarUpdateShower: misma máquina de estados de [Updater.state]. */
@Composable
fun UpdaterEffect(snackbar: SnackbarHostState) {
    val ctx = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        (Updater.state.value as? Updater.Progress.NeedsUserIntervention)?.markAsDone()
    }
    // Downloading emite sin parar: una sola clave para no relanzar el snackbar (parpadeo); el progreso va en UpdateProgressBanner.
    LaunchedEffect(if (state is Updater.Progress.Downloading) "downloading" else state) {
        when (val p = state) {
            is Updater.Progress.Complete -> snackbar.currentSnackbarData?.dismiss()
            is Updater.Progress.Available -> {
                val r = snackbar.showSnackbar(ctx.getString(R.string.updater_avalable), ctx.getString(R.string.updater_action), duration = SnackbarDuration.Indefinite)
                if (r == SnackbarResult.ActionPerformed) p.update()
            }
            is Updater.Progress.NeedsUserIntervention -> launcher.launch(p.intent)
            is Updater.Progress.Installing -> snackbar.showSnackbar(ctx.getString(R.string.updater_installing), duration = SnackbarDuration.Indefinite)
            is Updater.Progress.Rechecking -> snackbar.showSnackbar(ctx.getString(R.string.updater_rechecking), duration = SnackbarDuration.Indefinite)
            is Updater.Progress.Downloading -> snackbar.currentSnackbarData?.dismiss()
            is Updater.Progress.Failure -> {
                launch { snackbar.showSnackbar(ctx.getString(R.string.updater_failure, ErrorMessages[p.error]), duration = SnackbarDuration.Indefinite) }
                delay(5.seconds)
                p.retry()
            }
            is Updater.Progress.Corrupt -> Unit // lo gestiona el diálogo de abajo
        }
    }
    (state as? Updater.Progress.Corrupt)?.let { p ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.updater_corrupt_title)) },
            text = { Text(stringResource(R.string.updater_corrupt_message)) },
            confirmButton = {
                TextButton(onClick = {
                    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.downloadUrl))) }
                    catch (e: Throwable) { Toast.makeText(ctx, ErrorMessages[e], Toast.LENGTH_SHORT).show() }
                    // Igual que upstream: tras abrir la web se cierra la app corrupta.
                    ctx.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK))
                    exitProcess(0)
                }) { Text(stringResource(R.string.updater_corrupt_navigate)) }
            },
        )
    }
}

/** Barra de progreso fija mientras se descarga la actualización. */
@Composable
fun UpdateProgressBanner(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val ctx = LocalContext.current
    val state by Updater.state.collectAsStateWithLifecycle()
    val p = state as? Updater.Progress.Downloading ?: return
    androidx.compose.material3.Surface(
        modifier = modifier, shape = androidx.compose.material3.MaterialTheme.shapes.large,
        color = androidx.compose.material3.MaterialTheme.colorScheme.inverseSurface,
    ) {
        androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.padding(16.dp)) {
            Text(
                if (p.bytesTotal != 0UL) ctx.getString(R.string.updater_download_progress,
                    QuantityFormatter.formatBytes(p.bytesDownloaded.toLong()), QuantityFormatter.formatBytes(p.bytesTotal.toLong()),
                    p.bytesDownloaded.toFloat() * 100.0 / p.bytesTotal.toFloat())
                else ctx.getString(R.string.updater_download_progress_nototal, QuantityFormatter.formatBytes(p.bytesDownloaded.toLong())),
                color = androidx.compose.material3.MaterialTheme.colorScheme.inverseOnSurface,
            )
            if (p.bytesTotal != 0UL)
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (p.bytesDownloaded.toFloat() / p.bytesTotal.toFloat()).coerceIn(0f, 1f) },
                    modifier = androidx.compose.ui.Modifier.padding(top = 10.dp).fillMaxWidth(),
                )
        }
    }
}
