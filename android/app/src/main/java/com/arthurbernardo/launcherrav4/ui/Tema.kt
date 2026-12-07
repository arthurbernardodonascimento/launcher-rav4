package com.arthurbernardo.launcherrav4.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cores dos temas do protótipo v4 (variáveis CSS de mesmo nome). */
data class Cores(
    val fundo: Color, val painel: Color, val painel2: Color, val linha: Color,
    val texto: Color, val apagado: Color, val destaque: Color, val destaque2: Color,
    val ok: Color, val aviso: Color, val perigo: Color,
    val prata: Color, val ponteiro: Color, val borda: Color,
    val arteA: Color, val arteB: Color,
    val lock: Color = Color(0xFFF59E0B),
    val claro: Boolean,
)

enum class Tema(val nome: String) { CLARO("Claro"), ESCURO("Escuro"), AUTO("Automático") }

/** Faróis acesos (lanterna, baixo ou alto) = noite. Sem o dado do farol, usa o relógio (18h às 6h). */
fun noite(farol: String?, hora: Int): Boolean =
    if (farol != null) farol != "off" else hora >= 18 || hora < 6

fun temaEfetivo(tema: Tema, farol: String?, hora: Int): Tema = when (tema) {
    Tema.AUTO -> if (noite(farol, hora)) Tema.ESCURO else Tema.CLARO
    else -> tema
}

val CoresClaro = Cores(
    fundo = Color(0xFFEEF1F4), painel = Color.White, painel2 = Color(0xFFF3F5F8), linha = Color(0xFFDDE2E8),
    texto = Color(0xFF11161C), apagado = Color(0xFF5D6875), destaque = Color(0xFF0088C7), destaque2 = Color(0xFF0AA5E8),
    ok = Color(0xFF0E9F6E), aviso = Color(0xFFFBBF24), perigo = Color(0xFFE11D48),
    prata = Color(0xFF4C5562), ponteiro = Color(0xFF11161C), borda = Color(0x0F000000),
    arteA = Color(0xFF9AA3AE), arteB = Color(0xFF3B424C), claro = true,
)

val CoresEscuro = Cores(
    fundo = Color(0xFF05070A), painel = Color(0xFF10141A), painel2 = Color(0xFF171C24), linha = Color(0xFF222934),
    texto = Color(0xFFF2F5F8), apagado = Color(0xFF8792A2), destaque = Color(0xFF00A8E8), destaque2 = Color(0xFF5FD0FF),
    ok = Color(0xFF34D399), aviso = Color(0xFFFBBF24), perigo = Color(0xFFF43F5E),
    prata = Color(0xFFB4BCC7), ponteiro = Color(0xFFEEF2F6), borda = Color(0x12FFFFFF),
    arteA = Color(0xFF7A838F), arteB = Color(0xFF20262E), claro = false,
)

val LocalCores = staticCompositionLocalOf { CoresClaro }

@Composable
fun TemaRav4(tema: Tema, conteudo: @Composable () -> Unit) {
    val cores = if (tema == Tema.CLARO) CoresClaro else CoresEscuro
    CompositionLocalProvider(LocalCores provides cores, content = conteudo)
}
