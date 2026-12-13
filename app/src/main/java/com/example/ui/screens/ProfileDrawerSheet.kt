package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AdminExperienceMode
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.UserProfile
import com.example.ui.components.CircularStudioLogo
import com.example.ui.components.MagneticActionButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepNavyTeal
import com.example.ui.theme.LocalStudioColors
import com.example.util.LocationVerificationHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDrawerSheet(
    userProfile: UserProfile?,
    currentEmail: String,
    currentName: String,
    isSuperAdmin: Boolean,
    adminMode: AdminExperienceMode,
    studioConfig: StudioConfig,
    isDarkTheme: Boolean,
    soundEnabled: Boolean,
    totalPhotosCount: Int,
    favoritedCount: Int,
    editRequestsCount: Int,
    totalEarningsInr: Long,
    unlockedCount: Int,
    totalClientsCount: Int,
    onlineClientsCount: Int,
    pendingActionsCount: Int,
    onDismiss: () -> Unit,
    onToggleAdminMode: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onRefreshGps: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onSaveStudioSettings: (StudioConfig) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var razorpayInput by remember(studioConfig.razorpayBaseUrl) { mutableStateOf(studioConfig.razorpayBaseUrl) }
    var whatsappInput by remember(studioConfig.whatsappUrl) { mutableStateOf(studioConfig.whatsappUrl) }
    var priceInput by remember(studioConfig.pricePerPhoto) { mutableStateOf(studioConfig.pricePerPhoto.toString()) }
    var studioNameInput by remember(studioConfig.studioName) { mutableStateOf(studioConfig.studioName) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(2.dp, if (isSuperAdmin) ChampagneGold else MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val avatar = userProfile?.avatarUrl.orEmpty()
                    if (avatar.isNotBlank() && avatar.startsWith("http")) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = userProfile?.displayName?.ifBlank { currentName } ?: currentName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSuperAdmin) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Super Admin",
                                tint = ChampagneGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = currentEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!userProfile?.phone.isNullOrBlank()) {
                        Text(
                            text = userProfile!!.phone,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Role Badge or Verified GPS Badge
            if (isSuperAdmin) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = ChampagneGold)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Super Admin Account", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Current Mode: ${if (adminMode == AdminExperienceMode.ADMIN_COMMAND) "Admin Command Center" else "Normal User View (Bypass Active)"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                MagneticActionButton(
                    text = if (adminMode == AdminExperienceMode.ADMIN_COMMAND) {
                        "Switch to Normal User View"
                    } else {
                        "Switch to Admin Command"
                    },
                    icon = Icons.Rounded.SwapHoriz,
                    containerColor = studioColors.darkChrome,
                    contentColor = Color.White,
                    testTagName = "drawer_mode_switcher_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onToggleAdminMode()
                        onDismiss()
                    }
                )
            } else {
                Surface(
                    onClick = onRefreshGps,
                    shape = RoundedCornerShape(14.dp),
                    color = studioColors.liveGreenContainer,
                    border = BorderStroke(1.dp, studioColors.liveGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = studioColors.liveGreen)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Live Verified GPS Location", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = userProfile?.locationLabel?.ifBlank { "Tap to refresh GPS" } ?: "Tap to refresh GPS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Stats Strip
            if (isSuperAdmin) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatMiniTile("Earnings", "₹$totalEarningsInr", Modifier.weight(1f))
                    StatMiniTile("Unlocked", "$unlockedCount", Modifier.weight(1f))
                    StatMiniTile("Clients", "$totalClientsCount ($onlineClientsCount live)", Modifier.weight(1.2f))
                    StatMiniTile("Pending", "$pendingActionsCount", Modifier.weight(0.9f))
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatMiniTile("Total Photos", "$totalPhotosCount", Modifier.weight(1f))
                    StatMiniTile("Favorited", "$favoritedCount", Modifier.weight(1f))
                    StatMiniTile("Edit Requests", "$editRequestsCount", Modifier.weight(1f))
                }
            }

            // Meet SMART SUBHA In-App Portfolio Link
            MagneticActionButton(
                text = "Meet SMART SUBHA (smartsubha.ai.studio)",
                icon = Icons.Rounded.Language,
                containerColor = Color(0xFF0D1114),
                contentColor = Color.White,
                borderColor = ChampagneGold.copy(alpha = 0.75f),
                testTagName = "drawer_meet_smart_subha_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onDismiss()
                    onOpenPortfolio()
                }
            )

            // Client Direct WhatsApp Button OR Admin Studio Settings
            if (!isSuperAdmin) {
                MagneticActionButton(
                    text = "WhatsApp Studio (+91 ${StudioConstants.DEFAULT_WHATSAPP_NUMBER})",
                    icon = Icons.Rounded.Chat,
                    containerColor = DeepNavyTeal,
                    contentColor = Color.White,
                    testTagName = "drawer_whatsapp_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val wa = studioConfig.whatsappUrl.ifBlank { StudioConstants.DEFAULT_WHATSAPP_URL }
                        LocationVerificationHelper.openExternalUrl(context, wa)
                    }
                )
            } else {
                HorizontalDivider(color = studioColors.glassBorder)
                Text("Studio Settings (Live Sync)", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = studioNameInput,
                    onValueChange = { studioNameInput = it },
                    label = { Text("Studio Brand Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = razorpayInput,
                    onValueChange = { razorpayInput = it },
                    label = { Text("Razorpay.me Base URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_razorpay_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("settings_price_input")
                    )
                    OutlinedTextField(
                        value = whatsappInput,
                        onValueChange = { whatsappInput = it },
                        label = { Text("WhatsApp Link") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("settings_whatsapp_input")
                    )
                }
                MagneticActionButton(
                    text = "Save Studio Settings",
                    icon = Icons.Rounded.Save,
                    containerColor = DeepNavyTeal,
                    contentColor = Color.White,
                    testTagName = "save_studio_settings_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val parsedPrice = priceInput.toLongOrNull()?.coerceIn(1L, 100000L) ?: 5L
                        onSaveStudioSettings(
                            studioConfig.copy(
                                studioName = studioNameInput.trim().ifBlank { studioConfig.studioName },
                                razorpayBaseUrl = razorpayInput.trim().ifBlank { studioConfig.razorpayBaseUrl },
                                whatsappUrl = whatsappInput.trim().ifBlank { studioConfig.whatsappUrl },
                                pricePerPhoto = parsedPrice
                            )
                        )
                    }
                )
            }

            HorizontalDivider(color = studioColors.glassBorder)

            // Appearance & Sound Toggles
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Deep Midnight Dark Theme", style = MaterialTheme.typography.titleSmall)
                    Text("Synced across your sessions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = isDarkTheme,
                    onCheckedChange = { onToggleTheme() },
                    modifier = Modifier.testTag("drawer_dark_mode_switch")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("In-App Chime Notifications", style = MaterialTheme.typography.titleSmall)
                    Text("Soft chime on new deliveries & approvals", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = soundEnabled,
                    onCheckedChange = { onToggleSound() },
                    modifier = Modifier.testTag("drawer_sound_switch")
                )
            }

            // Sign Out
            MagneticActionButton(
                text = "Sign Out",
                icon = Icons.AutoMirrored.Rounded.Logout,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                shimmerEnabled = false,
                testTagName = "drawer_sign_out_button",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    onDismiss()
                    onSignOut()
                }
            )
        }
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
