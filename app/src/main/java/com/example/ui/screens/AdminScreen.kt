package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PaymentConfig
import com.example.data.model.PurchaseMethod
import com.example.data.model.PurchaseRequest
import com.example.data.model.PurchaseStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.PurchaseStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BkashPink
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.SignalIndigo
import com.example.ui.theme.WarningAmber

@Composable
fun AdminScreen(
    paymentConfigState: UiState<PaymentConfig>,
    adminPurchasesState: UiState<List<PurchaseRequest>>,
    adminUsersState: UiState<List<UserProfile>>,
    isBusy: Boolean,
    onSaveConfig: (price: String, bkash: String, nagad: String, adminEmail: String, note: String) -> Unit,
    onApprove: (PurchaseRequest) -> Unit,
    onReject: (String) -> Unit,
    onToggleUserLicense: (UserProfile, Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val config = (paymentConfigState as? UiState.Success)?.data ?: PaymentConfig()

    var priceInput by rememberSaveable { mutableStateOf(config.safePriceInt.toString()) }
    var bkashInput by rememberSaveable { mutableStateOf(config.bkashNumber) }
    var nagadInput by rememberSaveable { mutableStateOf(config.nagadNumber) }
    var adminEmailInput by rememberSaveable { mutableStateOf(config.adminEmail) }
    var noteInput by rememberSaveable { mutableStateOf(config.paymentNote) }
    var initializedFromRemote by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(paymentConfigState) {
        if (paymentConfigState is UiState.Success && !initializedFromRemote) {
            priceInput = paymentConfigState.data.safePriceInt.toString()
            bkashInput = paymentConfigState.data.bkashNumber
            nagadInput = paymentConfigState.data.nagadNumber
            adminEmailInput = paymentConfigState.data.adminEmail
            noteInput = paymentConfigState.data.paymentNote
            initializedFromRemote = true
        }
    }

    var filterStatus by remember { mutableStateOf<PurchaseStatus?>(PurchaseStatus.PENDING) }

    val allPurchases = (adminPurchasesState as? UiState.Success)?.data.orEmpty()
    val allUsers = (adminUsersState as? UiState.Success)?.data.orEmpty()
    val pendingCount = allPurchases.count { it.statusEnum == PurchaseStatus.PENDING }
    val approvedList = allPurchases.filter { it.statusEnum == PurchaseStatus.APPROVED }
    val totalRevenue = approvedList.sumOf { it.safeAmountInt }
    val filteredPurchases = if (filterStatus == null) {
        allPurchases
    } else {
        allPurchases.filter { it.statusEnum == filterStatus }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(
                        text = "অ্যাডমিন প্যানেল",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "দাম, বিকাশ/নগদ নাম্বার, ইমেইল ও লাইসেন্স পরিচালনা করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiCard("অপেক্ষমান", "$pendingCount", WarningAmber, Modifier.weight(1f))
                KpiCard("অনুমোদিত", "${approvedList.size}", ConnectedGreen, Modifier.weight(1f))
                KpiCard("মোট আয়", "৳$totalRevenue", ElectricCyan, Modifier.weight(1.15f))
                KpiCard("ইউজার", "${allUsers.size}", SignalIndigo, Modifier.weight(0.9f))
            }
        }

        // Config Editor Card (Price, bKash, Nagad, Admin Email, Note)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "মূল্য ও পেমেন্ট সেটিংস পরিবর্তন",
                        subtitle = "এখানে পরিবর্তন করলে সাথে সাথে সব ব্যবহারকারীর কাছে আপডেট হবে",
                        accent = ElectricCyan
                    )

                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("অ্যাপের দাম (টাকায় / BDT)") },
                        prefix = { Text("৳ ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_price_input")
                    )

                    OutlinedTextField(
                        value = bkashInput,
                        onValueChange = { bkashInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(18) },
                        label = { Text("বিকাশ (bKash) নাম্বার") },
                        placeholder = { Text("017XXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_bkash_input")
                    )

                    OutlinedTextField(
                        value = nagadInput,
                        onValueChange = { nagadInput = it.filter { ch -> ch.isDigit() || ch == '+' }.take(18) },
                        label = { Text("নগদ (Nagad) নাম্বার") },
                        placeholder = { Text("018XXXXXXXX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_nagad_input")
                    )

                    OutlinedTextField(
                        value = adminEmailInput,
                        onValueChange = { adminEmailInput = it.take(120) },
                        label = { Text("অ্যাডমিন প্যানেলের ইমেইল") },
                        placeholder = { Text("owner@gmail.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_email_input")
                    )

                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(300) },
                        label = { Text("পেমেন্ট নির্দেশনা (ঐচ্ছিক)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_note_input")
                    )

                    Button(
                        onClick = {
                            onSaveConfig(priceInput, bkashInput, nagadInput, adminEmailInput, noteInput)
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = Color(0xFF001F26)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("admin_save_config_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("সেটিংস সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Purchase Approval Queue
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "পেমেন্ট যাচাই তালিকা",
                    subtitle = "TrxID মিলিয়ে Approve চাপলেই ব্যবহারকারীর লাইসেন্স চালু হবে",
                    accent = WarningAmber
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterStatus == PurchaseStatus.PENDING,
                        onClick = { filterStatus = PurchaseStatus.PENDING },
                        label = { Text("অপেক্ষমান ($pendingCount)") }
                    )
                    FilterChip(
                        selected = filterStatus == PurchaseStatus.APPROVED,
                        onClick = { filterStatus = PurchaseStatus.APPROVED },
                        label = { Text("অনুমোদিত (${approvedList.size})") }
                    )
                    FilterChip(
                        selected = filterStatus == PurchaseStatus.REJECTED,
                        onClick = { filterStatus = PurchaseStatus.REJECTED },
                        label = { Text("বাতিল") }
                    )
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("সব (${allPurchases.size})") }
                    )
                }
            }
        }

        if (filteredPurchases.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "এই ক্যাটাগরিতে কোনো পেমেন্ট রিকোয়েস্ট নেই।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(filteredPurchases, key = { it.id }) { req ->
                val methodAccent = if (req.methodEnum == PurchaseMethod.BKASH) BkashPink else NagadOrange
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.userName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = req.userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PurchaseStatusBadge(req.statusEnum)
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = methodAccent.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${req.methodEnum.labelBn} • ৳${req.safeAmountInt} • ${req.senderNumber}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = methodAccent
                                    )
                                    Text(
                                        text = "TrxID: ${req.trxId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(onClick = {
                                    copyText(context, "TrxID", req.trxId)
                                    onShowMessage("TrxID কপি হয়েছে: ${req.trxId}")
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "TrxID কপি করুন",
                                        tint = methodAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (req.statusEnum == PurchaseStatus.PENDING) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onApprove(req) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ConnectedGreen,
                                        contentColor = Color(0xFF00210D)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Approve", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onReject(req.id) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, DangerRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Registered Users Manual License Toggle
        if (allUsers.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "ব্যবহারকারী ও লাইসেন্স নিয়ন্ত্রণ",
                    subtitle = "সরাসরি যেকোনো ইউজারের লাইসেন্স চালু বা বন্ধ করুন",
                    accent = SignalIndigo
                )
            }
            items(allUsers, key = { it.userId.ifBlank { it.email } }) { user ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.displayName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = user.licenseActive,
                            onCheckedChange = { checked -> onToggleUserLicense(user, checked) }
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
