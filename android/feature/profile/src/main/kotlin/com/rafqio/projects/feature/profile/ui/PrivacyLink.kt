package com.rafqio.projects.feature.profile.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.rafqio.projects.feature.profile.R

/** Nothing for a build made without the address, which a store bundle can't be. */
@Composable
internal fun PrivacyLink(url: String) {
    if (url.isEmpty()) return
    val browser = LocalUriHandler.current
    TextButton(
        onClick = {
            try {
                browser.openUri(url)
            } catch (_: IllegalArgumentException) {
                // No browser on this phone. The store listing carries the same address.
            }
        },
    ) {
        Text(stringResource(R.string.profile_privacy_policy))
    }
}
