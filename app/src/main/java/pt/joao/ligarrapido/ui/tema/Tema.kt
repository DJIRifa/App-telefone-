package pt.joao.ligarrapido.ui.tema

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import pt.joao.ligarrapido.R

@Immutable
data class Cores(
    val escuro: Boolean,
    val fundo: Color,
    val cartao: Color,
    val divisoria: Color,
    val barra: Color,
    val barraBorda: Color,
    val texto: Color,
    val textoSecundario: Color,
    val naoAtendida: Color,
    val ligar: Color,
    val mensagem: Color,
    val separadorSelecionado: Color,
    val dica: Color,
    val dicaTexto: Color,
    val botaoAcao: Color,
    val ligarTexto: Color,
    val mensagemTexto: Color,
    val avatarDesconhecido: Color,
    val placeholder: Color,
    val textoFavorito: Color,
    val neutro: Color,
)

val CoresEscuras = Cores(
    escuro = true,
    fundo = Color(0xFF000000),
    cartao = Color(0xFF1A1A1C),
    divisoria = Color(0xFF2A2A2E),
    barra = Color(0xFF0E0E10),
    barraBorda = Color(0xFF1F1F22),
    texto = Color(0xFFF2F2F5),
    textoSecundario = Color(0xFF9A9AA3),
    naoAtendida = Color(0xFFFF6B6B),
    ligar = Color(0xFF178A45),
    mensagem = Color(0xFF2F6FE4),
    separadorSelecionado = Color(0xFF2A3350),
    dica = Color(0xFF16213A),
    dicaTexto = Color(0xFFC9D3EA),
    botaoAcao = Color(0xFF26262A),
    ligarTexto = Color(0xFF6FD99A),
    mensagemTexto = Color(0xFF8FB4FF),
    avatarDesconhecido = Color(0xFF48484E),
    placeholder = Color(0xFF8C8C95),
    textoFavorito = Color(0xFFC8C8CF),
    neutro = Color(0xFF2C2C30),
)

val CoresClaras = Cores(
    escuro = false,
    fundo = Color(0xFFF3F3F6),
    cartao = Color(0xFFFFFFFF),
    divisoria = Color(0xFFE4E4E9),
    barra = Color(0xFFFAFAFC),
    barraBorda = Color(0xFFE2E2E7),
    texto = Color(0xFF111114),
    textoSecundario = Color(0xFF5F5F68),
    naoAtendida = Color(0xFFD32F2F),
    ligar = Color(0xFF178A45),
    mensagem = Color(0xFF2F6FE4),
    separadorSelecionado = Color(0xFFDCE4F8),
    dica = Color(0xFFE4ECFC),
    dicaTexto = Color(0xFF34405E),
    botaoAcao = Color(0xFFEFEFF3),
    ligarTexto = Color(0xFF12723A),
    mensagemTexto = Color(0xFF2257C2),
    avatarDesconhecido = Color(0xFF8E8E96),
    placeholder = Color(0xFF75757E),
    textoFavorito = Color(0xFF45454C),
    neutro = Color(0xFFD9DBE2),
)

val LocalCores = staticCompositionLocalOf { CoresEscuras }

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private val Tipografia: Typography = Typography().let { t ->
    fun TextStyle.inter() = copy(fontFamily = Inter)
    Typography(
        displayLarge = t.displayLarge.inter(), displayMedium = t.displayMedium.inter(), displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(), headlineMedium = t.headlineMedium.inter(), headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(), titleMedium = t.titleMedium.inter(), titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(), bodyMedium = t.bodyMedium.inter(), bodySmall = t.bodySmall.inter(),
        labelLarge = t.labelLarge.inter(), labelMedium = t.labelMedium.inter(), labelSmall = t.labelSmall.inter(),
    )
}

@Composable
fun TemaLigarRapido(escuro: Boolean, conteudo: @Composable () -> Unit) {
    val cores = if (escuro) CoresEscuras else CoresClaras
    val esquema = if (escuro) {
        darkColorScheme(
            primary = cores.mensagem, onPrimary = Color.White,
            background = cores.fundo, onBackground = cores.texto,
            surface = cores.cartao, onSurface = cores.texto, onSurfaceVariant = cores.textoSecundario,
            surfaceContainerLowest = cores.fundo, surfaceContainerLow = cores.cartao,
            surfaceContainer = Color(0xFF232326), surfaceContainerHigh = Color(0xFF232326),
            surfaceContainerHighest = Color(0xFF2C2C30),
            outline = Color(0xFF4A4A50), outlineVariant = cores.divisoria,
        )
    } else {
        lightColorScheme(
            primary = cores.mensagem, onPrimary = Color.White,
            background = cores.fundo, onBackground = cores.texto,
            surface = cores.cartao, onSurface = cores.texto, onSurfaceVariant = cores.textoSecundario,
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
            surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
            surfaceContainerHighest = Color(0xFFE9E9EE),
            outline = Color(0xFFB4B4BC), outlineVariant = cores.divisoria,
        )
    }
    MaterialTheme(colorScheme = esquema, typography = Tipografia) {
        CompositionLocalProvider(
            LocalCores provides cores,
            LocalContentColor provides cores.texto,
            LocalTextStyle provides TextStyle(fontFamily = Inter),
            content = conteudo,
        )
    }
}
