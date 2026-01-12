**Utils**

- **`TranslationManager` (file: `TranslationManager.kt`)**
	- Constructor: `TranslationManager()`
		- Arguments: none
	- Methods:
		- `suspend fun downloadModel(languageCode: String, onProgress: (String) -> Unit): Boolean`
			- Arguments:
				- `languageCode`: target ML Kit language code (e.g., `TranslateLanguage.SPANISH`).
				- `onProgress`: callback invoked with status messages (e.g., "Downloading ...", "Model ready!", error messages).
			- Returns: `Boolean` — `true` on successful model availability, `false` on failure.
			- Behavior: If `languageCode` is English, it sets internal flag to skip translation and clears any existing translator. Otherwise it builds a `Translator` with source English and the requested target, downloads the model if needed (Wi‑Fi required), assigns the translator to internal state, and reports progress through `onProgress`.

		- `suspend fun translate(text: String): String`
			- Arguments:
				- `text`: `String` — the text to translate.
			- Returns: translated `String`; if English is selected or on error/no translator, returns the original `text`.
			- Behavior: Uses the active `Translator` to perform translation asynchronously and gracefully falls back on error.

		- `fun close()`
			- Arguments: none
			- Returns: `Unit`
			- Behavior: Closes and releases the active `Translator` if present.

	- Companion object:
		- `fun getLanguageCode(languageName: String): String`
			- Arguments:
				- `languageName`: `String` — human-readable language name used in the UI (e.g., "Spanish").
			- Returns: `String` — ML Kit language code constant.
			- Behavior: Pure mapping; no side effects.

- **`TextToSpeechManager` (file: `TextToSpeechManager.kt`)**
	- Constructor: `TextToSpeechManager(context: Context)`
		- Arguments:
			- `context`: `Context` — Android `Context` used to initialize `TextToSpeech`.
		- Behavior: Instantiates the `TextToSpeech` engine and registers an `OnInitListener`.

	- Properties:
		- `var selectedLanguage: String` — setting this updates the internal `Locale` and the TTS engine language when initialized.

	- Methods:
		- `override fun onInit(status: Int)`
			- Arguments:
				- `status`: `Int` — initialization status provided by Android TTS.
			- Returns: `Unit`
			- Behavior: Sets `isInitialized` when `TextToSpeech.SUCCESS` and applies the current locale to the engine.

		- `fun speak(text: String)`
			- Arguments:
				- `text`: `String` — text to be spoken in the currently selected language.
			- Returns: `Unit`
			- Behavior: Ensures engine is initialized; sets language and requests speech via `TextToSpeech.speak(...)`.

		- `fun speakEnglish(text: String)`
			- Arguments:
				- `text`: `String` — text to be spoken in English specifically.
			- Returns: `Unit`
			- Behavior: Forces `Locale.ENGLISH` when speaking.

		- `fun speakInLanguage(text: String, languageName: String)`
			- Arguments:
				- `text`: `String` — text to speak.
				- `languageName`: `String` — UI language label (e.g., "Japanese").
			- Returns: `Unit`
			- Behavior: Maps `languageName` → `Locale` and speaks using that locale (with fallback to English if unsupported).

		- `fun stop()`
			- Arguments: none
			- Returns: `Unit`
			- Behavior: Stops ongoing speech.

		- `fun shutdown()`
			- Arguments: none
			- Returns: `Unit`
			- Behavior: Shuts down the TTS engine and clears internal references.

	- Companion object:
		- `private fun getLocaleForLanguage(languageName: String): Locale`
			- Arguments:
				- `languageName`: `String` — UI language label.
			- Returns: `Locale` — best-effort locale mapping.

