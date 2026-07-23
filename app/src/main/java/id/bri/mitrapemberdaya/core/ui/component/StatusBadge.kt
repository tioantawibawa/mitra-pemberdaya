package id.bri.mitrapemberdaya.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.bri.mitrapemberdaya.core.model.StatusDebitur
import id.bri.mitrapemberdaya.core.ui.theme.DangerRed
import id.bri.mitrapemberdaya.core.ui.theme.SuccessGreen
import id.bri.mitrapemberdaya.core.ui.theme.WarningOrange

/** Chip status debitur (docs/05 §1): SEHAT hijau · PERHATIAN oranye · SINYAL merah. */
@Composable
fun StatusBadge(
    status: StatusDebitur,
    modifier: Modifier = Modifier,
) {
    val color = statusColor(status)
    Text(
        text = status.label(),
        color = color,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

fun statusColor(status: StatusDebitur): Color = when (status) {
    StatusDebitur.SEHAT -> SuccessGreen
    StatusDebitur.PERHATIAN -> WarningOrange
    StatusDebitur.SINYAL -> DangerRed
}

fun StatusDebitur.label(): String = when (this) {
    StatusDebitur.SEHAT -> "SEHAT"
    StatusDebitur.PERHATIAN -> "PERHATIAN"
    StatusDebitur.SINYAL -> "SINYAL"
}
