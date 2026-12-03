package io.github.elli0t0.phone.feature.contacts

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import io.github.elli0t0.phone.core.design.GlassDropdownMenu
import io.github.elli0t0.phone.core.design.GlassMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.elli0t0.phone.LocalAppSnackbarHostState
import io.github.elli0t0.phone.data.contacts.model.ContactSummary
import io.github.elli0t0.phone.PhoneApplication
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.design.LocalAppSettings
import io.github.elli0t0.phone.core.design.LocalMinimal
import io.github.elli0t0.phone.core.design.Motion
import io.github.elli0t0.phone.core.design.PhoneBottomSheet
import io.github.elli0t0.phone.core.permissions.rememberContactsPermissionState
import io.github.elli0t0.phone.data.contacts.model.ContactDetail
import io.github.elli0t0.phone.data.settings.model.AppBackground
import io.github.elli0t0.phone.feature.contacts.ui.ContactDetailScreen
import io.github.elli0t0.phone.feature.contacts.ui.ContactEditScreen
import io.github.elli0t0.phone.feature.contacts.ui.ContactHistoryScreen
import io.github.elli0t0.phone.feature.contacts.ui.ContactListScreen
import io.github.elli0t0.phone.feature.contacts.ui.GroupsScreen
import io.github.elli0t0.phone.feature.contacts.ui.ContactPickerScreen
import io.github.elli0t0.phone.navigation.CreateContactRequest
import io.github.elli0t0.phone.navigation.LocalSetSelectionBarState
import io.github.elli0t0.phone.navigation.SelectionBarState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private sealed interface ContactsNavDestination {
    data object List : ContactsNavDestination
    data class Detail(val contactId: Long, val lookupKey: String) : ContactsNavDestination
    data class History(val contactId: Long, val lookupKey: String) : ContactsNavDestination
    data class Create(
        val initialPhone: String = "",
        val initialName: String = "",
        val initialEmail: String = ""
    ) : ContactsNavDestination
    data class Edit(
        val contact: ContactDetail,
        val appendPhone: String = "",
        val returnToList: Boolean = false
    ) : ContactsNavDestination
    data class PickContact(val number: String) : ContactsNavDestination
    data object Groups : ContactsNavDestination
}

/** Navigation depth: drives the inner-screen slide direction. */
private fun destinationDepth(destination: ContactsNavDestination): Int = when (destination) {
    ContactsNavDestination.List -> 0
    ContactsNavDestination.Groups -> 1
    is ContactsNavDestination.Detail -> 2
    is ContactsNavDestination.Create -> 2
    is ContactsNavDestination.PickContact -> 2
    is ContactsNavDestination.History -> 3
    is ContactsNavDestination.Edit -> 3
}

/**
 * Cancels the outer Scaffold's top inset for the contact list
 * (Minimal only): the list header self-insets with
 * statusBarsPadding, so the outer top inset would count twice.
 * The child is measured taller by [topPx] and placed [topPx]
 * higher, so the list bottom does not clip and the layout's own
 * size is unchanged — the AnimatedContent transition to the
 * detail screen does not jump.
 */
private fun Modifier.cancelTopInset(topPx: Int): Modifier = this.layout { measurable, constraints ->
    if (topPx <= 0 || constraints.maxHeight == Constraints.Infinity) {
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    } else {
        val placeable = measurable.measure(
            constraints.copy(maxHeight = constraints.maxHeight + topPx)
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(0, -topPx)
        }
    }
}

