import SwiftUI

/// 闯关地图。
///
/// 60 关平铺成一整片方块会很单调，也看不出"走了多远"；这里按盘面拆成三章，顶部只强调
/// 当前这一关，其余关卡压缩成小方块（一行 5 个），既保留全局视野，又把滚动长度砍掉一半以上。
struct LevelMapView: View {
    @ObservedObject var model: GameViewModel
    @Environment(\.theme) private var theme

    private var progressByNumber: [Int: LevelProgress] {
        Dictionary(uniqueKeysWithValues: model.levelProgress.map { ($0.levelNumber, $0) })
    }

    private var cleared: Int { model.levelProgress.filter { $0.bestStars > 0 }.count }
    private var stars: Int { model.levelProgress.reduce(0) { $0 + $1.bestStars } }

    /// 当前该打的一关：第一个还没拿到三星的关卡。三星是解锁货币，没满星就等于没真正过去。
    private var currentLevel: LevelDefinition {
        Levels.all.first { (progressByNumber[$0.number]?.bestStars ?? 0) < 3 } ?? Levels.all[Levels.all.count - 1]
    }

    private var chapters: [LevelChapter] {
        var order: [BoardSize] = []
        var grouped: [BoardSize: [LevelDefinition]] = [:]
        for level in Levels.all {
            if grouped[level.size] == nil { order.append(level.size) }
            grouped[level.size, default: []].append(level)
        }
        return order.compactMap { size in
            grouped[size].map { LevelChapter(size: size, levels: $0) }
        }
    }

    private func isUnlocked(_ level: LevelDefinition) -> Bool {
        level.number == 1 || (progressByNumber[level.number - 1]?.bestStars ?? 0) >= 3
    }

    var body: some View {
        VStack(spacing: 0) {
            header
            ScrollView(showsIndicators: false) {
                VStack(alignment: .leading, spacing: 12) {
                    currentLevelCard
                    ForEach(chapters) { chapter in
                        chapterHeader(chapter)
                        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 5),
                                  spacing: 8) {
                            ForEach(chapter.levels) { level in
                                LevelTileView(
                                    level: level,
                                    bestStars: progressByNumber[level.number]?.bestStars ?? 0,
                                    isUnlocked: isUnlocked(level),
                                    isCurrent: level.number == currentLevel.number
                                ) {
                                    model.startLevel(level.number)
                                }
                            }
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.top, 4)
                .padding(.bottom, 28)
                .frame(maxWidth: 720)
                .frame(maxWidth: .infinity)
            }
        }
        .background(theme.background.ignoresSafeArea())
    }

    private var header: some View {
        HStack(spacing: 12) {
            Button { model.closeLevels() } label: {
                HStack(spacing: 4) {
                    Image(systemName: "chevron.left")
                    Text("返回")
                }
                .font(.system(size: 16, weight: .semibold, design: .rounded))
                .foregroundStyle(theme.primary)
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("levels_back")

            Text("闯关地图")
                .font(.system(size: 26, weight: .bold, design: .rounded))
                .foregroundStyle(theme.onBackground)
            Spacer()
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 14)
    }

    private var currentLevelCard: some View {
        let level = currentLevel
        let bestStars = progressByNumber[level.number]?.bestStars ?? 0
        let fraction = Levels.total == 0 ? 0 : Double(cleared) / Double(Levels.total)
        let allCleared = cleared == Levels.total

        return VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .center, spacing: 12) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(allCleared ? "全部通关啦 🎉" : "轮到第 \(level.number) 关")
                        .font(.system(size: 20, weight: .bold, design: .rounded))
                        .foregroundStyle(theme.onSurface)
                    HStack(spacing: 6) {
                        chip("\(level.size.emoji) \(level.size.title)")
                        chip("\(level.difficulty.emoji) \(level.difficulty.title)")
                        starsRow(bestStars)
                    }
                }
                Spacer(minLength: 0)
                Text("\(level.number)")
                    .font(.system(size: 18, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.primary)
                    .frame(width: 48, height: 48)
                    .background(theme.primary.opacity(0.12), in: Circle())
            }

