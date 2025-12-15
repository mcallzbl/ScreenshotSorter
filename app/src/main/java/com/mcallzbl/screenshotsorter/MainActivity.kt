package com.mcallzbl.screenshotsorter

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.mcallzbl.screenshotsorter.base.BaseActivity
import com.mcallzbl.screenshotsorter.data.SettingsRepository
import com.mcallzbl.screenshotsorter.organizer.OrganizerViewModel
import com.mcallzbl.screenshotsorter.utils.StoragePerms
import com.mcallzbl.screenshotsorter.utils.UriPaths
import com.mcallzbl.screenshotsorter.ui.theme.AndroidstarterTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import java.time.LocalTime
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.hilt.navigation.compose.hiltViewModel
import android.net.Uri
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext

@AndroidEntryPoint
class MainActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndroidstarterTheme { OrganizerApp() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerApp(viewModel: OrganizerViewModel = hiltViewModel()) {
    val context =  LocalContext.current;
    val ui by viewModel.uiState.collectAsState()
    val pickDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            UriPaths.takePersistablePermission(context.contentResolver, uri)
            viewModel.updateSelectedDir(uri)
        }
    }
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("截图整理器") }) },
        modifier = Modifier.fillMaxSize()
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Permissions
            if (!ui.hasAllFilesAccess) {
                Text("需要“管理所有文件”权限以访问选定目录。")
                Button(onClick = { StoragePerms.openAllFilesAccessSettings(context) }) {
                    Text("去授权")
                }
            }

            // Directory selection
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { pickDir.launch(null) }) { Text("选择截图目录") }
                Spacer(Modifier.width(8.dp))
                Text(ui.selectedDirPath ?: "未选择", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // Actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.startOrganizing() }, enabled = ui.selectedDirUri != null && ui.hasAllFilesAccess && !ui.isRunning) {
                    Text("开始整理")
                }
                OutlinedButton(onClick = { viewModel.cancel() }, enabled = ui.isRunning) { Text("取消") }
            }

            // Progress
            if (ui.progressTotal > 0) {
                LinearProgressIndicator(progress = { ui.progressDone.toFloat() / ui.progressTotal.coerceAtLeast(1) })
                Text("${ui.progressDone}/${ui.progressTotal} ${ui.progressCurrent ?: ""}")
            }

            // Error
            val err by viewModel.error.collectAsState(initial = null)
            if (err != null) {
                Text("错误：$err", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun FeatureSection(
    title: String,
    features: List<String>
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            features.forEach { feature ->
                Text(
                    text = "✓ $feature",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun WelcomeScreenPreview() {
    AndroidstarterTheme {
        Text("预览")
    }
}
