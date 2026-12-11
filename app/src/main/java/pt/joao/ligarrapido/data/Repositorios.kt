package pt.joao.ligarrapido.data

import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.util.Log
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.merge
import java.text.Collator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private const val TAG = "LigarRapido"

/** Emite logo uma vez e depois sempre que o conteúdo do [uri] muda (com um pequeno amortecimento). */
@OptIn(FlowPreview::class)
fun ContentResolver.observar(uri: Uri): Flow<Unit> {
    val mudancas = callbackFlow {
        val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        try {
            registerContentObserver(uri, true, observador)
        } catch (e: SecurityException) {
            Log.w(TAG, "Sem acesso para observar $uri", e)
        }
        awaitClose { unregisterContentObserver(observador) }
    }
    return merge(flowOf(Unit), mudancas.debounce(400))
}

object Contactos {

    private val PROJECAO = arrayOf(
        Phone.CONTACT_ID,
        Phone.LOOKUP_KEY,
        Phone.DISPLAY_NAME_PRIMARY,
        Phone.NUMBER,
        Phone.NORMALIZED_NUMBER,
        Phone.TYPE,
        Phone.LABEL,
        Phone.IS_SUPER_PRIMARY,
        Phone.IS_PRIMARY,
        Phone.STARRED,
        Phone.PHOTO_THUMBNAIL_URI,
    )

