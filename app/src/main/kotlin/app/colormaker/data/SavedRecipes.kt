package app.colormaker.data

import androidx.room.withTransaction
import app.colormaker.data.db.AppDatabase
import app.colormaker.data.db.RecipeEntity
import app.colormaker.data.db.RecipeItemEntity
import app.colormaker.data.db.RecipeWithItems
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.mixing.Medium
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedIngredient(val paintId: Long, val paintName: String, val paintColor: Srgb, val parts: Double)

data class SavedRecipe(
    val id: Long,
    val name: String,
    val note: String,
    val target: Srgb,
    val mix: Srgb,
    val paletteId: Long,
    val paletteName: String,
    val medium: Medium,
    val ingredients: List<SavedIngredient>,
    val deltaE: Double,
    val createdAt: Long,
)

class SavedRecipes(private val database: AppDatabase) {
    private val dao = database.recipes()

    val all: Flow<List<SavedRecipe>> = dao.observeAll().map { list -> list.map { it.toSavedRecipe() } }

    fun recipe(id: Long): Flow<SavedRecipe?> = dao.observe(id).map { it?.toSavedRecipe() }

    /** Saves a new recipe when its id is 0, otherwise replaces the stored one. Returns its id. */
    suspend fun save(recipe: SavedRecipe): Long = database.withTransaction {
        val entity = RecipeEntity(
            id = recipe.id,
            name = recipe.name.trim(),
            note = recipe.note.trim(),
            targetArgb = recipe.target.toArgb(),
            mixArgb = recipe.mix.toArgb(),
            paletteId = recipe.paletteId,
            paletteName = recipe.paletteName,
            medium = recipe.medium.name,
            deltaE = recipe.deltaE,
            createdAt = recipe.createdAt,
        )
        val id = if (recipe.id == 0L) {
            dao.insert(entity)
        } else {
            dao.update(entity)
            dao.deleteItems(recipe.id)
            recipe.id
        }
        dao.insertItems(
            recipe.ingredients.mapIndexed { position, item ->
                RecipeItemEntity(id, position, item.paintId, item.paintName, item.paintColor.toArgb(), item.parts)
            },
        )
        id
    }

    suspend fun delete(id: Long) = dao.delete(id)
}

private fun RecipeWithItems.toSavedRecipe() = SavedRecipe(
    id = recipe.id,
    name = recipe.name,
    note = recipe.note,
    target = Srgb.fromArgb(recipe.targetArgb),
    mix = Srgb.fromArgb(recipe.mixArgb),
    paletteId = recipe.paletteId,
    paletteName = recipe.paletteName,
    medium = Medium.valueOf(recipe.medium),
    ingredients = items.sortedBy { it.position }.map { SavedIngredient(it.paintId, it.paintName, Srgb.fromArgb(it.paintArgb), it.parts) },
    deltaE = recipe.deltaE,
    createdAt = recipe.createdAt,
)
