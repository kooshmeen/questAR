package ro.kooshmeen.questar.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ro.kooshmeen.questar.ui.AppViewModel
import ro.kooshmeen.questar.ui.screens.ar.ArAttachScreen
import ro.kooshmeen.questar.ui.screens.escaperoom.EscapeRoomScreen
import ro.kooshmeen.questar.ui.screens.home.HomeScreen
import ro.kooshmeen.questar.ui.screens.hunt.creator.HuntCreatorScreen
import ro.kooshmeen.questar.ui.screens.hunt.list.HuntListScreen
import ro.kooshmeen.questar.ui.screens.hunt.player.HuntPlayerScreen

object Routes {
    const val HOME = "home"
    const val HUNT_LIST = "hunt_list"
    const val HUNT_CREATOR = "hunt_creator"
    const val HUNT_CREATOR_ARG = "huntId"
    const val HUNT_PLAYER = "hunt_player"
    const val HUNT_PLAYER_ARG = "huntId"
    const val ESCAPE_ROOM = "escape_room"
    const val AR_ATTACH = "ar_attach"
    const val AR_ATTACH_ARG = "hintId"

    fun huntCreator(huntId: String? = null) = "hunt_creator?huntId=${huntId ?: ""}"
    fun huntPlayer(huntId: String) = "hunt_player/$huntId"
    fun arAttach(hintId: String) = "$AR_ATTACH/$hintId"
}

// keys for passing the hosted anchor back up to HuntCreatorScreen via savedStateHandle
private const val AR_RESULT_HINT_ID = "arAttachHintId"
private const val AR_RESULT_CLOUD_ANCHOR_ID = "arAttachCloudAnchorId"

@Composable
fun AppNavGraph(navController: NavHostController = rememberNavController()) {
    val appViewModel: AppViewModel = viewModel()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                appViewModel = appViewModel,
                onNavigateToHuntList = { navController.navigate(Routes.HUNT_LIST) },
                onNavigateToEscapeRoom = { navController.navigate(Routes.ESCAPE_ROOM) }
            )
        }
        composable(Routes.HUNT_LIST) {
            HuntListScreen(
                appViewModel = appViewModel,
                onStartHunt = { huntId -> navController.navigate(Routes.huntPlayer(huntId)) },
                onEditHunt = { huntId -> navController.navigate(Routes.huntCreator(huntId)) },
                onCreateHunt = { navController.navigate(Routes.huntCreator(null)) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "${Routes.HUNT_CREATOR}?${Routes.HUNT_CREATOR_ARG}={${Routes.HUNT_CREATOR_ARG}}",
            arguments = listOf(
                navArgument(Routes.HUNT_CREATOR_ARG) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val huntIdArg = backStackEntry.arguments?.getString(Routes.HUNT_CREATOR_ARG)
            val huntId = if (huntIdArg.isNullOrBlank()) null else huntIdArg
            val arHintId = backStackEntry.savedStateHandle
                .getStateFlow<String?>(AR_RESULT_HINT_ID, null).collectAsState().value
            val arCloudAnchorId = backStackEntry.savedStateHandle
                .getStateFlow<String?>(AR_RESULT_CLOUD_ANCHOR_ID, null).collectAsState().value
            val arAttachResult =
                if (arHintId != null && arCloudAnchorId != null) Pair(arHintId, arCloudAnchorId) else null
            HuntCreatorScreen(
                huntId = huntId,
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() },
                onAttachArHint = { hintId -> navController.navigate(Routes.arAttach(hintId)) },
                arAttachResult = arAttachResult,
                onArAttachResultConsumed = {
                    backStackEntry.savedStateHandle[AR_RESULT_HINT_ID] = null
                    backStackEntry.savedStateHandle[AR_RESULT_CLOUD_ANCHOR_ID] = null
                }
            )
        }
        composable(
            route = "${Routes.AR_ATTACH}/{${Routes.AR_ATTACH_ARG}}",
            arguments = listOf(navArgument(Routes.AR_ATTACH_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val hintId = backStackEntry.arguments?.getString(Routes.AR_ATTACH_ARG).orEmpty()
            ArAttachScreen(
                onHosted = { cloudAnchorId ->
                    navController.previousBackStackEntry?.savedStateHandle?.set(AR_RESULT_HINT_ID, hintId)
                    navController.previousBackStackEntry?.savedStateHandle?.set(AR_RESULT_CLOUD_ANCHOR_ID, cloudAnchorId)
                    navController.popBackStack()
                },
                onCancel = { navController.popBackStack() }
            )
        }
        composable(
            route = "${Routes.HUNT_PLAYER}/{${Routes.HUNT_PLAYER_ARG}}",
            arguments = listOf(navArgument(Routes.HUNT_PLAYER_ARG) { type = NavType.StringType })
        ) { backStackEntry ->
            val huntId = backStackEntry.arguments?.getString(Routes.HUNT_PLAYER_ARG).orEmpty()
            HuntPlayerScreen(huntId = huntId, onBack = { navController.popBackStack() })
        }
        composable(Routes.ESCAPE_ROOM) {
            EscapeRoomScreen(onBack = { navController.popBackStack() })
        }
    }
}
