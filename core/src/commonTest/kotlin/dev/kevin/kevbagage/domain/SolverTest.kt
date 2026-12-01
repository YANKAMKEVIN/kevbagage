package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.COOP
import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.TWO_ELLS
import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.solver.Solver
import dev.kevin.kevbagage.domain.solver.Step
import dev.kevin.kevbagage.domain.solver.Verdict
import dev.kevin.kevbagage.piece
import dev.kevin.kevbagage.place
import dev.kevin.kevbagage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    @Test
    fun `le solveur trouve un chargement complet et il se rejoue`() {
        val solution = Solver.solve(Rules.initial(LOADED))
        assertEquals(Verdict.WINNABLE, solution.verdict)
        assertEquals(setOf(Step(0, Placement(0, 0, 0)), Step(1, Placement(0, 2, 2)), Step(2, Placement(0, 2, 3))), solution.steps.toSet())
        assertTrue(solution.nodes > 0)
        val won = solution.steps.fold(Rules.initial(LOADED)) { s, step -> s.play(place(step.pieceId, step.at.rot, step.at.x, step.at.y)) }
        assertEquals(Status.WON, won.status)
    }

    @Test
    fun `une position sans issue est reconnue`() {
        // Le poulet posé en bas : les deux valises restent, mais la fenêtre est perdue pour personne...
        // ...ici c'est le recoin du haut qui ne se remplit plus qu'avec des valises : encore gagnable.
        val s = Rules.initial(COOP).play(place(1, 1, 2, 1))
        assertEquals(Verdict.WINNABLE, Solver.solve(s).verdict)
        // Les deux valises debout en haut à gauche et à droite : le poulet n'a plus de fenêtre.
        val dead = Rules.initial(COOP).play(place(1, 1, 2, 1), place(2, 1, 3, 1))
        assertEquals(Verdict.DEAD, Solver.solve(dead).verdict)
        assertEquals(0, Solver.count(dead, 10))
    }

    @Test
    fun `positions finies et budget epuise`() {
        val won = Rules.initial(TWO_ELLS).play(place(0, 0, 2, 1), place(1, 2, 3, 1))
        assertEquals(Verdict.WINNABLE, Solver.solve(won).verdict)
        assertEquals(1, Solver.count(won, 5))
        val lost = Rules.initial(LOADED).play(place(1, 0, 0, 0))
        assertEquals(Verdict.DEAD, Solver.solve(lost).verdict)
        assertEquals(0, Solver.count(lost, 5))
        val big = Level(Board.of("CCCCCCCC", "CCCCCCCC", "CCCCCCCC", "CCCCCCCC"), List(16) { piece(it, Kind.VALISE, "##") })
        assertEquals(Verdict.UNKNOWN, Solver.solve(Rules.initial(big), budget = 3).verdict)
        assertNull(Solver.count(Rules.initial(big), 100_000, budget = 3))
    }

    @Test
    fun `les bagages identiques ne comptent qu'une fois`() {
        // Deux valises dans un coffre de 2 x 2 : deux chargements (couchées ou debout), pas quatre.
        val twins = Level(Board.of("CC", "CC"), listOf(piece(0, Kind.VALISE, "##"), piece(1, Kind.VALISE, "##")))
        assertEquals(2, Solver.count(Rules.initial(twins), 10))
        // Une valise et un carton de même forme se distinguent : quatre chargements.
        val pair = Level(Board.of("CC", "CC"), listOf(piece(0, Kind.VALISE, "##"), piece(1, Kind.CARTON, "##")))
        assertEquals(4, Solver.count(Rules.initial(pair), 10))
        assertEquals(3, Solver.count(Rules.initial(pair), 3))
    }
}
