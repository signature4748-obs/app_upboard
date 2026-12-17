package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.I18n
import com.example.model.Language
import com.example.model.StudentRecord
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudentHeader(
    lang: Language,
    studentProfile: StudentRecord?,
    isAdmin: Boolean,
    onToggleLanguage: () -> Unit,
    onJoinRoomCode: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenAdminStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showRoomBar by remember { mutableStateOf(false) }
    var roomCodeInput by remember { mutableStateOf("") }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand trigger (5 quick taps or long-press opens Admin Studio)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = {
                                val now = System.currentTimeMillis()
                                tapCount = if (now - lastTapMs <= 1500L) tapCount + 1 else 1
                                lastTapMs = now
                                if (tapCount >= 5) {
                                    tapCount = 0
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenAdminStudio()
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenAdminStudio()
                            }
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("brand_admin_trigger"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(40.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_app_foreground_1797495087088),
                            contentDescription = "UP Board Arena",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSizeCompat()
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "UP Board Arena",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = I18n.t(lang, "कक्षा 10 व 12 · लाइव परीक्षा", "Class 10 & 12 · Exam Prep"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isAdmin) {
                        Surface(
                            onClick = onOpenAdminStudio,
                            shape = RoundedCornerShape(12.dp),
                            color = IndigoSoft,
                            border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("header_admin_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = I18n.t(lang, "एडमिन स्टूडियो", "Admin Studio"),
                                    tint = IndigoDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Room Code Toggle Button (48.dp min height)
                    Surface(
                        onClick = { showRoomBar = !showRoomBar },
                        shape = RoundedCornerShape(12.dp),
                        color = if (showRoomBar) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("header_room_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = I18n.t(lang, "रूम कोड दर्ज करें", "Enter Room Code"),
                                tint = if (showRoomBar) Color.White else IndigoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = I18n.t(lang, "कोड", "Code"),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showRoomBar) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Student Profile Pill (48.dp min height)
                    Surface(
                        onClick = onOpenProfile,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("header_profile_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = I18n.t(lang, "प्रोफ़ाइल", "Profile"),
                                tint = IndigoPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            val shortName = studentProfile?.studentName?.trim()?.split(" ")?.firstOrNull()
                            if (!shortName.isNullOrBlank()) {
                                Text(
                                    text = shortName.take(10),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Language Toggle (48.dp min touch target)
                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(12.dp),
                        color = IndigoSoft,
                        border = BorderStroke(1.dp, IndigoPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("header_lang_toggle")
                    ) {
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == Language.HI) "अ/A" else "A/अ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = IndigoDeep
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showRoomBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = roomCodeInput,
                        onValueChange = { roomCodeInput = it.uppercase().take(32) },
                        placeholder = {
                            Text(
                                text = I18n.t(lang, "रूम कोड (जैसे UP10SCI01)", "Room code (e.g. UP10SCI01)"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Go
                        ),
                        keyboardActions = KeyboardActions(
                            onGo = {
                                val clean = I18n.sanitizeRoomCode(roomCodeInput)
                                if (clean.length >= 3) {
                                    showRoomBar = false
                                    onJoinRoomCode(clean)
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("room_code_input")
                    )
                    Button(
                        onClick = {
                            val clean = I18n.sanitizeRoomCode(roomCodeInput)
                            if (clean.length >= 3) {
                                showRoomBar = false
                                onJoinRoomCode(clean)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("room_code_join_button")
                    ) {
                        Text(
                            text = I18n.t(lang, "जुड़ें", "Join"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.fillMaxSizeCompat(): Modifier = this.size(40.dp)
