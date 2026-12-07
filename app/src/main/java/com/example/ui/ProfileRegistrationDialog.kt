package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileRegistrationSheet(
    existingProfile: UserProfile?,
    suggestedName: String,
    isFirstRegistration: Boolean,
    onSave: (displayName: String, className: String, institution: String, schoolWebsiteUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var displayName by remember(existingProfile, suggestedName) {
        mutableStateOf(
            existingProfile?.displayName?.ifBlank { suggestedName } ?: suggestedName
        )
    }
    var className by remember(existingProfile) {
        mutableStateOf(existingProfile?.className ?: "")
    }
    var institution by remember(existingProfile) {
        mutableStateOf(existingProfile?.institution ?: "")
    }
    var schoolWebsiteUrl by remember(existingProfile) {
        mutableStateOf(existingProfile?.schoolWebsiteUrl ?: "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isFirstRegistration) "Анкета ученика" else "Редактировать профиль",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Укажите имя, класс и учебное заведение — так будет проще искать сайт вашей школы и участвовать в рейтинге.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    displayName = it.take(60)
                    errorText = null
                },
                label = { Text("Имя и фамилия *") },
                placeholder = { Text("Например, Артём Соколов") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )

            OutlinedTextField(
                value = className,
                onValueChange = { className = it.take(30) },
                label = { Text("Класс или группа") },
                placeholder = { Text("Например, 9А или ИС-21") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_class_input")
            )

            OutlinedTextField(
                value = institution,
                onValueChange = { institution = it.take(120) },
                label = { Text("Учебное заведение") },
                placeholder = { Text("Школа №1543, Лицей или Колледж") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_institution_input")
            )

            OutlinedTextField(
                value = schoolWebsiteUrl,
                onValueChange = { schoolWebsiteUrl = it.take(300) },
                label = { Text("Сайт школы (необязательно)") },
                placeholder = { Text("https://sch1543.mskobr.ru") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_website_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val clean = displayName.trim()
                    if (clean.isEmpty()) {
                        errorText = "Введите имя, чтобы продолжить."
                    } else {
                        onSave(clean, className, institution, schoolWebsiteUrl)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_save_btn")
            ) {
                Text(if (isFirstRegistration) "Завершить регистрацию" else "Сохранить профиль")
            }

            if (isFirstRegistration) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Заполнить позже")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
