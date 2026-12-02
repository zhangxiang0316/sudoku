import SwiftUI

/// 首页信息层级：继续对局 → 闯关（主路径）→ 自由练习 → 更多玩法。
/// 早先把盘面、难度、统计、闯关平铺在同一层，屏幕越长越像清单；
/// 现在把自由练习收进一张卡片里，闯关用一个带进度的大卡片固定住视线落点。
struct HomeView: View {
    @ObservedObject var model: GameViewModel
    @Environment(\.theme) private var theme

    var body: some View {
        GeometryReader { geometry in
            let wide = geometry.size.width >= 760
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 0) {
                    header
                        .padding(.top, wide ? 22 : 12)
                    if model.savedGame != nil {
                        continueCard
                            .padding(.top, 16)
                    }
                    // 平板宽度足够，把"闯关"和"自由练习"并排放，避免单列太长像清单。
                    if wide {
                        HStack(alignment: .top, spacing: 24) {
                            VStack(spacing: 20) {
                                levelHeroCard
                                moreModesSection
                            }
                            .frame(maxWidth: .infinity, alignment: .topLeading)
                            freePlayCard(wide: true)
                                .frame(maxWidth: .infinity, alignment: .topLeading)
                        }
                        .padding(.top, 18)
                    } else {
                        levelHeroCard
                            .padding(.top, 16)
                        freePlayCard(wide: false)
                            .padding(.top, 18)
                        moreModesSection
                            .padding(.top, 18)
                    }
                }
                .frame(maxWidth: wide ? 1180 : 900)
                .frame(maxWidth: .infinity)
                .padding(.horizontal, wide ? 32 : 20)
                .padding(.bottom, 24)
            }
        }
        .background(theme.background.ignoresSafeArea())
    }

    // MARK: Header

    private var header: some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text("数独乐园")
                    .font(.system(size: 28, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onBackground)
                Text("每天动动脑，越玩越聪明")
                    .font(.system(size: 14))
                    .foregroundStyle(theme.onSurfaceVariant)
            }
            Spacer(minLength: 4)
            VStack(alignment: .trailing, spacing: 8) {
                Button { model.showLeaderboard() } label: {
                    HStack(spacing: 4) {
                        Text("🏆").font(.system(size: 15))
                        Text("排行榜")
                            .font(.system(size: 14, weight: .bold, design: .rounded))
                            .foregroundStyle(theme.onSecondaryContainer)
                    }
                    .padding(.horizontal, 12)
                    .padding(.vertical, 8)
                    .background(theme.secondaryContainer.opacity(0.6), in: RoundedRectangle(cornerRadius: 16))
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("leaderboard_entry")

                Text("已通关 \(model.totalWins) 局 · \(model.totalStars)⭐")
                    .font(.system(size: 11))
                    .foregroundStyle(theme.onSurfaceVariant)
            }
        }
    }

    // MARK: Continue

    private var continueCard: some View {
        Button { model.continueGame() } label: {
            let saved = model.savedGame!
            HStack(spacing: 12) {
                Text("⏳").font(.system(size: 24))
                VStack(alignment: .leading, spacing: 2) {
                    Text("继续上一局")
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.onTertiaryContainer)
                    Text("\(saved.size.title) \(saved.difficulty.title) · 已完成 \(saved.board.filter { $0 != 0 }.count)/\(saved.size.count) · \(formatTime(saved.seconds))")
                        .font(.system(size: 12))
                        .foregroundStyle(theme.onTertiaryContainer.opacity(0.8))
                        .lineLimit(1)
                }
                Spacer(minLength: 4)
                Text("继续")
                    .font(.system(size: 14, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onTertiaryContainer)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 14)
            .frame(maxWidth: .infinity)
            .background(theme.tertiaryContainer.opacity(0.7), in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(theme.tertiary.opacity(0.45), lineWidth: 1))
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("continue_button")
    }

    // MARK: Levels

    /// 闯关卡是首页的主行动点：一次点击直达下一关，进度条给出长期目标。
    private var levelHeroCard: some View {
        let cleared = model.levelProgress.filter { $0.bestStars > 0 }.count
        let currentLevel = min(cleared + 1, Levels.total)
        let fraction = Levels.total == 0 ? 0 : Double(cleared) / Double(Levels.total)
        let unlocked = unlockedCount
        let current = Levels.definition(currentLevel)
        let actionLabel = cleared == 0 ? "开始闯关" : "继续第 \(currentLevel) 关"

        return Button { model.openLevels() } label: {
            VStack(alignment: .leading, spacing: 0) {
                HStack(alignment: .top, spacing: 12) {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack(spacing: 8) {
                            Text("🗺️").font(.system(size: 22))
                            Text("闯关地图")
                                .font(.system(size: 20, weight: .bold, design: .rounded))
                                .foregroundStyle(theme.onSurface)
                        }
                        Text("固定关卡，一关一关往前走。三星才能解锁下一关。")
                            .font(.system(size: 12))
                            .foregroundStyle(theme.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    Spacer(minLength: 0)
                    Text("\(currentLevel)")
                        .font(.system(size: 16, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.primary)
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                        .background(theme.primary.opacity(0.12), in: Circle())
                }

                ProgressView(value: fraction)
                    .tint(theme.primary)
                    .scaleEffect(x: 1, y: 1.8, anchor: .center)
                    .padding(.top, 16)

                HStack(spacing: 10) {
                    Text("已通关 \(cleared)/\(Levels.total)")
                    Text("已解锁 \(unlocked) 关")
                    Spacer(minLength: 0)
                    if let current {
                        Text("\(current.size.emoji)\(current.size.title) · \(current.difficulty.emoji)\(current.difficulty.title)")
                            .foregroundStyle(theme.primary)
                            .fontWeight(.semibold)
                    }
                }
                .font(.system(size: 12, weight: .medium))
                .foregroundStyle(theme.onSurfaceVariant)
                .padding(.top, 10)

                Text(actionLabel)
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onPrimary)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(theme.primary, in: RoundedRectangle(cornerRadius: 14))
                    .padding(.top, 16)
            }
            .padding(18)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(theme.primaryContainer.opacity(0.42), in: RoundedRectangle(cornerRadius: 24))
            .overlay {
                RoundedRectangle(cornerRadius: 24).stroke(theme.primary.opacity(0.18), lineWidth: 1)
            }
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("home_level_progress")
    }

    /// 连续解锁的关数：第 1 关永远开放，之后要求上一关三星。
    private var unlockedCount: Int {
        let byNumber = Dictionary(uniqueKeysWithValues: model.levelProgress.map { ($0.levelNumber, $0.bestStars) })
        var count = 1
        for level in Levels.all.dropFirst() {
            guard (byNumber[level.number - 1] ?? 0) >= 3 else { break }
            count += 1
        }
        return min(count, Levels.total)
    }

    // MARK: Free play

    private func freePlayCard(wide: Bool) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .center, spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("自由练习")
                        .font(.system(size: 19, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.onSurface)
                    Text("自己选盘面和难度，随时来一局")
                        .font(.system(size: 12))
                        .foregroundStyle(theme.onSurfaceVariant)
                }
                Spacer(minLength: 0)
                Text("\(model.selectedSize.title) \(model.selectedDifficulty.title)")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(theme.onSecondaryContainer)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 5)
                    .background(theme.secondaryContainer, in: Capsule())
            }

            Text("盘面")
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(theme.onSurfaceVariant)
                .padding(.top, 14)
            sizeRow(grow: wide)
                .padding(.top, 8)

            Text("难度")
                .font(.system(size: 13, weight: .semibold))
                .foregroundStyle(theme.onSurfaceVariant)
                .padding(.top, 14)
            difficultyRow(grow: wide)
                .padding(.top, 8)

            Button { model.startNewGame() } label: {
                HStack(spacing: 6) {
                    Image(systemName: "play.fill").font(.system(size: 15, weight: .bold))
                    Text("开始自由练习")
                        .font(.system(size: 16, weight: .bold, design: .rounded))
                }
                .foregroundStyle(theme.onPrimary)
                .frame(maxWidth: .infinity)
                .frame(height: 52)
                .background(theme.primary, in: RoundedRectangle(cornerRadius: 16))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("start_button")
            .padding(.top, 16)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.surface, in: RoundedRectangle(cornerRadius: 22))
        .overlay {
            RoundedRectangle(cornerRadius: 22).stroke(theme.outlineVariant.opacity(0.8), lineWidth: 1)
        }
    }

    private func sizeRow(grow: Bool) -> some View {
        HStack(spacing: 8) {
            ForEach(BoardSize.allCases) { size in
                sizeChip(size, grow: grow)
            }
        }
    }

    private func sizeChip(_ size: BoardSize, grow: Bool) -> some View {
        let selected = model.selectedSize == size
        let accent = accentFor(size)
        let best = model.bestTime(size: size, difficulty: model.selectedDifficulty)
        return Button { model.selectSize(size) } label: {
            VStack(spacing: 2) {
                Text(size.emoji).font(.system(size: grow ? 24 : 20))
                Text(size.title)
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(selected ? accent : theme.onSurface)
                Text(best.map { formatTime($0) } ?? "未通关")
                    .font(.system(size: 11, weight: .medium))
                    .foregroundStyle(best != nil ? accent.opacity(0.9) : theme.onSurfaceVariant.opacity(0.55))
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .padding(.horizontal, 6)
            .background(selected ? accent.opacity(0.14) : theme.surfaceVariant.opacity(0.35),
                        in: RoundedRectangle(cornerRadius: 16))
            .overlay {
                RoundedRectangle(cornerRadius: 16)
                    .stroke(selected ? accent : theme.outlineVariant.opacity(0.65),
                            lineWidth: selected ? 2 : 1)
            }
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("size_\(size.rawValue)")
    }

    private func difficultyRow(grow: Bool) -> some View {
        HStack(spacing: 8) {
            ForEach(Difficulty.allCases) { difficulty in
                difficultyChip(difficulty, grow: grow)
            }
        }
    }

    private func difficultyChip(_ difficulty: Difficulty, grow: Bool) -> some View {
        let selected = model.selectedDifficulty == difficulty
        let accent = accentFor(difficulty)
        return Button { model.selectDifficulty(difficulty) } label: {
            VStack(spacing: 2) {
                Text(difficulty.emoji).font(.system(size: grow ? 20 : 16))
                Text(difficulty.title)
                    .font(.system(size: 14, weight: selected ? .bold : .medium, design: .rounded))
                    .foregroundStyle(selected ? accent : theme.onSurface)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .padding(.horizontal, 4)
            .background(selected ? accent.opacity(0.14) : theme.surfaceVariant.opacity(0.35),
                        in: RoundedRectangle(cornerRadius: 14))
            .overlay {
                RoundedRectangle(cornerRadius: 14)
                    .stroke(selected ? accent : theme.outlineVariant.opacity(0.65),
                            lineWidth: selected ? 2 : 1)
            }
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("difficulty_\(difficulty.rawValue)")
    }

    // MARK: More modes

    /// Two alternate ways to practise, for a child who has a spare minute or cannot read digits yet.
    private var moreModesSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text("更多玩法")
                .font(.system(size: 16, weight: .bold, design: .rounded))
                .foregroundStyle(theme.onBackground)
            HStack(spacing: 10) {
                modeCard(emoji: "🎯", title: "专项练习", subtitle: "每题只填 1~2 格",
                         tint: theme.secondary) { model.openDrill() }
                    .accessibilityIdentifier("mode_drill")
                modeCard(emoji: "🐻", title: "图形数独", subtitle: "用图案代替数字",
                         tint: theme.sizeAccentSix) { model.openPicture() }
                    .accessibilityIdentifier("mode_picture")
            }
        }
    }

    private func modeCard(
        emoji: String, title: String, subtitle: String, tint: Color, action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Text(emoji).font(.system(size: 24))
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                        .font(.system(size: 15, weight: .bold, design: .rounded))
                        .foregroundStyle(tint)
                    Text(subtitle)
                        .font(.system(size: 11))
                        .foregroundStyle(theme.onSurfaceVariant)
                        .lineLimit(1)
                        .minimumScaleFactor(0.7)
                }
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 14)
            .padding(.vertical, 14)
            .background(tint.opacity(0.08), in: RoundedRectangle(cornerRadius: 18))
            .overlay {
                RoundedRectangle(cornerRadius: 18).stroke(tint.opacity(0.35), lineWidth: 1)
            }
        }
        .buttonStyle(.plain)
    }

    // MARK: Accents

    private func accentFor(_ size: BoardSize) -> Color {
        switch size {
        case .four: theme.secondary
        case .six: theme.sizeAccentSix
        case .nine: theme.sizeAccentNine
        }
    }

    private func accentFor(_ difficulty: Difficulty) -> Color {
        switch difficulty {
        case .easy: theme.secondary
        case .medium: theme.sizeAccentSix
        case .hard: theme.primary
        case .expert: theme.sizeAccentNine
        }
    }
}

func formatTime(_ seconds: Int) -> String {
    let safe = max(0, seconds)
    let hours = safe / 3600
    let minutes = (safe % 3600) / 60
    let secs = safe % 60
    return hours > 0
        ? String(format: "%d:%02d:%02d", hours, minutes, secs)
        : String(format: "%02d:%02d", minutes, secs)
}
