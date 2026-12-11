package pt.joao.ligarrapido.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.tema.LocalCores

private val PALETA = listOf(
    Color(0xFF3F51B5), Color(0xFF00796B), Color(0xFF8E44AD), Color(0xFFC2185B),
    Color(0xFF5D4037), Color(0xFF1565C0), Color(0xFF00838F),
)

/** Cor fixa calculada a partir do nome. */
fun corDoNome(nome: String): Color = PALETA[Math.floorMod(nome.trim().hashCode(), PALETA.size)]

fun inicial(nome: String): String {
    val t = nome.trim()
    if (t.isEmpty()) return "?"
    val cp = t.codePointAt(0)
    return String(Character.toChars(cp)).uppercase()
}

/**
 * Foto do contacto se existir; senão círculo com a inicial.
 * [nome] null = número desconhecido (círculo cinzento com uma pessoa).
 */
@Composable
fun Avatar(nome: String?, fotoUri: String?, tamanho: Dp, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Box(
        modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(if (nome == null) cores.avatarDesconhecido else corDoNome(nome)),
        contentAlignment = Alignment.Center,
    ) {
        if (nome == null) {
            Icon(Icones.Pessoa, contentDescription = null, tint = Color.White, modifier = Modifier.size(tamanho * 0.52f))
        } else {
            Text(
                inicial(nome),
                color = Color.White,
                fontSize = (tamanho.value * 0.39f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (fotoUri != null) Foto(fotoUri)
    }
}

/** A foto aparece por cima da inicial; se ainda não estava pronta, entra com um fade curto. */
@Composable
private fun Foto(uri: String) {
    val context = LocalContext.current
    val jaPronta = remember(uri) { Fotos.obter(uri) != null }
    val foto by produceState(initialValue = Fotos.obter(uri), uri) {
        if (value == null) value = withContext(Dispatchers.IO) { Fotos.carregar(context.applicationContext, uri) }
    }
    val f = foto ?: return
    val alfa = remember(uri) { Animatable(if (jaPronta) 1f else 0f) }
    LaunchedEffect(alfa) { alfa.animateTo(1f, tween(180)) }
    Image(
        f,
        contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = alfa.value },
        contentScale = ContentScale.Crop,
    )
}
