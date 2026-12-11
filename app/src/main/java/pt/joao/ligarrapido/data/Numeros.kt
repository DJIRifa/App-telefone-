package pt.joao.ligarrapido.data

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager
import java.text.Normalizer
import java.util.Locale

object Numeros {

    /** Chave para comparar números escritos de formas diferentes (+351 912…, 912…). */
    fun chave(numero: String): String {
        val d = numero.filter { it.isDigit() }
        return if (d.length > 9) d.takeLast(9) else d
    }

    fun paisAtual(context: Context): String {
        val tm = context.getSystemService(TelephonyManager::class.java)
        val p = tm?.networkCountryIso?.takeIf { it.isNotBlank() }
            ?: tm?.simCountryIso?.takeIf { it.isNotBlank() }
            ?: Locale.getDefault().country.takeIf { it.isNotBlank() }
            ?: "PT"
        return p.uppercase(Locale.ROOT)
    }

    fun formatar(numero: String, pais: String): String =
        runCatching { PhoneNumberUtils.formatNumber(numero, pais) }.getOrNull() ?: numero

    fun etiquetaTipo(tipo: Int, etiqueta: String?): String = when (tipo) {
        Phone.TYPE_MOBILE -> "Telemóvel"
        Phone.TYPE_HOME -> "Casa"
        Phone.TYPE_WORK -> "Trabalho"
        Phone.TYPE_WORK_MOBILE -> "Telemóvel do trabalho"
        Phone.TYPE_MAIN -> "Principal"
        Phone.TYPE_FAX_HOME, Phone.TYPE_FAX_WORK, Phone.TYPE_OTHER_FAX -> "Fax"
        Phone.TYPE_PAGER, Phone.TYPE_WORK_PAGER -> "Pager"
        Phone.TYPE_OTHER -> "Outro"
        Phone.TYPE_CUSTOM -> etiqueta?.takeIf { it.isNotBlank() } ?: "Outro"
        else -> "Telefone"
    }

    /** Para números desconhecidos em Portugal: 9xx = telemóvel, 2xx = fixo. */
    fun tipoPorPrefixo(numero: String): String? {
        var d = numero.filter { it.isDigit() || it == '+' }
        d = d.removePrefix("+351").removePrefix("00351")
        if (d.length != 9 || !d.all { it.isDigit() }) return null
        return when (d[0]) {
            '9' -> "Telemóvel"
            '2' -> "Fixo"
            else -> null
        }
    }

    fun semAcentos(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARCAS, "")

    fun paraBusca(s: String): String = semAcentos(s).lowercase(Locale.ROOT)

    /** Letra do índice A–Z ("#" para o resto). */
    fun letra(nome: String): String {
        val c = semAcentos(nome.trim()).firstOrNull()?.uppercaseChar() ?: return "#"
        return if (c in 'A'..'Z') c.toString() else "#"
    }

    private val MARCAS = Regex("\\p{Mn}+")

    private val T9 = mapOf(
        'a' to '2', 'b' to '2', 'c' to '2', 'd' to '3', 'e' to '3', 'f' to '3',
        'g' to '4', 'h' to '4', 'i' to '4', 'j' to '5', 'k' to '5', 'l' to '5',
        'm' to '6', 'n' to '6', 'o' to '6', 'p' to '7', 'q' to '7', 'r' to '7', 's' to '7',
        't' to '8', 'u' to '8', 'v' to '8', 'w' to '9', 'x' to '9', 'y' to '9', 'z' to '9',
    )

    /** Cada palavra do nome convertida em dígitos T9 (2=ABC, ...). */
    fun t9Palavras(nomeBusca: String): List<String> =
        nomeBusca.split(' ', '-', '.', '_').filter { it.isNotBlank() }.map { palavra ->
            buildString { palavra.forEach { ch -> if (ch.isDigit()) append(ch) else T9[ch]?.let { append(it) } } }
        }.filter { it.isNotEmpty() }

    /** Formas de escrever o mesmo número, para comparar com o que se escreve no teclado. */
    fun variantes(n: NumeroTelefone): List<String> {
        val base = n.numero.filter { it.isDigit() || it == '+' }
        val lista = mutableListOf(base)
        n.normalizado?.let { lista += it }
        for (b in listOf(base) + listOfNotNull(n.normalizado)) {
            if (b.startsWith("+")) {
                lista += "00" + b.drop(1)
                lista += b.removePrefix("+351")
            }
            lista += b.removePrefix("00351")
        }
        return lista.distinct()
    }

    /** Números do teclado em grupos de 3: 912 000 101 (+351 912 000 101). */
    fun formatarTeclado(d: String): String {
        if (d.isEmpty() || d.any { it == '*' || it == '#' }) return d
        val (prefixo, resto) = when {
            d.startsWith("+351") -> "+351 " to d.drop(4)
            d.startsWith("00351") -> "00351 " to d.drop(5)
            d.startsWith("+") -> "+" to d.drop(1)
            else -> "" to d
        }
        return prefixo + resto.chunked(3).joinToString(" ")
    }

    fun textoPrivado(apresentacao: Int): String = when (apresentacao) {
        android.provider.CallLog.Calls.PRESENTATION_PAYPHONE -> "Telefone público"
        android.provider.CallLog.Calls.PRESENTATION_UNKNOWN -> "Desconhecido"
        else -> "Número privado"
    }
}
