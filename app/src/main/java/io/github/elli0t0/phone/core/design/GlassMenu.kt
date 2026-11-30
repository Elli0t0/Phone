package io.github.elli0t0.phone.core.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * The one menu used everywhere: a fully opaque surface (menus are
 * separate windows with no Haze backdrop, so a translucent fill
 * would let list content bleed through), the shared menu corner,
 * a faint white border, and a soft shadow. No liquid-glass
 * modifier: glass over a DropdownMenu's own surface double-draws
 * its shadow shape. Compact sizes live in PhoneDimens so they can
 * be tuned in one place: the menu is the widest label + 36dp,
 * never narrower than [PhoneDimens.menuMinWidth].
 */
@Composable
fun GlassDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.widthIn(min = PhoneDimens.menuMinWidth),
        shape = RoundedCornerShape(PhoneDimens.menuPopupCornerRadius),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 1f),
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        content = content
    )
}

/**
 * The one menu item used inside [GlassDropdownMenu]: a custom
 * clickable Row instead of DropdownMenuItem, because Material
 * forces a 48dp minimum height. The optional [color] keeps the red
 * delete rows red, and [leadingIcon] / [trailingIcon] keep the
 * check marks in the Recents filter and the Recordings sort menu.
 */
@Composable
fun GlassMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Color.Unspecified,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val base = if (color == Color.Unspecified) MaterialTheme.colorScheme.onSurface else color
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = PhoneDimens.menuItemMinHeight)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(
                horizontal = PhoneDimens.menuItemHorizontalPadding,
                vertical = PhoneDimens.menuItemVerticalPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leadingIcon?.invoke()
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (enabled) base else base.copy(alpha = 0.38f),
            modifier = Modifier.weight(1f, fill = false)
        )
        trailingIcon?.invoke()
    }
}
