/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.mobile

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.core.components.ComposeHostActivity
import com.wireguard.android.core.theme.WireGuardTheme
import com.wireguard.android.ui.WireGuardViewModel

/** Nuevo punto de entrada móvil (LAUNCHER). La MainActivity heredada queda para detalle/edición. */
class MobileActivity : ComposeHostActivity() {
    private val vm: WireGuardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            WireGuardTheme(prefs) { MobileApp(vm) }
        }
    }
}
