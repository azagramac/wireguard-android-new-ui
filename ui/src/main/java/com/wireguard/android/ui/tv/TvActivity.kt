/*
 * Copyright © 2017-2025 WireGuard LLC. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */
package com.wireguard.android.ui.tv

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wireguard.android.core.components.ComposeHostActivity
import com.wireguard.android.core.theme.WireGuardTheme
import com.wireguard.android.ui.WireGuardViewModel

/** Nuevo punto de entrada LEANBACK_LAUNCHER. TvMainActivity heredada queda como "Gestionar túneles". */
class TvActivity : ComposeHostActivity() {
    private val vm: WireGuardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            WireGuardTheme(prefs) { TvApp(vm) }
        }
    }
}
