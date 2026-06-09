package com.example.data

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class VideoClip(
    val id: String,
    val title: String,
    val durationMs: Long,
    val startMs: Long = 0, // start position on the timeline
    val clipStartOffsetMs: Long = 0, // trim start offset
    val speed: Float = 1.0f, // Speed Control (0.5x, 1.0x, 2.0x, 5.0x)
    val filterType: String = "None", // Color Grading filters: Cinematic, Warm, Cool, VHS, B&W
    val isNoiseReduced: Boolean = false, // Noise reduction state
    val isAudioExtracted: Boolean = false, // Separate audio from video state
    val volume: Float = 100f,
    val projectionStyle: String = "Normal" // "Normal", "Spherical", "Cylindrical"
)

@JsonClass(generateAdapter = true)
data class OverlayItem(
    val id: String,
    val text: String,
    val stickerEmoji: String = "", // empty if standard text
    val startMs: Long,
    val durationMs: Long,
    val animationType: String = "Fade", // Animated typography: Fade, Bounce, Glide, Glitch
    val scale: Float = 1.0f,
    val positionX: Float = 0.5f, // percentage of preview width
    val positionY: Float = 0.5f  // percentage of preview height
)

@JsonClass(generateAdapter = true)
data class AudioItem(
    val id: String,
    val title: String,
    val durationMs: Long,
    val startMs: Long,
    val volume: Float = 100f,
    val isExtracted: Boolean = false,
    val isNoiseReduced: Boolean = false // Audio/Voice Noise Reduction toggle
)

object DefaultAssets {
    val VIDEOS = listOf(
        VideoClip("vid_1", "سديم الفضاء الكوني 🌌", 10000),
        VideoClip("vid_2", "غروب شاطئ سينمائي 🌅", 15000),
        VideoClip("vid_3", "أضواء طوكيو الصاخبة 🌆", 12000),
        VideoClip("vid_4", "غابات الصنوبر الضبابية 🌲", 20000),
        VideoClip("vid_5", "أمواج نيون سائلة 🎨", 8000)
    )

    val MUSIC = listOf(
        AudioItem("mus_1", "نبضات إبداعية حماسية ⚡", 180000, 0, 70f),
        AudioItem("mus_2", "موسيقى البيانو الهادئة 🎹", 240000, 0, 60f),
        AudioItem("mus_3", "موجة السينثويف السريعة 🚀", 150000, 0, 80f)
    )

    val SFX = listOf(
        AudioItem("sfx_1", "صوت انتقال البرق ⚡", 1500, 0, 100f),
        AudioItem("sfx_2", "صوت تصفيق حار 👏👏", 3000, 0, 90f),
        AudioItem("sfx_3", "جرس تنبيه واجهة 🔔", 1000, 0, 85f)
    )

    val STICKERS = listOf(
        "✨", "💥", "🔥", "❤️", "🎥", "🎬", "🎵", "⭐", "💯", "🎈"
    )

    val TRANSITIONS = listOf(
        "None" to "بدون انتقال",
        "Fade" to "تلاشي سينمائي (Fade)",
        "Zoom" to "تكبير سريع (Zoom)",
        "Shake" to "اهتزاز الشاشة (Shake)",
        "Slide" to "انزلاق جانبي (Slide)"
    )

    val FILTERS = listOf(
        "None" to "الأصل",
        "Cinematic" to "ذهبي سينمائي (Cinematic)",
        "Warm" to "دافئ عتيق (Warm)",
        "Cool" to "بارد أزرق (Cool)",
        "VHS" to "سريالي ريترو (VHS)",
        "Monochrome" to "أبيض وأسود (Monochrome)"
    )

    val ANIMATIONS = listOf(
        "Fade" to "تلاشي هادئ",
        "Bounce" to "ارتداد قافز",
        "Glide" to "انزلاق تدريجي",
        "Glitch" to "تشويش خلل (Glitch)",
        "Orbit" to "دوران مداري (Orbit)",
        "SpinOrbit" to "دوران حول نفسه والمدار (Spin & Orbit)"
    )
}
