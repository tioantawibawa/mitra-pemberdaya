package id.bri.mitrapemberdaya.navigation

/**
 * Rute navigasi (docs/05-screens-flows.md §2). Argumen cukup `debtorId: Long`
 * (docs/02-arsitektur.md §3 keputusan 5).
 */
sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Leaderboard : Screen("leaderboard")

    data object DebtorDetail : Screen("debtor/{debtorId}") {
        fun createRoute(debtorId: Long) = "debtor/$debtorId"
    }

    data object VisitCheckIn : Screen("visit/{debtorId}") {
        fun createRoute(debtorId: Long) = "visit/$debtorId"
    }

    data object BusinessUpdate : Screen("business/{debtorId}") {
        fun createRoute(debtorId: Long) = "business/$debtorId"
    }

    data object ModuleChecklist : Screen("module/{debtorId}") {
        fun createRoute(debtorId: Long) = "module/$debtorId"
    }

    companion object {
        const val ARG_DEBTOR_ID = "debtorId"
    }
}

/** Tab pada bottom navigation di Beranda (docs/05 §2). */
enum class HomeTab(val label: String) {
    BERANDA("Beranda"),
    SINYAL("Sinyal"),
    INSENTIF("Insentif"),
    PROFIL("Profil"),
}
