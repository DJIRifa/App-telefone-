package pt.joao.ligarrapido.ui.componentes

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.ui.tema.LocalCores
import kotlin.math.roundToInt

private val ALTURA_MAX = 196.dp
private val ALTURA_MIN = 56.dp

/**
 * Cabeçalho grande ao estilo One UI: começa com 196 dp (título grande ao centro) e, ao fazer
 * scroll para cima, encolhe até uma barra pequena com o título à esquerda. Só volta a crescer
 * quando a lista chega ao topo.
 */
@Stable
class EstadoCabecalho(private val maxPx: Float, private val minPx: Float, inicial: Float) {
    var deslocamento by mutableFloatStateOf(inicial.coerceIn(-(maxPx - minPx), 0f))
        private set

    private val limite: Float get() = -(maxPx - minPx)

    /** 0 = aberto, 1 = fechado. */
    val fracao: Float get() = if (limite == 0f) 0f else deslocamento / limite

    val alturaPx: Float get() = maxPx + deslocamento

    fun recolher() {
        deslocamento = limite
    }

    private fun mover(delta: Float): Float {
        val novo = (deslocamento + delta).coerceIn(limite, 0f)
        val consumido = novo - deslocamento
        deslocamento = novo
        return consumido
    }

    val ligacao = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
            if (available.y < 0f) Offset(0f, mover(available.y)) else Offset.Zero

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
            if (available.y > 0f) Offset(0f, mover(available.y)) else Offset.Zero

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            // Nunca fica a meio: abre ou fecha.
            if (deslocamento != 0f && deslocamento != limite) {
                val alvo = if (fracao > 0.5f) limite else 0f
                animate(deslocamento, alvo, animationSpec = tween(220)) { v, _ -> deslocamento = v }
            }
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberEstadoCabecalho(): EstadoCabecalho {
    val d = LocalDensity.current
    val maxPx = with(d) { ALTURA_MAX.toPx() }
    val minPx = with(d) { ALTURA_MIN.toPx() }
    return rememberSaveable(
        maxPx, minPx,
        saver = Saver(save = { it.deslocamento }, restore = { EstadoCabecalho(maxPx, minPx, it) }),
    ) { EstadoCabecalho(maxPx, minPx, 0f) }
}

@Composable
fun CabecalhoGrande(
    titulo: String,
    estado: EstadoCabecalho,
    modifier: Modifier = Modifier,
    navegacao: (@Composable () -> Unit)? = null,
    acoes: @Composable RowScope.() -> Unit = {},
) {
    val cores = LocalCores.current
    Box(
        modifier
            .fillMaxWidth()
            // A altura muda a cada frame do scroll: lê-se só na fase de layout, sem recompor o cabeçalho.
            .layout { medivel, restricoes ->
                val altura = restricoes.constrainHeight(estado.alturaPx.roundToInt())
                val p = medivel.measure(restricoes.copy(minHeight = altura, maxHeight = altura))
                layout(p.width, altura) { p.place(0, 0) }
            }
            .clipToBounds(),
    ) {
        // Título grande, centrado; sobe e desaparece ao encolher.
        Text(
            titulo,
            color = cores.texto,
            fontSize = 38.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.6).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 86.dp)
                .graphicsLayer { alpha = (1f - estado.fracao * 1.8f).coerceIn(0f, 1f) }
                .semantics { heading() },
        )
        // Título pequeno, à esquerda, quando está fechado.
        Text(
            titulo,
            color = cores.texto,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = if (navegacao != null) 62.dp else 22.dp, bottom = 6.dp)
                .height(44.dp)
                .wrapContentHeight(Alignment.CenterVertically)
                .graphicsLayer { alpha = ((estado.fracao - 0.55f) / 0.45f).coerceIn(0f, 1f) },
        )
        if (navegacao != null) {
            Box(Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 6.dp)) { navegacao() }
        }
        Row(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 6.dp),
            content = acoes,
        )
    }
}
