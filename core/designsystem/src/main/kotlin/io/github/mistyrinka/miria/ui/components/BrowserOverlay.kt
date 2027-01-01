package io.github.mistyrinka.miria.ui.components

import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.miriaGlass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.mistyrinka.miria.ui.theme.LocalMiriaDark
import io.github.mistyrinka.miria.ui.theme.miriaGlass
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.mistyrinka.miria.core.designsystem.R
import io.github.mistyrinka.miria.core.model.BrowserActivityEntry
import io.github.mistyrinka.miria.ui.theme.MiriaColors
import io.github.mistyrinka.miria.ui.theme.pt

private data class StayListing(
    val title: String,
    val price: String,
    val skyTop: Color,
    val skyBottom: Color,
    val seaColor: Color,
    val accentColor: Color
)

private val sampleListings = listOf(
    StayListing(
        title = "Sea House",
        price = "$128 per night",
        skyTop = Color(0xFF69A8E8),
        skyBottom = Color(0xFFB5DCF8),
        seaColor = Color(0xFF28749E),
        accentColor = Color(0xFF506B47)
    ),
    StayListing(
        title = "Stone Cottage",
        price = "$164 per night",
        skyTop = Color(0xFF9AC2E6),
        skyBottom = Color(0xFFD7E6EE),
        seaColor = Color(0xFF637652),
        accentColor = Color(0xFF8B7A68)
    ),
    StayListing(
        title = "Sunset Villa",
        price = "$219 per night",
        skyTop = Color(0xFFE58C5A),
        skyBottom = Color(0xFFF7C98B),
        seaColor = Color(0xFF4BA0A8),
        accentColor = Color(0xFF6E5146)
    )
)

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

/**
 * Single continuous morphing browser surface interpolating smoothly between
 * collapsed 3D-tilted card (expandProgress = 0f) and expanded flat browser (expandProgress = 1f).
 * Reversible mid-flight over the measured 500 ms easing curve.
 */
