package com.kelomart.app.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kelomart.app.R
import com.kelomart.app.ui.components.KeloButton
import com.kelomart.app.ui.components.KeloButtonVariant
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun KeloSplashScreen(onFinished: () -> Unit) {
    val reducedMotion = LocalReducedMotion.current
    val logoScale = remember { Animatable(if (reducedMotion) 1f else 0.78f) }
    val logoAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val lineProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            launch { logoAlpha.animateTo(1f, KeloMotion.screenTween(420)) }
            launch { logoScale.animateTo(1f, KeloMotion.bouncySpring()) }
            delay(220)
            lineProgress.animateTo(1f, KeloMotion.screenTween(450))
            delay(480)
        } else {
            delay(180)
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale.value
                scaleY = logoScale.value
                alpha = logoAlpha.value
            }
        ) {
            Image(
                painter = painterResource(id = R.drawable.kelomart_logo),
                contentDescription = "KeloMart",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(168.dp)
                    .clip(RoundedCornerShape(32.dp))
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width((108 * lineProgress.value).dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(KeloColors.Red500)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Warung harian, rapi di genggaman",
                style = MaterialTheme.typography.bodyMedium,
                color = KeloColors.Ink50
            )
        }
    }
}

private data class OnboardingPage(
    @DrawableRes val illustration: Int,
    val title: String,
    val body: String
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                illustration = R.drawable.illu_onboarding_shop,
                title = "Belanja dari warung langganan",
                body = "Snack, minuman racikan, bumbu dapur, hingga kebutuhan rumah tangga dalam satu tempat."
            ),
            OnboardingPage(
                illustration = R.drawable.illu_onboarding_delivery,
                title = "Pilih ambil atau kurir",
                body = "Ambil langsung tanpa ongkir atau kirim cepat ke rumah via kurir."
            ),
            OnboardingPage(
                illustration = R.drawable.illu_onboarding_track,
                title = "Pantau pesananmu",
                body = "Dari konfirmasi toko sampai siap diambil, semua notifikasi dan status selalu jelas."
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val isLast = pagerState.currentPage == pages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KeloColors.Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = KeloSpace.Screen, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "KeloMart",
                style = MaterialTheme.typography.titleLarge,
                color = KeloColors.Red500
            )
            TextButton(onClick = onDone) {
                Text("Lewati", color = KeloColors.Ink50, fontWeight = FontWeight.SemiBold)
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { page ->
            val item = pages[page]
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction

            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(item.illustration),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(250.dp)
                        .graphicsLayer {
                            if (!reducedMotion) {
                                translationX = pageOffset * 90f
                                val absOff = kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                                alpha = 1f - absOff * 0.35f
                            }
                        }
                )
                Spacer(Modifier.height(28.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = KeloColors.Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KeloColors.Ink50,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Indicator dots
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { idx ->
                val active = pagerState.currentPage == idx
                val width by animateDpAsState(
                    targetValue = if (active) 28.dp else 8.dp,
                    animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else KeloMotion.softSpring(),
                    label = "obDot"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(width)
                        .clip(RoundedCornerShape(KeloRadius.Pill))
                        .background(if (active) KeloColors.Red500 else KeloColors.Lavender)
                )
            }
        }

        AnimatedContent(
            targetState = isLast,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "obCta"
        ) { last ->
            KeloButton(
                text = if (last) "Mulai Belanja" else "Lanjut",
                onClick = {
                    if (last) onDone()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                variant = KeloButtonVariant.Primary,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}
