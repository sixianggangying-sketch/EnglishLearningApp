package com.example.englishlearning

import android.content.Context
import android.graphics.Rect
import com.google.mlkit.vision.text.Text as MlKitText
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

/** Translation and bilingual OCR domain services. UI code must call these APIs, not own engine details. */
private val offlinePhrases = mapOf(
    "hello" to "你好", "hi" to "嗨／你好", "good morning" to "早上好", "good afternoon" to "下午好",
    "good evening" to "晚上好", "good night" to "晚安", "goodbye" to "再见", "bye" to "再见",
    "thank you" to "谢谢你", "thanks" to "谢谢", "you're welcome" to "不客气", "please" to "请",
    "sorry" to "对不起", "excuse me" to "打扰一下／不好意思", "yes" to "是的", "no" to "不／不是",
    "okay" to "好的", "ok" to "好的", "how are you" to "你好吗？", "i am fine" to "我很好",
    "what is your name" to "你叫什么名字？", "my name is" to "我的名字是", "nice to meet you" to "很高兴认识你",
    "where are you from" to "你来自哪里？", "i am from china" to "我来自中国", "i don't understand" to "我不明白",
    "do you speak english" to "你会说英语吗？", "could you help me" to "你能帮帮我吗？", "how much is it" to "这个多少钱？",
    "where is the bathroom" to "洗手间在哪里？", "where is the toilet" to "厕所在哪里？", "i need help" to "我需要帮助",
    "call the police" to "请报警", "i would like water" to "我想要水", "water" to "水", "food" to "食物",
    "rice" to "米饭", "coffee" to "咖啡", "tea" to "茶", "restaurant" to "餐厅", "hotel" to "酒店",
    "airport" to "机场", "train station" to "火车站", "bus" to "公交车", "taxi" to "出租车",
    "ticket" to "票／车票", "today" to "今天", "tomorrow" to "明天", "yesterday" to "昨天",
    "now" to "现在", "later" to "稍后", "one" to "一", "two" to "二", "three" to "三",
    "four" to "四", "five" to "五", "six" to "六", "seven" to "七", "eight" to "八",
    "nine" to "九", "ten" to "十", "i need a doctor" to "我需要医生",
    "i need a taxi" to "我需要一辆出租车", "i have a reservation" to "我有预订",
    "please speak slowly" to "请说慢一点", "please say that again" to "请再说一遍",
    "i am lost" to "我迷路了", "where can i buy this" to "我在哪里可以买到这个",
    "can i pay by card" to "我可以刷卡吗？", "check please" to "请结账",
    "the bill please" to "请给我账单", "no spicy food" to "不要辣的食物",
    "i am allergic to" to "我对……过敏", "where is the nearest hospital" to "最近的医院在哪里？",
    "where is the nearest pharmacy" to "最近的药店在哪里？", "i would like a bottle of water" to "我想要一瓶水",
    "could you help me" to "你能帮帮我吗？", "i don't understand" to "我不明白",
    "do you speak chinese" to "你会说中文吗？", "do you speak english" to "你会说英语吗？",
    "what time is it" to "现在几点了？", "what time does it open" to "几点开门？",
    "what time does it close" to "几点关门？", "how do i get to the airport" to "去机场怎么走？",
    "please take me to this address" to "请带我去这个地址",
    "can you call a taxi" to "你能帮我叫出租车吗？", "i would like to check in" to "我想办理入住",
    "i would like to check out" to "我想办理退房", "is breakfast included" to "包含早餐吗？",
    "can i see the menu" to "我可以看一下菜单吗？", "i am vegetarian" to "我是素食者",
    "i don't eat pork" to "我不吃猪肉", "i don't eat beef" to "我不吃牛肉",
    "i need some help" to "我需要一些帮助", "please call an ambulance" to "请叫救护车",
    "please call the police" to "请报警", "where is the exit" to "出口在哪里？",
    "where is the restroom" to "洗手间在哪里？", "where is the nearest restroom" to "最近的洗手间在哪里？", "i need a charger" to "我需要充电器", "how much is this" to "这个多少钱？",
    "can you give me a receipt" to "可以给我收据吗？", "i lost my passport" to "我的护照丢了",
    "where is gate number" to "登机口在哪里？", "my flight is delayed" to "我的航班延误了",
    "i missed my flight" to "我错过航班了", "where can i collect my luggage" to "在哪里取行李？",
    "my luggage is missing" to "我的行李不见了", "i have excess baggage" to "我的行李超重了",
    "can i change my room" to "我可以换房间吗？", "the air conditioner doesn't work" to "空调坏了",
    "there is no hot water" to "没有热水", "the room is too noisy" to "房间太吵了",
    "could i have another towel" to "可以再给我一条毛巾吗？", "i have a food allergy" to "我有食物过敏",
    "does this contain peanuts" to "这个含有花生吗？", "i cannot eat seafood" to "我不能吃海鲜",
    "i would like it without ice" to "我想要不加冰的", "can i have the bill" to "可以给我账单吗？",
    "keep the change" to "不用找零了", "where is the nearest atm" to "最近的自动取款机在哪里？",
    "i need to exchange money" to "我需要兑换货币", "i have lost my phone" to "我的手机丢了",
    "please write it down" to "请把它写下来", "could you show me on the map" to "你能在地图上指给我看吗？",
    "i need an interpreter" to "我需要一名口译员", "please wait a moment" to "请稍等一下",
    "i" to "我", "you" to "你／你们", "he" to "他", "she" to "她",
    "we" to "我们", "they" to "他们", "this" to "这个", "that" to "那个", "good" to "好的／不错的",
    "bad" to "差的／不好的", "big" to "大的", "small" to "小的", "hot" to "热的", "cold" to "冷的",
    "happy" to "开心的", "sad" to "难过的", "love" to "爱", "like" to "喜欢", "eat" to "吃",
    "drink" to "喝", "go" to "去", "come" to "来", "work" to "工作", "home" to "家", "family" to "家人／家庭",
    "friend" to "朋友", "today is a good day" to "今天是美好的一天。", "i love you" to "我爱你。"
)
private val offlineChinesePhrases = mapOf(
    "你好" to "Hello", "您好" to "Hello", "早上好" to "Good morning", "下午好" to "Good afternoon",
    "晚上好" to "Good evening", "晚安" to "Good night", "再见" to "Goodbye", "谢谢" to "Thank you",
    "谢谢你" to "Thank you", "不客气" to "You're welcome", "对不起" to "I'm sorry", "不好意思" to "Excuse me",
    "请" to "Please", "好的" to "Okay", "是的" to "Yes", "不是" to "No", "你好吗" to "How are you?",
    "我很好" to "I am fine", "你叫什么名字" to "What is your name?", "很高兴认识你" to "Nice to meet you",
    "我来自中国" to "I am from China", "我不明白" to "I don't understand", "你会说英语吗" to "Do you speak English?",
    "你能帮帮我吗" to "Could you help me?", "这个多少钱" to "How much is it?", "洗手间在哪里" to "Where is the bathroom?",
    "我需要帮助" to "I need help", "请报警" to "Call the police", "水" to "Water", "米饭" to "Rice",
    "咖啡" to "Coffee", "茶" to "Tea", "餐厅" to "Restaurant", "酒店" to "Hotel", "机场" to "Airport",
    "火车站" to "Train station", "公交车" to "Bus", "出租车" to "Taxi", "今天" to "Today", "明天" to "Tomorrow",
    "昨天" to "Yesterday", "现在" to "Now", "稍后" to "Later", "我" to "I", "你" to "You", "我们" to "We",
    "朋友" to "Friend", "家人" to "Family", "我爱你" to "I love you",
    "我想去机场" to "I want to go to the airport", "我想去酒店" to "I want to go to the hotel",
    "最近的医院在哪里" to "Where is the nearest hospital?", "最近的药店在哪里" to "Where is the nearest pharmacy?",
    "我需要医生" to "I need a doctor", "请叫救护车" to "Please call an ambulance",
    "请叫出租车" to "Please call a taxi", "请带我去这个地址" to "Please take me to this address",
    "我想办理入住" to "I would like to check in", "我想办理退房" to "I would like to check out",
    "包含早餐吗" to "Is breakfast included?", "我不吃猪肉" to "I don't eat pork",
    "我不吃牛肉" to "I don't eat beef", "我是素食者" to "I am vegetarian",
    "我听不懂" to "I don't understand", "你能再说一遍吗" to "Could you say that again?",
    "你能说慢一点吗" to "Could you speak more slowly?", "你会说中文吗" to "Do you speak Chinese?",
    "你会说英语吗" to "Do you speak English?", "现在几点了" to "What time is it?",
    "几点开门" to "What time does it open?", "几点关门" to "What time does it close?",
    "出口在哪里" to "Where is the exit?", "最近的洗手间在哪里" to "Where is the nearest restroom?", "我需要充电器" to "I need a charger", "我丢了护照" to "I lost my passport",
    "可以给我收据吗" to "Can you give me a receipt?", "今天是美好的一天" to "Today is a good day",
    "我的航班延误了" to "My flight is delayed", "我错过航班了" to "I missed my flight",
    "我的行李不见了" to "My luggage is missing", "我想换房间" to "I would like to change rooms",
    "空调坏了" to "The air conditioner doesn't work", "没有热水" to "There is no hot water",
    "房间太吵了" to "The room is too noisy", "可以再给我一条毛巾吗" to "Could I have another towel?",
    "这个含有花生吗" to "Does this contain peanuts?", "我不能吃海鲜" to "I cannot eat seafood",
    "我对花生过敏" to "I am allergic to peanuts", "我对海鲜过敏" to "I am allergic to seafood",
    "我想要不加冰的" to "I would like it without ice", "不用找零了" to "Keep the change",
    "最近的自动取款机在哪里" to "Where is the nearest ATM?", "我需要兑换货币" to "I need to exchange money",
    "我的手机丢了" to "I have lost my phone", "请把它写下来" to "Please write it down",
    "你能在地图上指给我看吗" to "Could you show me on the map?", "我需要一名口译员" to "I need an interpreter",
    "请稍等一下" to "Please wait a moment"
)

