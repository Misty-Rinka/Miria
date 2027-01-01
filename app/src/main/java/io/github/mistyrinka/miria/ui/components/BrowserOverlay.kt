package io.github.mistyrinka.miria.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.unit.sp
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

/**
 * Collapsed 3D-tilted translucent browser card floating to the right of the character
 * (spec: x 205..375 pt, y 105..215 pt).
 */
@Composable
fun CollapsedBrowserCard(
    onExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    Box(
        modifier = modifier
            .size(width = 186.pt, height = 132.pt)
            .tactilePress(onClick = onExpand)
    ) {
        // Faint second ghost layer offset up-left
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = (-6).pt, y = (-5).pt)
                .graphicsLayer {
                    rotationY = 26f
                    rotationX = 8f
                    rotationZ = 4f
                    cameraDistance = 12f * density
                    alpha = 0.42f
                }
                .clip(RoundedCornerShape(16.pt))
                .background(Color.White.copy(alpha = 0.65f))
                .blur(3.dp)
        )

        // Primary 3D tilted translucent card
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = 26f
                    rotationX = 8f
                    rotationZ = 4f
                    cameraDistance = 12f * density
                    alpha = 0.78f
                }
                .clip(RoundedCornerShape(16.pt))
                .background(Color.White.copy(alpha = 0.84f))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(16.pt)
                )
                .padding(8.pt)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .blur(2.2.dp),
                verticalArrangement = Arrangement.spacedBy(5.pt)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Jeju Stay",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F2A33)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFEDEDF2))
                            .padding(horizontal = 6.pt, vertical = 2.pt)
                    ) {
                        Text(
                            text = "Oceanfront stays",
                            fontSize = 6.5.sp,
                            color = Color(0xFF42454E)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.pt)
                ) {
                    sampleListings.forEach { item ->
                        ListingThumb(
                            listing = item,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.pt),
                            cornerRadiusDp = 6f,
                            showHeart = false
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.pt)
                ) {
                    sampleListings.forEach { item ->
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF2B2C32),
                                maxLines = 1
                            )
                            Text(
                                text = item.price,
                                fontSize = 5.5.sp,
                                color = Color(0xFF70737E),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Expanded flat browser card (spec: x 14..379 pt, y 301..528 pt, corner radius 22 pt).
 */
@Composable
fun ExpandedBrowserCard(
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.pt)
            .clip(RoundedCornerShape(22.pt))
            .background(Color.White)
            .border(
                width = 0.8.dp,
                color = Color(0xFFEBEAF2),
                shape = RoundedCornerShape(22.pt)
            )
    ) {
        // Browser chrome toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tactilePress(onClick = onCollapse)
                .background(Color(0xFFFAFAFC))
                .padding(horizontal = 11.pt, vertical = 8.pt),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Pastel traffic lights (6 pt diameter)
            Row(horizontalArrangement = Arrangement.spacedBy(4.5.pt)) {
                Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficPink))
                Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficYellow))
                Box(Modifier.size(6.pt).clip(CircleShape).background(MiriaColors.TrafficGreen))
            }

            Spacer(modifier = Modifier.width(8.pt))

            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Back",
                tint = Color(0xFF6B6D76),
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
                tint = Color(0xFF6B6D76),
                modifier = Modifier.size(11.pt)
            )

            // Centered address pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.pt)
                    .clip(CircleShape)
                    .background(Color(0xFFF3F3F7))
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
                        text = "jejustay.example/search",
                        fontSize = 9.5.sp,
                        color = Color(0xFF4F515A),
                        maxLines = 1
                    )
                }
            }

            Icon(
                imageVector = Icons.Outlined.IosShare,
                contentDescription = "Share",
                tint = Color(0xFF6B6D76),
                modifier = Modifier.size(11.5.pt)
            )
            Spacer(modifier = Modifier.width(6.pt))
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "New tab",
                tint = Color(0xFF6B6D76),
                modifier = Modifier.size(12.5.pt)
            )
        }

        // Static placeholder web page content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 12.pt, vertical = 10.pt)
        ) {
            // Site header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.pt)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Waves,
                        contentDescription = null,
                        tint = Color(0xFF3E9E8C),
                        modifier = Modifier.size(15.pt)
                    )
                    Text(
                        text = "Jeju Stay",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em,
                        color = Color(0xFF142126)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFF1F1F4))
                        .padding(horizontal = 14.pt, vertical = 5.pt)
                ) {
                    Text(
                        text = "Oceanfront stays",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF363840)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.pt)) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = Color(0xFF555860),
                        modifier = Modifier.size(13.pt)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = null,
                        tint = Color(0xFF555860),
                        modifier = Modifier.size(13.pt)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.pt))

            Text(
                text = "3 places by the sea",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.015).em,
                color = MiriaColors.BodyDark
            )

            Spacer(modifier = Modifier.height(8.pt))

            // 3 listing cards (photo ~109 x 73 pt, gap 7 pt, radius 10 pt)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.pt)
            ) {
                sampleListings.forEach { item ->
                    Column(modifier = Modifier.weight(1f)) {
                        ListingThumb(
                            listing = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(73.pt),
                            cornerRadiusDp = 10f,
                            showHeart = true
                        )
                        Spacer(modifier = Modifier.height(6.pt))
                        Text(
                            text = item.title,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.015).em,
                            color = MiriaColors.BodyDark,
                            maxLines = 1
                        )
                        Text(
                            text = item.price,
                            fontSize = 9.5.sp,
                            color = MiriaColors.SecondaryText,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.pt))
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
            // Sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to listing.skyTop,
                    0.55f to listing.skyBottom,
                    1.0f to listing.seaColor
                )
            )
            // Horizon sea band
            drawRect(
                color = listing.seaColor,
                topLeft = Offset(0f, size.height * 0.56f),
                size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.44f)
            )
            // Minimalist architectural cottage silhouette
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
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.tactilePress(onClick = onDismiss),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.pt)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = (-0.015).em,
            color = Color(0xFF45464E)
        )
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Close context",
            tint = Color(0xFF282B36),
            modifier = Modifier.size(16.pt)
        )
    }
}
