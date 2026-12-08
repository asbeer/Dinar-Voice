package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.TestLabOutcome

private data class SampleSmsPreset(
    val label: String,
    val sender: String,
    val body: String
)

private val bahrainPresets = listOf(
    SampleSmsPreset(
        label = "NBB Credit",
        sender = "NBB",
        body = "Dear Customer, your A/C *4821 has been credited with BHD 45.250 on 07/12/2026 via Fawri+. Avl Bal: BHD 1,420.750."
    ),
    SampleSmsPreset(
        label = "BenefitPay Fawri+",
        sender = "BENEFIT",
        body = "BenefitPay: You have received BHD 12.500 from Fatima Ali via Fawri+ to your BBK account."
    ),
    SampleSmsPreset(
        label = "BBK Deposit",
        sender = "BBK",
        body = "A/C XXX902 Credited BD 150.000 Salary/Transfer. Available Balance BD 2,340.000."
    ),
    SampleSmsPreset(
        label = "KFH Arabic",
        sender = "KFH",
        body = "تم إيداع مبلغ 75.500 د.ب في حسابك رقم *3310. الرصيد المتاح 890.250 د.ب"
    ),
    SampleSmsPreset(
        label = "ila Bank Credit",
        sender = "ila",
        body = "Good news! BHD 8.750 has been credited to your ila account. New balance BHD 120.750."
    ),
    SampleSmsPreset(
        label = "Debit (Ignored)",
        sender = "BBK",
        body = "POS purchase of BHD 18.400 at Carrefour City Centre using Card *5512. Avl Bal: BHD 410.000."
    ),
    SampleSmsPreset(
        label = "OTP (Ignored)",
        sender = "NBB",
        body = "Your NBB OTP is 482910 for BHD 25.000 payment. Do not share this code with anyone."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestLabBottomSheet(
    outcome: TestLabOutcome,
    onRunTest: (sender: String, body: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedIdx by remember { mutableStateOf(0) }
    var sender by remember { mutableStateOf(bahrainPresets[0].sender) }
    var body by remember { mutableStateOf(bahrainPresets[0].body) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.test_lab_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.test_lab_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bahrainPresets.forEachIndexed { index, preset ->
                    FilterChip(
                        selected = selectedIdx == index,
                        onClick = {
                            selectedIdx = index
                            sender = preset.sender
                            body = preset.body
                        },
                        label = { Text(preset.label) }
                    )
                }
            }

            OutlinedTextField(
                value = sender,
                onValueChange = { sender = it },
                label = { Text(stringResource(R.string.test_lab_sender_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_lab_sender_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(stringResource(R.string.test_lab_body_label)) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_lab_body_input")
            )

            Button(
                onClick = { onRunTest(sender, body) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("test_lab_run_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(text = stringResource(R.string.test_lab_run_button))
            }

            when (outcome) {
                TestLabOutcome.Idle -> Unit
                is TestLabOutcome.Spoken -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Credit detected",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Credit Detected • ${outcome.bankName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Amount: BHD ${outcome.formattedBhd}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Spoken Aloud: \"${outcome.spokenPhrase}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
                is TestLabOutcome.Ignored -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = "Ignored SMS",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Silent — SMS Ignored",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = outcome.reason,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
