package pt.joao.ligarrapido.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.tema.LocalCores

enum class Separador(val titulo: String) {
    TECLADO("Teclado"), RECENTES("Recentes"), CONTACTOS("Contactos");

    val icone: ImageVector
        get() = when (this) {
            TECLADO -> Icones.Teclado
            RECENTES -> Icones.Relogio
            CONTACTOS -> Icones.Pessoa
        }
}

@Composable
fun BarraSeparadores(atual: Separador, aoEscolher: (Separador) -> Unit) {
    val cores = LocalCores.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(cores.barra),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(cores.barraBorda))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(79.dp)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 14.dp)
                .selectableGroup(),
        ) {
            Separador.entries.forEach { s ->
                val selecionado = s == atual
                val fundo by animateColorAsState(
                    if (selecionado) cores.separadorSelecionado else Color.Transparent, label = "fundo",
                )
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selecionado,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { aoEscolher(s) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(fundo)
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            s.icone,
                            contentDescription = null,
                            tint = if (selecionado) cores.texto else cores.textoSecundario,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.titulo,
                        color = if (selecionado) cores.texto else cores.textoSecundario,
                        fontSize = 12.sp,
                        fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}
