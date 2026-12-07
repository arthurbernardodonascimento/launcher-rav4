package com.arthurbernardo.launcherrav4.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

/** Cores dos temas do protótipo v4 (variáveis CSS de mesmo nome). */
data class Cores(
    val fundo: Color, val painel: Color, val painel2: Color, val linha: Color,
    val texto: Color, val apagado: Color, val destaque: Color, val destaque2: Color,
    val ok: Color, val aviso: Color, val perigo: Color,
    val prata: Color, val ponteiro: Color, val borda: Color,
    val arteA: Color, val arteB: Color,
    val lock: Color = Color(0xFFF59E0B),
    val claro: Boolean,
    /** Clássico 2013: botões e cartões "glossy" com reflexo, como as centrais da época. */
    val classico: Boolean = false,
) {
    /** Fundo do item escolhido (marcha, pílula, botão play). */
    val selecionado: Brush get() = if (classico) Brush.verticalGradient(
        0f to Color(0xFFFFD07A), .5f to Color(0xFFFF9A1F), .51f to Color(0xFFD96A00), 1f to Color(0xFFFFA53A),
    ) else SolidColor(texto)
    val textoSelecionado: Color get() = if (classico) Color(0xFF1A0A00) else fundo
    /** Botões e chips comuns. */
    val botao: Brush get() = if (classico) Brush.verticalGradient(
        0f to Color(0xFF4B4B4B), .5f to Color(0xFF1E1E1E), .51f to Color(0xFF0C0C0C), 1f to Color(0xFF262626),
    ) else SolidColor(painel2)
}

enum class Tema(val nome: String) {
    AUTO("Automático"), CLARO("Claro"), ESCURO("Escuro"),
    RUBI("Rubi"), SAFIRA("Safira"), CLASSICO("Clássico 2013"),
}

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

/** Rubi: escuro com vermelho Toyota nos detalhes e no velocímetro. */
val CoresRubi = CoresEscuro.copy(
    destaque = Color(0xFFE1252F), destaque2 = Color(0xFFFF6B72), ponteiro = Color(0xFFE1252F),
    arteA = Color(0xFFE1252F), arteB = Color(0xFF1A0C10),
)

/** Safira: azul profundo. */
val CoresSafira = CoresEscuro.copy(
    fundo = Color(0xFF06080F), painel = Color(0xFF10152A), painel2 = Color(0xFF161D36), linha = Color(0xFF232C4A),
    destaque = Color(0xFF3B6FF5), destaque2 = Color(0xFF8AA8FF), ponteiro = Color(0xFF3B6FF5),
    arteA = Color(0xFF3B6FF5), arteB = Color(0xFF0B1230),
)

/** Clássico 2013: preto, laranja e brilho de vidro. */
val CoresClassico = Cores(
    fundo = Color(0xFF050403), painel = Color(0xFF141210), painel2 = Color(0xFF24201C), linha = Color(0xFF3A332B),
    texto = Color.White, apagado = Color(0xFFB9AB98), destaque = Color(0xFFFF9A1F), destaque2 = Color(0xFFFFC15A),
    ok = Color(0xFF34D399), aviso = Color(0xFFFBBF24), perigo = Color(0xFFF43F5E),
    prata = Color(0xFFFFD9A0), ponteiro = Color(0xFFFFB444), borda = Color(0x29FFFFFF),
    arteA = Color(0xFFFFB444), arteB = Color(0xFF7A2C00), claro = false, classico = true,
)

fun cores(t: Tema) = when (t) {
    Tema.CLARO, Tema.AUTO -> CoresClaro
    Tema.ESCURO -> CoresEscuro
    Tema.RUBI -> CoresRubi
    Tema.SAFIRA -> CoresSafira
    Tema.CLASSICO -> CoresClassico
}

val LocalCores = staticCompositionLocalOf { CoresClaro }

@Composable
fun TemaRav4(tema: Tema, conteudo: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCores provides cores(tema), content = conteudo)
}
