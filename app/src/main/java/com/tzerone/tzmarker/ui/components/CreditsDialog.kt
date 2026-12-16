package com.tzerone.tzmarker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.ui.theme.StudioTheme

@Composable
fun CreditsDialog(
    onDismiss: () -> Unit,
) {
    val palette = StudioTheme.palette
    val uriHandler = LocalUriHandler.current

    val rowBg = if (palette.isDark) Color(0xFF172234) else Color(0xFFF1F6FE)
    val rowBorder = if (palette.isDark) Color(0xFF24334D) else Color(0xFFDCE8FB)
    val chipBg = if (palette.isDark) Color(0xFF1E293B) else Color.White
    val logoBg = if (palette.isDark) Color(0xFF1E293B) else Color.White
    val logoFg = if (palette.isDark) Color.White else Color(0xFF12203A)
    val barBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF4A9BFF), palette.accent),
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .testTag("credits_dialog")
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(26.dp),
                        ambientColor = palette.accent.copy(alpha = 0.28f),
                        spotColor = palette.accent.copy(alpha = 0.28f),
                    ),
                shape = RoundedCornerShape(26.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, if (palette.isDark) palette.border else Color.White),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    // Close button top-right
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 14.dp, end = 14.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accentSoft)
                            .clickable(onClick = onDismiss)
                            .testTag("credits_close_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = StudioIcons.Close,
                            contentDescription = stringResource(R.string.cd_close_credits),
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 34.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // App icon tile
                        Surface(
                            modifier = Modifier.size(70.dp),
                            shape = RoundedCornerShape(20.dp),
                            color = logoBg,
                            border = BorderStroke(1.dp, rowBorder),
                            shadowElevation = 4.dp,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = StudioIcons.BrandPen,
                                    contentDescription = stringResource(R.string.cd_brand_icon),
                                    tint = logoFg,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Title
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Gradient accent bar
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barBrush),
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Info rows
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CreditInfoRow(
                                icon = StudioIcons.Phone,
                                rowBg = rowBg,
                                rowBorder = rowBorder,
                                chipBg = chipBg,
                                accentColor = palette.accent,
                                text = buildAnnotatedString {
                                    withStyle(
                                        SpanStyle(
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        append(stringResource(R.string.app_name))
                                    }
                                    append(" ")
                                    append(stringResource(R.string.credits_app_tagline))
                                },
                                textColor = palette.textMuted,
                            )

                            CreditInfoRow(
                                icon = StudioIcons.User,
                                rowBg = rowBg,
                                rowBorder = rowBorder,
                                chipBg = chipBg,
                                accentColor = palette.accent,
                                text = buildAnnotatedString {
                                    append(stringResource(R.string.credits_developed_by_prefix))
                                    append(" ")
                                    withStyle(
                                        SpanStyle(
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    ) {
                                        append("Tzerone - Tarhit")
                                    }
                                },
                                textColor = palette.textMuted,
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // About section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = stringResource(R.string.credits_about_heading),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.accent,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.credits_about_body),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 22.sp,
                                ),
                                color = palette.textMuted,
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Divider bar
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barBrush),
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Social buttons row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SocialCircleButton(
                                icon = StudioIcons.Facebook,
                                contentDescription = "Facebook",
                                brandColor = Color(0xFF1877F2),
                                onClick = { uriHandler.openUri("https://www.facebook.com/share/1JNygDgz3Z/") },
                            )
                            SocialCircleButton(
                                icon = StudioIcons.Instagram,
                                contentDescription = "Instagram",
                                brandColor = Color(0xFFDD2A7B),
                                onClick = { uriHandler.openUri("https://www.instagram.com/tzerone01") },
                            )
                            SocialCircleButton(
                                icon = StudioIcons.YouTube,
                                contentDescription = "YouTube",
                                brandColor = Color(0xFFFF0000),
                                onClick = { uriHandler.openUri("https://youtube.com/@tzerone01") },
                            )
                            SocialCircleButton(
                                icon = StudioIcons.Telegram,
                                contentDescription = "Telegram",
                                brandColor = Color(0xFF26A5E4),
                                onClick = { uriHandler.openUri("https://t.me/tzeron01") },
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Copyright footer
                        Text(
                            text = stringResource(R.string.credits_copyright),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                            ),
                            color = palette.textMuted.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditInfoRow(
    icon: ImageVector,
    rowBg: Color,
    rowBorder: Color,
    chipBg: Color,
    accentColor: Color,
    text: androidx.compose.ui.text.AnnotatedString,
    textColor: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = rowBg,
        border = BorderStroke(1.dp, rowBorder),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(34.dp),
                shape = RoundedCornerShape(11.dp),
                color = chipBg,
                shadowElevation = 2.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.5.sp,
                ),
                color = textColor,
            )
        }
    }
}

@Composable
private fun SocialCircleButton(
    icon: ImageVector,
    contentDescription: String,
    brandColor: Color,
    onClick: () -> Unit,
) {
    val palette = StudioTheme.palette
    val bg = if (palette.isDark) Color(0xFF1E293B) else Color.White
    val borderColor = if (palette.isDark) palette.border else Color(0xFFE3EAF6)
    Box(
        modifier = Modifier
            .size(44.dp)
            .shadow(4.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = brandColor,
            modifier = Modifier.size(20.dp),
        )
    }
}
