import Foundation

// MARK: - Game configuration

enum BoardSize: Int, CaseIterable, Codable, Identifiable {
    case four = 4
    case six = 6
    case nine = 9

    var id: Int { rawValue }
    var title: String { "\(rawValue)×\(rawValue)" }
    var subtitle: String {
        switch self {
        case .four: "2×2 宫 · 入门"
        case .six: "2×3 宫 · 进阶"
        case .nine: "3×3 宫 · 标准"
        }
    }
    var emoji: String {
        switch self {
        case .four: "🐣"
        case .six: "🐥"
        case .nine: "🦉"
        }
    }
    var boxRows: Int {
        switch self {
        case .four, .six: 2
        case .nine: 3
        }
    }
    var boxColumns: Int {
        switch self {
        case .four: 2
        case .six: 3
        case .nine: 3
        }
    }
    var count: Int { rawValue * rawValue }
    var hintAllowance: Int { self == .four ? 2 : 3 }
    func box(of index: Int) -> Int {
        let row = index / rawValue
        let column = index % rawValue
        return (row / boxRows) * (rawValue / boxColumns) + column / boxColumns
    }
    func peers(of index: Int) -> [Int] {
        let row = index / rawValue
        let column = index % rawValue
        return (0..<count).filter { other in
            guard other != index else { return false }
            let otherRow = other / rawValue
            let otherColumn = other % rawValue
            return otherRow == row || otherColumn == column || box(of: other) == box(of: index)
        }
    }
}

enum Difficulty: String, CaseIterable, Codable, Identifiable {
    case easy, medium, hard, expert
    var id: String { rawValue }
    var title: String {
        switch self {
        case .easy: "轻松"
        case .medium: "进阶"
        case .hard: "挑战"
        case .expert: "大师"
        }
    }
    var subtitle: String {
        switch self {
        case .easy: "慢慢来，先热身"
        case .medium: "动动小脑筋"
        case .hard: "需要多想一步"
        case .expert: "留给最勇敢的你"
        }
    }
    var emoji: String {
        switch self {
        case .easy: "🌱"
        case .medium: "🌿"
        case .hard: "🔥"
        case .expert: "🏆"
        }
    }
    func clueTarget(for size: BoardSize) -> Int {
        switch (size, self) {
        case (.four, .easy): 9
        case (.four, .medium): 8
        case (.four, .hard): 7
        case (.four, .expert): 6
        case (.six, .easy): 20
        case (.six, .medium): 17
        case (.six, .hard): 14
        case (.six, .expert): 12
        case (.nine, .easy): 46
        case (.nine, .medium): 38
        case (.nine, .hard): 31
        case (.nine, .expert): 26
        }
    }
}

struct GameKey: Hashable, Codable, Identifiable {
    var size: BoardSize
    var difficulty: Difficulty
    var id: String { "\(size.rawValue)_\(difficulty.rawValue)" }
}

struct GeneratedPuzzle {
    var puzzle: [Int]
    var solution: [Int]
    var clueCount: Int { puzzle.filter { $0 != 0 }.count }
}

// MARK: - Solver and generator

enum SudokuEngine {
    static func isSolved(_ board: [Int], size: BoardSize) -> Bool {
        countSolutions(board, size: size, limit: 1) == 1 && !board.contains(0)
    }

    static func countSolutions(_ board: [Int], size: BoardSize, limit: Int = 2) -> Int {
        guard board.count == size.count, limit > 0 else { return 0 }
        var work = board
        var rows = Array(repeating: 0, count: size.rawValue)
        var columns = Array(repeating: 0, count: size.rawValue)
        var boxes = Array(repeating: 0, count: size.rawValue)

        for index in work.indices {
            let value = work[index]
            guard (0...size.rawValue).contains(value) else { return 0 }
            guard value != 0 else { continue }
            let row = index / size.rawValue
            let column = index % size.rawValue
            let box = size.box(of: index)
            let bit = 1 << (value - 1)
            guard rows[row] & bit == 0, columns[column] & bit == 0, boxes[box] & bit == 0 else {
                return 0
            }
            rows[row] |= bit
            columns[column] |= bit
            boxes[box] |= bit
        }
        return search(&work, size: size, rows: &rows, columns: &columns, boxes: &boxes, limit: limit)
    }

