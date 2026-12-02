package app.colormaker.ui.recipe

import app.colormaker.engine.Ingredient
import app.colormaker.engine.Paint
import app.colormaker.engine.Palette
import app.colormaker.engine.Recipe
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.solver.RecipeSolver
import kotlin.math.ceil
import kotlin.math.floor

data class EditableIngredient(val paint: Paint, val parts: Double, val locked: Boolean = false)

data class RecipeDraft(val ingredients: List<EditableIngredient>, val keepTarget: Boolean)

/**
 * Editing rules for a recipe. With keep-target off, edits only change the mix. With it on, the
 * edited paint is locked and the unlocked paints are re-balanced to hit the target again.
 * Every edit can be undone.
 */
class RecipeEditor(
    val target: Srgb,
    private val palette: Palette,
    private val solver: RecipeSolver,
    initial: List<Ingredient>,
) {
    var draft = RecipeDraft(initial.map { EditableIngredient(palette.paint(it.paintId), it.parts) }, keepTarget = false)
        private set

    var result: Recipe = evaluate(draft)
        private set

    private val undoStack = ArrayDeque<RecipeDraft>()
    private val redoStack = ArrayDeque<RecipeDraft>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    val availablePaints: List<Paint>
        get() = palette.paints.filter { paint -> draft.ingredients.none { it.paint.id == paint.id } }

    val allLocked: Boolean get() = draft.ingredients.all { it.locked }

    val tips: List<MixingTip> get() = MixingTips.forRecipe(result.ingredients) { solver.mixer.mix(it).lab }

    fun setParts(paintId: Long, parts: Double) = edit { current ->
        val locked = current.keepTarget
        current.update(paintId) { it.copy(parts = parts.coerceAtLeast(MIN_PARTS), locked = it.locked || locked) }
            .rebalancedIfKeepingTarget()
    }

    fun increase(paintId: Long) {
        val parts = partsOf(paintId)
        setParts(paintId, (floor(parts / step(parts)) + 1) * step(parts))
    }

    fun decrease(paintId: Long) {
        val parts = partsOf(paintId)
        if (parts <= SMALL_STEP) return
        val step = step(parts - SMALL_STEP)
        setParts(paintId, ((ceil(parts / step) - 1) * step).coerceAtLeast(SMALL_STEP))
    }

    fun toggleLock(paintId: Long) = edit { current ->
        current.update(paintId) { it.copy(locked = !it.locked) }
    }

    fun setKeepTarget(keep: Boolean) = edit { current ->
        current.copy(keepTarget = keep).rebalancedIfKeepingTarget()
    }

    fun add(paintId: Long) = edit { current ->
        val total = current.ingredients.sumOf { it.parts }
        val added = EditableIngredient(palette.paint(paintId), parts = maxOf(1.0, total * ADDED_SHARE))
        current.copy(ingredients = current.ingredients + added).rebalancedIfKeepingTarget()
    }

    fun remove(paintId: Long) {
        if (draft.ingredients.size <= 1) return
        edit { current ->
            current.copy(ingredients = current.ingredients.filter { it.paint.id != paintId }).rebalancedIfKeepingTarget()
        }
    }

    fun swap(paintId: Long, replacementId: Long) = edit { current ->
        current.update(paintId) { it.copy(paint = palette.paint(replacementId), locked = false) }
            .rebalancedIfKeepingTarget()
    }

    fun roundToWholeParts() = edit { current ->
        val simplified = solver.simplify(target, evaluate(current))
        current.copy(
            ingredients = current.ingredients.mapIndexed { index, it -> it.copy(parts = simplified.ingredients[index].parts) },
        )
    }

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(draft)
        show(previous)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(draft)
        show(next)
    }

    private fun edit(change: (RecipeDraft) -> RecipeDraft) {
        val next = change(draft)
        if (next == draft) return
        undoStack.addLast(draft)
        redoStack.clear()
        show(next)
    }

    private fun show(next: RecipeDraft) {
        draft = next
        result = evaluate(next)
    }

    private fun partsOf(paintId: Long) = draft.ingredients.first { it.paint.id == paintId }.parts

    /** Small amounts change in half parts, larger ones in whole parts. */
    private fun step(parts: Double) = if (parts < 5) SMALL_STEP else 1.0

    private fun RecipeDraft.update(paintId: Long, change: (EditableIngredient) -> EditableIngredient) =
        copy(ingredients = ingredients.map { if (it.paint.id == paintId) change(it) else it })

    private fun RecipeDraft.rebalancedIfKeepingTarget(): RecipeDraft {
        if (!keepTarget || ingredients.all { it.locked }) return this
        val rebalanced = solver.rebalance(
            target,
            ingredients.map { Ingredient(it.paint.id, it.parts) },
            lockedPaintIds = ingredients.filter { it.locked }.map { it.paint.id }.toSet(),
        )
        return copy(ingredients = ingredients.mapIndexed { index, it -> it.copy(parts = rebalanced.ingredients[index].parts) })
    }

    private fun evaluate(draft: RecipeDraft): Recipe =
        solver.evaluate(target, draft.ingredients.map { Ingredient(it.paint.id, it.parts) })

    private companion object {
        const val MIN_PARTS = 0.1
        const val SMALL_STEP = 0.5
        const val ADDED_SHARE = 0.05
    }
}
