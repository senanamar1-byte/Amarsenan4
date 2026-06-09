package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.data.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI

/**
 * A highly visual, simplified Arabic-first Slideshow & Photo Video Maker.
 * Allows users to:
 * 1. Assemble gorgeous videos from stylized photo scenes (🌌, 🌅, 🌲, 🌊, 🎨, etc.).
 * 2. Assign photo movement transformations: Fade, Zoom-In, Left-Slide, Spin / Rotate.
 * 3. Write customized overlay captions with entry animation presets (Bounce, typewriter, Fade).
 * 4. Choose high-quality synthetic background audio and apply filters.
 * 5. Manage draft projects securely in the local Room database.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    onBack: (() -> Unit)? = null,
    viewModel: VideoEditorViewModel = viewModel()
) {
    val currentProject by viewModel.currentProject.collectAsState()
    val clips by viewModel.clips.collectAsState()
    val overlays by viewModel.overlays.collectAsState()
    val audios by viewModel.audios.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playheadMs by viewModel.playheadMs.collectAsState()
    val totalDurationMs by viewModel.totalDurationMs.collectAsState()
    val aspectRatio by viewModel.aspectRatio.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val selectedId by viewModel.selectedId.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val savedProjects by viewModel.savedProjects.collectAsState()

    var showExportDialog by remember { mutableStateOf(false) }
    var showProjectsDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0.0f) }
    var newProjectName by remember { mutableStateOf("") }
    var newProjectRatio by remember { mutableStateOf("9:16") }

    var activeTab by remember { mutableStateOf(0) } // 0: Slides, 1: Text, 2: Audio, 3: Drafts
    val scope = rememberCoroutineScope()

    // Android Local Audio File selector launcher
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val rawName = uri.lastPathSegment ?: "ملف صوتي محلي"
            val cleanName = rawName.substringAfterLast("/").substringAfterLast(":")
            viewModel.addAudioToTimeline(
                AudioItem(
                    id = "local_" + java.util.UUID.randomUUID().toString().take(6),
                    title = "📱 " + cleanName,
                    durationMs = 120000L,
                    startMs = playheadMs
                )
            )
            viewModel.showStatus("✓ تم استيراد الصوت من الهاتف")
        }
    }

    // Status snackbar system
    LaunchedEffect(statusMessage) {
        // Automatically handled by viewmodel trigger
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = DarkSlateBg,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🎬 مُبدِع المونتاج",
                            color = PureWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GlowCyan.copy(alpha = 0.15f),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "صانع فيديو الصور",
                                color = GlowCyan,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                actions = {
                    // New Project Button
                    IconButton(
                        onClick = { showNewProjectDialog = true },
                        modifier = Modifier.testTag("action_new_project")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "مشروع جديد", tint = GlowCyan)
                    }
                    
                    // Library Drafts Button
                    IconButton(
                        onClick = { showProjectsDialog = true },
                        modifier = Modifier.testTag("action_open_drafts")
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = "مسوداتي", tint = ActiveGold)
                    }

                    // Save Draft Icon
                    IconButton(
                        onClick = { viewModel.saveCurrentProject() },
                        modifier = Modifier.testTag("action_save")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "حفظ المسودة", tint = PureWhite)
                    }

                    // Export Video Button
                    Button(
                        onClick = {
                            exportProgress = 0f
                            showExportDialog = true
                            scope.launch {
                                while (exportProgress < 1.0f) {
                                    delay(120)
                                    exportProgress += 0.05f
                                }
                                exportProgress = 1.0f
                                viewModel.showStatus("✓ تم تصدير فيديو المونتاج بنجاح لمعرض الهاتف!")
                                delay(1200)
                                showExportDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlowCyan, contentColor = DarkSlateBg),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("action_export"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Done,
                            contentDescription = "تصدير",
                            modifier = Modifier.size(16.dp),
                            tint = DarkSlateBg
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "تصدير", fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = StudioSurface,
                    titleContentColor = PureWhite
                )
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(DarkSlateBg)
        ) {
            val isTablet = maxWidth > 650.dp
            val screenWidth = maxWidth

            if (isTablet) {
                // Wide horizontal split for tablets or ChromeOS viewport
                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Pane: Video Preview Monitor & playhead
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        VideoMonitorBox(
                            aspectRatio = aspectRatio,
                            clips = clips,
                            overlays = overlays,
                            isPlaying = isPlaying,
                            playheadMs = playheadMs,
                            totalDurationMs = totalDurationMs,
                            onPlayToggle = { viewModel.togglePlay() },
                            onSeek = { viewModel.seekTo(it) }
                        )
                    }

                    // Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(StudioSurfaceVariant)
                    )

                    // Right Pane: Tabs and Slides parameters
                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .background(StudioSurface)
                    ) {
                        TabSelectionHeader(activeTab = activeTab, onTabChanged = { activeTab = it })
                        ControlDeckWidget(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            clips = clips,
                            overlays = overlays,
                            audios = audios,
                            selectedType = selectedType,
                            selectedId = selectedId,
                            savedProjects = savedProjects,
                            onLoadProj = { viewModel.loadProject(it) },
                            onDeleteProj = { viewModel.deleteProject(it) },
                            onLaunchLocalAudioPicker = { audioPickerLauncher.launch("audio/*") }
                        )
                    }
                }
            } else {
                // Standard Smartphone Vertical Layout: Screen Preview on top, controls deck below
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VideoMonitorBox(
                            aspectRatio = aspectRatio,
                            clips = clips,
                            overlays = overlays,
                            isPlaying = isPlaying,
                            playheadMs = playheadMs,
                            totalDurationMs = totalDurationMs,
                            onPlayToggle = { viewModel.togglePlay() },
                            onSeek = { viewModel.seekTo(it) }
                        )
                    }

                    // Bottom Panel containing editing workflows
                    Column(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxWidth()
                            .shadow(12.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                            .background(StudioSurface)
                    ) {
                        TabSelectionHeader(activeTab = activeTab, onTabChanged = { activeTab = it })
                        ControlDeckWidget(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            clips = clips,
                            overlays = overlays,
                            audios = audios,
                            selectedType = selectedType,
                            selectedId = selectedId,
                            savedProjects = savedProjects,
                            onLoadProj = { viewModel.loadProject(it) },
                            onDeleteProj = { viewModel.deleteProject(it) },
                            onLaunchLocalAudioPicker = { audioPickerLauncher.launch("audio/*") }
                        )
                    }
                }
            }

            // Interactive temporary notification popup (Toast simulation)
            statusMessage?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceVariant),
                    border = borderIndicator(GlowCyan.copy(alpha = 0.8f), 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp).padding(bottom = 32.dp)
                        .shadow(8.dp)
                        .testTag("status_popup")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "حالة", tint = GlowCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = msg,
                            color = PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right
                        )
                    }
                }
            }
        }
    }

    // Modal Sheet components
    if (showExportDialog) {
        Dialog(onDismissRequest = { }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .border(1.dp, StudioSurfaceVariant, RoundedCornerShape(20.dp))
                    .testTag("dialog_exporting")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        progress = { exportProgress },
                        color = GlowCyan,
                        strokeWidth = 6.dp,
                        modifier = Modifier.size(80.dp)
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "جاري تجميع المونتاج ورندرة الفديو... ${(exportProgress * 100).toInt()}%",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "نقوم بمعالجة الحركات الانتقالية، دمج طبقات النصوص، وتصفية الصوت لإنتاج أعلى دقة سينمائية.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }

    if (showNewProjectDialog) {
        Dialog(onDismissRequest = { showNewProjectDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .border(1.dp, StudioSurfaceVariant, RoundedCornerShape(16.dp))
                    .testTag("dialog_new_project")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "إنشاء مشروع مونتاج جديد 🎬",
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    
                    OutlinedTextField(
                        value = newProjectName,
                        onValueChange = { newProjectName = it },
                        label = { Text("اسم المشروع", color = TextSecondary) },
                        textStyle = TextStyle(color = PureWhite),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GlowCyan,
                            unfocusedBorderColor = StudioSurfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "أبعاد الفيديو ونسبة الارتفاع (Aspect Ratio):",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("9:16" to "جوال (TikTok)", "16:9" to "شاشة (YouTube)", "1:1" to "مربع (Instagram)").forEach { (ratio, label) ->
                            val isSelected = newProjectRatio == ratio
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) GlowCyan.copy(alpha = 0.2f) else StudioSurfaceVariant,
                                border = borderIndicator(if (isSelected) GlowCyan else Color.Transparent, 1.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { newProjectRatio = ratio }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = ratio, color = if (isSelected) GlowCyan else PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = label, color = TextSecondary, fontSize = 9.sp)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showNewProjectDialog = false }) {
                            Text("إلغاء", color = TextSecondary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.createNewProject(newProjectName, newProjectRatio)
                                showNewProjectDialog = false
                                newProjectName = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GlowCyan, contentColor = DarkSlateBg)
                        ) {
                            Text("بدء التصميم", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showProjectsDialog) {
        Dialog(onDismissRequest = { showProjectsDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .padding(16.dp)
                    .border(1.dp, StudioSurfaceVariant, RoundedCornerShape(16.dp))
                    .testTag("dialog_drafts_library")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مكتبة مسوداتي المحفوظة 📁",
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        IconButton(onClick = { showProjectsDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = PureWhite)
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (savedProjects.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = "", tint = TextSecondary, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("لا توجد مسودات حالية", color = TextSecondary, fontSize = 12.sp)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(savedProjects) { proj ->
                                    val isCurrent = currentProject?.id == proj.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCurrent) StudioSurfaceVariant else StudioSurfaceVariant.copy(alpha = 0.5f),
                                        border = borderIndicator(if (isCurrent) GlowCyan else Color.Transparent, 1.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = proj.name, color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                Text(text = "الأبعاد: ${proj.aspectRatio} | اللقطات: ${proj.clips.size}", color = TextSecondary, fontSize = 10.sp)
                                            }

                                            Row {
                                                IconButton(onClick = { viewModel.loadProject(proj); showProjectsDialog = false }) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = "فتح", tint = GlowCyan)
                                                }
                                                IconButton(onClick = { viewModel.deleteProject(proj) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = CoralRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1. DYNAMIC PREVIEW MONITOR CARD (شاشة المعاينة التفاعلية)
 * Renders the sliding/rotating/fading image slideshow based on playtime and applies transition effects in real-time!
 */
