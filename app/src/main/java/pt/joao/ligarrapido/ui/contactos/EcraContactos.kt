package pt.joao.ligarrapido.ui.contactos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pt.joao.ligarrapido.data.Contacto
import pt.joao.ligarrapido.data.EstadoContactos
import pt.joao.ligarrapido.data.Numeros
import pt.joao.ligarrapido.data.Permissoes
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.LocalAcoes
import pt.joao.ligarrapido.ui.LocalVibracao
import pt.joao.ligarrapido.ui.componentes.Avatar
import pt.joao.ligarrapido.ui.componentes.Aviso
import pt.joao.ligarrapido.ui.componentes.BotaoIcone
import pt.joao.ligarrapido.ui.componentes.CabecalhoGrande
import pt.joao.ligarrapido.ui.componentes.CampoPesquisa
import pt.joao.ligarrapido.ui.componentes.CartaoVazio
import pt.joao.ligarrapido.ui.componentes.Divisoria
import pt.joao.ligarrapido.ui.componentes.FilaAcoes
import pt.joao.ligarrapido.ui.componentes.ItemMenu
import pt.joao.ligarrapido.ui.componentes.LinhaDeslizante
import pt.joao.ligarrapido.ui.componentes.MenuMais
import pt.joao.ligarrapido.ui.componentes.RotuloGrupo
import pt.joao.ligarrapido.ui.componentes.formaCartao
import pt.joao.ligarrapido.ui.componentes.rememberEstadoCabecalho
import pt.joao.ligarrapido.ui.tema.LocalCores
import kotlin.math.roundToInt

private sealed interface Item {
    val chave: String

