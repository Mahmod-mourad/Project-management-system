package com.rafqio.projects.feature.notifications.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.rafqio.projects.core.designsystem.Spacing
import com.rafqio.projects.feature.notifications.R
import com.rafqio.projects.feature.notifications.domain.Notification
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Unread is said in words and shown in bold, never by colour alone. */
@Composable
internal fun NotificationCard(
    notification: Notification,
    onClick: () -> Unit,
) = Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        if (!notification.read) {
            Text(
                text = stringResource(R.string.notifications_unread),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(
            text = notification.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (notification.read) FontWeight.Normal else FontWeight.Bold,
        )
        Text(notification.message)
        notification.sentAt?.let {
            val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())
            Text(date.format(it), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