private data class OcrLineCandidate(val text: String, val bounds: Rect?, val score: Int)

/** Merge the two on-device OCR passes by spatial line position instead of discarding one language. */
internal fun mergeBilingualOcr(latin: MlKitText, chinese: MlKitText): String {
    fun candidates(result: MlKitText): List<OcrLineCandidate> = result.textBlocks.flatMap { block ->
        block.lines.map { line ->
            val value = line.text.trim()
            val cjk = value.count { it.code in 0x4E00..0x9FFF }
            val latinLetters = value.count { it in 'A'..'Z' || it in 'a'..'z' }
            val digits = value.count { it.isDigit() }
            val useful = cjk + latinLetters + digits
            OcrLineCandidate(value, line.boundingBox, useful * 3 + minOf(value.length, 40))
        }
    }.filter { it.text.isNotBlank() }

    val merged = mutableListOf<OcrLineCandidate>()
    (candidates(latin) + candidates(chinese)).forEach { candidate ->
        val duplicateIndex = merged.indexOfFirst { existing ->
            val a = existing.bounds
            val b = candidate.bounds
            if (a != null && b != null) {
                val intersection = Rect(a)
                val overlaps = intersection.intersect(b)
                val intersectionArea = if (overlaps) intersection.width() * intersection.height() else 0
                val smallerArea = minOf(a.width() * a.height(), b.width() * b.height()).coerceAtLeast(1)
                intersectionArea.toFloat() / smallerArea >= 0.45f
            } else {
                existing.text.equals(candidate.text, ignoreCase = true)
            }
        }
        if (duplicateIndex < 0) {
            merged += candidate
        } else if (candidate.score > merged[duplicateIndex].score) {
            merged[duplicateIndex] = candidate
        }
    }
    return merged.sortedWith(
        compareBy<OcrLineCandidate> { it.bounds?.top ?: Int.MAX_VALUE }
            .thenBy { it.bounds?.left ?: Int.MAX_VALUE }
    ).joinToString("\n") { it.text }
}

