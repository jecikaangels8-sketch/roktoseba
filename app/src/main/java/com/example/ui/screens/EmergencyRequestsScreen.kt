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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.BloodGroup
import com.example.data.model.BloodRequest
import com.example.data.model.DEFAULT_UPAZILA_LABEL
import com.example.data.model.GamificationUtils
import com.example.data.model.MADHUPUR_UNIONS_AND_AREAS
import com.example.data.model.RequestStatus
import com.example.data.model.UrgencyLevel
import com.example.ui.components.BloodGroupBadge
import com.example.ui.components.BloodGroupFilterStrip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SmoothOutlinedTextField
import com.example.ui.components.dialPhone
import com.example.ui.components.shareBloodRequest
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyRequestsScreen(
    activeRequestsState: UiState<List<BloodRequest>>,
    myRequestsState: UiState<List<BloodRequest>>,
    currentUserId: String,
    defaultRequesterName: String,
    defaultPhone: String,
    selectedBloodGroup: BloodGroup?,
    isSubmitting: Boolean,
    onSelectBloodGroup: (BloodGroup?) -> Unit,
    onCreateRequest: (
        requesterName: String,
        bloodGroup: BloodGroup,
        hospitalName: String,
        division: String,
        area: String,
        bagsNeeded: Int,
        urgency: UrgencyLevel,
        contactPhone: String,
        patientNote: String,
        onSuccess: () -> Unit,
    ) -> Unit,
    onMarkRequestStatus: (String, RequestStatus) -> Unit,
    onReportRequest: (BloodRequest, String) -> Unit,
) {
    val context = LocalContext.current
    var showCreateSheet by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = Active Feed, 1 = My Requests
    var requestToReport by remember { mutableStateOf<BloodRequest?>(null) }

    val displayedRequests = remember(
        selectedTabIndex,
        activeRequestsState,
        myRequestsState,
        selectedBloodGroup,
    ) {
        val raw = if (selectedTabIndex == 0) {
            (activeRequestsState as? UiState.Success)?.data ?: emptyList()
        } else {
            (myRequestsState as? UiState.Success)?.data ?: emptyList()
        }
        if (selectedBloodGroup == null) raw else raw.filter { it.bloodGroup == selectedBloodGroup.code }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("রক্তের অনুরোধ করুন") },
                modifier = Modifier.testTag("create_request_fab"),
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
                            text = "জরুরি রক্তের অনুরোধ",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "মধুপুর উপজেলা, টাঙ্গাইল",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = selectedTabIndex == 0,
                                onClick = { selectedTabIndex = 0 },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                modifier = Modifier.testTag("requests_tab_active"),
                            ) {
                                Text("সক্রিয় অনুরোধ")
                            }
                            SegmentedButton(
                                selected = selectedTabIndex == 1,
                                onClick = { selectedTabIndex = 1 },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                modifier = Modifier.testTag("requests_tab_mine"),
                            ) {
                                Text("আমার অনুরোধ")
                            }
                        }
                    }
                }

                item {
                    BloodGroupFilterStrip(
                        selected = selectedBloodGroup,
                        onSelect = onSelectBloodGroup,
                    )
                }

                val currentState = if (selectedTabIndex == 0) activeRequestsState else myRequestsState
                when (currentState) {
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
                                title = "অনুরোধ লোড করা যায়নি",
                                subtitle = currentState.message,
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (displayedRequests.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = if (selectedTabIndex == 0) {
                                        "কোনো সক্রিয় অনুরোধ নেই"
                                    } else {
                                        "আপনি এখনো কোনো অনুরোধ করেননি"
                                    },
                                    subtitle = "জরুরি রক্তের প্রয়োজন হলে নিচের বাটনে ট্যাপ করে অনুরোধ পোস্ট করুন।",
                                    actionLabel = "নতুন অনুরোধ পোস্ট করুন",
                                    onAction = { showCreateSheet = true },
                                )
                            }
                        } else {
                            items(displayedRequests, key = { it.id }) { req ->
                                BloodRequestCard(
                                    request = req,
                                    isOwner = req.userId == currentUserId,
                                    onCall = { dialPhone(context, req.contactPhone) },
                                    onShare = { shareBloodRequest(context, req) },
                                    onMarkFulfilled = {
                                        onMarkRequestStatus(req.id, RequestStatus.FULFILLED)
                                    },
                                    onMarkExpired = {
                                        onMarkRequestStatus(req.id, RequestStatus.EXPIRED)
                                    },
                                    onReport = { requestToReport = req },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateBloodRequestSheet(
            defaultName = defaultRequesterName,
            defaultPhone = defaultPhone,
            isSubmitting = isSubmitting,
            onDismiss = { showCreateSheet = false },
            onSubmit = { name, group, hospital, division, area, bags, urgency, phone, note ->
                onCreateRequest(
                    name, group, hospital, division, area, bags, urgency, phone, note
                ) {
                    showCreateSheet = false
                }
            },
        )
    }

    if (requestToReport != null) {
        ReportRequestDialog(
            request = requestToReport!!,
            onDismiss = { requestToReport = null },
            onConfirm = { reason ->
                onReportRequest(requestToReport!!, reason)
                requestToReport = null
            },
        )
    }
}

@Composable
private fun BloodRequestCard(
    request: BloodRequest,
    isOwner: Boolean,
    onCall: () -> Unit,
    onShare: () -> Unit,
    onMarkFulfilled: () -> Unit,
    onMarkExpired: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val urgency = UrgencyLevel.fromKey(request.urgency)
    val status = RequestStatus.fromKey(request.status)
    val bagsBn = GamificationUtils.toBengaliDigits(request.bagsNeeded.toString())

    val urgencyBg = when (urgency) {
        UrgencyLevel.CRITICAL -> MaterialTheme.colorScheme.error
        UrgencyLevel.HIGH -> MaterialTheme.colorScheme.tertiary
        UrgencyLevel.NORMAL -> MaterialTheme.colorScheme.secondary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (urgency == UrgencyLevel.CRITICAL && status == RequestStatus.ACTIVE) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        } else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("request_card_${request.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BloodGroupBadge(bloodGroup = request.bloodGroup)

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = urgencyBg,
                        ) {
                            Text(
                                text = urgency.labelBn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "$bagsBn ব্যাগ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (status != RequestStatus.ACTIVE) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = status.labelBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalHospital,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = request.hospitalName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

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
                            text = "${request.area}, ${request.division}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (!isOwner && status == RequestStatus.ACTIVE) {
                    IconButton(
                        onClick = onReport,
                        modifier = Modifier.testTag("report_request_${request.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = "ভুয়া বা মেয়াদোত্তীর্ণ অনুরোধ রিপোর্ট করুন",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (request.patientNote.isNotBlank()) {
                Text(
                    text = "বিবরণ: ${request.patientNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = "আবেদনকারী: ${request.requesterName} • ${request.contactPhone}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (status == RequestStatus.ACTIVE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("request_call_${request.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("কল করুন")
                    }
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("request_share_${request.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("শেয়ার")
                    }
                }

                if (isOwner) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onMarkFulfilled,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("request_fulfill_${request.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("রক্ত সংগৃহীত")
                        }
                        TextButton(
                            onClick = onMarkExpired,
                            modifier = Modifier.testTag("request_expire_${request.id}"),
                        ) {
                            Text("বন্ধ করুন")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateBloodRequestSheet(
    defaultName: String,
    defaultPhone: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        requesterName: String,
        bloodGroup: BloodGroup,
        hospitalName: String,
        division: String,
        area: String,
        bagsNeeded: Int,
        urgency: UrgencyLevel,
        contactPhone: String,
        patientNote: String,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var requesterName by remember { mutableStateOf(defaultName) }
    var selectedGroup by remember { mutableStateOf(BloodGroup.O_POS) }
    var hospitalName by remember { mutableStateOf("") }
    var area by remember { mutableStateOf(MADHUPUR_UNIONS_AND_AREAS.first()) }
    var bagsNeeded by remember { mutableIntStateOf(1) }
    var urgency by remember { mutableStateOf(UrgencyLevel.HIGH) }
    val contactPhoneState = rememberTextFieldState(initialText = defaultPhone)
    var patientNote by remember { mutableStateOf("") }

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
                text = "জরুরি রক্তের অনুরোধ পোস্ট করুন (মধুপুর উপজেলা)",
                style = MaterialTheme.typography.titleLarge,
            )

            Text("রক্তের গ্রুপ", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BloodGroup.entries.forEach { bg ->
                    FilterChip(
                        selected = selectedGroup == bg,
                        onClick = { selectedGroup = bg },
                        label = { Text(bg.code, fontWeight = FontWeight.Bold) },
                    )
                }
            }

            Text("জরুরিতার মাত্রা", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UrgencyLevel.entries.forEach { level ->
                    FilterChip(
                        selected = urgency == level,
                        onClick = { urgency = level },
                        label = { Text(level.labelBn) },
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("প্রয়োজনীয় ব্যাগ", style = MaterialTheme.typography.labelLarge)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = { if (bagsNeeded > 1) bagsNeeded-- }) {
                        Text("-")
                    }
                    Text(
                        text = "${GamificationUtils.toBengaliDigits(bagsNeeded.toString())} ব্যাগ",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedButton(onClick = { if (bagsNeeded < 10) bagsNeeded++ }) {
                        Text("+")
                    }
                }
            }

            OutlinedTextField(
                value = hospitalName,
                onValueChange = { hospitalName = it },
                label = { Text("হাসপাতাল বা ক্লিনিকের নাম*") },
                placeholder = { Text("যেমন: মধুপুর উপজেলা স্বাস্থ্য কমপ্লেক্স") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("req_hospital_input"),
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
                label = { Text("এলাকা / ইউনিয়ন / ওয়ার্ড*") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("req_area_input"),
            )

            OutlinedTextField(
                value = requesterName,
                onValueChange = { requesterName = it },
                label = { Text("আবেদনকারীর নাম*") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("req_name_input"),
            )

            SmoothOutlinedTextField(
                state = contactPhoneState,
                label = "যোগাযোগের মোবাইল নম্বর*",
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Next,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("req_phone_input"),
            )

            OutlinedTextField(
                value = patientNote,
                onValueChange = { patientNote = it },
                label = { Text("রোগীর সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("req_note_input"),
            )

            Button(
                onClick = {
                    onSubmit(
                        requesterName,
                        selectedGroup,
                        hospitalName,
                        DEFAULT_UPAZILA_LABEL,
                        area,
                        bagsNeeded,
                        urgency,
                        normalizeDigitsToAscii(contactPhoneState.text.toString()),
                        patientNote,
                    )
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("req_submit_button"),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text("জরুরি অনুরোধ প্রকাশ করুন")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ReportRequestDialog(
    request: BloodRequest,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val reasons = listOf(
        "রক্ত ইতিমধ্যে সংগ্রহ হয়ে গেছে",
        "ভুয়া বা স্প্যাম অনুরোধ",
        "ফোন নম্বর বন্ধ বা ভুল",
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("অনুরোধটি রিপোর্ট করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${request.bloodGroup} • ${request.hospitalName}",
                    style = MaterialTheme.typography.titleSmall,
                )
                reasons.forEach { reason ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedReason) },
                modifier = Modifier.testTag("confirm_report_button"),
            ) {
                Text("রিপোর্ট জমা দিন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        },
    )
}
