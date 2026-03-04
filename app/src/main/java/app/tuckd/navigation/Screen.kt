package app.tuckd.navigation

/**
 * All navigation routes in the app.
 * Matches the route map from tuckd-app-screens-dev-plan.md.
 */
sealed class Screen(val route: String) {

    // ── A. Start / Auth / Onboarding ──────────────────────────────────────────

    /** A1: Bootstrap / Session restore */
    object Splash : Screen("splash")

    /** A2: Welcome / Onboarding (3 steps) */
    object Welcome : Screen("welcome")

    /** A3: Google Sign-In */
    object AuthGoogle : Screen("auth_google")

    /** A4: Wardrobe selector */
    object WardrobeSelector : Screen("wardrobe_selector")

    /** A5: Create / Edit wardrobe */
    object WardrobeEdit : Screen("wardrobe_edit?wardrobeId={wardrobeId}") {
        fun createRoute(wardrobeId: String? = null) =
            if (wardrobeId != null) "wardrobe_edit?wardrobeId=$wardrobeId"
            else "wardrobe_edit"
    }

    /** A6: Accept invite via deep link or code */
    object InviteAccept : Screen("invite_accept/{code}") {
        fun createRoute(code: String) = "invite_accept/$code"
    }

    // ── B. Core inventory ─────────────────────────────────────────────────────

    /** B1: Home / Inventory list */
    object Home : Screen("home")

    /** B2: Item detail */
    object ItemDetail : Screen("item_detail/{itemId}") {
        fun createRoute(itemId: String) = "item_detail/$itemId"
    }

    /** B3: Add / Edit item */
    object ItemEdit : Screen("item_edit?itemId={itemId}") {
        fun createRoute(itemId: String? = null) =
            if (itemId != null) "item_edit?itemId=$itemId" else "item_edit"
    }

    /** B4: Archive */
    object Archive : Screen("archive")

    /** B5: Filters sheet (Launch+) */
    object Filters : Screen("filters")

    // ── C. Sharing & access ───────────────────────────────────────────────────

    /** C1: Members & access */
    object Members : Screen("members/{wardrobeId}") {
        fun createRoute(wardrobeId: String) = "members/$wardrobeId"
    }

    /** C2: Create invite */
    object InviteCreate : Screen("invite_create/{wardrobeId}") {
        fun createRoute(wardrobeId: String) = "invite_create/$wardrobeId"
    }

    /** C3: Invite list management */
    object InviteList : Screen("invite_list/{wardrobeId}") {
        fun createRoute(wardrobeId: String) = "invite_list/$wardrobeId"
    }

    /** C4: Access state / permission error */
    object AccessState : Screen("access_state")

    // ── D. Billing / Limits ───────────────────────────────────────────────────

    /** D1: Premium paywall */
    object Paywall : Screen("paywall?trigger={trigger}") {
        fun createRoute(trigger: PaywallTrigger = PaywallTrigger.MANUAL) =
            "paywall?trigger=${trigger.name}"
    }

    /** D2: Subscription status */
    object SubscriptionStatus : Screen("subscription_status")

    // ── E. Settings ───────────────────────────────────────────────────────────

    /** E1: Settings hub */
    object Settings : Screen("settings")

    /** E2: Profile & account */
    object SettingsProfile : Screen("settings_profile")

    /** E3: Data & backup */
    object SettingsData : Screen("settings_data")

    /** E4: Preferences */
    object SettingsPreferences : Screen("settings_preferences")

    /** E5: Help & feedback */
    object SettingsHelp : Screen("settings_help")

    /** E6: Legal & privacy */
    object SettingsLegal : Screen("settings_legal")
}

enum class PaywallTrigger {
    MANUAL,          // User opened from settings
    ITEM_LIMIT,      // Hit 50-item limit
    PHOTO_LIMIT,     // Hit 1-photo limit
    WARDROBE_LIMIT,  // Hit 1-wardrobe limit
    SHARE_ATTEMPT,   // Tried to share without premium
    TRIAL_ENDING     // 24h before trial expiry
}
