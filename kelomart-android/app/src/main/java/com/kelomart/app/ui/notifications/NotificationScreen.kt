package com.kelomart.app.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kelomart.app.R
import com.kelomart.app.data.AppNotification
import com.kelomart.app.ui.common.StateContent
import com.kelomart.app.ui.common.prettyDate
import com.kelomart.app.ui.components.EmptyState
import com.kelomart.app.ui.components.KeloTopBar
import com.kelomart.app.ui.components.RefreshBox
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun NotificationScreen(
    vm: NotificationViewModel,
    onBack: (() -> Unit)? = null,
    onOpenOrder: (Int) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val unread by vm.unreadCount.collectAsStateWithLifecycle()
    val refreshing by vm.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.load(refresh = true) }

    Column(Modifier.fillMaxSize().background(KeloColors.Paper)) {
        KeloTopBar(
            title = "Notifikasi",
            subtitle = if (unread > 0) "$unread belum dibaca" else null,
            onBack = onBack,
            actions = {
                if (unread > 0) {
                    TextButton(onClick = vm::markAllRead) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, tint = KeloColors.Red600, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Baca semua", color = KeloColors.Red600, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        )

        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = { vm.load(refresh = true) },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            StateContent(state, onRetry = { vm.load(refresh = false) }) { list ->
                if (list.isEmpty()) {
                    EmptyState(
                        title = "Belum ada notifikasi",
                        subtitle = "Pembaruan status pesanan dan info toko akan muncul di sini.",
                        illustrationRes = R.drawable.illu_empty_notif
                    )
                } else {
                    val grouped = groupNotificationsByDay(list)
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = KeloSpace.Screen,
                            end = KeloSpace.Screen,
                            top = 8.dp,
                            bottom = if (onBack == null) 104.dp else 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        grouped.forEach { (section, itemsInGroup) ->
                            item(key = "hdr-$section") {
                                Text(
                                    text = section,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KeloColors.Ink50,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                                )
                            }
                            items(itemsInGroup, key = { it.id }) { n ->
                                NotificationCard(n) {
                                    vm.markRead(n.id)
                                    n.orderId?.let(onOpenOrder)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(n: AppNotification, onClick: () -> Unit) {
    val (icon, iconBg, iconTint) = when (n.type) {
        "order_created", "order_new" -> Triple(Icons.AutoMirrored.Filled.ReceiptLong, KeloColors.Red50, KeloColors.Red500)
        "order_status" -> Triple(Icons.Filled.LocalShipping, KeloColors.Lavender50, KeloColors.Ink)
        "order_cancelled" -> Triple(Icons.Filled.Close, KeloColors.DangerSoft, KeloColors.Danger)
        "low_stock" -> Triple(Icons.Filled.WarningAmber, KeloColors.DangerSoft, KeloColors.Danger)
        else -> Triple(Icons.Filled.Inventory2, KeloColors.Lavender50, KeloColors.Ink)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (n.isRead) 2.dp else 4.dp,
                shape = RoundedCornerShape(KeloRadius.Card),
                ambientColor = KeloColors.Ink.copy(alpha = 0.05f)
            )
            .clip(RoundedCornerShape(KeloRadius.Card))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(KeloRadius.Card),
        color = if (n.isRead) KeloColors.Paper else KeloColors.Lavender50
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = n.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = KeloColors.Ink,
                        fontWeight = if (n.isRead) FontWeight.SemiBold else FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!n.isRead) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(KeloColors.Red500)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = n.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KeloColors.Ink70
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = prettyDate(n.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = KeloColors.Ink50
                )
            }
        }
    }
}

private fun groupNotificationsByDay(items: List<AppNotification>): List<Pair<String, List<AppNotification>>> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val today = fmt.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = fmt.format(cal.time)

    val groups = linkedMapOf<String, MutableList<AppNotification>>()
    items.forEach { n ->
        val datePrefix = n.createdAt.take(10)
        val bucket = when (datePrefix) {
            today -> "Hari ini"
            yesterday -> "Kemarin"
            else -> "Sebelumnya"
        }
        groups.getOrPut(bucket) { mutableListOf() }.add(n)
    }
    return groups.entries.map { it.key to it.value }
}
