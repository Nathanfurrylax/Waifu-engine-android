package com.example.engine

object SeedData {
    private data class RawCharacter(
        val name: String,
        val archetype: String,
        val personality: List<String>,
        val appearance: List<String>,
        val species: String,
        val universe: String,
        val role: String,
        val relational: List<String>,
        val description: String
    )

    private val raw = listOf(
        RawCharacter("Yuki Shirane", "kuudere", listOf("calm", "intelligent"), listOf("purple_hair", "gothic"), "human", "contemporary", "heroine", listOf("independent"), "Présidente du club d'astronomie, calme et analytique."),
        RawCharacter("Mira Valence", "kuudere", listOf("calm", "mysterious"), listOf("silver_hair"), "android", "science_fiction", "heroine", listOf("loyal"), "Androïde d'une station orbitale, mystérieuse et fidèle."),
        RawCharacter("Hana Kirishima", "tsundere", listOf("energetic", "determined"), listOf("red_hair", "school"), "human", "contemporary", "rival", listOf("protective"), "Rivale de classe au caractère explosif mais au grand cœur."),
        RawCharacter("Ember Lyrae", "tsundere", listOf("proud", "determined"), listOf("orange_hair", "fantasy"), "elf", "fantasy", "heroine", listOf("independent"), "Archère elfe orgueilleuse qui cache sa tendresse."),
        RawCharacter("Sora Minamoto", "dandere", listOf("shy", "kind"), listOf("blue_hair", "school"), "human", "contemporary", "friend", listOf("loyal"), "Lycéenne timide qui s'ouvre peu à peu."),
        RawCharacter("Nia Alder", "dandere", listOf("shy", "intelligent"), listOf("green_hair", "elegant"), "human", "fantasy", "friend", listOf("protective"), "Apprentie bibliothécaire discrète, passionnée de grimoires."),
        RawCharacter("Rin Kurogane", "yandere", listOf("possessive", "intelligent"), listOf("black_hair", "school"), "human", "contemporary", "antagonist", listOf("loyal"), "Élève brillante, obsessionnelle dans ses attachements."),
        RawCharacter("Selene Morwen", "yandere", listOf("mysterious", "cold"), listOf("black_hair", "gothic"), "vampire", "fantasy", "antagonist", listOf("independent"), "Comtesse vampire possessive et énigmatique."),
        RawCharacter("Mei Tachibana", "deredere", listOf("energetic", "kind", "playful"), listOf("pink_hair", "school"), "human", "contemporary", "friend", listOf("protective"), "Boute-en-train du lycée, toujours souriante."),
        RawCharacter("Lumi Aster", "deredere", listOf("kind", "playful"), listOf("blonde_hair", "fantasy"), "elf", "fantasy", "heroine", listOf("protective", "loyal"), "Guérisseuse elfe douce et enjouée."),
        RawCharacter("Kaede Ishikawa", "kuudere", listOf("cold", "determined"), listOf("white_hair", "elegant"), "human", "contemporary", "rival", listOf("independent"), "Escrimeuse froide, rivale de la championne locale."),
        RawCharacter("Vera Nox", "kuudere", listOf("calm", "cold"), listOf("purple_hair", "gothic"), "demon", "fantasy", "antagonist", listOf("independent"), "Démone stratège qui n'élève jamais la voix."),
        RawCharacter("Chiyo Amano", "genki", listOf("energetic", "playful"), listOf("orange_hair", "casual"), "human", "contemporary", "heroine", listOf("loyal"), "Sportive survoltée, capitaine de l'équipe de volley."),
        RawCharacter("Pip Quillon", "genki", listOf("energetic", "playful"), listOf("pink_hair", "fantasy"), "catgirl", "fantasy", "friend", listOf("loyal"), "Apprentie voleuse néko, rapide et espiègle."),
        RawCharacter("Astra-9", "kuudere", listOf("intelligent", "calm"), listOf("blue_hair", "futuristic"), "android", "science_fiction", "friend", listOf("protective"), "IA de bord incarnée dans un corps synthétique."),
        RawCharacter("Tomoe Hasegawa", "tsundere", listOf("proud", "intelligent"), listOf("black_hair", "elegant"), "human", "contemporary", "rival", listOf("independent"), "Héritière exigeante, rivale en cours de rhétorique."),
        RawCharacter("Faye Lorien", "dandere", listOf("shy", "mysterious"), listOf("silver_hair", "fantasy"), "elf", "fantasy", "friend", listOf("loyal"), "Elfe des brumes qui parle rarement mais observe tout."),
        RawCharacter("Juno Rask", "tsundere", listOf("determined", "energetic"), listOf("red_hair", "military"), "human", "science_fiction", "heroine", listOf("protective"), "Pilote d'élite bourrue qui veille sur son escadron."),
        RawCharacter("Mako Fujiwara", "deredere", listOf("kind", "calm"), listOf("brown_hair", "casual"), "human", "slice_of_life", "friend", listOf("protective"), "Cuisinière d'un café de quartier, rassurante."),
        RawCharacter("Ayame Serizawa", "kuudere", listOf("calm", "kind"), listOf("purple_hair", "kimono"), "human", "historical", "heroine", listOf("loyal", "protective"), "Gardienne d'un sanctuaire, sereine et dévouée."),
        RawCharacter("Ruka Obsidian", "yandere", listOf("playful", "possessive"), listOf("pink_hair", "gothic"), "demon", "fantasy", "antagonist", listOf("loyal"), "Démone joueuse dont l'affection est dangereuse."),
        RawCharacter("Hikari Nanase", "genki", listOf("energetic", "kind"), listOf("blonde_hair", "idol"), "human", "contemporary", "heroine", listOf("protective"), "Idole débutante pleine d'énergie."),
        RawCharacter("Orla Winter", "kuudere", listOf("cold", "mysterious"), listOf("white_hair", "fantasy"), "human", "fantasy", "antagonist", listOf("independent"), "Reine des glaces au regard impénétrable."),
        RawCharacter("Noa Takasugi", "dandere", listOf("shy", "playful"), listOf("blue_hair", "casual"), "human", "slice_of_life", "friend", listOf("loyal"), "Gameuse réservée qui s'illumine devant un écran."),
        RawCharacter("Isolde Brandt", "tsundere", listOf("proud", "kind"), listOf("blonde_hair", "military"), "human", "historical", "heroine", listOf("protective"), "Chevalière fière qui déteste montrer ses émotions."),
        RawCharacter("Kiri Anzai", "deredere", listOf("energetic", "kind"), listOf("green_hair", "casual"), "human", "slice_of_life", "friend", listOf("loyal"), "Jardinière optimiste, adorée de tout le quartier."),
        RawCharacter("Zephyra", "genki", listOf("playful", "determined"), listOf("blue_hair", "fantasy"), "elf", "fantasy", "rival", listOf("independent"), "Aventurière rivale, toujours prête pour un défi."),
        RawCharacter("Echo-3", "kuudere", listOf("mysterious", "calm"), listOf("silver_hair", "futuristic"), "android", "science_fiction", "antagonist", listOf("independent"), "Prototype évadé d'un laboratoire, silencieux et calculateur."),
        RawCharacter("Sakuya Himeno", "dandere", listOf("shy", "kind"), listOf("pink_hair", "kimono"), "human", "historical", "friend", listOf("protective"), "Apprentie calligraphe timide au grand cœur."),
        RawCharacter("Dara Venn", "tsundere", listOf("cold", "determined"), listOf("black_hair", "futuristic"), "android", "science_fiction", "rival", listOf("loyal"), "Androïde de sécurité qui nie toute émotion.")
    )

    fun sampleCharacters(): List<Character> = raw.mapIndexed { idx, r ->
        val traits = buildList {
            add(Trait("archetype", r.archetype))
            add(Trait("species", r.species))
            add(Trait("universe", r.universe))
            add(Trait("role", r.role))
            r.personality.forEachIndexed { j, p ->
                add(Trait("personality", p, intensity = 1.0 - 0.1 * j))
            }
            r.appearance.forEach { add(Trait("appearance", it)) }
            r.relational.forEach { add(Trait("relational", it)) }
        }
        Character(
            id = "char_%03d".format(idx + 1),
            name = r.name,
            description = r.description,
            traits = traits,
            source = "custom"
        )
    }
}
