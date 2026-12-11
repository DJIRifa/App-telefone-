package pt.joao.ligarrapido

import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pt.joao.ligarrapido.data.Permissoes
import pt.joao.ligarrapido.data.Tema
import pt.joao.ligarrapido.ui.Acoes
import pt.joao.ligarrapido.ui.AcoesHost
import pt.joao.ligarrapido.ui.LocalAcoes
import pt.joao.ligarrapido.ui.LocalDefinicoes
import pt.joao.ligarrapido.ui.LocalVibracao
import pt.joao.ligarrapido.ui.Vibracao
import pt.joao.ligarrapido.ui.componentes.BarraSeparadores
import pt.joao.ligarrapido.ui.componentes.ConteudoSeparadores
import pt.joao.ligarrapido.ui.componentes.Separador
import pt.joao.ligarrapido.ui.componentes.mostrarSe
import pt.joao.ligarrapido.ui.contactos.EcraContactos
import pt.joao.ligarrapido.ui.definicoes.EcraDefinicoes
import pt.joao.ligarrapido.ui.permissoes.EcraPermissoes
import pt.joao.ligarrapido.ui.recentes.EcraRecentes
import pt.joao.ligarrapido.ui.teclado.EcraTeclado
import pt.joao.ligarrapido.ui.tema.LocalCores
import pt.joao.ligarrapido.ui.tema.TemaLigarRapido

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val acoes = Acoes(this, vm.pais)
        val vibracao = Vibracao(this)
        setContent { App(this, vm, acoes, vibracao) }
        esperarPeloPrimeiroEcra()
    }

    /**
     * Mantém o ecrã de arranque do sistema até as definições e os recentes estarem lidos (no
     * máximo 0,8 s). Assim a app abre já com a lista, em vez de aparecer vazia e encher aos saltos.
     */
    private fun esperarPeloPrimeiroEcra() {
        val conteudo = findViewById<View>(android.R.id.content)
        val inicio = SystemClock.uptimeMillis()
        conteudo.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val pronto = vm.pronto || SystemClock.uptimeMillis() - inicio > 800
                if (pronto) conteudo.viewTreeObserver.removeOnPreDrawListener(this)
                return pronto
            }
        })
    }

    override fun onResume() {
        super.onResume()
        // As permissões podem ter mudado nas definições do sistema.
        vm.atualizar()
    }
}

/**
 * Pede permissões. Se o sistema responder logo "não" sem mostrar nada (recusada para sempre),
 * abre as definições da app para a pessoa a ativar lá.
 */
private class PedidoPermissoes {
    var lancador: ((Array<String>) -> Unit)? = null
    var inicio = 0L
    var abrirDefinicoesSeBloqueada = false
    var depois: (() -> Unit)? = null

    fun pedir(permissoes: Array<String>, abrirDefinicoesSeBloqueada: Boolean, depois: (() -> Unit)? = null) {
        this.abrirDefinicoesSeBloqueada = abrirDefinicoesSeBloqueada
        this.depois = depois
        inicio = SystemClock.elapsedRealtime()
        lancador?.invoke(permissoes)
    }
}

@Composable
private fun rememberPedidoPermissoes(acoes: Acoes, aoTerminar: () -> Unit): PedidoPermissoes {
    val pedido = remember { PedidoPermissoes() }
    val lancador = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        val recusadas = r.filterValues { !it }
        if (recusadas.isNotEmpty() && pedido.abrirDefinicoesSeBloqueada &&
            SystemClock.elapsedRealtime() - pedido.inicio < 400
        ) {
            acoes.aviso("Ativa a permissão em Permissões")
            acoes.abrirDefinicoesApp()
        }
        aoTerminar()
        pedido.depois?.invoke()
        pedido.depois = null
    }
    pedido.lancador = { lancador.launch(it) }
    return pedido
}