internal fun createOnDeviceTranslator(input: String): Translator {
    val direction = detectTranslationDirection(input)
    val sourceLanguage = if (direction == TranslationDirection.CHINESE_TO_ENGLISH)
        TranslateLanguage.CHINESE else TranslateLanguage.ENGLISH
    val targetLanguage = if (direction == TranslationDirection.CHINESE_TO_ENGLISH)
        TranslateLanguage.ENGLISH else TranslateLanguage.CHINESE
    val options = TranslatorOptions.Builder()
        .setSourceLanguage(sourceLanguage)
        .setTargetLanguage(targetLanguage)
        .build()
    return Translation.getClient(options)
}

internal fun areBothTranslationDirectionsReady(englishToChineseReady: Boolean, chineseToEnglishReady: Boolean): Boolean =
    englishToChineseReady && chineseToEnglishReady

internal fun isOfflineTranslationReady(context: Context): Boolean {
    val preferences = context.applicationContext.getSharedPreferences("translation_settings", Context.MODE_PRIVATE)
    return areBothTranslationDirectionsReady(
        preferences.getBoolean("model_ready_en_to_zh", false),
        preferences.getBoolean("model_ready_zh_to_en", false)
    )
}

internal fun saveTranslationModelReady(context: Context, input: String) {
    val key = if (detectTranslationDirection(input) == TranslationDirection.CHINESE_TO_ENGLISH) {
        "model_ready_zh_to_en"
    } else {
        "model_ready_en_to_zh"
    }
    context.applicationContext.getSharedPreferences("translation_settings", Context.MODE_PRIVATE)
        .edit().putBoolean(key, true).apply()
}

