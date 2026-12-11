package pt.joao.ligarrapido.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Ícones próprios, desenhados a traço numa grelha de 24 (os mesmos do design). */
object Icones {
    val Telefone by lazy { icone("M5 3h3.5l2 5-2.5 1.5a11 11 0 0 0 6.5 6.5L16 13.5l5 2V19a2 2 0 0 1-2 2A16 16 0 0 1 3 5a2 2 0 0 1 2-2z") }
    val Mensagem by lazy { icone("M20 15a2 2 0 0 1-2 2H8l-4 4V6a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2z") }
    val Info by lazy { icone(circulo(12f, 12f, 9f), "M12 16v-5M12 8h.01") }
    val Pesquisar by lazy { icone(circulo(11f, 11f, 7.5f), "m20.5 20.5-4.2-4.2") }
    val Mais by lazy { cheio(circulo(12f, 5f, 1.8f), circulo(12f, 12f, 1.8f), circulo(12f, 19f, 1.8f)) }
    val Teclado by lazy {
        cheio(
            *listOf(5f, 11f, 17f).flatMap { y -> listOf(6f, 12f, 18f).map { x -> circulo(x, y, 1.7f) } }.toTypedArray(),
            circulo(12f, 22f, 1.7f),
        )
    }
    val Relogio by lazy { icone(circulo(12f, 12f, 9f), "M12 7v5l3.5 2") }
    val Pessoa by lazy { icone(circulo(12f, 8f, 4f), "M4.5 20.5a7.5 7.5 0 0 1 15 0") }
    val PessoaMais by lazy { icone(circulo(10f, 8f, 4f), "M3 20.5a7 7 0 0 1 14 0M19.5 8v6M16.5 11h6") }
    val Adicionar by lazy { icone("M12 5v14M5 12h14") }
    val Apagar by lazy { icone("M21 5H9l-6 7 6 7h12a1 1 0 0 0 1-1V6a1 1 0 0 0-1-1z", "m16 9-5 6M11 9l5 6") }
    val Entrada by lazy { icone("M17 7 7 17M16 17H7V8", largura = 2.4f) }
    val Saida by lazy { icone("M7 17 17 7M8 7h9v9", largura = 2.4f) }
    val Rejeitada by lazy { icone("M7 7l10 10M17 7 7 17", largura = 2.4f) }
    val Bloqueada by lazy { icone(circulo(12f, 12f, 8.5f), "M6 6l12 12", largura = 2.2f) }
    val CorreioVoz by lazy { icone(circulo(6.5f, 12f, 3.5f), circulo(17.5f, 12f, 3.5f), "M6.5 15.5h11", largura = 2.2f) }
    val SetaDireita by lazy { icone("M5 12h14M13 6l6 6-6 6", largura = 2.4f) }
    val SetaEsquerda by lazy { icone("M19 12H5M11 6l-6 6 6 6", largura = 2.4f) }
    val Voltar by lazy { icone("M19 12H5M11 6l-6 6 6 6") }
    val Fechar by lazy { icone("M6 6l12 12M18 6 6 18") }
    val Ponto by lazy { icone(circulo(12f, 12f, 3f), largura = 2.2f) }
    val Copiar by lazy { icone("M9 9h11v11H9z", "M5 15H4V4h11v1") }
    val Sim by lazy { icone("M7 3h7.5L19 7.5V21H7z", "M10 12h6v5h-6z", largura = 1.8f) }
    val Definicoes by lazy {
        icone(circulo(12f, 12f, 3f), "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1")
    }
    val Escudo by lazy { icone("M12 3l7 3v5c0 4.5-3 8.3-7 10-4-1.7-7-5.5-7-10V6z", "M9 12l2 2 4-4") }

    private fun circulo(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun icone(vararg tracos: String, largura: Float = 2f): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply {
                tracos.forEach {
                    addPath(
                        pathData = addPathNodes(it),
                        fill = null,
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = largura,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()

    private fun cheio(vararg formas: String): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply { formas.forEach { addPath(pathData = addPathNodes(it), fill = SolidColor(Color.Black)) } }
            .build()
}
