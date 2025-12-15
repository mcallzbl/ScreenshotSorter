package com.mcallzbl.screenshotsorter.organizer

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mcallzbl.screenshotsorter.data.SettingsRepository
import com.mcallzbl.screenshotsorter.utils.UriPaths
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

data class OrganizerUiState(
    val hasAllFilesAccess: Boolean,
    val selectedDirUri: Uri?,
    val selectedDirPath: String?,
    val progressTotal: Int,
    val progressDone: Int,
    val progressCurrent: String?,
    val isRunning: Boolean,
)

@HiltViewModel
class OrganizerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository
) : ViewModel() {
    private val cr = context.contentResolver

    private val cancelFlag = MutableStateFlow(false)
    private val progressTotal = MutableStateFlow(0)
    private val progressDone = MutableStateFlow(0)
    private val progressCurrent = MutableStateFlow<String?>(null)
    private val isRunning = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> get() = _error

    val selectedDirUriFlow = settings.selectedDirUri

    val uiState: StateFlow<OrganizerUiState> = combine(
        selectedDirUriFlow,
        progressTotal, progressDone, progressCurrent, isRunning,
    ) { uriStr, total, done, current, running ->
        val uri = uriStr?.let { Uri.parse(it) }
        OrganizerUiState(
            hasAllFilesAccess = android.os.Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager(),
            selectedDirUri = uri,
            selectedDirPath = uri?.let { UriPaths.treeToPath(context, it) },
            progressTotal = total,
            progressDone = done,
            progressCurrent = current,
            isRunning = running,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrganizerUiState(
        hasAllFilesAccess = android.os.Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager(),
        selectedDirUri = null,
        selectedDirPath = null,
        progressTotal = 0,
        progressDone = 0,
        progressCurrent = null,
        isRunning = false,
    ))

    fun updateSelectedDir(uri: Uri?) {
        viewModelScope.launch {
            settings.setSelectedDirUri(uri?.toString())
        }
    }

    private var job: Job? = null

    fun startOrganizing() {
        val uri = uiState.value.selectedDirUri ?: return
        if (job?.isActive == true) return
        cancelFlag.value = false
        _error.value = null
        job = viewModelScope.launch {
            try {
                isRunning.value = true
                val path = uiState.value.selectedDirPath
                val useFileApi = uiState.value.hasAllFilesAccess && path != null && File(path).isDirectory
                if (useFileApi) {
                    withContext(Dispatchers.IO) {
                        val dir = File(path!!)
                        val files = dir.listFiles()?.filter { it.isFile && it.name.lowercase().let { n -> n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") } } ?: emptyList()
                        progressTotal.value = files.size
                        progressDone.value = 0
                        files.forEachIndexed { idx, f ->
                            if (cancelFlag.value) return@withContext
                            progressCurrent.value = f.name
                            try {
                                val ts = f.lastModified()
                                val date = java.util.Date(if (ts > 0) ts else System.currentTimeMillis())
                                val yyyy = java.text.SimpleDateFormat("yyyy", java.util.Locale.US).format(date)
                                val mm = java.text.SimpleDateFormat("MM", java.util.Locale.US).format(date)
                                val dd = java.text.SimpleDateFormat("dd", java.util.Locale.US).format(date)
                                val yearDir = File(dir, yyyy)
                                val monthDir = File(yearDir, mm)
                                val dayDir = File(monthDir, dd)
                                if (!dayDir.exists()) dayDir.mkdirs()
                                val dst = File(dayDir, f.name)
                                if (!dst.exists()) {
                                    java.nio.file.Files.move(
                                        f.toPath(),
                                        dst.toPath(),
                                        java.nio.file.StandardCopyOption.ATOMIC_MOVE
                                    )
                                }
                            } catch (e: Exception) {
                                Timber.w(e, "File move failed: %s", f.absolutePath)
                            } finally {
                                progressDone.value = idx + 1
                            }
                        }
                    }
                } else {
                    val organizer = Organizer(cr, uri) { cancelFlag.value }
                    val progressJob = launch {
                        organizer.progress.collect { p ->
                            progressTotal.value = p.total
                            progressDone.value = p.done
                            progressCurrent.value = p.current
                        }
                    }
                    try {
                        withContext(Dispatchers.IO) {
                            organizer.organize()
                        }
                    } finally {
                        progressJob.cancel()
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "organize error")
                _error.value = e.message ?: e.toString()
            } finally {
                isRunning.value = false
            }
        }
    }

    fun cancel() {
        cancelFlag.value = true
    }
}