    /** Só contactos com número de telefone, ordenados por nome (A–Z, "#" no fim). */
    fun carregar(cr: ContentResolver): EstadoContactos {
        class Acumulador(
            val id: Long, val chave: String, val nome: String, val foto: String?, val favorito: Boolean,
        ) {
            val numeros = LinkedHashMap<String, NumeroTelefone>()
        }

        val porId = LinkedHashMap<Long, Acumulador>()
        try {
            cr.query(Phone.CONTENT_URI, PROJECAO, null, null, null)?.use { c ->
                val iId = c.getColumnIndexOrThrow(Phone.CONTACT_ID)
                val iChave = c.getColumnIndexOrThrow(Phone.LOOKUP_KEY)
                val iNome = c.getColumnIndexOrThrow(Phone.DISPLAY_NAME_PRIMARY)
                val iNum = c.getColumnIndexOrThrow(Phone.NUMBER)
                val iNorm = c.getColumnIndexOrThrow(Phone.NORMALIZED_NUMBER)
                val iTipo = c.getColumnIndexOrThrow(Phone.TYPE)
                val iEtiq = c.getColumnIndexOrThrow(Phone.LABEL)
                val iSuper = c.getColumnIndexOrThrow(Phone.IS_SUPER_PRIMARY)
                val iPrim = c.getColumnIndexOrThrow(Phone.IS_PRIMARY)
                val iFav = c.getColumnIndexOrThrow(Phone.STARRED)
                val iFoto = c.getColumnIndexOrThrow(Phone.PHOTO_THUMBNAIL_URI)
                while (c.moveToNext()) {
                    val numero = c.getString(iNum)?.trim().orEmpty()
                    if (numero.isEmpty()) continue
                    val id = c.getLong(iId)
                    val acc = porId.getOrPut(id) {
                        Acumulador(
                            id = id,
                            chave = c.getString(iChave).orEmpty(),
                            nome = c.getString(iNome)?.takeIf { it.isNotBlank() } ?: numero,
                            foto = c.getString(iFoto),
                            favorito = c.getInt(iFav) == 1,
                        )
                    }
                    val n = NumeroTelefone(
                        numero = numero,
                        normalizado = c.getString(iNorm),
                        tipo = c.getInt(iTipo),
                        etiqueta = c.getString(iEtiq),
                        principal = c.getInt(iSuper) == 1 || c.getInt(iPrim) == 1,
                    )
                    // O mesmo número guardado duas vezes (com e sem +351) conta como um só.
                    val k = Numeros.chave(numero)
                    val existente = acc.numeros[k]
                    if (existente == null || (n.principal && !existente.principal)) acc.numeros[k] = n
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro a ler contactos", e)
            return EstadoContactos(carregado = true)
        }

        return montar(
            porId.values.map { a ->
                Contacto(
                    id = a.id,
                    chave = a.chave,
                    nome = a.nome,
                    fotoUri = a.foto,
                    favorito = a.favorito,
                    numeros = a.numeros.values.toList(),
                    letra = Numeros.letra(a.nome),
                    nomeBusca = Numeros.paraBusca(a.nome),
                )
            },
        )
    }

    /** Ordena por nome (A–Z com acentos no sítio certo, "#" no fim) e cria o índice número → contacto. */
    fun montar(contactos: List<Contacto>): EstadoContactos {
        val collator = Collator.getInstance(Locale.forLanguageTag("pt-PT")).apply { strength = Collator.PRIMARY }
        val lista = contactos.sortedWith(
            compareBy<Contacto> { it.letra == "#" }.thenComparator { x, y -> collator.compare(x.nome, y.nome) },
        )
        val indice = HashMap<String, Pair<Contacto, NumeroTelefone>>()
        for (c in lista) for (n in c.numeros) {
            indice.putIfAbsent(Numeros.chave(n.numero), c to n)
            n.normalizado?.let { indice.putIfAbsent(Numeros.chave(it), c to n) }
        }
        return EstadoContactos(carregado = true, lista = lista, indice = indice)
    }
}

object RegistoChamadas {

    private val PROJECAO = arrayOf(
        CallLog.Calls._ID,
        CallLog.Calls.NUMBER,
        CallLog.Calls.DATE,
        CallLog.Calls.TYPE,
        CallLog.Calls.CACHED_NAME,
        CallLog.Calls.CACHED_NUMBER_TYPE,
        CallLog.Calls.CACHED_NUMBER_LABEL,
        CallLog.Calls.CACHED_LOOKUP_URI,
        CallLog.Calls.CACHED_PHOTO_URI,
        CallLog.Calls.NUMBER_PRESENTATION,
    )

    private const val LIMITE = 800

    fun carregar(cr: ContentResolver): List<Chamada> {
        val uri = CallLog.Calls.CONTENT_URI.buildUpon()
            .appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, LIMITE.toString())
            .build()
        val lista = ArrayList<Chamada>()
        try {
            cr.query(uri, PROJECAO, null, null, "${CallLog.Calls.DATE} DESC")?.use { c ->
                val iId = c.getColumnIndexOrThrow(CallLog.Calls._ID)
                val iNum = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val iData = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val iTipo = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val iNome = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val iTipoN = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NUMBER_TYPE)
                val iEtiq = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_NUMBER_LABEL)
                val iLookup = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_LOOKUP_URI)
                val iFoto = c.getColumnIndexOrThrow(CallLog.Calls.CACHED_PHOTO_URI)
                val iApres = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER_PRESENTATION)
                while (c.moveToNext() && lista.size < LIMITE) {
                    lista += Chamada(
                        id = c.getLong(iId),
                        numero = c.getString(iNum).orEmpty(),
                        data = c.getLong(iData),
                        tipo = c.getInt(iTipo),
                        nomeCache = c.getString(iNome)?.takeIf { it.isNotBlank() },
                        tipoNumeroCache = c.getInt(iTipoN),
                        etiquetaCache = c.getString(iEtiq),
                        lookupUriCache = c.getString(iLookup)?.takeIf { it.isNotBlank() },
                        fotoCache = c.getString(iFoto)?.takeIf { it.isNotBlank() },
                        apresentacao = c.getInt(iApres),
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Erro a ler o registo de chamadas", e)
        }
        return lista
    }

    private val DIAS = arrayOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
    private val MESES = arrayOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

    fun tituloDia(dia: LocalDate, hoje: LocalDate): String = when (dia) {
        hoje -> "Hoje"
        hoje.minusDays(1) -> "Ontem"
        else -> buildString {
            append(DIAS[dia.dayOfWeek.value - 1]).append(", ").append(dia.dayOfMonth).append(' ')
            append(MESES[dia.monthValue - 1])
            if (dia.year != hoje.year) append(' ').append(dia.year)
        }
    }

