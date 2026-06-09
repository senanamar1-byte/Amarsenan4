package com.example.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class VideoEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = ProjectRepository(database.projectDao())

    // All projects from database
    val savedProjects: StateFlow<List<Project>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Current Project State
    private val _currentProject = MutableStateFlow<Project?>(null)
    val currentProject: StateFlow<Project?> = _currentProject.asStateFlow()

    // Timeline elements
    private val _clips = MutableStateFlow<List<VideoClip>>(emptyList())
    val clips: StateFlow<List<VideoClip>> = _clips.asStateFlow()

    private val _overlays = MutableStateFlow<List<OverlayItem>>(emptyList())
    val overlays: StateFlow<List<OverlayItem>> = _overlays.asStateFlow()

    private val _audios = MutableStateFlow<List<AudioItem>>(emptyList())
    val audios: StateFlow<List<AudioItem>> = _audios.asStateFlow()

    // Playback Sim State
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _totalDurationMs = MutableStateFlow(10000L)
    val totalDurationMs: StateFlow<Long> = _totalDurationMs.asStateFlow()

    // Active design settings
    private val _aspectRatio = MutableStateFlow("9:16") // "9:16", "16:9", "1:1"
    val aspectRatio: StateFlow<String> = _aspectRatio.asStateFlow()

    // User selection on timeline
    // Selected type: "clip", "overlay", "audio", "none"
    private val _selectedType = MutableStateFlow("none")
    val selectedType: StateFlow<String> = _selectedType.asStateFlow()

    private val _selectedId = MutableStateFlow("")
    val selectedId: StateFlow<String> = _selectedId.asStateFlow()

    // UI Toast or Status messages
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var playbackJob: Job? = null

    init {
        // Create an initial default cinematic project
        setupDefaultProject()
        startPlaybackTicker()
    }

    private fun setupDefaultProject() {
        viewModelScope.launch {
            val defaultProject = Project(
                id = 0, // transient, will save to create actual ID
                name = "مشروع المونتاج الأول 🎬",
                aspectRatio = "9:16",
                clips = listOf(
                    DefaultAssets.VIDEOS[0].copy(id = "c1", startMs = 0, durationMs = 6000),
                    DefaultAssets.VIDEOS[1].copy(id = "c2", startMs = 6000, durationMs = 8000)
                ),
                overlays = listOf(
                    OverlayItem("o1", "فضاء الإبداع والمونتاج", "", 1000, 4000, "Bounce", 1.2f, 0.5f, 0.35f),
                    OverlayItem("o2", "", "✨", 5000, 3000, "Fade", 1.5f, 0.5f, 0.6f)
                ),
                audios = listOf(
                    DefaultAssets.MUSIC[0].copy(id = "a1", startMs = 0, durationMs = 14000)
                )
            )
            loadProject(defaultProject)
        }
    }

    fun loadProject(project: Project) {
        _currentProject.value = project
        _aspectRatio.value = project.aspectRatio
        _clips.value = project.clips
        _overlays.value = project.overlays
        _audios.value = project.audios
        _playheadMs.value = 0L
        recalculateDuration()
        clearSelection()
        showStatus("تم تحميل المشروع: ${project.name}")
    }

    fun createNewProject(name: String, ratio: String) {
        val newProj = Project(
            id = 0,
            name = name.ifBlank { "مشروع جديد" },
            aspectRatio = ratio,
            clips = emptyList(),
            overlays = emptyList(),
            audios = emptyList()
        )
        loadProject(newProj)
    }

    fun saveCurrentProject() {
        viewModelScope.launch {
            val projectToSave = Project(
                id = _currentProject.value?.id ?: 0,
                name = _currentProject.value?.name ?: "مشروع مونتاج غير مسمى",
                aspectRatio = _aspectRatio.value,
                clips = _clips.value,
                overlays = _overlays.value,
                audios = _audios.value,
                lastUpdated = System.currentTimeMillis()
            )
            val id = repository.saveProject(projectToSave)
            _currentProject.value = projectToSave.copy(id = id)
            showStatus("تم حفظ التقدم والمسودة بنجاح! ✓")
        }
    }

    fun deleteProject(project: Project) {
        viewModelScope.launch {
            repository.deleteProject(project)
            if (_currentProject.value?.id == project.id) {
                setupDefaultProject()
            }
            showStatus("تم حذف المشروع بنجاح")
        }
    }

    // Set preview aspect ratio
    fun setAspectRatio(ratio: String) {
        _aspectRatio.value = ratio
        _currentProject.value = _currentProject.value?.copy(aspectRatio = ratio)
    }

    // Playback control
    fun togglePlay() {
        _isPlaying.value = !_isPlaying.value
    }

    fun play() {
        _isPlaying.value = true
    }

    fun pause() {
        _isPlaying.value = false
    }

    fun seekTo(positionMs: Long) {
        _playheadMs.value = positionMs.coerceIn(0L, _totalDurationMs.value)
    }

    private fun startPlaybackTicker() {
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (true) {
                delay(40)
                if (_isPlaying.value) {
                    val next = _playheadMs.value + 40
                    if (next >= _totalDurationMs.value) {
                        _playheadMs.value = 0L
                        _isPlaying.value = false
                    } else {
                        _playheadMs.value = next
                    }
                }
            }
        }
    }

    // Calculate total layout duration by the end of last clip/audio
    private fun recalculateDuration() {
        val lastClipEnd = _clips.value.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        val lastAudioEnd = _audios.value.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        val lastOverlayEnd = _overlays.value.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        
        val maxLen = maxOf(lastClipEnd, lastAudioEnd, lastOverlayEnd, 10000L) // Min 10000 ms
        _totalDurationMs.value = maxLen
    }

    // Asset Browser Adding Functions
    fun addClipToTimeline(templateClip: VideoClip) {
        val startPoint = _clips.value.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        val newClip = templateClip.copy(
            id = "clip_" + UUID.randomUUID().toString().take(6),
            startMs = startPoint
        )
        _clips.value = _clips.value + newClip
        recalculateDuration()
        selectItem("clip", newClip.id)
        showStatus("تمت إضافة كليب: ${newClip.title}")
    }

    fun addOverlayToTimeline(text: String, sticker: String = "") {
        val duration = 3000L
        val newOverlay = OverlayItem(
            id = "over_" + UUID.randomUUID().toString().take(6),
            text = text,
            stickerEmoji = sticker,
            startMs = _playheadMs.value,
            durationMs = duration
        )
        _overlays.value = _overlays.value + newOverlay
        recalculateDuration()
        selectItem("overlay", newOverlay.id)
        showStatus(if (sticker.isNotEmpty()) "تمت إضافة الملصق $sticker" else "تمت إضافة النص")
    }

    fun addAudioToTimeline(templateAudio: AudioItem) {
        val newAudio = templateAudio.copy(
            id = "aud_" + UUID.randomUUID().toString().take(6),
            startMs = _playheadMs.value
        )
        _audios.value = _audios.value + newAudio
        recalculateDuration()
        selectItem("audio", newAudio.id)
        showStatus("تمت إضافة الصوت: ${newAudio.title}")
    }

    // Selection helper
    fun selectItem(type: String, id: String) {
        _selectedType.value = type
        _selectedId.value = id
    }

    fun clearSelection() {
        _selectedType.value = "none"
        _selectedId.value = ""
    }

    // Cutting and Split tool (قص وقص التقسيم)
    fun splitClipAtPlayhead() {
        val playhead = _playheadMs.value
        // Find if a clip intersects the playhead
        val clipToSplit = _clips.value.find { playhead > it.startMs && playhead < (it.startMs + it.durationMs) }
        
        if (clipToSplit != null) {
            val splitOffset = playhead - clipToSplit.startMs
            val firstClipPart = clipToSplit.copy(
                id = clipToSplit.id + "_p1",
                durationMs = splitOffset
            )
            
            // Adjust the second part start point keeping same video crop logic
            val secondClipPart = clipToSplit.copy(
                id = "clip_" + UUID.randomUUID().toString().take(6),
                startMs = playhead,
                durationMs = clipToSplit.durationMs - splitOffset,
                clipStartOffsetMs = clipToSplit.clipStartOffsetMs + splitOffset
            )

            // Insert both parts into clips list replacing the original
            val updatedList = mutableListOf<VideoClip>()
            for (c in _clips.value) {
                if (c.id == clipToSplit.id) {
                    updatedList.add(firstClipPart)
                    updatedList.add(secondClipPart)
                } else {
                    updatedList.add(c)
                }
            }
            _clips.value = updatedList
            selectItem("clip", secondClipPart.id)
            recalculateDuration()
            showStatus("✂ تم تقسيم الكليب عند التوقيت المناسب!")
        } else {
            showStatus("⚠️ حرك مؤشر القراءة فوق كليب صالح لتقسيمه")
        }
    }

    // Trim start / end of selected clip
    fun trimSelectedClip(trimStartMs: Long, trimEndMs: Long) {
        if (_selectedType.value != "clip") return
        val currentId = _selectedId.value
        _clips.value = _clips.value.map { clip ->
            if (clip.id == currentId) {
                // Resize clip and shift subsequent ones
                clip.copy(
                    clipStartOffsetMs = clip.clipStartOffsetMs + trimStartMs,
                    durationMs = (clip.durationMs - trimStartMs - trimEndMs).coerceAtLeast(1000L)
                )
            } else {
                clip
            }
        }
        adjustClipTimelines()
        recalculateDuration()
    }

    // Ensure all adjacent video clips match back-to-back perfectly so there's no dark gaps!
    private fun adjustClipTimelines() {
        var runningTime = 0L
        _clips.value = _clips.value.sortedBy { it.startMs }.map { clip ->
            val adjusted = clip.copy(startMs = runningTime)
            runningTime += adjusted.durationMs
            adjusted
        }
    }

    // Speed controls (تسريع وتبطئة)
    fun updateSelectedClipSpeed(multiplier: Float) {
        if (_selectedType.value != "clip") return
        val currentId = _selectedId.value
        _clips.value = _clips.value.map { clip ->
            if (clip.id == currentId) {
                // When we speed up, the duration shrinks in relative timeline
                val originalDuration = clip.durationMs
                val oldSpeed = clip.speed
                val realSpeedBasis = originalDuration * oldSpeed
                val newDuration = (realSpeedBasis / multiplier).toLong().coerceAtLeast(500L)
                clip.copy(speed = multiplier, durationMs = newDuration)
            } else {
                clip
            }
        }
        adjustClipTimelines()
        recalculateDuration()
        showStatus("⚡ تم تعديل السرعة إلى: ${multiplier}x")
    }

    // Color grading filters
    fun updateSelectedClipFilter(filterType: String) {
        if (_selectedType.value != "clip") return
        val currentId = _selectedId.value
        _clips.value = _clips.value.map { clip ->
            if (clip.id == currentId) {
                clip.copy(filterType = filterType)
            } else {
                clip
            }
        }
        showStatus("🎨 تم تطبيق فلتر ألوان: $filterType")
    }

    // Update 3D Projection Shape style (Normal, Spherical, Cylindrical)
    fun updateSelectedClipShape(shape: String) {
        if (_selectedType.value != "clip") return
        val currentId = _selectedId.value
        _clips.value = _clips.value.map { clip ->
            if (clip.id == currentId) {
                clip.copy(projectionStyle = shape)
            } else {
                clip
            }
        }
        showStatus("🔮 تم تغيير شكل العرض ثلاثي الأبعاد إلى: " + when(shape) {
            "Spherical" -> "شكل كروي"
            "Cylindrical" -> "شكل أسطواني"
            else -> "مسطح عادي"
        })
    }

    // Noise Reduction (خافض الضوضاء والتصفية بضغطة زر)
    fun toggleSelectedClipNoiseReduction() {
        if (_selectedType.value == "clip") {
            val currentId = _selectedId.value
            _clips.value = _clips.value.map { clip ->
                if (clip.id == currentId) {
                    val nextState = !clip.isNoiseReduced
                    showStatus(if (nextState) "🎙️ تم تشغيل تصفية وخافض الضوضاء!" else "تم إيقاف خافض الضوضاء")
                    clip.copy(isNoiseReduced = nextState)
                } else clip
            }
        } else if (_selectedType.value == "audio") {
            val currentId = _selectedId.value
            _audios.value = _audios.value.map { audio ->
                if (audio.id == currentId) {
                    val nextState = !audio.isNoiseReduced
                    showStatus(if (nextState) "🎙️ تم تصفية ضوضاء التسجيل المختار" else "تم إيقاف تصفية الضوضاء للصوت")
                    audio.copy(isNoiseReduced = nextState)
                } else audio
            }
        }
    }

    // Extract Audio from Video Clip (فصل واستخراج مسار الصوت)
    fun extractAudioFromSelectedClip() {
        if (_selectedType.value != "clip") return
        val currentId = _selectedId.value
        val clip = _clips.value.find { it.id == currentId } ?: return
        
        if (clip.isAudioExtracted) {
            showStatus("⚠️ الصوت مستخرج بالفعل لهذا الكليب")
            return
        }

        // Mark clip audio extracted
        _clips.value = _clips.value.map {
            if (it.id == currentId) it.copy(isAudioExtracted = true, volume = 0f) else it
        }

        // Add to audio timeline
        val extractedAudio = AudioItem(
            id = "aud_ext_" + UUID.randomUUID().toString().take(6),
            title = "صوت مستخرج: " + clip.title,
            durationMs = clip.durationMs,
            startMs = clip.startMs,
            isExtracted = true
        )
        _audios.value = _audios.value + extractedAudio
        recalculateDuration()
        showStatus("🎵 تم فصل واستخراج صوت الكليب إلى مسار مستقل!")
    }

    // Edit Typography & Sticker parameters
    fun updateSelectedOverlayText(newText: String) {
        if (_selectedType.value != "overlay") return
        val currentId = _selectedId.value
        _overlays.value = _overlays.value.map {
            if (it.id == currentId) it.copy(text = newText) else it
        }
    }

    fun updateSelectedOverlayAnimation(anim: String) {
        if (_selectedType.value != "overlay") return
        val currentId = _selectedId.value
        _overlays.value = _overlays.value.map {
            if (it.id == currentId) it.copy(animationType = anim) else it
        }
        showStatus("💫 تم تغيير تأثير ظهور النص إلى: $anim")
    }

    fun moveSelectedOverlay(dx: Float, dy: Float) {
        if (_selectedType.value != "overlay") return
        val currentId = _selectedId.value
        _overlays.value = _overlays.value.map {
            if (it.id == currentId) {
                it.copy(
                    positionX = (it.positionX + dx).coerceIn(0.1f, 0.9f),
                    positionY = (it.positionY + dy).coerceIn(0.1f, 0.9f)
                )
            } else it
        }
    }

    // Delete Timeline Item
    fun deleteSelectedItem() {
        val type = _selectedType.value
        val id = _selectedId.value
        if (type == "none" || id.isEmpty()) return

        when (type) {
            "clip" -> {
                _clips.value = _clips.value.filter { it.id != id }
                adjustClipTimelines()
            }
            "overlay" -> {
                _overlays.value = _overlays.value.filter { it.id != id }
            }
            "audio" -> {
                _audios.value = _audios.value.filter { it.id != id }
            }
        }
        clearSelection()
        recalculateDuration()
        showStatus("🗑 تم حذف العنصر المختار من خط التحرير")
    }

    // Shift item on timeline forward/backward (for overlays and independent audios)
    fun shiftItemStartMs(shiftMs: Long) {
        val type = _selectedType.value
        val id = _selectedId.value
        if (type == "none" || id.isEmpty()) return

        when (type) {
            "overlay" -> {
                _overlays.value = _overlays.value.map {
                    if (it.id == id) {
                        val newStart = (it.startMs + shiftMs).coerceAtLeast(0L)
                        it.copy(startMs = newStart)
                    } else it
                }
            }
            "audio" -> {
                _audios.value = _audios.value.map {
                    if (it.id == id) {
                        val newStart = (it.startMs + shiftMs).coerceAtLeast(0L)
                        it.copy(startMs = newStart)
                    } else it
                }
            }
        }
        recalculateDuration()
    }

    // Helper notifications helper
    fun showStatus(msg: String) {
        _statusMessage.value = msg
        viewModelScope.launch {
            delay(3000)
            if (_statusMessage.value == msg) {
                _statusMessage.value = null
            }
        }
    }

    fun updateProjectName(newName: String) {
        val current = _currentProject.value ?: return
        val updated = current.copy(name = newName.ifBlank { "مشروع مونتاج غير مسمى" })
        _currentProject.value = updated
    }
}
