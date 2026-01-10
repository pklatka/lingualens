package com.lingualens.utils

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * Manages Text-to-Speech functionality for the app.
 * Automatically speaks text in the currently selected language.
 */
class TextToSpeechManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isInitialized = false
    private var currentLocale: Locale = Locale.ENGLISH

    /**
     * The currently selected language name (e.g., "Spanish", "French").
     * When set, automatically updates the TTS locale.
     */
    var selectedLanguage: String = "English"
        set(value) {
            field = value
            currentLocale = getLocaleForLanguage(value)
            if (isInitialized) {
                tts?.language = currentLocale
            }
            Log.d(TAG, "Language changed to: $value (locale: $currentLocale)")
        }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts?.language = currentLocale
            Log.d(TAG, "TTS initialized successfully")
        } else {
            Log.e(TAG, "TTS initialization failed with status: $status")
        }
    }

    /**
     * Speaks the given text in the currently selected language.
     */
    fun speak(text: String) {
        speakWithLocale(text, currentLocale)
    }

    /**
     * Speaks the given text in English.
     * Use this for original/source labels.
     */
    fun speakEnglish(text: String) {
        speakWithLocale(text, Locale.ENGLISH)
    }

    /**
     * Speaks the given text in the specified language.
     * Use this when you need to speak in a language different from the currently selected one.
     */
    fun speakInLanguage(text: String, languageName: String) {
        val locale = getLocaleForLanguage(languageName)
        speakWithLocale(text, locale)
    }

    private fun speakWithLocale(text: String, locale: Locale) {
        if (!isInitialized) {
            Log.w(TAG, "TTS not initialized yet")
            return
        }

        tts?.let { engine ->
            val result = engine.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "Language not supported: $locale, falling back to English")
                engine.setLanguage(Locale.ENGLISH)
            }

            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.currentTimeMillis()}")
        }
    }

    /**
     * Stops any ongoing speech.
     */
    fun stop() {
        tts?.stop()
    }

    /**
     * Releases TTS resources. Call this when done using TTS.
     */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    companion object {
        private const val TAG = "TextToSpeechManager"

        /**
         * Maps language names (as used in the app) to Locale objects for TTS.
         */
        private fun getLocaleForLanguage(languageName: String): Locale {
            return when (languageName) {
                "English" -> Locale.ENGLISH
                "Spanish" -> Locale("es", "ES")
                "French" -> Locale.FRENCH
                "German" -> Locale.GERMAN
                "Italian" -> Locale.ITALIAN
                "Portuguese" -> Locale("pt", "PT")
                "Polish" -> Locale("pl", "PL")
                "Dutch" -> Locale("nl", "NL")
                "Japanese" -> Locale.JAPANESE
                "Chinese" -> Locale.CHINESE
                "Korean" -> Locale.KOREAN
                "Russian" -> Locale("ru", "RU")
                "Arabic" -> Locale("ar", "SA")
                else -> Locale.ENGLISH
            }
        }
    }
}
