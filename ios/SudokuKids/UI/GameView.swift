import SwiftUI

struct GameView: View {
    @ObservedObject var model: GameViewModel
    @Environment(\.theme) private var theme

    var body: some View {
        GeometryReader { geometry in
            let layout = GameLayout.resolve(
                width: geometry.size.width,
                height: geometry.size.height,
                boardSize: model.selectedSize.rawValue
            )
            VStack(spacing: 14) {
                header
                switch layout {
                case let .sideBySide(boardSide, panelWidth):
                    HStack(spacing: 28) {
                        boardArea(side: boardSide)
                        tabletControlPanel(width: panelWidth)
                    }
                    .padding(.horizontal, 24)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .accessibilityIdentifier("game_layout_side_by_side")
                case let .roomyStacked(boardSide, columns):
                    VStack(spacing: 16) {
                        boardArea(side: boardSide)
                        roomyControls(columns: columns, maxWidth: boardSide)
                    }
                    .padding(.horizontal, 24)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .accessibilityIdentifier("game_layout_roomy_stacked")
                case let .compact(boardSide):
                    ScrollView {
                        VStack(spacing: 16) {
                            boardArea(side: boardSide)
                            controls(columns: model.selectedSize == .nine ? 5 : model.selectedSize.rawValue + 1)
                                .frame(maxWidth: 560)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.bottom, 14)
                    }
                    .accessibilityIdentifier("game_layout_compact")
                }
            }
            .padding(.horizontal, layout.outerPadding)
            .padding(.top, 4)
        }
        .background(theme.background.ignoresSafeArea())
    }

    private func boardArea(side: CGFloat) -> some View {
        let side = max(1, side)
        return ZStack {
            SudokuBoardView(model: model)
                .opacity(model.isGenerating ? 0.35 : 1)
                .accessibilityIdentifier("board")
            if model.isGenerating {
                VStack(spacing: 14) {
                    ProgressView().controlSize(.large).tint(theme.primary)
                    Text("正在出题…").font(.system(size: 14, weight: .medium))
                    Text("每一关都保证只有一个答案哦").font(.system(size: 12))
                }
                .foregroundStyle(theme.onSurfaceVariant)
                .accessibilityIdentifier("generating_overlay")
            }
        }
        .frame(width: side, height: side)
    }

    private func controls(columns: Int) -> some View {
        VStack(spacing: 12) {
            ConflictBanner(message: model.conflict, hintText: model.hintText)
                .frame(height: 40)
            statusRow
            toolRow
            keypad(columns: columns, keyHeight: model.selectedSize == .nine ? 58 : 64)
        }
    }

    /// iPad portrait: the board gets most of the width, and the keys spread into one wide row
    /// instead of being squeezed into a phone-sized strip.
    private func roomyControls(columns: Int, maxWidth: CGFloat) -> some View {
        VStack(spacing: 12) {
            ConflictBanner(message: model.conflict, hintText: model.hintText)
                .frame(height: 44)
            HStack(spacing: 14) {
                statusRow
                Spacer(minLength: 8)
                toolRow.frame(width: min(420, maxWidth * 0.52))
            }
            keypad(columns: columns, keyHeight: 62)
        }
        .frame(maxWidth: maxWidth)
    }

    /// iPad landscape control rail: clear section hierarchy and generous touch targets.
    private func tabletControlPanel(width: CGFloat) -> some View {
        VStack(alignment: .leading, spacing: 16) {
            VStack(alignment: .leading, spacing: 8) {
                Text("本局进度")
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onSurface)
                ConflictBanner(message: model.conflict, hintText: model.hintText)
                    .frame(height: model.conflict != nil || model.hintText != nil ? 54 : 10)
                statusRow
            }

            Rectangle().fill(theme.outlineVariant).frame(height: 1)

            VStack(alignment: .leading, spacing: 10) {
                Text("游戏操作")
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onSurface)
                toolRow
            }

            Rectangle().fill(theme.outlineVariant).frame(height: 1)

