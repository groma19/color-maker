package app.colormaker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import app.colormaker.AppContainer
import app.colormaker.engine.Ingredient
import app.colormaker.engine.color.Srgb
import app.colormaker.ui.home.HomeScreen
import app.colormaker.ui.home.HomeViewModel
import app.colormaker.ui.intro.IntroScreen
import app.colormaker.ui.palette.PaintEditorScreen
import app.colormaker.ui.palette.PaintEditorViewModel
import app.colormaker.ui.palette.PaletteScreen
import app.colormaker.ui.palette.PaletteViewModel
import app.colormaker.ui.photo.CameraScreen
import app.colormaker.ui.photo.SampleScreen
import app.colormaker.ui.photo.SampleViewModel
import app.colormaker.ui.picker.TargetPickerScreen
import app.colormaker.ui.recipe.RecipeScreen
import app.colormaker.ui.recipe.RecipeViewModel
import app.colormaker.ui.results.ResultsScreen
import app.colormaker.ui.results.ResultsViewModel
import app.colormaker.ui.saved.SavedRecipeScreen
import app.colormaker.ui.saved.SavedRecipeViewModel
import kotlinx.serialization.Serializable

@Serializable
private object HomeRoute

@Serializable
private object IntroRoute

@Serializable
private object PickTargetRoute

/**
 * Photos are sampled either to find recipes for the colour, or, with [returnColour], to hand the
 * colour back to the screen that asked for it.
 */
@Serializable
private data class CameraRoute(val returnColour: Boolean = false)

/** [photoUri] is a gallery photo; without one, the photo just taken with the camera is used. */
@Serializable
private data class SampleRoute(val photoUri: String? = null, val returnColour: Boolean = false)

@Serializable
private data class ResultsRoute(val targetArgb: Int)

/** [savedRecipeId] 0 is a new recipe; otherwise saving updates that saved recipe. */
@Serializable
private data class RecipeRoute(
    val targetArgb: Int,
    val paletteId: Long,
    val paintIds: List<Long>,
    val parts: List<Float>,
    val savedRecipeId: Long = 0,
) {
    fun ingredients() = paintIds.zip(parts) { id, parts -> Ingredient(id, parts.toDouble()) }
}

@Serializable
private data class SavedRecipeRoute(val id: Long)

@Serializable
private data class PaletteRoute(val paletteId: Long)

/** [paintId] 0 adds a new paint; stored paints have positive ids. */
@Serializable
private data class PaintEditorRoute(val paletteId: Long, val paintId: Long = 0)

private const val SAMPLED_COLOUR = "sampledColour"

@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()

    val start: Any = if (container.onboarding.introSeen) HomeRoute else IntroRoute

    NavHost(navController, startDestination = start) {
        composable<IntroRoute> {
            IntroScreen(
                onDone = {
                    container.onboarding.markIntroSeen()
                    if (!navController.popBackStack()) {
                        navController.navigate(HomeRoute) { popUpTo<IntroRoute> { inclusive = true } }
                    }
                },
            )
        }
        composable<HomeRoute> {
            HomeScreen(
                viewModel = viewModel { HomeViewModel(container.palettes, container.savedRecipes) },
                onMatchColour = { navController.navigate(PickTargetRoute) },
                onOpenPalette = { navController.navigate(PaletteRoute(it)) },
                onOpenRecipe = { navController.navigate(SavedRecipeRoute(it)) },
                onHowItWorks = { navController.navigate(IntroRoute) },
            )
        }
        composable<SavedRecipeRoute> { entry ->
            val route = entry.toRoute<SavedRecipeRoute>()
            SavedRecipeScreen(
                viewModel = viewModel { SavedRecipeViewModel(route.id, container.savedRecipes, container.palettes) },
                onBack = navController::popBackStack,
                onOpenInEditor = { recipe ->
                    navController.navigate(
                        RecipeRoute(
                            targetArgb = recipe.target.toArgb(),
                            paletteId = recipe.paletteId,
                            paintIds = recipe.ingredients.map { it.paintId },
                            parts = recipe.ingredients.map { it.parts.toFloat() },
                            savedRecipeId = recipe.id,
                        ),
                    )
                },
            )
        }
        composable<PickTargetRoute> {
            TargetPickerScreen(
                onBack = navController::popBackStack,
                onPicked = { navController.navigate(ResultsRoute(it.toArgb())) },
                onTakePhoto = { navController.navigate(CameraRoute()) },
                onPhotoChosen = { navController.navigate(SampleRoute(it.toString())) },
            )
        }
        composable<CameraRoute> { entry ->
            val route = entry.toRoute<CameraRoute>()
            CameraScreen(
                onBack = navController::popBackStack,
                onCaptured = { photo ->
                    container.photos.current = photo
                    navController.navigate(SampleRoute(returnColour = route.returnColour)) {
                        popUpTo<CameraRoute> { inclusive = true }
                    }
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
                onPicked = { colour ->
                    if (route.returnColour) {
                        navController.returnColour(colour)
                    } else {
                        navController.navigate(ResultsRoute(colour.toArgb()))
                    }
                },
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
                        mixingSettings = container.mixingSettings,
                        savedRecipes = container.savedRecipes,
                        savedRecipeId = route.savedRecipeId.takeIf { it != 0L },
                    )
                },
                onBack = navController::popBackStack,
            )
        }
        composable<PaletteRoute> { entry ->
            val route = entry.toRoute<PaletteRoute>()
            PaletteScreen(
                viewModel = viewModel { PaletteViewModel(route.paletteId, container.palettes) },
                onBack = navController::popBackStack,
                onOpenPaint = { paintId -> navController.navigate(PaintEditorRoute(route.paletteId, paintId ?: 0)) },
                onOpenPalette = { id ->
                    navController.navigate(PaletteRoute(id)) { popUpTo<PaletteRoute> { inclusive = true } }
                },
            )
        }
        composable<PaintEditorRoute> { entry ->
            val route = entry.toRoute<PaintEditorRoute>()
            val viewModel = viewModel {
                PaintEditorViewModel(route.paletteId, route.paintId.takeIf { it != 0L }, container.palettes)
            }
            val sampled by entry.savedStateHandle.getStateFlow<Int?>(SAMPLED_COLOUR, null).collectAsStateWithLifecycle()
            LaunchedEffect(sampled) {
                sampled?.let {
                    viewModel.applyPhotoColour(Srgb.fromArgb(it))
                    entry.savedStateHandle[SAMPLED_COLOUR] = null
                }
            }
            PaintEditorScreen(
                viewModel = viewModel,
                onBack = navController::popBackStack,
                onTakePhoto = { navController.navigate(CameraRoute(returnColour = true)) },
                onPhotoChosen = { navController.navigate(SampleRoute(it.toString(), returnColour = true)) },
            )
        }
    }
}

private fun NavController.returnColour(colour: Srgb) {
    previousBackStackEntry?.savedStateHandle?.set(SAMPLED_COLOUR, colour.toArgb())
    popBackStack()
}
