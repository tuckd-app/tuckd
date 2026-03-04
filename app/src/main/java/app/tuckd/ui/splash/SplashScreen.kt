package app.tuckd.ui.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.tuckd.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onNavigateToWelcome: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToWardrobeSelector: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToInviteAccept: (String) -> Unit,
    pendingDeepLinkCode: String?,
    viewModel: SplashViewModel = hiltViewModel()
) {
    var logoAlpha by remember { mutableFloatStateOf(0f) }
    val animatedAlpha by animateFloatAsState(
        targetValue = logoAlpha,
        animationSpec = tween(600),
        label = "logo_alpha"
    )

    val destination by viewModel.destination.collectAsState()

    LaunchedEffect(Unit) {
        logoAlpha = 1f
        viewModel.bootstrap(pendingDeepLinkCode)
    }

    LaunchedEffect(destination) {
        when (val dest = destination) {
            is SplashDestination.Welcome -> {
                delay(800)
                onNavigateToWelcome()
            }
            is SplashDestination.Auth -> {
                delay(800)
                onNavigateToAuth()
            }
            is SplashDestination.WardrobeSelector -> {
                delay(600)
                onNavigateToWardrobeSelector()
            }
            is SplashDestination.Home -> {
                delay(400)
                onNavigateToHome()
            }
            is SplashDestination.InviteAccept -> {
                delay(400)
                onNavigateToInviteAccept(dest.code)
            }
            null -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.alpha(animatedAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "👗",
                fontSize = 64.sp
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )
        }
    }
}
