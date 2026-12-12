package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.auth.normalizeDigitsToAscii
import com.example.data.model.AltruismBadge
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BloodGroup
import com.example.data.model.DEFAULT_UPAZILA_LABEL
import com.example.data.model.DonorProfile
import com.example.data.model.GamificationUtils
import com.example.data.model.MADHUPUR_UNIONS_AND_AREAS
import com.example.data.model.PhonePrivacy
import com.example.ui.components.SmoothOutlinedTextField
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DonorProfileScreen(
    myProfileState: UiState<DonorProfile?>,
    privatePhone: String,
    defaultVerifiedPhone: String,
    defaultDisplayName: String,
    isSubmitting: Boolean,
    needsNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSaveProfile: (
        existingProfile: DonorProfile?,
        name: String,
        bloodGroup: BloodGroup,
        division: String,
        area: String,
        lastDonationDate: String,
        availability: AvailabilityStatus,
        privacy: PhonePrivacy,
        phone: String,
        totalDonations: Int,
        emergencyResponses: Int,
        alertsEnabled: Boolean,
    ) -> Unit,
    onToggleAvailability: (DonorProfile) -> Unit,
    onRecordDonation: (DonorProfile, String, Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val existing = (myProfileState as? UiState.Success)?.data

    var name by remember(existing?.userId, defaultDisplayName) {
        mutableStateOf(existing?.name?.ifBlank { defaultDisplayName } ?: defaultDisplayName)
    }
    var selectedBloodGroup by remember(existing?.bloodGroup) {
        mutableStateOf(
            BloodGroup.fromCode(existing?.bloodGroup ?: "") ?: BloodGroup.O_POS
        )
    }
    var division by remember(existing?.division) {
        mutableStateOf(existing?.division?.ifBlank { DEFAULT_UPAZILA_LABEL } ?: DEFAULT_UPAZILA_LABEL)
    }
    var area by remember(existing?.area) {
        mutableStateOf(existing?.area?.ifBlank { MADHUPUR_UNIONS_AND_AREAS.first() } ?: MADHUPUR_UNIONS_AND_AREAS.first())
    }
    val phoneState = rememberTextFieldState(
        initialText = privatePhone.ifBlank { existing?.phone?.ifBlank { defaultVerifiedPhone } ?: defaultVerifiedPhone }
    )
    var lastDonationDate by remember(existing?.lastDonationDate) {
        mutableStateOf(existing?.lastDonationDate ?: "")
    }
    var availability by remember(existing?.availabilityStatus) {
        mutableStateOf(AvailabilityStatus.fromKey(existing?.availabilityStatus ?: AvailabilityStatus.AVAILABLE.key))
    }
    var privacy by remember(existing?.phonePrivacy) {
        mutableStateOf(PhonePrivacy.fromKey(existing?.phonePrivacy ?: PhonePrivacy.PUBLIC_TO_VERIFIED.key))
    }
    val totalDonationsState = rememberTextFieldState(
        initialText = (existing?.totalDonations ?: 0L).toString()
    )
    var alertsEnabled by remember(existing?.alertsEnabled) {
        mutableStateOf(existing?.alertsEnabled ?: true)
    }

    LaunchedEffect(existing, privatePhone, defaultVerifiedPhone) {
        if (existing != null) {
            name = existing.name
            selectedBloodGroup = BloodGroup.fromCode(existing.bloodGroup) ?: BloodGroup.O_POS
            division = existing.division
            area = existing.area
            val resolvedPhone = privatePhone.ifBlank { existing.phone.ifBlank { defaultVerifiedPhone } }
            if (phoneState.text.isBlank() && resolvedPhone.isNotBlank()) {
                phoneState.setTextAndPlaceCursorAtEnd(resolvedPhone)
            }
            lastDonationDate = existing.lastDonationDate
            availability = AvailabilityStatus.fromKey(existing.availabilityStatus)
            privacy = PhonePrivacy.fromKey(existing.phonePrivacy)
            totalDonationsState.setTextAndPlaceCursorAtEnd(existing.totalDonations.toString())
            alertsEnabled = existing.alertsEnabled
        } else if (phoneState.text.isBlank() && defaultVerifiedPhone.isNotBlank()) {
            phoneState.setTextAndPlaceCursorAtEnd(defaultVerifiedPhone)
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showRecordDonationDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (existing == null) "রক্তদাতা নিবন্ধন" else "আমার দাতা প্রোফাইল",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "মধুপুর উপজেলা • রক্তদান ট্র্যাক ও ব্যাজ অর্জন করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "সাইন আউট",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("সাইন আউট")
                    }
                }
            }

            if (myProfileState is UiState.Loading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            // Gamification & Eligibility Card
            item {
                val parsedDonations = normalizeDigitsToAscii(totalDonationsState.text.toString())
                    .filter { it in '0'..'9' }
                    .toIntOrNull() ?: 0
                val totalDonations = existing?.totalDonations?.toInt() ?: parsedDonations
                val emergencyResponses = existing?.emergencyResponses?.toInt() ?: 0
                val unlockedBadges = existing?.badges?.ifEmpty {
                    GamificationUtils.computeUnlockedBadges(totalDonations, emergencyResponses)
                } ?: GamificationUtils.computeUnlockedBadges(totalDonations, emergencyResponses)

                GamificationAltruismCard(
                    hasRegisteredProfile = existing != null,
                    lastDonationDate = existing?.lastDonationDate ?: lastDonationDate,
                    totalDonations = totalDonations,
                    emergencyResponses = emergencyResponses,
                    unlockedBadgeIds = unlockedBadges,
                    onLogDonationClick = { showRecordDonationDialog = true },
                )
            }

            // Quick Availability & Urgent Local Alerts Controls
            if (existing != null) {
                item {
                    val isAvail = existing.availabilityStatus == AvailabilityStatus.AVAILABLE.key
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isAvail) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            }
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isAvail) "আপনি এখন রক্তদানের জন্য প্রস্তুত" else "আপনি এখন বিশ্রামে আছেন",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "এক ট্যাপেই দাতা তালিকায় আপনার অবস্থা পরিবর্তন করুন",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = isAvail,
                                onCheckedChange = { onToggleAvailability(existing) },
                                enabled = !isSubmitting,
                                modifier = Modifier.testTag("quick_availability_switch"),
                            )
                        }
                    }
                }
            }

            // Profile Form Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "দাতার তথ্য ফর্ম",
                            style = MaterialTheme.typography.titleLarge,
                        )

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("আপনার পূর্ণ নাম*") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input"),
                        )

                        Text("রক্তের গ্রুপ*", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BloodGroup.entries.forEach { bg ->
                                FilterChip(
                                    selected = selectedBloodGroup == bg,
                                    onClick = { selectedBloodGroup = bg },
                                    label = { Text(bg.code, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("profile_blood_${bg.name}"),
                                )
                            }
                        }

                        Text("মধুপুর উপজেলার ইউনিয়ন / এলাকা*", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            MADHUPUR_UNIONS_AND_AREAS.forEach { unionName ->
                                FilterChip(
                                    selected = area == unionName,
                                    onClick = {
                                        division = DEFAULT_UPAZILA_LABEL
                                        area = unionName
                                    },
                                    label = { Text(unionName) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = area,
                            onValueChange = { area = it },
                            label = { Text("স্থানীয় এলাকা / ইউনিয়ন / ওয়ার্ড*") },
                            placeholder = { Text("যেমন: মধুপুর পৌরসভা, ওয়ার্ড-৩") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_area_input"),
                        )

                        SmoothOutlinedTextField(
                            state = phoneState,
                            label = "মোবাইল নম্বর*",
                            placeholder = "যেমন: 017XXXXXXXX",
                            supportingText = if (defaultVerifiedPhone.isNotBlank() && phoneState.text.toString() == defaultVerifiedPhone) {
                                {
                                    Text(
                                        text = "ওটিপি দ্বারা যাচাইকৃত নম্বর (প্রোফাইলের সাথে যুক্ত)",
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            } else null,
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_phone_input"),
                        )

                        SmoothOutlinedTextField(
                            state = totalDonationsState,
                            label = "পূর্বে মোট কতবার রক্ত দিয়েছেন?",
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_total_donations_input"),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("সর্বশেষ রক্তদানের তারিখ", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = { showDatePicker = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_pick_date_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (lastDonationDate.isBlank()) "তারিখ নির্বাচন করুন (ঐচ্ছিক)"
                                        else GamificationUtils.formatIsoDateBengali(lastDonationDate)
                                    )
                                }
                                if (lastDonationDate.isNotBlank()) {
                                    IconButton(onClick = { lastDonationDate = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = "তারিখ মুছুন",
                                        )
                                    }
                                }
                            }
                        }

                        // Phone privacy setting
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text("ফোন নম্বর গোপনীয়তা", style = MaterialTheme.typography.labelLarge)
                            }
                            PhonePrivacy.entries.forEach { option ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    RadioButton(
                                        selected = privacy == option,
                                        onClick = { privacy = option },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(option.labelBn, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            option.descBn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Local urgency alert toggle
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.NotificationsActive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                        Column {
                                            Text(
                                                "জরুরি স্থানীয় অ্যালার্ট",
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                "এলাকায় উপযুক্ত রক্তের জরুরি প্রয়োজন হলে সতর্কবার্তা পান",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = alertsEnabled,
                                        onCheckedChange = { checked ->
                                            alertsEnabled = checked
                                            if (checked && needsNotificationPermission) {
                                                onRequestNotificationPermission()
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveProfile(
                                    existing,
                                    name,
                                    selectedBloodGroup,
                                    division,
                                    area,
                                    lastDonationDate,
                                    availability,
                                    privacy,
                                    normalizeDigitsToAscii(phoneState.text.toString()),
                                    normalizeDigitsToAscii(totalDonationsState.text.toString())
                                        .filter { it in '0'..'9' }
                                        .take(3)
                                        .toIntOrNull() ?: 0,
                                    existing?.emergencyResponses?.toInt() ?: 0,
                                    alertsEnabled,
                                )
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_profile_button"),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text(
                                    if (existing == null) "দাতা হিসেবে নিবন্ধন করুন" else "প্রোফাইল আপডেট করুন",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            lastDonationDate = fmt.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("নির্বাচন করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showRecordDonationDialog && existing != null) {
        var wasEmergency by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showRecordDonationDialog = false },
            title = { Text("নতুন রক্তদান রেকর্ড করুন") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "আজকের তারিখ (${GamificationUtils.formatIsoDateBengali(GamificationUtils.todayIso())}) অনুযায়ী আপনার মোট রক্তদান সংখ্যা +১ বাড়বে এবং ৯০ দিনের বিশ্রামকাল শুরু হবে।",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = wasEmergency,
                            onCheckedChange = { wasEmergency = it },
                        )
                        Text("এটি জরুরি অনুরোধে সাড়া ছিল")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRecordDonation(existing, GamificationUtils.todayIso(), wasEmergency)
                        showRecordDonationDialog = false
                    },
                    modifier = Modifier.testTag("confirm_record_donation_button"),
                ) {
                    Text("নিশ্চিত করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecordDonationDialog = false }) {
                    Text("বাতিল")
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamificationAltruismCard(
    hasRegisteredProfile: Boolean,
    lastDonationDate: String,
    totalDonations: Int,
    emergencyResponses: Int,
    unlockedBadgeIds: List<String>,
    onLogDonationClick: () -> Unit,
) {
    val nextEligibleIso = GamificationUtils.calculateNextEligibleIso(lastDonationDate)
    val daysLeft = GamificationUtils.daysRemainingUntilEligible(lastDonationDate)
    val progress = ((90 - daysLeft).coerceIn(0, 90)) / 90f

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = "মানবিক অবদান ও ব্যাজ",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = "${GamificationUtils.toBengaliDigits(unlockedBadgeIds.size.toString())}/৫ ব্যাজ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    value = GamificationUtils.toBengaliDigits(totalDonations.toString()),
                    label = "মোট রক্তদান",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    value = GamificationUtils.toBengaliDigits(emergencyResponses.toString()),
                    label = "জরুরি সাড়া",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    value = if (daysLeft == 0) "প্রস্তুত" else "${GamificationUtils.toBengaliDigits(daysLeft.toString())} দিন",
                    label = "পরবর্তী দান",
                    modifier = Modifier.weight(1f),
                )
            }

            // Next eligible donation date progress
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = when {
                            lastDonationDate.isBlank() -> "আপনি রক্তদানের জন্য সম্পূর্ণ প্রস্তুত আছেন!"
                            daysLeft == 0 -> "বিশ্রামকাল সম্পন্ন! আপনি আবার নিরাপদে রক্ত দিতে পারবেন।"
                            else -> "পরবর্তী যোগ্য তারিখ: ${GamificationUtils.formatIsoDateBengali(nextEligibleIso ?: "")}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (daysLeft == 0) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (daysLeft == 0) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    Text(
                        text = "প্রতিবার রক্তদানের পর ৯০ দিন (৩ মাস) বিশ্রাম শরীরের সুস্থতার জন্য নিরাপদ।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (hasRegisteredProfile) {
                OutlinedButton(
                    onClick = onLogDonationClick,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_donation_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("আজ রক্তদান করেছি (+১ যোগ করুন)", fontWeight = FontWeight.Bold)
                }
            }

            // Altruism Badges Grid
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AltruismBadge.entries.forEach { badge ->
                    val unlocked = badge.id in unlockedBadgeIds
                    BadgeChipCard(badge = badge, unlocked = unlocked)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BadgeChipCard(
    badge: AltruismBadge,
    unlocked: Boolean,
) {
    val icon: ImageVector = when (badge) {
        AltruismBadge.FIRST_DROP -> Icons.Filled.Bloodtype
        AltruismBadge.LIFE_SAVER -> Icons.Filled.Favorite
        AltruismBadge.BLOOD_AMBASSADOR -> Icons.Filled.WorkspacePremium
        AltruismBadge.NOBLE_DONOR -> Icons.Filled.MilitaryTech
        AltruismBadge.RAPID_RESPONDER -> Icons.Filled.FlashOn
    }

    Surface(
        color = if (unlocked) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (unlocked) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (unlocked) icon else Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (unlocked) {
                            MaterialTheme.colorScheme.onTertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column {
                Text(
                    text = badge.titleBn,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unlocked) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = badge.requirementBn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
