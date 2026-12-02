package com.family.sudoku.game

/**
 * A single short exercise. Most questions ask for one cell; the "find the unique place"
 * exercise shows several candidate cells so the child must identify which one is forced.
 */
data class DrillQuestion(
    val kind: DrillKind,
    /** Board the child sees. */
    val board: IntArray,
    val solution: IntArray,
    val spec: BoardSpec,
    /** Cell(s) that are the correct answer. */
    val targets: List<Int>,
    /** Cells the child may tap; includes distractors for a position question. */
    val choices: List<Int> = targets,
    /** Digit to place for a unique-position question. */
    val focusDigit: Int? = null,
    /** Row / column / box that makes the placement unique. */
    val focusUnit: String? = null,
    val explanation: String,
) {
    fun answerOf(index: Int): Int = solution[index]
}

enum class DrillKind(val title: String, val emoji: String, val prompt: String) {
    MISSING("找出缺的数字", "🧩", "这一行（或列、宫）只差一个数字了"),
    ONLY_ONE("找出唯一位置", "🎯", "找出唯一能放目标数字的格子，再填进去"),
    FIND_ERROR("找出填错的地方", "🔍", "盘面上有一个数字放错了，点出错误格"),
}

/**
 * Builds short questions from solved boards. The answer is determined by Sudoku rules; the
 * player is never shown the target cell before they reason it out (except the direct missing
 * digit exercise, where the visible empty cell is precisely the question).
 */
object DrillGenerator {
    const val QUESTIONS_PER_SET = 5

    fun generateSet(
        spec: BoardSpec,
        kind: DrillKind,
        count: Int = QUESTIONS_PER_SET,
        random: kotlin.random.Random = kotlin.random.Random.Default,
    ): List<DrillQuestion> {
        val questions = ArrayList<DrillQuestion>(count)
        var attempts = 0
        while (questions.size < count && attempts < count * 16) {
            attempts++
            val solved = SudokuGenerator.generate(spec, clueTarget = spec.cellCount / 2, random = random)
            val q = when (kind) {
                DrillKind.MISSING -> missingDigit(spec, solved.solution, random)
                DrillKind.ONLY_ONE -> onlyOnePlace(spec, solved.solution, random)
                DrillKind.FIND_ERROR -> findError(spec, solved.solution, random)
            }
            if (q != null) questions += q
        }
        return questions
    }

    /** One hole in a row/column/box, so scanning that unit gives its missing digit. */
    internal fun missingDigit(spec: BoardSpec, solution: IntArray, random: kotlin.random.Random): DrillQuestion? {
        for (unit in buildUnits(spec).shuffled(random)) {
            val index = unit.cells.random(random)
            val digit = solution[index]
            val present = unit.cells.filter { it != index }.map { solution[it] }.toSet()
            if (present != (1..spec.size).filter { it != digit }.toSet()) continue
            val board = solution.copyOf().also { it[index] = 0 }
            return DrillQuestion(
                kind = DrillKind.MISSING, board = board, solution = solution.copyOf(), spec = spec,
                targets = listOf(index), choices = listOf(index), focusDigit = digit,
                focusUnit = unit.label,
                explanation = "这一${unit.label}里 1 到 ${spec.size} 就差 $digit 了。",
            )
        }
        return null
    }

    /**
     * Three cells are blank. Within the displayed unit only one of those cells can take the
     * target digit; the other two are decoys whose peers already contain it.
     */
    internal fun onlyOnePlace(spec: BoardSpec, solution: IntArray, random: kotlin.random.Random): DrillQuestion? {
        val candidates = (0 until spec.cellCount).shuffled(random)
        for (target in candidates) {
            val digit = solution[target]
            val targetUnit = buildUnits(spec).filter { target in it.cells }.shuffled(random)
            for (unit in targetUnit) {
                // Distractors are outside the teaching unit and cannot legally take this digit.
                val targetBoard = solution.copyOf().also { it[target] = 0 }
                val distractors = candidates.filter { cell ->
                    if (cell == target || cell in unit.cells) return@filter false
                    val withDistractorBlank = targetBoard.copyOf().also { it[cell] = 0 }
                    digit !in cellCandidates(withDistractorBlank, spec, cell)
                }.take(2)
                if (distractors.size < 2) continue

                val choices = listOf(target) + distractors
                val board = solution.copyOf()
                choices.forEach { board[it] = 0 }
                val legalInUnit = unit.cells.filter { cell ->
                    board[cell] == 0 && digit in cellCandidates(board, spec, cell)
                }
                if (legalInUnit != listOf(target)) continue

                return DrillQuestion(
                    kind = DrillKind.ONLY_ONE,
                    board = board,
                    solution = solution.copyOf(),
                    spec = spec,
                    targets = listOf(target),
                    choices = choices,
                    focusDigit = digit,
                    focusUnit = unit.label,
                    explanation = "在这一${unit.label}里，$digit 只有一个位置能放。",
                )
            }
        }
        return null
    }

    /** One wrong digit is shown on a complete board; its value is guaranteed to clash with a peer. */
    internal fun findError(spec: BoardSpec, solution: IntArray, random: kotlin.random.Random): DrillQuestion? {
        val index = solution.indices.random(random)
        val correct = solution[index]
        val peerDigits = spec.peersOf(index).map { solution[it] }.distinct().filter { it != correct }
        val wrong = peerDigits.randomOrNull(random) ?: return null
        val board = solution.copyOf().also { it[index] = wrong }
        return DrillQuestion(
            kind = DrillKind.FIND_ERROR,
            board = board,
            solution = solution.copyOf(),
            spec = spec,
            targets = listOf(index),
            // Let the child inspect every cell. Selecting the incorrect one is the answer.
            choices = solution.indices.toList(),
            explanation = "找到了！这个位置应该是 $correct。",
        )
    }

    internal data class Unit(val label: String, val cells: List<Int>)

    internal fun buildUnits(spec: BoardSpec): List<Unit> = buildList {
        for (row in 0 until spec.size) add(Unit("行", (0 until spec.size).map { spec.indexOf(row, it) }))
        for (col in 0 until spec.size) add(Unit("列", (0 until spec.size).map { spec.indexOf(it, col) }))
        for (box in 0 until spec.boxCount) add(Unit("宫", (0 until spec.cellCount).filter { spec.boxOf(it) == box }))
    }

    private fun cellCandidates(board: IntArray, spec: BoardSpec, index: Int): Set<Int> {
        val used = BooleanArray(spec.size + 1)
        val row = spec.rowOf(index)
        val col = spec.colOf(index)
        for (offset in 0 until spec.size) {
            val rowValue = board[spec.indexOf(row, offset)]
            val colValue = board[spec.indexOf(offset, col)]
            if (rowValue != 0) used[rowValue] = true
            if (colValue != 0) used[colValue] = true
        }
        for (peer in spec.peersOf(index).filter { spec.boxOf(it) == spec.boxOf(index) }) {
            val value = board[peer]
            if (value != 0) used[value] = true
        }
        return (1..spec.size).filterNot { used[it] }.toSet()
    }
}
