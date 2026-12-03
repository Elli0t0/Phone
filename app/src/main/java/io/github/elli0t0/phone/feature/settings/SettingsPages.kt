package io.github.elli0t0.phone.feature.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.design.Spacing
import io.github.elli0t0.phone.core.design.bottomBarListBottomPadding
import io.github.elli0t0.phone.data.settings.model.AccentChoice
import io.github.elli0t0.phone.data.settings.model.AccentPreset
import io.github.elli0t0.phone.data.settings.model.AnswerStyle
import io.github.elli0t0.phone.data.settings.model.AppSettings
import io.github.elli0t0.phone.data.settings.model.BottomBarChoice
import io.github.elli0t0.phone.data.settings.model.QuickCallStyle
import io.github.elli0t0.phone.data.settings.model.accentChoice
import io.github.elli0t0.phone.data.settings.model.bottomBarChoice
import io.github.elli0t0.phone.navigation.InnerTopBar

/**
 * One full-screen page per Settings section (0.16.9): the main page
 * shows a navigation row per section, and each page renders that
 * section's card. Same pattern as the other settings pages
 * (Scaffold + InnerTopBar + LazyColumn); the rows open their
 * dialogs via [dialogs], which SettingsScreen renders.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSectionPage(
    title: String,
    backTestTag: String,
    pageTestTag: String,
    spacing: Spacing,
    onNavigateBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().testTag(pageTestTag)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            InnerTopBar(
                onBack = onNavigateBack,
                title = title,
                backTestTag = backTestTag
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = spacing.screenHorizontalPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
                contentPadding = PaddingValues(bottom = bottomBarListBottomPadding())
            ) {
                item { content() }
            }
        }
    }
}

@Composable
fun AppearancePage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_appearance),
        backTestTag = "btn_appearance_back",
        pageTestTag = "appearance_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        AppearanceCard(settings, viewModel, dialogs, spacing)
    }
}

/**
 * Glass mode only: every appearance setting in one page with
 * sections (0.3.10). Each section is its own card; the rows are
 * the same rows the old pages showed, with the same viewModel
 * calls and dialog flags — moved, not duplicated. The Liquid
 * glass section reuses GlassCard as-is. The page only renders
 * when !minimalMode (SettingsScreen guards it).
 */
@Composable
fun GlassCustomizePage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_customize_look),
        backTestTag = "btn_glass_customize_back",
        pageTestTag = "glass_customize_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
            SettingsSectionHeader(title = stringResource(id = R.string.customize_theme_color))
            CustomizeThemeColorCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_background))
            CustomizeBackgroundCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.settings_cat_liquid_glass))
            GlassCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_bottom_bar))
            CustomizeBottomBarCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_keypad_look))
            CustomizeKeypadLookCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_lists_cards))
            CustomizeListsCardsCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_call_screen))
            CustomizeCallScreenLookCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.customize_motion))
            CustomizeMotionCard(settings, viewModel, dialogs, spacing)
        }
    }
}

@Composable
private fun CustomizeThemeColorCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_app_style),
                subtitle = settings.appStyle.label,
                onClick = { dialogs.showAppStylePage = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_accent_color),
                searchId = "accent",
                subtitle = when (settings.accentChoice) {
                    AccentChoice.DYNAMIC -> stringResource(id = R.string.settings_dynamic_color)
                    AccentChoice.PRESETS -> AccentPreset.entries.find { it.colorValue == settings.accentColor }?.label
                        ?: stringResource(id = R.string.settings_custom_color)
                    AccentChoice.CUSTOM -> stringResource(id = R.string.settings_custom_color)
                },
                onClick = { dialogs.showAccentDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_pure_black),
                searchId = "pure_black",
                subtitle = stringResource(id = R.string.settings_pure_black_desc),
                checked = settings.pureBlackDarkMode,
                onCheckedChange = { viewModel.onPureBlackDarkModeChanged(it) }
            )
        }
    }
}

@Composable
private fun CustomizeBackgroundCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_app_background),
                searchId = "app_background",
                subtitle = settings.appBackground.label,
                onClick = { dialogs.showAppBackgroundPage = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_header_size),
                searchId = "header_size",
                subtitle = settings.headerSize.label,
                onClick = { dialogs.showHeaderSizeDialog = true }
            )
        }
    }
}

@Composable
private fun CustomizeBottomBarCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_bottom_labels),
                searchId = "bottom_labels",
                subtitle = stringResource(id = R.string.settings_bottom_labels_desc),
                checked = settings.showBottomBarLabels,
                onCheckedChange = { viewModel.onShowBottomBarLabelsChanged(it) }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_bottom_bar_style),
                searchId = "bottom_bar_style",
                subtitle = settings.bottomBarChoice.label,
                onClick = { dialogs.showBottomBarStyleDialog = true }
            )
            // Lens glass needs Android 13; below it the lens bar
            // falls back to the glass bar.
            if (settings.bottomBarChoice == BottomBarChoice.LENS) {
                Text(
                    text = stringResource(id = R.string.settings_lens_bar_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.small)
                )
            }

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_bottom_bar_size),
                searchId = "bottom_bar_size",
                subtitle = settings.bottomBarSize.label,
                onClick = { dialogs.showBottomBarSizeDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_bottom_bar_shrink),
                searchId = "bottom_bar_shrink",
                subtitle = stringResource(id = R.string.settings_bottom_bar_shrink_desc),
                checked = settings.shrinkBottomBarOnScroll,
                onCheckedChange = { viewModel.onShrinkBottomBarOnScrollChanged(it) }
            )
        }
    }
}