@Composable
private fun App(activity: ComponentActivity, vm: AppViewModel, acoes: Acoes, vibracao: Vibracao) {
    val definicoes by vm.definicoes.collectAsStateWithLifecycle()
    val def = definicoes
    if (def == null) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    val escuro = when (def.tema) {
        Tema.ESCURO -> true
        Tema.CLARO -> false
        Tema.SISTEMA -> isSystemInDarkTheme()
    }
    DisposableEffect(escuro) {
        val transparente = android.graphics.Color.TRANSPARENT
        val estilo = if (escuro) SystemBarStyle.dark(transparente) else SystemBarStyle.light(transparente, transparente)
        activity.enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
        onDispose {}
    }

    val permissoes by vm.permissoes.collectAsStateWithLifecycle()
    SideEffect {
        acoes.definicoes = def
        acoes.podeLigar = permissoes.ligar
        acoes.podeLerSim = permissoes.estadoTelefone
    }
    val pedido = rememberPedidoPermissoes(acoes) { vm.atualizar() }

    TemaLigarRapido(escuro) {
        CompositionLocalProvider(
            LocalAcoes provides acoes,
            LocalDefinicoes provides def,
            LocalVibracao provides vibracao,
        ) {
            if (!def.boasVindasVistas && !permissoes.principaisTodas) {
                EcraPermissoes(
                    aoContinuar = {
                        pedido.pedir(Permissoes.PRINCIPAIS, abrirDefinicoesSeBloqueada = false) {
                            vm.definir { boasVindasVistas() }
                        }
                    },
                    aoAgoraNao = { vm.definir { boasVindasVistas() } },
                )
            } else {
                Principal(vm, permissoes) { p -> pedido.pedir(arrayOf(p), abrirDefinicoesSeBloqueada = true) }
            }
            AcoesHost(acoes)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Principal(vm: AppViewModel, permissoes: Permissoes, pedirPermissao: (String) -> Unit) {
    val cores = LocalCores.current
    val definicoes = LocalDefinicoes.current
    var separador by rememberSaveable { mutableStateOf(Separador.RECENTES) }
    var definicoesAbertas by rememberSaveable { mutableStateOf(false) }

    val recentes by vm.recentes.collectAsStateWithLifecycle()
    val contactos by vm.contactos.collectAsStateWithLifecycle()
    val t9 by vm.t9.collectAsStateWithLifecycle()

    Box(
        Modifier
            .fillMaxSize()
            .background(cores.fundo),
    ) {
        BackHandler(enabled = !definicoesAbertas && separador != Separador.RECENTES) { separador = Separador.RECENTES }

        // Os separadores ficam montados por baixo das definições: ao voltar está tudo como estava.
        Column(Modifier.fillMaxSize().mostrarSe(!definicoesAbertas)) {
            ConteudoSeparadores(
                atual = separador,
                visivel = !definicoesAbertas,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) { s ->
                when (s) {
                    Separador.TECLADO -> EcraTeclado(t9, recentes.ultimoEfetuado)
                    Separador.RECENTES -> EcraRecentes(
                        estado = recentes,
                        permissoes = permissoes,
                        aoDispensarDica = { vm.definir { dicaVista(true) } },
                        aoAbrirDefinicoes = { definicoesAbertas = true },
                        aoPedirPermissao = pedirPermissao,
                    )
                    Separador.CONTACTOS -> EcraContactos(
                        estado = contactos,
                        permissoes = permissoes,
                        aoAbrirDefinicoes = { definicoesAbertas = true },
                        aoPedirPermissao = pedirPermissao,
                    )
                }
            }
            if (WindowInsets.isImeVisible) {
                // Com o teclado aberto (pesquisa), a barra de separadores esconde-se.
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.ime))
            } else {
                BarraSeparadores(separador) { separador = it }
            }
        }

        if (definicoesAbertas) {
            BackHandler { definicoesAbertas = false }
            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                EcraDefinicoes(
                    definicoes = definicoes,
                    permissoes = permissoes,
                    aoVoltar = { definicoesAbertas = false },
                    definir = vm::definir,
                    aoPedirPermissao = pedirPermissao,
                )
            }
        }
    }
}
