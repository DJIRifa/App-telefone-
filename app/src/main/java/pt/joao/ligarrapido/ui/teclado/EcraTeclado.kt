package pt.joao.ligarrapido.ui.teclado

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.data.Contacto
import pt.joao.ligarrapido.data.NumeroTelefone
import pt.joao.ligarrapido.data.Numeros
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.LocalAcoes
import pt.joao.ligarrapido.ui.LocalVibracao
import pt.joao.ligarrapido.ui.componentes.Avatar
import pt.joao.ligarrapido.ui.tema.LocalCores

private const val MAX_DIGITOS = 20

private val TECLAS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

private class EntradaT9(
    val contacto: Contacto,
    val palavras: List<String>,
    val completo: String,
    val numeros: List<Pair<NumeroTelefone, List<String>>>,
)

private data class Sugestao(val contacto: Contacto, val numero: NumeroTelefone?)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EcraTeclado(contactos: List<Contacto>, ultimoNumero: String?) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    val vibracao = LocalVibracao.current
    var digitos by rememberSaveable { mutableStateOf("") }

    val entradas = remember(contactos) {
        contactos.sortedByDescending { it.favorito }.map { c ->
            val palavras = Numeros.t9Palavras(c.nomeBusca)
            EntradaT9(c, palavras, palavras.joinToString(""), c.numeros.map { n -> n to Numeros.variantes(n) })
        }
    }
    val sugestao = remember(digitos, entradas) { sugerir(digitos, entradas) }

    fun escrever(s: String) {
        vibracao.tecla()
        if (digitos.length < MAX_DIGITOS) digitos += s
    }

    fun colar() {
        val texto = acoes.lerAreaTransferencia()
        val limpo = texto.orEmpty().filter { it.isDigit() || it in "+*#" }.let {
            if (it.startsWith("+")) "+" + it.drop(1).replace("+", "") else it.replace("+", "")
        }.take(MAX_DIGITOS)
        if (limpo.isEmpty()) acoes.aviso("Não há nenhum número para colar") else digitos = limpo
    }

    fun ligar() {
        if (digitos.isEmpty()) {
            // Como no Telefone: com o campo vazio, o botão traz o último número marcado.
            val ultimo = ultimoNumero?.filter { it.isDigit() || it in "+*#" }
            if (ultimo.isNullOrEmpty()) acoes.aviso("Escreve um número") else digitos = ultimo
        } else {
            acoes.ligar(digitos)
        }
    }

    Column(Modifier.fillMaxSize()) {
        // Número e sugestão.
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.Bottom),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val mostrado = Numeros.formatarTeclado(digitos)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClickLabel = "Colar número",
                        onLongClick = { colar() },
                    )
                    .semantics { liveRegion = LiveRegionMode.Polite },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    mostrado,
                    color = cores.texto,
                    fontSize = when {
                        mostrado.length <= 13 -> 36.sp
                        mostrado.length <= 17 -> 30.sp
                        else -> 24.sp
                    },
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
                val s = sugestao
                if (s != null) {
                    Row(
                        Modifier
                            .widthIn(max = 340.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(cores.cartao)
                            .clickable(onClickLabel = "Ligar a ${s.contacto.nome}", role = Role.Button) {
                                if (s.numero != null) acoes.ligar(s.numero.numero) else acoes.ligarContacto(s.contacto)
                            }
                            .padding(start = 6.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(s.contacto.nome, s.contacto.fotoUri, 32.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.contacto.nome,
                            color = cores.texto,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            s.numero?.let { acoes.formatar(it.numero) } ?: "${s.contacto.numeros.size} números",
                            color = cores.textoSecundario,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Teclas.
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            TECLAS.chunked(3).forEach { fila ->
                Row(Modifier.fillMaxWidth()) {
                    fila.forEach { (d, letras) ->
                        Tecla(
                            digito = d,
                            letras = letras,
                            aoTocar = { escrever(d) },
                            aoTocarLongo = if (d == "0") ({ escrever("+") }) else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Ligar (ao centro) e apagar (à direita).
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .height(70.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(cores.ligar)
                        .clickable(onClickLabel = "Ligar", role = Role.Button) { ligar() }
                        .semantics { contentDescription = "Ligar" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icones.Telefone, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                if (digitos.isNotEmpty()) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClickLabel = "Apagar",
                                role = Role.Button,
                                onLongClickLabel = "Apagar tudo",
                                onLongClick = { digitos = "" },
                                onClick = { digitos = digitos.dropLast(1) },
                            )
                            .semantics { contentDescription = "Apagar" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icones.Apagar, contentDescription = null, tint = cores.textoFavorito, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tecla(
    digito: String,
    letras: String,
    aoTocar: () -> Unit,
    aoTocarLongo: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val cores = LocalCores.current
    Column(
        modifier
            .height(76.dp)
            .clip(RoundedCornerShape(38.dp))
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = if (aoTocarLongo != null) "Escrever +" else null,
                onLongClick = aoTocarLongo,
                onClick = aoTocar,
            )
            .semantics { contentDescription = digito },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(digito, color = cores.texto, fontSize = 32.sp, fontWeight = FontWeight.Normal, lineHeight = 34.sp)
        Text(
            letras,
            color = cores.textoSecundario,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
            lineHeight = 13.sp,
            modifier = Modifier.heightIn(min = 13.dp),
        )
    }
}

/** Contacto cujo número começa pelos dígitos escritos ou cujo nome corresponde em T9. */
private fun sugerir(d: String, entradas: List<EntradaT9>): Sugestao? {
    if (d.length < 2 || d.any { it == '*' || it == '#' }) return null
    for (e in entradas) for ((n, variantes) in e.numeros) {
        if (variantes.any { it.startsWith(d) }) return Sugestao(e.contacto, n)
    }
    if (d.all { it.isDigit() }) {
        for (e in entradas) {
            if (e.palavras.any { it.startsWith(d) } || e.completo.startsWith(d)) {
                return Sugestao(e.contacto, e.contacto.numeroPrincipal)
            }
        }
    }
    return null
}
