enum Tempo {
    static let range = 1...999

    static func clamped(_ tempo: Int) -> Int {
        min(max(tempo, range.lowerBound), range.upperBound)
    }

    static func marking(for tempo: Int) -> String {
        markings.last { $0.lowerBound <= tempo }?.name ?? markings[0].name
    }

    private static let markings: [(name: String, lowerBound: Int)] = [
        ("Larghissimo", 1),
        ("Grave", 25),
        ("Largo", 40),
        ("Larghetto", 60),
        ("Adagio", 66),
        ("Andante", 76),
        ("Moderato", 108),
        ("Allegro", 120),
        ("Vivace", 156),
        ("Presto", 176),
        ("Prestissimo", 200),
    ]
}