            VStack(alignment: .leading, spacing: 10) {
                Text(model.noteMode ? "选择候选数字" : "选择要填的数字")
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onSurface)
                keypad(columns: 5, keyHeight: 60)
            }
            Spacer(minLength: 0)
        }
        .padding(20)
        .frame(width: width, alignment: .topLeading)
        .frame(maxHeight: .infinity, alignment: .topLeading)
        .background(theme.surface, in: RoundedRectangle(cornerRadius: 24))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(theme.outlineVariant.opacity(0.7), lineWidth: 1))
    }

    // MARK: Header

    private var header: some View {
        HStack(spacing: 6) {
            Button { model.dialog = .exit } label: {
                Image(systemName: "chevron.left")
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(theme.onBackground)
                    .frame(width: 40, height: 40)
            }
            .buttonStyle(.plain)
            .accessibilityLabel("返回")

            VStack(alignment: .leading, spacing: 1) {
                Text("\(model.selectedSize.title) · \(model.selectedDifficulty.emoji) \(model.selectedDifficulty.title)")
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onBackground)
                Text("已完成 \(model.filledCount)/\(model.selectedSize.count)")
                    .font(.system(size: 11))
                    .foregroundStyle(theme.onSurfaceVariant)
            }
            Spacer(minLength: 4)

            Button { model.toggleQuietMode() } label: {
                Text(model.quietMode ? "🔇" : "🔊")
                    .font(.system(size: 15))
                    .padding(.horizontal, 9)
                    .padding(.vertical, 7)
                    .background(theme.surfaceVariant.opacity(model.quietMode ? 1 : 0.5),
                                in: RoundedRectangle(cornerRadius: 12))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("quiet_toggle")

            Button { model.dialog = .pause } label: {
                HStack(spacing: 6) {
                    Image(systemName: "pause.fill").font(.system(size: 13))
                        .foregroundStyle(theme.onSurfaceVariant)
                    Text(formatTime(model.seconds))
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.onBackground)
                        .monospacedDigit()
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(theme.surfaceVariant.opacity(0.7), in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(.plain)
            .disabled(model.isPaused || model.isComplete)
        }
    }

    // MARK: Status

    private var statusRow: some View {
        HStack(spacing: 8) {
            statusPill("失误", "\(model.mistakes)",
                       accent: model.mistakes > 0 ? theme.error : theme.onSurfaceVariant)
            statusPill("提示", "\(model.hints)/\(model.hintAllowance)", accent: theme.onSurfaceVariant)
            Spacer(minLength: 4)
            Text(model.noteMode ? "笔记模式" : "填数模式")
                .font(.system(size: 12, weight: model.noteMode ? .bold : .medium))
                .foregroundStyle(model.noteMode ? theme.secondary : theme.onSurfaceVariant)
        }
    }

    private func statusPill(_ label: String, _ value: String, accent: Color) -> some View {
        HStack(spacing: 5) {
            Text(label).font(.system(size: 11)).foregroundStyle(theme.onSurfaceVariant)
            Text(value).font(.system(size: 14, weight: .bold)).foregroundStyle(accent)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 5)
        .background(theme.surfaceVariant.opacity(0.5), in: RoundedRectangle(cornerRadius: 10))
    }

    // MARK: Tools

    private var toolRow: some View {
        HStack(spacing: 10) {
            toolButton("撤销", symbol: "arrow.uturn.backward", active: false,
                       enabled: model.canUndo) { model.undo() }
            toolButton("笔记", symbol: "pencil.line", active: model.noteMode,
                       enabled: true) { model.toggleNotes() }
            toolButton("提示 \(model.hintAllowance - model.hints)", symbol: "lightbulb", active: false,
                       enabled: model.hints < model.hintAllowance) { model.useHint() }
        }
    }

    private func toolButton(
        _ title: String,
        symbol: String,
        active: Bool,
        enabled: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 6) {
                Image(systemName: symbol).font(.system(size: 15))
                Text(title).font(.system(size: 13, weight: .medium, design: .rounded))
            }
            .foregroundStyle(active ? theme.surface : theme.onBackground)
            .frame(maxWidth: .infinity)
            .frame(height: 46)
            .background(active ? theme.secondary : theme.surface, in: RoundedRectangle(cornerRadius: 14))
            .overlay {
                if !active {
                    RoundedRectangle(cornerRadius: 14)
                        .stroke(theme.outlineVariant.opacity(0.8), lineWidth: 1)
                }
            }
            .opacity(enabled ? 1 : 0.4)
        }
        .buttonStyle(.plain)
        .disabled(!enabled || model.isPaused || model.isComplete)
    }

    // MARK: Number pad

    /// Same packing rule as Android: digits plus the erase key in one grid, so 4x4 is a single
    /// row of five, 6x6 a single row of seven, and 9x9 two rows of five.
    private func keypad(columns: Int, keyHeight: CGFloat) -> some View {
        let size = model.selectedSize.rawValue
        let rows = (size + 1 + columns - 1) / columns

        return VStack(spacing: 8) {
            ForEach(0..<rows, id: \.self) { row in
                HStack(spacing: 8) {
                    ForEach(0..<columns, id: \.self) { column in
                        let position = row * columns + column
                        if position < size {
                            digitKey(position + 1, height: keyHeight)
                        } else if position == size {
                            eraseKey(height: keyHeight)
                        } else {
                            Color.clear.frame(maxWidth: .infinity)
                        }
                    }
                }
            }
        }
    }

    private func digitKey(_ digit: Int, height: CGFloat) -> some View {
        let used = model.board.filter { $0 == digit }.count
        let remaining = max(0, model.selectedSize.rawValue - used)
        let enabled = !model.isPaused && !model.isComplete
            && model.selectedCell != nil && remaining > 0
        let content = model.noteMode ? theme.onSecondaryContainer : theme.onBackground
        return Button { model.inputDigit(digit) } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 18)
                    .fill(model.noteMode ? theme.secondaryContainer : theme.surface.opacity(0.96))
                RoundedRectangle(cornerRadius: 18)
                    .stroke(theme.outlineVariant.opacity(0.7), lineWidth: 1)
                Text("\(digit)")
                    .font(.system(size: model.selectedSize == .nine ? 28 : 32, weight: .bold, design: .rounded))
                    .foregroundStyle(content.opacity(enabled ? 1 : 0.32))
                if remaining > 0 && remaining < model.selectedSize.rawValue {
                    VStack {
                        Spacer()
                        HStack {
                            Spacer()
                            Text("\(remaining)")
                                .font(.system(size: 10, weight: .medium))
                                .foregroundStyle(content.opacity(0.5))
                                .padding(.trailing, 6)
                                .padding(.bottom, 5)
                        }
                    }
                }
            }
            .frame(height: height)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityIdentifier("digit_\(digit)")
    }

    private func eraseKey(height: CGFloat) -> some View {
        Button { model.eraseSelected() } label: {
            ZStack {
                RoundedRectangle(cornerRadius: 18).fill(theme.surfaceVariant)
                Image(systemName: "delete.left")
                    .font(.system(size: 21))
                    .foregroundStyle(theme.onSurfaceVariant)
            }
            .frame(height: height)
        }
        .buttonStyle(.plain)
        .disabled(model.isPaused || model.isComplete || model.selectedCell == nil)
        .accessibilityLabel("擦除")
    }
}