    fun textoTipo(tipo: Int): String = when (tipo) {
        CallLog.Calls.INCOMING_TYPE -> "Recebida"
        CallLog.Calls.OUTGOING_TYPE -> "Efetuada"
        CallLog.Calls.MISSED_TYPE -> "Não atendida"
        CallLog.Calls.VOICEMAIL_TYPE -> "Correio de voz"
        CallLog.Calls.REJECTED_TYPE -> "Rejeitada"
        CallLog.Calls.BLOCKED_TYPE -> "Bloqueada"
        CallLog.Calls.ANSWERED_EXTERNALLY_TYPE -> "Atendida noutro aparelho"
        else -> "Chamada"
    }

    /**
     * Agrupa por dia ("Hoje", "Ontem", "Seg, 8 dez") e junta chamadas seguidas do mesmo
     * número no mesmo dia numa só linha com contador.
     */
    fun agrupar(
        chamadas: List<Chamada>,
        indice: Map<String, Pair<Contacto, NumeroTelefone>>,
        pais: String,
        hoje: LocalDate,
        zona: ZoneId = ZoneId.systemDefault(),
    ): List<GrupoDia> {
        val grupos = ArrayList<GrupoDia>()
        var dia: LocalDate? = null
        var entradas = ArrayList<EntradaRecente>()
        var ultimaChave: String? = null

        fun fecharDia() {
            val d = dia ?: return
            if (entradas.isNotEmpty()) grupos += GrupoDia("dia-$d", tituloDia(d, hoje), entradas)
        }

        for (ch in chamadas) {
            val quando = Instant.ofEpochMilli(ch.data).atZone(zona)
            val d = quando.toLocalDate()
            if (d != dia) {
                fecharDia()
                dia = d
                entradas = ArrayList()
                ultimaChave = null
            }
            val privado = ch.apresentacao != CallLog.Calls.PRESENTATION_ALLOWED || ch.numero.isBlank()
            val chave = if (privado) "privado-${ch.apresentacao}" else Numeros.chave(ch.numero)
            if (chave == ultimaChave && entradas.isNotEmpty()) {
                val ultima = entradas.last()
                entradas[entradas.lastIndex] = ultima.copy(contagem = ultima.contagem + 1)
                continue
            }
            ultimaChave = chave
            entradas += criarEntrada(ch, privado, indice, pais, "%02d:%02d".format(quando.hour, quando.minute))
        }
        fecharDia()
        return grupos
    }

    private fun criarEntrada(
        ch: Chamada,
        privado: Boolean,
        indice: Map<String, Pair<Contacto, NumeroTelefone>>,
        pais: String,
        hora: String,
    ): EntradaRecente {
        val par = if (privado) null else indice[Numeros.chave(ch.numero)]
        val contacto = par?.first
        val nome = contacto?.nome ?: ch.nomeCache
        val tipoNumero = when {
            privado -> null
            par != null -> Numeros.etiquetaTipo(par.second.tipo, par.second.etiqueta)
            ch.nomeCache != null && (ch.tipoNumeroCache != 0 || !ch.etiquetaCache.isNullOrBlank()) ->
                Numeros.etiquetaTipo(ch.tipoNumeroCache, ch.etiquetaCache)
            pais == "PT" -> Numeros.tipoPorPrefixo(ch.numero)
            else -> null
        }
        return EntradaRecente(
            chave = "c${ch.id}",
            numero = if (privado) "" else ch.numero,
            numeroFormatado = if (privado) Numeros.textoPrivado(ch.apresentacao) else Numeros.formatar(ch.numero, pais),
            nome = nome,
            contacto = contacto,
            lookupUri = ch.lookupUriCache,
            fotoUri = contacto?.fotoUri ?: ch.fotoCache,
            tipo = ch.tipo,
            data = ch.data,
            hora = hora,
            contagem = 1,
            tipoNumero = tipoNumero,
            privado = privado,
        )
    }
}
