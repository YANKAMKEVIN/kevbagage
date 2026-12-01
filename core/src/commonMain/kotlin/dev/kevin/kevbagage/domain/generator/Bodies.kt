package dev.kevin.kevbagage.domain.generator

import dev.kevin.kevbagage.domain.model.Board

/**
 * Silhouettes de taxi-brousse, du petit break de brousse au grand sept-places chargé jusqu'au ciel.
 * Galerie en haut, ligne de toit, puis l'habitacle (à gauche) et le coffre (à droite, fenêtre en haut).
 */
object Bodies {
    val SMALL: List<Board> =
        listOf(
            Board.of(".GGG.", ".....", "..WWW", "..CCC", "..CCC"),
            Board.of("GGGG.", ".....", "..WWW", "..CCC"),
            Board.of(".GGGG", ".....", "..WWW", "..CCC"),
        )

    val MEDIUM: List<Board> =
        listOf(
            Board.of("GGGGG.", "......", "..WWWW", "..CCCC", "..CCCC"),
            Board.of(".GGGGG", "......", "..WWW.", "..CCCC", "..CCCC"),
            Board.of(".GGGG.", "......", "..WWWW", "..CCCC", "..CCC."),
        )

    val TALL: List<Board> =
        listOf(
            Board.of("GGGGG.", ".GGGG.", "......", "..WWWW", "..CCCC", "..CCCC"),
            Board.of(".GGGGG", ".GGGG.", "......", "..WWW.", "..CCCC", "..CCCC"),
        )

    val LONG: List<Board> =
        listOf(
            Board.of(".GGGGG.", ".......", "..WWWWW", "..CCCCC", "..CCCCC", "..CCCC."),
            Board.of("GGGGGG.", ".......", "..WWWW.", "..CCCCC", "..CCCCC", "..CCCCC"),
        )

    val LARGE: List<Board> =
        listOf(
            Board.of("GGGGGG.", "GGGGGG.", ".......", "..WWWWW", "..CCCCC", "..CCCCC"),
            Board.of(".GGGGGG", ".GGGGG.", ".......", "..WWWW.", "..CCCCC", "..CCCCC", "..CCCC."),
        )

    val HUGE: List<Board> =
        listOf(
            Board.of("GGGGGGG", ".GGGGG.", ".......", "..WWWWW", "..CCCCC", "..CCCCC", "..CCCCC"),
            Board.of(".GGGGGG", "GGGGGG.", ".......", "..WWWW.", "..CCCCC", "..CCCCC", "..CCCCC"),
        )
}