    private static func search(
        _ board: inout [Int], size: BoardSize,
        rows: inout [Int], columns: inout [Int], boxes: inout [Int], limit: Int
    ) -> Int {
        var bestIndex = -1
        var bestMask = 0
        var bestCount = size.rawValue + 1
        for index in board.indices where board[index] == 0 {
            let row = index / size.rawValue
            let column = index % size.rawValue
            let mask = ((1 << size.rawValue) - 1) & ~(rows[row] | columns[column] | boxes[size.box(of: index)])
            let count = mask.nonzeroBitCount
            if count == 0 { return 0 }
            if count < bestCount {
                bestIndex = index
                bestMask = mask
                bestCount = count
                if count == 1 { break }
            }
        }
        if bestIndex == -1 { return 1 }

        let row = bestIndex / size.rawValue
        let column = bestIndex % size.rawValue
        let box = size.box(of: bestIndex)
        var found = 0
        var mask = bestMask
        while mask != 0 {
            let bit = mask & -mask
            let value = bit.trailingZeroBitCount + 1
            board[bestIndex] = value
            rows[row] |= bit
            columns[column] |= bit
            boxes[box] |= bit
            found += search(&board, size: size, rows: &rows, columns: &columns, boxes: &boxes, limit: limit - found)
            if found >= limit { return found }
            rows[row] ^= bit
            columns[column] ^= bit
            boxes[box] ^= bit
            board[bestIndex] = 0
            mask ^= bit
        }
        return found
    }

    static func generate(size: BoardSize, difficulty: Difficulty) -> GeneratedPuzzle {
        var rng = SystemRandomNumberGenerator()
        return generate(size: size, difficulty: difficulty, using: &rng)
    }

    /// Deterministic overload used by the fixed level map so the same level always gives
    /// the same board. Free play keeps using the system RNG overload above.
    static func generate<R: RandomNumberGenerator>(size: BoardSize, difficulty: Difficulty, using rng: inout R) -> GeneratedPuzzle {
        let target = difficulty.clueTarget(for: size)
        var best: GeneratedPuzzle?
        var bestDistance = Int.max
        for _ in 0..<8 {
            var solution = Array(repeating: 0, count: size.count)
            _ = fill(&solution, size: size, rng: &rng)
            var puzzle = solution
            var clueCount = size.count
            let starts = Array(0...(size.count / 2)).shuffled(using: &rng)
            for start in starts {
                let mirror = size.count - 1 - start
                if start == mirror {
                    if clueCount - 1 >= target {
                        clueCount = removeIfUnique(&puzzle, size: size, indices: [start], clues: clueCount)
                    }
                } else if clueCount - 2 >= target {
                    clueCount = removeIfUnique(&puzzle, size: size, indices: [start, mirror], clues: clueCount)
                }
            }
            if clueCount > target {
                for index in puzzle.indices.filter({ puzzle[$0] != 0 }).shuffled(using: &rng) {
                    guard clueCount > target else { break }
                    clueCount = removeIfUnique(&puzzle, size: size, indices: [index], clues: clueCount)
                }
            }
            let result = GeneratedPuzzle(puzzle: puzzle, solution: solution)
            let distance = abs(result.clueCount - target)
            if distance < bestDistance {
                best = result
                bestDistance = distance
            }
            if distance == 0 { return result }
        }
        return best ?? GeneratedPuzzle(puzzle: [], solution: [])
    }

    private static func fill<R: RandomNumberGenerator>(_ board: inout [Int], size: BoardSize, rng: inout R) -> Bool {
        var best = -1
        var candidates: [Int] = []
        for index in board.indices where board[index] == 0 {
            let row = index / size.rawValue
            let column = index % size.rawValue
            let used = rowMask(board, row: row, size: size)
                | columnMask(board, column: column, size: size)
                | boxMask(board, box: size.box(of: index), size: size)
            let choices = (1...size.rawValue).filter { used & (1 << ($0 - 1)) == 0 }
            if choices.isEmpty { return false }
            if best == -1 || choices.count < candidates.count {
                best = index
                candidates = choices
                if choices.count == 1 { break }
            }
        }
        if best == -1 { return true }
        for value in candidates.shuffled(using: &rng) {
            board[best] = value
            if fill(&board, size: size, rng: &rng) { return true }
        }
        board[best] = 0
        return false
    }

