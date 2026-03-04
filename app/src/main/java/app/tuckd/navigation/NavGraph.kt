package app.tuckd.navigation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.tuckd.ui.access.AccessStateScreen
import app.tuckd.ui.archive.ArchiveScreen
import app.tuckd.ui.auth.AuthScreen
import app.tuckd.ui.detail.DetailScreen
import app.tuckd.ui.addedit.AddEditScreen
import app.tuckd.ui.filter.FilterScreen
import app.tuckd.ui.home.HomeScreen
import app.tuckd.ui.invite.InviteAcceptScreen
import app.tuckd.ui.invite.InviteCreateScreen
import app.tuckd.ui.invite.InviteListScreen
import app.tuckd.ui.members.MembersScreen
import app.tuckd.ui.onboarding.WelcomeScreen
import app.tuckd.ui.paywall.PaywallScreen
import app.tuckd.ui.paywall.SubscriptionStatusScreen
import app.tuckd.ui.settings.*
import app.tuckd.ui.splash.SplashScreen
import app.tuckd.ui.wardrobe.WardrobeEditScreen
import app.tuckd.ui.wardrobe.WardrobeSelectorScreen

@Composable
fun NavGraph(
    navController: NavHostController,
    deepLinkIntent: Intent? = null
) {
    // Extract deep link invite code if present
    val deepLinkCode = deepLinkIntent?.data?.let { uri ->
        if (uri.host == "tuckd.app" && uri.path?.startsWith("/invite/") == true) {
            uri.lastPathSegment
        } else if (uri.scheme == "tuckd" && uri.host == "invite") {
            uri.lastPathSegment
        } else null
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {

        // ── A. Start / Auth / Onboarding ──────────────────────────────────────

        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToWelcome = {
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToAuth = {
                    navController.navigate(Screen.AuthGoogle.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToWardrobeSelector = {
                    navController.navigate(Screen.WardrobeSelector.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToInviteAccept = { code ->
                    navController.navigate(Screen.InviteAccept.createRoute(code)) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                pendingDeepLinkCode = deepLinkCode
            )
        }

        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onNavigateToAuth = {
                    navController.navigate(Screen.AuthGoogle.route) {
                        popUpTo(Screen.Welcome.route) { inclusive = true }
                    }
                },
                onNavigateToInviteAccept = { code ->
                    navController.navigate(Screen.InviteAccept.createRoute(code))
                }
            )
        }

        composable(Screen.AuthGoogle.route) {
            AuthScreen(
                onAuthSuccess = {
                    navController.navigate(Screen.WardrobeSelector.route) {
                        popUpTo(Screen.AuthGoogle.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.WardrobeSelector.route) {
            WardrobeSelectorScreen(
                onWardrobeSelected = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.WardrobeSelector.route) { inclusive = true }
                    }
                },
                onCreateWardrobe = {
                    navController.navigate(Screen.WardrobeEdit.createRoute())
                },
                onJoinWardrobe = { code ->
                    if (code != null) navController.navigate(Screen.InviteAccept.createRoute(code))
                    else navController.navigate(Screen.InviteAccept.createRoute(""))
                }
            )
        }

        composable(
            route = Screen.WardrobeEdit.route,
            arguments = listOf(
                navArgument("wardrobeId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStack ->
            val wardrobeId = backStack.arguments?.getString("wardrobeId")
            WardrobeEditScreen(
                wardrobeId = wardrobeId,
                onNavigateBack = { navController.popBackStack() },
                onSaved = {
                    navController.navigate(Screen.WardrobeSelector.route) {
                        popUpTo(Screen.WardrobeEdit.route) { inclusive = true }
                    }
                },
                onWardrobeLimitReached = {
                    navController.navigate(Screen.Paywall.createRoute(PaywallTrigger.WARDROBE_LIMIT))
                }
            )
        }

        composable(
            route = Screen.InviteAccept.route,
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStack ->
            val code = backStack.arguments?.getString("code") ?: ""
            InviteAcceptScreen(
                code = code,
                onAccepted = { wardrobeId ->
                    navController.navigate(Screen.Home.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onDeclined = { navController.popBackStack() }
            )
        }

        // ── B. Core inventory ─────────────────────────────────────────────────

        composable(Screen.Home.route) {
            HomeScreen(
                onItemClick = { itemId -> navController.navigate(Screen.ItemDetail.createRoute(itemId)) },
                onAddClick = { navController.navigate(Screen.ItemEdit.createRoute()) },
                onArchiveClick = { navController.navigate(Screen.Archive.route) },
                onFiltersClick = { navController.navigate(Screen.Filters.route) },
                onMembersClick = { wardrobeId -> navController.navigate(Screen.Members.createRoute(wardrobeId)) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onPaywallTrigger = { trigger ->
                    navController.navigate(Screen.Paywall.createRoute(trigger))
                }
            )
        }

        composable(
            route = Screen.ItemDetail.route,
            arguments = listOf(navArgument("itemId") { type = NavType.StringType })
        ) { backStack ->
            val itemId = backStack.arguments?.getString("itemId") ?: ""
            DetailScreen(
                itemId = itemId,
                onNavigateBack = { navController.popBackStack() },
                onEditClick = { navController.navigate(Screen.ItemEdit.createRoute(itemId)) }
            )
        }

        composable(
            route = Screen.ItemEdit.route,
            arguments = listOf(
                navArgument("itemId") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStack ->
            val itemId = backStack.arguments?.getString("itemId")
            AddEditScreen(
                itemId = itemId,
                onNavigateBack = { navController.popBackStack() },
                onPaywallRequired = { trigger ->
                    navController.navigate(Screen.Paywall.createRoute(trigger))
                }
            )
        }

        composable(Screen.Archive.route) {
            ArchiveScreen(
                onNavigateBack = { navController.popBackStack() },
                onItemClick = { itemId -> navController.navigate(Screen.ItemDetail.createRoute(itemId)) }
            )
        }

        composable(Screen.Filters.route) {
            FilterScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── C. Sharing & access ───────────────────────────────────────────────

        composable(
            route = Screen.Members.route,
            arguments = listOf(navArgument("wardrobeId") { type = NavType.StringType })
        ) { backStack ->
            val wardrobeId = backStack.arguments?.getString("wardrobeId") ?: ""
            MembersScreen(
                wardrobeId = wardrobeId,
                onNavigateBack = { navController.popBackStack() },
                onCreateInvite = { navController.navigate(Screen.InviteCreate.createRoute(wardrobeId)) },
                onManageInvites = { navController.navigate(Screen.InviteList.createRoute(wardrobeId)) }
            )
        }

        composable(
            route = Screen.InviteCreate.route,
            arguments = listOf(navArgument("wardrobeId") { type = NavType.StringType })
        ) { backStack ->
            val wardrobeId = backStack.arguments?.getString("wardrobeId") ?: ""
            InviteCreateScreen(
                wardrobeId = wardrobeId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.InviteList.route,
            arguments = listOf(navArgument("wardrobeId") { type = NavType.StringType })
        ) { backStack ->
            val wardrobeId = backStack.arguments?.getString("wardrobeId") ?: ""
            InviteListScreen(
                wardrobeId = wardrobeId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AccessState.route) {
            AccessStateScreen(
                onSwitchWardrobe = {
                    navController.navigate(Screen.WardrobeSelector.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onSignOut = {
                    navController.navigate(Screen.AuthGoogle.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ── D. Billing / Limits ───────────────────────────────────────────────

        composable(
            route = Screen.Paywall.route,
            arguments = listOf(
                navArgument("trigger") {
                    type = NavType.StringType
                    defaultValue = PaywallTrigger.MANUAL.name
                }
            )
        ) { backStack ->
            val trigger = runCatching {
                PaywallTrigger.valueOf(backStack.arguments?.getString("trigger") ?: "")
            }.getOrDefault(PaywallTrigger.MANUAL)
            PaywallScreen(
                trigger = trigger,
                onNavigateBack = { navController.popBackStack() },
                onPurchaseSuccess = { navController.popBackStack() }
            )
        }

        composable(Screen.SubscriptionStatus.route) {
            SubscriptionStatusScreen(
                onNavigateBack = { navController.popBackStack() },
                onUpgrade = { navController.navigate(Screen.Paywall.createRoute()) }
            )
        }

        // ── E. Settings ───────────────────────────────────────────────────────

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onProfileClick = { navController.navigate(Screen.SettingsProfile.route) },
                onDataClick = { navController.navigate(Screen.SettingsData.route) },
                onPreferencesClick = { navController.navigate(Screen.SettingsPreferences.route) },
                onHelpClick = { navController.navigate(Screen.SettingsHelp.route) },
                onLegalClick = { navController.navigate(Screen.SettingsLegal.route) },
                onSubscriptionClick = { navController.navigate(Screen.SubscriptionStatus.route) }
            )
        }

        composable(Screen.SettingsProfile.route) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onSignedOut = {
                    navController.navigate(Screen.AuthGoogle.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.SettingsData.route) {
            DataBackupScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.SettingsPreferences.route) {
            PreferencesScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.SettingsHelp.route) {
            HelpFeedbackScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.SettingsLegal.route) {
            LegalPrivacyScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}