private fun saveAllTranslationModelsReady(context: Context) {
    context.applicationContext.getSharedPreferences("translation_settings", Context.MODE_PRIVATE)
        .edit()
        .putBoolean("model_ready_en_to_zh", true)
        .putBoolean("model_ready_zh_to_en", true)
        .apply()
}

internal fun prepareOfflineTranslation(context: Context, onComplete: (Boolean, Exception?) -> Unit) {
    // ML Kit maintains separate language-pair models. Prepare both directions before
    // advertising the app as fully available for offline Chinese/English translation.
    val translators = mutableListOf<Translator>()
    try {
        translators += createOnDeviceTranslator("Hello")
        translators += createOnDeviceTranslator("你好")
    } catch (error: Exception) {
        translators.forEach { translator -> runCatching { translator.close() } }
        onComplete(false, error)
        return
    }

    val completion = TranslationCompletionGate()
    fun finish(success: Boolean, error: Exception?) {
        if (!completion.tryComplete()) return
        translators.forEach { translator ->
            try {
                translator.close()
            } catch (_: Exception) {
                // Cleanup failure must not suppress the terminal callback.
            }
        }
        onComplete(success, error)
    }

    fun downloadNext(index: Int) {
        if (index >= translators.size) {
            try {
                saveAllTranslationModelsReady(context)
                finish(true, null)
            } catch (error: Exception) {
                finish(false, error)
            }
            return
        }
        try {
            val conditions = DownloadConditions.Builder().requireWifi().build()
            translators[index].downloadModelIfNeeded(conditions)
                .addOnSuccessListener { downloadNext(index + 1) }
                .addOnFailureListener { error -> finish(false, error) }
        } catch (error: Exception) {
            finish(false, error)
        }
    }

    downloadNext(0)
}

internal class TranslationCompletionGate {
    private val completed = java.util.concurrent.atomic.AtomicBoolean(false)

    fun tryComplete(): Boolean = completed.compareAndSet(false, true)
}

internal fun translateOnDevice(
    context: Context,
    input: String,
    onComplete: (String?, Exception?) -> Unit
) {
    val translator = try {
        createOnDeviceTranslator(input)
    } catch (error: Exception) {
        onComplete(null, error)
        return
    }
    val completion = TranslationCompletionGate()
    fun finish(result: String?, error: Exception?) {
        if (!completion.tryComplete()) return
        try {
            translator.close()
        } catch (_: Exception) {
            // Cleanup failure must not suppress the translation result callback.
        }
        onComplete(result, error)
    }
    try {
        val conditions = DownloadConditions.Builder().requireWifi().build()
        translator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                try {
                    translator.translate(input)
                        .addOnSuccessListener { result ->
                            try {
                                saveTranslationModelReady(context, input)
                                finish(result, null)
                            } catch (error: Exception) {
                                finish(null, error)
                            }
                        }
                        .addOnFailureListener { error -> finish(null, error) }
                } catch (error: Exception) {
                    finish(null, error)
                }
            }
            .addOnFailureListener { error -> finish(null, error) }
    } catch (error: Exception) {
        finish(null, error)
    }
}

