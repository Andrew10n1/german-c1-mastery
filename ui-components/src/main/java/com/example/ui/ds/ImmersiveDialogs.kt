package com.example.ui.ds

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared dialog, bottom sheet and menu row in the Immersive style (4 Dec 2026, worker 4; UNCOMPILED).
 * New file. Replaces AlertDialog / ModalBottomSheet / DropdownMenu looks: dark sheet colour, serif title,
 * big pill buttons (white primary, glass secondary), no outline buttons, no cards in cards.
 * Every tag you pass is kept on the root, buttons get <tag>_confirm and <tag>_dismiss.
 */
private val DlgBody = TextStyle(fontFamily = InterDaylightFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp)

@Composable
fun ImmersiveDialog(
    title: String,
    onDismiss: () -> Unit,
    tag: String,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String? = null,
    accent: SkillAccent = SkillAccent.Lesen,
    scrollBody: Boolean = false,
    content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(16.dp)).background(Immersive.Surface2).padding(24.dp)
        ) {
            Text(title, style = daylightSerif(22.sp, lineHeightEm = 1.27f), color = Color.White)
            Spacer(Modifier.height(14.dp))
            if (scrollBody) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { content() }
            } else {
                Column(Modifier) { content() }
            }
            if (confirmText != null && onConfirm != null) {
                Spacer(Modifier.height(24.dp))
                ImmersiveButton(confirmText, onConfirm, "${tag}_confirm", accent = accent)
            }
            if (dismissText != null) {
                Spacer(Modifier.height(10.dp))
                ImmersiveButton(dismissText, onDismiss, "${tag}_dismiss", primary = false, accent = accent)
            }
        }
    }
}

/** Dialog body text, white at 80 percent (above 4.5:1 on the sheet colour). */
@Composable
fun DialogText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = DlgBody, color = Color.White.copy(alpha = 0.82f), modifier = modifier)
}

/** Bottom sheet with the Immersive look. Content gets the sheet's side padding. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImmersiveModalSheet(title: String?, onDismiss: () -> Unit, tag: String, content: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Immersive.Surface2,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 6.dp).width(44.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.25f)))
        }
    ) {
        Column(Modifier.fillMaxWidth().testTag(tag).padding(horizontal = 24.dp).padding(bottom = 28.dp)) {
            if (title != null) {
                Text(title, style = daylightSerif(22.sp, lineHeightEm = 1.27f), color = Color.White)
                Spacer(Modifier.height(14.dp))
            }
            content()
        }
    }
}

/** One row of a menu or list: frosted icon disc, label, optional detail. Min height 64dp. */
@Composable
fun ImmersiveMenuRow(label: String, onClick: () -> Unit, tag: String, icon: ImageVector? = null, detail: String? = null, accent: SkillAccent = SkillAccent.Lesen) {
    Row(
        Modifier.fillMaxWidth().testTag(tag).clip(RoundedCornerShape(12.dp)).background(Immersive.Surface1)
            .pressScale(onClick).heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            // Spec 6: leading 20dp monochrome icon, no circle, no tile.
            Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.64f), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = DlgBody.copy(fontWeight = FontWeight.SemiBold, fontSize = 17.sp), color = Color.White)
            if (detail != null) Text(detail, style = DlgBody.copy(fontSize = 14.sp, lineHeight = 20.sp), color = Color.White.copy(alpha = 0.75f))
        }
    }
}
