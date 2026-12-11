package pt.joao.ligarrapido

import android.app.Application
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pt.joao.ligarrapido.data.Chamada
import pt.joao.ligarrapido.data.Contactos
import pt.joao.ligarrapido.data.Definicoes
import pt.joao.ligarrapido.data.EstadoContactos
import pt.joao.ligarrapido.data.EstadoRecentes
import pt.joao.ligarrapido.data.Numeros
import pt.joao.ligarrapido.data.Permissoes
import pt.joao.ligarrapido.data.RegistoChamadas
import pt.joao.ligarrapido.data.RepositorioDefinicoes
import pt.joao.ligarrapido.data.observar
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val cr = app.contentResolver
    private val repoDefinicoes = RepositorioDefinicoes(app)

    val pais: String = Numeros.paisAtual(app)

    /** Null enquanto ainda não foram lidas do disco. */
    val definicoes: StateFlow<Definicoes?> =
        repoDefinicoes.fluxo.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _permissoes = MutableStateFlow(Permissoes.ler(app))
    val permissoes: StateFlow<Permissoes> = _permissoes.asStateFlow()

    private val hoje = MutableStateFlow(LocalDate.now())

    /** Chamado ao voltar à app e depois de pedir permissões. */
    fun atualizar() {
        _permissoes.value = Permissoes.ler(getApplication())
        hoje.value = LocalDate.now()
    }

    val contactos: StateFlow<EstadoContactos> = _permissoes
        .map { it.contactos }
        .distinctUntilChanged()
        .flatMapLatest { ok ->
            if (!ok) flowOf(EstadoContactos(carregado = true))
            else cr.observar(ContactsContract.Contacts.CONTENT_URI).map { Contactos.carregar(cr) }
        }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoContactos())

    private val chamadas: Flow<List<Chamada>> = _permissoes
        .map { it.registo }
        .distinctUntilChanged()
        .flatMapLatest { ok ->
            if (!ok) flowOf(emptyList())
            else cr.observar(CallLog.Calls.CONTENT_URI).map { RegistoChamadas.carregar(cr) }
        }
        .flowOn(Dispatchers.IO)

    val recentes: StateFlow<EstadoRecentes> = combine(chamadas, contactos, hoje) { ch, ct, dia ->
        EstadoRecentes(
            carregado = true,
            grupos = RegistoChamadas.agrupar(ch, ct.indice, pais, dia),
            ultimoEfetuado = ch.firstOrNull { it.tipo == CallLog.Calls.OUTGOING_TYPE }?.numero,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, EstadoRecentes())

    fun definir(bloco: suspend RepositorioDefinicoes.() -> Unit) {
        viewModelScope.launch { repoDefinicoes.bloco() }
    }
}
