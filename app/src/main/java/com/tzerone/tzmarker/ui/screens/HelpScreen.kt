package com.tzerone.tzmarker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tzerone.tzmarker.R
import com.tzerone.tzmarker.ui.components.SectionCard
import com.tzerone.tzmarker.ui.components.SectionLabel
import com.tzerone.tzmarker.ui.components.StudioIcons
import com.tzerone.tzmarker.ui.theme.StudioRadii
import com.tzerone.tzmarker.ui.theme.StudioTheme

@Composable
fun HelpScreen(
    modifier: Modifier = Modifier,
) {
    val palette = StudioTheme.palette
    val faqs = listOf(
        R.string.help_q1 to R.string.help_a1,
        R.string.help_q2 to R.string.help_a2,
        R.string.help_q3 to R.string.help_a3,
        R.string.help_q4 to R.string.help_a4,
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel(text = stringResource(R.string.help_faq_section))
            SectionCard {
                faqs.forEachIndexed { idx, (qRes, aRes) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        Text(
                            text = stringResource(qRes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(aRes),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 18.sp),
                            color = palette.textMuted,
                        )
                    }
                    if (idx < faqs.lastIndex) {
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                    }
                }
            }

            SectionLabel(text = stringResource(R.string.help_limitation_section))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StudioRadii.card),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.warningSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = StudioIcons.ShieldAlert,
                            contentDescription = null,
                            tint = palette.warning,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.help_limitation_title),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.help_limitation_body),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 18.sp),
                            color = palette.textMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
