package com.wit.jasonfagerberg.nightsout.home.ui

import android.app.TimePickerDialog
import android.content.ContextWrapper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.wit.jasonfagerberg.nightsout.R
import java.util.Calendar

@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialogWrapper(
    context: android.content.Context,
    initialHour: Int,
    initialMinute: Int,
    use24HourTime: Boolean,
    onTimeSet: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val currentOnTimeSet by rememberUpdatedState(onTimeSet)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    DisposableEffect(context, initialHour, initialMinute, use24HourTime) {
        val activity = findActivity(context)
        if (activity == null) {
            currentOnDismiss()
            onDispose {}
        } else {
            val converter = com.wit.jasonfagerberg.nightsout.utils.Converter()
            val themeRes = converter.appThemeToDialogTheme[R.style.AppTheme]
            val dialog = TimePickerDialog(
                android.view.ContextThemeWrapper(context, themeRes),
                TimePickerDialog.OnTimeSetListener { _, hour, minute ->
                    currentOnTimeSet(hour, minute)
                },
                initialHour, initialMinute, use24HourTime
            ).apply {
                setButton(TimePickerDialog.BUTTON_NEUTRAL, "Now") { _, _ ->
                    val now = Calendar.getInstance()
                    currentOnTimeSet(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
                    dismiss()
                }
                setOnDismissListener { currentOnDismiss() }
                show()
            }
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
}

private fun findActivity(context: android.content.Context): android.app.Activity? {
    var ctx = context
    while (ctx is ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private const val MINUTES_PER_HOUR: Int = 60

internal fun convertToMinutes(timeMin: Int): Int = if (timeMin == -1) 0 else timeMin % MINUTES_PER_HOUR
internal fun convertToHours(timeMin: Int): Int = if (timeMin == -1) 0 else timeMin / MINUTES_PER_HOUR
