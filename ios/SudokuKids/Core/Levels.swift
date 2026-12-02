import Foundation

/// Fixed level map. The same level number always produces the same puzzle by using a
/// stable seed, so progress feels fair and shareable.
struct LevelDefinition: Identifiable {
    let number: Int
    let size: BoardSize
    let difficulty: Difficulty

    var id: Int { number }

    func makeGenerator() -> SeededRandomNumberGenerator {
        SeededRandomNumberGenerator(seed: UInt64(number) &* 1_000_003 &+ 17)
    }
}

struct LevelProgress: Codable, Identifiable {
    var levelNumber: Int
    var bestStars: Int
    var id: Int { levelNumber }

    var cleared: Bool { bestStars > 0 }
    var unlocksNext: Bool { bestStars >= 3 }
}

enum Levels {
    static let all: [LevelDefinition] = {
        var result: [LevelDefinition] = []
        var n = 1
        func add(_ size: BoardSize, _ difficulty: Difficulty, _ count: Int) {
            for _ in 0..<count {
                result.append(LevelDefinition(number: n, size: size, difficulty: difficulty))
                n += 1
            }
        }
        add(.four, .easy, 5)
        add(.four, .medium, 5)
        add(.four, .hard, 3)
        add(.four, .expert, 2)
        add(.six, .easy, 5)
        add(.six, .medium, 5)
        add(.six, .hard, 5)
        add(.six, .expert, 5)
        add(.nine, .easy, 5)
        add(.nine, .medium, 8)
        add(.nine, .hard, 7)
        add(.nine, .expert, 5)
        return result
    }()

    static let total = all.count

    static func definition(_ number: Int) -> LevelDefinition? {
        guard number >= 1, number <= all.count else { return nil }
        return all[number - 1]
    }
}

/// Small deterministic RNG for fixed levels. Using a local generator keeps level puzzles
/// stable across app launches without touching the global arc4random state.
struct SeededRandomNumberGenerator: RandomNumberGenerator {
    private var state: UInt64

    init(seed: UInt64) {
        state = seed == 0 ? 0x9E3779B97F4A7C15 : seed
    }

    mutating func next() -> UInt64 {
        // xorshift64*
        state ^= state >> 12
        state ^= state << 25
        state ^= state >> 27
        return state &* 2685821657736338717
    }
}
