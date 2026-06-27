package com.example.ui

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: MainViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isVerifyingSelfie by viewModel.isVerifyingSelfie.collectAsStateWithLifecycle()
    val verificationProgress by viewModel.verificationProgress.collectAsStateWithLifecycle()

    val context = LocalContext.current

    var editName by remember { mutableStateOf(userProfile.name) }
    var editBio by remember { mutableStateOf(userProfile.bio) }
    var editInterests by remember { mutableStateOf(userProfile.interests) }
    var editGender by remember { mutableStateOf(userProfile.gender) }

    var isEditing by remember { mutableStateOf(false) }
    var showPremiumPanel by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(userProfile) {
        if (!isEditing) {
            editName = userProfile.name
            editBio = userProfile.bio
            editInterests = userProfile.interests
            editGender = userProfile.gender
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = viewModel.t("profile_tab"),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_avatar_card"),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (editName.isNotEmpty()) editName.take(1).uppercase() else "A",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = editName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (userProfile.isVerifiedBySelfie) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified",
                                tint = Color(0xFF3897F0),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (userProfile.isPremium) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = viewModel.t("premium_badge"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!userProfile.isVerifiedBySelfie) {
                        if (isVerifyingSelfie) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LinearProgressIndicator(
                                    progress = { verificationProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = viewModel.t("verify_progress"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startSelfieVerification() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("verify_selfie_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(imageVector = Icons.Default.Face, contentDescription = "Selfie")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = viewModel.t("verify_btn"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Verified",
                                tint = Color.Green
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Профиль подтвержден селфи-сканированием",
                                color = Color.Green,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        if (!userProfile.isPremium) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("premium_ad_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Premium",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = viewModel.t("premium_banner_title"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = viewModel.t("premium_banner_sub"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showPremiumPanel = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("premium_open_dialog_btn")
                        ) {
                            Text(viewModel.t("premium_buy_btn"))
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_details_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Отредактировать анкету",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = {
                                if (isEditing) {
                                    viewModel.updateProfileInfo(editName, editBio, editInterests, editGender)
                                    isEditing = false
                                } else {
                                    isEditing = true
                                }
                            },
                            modifier = Modifier.testTag("edit_profile_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Default.Save else Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isEditing) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Имя") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_name_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Ваш пол:", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Мужской", "Женский").forEach { g ->
                                val isSelected = editGender == g
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { editGender = g },
                                    label = { Text(g) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it },
                            label = { Text(viewModel.t("bio_title")) },
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_bio_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = editInterests,
                            onValueChange = { editInterests = it },
                            label = { Text(viewModel.t("interests_title")) },
                            placeholder = { Text("через запятую") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_interests_input")
                        )
                    } else {
                        Text(
                            text = viewModel.t("bio_title"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = editBio.ifEmpty { "Не указано" },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = viewModel.t("interests_title"),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = editInterests.ifEmpty { "Не указано" },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Телефон",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = userProfile.phone.ifEmpty { "Не указано" },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            AnalyticsCard(viewModel)
        }

        item {
            SettingsCard(viewModel)
        }

        item {
            DataManagementCard(
                viewModel = viewModel,
                onDeleteClick = { showDeleteConfirmDialog = true }
            )
        }
    }

    if (showPremiumPanel) {
        PremiumPaymentDialog(
            viewModel = viewModel,
            onDismiss = { showPremiumPanel = false }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("delete_acc_confirm_yes")
                ) {
                    Text(viewModel.t("delete_acc_yes"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(viewModel.t("delete_acc_no"))
                }
            },
            title = { Text(viewModel.t("delete_acc_btn")) },
            text = { Text(viewModel.t("delete_acc_confirm")) }
        )
    }
}

@Composable
fun AnalyticsCard(viewModel: MainViewModel) {
    val logs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val totalSwipes = logs.count { it.eventType == "swipe_like" || it.eventType == "swipe_pass" }
    val likesCount = logs.count { it.eventType == "swipe_like" }
    val msgCount = logs.count { it.eventType == "message_sent" }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analytics_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.BarChart,
                    contentDescription = "Analytics",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = viewModel.t("analytics_title"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Свайпы", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        Text(totalSwipes.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Лайки", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        Text(likesCount.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Сообщения", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        Text(msgCount.toString(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val json = viewModel.exportDataAsJson()
                        Toast.makeText(context, "JSON экспортирован: ${json.take(60)}...", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_json_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = "JSON", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("JSON", fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val csv = viewModel.exportDataAsCsv()
                        Toast.makeText(context, "CSV экспортирован: ${csv.take(60)}...", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_csv_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = "CSV", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("CSV", fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsCard(viewModel: MainViewModel) {
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = viewModel.t("settings_title"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(viewModel.t("settings_lang"), style = MaterialTheme.typography.bodyMedium)
                Row {
                    FilterChip(
                        selected = userProfile.language == "ru",
                        onClick = { viewModel.updateLanguage("ru") },
                        label = { Text("RU") },
                        modifier = Modifier.testTag("lang_ru_btn")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = userProfile.language == "en",
                        onClick = { viewModel.updateLanguage("en") },
                        label = { Text("EN") },
                        modifier = Modifier.testTag("lang_en_btn")
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(viewModel.t("settings_theme"), style = MaterialTheme.typography.bodyMedium)
                Row {
                    listOf("light", "dark").forEach { theme ->
                        val isSelected = userProfile.appTheme == theme
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.updateTheme(theme) },
                            label = { Text(if (theme == "light") "Light" else "Dark") },
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .testTag("theme_btn_$theme")
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(viewModel.t("two_factor_auth"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Код подтверждения при входе", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = userProfile.isTwoFactorEnabled,
                    onCheckedChange = { viewModel.toggleTwoFactor(it) },
                    modifier = Modifier.testTag("two_factor_toggle")
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(viewModel.t("biometrics"), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("Вход по отпечатку пальца", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = userProfile.isBiometricsEnabled,
                    onCheckedChange = { viewModel.toggleBiometrics(it) },
                    modifier = Modifier.testTag("biometrics_toggle")
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = viewModel.t("notif_settings"),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(viewModel.t("notif_likes"), style = MaterialTheme.typography.bodySmall)
                Checkbox(
                    checked = userProfile.notifyNewLikes,
                    onCheckedChange = { viewModel.updateNotificationToggles(it, userProfile.notifyNewMessages, userProfile.notifyImportantUpdates) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(viewModel.t("notif_messages"), style = MaterialTheme.typography.bodySmall)
                Checkbox(
                    checked = userProfile.notifyNewMessages,
                    onCheckedChange = { viewModel.updateNotificationToggles(userProfile.notifyNewLikes, it, userProfile.notifyImportantUpdates) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(viewModel.t("notif_updates"), style = MaterialTheme.typography.bodySmall)
                Checkbox(
                    checked = userProfile.notifyImportantUpdates,
                    onCheckedChange = { viewModel.updateNotificationToggles(userProfile.notifyNewLikes, userProfile.notifyNewMessages, it) }
                )
            }
        }
    }
}

@Composable
fun DataManagementCard(viewModel: MainViewModel, onDeleteClick: () -> Unit) {
    val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()
    val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("data_mgmt_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CloudQueue,
                    contentDescription = "Data Management",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = viewModel.t("data_management"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isSyncingCloud) {
                Column {
                    LinearProgressIndicator(
                        progress = { syncProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = viewModel.t("sync_progress"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.syncCloudData() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_sync_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.CloudUpload, contentDescription = "Cloud")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(viewModel.t("cloud_sync_btn"))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDeleteClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delete_acc_btn"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete")
                Spacer(modifier = Modifier.width(8.dp))
                Text(viewModel.t("delete_acc_btn"))
            }
        }
    }
}

@Composable
fun PremiumPaymentDialog(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val currentMethod by viewModel.selectedPaymentMethod.collectAsStateWithLifecycle()
    val isPaying by viewModel.isPaying.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = { if (!isPaying) onDismiss() },
        confirmButton = {
            if (isPaying) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            } else {
                Button(
                    onClick = {
                        viewModel.purchaseSubscription("Aesthetics Gold Premium", 299)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_payment_btn")
                ) {
                    Text(viewModel.t("pay_now") + " (299₽)")
                }
            }
        },
        dismissButton = {
            if (!isPaying) {
                TextButton(onClick = onDismiss) {
                    Text(viewModel.t("delete_acc_no"))
                }
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CreditCard,
                    contentDescription = "Payment",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(viewModel.t("payment_title"))
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Активация безлимитного статуса и расширенных фильтров.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = viewModel.t("payment_method"),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))

                listOf(
                    "SBP" to "Система Быстрых Платежей (СБП)",
                    "CARD" to "Банковская Карта (Мир, Visa)",
                    "SBERPAY" to "SberPay"
                ).forEach { (methodCode, methodName) ->
                    val isSelected = currentMethod == methodCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent
                            )
                            .clickable { if (!isPaying) viewModel.selectedPaymentMethod.value = methodCode }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { if (!isPaying) viewModel.selectedPaymentMethod.value = methodCode }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = methodName, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    )
}
