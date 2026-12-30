package top.uxjl.echo.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.uxjl.echo.R
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens

enum class EchoCloudMood {
    CALM,
    SERENE,
    CURIOUS
}

/**
 * Original Echo cloud mascot cutout (transparent background WebP) with 3 restrained
 * expressions strictly reserved for quiet empty states.
 */
@Composable
fun EchoCloudIllustration(
    mood: EchoCloudMood = EchoCloudMood.CALM,
    width: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val resId = when (mood) {
        EchoCloudMood.CALM -> R.drawable.ic_cloud_calm
        EchoCloudMood.SERENE -> R.drawable.ic_cloud_serene
        EchoCloudMood.CURIOUS -> R.drawable.ic_cloud_curious
    }
    Image(
        painter = painterResource(id = resId),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .width(width)
            .aspectRatio(320f / 258f)
    )
}

@Composable
fun EchoCloudEmptyState(
    title: String,
    subtitle: String? = null,
    mood: EchoCloudMood = EchoCloudMood.CALM,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EchoCloudIllustration(mood = mood)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            color = tokens.textPrimary.copy(alpha = 0.85f),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = tokens.textMuted,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = EchoUiZhFontFamily,
                textAlign = TextAlign.Center
            )
        }
    }
}