    data object Pesquisa : Item { override val chave = "pesquisa" }
    data object AvisoLigar : Item { override val chave = "aviso-ligar" }
    data object SemPermissao : Item { override val chave = "sem-permissao" }
    data class Vazio(val consulta: String) : Item { override val chave = "vazio" }
    data class Favoritos(val lista: List<Contacto>) : Item { override val chave = "favoritos" }
    data class Letra(val letra: String) : Item { override val chave = "letra-$letra" }
    data class Linha(val contacto: Contacto, val primeiro: Boolean, val ultimo: Boolean) : Item {
        override val chave = "c-${contacto.id}"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EcraContactos(
    estado: EstadoContactos,
    permissoes: Permissoes,
    aoAbrirDefinicoes: () -> Unit,
    aoPedirPermissao: (String) -> Unit,
) {
    val acoes = LocalAcoes.current
    val cabecalho = rememberEstadoCabecalho()
    val lista = rememberLazyListState()
    val escopo = rememberCoroutineScope()
    var consulta by rememberSaveable { mutableStateOf("") }
    var aberta by rememberSaveable { mutableStateOf<Long?>(null) }

    val itens = remember(estado, permissoes, consulta) { construirItens(estado, permissoes, consulta) }
    val posicoes = remember(itens) {
        itens.withIndex().filter { it.value is Item.Letra }.associate { (it.value as Item.Letra).letra to it.index }
    }

    Column(Modifier.fillMaxSize()) {
        CabecalhoGrande("Contactos", cabecalho) {
            BotaoIcone(Icones.Adicionar, "Novo contacto", { acoes.novoContacto() })
            MenuMais(listOf("Definições" to aoAbrirDefinicoes))
        }
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = lista,
                modifier = Modifier.fillMaxSize().nestedScroll(cabecalho.ligacao),
                contentPadding = PaddingValues(start = 12.dp, end = 30.dp, top = 4.dp, bottom = 24.dp),
            ) {
                itens.forEach { item ->
                    when (item) {
                        is Item.Letra -> stickyHeader(key = item.chave, contentType = "letra") {
                            CabecalhoLetra(item.letra)
                        }
                        else -> item(key = item.chave, contentType = item::class.simpleName) {
                            when (item) {
                                Item.Pesquisa -> CampoPesquisa(
                                    valor = consulta,
                                    aoMudar = { consulta = it },
                                    sugestao = "Procurar",
                                    modifier = Modifier.padding(bottom = 10.dp),
                                )
                                Item.AvisoLigar -> Aviso(
                                    "Sem permissão para ligar: as chamadas abrem no Telefone com o número escrito.",
                                    "Permitir",
                                    { aoPedirPermissao(android.Manifest.permission.CALL_PHONE) },
                                    Modifier.padding(bottom = 10.dp),
                                )
                                Item.SemPermissao -> CartaoVazio(
                                    Icones.Pessoa,
                                    "Sem acesso aos contactos",
                                    "Para veres aqui os teus contactos e favoritos, permite o acesso aos contactos.",
                                    "Permitir",
                                ) { aoPedirPermissao(android.Manifest.permission.READ_CONTACTS) }
                                is Item.Vazio -> CartaoVazio(
                                    if (item.consulta.isEmpty()) Icones.Pessoa else Icones.Pesquisar,
                                    if (item.consulta.isEmpty()) "Sem contactos com número" else "Sem resultados",
                                    if (item.consulta.isEmpty()) "Os contactos com número de telefone aparecem aqui."
                                    else "Nada encontrado para “${item.consulta}”.",
                                )
                                is Item.Favoritos -> CartaoFavoritos(item.lista)
                                is Item.Linha -> LinhaContacto(
                                    contacto = item.contacto,
                                    primeiro = item.primeiro,
                                    ultimo = item.ultimo,
                                    aberta = aberta == item.contacto.id,
                                    aoTocar = { aberta = if (aberta == item.contacto.id) null else item.contacto.id },
                                )
                                is Item.Letra -> Unit
                            }
                        }
                    }
                }
            }

            if (consulta.isBlank() && posicoes.size > 1) {
                IndiceLetras(
                    letras = posicoes.keys.toList(),
                    aoEscolher = { letra ->
                        posicoes[letra]?.let { i ->
                            cabecalho.recolher()
                            escopo.launch { lista.scrollToItem(i) }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp),
                )
            }
        }
    }
}

private fun construirItens(estado: EstadoContactos, permissoes: Permissoes, consulta: String): List<Item> {
    val itens = ArrayList<Item>()
    if (!permissoes.contactos) {
        if (!permissoes.ligar) itens += Item.AvisoLigar
        itens += Item.SemPermissao
        return itens
    }
    itens += Item.Pesquisa
    if (!permissoes.ligar) itens += Item.AvisoLigar
    if (!estado.carregado) return itens

    val q = consulta.trim()
    val texto = Numeros.paraBusca(q)
    val digitos = q.filter { it.isDigit() }
    val filtrados = if (q.isEmpty()) estado.lista else estado.lista.filter { c ->
        c.nomeBusca.contains(texto) ||
            (digitos.isNotEmpty() && c.numeros.any { n -> n.numero.filter { it.isDigit() }.contains(digitos) })
    }
    if (filtrados.isEmpty()) {
        itens += Item.Vazio(q)
        return itens
    }
    if (q.isEmpty()) {
        val favoritos = estado.favoritos
        if (favoritos.isNotEmpty()) itens += Item.Favoritos(favoritos)
    }
    filtrados.groupBy { it.letra }.forEach { (letra, grupo) ->
        itens += Item.Letra(letra)
        grupo.forEachIndexed { i, c -> itens += Item.Linha(c, i == 0, i == grupo.lastIndex) }
    }
    return itens
}

@Composable
private fun CabecalhoLetra(letra: String) {
    val cores = LocalCores.current
    Box(
        Modifier
            .fillMaxWidth()
            .background(cores.fundo)
            .padding(start = 16.dp, top = 10.dp, bottom = 8.dp),
    ) {
        RotuloGrupo(letra)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CartaoFavoritos(favoritos: List<Contacto>) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(cores.cartao)
            .padding(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 12.dp),
    ) {
        RotuloGrupo("Favoritos", Modifier.padding(start = 14.dp, bottom = 10.dp))
        favoritos.chunked(5).forEachIndexed { i, fila ->
            if (i > 0) Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                fila.forEach { c ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClickLabel = "Ligar",
                                role = Role.Button,
                                onLongClickLabel = "Abrir contacto",
                                onLongClick = { acoes.detalhesContacto(c) },
                                onClick = { acoes.ligarContacto(c) },
                            )
                            .semantics { contentDescription = "Ligar a ${c.nome}" }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Avatar(c.nome, c.fotoUri, 52.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            c.primeiroNome,
                            color = cores.textoFavorito,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                    }
                }
                repeat(5 - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LinhaContacto(contacto: Contacto, primeiro: Boolean, ultimo: Boolean, aberta: Boolean, aoTocar: () -> Unit) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    val numeroMenu = contacto.numeroPrincipal ?: contacto.numeros.firstOrNull()
    Column(
        Modifier
            .clip(formaCartao(primeiro, ultimo))
            .background(cores.cartao),
    ) {
        LinhaDeslizante(
            altura = 62.dp,
            descricao = contacto.nome,
            gestosAtivos = contacto.numeros.isNotEmpty(),
            aoLigar = { acoes.ligarContacto(contacto) },
            aoMensagem = { acoes.mensagemContacto(contacto) },
            aoTocar = aoTocar,
            menu = if (numeroMenu == null) null else { fechar ->
                if (contacto.numeros.size > 1) {
                    contacto.numeros.forEach { n ->
                        ItemMenu("Copiar ${acoes.formatar(n.numero)}", Icones.Copiar) { fechar(); acoes.copiar(n.numero) }
                    }
                } else {
                    ItemMenu("Copiar número", Icones.Copiar) { fechar(); acoes.copiar(numeroMenu.numero) }
                }
                ItemMenu("Ver no Telefone", Icones.Telefone) { fechar(); acoes.verNoTelefone(numeroMenu.numero) }
            },
        ) {
            Avatar(contacto.nome, contacto.fotoUri, 42.dp)
            Spacer(Modifier.width(14.dp))
            Text(
                contacto.nome,
                color = cores.texto,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        AnimatedVisibility(
            visible = aberta,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            FilaAcoes(
                inicio = 76.dp,
                aoLigar = { acoes.ligarContacto(contacto) },
                aoMensagem = { acoes.mensagemContacto(contacto) },
                aoDetalhes = { acoes.detalhesContacto(contacto) },
            )
        }
        if (!ultimo) Divisoria(76.dp)
    }
}

/** Índice de letras à direita: tocar ou arrastar salta para a letra e mostra uma bolha. */
@Composable
private fun IndiceLetras(letras: List<String>, aoEscolher: (String) -> Unit, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    val vibracao = LocalVibracao.current
    val densidade = LocalDensity.current
    val escolher by rememberUpdatedState(aoEscolher)
    var ativa by remember { mutableStateOf<String?>(null) }
    var yAtiva by remember { mutableFloatStateOf(0f) }

    // Mais largo do que as letras para a bolha caber à esquerda; só a coluna das letras reage ao toque.
    BoxWithConstraints(modifier.width(110.dp)) {
        val passo = minOf(17.dp, maxHeight / letras.size)
        val passoPx = with(densidade) { passo.toPx() }
        val alturaPx = passoPx * letras.size

        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .height(passo * letras.size)
                .width(28.dp)
                .semantics { contentDescription = "Índice de letras" }
                .pointerInput(letras, passoPx) {
                    fun tocar(y: Float) {
                        val i = (y / passoPx).toInt().coerceIn(0, letras.lastIndex)
                        yAtiva = y.coerceIn(0f, alturaPx)
                        val l = letras[i]
                        if (l != ativa) {
                            ativa = l
                            vibracao.tecla()
                            escolher(l)
                        }
                    }
                    awaitEachGesture {
                        val baixo = awaitFirstDown()
                        baixo.consume()
                        tocar(baixo.position.y)
                        while (true) {
                            val evento = awaitPointerEvent()
                            val m = evento.changes.firstOrNull { it.id == baixo.id } ?: break
                            if (!m.pressed) break
                            m.consume()
                            tocar(m.position.y)
                        }
                        ativa = null
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letras.forEach { l ->
                Box(Modifier.height(passo).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        l,
                        color = if (l == ativa) cores.texto else cores.placeholder,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        val letra = ativa
        if (letra != null) {
            val topoColuna = (constraints.maxHeight - alturaPx) / 2f
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset {
                        IntOffset(
                            x = -(40.dp).roundToPx(),
                            y = (topoColuna + yAtiva - 30.dp.toPx()).roundToInt(),
                        )
                    }
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(cores.separadorSelecionado),
                contentAlignment = Alignment.Center,
            ) {
                Text(letra, color = cores.texto, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
