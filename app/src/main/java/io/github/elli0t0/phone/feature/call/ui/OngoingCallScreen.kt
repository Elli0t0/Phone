package io.github.elli0t0.phone.feature.call.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.telecom.CallAudioState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.collect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import io.github.elli0t0.phone.R
import io.github.elli0t0.phone.core.common.PhoneNumberFormatter
import io.github.elli0t0.phone.data.settings.model.AccentPreset
import io.github.elli0t0.phone.core.design.CallBackgroundLayer
import io.github.elli0t0.phone.core.design.InCallControlActive
import io.github.elli0t0.phone.core.design.InCallControlActiveContent
import io.github.elli0t0.phone.core.design.InCallControlBackground
import io.github.elli0t0.phone.core.design.InCallControlBackgroundFlat
import io.github.elli0t0.phone.core.design.InCallEqualizerBar
import io.github.elli0t0.phone.core.design.LiquidGlassEndCall
import io.github.elli0t0.phone.core.design.LocalAppSettings
import io.github.elli0t0.phone.core.design.LocalMinimal
import io.github.elli0t0.phone.core.design.LocalSpacing
import io.github.elli0t0.phone.core.design.PhoneDimens
import io.github.elli0t0.phone.core.design.glassPress
import io.github.elli0t0.phone.core.design.liquidGlass
import io.github.elli0t0.phone.core.design.pressScale
import io.github.elli0t0.phone.core.design.rememberLightHaptic
import io.github.elli0t0.phone.core.design.rememberTilt
import io.github.elli0t0.phone.data.call.CallState
import io.github.elli0t0.phone.data.call.OngoingCallModel
import io.github.elli0t0.phone.data.settings.model.AnimationOption
import io.github.elli0t0.phone.data.settings.model.CallBackground
import io.github.elli0t0.phone.data.settings.model.EndCallAlignment
import io.github.elli0t0.phone.data.settings.model.CallerInfoPosition
import io.github.elli0t0.phone.data.settings.model.ControlButtonSize
import io.github.elli0t0.phone.data.settings.model.ControlGridAlignment
import io.github.elli0t0.phone.data.settings.model.DtmfKeySize
import io.github.elli0t0.phone.data.settings.model.EndCallButtonSize
import io.github.elli0t0.phone.data.settings.model.IncomingAvatarShape
import io.github.elli0t0.phone.data.settings.model.OngoingCallButton
import io.github.elli0t0.phone.feature.contacts.ui.ContactAvatar
import io.github.elli0t0.phone.feature.contacts.ui.avatarGradient
import io.github.elli0t0.phone.core.common.bidiWrap
import io.github.elli0t0.phone.core.common.bidiWrapName
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp

