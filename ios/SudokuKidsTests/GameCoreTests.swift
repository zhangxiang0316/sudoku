import XCTest
@testable import SudokuKids

final class GameCoreTests: XCTestCase {
    func testIPadPortraitUsesLargeBoardInsteadOfPhoneSizedOne() {
        let layout = GameLayout.resolve(width: 1032, height: 1376, boardSize: 9)
        guard case let .roomyStacked(boardSide, columns) = layout else {
            return XCTFail("iPad portrait must not fall back to the compact phone layout")
        }
        XCTAssertGreaterThan(boardSide, 900, "board should use most of the 1032pt width")
        XCTAssertEqual(columns, 5, "9x9 keys fit in one wide row on a tablet")
    }

    func testIPadLandscapePutsControlsBesideABigBoard() {
        let layout = GameLayout.resolve(width: 1376, height: 1032, boardSize: 9)
        guard case let .sideBySide(boardSide, panelWidth) = layout else {
            return XCTFail("iPad landscape should place controls beside the board")
        }
        XCTAssertGreaterThan(boardSide, 700)
        XCTAssertTrue((320.0...380.0).contains(panelWidth), "rail must stay readable")
        XCTAssertLessThanOrEqual(boardSide + panelWidth, 1376, "content must fit the window")
    }

    func testPhoneKeepsCompactLayoutInBothOrientations() {
        let layouts = [
            GameLayout.resolve(width: 393, height: 852, boardSize: 9),
            GameLayout.resolve(width: 852, height: 393, boardSize: 9),
        ]
        for layout in layouts {
            guard case .compact = layout else {
                return XCTFail("phones must stay on the compact layout")
            }
        }
    }

    func testBoardDigitsScaleUpForIPadCells() {
        let ipadCell = BoardSizing.digitFontSize(cellSide: 84)
        let phoneCell = BoardSizing.digitFontSize(cellSide: 40)
        XCTAssertGreaterThan(ipadCell, 54, "iPad numbers should exceed the old 54pt ceiling")
        XCTAssertLessThan(ipadCell, 84, "the digit must still fit inside its cell")
        XCTAssertLessThan(phoneCell, 40, "phone digits must retain cell padding")
    }

    func testBoardGeometryAndPeers() {
        XCTAssertEqual(BoardSize.four.peers(of: 0).count, 7)
        XCTAssertEqual(BoardSize.six.box(of: 0), BoardSize.six.box(of: 2))
        XCTAssertNotEqual(BoardSize.six.box(of: 0), BoardSize.six.box(of: 3))
        XCTAssertEqual(BoardSize.nine.peers(of: 0).count, 20)
    }

    func testAllTwelveLevelsGenerateUniqueSolvableBoards() {
        for size in BoardSize.allCases {
            for difficulty in Difficulty.allCases {
                let generated = SudokuEngine.generate(size: size, difficulty: difficulty)
                XCTAssertEqual(generated.puzzle.count, size.count)
                XCTAssertEqual(generated.solution.count, size.count)
                XCTAssertTrue(SudokuEngine.isSolved(generated.solution, size: size), "\(size) \(difficulty)")
                XCTAssertEqual(SudokuEngine.countSolutions(generated.puzzle, size: size, limit: 2), 1,
                               "\(size) \(difficulty) must have one solution")
                XCTAssertEqual(generated.puzzle.filter { $0 != 0 }.count, difficulty.clueTarget(for: size),
                               "\(size) \(difficulty) clue count")
            }
        }
    }

    func testExplainsRowConflict() {
        var board = Array(repeating: 0, count: BoardSize.four.count)
        board[1] = 2
        let result = ConflictExplainer.explain(board: board, size: .four, index: 3, digit: 2)
        XCTAssertEqual(result.reason, .row)
        XCTAssertEqual(result.cells, [1])
        XCTAssertEqual(result.message, "这一行已经有 2 了哦")
    }

    func testExplainsSixBySixBoxConflict() {
        var board = Array(repeating: 0, count: BoardSize.six.count)
        board[BoardSize.six.rawValue] = 5 // row 1, col 0
        let target = 1 // row 0, col 1
        let result = ConflictExplainer.explain(board: board, size: .six, index: target, digit: 5)
        XCTAssertEqual(result.reason, .box)
    }

