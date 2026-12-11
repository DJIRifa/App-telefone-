package pt.joao.ligarrapido.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** Um número de telefone de um contacto. */
data class NumeroTelefone(
    val numero: String,
    val normalizado: String?,
    /** ContactsContract.CommonDataKinds.Phone.TYPE_* */
    val tipo: Int,
    val etiqueta: String?,
    val principal: Boolean,
)

data class Contacto(
    val id: Long,
    val chave: String,
    val nome: String,
    val fotoUri: String?,
    val favorito: Boolean,
    val numeros: List<NumeroTelefone>,
    /** Letra do índice ("A".."Z" ou "#"). */
    val letra: String,
    /** Nome em minúsculas e sem acentos, para pesquisar. */
    val nomeBusca: String,
) {
    /** Número usado pelos gestos: o único que existe ou o marcado como principal. Null = é preciso escolher. */
    val numeroPrincipal: NumeroTelefone?
        get() = numeros.singleOrNull() ?: numeros.firstOrNull { it.principal }

    val primeiroNome: String get() = nome.trim().substringBefore(' ')
}

/** Uma linha do CallLog.Calls, tal como vem do sistema. */
data class Chamada(
    val id: Long,
    val numero: String,
    val data: Long,
    val tipo: Int,
    val nomeCache: String?,
    val tipoNumeroCache: Int,
    val etiquetaCache: String?,
    val lookupUriCache: String?,
    val fotoCache: String?,
    val apresentacao: Int,
)

/** Uma linha do ecrã Recentes (pode juntar várias chamadas seguidas do mesmo número). */
data class EntradaRecente(
    val chave: String,
    val numero: String,
    val numeroFormatado: String,
    /** Null quando o número não é conhecido. */
    val nome: String?,
    val contacto: Contacto?,
    val lookupUri: String?,
    val fotoUri: String?,
    val tipo: Int,
    val data: Long,
    val hora: String,
    val contagem: Int,
    val tipoNumero: String?,
    val privado: Boolean,
) {
    val titulo: String get() = nome ?: numeroFormatado
    val conhecido: Boolean get() = contacto != null || lookupUri != null
}

data class GrupoDia(val chave: String, val titulo: String, val entradas: List<EntradaRecente>)

data class EstadoRecentes(
    val carregado: Boolean = false,
    val grupos: List<GrupoDia> = emptyList(),
    val ultimoEfetuado: String? = null,
)

data class EstadoContactos(
    val carregado: Boolean = false,
    val lista: List<Contacto> = emptyList(),
    val indice: Map<String, Pair<Contacto, NumeroTelefone>> = emptyMap(),
) {
    val favoritos: List<Contacto> get() = lista.filter { it.favorito }
}

data class Permissoes(
    val registo: Boolean = false,
    val contactos: Boolean = false,
    val ligar: Boolean = false,
    val estadoTelefone: Boolean = false,
) {
    val principaisTodas: Boolean get() = registo && contactos && ligar

    companion object {
        val PRINCIPAIS = arrayOf(
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.CALL_PHONE,
        )

        fun ler(c: Context) = Permissoes(
            registo = tem(c, Manifest.permission.READ_CALL_LOG),
            contactos = tem(c, Manifest.permission.READ_CONTACTS),
            ligar = tem(c, Manifest.permission.CALL_PHONE),
            estadoTelefone = tem(c, Manifest.permission.READ_PHONE_STATE),
        )

        private fun tem(c: Context, p: String) =
            ContextCompat.checkSelfPermission(c, p) == PackageManager.PERMISSION_GRANTED
    }
}
