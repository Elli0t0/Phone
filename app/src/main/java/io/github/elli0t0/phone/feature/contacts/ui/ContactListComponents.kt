package io.github.elli0t0.phone.feature.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.design.FavoriteCardGradients
import io.github.elli0t0.phone.core.design.FavoriteHintOrange
import io.github.elli0t0.phone.core.design.GlassListCard
import io.github.elli0t0.phone.core.design.LocalAppSettings
import io.github.elli0t0.phone.core.design.LocalMinimal
import io.github.elli0t0.phone.core.design.SwipeActionRow
import io.github.elli0t0.phone.core.design.SelectionCheckCircle
import io.github.elli0t0.phone.core.design.LiquidGlassCard
import io.github.elli0t0.phone.core.design.LocalSpacing
import io.github.elli0t0.phone.core.design.minimalPalette
import io.github.elli0t0.phone.core.design.PhoneDimens
import io.github.elli0t0.phone.core.design.bouncyClick
import io.github.elli0t0.phone.core.design.insetRowPress
import io.github.elli0t0.phone.core.design.liquidGlass
import io.github.elli0t0.phone.core.design.rememberLightHaptic
import io.github.elli0t0.phone.data.settings.model.CardStyle
import io.github.elli0t0.phone.data.contacts.model.ContactSummary
import io.github.elli0t0.phone.core.common.bidiWrap
import io.github.elli0t0.phone.core.common.bidiWrapName
import io.github.elli0t0.phone.core.common.textAlignFor
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDirection

