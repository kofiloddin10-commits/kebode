package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PaymentConfig
import com.example.data.model.PurchaseMethod
import com.example.data.model.PurchaseRequest
import com.example.data.model.UiState
import com.example.ui.components.PurchaseMethodChip
import com.example.ui.components.PurchaseStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BkashPink
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NagadOrange

@Composable
fun LicenseScreen(
    paymentConfigState: UiState<PaymentConfig>,
    myPurchasesState: UiState<List<PurchaseRequest>>,
    hasActiveLicense: Boolean,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSubmitPurchase: (PurchaseMethod, String, String, Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedMethod by rememberSaveable { mutableStateOf(PurchaseMethod.BKASH) }
    var senderNumber by rememberSaveable { mutableStateOf("") }
    var trxId by rememberSaveable { mutableStateOf("") }

    val config = (paymentConfigState as? UiState.Success)?.data ?: PaymentConfig()
    val activeNumber = if (selectedMethod == PurchaseMethod.BKASH) {
        config.bkashNumber
    } else {
        config.nagadNumber
    }
    val accentColor = if (selectedMethod == PurchaseMethod.BKASH) BkashPink else NagadOrange

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pricing / Active License Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasActiveLicense) {
                        ConnectedGreenContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                ),
                border = BorderStroke(
                    1.5.dp,
                    if (hasActiveLicense) ConnectedGreen else ElectricCyan.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (hasActiveLicense) Icons.Rounded.Verified else Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = if (hasActiveLicense) ConnectedGreen else ElectricCyan,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = if (hasActiveLicense) {
                                    if (isAdmin) "অ্যাডমিন অ্যাকাউন্ট" else "প্রিমিয়াম লাইসেন্স সক্রিয়"
                                } else {
                                    "KeyLink PC Pro লাইসেন্স"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = if (hasActiveLicense) ConnectedGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!hasActiveLicense) {
                            Text(
                                text = "৳${config.safePriceInt}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = ElectricCyan
                            )
                        }
                    }

                    Text(
                        text = if (hasActiveLicense) {
                            "আপনার সব ফিচার (ব্লুটুথ HID, ওয়াইফাই, ফুল কিবোর্ড ও টাচপ্যাড) সম্পূর্ণ আনলক আছে।"
                        } else {
                            "একবার কিনলেই আজীবন ব্লুটুথ ও ওয়াইফাই দিয়ে ল্যাপটপের কিবোর্ড, মাউস, মিডিয়া ও শর্টকাট কন্ট্রোল করতে পারবেন।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!hasActiveLicense) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MiniBenefit("ব্লুটুথ + Wi-Fi")
                            MiniBenefit("ফুল কিবোর্ড")
                            MiniBenefit("টাচপ্যাড + মিডিয়া")
                        }
                    }
                }
            }
        }

        // Payment Submission Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeader(
                        title = "বিকাশ বা নগদে পেমেন্ট করুন",
                        subtitle = config.paymentNote.ifBlank {
                            "Send Money করে আপনার নাম্বার এবং TrxID নিচে জমা দিন।"
                        },
                        accent = accentColor
                    )

                    // Method selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PurchaseMethodChip(
                            method = PurchaseMethod.BKASH,
                            selected = selectedMethod == PurchaseMethod.BKASH,
                            onClick = { selectedMethod = PurchaseMethod.BKASH },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_bkash_chip")
                        )
                        PurchaseMethodChip(
                            method = PurchaseMethod.NAGAD,
                            selected = selectedMethod == PurchaseMethod.NAGAD,
                            onClick = { selectedMethod = PurchaseMethod.NAGAD },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_nagad_chip")
                        )
                    }

                    // Active Merchant/Personal Number box
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedMethod.labelBn} নাম্বার (Send Money • ৳${config.safePriceInt})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeNumber.ifBlank { "অ্যাডমিন এখনো নাম্বার সেট করেননি" },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (activeNumber.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        copyText(context, "${selectedMethod.labelBn} নাম্বার", activeNumber)
                                        onShowMessage("${selectedMethod.labelBn} নাম্বার কপি হয়েছে!")
                                    },
                                    modifier = Modifier.testTag("copy_payment_number_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.cd_copy_number),
                                        tint = accentColor
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = senderNumber,
                        onValueChange = { senderNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) },
                        label = { Text("যে নাম্বার থেকে টাকা পাঠিয়েছেন") },
                        placeholder = { Text("01XXXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_sender_input")
                    )

                    OutlinedTextField(
                        value = trxId,
                        onValueChange = { trxId = it.uppercase().take(40) },
                        label = { Text("Transaction ID (TrxID)") },
                        placeholder = { Text("উদাঃ BKA12345XY") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_trx_input")
                    )

                    Button(
                        onClick = {
                            onSubmitPurchase(
                                selectedMethod,
                                senderNumber,
                                trxId,
                                config.safePriceInt
                            )
                            if (senderNumber.length >= 10 && trxId.length >= 4) {
                                senderNumber = ""
                                trxId = ""
                            }
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("submit_payment_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = "${selectedMethod.labelBn} পেমেন্ট জমা দিন (৳${config.safePriceInt})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // My Purchase History
        item {
            SectionHeader(
                title = "আমার পেমেন্ট রিকোয়েস্টসমূহ",
                subtitle = "অ্যাডমিন যাচাই করলেই লাইসেন্স স্বয়ংক্রিয়ভাবে চালু হবে",
                accent = ElectricCyan
            )
        }

        when (myPurchasesState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("পেমেন্ট তথ্য লোড হচ্ছে…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = myPurchasesState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val list = myPurchasesState.data
                if (list.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "এখনো কোনো পেমেন্ট জমা দেননি।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(list, key = { it.id }) { req ->
                        PurchaseHistoryRow(req)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun MiniBenefit(label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PurchaseHistoryRow(request: PurchaseRequest) {
    val accent = if (request.methodEnum == PurchaseMethod.BKASH) BkashPink else NagadOrange
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${request.methodEnum.labelBn} • ৳${request.safeAmountInt}",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                PurchaseStatusBadge(request.statusEnum)
            }
            Text(
                text = "TrxID: ${request.trxId}  •  ${request.senderNumber}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (request.adminNote.isNotBlank()) {
                Text(
                    text = "নোট: ${request.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
