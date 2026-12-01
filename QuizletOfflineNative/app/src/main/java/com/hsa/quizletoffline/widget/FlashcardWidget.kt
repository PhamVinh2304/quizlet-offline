package com.hsa.quizletoffline.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.hsa.quizletoffline.MainActivity
import com.hsa.quizletoffline.data.local.QuizletDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 4x2 Jetpack Glance Home Screen Flashcard Widget displaying a daily unmastered word & IPA.
 */
class FlashcardWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val card = withContext(Dispatchers.IO) {
            val dao = QuizletDatabase.getInstance(context).quizletDao()
            dao.getNextWidgetCard() ?: dao.getAnyFirstCard()
        }

        provideContent {
            FlashcardWidgetContent(
                term = card?.term ?: "Quizlet-Offline",
                ipa = card?.ipa.orEmpty(),
                pos = card?.partOfSpeech.orEmpty(),
                definition = card?.definition ?: "Chạm để mở ứng dụng ôn tập từ vựng hôm nay!"
            )
        }
    }
}

@Composable
private fun FlashcardWidgetContent(
    term: String,
    ipa: String,
    pos: String,
    definition: String
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(18.dp)
            .background(ColorProvider(Color(0xFF0A092D)))
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = "QUIZLET-OFFLINE • DAILY WORD",
                style = TextStyle(
                    color = ColorProvider(Color(0xFF3CCFCF)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = term,
            style = TextStyle(
                color = ColorProvider(Color(0xFFF6F7FB)),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        if (ipa.isNotBlank() || pos.isNotBlank()) {
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = listOfNotNull(
                    ipa.takeIf { it.isNotBlank() },
                    pos.takeIf { it.isNotBlank() }?.let { "($it)" }
                ).joinToString(" "),
                style = TextStyle(
                    color = ColorProvider(Color(0xFF939BB4)),
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = definition,
            style = TextStyle(
                color = ColorProvider(Color(0xFFE2E6F3)),
                fontSize = 13.sp
            ),
            maxLines = 2
        )
    }
}

class FlashcardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FlashcardWidget()
}