@Composable
private fun CustomizeKeypadLookCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    var showQuickCallStyleDialog by remember { mutableStateOf(false) }
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_keypad_style),
                searchId = "keypad_style",
                subtitle = settings.keypadStyle.label,
                onClick = { dialogs.showKeypadStylePage = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_key_style),
                searchId = "key_style",
                subtitle = settings.keyStyle.label,
                onClick = { dialogs.showKeyStyleDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_quick_call_style),
                searchId = "quick_call_style",
                subtitle = settings.quickCallStyle.label,
                enabled = settings.quickCallEnabled,
                onClick = { showQuickCallStyleDialog = true }
            )
        }
    }
    if (showQuickCallStyleDialog) {
        SettingsChoiceDialog(
            title = stringResource(id = R.string.settings_quick_call_style),
            options = QuickCallStyle.entries.map { it.label to it },
            selected = settings.quickCallStyle,
            onSelect = {
                viewModel.onQuickCallStyleChanged(it)
                showQuickCallStyleDialog = false
            },
            onDismiss = { showQuickCallStyleDialog = false }
        )
    }
}

@Composable
private fun CustomizeListsCardsCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_list_density),
                searchId = "list_density",
                subtitle = settings.listDensity.label,
                onClick = { dialogs.showDensityDialog = true }
            )
        }
    }
}

@Composable
private fun CustomizeCallScreenLookCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_answer_style),
                // Slider + locked-only reads confusingly as just
                // "Slider": spell out the effective behavior.
                subtitle = if (settings.answerStyle == AnswerStyle.SLIDER &&
                    settings.sliderOnlyWhenLocked
                ) {
                    "${AnswerStyle.SLIDER.label} (locked) / ${AnswerStyle.CLASSIC.label} (unlocked)"
                } else {
                    settings.answerStyle.label
                },
                onClick = { dialogs.showAnswerStylePage = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_call_background),
                subtitle = settings.callBackground.label,
                onClick = { dialogs.showCallBackgroundPage = true }
            )
        }
    }
}

@Composable
private fun CustomizeMotionCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsRow(
                title = stringResource(id = R.string.settings_animations),
                searchId = "animations",
                subtitle = settings.animationOption.label,
                onClick = { dialogs.showAnimDialog = true }
            )
        }
    }
}

@Composable
fun LayoutNavPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_layout_nav),
        backTestTag = "btn_layout_nav_back",
        pageTestTag = "layout_nav_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
            SettingsSectionHeader(title = stringResource(id = R.string.settings_cat_layout))
            LayoutCard(settings, viewModel, dialogs, spacing)
            SettingsSectionHeader(title = stringResource(id = R.string.settings_cat_navigation))
            NavigationCard(settings, viewModel, dialogs, spacing)
        }
    }
}

@Composable
fun KeypadPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_keypad),
        backTestTag = "btn_keypad_back",
        pageTestTag = "keypad_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        KeypadCard(settings, viewModel, dialogs, spacing)
    }
}

@Composable
fun CallsPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    showSupplementaryRow: Boolean,
    spacing: Spacing,
    context: Context,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_calls),
        backTestTag = "btn_calls_back",
        pageTestTag = "calls_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        CallsCard(settings, viewModel, dialogs, spacing, showSupplementaryRow, context)
    }
}

@Composable
fun ContactsPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_contacts),
        backTestTag = "btn_contacts_back",
        pageTestTag = "contacts_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        ContactsCard(settings, viewModel, dialogs, spacing)
    }
}

@Composable
fun PrivacyPage(
    dialogs: SettingsDialogState,
    spacing: Spacing,
    context: Context,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_privacy),
        backTestTag = "btn_privacy_back",
        pageTestTag = "privacy_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        PrivacyCard(dialogs, spacing, context)
    }
}

@Composable
fun AboutPage(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing,
    runUpdateCheck: () -> Unit,
    onNavigateBack: () -> Unit
) {
    SettingsSectionPage(
        title = stringResource(id = R.string.settings_cat_about),
        backTestTag = "btn_about_back",
        pageTestTag = "about_page",
        spacing = spacing,
        onNavigateBack = onNavigateBack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
            AboutCard(settings, viewModel, dialogs, spacing, runUpdateCheck)
            BackupCard(viewModel, spacing)
            ResetCard(dialogs = dialogs, spacing = spacing)
        }
    }
}
