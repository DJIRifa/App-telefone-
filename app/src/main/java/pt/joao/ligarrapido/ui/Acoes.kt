package pt.joao.ligarrapido.ui

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.data.Contacto
import pt.joao.ligarrapido.data.Definicoes
import pt.joao.ligarrapido.data.EntradaRecente
import pt.joao.ligarrapido.data.Numeros
import pt.joao.ligarrapido.ui.componentes.Avatar
import pt.joao.ligarrapido.ui.tema.LocalCores

enum class TipoAcao { LIGAR, MENSAGEM }

data class EscolhaNumero(val contacto: Contacto, val acao: TipoAcao)

data class ContaSim(val conta: PhoneAccountHandle, val nome: String)

data class EscolhaSim(val numero: String, val contas: List<ContaSim>)

/**
 * Tudo o que a app faz "para fora": ligar, mensagem, detalhes, copiar…
 * A app de telefone do sistema continua a mostrar o ecrã da chamada.
 */
class Acoes(private val context: Context, val pais: String) {

    var definicoes: Definicoes = Definicoes()
    var podeLigar: Boolean = false
    var podeLerSim: Boolean = false

    /** Contacto com vários números e sem principal: folha para escolher. */
    var escolhaNumero by mutableStateOf<EscolhaNumero?>(null)

    /** "Perguntar sempre o SIM" com mais de um SIM. */
    var escolhaSim by mutableStateOf<EscolhaSim?>(null)

    fun formatar(numero: String) = Numeros.formatar(numero, pais)

    fun ligar(numero: String) {
        if (numero.isBlank()) {
            aviso("Este número não está disponível")
            return
        }
        if (!podeLigar) {
            // Sem CALL_PHONE: abre o Telefone com o número já escrito.
            abrir(Intent(Intent.ACTION_DIAL, uriTel(numero)))
            return
        }
        if (definicoes.perguntarSim && podeLerSim) {
            val contas = contasSim()
            if (contas.size > 1) {
                escolhaSim = EscolhaSim(numero, contas)
                return
            }
        }
        ligarCom(numero, null)
    }

