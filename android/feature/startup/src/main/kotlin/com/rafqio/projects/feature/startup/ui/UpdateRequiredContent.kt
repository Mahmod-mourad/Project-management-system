package com.rafqio.projects.feature.startup.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.rafqio.projects.core.designsystem.FormScreen
import com.rafqio.projects.core.designsystem.ProjectsTheme
import com.rafqio.projects.feature.startup.R

/** No way past: this version can no longer talk to the server. */
@Composable
internal fun UpdateRequiredContent(onUpdate: () -> Unit) =
    FormScreen(title = R.string.startup_update_title) {
        Text(stringResource(R.string.startup_update_message))
        Button(onClick = onUpdate, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.startup_update_button))
        }
    }

/** A phone with no store and no browser has nothing to open; the message still says what to do. */
internal fun UriHandler.openStorePage(appId: String) {
    try {
        openUri("https://play.google.com/store/apps/details?id=$appId")
    } catch (e: IllegalArgumentException) {
        java.util.logging.Logger
            .getLogger("startup")
            .warning("no app can open the store page: ${e.javaClass.simpleName}")
    }
}

@PreviewLightDark
@Composable
private fun UpdateRequiredPreview() = ProjectsTheme { UpdateRequiredContent(onUpdate = {}) }
