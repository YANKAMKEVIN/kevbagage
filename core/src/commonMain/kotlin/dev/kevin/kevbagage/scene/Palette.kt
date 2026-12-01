package dev.kevin.kevbagage.scene

import dev.kevin.kevbagage.domain.model.Kind
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Palette du jeu, en ARGB, vérifiée ici (contrastes et daltonismes) et reprise telle quelle par l'écran.
 * Fond crème et texte brun ; une seule couleur d'action, le bleu indigo, qu'aucun bagage n'utilise.
 * Chaque allure de bagage a sa teinte ; celles qui portent une contrainte ont en plus leur symbole.
 */
object Palette {
    const val CREAM = 0xFFFBF0DAL
    const val CREAM_DEEP = 0xFFF0DCB6L
    const val LINE = 0xFFD6BA8CL
    const val PAPER = 0xFFFFFAF0L
    const val INK = 0xFF3B2314L
    const val INK_SOFT = 0xFF664532L
    const val ACTION = 0xFF3557D0L
    const val ACTION_LIGHT = 0xFF6383F0L
    const val ACTION_DEEP = 0xFF22398FL
    const val SUN = 0xFFFFC23AL
    const val SUN_DEEP = 0xFFD98A0BL
    const val DANGER = 0xFFD2412EL
    const val WHITE = 0xFFFFFFFFL

    /** Le taxi : caisse crème, bande verte, intérieur du coffre brun sombre, vitres claires. */
    const val CAR = 0xFFF3E7CDL
    const val CAR_DARK = 0xFFC9B48DL
    const val STRIPE = 0xFF2E8A57L
    const val HOLD = 0xFF5A3D2BL
    const val HOLD_LINE = 0xFF765440L
    const val GLASS = 0xFFA9D8EAL
    const val TYRE = 0xFF2B211BL
    const val RACK = 0xFF7A6250L
    const val ROAD = 0xFFD9C29AL

    /** Couleur principale de chaque allure de bagage. */
    fun kind(kind: Kind): Long =
        when (kind) {
            Kind.VALISE -> 0xFF9E3B26L
            Kind.SAC -> 0xFFC23C86L
            Kind.BANANES -> 0xFF6FA82AL
            Kind.NATTE -> 0xFFE2B54EL
            Kind.CARTON -> 0xFFB58456L
            Kind.FRAGILE -> 0xFF6CC7F0L
            Kind.POULET -> 0xFFF0782AL
            Kind.BIDON -> 0xFFFFE03AL
        }

    /** Nuance sombre (contour, symbole) : la couleur assombrie de moitié. */
    fun dark(argb: Long): Long {
        val r = ((argb shr RED) and BYTE) / 2
        val g = ((argb shr GREEN) and BYTE) / 2
        val b = (argb and BYTE) / 2
        return OPAQUE or (r shl RED) or (g shl GREEN) or b
    }

    private const val RED = 16
    private const val GREEN = 8
    private const val BYTE = 0xFFL
    private const val OPAQUE = 0xFF000000L
}

/**
 * Calculs de couleur pour les tests de lisibilité : contraste WCAG, et simulation des daltonismes
 * (Machado, 2009) suivie d'un écart ΔE 1976 dans l'espace Lab.
 */
object ColorMath {
    private fun channel(
        argb: Long,
        shift: Int,
    ): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    fun linear(argb: Long): DoubleArray = doubleArrayOf(channel(argb, 16), channel(argb, 8), channel(argb, 0))

    fun luminance(argb: Long): Double = linear(argb).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /** Écart perçu entre [a] et [b] pour la vision [vision]. */
    fun deltaE(
        a: Long,
        b: Long,
        vision: Vision = Vision.NORMAL,
    ): Double {
        val la = lab(simulate(a, vision))
        val lb = lab(simulate(b, vision))
        return sqrt((0..2).sumOf { (la[it] - lb[it]).pow(2) })
    }

    private fun simulate(
        argb: Long,
        vision: Vision,
    ): DoubleArray {
        val v = linear(argb)
        val m = vision.matrix
        return DoubleArray(3) { r -> (m[r * 3] * v[0] + m[r * 3 + 1] * v[1] + m[r * 3 + 2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    /** Visions simulées : courante et les trois daltonismes complets. */
    enum class Vision(
        val matrix: DoubleArray,
    ) {
        NORMAL(doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)),
        PROTAN(doubleArrayOf(0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998)),
        DEUTAN(doubleArrayOf(0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.011820, 0.042940, 0.968881)),
        TRITAN(doubleArrayOf(1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.303900)),
    }
}