    #if DEBUG
    func testLayeredHintsEscalate() {
        // Walk the whole ladder on a real generated board.
        let generated = SudokuEngine.generate(size: .four, difficulty: .easy)
        var board = generated.solution
        board[0] = 0

        let guide = HintPlanner.next(board: board, solution: generated.solution, size: .four, stage: .guide)
        XCTAssertNotNil(guide)
        XCTAssertNil(guide!.cell, "a guide must not point at a cell")
        XCTAssertNil(guide!.digit, "a guide must not reveal the digit")
        XCTAssertTrue(guide!.message.contains("试试看"))

        let focus = HintPlanner.next(board: board, solution: generated.solution, size: .four, stage: .focus)
        XCTAssertEqual(0, focus!.cell)
        XCTAssertNil(focus!.digit, "focus must not reveal the digit")

        let reveal = HintPlanner.next(board: board, solution: generated.solution, size: .four, stage: .reveal)
        XCTAssertEqual(0, reveal!.cell)
        XCTAssertEqual(generated.solution[0], reveal!.digit)
    }

    func testHintsAgreeOnTheTargetCell() {
        let generated = SudokuEngine.generate(size: .six, difficulty: .medium)
        var board = generated.solution
        board[5] = 0
        board[11] = 0

        let focus = HintPlanner.next(board: board, solution: generated.solution, size: .six, stage: .focus)
        let reveal = HintPlanner.next(board: board, solution: generated.solution, size: .six, stage: .reveal)
        XCTAssertEqual(focus!.cell, reveal!.cell, "steps must point at the same cell")
    }

    func testSelectedCellIsPreferred() {
        let generated = SudokuEngine.generate(size: .four, difficulty: .easy)
        var board = generated.solution
        board[2] = 0
        board[13] = 0
        let step = HintPlanner.next(
            board: board, solution: generated.solution, size: .four,
            preferredCell: 13, stage: .focus
        )
        XCTAssertEqual(13, step!.cell, "should help with the cell the child selected")
    }

    func testAFinishedBoardHasNoHint() {
        let generated = SudokuEngine.generate(size: .four, difficulty: .easy)
        XCTAssertNil(HintPlanner.next(
            board: generated.solution, solution: generated.solution, size: .four
        ))
    }
    #endif

    @MainActor
    func testWrongDigitIsTemporaryAndNeverSaved() async throws {
        let suite = "wrong-attempt-\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defer { defaults.removePersistentDomain(forName: suite) }
        let store = GameStore(defaults: defaults)
        let solution = [1,2,3,4, 3,4,1,2, 2,1,4,3, 4,3,2,1]
        var puzzle = solution
        puzzle[0] = 0
        puzzle[1] = 0
        store.saveGame(SavedGame(size: .four, difficulty: .easy, puzzle: puzzle,
            solution: solution, board: puzzle, notes: Array(repeating: 0, count: 16),
            seconds: 0, mistakes: 0, hints: 0))
        let model = GameViewModel(store: store)
        model.continueGame()
        defer { model.goHome() }
        model.selectCell(0)
        model.inputDigit(2)
        XCTAssertEqual(model.wrongAttempt, WrongAttempt(cell: 0, digit: 2))
        XCTAssertEqual(model.board, puzzle)
        XCTAssertEqual(store.loadGame()?.board, puzzle)
        XCTAssertEqual(store.loadGame()?.mistakes, 1)
        try await Task.sleep(nanoseconds: 3_600_000_000)
        XCTAssertNil(model.wrongAttempt)
        XCTAssertEqual(model.board[0], 0)
        model.inputDigit(2)
        model.inputDigit(1)
        try await Task.sleep(nanoseconds: 3_600_000_000)
        XCTAssertNil(model.wrongAttempt)
        XCTAssertEqual(model.board[0], 1)
    }

    func testDrillsLeaveShortAnswerableBoards() {
        for kind in DrillKind.allCases {
            let questions = DrillGenerator.generateSet(size: .four, kind: kind, count: 3)
            XCTAssertFalse(questions.isEmpty, "\(kind) should generate questions")
            for question in questions {
                XCTAssertEqual(1, question.targets.count)
                XCTAssertTrue(question.selectableCells.contains(question.targets[0]))
                if kind == .missing {
                    XCTAssertEqual(1, question.board.filter { $0 == 0 }.count)
                } else if kind == .onlyOne {
                    XCTAssertEqual(3, question.board.filter { $0 == 0 }.count)
                    XCTAssertEqual(3, question.selectableCells.count)
                    XCTAssertNotNil(question.focusDigit)
                } else {
                    XCTAssertEqual(0, question.board.filter { $0 == 0 }.count)
                    XCTAssertEqual(16, question.selectableCells.count)
                    let wrong = question.board[question.targets[0]]
                    XCTAssertTrue(BoardSize.four.peers(of: question.targets[0]).contains {
                        question.board[$0] == wrong
                    })
                }
                XCTAssertFalse(question.explanation.isEmpty)
            }
        }
    }

