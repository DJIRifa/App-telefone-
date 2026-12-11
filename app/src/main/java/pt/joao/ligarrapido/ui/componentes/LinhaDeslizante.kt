package pt.joao.ligarrapido.ui.componentes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.LocalDefinicoes
import pt.joao.ligarrapido.ui.LocalVibracao
import pt.joao.ligarrapido.ui.tema.LocalCores
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/** Distância a partir da qual o gesto dispara. */
private val LIMITE = 100.dp

/** Velocidade (por segundo) que também conta como gesto, mesmo antes do limite. */
private val VELOCIDADE = 1000.dp

private val MAXIMO = 200.dp

private val MARGEM = 22.dp
private val ICONE = 22.dp
private val ESPACO = 10.dp

private class Visual(val cor: Color, val icone: ImageVector, val texto: String)

/**
 * Linha com gestos: deslizar para a direita liga, para a esquerda manda mensagem
 * (ou ao contrário, nas definições). A linha volta sempre ao sítio; nunca é apagada.
 * Só arrastos claramente horizontais contam, para o scroll vertical continuar normal.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LinhaDeslizante(
    altura: Dp,
    descricao: String,
    gestosAtivos: Boolean,
    aoLigar: () -> Unit,
    aoMensagem: () -> Unit,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    menu: (@Composable ColumnScope.(fechar: () -> Unit) -> Unit)? = null,
    conteudo: @Composable RowScope.() -> Unit,
) {
    val cores = LocalCores.current
    val definicoes = LocalDefinicoes.current
    val vibracao = LocalVibracao.current
    val densidade = LocalDensity.current
    val escopo = rememberCoroutineScope()

    val limitePx = with(densidade) { LIMITE.toPx() }
    val velocidadePx = with(densidade) { VELOCIDADE.toPx() }
    val maximoPx = with(densidade) { MAXIMO.toPx() }

    val ligar = Visual(cores.ligar, Icones.Telefone, "Ligar")
    val mensagem = Visual(cores.mensagem, Icones.Mensagem, "Mensagem")
    val visualDireita = if (definicoes.trocarGestos) mensagem else ligar
    val visualEsquerda = if (definicoes.trocarGestos) ligar else mensagem

    val acaoDireita by rememberUpdatedState(if (definicoes.trocarGestos) aoMensagem else aoLigar)
    val acaoEsquerda by rememberUpdatedState(if (definicoes.trocarGestos) aoLigar else aoMensagem)
    val vibrar by rememberUpdatedState(definicoes.vibracao)

    var deslocamento by remember { mutableFloatStateOf(0f) }
    var armado by remember { mutableStateOf(false) }
    var regresso by remember { mutableStateOf<Job?>(null) }
    var menuAberto by remember { mutableStateOf(false) }
    val direcao by remember { derivedStateOf { sign(deslocamento) } }
    val escala by animateFloatAsState(if (armado) 1.28f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "escala")

    // O rótulo ("Ligar", "Mensagem") só aparece quando já há espaço para ele inteiro; até lá vê-se só o ícone.
    var larguraRotulo by remember { mutableIntStateOf(0) }
    val espacoRotuloPx = with(densidade) { (MARGEM + ICONE + ESPACO).toPx() } + larguraRotulo
    val rotuloCabe by remember(espacoRotuloPx) { derivedStateOf { abs(deslocamento) >= espacoRotuloPx } }
    val alfaRotulo by animateFloatAsState(if (rotuloCabe) 1f else 0f, tween(120), label = "rotulo")

    Box(
        modifier
            .fillMaxWidth()
            .height(altura),
    ) {
        // O que aparece por trás da linha.
        if (direcao != 0f) {
            val v = if (direcao > 0f) visualDireita else visualEsquerda
            Row(
                Modifier
                    .matchParentSize()
                    .background(v.cor)
                    .padding(horizontal = MARGEM),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (direcao > 0f) Arrangement.Start else Arrangement.End,
            ) {
                val icone = @Composable {
                    Icon(
                        v.icone, contentDescription = null, tint = Color.White,
                        modifier = Modifier.size(ICONE).graphicsLayer { scaleX = escala; scaleY = escala },
                    )
                }
                val texto = @Composable {
                    Text(
                        v.texto, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, softWrap = false,
                        modifier = Modifier
                            .onSizeChanged { larguraRotulo = it.width }
                            .graphicsLayer { alpha = alfaRotulo },
                    )
                }
                if (direcao > 0f) {
                    icone(); Box(Modifier.size(ESPACO)); texto()
                } else {
                    texto(); Box(Modifier.size(ESPACO)); icone()
                }
            }
        }

        Row(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(deslocamento.roundToInt(), 0) }
                .background(cores.cartao)
                .pointerInput(gestosAtivos) {
                    if (!gestosAtivos) return@pointerInput
                    val rastreador = VelocityTracker()
                    awaitEachGesture {
                        val baixo = awaitFirstDown(requireUnconsumed = false)
                        val slop = viewConfiguration.touchSlop
                        var dx = 0f
                        var dy = 0f
                        rastreador.resetTracking()
                        rastreador.addPointerInputChange(baixo)

                        // 1) Decidir: arrasto horizontal (gesto) ou vertical (scroll da lista)?
                        while (true) {
                            val evento = awaitPointerEvent()
                            val m = evento.changes.firstOrNull { it.id == baixo.id } ?: return@awaitEachGesture
                            if (!m.pressed || m.isConsumed) return@awaitEachGesture
                            val d = m.positionChange()
                            dx += d.x
                            dy += d.y
                            rastreador.addPointerInputChange(m)
                            if (abs(dy) > slop && abs(dy) >= abs(dx)) return@awaitEachGesture
                            if (abs(dx) > slop && abs(dx) > abs(dy) * 1.5f) {
                                m.consume()
                                break
                            }
                        }

                        // 2) Arrastar a linha.
                        regresso?.cancel()
                        var bruto = deslocamento
                        armado = false
                        val terminou = horizontalDrag(baixo.id) { m ->
                            bruto += m.positionChange().x
                            m.consume()
                            rastreador.addPointerInputChange(m)
                            deslocamento = resistencia(bruto, maximoPx)
                            val agora = abs(deslocamento) >= limitePx
                            if (agora != armado) {
                                armado = agora
                                if (agora && vibrar) vibracao.limite()
                            }
                        }

                        // 3) Largou: dispara se passou o limite ou se foi rápido no mesmo sentido.
                        val velocidade = rastreador.calculateVelocity().x
                        val atual = deslocamento
                        val rapido = abs(velocidade) > velocidadePx && sign(velocidade) == sign(atual) &&
                            abs(atual) > limitePx * 0.3f
                        if (terminou && atual != 0f && (armado || rapido)) {
                            if (!armado && vibrar) vibracao.limite()
                            if (atual > 0f) acaoDireita() else acaoEsquerda()
                        }
                        armado = false
                        regresso = escopo.launch {
                            animate(
                                deslocamento, 0f,
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                            ) { valor, _ -> deslocamento = valor }
                        }
                    }
                }
                .combinedClickable(
                    onClick = aoTocar,
                    onLongClick = if (menu != null) ({ menuAberto = true }) else null,
                    onLongClickLabel = if (menu != null) "Mais opções" else null,
                )
                .semantics {
                    if (gestosAtivos) {
                        customActions = listOf(
                            CustomAccessibilityAction("Ligar") { aoLigar(); true },
                            CustomAccessibilityAction("Mensagem") { aoMensagem(); true },
                        )
                    }
                }
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = conteudo,
        )

        if (menu != null) {
            DropdownMenu(
                expanded = menuAberto,
                onDismissRequest = { menuAberto = false },
                shape = RoundedCornerShape(20.dp),
                containerColor = if (cores.escuro) Color(0xFF232326) else Color.White,
            ) {
                menu { menuAberto = false }
            }
        }
    }
}

/** Depois de ~3/4 do máximo a linha resiste (fica "pesada"). */
private fun resistencia(x: Float, maximo: Float): Float {
    val a = abs(x)
    val joelho = maximo * 0.75f
    val r = if (a <= joelho) a else joelho + (a - joelho) * 0.3f
    return sign(x) * min(r, maximo * 1.15f)
}