@Composable
fun ContactSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
    placeholderText: String = stringResource(id = R.string.contacts_search_hint)
) {
    // Cursor-jump fix: the field owns its text locally and synchronously
    // as a TextFieldValue (text + selection). The ViewModel only RECEIVES
    // the text; it never writes it back while typing — the old String
    // binding round-tripped through the VM flow (combine + flowOn) and
    // Compose recreated the text state, resetting the caret after each
    // character ("0919" -> "9190", "123" -> "132").
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(query))
    }
    // Only an external clear writes back into the field: the X button
    // below clears the field directly first; this covers clears that
    // come from elsewhere (search toggle, back navigation, a picked
    // contact, a cleared recording search) while the bar is shown.
    // Guarded one-shot sync: the VM query lags the typed text (combine
    // + flowOn), so a stale empty echo right after the first character
    // must never wipe the field. Only a real external clear — the VM
    // query went empty while the field still shows exactly what the VM
    // had before — resets it.
    var lastSeenQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        if (query.isEmpty() && lastSeenQuery.isNotEmpty() && field.text == lastSeenQuery) {
            field = TextFieldValue("")
        }
        lastSeenQuery = query
    }
    Box(
        modifier = modifier.liquidGlass(
            shape = MaterialTheme.shapes.large,
            floating = false
        )
    ) {
        OutlinedTextField(
            value = field,
            onValueChange = { new ->
                field = new // update immediately, keep selection
                if (new.text != query) onQueryChange(new.text)
            },
            placeholder = { Text(text = placeholderText) },
            leadingIcon = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (field.text.isNotEmpty()) {
                    IconButton(onClick = {
                        field = TextFieldValue("") // selection = 0 for empty text
                        onClear()
                    }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = stringResource(id = R.string.cd_clear_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth().testTag("contacts_search_input")
        )
    }
}

@Composable
fun ContactRow(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val displayName = contact.displayName.ifBlank {
        contact.primaryNumberPreview ?: stringResource(id = R.string.contact_unknown)
    }
    val rowSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    val insetCard = LocalAppSettings.current.effectiveStyle.card == CardStyle.INSET

    GlassListCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = spacing.extraSmall)
            .bouncyClick(rowSource)
            .clickable(
                interactionSource = rowSource,
                indication = if (insetCard) null else ripple()
            ) { lightHaptic(); onClick() }
            .then(if (insetCard) Modifier.insetRowPress(rowSource) else Modifier)
            .testTag("contact_item_${contact.id}"),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.medium,
                    vertical = PhoneDimens.contactsRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                photoUri = contact.photoUri,
                displayName = displayName,
                size = PhoneDimens.contactsRowAvatarSize,
                modifier = Modifier.testTag("avatar_${contact.id}")
            )


            Spacer(modifier = Modifier.width(spacing.medium))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bidiWrapName(displayName),
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = textAlignFor(displayName),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ContactGroupCard(
    contacts: List<ContactSummary>,
    onContactClick: (ContactSummary) -> Unit,
    modifier: Modifier = Modifier,
    // Null (e.g. group members) means no swipe actions on these rows.
    onSwipeCall: ((ContactSummary) -> Unit)? = null,
    onSwipeMessage: ((ContactSummary) -> Unit)? = null,
    // Selection: null toggle means rows are never selectable here.
    selectionActive: Boolean = false,
    isSelected: (ContactSummary) -> Boolean = { false },
    onSelectionToggle: ((ContactSummary) -> Unit)? = null
) {
    val spacing = LocalSpacing.current
    // Minimal (0.18.10): the card is the flat 28dp minimal card
    // (GlassListCard branch) with 76dp inset dividers, never inset.
    val minimal = LocalMinimal.current
    val insetCard = LocalAppSettings.current.effectiveStyle.card == CardStyle.INSET && !minimal
    GlassListCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = spacing.small),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        contacts.forEachIndexed { index, contact ->
            ContactGroupRow(
                contact = contact,
                onClick = { onContactClick(contact) },
                onSwipeCall = onSwipeCall,
                onSwipeMessage = onSwipeMessage,
                isSelected = isSelected(contact),
                selectionActive = selectionActive,
                onSelectionToggle = onSelectionToggle?.let { toggle -> { toggle(contact) } }
            )
            if (index < contacts.lastIndex) {
                if (insetCard) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        // Divider starts at the text: row padding +
                        // avatar + spacer (72dp).
                        modifier = Modifier.padding(
                            start = spacing.medium +
                                PhoneDimens.contactsRowAvatarSize + spacing.medium
                        )
                    )
                } else {
                    HorizontalDivider(
                        // Subtle divider like Recents and History.
                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                            alpha = PhoneDimens.recentsDividerAlpha
                        ),
                        // Divider starts at the text: row padding + avatar + spacer.
                        modifier = Modifier.padding(
                            start = if (minimal) {
                                76.dp
                            } else {
                                spacing.medium +
                                    PhoneDimens.contactsRowAvatarSize + spacing.medium
                            }
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactGroupRow(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSwipeCall: ((ContactSummary) -> Unit)? = null,
    onSwipeMessage: ((ContactSummary) -> Unit)? = null,
    isSelected: Boolean = false,
    selectionActive: Boolean = false,
    onSelectionToggle: (() -> Unit)? = null
) {
    val spacing = LocalSpacing.current
    val displayName = contact.displayName.ifBlank {
        contact.primaryNumberPreview ?: stringResource(id = R.string.contact_unknown)
    }
    val rowSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    val insetCard = LocalAppSettings.current.effectiveStyle.card == CardStyle.INSET
    // The first number is the swipe target; a row without one
    // cannot call or message, so it never swipes.
    val swipeNumber = contact.primaryNumberPreview
    SwipeActionRow(
        enabled = LocalAppSettings.current.swipeActionsEnabled &&
            onSwipeCall != null && onSwipeMessage != null &&
            !swipeNumber.isNullOrBlank(),
        suppressed = selectionActive,
        onSwipeCall = { swipeNumber?.let { onSwipeCall?.invoke(contact) } },
        onSwipeMessage = { swipeNumber?.let { onSwipeMessage?.invoke(contact) } },
        modifier = modifier.fillMaxWidth()
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                } else {
                    Color.Transparent
                }
            )
            .bouncyClick(rowSource)
            .combinedClickable(
                interactionSource = rowSource,
                indication = if (insetCard) null else ripple(),
                // While selecting, tap toggles; long-press enters
                // selection (with a light haptic) or toggles.
                onClick = {
                    if (selectionActive) {
                        onSelectionToggle?.invoke()
                    } else {
                        lightHaptic(); onClick()
                    }
                },
                onLongClick = {
                    if (!selectionActive) lightHaptic()
                    onSelectionToggle?.invoke()
                }
            )
            .then(if (insetCard) Modifier.insetRowPress(rowSource) else Modifier)
            .testTag("contact_item_${contact.id}")
            .padding(
                horizontal = spacing.medium,
                vertical = PhoneDimens.contactsRowVerticalPadding
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelected) {
            SelectionCheckCircle(
                size = PhoneDimens.contactsRowAvatarSize,
                modifier = Modifier.testTag("avatar_${contact.id}")
            )
        } else {
            ContactAvatar(
                photoUri = contact.photoUri,
                displayName = displayName,
                size = PhoneDimens.contactsRowAvatarSize,
                modifier = Modifier.testTag("avatar_${contact.id}")
            )
        }
        Spacer(modifier = Modifier.width(spacing.medium))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bidiWrapName(displayName),
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = textAlignFor(displayName),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    }
}

@Composable
fun FavoritesHintRow(
    onClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val hintSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    val insetCard = LocalAppSettings.current.effectiveStyle.card == CardStyle.INSET
    GlassListCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = spacing.small)
            .bouncyClick(hintSource)
            .clickable(
                interactionSource = hintSource,
                indication = if (insetCard) null else ripple()
            ) { lightHaptic(); onClick() }
            .then(if (insetCard) Modifier.insetRowPress(hintSource) else Modifier)
            .testTag("favorites_hint_row"),
        shape = RoundedCornerShape(PhoneDimens.contactsPillCornerPercent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.medium,
                    vertical = PhoneDimens.contactsRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(PhoneDimens.contactsRowAvatarSize)
                    .clip(CircleShape)
                    .background(FavoriteHintOrange),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_star),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(PhoneDimens.contactsFavoritesHintIconSize)
                )
            }
            Spacer(modifier = Modifier.width(spacing.medium))
            Text(
                text = stringResource(id = R.string.contacts_add_favorites),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("favorites_hint_dismiss")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = stringResource(id = R.string.cd_dismiss),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(PhoneDimens.contactsDuplicatesDismissIconSize)
                )
            }
        }
    }
}

