package dev.kevin.kevbagage.domain.campaign

import dev.kevin.kevbagage.domain.model.Board
import dev.kevin.kevbagage.domain.model.Cell
import dev.kevin.kevbagage.domain.model.Kind
import dev.kevin.kevbagage.domain.model.Level
import dev.kevin.kevbagage.domain.model.Piece
import dev.kevin.kevbagage.domain.model.Shape

/**
 * Écriture compacte d'un niveau, pour figer la route dans le code :
 * `lignes du taxi séparées par /` `|` `bagages séparés par ;`, chaque bagage étant sa lettre d'allure,
 * sa rotation de départ, puis ses cases en paires de chiffres `xy`. Exemple : `..../..CC|V00010`.
 */
object LevelCodec {
    private val LETTERS: Map<Kind, Char> =
        mapOf(
            Kind.VALISE to 'V',
            Kind.SAC to 'S',
            Kind.BANANES to 'B',
            Kind.NATTE to 'N',
            Kind.CARTON to 'C',
            Kind.FRAGILE to 'F',
            Kind.POULET to 'P',
            Kind.BIDON to 'D',
        )

    fun encode(level: Level): String =
        level.board.rows.joinToString("/") + "|" +
            level.pieces.joinToString(";") { p ->
                "${LETTERS.getValue(p.kind)}${p.startRot}" + p.shape.cells.joinToString("") { "${it.x}${it.y}" }
            }

    fun decode(text: String): Level {
        val (rows, pieces) = text.split("|").also { require(it.size == 2) { "Niveau mal écrit" } }
        val board = Board(rows.split("/"))
        val list =
            pieces.split(";").mapIndexed { id, p ->
                require(p.length >= MIN_PIECE && (p.length - 2) % 2 == 0) { "Bagage mal écrit : $p" }
                val kind = LETTERS.entries.firstOrNull { it.value == p[0] }?.key ?: error("Allure inconnue : ${p[0]}")
                val cells = (2 until p.length step 2).map { Cell(p[it].digitToInt(), p[it + 1].digitToInt()) }
                Piece(id, Shape.of(cells), kind, p[1].digitToInt() % Shape.TURNS)
            }
        return Level(board, list)
    }

    private const val MIN_PIECE = 4
}
