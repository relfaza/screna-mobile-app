package com.example.screna.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.screna.R
import com.example.screna.ui.theme.ScrenaTheme

/**
 * Input teks bergaya Apple minimalis:
 * - Label tegas di atas atau di dalam field yang lapang
 * - Sudut 14dp, latar surface lembut, border super tipis saat idle & aksen Cyan saat fokus
 * - Pesan bantuan atau error inline langsung di bawah field.
 */
@Composable
fun ScrenaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
    leadingIcon: ImageVector? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val isError = !errorText.isNullOrBlank()
    val containerColor = if (ScrenaTheme.colors.isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = ScrenaTheme.textScale.subheadline,
            color = if (isError) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = ScrenaTheme.spacing.xxs, bottom = ScrenaTheme.spacing.xs),
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder?.let {
                {
                    Text(
                        text = it,
                        style = ScrenaTheme.textScale.callout,
                        color = ScrenaTheme.colors.textTertiary,
                    )
                }
            },
            leadingIcon = leadingIcon?.let { icon ->
                {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isError) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                    )
                }
            },
            trailingIcon = trailingContent,
            isError = isError,
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            maxLines = maxLines,
            textStyle = ScrenaTheme.textScale.callout.copy(color = MaterialTheme.colorScheme.onSurface),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = RoundedCornerShape(ScrenaTheme.radius.input),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                errorContainerColor = containerColor,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = ScrenaTheme.colors.hairline,
                disabledBorderColor = ScrenaTheme.colors.hairline.copy(alpha = 0.5f),
                errorBorderColor = ScrenaTheme.colors.dangerFg,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        val helper = errorText ?: supportingText
        if (!helper.isNullOrBlank()) {
            Spacer(Modifier.height(ScrenaTheme.spacing.xxs))
            Text(
                text = helper,
                style = ScrenaTheme.textScale.caption1,
                color = if (isError) ScrenaTheme.colors.dangerFg else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = ScrenaTheme.spacing.xxs),
            )
        }
    }
}

/**
 * Input kata sandi dengan tombol tampilkan/sembunyikan berbasis ikon outline 48dp.
 */
@Composable
fun ScrenaPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingText: String? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val toggleDesc = stringResource(if (visible) R.string.cd_hide_password else R.string.cd_show_password)

    ScrenaTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        errorText = errorText,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingContent = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = toggleDesc,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                )
            }
        },
        modifier = modifier,
    )
}

/**
 * Bilah pencarian kapsul bersih bergaya Sky Medical Blue (terinspirasi Ref 4):
 * latar putih murni di Light Mode (melayang di atas Sky Mist) dan surface halus di Dark Mode.
 */
@Composable
fun ScrenaSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val containerColor = if (ScrenaTheme.colors.isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = ScrenaTheme.textScale.callout,
                color = ScrenaTheme.colors.textTertiary,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(ScrenaTheme.iconSize.sm),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(ScrenaTheme.iconSize.sm),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        textStyle = ScrenaTheme.textScale.callout.copy(color = MaterialTheme.colorScheme.onSurface),
        shape = RoundedCornerShape(ScrenaTheme.radius.pill),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            unfocusedBorderColor = ScrenaTheme.colors.hairline,
            cursorColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}
