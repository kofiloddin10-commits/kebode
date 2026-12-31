package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ConnectionMode
import com.example.data.model.ConnectionStatus
import com.example.data.model.PurchaseMethod
import com.example.data.model.PurchaseStatus
import com.example.ui.theme.BkashPink
import com.example.ui.theme.BkashPinkContainer
import com.example.ui.theme.ConnectedGreen
import com.example.ui.theme.ConnectedGreenContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.NagadOrangeContainer
import com.example.ui.theme.SignalIndigo
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun ConnectionStatusPill(
    status: ConnectionStatus,
    modifier: Modifier = Modifier
) {
    val (dotColor, bgColor, label) = when (status) {
        is ConnectionStatus.Connected -> {
            val modeIcon = if (status.mode == ConnectionMode.BLUETOOTH) "BT" else "Wi-Fi"
            Triple(ConnectedGreen, ConnectedGreenContainer, "$modeIcon • ${status.targetName}")
        }
        is ConnectionStatus.Connecting -> Triple(WarningAmber, WarningAmberContainer, "সংযুক্ত হচ্ছে…")
        is ConnectionStatus.Error -> Triple(DangerRed, DangerRedContainer, "বিচ্ছিন্ন")
        is ConnectionStatus.Disconnected -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceContainer,
            "সংযুক্ত নয়"
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (status is ConnectionStatus.Disconnected) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    dotColor
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LicenseStatusBanner(
    hasLicense: Boolean,
    isAdmin: Boolean,
    priceBdt: Int,
    onBuyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (hasLicense) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = ConnectedGreenContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, ConnectedGreen.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = ConnectedGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isAdmin) "অ্যাডমিন অ্যাক্সেস সক্রিয়" else "প্রিমিয়াম লাইসেন্স সক্রিয়",
                    style = MaterialTheme.typography.labelLarge,
                    color = ConnectedGreen
                )
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ফুল কন্ট্রোল আনলক করুন",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "বিকাশ বা নগদে মাত্র ৳$priceBdt দিয়ে লাইফটাইম ব্যবহার করুন",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onBuyClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF001F26)
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("banner_buy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("কিনুন", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PurchaseMethodChip(
    method: PurchaseMethod,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (method == PurchaseMethod.BKASH) BkashPink else NagadOrange
    val container = if (method == PurchaseMethod.BKASH) BkashPinkContainer else NagadOrangeContainer
    val bg by animateColorAsState(
        targetValue = if (selected) container else MaterialTheme.colorScheme.surfaceContainer,
        label = "method_bg"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (method == PurchaseMethod.BKASH) "bKash (বিকাশ)" else "Nagad (নগদ)",
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun PurchaseStatusBadge(status: PurchaseStatus) {
    val (fg, bg) = when (status) {
        PurchaseStatus.APPROVED -> ConnectedGreen to ConnectedGreenContainer
        PurchaseStatus.PENDING -> WarningAmber to WarningAmberContainer
        PurchaseStatus.REJECTED -> DangerRed to DangerRedContainer
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Text(
            text = status.labelBn,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KeycapSurface(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    accentColor: Color = ElectricCyan,
    minHeight: Dp = 48.dp,
    fontSizeSp: Float = 13f
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val bgColor = when {
        pressed -> accentColor.copy(alpha = 0.28f)
        active -> accentColor.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = when {
        pressed || active -> accentColor
        else -> MaterialTheme.colorScheme.outline
    }
    Surface(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = accentColor),
                onClick = onClick
            ),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(if (active || pressed) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (pressed) 0.dp else 2.dp
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = fontSizeSp.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = if (active || pressed) accentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    accent: Color = SignalIndigo
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}
