package io.github.elli0t0.phone.feature.contacts.ui

import android.content.Intent
import android.net.Uri
import android.telephony.PhoneNumberUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.elli0t0.phone.core.design.GlassDropdownMenu
import io.github.elli0t0.phone.core.design.GlassMenuItem
import io.github.elli0t0.phone.core.design.ConfirmCallSheet
import io.github.elli0t0.phone.core.design.PendingCall
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.design.LiquidGlassChip
import io.github.elli0t0.phone.core.design.LiquidGlassPill
import io.github.elli0t0.phone.core.design.LiquidGlassPillShape
import io.github.elli0t0.phone.core.design.LocalAppSettings
import io.github.elli0t0.phone.core.design.LocalMinimal
import io.github.elli0t0.phone.core.design.LocalSpacing
import io.github.elli0t0.phone.core.design.PhoneDimens
import io.github.elli0t0.phone.core.design.dialogEnter
import io.github.elli0t0.phone.core.design.firstLoadReveal
import io.github.elli0t0.phone.core.design.liquidGlass
import io.github.elli0t0.phone.core.permissions.ContactsPermissionState
import io.github.elli0t0.phone.core.permissions.ContactsPermissionStatus
import io.github.elli0t0.phone.data.contacts.model.ContactSummary
import io.github.elli0t0.phone.data.contacts.model.DuplicateGroup
import io.github.elli0t0.phone.feature.contacts.ContactsUiState

import io.github.elli0t0.phone.core.design.scrollEdgeFade
import io.github.elli0t0.phone.navigation.StatusBarGradientScrim
import io.github.elli0t0.phone.navigation.FloatingActionsPill
import io.github.elli0t0.phone.navigation.PageHeaderItem
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import io.github.elli0t0.phone.PhoneApplication
import io.github.elli0t0.phone.core.common.PhoneNumberFormatter
import io.github.elli0t0.phone.core.telecom.CallManager
import io.github.elli0t0.phone.core.telecom.SimCallHelper
import io.github.elli0t0.phone.core.telecom.SimCallResolution
import io.github.elli0t0.phone.core.telecom.TelecomHelper
import io.github.elli0t0.phone.feature.call.ui.DualSimPickerDialog
import kotlinx.coroutines.launch