    fun ligarCom(numero: String, conta: PhoneAccountHandle?) {
        val intent = Intent(Intent.ACTION_CALL, uriTel(numero))
        if (conta != null) intent.putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, conta)
        try {
            context.startActivity(intent)
        } catch (e: SecurityException) {
            abrir(Intent(Intent.ACTION_DIAL, uriTel(numero)))
        } catch (e: ActivityNotFoundException) {
            aviso("Não há nenhuma app para fazer chamadas")
        }
    }

    fun mensagem(numero: String) {
        if (numero.isBlank()) {
            aviso("Este número não está disponível")
            return
        }
        abrir(Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", numero, null)), "Não há nenhuma app de mensagens")
    }

    fun ligarContacto(c: Contacto) {
        val n = c.numeroPrincipal
        when {
            n != null -> ligar(n.numero)
            c.numeros.isEmpty() -> aviso("${c.nome} não tem número")
            else -> escolhaNumero = EscolhaNumero(c, TipoAcao.LIGAR)
        }
    }

    fun mensagemContacto(c: Contacto) {
        val n = c.numeroPrincipal
        when {
            n != null -> mensagem(n.numero)
            c.numeros.isEmpty() -> aviso("${c.nome} não tem número")
            else -> escolhaNumero = EscolhaNumero(c, TipoAcao.MENSAGEM)
        }
    }

    fun detalhesContacto(c: Contacto) {
        val uri = ContactsContract.Contacts.getLookupUri(c.id, c.chave)
        abrir(Intent(Intent.ACTION_VIEW, uri), "Não foi possível abrir o contacto")
    }

    fun detalhes(e: EntradaRecente) {
        when {
            e.contacto != null -> detalhesContacto(e.contacto)
            e.lookupUri != null -> abrir(Intent(Intent.ACTION_VIEW, e.lookupUri.toUri()), "Não foi possível abrir o contacto")
            e.privado -> aviso("Número privado")
            else -> adicionarAosContactos(e.numero)
        }
    }

    fun adicionarAosContactos(numero: String) {
        val intent = Intent(Intent.ACTION_INSERT_OR_EDIT).apply {
            type = ContactsContract.Contacts.CONTENT_ITEM_TYPE
            putExtra(ContactsContract.Intents.Insert.PHONE, numero)
        }
        abrir(intent, "Não há nenhuma app de contactos")
    }

    fun novoContacto() {
        abrir(Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI), "Não há nenhuma app de contactos")
    }

    fun copiar(numero: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Número", numero))
        // A partir do Android 13 o próprio sistema mostra a confirmação.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) aviso("Número copiado")
    }

    fun lerAreaTransferencia(): String? {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return null
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    fun verNoTelefone(numero: String) {
        abrir(Intent(Intent.ACTION_DIAL, uriTel(numero)), "Não há nenhuma app de telefone")
    }

    fun abrirDefinicoesApp() {
        abrir(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }

    fun aviso(texto: String) {
        Toast.makeText(context, texto, Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("MissingPermission")
    fun contasSim(): List<ContaSim> = try {
        val tm = context.getSystemService(TelecomManager::class.java)
        tm?.callCapablePhoneAccounts.orEmpty().mapIndexed { i, h ->
            val nome = tm?.getPhoneAccount(h)?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${i + 1}"
            ContaSim(h, nome)
        }
    } catch (e: SecurityException) {
        emptyList()
    }

    private fun abrir(intent: Intent, erro: String = "Não foi possível abrir") {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            aviso(erro)
        } catch (e: SecurityException) {
            aviso(erro)
        }
    }

    private fun uriTel(numero: String): Uri = Uri.fromParts("tel", numero, null)
}

val LocalAcoes = staticCompositionLocalOf<Acoes> { error("Acoes não fornecidas") }
val LocalDefinicoes = staticCompositionLocalOf { Definicoes() }

/** Folha para escolher o número e diálogo para escolher o SIM. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcoesHost(acoes: Acoes) {
    val cores = LocalCores.current
    val escolha = acoes.escolhaNumero
    if (escolha != null) {
        ModalBottomSheet(
            onDismissRequest = { acoes.escolhaNumero = null },
            containerColor = cores.cartao,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        ) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
                Row(
                    Modifier.padding(horizontal = 24.dp).padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(escolha.contacto.nome, escolha.contacto.fotoUri, 46.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(escolha.contacto.nome, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = cores.texto)
                        Text(
                            if (escolha.acao == TipoAcao.LIGAR) "Para que número queres ligar?" else "Para que número é a mensagem?",
                            fontSize = 14.sp, color = cores.textoSecundario,
                        )
                    }
                }
                escolha.contacto.numeros.forEach { n ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                acoes.escolhaNumero = null
                                if (escolha.acao == TipoAcao.LIGAR) acoes.ligar(n.numero) else acoes.mensagem(n.numero)
                            }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val cor = if (escolha.acao == TipoAcao.LIGAR) cores.ligar else cores.mensagem
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(cor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (escolha.acao == TipoAcao.LIGAR) Icones.Telefone else Icones.Mensagem,
                                contentDescription = null, tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(acoes.formatar(n.numero), fontSize = 17.sp, fontWeight = FontWeight.Medium, color = cores.texto)
                            Text(Numeros.etiquetaTipo(n.tipo, n.etiqueta), fontSize = 14.sp, color = cores.textoSecundario)
                        }
                    }
                }
            }
        }
    }

    val sim = acoes.escolhaSim
    if (sim != null) {
        AlertDialog(
            onDismissRequest = { acoes.escolhaSim = null },
            shape = RoundedCornerShape(26.dp),
            containerColor = cores.cartao,
            title = { Text("Ligar com que SIM?", color = cores.texto) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(acoes.formatar(sim.numero), color = cores.textoSecundario, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    sim.contas.forEach { c ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cores.botaoAcao)
                                .clickable {
                                    acoes.escolhaSim = null
                                    acoes.ligarCom(sim.numero, c.conta)
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icones.Sim, contentDescription = null, tint = cores.ligarTexto, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(c.nome, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = cores.texto)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { acoes.escolhaSim = null }) { Text("Cancelar", color = cores.mensagemTexto) }
            },
        )
    }
}