@Composable
fun OngoingCallScreen(
    callModel: OngoingCallModel,
    onMuteToggle: (Boolean) -> Unit,
    onAudioRouteSelect: (Int) -> Unit,
    onHoldToggle: (Boolean) -> Unit,
    onDtmfDigit: (Char) -> Unit,
    dtmfDigits: String = "",
    onClearDtmfDigits: () -> Unit = {},
    onKeypadHidden: () -> Unit = {},
    onEndCall: () -> Unit,
    onRequestBluetoothPermission: () -> Unit = {},
    hasBluetoothPermission: Boolean = true,
    callBackground: CallBackground = CallBackground.DEFAULT,
    accentColor: Long = AccentPreset.ONE_UI_BLUE.colorValue,
    // Black scrim over the background (0 = none). Number under the name.
    dim: Float = 0f,
    showNumber: Boolean = true,
    isRecording: Boolean = false,
    recordingLevel: Float = 0f,
    recordingArmed: Boolean = false,
    recordingStartedAtMs: Long = 0L,
    onRecordToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spacing = LocalSpacing.current
    var showKeypad by remember { mutableStateOf(false) }
    val endCallSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    // One tilt listener for all call controls (Dynamic highlights).
    val tilt = rememberTilt()

    val formattedDuration = remember(callModel.durationSeconds) {
        val mins = callModel.durationSeconds / 60
        val secs = callModel.durationSeconds % 60
        String.format("%02d:%02d", mins, secs)
    }

    // REC pulse (0.17.7): the dot breathes 1f <-> 0.3f on an 800ms
    // reverse loop. Hoisted so the transition survives the
    // isRecording branch; it only paints while recording. Off means
    // a static dot (fades are allowed under Reduced).
    val recTransition = rememberInfiniteTransition(label = "recPulse")
    val recPulse by recTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recPulseAlpha"
    )
    val recDotAlpha = if (LocalAppSettings.current.animationOption == AnimationOption.OFF) {
        1f
    } else {
        recPulse
    }
    // Recording timer: wall-clock elapsed since the session
    // started. Recomputed on the call-duration tick (1s), so it
    // advances without its own ticker.
    val recordingElapsed = remember(callModel.durationSeconds, recordingStartedAtMs) {
        val elapsed = ((System.currentTimeMillis() - recordingStartedAtMs) / 1000).coerceAtLeast(0L)
        String.format("%02d:%02d", elapsed / 60, elapsed % 60)
    }

    val stateText = when (callModel.state) {
        CallState.DIALING, CallState.CONNECTING -> stringResource(id = R.string.call_outgoing)
        CallState.HOLDING -> stringResource(id = R.string.call_holding)
        CallState.DISCONNECTED -> stringResource(id = R.string.call_disconnected)
        else -> formattedDuration
    }

    val hasName = !callModel.displayName.isNullOrBlank() && callModel.displayName != callModel.number
    val formattedNumber = PhoneNumberFormatter.format(callModel.number)
    val titleText = if (hasName) callModel.displayName!! else formattedNumber

    val isSpeaker = (callModel.audioRoute and CallAudioState.ROUTE_SPEAKER) != 0
    val isBluetooth = (callModel.audioRoute and CallAudioState.ROUTE_BLUETOOTH) != 0
    val isBluetoothAvailable =
        (callModel.availableAudioRoutes and CallAudioState.ROUTE_BLUETOOTH) != 0
    val isWiredAvailable =
        (callModel.availableAudioRoutes and CallAudioState.ROUTE_WIRED_HEADSET) != 0
    val isHolding = callModel.state == CallState.HOLDING

    val onSpeakerToggle: () -> Unit = {
        if (isSpeaker) {
            onAudioRouteSelect(
                if (isWiredAvailable) {
                    CallAudioState.ROUTE_WIRED_HEADSET
                } else {
                    CallAudioState.ROUTE_EARPIECE
                }
            )
        } else {
            onAudioRouteSelect(CallAudioState.ROUTE_SPEAKER)
        }
    }
    val onBluetoothToggle: () -> Unit = {
        if (!hasBluetoothPermission) {
            onRequestBluetoothPermission()
        } else if (isBluetooth) {
            onAudioRouteSelect(
                if (isWiredAvailable) {
                    CallAudioState.ROUTE_WIRED_HEADSET
                } else {
                    CallAudioState.ROUTE_EARPIECE
                }
            )
        } else {
            onAudioRouteSelect(CallAudioState.ROUTE_BLUETOOTH)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("ongoing_call_screen")
    ) {
        CallBackgroundLayer(
            background = callBackground,
            accentColor = accentColor,
            modifier = Modifier.fillMaxSize(),
            // Known contact: avatar-colored gradient; unknown caller
            // (blank name or bare number) keeps the current blue.
            avatarColors = callModel.displayName
                ?.takeIf { it.isNotBlank() && it != callModel.number }
                ?.let { avatarGradient(it) }
        )
        if (dim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dim.coerceIn(0f, 1f)))
            )
        }

        // No scrolling: the keypad-open stack always fits (compact
        // identity + one weighted grid + fixed controls + button).
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.screenHorizontalPadding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Caller info position: top (default), or centered at
            // ~30% of the height (a 14% spacer plus half the identity
            // block lands its center there). The centering gap is
            // dropped with the keypad open, or the stack could not fit.
            val infoCentered =
                LocalAppSettings.current.callerInfoPosition == CallerInfoPosition.CENTER
            if (infoCentered && !showKeypad) {
                Spacer(modifier = Modifier.fillMaxHeight(0.14f))
            }
            // Caller identity: avatar above the name, then the
            // formatted number, the SIM label, and the state/timer.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (infoCentered) {
                    Modifier
                } else {
                    Modifier.padding(top = PhoneDimens.ongoingHeaderTopPadding)
                }
            ) {
                val avatarScale = LocalAppSettings.current.incomingAvatarSize.scale
                val avatarShape = if (
                    LocalAppSettings.current.incomingAvatarShape == IncomingAvatarShape.ROUNDED
                ) {
                    RoundedCornerShape(24)
                } else {
                    CircleShape
                }
                // Compact with the keypad open: the avatar shrinks
                // to 56dp so the whole stack fits without scrolling.
                val avatarSize by animateDpAsState(
                    targetValue = if (showKeypad) {
                        56.dp
                    } else {
                        PhoneDimens.ongoingAvatarSize * avatarScale
                    },
                    label = "callAvatarSize"
                )
                ContactAvatar(
                    photoUri = callModel.photoUri,
                    displayName = titleText,
                    modifier = Modifier.clip(avatarShape),
                    size = avatarSize,
                    textStyle = MaterialTheme.typography.displaySmall,
                    showPersonIcon = !hasName
                )
                Spacer(modifier = Modifier.height(spacing.medium))
                Text(
                    text = if (hasName) bidiWrapName(titleText) else bidiWrap(titleText),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = PhoneDimens.ongoingTitleSize,
                        textDirection = TextDirection.Content
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = spacing.extraSmall)
                )
                if (hasName && showNumber && callModel.number.isNotBlank()) {
                    Text(
                        text = bidiWrap(formattedNumber),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = PhoneDimens.ongoingNumberSize, textDirection = TextDirection.Content),
                        color = Color.White.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = spacing.extraSmall)
                    )
                }
                if (!showKeypad && !callModel.simLabel.isNullOrBlank()) {
                    Text(
                        text = callModel.simLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = spacing.extraSmall)
                    )
                }
                Text(
                    text = stateText,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = PhoneDimens.ongoingStateSize),
                    color = Color.White.copy(alpha = 0.6f)
                )
                if (isRecording) {
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    MaterialTheme.colorScheme.error.copy(alpha = recDotAlpha),
                                    CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(id = R.string.recording_rec),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFF6B6B)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = recordingElapsed,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    // Live level meter: the same peak the backend
                    // measures while writing PCM. A flat bar during a
                    // call means silence is being recorded, right away
                    // instead of at playback. No animated state: the
                    // flow updates a few times per second, which is
                    // the animation.
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.3f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(recordingLevel.coerceIn(0f, 1f))
                                .background(Color.White)
                        )
                    }
                } else if (recordingArmed) {
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    Text(
                        text = stringResource(id = R.string.recording_armed),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // Center: in-call DTMF keypad when open; the controls stay
            // in the lower third via the weight spacer below.
            if (showKeypad) {
                Spacer(modifier = Modifier.height(PhoneDimens.ongoingKeypadTopGap))
                InCallKeypadGrid(
                    modifier = Modifier.weight(1f),
                    isMuted = callModel.isMuted,
                    isSpeaker = isSpeaker,
                    onMuteToggle = { onMuteToggle(!callModel.isMuted) },
                    onSpeakerToggle = onSpeakerToggle,
                    onDigit = onDtmfDigit,
                    typedDigits = dtmfDigits,
                    onClearDigits = onClearDtmfDigits,
                    onClose = { showKeypad = false; onKeypadHidden() },
                    tilt = tilt
                )
            }
            // Bottom: with the keypad open the end-call button stacks
            // directly under the keypad's Speaker/Hide/Mute row with
            // proper spacing, so it always keeps its full circular
            // size; otherwise the control grid + button sit at the
            // bottom via the weight spacer. The end-call button
            // aligns per the setting; the grid is full-width so it
            // is unaffected.
            val endCallAlignment = when (LocalAppSettings.current.endCallAlignment) {
                EndCallAlignment.LEFT -> Alignment.Start
                EndCallAlignment.CENTER -> Alignment.CenterHorizontally
                EndCallAlignment.RIGHT -> Alignment.End
            }
            if (showKeypad) {
                Spacer(modifier = Modifier.height(PhoneDimens.ongoingControlGridSpacing))
                Column(
                    horizontalAlignment = endCallAlignment,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EndCallButton(
                        interactionSource = endCallSource,
                        onEndCall = onEndCall
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
                Column(
                    horizontalAlignment = endCallAlignment,
                    verticalArrangement = Arrangement.spacedBy(PhoneDimens.ongoingControlGridSpacing),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(PhoneDimens.ongoingControlGridSpacing),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Buttons from the setting, in order, 3 per row.
                        // Bluetooth stays in the grid when no device is
                        // available, dimmed (disabled) instead of hidden,
                        // so the grid does not reflow when a device
                        // connects mid-call.
                        val visibleButtons = LocalAppSettings.current.ongoingCallButtons
                        // Grid alignment: spread across the row (default),
                        // or clustered at the center / start / end.
                        val gridArrangement = when (LocalAppSettings.current.controlGridAlignment) {
                            ControlGridAlignment.SPREAD -> Arrangement.SpaceEvenly
                            ControlGridAlignment.CENTER -> Arrangement.spacedBy(
                                PhoneDimens.ongoingControlGridSpacing,
                                Alignment.CenterHorizontally
                            )
                            ControlGridAlignment.START -> Arrangement.spacedBy(
                                PhoneDimens.ongoingControlGridSpacing,
                                Alignment.Start
                            )
                            ControlGridAlignment.END -> Arrangement.spacedBy(
                                PhoneDimens.ongoingControlGridSpacing,
                                Alignment.End
                            )
                        }
                        visibleButtons.chunked(3).forEach { rowButtons ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = gridArrangement
                            ) {
                                rowButtons.forEach { button ->
                                    when (button) {
                                        OngoingCallButton.MUTE -> InCallControlButton(
                                            iconRes = if (callModel.isMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                                            label = if (callModel.isMuted) {
                                                stringResource(id = R.string.call_action_unmute)
                                            } else {
                                                stringResource(id = R.string.call_action_mute)
                                            },
                                            isActive = callModel.isMuted,
                                            onClick = { onMuteToggle(!callModel.isMuted) },
                                            testTag = "mute_button",
                                            tilt = tilt,
                                        )
                                        OngoingCallButton.SPEAKER -> InCallControlButton(
                                            iconRes = R.drawable.ic_volume_up,
                                            label = stringResource(id = R.string.call_action_speaker),
                                            isActive = isSpeaker,
                                            onClick = onSpeakerToggle,
                                            testTag = "speaker_button",
                                            tilt = tilt,
                                        )
                                        OngoingCallButton.BLUETOOTH -> InCallControlButton(
                                            iconRes = R.drawable.ic_bluetooth,
                                            label = stringResource(id = R.string.call_action_bluetooth),
                                            isActive = isBluetooth,
                                            onClick = onBluetoothToggle,
                                            testTag = "bluetooth_button",
                                            tilt = tilt,
                                            isEnabled = isBluetoothAvailable,
                                            minimalActiveCircle = true,
                                        )
                                        OngoingCallButton.KEYPAD -> InCallControlButton(
                                            iconRes = R.drawable.ic_dialpad,
                                            label = stringResource(id = R.string.call_action_keypad),
                                            isActive = false,
                                            onClick = { showKeypad = true },
                                            testTag = "keypad_button",
                                            tilt = tilt,
                                        )
                                        OngoingCallButton.HOLD -> InCallControlButton(
                                            iconRes = if (isHolding) R.drawable.ic_play else R.drawable.ic_pause,
                                            label = if (isHolding) {
                                                stringResource(id = R.string.call_action_resume)
                                            } else {
                                                stringResource(id = R.string.call_action_hold)
                                            },
                                            isActive = isHolding,
                                            onClick = { onHoldToggle(!isHolding) },
                                            testTag = "hold_button",
                                            tilt = tilt,
                                        )
                                        OngoingCallButton.RECORD -> InCallControlButton(
                                            iconRes = R.drawable.ic_record,
                                            label = if (isRecording) {
                                                stringResource(id = R.string.call_action_stop_recording)
                                            } else {
                                                stringResource(id = R.string.call_action_record)
                                            },
                                            isActive = isRecording,
                                            onClick = onRecordToggle,
                                            testTag = "record_button",
                                            tilt = tilt,
                                            minimalActiveIconTint = Color(0xFFFF6B6B),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    EndCallButton(
                        interactionSource = endCallSource,
                        onEndCall = onEndCall
                    )
                }
            }
        }
    }
}

/** Red circular end-call button, scaled by the size setting. */
@Composable
private fun EndCallButton(
    interactionSource: MutableInteractionSource,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lightHaptic = rememberLightHaptic()
    val endCallScale = LocalAppSettings.current.endCallButtonSize.scale
    Box(
        modifier = modifier
            .padding(bottom = PhoneDimens.ongoingEndCallBottomPadding)
            .size(PhoneDimens.ongoingEndCallButtonSize * endCallScale)
            .clip(CircleShape)
            .background(LiquidGlassEndCall)
            .pressScale(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple()
            ) { lightHaptic(); onEndCall() }
            .testTag("end_call_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_call_end),
            contentDescription = stringResource(id = R.string.call_action_end),
            tint = Color.White,
            modifier = Modifier.size(PhoneDimens.ongoingEndCallIconSize * endCallScale)
        )
    }
}

@Composable
private fun InCallControlButton(
    iconRes: Int,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    tilt: State<Offset>? = null,
    // Disabled: the normal light color at 45% alpha, never black.
    // minimalActiveCircle: in Minimal there is no circle, so an active
    // black icon sits on the bare background — invisible on dark
    // gradients. Opted-in buttons draw the same white active circle
    // the flat branch draws. minimalActiveIconTint: in Minimal, an
    // active icon tinted this fixed color instead of black (the
    // record dot is light red while recording).
    isEnabled: Boolean = true,
    minimalActiveCircle: Boolean = false,
    minimalActiveIconTint: Color? = null
) {
    val controlSource = remember { MutableInteractionSource() }
    val lightHaptic = rememberLightHaptic()
    val minimal = LocalMinimal.current
    val glassCallScreens = LocalAppSettings.current.glassCallScreens
    val controlScale = LocalAppSettings.current.controlButtonSize.scale
    // Glass press-down tick (flat branch ticks on click instead):
    // the glass surface itself is the feedback, so no ripple there.
    LaunchedEffect(controlSource, glassCallScreens) {
        if (!glassCallScreens) return@LaunchedEffect
        controlSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) lightHaptic()
        }
    }
    // Glass icon button: premium liquid glass over the call
    // background, bright (selected) when active. Flat branch keeps
    // the solid color. Minimal has no circle at all — the icon
    // floats directly over the call background, incoming and
    // outgoing alike.
    val controlBackground = when {
        minimal && isActive && minimalActiveCircle -> Modifier.background(InCallControlActive, CircleShape)
        minimal -> Modifier
        glassCallScreens -> Modifier.liquidGlass(
            shape = CircleShape,
            tint = Color.White,
            isSelected = isActive,
            forceDarkGlass = true,
            premium = true,
            tilt = tilt
        )
        else -> Modifier.background(if (isActive) InCallControlActive else InCallControlBackgroundFlat)
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PhoneDimens.ongoingControlLabelGap)
    ) {
        Box(
            modifier = Modifier
                .size(PhoneDimens.ongoingControlButtonSize * controlScale)
                .then(if (minimal) Modifier else Modifier.clip(CircleShape))
                .then(controlBackground)
                .then(
                    when {
                        minimal -> Modifier.pressScale(controlSource)
                        glassCallScreens -> Modifier.glassPress(controlSource)
                        else -> Modifier.pressScale(controlSource)
                    }
                )
                .clickable(
                    interactionSource = controlSource,
                    indication = if (minimal || glassCallScreens) null else ripple(),
                    enabled = isEnabled
                ) {
                    if (!glassCallScreens) lightHaptic()
                    onClick()
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                // The call background is always dark/colored, so in
                // Minimal the icon is white; an active control keeps
                // the same dark content tint as the other modes.
                // Disabled is white at 45% alpha, never black.
                tint = when {
                    !isEnabled -> Color.White.copy(alpha = 0.45f)
                    minimal && isActive && minimalActiveIconTint != null -> minimalActiveIconTint
                    minimal && isActive -> InCallControlActiveContent
                    minimal -> Color.White
                    isActive -> InCallControlActiveContent
                    else -> Color.White
                },
                modifier = Modifier.size(PhoneDimens.ongoingControlIconSize * controlScale)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = PhoneDimens.ongoingControlLabelSize),
            color = if (isEnabled) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun InCallKeypadGrid(
    isMuted: Boolean,
    isSpeaker: Boolean,
    onMuteToggle: () -> Unit,
    onSpeakerToggle: () -> Unit,
    onDigit: (Char) -> Unit,
    typedDigits: String,
    onClearDigits: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    tilt: State<Offset>? = null
) {
    val keys = listOf(
        listOf('1' to "", '2' to "ABC", '3' to "DEF"),
        listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
        listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
        listOf('*' to "", '0' to "+", '#' to "")
    )
    val lightHaptic = rememberLightHaptic()
    // Keypad key size scales the key circles and the digit/letters text.
    val glassCallScreens = LocalAppSettings.current.glassCallScreens
    val keyScale = LocalAppSettings.current.dtmfKeySize.scale
    // Local key tones (optional setting, default off): a quiet
    // ToneGenerator that only the local user hears. Released when
    // the keypad leaves composition or the setting turns off.
    val dialpadTones = LocalAppSettings.current.dialpadTones
    val toneGenerator = remember(dialpadTones) {
        if (dialpadTones) {
            runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 30) }.getOrNull()
        } else {
            null
        }
    }
    DisposableEffect(toneGenerator) {
        onDispose { toneGenerator?.release() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PhoneDimens.ongoingKeypadRowSpacing)
    ) {
        // Digits typed in this call, auto-shrinking, with a
        // backspace-free Clear button. Fixed row height so the keys
        // never shift as digits are added or cleared.
        var digitsFontSize by remember { mutableStateOf(PhoneDimens.ongoingTypedDigitsSize) }
        LaunchedEffect(typedDigits) { digitsFontSize = PhoneDimens.ongoingTypedDigitsSize }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(PhoneDimens.ongoingTypedDigitsRowHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = typedDigits,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = digitsFontSize,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { layoutResult ->
                    if (layoutResult.hasVisualOverflow) {
                        val shrunk = digitsFontSize * PhoneDimens.keypadNumberDisplayShrinkFactor
                        digitsFontSize = if (shrunk.value < PhoneDimens.ongoingTypedDigitsMinSize.value) {
                            PhoneDimens.ongoingTypedDigitsMinSize
                        } else {
                            shrunk
                        }
                    }
                },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier.width(PhoneDimens.ongoingTypedDigitsClearWidth),
                contentAlignment = Alignment.Center
            ) {
                if (typedDigits.isNotEmpty()) {
                    TextButton(
                        onClick = onClearDigits,
                        modifier = Modifier.testTag("dtmf_clear_button")
                    ) {
                        Text(
                            text = stringResource(id = R.string.dtmf_clear),
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
        keys.forEach { row ->
            // Each row takes an equal weighted share of the grid,
            // and each key is centered in its cell: keys fill their
            // cell up to 76dp, then shrink with the cell on small
            // screens instead of overflowing.
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                row.forEach { (digit, letters) ->
                    val keySource = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .heightIn(max = 76.dp)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (glassCallScreens) InCallControlBackground else InCallControlBackgroundFlat)
                            .pressScale(keySource)
                            .clickable(
                                interactionSource = keySource,
                                indication = ripple()
                            ) {
                                lightHaptic()
                                toneGenerator?.startTone(dtmfToneFor(digit), 150)
                                onDigit(digit)
                            }
                            .testTag("dtmf_key_$digit"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = digit.toString(),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = PhoneDimens.ongoingDtmfDigitSize * keyScale
                                ),
                                color = Color.White
                            )
                            if (letters.isNotEmpty()) {
                                Text(
                                    text = letters,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = PhoneDimens.ongoingDtmfLettersSize * keyScale),
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(PhoneDimens.ongoingKeypadBottomRowGap))
        Row(
            horizontalArrangement = Arrangement.spacedBy(PhoneDimens.ongoingKeypadColumnSpacing)
        ) {
            InCallControlButton(
                iconRes = R.drawable.ic_volume_up,
                label = stringResource(id = R.string.call_action_speaker),
                isActive = isSpeaker,
                onClick = onSpeakerToggle,
                testTag = "keypad_speaker_button",
                tilt = tilt,
            )
            InCallControlButton(
                iconRes = R.drawable.ic_close,
                label = stringResource(id = R.string.call_action_hide),
                isActive = false,
                onClick = onClose,
                testTag = "keypad_hide_button",
                tilt = tilt,
            )
            InCallControlButton(
                iconRes = if (isMuted) R.drawable.ic_mic_off else R.drawable.ic_mic,
                label = if (isMuted) {
                    stringResource(id = R.string.call_action_unmute)
                } else {
                    stringResource(id = R.string.call_action_mute)
                },
                isActive = isMuted,
                onClick = onMuteToggle,
                testTag = "keypad_mute_button",
                tilt = tilt,
            )
        }
    }
}

/** Local key tone for one in-call keypad digit. */
private fun dtmfToneFor(digit: Char): Int = when (digit) {
    '1' -> ToneGenerator.TONE_DTMF_1
    '2' -> ToneGenerator.TONE_DTMF_2
    '3' -> ToneGenerator.TONE_DTMF_3
    '4' -> ToneGenerator.TONE_DTMF_4
    '5' -> ToneGenerator.TONE_DTMF_5
    '6' -> ToneGenerator.TONE_DTMF_6
    '7' -> ToneGenerator.TONE_DTMF_7
    '8' -> ToneGenerator.TONE_DTMF_8
    '9' -> ToneGenerator.TONE_DTMF_9
    '0' -> ToneGenerator.TONE_DTMF_0
    '*' -> ToneGenerator.TONE_DTMF_S
    '#' -> ToneGenerator.TONE_DTMF_P
    else -> ToneGenerator.TONE_DTMF_0
}
