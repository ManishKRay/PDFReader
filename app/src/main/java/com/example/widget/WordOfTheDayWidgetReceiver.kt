package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.data.OfflineDictionary
import com.example.data.SupportedLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WordOfTheDayWidgetReceiver : AppWidgetProvider() {

    companion object {
        const val ACTION_NEXT_WORD = "com.example.ACTION_WIDGET_NEXT_WORD"
        private const val PREF_NAME = "folio_widget_prefs"
        private const val KEY_INDEX = "word_index"

        fun triggerUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WordOfTheDayWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, WordOfTheDayWidgetReceiver::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_WORD) {
            val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            val nextIdx = prefs.getInt(KEY_INDEX, 0) + 1
            prefs.edit().putInt(KEY_INDEX, nextIdx).apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WordOfTheDayWidgetReceiver::class.java))
            onUpdate(context, manager, ids)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val savedWords = db.vocabDao().getAllChronological()
                val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                val idx = prefs.getInt(KEY_INDEX, 0)

                val (word, translation, meaning) = if (savedWords.isNotEmpty()) {
                    val chosen = savedWords[idx % savedWords.size]
                    Triple(chosen.word, "${chosen.partOfSpeech} • ${chosen.translatedMeaning}", chosen.englishMeaning)
                } else {
                    val starter = OfflineDictionary.allStarterWords()
                    val chosen = starter[idx % starter.size]
                    Triple(
                        chosen.word,
                        "${chosen.meaningFor(SupportedLanguage.HINDI)} • ${chosen.partOfSpeech}",
                        chosen.englishMeaning
                    )
                }

                for (widgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_word_of_day)
                    views.setTextViewText(R.id.widget_word, word)
                    views.setTextViewText(R.id.widget_translation, translation)
                    views.setTextViewText(R.id.widget_meaning, meaning)

                    val openAppIntent = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java).apply { putExtra("open_tab", "vault") },
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)

                    val nextIntent = PendingIntent.getBroadcast(
                        context,
                        1,
                        Intent(context, WordOfTheDayWidgetReceiver::class.java).apply { action = ACTION_NEXT_WORD },
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    views.setOnClickPendingIntent(R.id.widget_next_btn, nextIntent)

                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
