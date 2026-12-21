package space.airsilo.chalchitra.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import space.airsilo.chalchitra.R

@Composable
fun ChalchitraLogo(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.ic_logo_chalchitra),
        contentDescription = "Chalchitra logo",
        modifier = modifier.size(size)
    )
}
