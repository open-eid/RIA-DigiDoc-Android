// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.ui.component.shared

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicReference

@Composable
fun rememberLocalNetworkPermissionRequester(): suspend () -> Boolean {
    val context = LocalContext.current
    val pendingResult = remember { AtomicReference<CompletableDeferred<Boolean>?>(null) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            pendingResult.getAndSet(null)?.complete(isGranted)
        }
    return remember {
        suspend {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                true
            } else {
                pendingResult.get()?.await() ?: run {
                    val result = CompletableDeferred<Boolean>()
                    pendingResult.set(result)
                    launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    result.await()
                }
            }
        }
    }
}
