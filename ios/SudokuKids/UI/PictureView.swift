import SwiftUI

/// Picture Sudoku: 4x4 rules with animals or fruit instead of digits.
struct PictureView: View {
    @Environment(\.theme) private var theme
    @ObservedObject var model: GameViewModel
    @StateObject private var session = PictureSession()

    var body: some View {
        VStack(spacing: 10) {
            header
            Text("每一行、每一列、每一宫都不能重复")
                .font(.system(size: 12))
                .foregroundStyle(theme.onSurfaceVariant)
            setPicker
            board
            feedback
            if session.isComplete {
                completeBar
            } else {
                symbolPicker
                Button { session.erase() } label: {
                    Text("擦掉这一格").font(.system(size: 13)).foregroundStyle(theme.primary)
                }
                .buttonStyle(.plain)
            }
            Spacer(minLength: 6)
        }
        .padding(.horizontal, 18)
        .padding(.top, 6)
        .frame(maxWidth: 620, maxHeight: .infinity)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(theme.background.ignoresSafeArea())
        .onAppear { session.start() }
    }

    private var header: some View {
        HStack {
            Button { model.goHome() } label: {
                Text("返回").font(.system(size: 14)).foregroundStyle(theme.primary)
            }
            .buttonStyle(.plain)
            Spacer()
            Text("\(session.pictureSet.title)数独")
                .font(.system(size: 16, weight: .bold, design: .rounded))
                .foregroundStyle(theme.onBackground)
            Spacer()
            Text("失误 \(session.mistakes)")
                .font(.system(size: 12))
                .foregroundStyle(theme.onSurfaceVariant)
        }
    }

    private var setPicker: some View {
        HStack(spacing: 8) {
            ForEach(PictureSets.all) { set in
                let selected = set.id == session.pictureSet.id
                Button { session.selectSet(set) } label: {
                    Text(set.symbols.joined())
                        .font(.system(size: 14))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                        .background(selected ? theme.primaryContainer : theme.surface,
                                    in: RoundedRectangle(cornerRadius: 12))
                        .overlay {
                            RoundedRectangle(cornerRadius: 12)
                                .stroke(selected ? theme.primary : theme.outlineVariant,
                                        lineWidth: selected ? 2 : 1)
                        }
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("picture_set_\(set.id)")
            }
        }
    }

    private var board: some View {
        let side = min(UIScreen.main.bounds.width - 60, 400)
        return VStack(spacing: 0) {
            ForEach(0..<4, id: \.self) { row in
                HStack(spacing: 0) {
                    ForEach(0..<4, id: \.self) { column in
                        cell(row * 4 + column)
                    }
                }
                .frame(maxHeight: .infinity)
            }
        }
        .frame(width: side, height: side)
        .background(theme.surface)
        .overlay { RoundedRectangle(cornerRadius: 18).stroke(theme.outline, lineWidth: 2) }
        .clipShape(RoundedRectangle(cornerRadius: 18))
        .frame(maxHeight: .infinity)
    }

    private func cell(_ index: Int) -> some View {
        let value = session.board.indices.contains(index) ? session.board[index] : 0
        let selected = session.selected == index
        return Button { session.select(index) } label: {
            ZStack {
                if selected { theme.primaryContainer }
                if value != 0 {
                    Text(session.pictureSet.symbolFor(value)).font(.system(size: 34))
                } else {
                    Text("·").font(.system(size: 18)).foregroundStyle(theme.outlineVariant)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("picture_cell_\(index)")
    }

    @ViewBuilder
    private var feedback: some View {
        if let text = session.feedback {
            Text(text)
                .font(.system(size: 12))
                .foregroundStyle(theme.onTertiaryContainer)
                .padding(.horizontal, 12).padding(.vertical, 8)
                .frame(maxWidth: .infinity)
                .background(theme.tertiaryContainer, in: RoundedRectangle(cornerRadius: 12))
        }
    }

    private var symbolPicker: some View {
        HStack(spacing: 10) {
            ForEach(Array(session.pictureSet.symbols.enumerated()), id: \.offset) { offset, symbol in
                Button { session.place(offset + 1) } label: {
                    Text(symbol).font(.system(size: 28))
                        .frame(maxWidth: .infinity).frame(height: 58)
                        .background(theme.surface, in: RoundedRectangle(cornerRadius: 16))
                        .overlay {
                            RoundedRectangle(cornerRadius: 16)
                                .stroke(theme.outlineVariant, lineWidth: 1)
                        }
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("picture_pick_\(offset + 1)")
            }
        }
    }

    private var completeBar: some View {
        VStack(spacing: 8) {
            Text("🎉 完成啦！")
                .font(.system(size: 18, weight: .bold, design: .rounded))
                .foregroundStyle(theme.secondary)
            Button { session.start() } label: {
                Text("再来一局")
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.surface)
                    .frame(maxWidth: .infinity).frame(height: 48)
                    .background(theme.primary, in: RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("picture_restart")
        }
    }
}

@MainActor
final class PictureSession: ObservableObject {
    @Published var pictureSet: PictureSet = PictureSets.fruit
    @Published var board: [Int] = []
    @Published var puzzle: [Int] = []
    @Published var solution: [Int] = []
    @Published var selected: Int?
    @Published var mistakes = 0
    @Published var feedback: String?
    @Published var isComplete = false

    func start(difficulty: Difficulty = .easy) {
        let generated = PictureSudoku.generate(pictureSet: pictureSet, difficulty: difficulty)
        puzzle = generated.puzzle
        solution = generated.solution
        board = generated.puzzle
        selected = puzzle.firstIndex(of: 0)
        mistakes = 0
        feedback = nil
        isComplete = false
    }

    func selectSet(_ set: PictureSet) {
        pictureSet = set
        start()
    }

    func select(_ index: Int) {
        guard puzzle.indices.contains(index), puzzle[index] == 0, !isComplete else { return }
        selected = index
    }

    func place(_ digit: Int) {
        guard let index = selected, puzzle.indices.contains(index),
              puzzle[index] == 0, board[index] == 0,
              solution.indices.contains(index) else { return }
        if digit == solution[index] {
            board[index] = digit
            feedback = nil
            isComplete = board == solution
            selected = board.firstIndex(of: 0)
        } else {
            // A wrong picture is never written to the board, so the child must reason.
            mistakes += 1
            feedback = "\(pictureSet.symbolFor(digit)) 已经有啦，换一个试试"
        }
    }

    func erase() {
        guard let index = selected, puzzle.indices.contains(index), puzzle[index] == 0 else { return }
        board[index] = 0
    }
}
