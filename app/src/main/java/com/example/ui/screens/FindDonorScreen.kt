package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AvailabilityStatus
import com.example.data.model.BloodGroup
import com.example.data.model.BloodRequest
import com.example.data.model.DonorProfile
import com.example.data.model.GamificationUtils
import com.example.data.model.MADHUPUR_UNIONS_AND_AREAS
import com.example.data.model.PhonePrivacy
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.BloodGroupFilterStrip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.UrgentMatchAlertBanner
import com.example.ui.components.dialPhone
import com.example.ui.components.sendSms
import com.example.ui.viewmodel.UiState

@Composable
fun FindDonorScreen(
    donorsState: UiState<List<DonorProfile>>,
    myProfile: DonorProfile?,
    selectedBloodGroup: BloodGroup?,
    areaQuery: String,
    onlyAvailable: Boolean,
    matchingUrgentAlerts: List<BloodRequest>,
    needsNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSelectBloodGroup: (BloodGroup?) -> Unit,
    onAreaQueryChange: (String) -> Unit,
    onToggleOnlyAvailable: (Boolean) -> Unit,
    onGoToRequests: () -> Unit,
    onGoToProfile: () -> Unit,
) {
    val context = LocalContext.current

    val filteredDonors = remember(donorsState, selectedBloodGroup, areaQuery, onlyAvailable) {
        val list = (donorsState as? UiState.Success)?.data ?: emptyList()
        val q = areaQuery.trim()
        list.filter { donor ->
            val groupMatch = selectedBloodGroup == null || donor.bloodGroup == selectedBloodGroup.code
            val availMatch = !onlyAvailable || donor.availabilityStatus == AvailabilityStatus.AVAILABLE.key
            val areaMatch = q.isEmpty() ||
                donor.area.contains(q, ignoreCase = true) ||
                donor.division.contains(q, ignoreCase = true) ||
                donor.name.contains(q, ignoreCase = true)
            groupMatch && availMatch && areaMatch
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HomeHeaderCard(
                    myProfile = myProfile,
                    totalDonors = (donorsState as? UiState.Success)?.data?.size ?: 0,
                    onGoToProfile = onGoToProfile,
                    onGoToRequests = onGoToRequests,
                )
            }

            if (needsNotificationPermission) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                text = "আপনার এলাকার জরুরি রক্তের অ্যালার্ট পেতে নোটিফিকেশন চালু করুন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.testTag("enable_notifications_button"),
                            ) {
                                Text("চালু করুন", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (matchingUrgentAlerts.isNotEmpty()) {
                item {
                    UrgentMatchAlertBanner(
                        alerts = matchingUrgentAlerts,
                        onViewRequests = onGoToRequests,
                        onCall = { phone -> dialPhone(context, phone) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "মধুপুর উপজেলার রক্তদাতা খুঁজুন",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    BloodGroupFilterStrip(
                        selected = selectedBloodGroup,
                        onSelect = onSelectBloodGroup,
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = areaQuery.isBlank(),
                                onClick = { onAreaQueryChange("") },
                                label = { Text("সব এলাকা/ইউনিয়ন") },
                            )
                        }
                        items(MADHUPUR_UNIONS_AND_AREAS) { unionName ->
                            val isSelected = areaQuery.equals(unionName, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onAreaQueryChange(if (isSelected) "" else unionName)
                                },
                                label = { Text(unionName) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = areaQuery,
                            onValueChange = onAreaQueryChange,
                            placeholder = { Text("মধুপুরের এলাকা / ইউনিয়ন / ওয়ার্ড...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = "খুঁজুন",
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("donor_area_search_input"),
                        )

                        FilterChip(
                            selected = onlyAvailable,
                            onClick = { onToggleOnlyAvailable(!onlyAvailable) },
                            label = { Text("প্রস্তুত") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier.testTag("donor_only_available_chip"),
                        )
                    }
                }
            }

            when (donorsState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(40.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        EmptyStateView(
                            title = "তথ্য লোড করতে সমস্যা হয়েছে",
                            subtitle = donorsState.message,
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredDonors.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "এই মুহূর্তে কোনো দাতা পাওয়া যায়নি",
                                subtitle = "অন্য রক্তের গ্রুপ বা আশপাশের এলাকা দিয়ে খুঁজুন, অথবা সরাসরি জরুরি অনুরোধ পোস্ট করুন।",
                                actionLabel = "জরুরি অনুরোধ করুন",
                                onAction = onGoToRequests,
                            )
                        }
                    } else {
                        items(filteredDonors, key = { it.userId.ifBlank { it.id } }) { donor ->
                            DonorCard(
                                donor = donor,
                                onCall = { dialPhone(context, donor.phone) },
                                onSms = {
                                    sendSms(
                                        context,
                                        donor.phone,
                                        "আসসালামু আলাইকুম, রক্তসেবা অ্যাপ থেকে যোগাযোগ করছি। জরুরি ${donor.bloodGroup} রক্তের প্রয়োজন।"
                                    )
                                },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderCard(
    myProfile: DonorProfile?,
    totalDonors: Int,
    onGoToProfile: () -> Unit,
    onGoToRequests: () -> Unit,
) {
    val countBn = GamificationUtils.toBengaliDigits(totalDonors.toString())
    Surface(
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_madhupur_icon_fg),
                                contentDescription = "রক্তসেবা মধুপুর উপজেলা লোগো",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Column {
                            Text(
                                text = "রক্তসেবা",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = "মধুপুর উপজেলা • দাতা: $countBn জন",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (myProfile != null) myProfile.bloodGroup else "নতুন দাতা",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onGoToRequests,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimary,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_post_request_cta"),
                    ) {
                        Text("জরুরি রক্ত চাই", fontWeight = FontWeight.Bold)
                    }
                    if (myProfile == null) {
                        OutlinedButton(
                            onClick = onGoToProfile,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_register_donor_cta"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("দাতা হন")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonorCard(
    donor: DonorProfile,
    onCall: () -> Unit,
    onSms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAvailable = donor.availabilityStatus == AvailabilityStatus.AVAILABLE.key
    val isPhoneHidden = donor.phonePrivacy == PhonePrivacy.ON_REQUEST_ONLY.key || donor.phone.isBlank()
    val donationsBn = GamificationUtils.toBengaliDigits(donor.totalDonations.toString())
    val lastDonationFormatted = GamificationUtils.formatIsoDateBengali(donor.lastDonationDate)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("donor_card_${donor.userId}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BloodGroupBadge(bloodGroup = donor.bloodGroup)

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = donor.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAvailable) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                        ) {
                            Text(
                                text = AvailabilityStatus.fromKey(donor.availabilityStatus).labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAvailable) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "${donor.area}, ${donor.division}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Text(
                        text = "সর্বশেষ দান: $lastDonationFormatted • মোট দান: $donationsBn বার",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isPhoneHidden) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "গোপনীয়তা",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "দাতা গোপনীয়তার জন্য সরাসরি নম্বর লুকিয়ে রেখেছেন",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("donor_call_${donor.userId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কল করুন")
                    }
                    OutlinedButton(
                        onClick = onSms,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("donor_sms_${donor.userId}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Message,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("মেসেজ")
                    }
                }
            }
        }
    }
}
