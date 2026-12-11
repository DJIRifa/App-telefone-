package pt.joao.ligarrapido.ui.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay

/** false quando o ecrã está montado mas escondido (outro separador ou as definições por cima). */
val LocalEcraAtivo = compositionLocalOf { true }

/**
 * Só coloca (e por isso só desenha e recebe toques) quando [visivel]. Escondido, o conteúdo
 * continua composto: voltar a mostrá-lo é imediato. Também sai da árvore de acessibilidade.
 */
fun Modifier.mostrarSe(visivel: Boolean): Modifier =
    layout { medivel, restricoes ->
        val p = medivel.measure(restricoes)
        layout(p.width, p.height) { if (visivel) p.place(0, 0) }
    }.then(if (visivel) Modifier else Modifier.clearAndSetSemantics {})

/**
 * Os três separadores. Cada um é montado da primeira vez que é preciso e fica montado: trocar
 * de separador é só mostrar outro, sem reconstruir listas. Pouco depois de abrir a app, os
 * separadores que faltam são preparados em segundo plano, um de cada vez.
 */
@Composable
fun ConteudoSeparadores(
    atual: Separador,
    visivel: Boolean,
    modifier: Modifier = Modifier,
    conteudo: @Composable (Separador) -> Unit,
) {
    val estados = rememberSaveableStateHolder()
    val montados = remember { LinkedHashSet<Separador>() }
    var preparados by remember { mutableStateOf(emptySet<Separador>()) }
    montados += atual
    montados += preparados

    LaunchedEffect(Unit) {
        for (s in listOf(Separador.CONTACTOS, Separador.TECLADO, Separador.RECENTES)) {
            delay(700)
            preparados = preparados + s
        }
    }

    // Um campo de pesquisa com foco num separador escondido não deve manter o teclado aberto.
    val foco = LocalFocusManager.current
    val inicio = remember { booleanArrayOf(true) }
    LaunchedEffect(atual) {
        if (inicio[0]) inicio[0] = false else foco.clearFocus()
    }

    Box(modifier) {
        for (s in Separador.entries) {
            if (s !in montados) continue
            key(s) {
                val ativo = visivel && s == atual
                val alfa = remember { Animatable(1f) }
                val estavaAtivo = remember { booleanArrayOf(ativo) }
                LaunchedEffect(ativo) {
                    // Ao trocar de separador, o que aparece entra com um fade muito curto.
                    val antes = estavaAtivo[0]
                    estavaAtivo[0] = ativo
                    if (ativo && !antes) {
                        alfa.snapTo(0f)
                        alfa.animateTo(1f, tween(140))
                    }
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .mostrarSe(ativo)
                        .graphicsLayer { alpha = alfa.value },
                ) {
                    CompositionLocalProvider(LocalEcraAtivo provides ativo) {
                        estados.SaveableStateProvider(s.name) { conteudo(s) }
                    }
                }
            }
        }
    }
}