/** A voice result is suitable for conversation history only when it is a complete translation. */
internal data class VoiceTranslationResolution(
    val text: String,
    val sourceDescription: String,
    val poweredByGoogle: Boolean,
    val usableForHistory: Boolean
)

internal fun resolveVoiceTranslation(
    onlineResult: String?,
    offlineResult: Pair<String, String>
): VoiceTranslationResolution {
    val onlineText = onlineResult?.trim()?.takeIf { it.isNotEmpty() }
    val selectedText = onlineText ?: offlineResult.first
    return VoiceTranslationResolution(
        text = selectedText,
        sourceDescription = if (onlineText != null) "Google ML Kit 设备端翻译" else offlineResult.second,
        poweredByGoogle = onlineText != null,
        usableForHistory = isUsableVoiceTranslation(selectedText)
    )
}

/** Prefer the first non-blank OCR result, falling back to the secondary recognizer when needed. */
internal fun resolveOcrFallback(primaryText: String?, secondaryText: String?): String? =
    primaryText?.trim()?.takeIf { it.isNotEmpty() }
        ?: secondaryText?.trim()?.takeIf { it.isNotEmpty() }

/** Guards asynchronous translation/OCR callbacks against stale requests and disposed screens. */
internal class TranslationRequestTracker {
    private val generation = java.util.concurrent.atomic.AtomicInteger(0)
    private val active = java.util.concurrent.atomic.AtomicBoolean(true)
    fun begin(): Int = generation.incrementAndGet()
    fun invalidate(): Int = generation.incrementAndGet()
    fun isCurrent(request: Int): Boolean = active.get() && generation.get() == request
    fun isActive(): Boolean = active.get()
    fun close() { active.set(false); generation.incrementAndGet() }
}

/** Invalidates both pending OCR and translation work when a new capture session takes ownership. */
internal fun invalidatePhotoTranslationWork(
    recognitionTracker: TranslationRequestTracker,
    translationTracker: TranslationRequestTracker
) {
    recognitionTracker.invalidate()
    translationTracker.invalidate()
}

/** A successful ML Kit task can still return blank text; treat that as no translation. */
internal fun normalizeOnlineTranslationResult(result: String?): String? =
    result?.trim()?.takeIf { it.isNotEmpty() }

internal fun isUsableVoiceTranslation(value: String): Boolean {
    val clean = value.trim()
    if (clean.isEmpty() || clean.startsWith("暂未") || clean.startsWith("未收录")) return false
    // Bracketed tokens are untranslated English words from the offline word-by-word fallback.
    return !Regex("\\[[^\\]]+\\]").containsMatchIn(clean)
}

internal fun translateOffline(input: String): Pair<String, String> {
    val clean = input.trim()
    if (clean.isEmpty()) return "" to "请输入要翻译的内容。"
    val isChinese = clean.any { it.code in 0x4E00..0x9FFF }
    val normalized = clean.lowercase().trim().replace(Regex("\\s+"), " ")
        .trimEnd('.', '!', '?', '。', '！', '？', ',', '，', ';', '；')
    if (isChinese) {
        val compactChinese = normalized.filterNot { it.isWhitespace() || it in "，。！？、；：,.!?;:" }
        val exact = offlineChinesePhrases.entries.firstOrNull { compactChinese == it.key.filterNot { character -> character.isWhitespace() } }
        if (exact != null) return exact.value to "离线常用表达"
        return "暂未收录这句话" to "当前离线词库主要覆盖常用问候、旅游和生活短语。"
    }
    val exact = offlinePhrases[normalized]
    if (exact != null) return exact to "离线常用表达"
    val words = Regex("[A-Za-z']+|[^A-Za-z']+").findAll(clean).map { it.value }.toList()
    val translated = words.joinToString("") { token ->
        if (token.firstOrNull()?.isLetter() == true) offlinePhrases[token.lowercase()] ?: "[$token]" else token
    }
    return if (translated != clean) translated to "离线逐词参考（方括号内为词库未收录内容，语序和语法可能不准确）"
    else "暂未收录这句话" to "当前离线词库主要覆盖常用问候、旅游和生活短语。"
}