@Composable
fun MorphingBrowserCard(
    expandProgress: Float,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    isWorking: Boolean = false,
    liveUrl: String? = null,
    liveTitle: String? = null,
    manualTakeover: Boolean = false,
    activityLog: List<BrowserActivityEntry> = emptyList(),
    onTakeOver: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null,
    webViewSlot: (@Composable () -> Unit)? = null
) {
    val p = expandProgress.coerceIn(0f, 1f)
    val density = LocalDensity.current.density

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val expandedWidth = maxWidth - 28.pt
        val collapsedWidth = 186.pt
        val cardWidth = lerp(collapsedWidth, expandedWidth, p)
        val isLive = liveUrl != null
        val cardHeight = lerp(132.pt, if (isLive) 368.pt else 232.pt, p)
        var showLog by remember { mutableStateOf(false) }

        val collapsedX = maxWidth - collapsedWidth - 16.pt
        val expandedX = 14.pt
        val cardX = lerp(collapsedX, expandedX, p)
        val cardY = lerp(104.pt, if (isLive) 128.pt else 296.pt, p)

        val rotY = lerpFloat(26f, 0f, p)
        val rotX = lerpFloat(8f, 0f, p)
        val rotZ = lerpFloat(4f, 0f, p)
        val cornerRadius = lerp(16.pt, 22.pt, p)
        val surfaceAlpha = lerpFloat(0.80f, 1.0f, p)
        val contentBlur = lerp(2.0.dp, 0.dp, p)
        val ghostAlpha = lerpFloat(0.42f, 0f, p)

        val eyeTransition = rememberInfiniteTransition(label = "eyeCursor")
        val eyePhase by eyeTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eyePhase"
        )

        Box(
            modifier = Modifier
                .offset(x = cardX, y = cardY)
                .size(width = cardWidth, height = cardHeight)
                .tactilePress(onClick = onToggle)
        ) {
            // Faint ghost second layer (fades out smoothly during expansion)
            if (ghostAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = (-6).pt * (1f - p), y = (-5).pt * (1f - p))
                        .graphicsLayer {
                            rotationY = rotY
                            rotationX = rotX
                            rotationZ = rotZ
                            cameraDistance = 12f * density
                            alpha = ghostAlpha
                        }
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(miriaGlass(0.65f))
                        .blur(3.dp)
                )
            }

            // Primary morphing browser surface
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationY = rotY
                        rotationX = rotX
                        rotationZ = rotZ
                        cameraDistance = 12f * density
                        alpha = surfaceAlpha
                    }
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(miriaGlass(lerpFloat(0.88f, 1.0f, p)))
                    .border(
                        width = 0.9.dp,
                        color = Color(0xFFEAE9F2).copy(alpha = lerpFloat(0.95f, 0.85f, p)),
                        shape = RoundedCornerShape(cornerRadius)
                    )
            ) {
                // Toolbar chrome smoothly reveals as card expands
                val toolbarHeight = lerp(0.dp, 30.pt, ((p - 0.15f) / 0.85f).coerceIn(0f, 1f))
                val toolbarAlpha = ((p - 0.25f) / 0.75f).coerceIn(0f, 1f)
                if (toolbarHeight > 1.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(toolbarHeight)
                            .alpha(toolbarAlpha)
                            .background(if (LocalMiriaDark.current) Color(0xFF1C202B) else Color(0xFFFAFAFC))
                            .padding(horizontal = 11.pt),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.5.pt)) {
                            Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficPink))
                            Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficYellow))
                            Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficGreen))
                        }

                        Spacer(modifier = Modifier.width(8.pt))

                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Back",
                            tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF6B6D76),
                            modifier = Modifier.size(13.pt)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Forward",
                            tint = Color(0xFFB5B6BE),
                            modifier = Modifier.size(13.pt)
                        )
                        Spacer(modifier = Modifier.width(2.pt))
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reload",
                            tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF6B6D76),
                            modifier = Modifier.size(11.pt)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.pt)
                                .clip(CircleShape)
                                .background(if (LocalMiriaDark.current) Color(0xFF232734) else Color(0xFFF3F3F7))
                                .padding(horizontal = 8.pt, vertical = 3.pt),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.pt)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFF8C8E96),
                                    modifier = Modifier.size(8.5.pt)
                                )
                                Text(
                                    text = liveUrl?.removePrefix("https://")?.removePrefix("http://") ?: "jejustay.example/search",
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF4F515A),
                                    maxLines = 1
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Outlined.IosShare,
                            contentDescription = "Share",
                            tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF6B6D76),
                            modifier = Modifier.size(11.5.pt)
                        )
                        Spacer(modifier = Modifier.width(6.pt))
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New tab",
                            tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF6B6D76),
                            modifier = Modifier.size(12.5.pt)
                        )
                    }
                }

                // Live agent controls bar (Take over / Activity log / Stop) in expanded live mode
                if (isLive && p > 0.65f) {
                    val dark = LocalMiriaDark.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.pt, vertical = 5.pt),
                        horizontalArrangement = Arrangement.spacedBy(6.pt),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onTakeOver != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (manualTakeover) (if (dark) Color(0xFF284235) else Color(0xFFE3F5EB))
                                        else (if (dark) Color(0xFF232734) else Color(0xFFF1F2F6))
                                    )
                                    .clickable { onTakeOver() }
                                    .padding(horizontal = 9.pt, vertical = 4.pt)
                            ) {
                                Text(
                                    text = stringResource(if (manualTakeover) R.string.browser_manual_mode else R.string.browser_take_over),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (dark) Color(0xFFE6E9F0) else Color(0xFF1F2329)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (dark) Color(0xFF232734) else Color(0xFFF1F2F6))
                                .clickable { showLog = !showLog }
                                .padding(horizontal = 9.pt, vertical = 4.pt)
                        ) {
                            Text(
                                text = "${stringResource(R.string.browser_log_toggle)} (${activityLog.size})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (dark) Color(0xFFE6E9F0) else Color(0xFF1F2329)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (onStop != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (dark) Color(0xFF3E2626) else Color(0xFFFCECEC))
                                    .clickable { onStop() }
                                    .padding(horizontal = 9.pt, vertical = 4.pt)
                            ) {
                                Text(
                                    text = stringResource(R.string.browser_stop),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (dark) Color(0xFFFFB4AB) else Color(0xFF9E2A2B)
                                )
                            }
                        }
                    }
                }

                if (isLive && showLog && p > 0.65f) {
                    val dark = LocalMiriaDark.current
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 12.pt, vertical = 6.pt),
                        verticalArrangement = Arrangement.spacedBy(6.pt)
                    ) {
                        items(activityLog) { entry ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.pt))
                                    .background(if (dark) Color(0xFF202430) else Color(0xFFF5F6FA))
                                    .padding(horizontal = 10.pt, vertical = 7.pt)
                            ) {
                                Text(
                                    text = "${entry.action}  ${entry.detail}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (dark) Color(0xFFE6E9F0) else Color(0xFF1F2329),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.url.isNotBlank()) {
                                    Text(
                                        text = entry.url,
                                        fontSize = 9.5.sp,
                                        color = if (dark) Color(0xFF9AA3B5) else Color(0xFF6B6D76),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (isLive && webViewSlot != null) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        webViewSlot()
                    }
                } else {
                // Page content smoothly unblurs & expands from miniature to full scale
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (contentBlur > 0.2.dp) Modifier.blur(contentBlur) else Modifier)
                        .padding(
                            horizontal = lerp(8.pt, 12.pt, p),
                            vertical = lerp(7.pt, 10.pt, p)
                        ),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(lerp(3.pt, 5.pt, p))
                        ) {
                            if (p > 0.35f) {
                                Icon(
                                    imageVector = Icons.Rounded.Waves,
                                    contentDescription = null,
                                    tint = Color(0xFF3E9E8C),
                                    modifier = Modifier
                                        .size(15.pt)
                                        .alpha(((p - 0.35f) / 0.65f).coerceIn(0f, 1f))
                                )
                            }
                            Text(
                                text = "Jeju Stay",
                                fontSize = lerpFloat(8.5f, 14f, p).sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.02).em,
                                color = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF142126),
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (LocalMiriaDark.current) Color(0xFF232734) else Color(0xFFF1F1F4))
                                .padding(
                                    horizontal = lerp(6.pt, 14.pt, p),
                                    vertical = lerp(2.pt, 5.pt, p)
                                )
                        ) {
                            Text(
                                text = "Oceanfront stays",
                                fontSize = lerpFloat(6.5f, 10.5f, p).sp,
                                fontWeight = FontWeight.Medium,
                                color = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF363840),
                                maxLines = 1
                            )
                        }

                        if (p > 0.45f) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.pt),
                                modifier = Modifier.alpha(((p - 0.45f) / 0.55f).coerceIn(0f, 1f))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FavoriteBorder,
                                    contentDescription = null,
                                    tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF555860),
                                    modifier = Modifier.size(13.pt)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = null,
                                    tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF555860),
                                    modifier = Modifier.size(13.pt)
                                )
                            }
                        }
                    }

                    if (p > 0.3f) {
                        Text(
                            text = "3 places by the sea",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyDark,
                            modifier = Modifier.alpha(((p - 0.3f) / 0.7f).coerceIn(0f, 1f))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(lerp(4.pt, 7.pt, p))
                    ) {
                        sampleListings.forEach { item ->
                            Column(modifier = Modifier.weight(1f)) {
                                ListingThumb(
                                    listing = item,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(lerp(52.pt, 73.pt, p)),
                                    cornerRadiusDp = lerpFloat(6f, 10f, p),
                                    showHeart = p > 0.5f
                                )
                                Spacer(modifier = Modifier.height(lerp(3.pt, 6.pt, p)))
                                Text(
                                    text = item.title,
                                    fontSize = lerpFloat(6.5f, 11.5f, p).sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.015).em,
                                    color = MiriaColors.BodyDark,
                                    maxLines = 1
                                )
                                Text(
                                    text = item.price,
                                    fontSize = lerpFloat(5.5f, 9.5f, p).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MiriaColors.SecondaryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                }
            }

            // Small two-dot "eye" cursor moving across the floating browser while AI is working
            if (isWorking) {
                val cursorX = lerp(cardWidth * 0.28f, cardWidth * 0.68f, eyePhase)
                val cursorY = lerp(cardHeight * 0.44f, cardHeight * 0.62f, if (eyePhase < 0.5f) eyePhase * 2f else (1f - eyePhase) * 2f)
                Row(
                    modifier = Modifier
                        .offset(x = cursorX, y = cursorY)
                        .graphicsLayer {
                            rotationY = rotY
                            rotationX = rotX
                            rotationZ = rotZ
                            cameraDistance = 12f * density
                        }
                        .clip(CircleShape)
                        .background(miriaGlass(0.85f))
                        .padding(horizontal = 5.pt, vertical = 3.5.pt),
                    horizontalArrangement = Arrangement.spacedBy(4.pt),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(4.5.pt).clip(CircleShape).background(Color(0xFF14151D)))
                    Box(Modifier.size(4.5.pt).clip(CircleShape).background(Color(0xFF14151D)))
                }
            }
        }
    }
}

