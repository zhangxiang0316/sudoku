package com.family.sudoku.game

import com.family.sudoku.data.BoardSize
import com.family.sudoku.data.Difficulty

/**
 * Picture Sudoku for children who cannot read digits yet. The rules are identical to normal
 * Sudoku - no repeats in a row, column or box - but each digit is shown as an animal.
 *
 * Only 4x4 is offered: with four pictures a child can hold the whole set in mind, while nine
 * different animals on a 9x9 board would be visually overwhelming.
 */
data class PictureSet(
    val id: String,
    val title: String,
    val symbols: List<String>,
) {
    fun symbolFor(digit: Int): String = symbols.getOrElse(digit - 1) { "?" }
    val size: Int get() = symbols.size
}

object PictureSets {
    val FRUIT = PictureSet("fruit", "水果", listOf("🍎", "🍌", "🍇", "🍓"))
    val ANIMALS = PictureSet("animals", "小动物", listOf("🐻", "🐰", "🐸", "🐤"))
    val VEHICLES = PictureSet("vehicles", "交通工具", listOf("🚗", "🚌", "🚲", "✈️"))

    val all: List<PictureSet> = listOf(FRUIT, ANIMALS, VEHICLES)

    fun byId(id: String?): PictureSet = all.firstOrNull { it.id == id } ?: FRUIT
}

/**
 * A picture board is a normal 4x4 puzzle plus the symbol set used to draw it, so the existing
 * solver, generator and explanation code can be reused unchanged.
 */
data class PicturePuzzle(
    val pictureSet: PictureSet,
    val puzzle: IntArray,
    val solution: IntArray,
    val spec: BoardSpec = BoardSpec.FOUR,
) {
    val clueCount: Int get() = puzzle.count { it != 0 }
}

object PictureSudoku {

    /**
     * Generates a 4x4 picture puzzle. Clue targets come from the normal difficulty table so
     * picture mode feels neither harder nor easier than the equivalent number board.
     */
    fun generate(
        pictureSet: PictureSet,
        difficulty: Difficulty,
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): PicturePuzzle {
        require(pictureSet.size == BoardSpec.FOUR.size) {
            "picture sets must have exactly ${BoardSpec.FOUR.size} symbols"
        }
        val generated = SudokuGenerator.generate(
            spec = BoardSpec.FOUR,
            clueTarget = difficulty.clueTargetFor(BoardSize.FOUR),
            random = random,
        )
        return PicturePuzzle(
            pictureSet = pictureSet,
            puzzle = generated.puzzle,
            solution = generated.solution,
        )
    }

    /** Which symbols may still go in a cell, reusing the same rules as number Sudoku. */
    fun candidates(board: List<Int>, spec: BoardSpec, index: Int): List<Int> =
        HintPlanner.candidates(board, spec, index)
}
