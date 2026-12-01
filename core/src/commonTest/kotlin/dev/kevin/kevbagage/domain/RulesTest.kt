package dev.kevin.kevbagage.domain

import dev.kevin.kevbagage.COOP
import dev.kevin.kevbagage.LOADED
import dev.kevin.kevbagage.TWO_ELLS
import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Loss
import dev.kevin.kevbagage.domain.model.Move
import dev.kevin.kevbagage.domain.model.MoveResult
import dev.kevin.kevbagage.domain.model.Placement
import dev.kevin.kevbagage.domain.model.Refusal
import dev.kevin.kevbagage.domain.model.Status
import dev.kevin.kevbagage.domain.rules.Fit
import dev.kevin.kevbagage.domain.rules.Rules
import dev.kevin.kevbagage.piece
import dev.kevin.kevbagage.place
import dev.kevin.kevbagage.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val start = Rules.initial(LOADED)

    @Test
    fun `au depart tout attend sur le trottoir`() {
        assertEquals(Status.PLAYING, start.status)
        assertEquals(3, start.remaining)
        assertFalse(start.isPlaced(0))
        assertNull(start.pieceAt(0, 0))
        assertNull(start.pieceAt(0, 1))
        assertEquals(0L, Rules.occupied(start))
    }

    @Test
    fun `un bagage qui deborde ou chevauche est refuse`() {
        assertEquals(Refusal.OUT, Rules.refusal(start, 0, Placement(0, 1, 0)))
        assertEquals(Refusal.OUT, Rules.refusal(start, 0, Placement(0, -1, 0)))
        assertEquals(Refusal.OUT, Rules.refusal(start, 0, Placement(1, 0, 0)))
        val s = start.play(place(0, 0, 0, 0))
        assertEquals(Refusal.OVERLAP, Rules.refusal(s, 1, Placement(0, 0, 0)))
        assertEquals(MoveResult.Refused(1, Refusal.OVERLAP), Rules.play(s, place(1, 0, 1, 0)))
    }

    @Test
    fun `le fragile touche le toit partout`() {
        assertEquals(Refusal.FRAGILE, Rules.refusal(start, 1, Placement(0, 2, 3)))
        assertNull(Rules.refusal(start, 1, Placement(0, 2, 2)))
        // Sur la galerie, le ciel est au-dessus : ça tient aussi.
        assertNull(Rules.refusal(start, 1, Placement(0, 0, 0)))
        // Debout, sa case du bas a une case de coffre au-dessus d'elle qui est à lui : ça tient.
        val tall = Level(Board.of("..C", "..C"), listOf(piece(0, Kind.FRAGILE, "#", "#")))
        assertNull(Rules.refusal(Rules.initial(tall), 0, Placement(0, 2, 0)))
    }

    @Test
    fun `le bidon repose sur le plancher du coffre`() {
        assertEquals(Refusal.LOURD, Rules.refusal(start, 2, Placement(0, 2, 2)))
        assertEquals(Refusal.LOURD, Rules.refusal(start, 2, Placement(0, 0, 0)))
        assertNull(Rules.refusal(start, 2, Placement(0, 2, 3)))
        assertNull(Rules.refusal(start, 2, Placement(2, 2, 3)))
    }

    @Test
    fun `le poulet touche une fenetre`() {
        val s = Rules.initial(COOP)
        assertEquals(Refusal.POULET, Rules.refusal(s, 0, Placement(0, 2, 2)))
        assertNull(Rules.refusal(s, 0, Placement(1, 2, 1)))
        assertNull(Rules.refusal(s, 0, Placement(0, 2, 1)))
    }

    @Test
    fun `tout case - gagne et plus rien ne bouge`() {
        val won = start.play(place(2, 0, 2, 3), place(1, 0, 2, 2), place(0, 0, 0, 0))
        assertEquals(Status.WON, won.status)
        assertEquals(0, won.remaining)
        assertEquals(0, won.pieceAt(1, 0))
        assertEquals(1, won.pieceAt(4, 2))
        assertEquals(2, won.pieceAt(3, 3))
        assertEquals(MoveResult.Ignored, Rules.play(won, Move.Remove(0)))
        assertEquals(MoveResult.Ignored, Rules.play(won, place(0, 0, 0, 0)))
    }

    @Test
    fun `on reprend un bagage ou on le deplace`() {
        val s = Rules.initial(COOP).play(place(1, 0, 2, 2))
        val moved = assertIs<MoveResult.Moved>(Rules.play(s, place(1, 0, 2, 3))).state
        assertEquals(Placement(0, 2, 3), moved.placed[1])
        val back = moved.play(Move.Remove(1))
        assertFalse(back.isPlaced(1))
        assertEquals(MoveResult.Ignored, Rules.play(back, Move.Remove(1)))
        assertEquals(MoveResult.Ignored, Rules.play(back, Move.Remove(9)))
        assertEquals(MoveResult.Ignored, Rules.play(back, place(9, 0, 0, 0)))
    }

    @Test
    fun `un bagage qui ne trouve plus de place bloque la partie`() {
        // La natte de 4 ne tient que sur la galerie : y poser le fragile la condamne.
        val s = start.play(place(1, 0, 0, 0))
        assertEquals(Status.LOST, s.status)
        assertEquals(Loss.NoRoom(0), s.loss)
        // Bloqué, on ne pose plus rien de neuf, mais on peut reprendre ou déplacer.
        assertEquals(MoveResult.Ignored, Rules.play(s, place(2, 0, 2, 3)))
        val moved = assertIs<MoveResult.Moved>(Rules.play(s, place(1, 0, 2, 2))).state
        assertEquals(Status.PLAYING, moved.status)
        assertNull(moved.loss)
        assertEquals(Status.PLAYING, s.play(Move.Remove(1)).status)
    }

    @Test
    fun `un recoin trop petit pour les bagages restants bloque la partie`() {
        val level =
            Level(
                Board.of("CCCCCC", "C....."),
                listOf(piece(0, Kind.NATTE, "###"), piece(1, Kind.VALISE, "##"), piece(2, Kind.VALISE, "##")),
            )
        val s = Rules.initial(level).play(place(0, 0, 2, 0))
        assertEquals(Loss.Hole(listOf(Cell(5, 0))), s.loss)
        val holes = Rules.holes(level.board, Rules.occupied(s))
        assertEquals(listOf(3, 1), holes.map { it.size })
    }

    @Test
    fun `les cases d'une pose suivent sa rotation`() {
        val ell = TWO_ELLS.pieces[1]
        assertEquals(listOf(Cell(4, 1), Cell(3, 2), Cell(4, 2)), Fit.cells(ell, Placement(2, 3, 1)))
        assertEquals(Refusal.OUT, Fit.refusal(TWO_ELLS.board, ell, Placement(0, 0, 0)))
    }

    @Test
    fun `un coup tient dans un entier`() {
        val moves = listOf(place(0, 0, 0, 0), place(31, 3, 7, 7), place(5, 2, 3, 1), Move.Remove(0), Move.Remove(31))
        moves.forEach { assertEquals(it, Move.decode(it.encode())) }
        assertNull(Move.decode(-33))
        assertNull(Move.decode(Move.MAX_PIECES * Move.PIECE_STEP))
    }

    @Test
    fun `un niveau incoherent est signale`() {
        assertNull(Rules.validate(LOADED))
        val board = Board.of("CC")
        assertEquals("Cases et bagages ne correspondent pas", Rules.validate(Level(board, listOf(piece(0, Kind.SAC, "#")))))
        assertEquals("Nombre de bagages invalide", Rules.validate(Level(board, emptyList())))
        assertEquals("Identifiants de bagages désordonnés", Rules.validate(Level(board, listOf(piece(3, Kind.SAC, "##")))))
        assertEquals("Un bagage n'a aucune place possible", Rules.validate(Level(board, listOf(piece(0, Kind.POULET, "##")))))
        assertEquals("Taxi trop grand", Rules.validate(Level(Board.of("CCCCCCCCC"), listOf(piece(0, Kind.SAC, "#########")))))
        assertTrue(LOADED.tags.isNotEmpty())
    }
}
