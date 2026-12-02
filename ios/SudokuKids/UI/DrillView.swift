import SwiftUI

/// Short practice sets: one small board, one goal, a score at the end.
struct DrillView: View {
    @Environment(\.theme) private var theme
    @ObservedObject var model: GameViewModel
    @StateObject private var drill = DrillSession()
    let kind: DrillKind

    var body: some View {
        VStack(spacing: 10) {
            header
            if drill.finished {
                summary
            } else {
                kindPicker
                if drill.kind == .onlyOne, let digit = drill.question?.focusDigit {
                    Text("目标数字：\(digit)")
                        .font(.system(size: 17, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.primary)
                }
                Text(drill.kind.prompt)
                    .font(.system(size: 13))
                    .foregroundStyle(theme.onSurfaceVariant)
                    .multilineTextAlignment(.center)
                board
                feedback
                if drill.solvedFirstTry == true {
                    nextButton
                } else if drill.kind == .findError {
                    Text("点一下你觉得填错的格子")
                        .font(.system(size: 12))
                        .foregroundStyle(theme.onSurfaceVariant)
                } else {
                    keypad
                }
            }
        }
        .padding(.horizontal, 18)
        .padding(.top, 6)
        .frame(maxWidth: 620, maxHeight: .infinity)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(theme.background.ignoresSafeArea())
        .onAppear { if drill.question == nil { drill.start(kind: kind) } }
    }

    /// Switch exercise type without leaving the practice screen.
    private var kindPicker: some View {
        HStack(spacing: 8) {
            ForEach(DrillKind.allCases) { option in
                let selected = option == drill.kind
                Button { drill.start(kind: option) } label: {
                    VStack(spacing: 2) {
                        Text(option.emoji).font(.system(size: 15))
                        Text(option.title)
                            .font(.system(size: 10, weight: selected ? .bold : .regular))
                            .foregroundStyle(selected ? theme.surface : theme.onSurfaceVariant)
                            .lineLimit(1)
                            .minimumScaleFactor(0.7)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 7)
                    .background(selected ? theme.primary : theme.surface,
                                in: RoundedRectangle(cornerRadius: 11))
                    .overlay {
                        if !selected {
                            RoundedRectangle(cornerRadius: 11)
                                .stroke(theme.outlineVariant, lineWidth: 1)
                        }
                    }
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("drill_kind_\(option.rawValue)")
            }
        }
    }

    private var header: some View {
        HStack {
            Button { model.goHome() } label: {
                Text("返回").font(.system(size: 14, weight: .medium))
                    .foregroundStyle(theme.primary)
            }
            .buttonStyle(.plain)
            Spacer()
            Text("\(drill.kind.emoji) \(drill.kind.title)")
                .font(.system(size: 16, weight: .bold, design: .rounded))
                .foregroundStyle(theme.onBackground)
            Spacer()
            Text("第 \(drill.index + 1)/\(max(drill.total, 1)) 题")
                .font(.system(size: 12))
                .foregroundStyle(theme.onSurfaceVariant)
        }
    }

    private var board: some View {
        let side = min(UIScreen.main.bounds.width - 60, 420)
        return Group {
            if let question = drill.question {
                VStack(spacing: 0) {
                    ForEach(0..<4, id: \.self) { row in
                        HStack(spacing: 0) {
                            ForEach(0..<4, id: \.self) { column in
                                cell(question, row * 4 + column)
                            }
                        }
                        .frame(maxHeight: .infinity)
                    }
                }
                .frame(width: side, height: side)
                .background(theme.surface)
                .overlay {
                    RoundedRectangle(cornerRadius: 16).stroke(theme.outline, lineWidth: 2)
                }
                .clipShape(RoundedRectangle(cornerRadius: 16))
            } else {
                ProgressView().tint(theme.primary)
            }
        }
        .frame(maxHeight: .infinity)
    }

    private func cell(_ question: DrillQuestion, _ index: Int) -> some View {
        let value = question.board.indices.contains(index) ? question.board[index] : 0
        let isChoice = question.selectableCells.contains(index)
        let isTarget = question.targets.contains(index)
        let shown = drill.board.indices.contains(index) ? drill.board[index] : value
        let selected = drill.selected == index
        let highlightedAnswer = isTarget && drill.solvedFirstTry != nil
        return Button { drill.select(index) } label: {
            ZStack {
                if selected { theme.primaryContainer }
                else if isTarget && shown != 0 { theme.secondaryContainer }
                if shown != 0 {
                    Text("\(shown)")
                        .font(.system(size: 30, weight: highlightedAnswer ? .bold : .medium, design: .rounded))
                        .foregroundStyle(highlightedAnswer ? theme.primary : theme.onBackground)
                } else if isChoice {
                    Text("?").font(.system(size: 26, weight: .bold))
                        .foregroundStyle(theme.primary)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(!isChoice)
        .accessibilityIdentifier("drill_cell_\(index)")
    }

    @ViewBuilder
    private var feedback: some View {
        if let text = drill.feedback {
            Text(text)
                .font(.system(size: 12))
                .foregroundStyle(drill.solvedFirstTry == true ? theme.onSecondaryContainer : theme.onTertiaryContainer)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .frame(maxWidth: .infinity)
                .background(
                    drill.solvedFirstTry == true ? theme.secondaryContainer : theme.tertiaryContainer,
                    in: RoundedRectangle(cornerRadius: 12)
                )
                .accessibilityIdentifier("drill_feedback")
        }
    }

    private var nextButton: some View {
        Button { drill.advance() } label: {
            Text(drill.index + 1 >= drill.total ? "看结果" : "下一题")
                .font(.system(size: 15, weight: .bold, design: .rounded))
                .foregroundStyle(theme.surface)
                .frame(maxWidth: .infinity).frame(height: 50)
                .background(theme.primary, in: RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("drill_next")
    }

    private var keypad: some View {
        HStack(spacing: 8) {
            ForEach(1...4, id: \.self) { digit in
                Button { drill.answer(digit) } label: {
                    Text("\(digit)")
                        .font(.system(size: 24, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.onBackground)
                        .frame(maxWidth: .infinity).frame(height: 56)
                        .background(theme.surface, in: RoundedRectangle(cornerRadius: 16))
                        .overlay {
                            RoundedRectangle(cornerRadius: 16)
                                .stroke(theme.outlineVariant, lineWidth: 1)
                        }
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("drill_digit_\(digit)")
            }
        }
    }

    private var summary: some View {
        VStack(spacing: 10) {
            Spacer()
            Text("🎉").font(.system(size: 44))
            Text("练完啦！")
                .font(.system(size: 22, weight: .bold, design: .rounded))
                .foregroundStyle(theme.onBackground)
            Text("独立答对 \(drill.firstTryCount) / \(drill.total) 题")
                .font(.system(size: 16, weight: .bold, design: .rounded))
                .foregroundStyle(theme.secondary)
            Text("不用提示就答对的算独立答对")
                .font(.system(size: 12))
                .foregroundStyle(theme.onSurfaceVariant)
            Spacer()
            Button { drill.restart() } label: {
                Text("再来一组")
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.surface)
                    .frame(maxWidth: .infinity).frame(height: 50)
                    .background(theme.primary, in: RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("drill_restart")
            Button { model.goHome() } label: {
                Text("回到首页").font(.system(size: 14)).foregroundStyle(theme.primary)
            }
            .buttonStyle(.plain)
            .padding(.bottom, 12)
        }
    }
}

/// Owns the questions and score for one practice set.
@MainActor
final class DrillSession: ObservableObject {
    @Published var question: DrillQuestion?
    @Published var board: [Int] = []
    @Published var selected: Int?
    @Published var solvedFirstTry: Bool?
    @Published var feedback: String?
    @Published var index = 0
    @Published var total = DrillGenerator.questionsPerSet
    @Published var firstTryCount = 0
    @Published var finished = false

    @Published var kind: DrillKind = .missing
    private var questions: [DrillQuestion] = []
    private var missed = false

    func start(kind: DrillKind) {
        self.kind = kind
        questions = DrillGenerator.generateSet(size: .four, kind: kind)
        total = max(questions.count, 1)
        index = 0
        firstTryCount = 0
        show(questions.first)
    }

    func restart() { start(kind: kind) }

    private func show(_ question: DrillQuestion?) {
        self.question = question
        board = question?.board ?? []
        selected = question?.kind == .missing ? question?.targets.first : nil
        solvedFirstTry = nil
        feedback = nil
        missed = false
        finished = question == nil
    }

    func select(_ index: Int) {
        guard let question, question.selectableCells.contains(index), solvedFirstTry == nil else { return }
        if question.kind == .findError {
            guard question.targets.contains(index) else {
                missed = true
                feedback = "再检查一下这一行、这一列和这一宫"
                return
            }
            let firstTry = !missed
            board[index] = question.solution[index]
            solvedFirstTry = firstTry
            feedback = question.explanation
            if firstTry { firstTryCount += 1 }
            return
        }
        selected = index
    }

    func answer(_ digit: Int) {
        guard let question, question.kind != .findError,
              let target = selected, question.solution.indices.contains(target) else { return }
        guard question.targets.contains(target) else {
            missed = true
            feedback = "这个位置不能放目标数字，再看看提示的这一行（列、宫）"
            return
        }
        if digit == question.solution[target] {
            board[target] = digit
            solvedFirstTry = !missed
            feedback = question.explanation
            if !missed { firstTryCount += 1 }
        } else {
            missed = true
            feedback = "还不对哦，再想想"
        }
    }

    func advance() {
        let next = index + 1
        guard next < questions.count else {
            finished = true
            return
        }
        index = next
        show(questions[next])
    }
}
