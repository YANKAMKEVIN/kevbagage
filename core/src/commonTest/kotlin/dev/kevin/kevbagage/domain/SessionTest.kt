package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.COOP
import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.TWO_ELLS
import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.domain.session.GameSession
import dev.kevin.kevbagage.domain.session.Hint
import dev.kevin.kevbagage.domain.session.HintReason
import dev.kevin.kevbagage.domain.session.Hints
import dev.kevin.kevbagage.domain.session.SavedRun
import dev.kevin.kevbagage.piece
import dev.kevin.kevbagage.place
import dev.kevin.kevbagage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `poser annuler et recommencer - l'aide est comptee`() {
        val s = GameSession(TWO_ELLS)
        assertFalse(s.canUndo)
        assertIs<MoveResult.Moved>(s.place(0, Placement(0, 2, 1)))
        assertTrue(s.canUndo)
        assertTrue(s.undo())
        assertEquals(1, s.undos)
        assertFalse(s.undo())
        s.place(0, Placement(0, 2, 1))
        s.place(1, Placement(2, 3, 1))
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
        assertEquals(2, s.stars())
        s.restart()
        assertEquals(0, s.undos)
        assertEquals(0, s.state.placed.count { it != null })
        assertEquals(3, s.stars())
        s.useHint()
        s.restart()
        assertEquals(1, s.stars())
    }

    @Test
    fun `tourner sur le trottoir n'est pas un coup`() {
        val s = GameSession(LOADED)
        assertEquals(listOf(0, 0, 1), s.rotations)
        assertTrue(s.rotate(2))
        assertTrue(s.rotate(2))
        assertTrue(s.rotate(2))
        assertEquals(0, s.rotations[2])
        assertFalse(s.canUndo)
        s.place(1, Placement(0, 2, 2))
        assertFalse(s.rotate(1))
        assertFalse(s.rotate(7))
        s.remove(1)
        assertEquals(0, s.rotations[1])
        s.restart()
        assertEquals(1, s.rotations[2])
    }

    @Test
    fun `la partie se sauvegarde coup par coup et reprend`() {
        val s = GameSession(LOADED)
        s.place(2, Placement(2, 2, 3))
        s.place(1, Placement(0, 2, 2))
        s.remove(1)
        s.useHint()
        val saved = s.snapshot()
        assertEquals(3, saved.moves.size)
        assertEquals(1, saved.hints)
        val again = GameSession(LOADED, saved)
        assertEquals(s.state, again.state)
        assertEquals(2, again.rotations[2])
        assertEquals(listOf(2), again.recent())
        assertEquals(1, again.stars())
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier coup impossible`() {
        val again = GameSession(LOADED, SavedRun(listOf(place(2, 0, 2, 3).encode(), place(1, 0, 2, 3).encode(), 5)))
        assertEquals(1, again.state.placed.count { it != null })
        val garbage = GameSession(LOADED, SavedRun(listOf(-999)))
        assertEquals(0, garbage.moves.size)
    }

    @Test
    fun `l'indice montre un bagage et sa place et dit pourquoi`() {
        val s = GameSession(LOADED)
        val hint = assertIs<Hint.Place>(s.hint())
        assertEquals(1, s.hints)
        // La natte n'a que la galerie, le fragile que le haut du coffre : une seule place, dit l'indice.
        assertEquals(HintReason.ONLY_FIT, hint.reason)
        assertTrue(
            hint ==
                Hint.Place(
                    0,
                    Placement(0, 0, 0),
                    HintReason.ONLY_FIT,
                ) || hint == Hint.Place(1, Placement(0, 2, 2), HintReason.ONLY_FIT),
        )
        s.place(0, Placement(0, 0, 0))
        val next = assertIs<Hint.Place>(Hints.hintFor(s.state))
        assertTrue(next.pieceId in 1..2)
    }

    @Test
    fun `les raisons de l'indice suivent le bagage propose`() {
        val rule = Level(Board.of("WCCW"), listOf(piece(0, Kind.POULET, "##"), piece(1, Kind.VALISE, "##")))
        assertEquals(Hint.Place(0, Placement(0, 0, 0), HintReason.RULE), Hints.hintFor(Rules.initial(rule)))
        assertEquals(HintReason.BIGGEST, assertIs<Hint.Place>(Hints.hintFor(Rules.initial(TWO_ELLS))).reason)
        val small =
            Level(Board.of("CCCC", "CCCC"), listOf(piece(0, Kind.NATTE, "####"), piece(1, Kind.SAC, "#"), piece(2, Kind.VALISE, "###")))
        val afterNatte = Rules.initial(small).play(place(0, 0, 0, 0))
        assertEquals(Hint.Place(1, Placement(0, 0, 1), HintReason.TIGHT), Hints.hintFor(afterNatte))
    }

    @Test
    fun `dans une impasse l'indice dit quel bagage reprendre ou de recommencer`() {
        val dead = Rules.initial(COOP).play(place(1, 1, 2, 1), place(2, 1, 3, 1))
        assertEquals(Hint.Remove(2), Hints.hintFor(dead, recent = listOf(2, 1)))
        // Deux sacs posés aux deux fenêtres : reprendre l'un ne suffit pas, l'autre poulet reste sans fenêtre.
        val windows =
            Level(
                Board.of("WCCW"),
                listOf(piece(0, Kind.POULET, "#"), piece(1, Kind.POULET, "#"), piece(2, Kind.SAC, "#"), piece(3, Kind.SAC, "#")),
            )
        val stuck = Rules.initial(windows).play(place(2, 0, 0, 0), place(3, 0, 3, 0))
        assertEquals(Hint.Restart, Hints.hintFor(stuck))
        val won = Rules.initial(TWO_ELLS).play(place(0, 0, 2, 1), place(1, 2, 3, 1))
        assertEquals(Hint.None, Hints.hintFor(won))
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(LOADED), budget = 0))
    }
}