@Composable
fun ContactListScreen(
    uiState: ContactsUiState,
    searchQueryNow: String = "",
    permissionState: ContactsPermissionState,
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onContactClick: (ContactSummary) -> Unit,
    onAddContactClick: () -> Unit,
    onFindDuplicates: () -> Unit,
    onShowFavoritesHint: () -> Unit = {},
    onShowDuplicates: () -> Unit = {},
    onDismissDuplicatesCard: () -> Unit = {},
    onDismissFavoritesHint: () -> Unit = {},
    onGroupsClick: () -> Unit = {},
    onBackFromDuplicates: () -> Unit,
    onMergeRequest: (DuplicateGroup) -> Unit,
    onDismissMerge: () -> Unit,
    onConfirmMerge: (Long) -> Unit,
    onConfirmMergeAll: () -> Unit = {},
    onToggleSelection: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current

    Scaffold(
        modifier = modifier.fillMaxSize().testTag("contact_list_screen"),
        // Transparent so the ambient backdrop shows through the
        // gaps; only the list cards stay opaque.
        containerColor = Color.Transparent
    ) { innerPadding ->
        if (uiState.showDuplicates && permissionState.status is ContactsPermissionStatus.Granted) {
            DuplicatesScreen(
                uiState = uiState,
                onBack = onBackFromDuplicates,
                onMergeRequest = onMergeRequest,
                onDismissMerge = onDismissMerge,
                onConfirmMerge = onConfirmMerge,
                onMergeAll = onConfirmMergeAll,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                // No Scaffold top inset here: the sticky bar covers
                // the status area itself and the header self-insets
                // (PageHeaderItem), so the list starts at the top.
                .padding(
                    PaddingValues(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        top = 0.dp,
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        bottom = innerPadding.calculateBottomPadding()
                    )
                )
        ) {
            when (val status = permissionState.status) {
                is ContactsPermissionStatus.Granted -> {
                    ContactsContent(
                        uiState = uiState,
                        searchQueryNow = searchQueryNow,
                        onSearchQueryChanged = onSearchQueryChanged,
                        onClearSearch = onClearSearch,
                        onNavigateToSettings = onNavigateToSettings,
                        onContactClick = onContactClick,
                        onAddContactClick = onAddContactClick,
                        onFindDuplicates = onFindDuplicates,
                        onShowFavoritesHint = onShowFavoritesHint,
                        onShowDuplicates = onShowDuplicates,
                        onDismissDuplicatesCard = onDismissDuplicatesCard,
                        onDismissFavoritesHint = onDismissFavoritesHint,
                        onGroupsClick = onGroupsClick,
                        onToggleSelection = onToggleSelection
                    )
                }
                is ContactsPermissionStatus.NotAsked,
                is ContactsPermissionStatus.Denied -> {
                    PermissionCard(
                        title = stringResource(id = R.string.permission_contacts_title),
                        message = stringResource(id = R.string.permission_contacts_message),
                        buttonText = stringResource(id = R.string.permission_grant_button),
                        onButtonClick = permissionState.requestPermissions,
                        modifier = Modifier.padding(spacing.screenHorizontalPadding)
                    )
                }
                is ContactsPermissionStatus.PermanentlyDenied -> {
                    PermissionCard(
                        title = stringResource(id = R.string.permission_contacts_title),
                        message = stringResource(id = R.string.permission_settings_message),
                        buttonText = stringResource(id = R.string.permission_settings_button),
                        onButtonClick = permissionState.openSettings,
                        modifier = Modifier.padding(spacing.screenHorizontalPadding)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactsContent(
    uiState: ContactsUiState,
    searchQueryNow: String = "",
    onSearchQueryChanged: (String) -> Unit,
    onClearSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onContactClick: (ContactSummary) -> Unit,
    onAddContactClick: () -> Unit,
    onFindDuplicates: () -> Unit,
    onShowFavoritesHint: () -> Unit,
    onShowDuplicates: () -> Unit,
    onDismissDuplicatesCard: () -> Unit,
    onDismissFavoritesHint: () -> Unit,
    onGroupsClick: () -> Unit,
    onToggleSelection: (Long) -> Unit = {}
) {
    val spacing = LocalSpacing.current
    // Hoisted: the hint condition sits at LazyListScope level (not a
    // @Composable scope), so this settings read must happen here in
    // the function body, not in the condition. The duplicates banner
    // needs no local read anymore: uiState.showDuplicatesCard already
    // encodes the dismissed-set hash comparison.
    val favoritesHintDismissed = LocalAppSettings.current.favoritesHintDismissed
    var searchVisible by remember { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    var menuExpanded by remember { mutableStateOf(false) }
    // First-load reveal: flips true when the first contacts arrive.
    var listRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.allContacts.isNotEmpty()) {
        if (uiState.allContacts.isNotEmpty()) listRevealed = true
    }
    // Swipe-to-call machinery, mirroring Recents: emergency numbers
    // and single-SIM go direct, otherwise the saved per-contact SIM
    // (by lookup key, falling back to the number) or the default SIM
    // decides, else the SIM picker shows.
    val context = LocalContext.current
    val app = context.applicationContext as PhoneApplication
    val coroutineScope = rememberCoroutineScope()
    val defaultSim = LocalAppSettings.current.defaultSim
    val confirmBeforeCall = LocalAppSettings.current.confirmBeforeCall
    val simAccounts = remember(context) { TelecomHelper.getCallCapablePhoneAccounts(context) }
    var simPickerNumber by remember { mutableStateOf<String?>(null) }
    var pendingConfirmCall by remember { mutableStateOf<PendingCall?>(null) }

    fun placeCallWithSim(
        number: String,
        lookupKey: String?,
        displayName: String? = null,
        confirmed: Boolean = false
    ) {
        if (PhoneNumberUtils.isEmergencyNumber(PhoneNumberFormatter.normalizeDigits(number))) {
            CallManager.placeCall(context, number)
            return
        }
        // Confirm-first (0.18.6): the sheet re-enters here confirmed,
        // so the SIM flow below runs exactly once per tap.
        if (confirmBeforeCall && !confirmed) {
            pendingConfirmCall = PendingCall(
                number = number,
                lookupKey = lookupKey,
                label = displayName?.ifBlank { null } ?: number
            )
            return
        }
        if (simAccounts.size <= 1) {
            CallManager.placeCall(context, number)
            return
        }
        coroutineScope.launch {
            when (val res = SimCallHelper.resolveSim(
                context, number, lookupKey, simAccounts,
                app.container.contactSimRepository, defaultSim
            )) {
                is SimCallResolution.UseSim -> CallManager.placeCall(context, number, res.sim.handle)
                is SimCallResolution.ShowDialog -> simPickerNumber = number
            }
        }
    }

    if (simPickerNumber != null && simAccounts.size > 1) {
        DualSimPickerDialog(
            simAccounts = simAccounts,
            targetNumber = simPickerNumber.orEmpty(),
            onSimSelected = { sim ->
                val num = simPickerNumber.orEmpty()
                simPickerNumber = null
                CallManager.placeCall(context, num, sim.handle)
            },
            onDismiss = { simPickerNumber = null }
        )
    }

    pendingConfirmCall?.let { pending ->
        ConfirmCallSheet(
            pending = pending,
            onConfirm = {
                pendingConfirmCall = null
                placeCallWithSim(pending.number, pending.lookupKey, confirmed = true)
            },
            onDismiss = { pendingConfirmCall = null }
        )
    }
    val listState = rememberLazyListState()
    val contactCount = uiState.allContacts.size
    val countText = if (contactCount == 1) {
        stringResource(id = R.string.contacts_count_single, contactCount)
    } else {
        stringResource(id = R.string.contacts_count_multiple, contactCount)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top-bar pills: Groups on the left, actions on the right.
        // Shared by the top-bar list item and the floating pill
        // (same lambda, one menu).
        // Split for the sticky top bar: the Groups pill goes left of
        // the collapsed title, the add/search/menu actions right.
        // topBarPills keeps composing both, so the header is unchanged.
        val groupsPill: @Composable RowScope.() -> Unit = {
            ContactsPillButton(
                onClick = onGroupsClick,
                testTag = "button_groups_pill"
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_group),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(PhoneDimens.contactsGroupIconSize)
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text(
                    text = stringResource(id = R.string.groups_title),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        // Shared overflow menu (Settings, Find duplicates): used by
        // both the header's pill actions and the compact bar's plain
        // icon buttons, so the items exist exactly once.
        val contactsMenu: @Composable () -> Unit = {
            GlassDropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.dialogEnter()
            ) {
                GlassMenuItem(
                    text = stringResource(id = R.string.settings_title),
                    onClick = { menuExpanded = false; onNavigateToSettings() },
                    modifier = Modifier.testTag("button_settings")
                )
                GlassMenuItem(
                    text = stringResource(id = R.string.duplicates_find),
                    onClick = { menuExpanded = false; onFindDuplicates() },
                    modifier = Modifier.testTag("button_find_duplicates"),
                    enabled = !uiState.isFindingDuplicates
                )
                // Dismissed once, the banner's action moves here:
                // shown while duplicates exist and the banner is
                // gone (dismissed set, or the list screen is filtered).
                if (uiState.duplicateGroups.isNotEmpty() &&
                    !uiState.showDuplicatesCard
                ) {
                    GlassMenuItem(
                        text = stringResource(id = R.string.duplicates_merge_menu),
                        onClick = { menuExpanded = false; onShowDuplicates() },
                        modifier = Modifier.testTag("button_merge_duplicates")
                    )
                }
            }
        }
        val contactsActions: @Composable RowScope.() -> Unit = {
            ContactsPillContainer {
                IconButton(
                    onClick = onAddContactClick,
                    modifier = Modifier.testTag("button_add_contact")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_add),
                        contentDescription = stringResource(id = R.string.cd_add_contact),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = {
                        if (searchVisible) onClearSearch()
                        searchVisible = !searchVisible
                    },
                    modifier = Modifier.testTag("button_search_contacts")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = stringResource(id = R.string.cd_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("button_contacts_menu")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_more_vert),
                            contentDescription = stringResource(id = R.string.cd_more_options),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    contactsMenu()
                }
            }
        }
        // Floating-pill buttons: plain icon buttons, no pills. Same
        // handlers, tags and icons as the header's pill versions.
        val groupsIconButton: @Composable RowScope.() -> Unit = {
            IconButton(
                onClick = onGroupsClick,
                modifier = Modifier.testTag("button_groups_pill")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_group),
                    contentDescription = stringResource(id = R.string.groups_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val compactContactsActions: @Composable RowScope.() -> Unit = {
            IconButton(
                onClick = onAddContactClick,
                modifier = Modifier.testTag("button_add_contact")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_add),
                    contentDescription = stringResource(id = R.string.cd_add_contact),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = {
                    if (searchVisible) onClearSearch()
                    searchVisible = !searchVisible
                },
                modifier = Modifier.testTag("button_search_contacts")
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_search),
                    contentDescription = stringResource(id = R.string.cd_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("button_contacts_menu")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_more_vert),
                        contentDescription = stringResource(id = R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                contactsMenu()
            }
        }
        val topBarPills: @Composable RowScope.() -> Unit = {
            groupsPill()
            Spacer(modifier = Modifier.width(PhoneDimens.contactsTopBarPillGap))
            contactsActions()
        }

        if (searchVisible) {
            ContactSearchBar(
                query = searchQueryNow,
                onQueryChange = onSearchQueryChanged,
                onClear = { onClearSearch(); searchVisible = false },
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = spacing.screenHorizontalPadding, vertical = spacing.small)
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
        // No per-screen scrim here: MainActivity already fades the
        // bottom behind the bar, and a second gradient double-dimmed it.
        if (uiState.allContacts.isEmpty() && !uiState.isLoading) {
            EmptyContactsState(onAddContactClick = onAddContactClick)
        } else if (uiState.filteredContacts.isEmpty() && uiState.searchQuery.isNotEmpty()) {
            SearchEmptyState(query = uiState.searchQuery)
        } else {
        // Hoisted: LazyListScope is not a @Composable scope, so the
        // minimal flag is read here, in the composable body, and the
        // list items below use the plain Boolean.
        val minimal = LocalMinimal.current
        // Minimal: while the keyboard is open the list clears the
        // IME instead of the floating bar (hidden by MainActivity).
        val imeVisible = WindowInsets.isImeVisible
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .then(if (searchVisible) Modifier.scrollEdgeFade(listState, fadeHeight = 24.dp, bottom = false) else Modifier)
                .then(if (minimal) Modifier.imePadding() else Modifier)
                .padding(horizontal = spacing.screenHorizontalPadding)
                .testTag("contacts_lazy_column"),
            // Clearance above the overlaid bottom bar:
            // bar height + nav-bar inset + 16dp gap.
            contentPadding = PaddingValues(
                bottom = if (imeVisible && minimal) {
                    16.dp
                } else {
                    PhoneDimens.bottomBarReservedHeight +
                        WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding() +
                        if (minimal) 24.dp else 0.dp
                }
            )
        ) {
            // Reveal index: assigned in list order, so the
            // first 8 rows stagger in on first load.
            var revealIndex = 0
            // Minimal (0.18.10): the duplicates card comes FIRST,
            // above the header; otherwise the header comes first.
            val showDuplicatesCard = uiState.showDuplicatesCard &&
                uiState.searchQuery.isEmpty() && !searchVisible
            if (minimal && showDuplicatesCard) {
                item(key = "duplicates_card") {
                    DuplicatesCard(
                        duplicateCount = uiState.duplicateGroups.sumOf { it.contacts.size },
                        onMergeClick = onShowDuplicates,
                        onDismiss = onDismissDuplicatesCard,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                            .statusBarsPadding()
                            .padding(
                                top = spacing.medium,
                                bottom = PhoneDimens.duplicatesCardFavoritesGap
                            )
                    )
                }
            }
            // Large header as the first list item: scrolls away naturally.
            // Split glass top bar lives inside the header bottom
            // (Groups pill left, actions pill right), so the header
            // block caps at its height fraction instead of stacking
            // a second row below it. It reveals with the header.
            // Minimal: the plain icon actions render under the tall
            // centered title instead of the pills.
            // Minimal: the large title hides while searching, so the
            // results start at the top instead of under the header.
            if (!minimal || (!searchVisible && uiState.searchQuery.isEmpty())) {
                item(key = "contacts_header") {
                    PageHeaderItem(
                        title = stringResource(id = R.string.tab_contacts),
                        subtitle = countText,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed),
                        bottomContent = topBarPills,
                        actions = compactContactsActions
                    )
                }
            }
            if (!minimal && showDuplicatesCard) {
                item(key = "duplicates_card") {
                    DuplicatesCard(
                        duplicateCount = uiState.duplicateGroups.sumOf { it.contacts.size },
                        onMergeClick = onShowDuplicates,
                        onDismiss = onDismissDuplicatesCard,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                            // Clear gap above the banner so it never
                            // crowds the header's bottom pills.
                            .padding(
                                top = spacing.medium,
                                bottom = PhoneDimens.duplicatesCardFavoritesGap
                            )
                    )
                }
            }

            if (uiState.favorites.isNotEmpty() && uiState.searchQuery.isEmpty()) {
                item(key = "header_favorites") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                            // Top gap comes from the preceding item
                            // (duplicates card gap, or top bar padding).
                            .padding(bottom = spacing.small)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_star),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(spacing.extraSmall))
                        Text(
                            text = stringResource(id = R.string.section_favorites),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                uiState.favorites.chunked(3).forEachIndexed { rowIndex, rowContacts ->
                    item(key = "favorites_row_$rowIndex") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.small),
                            modifier = Modifier
                                .animateItem()
                                .firstLoadReveal(revealIndex++, listRevealed)
                                .fillMaxWidth()
                                .padding(bottom = spacing.small)
                        ) {
                            rowContacts.forEach { contact ->
                                FavoriteContactCard(
                                    contact = contact,
                                    onClick = { onContactClick(contact) },
                                    modifier = Modifier.weight(1f),
                                    isSelected = contact.id in uiState.selection.ids,
                                    selectionActive = uiState.selection.isActive,
                                    onSelectionToggle = { onToggleSelection(contact.id) }
                                )
                            }
                            repeat(3 - rowContacts.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (uiState.favorites.isEmpty() && uiState.searchQuery.isEmpty() &&
                !favoritesHintDismissed
            ) {
                item(key = "favorites_hint") {
                    FavoritesHintRow(
                        onClick = onShowFavoritesHint,
                        onDismiss = onDismissFavoritesHint,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                    )
                }
            }

            val profileContact = uiState.profileContact
            if (profileContact != null && uiState.searchQuery.isEmpty()) {
                item(key = "header_profile") {
                    Text(
                        text = stringResource(id = R.string.contacts_my_profile),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                            .padding(vertical = spacing.small)
                    )
                }
                item(key = "profile_row") {
                    ProfileRow(
                        contact = profileContact,
                        onClick = { onContactClick(profileContact) },
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                    )
                }
            }

            // Minimal (0.18.10): a Groups card between the profile
            // and the A–Z cards — the header's Groups pill is gone.
            if (minimal && uiState.searchQuery.isEmpty()) {
                item(key = "groups_card") {
                    GroupsCard(
                        onClick = onGroupsClick,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                    )
                }
            }

            uiState.groupedContacts.forEach { (letter, contactsInGroup) ->
                item(key = "header_$letter") {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                            .padding(vertical = spacing.small)
                    )
                }

                item(key = "group_$letter") {
                    ContactGroupCard(
                        contacts = contactsInGroup,
                        onContactClick = onContactClick,
                        onSwipeCall = { contact ->
                            contact.primaryNumberPreview?.let { number ->
                                placeCallWithSim(number, contact.lookupKey, contact.displayName)
                            }
                        },
                        onSwipeMessage = { contact ->
                            contact.primaryNumberPreview?.let { number ->
                                val uri = Uri.parse("smsto:${Uri.encode(number)}")
                                context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                            }
                        },
                        selectionActive = uiState.selection.isActive,
                        isSelected = { it.id in uiState.selection.ids },
                        onSelectionToggle = { onToggleSelection(it.id) },
                        modifier = Modifier
                            .animateItem()
                            .firstLoadReveal(revealIndex++, listRevealed)
                    )
                }
            }
        }
        }
        // Status-bar gradient only (no title, no hairline, no band):
        // keeps the status icons readable over scrolling rows, shown
        // only while the floating pill is visible. The pill below
        // draws above it at the top-right. Hidden while searching:
        // the search bar already covers the status bar, and the solid
        // Minimal scrim would paint an opaque band under it.
        if (!searchVisible) {
            StatusBarGradientScrim(
                listState = listState,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
        // Floating actions pill: Groups + header buttons, overlaid
        // at the top-right once the header has scrolled off. No
        // title, no full-width band — just the buttons. Hidden
        // while the search bar is open so it never overlaps it.
        if (!searchVisible) {
            FloatingActionsPill(
                listState = listState,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(end = 16.dp, top = 8.dp),
                actions = {
                    groupsIconButton()
                    compactContactsActions()
                },
                minimalTitle = stringResource(id = R.string.tab_contacts)
            )
        }
        }
    }
}

/**
 * A pill button (e.g. Groups) that renders glass when the headers
 * glass switch is on, flat surface + soft shadow when off.
 */
@Composable
private fun ContactsPillButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable RowScope.() -> Unit
) {
    val pillContent: @Composable RowScope.() -> Unit = {
        Row(
            modifier = Modifier.padding(
                horizontal = PhoneDimens.contactsTopBarPillHorizontalPadding,
                vertical = PhoneDimens.contactsTopBarPillVerticalPadding
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
    if (LocalAppSettings.current.glassHeaders) {
        LiquidGlassChip(
            selected = false,
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            pillContent()
        }
    } else {
        Row(
            modifier = Modifier
                .shadow(
                    PhoneDimens.bottomBarElevation,
                    LiquidGlassPillShape,
                    spotColor = Color.Black.copy(alpha = PhoneDimens.bottomBarShadowAlpha),
                    ambientColor = Color.Black.copy(alpha = PhoneDimens.bottomBarShadowAlpha)
                )
                .clip(LiquidGlassPillShape)
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pillContent()
        }
    }
}

/**
 * A pill container (e.g. the actions toolbar) that renders glass when
 * the headers glass switch is on, flat surface + soft shadow when off.
 * Shared with Recents, whose header actions use the same pill.
 */
@Composable
internal fun ContactsPillContainer(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    if (LocalAppSettings.current.glassHeaders) {
        LiquidGlassPill(modifier = modifier) {
            content()
        }
    } else {
        Row(
            modifier = modifier
                .shadow(
                    PhoneDimens.bottomBarElevation,
                    LiquidGlassPillShape,
                    spotColor = Color.Black.copy(alpha = PhoneDimens.bottomBarShadowAlpha),
                    ambientColor = Color.Black.copy(alpha = PhoneDimens.bottomBarShadowAlpha)
                )
                .clip(LiquidGlassPillShape)
                .background(MaterialTheme.colorScheme.surface),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}
