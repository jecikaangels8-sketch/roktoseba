package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.isEditable
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.BloodGroup
import com.example.data.model.BloodRequest
import com.example.data.model.GamificationUtils
import com.example.data.model.UrgencyLevel

fun dialPhone(context: Context, phone: String) {
    val clean = phone.trim()
    if (clean.isEmpty()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
    context.startActivity(intent)
}

fun sendSms(context: Context, phone: String, message: String) {
    val clean = phone.trim()
    if (clean.isEmpty()) return
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
        putExtra("sms_body", message)
    }
    context.startActivity(intent)
}

fun shareBloodRequest(context: Context, request: BloodRequest) {
    val urgency = UrgencyLevel.fromKey(request.urgency).labelBn
    val bags = GamificationUtils.toBengaliDigits(request.bagsNeeded.toString())
    val shareText = buildString {
        appendLine("🩸 $urgency রক্তের প্রয়োজন!")
        appendLine("রক্তের গ্রুপ: ${request.bloodGroup} ($bags ব্যাগ)")
        appendLine("হাসপাতাল: ${request.hospitalName}")
        appendLine("এলাকা: ${request.area}, ${request.division}")
        if (request.patientNote.isNotBlank()) {
            appendLine("বিবরণ: ${request.patientNote}")
        }
        appendLine("যোগাযোগ: ${request.contactPhone} (${request.requesterName})")
        append("— রক্তসেবা অ্যাপের মাধ্যমে শেয়ার করা হয়েছে")
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(sendIntent, "জরুরি রক্তের অনুরোধ শেয়ার করুন"))
}

@Composable
fun BloodGroupBadge(
    bloodGroup: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 2.dp,
        modifier = modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = bloodGroup,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun BloodGroupFilterStrip(
    selected: BloodGroup?,
    onSelect: (BloodGroup?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text("সব গ্রুপ") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("filter_blood_all"),
            )
        }
        items(BloodGroup.entries) { group ->
            FilterChip(
                selected = selected == group,
                onClick = { onSelect(if (selected == group) null else group) },
                label = {
                    Text(
                        text = group.code,
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("filter_blood_${group.name}"),
            )
        }
    }
}

@Composable
fun UrgentMatchAlertBanner(
    alerts: List<BloodRequest>,
    onViewRequests: () -> Unit,
    onCall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val first = alerts.firstOrNull() ?: return
    val countBn = GamificationUtils.toBengaliDigits(alerts.size.toString())
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "জরুরি সতর্কতা",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "আপনার এলাকায় $countBn টি জরুরি মিল পাওয়া গেছে!",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${first.bloodGroup} • ${first.hospitalName}, ${first.area}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onCall(first.contactPhone) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("urgent_banner_call_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("এখনই কল করুন")
                }
                OutlinedButton(
                    onClick = onViewRequests,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("urgent_banner_view_button"),
                ) {
                    Text("বিস্তারিত দেখুন")
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_donors),
            contentDescription = title,
            modifier = Modifier
                .size(156.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentScale = ContentScale.Crop,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun SmoothOutlinedTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Number,
    imeAction: ImeAction = ImeAction.Done,
    onKeyboardAction: (() -> Unit)? = null,
) {
    var isFocused by remember { mutableStateOf(false) }
    var editTextRef by remember { mutableStateOf<EditText?>(null) }
    val isSyncingFromCompose = remember { booleanArrayOf(false) }
    val latestAction by rememberUpdatedState(onKeyboardAction)

    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f).toArgb()
    val borderColor = if (isFocused) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val borderWidth = if (isFocused) 2.dp else 1.dp
    val shape = RoundedCornerShape(14.dp)
    val currentText = state.text.toString()

    val androidInputType = when (keyboardType) {
        KeyboardType.Number -> InputType.TYPE_CLASS_NUMBER
        KeyboardType.Phone -> InputType.TYPE_CLASS_PHONE
        else -> InputType.TYPE_CLASS_TEXT
    }
    val androidImeOptions = when (imeAction) {
        ImeAction.Next -> EditorInfo.IME_ACTION_NEXT
        ImeAction.Search -> EditorInfo.IME_ACTION_SEARCH
        ImeAction.Send -> EditorInfo.IME_ACTION_SEND
        ImeAction.Go -> EditorInfo.IME_ACTION_GO
        else -> EditorInfo.IME_ACTION_DONE
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = false) {
            editableText = AnnotatedString(currentText)
            isEditable = true
            requestFocus {
                editTextRef?.requestFocus() ?: false
            }
            setText { newText ->
                state.setTextAndPlaceCursorAtEnd(newText.text)
                true
            }
            insertTextAtCursor { newText ->
                state.setTextAndPlaceCursorAtEnd(state.text.toString() + newText.text)
                true
            }
        },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .border(borderWidth, borderColor, shape),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                }
                AndroidView(
                    modifier = Modifier.weight(1f),
                    factory = { ctx ->
                        EditText(ctx).apply {
                            background = null
                            setPadding(0, 4, 0, 4)
                            isSingleLine = true
                            maxLines = 1
                            gravity = Gravity.CENTER_VERTICAL
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                            setTextColor(textColor)
                            setHintTextColor(hintColor)
                            hint = placeholder ?: ""
                            inputType = androidInputType
                            imeOptions = androidImeOptions
                            if (currentText.isNotEmpty()) {
                                setText(currentText)
                                setSelection(currentText.length)
                            }
                            setOnFocusChangeListener { _, hasFocus ->
                                isFocused = hasFocus
                            }
                            setOnEditorActionListener { _, actionId, event ->
                                val isSubmit = actionId == EditorInfo.IME_ACTION_DONE ||
                                    actionId == EditorInfo.IME_ACTION_NEXT ||
                                    actionId == EditorInfo.IME_ACTION_GO ||
                                    (event != null && event.action == KeyEvent.ACTION_UP && event.keyCode == KeyEvent.KEYCODE_ENTER)
                                if (isSubmit && latestAction != null) {
                                    latestAction?.invoke()
                                    true
                                } else {
                                    false
                                }
                            }
                            addTextChangedListener(object : TextWatcher {
                                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                                override fun afterTextChanged(s: Editable?) {
                                    if (!isSyncingFromCompose[0]) {
                                        val updated = s?.toString().orEmpty()
                                        if (state.text.toString() != updated) {
                                            state.setTextAndPlaceCursorAtEnd(updated)
                                        }
                                    }
                                }
                            })
                            editTextRef = this
                        }
                    },
                    update = { view ->
                        editTextRef = view
                        view.setTextColor(textColor)
                        view.setHintTextColor(hintColor)
                        if (view.inputType != androidInputType) {
                            view.inputType = androidInputType
                        }
                        if (view.imeOptions != androidImeOptions) {
                            view.imeOptions = androidImeOptions
                        }
                        if (!isSyncingFromCompose[0] && view.text.toString() != currentText) {
                            isSyncingFromCompose[0] = true
                            view.setText(currentText)
                            view.setSelection(currentText.length)
                            isSyncingFromCompose[0] = false
                        }
                    },
                )
            }
        }
        if (supportingText != null) {
            Box(modifier = Modifier.padding(horizontal = 4.dp)) {
                supportingText()
            }
        }
    }
}