private struct ConflictBanner: View {
    @Environment(\.theme) private var theme
    let message: ConflictInfo?
    var hintText: String?

    var body: some View {
        ZStack {
            if let shown = hintText ?? message?.message {
                HStack(spacing: 6) {
                    Text("💡").font(.system(size: 14))
                    Text(shown)
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.hintInk)
                        .lineLimit(1)
                        .minimumScaleFactor(0.7)
                        .accessibilityIdentifier("conflict_text")
                    Spacer(minLength: 0)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(theme.hintSurface, in: RoundedRectangle(cornerRadius: 12))
                .accessibilityIdentifier("conflict_banner")
            }
        }
        .transition(.opacity)
        .animation(.easeInOut(duration: 0.18), value: hintText ?? message?.message)
    }
}

/// Chooses a game layout for the available window. Kept as a pure value so breakpoints can be
/// unit tested without rendering, and so iPad never falls back to a phone layout with a small
/// centred board surrounded by empty space.
enum GameLayout: Equatable {
    case sideBySide(boardSide: CGFloat, panelWidth: CGFloat)
    case roomyStacked(boardSide: CGFloat, columns: Int)
    case compact(boardSide: CGFloat)

    var outerPadding: CGFloat {
        switch self {
        case .sideBySide: 24
        case .roomyStacked: 20
        case .compact: 16
        }
    }

    static func resolve(width: CGFloat, height: CGFloat, boardSize: Int) -> GameLayout {
        let isLandscape = width > height
        let keyColumns = boardSize == 9 ? 5 : boardSize + 1

        if isLandscape, width >= 1000 {
            let panel = min(380, max(320, width * 0.30))
            let available = width - panel - 28 - 48
            let side = min(available, height - 96)
            return .sideBySide(boardSide: max(420, side), panelWidth: panel)
        }
        if !isLandscape, width >= 700 {
            // Height is reserved for the header plus the stacked controls; the board is
            // otherwise driven by width so a portrait tablet does not centre a small grid.
            let side = min(width - 40, height - 400)
            return .roomyStacked(boardSide: max(460, side), columns: keyColumns)
        }
        if isLandscape {
            let side = min(width * 0.52, height - 150)
            return .compact(boardSide: max(220, side))
        }
        let side = min(width - 32, max(220, height - 330))
        return .compact(boardSide: side)
    }
}
