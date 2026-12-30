package com.example.dailyexercisetracker.presentation.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyexercisetracker.R
import com.example.dailyexercisetracker.domain.model.ThemeMode
import com.example.dailyexercisetracker.presentation.components.AppCard
import com.example.dailyexercisetracker.presentation.components.CenteredContent
import com.example.dailyexercisetracker.presentation.components.ConfirmDialog
import com.example.dailyexercisetracker.presentation.components.ScreenPadding
import com.example.dailyexercisetracker.presentation.components.ScreenTitle
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class SettingsDialog { RESET, RESTORE, TIME }

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(state, viewModel::onEvent)
}

@Composable
fun SettingsScreen(state: SettingsUiState, onEvent: (SettingsEvent) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val onReminderToggle = rememberReminderToggle(onEvent)

    val messageText = state.message?.let { stringResource(it.textRes) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            onEvent(SettingsEvent.MessageShown)
        }
    }

    Box {
        CenteredContent {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ScreenTitle(stringResource(R.string.nav_settings))
                SectionTitle(stringResource(R.string.section_appearance))
                ThemeSelector(state.settings.themeMode) { onEvent(SettingsEvent.ThemeSelected(it)) }

                SectionTitle(stringResource(R.string.section_notifications))
                AppCard {
                    ReminderRow(state.settings.reminderEnabled, onReminderToggle)
                    if (state.settings.reminderEnabled) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingRow(
                            title = stringResource(R.string.reminder_time),
                            subtitle = state.settings.reminderTime
                                .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
                            modifier = Modifier.clickable { dialog = SettingsDialog.TIME },
                        )
                    }
                }

                SectionTitle(stringResource(R.string.section_data))
                AppCard {
                    SettingRow(
                        title = stringResource(R.string.reset_today),
                        subtitle = stringResource(R.string.reset_today_hint),
                        modifier = Modifier.clickable { dialog = SettingsDialog.RESET },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingRow(
                        title = stringResource(R.string.restore_defaults),
                        subtitle = stringResource(R.string.restore_defaults_hint),
                        modifier = Modifier.clickable { dialog = SettingsDialog.RESTORE },
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    val dismiss = { dialog = null }
    when (dialog) {
        SettingsDialog.RESET -> ConfirmDialog(
            title = stringResource(R.string.reset_today),
            text = stringResource(R.string.reset_today_message),
            confirmLabel = stringResource(R.string.reset),
            onConfirm = {
                dismiss()
                onEvent(SettingsEvent.ResetToday)
            },
            onDismiss = dismiss,
        )
        SettingsDialog.RESTORE -> ConfirmDialog(
            title = stringResource(R.string.restore_defaults),
            text = stringResource(R.string.restore_defaults_message),
            confirmLabel = stringResource(R.string.restore),
            onConfirm = {
                dismiss()
                onEvent(SettingsEvent.RestoreDefaults)
            },
            onDismiss = dismiss,
        )
        SettingsDialog.TIME -> ReminderTimeDialog(
            initialTime = state.settings.reminderTime,
            onConfirm = {
                dismiss()
                onEvent(SettingsEvent.ReminderTimeChanged(it))
            },
            onDismiss = dismiss,
        )
        null -> Unit
    }
}

/** Asks for the notification permission first where Android requires it (API 33+). */
@Composable
private fun rememberReminderToggle(onEvent: (SettingsEvent) -> Unit): (Boolean) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onEvent(
            if (granted) SettingsEvent.ReminderToggled(true) else SettingsEvent.NotificationPermissionDenied,
        )
    }
    return { enabled ->
        val needsPermission = enabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onEvent(SettingsEvent.ReminderToggled(enabled))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 12.dp).semantics { heading() },
    )
}

@Composable
private fun ThemeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size),
            ) {
                val label = when (mode) {
                    ThemeMode.SYSTEM -> R.string.theme_system
                    ThemeMode.LIGHT -> R.string.theme_light
                    ThemeMode.DARK -> R.string.theme_dark
                }
                Text(stringResource(label), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ReminderRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    SettingRow(
        title = stringResource(R.string.daily_reminder),
        subtitle = stringResource(R.string.daily_reminder_hint),
        modifier = Modifier.toggleable(value = enabled, role = Role.Switch, onValueChange = onToggle),
    ) {
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val picker = rememberTimePickerState(initialTime.hour, initialTime.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time)) },
        text = {
            Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), Alignment.Center) {
                TimePicker(picker)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(picker.hour, picker.minute)) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private val SettingsMessage.textRes: Int
    get() = when (this) {
        SettingsMessage.RESET_DONE -> R.string.message_reset_done
        SettingsMessage.RESTORE_DONE -> R.string.message_restore_done
        SettingsMessage.PERMISSION_DENIED -> R.string.message_permission_denied
    }
