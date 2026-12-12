package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.auth.normalizeDigitsToAscii
import com.example.data.model.ContactCategory
import com.example.data.model.DEFAULT_UPAZILA_LABEL
import com.example.data.model.EmergencyContact
import com.example.data.model.MADHUPUR_UNIONS_AND_AREAS
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SmoothOutlinedTextField
import com.example.ui.components.dialPhone
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyContactsScreen(
    contactsState: UiState<List<EmergencyContact>>,
    selectedCategory: ContactCategory?,
    areaQuery: String,
    isSubmitting: Boolean,
    onSelectCategory: (ContactCategory?) -> Unit,
    onAreaQueryChange: (String) -> Unit,
    onAddContact: (
        name: String,
        category: ContactCategory,
        division: String,
        area: String,
        phone: String,
        open24Hours: Boolean,
        onSuccess: () -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    var showAddSheet by remember { mutableStateOf(false) }

    val filteredContacts = remember(contactsState, selectedCategory, areaQuery) {
        val raw = (contactsState as? UiState.Success)?.data ?: emptyList()
        val q = areaQuery.trim()
        raw.filter { c ->
            val catMatch = selectedCategory == null || c.category == selectedCategory.key
            val queryMatch = q.isEmpty() ||
                c.name.contains(q, ignoreCase = true) ||
                c.area.contains(q, ignoreCase = true) ||
                c.division.contains(q, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("নম্বর যোগ করুন") },
                modifier = Modifier.testTag("add_contact_fab"),
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "জরুরি যোগাযোগ",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            text = "মধুপুর উপজেলা • হাসপাতাল, ব্লাড ব্যাংক ও অ্যাম্বুলেন্সে দ্রুত কল করুন",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = areaQuery,
                            onValueChange = onAreaQueryChange,
                            placeholder = { Text("হাসপাতাল, ব্লাড ব্যাংক বা এলাকা খুঁজুন...") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = "খুঁজুন")
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("contact_search_input"),
                        )
                    }
                }

                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("সবগুলো") },
                            )
                        }
                        items(ContactCategory.entries) { category ->
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    onSelectCategory(if (selectedCategory == category) null else category)
                                },
                                label = { Text(category.labelBn) },
                            )
                        }
                    }
                }

                when (contactsState) {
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
                                title = "তথ্য লোড করা যায়নি",
                                subtitle = contactsState.message,
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (filteredContacts.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = "কোনো জরুরি যোগাযোগ মেলেনি",
                                    subtitle = "অন্য এলাকা বা বিভাগ দিয়ে খুঁজুন অথবা আপনার এলাকার নির্ভরযোগ্য নম্বর যোগ করুন।",
                                )
                            }
                        } else {
                            items(filteredContacts, key = { it.id.ifBlank { it.phone + it.name } }) { contact ->
                                EmergencyContactCard(
                                    contact = contact,
                                    onCall = { dialPhone(context, contact.phone) },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddEmergencyContactSheet(
            isSubmitting = isSubmitting,
            onDismiss = { showAddSheet = false },
            onSubmit = { name, category, division, area, phone, open24 ->
                onAddContact(name, category, division, area, phone, open24) {
                    showAddSheet = false
                }
            },
        )
    }
}

@Composable
private fun EmergencyContactCard(
    contact: EmergencyContact,
    onCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val category = ContactCategory.fromKey(contact.category)
    val icon = when (category) {
        ContactCategory.HOSPITAL -> Icons.Filled.LocalHospital
        ContactCategory.BLOOD_BANK -> Icons.Filled.Bloodtype
        ContactCategory.AMBULANCE -> Icons.Filled.AirportShuttle
        ContactCategory.HELPLINE -> Icons.Filled.SupportAgent
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = category.labelBn,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = category.labelBn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (contact.open24Hours) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "২৪ ঘণ্টা",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${contact.area}, ${contact.division}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = contact.phone,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Button(
                onClick = onCall,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("contact_call_${contact.phone}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "কল করুন",
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("কল", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddEmergencyContactSheet(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        category: ContactCategory,
        division: String,
        area: String,
        phone: String,
        open24Hours: Boolean,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ContactCategory.HOSPITAL) }
    var area by remember { mutableStateOf(MADHUPUR_UNIONS_AND_AREAS.first()) }
    val phoneState = rememberTextFieldState()
    var open24Hours by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "নতুন জরুরি যোগাযোগ যুক্ত করুন (মধুপুর উপজেলা)",
                style = MaterialTheme.typography.titleLarge,
            )

            Text("ধরন", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContactCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelBn) },
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("হাসপাতাল / ব্লাড ব্যাংক / অ্যাম্বুলেন্সের নাম*") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text("মধুপুরের ইউনিয়ন / এলাকা বেছে নিন", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MADHUPUR_UNIONS_AND_AREAS.forEach { unionName ->
                    FilterChip(
                        selected = area == unionName,
                        onClick = { area = unionName },
                        label = { Text(unionName) },
                    )
                }
            }

            OutlinedTextField(
                value = area,
                onValueChange = { area = it },
                label = { Text("এলাকা / ঠিকানা*") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            SmoothOutlinedTextField(
                state = phoneState,
                label = "ফোন নম্বর*",
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("২৪ ঘণ্টা খোলা থাকে", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = open24Hours, onCheckedChange = { open24Hours = it })
            }

            Button(
                onClick = { onSubmit(name, category, DEFAULT_UPAZILA_LABEL, area, normalizeDigitsToAscii(phoneState.text.toString()), open24Hours) },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("সংরক্ষণ করুন")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
