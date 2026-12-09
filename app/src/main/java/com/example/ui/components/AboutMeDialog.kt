package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig

private data class BioBullet(
    val title: String,
    val description: String
)

private val jhorBioBullets = listOf(
    BioBullet(
        title = "Not Your Average Dev:",
        description = "Powered by caffeine, dad jokes, & a healthy dose of Deadpool-style sarcasm."
    ),
    BioBullet(
        title = "Indie App Builder:",
        description = "Crafting lightweight, bloat-free Android, PC, & web based applications."
    ),
    BioBullet(
        title = "For The People:",
        description = "Dedicated to open-source, free, & user-controlled software."
    ),
    BioBullet(
        title = "Gaming Tinkerer:",
        description = "Passionate about both modern titles & retro emulation, bridging the gap across PC, handhelds, & mobile."
    ),
    BioBullet(
        title = "Off the Clock:",
        description = "Dad, Husband, Eagle Scout, Gamer, & Hooper."
    )
)

@Composable
fun AboutMeDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(context, "Unable to open link on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    val cardBg = Color(0xFFF8FAFF)
    val darkNavy = Color(0xFF0F172A)
    val bioSurfaceColor = Color(0xFFF0F7FF)
    val bioBorderColor = Color(0xFFB6E0FE)
    val cyanAccent = Color(0xFF00E5FF)
    val violetAccent = Color(0xFF8B5CF6)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .testTag("about_me_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = cardBg,
            border = BorderStroke(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(cyanAccent, violetAccent, Color(0xFF38BDF8))
                )
            ),
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header banner with diagonal neon accents & overlapping circular avatar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                    ) {
                        val w = size.width
                        val h = size.height

                        // Deep cosmic navy header
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0B1325),
                                    Color(0xFF131D38),
                                    Color(0xFF151936)
                                )
                            ),
                            size = Size(w, h)
                        )

                        // Left neon cyan diagonal streaks
                        val cyanStreaks = listOf(
                            Triple(0.00f, 0.34f, 5.5f),
                            Triple(0.06f, 0.62f, 3.5f),
                            Triple(0.14f, 0.86f, 2.5f)
                        )
                        cyanStreaks.forEachIndexed { idx, (startYFrac, endYFrac, stroke) ->
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(cyanAccent.copy(alpha = 0.85f), cyanAccent.copy(alpha = 0.1f))
                                ),
                                start = Offset(w * (0.04f + idx * 0.06f), h * startYFrac),
                                end = Offset(w * (0.28f - idx * 0.03f), h * endYFrac),
                                strokeWidth = stroke.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Right neon violet/magenta diagonal streaks
                        val purpleStreaks = listOf(
                            Triple(0.12f, 0.44f, 5.5f),
                            Triple(0.32f, 0.72f, 3.5f),
                            Triple(0.54f, 0.90f, 2.5f)
                        )
                        purpleStreaks.forEachIndexed { idx, (startYFrac, endYFrac, stroke) ->
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFA855F7).copy(alpha = 0.88f), Color(0xFFEC4899).copy(alpha = 0.15f))
                                ),
                                start = Offset(w * (0.96f - idx * 0.05f), h * startYFrac),
                                end = Offset(w * (0.72f + idx * 0.03f), h * endYFrac),
                                strokeWidth = stroke.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Crisp angled card cutout rising into the center
                        val cutoutPath = Path().apply {
                            moveTo(0f, h * 0.68f)
                            lineTo(w * 0.25f, h)
                            lineTo(w * 0.41f, h * 0.60f)
                            lineTo(w * 0.59f, h * 0.60f)
                            lineTo(w * 0.75f, h)
                            lineTo(w, h * 0.68f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(path = cutoutPath, color = cardBg)

                        // Thin glowing edge trim along left & right diagonal shoulders
                        drawLine(
                            color = cyanAccent.copy(alpha = 0.75f),
                            start = Offset(0f, h * 0.68f),
                            end = Offset(w * 0.25f, h),
                            strokeWidth = 2.dp.toPx()
                        )
                        drawLine(
                            color = Color(0xFFA855F7).copy(alpha = 0.75f),
                            start = Offset(w * 0.75f, h),
                            end = Offset(w, h * 0.68f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }

                    // Close button in top right
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(40.dp),
                        shape = CircleShape,
                        color = Color(0xFF0E172B).copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("about_me_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close About Me",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Centered circular cyberpunk avatar overlapping the cutout
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(96.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0F1F))
                            .border(3.dp, Color.White, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape)
                    ) {
                        CyberpunkDevAvatar(modifier = Modifier.fillMaxSize())
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "JHor",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = darkNavy,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Decorative gradient bars flanking hollow ring
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, cyanAccent.copy(alpha = 0.85f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .size(10.dp)
                            .border(2.dp, darkNavy, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(violetAccent.copy(alpha = 0.85f), Color.Transparent)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "ABOUT ME",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 1.4.sp,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Rounded Bio Box
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = bioSurfaceColor,
                    border = BorderStroke(1.dp, bioBorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        jhorBioBullets.forEach { bullet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    color = Color(0xFF334155),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                color = darkNavy,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ) {
                                            append(bullet.title)
                                        }
                                        append("\n")
                                        withStyle(
                                            SpanStyle(
                                                color = Color(0xFF334155),
                                                fontWeight = FontWeight.Normal
                                            )
                                        ) {
                                            append(bullet.description)
                                        }
                                    },
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.5.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Three full-width pill action buttons
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AboutMePillButton(
                        label = "SUPPORT ON KO-FI",
                        containerColor = Color(0xFF00B894),
                        borderColor = Color(0xFF34D399).copy(alpha = 0.55f),
                        badgeIcon = Icons.Rounded.Favorite,
                        badgeTint = Color(0xFFEF4444),
                        badgeIsSquare = true,
                        testTag = "about_me_kofi_button",
                        onClick = { openExternalUrl("https://ko-fi.com/jhor23") }
                    )

                    AboutMePillButton(
                        label = "VIEW SOURCE (GITHUB)",
                        containerColor = Color(0xFF081B33),
                        borderColor = Color(0xFF38BDF8).copy(alpha = 0.55f),
                        badgeIcon = Icons.Rounded.Code,
                        badgeTint = Color(0xFF081B33),
                        badgeIsSquare = false,
                        testTag = "about_me_github_button",
                        onClick = { openExternalUrl("https://github.com/JHor23/NovaPlayer") }
                    )

                    AboutMePillButton(
                        label = "CHECK OUT MY PROJECTS",
                        containerColor = Color(0xFF7C00FF),
                        borderColor = Color(0xFFC084FC).copy(alpha = 0.65f),
                        badgeIcon = Icons.Rounded.Folder,
                        badgeTint = Color(0xFF7C00FF),
                        badgeIsSquare = false,
                        testTag = "about_me_projects_button",
                        onClick = { openExternalUrl("https://github.com/JHor23/") }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Footer version bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, cyanAccent.copy(alpha = 0.7f))
                                )
                            )
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} | Thanks for the support!",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF475569),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(violetAccent.copy(alpha = 0.7f), Color.Transparent)
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutMePillButton(
    label: String,
    containerColor: Color,
    borderColor: Color,
    badgeIcon: ImageVector,
    badgeTint: Color,
    badgeIsSquare: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                modifier = Modifier.size(26.dp),
                shape = if (badgeIsSquare) RoundedCornerShape(7.dp) else CircleShape,
                color = Color.White
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CyberpunkDevAvatar(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Neon cyberpunk night city backdrop
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF060A18), Color(0xFF0F1936), Color(0xFF1A103D))
            )
        )

        // Glowing neon city light bars in background
        drawRoundRect(
            color = Color(0xFF00E5FF).copy(alpha = 0.55f),
            topLeft = Offset(w * 0.08f, h * 0.16f),
            size = Size(w * 0.11f, h * 0.42f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = Color(0xFFEC4899).copy(alpha = 0.50f),
            topLeft = Offset(w * 0.81f, h * 0.20f),
            size = Size(w * 0.10f, h * 0.38f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawCircle(
            color = Color(0xFF38BDF8).copy(alpha = 0.35f),
            radius = w * 0.36f,
            center = Offset(cx, h * 0.42f)
        )

        // Hoodie shoulders
        val shoulders = Path().apply {
            moveTo(w * 0.08f, h)
            quadraticTo(w * 0.16f, h * 0.68f, cx, h * 0.65f)
            quadraticTo(w * 0.84f, h * 0.68f, w * 0.92f, h)
            close()
        }
        drawPath(path = shoulders, color = Color(0xFF10182C))

        // Hoodie collar rim
        drawArc(
            color = Color(0xFF38BDF8).copy(alpha = 0.65f),
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.62f),
            size = Size(w * 0.56f, h * 0.28f),
            style = Stroke(width = 2.dp.toPx())
        )

        // Outer hood silhouette
        val hoodPath = Path().apply {
            moveTo(w * 0.22f, h * 0.72f)
            cubicTo(w * 0.18f, h * 0.25f, w * 0.32f, h * 0.10f, cx, h * 0.10f)
            cubicTo(w * 0.68f, h * 0.10f, w * 0.82f, h * 0.25f, w * 0.78f, h * 0.72f)
            close()
        }
        drawPath(
            path = hoodPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF1F2A48), Color(0xFF0E1528))
            )
        )
        drawPath(
            path = hoodPath,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF00E5FF), Color(0xFFA855F7))
            ),
            style = Stroke(width = 2.dp.toPx())
        )

        // Futuristic cyber visor mask face
        val maskPath = Path().apply {
            moveTo(w * 0.32f, h * 0.34f)
            lineTo(cx, h * 0.24f)
            lineTo(w * 0.68f, h * 0.34f)
            lineTo(w * 0.64f, h * 0.62f)
            lineTo(cx, h * 0.70f)
            lineTo(w * 0.36f, h * 0.62f)
            close()
        }
        drawPath(
            path = maskPath,
            brush = Brush.verticalGradient(
                listOf(Color(0xFF0B1222), Color(0xFF192440))
            )
        )
        drawPath(
            path = maskPath,
            color = Color(0xFF38BDF8).copy(alpha = 0.75f),
            style = Stroke(width = 1.4.dp.toPx())
        )

        // Glowing cyan visor eyes
        val leftEye = Path().apply {
            moveTo(w * 0.36f, h * 0.42f)
            lineTo(w * 0.47f, h * 0.44f)
            lineTo(w * 0.44f, h * 0.48f)
            close()
        }
        val rightEye = Path().apply {
            moveTo(w * 0.64f, h * 0.42f)
            lineTo(w * 0.53f, h * 0.44f)
            lineTo(w * 0.56f, h * 0.48f)
            close()
        }
        drawPath(leftEye, color = Color(0xFF00E5FF))
        drawPath(rightEye, color = Color(0xFF00E5FF))

        // Glowing cyber mask circuit lines & chest emblem
        drawLine(
            color = Color(0xFFA855F7).copy(alpha = 0.85f),
            start = Offset(cx, h * 0.27f),
            end = Offset(cx, h * 0.39f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF00E5FF).copy(alpha = 0.75f),
            start = Offset(w * 0.43f, h * 0.57f),
            end = Offset(w * 0.57f, h * 0.57f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF00E5FF).copy(alpha = 0.6f),
            start = Offset(w * 0.45f, h * 0.62f),
            end = Offset(w * 0.55f, h * 0.62f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF00E5FF),
            radius = 2.5.dp.toPx(),
            center = Offset(cx, h * 0.84f)
        )
    }
}