@Composable
fun ProfileRow(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    val displayName = contact.displayName.ifBlank {
        contact.primaryNumberPreview ?: stringResource(id = R.string.contact_unknown)
    }
    val rowSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    GlassListCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = spacing.small)
            .bouncyClick(rowSource)
            .clickable(
                interactionSource = rowSource,
                indication = ripple()
            ) { lightHaptic(); onClick() }
            .testTag("profile_row"),
        shape = RoundedCornerShape(PhoneDimens.contactsPillCornerPercent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.medium,
                    vertical = PhoneDimens.contactsRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The profile row always shows the initial letter, never
            // the device profile's photo tile: that tile was rendering
            // instead of the letter (a lowercase "a"), while every
            // other avatar routes through contactInitial. Passing no
            // photo forces ContactAvatar's initial branch.
            ContactAvatar(
                photoUri = null,
                displayName = displayName,
                size = PhoneDimens.contactsRowAvatarSize,
                modifier = Modifier.testTag("avatar_profile")
            )
            Spacer(modifier = Modifier.width(spacing.medium))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bidiWrapName(displayName),
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Content),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = textAlignFor(displayName),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun DuplicatesCard(
    duplicateCount: Int,
    onMergeClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    // Minimal (0.18.10): centered card — message, a pill Merge
    // button below it, and a small round X at the top-right.
    if (LocalMinimal.current) {
        val palette = minimalPalette()
        Box(
            modifier = modifier
                .fillMaxWidth()
                .testTag("duplicates_card"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.card)
                    .padding(spacing.medium),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                Text(
                    text = stringResource(id = R.string.duplicates_card_message, duplicateCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.navSelected)
                        .clickable { onMergeClick() }
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .testTag("button_duplicates_card_merge"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.duplicates_merge),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.text
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.navSelected)
                    .clickable { onDismiss() }
                    .testTag("button_duplicates_card_dismiss"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_close),
                    contentDescription = stringResource(id = R.string.cd_dismiss),
                    tint = palette.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        return
    }
    // Slim glass row, one line, max ~56dp high: count text, Merge
    // text button, close icon. Dismiss behaviour and tags unchanged.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("duplicates_card"),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            floating = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 56.dp)
                    .padding(
                        start = spacing.medium,
                        end = spacing.small,
                        top = spacing.small,
                        bottom = spacing.small
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.duplicates_card_message, duplicateCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onMergeClick,
                    modifier = Modifier.testTag("button_duplicates_card_merge")
                ) {
                    Text(text = stringResource(id = R.string.duplicates_merge))
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("button_duplicates_card_dismiss")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = stringResource(id = R.string.cd_dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(PhoneDimens.contactsDuplicatesDismissIconSize)
                    )
                }
            }
        }
    }
}