    private static func rowMask(_ board: [Int], row: Int, size: BoardSize) -> Int {
        (0..<size.rawValue).reduce(0) { mask, column in
            let value = board[row * size.rawValue + column]
            return mask | (value == 0 ? 0 : 1 << (value - 1))
        }
    }
    private static func columnMask(_ board: [Int], column: Int, size: BoardSize) -> Int {
        (0..<size.rawValue).reduce(0) { mask, row in
            let value = board[row * size.rawValue + column]
            return mask | (value == 0 ? 0 : 1 << (value - 1))
        }
    }
    private static func boxMask(_ board: [Int], box: Int, size: BoardSize) -> Int {
        board.indices.reduce(0) { mask, index in
            guard size.box(of: index) == box else { return mask }
            let value = board[index]
            return mask | (value == 0 ? 0 : 1 << (value - 1))
        }
    }
    private static func removeIfUnique(_ puzzle: inout [Int], size: BoardSize, indices: [Int], clues: Int) -> Int {
        let old = indices.map { puzzle[$0] }
        indices.forEach { puzzle[$0] = 0 }
        guard countSolutions(puzzle, size: size, limit: 2) == 1 else {
            for (index, value) in zip(indices, old) { puzzle[index] = value }
            return clues
        }
        return clues - indices.count
    }
}

// MARK: - Explanations and persistence models

enum ConflictReason { case row, column, box, none }
struct ConflictInfo {
    var reason: ConflictReason
    var cells: [Int]
    var message: String
}

enum ConflictExplainer {
    static func explain(board: [Int], size: BoardSize, index: Int, digit: Int) -> ConflictInfo {
        let row = index / size.rawValue
        let column = index % size.rawValue
        let rowCells = (0..<size.rawValue).map { row * size.rawValue + $0 }
            .filter { $0 != index && board[$0] == digit }
        if !rowCells.isEmpty { return ConflictInfo(reason: .row, cells: rowCells, message: "这一行已经有 \(digit) 了哦") }
        let columnCells = (0..<size.rawValue).map { $0 * size.rawValue + column }
            .filter { $0 != index && board[$0] == digit }
        if !columnCells.isEmpty { return ConflictInfo(reason: .column, cells: columnCells, message: "这一列已经有 \(digit) 了哦") }
        let boxCells = size.peers(of: index).filter { size.box(of: $0) == size.box(of: index) && board[$0] == digit }
        if !boxCells.isEmpty { return ConflictInfo(reason: .box, cells: boxCells, message: "这一宫已经有 \(digit) 了哦") }
        return ConflictInfo(reason: .none, cells: [], message: "这一格还不能填 \(digit)，再看看别的线索～")
    }
}

/// A rejected digit that is shown briefly but never stored in the board.
struct WrongAttempt: Equatable {
    var cell: Int
    var digit: Int
}

struct ScoreEntry: Codable, Identifiable {
    var seconds: Int
    var stars: Int
    var mistakes: Int
    var hints: Int
    var playedAt: Date
    var id: UUID = UUID()
}

struct SavedGame: Codable {
    var size: BoardSize
    var difficulty: Difficulty
    var puzzle: [Int]
    var solution: [Int]
    var board: [Int]
    var notes: [Int]
    var seconds: Int
    var mistakes: Int
    var hints: Int
    var levelNumber: Int?

    init(
        size: BoardSize, difficulty: Difficulty, puzzle: [Int], solution: [Int],
        board: [Int], notes: [Int], seconds: Int, mistakes: Int, hints: Int, levelNumber: Int? = nil
    ) {
        self.size = size
        self.difficulty = difficulty
        self.puzzle = puzzle
        self.solution = solution
        self.board = board
        self.notes = notes
        self.seconds = seconds
        self.mistakes = mistakes
        self.hints = hints
        self.levelNumber = levelNumber
    }

    private enum CodingKeys: String, CodingKey {
        case size, difficulty, puzzle, solution, board, notes, seconds, mistakes, hints, levelNumber
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        size = try c.decode(BoardSize.self, forKey: .size)
        difficulty = try c.decode(Difficulty.self, forKey: .difficulty)
        puzzle = try c.decode([Int].self, forKey: .puzzle)
        solution = try c.decode([Int].self, forKey: .solution)
        board = try c.decode([Int].self, forKey: .board)
        notes = try c.decode([Int].self, forKey: .notes)
        seconds = try c.decode(Int.self, forKey: .seconds)
        mistakes = try c.decode(Int.self, forKey: .mistakes)
        hints = try c.decode(Int.self, forKey: .hints)
        levelNumber = try c.decodeIfPresent(Int.self, forKey: .levelNumber)
    }
}