            Button { model.startLevel(level.number) } label: {
                Text(allCleared ? "随便挑一关玩" : "继续闯关")
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onPrimary)
                    .frame(maxWidth: .infinity)
                    .frame(height: 48)
                    .background(theme.primary, in: RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("levels_continue")
            .padding(.top, 14)

            ProgressView(value: fraction)
                .tint(theme.primary)
                .scaleEffect(x: 1, y: 1.4, anchor: .center)
                .padding(.top, 14)
                .accessibilityIdentifier("levels_progress")

            HStack {
                Text("已通关 \(cleared)/\(Levels.total)")
                Spacer()
                Text("⭐ \(stars)/\(Levels.total * 3)")
                    .foregroundStyle(theme.tertiary)
                    .fontWeight(.semibold)
            }
            .font(.system(size: 12, weight: .medium))
            .foregroundStyle(theme.onSurfaceVariant)
            .padding(.top, 8)
        }
        .padding(18)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(theme.primaryContainer.opacity(0.42), in: RoundedRectangle(cornerRadius: 24))
        .overlay {
            RoundedRectangle(cornerRadius: 24).stroke(theme.primary.opacity(0.2), lineWidth: 1)
        }
    }

    private func chapterHeader(_ chapter: LevelChapter) -> some View {
        let done = chapter.levels.filter { (progressByNumber[$0.number]?.bestStars ?? 0) > 0 }.count
        let total = chapter.levels.count
        let fraction = total == 0 ? 0 : Double(done) / Double(total)
        return VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Text(chapter.size.emoji).font(.system(size: 18))
                Text(chapter.size.title)
                    .font(.system(size: 16, weight: .bold, design: .rounded))
                    .foregroundStyle(theme.onBackground)
                Text(chapter.range)
                    .font(.system(size: 11))
                    .foregroundStyle(theme.onSurfaceVariant)
                Spacer()
                Text("\(done)/\(total)")
                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                    .foregroundStyle(done == total ? theme.tertiary : theme.onSurfaceVariant)
            }
            ProgressView(value: fraction)
                .tint(done == total ? theme.tertiary : theme.secondary)
                .scaleEffect(x: 1, y: 0.8, anchor: .center)
        }
        .padding(.top, 8)
    }

    private func chip(_ text: String) -> some View {
        Text(text)
            .font(.system(size: 12, weight: .medium))
            .foregroundStyle(theme.onSurface)
            .padding(.horizontal, 9)
            .padding(.vertical, 3)
            .background(theme.surface.opacity(0.85), in: Capsule())
    }

    private func starsRow(_ stars: Int) -> some View {
        HStack(spacing: 1) {
            ForEach(1...3, id: \.self) { index in
                Text(index <= stars ? "★" : "☆")
                    .font(.system(size: 13))
                    .foregroundStyle(index <= stars ? theme.tertiary : theme.outlineVariant)
            }
        }
    }
}

private struct LevelChapter: Identifiable {
    let size: BoardSize
    let levels: [LevelDefinition]

    var id: Int { size.rawValue }
    var range: String {
        guard let first = levels.first?.number, let last = levels.last?.number else { return "" }
        return "第 \(first)–\(last) 关"
    }
}

private struct LevelTileView: View {
    let level: LevelDefinition
    let bestStars: Int
    let isUnlocked: Bool
    let isCurrent: Bool
    let action: () -> Void
    @Environment(\.theme) private var theme

    var body: some View {
        // 锁住的格子也要有实体感：太淡会让整页看起来像一片空白。
        let container = !isUnlocked ? theme.surfaceVariant.opacity(0.55)
            : isCurrent ? theme.primary.opacity(0.16)
            : bestStars >= 3 ? theme.primaryContainer.opacity(0.85)
            : bestStars > 0 ? theme.secondaryContainer.opacity(0.7)
            : theme.surface
        let border = !isUnlocked ? theme.outlineVariant.opacity(0.9)
            : isCurrent ? theme.primary
            : bestStars >= 3 ? theme.primary.opacity(0.5)
            : theme.outlineVariant

        Button(action: { if isUnlocked { action() } }) {
            VStack(spacing: 2) {
                Text("\(level.number)")
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(
                        !isUnlocked ? theme.onSurfaceVariant
                            : isCurrent ? theme.primary
                            : theme.onSurface
                    )
                if isUnlocked {
                    HStack(spacing: 1) {
                        ForEach(1...3, id: \.self) { index in
                            Text(index <= bestStars ? "★" : "☆")
                                .font(.system(size: 9))
                                .foregroundStyle(index <= bestStars ? theme.tertiary : theme.outlineVariant)
                        }
                    }
                } else {
                    // 锁住的关卡也把号码露出来：孩子能记住"我卡在 12 关"，而不是一片锁头。
                    Text("🔒").font(.system(size: 10))
                }
            }
            .frame(maxWidth: .infinity)
            .frame(height: 52)
            .background(container, in: RoundedRectangle(cornerRadius: 14))
            .overlay {
                RoundedRectangle(cornerRadius: 14).stroke(border, lineWidth: isCurrent ? 2 : 1)
            }
        }
        .buttonStyle(.plain)
        .disabled(!isUnlocked)
        .accessibilityIdentifier("level_\(level.number)")
        .accessibilityLabel(
            "第 \(level.number) 关，\(level.size.title) \(level.difficulty.title)，\(isUnlocked ? "已解锁" : "未解锁")\(bestStars > 0 ? "，最佳 \(bestStars) 星" : "")"
        )
    }
}
