// 5.3.3 上游 Compose BOM 2026.11.01 弃用旧 Slider / BasicTextField 重载；功能行为不变，仅抑制弃用警告（项目 -Werror）
@file:Suppress("DEPRECATION")

package com.edgegesture.evilgodxu.screens.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.edgegesture.evilgodxu.R
import com.edgegesture.evilgodxu.data.gesture.ExpandPanelAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.NotesSettingsKeys
import com.edgegesture.evilgodxu.data.gesture.NotesSettingsState
import com.edgegesture.evilgodxu.data.gesture.notesSettingsFlow
import com.edgegesture.evilgodxu.data.gesture.saveNotesAnimationSpeed
import com.edgegesture.evilgodxu.data.gesture.saveNotesHeightDp
import com.edgegesture.evilgodxu.data.gesture.saveNotesText
import com.edgegesture.evilgodxu.data.gesture.saveNotesWidthDp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 【5.3.0-27】临时记事簿配置页：上半文本框、下半宽 / 高 / 弹出动画。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by context.notesSettingsFlow().collectAsStateWithLifecycle(
        initialValue = NotesSettingsState()
    )

    // 只在进入页面时读一次持久化文本；之后由本地 draft 驱动，逐字写盘，
    // 不让 DataStore 回写打断光标。
    var draft by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { draft = context.notesSettingsFlow().first().text }

    var widthLocal by remember { mutableFloatStateOf(NotesSettingsKeys.DEFAULT_WIDTH_DP.toFloat()) }
    var heightLocal by remember { mutableFloatStateOf(NotesSettingsKeys.DEFAULT_HEIGHT_DP.toFloat()) }
    LaunchedEffect(state.widthDp) { widthLocal = state.widthDp.toFloat() }
    LaunchedEffect(state.heightDp) { heightLocal = state.heightDp.toFloat() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.more_notes),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.notes_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.notes_content_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { value ->
                            draft = value
                            scope.launch { context.saveNotesText(value) }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        placeholder = { Text(stringResource(R.string.notes_hint)) },
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.notes_width_title) +
                                "  " + stringResource(R.string.notes_dp_value, widthLocal.roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Slider(
                        value = widthLocal,
                        onValueChange = { widthLocal = it },
                        onValueChangeFinished = {
                            scope.launch { context.saveNotesWidthDp(widthLocal.roundToInt()) }
                        },
                        valueRange = NotesSettingsKeys.MIN_WIDTH_DP.toFloat()..NotesSettingsKeys.MAX_WIDTH_DP.toFloat(),
                        steps = 19,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.notes_height_title) +
                                "  " + stringResource(R.string.notes_dp_value, heightLocal.roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Slider(
                        value = heightLocal,
                        onValueChange = { heightLocal = it },
                        onValueChangeFinished = {
                            scope.launch { context.saveNotesHeightDp(heightLocal.roundToInt()) }
                        },
                        valueRange = NotesSettingsKeys.MIN_HEIGHT_DP.toFloat()..NotesSettingsKeys.MAX_HEIGHT_DP.toFloat(),
                        steps = 17,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.notes_animation_title),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpandPanelAnimationSpeed.entries.forEach { option ->
                            val selected = state.speed == option
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                onClick = {
                                    scope.launch { context.saveNotesAnimationSpeed(option) }
                                }
                            ) {
                                Text(
                                    text = stringResource(
                                        when (option) {
                                            ExpandPanelAnimationSpeed.FAST -> R.string.feature_animation_fast
                                            ExpandPanelAnimationSpeed.NORMAL -> R.string.feature_animation_normal
                                            ExpandPanelAnimationSpeed.ELEGANT -> R.string.feature_animation_elegant
                                        }
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