    func testOnlyOnePlaceHasSingleLegalChoiceInItsUnit() {
        let question = DrillGenerator.generateSet(size: .four, kind: .onlyOne, count: 1)[0]
        let target = question.targets[0]
        let digit = question.focusDigit!
        let unit = DrillGenerator.units(size: .four).first {
            $0.label == question.focusUnit && $0.cells.contains(target)
        }!
        let possible = unit.cells.filter {
            question.board[$0] == 0 && HintPlanner.candidates(board: question.board, size: .four, index: $0).contains(digit)
        }
        XCTAssertEqual([target], possible)
    }

    func testMissingDigitAnswerIsForcedByOneUnit() {
        let question = DrillGenerator.generateSet(size: .four, kind: .missing, count: 1)[0]
        let target = question.targets[0]
        let answer = question.solution[target]
        let units = DrillGenerator.units(size: .four)
        let forced = units.contains { unit in
            guard unit.cells.contains(target) else { return false }
            let present = Set(unit.cells.filter { $0 != target }.map { question.board[$0] })
            return present == Set((1...4).filter { $0 != answer })
        }
        XCTAssertTrue(forced, "the missing digit must be discoverable from one unit")
    }

    func testPictureSudokuKeepsOneSolutionAndFourSymbols() {
        for set in PictureSets.all {
            XCTAssertEqual(4, set.symbols.count)
            XCTAssertEqual(4, Set(set.symbols).count, "symbols must be distinct")
            for difficulty in Difficulty.allCases {
                let puzzle = PictureSudoku.generate(pictureSet: set, difficulty: difficulty)
                XCTAssertEqual(1, SudokuEngine.countSolutions(puzzle.puzzle, size: .four, limit: 2))
                XCTAssertTrue(SudokuEngine.isSolved(puzzle.solution, size: .four))
                XCTAssertEqual(difficulty.clueTarget(for: .four), puzzle.clueCount)
            }
        }
    }

    #if DEBUG
    @MainActor
    func testDrillSessionMakesTheChildChooseAHiddenSingleCell() async {
        let session = DrillSession()
        session.start(kind: .onlyOne)
        guard let question = session.question else { return XCTFail("need a question") }
        XCTAssertEqual(3, question.selectableCells.count)
        XCTAssertNil(session.selected, "the answer cell must not be preselected")
        let target = question.targets[0]
        let distractor = question.selectableCells.first { $0 != target }!

        session.select(distractor)
        session.answer(question.focusDigit!)
        XCTAssertNil(session.solvedFirstTry)
        XCTAssertEqual(0, session.board[distractor])

        session.select(target)
        session.answer(question.focusDigit!)
        XCTAssertEqual(question.solution[target], session.board[target])
        XCTAssertEqual(false, session.solvedFirstTry, "after a miss this is guided, not independent")
    }

    @MainActor
    func testFindErrorQuestionRequiresChoosingTheBadCell() async {
        let session = DrillSession()
        session.start(kind: .findError)
        guard let question = session.question else { return XCTFail("need a question") }
        XCTAssertEqual(16, question.selectableCells.count)
        XCTAssertNil(session.selected, "do not preselect the incorrect cell")
        let target = question.targets[0]
        let distractor = question.selectableCells.first { $0 != target }!

        session.select(distractor)
        XCTAssertNil(session.solvedFirstTry)
        session.select(target)
        XCTAssertEqual(question.solution[target], session.board[target])
        XCTAssertEqual(true, session.solvedFirstTry)
    }

    @MainActor
    func testPictureSessionRejectsWrongSymbolWithoutWritingIt() async {
        let session = PictureSession()
        session.start()
        guard let empty = session.puzzle.firstIndex(of: 0) else { return XCTFail("need a hole") }
        let correct = session.solution[empty]
        let wrong = (1...4).first { $0 != correct }!
        session.select(empty)
        session.place(wrong)
        XCTAssertEqual(0, session.board[empty], "a wrong picture must not stick")
        XCTAssertEqual(1, session.mistakes)
        session.place(correct)
        XCTAssertEqual(correct, session.board[empty])
    }

