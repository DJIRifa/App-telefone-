package pt.joao.ligarrapido.ui.recentes

import android.provider.CallLog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.data.EntradaRecente
import pt.joao.ligarrapido.data.EstadoRecentes
import pt.joao.ligarrapido.data.GrupoDia
import pt.joao.ligarrapido.data.Numeros
import pt.joao.ligarrapido.data.Permissoes
import pt.joao.ligarrapido.data.RegistoChamadas
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.LocalAcoes
import pt.joao.ligarrapido.ui.LocalDefinicoes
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
import pt.joao.ligarrapido.ui.componentes.LocalEcraAtivo
import pt.joao.ligarrapido.ui.componentes.MenuMais
import pt.joao.ligarrapido.ui.componentes.RotuloGrupo
import pt.joao.ligarrapido.ui.componentes.formaCartao
import pt.joao.ligarrapido.ui.componentes.rememberEstadoCabecalho
import pt.joao.ligarrapido.ui.tema.LocalCores

@Composable
fun EcraRecentes(
    estado: EstadoRecentes,
    permissoes: Permissoes,
    aoDispensarDica: () -> Unit,
    aoAbrirDefinicoes: () -> Unit,
    aoPedirPermissao: (String) -> Unit,
) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    val definicoes = LocalDefinicoes.current
    val cabecalho = rememberEstadoCabecalho()
    val lista = rememberLazyListState()
    var aberta by rememberSaveable { mutableStateOf<String?>(null) }
    var pesquisa by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = pesquisa != null && LocalEcraAtivo.current) { pesquisa = null }

    val grupos = remember(estado.grupos, pesquisa) { filtrar(estado.grupos, pesquisa.orEmpty()) }

    Column(Modifier.fillMaxSize()) {
        if (pesquisa != null) {
            BarraPesquisa(
                valor = pesquisa.orEmpty(),
                aoMudar = { pesquisa = it },
                aoFechar = { pesquisa = null },
            )
        } else {
            CabecalhoGrande("Recentes", cabecalho) {
                BotaoIcone(Icones.Pesquisar, "Pesquisar", { pesquisa = "" })
                MenuMais(listOf("Definições" to aoAbrirDefinicoes))
            }
        }

        LazyColumn(
            state = lista,
            modifier = Modifier
                .fillMaxSize()
                .then(if (pesquisa == null) Modifier.nestedScroll(cabecalho.ligacao) else Modifier),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            if (!permissoes.ligar) {
                item(key = "aviso-ligar") {
                    Aviso(
                        "Sem permissão para ligar: as chamadas abrem no Telefone com o número escrito.",
                        "Permitir",
                        { aoPedirPermissao(android.Manifest.permission.CALL_PHONE) },
                        Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
            if (!permissoes.registo) {
                item(key = "sem-registo") {
                    Box(Modifier.padding(12.dp)) {
                        CartaoVazio(
                            Icones.Relogio,
                            "Sem acesso ao registo de chamadas",
                            "Para ver aqui as chamadas recentes, permite o acesso ao registo de chamadas.",
                            "Permitir",
                        ) { aoPedirPermissao(android.Manifest.permission.READ_CALL_LOG) }
                    }
                }
            } else {
                if (!definicoes.dicaVista && pesquisa == null) {
                    item(key = "dica") {
                        CartaoDica(definicoes.trocarGestos, aoDispensarDica, Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 4.dp))
                    }
                }
                if (estado.carregado && grupos.isEmpty()) {
                    item(key = "vazio") {
                        Box(Modifier.padding(12.dp)) {
                            if (pesquisa.isNullOrEmpty()) {
                                CartaoVazio(Icones.Relogio, "Ainda não há chamadas", "As chamadas que fizeres e receberes aparecem aqui.")
                            } else {
                                CartaoVazio(Icones.Pesquisar, "Sem resultados", "Nada encontrado para “$pesquisa”.")
                            }
                        }
                    }
                }
            }

            grupos.forEach { grupo ->
                item(key = grupo.chave, contentType = "dia") {
                    RotuloGrupo(grupo.titulo, Modifier.padding(start = 28.dp, top = 14.dp, bottom = 8.dp))
                }
                itemsIndexed(grupo.entradas, key = { _, e -> e.chave }, contentType = { _, _ -> "linha" }) { i, e ->
                    LinhaRecente(
                        entrada = e,
                        primeiro = i == 0,
                        ultimo = i == grupo.entradas.lastIndex,
                        aberta = aberta == e.chave,
                        aoTocar = { aberta = if (aberta == e.chave) null else e.chave },
                    )
                }
            }
        }
    }
}

@Composable
private fun LinhaRecente(
    entrada: EntradaRecente,
    primeiro: Boolean,
    ultimo: Boolean,
    aberta: Boolean,
    aoTocar: () -> Unit,
) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    val perdida = entrada.tipo == CallLog.Calls.MISSED_TYPE
    val textoTipo = RegistoChamadas.textoTipo(entrada.tipo)
    val sub = buildString {
        append(textoTipo)
        entrada.tipoNumero?.let { append(" · ").append(it) }
        if (entrada.contagem > 1) append(" (").append(entrada.contagem).append(')')
    }

    Column(
        Modifier
            .padding(horizontal = 12.dp)
            .clip(formaCartao(primeiro, ultimo))
            .background(cores.cartao),
    ) {
        LinhaDeslizante(
            altura = 68.dp,
            descricao = "${entrada.titulo}, $sub, ${entrada.hora}",
            gestosAtivos = !entrada.privado,
            aoLigar = { acoes.ligar(entrada.numero) },
            aoMensagem = { acoes.mensagem(entrada.numero) },
            aoTocar = aoTocar,
            menu = if (entrada.privado) null else { fechar ->
                ItemMenu("Copiar número", Icones.Copiar) { fechar(); acoes.copiar(entrada.numero) }
                if (!entrada.conhecido) {
                    ItemMenu("Adicionar aos contactos", Icones.PessoaMais) { fechar(); acoes.adicionarAosContactos(entrada.numero) }
                }
                ItemMenu("Ver no Telefone", Icones.Telefone) { fechar(); acoes.verNoTelefone(entrada.numero) }
            },
        ) {
            Avatar(entrada.nome, entrada.fotoUri, 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    entrada.titulo,
                    color = if (perdida) cores.naoAtendida else cores.texto,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        iconeTipo(entrada.tipo),
                        contentDescription = null,
                        tint = if (perdida) cores.naoAtendida else cores.textoSecundario,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(sub, color = cores.textoSecundario, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text(entrada.hora, color = cores.textoSecundario, fontSize = 14.sp)
        }
        AnimatedVisibility(
            visible = aberta,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            FilaAcoes(
                inicio = 80.dp,
                aoLigar = { acoes.ligar(entrada.numero) },
                aoMensagem = { acoes.mensagem(entrada.numero) },
                aoDetalhes = { acoes.detalhes(entrada) },
            )
        }
        if (!ultimo) Divisoria(80.dp)
    }
}

private fun iconeTipo(tipo: Int): ImageVector = when (tipo) {
    CallLog.Calls.OUTGOING_TYPE -> Icones.Saida
    CallLog.Calls.REJECTED_TYPE -> Icones.Rejeitada
    CallLog.Calls.BLOCKED_TYPE -> Icones.Bloqueada
    CallLog.Calls.VOICEMAIL_TYPE -> Icones.CorreioVoz
    else -> Icones.Entrada
}

/** Cartão de dica dos gestos (só aparece até carregar em "Percebi"). */
@Composable
private fun CartaoDica(trocar: Boolean, aoDispensar: () -> Unit, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(cores.dica)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Liga ou escreve com um gesto", color = cores.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LinhaDica(
                Icones.SetaDireita, if (trocar) cores.mensagem else cores.ligar, Color.White,
                if (trocar) "Desliza para a direita para mensagem" else "Desliza para a direita para ligar",
            )
            LinhaDica(
                Icones.SetaEsquerda, if (trocar) cores.ligar else cores.mensagem, Color.White,
                if (trocar) "Desliza para a esquerda para ligar" else "Desliza para a esquerda para mensagem",
            )
            LinhaDica(Icones.Ponto, cores.neutro, cores.texto, "Toca para ver mais opções")
        }
        Box(
            Modifier
                .align(Alignment.End)
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(cores.separadorSelecionado)
                .clickable(role = Role.Button, onClick = aoDispensar)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Percebi", color = cores.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LinhaDica(icone: ImageVector, fundo: Color, cor: Color, texto: String) {
    val cores = LocalCores.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(fundo), contentAlignment = Alignment.Center) {
            Icon(icone, contentDescription = null, tint = cor, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(texto, color = cores.dicaTexto, fontSize = 14.sp)
    }
}

@Composable
private fun BarraPesquisa(valor: String, aoMudar: (String) -> Unit, aoFechar: () -> Unit) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    Row(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(start = 6.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BotaoIcone(Icones.Voltar, "Fechar pesquisa", aoFechar)
        Spacer(Modifier.width(4.dp))
        CampoPesquisa(
            valor = valor,
            aoMudar = aoMudar,
            sugestao = "Procurar nome ou número",
            modifier = Modifier.weight(1f),
            campoModifier = Modifier.focusRequester(foco),
        )
    }
}

/** Filtra por nome (sem acentos) ou por dígitos do número. */
private fun filtrar(grupos: List<GrupoDia>, consulta: String): List<GrupoDia> {
    val q = consulta.trim()
    if (q.isEmpty()) return grupos
    val texto = Numeros.paraBusca(q)
    val digitos = q.filter { it.isDigit() }
    return grupos.mapNotNull { g ->
        val e = g.entradas.filter { en ->
            (en.nome != null && Numeros.paraBusca(en.nome).contains(texto)) ||
                (digitos.isNotEmpty() && en.numero.filter { it.isDigit() }.contains(digitos))
        }
        if (e.isEmpty()) null else g.copy(entradas = e)
    }
}