struct UndoState {
    var board: [Int]
    var notes: [Int]
    var selected: Int?
}

// MARK: - Layered hints

/// A hint in three steps, so a stuck child gets guidance before the answer.
enum HintStage {
    /// Which technique to think about, without pointing at a cell.
    case guide
    /// Which cell to look at, without giving the digit.
    case focus
    /// The digit itself.
    case reveal
}

enum HintUnit {
    case cell, row, column, box

    var word: String {
        switch self {
        case .cell: "格"
        case .row: "行"
        case .column: "列"
        case .box: "宫"
        }
    }
}

struct HintStep {
    var stage: HintStage
    var cell: Int?
    var digit: Int?
    var unit: HintUnit
    var message: String
}

/// Finds the easiest technique that still applies: a naked single first, then a hidden
/// single. Mirrors the Android implementation so both platforms teach the same way.
enum HintPlanner {
    static func candidates(board: [Int], size: BoardSize, index: Int) -> [Int] {
        guard board.indices.contains(index) else { return [] }
        var used = Set<Int>()
        let row = index / size.rawValue
        let column = index % size.rawValue
        for offset in 0..<size.rawValue {
            used.insert(board[row * size.rawValue + offset])
            used.insert(board[offset * size.rawValue + column])
        }
        let boxRowStart = (row / size.boxRows) * size.boxRows
        let boxColStart = (column / size.boxColumns) * size.boxColumns
        for r in boxRowStart..<(boxRowStart + size.boxRows) {
            for c in boxColStart..<(boxColStart + size.boxColumns) {
                used.insert(board[r * size.rawValue + c])
            }
        }
        return (1...size.rawValue).filter { !used.contains($0) }
    }

    static func next(
        board: [Int],
        solution: [Int],
        size: BoardSize,
        preferredCell: Int? = nil,
        stage: HintStage = .guide
    ) -> HintStep? {
        guard board.count == size.count, solution.count == size.count else { return nil }
        guard let target = pickTarget(board: board, size: size, preferred: preferredCell) else {
            return nil
        }
        let digit = solution[target.cell]
        guard (1...size.rawValue).contains(digit) else { return nil }

        switch stage {
        case .guide:
            return HintStep(stage: .guide, cell: nil, digit: nil, unit: target.unit,
                            message: guideText(target.unit))
        case .focus:
            return HintStep(stage: .focus, cell: target.cell, digit: nil, unit: target.unit,
                            message: "看这一\(target.unit.word)，有哪个数字只能填在这里？")
        case .reveal:
            return HintStep(stage: .reveal, cell: target.cell, digit: digit, unit: target.unit,
                            message: "这一\(target.unit.word)只能填 \(digit) 了")
        }
    }

    private static func guideText(_ unit: HintUnit) -> String {
        switch unit {
        case .cell: "试试看：有没有哪一格，只剩一个数字能填？"
        case .row: "试试看：这一行里，哪个数字只剩一个位置了？"
        case .column: "试试看：这一列里，哪个数字只剩一个位置了？"
        case .box: "试试看：这一宫里，哪个数字只剩一个位置了？"
        }
    }

    private static func pickTarget(board: [Int], size: BoardSize, preferred: Int?) -> (cell: Int, unit: HintUnit)? {
        if let preferred, board.indices.contains(preferred), board[preferred] == 0,
           let explained = explainable(board: board, size: size, index: preferred) {
            return explained
        }
        let empty = board.indices.filter { board[$0] == 0 }
        for index in empty where candidates(board: board, size: size, index: index).count == 1 {
            return (index, .cell)
        }
        for index in empty {
            if let hidden = hiddenSingle(board: board, size: size, index: index) { return hidden }
        }
        return nil
    }

    private static func explainable(board: [Int], size: BoardSize, index: Int) -> (cell: Int, unit: HintUnit)? {
        guard board.indices.contains(index), board[index] == 0 else { return nil }
        if candidates(board: board, size: size, index: index).count == 1 { return (index, .cell) }
        return hiddenSingle(board: board, size: size, index: index)
    }

