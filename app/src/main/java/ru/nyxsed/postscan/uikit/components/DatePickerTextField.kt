package ru.nyxsed.postscan.uikit.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import ru.nyxsed.postscan.R
import ru.nyxsed.postscan.core.util.Constants.DATE_MASK
import ru.nyxsed.postscan.core.util.Constants.isValidDate
import ru.nyxsed.postscan.core.util.MaskVisualTransformation

private const val DATE_LENGTH = 8

/**
 * Поле даты: цифры можно ввести с клавиатуры или выбрать барабанами по значку календаря
 *
 * @param selectedDate дата в формате "ddMMyyyy", при вводе может быть неполной
 */
@Composable
fun DatePickerTextField(
    label: String,
    selectedDate: String,
    onDateSelected: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    var fieldValue by remember { mutableStateOf(TextFieldValue(selectedDate)) }
    // дату могли поменять снаружи, например выбрать барабанами
    val shownValue =
        if (fieldValue.text == selectedDate) fieldValue
        else TextFieldValue(selectedDate, TextRange(selectedDate.length))

    // при входе в поле дата выделяется целиком, чтобы сразу набрать новую.
    // Ждём кадр, иначе нажатие переставит курсор и снимет выделение
    LaunchedEffect(isFocused) {
        if (isFocused) {
            withFrameNanos { }
            fieldValue = TextFieldValue(selectedDate, TextRange(0, selectedDate.length))
        }
    }

    val isError = selectedDate.length == DATE_LENGTH && !selectedDate.isValidDate()

    TextField(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .onFocusChanged { isFocused = it.isFocused },
        value = shownValue,
        onValueChange = { newValue ->
            val digits = newValue.text.filter { it in '0'..'9' }
            // лишние цифры не принимаются, чтобы не вытеснять уже набранные
            if (digits.length <= DATE_LENGTH) {
                fieldValue =
                    if (digits == newValue.text) newValue
                    else TextFieldValue(digits, TextRange(digits.length))
                if (digits != selectedDate) onDateSelected(digits)
            }
        },
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = if (isError) {
            { Text(stringResource(R.string.invalid_date)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        trailingIcon = {
            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    showDatePicker = true
                }
            ) {
                Icon(
                    contentDescription = stringResource(R.string.pick_date),
                    imageVector = Icons.Filled.DateRange
                )
            }
        },
        visualTransformation = MaskVisualTransformation(DATE_MASK),
    )

    if (showDatePicker) {
        WheelDatePickerDialog(
            initialDate = selectedDate,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                onDateSelected(it)
                showDatePicker = false
            }
        )
    }
}