    @MainActor
    func testDrillSessionCountsOnlyFirstTryAnswers() async {
        let session = DrillSession()
        session.start(kind: .missing)
        guard let question = session.question else { return XCTFail("need a question") }
        let target = question.targets[0]
        session.select(target)
        session.answer(question.solution[target])
        XCTAssertEqual(true, session.solvedFirstTry)
        XCTAssertEqual(1, session.firstTryCount)
    }
    #endif

    func testLevelMapHasSixtyContiguousLevels() {
        XCTAssertEqual(Levels.total, 60)
        XCTAssertEqual(Levels.all.map(\.number), Array(1...60))
        XCTAssertNil(Levels.definition(0))
        XCTAssertNil(Levels.definition(Levels.total + 1))
        XCTAssertEqual(Levels.all.first?.size, .four, "the map must open with the easiest board")
        XCTAssertEqual(Levels.all.last?.size, .nine)
        let sizes = Levels.all.map(\.size.rawValue)
        XCTAssertEqual(sizes, sizes.sorted(), "board size must only grow across the map")
    }

    func testASeededLevelAlwaysGeneratesTheSamePuzzle() {
        for number in [1, 17, 31, Levels.total] {
            guard let level = Levels.definition(number) else {
                return XCTFail("level \(number) is missing")
            }
            var first = level.makeGenerator()
            var second = level.makeGenerator()
            let a = SudokuEngine.generate(size: level.size, difficulty: level.difficulty, using: &first)
            let b = SudokuEngine.generate(size: level.size, difficulty: level.difficulty, using: &second)
            XCTAssertEqual(a.puzzle, b.puzzle, "level \(number) must not change between launches")
            XCTAssertEqual(a.puzzle.filter { $0 != 0 }.count,
                           level.difficulty.clueTarget(for: level.size),
                           "level \(number) must keep the difficulty clue count")
        }
    }

    func testTwoStarsDoNotUnlockTheNextLevel() {
        XCTAssertFalse(LevelProgress(levelNumber: 2, bestStars: 2).unlocksNext)
        XCTAssertTrue(LevelProgress(levelNumber: 2, bestStars: 3).unlocksNext)
        XCTAssertFalse(LevelProgress(levelNumber: 2, bestStars: 0).cleared)
        XCTAssertTrue(LevelProgress(levelNumber: 2, bestStars: 1).cleared)
    }

    @MainActor
    func testStoreDerivesLevelUnlocksFromStars() {
        let suite = "sudoku-ios-levels-\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defer { defaults.removePersistentDomain(forName: suite) }
        let store = GameStore(defaults: defaults)

        XCTAssertTrue(store.isLevelUnlocked(1), "the first level is always open")
        XCTAssertFalse(store.isLevelUnlocked(2))
        XCTAssertFalse(store.isLevelUnlocked(Levels.total + 1))

        store.recordLevelStars(1, stars: 2)
        XCTAssertEqual(store.levelBestStars(1), 2)
        XCTAssertFalse(store.isLevelUnlocked(2), "two stars must not open the next level")

        store.recordLevelStars(1, stars: 3)
        XCTAssertTrue(store.isLevelUnlocked(2))
        XCTAssertFalse(store.isLevelUnlocked(3), "unlocking one level must not cascade")

        // 重玩拿低星不能把记录冲掉。
        XCTAssertEqual(store.recordLevelStars(1, stars: 1), 3)
        XCTAssertEqual(store.levelBestStars(1), 3)
        XCTAssertEqual(store.levelProgress().count, Levels.total)
    }

    @MainActor
    func testStoreKeepsTenScoresPerSizeAndDifficulty() {
        let suite = "sudoku-ios-test-\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defer { defaults.removePersistentDomain(forName: suite) }
        let store = GameStore(defaults: defaults)
        for seconds in stride(from: 20, through: 0, by: -1) {
            _ = store.recordWin(size: .four, difficulty: .easy, seconds: seconds, stars: 3, mistakes: 0, hints: 0)
        }
        XCTAssertEqual(store.leaderboard(size: .four, difficulty: .easy).count, 10)
        XCTAssertEqual(store.leaderboard(size: .four, difficulty: .easy).first?.seconds, 0)
        XCTAssertTrue(store.leaderboard(size: .six, difficulty: .easy).isEmpty)
    }
}