    private static func hiddenSingle(board: [Int], size: BoardSize, index: Int) -> (cell: Int, unit: HintUnit)? {
        let row = index / size.rawValue
        let column = index % size.rawValue
        let box = size.box(of: index)
        let mine = candidates(board: board, size: size, index: index)

        for digit in mine {
            let rowPlaces = (0..<size.rawValue).filter { offset in
                let cell = row * size.rawValue + offset
                return board[cell] == 0 && candidates(board: board, size: size, index: cell).contains(digit)
            }
            if rowPlaces.count == 1 { return (index, .row) }

            let colPlaces = (0..<size.rawValue).filter { offset in
                let cell = offset * size.rawValue + column
                return board[cell] == 0 && candidates(board: board, size: size, index: cell).contains(digit)
            }
            if colPlaces.count == 1 { return (index, .column) }

            let boxPlaces = size.peers(of: index).filter { cell in
                size.box(of: cell) == box && board[cell] == 0
                    && candidates(board: board, size: size, index: cell).contains(digit)
            }
            if boxPlaces.count == 1 { return (index, .box) }
        }
        return nil
    }
}

// MARK: - Practice drills

/// A short exercise: the board is almost complete so the child only places one digit.
struct DrillQuestion: Equatable {
    var kind: DrillKind
    var board: [Int]
    var solution: [Int]
    var targets: [Int]
    /// Candidate cells shown to the player. Unique-position questions include decoys; find-error
    /// questions let the player inspect the whole board.
    var choices: [Int] = []
    var focusDigit: Int? = nil
    var focusUnit: String? = nil
    var explanation: String

    var selectableCells: [Int] { choices.isEmpty ? targets : choices }
}

enum DrillKind: String, CaseIterable, Identifiable {
    case missing
    case onlyOne
    case findError

    var id: String { rawValue }

    var title: String {
        switch self {
        case .missing: "找出缺的数字"
        case .onlyOne: "找出唯一位置"
        case .findError: "找出填错的地方"
        }
    }
    var emoji: String {
        switch self {
        case .missing: "🧩"
        case .onlyOne: "🎯"
        case .findError: "🔍"
        }
    }
    var prompt: String {
        switch self {
        case .missing: "这一行（或列、宫）只差一个数字了"
        case .onlyOne: "找出目标数字唯一能放的格子，再填进去"
        case .findError: "盘面上有一个数字放错了"
        }
    }
}

/// Builds practice questions from a solved 4x4 (or 6x6) grid.
enum DrillGenerator {
    static let questionsPerSet = 5

    static func generateSet(size: BoardSize, kind: DrillKind, count: Int = questionsPerSet) -> [DrillQuestion] {
        var questions: [DrillQuestion] = []
        var guardCount = 0
        while questions.count < count && guardCount < count * 12 {
            guardCount += 1
            let solved = SudokuEngine.generate(size: size, difficulty: .medium)
            if let question = make(kind: kind, size: size, solution: solved.solution) {
                questions.append(question)
            }
        }
        return questions
    }

    private static func make(kind: DrillKind, size: BoardSize, solution: [Int]) -> DrillQuestion? {
        switch kind {
        case .missing:
            return missingDigit(size: size, solution: solution)
        case .onlyOne:
            return onlyOnePlace(size: size, solution: solution)
        case .findError:
            return findError(size: size, solution: solution)
        }
    }

    /// Leaves one cell empty in a unit that still shows every other digit.
    static func missingDigit(size: BoardSize, solution: [Int]) -> DrillQuestion? {
        for unit in units(size: size).shuffled() {
            guard let index = unit.cells.randomElement() else { continue }
            let missing = solution[index]
            let others = unit.cells.filter { $0 != index }
            let present = Set(others.map { solution[$0] })
            let expected = Set((1...size.rawValue).filter { $0 != missing })
            guard present == expected else { continue }
            var board = solution
            board[index] = 0
            return DrillQuestion(
                kind: .missing, board: board, solution: solution, targets: [index],
                explanation: "这一\(unit.label)里 1 到 \(size.rawValue) 就差 \(missing) 了。"
            )
        }
        return nil
    }

