package com.example.healio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.healio.R
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion

/**
 * Top bar gaya Large Title ala Apple yang mengecil halus saat konten digulir.
 * Menyatu dengan background saat di atas, dan beralih ke surface halus dengan hairline tipis saat di-scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaLargeTopBar(
    title: String,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val collapsed = scrollBehavior.state.collapsedFraction > 0.55f
    Column(modifier = modifier.fillMaxWidth()) {
        LargeTopAppBar(
            title = {
                Text(
                    text = title,
                    style = if (collapsed) ScrenaTheme.textScale.headline else ScrenaTheme.textScale.largeTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            },
            navigationIcon = {
                if (onBack != null) {
                    ScrenaIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                    )
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                scrolledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                actionIconContentColor = MaterialTheme.colorScheme.onBackground,
            ),
            scrollBehavior = scrollBehavior,
        )
        if (collapsed) {
            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
        }
    }
}

/**
 * Top bar ringkas untuk halaman detail / wizard / form.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = ScrenaTheme.textScale.title3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
        },
        navigationIcon = {
            if (onBack != null) {
                ScrenaIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        modifier = modifier,
    )
}

data class ScrenaNavTab(
    val route: String,
    val label: String,
    val iconOutlined: ImageVector,
    val iconActive: ImageVector = iconOutlined,
)

/**
 * Bottom navigation bar minimalis ala Apple:
 * - Latar surface bersih + garis hairline tipis di sisi atas (tanpa elevasi berat)
 * - Ikon outline, indikator aktif pill Cyan lembut, label kecil rapi, target sentuh >= 48dp.
 */
@Composable
fun ScrenaBottomBar(
    tabs: List<ScrenaNavTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.6.dp, color = ScrenaTheme.colors.hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = ScrenaTheme.spacing.xs, vertical = ScrenaTheme.spacing.xs),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = currentRoute == tab.route
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else ScrenaTheme.colors.textTertiary,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "tab_tint_${tab.route}",
                    )
                    val indicatorColor by animateColorAsState(
                        targetValue = if (isSelected) ScrenaTheme.colors.cyanTint else Color.Transparent,
                        animationSpec = ScrenaTheme.motion.fastTween(reducedMotion),
                        label = "tab_bg_${tab.route}",
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = ScrenaTheme.spacing.minTouchTarget)
                            .clip(RoundedCornerShape(ScrenaTheme.radius.sm))
                            .semantics { selected = isSelected }
                            .clickable(
                                role = Role.Tab,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(tab.route)
                                    }
                                },
                            )
                            .padding(vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
                                .background(indicatorColor)
                                .padding(
                                    horizontal = if (tabs.size >= 5) 12.dp else 16.dp,
                                    vertical = 4.dp,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.iconActive else tab.iconOutlined,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(ScrenaTheme.iconSize.md),
                            )
                        }
                        Text(
                            text = tab.label,
                            style = ScrenaTheme.textScale.caption2,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog seragam Screna dengan sudut 24dp, jarak lega, dan dukungan aksi normal / destruktif.
 */
@Composable
fun ScrenaDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    destructiveConfirm: Boolean = false,
    confirmEnabled: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(ScrenaTheme.radius.dialog),
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(text = title, style = ScrenaTheme.textScale.title3)
        },
        text = {
            Text(text = message, style = ScrenaTheme.textScale.callout)
        },
        confirmButton = {
            ScrenaTertiaryButton(
                text = confirmLabel,
                onClick = onConfirm,
                enabled = confirmEnabled,
                contentColor = if (destructiveConfirm) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.primary,
            )
        },
        dismissButton = if (!dismissLabel.isNullOrBlank()) {
            {
                ScrenaTertiaryButton(
                    text = dismissLabel,
                    onClick = onDismiss ?: onDismissRequest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
    )
}

/**
 * Bottom sheet seragam Screna dengan radius atas 26dp, handle ramping, dan padding insets otomatis.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScrenaBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = ScrenaTheme.radius.sheet, topEnd = ScrenaTheme.radius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = ScrenaTheme.spacing.sm, bottom = ScrenaTheme.spacing.xs)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(ScrenaTheme.radius.pill))
                    .background(ScrenaTheme.colors.hairline),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = ScrenaTheme.spacing.lg)
                .padding(bottom = ScrenaTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(ScrenaTheme.spacing.sm),
            content = content,
        )
    }
}

/**
 * SnackbarHost kustom bergaya floating pill lembut dengan kontras tinggi di Light & Dark mode.
 */
@Composable
fun ScrenaSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(ScrenaTheme.radius.card - 2.dp),
            containerColor = MaterialTheme.colorScheme.onSurface,
            contentColor = MaterialTheme.colorScheme.surface,
            actionColor = ScrenaTheme.colors.accentBright,
            modifier = Modifier.padding(horizontal = ScrenaTheme.spacing.md, vertical = ScrenaTheme.spacing.xs),
        )
    }
}
