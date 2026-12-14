/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.wireguard.android.Application
import com.wireguard.android.R
import com.wireguard.android.activity.MainActivity
import com.wireguard.android.activity.TunnelCreatorActivity
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.android.core.telemetry.TunnelRepository
import com.wireguard.android.util.AdminKnobs
import com.wireguard.android.util.BiometricAuthenticator
import com.wireguard.android.util.QrCodeFromFileScanner
import com.google.zxing.qrcode.QRCodeReader
import com.wireguard.android.util.DownloadsFileSaver
import com.wireguard.android.util.ErrorMessages
import com.wireguard.android.util.TunnelImporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Acciones de UI que necesitan una Activity (permiso VpnService, selectores, QR). Reproduce el flujo de
 * BaseFragment / TunnelListFragment / ZipExporterPreference sin modificarlos.
 */
class TunnelActions internal constructor(
    private val activity: ComponentActivity,
    private val saver: DownloadsFileSaver,
    private val scope: CoroutineScope,
    private val onMessage: (CharSequence) -> Unit,
    private val requestVpn: (Intent, String, Boolean) -> Unit,
    val importFile: () -> Unit,
    val scanQr: () -> Unit,
) {
    fun setTunnelState(name: String, up: Boolean) = scope.launch {
        if (up && Application.getBackend() is GoBackend) {
            try {
                val intent = GoBackend.VpnService.prepare(activity)
                if (intent != null) { requestVpn(intent, name, up); return@launch }
            } catch (e: Throwable) {
                onMessage(activity.getString(R.string.error_prepare, ErrorMessages[e]))
            }
        }
        applyState(name, up)
    }

    internal fun applyState(name: String, up: Boolean) = scope.launch {
        val tunnel = TunnelRepository.find(name) ?: return@launch
        try {
            tunnel.setStateAsync(Tunnel.State.of(up))
        } catch (e: Throwable) {
            val msg = activity.getString(if (up) R.string.error_up else R.string.error_down, ErrorMessages[e])
            Log.e(TAG, msg, e); onMessage(msg)
        }
    }

    fun createManually() = startSafely(Intent(activity, TunnelCreatorActivity::class.java))

    /** Detalle con la pantalla heredada; Atrás vuelve a la UI Compose (EXTRA_STANDALONE). */
    fun openDetails(name: String, editor: Boolean = false) = startSafely(
        Intent(activity, MainActivity::class.java)
            .putExtra("selected_tunnel", name)
            .putExtra(MainActivity.EXTRA_STANDALONE, true)
            .putExtra(MainActivity.EXTRA_OPEN_EDITOR, editor)
    )

    /** Editor directo (nombre, claves, peers, aplicaciones excluidas). */
    fun openEditor(name: String) = openDetails(name, editor = true)

    fun startSafely(intent: Intent) {
        try { activity.startActivity(intent) } catch (e: ActivityNotFoundException) {
            onMessage(activity.getString(R.string.cx_error_no_app))
        }
    }

    /** Borrado (único lugar donde existe en móvil: multiselección con pulsación larga). */
    fun deleteTunnels(names: Collection<String>) = scope.launch {
        var error: Throwable? = null
        for (n in names) {
            try { TunnelRepository.find(n)?.deleteAsync() } catch (e: Throwable) { error = e }
        }
        val count = names.size
        onMessage(
            if (error == null) activity.resources.getQuantityString(R.plurals.delete_success, count, count)
            else activity.resources.getQuantityString(R.plurals.delete_error, count, count, ErrorMessages[error])
        )
    }

    /** Igual que ZipExporterPreference: huella/PIN antes de volcar claves privadas a Descargas. */
    fun exportZip() {
        if (AdminKnobs.disableConfigExport) return
        BiometricAuthenticator.authenticate(R.string.biometric_prompt_zip_exporter_title, activity as androidx.fragment.app.FragmentActivity) {
            when (it) {
                // Éxito, o sin hardware biométrico/credencial: mismo criterio que upstream.
                is BiometricAuthenticator.Result.Success, is BiometricAuthenticator.Result.HardwareUnavailableOrDisabled -> doExportZip()
                is BiometricAuthenticator.Result.Failure -> onMessage(it.message)
                is BiometricAuthenticator.Result.Cancelled -> {}
            }
        }
    }

    private fun doExportZip() = scope.launch {
        val tunnels = Application.getTunnelManager().getTunnels()
        try {
            val path = withContext(Dispatchers.IO) {
                val configs = tunnels.map { async(SupervisorJob()) { it.getConfigAsync() } }.awaitAll()
                require(configs.isNotEmpty()) { activity.getString(R.string.no_tunnels_error) }
                val out = saver.save("wireguard-export.zip", "application/zip", true) ?: return@withContext null
                try {
                    ZipOutputStream(out.outputStream).use { zip ->
                        configs.forEachIndexed { i, c ->
                            zip.putNextEntry(ZipEntry(tunnels[i].name + ".conf"))
                            zip.write(c.toWgQuickString().toByteArray(StandardCharsets.UTF_8))
                        }
                        zip.closeEntry()
                    }
                } catch (e: Throwable) { out.delete(); throw e }
                out.fileName
            }
            if (path != null) onMessage(activity.getString(R.string.zip_export_success, path))
        } catch (e: Throwable) {
            onMessage(activity.getString(R.string.zip_export_error, ErrorMessages[e]))
        }
    }

    companion object { private const val TAG = "WireGuard/TunnelActions" }
}

