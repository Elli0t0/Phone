package io.github.elli0t0.phone.feature.settings
import android.provider.Settings
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.design.LocalSpacing
import io.github.elli0t0.phone.core.design.PhoneDimens
import io.github.elli0t0.phone.feature.setup.SetupChecklist
import io.github.elli0t0.phone.data.settings.model.AccentPreset
import io.github.elli0t0.phone.data.settings.model.AccentChoice
import io.github.elli0t0.phone.data.settings.model.accentChoice
import kotlin.math.roundToInt
import io.github.elli0t0.phone.data.settings.model.AppSettings
import io.github.elli0t0.phone.data.settings.model.displayName
import androidx.compose.runtime.Composable
import io.github.elli0t0.phone.core.design.Spacing
import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.ExperimentalLayoutApi

/**
 * The Settings section cards (Appearance, Liquid glass). Each card is
 * one page of the restructured Settings: the main page shows a row
 * per section, and SettingsPages renders the card full-screen.
 * The rows open their dialogs via [dialogs]; the dialogs themselves
 * live in the main SettingsScreen function.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppearanceCard(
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
            ModeChooser(
                minimal = settings.minimalMode,
                onChange = { viewModel.onMinimalModeChanged(it) }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_language),
                searchId = "language",
                subtitle = settings.language.displayName(),
                onClick = { dialogs.showLanguageDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            // Glass-only: hidden in Minimal mode, not greyed out.
            if (!settings.minimalMode) {
                SettingsRow(
                    title = stringResource(id = R.string.settings_app_style),
                    subtitle = settings.appStyle.label,
                    onClick = { dialogs.showAppStylePage = true }
                )

                Spacer(modifier = Modifier.height(spacing.small))
                SettingsListDivider()
                Spacer(modifier = Modifier.height(spacing.small))
            }

            SettingsRow(
                title = stringResource(id = R.string.settings_theme),
                searchId = "theme",
                subtitle = settings.themeMode.label,
                onClick = { dialogs.showThemeDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            // Glass-only: hidden in Minimal mode, not greyed out.
            if (!settings.minimalMode) {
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

                Spacer(modifier = Modifier.height(spacing.small))
                SettingsListDivider()
                Spacer(modifier = Modifier.height(spacing.small))
            }

            // Font size scale
            Column(modifier = Modifier.fillMaxWidth().searchHighlight("font_scale")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.settings_font_scale),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "${(settings.fontSizeScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            // Font size scale: thin 4dp track, vertical-bar thumb,
            // small tick marks at each stop. Value-based Slider
            // with thumb/track slots (Material3 1.3.0 overload).
            Slider(
                value = settings.fontSizeScale,
                onValueChange = { viewModel.onFontSizeScaleChanged((it * 20).roundToInt() / 20f) },
                valueRange = 0.85f..1.30f,
                steps = 8,
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(
                                width = PhoneDimens.settingsSliderThumbWidth,
                                height = PhoneDimens.settingsSliderThumbHeight
                            )
                            .clip(RoundedCornerShape(PhoneDimens.settingsSliderCornerRadius))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                },
                track = { sliderState ->
                    val tickCount = 10
                    val fraction = (
                        sliderState.value - sliderState.valueRange.start
                        ) / (sliderState.valueRange.endInclusive - sliderState.valueRange.start)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(PhoneDimens.settingsSliderTrackHeight)
                            .clip(RoundedCornerShape(PhoneDimens.settingsSliderCornerRadius))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(PhoneDimens.settingsSliderTrackHeight)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(tickCount) {
                                Box(
                                    modifier = Modifier
                                        .size(PhoneDimens.settingsSliderTickSize)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                )
                            }
                        }
                    }
                }
            )

            }

            // Glass-only: hidden in Minimal mode, not greyed out.
            // The divider above the block lives inside the if, so
            // Minimal does not end the card on a dangling divider.
            if (!settings.minimalMode) {
                Spacer(modifier = Modifier.height(spacing.small))
                SettingsListDivider()
                Spacer(modifier = Modifier.height(spacing.small))

                SettingsRow(
                    title = stringResource(id = R.string.settings_header_size),
                    searchId = "header_size",
                    subtitle = settings.headerSize.label,
                    onClick = { dialogs.showHeaderSizeDialog = true }
                )

                Spacer(modifier = Modifier.height(spacing.small))
                SettingsListDivider()
                Spacer(modifier = Modifier.height(spacing.small))

                SettingsRow(
                    title = stringResource(id = R.string.settings_app_background),
                    searchId = "app_background",
                    subtitle = settings.appBackground.label,
                    onClick = { dialogs.showAppBackgroundPage = true }
                )
            }
        }
    }
}

/**
 * Mode chooser (0.3.9): two side-by-side cards, Minimal and Glass,
 * replacing the old Minimal mode switch. Styled like the keypad
 * style tiles: the selected card gets a 2dp primary border and a
 * primary title, the other a 1dp outline border.
 */
@Composable
private fun ModeChooser(minimal: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .searchHighlight("minimal_mode"),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ModeOption(
            title = stringResource(R.string.mode_minimal),
            description = stringResource(R.string.settings_minimal_mode_desc),
            selected = minimal,
            modifier = Modifier.weight(1f),
            onClick = { onChange(true) }
        )
        ModeOption(
            title = stringResource(R.string.mode_glass),
            description = stringResource(R.string.mode_glass_desc),
            selected = !minimal,
            modifier = Modifier.weight(1f),
            onClick = { onChange(false) }
        )
    }
}

@Composable
private fun ModeOption(
    title: String,
    description: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val spacing = LocalSpacing.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 280),
        label = "modeBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(durationMillis = 280),
        label = "modeBorderWidth"
    )
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(borderWidth, borderColor, shape)
            .clickable { onClick() }
            .padding(spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GlassCard(
    settings: AppSettings,
    viewModel: SettingsViewModel,
    dialogs: SettingsDialogState,
    spacing: Spacing
) {
    // Glass-only page: hidden in Minimal mode (its entry row and its
    // search entries are glass-only), so these rows are always live.
    Card(
        shape = settingsListCardShape(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(spacing.medium)) {
            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_cat_liquid_glass),
                searchId = "glass_master",
                subtitle = stringResource(id = R.string.settings_glass_master_desc),
                checked = settings.glassHeaders || settings.glassContactDetail ||
                    settings.glassCallScreens || settings.glassBottomBar,
                onCheckedChange = { viewModel.onGlassMasterChanged(it) }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_glass_intensity),
                searchId = "glass_intensity",
                subtitle = settings.glassIntensity.label,
                onClick = { dialogs.showGlassIntensityDialog = true }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_reduce_transparency),
                searchId = "reduce_transparency",
                subtitle = stringResource(id = R.string.settings_reduce_transparency_desc),
                checked = settings.reduceTransparency,
                onCheckedChange = { viewModel.onReduceTransparencyChanged(it) }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsSwitchRow(
                title = stringResource(id = R.string.settings_dynamic_highlights),
                searchId = "glass_dynamic_highlights",
                subtitle = stringResource(id = R.string.settings_dynamic_highlights_desc),
                checked = settings.dynamicHighlights,
                onCheckedChange = { viewModel.onDynamicHighlightsChanged(it) }
            )

            Spacer(modifier = Modifier.height(spacing.small))
            SettingsListDivider()
            Spacer(modifier = Modifier.height(spacing.small))

            SettingsRow(
                title = stringResource(id = R.string.settings_glass_studio),
                subtitle = stringResource(id = R.string.settings_glass_studio_desc),
                onClick = { dialogs.showGlassStudioPage = true }
            )
        }
    }
}
