package com.kelomart.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion

data class KeloTab(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val badgeCount: Int = 0
)

data class BottomBarBanner(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val urgent: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun KeloTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = KeloColors.Paper
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = KeloColors.Ink
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = KeloColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = KeloColors.Ink50,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                content = actions
            )
        }
    }
}

@Composable
fun FloatingBottomBar(
    tabs: List<KeloTab>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    banner: BottomBarBanner? = null
) {
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    val reducedMotion = LocalReducedMotion.current
    val hasBanner = banner != null
    var lastBanner by remember { mutableStateOf<BottomBarBanner?>(null) }
    if (banner != null) {
        lastBanner = banner
    }

    val outerRadius by animateDpAsState(
        targetValue = if (hasBanner) 24.dp else 33.dp,
        animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else tween(180),
        label = "dockOuterRadius"
    )
    val innerTabRadius by animateDpAsState(
        targetValue = if (hasBanner) 18.dp else 27.dp,
        animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else tween(180),
        label = "dockInnerRadius"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = KeloSpace.Screen, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(outerRadius),
                    ambientColor = KeloColors.Ink.copy(alpha = 0.08f),
                    spotColor = KeloColors.Ink.copy(alpha = 0.12f)
                ),
            shape = RoundedCornerShape(outerRadius),
            color = KeloColors.Paper,
            border = BorderStroke(
                1.dp,
                if (banner?.urgent == true) KeloColors.Red500.copy(alpha = 0.22f)
                else KeloColors.Lavender.copy(alpha = 0.7f)
            )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedVisibility(
                    visible = hasBanner,
                    enter = if (reducedMotion) fadeIn(tween(1)) else expandVertically(expandFrom = Alignment.Bottom, animationSpec = tween(180)) + fadeIn(tween(150)),
                    exit = if (reducedMotion) fadeOut(tween(1)) else shrinkVertically(shrinkTowards = Alignment.Bottom, animationSpec = tween(150)) + fadeOut(tween(120))
                ) {
                    val b = banner ?: lastBanner
                    if (b != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (b.urgent) KeloColors.Red50.copy(alpha = 0.65f) else KeloColors.Lavender50)
                                    .clickable(role = Role.Button, onClick = b.onClick)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (b.urgent) KeloColors.Red500 else KeloColors.Ink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = b.icon,
                                        contentDescription = null,
                                        tint = KeloColors.Paper,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = b.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KeloColors.Ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = b.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (b.urgent) KeloColors.Red600 else KeloColors.Ink50,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = if (b.urgent) KeloColors.Red600 else KeloColors.Ink50,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(if (b.urgent) KeloColors.Red500.copy(alpha = 0.14f) else KeloColors.Lavender)
                            )
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp)
                ) {
                    val tabWidth = maxWidth / tabs.size.coerceAtLeast(1)
                    val pillOffset by animateDpAsState(
                        targetValue = tabWidth * selectedIndex,
                        animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else KeloMotion.softSpring(),
                        label = "tabPill"
                    )

                    // Sliding active pill indicator
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(tabWidth)
                            .height(54.dp)
                            .clip(RoundedCornerShape(innerTabRadius))
                            .background(KeloColors.Red50)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { idx, tab ->
                            val selected = idx == selectedIndex
                            val tint by animateColorAsState(
                                targetValue = if (selected) KeloColors.Red600 else KeloColors.Ink50,
                                label = "tabTint"
                            )
                            val badgeScale by animateFloatAsState(
                                targetValue = if (tab.badgeCount > 0) 1f else 0f,
                                animationSpec = KeloMotion.bouncySpring(),
                                label = "badgePop"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(innerTabRadius))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Tab,
                                        onClick = { onSelect(tab.route) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    if (tab.badgeCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 8.dp, y = (-4).dp)
                                                .graphicsLayer {
                                                    scaleX = badgeScale
                                                    scaleY = badgeScale
                                                }
                                                .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                                .clip(CircleShape)
                                                .background(KeloColors.Red500)
                                                .padding(horizontal = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                                color = KeloColors.Paper,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    color = tint,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
