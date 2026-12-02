package app.colormaker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.colormaker.AppContainer
import app.colormaker.engine.Ingredient
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.home.HomeScreen
import app.colormaker.ui.photo.CameraScreen
import app.colormaker.ui.photo.SampleScreen
import app.colormaker.ui.photo.SampleViewModel
import app.colormaker.ui.picker.TargetPickerScreen
import app.colormaker.ui.recipe.RecipeScreen
import app.colormaker.ui.recipe.RecipeViewModel
import app.colormaker.ui.results.ResultsScreen
import app.colormaker.ui.results.ResultsViewModel
import kotlinx.serialization.Serializable

@Serializable
private object HomeRoute

@Serializable
private object PickTargetRoute

@Serializable
private object CameraRoute

/** [photoUri] is a gallery photo; without one, the photo just taken with the camera is used. */
@Serializable
private data class SampleRoute(val photoUri: String? = null)

@Serializable
private data class ResultsRoute(val targetArgb: Int)

@Serializable
private data class RecipeRoute(
    val targetArgb: Int,
    val paletteId: Long,
    val paintIds: List<Long>,
    val parts: List<Float>,
) {
    fun ingredients() = paintIds.zip(parts) { id, parts -> Ingredient(id, parts.toDouble()) }
}

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                palettes = container.palettes.all(),
                onMatchColour = { navController.navigate(PickTargetRoute) },
            )
        }
        composable<PickTargetRoute> {
            TargetPickerScreen(
                onBack = navController::popBackStack,
                onPicked = { navController.navigate(ResultsRoute(it.toArgb())) },
                onTakePhoto = { navController.navigate(CameraRoute) },
                onPhotoChosen = { navController.navigate(SampleRoute(it.toString())) },
            )
        }
        composable<CameraRoute> {
            CameraScreen(
                onBack = navController::popBackStack,
                onCaptured = { photo ->
                    container.photos.current = photo
                    navController.navigate(SampleRoute()) { popUpTo<CameraRoute> { inclusive = true } }
                },
            )
        }
        composable<SampleRoute> { entry ->
            val route = entry.toRoute<SampleRoute>()
            SampleScreen(
                viewModel = viewModel {
                    SampleViewModel(route.photoUri?.toUri(), container.photos, container.photoLoader)
                },
                onBack = navController::popBackStack,
                onPicked = { navController.navigate(ResultsRoute(it.toArgb())) },
            )
        }
        composable<ResultsRoute> { entry ->
            val route = entry.toRoute<ResultsRoute>()
            ResultsScreen(
                viewModel = viewModel {
                    ResultsViewModel(Srgb.fromArgb(route.targetArgb), container.palettes, container.solvers)
                },
                onBack = navController::popBackStack,
                onOpenRecipe = { paletteId, summary ->
                    val ingredients = summary.simplified.ingredients
                    navController.navigate(
                        RecipeRoute(
                            targetArgb = route.targetArgb,
                            paletteId = paletteId,
                            paintIds = ingredients.map { it.paintId },
                            parts = ingredients.map { it.parts.toFloat() },
                        ),
                    )
                },
            )
        }
        composable<RecipeRoute> { entry ->
            val route = entry.toRoute<RecipeRoute>()
            RecipeScreen(
                viewModel = viewModel {
                    RecipeViewModel(
                        target = Srgb.fromArgb(route.targetArgb),
                        paletteId = route.paletteId,
                        ingredients = route.ingredients(),
                        palettes = container.palettes,
                        solvers = container.solvers,
                    )
                },
                onBack = navController::popBackStack,
            )
        }
    }
}
