/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.core.theme

import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.wireguard.android.Application
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Preferencias de la nueva capa de UI. Viven en el mismo DataStore que [com.wireguard.android.util.UserKnobs]. */
@Immutable
data class UiPrefs(
    val dynamicColor: Boolean = true,
    val amoled: Boolean = true,
    val restoreOnBoot: Boolean = false,
    val autoConnectUntrustedWifi: Boolean = false,
    val autoConnectCellular: Boolean = false,
    val trustedSsids: Set<String> = emptySet(),
)

object UiPreferences {
    private val DYNAMIC_COLOR = booleanPreferencesKey("ui_dynamic_color")
    private val AMOLED = booleanPreferencesKey("ui_amoled")
    // Clave existente usada por los ajustes heredados y por TunnelManager.restoreState().
    private val RESTORE_ON_BOOT = booleanPreferencesKey("restore_on_boot")
    private val AUTO_UNTRUSTED_WIFI = booleanPreferencesKey("auto_connect_untrusted_wifi")
    private val AUTO_CELLULAR = booleanPreferencesKey("auto_connect_cellular")
    private val TRUSTED_SSIDS = stringSetPreferencesKey("trusted_ssids")

    private val store get() = Application.getPreferencesDataStore()

    val prefs: Flow<UiPrefs>
        get() = store.data.map {
            UiPrefs(
                dynamicColor = it[DYNAMIC_COLOR] ?: true,
                amoled = it[AMOLED] ?: true,
                restoreOnBoot = it[RESTORE_ON_BOOT] ?: false,
                autoConnectUntrustedWifi = it[AUTO_UNTRUSTED_WIFI] ?: false,
                autoConnectCellular = it[AUTO_CELLULAR] ?: false,
                trustedSsids = it[TRUSTED_SSIDS] ?: emptySet(),
            )
        }.distinctUntilChanged()

    suspend fun setDynamicColor(v: Boolean) = store.edit { it[DYNAMIC_COLOR] = v }
    suspend fun setAmoled(v: Boolean) = store.edit { it[AMOLED] = v }
    suspend fun setRestoreOnBoot(v: Boolean) = store.edit { it[RESTORE_ON_BOOT] = v }
    suspend fun setAutoConnectUntrustedWifi(v: Boolean) = store.edit { it[AUTO_UNTRUSTED_WIFI] = v }
    suspend fun setAutoConnectCellular(v: Boolean) = store.edit { it[AUTO_CELLULAR] = v }
    suspend fun setTrustedSsids(v: Set<String>) = store.edit { it[TRUSTED_SSIDS] = v }
}
