package dev.kevin.kevbagage.domain.campaign

import dev.kevin.kevbagage.domain.generator.Bodies
import dev.kevin.kevbagage.domain.generator.GenParams
import dev.kevin.kevbagage.domain.generator.LevelGenerator
import dev.kevin.kevbagage.domain.model.Level

/** Une nouveauté de la route, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    FRAGILE(11),
    POULET(21),
    LOURD(31),
    MALLES(41),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson(
    val level: Int,
) {
    DRAG(1),
    ROTATE(2),
    UNDO(3),
    GALERIE(4),
    FRAGILE(Feature.FRAGILE.level),
    POULET(Feature.POULET.level),
    LOURD(Feature.LOURD.level),
    MALLES(Feature.MALLES.level),
    ;

    /** La leçon se montre en jouant : une main fantôme guide le geste. */
    val guided: Boolean get() = this == DRAG || this == ROTATE || this == GALERIE
}

/**
 * La route : 60 niveaux en 6 étapes de 10, générés puis figés dans [CampaignData] (les quatre premiers
 * sont faits main et apprennent les gestes). Après le niveau 60, la route continue sans fin avec des
 * niveaux générés à la volée (hors du fil principal, voir le contrôleur de partie) : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    private val frozen: List<Level> by lazy { CampaignData.LEVELS.map(LevelCodec::decode) }

    /** Vrai si le niveau est figé (disponible tout de suite) ; sinon il faut le générer. */
    fun isFrozen(number: Int): Boolean = number in 1..LEVELS

    /** Un niveau figé de la route. */
    fun level(number: Int): Level {
        require(isFrozen(number)) { "Le niveau $number n'est pas figé" }
        return frozen[number - 1]
    }

    /**
     * Un niveau au-delà de la route, généré (calcul de quelques millisecondes, borné). Si la génération
     * échoue, on reprend un niveau figé de la dernière étape : il y a toujours un niveau à jouer.
     */
    fun endless(number: Int): Level {
        require(number > LEVELS) { "Le niveau $number est figé" }
        return LevelGenerator.generate(params(number), seed(number)) ?: level(LEVELS - STAGE + 1 + number % STAGE)
    }

    /** Le niveau [number], figé ou généré. */
    fun any(number: Int): Level = if (isFrozen(number)) level(number) else endless(number)

    fun lesson(number: Int): Lesson? = Lesson.entries.firstOrNull { it.level == number }

    /** Étape (0..5) du niveau ; au-delà de la route, la dernière. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque étape. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = number * SEED_SPAN

    /** Paramètres du générateur : le taxi grandit d'étape en étape, les niveaux corsés ont une contrainte de plus. */
    fun params(number: Int): GenParams {
        val hard = isHard(number) || number > LEVELS && number % 2 == 0
        val extra = if (hard) 1 else 0
        return when (stage(number)) {
            0 -> GenParams(Bodies.SMALL, 2, 3, turned = number > 5)
            1 -> GenParams(Bodies.MEDIUM, 2, 4, fragile = 1 + extra)
            2 -> GenParams(Bodies.TALL, 2, 4, fragile = extra, poulet = 1)
            3 -> GenParams(Bodies.LONG, 3, 4, fragile = extra, poulet = 1, lourd = 1)
            4 -> GenParams(Bodies.LARGE, 3, 5, fragile = 1, poulet = extra, lourd = 1)
            else -> GenParams(Bodies.HUGE, 3, 5, fragile = 1, poulet = 1, lourd = 1 + extra)
        }
    }

    /** Écart entre les graines de deux niveaux : l'outil qui fige la route essaie les graines de cette plage. */
    const val SEED_SPAN = 1_000L
}
