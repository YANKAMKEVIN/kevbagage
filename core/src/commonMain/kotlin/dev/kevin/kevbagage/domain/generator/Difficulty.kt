package dev.kevin.kevbagage.domain.generator

import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kit.random.Mulberry32

/**
 * Mesure de difficulté : part des parties gagnées par un joueur pressé qui remplit toujours le recoin
 * le plus serré avec un bagage pris au hasard parmi ceux qui y tiennent, sans jamais revenir en arrière.
 * Plus elle est basse, plus le chargement demande de réfléchir.
 */
object Difficulty {
    fun randomWinRate(
        level: Level,
        playouts: Int,
        seed: Long,
    ): Double {
        val rng = Mulberry32(seed)
        val index = level.index
        var wins = 0
        repeat(playouts) {
            var state = Rules.initial(level)
            while (state.status == Status.PLAYING) {
                val occupied = Rules.occupied(state)
                val choices =
                    level.board.cells
                        .map { level.board.bit(it.x, it.y) }
                        .filter { occupied and (1L shl it) == 0L }
                        .map { bit -> index.byCell[bit].filter { !state.isPlaced(it.pieceId) && it.mask and occupied == 0L } }
                val fewest = choices.minOf { it.size }
                val tight = choices.filter { it.size == fewest }
                val options = tight[rng.nextInt(tight.size)]
                if (options.isEmpty()) break
                val pick = options[rng.nextInt(options.size)]
                state = Rules.conclude(state.copy(placed = state.placed.toMutableList().also { it[pick.pieceId] = pick.at }))
            }
            if (state.status == Status.WON) wins++
        }
        return wins.toDouble() / playouts
    }
}