/**
 * Minimal (0.18.10) Groups card: a plain row opening the Groups
 * screen. It replaces the header's Groups pill in the minimal
 * Contacts order (after the profile, before the A–Z cards).
 */
@Composable
fun GroupsCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    GlassListCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = spacing.small)
            .clickable { onClick() }
            .testTag("groups_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = spacing.medium,
                    vertical = PhoneDimens.contactsRowVerticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_group),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(PhoneDimens.contactsRowAvatarSize)
            )
            Spacer(modifier = Modifier.width(spacing.medium))
            Text(
                text = stringResource(id = R.string.groups_title),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun PermissionCard(
    title: String,
    message: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(spacing.cardContentPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(spacing.small))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(spacing.medium))
            Button(
                onClick = onButtonClick,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.testTag("button_permission_action")
            ) {
                Text(text = buttonText)
            }
        }
    }
}

@Composable
fun EmptyContactsState(
    onAddContactClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    Box(
        modifier = modifier.fillMaxSize().padding(spacing.large),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(spacing.cardContentPadding),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(id = R.string.contacts_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(spacing.small))
                Text(
                    text = stringResource(id = R.string.contacts_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                Button(
                    onClick = onAddContactClick,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.testTag("button_empty_add_contact")
                ) {
                    Text(text = stringResource(id = R.string.contacts_empty_action))
                }
            }
        }
    }
}

@Composable
fun SearchEmptyState(
    query: String,
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    // Minimal: a single centered "No results" line instead of the
    // big title + message.
    if (LocalMinimal.current) {
        Box(
            modifier = modifier.fillMaxSize().padding(spacing.large),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(id = R.string.search_no_results),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    Box(
        modifier = modifier.fillMaxSize().padding(spacing.large),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(id = R.string.contacts_search_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(spacing.small))
            Text(
                text = stringResource(id = R.string.contacts_search_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoriteContactCard(
    contact: ContactSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    selectionActive: Boolean = false,
    onSelectionToggle: (() -> Unit)? = null
) {
    val displayName = contact.displayName.ifBlank {
        contact.primaryNumberPreview ?: stringResource(id = R.string.contact_unknown)
    }
    val gradientIndex =
        ((contact.id % FavoriteCardGradients.size) + FavoriteCardGradients.size) % FavoriteCardGradients.size
    val gradient = FavoriteCardGradients[gradientIndex.toInt()]
    val gradientBrush = remember(gradient) {
        Brush.linearGradient(colors = listOf(gradient.first, gradient.second))
    }
    val cardSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(MaterialTheme.shapes.large)
            .background(gradientBrush)
            .bouncyClick(cardSource)
            .combinedClickable(
                interactionSource = cardSource,
                indication = ripple(),
                onClick = {
                    if (selectionActive) {
                        onSelectionToggle?.invoke()
                    } else {
                        lightHaptic(); onClick()
                    }
                },
                onLongClick = {
                    if (!selectionActive) lightHaptic()
                    onSelectionToggle?.invoke()
                }
            )
            .testTag("favorite_card_${contact.id}")
            .padding(PhoneDimens.contactsFavoriteCardPadding),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ContactAvatar(
                photoUri = contact.photoUri,
                displayName = displayName,
                size = PhoneDimens.contactsFavoriteAvatarSize
            )
            Spacer(modifier = Modifier.height(PhoneDimens.contactsFavoriteAvatarNameGap))
            Text(
                text = bidiWrapName(displayName),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, textDirection = TextDirection.Content),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Selected tiles get a check at the top-end corner.
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(PhoneDimens.contactsFavoriteCardPadding)
            ) {
                SelectionCheckCircle(size = 24.dp)
            }
        }
    }
}