    static func onlyOnePlace(size: BoardSize, solution: [Int]) -> DrillQuestion? {
        let ordered = Array(solution.indices).shuffled()
        let allUnits = units(size: size)
        for target in ordered {
            let digit = solution[target]
            let targetUnits = allUnits.filter { $0.cells.contains(target) }.shuffled()
            for unit in targetUnits {
                var targetBoard = solution
                targetBoard[target] = 0
                let distractors = ordered.filter { cell in
                    guard cell != target, !unit.cells.contains(cell) else { return false }
                    var probe = targetBoard
                    probe[cell] = 0
                    return !cellCandidates(probe, size: size, index: cell).contains(digit)
                }.prefix(2)
                guard distractors.count == 2 else { continue }

                let choices = [target] + Array(distractors)
                var board = solution
                choices.forEach { board[$0] = 0 }
                let possible = unit.cells.filter { cell in
                    board[cell] == 0 && cellCandidates(board, size: size, index: cell).contains(digit)
                }
                guard possible == [target] else { continue }
                return DrillQuestion(
                    kind: .onlyOne, board: board, solution: solution, targets: [target],
                    choices: choices, focusDigit: digit, focusUnit: unit.label,
                    explanation: "在这一\(unit.label)里，\(digit) 只有一个位置能放。"
                )
            }
        }
        return nil
    }

    static func findError(size: BoardSize, solution: [Int]) -> DrillQuestion? {
        let index = Int.random(in: solution.indices)
        let correct = solution[index]
        let peerDigits = Set(size.peers(of: index).map { solution[$0] }).subtracting([correct])
        guard let wrong = peerDigits.randomElement() else { return nil }
        var board = solution
        board[index] = wrong
        return DrillQuestion(
            kind: .findError, board: board, solution: solution, targets: [index],
            choices: Array(solution.indices),
            explanation: "找到了！这个位置应该是 \(correct)。"
        )
    }

    private static func cellCandidates(_ board: [Int], size: BoardSize, index: Int) -> Set<Int> {
        let row = index / size.rawValue
        let column = index % size.rawValue
        var used = Set<Int>()
        for offset in 0..<size.rawValue {
            let rowValue = board[row * size.rawValue + offset]
            let columnValue = board[offset * size.rawValue + column]
            if rowValue != 0 { used.insert(rowValue) }
            if columnValue != 0 { used.insert(columnValue) }
        }
        for peer in size.peers(of: index).filter({ size.box(of: $0) == size.box(of: index) }) {
            let value = board[peer]
            if value != 0 { used.insert(value) }
        }
        return Set(1...size.rawValue).subtracting(used)
    }

    struct Unit {
        var label: String
        var cells: [Int]
    }

    static func units(size: BoardSize) -> [Unit] {
        var result: [Unit] = []
        for row in 0..<size.rawValue {
            result.append(Unit(label: "行", cells: (0..<size.rawValue).map { row * size.rawValue + $0 }))
        }
        for column in 0..<size.rawValue {
            result.append(Unit(label: "列", cells: (0..<size.rawValue).map { $0 * size.rawValue + column }))
        }
        for box in 0..<size.rawValue {
            result.append(Unit(label: "宫", cells: (0..<size.count).filter { size.box(of: $0) == box }))
        }
        return result
    }
}

// MARK: - Picture Sudoku

struct PictureSet: Identifiable, Equatable {
    var id: String
    var title: String
    var symbols: [String]

    func symbolFor(_ digit: Int) -> String {
        guard symbols.indices.contains(digit - 1) else { return "?" }
        return symbols[digit - 1]
    }
    var size: Int { symbols.count }
}

enum PictureSets {
    static let fruit = PictureSet(id: "fruit", title: "水果", symbols: ["🍎", "🍌", "🍇", "🍓"])
    static let animals = PictureSet(id: "animals", title: "小动物", symbols: ["🐻", "🐰", "🐸", "🐤"])
    static let vehicles = PictureSet(id: "vehicles", title: "交通工具", symbols: ["🚗", "🚌", "🚲", "✈️"])
    static let all: [PictureSet] = [fruit, animals, vehicles]

    static func byId(_ id: String?) -> PictureSet {
        all.first { $0.id == id } ?? fruit
    }
}

struct PicturePuzzle {
    var pictureSet: PictureSet
    var puzzle: [Int]
    var solution: [Int]
    var clueCount: Int { puzzle.filter { $0 != 0 }.count }
}

enum PictureSudoku {
    /// Picture boards reuse the 4x4 generator, so the rules stay identical.
    static func generate(pictureSet: PictureSet, difficulty: Difficulty) -> PicturePuzzle {
        let generated = SudokuEngine.generate(size: .four, difficulty: difficulty)
        return PicturePuzzle(pictureSet: pictureSet, puzzle: generated.puzzle, solution: generated.solution)
    }
}
