package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The three shared states of a screen or a list: waiting for data, nothing to show, or a failed load. */
enum class StateBlockVariant { Loading, Empty, Error }

/** Default texts (du-form German). Public so callers and tests can rely on them. */
object StateBlockDefaults {
    const val LOADING_LABEL = "Lädt …"
    const val RETRY_TEXT = "Erneut versuchen"
    const val EMPTY_TITLE = "Noch nichts hier"
    const val ERROR_TITLE = "Das hat nicht geklappt"
    const val ERROR_BODY = "Prüfe deine Verbindung und versuche es noch einmal."
}

/**
 * Shared loading / empty / error block (Sonare foundation slice A3, 7 Dec 2026). One component, three
 * variants, always scrollable (large fonts and landscape never clip) and centred in the space it is given.
 * It fills its parent (`fillMaxSize`), so place it where the content would go.
 *
 * - [StateBlockVariant.Loading]: a spinner and [label] (default "Lädt …"; null hides the text), or with
 *   [skeleton] a quiet skeleton of cards instead of the spinner. Both announce [label] to screen readers.
 * - [StateBlockVariant.Empty]: [icon], [title] (default "Noch nichts hier"), optional [body], and an optional
 *   action ([actionText] + [onAction]).
 * - [StateBlockVariant.Error]: [icon], [title] (default "Das hat nicht geklappt"), [body] (default asks the
 *   learner to check the connection) and, when [onRetry] is given, a primary "Erneut versuchen" button
 *   ([retryText]). Use it for a failed load, and Empty for a load that succeeded with nothing in it.
 *
 * Test tags: [tag] on the root, `${tag}_title`, `${tag}_body`, `${tag}_label`, `${tag}_retry`, `${tag}_action`,
 * `${tag}_progress`, `${tag}_skeleton`.
 */
@Composable
fun StateBlock(
    variant: StateBlockVariant,
    modifier: Modifier = Modifier,
    title: String? = null,
    body: String? = null,
    icon: ImageVector? = null,
    label: String? = StateBlockDefaults.LOADING_LABEL,
    skeleton: Boolean = false,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
    retryText: String = StateBlockDefaults.RETRY_TEXT,
    tag: String = "state_block"
) {
    Box(
        modifier
            .fillMaxSize()
            .testTag(tag)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .widthIn(max = SonareSpace.contentMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SonareSpace.screenMargin, vertical = SonareSpace.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (variant) {
                StateBlockVariant.Loading -> LoadingContent(label, skeleton, tag)
                StateBlockVariant.Empty -> MessageContent(
                    icon = icon ?: Icons.Rounded.Inbox,
                    iconTint = SonareColor.AccentText,
                    title = title ?: StateBlockDefaults.EMPTY_TITLE,
                    body = body,
                    tag = tag
                ) {
                    if (actionText != null && onAction != null) {
                        AppButton(
                            actionText, onAction, Modifier.widthIn(min = 200.dp),
                            style = AppButtonStyle.Secondary, fullWidth = false, tag = "${tag}_action"
                        )
                    }
                }
                StateBlockVariant.Error -> MessageContent(
                    icon = icon ?: Icons.Rounded.ErrorOutline,
                    iconTint = SonareColor.ErrorText,
                    title = title ?: StateBlockDefaults.ERROR_TITLE,
                    body = body ?: StateBlockDefaults.ERROR_BODY,
                    tag = tag
                ) {
                    if (onRetry != null) {
                        AppButton(retryText, onRetry, Modifier.widthIn(min = 200.dp), fullWidth = false, tag = "${tag}_retry")
                    }
                    if (actionText != null && onAction != null) {
                        AppButton(
                            actionText, onAction, Modifier.widthIn(min = 200.dp),
                            style = AppButtonStyle.Tertiary, fullWidth = false, tag = "${tag}_action"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingContent(label: String?, skeleton: Boolean, tag: String) {
    if (skeleton) {
        // Mirrors a list of cards; the visible label is replaced by one spoken description for the whole block.
        Column(
            Modifier
                .fillMaxWidth()
                .testTag("${tag}_skeleton")
                .clearAndSetSemantics { contentDescription = label ?: "Lädt" },
            verticalArrangement = Arrangement.spacedBy(SonareSpace.cardGap)
        ) {
            repeat(3) { DsSkeletonCard() }
        }
    } else {
        CircularProgressIndicator(
            modifier = Modifier
                .size(32.dp)
                .testTag("${tag}_progress")
                .clearAndSetSemantics { if (label == null) contentDescription = "Lädt" },
            color = SonareColor.Accent,
            trackColor = SonareColor.Surface2,
            strokeWidth = 3.dp
        )
        if (label != null) {
            Spacer(Modifier.height(SonareSpace.lg))
            Text(
                text = label,
                style = SonareType.uiBody,
                color = SonareColor.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("${tag}_label")
            )
        }
    }
}

@Composable
private fun MessageContent(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    body: String?,
    tag: String,
    actions: @Composable () -> Unit
) {
    Box(
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(SonareColor.Surface2)
            .border(1.dp, SonareColor.Hairline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(SonareSize.iconTile))
    }
    Spacer(Modifier.height(SonareSpace.xl))
    Text(
        text = title,
        style = SonareType.title2,
        color = SonareColor.TextPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.screenHeading().testTag("${tag}_title")
    )
    if (!body.isNullOrBlank()) {
        Spacer(Modifier.height(SonareSpace.sm))
        Text(
            text = body,
            style = SonareType.uiBody,
            color = SonareColor.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("${tag}_body")
        )
    }
    Column(
        Modifier.padding(top = SonareSpace.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SonareSpace.sm)
    ) { actions() }
}