@Composable
private fun ListingThumb(
    listing: StayListing,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Float,
    showHeart: Boolean
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadiusDp.pt))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to listing.skyTop,
                    0.55f to listing.skyBottom,
                    1.0f to listing.seaColor
                )
            )
            drawRect(
                color = listing.seaColor,
                topLeft = Offset(0f, size.height * 0.56f),
                size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.44f)
            )
            drawRect(
                color = listing.accentColor,
                topLeft = Offset(size.width * 0.10f, size.height * 0.44f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.48f, size.height * 0.34f)
            )
            drawRect(
                color = Color(0xFFFFF4DC).copy(alpha = 0.85f),
                topLeft = Offset(size.width * 0.22f, size.height * 0.52f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.18f, size.height * 0.16f)
            )
        }

        if (showHeart) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.pt)
                    .size(15.pt)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(10.pt)
                )
            }
        }
    }
}

/**
 * Context chip below collapsed or expanded browser ("Jeju Stay  ×").
 */
@Composable
fun BrowserContextChip(
    label: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpen: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.tactilePress(onClick = { onOpen?.invoke() ?: onDismiss() }),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.pt)
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.015).em,
            color = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF45464E)
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close context",
            tint = if (LocalMiriaDark.current) Color(0xFFE6E9F0) else Color(0xFF282B36),
            modifier = Modifier
                .size(16.pt)
                .tactilePress(onClick = onDismiss)
        )
    }
}