@Composable
fun VideoMonitorBox(
    aspectRatio: String,
    clips: List<VideoClip>,
    overlays: List<OverlayItem>,
    isPlaying: Boolean,
    playheadMs: Long,
    totalDurationMs: Long,
    onPlayToggle: () -> Unit,
    onSeek: (Long) -> Unit
) {
    // Correctly scale preview card based on selection ratio
    val ratioFloat = when (aspectRatio) {
        "16:9" -> 16f / 9f
        "1:1" -> 1f / 1f
        else -> 9f / 16f
    }

    // Determine currently active slide
    val activeClip = clips.find { playheadMs >= it.startMs && playheadMs < (it.startMs + it.durationMs) }
        ?: clips.lastOrNull()
        ?: VideoClip("default", "سديم الفضاء الكوني 🌌", 6000)

    val elapsedOnClip = playheadMs - activeClip.startMs
    val clipDuration = if (activeClip.durationMs > 0) activeClip.durationMs else 5000L
    val progress = (elapsedOnClip.toFloat() / clipDuration).coerceIn(0f, 1f)

    // Motion parameters computed natively for high performance
    val scaleFactor by animateFloatAsState(
        targetValue = if (activeClip.title.contains("تكبير") || activeClip.filterType == "Zoom") {
            1.0f + 0.3f * progress
        } else 1.05f,
        label = "ZoomAnim"
    )

    val translationX by animateFloatAsState(
        targetValue = if (activeClip.title.contains("انزلاق") || activeClip.filterType == "Slide") {
            (progress - 0.5f) * 150f
        } else 0f,
        label = "SlideAnim"
    )

    val rotationDegrees by animateFloatAsState(
        targetValue = if (activeClip.title.contains("دوران") || activeClip.filterType == "Rotate") {
            progress * 25f - 12.5f
        } else 0f,
        label = "RotateAnim"
    )

    val opacityAlpha by animateFloatAsState(
        targetValue = if (progress < 0.15f) {
            progress / 0.15f
        } else if (progress > 0.85f) {
            (1f - progress) / 0.15f
        } else 1f,
        label = "FadeAnim"
    )

    // Extract gradient color set based on active frame name for awesome illustrative feel
    val backgroundBrush = remember(activeClip.title) {
        val colors = when {
            activeClip.title.contains("شاطئ") || activeClip.title.contains("sunset") -> listOf(Color(0xFFFF5722), Color(0xFFFFC107), Color(0xFFE91E63))
            activeClip.title.contains("فضاء") || activeClip.title.contains("space") -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
            activeClip.title.contains("غابات") || activeClip.title.contains("wood") -> listOf(Color(0xFF134E5E), Color(0xFF71B280))
            activeClip.title.contains("طوكيو") || activeClip.title.contains("tokyo") -> listOf(Color(0xFF8A2387), Color(0xFFE94057), Color(0xFFF27121))
            activeClip.title.contains("أمواج") || activeClip.title.contains("wave") -> listOf(Color(0xFF02AAB0), Color(0xFF00CDAC))
            else -> listOf(Color(0xFFEA80FC), Color(0xFFD500F9), Color(0xFF4A148C))
        }
        Brush.linearGradient(colors)
    }

    // Determine current Text Caption to render on Monitor screen
    val activeOverlay = overlays.find { playheadMs >= it.startMs && playheadMs < (it.startMs + it.durationMs) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monitor_system"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Screen monitor box with proper safe corners & borders
        Box(
            modifier = Modifier
                .aspectRatio(ratioFloat)
                .fillMaxHeight(0.7f)
                .shadow(16.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .border(2.dp, StudioSurfaceVariant, RoundedCornerShape(18.dp))
                .background(Color.Black)
                .testTag("preview_surface")
        ) {
            val projStyle = try { activeClip.projectionStyle } catch(e: Exception) { "Normal" }

            // Simulated video graphic layout
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (projStyle == "Spherical") {
                    // 🔮 SPHERICAL 3D PROJECTION GRAPHIC
                    Box(
                        modifier = Modifier
                            .size(if (aspectRatio == "9:16") 190.dp else 160.dp)
                            .shadow(16.dp, CircleShape)
                            .clip(CircleShape)
                            .border(3.dp, GlowCyan, CircleShape)
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                rotationZ = rotationDegrees,
                                alpha = opacityAlpha
                            )
                            .background(backgroundBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        // Math Sphere Grid + Spinning Longitude/Latitude 3D Simulation inside sphere viewport
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val cx = size.width / 2f
                            val cy = size.height / 2f

                            // Draw Latitudes
                            for (lat in -3..3) {
                                val latY = cy + (lat * r / 4f)
                                val rx = kotlin.math.sqrt((r * r - (latY - cy) * (latY - cy)).coerceAtLeast(0f))
                                drawOval(
                                    color = PureWhite.copy(alpha = 0.22f),
                                    topLeft = Offset(cx - rx, latY - 1.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, 2.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }

                            // Draw Longitudes spinning around axis
                            val rotOffset = (progress * 360f) % 180f
                            for (lon in 0..5) {
                                val angle = lon * 30f + rotOffset
                                val rx = r * cos(angle * PI.toFloat() / 180f)
                                drawOval(
                                    color = PureWhite.copy(alpha = 0.2f),
                                    topLeft = Offset(cx - rx, cy - r),
                                    size = androidx.compose.ui.geometry.Size(rx * 2f, r * 2f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }

                            // 3D Sphere Specular Radial Glow & Shading Overlay
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.75f)
                                    ),
                                    center = Offset(cx - r * 0.45f, cy - r * 0.45f),
                                    radius = r * 1.35f
                                ),
                                radius = r
                            )
                        }

                        // Curving emoji
                        val emojiChar = when {
                            activeClip.title.contains("شاطئ") -> "🌅"
                            activeClip.title.contains("فضاء") -> "🌌"
                            activeClip.title.contains("غابات") -> "🌲"
                            activeClip.title.contains("طوكيو") -> "🌆"
                            activeClip.title.contains("أمواج") -> "🌊"
                            else -> "🎨"
                        }
                        Text(
                            text = emojiChar,
                            fontSize = 62.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                } else if (projStyle == "Cylindrical") {
                    // 🛢️ CYLINDRICAL 3D PROJECTION GRAPHIC
                    Box(
                        modifier = Modifier
                            .width(if (aspectRatio == "9:16") 160.dp else 200.dp)
                            .fillMaxHeight(0.82f)
                            .shadow(16.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .border(3.dp, ActiveGold, RoundedCornerShape(16.dp))
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                rotationZ = rotationDegrees,
                                alpha = opacityAlpha
                            )
                            .background(backgroundBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        // Cylinder Grid + Sliding stripes rotation + Cap curves
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height

                            // Draw horizontal ribbed rings of cylinder
                            val ribsCount = 8
                            for (i in 0..ribsCount) {
                                val y = (h / ribsCount) * i
                                // draw curving ellipse slice
                                drawOval(
                                    color = PureWhite.copy(alpha = 0.2f),
                                    topLeft = Offset(0f, y - 4.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(w, 8.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                            }

                            // Dynamic sliding vertical reflection lines
                            val stripeOffset = (progress * w) % (w / 3f)
                            for (i in -1..4) {
                                val x = (i * w / 3f) + stripeOffset
                                if (x in 0f..w) {
                                    drawLine(
                                        color = PureWhite.copy(alpha = 0.15f),
                                        start = Offset(x, 0f),
                                        end = Offset(x, h),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                }
                            }

                            // 3D Cylindrical lighting overlay: shine in center, heavy shadows on borders
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.7f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.35f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.75f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(w, 0f)
                                )
                            )
                        }

                        // Emoji in center
                        val emojiChar = when {
                            activeClip.title.contains("شاطئ") -> "🌅"
                            activeClip.title.contains("فضاء") -> "🌌"
                            activeClip.title.contains("غابات") -> "🌲"
                            activeClip.title.contains("طوكيو") -> "🌆"
                            activeClip.title.contains("أمواج") -> "🌊"
                            else -> "🎨"
                        }
                        Text(
                            text = emojiChar,
                            fontSize = 62.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                } else {
                    // ⏹️ NORMAL FLAT LAYOUT (ORIGINAL)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scaleFactor,
                                scaleY = scaleFactor,
                                translationX = translationX,
                                rotationZ = rotationDegrees,
                                alpha = opacityAlpha
                            )
                            .background(backgroundBrush)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.04f),
                                radius = size.width / 1.5f,
                                center = Offset(size.width * 0.5f, size.height * 0.4f)
                            )
                            drawCircle(
                                color = PureWhite.copy(alpha = 0.08f),
                                radius = size.width / 3f,
                                center = Offset(size.width * 0.5f, size.height * 0.4f)
                            )
                        }

                        val emojiChar = when {
                            activeClip.title.contains("شاطئ") -> "🌅"
                            activeClip.title.contains("فضاء") -> "🌌"
                            activeClip.title.contains("غابات") -> "🌲"
                            activeClip.title.contains("طوكيو") -> "🌆"
                            activeClip.title.contains("أمواج") -> "🌊"
                            else -> "🎨"
                        }
                        Text(
                            text = emojiChar,
                            fontSize = if (aspectRatio == "9:16") 72.sp else 54.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Subtitle/Caption of active photo card at bottom corner, always visible on top!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                            )
                        )
                        .padding(top = 22.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = activeClip.title,
                        color = PureWhite.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // COLOR GRADING FILTER MAP ON SCREEN
            val filterColor = when (activeClip.filterType) {
                "Cinematic" -> Color(0xFFFFB300).copy(alpha = 0.15f)
                "Warm" -> Color(0xFFD84315).copy(alpha = 0.18f)
                "Cool" -> Color(0xFF0277BD).copy(alpha = 0.2f)
                "VHS" -> Color(0xFF7A1FA2).copy(alpha = 0.12f)
                "Monochrome" -> Color(0x995F5F5F)
                else -> Color.Transparent
            }
            if (filterColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(filterColor)
                )
            }

            // FLOATING CAPTIONS & OVERLAYS
            activeOverlay?.let { over ->
                val isOrbit = over.animationType == "Orbit" || over.animationType == "SpinOrbit"
                val orbitAngle = if (isOrbit) {
                    progress * 2f * PI.toFloat() // rotate full 360 degree path
                } else 0f

                // Orbit radius is about 75dp to let text revolve around the 3D shapes
                val orbitRadiusX = if (isOrbit) 75f else 0f
                val orbitRadiusY = if (isOrbit) 75f else 0f

                val orbitOffsetX = if (isOrbit) (cos(orbitAngle) * orbitRadiusX).dp else 0.dp
                val orbitOffsetY = if (isOrbit) (sin(orbitAngle) * orbitRadiusY).dp else 0.dp

                val overOffset = if (over.animationType == "Bounce") {
                    sin(progress * 12f) * 15f
                } else 0f

                val overScale = if (over.animationType == "Glitch") {
                    1f + (sin(progress * 60f) * 0.05f)
                } else 1f

                val selfSpinRotation = if (over.animationType == "SpinOrbit") {
                    progress * 360f * 2f // turns around itself twice as it orbits
                } else 0f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    Text(
                        text = over.text,
                        color = PureWhite,
                        fontSize = (15.sp * over.scale),
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset(
                                x = orbitOffsetX,
                                y = orbitOffsetY + overOffset.dp
                            )
                            .graphicsLayer(
                                rotationZ = selfSpinRotation
                            )
                            .scale(overScale)
                            .shadow(6.dp, CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Aspect ratio watermark tag
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(text = "نسبة $aspectRatio", color = GlowCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. TIMELINE TRANSPORT CONTROL (شريط التحكم والتايملاين المصغر)
        Row(
            modifier = Modifier
                .fillMaxWidth(0.95f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Play / Pause Circle Button
            IconButton(
                onClick = onPlayToggle,
                modifier = Modifier
                    .size(44.dp)
                    .shadow(4.dp, CircleShape)
                    .background(GlowCyan, CircleShape)
                    .testTag("button_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "تشغيل",
                    tint = DarkSlateBg,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Current playhead and total timeline length
            Text(
                text = formatDuration(playheadMs),
                color = GlowCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )

            // Seeking Slider
            Slider(
                value = playheadMs.toFloat(),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..totalDurationMs.toFloat().coerceAtLeast(100f),
                colors = SliderDefaults.colors(
                    thumbColor = GlowCyan,
                    activeTrackColor = GlowCyan,
                    inactiveTrackColor = StudioSurfaceVariant
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("timeline_slider")
            )

            Text(
                text = formatDuration(totalDurationMs),
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        // Real-time Audio Spectrum Waver
        Row(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(14.dp)
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bouncingBars = 16
            for (i in 0 until bouncingBars) {
                val factor = remember(i) { (10..35).random() / 10f }
                val heightPercent by animateFloatAsState(
                    targetValue = if (isPlaying) (sin((playheadMs / 100f) + i) * 6f + 7f) * factor else 2.5f,
                    label = "AudioSpectrum"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(3.dp)
                        .height(heightPercent.dp)
                        .background(if (isPlaying) GlowCyan else TextSecondary.copy(alpha = 0.5f), RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

/**
 * 2. TAB COMPONENT SELECTOR (أزرار تبويب التحكم)
 */
@Composable
fun TabSelectionHeader(activeTab: Int, onTabChanged: (Int) -> Unit) {
    val items = listOf(
        TabInfo(0, "🖼️ الشرائح", "الصور"),
        TabInfo(1, "✍️ النصوص", "الكتابة"),
        TabInfo(2, "🎵 الصوت", "الموسيقى"),
        TabInfo(3, "💫 الأبعاد", "الأبعاد")
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioSurface)
            .border(0.dp, Color.Transparent, RoundedCornerShape(0.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { tab ->
            val isSelected = activeTab == tab.id
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onTabChanged(tab.id) }
                    .background(if (isSelected) StudioSurfaceVariant else Color.Transparent)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tab.title,
                        color = if (isSelected) GlowCyan else PureWhite,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    Text(
                        text = tab.subTitle,
                        color = if (isSelected) GlowCyan.copy(alpha = 0.7f) else TextSecondary,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

data class TabInfo(val id: Int, val title: String, val subTitle: String)

/**
 * 3. CONTROL DECK CONTEXT (لوحة التحكم السفلية)
 * Changes context depending on the active tab selection
 */
@Composable
fun ControlDeckWidget(
    activeTab: Int,
    viewModel: VideoEditorViewModel,
    clips: List<VideoClip>,
    overlays: List<OverlayItem>,
    audios: List<AudioItem>,
    selectedType: String,
    selectedId: String,
    savedProjects: List<Project>,
    onLoadProj: (Project) -> Unit,
    onDeleteProj: (Project) -> Unit,
    onLaunchLocalAudioPicker: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        when (activeTab) {
            0 -> SlidesDeck(viewModel, clips, selectedType, selectedId)
            1 -> TextOverlaysDeck(viewModel, overlays, clips)
            2 -> SoundMusicDeck(viewModel, audios, onLaunchLocalAudioPicker)
            3 -> DimensionsDeck(viewModel)
        }
    }
}

/**
 * Tab 0: SLIDES & SCENES DECK MANAGER (التحكم بالشرائح)
 */
@Composable
fun SlidesDeck(
    viewModel: VideoEditorViewModel,
    clips: List<VideoClip>,
    selectedType: String,
    selectedId: String
) {
    val presetScenes = listOf(
        "سديم الفضاء الكوني 🌌" to "Space",
        "غروب شاطئ سينمائي 🌅" to "Sunset",
        "غابات الصنوبر الضبابية 🌲" to "Woods",
        "أضواء طوكيو الصاخبة 🌆" to "Tokyo",
        "أمواج نيون سائلة 🌊" to "Waves"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "الشرائح المكونة للفيديو (${clips.size})", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(text = "اضغط على شريحة لتعديل حركتها", color = TextSecondary, fontSize = 10.sp)
        }

        // Quick Horizontal Carousel List of current slides
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(clips) { clip ->
                val isSelected = selectedType == "clip" && selectedId == clip.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = if (isSelected) StudioSurfaceVariant else StudioSurfaceVariant.copy(alpha = 0.4f)),
                    border = borderIndicator(if (isSelected) ActiveGold else Color.Transparent, 1.5f.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(130.dp)
                        .clickable { viewModel.selectItem("clip", clip.id) }
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        val visualEmoji = when {
                            clip.title.contains("شاطئ") -> "🌅"
                            clip.title.contains("فضاء") -> "🌌"
                            clip.title.contains("غابات") -> "🌲"
                            clip.title.contains("طوكيو") -> "🌆"
                            else -> "🌊"
                        }
                        
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(text = visualEmoji, fontSize = 24.sp)
                            Text(text = "${clip.durationMs / 1000} ثانية", color = GlowCyan, fontSize = 10.sp)
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = clip.title,
                            color = PureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "حركة: ${clip.filterType.ifEmpty { "تلقائي" }}",
                            color = TextSecondary,
                            fontSize = 9.sp
                        )
                    }
                }
            }

            item {
                // Add slide card
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceVariant.copy(alpha = 0.2f)),
                    border = borderIndicator(GlowCyan.copy(alpha = 0.4f), 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(110.dp)
                        .fillMaxHeight()
                        .clickable {
                            val pickRandomPreset = presetScenes.random()
                            viewModel.addClipToTimeline(
                                VideoClip(
                                    id = "",
                                    title = pickRandomPreset.first,
                                    durationMs = 4000L,
                                    filterType = listOf("Fade", "Zoom", "Slide", "Rotate").random()
                                )
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = "", tint = GlowCyan, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("+ إضافة شريحة", color = GlowCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Selected clip parameters
        if (selectedType == "clip" && selectedId.isNotEmpty()) {
            val selectedClip = clips.find { it.id == selectedId }
            selectedClip?.let { activeClip ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "تعديل الشريحة: ${activeClip.title}", color = ActiveGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            IconButton(
                                onClick = { viewModel.deleteSelectedItem() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف الشريحة", tint = CoralRed, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Duration Slider
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "مدة العرض:", color = PureWhite, fontSize = 11.sp, modifier = Modifier.width(75.dp))
                            Slider(
                                value = activeClip.durationMs.toFloat(),
                                onValueChange = { newValue ->
                                    viewModel.trimSelectedClip(0L, (activeClip.durationMs - newValue.toLong()))
                                },
                                valueRange = 1000f..10000f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = ActiveGold, activeTrackColor = ActiveGold)
                            )
                            Text(text = "${activeClip.durationMs / 1000} ث", color = PureWhite, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp))
                        }

                        // Movement Transitions Pick
                        Column {
                            Text(text = "تأثير حركة ودوران الصورة:", color = PureWhite, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "Zoom" to "🔍 زووم",
                                    "Slide" to "⬅️ انزلاق",
                                    "Rotate" to "🔄 دوران",
                                    "Fade" to "🌪️ تلاشي"
                                ).forEach { (type, label) ->
                                    val isSelected = activeClip.filterType == type
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) ActiveGold.copy(alpha = 0.2f) else StudioSurfaceVariant.copy(alpha = 0.6f),
                                        border = borderIndicator(if (isSelected) ActiveGold else Color.Transparent, 1.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.updateSelectedClipFilter(type) }
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) ActiveGold else PureWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 3D Projection Shape Selector
                        Column {
                            Text(text = "شكل العرض ثلاثي الأبعاد (3D Shape):", color = PureWhite, fontSize = 11.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(
                                    "Normal" to "⏹️ مسطح",
                                    "Spherical" to "🔮 كروي",
                                    "Cylindrical" to "🛢️ أسطواني"
                                ).forEach { (shape, label) ->
                                    val currentShape = try { activeClip.projectionStyle } catch(e: Exception) { "Normal" }
                                    val isSelected = currentShape == shape
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) GlowCyan.copy(alpha = 0.2f) else StudioSurfaceVariant.copy(alpha = 0.6f),
                                        border = borderIndicator(if (isSelected) GlowCyan else Color.Transparent, 1.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { viewModel.updateSelectedClipShape(shape) }
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (isSelected) GlowCyan else PureWhite,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Friendly tip
            Surface(
                color = StudioSurfaceVariant.copy(alpha = 0.2f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.TouchApp, contentDescription = "", tint = GlowCyan, modifier = Modifier.size(18.dp))
                    Text(
                        text = "نصيحة: اضغط على كرت أي شريحة بالأعلى لتغيير زمن عرض الصورة وتأثير الحركة الخاص بها!",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * Tab 1: TEXT OVERLAYS CAPTIONS (إضافة نصوص متحركة)
 */
@Composable
fun TextOverlaysDeck(
    viewModel: VideoEditorViewModel,
    overlays: List<OverlayItem>,
    clips: List<VideoClip>
) {
    var rawText by remember { mutableStateOf("") }
    var selectedAnim by remember { mutableStateOf("Fade") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "إضافة نصوص متحركة وسينمائية ✍️", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        OutlinedTextField(
            value = rawText,
            onValueChange = { rawText = it },
            placeholder = { Text("اكتب العبارة هنا لرفعها على الفيديو...", color = TextSecondary, fontSize = 12.sp) },
            textStyle = TextStyle(color = PureWhite, fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GlowCyan,
                unfocusedBorderColor = StudioSurfaceVariant
            ),
            trailingIcon = {
                if (rawText.isNotEmpty()) {
                    IconButton(onClick = {
                        viewModel.addOverlayToTimeline(rawText)
                        viewModel.updateSelectedOverlayAnimation(selectedAnim)
                        rawText = ""
                    }) {
                        Icon(Icons.Default.Send, contentDescription = "إضافة ورسم", tint = GlowCyan)
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("caption_input_field")
        )

        // Select Animation Preset
        Text(text = "تأثير حركة ظهور النص:", color = TextSecondary, fontSize = 11.sp)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(listOf(
                "Fade" to "🌪️ تلاشي",
                "Bounce" to "🦘 ارتداد",
                "Glitch" to "⚡ نيون",
                "Glide" to "➡️ انزلاق",
                "Orbit" to "🪐 دوران حول الشريحة",
                "SpinOrbit" to "🌀 دوران حول نفسه والمركز"
            )) { (animType, label) ->
                val isSelected = selectedAnim == animType
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) GlowCyan.copy(alpha = 0.25f) else StudioSurfaceVariant,
                    border = borderIndicator(if (isSelected) GlowCyan else Color.Transparent, 1.dp),
                    modifier = Modifier
                        .clickable { selectedAnim = animType }
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) GlowCyan else PureWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Active List with fine tuning parameters
        if (overlays.isNotEmpty()) {
            Text(text = "النصوص النشطة في المسودة:", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(overlays) { ov ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioSurfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.TextFields, contentDescription = "", tint = GlowCyan, modifier = Modifier.size(16.dp))
                                Text(text = ov.text, color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "حركة: ${ov.animationType}", color = TextSecondary, fontSize = 9.sp, modifier = Modifier.padding(end = 8.dp))
                                IconButton(
                                    onClick = {
                                        viewModel.selectItem("overlay", ov.id)
                                        viewModel.deleteSelectedItem()
                                    },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "حذف", tint = CoralRed, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 2: MUSIC & BACKGROUND SOUNDS (المسار الصوتي والخلفيات)
 */
@Composable
fun SoundMusicDeck(
    viewModel: VideoEditorViewModel,
    audios: List<AudioItem>,
    onLaunchLocalAudioPicker: () -> Unit
) {
    val musicTracks = listOf(
        AudioItem("mus_1", "صوت الطبيعة والرياح 🍃", 120000, 0, 75f),
        AudioItem("mus_2", "موسيقى البيانو الكلاسيكية 🎹", 180000, 0, 60f),
        AudioItem("mus_3", "نبضات إلكترونية حديثة ⚡", 150000, 0, 80f),
        AudioItem("mus_4", "صوت المطر الهادئ 🌧️", 200000, 0, 70f)
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "المسار الموسيقي النشط في المونتاج 🎵", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }

        // Active Audios List
        if (audios.isEmpty()) {
            Surface(
                color = StudioSurfaceVariant.copy(alpha = 0.3f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.MusicVideo, contentDescription = "", tint = TextSecondary, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("لا توجد موسيقى خلفية مضافة للمقطع", color = TextSecondary, fontSize = 12.sp)
                }
            }
        } else {
            audios.forEach { activeTrack ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioSurfaceVariant),
                    border = borderIndicator(GlowCyan.copy(alpha = 0.5f), 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.MusicNote, contentDescription = "", tint = GlowCyan)
                            Column {
                                var shortTitle = activeTrack.title
                                if (shortTitle.length > 22) {
                                    shortTitle = shortTitle.take(20) + "..."
                                }
                                Text(text = shortTitle, color = PureWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(text = "مستوى الصوت: ${activeTrack.volume.toInt()}%", color = TextSecondary, fontSize = 10.sp)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Noise filter toggle button
                            IconButton(onClick = { viewModel.selectItem("audio", activeTrack.id); viewModel.toggleSelectedClipNoiseReduction() }) {
                                Icon(
                                    imageVector = if (activeTrack.isNoiseReduced) Icons.Default.FilterVintage else Icons.Default.GraphicEq,
                                    contentDescription = "تصفية الضوضاء",
                                    tint = if (activeTrack.isNoiseReduced) GlowCyan else PureWhite
                                )
                            }
                            IconButton(onClick = { viewModel.selectItem("audio", activeTrack.id); viewModel.deleteSelectedItem() }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف الصوت", tint = CoralRed)
                            }
                        }
                    }
                }
            }
        }

        Text(text = "تغيير المسار الصوتي ومكساج الصوت:", color = TextSecondary, fontSize = 11.sp)
        
        // Horizontal list of preset simulation audio tracks
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(musicTracks) { track ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .width(160.dp)
                        .clickable {
                            // Fast clear previous then add new audio track to play
                            viewModel.addAudioToTimeline(track)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = "", tint = GlowCyan, modifier = Modifier.size(16.dp))
                        Text(
                            text = track.title,
                            color = PureWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // External sources: File Upload & Link addition
        Text(text = "إضافة مسار صوتي مخصص:", color = TextSecondary, fontSize = 11.sp)
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Local file picker trigger
            Button(
                onClick = { onLaunchLocalAudioPicker() },
                colors = ButtonDefaults.buttonColors(containerColor = GlowCyan.copy(alpha = 0.15f), contentColor = GlowCyan),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("select_local_audio"),
                border = borderIndicator(GlowCyan.copy(alpha = 0.5f), 1.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.CloudUpload, contentDescription = "", modifier = Modifier.size(16.dp))
                    Text("من الهاتف 📱", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            var urlValue by remember { mutableStateOf("") }
            
            // Link input URL block
            OutlinedTextField(
                value = urlValue,
                onValueChange = { urlValue = it },
                placeholder = { Text("أو ضع رابط الصوت هنا..", color = TextSecondary, fontSize = 9.sp) },
                textStyle = TextStyle(color = PureWhite, fontSize = 11.sp),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ActiveGold,
                    unfocusedBorderColor = StudioSurfaceVariant
                ),
                trailingIcon = {
                    if (urlValue.isNotEmpty()) {
                        IconButton(onClick = {
                            if (urlValue.startsWith("http")) {
                                val cleanLabel = urlValue.substringBefore("?").substringAfterLast("/")
                                val title = if (cleanLabel.length > 5) "🔗 " + cleanLabel.take(12) + "..." else "🔗 رابط خارجي"
                                viewModel.addAudioToTimeline(
                                    AudioItem(
                                        id = "url_" + java.util.UUID.randomUUID().toString().take(6),
                                        title = title,
                                        durationMs = 180000L,
                                        startMs = viewModel.playheadMs.value
                                    )
                                )
                                viewModel.showStatus("✓ تم إضافة صوت من الرابط بنجاح!")
                                urlValue = ""
                            } else {
                                viewModel.showStatus("⚠ الرجاء إدخال رابط يبدأ بـ http")
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "تحميل الرابط", tint = ActiveGold)
                        }
                    }
                },
                modifier = Modifier
                    .weight(1.5f)
                    .height(48.dp)
                    .testTag("url_audio_input_field")
            )
        }
    }
}

/**
 * Tab 3: PERSISTENT DIMENSIONS ASPECT RATIO CONFIG (تخصيص الأبعاد والاتجاه)
 */
@Composable
fun DimensionsDeck(viewModel: VideoEditorViewModel) {
    val aspectRatio by viewModel.aspectRatio.collectAsState()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(text = "تخصيص أبعاد والاتجاه الجغرافي للفيديو 📐", color = PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            text = "تعديل النسبة لتناسب منصة النشر. يؤدي تغيير النسبة لتحديث الإعداد فوريًا ورندرة القياس الذكي بدون تمديد للصورة.",
            color = TextSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )

        listOf(
            "9:16" to "جوال بالطول (TikTok, Reels, Shorts)",
            "16:9" to "شاشة عرض بالعرض (YouTube, TV, Presentations)",
            "1:1" to "منشور مربع (Instagram, LinkedIn Posts)"
        ).forEach { (ratio, label) ->
            val isSelected = aspectRatio == ratio
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) GlowCyan.copy(alpha = 0.15f) else StudioSurfaceVariant.copy(alpha = 0.4f),
                border = borderIndicator(if (isSelected) GlowCyan else Color.Transparent, 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.setAspectRatio(ratio) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            imageVector = if (ratio == "9:16") Icons.Default.StayCurrentPortrait else if (ratio == "16:9") Icons.Default.Tv else Icons.Default.CropSquare,
                            contentDescription = "",
                            tint = if (isSelected) GlowCyan else PureWhite
                        )
                        Column {
                            Text(text = ratio, color = if (isSelected) GlowCyan else PureWhite, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = label, color = TextSecondary, fontSize = 10.sp)
                        }
                    }

                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "نشط", tint = GlowCyan)
                    }
                }
            }
        }
    }
}

/**
 * HELPER FORMATTER MS TO MM:SS
 */
fun formatDuration(ms: Long): String {
    val totalSec = ms / 1000
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format("%02d:%02d", min, sec)
}

/**
 * UTILS FOR STABLE BORDERS AND GRADIENTS
 */
fun borderIndicator(color: Color, width: androidx.compose.ui.unit.Dp) = 
    androidx.compose.foundation.BorderStroke(width, color)
