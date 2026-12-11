package pt.joao.ligarrapido.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.tema.Inter
import pt.joao.ligarrapido.ui.tema.LocalCores

/** Forma de uma linha dentro de um cartão arredondado (grupos "Hoje", "A", ...). */
fun formaCartao(primeiro: Boolean, ultimo: Boolean, raio: Dp = 26.dp) = RoundedCornerShape(
    topStart = if (primeiro) raio else 0.dp,
    topEnd = if (primeiro) raio else 0.dp,
    bottomStart = if (ultimo) raio else 0.dp,
    bottomEnd = if (ultimo) raio else 0.dp,
)

@Composable
fun BotaoIcone(icone: ImageVector, descricao: String, aoTocar: () -> Unit, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = descricao, role = Role.Button, onClick = aoTocar),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, contentDescription = descricao, tint = cores.texto, modifier = Modifier.size(22.dp))
    }
}

/** Botão ⋮ com um menu. */
@Composable
fun MenuMais(itens: List<Pair<String, () -> Unit>>) {
    val cores = LocalCores.current
    var aberto by remember { mutableStateOf(false) }
    Box {
        BotaoIcone(Icones.Mais, "Mais opções", { aberto = true })
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { aberto = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = if (cores.escuro) Color(0xFF232326) else Color.White,
        ) {
            itens.forEach { (texto, acao) ->
                ItemMenu(texto) { aberto = false; acao() }
            }
        }
    }
}

@Composable
fun ItemMenu(texto: String, icone: ImageVector? = null, aoTocar: () -> Unit) {
    val cores = LocalCores.current
    DropdownMenuItem(
        text = { Text(texto, fontSize = 16.sp, color = cores.texto) },
        leadingIcon = icone?.let { { Icon(it, contentDescription = null, tint = cores.textoSecundario, modifier = Modifier.size(20.dp)) } },
        onClick = aoTocar,
    )
}

@Composable
fun Divisoria(inicio: Dp) {
    val cores = LocalCores.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = inicio)
            .height(1.dp)
            .background(cores.divisoria),
    )
}

@Composable
fun RotuloGrupo(texto: String, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Text(
        texto,
        color = cores.textoSecundario,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier,
    )
}

/** Fila que abre por baixo de uma linha: Ligar, Mensagem, Detalhes. */
@Composable
fun FilaAcoes(inicio: Dp, aoLigar: () -> Unit, aoMensagem: () -> Unit, aoDetalhes: () -> Unit) {
    val cores = LocalCores.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = inicio, top = 2.dp, end = 16.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BotaoPilula("Ligar", Icones.Telefone, cores.ligarTexto, aoLigar, Modifier.weight(1f))
        BotaoPilula("Mensagem", Icones.Mensagem, cores.mensagemTexto, aoMensagem, Modifier.weight(1f))
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cores.botaoAcao)
                .clickable(onClickLabel = "Detalhes", role = Role.Button, onClick = aoDetalhes),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icones.Info, contentDescription = "Detalhes", tint = cores.texto, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun BotaoPilula(texto: String, icone: ImageVector, cor: Color, aoTocar: () -> Unit, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cores.botaoAcao)
            .clickable(role = Role.Button, onClick = aoTocar),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(texto, color = cor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Aviso discreto (ex.: falta uma permissão) com um atalho. */
@Composable
fun Aviso(texto: String, acao: String, aoTocar: () -> Unit, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cores.cartao)
            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.Info, contentDescription = null, tint = cores.textoSecundario, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(texto, color = cores.textoSecundario, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable(role = Role.Button, onClick = aoTocar)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(acao, color = cores.mensagemTexto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Cartão grande para listas vazias ou sem permissão. */
@Composable
fun CartaoVazio(icone: ImageVector, titulo: String, texto: String, acao: String? = null, aoTocar: () -> Unit = {}) {
    val cores = LocalCores.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cores.cartao)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(cores.botaoAcao),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = cores.textoSecundario, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(titulo, color = cores.texto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(texto, color = cores.textoSecundario, fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center)
        if (acao != null) {
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cores.separadorSelecionado)
                    .clickable(role = Role.Button, onClick = aoTocar)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(acao, color = cores.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Campo de pesquisa arredondado (48 dp). */
@Composable
fun CampoPesquisa(
    valor: String,
    aoMudar: (String) -> Unit,
    sugestao: String,
    modifier: Modifier = Modifier,
    campoModifier: Modifier = Modifier,
) {
    val cores = LocalCores.current
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cores.cartao)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icones.Pesquisar, contentDescription = null, tint = cores.placeholder, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (valor.isEmpty()) Text(sugestao, color = cores.placeholder, fontSize = 16.sp)
            BasicTextField(
                value = valor,
                onValueChange = aoMudar,
                singleLine = true,
                textStyle = TextStyle(fontFamily = Inter, fontSize = 16.sp, color = cores.texto),
                cursorBrush = SolidColor(cores.mensagem),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = campoModifier.fillMaxWidth(),
            )
        }
        if (valor.isNotEmpty()) {
            BotaoIcone(Icones.Fechar, "Limpar", { aoMudar("") })
        }
    }
}
