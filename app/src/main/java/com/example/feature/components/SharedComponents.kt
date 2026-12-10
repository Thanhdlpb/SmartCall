package com.example.feature.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.LocalizedLabels
import com.example.core.domain.model.CallerCategory
import com.example.core.domain.model.IdentitySourceType
import com.example.core.domain.model.ScreeningAction
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DangerCrimsonContainer
import com.example.ui.theme.NeutralSlate
import com.example.ui.theme.SafeTeal
import com.example.ui.theme.SafeTealContainer
import com.example.ui.theme.WarnAmber
import com.example.ui.theme.WarnAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OneUiCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun CategoryBadge(category: CallerCategory, modifier: Modifier = Modifier) {
    val label = stringResource(LocalizedLabels.categoryRes(category))
    val (bg, fg, icon) = when (category) {
        CallerCategory.SAFE -> Triple(SafeTealContainer, SafeTeal, Icons.Filled.CheckCircle)
        CallerCategory.SCAM -> Triple(DangerCrimsonContainer, DangerCrimson, Icons.Filled.ReportProblem)
        CallerCategory.CONFIRMED_SPAM -> Triple(DangerCrimsonContainer, DangerCrimson, Icons.Filled.Block)
        CallerCategory.USER_BLOCKED -> Triple(DangerCrimsonContainer, DangerCrimson, Icons.Filled.Block)
        CallerCategory.TELEMARKETING -> Triple(WarnAmberContainer, WarnAmber, Icons.Filled.Warning)
        CallerCategory.SUSPECTED_SPAM -> Triple(WarnAmberContainer, WarnAmber, Icons.Filled.Warning)
        CallerCategory.UNKNOWN -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            NeutralSlate,
            Icons.Filled.HelpOutline
        )
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun IdentitySourceChip(identityType: IdentitySourceType) {
    val label = stringResource(LocalizedLabels.identitySourceRes(identityType))
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Security,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun formatActionLabel(action: ScreeningAction): String {
    return stringResource(LocalizedLabels.screeningActionRes(action))
}

@Composable
fun formatTimestamp(epochMs: Long): String {
    val locale = LocalContext.current.resources.configuration.locales[0] ?: Locale.getDefault()
    val pattern = if (locale.language == "vi") "dd/MM HH:mm" else "dd MMM HH:mm"
    val fmt = SimpleDateFormat(pattern, locale)
    return fmt.format(Date(epochMs))
}