- **`ObjectDetectorHelper` (file: `ObjectDetectionHelper.kt`)**
	- Constructor:
		- `ObjectDetectorHelper(
				 threshold: Float = THRESHOLD_DEFAULT,
				 maxResults: Int = MAX_RESULTS_DEFAULT,
				 currentDelegate: Int = DELEGATE_CPU,
				 currentModel: Int = MODEL_EFFICIENTDETV0,
				 runningMode: RunningMode = RunningMode.LIVE_STREAM,
				 context: Context,
				 objectDetectorListener: DetectorListener? = null
			)`
		- Arguments:
			- `threshold`: `Float` — score threshold for reported detections (0.0–1.0).
			- `maxResults`: `Int` — maximum number of detection results to return.
			- `currentDelegate`: `Int` — CPU or GPU delegate selection (use GPU only when allowed by threading model).
			- `currentModel`: `Int` — choice of bundled TFLite model (efficientdet variants, SSD MobileNet, etc.).
			- `runningMode`: `RunningMode` — determines whether results are delivered asynchronously via listener.
			- `context`: `Context` — Android `Context` for model loading.
			- `objectDetectorListener`: `DetectorListener?` — optional callback implementing `DetectorListener` to receive results or errors (required for `LIVE_STREAM`).

	- Methods:
		- `fun setupObjectDetector()`
			- Arguments: none
			- Returns: `Unit`
			- Behavior: Builds `BaseOptions` and `ObjectDetectorOptions` with selected model, delegate and running mode. If running in `LIVE_STREAM`, attaches a result listener and error listener that forward to `DetectorListener`.
			- Errors: catches `IllegalStateException`/`RuntimeException` and forwards user-facing messages via `objectDetectorListener?.onError(...)`.

		- `fun clearObjectDetector()`
			- Arguments: none
			- Returns: `Unit`
			- Behavior: Closes and clears the `ObjectDetector` instance.

		- `fun detectLivestreamFrame(imageProxy: ImageProxy)`
			- Arguments:
				- `imageProxy`: `ImageProxy` — a `CameraX` `ImageProxy` from the live analysis pipeline.
			- Returns: `Unit`
			- Behavior: Validates `runningMode` is `LIVE_STREAM`; copies RGBA bytes to a `Bitmap` buffer, manages rotation changes by reinitializing the detector if needed, converts to `MPImage`, and calls `detectAsync`.

		- `fun detectAsync(mpImage: MPImage, frameTime: Long)`
			- Arguments:
				- `mpImage`: `MPImage` — MediaPipe image wrapper.
				- `frameTime`: `Long` — timestamp in ms.
			- Returns: `Unit`
			- Behavior: Invokes `objectDetector?.detectAsync(...)`. Results are delivered to the helper's internal listener which calls `returnLivestreamResult`.

		- `private fun returnLivestreamResult(result: ObjectDetectorResult, input: MPImage)`
			- Arguments:
				- `result`: `ObjectDetectorResult` — detection result returned by MediaPipe.
				- `input`: `MPImage` — the input image used for inference.
			- Returns: `Unit`
			- Behavior: Wraps results into `ResultBundle` (includes inference time and input geometry) and calls `objectDetectorListener?.onResults(...)`.

		- `private fun returnLivestreamError(error: RuntimeException)`
			- Arguments:
				- `error`: `RuntimeException` — runtime error encountered during detection.
			- Returns: `Unit`
			- Behavior: Forwards error message and optional error code using `objectDetectorListener?.onError(...)`.

	- Types:
		- `data class ResultBundle`
			- Fields:
				- `results`: `List<ObjectDetectorResult>` — list of detections produced by the model for a single inference.
				- `inferenceTime`: `Long` — elapsed time in milliseconds for the inference.
				- `inputImageHeight`: `Int` — height (px) of the input image used for inference.
				- `inputImageWidth`: `Int` — width (px) of the input image used for inference.
				- `inputImageRotation`: `Int` — rotation degrees applied to the input image (default `0`).
			- Behavior: Simple data container used to pass detection results plus timing and geometry to callers.

		- `interface DetectorListener`
			- Methods:
				- `fun onError(error: String, errorCode: Int = OTHER_ERROR)`
					- Arguments:
						- `error`: `String` — human-readable error message.
						- `errorCode`: `Int` — optional numeric code (defaults to `OTHER_ERROR`).
					- Returns: `Unit`
					- Behavior: Called when the detector encounters an initialization or runtime error; implementations should handle user-facing reporting or recovery.

				- `fun onResults(resultBundle: ResultBundle)`
					- Arguments:
						- `resultBundle`: `ResultBundle` — the packaged detection results.
					- Returns: `Unit`
					- Behavior: Called when inference results are available (typically on the detector's result listener thread).

		- Companion object:
			- `DELEGATE_CPU`: `Int` — constant selecting CPU delegate.
			- `DELEGATE_GPU`: `Int` — constant selecting GPU delegate.
			- `MODEL_EFFICIENTDETV0`: `Int` — model identifier for `efficientdet-lite0.tflite`.
			- `MODEL_EFFICIENTDETV2`: `Int` — model identifier for `efficientdet-lite2.tflite`.
			- `MODEL_SSD_MOBILENETV2`: `Int` — model identifier for `ssd-mobilenet-v2.tflite`.
			- `MAX_RESULTS_DEFAULT`: `Int` — default maximum number of returned detections.
			- `THRESHOLD_DEFAULT`: `Float` — default score threshold for filtering detections.
			- `OTHER_ERROR`: `Int` — default non-GPU error code.
			- `GPU_ERROR`: `Int` — error code indicating GPU-specific failures.
			- `TAG`: `String` — log tag used by the helper for debugging.

- **`AppDatabase` (file: `Database.kt`)**
	- Constructor: none (abstract class instantiated via companion object factory)
	- Methods:
		- `abstract fun translationDao(): TranslationDao`
			- Arguments: none
			- Returns: `TranslationDao` — DAO providing access to saved translations.
			- Behavior: Abstract accessor implemented by Room; callers obtain DAO to run queries and mutations.

	- Companion object:
		- `fun getDatabase(context: Context): AppDatabase`
			- Arguments:
				- `context`: `Context` — application context used to create or retrieve the DB instance.
			- Returns: `AppDatabase` — a thread-safe singleton instance of the database.
			- Behavior: Lazily initializes the `AppDatabase` instance using double-checked locking. Uses `fallbackToDestructiveMigration()` to avoid migration crashes during development and returns the thread-safe singleton.

	- Types:
		- `@Entity data class SavedTranslation`
			- Fields:
				- `id: Long` — primary key, auto-generated by Room (`@PrimaryKey(autoGenerate = true)`).
				- `originalLabel: String` — the original detected label text (source language).
				- `translatedLabel: String` — the translated label saved with the image.
				- `imagePath: String` — absolute file path to the saved/cropped image stored in app internal storage.
				- `targetLanguage: String` — the language chosen when saving (UI label, e.g., "Spanish"); defaults to "English".
				- `timestamp: Long` — epoch milliseconds when the entry was created; auto-set to `System.currentTimeMillis()`.
			- Behavior: Room entity representing a persisted saved translation record.

		- `interface TranslationDao`
			- Methods:
				- `fun getAllTranslations(): Flow<List<SavedTranslation>>`
					- Arguments: none
					- Returns: `Flow<List<SavedTranslation>>` — cold flow of all translations ordered by `timestamp` descending.
					- Behavior: Emits the full translation history whenever the database is modified.

				- `suspend fun insertTranslation(translation: SavedTranslation): Long`
					- Arguments:
						- `translation`: `SavedTranslation` — entity to insert.
					- Returns: `Long` — row ID of the inserted translation.
					- Behavior: Inserts a new translation record and returns its auto-generated primary key.

				- `suspend fun deleteTranslation(translation: SavedTranslation)`
					- Arguments:
						- `translation`: `SavedTranslation` — entity to delete.
					- Returns: `Unit`
					- Behavior: Deletes the specified translation record from the database.

				- `suspend fun deleteAll()`
					- Arguments: none
					- Returns: `Unit`
					- Behavior: Clears all entries from the translations table.

**Screens**

- **`MainActivity` / `Screen` (navigation host)**: Defines the `Screen` sealed class and routes used by the app (`Camera`, `Favorites`, `Save`). Hosts the Compose `NavHost` and provides shared state like `TextToSpeechManager` and the currently selected language.

- **`CameraScreen`**: Primary live camera screen. Shows a camera preview, runs object detection on frames using `ObjectDetectorHelper`, overlays detection boxes with labels and confidence, translates detected labels via `TranslationManager`, and provides UI to tap a detected box to capture/crop the object and navigate to the Save screen. Also includes a language selector and manages model downloads/loading.

- **`FavoritesScreen`**: Lists saved translations from the app `Room` database. Each saved item shows the captured image, original and translated labels, timestamp, and action buttons to speak the translation, delete an entry, or export the image with the translation overlaid (saved to gallery).

- **`SaveScreen`**: UI for reviewing a captured/cropped object image and its translation. Allows the user to preview the image, play TTS for original/translated labels, and save the translation (persisting a `SavedTranslation` entry and storing the image to internal storage).

**How the pieces fit together**

- The camera pipeline (in `CameraScreen`) uses `ObjectDetectorHelper` to detect objects, then `TranslationManager` to translate the detected labels. TTS playback is managed by `TextToSpeechManager` and wired into the UI so users can hear original or translated labels.
- Saved translations are persisted via `AppDatabase` and surfaced in `FavoritesScreen` for review, speech, deletion, or export.

