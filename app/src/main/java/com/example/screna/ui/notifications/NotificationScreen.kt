package com.example.screna.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.screna.R
import com.example.screna.ui.components.ScrenaBadgeTone
import com.example.screna.ui.components.ScrenaCard
import com.example.screna.ui.components.ScrenaEmptyState
import com.example.screna.ui.components.ScrenaLiquidGlassPage
import com.example.screna.ui.components.ScrenaPillBadge
import com.example.screna.ui.components.ScrenaSkyBackdrop
import com.example.screna.ui.components.ScrenaTintedCard
import com.example.screna.ui.components.ScrenaTopBar
import com.example.screna.ui.history.formatIso
import com.example.screna.ui.theme.ScrenaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    vm: NotificationViewModel,
    onBack: () -> Unit,
    onOpenSessionDetail: (Long) -> Unit,
    onOpenScreening: () -> Unit,
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(vm) {
        vm.effects.collect { effect ->
            when (effect) {
                is NotificationEffect.OpenSessionDetail -> onOpenSessionDetail(effect.sessionId)
                NotificationEffect.OpenScreening -> onOpenScreening()
            }
        }
    }

    val listState = rememberLazyListState()
    val isScrolled = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 4

    ScrenaLiquidGlassPage(
        title = stringResource(R.string.notif_title),
        onBack = onBack,
        isScrolled = isScrolled,
    ) { topClearance ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = ScrenaTheme.spacing.screenHorizontal,
                end = ScrenaTheme.spacing.screenHorizontal,
                top = topClearance + 14.dp,
                bottom = 36.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        ) {
            if (state.items.isEmpty()) {
                item(key = "empty") {
                    ScrenaEmptyState(
                        title = stringResource(R.string.notif_empty_title),
                        description = stringResource(R.string.notif_empty_desc),
                        icon = Icons.Outlined.NotificationsNone,
                    )
                }
            } else {
                items(state.items, key = { it.id }) { item ->
                    val typeLabel = stringResource(
                        when (item.type) {
                            "DOCTOR_NOTE" -> R.string.notif_type_doctor
                            "REMINDER" -> R.string.notif_type_reminder
                            else -> R.string.notif_type_info
                        }
                    )
                    val timeText = if (item.isRead) {
                        formatIso(item.createdAtIso)
                    } else {
                        stringResource(R.string.notif_new_prefix, formatIso(item.createdAtIso))
                    }
                    val cardBody: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.xs),
                            ) {
                                if (!item.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(ScrenaTheme.colors.accentBright),
                                    )
                                }
                                ScrenaPillBadge(
                                    text = typeLabel,
                                    tone = if (item.isRead) ScrenaBadgeTone.NEUTRAL else ScrenaBadgeTone.CYAN,
                                )
                            }
                            Text(
                                text = timeText,
                                style = ScrenaTheme.textScale.caption2,
                                color = ScrenaTheme.colors.textTertiary,
                            )
                        }
                        Text(
                            text = item.title,
                            style = ScrenaTheme.textScale.headline,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (item.message.isNotBlank()) {
                            Text(
                                text = item.message,
                                style = ScrenaTheme.textScale.footnote,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (item.isRead) {
                        ScrenaCard(onClick = { vm.onEvent(NotificationEvent.ClickItem(item)) }) { cardBody() }
                    } else {
                        ScrenaTintedCard(onClick = { vm.onEvent(NotificationEvent.ClickItem(item)) }) { cardBody() }
                    }
                }
            }
        }
    }
}