@Composable
fun ContactsScreen(
    modifier: Modifier = Modifier,
    onNavigateToSettings: () -> Unit = {},
    onShowBottomBarChanged: (Boolean) -> Unit = {},
    pendingCreateRequest: CreateContactRequest? = null,
    onPendingCreateRequestConsumed: () -> Unit = {},
    pendingAddNumber: String? = null,
    onPendingAddNumberConsumed: () -> Unit = {},
    pendingOpenContactId: Long? = null,
    onPendingOpenContactIdConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as PhoneApplication
    val repository = app.container.contactsRepository

    // Activity-scoped: the list data survives tab switches, so returning
    // to the tab shows the previous list instantly (no skeleton, no empty
    // state, no re-query). Detail/edit/groups VMs stay entry-scoped.
    val listViewModel: ContactsViewModel = viewModel(
        viewModelStoreOwner = context as ComponentActivity,
        factory = ContactsViewModel.provideFactory(
            repository,
            app.container.favoritesRepository,
            app.container.settingsRepository,
            app.applicationScope
        )
    )
    val uiState by listViewModel.uiState.collectAsStateWithLifecycle()
    // Immediate query for the search bar (see ContactsViewModel).
    val searchQueryNow by listViewModel.searchQueryNow.collectAsStateWithLifecycle()
    val permissionState = rememberContactsPermissionState()

    val minimal = LocalMinimal.current

    var currentDestination by remember { mutableStateOf<ContactsNavDestination>(ContactsNavDestination.List) }
    // Classic opens the editor as a destination; Clean as a sheet
    // over the list (or detail) underneath.
    var editSheet by remember { mutableStateOf<ContactsNavDestination?>(null) }
    val useSheets = LocalAppSettings.current.effectiveStyle.sheets
    // App-level snackbar host (MainActivity): one host above the
    // floating bar for every screen, no per-screen host under the bar.
    val snackbarHostState = LocalAppSnackbarHostState.current

    // The merged snackbar (and any other) must not outlive this
    // screen: dismiss it when the user leaves the Contacts tab, so
    // a stuck snackbar never greets them again on return.
    DisposableEffect(Unit) {
        onDispose { snackbarHostState.currentSnackbarData?.dismiss() }
    }
    val coroutineScope = rememberCoroutineScope()

    // A create request (keypad / Recents) opens
    // the editor prefilled with the number (and name/email when the
    // source provided them), then clears the pending value.
    LaunchedEffect(pendingCreateRequest) {
        if (pendingCreateRequest != null) {
            val create = ContactsNavDestination.Create(
                pendingCreateRequest.phone,
                pendingCreateRequest.name,
                pendingCreateRequest.email
            )
            if (useSheets) editSheet = create else currentDestination = create
            onPendingCreateRequestConsumed()
        }
    }

    // "Add to a contact" opens the in-app picker for the number.
    LaunchedEffect(pendingAddNumber) {
        if (pendingAddNumber != null) {
            listViewModel.clearSearchQuery()
            currentDestination = ContactsNavDestination.PickContact(pendingAddNumber)
            onPendingAddNumberConsumed()
        }
    }

    // A contact id from Recents opens that contact's detail, then clears
    // the pending value. The lookup key is empty here: the detail loads
    // by id and picks up the real key from the loaded contact.
    LaunchedEffect(pendingOpenContactId) {
        if (pendingOpenContactId != null) {
            currentDestination = ContactsNavDestination.Detail(pendingOpenContactId, "")
            onPendingOpenContactIdConsumed()
        }
    }

    // The bottom bar shows only on the contact list, not on detail/edit/groups.
    LaunchedEffect(currentDestination) {
        onShowBottomBarChanged(currentDestination is ContactsNavDestination.List)
    }

    // Read here, not inside transitionSpec: the spec lambda is not a
    // @Composable context, so it cannot read a CompositionLocal.
    val animationOption = LocalAppSettings.current.animationOption
    val transitionStyle = LocalAppSettings.current.effectiveStyle.transitions

    // Show user message from listViewModel if any
    val userMessageRes = uiState.userMessageRes
    val messageText = userMessageRes?.let { stringResource(id = it) }
    LaunchedEffect(userMessageRes) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            listViewModel.clearMessage()
        }
    }

    // Bulk-delete report: "Deleted X" or "Deleted X, failed Y".
    // Declared before the effect: the effect closes the dialog.
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // Bulk-delete snapshot (0.19.7): the dialog reads this frozen
    // list, not the live selection — the ViewModel clears the
    // selection on Delete, which used to recompute the open dialog
    // to "Delete 0 contacts?" before the snackbar closed it.
    var deleteSnapshot by remember { mutableStateOf<List<ContactSummary>>(emptyList()) }
    val deleteReport = uiState.deleteReport
    LaunchedEffect(deleteReport) {
        if (deleteReport != null) {
            val message = if (deleteReport.failed > 0) {
                context.getString(
                    R.string.snackbar_contacts_deleted_partial,
                    deleteReport.deleted,
                    deleteReport.failed
                )
            } else {
                context.getString(R.string.snackbar_contacts_deleted, deleteReport.deleted)
            }
            snackbarHostState.showSnackbar(message)
            listViewModel.clearDeleteReport()
            showDeleteConfirm = false
        }
    }

    // Selection bar: published hoisted so MainActivity swaps the
    // bottom bar; Back exits selection mode. Only on the list.
    val selection = uiState.selection
    val setSelectionBar = LocalSetSelectionBarState.current
    val clipboardManager = LocalClipboardManager.current
    val isListDestination = currentDestination is ContactsNavDestination.List
    BackHandler(enabled = selection.isActive && isListDestination) {
        listViewModel.clearSelection()
    }
    LaunchedEffect(selection, uiState.filteredContacts, uiState.favorites, uiState.allContacts, isListDestination) {
        if (selection.isActive && isListDestination) {
            val selectedContacts = uiState.allContacts.filter { it.id in selection.ids }
            val allVisibleIds = if (uiState.searchQuery.isEmpty()) {
                (uiState.filteredContacts.map { it.id } +
                    uiState.favorites.map { it.id }).distinct()
            } else {
                uiState.filteredContacts.map { it.id }
            }
            val allSelected = allVisibleIds.isNotEmpty() &&
                selectedContacts.size == allVisibleIds.size
            setSelectionBar(
                SelectionBarState(
                    title = selection.ids.size.toString(),
                    allSelected = allSelected,
                    onClose = { listViewModel.clearSelection() },
                    onToggleSelectAll = {
                        if (allSelected) {
                            listViewModel.clearSelection()
                        } else {
                            listViewModel.selectAllSelection(allVisibleIds)
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                shareContacts(
                                    context,
                                    selectedContacts.map { it.lookupKey }
                                )
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_share),
                                contentDescription = stringResource(id = R.string.action_share),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                deleteSnapshot = uiState.allContacts.filter { it.id in selection.ids }
                                showDeleteConfirm = true
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_delete),
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Box {
                            var moreExpanded by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { moreExpanded = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_more_vert),
                                    contentDescription = stringResource(id = R.string.action_more),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            GlassDropdownMenu(
                                expanded = moreExpanded,
                                onDismissRequest = { moreExpanded = false }
                            ) {
                                GlassMenuItem(
                                    text = stringResource(id = R.string.action_add_to_favorites),
                                    onClick = {
                                        listViewModel.addSelectedToFavorites()
                                        moreExpanded = false
                                    }
                                )
                                GlassMenuItem(
                                    text = stringResource(id = R.string.action_copy_numbers),
                                    onClick = {
                                        val numbers = selectedContacts
                                            .mapNotNull { it.primaryNumberPreview }
                                            .filter { it.isNotBlank() }
                                            .distinct()
                                        if (numbers.isNotEmpty()) {
                                            clipboardManager.setText(
                                                AnnotatedString(numbers.joinToString("\n"))
                                            )
                                        }
                                        moreExpanded = false
                                    }
                                )
                                if (selectedContacts.size >= 2) {
                                    GlassMenuItem(
                                        text = stringResource(id = R.string.action_merge_selected),
                                        onClick = {
                                            listViewModel.mergeSelectedContacts()
                                            moreExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            )
        } else {
            setSelectionBar(null)
        }
    }
    DisposableEffect(Unit) { onDispose { setSelectionBar(null) } }

    // Bulk-delete confirmation: names (up to 3 + "and N more"),
    // progress while deleting, dismiss blocked until it finishes.
    // Reads the snapshot taken when the dialog opened, never the
    // live selection (see deleteSnapshot above).
    if (showDeleteConfirm && deleteSnapshot.isNotEmpty()) {
        val selectedContacts = deleteSnapshot
        val names = selectedContacts.take(3).map { it.displayName }
        val extraCount = selectedContacts.size - names.size
        AlertDialog(
            onDismissRequest = { if (!uiState.isDeleting) showDeleteConfirm = false },
            title = {
                Text(
                    stringResource(
                        id = R.string.dialog_delete_contacts_title,
                        selectedContacts.size
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Start
                )
            },
            text = {
                Column {
                    Text(
                        stringResource(id = R.string.dialog_delete_contacts_message),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    names.forEach { name ->
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (extraCount > 0) {
                        Text(
                            text = stringResource(
                                id = R.string.dialog_delete_contacts_more,
                                extraCount
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (uiState.isDeleting) {
                        Spacer(modifier = Modifier.height(8.dp))
                        CircularProgressIndicator()
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = {
                        listViewModel.deleteSelectedContacts()
                        // Close at once: the report snackbar stays as
                        // is, and the dialog must not linger long
                        // enough to recompute over the cleared
                        // selection. The deleteReport effect below
                        // still clears the flag as well.
                        showDeleteConfirm = false
                    }
                ) {
                    Text(
                        stringResource(id = R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !uiState.isDeleting,
                    onClick = { showDeleteConfirm = false }
                ) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    // Merged snackbar: Undo only when at least one merge was linked;
    // a partial batch reads "Merged X of Y", a copy-only batch has
    // no Undo action. Dismissing it (or its timeout) keeps the merge.
    val showMergedSnackbar = uiState.mergedSnackbarVisible
    LaunchedEffect(showMergedSnackbar) {
        if (showMergedSnackbar) {
            val message = when {
                uiState.mergedGroupTotal > uiState.mergedGroupCount -> context.getString(
                    R.string.snackbar_contacts_merged_partial,
                    uiState.mergedGroupCount,
                    uiState.mergedGroupTotal
                )
                uiState.mergedGroupCount > 1 -> context.getString(
                    R.string.snackbar_contacts_merged_all,
                    uiState.mergedGroupCount
                )
                else -> context.getString(R.string.snackbar_contacts_merged)
            }
            val result = if (uiState.showMergeUndo) {
                snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = context.getString(R.string.action_undo),
                    withDismissAction = true,
                    duration = SnackbarDuration.Long
                )
            } else {
                snackbarHostState.showSnackbar(
                    message = message,
                    withDismissAction = true,
                    duration = SnackbarDuration.Long
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                listViewModel.undoMerge()
            } else {
                listViewModel.clearMergeUndo()
            }
        }
    }

    // Transparent when the ambient backdrop is live so it shows
    // through the gaps, exactly like Recents (the list screen itself
    // is already transparent; this outer Scaffold was the opaque
    // layer). Otherwise the theme background, as before. List cards
    // stay opaque either way. PLAIN is the only background that
    // draws nothing — including in pure black, where the scene
    // still shows dimmed over the black base (0.18.7).
    val backdropVisible = LocalAppSettings.current.let {
        it.appBackground != AppBackground.PLAIN
    }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = if (backdropVisible) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.background
        }
    ) { paddingValues ->
        // Minimal list only: the header self-insets with
        // statusBarsPadding, so the outer top inset would count
        // twice. It is cancelled inside the List branch (below) —
        // the Box padding itself must not change per destination,
        // or the AnimatedContent transition would jump.
        val topPx = with(LocalDensity.current) {
            paddingValues.calculateTopPadding().roundToPx()
        }
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    val direction = destinationDepth(targetState) - destinationDepth(initialState)
                    Motion.innerContentTransform(animationOption, transitionStyle, direction)
                },
                label = "contacts_destination"
            ) { dest ->
                when (dest) {
                is ContactsNavDestination.List -> {
                    ContactListScreen(
                        modifier = if (minimal) Modifier.cancelTopInset(topPx) else Modifier,
                        uiState = uiState,
                        searchQueryNow = searchQueryNow,
                        permissionState = permissionState,
                        onSearchQueryChanged = listViewModel::onSearchQueryChanged,
                        onClearSearch = listViewModel::clearSearchQuery,
                        onNavigateToSettings = onNavigateToSettings,
                        onContactClick = { contact ->
                            currentDestination = ContactsNavDestination.Detail(contact.id, contact.lookupKey)
                        },
                        onAddContactClick = {
                            if (useSheets) {
                                editSheet = ContactsNavDestination.Create()
                            } else {
                                currentDestination = ContactsNavDestination.Create()
                            }
                        },
                        onFindDuplicates = listViewModel::findDuplicates,
                        onShowFavoritesHint = {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(context.getString(R.string.contacts_favorites_hint))
                            }
                        },
                        onShowDuplicates = listViewModel::showDuplicates,
                        onDismissDuplicatesCard = listViewModel::dismissDuplicatesCard,
                        onDismissFavoritesHint = listViewModel::dismissFavoritesHint,
                        onGroupsClick = { currentDestination = ContactsNavDestination.Groups },
                        onBackFromDuplicates = listViewModel::hideDuplicates,
                        onMergeRequest = listViewModel::requestMerge,
                        onDismissMerge = listViewModel::dismissMergeDialog,
                        onConfirmMerge = { keepId -> listViewModel.confirmMerge(keepId) },
                        onConfirmMergeAll = listViewModel::confirmMergeAll,
                        onToggleSelection = listViewModel::toggleSelection
                    )
                }

                is ContactsNavDestination.Groups -> {
                    val groupsViewModel: GroupsViewModel = viewModel(
                        factory = GroupsViewModel.provideFactory(repository)
                    )
                    GroupsScreen(
                        viewModel = groupsViewModel,
                        onBack = { currentDestination = ContactsNavDestination.List },
                        onMemberClick = { contact ->
                            currentDestination = ContactsNavDestination.Detail(contact.id, contact.lookupKey)
                        }
                    )
                }

                is ContactsNavDestination.Detail -> {
                    val detailViewModel: ContactDetailViewModel = viewModel(
                        key = "detail_${dest.contactId}",
                        factory = ContactDetailViewModel.provideFactory(
                            repository,
                            app.container.favoritesRepository,
                            dest.contactId,
                            dest.lookupKey,
                            app.container.contactSimRepository,
                            app.container.callLogRepository
                        )
                    )
                    val detailUiState by detailViewModel.uiState.collectAsStateWithLifecycle()

                    ContactDetailScreen(
                        uiState = detailUiState,
                        onBackClick = { currentDestination = ContactsNavDestination.List },
                        onEditClick = {
                            detailUiState.contact?.let { contact ->
                                if (useSheets) {
                                    editSheet = ContactsNavDestination.Edit(contact)
                                } else {
                                    currentDestination = ContactsNavDestination.Edit(contact)
                                }
                            }
                        },
                        onFavoriteToggle = { detailViewModel.toggleFavorite() },
                        onDeleteRequest = { detailViewModel.setDeleteDialogVisible(true) },
                        onConfirmDelete = {
                            detailViewModel.deleteContact {
                                currentDestination = ContactsNavDestination.List
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_contact_deleted))
                                }
                            }
                        },
                        onDismissDeleteDialog = { detailViewModel.setDeleteDialogVisible(false) },
                        onPhotoPicked = detailViewModel::onPhotoPickedForPreview,
                        onConfirmSavePhoto = detailViewModel::onConfirmSavePhoto,
                        onDiscardPendingPhoto = detailViewModel::onDiscardPendingPhoto,
                        onRemovePhoto = detailViewModel::onRemovePhoto,
                        onPhotoPreviewRequest = { detailViewModel.setPhotoPreviewVisible(true) },
                        onDismissPhotoPreview = { detailViewModel.setPhotoPreviewVisible(false) },
                        onPhotoOptionsRequest = { detailViewModel.setPhotoOptionsDialogVisible(true) },
                        onDismissPhotoOptions = { detailViewModel.setPhotoOptionsDialogVisible(false) },
                        onRingtoneSelected = detailViewModel::onRingtoneSelected,
                        contactSimRepository = app.container.contactSimRepository,
                        onCallingSimSelected = detailViewModel::setCallingSim,
                        onShowAllHistoryClick = {
                            currentDestination = ContactsNavDestination.History(dest.contactId, dest.lookupKey)
                        }
                    )
                }

                is ContactsNavDestination.History -> {
                    val historyViewModel: ContactHistoryViewModel = viewModel(
                        key = "history_${dest.contactId}",
                        factory = ContactHistoryViewModel.provideFactory(
                            repository,
                            app.container.callLogRepository,
                            dest.contactId,
                            dest.lookupKey
                        )
                    )
                    ContactHistoryScreen(
                        viewModel = historyViewModel,
                        onBack = {
                            currentDestination = ContactsNavDestination.Detail(dest.contactId, dest.lookupKey)
                        }
                    )
                }


                is ContactsNavDestination.PickContact -> {
                    ContactPickerScreen(
                        uiState = uiState,
                        onSearchQueryChanged = listViewModel::onSearchQueryChanged,
                        onClearSearch = listViewModel::clearSearchQuery,
                        onContactClick = { contact ->
                            coroutineScope.launch {
                                val detail = repository.getContactDetail(contact.lookupKey, contact.id).first()
                                listViewModel.clearSearchQuery()
                                if (detail != null) {
                                    val edit = ContactsNavDestination.Edit(
                                        detail,
                                        appendPhone = dest.number,
                                        returnToList = true
                                    )
                                    if (useSheets) editSheet = edit else currentDestination = edit
                                }
                            }
                        },
                        onBack = {
                            listViewModel.clearSearchQuery()
                            currentDestination = ContactsNavDestination.List
                        }
                    )
                }

                // Classic only: the editor as a destination (Clean
                // opens it as a sheet instead, see editSheet below).
                is ContactsNavDestination.Create -> {
                    val createViewModel: ContactEditViewModel = viewModel(
                        // Keyed by the prefilled values: a fresh editor
                        // for each request, never a stale previous input.
                        key = "create_contact_${dest.initialPhone}_${dest.initialName.hashCode()}_${dest.initialEmail.hashCode()}",
                        factory = ContactEditViewModel.provideFactory(
                            repository,
                            null,
                            dest.initialPhone,
                            dest.initialName,
                            dest.initialEmail
                        )
                    )
                    val createUiState by createViewModel.uiState.collectAsStateWithLifecycle()

                    ContactEditScreen(
                        uiState = createUiState,
                        onNameChanged = createViewModel::onNameChanged,
                        onOrganizationChanged = createViewModel::onOrganizationChanged,
                        onPhoneNumberChanged = createViewModel::onPhoneNumberChanged,
                        onPhoneTypeChanged = createViewModel::onPhoneTypeChanged,
                        onPhoneLabelChanged = createViewModel::onPhoneLabelChanged,
                        onNotesChanged = createViewModel::onNotesChanged,
                        onBirthdayChanged = createViewModel::onBirthdayChanged,
                        onAddressChanged = createViewModel::onAddressChanged,
                        onAddPhone = createViewModel::addPhoneRow,
                        onRemovePhone = createViewModel::removePhoneRow,
                        onEmailAddressChanged = createViewModel::onEmailAddressChanged,
                        onEmailTypeChanged = createViewModel::onEmailTypeChanged,
                        onAddEmail = createViewModel::addEmailRow,
                        onRemoveEmail = createViewModel::removeEmailRow,
                        onSaveClick = {
                            createViewModel.saveContact { newId ->
                                currentDestination = ContactsNavDestination.Detail(newId, "")
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_contact_created))
                                }
                            }
                        },
                        onCancelClick = { currentDestination = ContactsNavDestination.List },
                        onPhotoPicked = createViewModel::onPhotoPickedForPreview,
                        onConfirmSaveCroppedPhoto = createViewModel::onConfirmSaveCroppedPhoto,
                        onDiscardPendingCropPhoto = createViewModel::onDiscardPendingCropPhoto,
                        onRemovePhoto = createViewModel::onRemovePhoto,
                        onPhotoPreviewRequest = { createViewModel.setPhotoPreviewVisible(true) },
                        onDismissPhotoPreview = { createViewModel.setPhotoPreviewVisible(false) },
                        onPhotoOptionsRequest = { createViewModel.setPhotoOptionsDialogVisible(true) },
                        onDismissPhotoOptions = { createViewModel.setPhotoOptionsDialogVisible(false) },
                        onRingtoneSelected = createViewModel::onRingtoneSelected
                    )
                }
                is ContactsNavDestination.Edit -> {
                    val editViewModel: ContactEditViewModel = viewModel(
                        key = "edit_${dest.contact.id}_${dest.appendPhone}",
                        factory = ContactEditViewModel.provideFactory(repository, dest.contact, dest.appendPhone)
                    )
                    val editUiState by editViewModel.uiState.collectAsStateWithLifecycle()

                    ContactEditScreen(
                        uiState = editUiState,
                        onNameChanged = editViewModel::onNameChanged,
                        onOrganizationChanged = editViewModel::onOrganizationChanged,
                        onPhoneNumberChanged = editViewModel::onPhoneNumberChanged,
                        onPhoneTypeChanged = editViewModel::onPhoneTypeChanged,
                        onPhoneLabelChanged = editViewModel::onPhoneLabelChanged,
                        onNotesChanged = editViewModel::onNotesChanged,
                        onBirthdayChanged = editViewModel::onBirthdayChanged,
                        onAddressChanged = editViewModel::onAddressChanged,
                        onAddPhone = editViewModel::addPhoneRow,
                        onRemovePhone = editViewModel::removePhoneRow,
                        onEmailAddressChanged = editViewModel::onEmailAddressChanged,
                        onEmailTypeChanged = editViewModel::onEmailTypeChanged,
                        onAddEmail = editViewModel::addEmailRow,
                        onRemoveEmail = editViewModel::removeEmailRow,
                        onSaveClick = {
                            editViewModel.saveContact { savedId ->
                                if (dest.returnToList) {
                                    currentDestination = ContactsNavDestination.List
                                } else {
                                    currentDestination = ContactsNavDestination.Detail(
                                        savedId,
                                        dest.contact.lookupKey
                                    )
                                }
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_contact_updated))
                                }
                            }
                        },
                        onCancelClick = {
                            if (dest.returnToList) {
                                currentDestination = ContactsNavDestination.List
                            } else {
                                currentDestination = ContactsNavDestination.Detail(
                                    dest.contact.id,
                                    dest.contact.lookupKey
                                )
                            }
                        },
                        onPhotoPicked = editViewModel::onPhotoPickedForPreview,
                        onConfirmSaveCroppedPhoto = editViewModel::onConfirmSaveCroppedPhoto,
                        onDiscardPendingCropPhoto = editViewModel::onDiscardPendingCropPhoto,
                        onRemovePhoto = editViewModel::onRemovePhoto,
                        onPhotoPreviewRequest = { editViewModel.setPhotoPreviewVisible(true) },
                        onDismissPhotoPreview = { editViewModel.setPhotoPreviewVisible(false) },
                        onPhotoOptionsRequest = { editViewModel.setPhotoOptionsDialogVisible(true) },
                        onDismissPhotoOptions = { editViewModel.setPhotoOptionsDialogVisible(false) },
                        onRingtoneSelected = editViewModel::onRingtoneSelected
                    )
                }

                }
            }
            // Create/edit open as a bottom sheet over the list (or
            // detail) underneath, instead of replacing it.
            editSheet?.let { sheet ->
                // Drag-dismiss behaves like Cancel: an edit started
                // from the picker returns to the list, otherwise the
                // sheet just closes over the detail underneath.
                val onSheetCancel: () -> Unit = {
                    editSheet = null
                    if (sheet is ContactsNavDestination.Edit && sheet.returnToList) {
                        currentDestination = ContactsNavDestination.List
                    }
                }
                PhoneBottomSheet(onDismissRequest = onSheetCancel) {
                    when (sheet) {
                        is ContactsNavDestination.Create -> {
                            val createViewModel: ContactEditViewModel = viewModel(
                                // Keyed by the prefilled values: a fresh editor
                                // for each request, never a stale previous input.
                                key = "create_contact_${sheet.initialPhone}_${sheet.initialName.hashCode()}_${sheet.initialEmail.hashCode()}",
                                factory = ContactEditViewModel.provideFactory(
                                    repository,
                                    null,
                                    sheet.initialPhone,
                                    sheet.initialName,
                                    sheet.initialEmail
                                )
                            )
                            val createUiState by createViewModel.uiState.collectAsStateWithLifecycle()

                            ContactEditScreen(
                                uiState = createUiState,
                                onNameChanged = createViewModel::onNameChanged,
                                onOrganizationChanged = createViewModel::onOrganizationChanged,
                                onPhoneNumberChanged = createViewModel::onPhoneNumberChanged,
                                onPhoneTypeChanged = createViewModel::onPhoneTypeChanged,
                                onPhoneLabelChanged = createViewModel::onPhoneLabelChanged,
                                onNotesChanged = createViewModel::onNotesChanged,
                                onBirthdayChanged = createViewModel::onBirthdayChanged,
                                onAddressChanged = createViewModel::onAddressChanged,
                                onAddPhone = createViewModel::addPhoneRow,
                                onRemovePhone = createViewModel::removePhoneRow,
                                onEmailAddressChanged = createViewModel::onEmailAddressChanged,
                                onEmailTypeChanged = createViewModel::onEmailTypeChanged,
                                onAddEmail = createViewModel::addEmailRow,
                                onRemoveEmail = createViewModel::removeEmailRow,
                                onSaveClick = {
                                    createViewModel.saveContact { newId ->
                                        editSheet = null
                                        currentDestination = ContactsNavDestination.Detail(newId, "")
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(context.getString(R.string.snackbar_contact_created))
                                        }
                                    }
                                },
                                onCancelClick = onSheetCancel,
                                onPhotoPicked = createViewModel::onPhotoPickedForPreview,
                                onConfirmSaveCroppedPhoto = createViewModel::onConfirmSaveCroppedPhoto,
                                onDiscardPendingCropPhoto = createViewModel::onDiscardPendingCropPhoto,
                                onRemovePhoto = createViewModel::onRemovePhoto,
                                onPhotoPreviewRequest = { createViewModel.setPhotoPreviewVisible(true) },
                                onDismissPhotoPreview = { createViewModel.setPhotoPreviewVisible(false) },
                                onPhotoOptionsRequest = { createViewModel.setPhotoOptionsDialogVisible(true) },
                                onDismissPhotoOptions = { createViewModel.setPhotoOptionsDialogVisible(false) },
                                onRingtoneSelected = createViewModel::onRingtoneSelected
                            )
                        }
                        is ContactsNavDestination.Edit -> {
                            val editViewModel: ContactEditViewModel = viewModel(
                                key = "edit_${sheet.contact.id}_${sheet.appendPhone}",
                                factory = ContactEditViewModel.provideFactory(repository, sheet.contact, sheet.appendPhone)
                            )
                            val editUiState by editViewModel.uiState.collectAsStateWithLifecycle()

                            ContactEditScreen(
                                uiState = editUiState,
                                onNameChanged = editViewModel::onNameChanged,
                                onOrganizationChanged = editViewModel::onOrganizationChanged,
                                onPhoneNumberChanged = editViewModel::onPhoneNumberChanged,
                                onPhoneTypeChanged = editViewModel::onPhoneTypeChanged,
                                onPhoneLabelChanged = editViewModel::onPhoneLabelChanged,
                                onNotesChanged = editViewModel::onNotesChanged,
                                onBirthdayChanged = editViewModel::onBirthdayChanged,
                                onAddressChanged = editViewModel::onAddressChanged,
                                onAddPhone = editViewModel::addPhoneRow,
                                onRemovePhone = editViewModel::removePhoneRow,
                                onEmailAddressChanged = editViewModel::onEmailAddressChanged,
                                onEmailTypeChanged = editViewModel::onEmailTypeChanged,
                                onAddEmail = editViewModel::addEmailRow,
                                onRemoveEmail = editViewModel::removeEmailRow,
                                onSaveClick = {
                                    editViewModel.saveContact { savedId ->
                                        editSheet = null
                                        if (sheet.returnToList) {
                                            currentDestination = ContactsNavDestination.List
                                        } else if (savedId != sheet.contact.id) {
                                            // Aggregation changed the id: the
                                            // detail underneath still shows
                                            // the old one, so reopen it with
                                            // the resolved id.
                                            currentDestination = ContactsNavDestination.Detail(
                                                savedId,
                                                sheet.contact.lookupKey
                                            )
                                        }
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(context.getString(R.string.snackbar_contact_updated))
                                        }
                                    }
                                },
                                onCancelClick = onSheetCancel,
                                onPhotoPicked = editViewModel::onPhotoPickedForPreview,
                                onConfirmSaveCroppedPhoto = editViewModel::onConfirmSaveCroppedPhoto,
                                onDiscardPendingCropPhoto = editViewModel::onDiscardPendingCropPhoto,
                                onRemovePhoto = editViewModel::onRemovePhoto,
                                onPhotoPreviewRequest = { editViewModel.setPhotoPreviewVisible(true) },
                                onDismissPhotoPreview = { editViewModel.setPhotoPreviewVisible(false) },
                                onPhotoOptionsRequest = { editViewModel.setPhotoOptionsDialogVisible(true) },
                                onDismissPhotoOptions = { editViewModel.setPhotoOptionsDialogVisible(false) },
                                onRingtoneSelected = editViewModel::onRingtoneSelected
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