@Composable
fun rememberTunnelActions(onMessage: (CharSequence) -> Unit): TunnelActions {
    val activity = LocalContext.current as ComposeHostActivity
    val scope = rememberCoroutineScope()
    val message by rememberUpdatedState(onMessage)
    val holder = remember { arrayOfNulls<TunnelActions>(1) }
    val pending = remember { arrayOfNulls<Pair<String, Boolean>>(1) }

    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Igual que upstream: se reintenta siempre; si el usuario negó el permiso, el backend lo reporta.
        pending[0]?.let { (n, u) -> holder[0]?.applyState(n, u) }
        pending[0] = null
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val cr = activity.contentResolver
            if (QrCodeFromFileScanner.validContentType(cr, uri)) {
                // Captura/foto con un QR: se escanea y se importa el texto (como TunnelListFragment).
                try {
                    val text = QrCodeFromFileScanner(cr, QRCodeReader()).scan(uri).text
                    TunnelImporter.importTunnel(activity.supportFragmentManager, text) { message(it) }
                } catch (e: Throwable) {
                    message(activity.getString(R.string.import_error, ErrorMessages[e]))
                }
            } else TunnelImporter.importTunnel(cr, uri) { message(it) }
        }
    }
    val qrLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val text = result.contents ?: return@rememberLauncherForActivityResult
        scope.launch { TunnelImporter.importTunnel(activity.supportFragmentManager, text) { message(it) } }
    }
    return remember {
        TunnelActions(
            activity, activity.downloadsFileSaver, scope, { message(it) },
            requestVpn = { intent, name, up -> pending[0] = name to up; vpnLauncher.launch(intent) },
            importFile = {
                try { fileLauncher.launch(arrayOf("*/*")) } catch (e: ActivityNotFoundException) { message(activity.getString(R.string.cx_error_no_app)) }
            },
            scanQr = {
                try {
                    qrLauncher.launch(
                        ScanOptions().setOrientationLocked(false).setBeepEnabled(false)
                            .setPrompt(activity.getString(R.string.qr_code_hint))
                    )
                } catch (e: ActivityNotFoundException) { message(activity.getString(R.string.cx_error_no_app)) }
            },
        ).also { holder[0] = it }
    }
}

/**
 * Base de las Activities Compose. DownloadsFileSaver registra un launcher en Android < 10, y eso
 * debe ocurrir antes de STARTED: por eso se crea aquí como propiedad y no dentro de la composición.
 */
abstract class ComposeHostActivity : androidx.appcompat.app.AppCompatActivity() {
    val downloadsFileSaver = DownloadsFileSaver(this)
}
