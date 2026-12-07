package com.arthurbernardo.launcherrav4.ui

import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * O Compose interpreta errado um "m" relativo logo depois de "z" (parte do ponto errado).
 * Os ícones do protótipo usam muito isso ("...zm6 0h4..."), então trocamos por "M" absoluto.
 */
private fun corrigirMovimentos(nos: List<PathNode>): List<PathNode> {
    var inicioX = 0f; var inicioY = 0f
    var depoisDeFechar = false
    return nos.map { n ->
        val novo = when {
            n is PathNode.MoveTo -> { inicioX = n.x; inicioY = n.y; n }
            n is PathNode.RelativeMoveTo && depoisDeFechar -> {
                inicioX += n.dx; inicioY += n.dy; PathNode.MoveTo(inicioX, inicioY)
            }
            else -> n
        }
        depoisDeFechar = n is PathNode.Close
        novo
    }
}

/** Ícones copiados do protótipo (mesmos caminhos SVG, grade 24x24). */
object Icones {
    private fun icone(nome: String, d: String, furos: Boolean = false) =
        ImageVector.Builder(nome, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = corrigirMovimentos(PathParser().parsePathString(d).toNodes()),
            pathFillType = if (furos) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black),
        ).build()

    val carro = icone("carro", "M18.9 6a1.5 1.5 0 0 0-1.4-1h-11a1.5 1.5 0 0 0-1.4 1L3 12v8c0 .6.4 1 1 1h1c.6 0 1-.4 1-1v-1h12v1c0 .6.4 1 1 1h1c.6 0 1-.4 1-1v-8zM6.5 16a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3m11 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3M5 11l1.5-4.5h11L19 11z", furos = true)
    val apagar = icone("apagar", "M22 5H8l-6 7 6 7h14zm-4.6 10.6L16 17l-3-3-3 3-1.4-1.4 3-3-3-3L10 7l3 3 3-3 1.4 1.4-3 3z", furos = true)
    val contatos = icone("contatos", "M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8m0 2c-3.3 0-8 1.7-8 5v1h16v-1c0-3.3-4.7-5-8-5")
    val relogio = icone("relogio", "M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20m1 10.4 3.5 2.1-.8 1.3L11 13V7h2z")
    val estrela = icone("estrela", "m12 2 3 6.6 7 .7-5.3 4.8 1.6 7L12 17.5 5.7 21l1.6-7L2 9.3l7-.7z")
    val capo = icone("capo", "M4 9 9.5 3.5 11 5 6.8 9.2H19l1 4v6a1 1 0 0 1-1 1h-1a1 1 0 0 1-1-1v-1H7v1a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-6zm3 8a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3m10 0a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3", furos = true)
    val inicio = icone("inicio", "M12 3 2 11h3v9h5v-6h4v6h5v-9h3z")
    val mapa = icone("mapa", "M12 2 4.5 20.3l.7.7L12 18l6.8 3 .7-.7z")
    val musica = icone("musica", "M12 3v10.6A4 4 0 1 0 14 17V7h4V3z")
    val telefone = icone("telefone", "M6.6 10.8a15 15 0 0 0 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1A17 17 0 0 1 3 4c0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z")
    val radio = icone("radio", "M3 8 17 3l.7 1.9L8.6 8H20a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1zm4 4a3 3 0 1 0 0 6 3 3 0 0 0 0-6m7 1v2h5v-2zm0 3v2h5v-2z", furos = true)
    val apps = icone("apps", "M4 4h4v4H4zm6 0h4v4h-4zm6 0h4v4h-4zM4 10h4v4H4zm6 0h4v4h-4zm6 0h4v4h-4zM4 16h4v4H4zm6 0h4v4h-4zm6 0h4v4h-4z")
    val ajustes = icone("ajustes", "M18.4 13a7.6 7.6 0 0 0 0-2l2.1-1.6-2-3.5-2.5 1a7 7 0 0 0-1.7-1L14 3h-4l-.4 2.6a7 7 0 0 0-1.7 1l-2.5-1-2 3.5L5.6 11a7.6 7.6 0 0 0 0 2l-2.2 1.6 2 3.5 2.5-1a7 7 0 0 0 1.7 1L10 21h4l.4-2.6a7 7 0 0 0 1.7-1l2.5 1 2-3.5zM12 15.5a3.5 3.5 0 1 1 0-7 3.5 3.5 0 0 1 0 7", furos = true)
    val projecao = icone("projecao", "M3 5c0-1.1.9-2 2-2h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2h-6v2h3v2H8v-2h3v-2H5a2 2 0 0 1-2-2zm2 0v10h14V5zm3 2h3v3H8zm5 0h3v3h-3zm-5 4h3v2H8zm5 0h3v2h-3z")
    val play = icone("play", "M7 4v16l13-8z")
    val pausa = icone("pausa", "M6 4h4v16H6zm8 0h4v16h-4z")
    val proxima = icone("proxima", "M5 5v14l10-7zm11 0h3v14h-3z")
    val anterior = icone("anterior", "M19 5v14L9 12zM5 5h3v14H5z")
    val menos = icone("menos", "M5 11h14v2H5z")
    val mais = icone("mais", "M11 5h2v6h6v2h-6v6h-2v-6H5v-2h6z")
    val temp = icone("temp", "M14 14.8V5a2 2 0 0 0-4 0v9.8a4 4 0 1 0 4 0")
    val ventilador = icone("ventilador", "M12 11a1 1 0 1 0 0 2 1 1 0 0 0 0-2m.5-9C17 2 17.1 5.6 14.7 6.8c-1 .5-1.4 1.4-1.6 2.3.5.2.9.5 1.2.9 3.7-2 7.7-1.2 7.7 2.5 0 4.5-3.6 4.6-4.8 2.2-.5-1-1.4-1.4-2.3-1.6-.2.5-.5.9-.9 1.2 2 3.7 1.2 7.7-2.5 7.7-4.5 0-4.6-3.6-2.2-4.8 1-.5 1.4-1.4 1.6-2.3-.5-.2-.9-.5-1.2-.9-3.7 2-7.7 1.2-7.7-2.5 0-4.5 3.6-4.6 4.8-2.2.5 1 1.4 1.4 2.3 1.6.2-.5.5-.9.9-1.2C8 5.5 8.8 2 12.5 2")
    val combustivel = icone("combustivel", "m19.8 7.2-3.5-3.5-1.1 1.1 2 2A2.5 2.5 0 0 0 18.5 11v7a1 1 0 0 1-2 0v-4.5c0-1.1-.9-2-2-2H14V5a2 2 0 0 0-2-2H6a2 2 0 0 0-2 2v16h10v-8h1.5v5a2.5 2.5 0 0 0 5 0V8.5c0-.5-.2-1-.7-1.3M12 10H6V5h6z")
    val porta = icone("porta", "M19 19V5a2 2 0 0 0-2-2H7a2 2 0 0 0-2 2v14H3v2h18v-2zm-4-6h-2v-2h2z")
    val bateria = icone("bateria", "M4 7h16v12H4zm3-3h3v3H7zm7 0h3v3h-3zM7 12h4v2H7zm7-1h2v1h1v2h-1v1h-2v-1h-1v-2h1z")
    val lock4 = icone("lock4", "M7 3h2v4h6V3h2v4a2 2 0 0 1-2 2h-2v6h2a2 2 0 0 1 2 2v4h-2v-4H9v4H7v-4a2 2 0 0 1 2-2h2V9H9a2 2 0 0 1-2-2z")
    val bluetooth = icone("bluetooth", "M17.7 7.7 12 2h-1v7.6L6.4 5 5 6.4l5.6 5.6L5 17.6 6.4 19l4.6-4.6V22h1l5.7-5.7-4.3-4.3zM13 5.8l1.9 1.9L13 9.6zm1.9 10.5L13 18.2v-3.8z")
}
