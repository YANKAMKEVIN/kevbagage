package dev.kevin.kevbagage

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.GameState
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Piece
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Progress
import dev.kevin.kevbagage.domain.model.Shape
import dev.kevin.kevbagage.domain.repository.ProgressRepository
import dev.kevin.kevbagage.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

fun piece(
    id: Int,
    kind: Kind,
    vararg rows: String,
    startRot: Int = 0,
) = Piece(id, Shape.parse(*rows), kind, startRot)

/** Coffre de 3 x 2 sous le toit : une natte et une valise en long, ou deux sacs en L. */
val SMALL_TRUNK = Board.of(".....", "..WWW", "..CCC")

/** Deux sacs en L qui remplissent le coffre ; le second doit faire un demi-tour. */
val TWO_ELLS =
    Level(SMALL_TRUNK, listOf(piece(0, Kind.SAC, "##", "#."), piece(1, Kind.BANANES, "##", "#.")))

/**
 * Taxi complet : galerie de 4, coffre de 3 x 2 (fenêtre en haut). Une natte de 4 (seule la galerie la
 * prend), un fragile en long (sous le toit du coffre), un bidon en long (sur le plancher).
 */
val LOADED =
    Level(
        Board.of("GGGG.", ".....", "..WWW", "..CCC"),
        listOf(
            piece(0, Kind.NATTE, "####"),
            piece(1, Kind.FRAGILE, "###"),
            piece(2, Kind.BIDON, "###", startRot = 1),
        ),
    )

/** Un poulet (domino) et deux valises dans un coffre de 2 x 3 à fenêtre en haut. */
val COOP =
    Level(
        Board.of("....", "..WW", "..CC", "..CC"),
        listOf(piece(0, Kind.POULET, "##"), piece(1, Kind.VALISE, "##"), piece(2, Kind.VALISE, "##")),
    )

fun place(
    id: Int,
    rot: Int,
    x: Int,
    y: Int,
) = Move.Place(id, Placement(rot, x, y))

fun GameState.play(vararg moves: Move): GameState = moves.fold(this) { s, m -> (Rules.play(s, m) as MoveResult.Moved).state }
