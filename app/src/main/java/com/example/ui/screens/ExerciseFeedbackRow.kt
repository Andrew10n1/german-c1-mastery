package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.ExerciseFeedback
import com.example.domain.engine.TextLevelEstimator
import com.example.ui.ds.AppButton
import com.example.ui.ds.AppButtonStyle

/**
 * "Zu leicht · Passend · Zu schwer · Unklar" under an answered exercise (8 Dec 2026). One tap, then a short thanks; the choice is
 * stored in [ExerciseFeedbackPrefs] (tags `exercise_feedback_easy|fit|hard|unclear`). [band] is the estimator band of the text,
 * null when the text was too short to estimate. Never blocks the exercise flow: "Weiter" stays where it was.
 */
@Composable
internal fun ExerciseFeedbackRow(
    itemId: String,
    band: TextLevelEstimator.Band?,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.Unspecified
) {
    val appContext = LocalContext.current.applicationContext
    var given by rememberSaveable(itemId) { mutableStateOf<String?>(null) }
    Column(modifier = modifier.fillMaxWidth().testTag("exercise_feedback"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (given != null) {
            Text("Danke, gemerkt.", fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("exercise_feedback_done"))
            return@Column
        }
        Text("Wie war diese Übung?", fontSize = 13.sp, color = contentColor, modifier = Modifier.testTag("exercise_feedback_label"))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ExerciseFeedback.Rating.entries.forEach { rating ->
                AppButton(
                    text = rating.labelDe,
                    onClick = {
                        given = rating.tag
                        ExerciseFeedbackPrefs.record(appContext, itemId, band, rating)
                    },
                    modifier = Modifier.weight(1f),
                    style = AppButtonStyle.Tertiary,
                    tag = "exercise_feedback_${rating.tag}"
                )
            }
        }
    }
}
