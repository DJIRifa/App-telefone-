package pt.joao.ligarrapido.ui.definicoes

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.BuildConfig
import pt.joao.ligarrapido.data.Definicoes
import pt.joao.ligarrapido.data.Permissoes
import pt.joao.ligarrapido.data.RepositorioDefinicoes
import pt.joao.ligarrapido.data.Tema
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.LocalAcoes
import pt.joao.ligarrapido.ui.componentes.BotaoIcone
import pt.joao.ligarrapido.ui.componentes.CabecalhoGrande
import pt.joao.ligarrapido.ui.componentes.Divisoria
import pt.joao.ligarrapido.ui.componentes.RotuloGrupo
import pt.joao.ligarrapido.ui.componentes.rememberEstadoCabecalho
import pt.joao.ligarrapido.ui.tema.LocalCores

@Composable
fun EcraDefinicoes(
    definicoes: Definicoes,
    permissoes: Permissoes,
    aoVoltar: () -> Unit,
    definir: (suspend RepositorioDefinicoes.() -> Unit) -> Unit,
    aoPedirPermissao: (String) -> Unit,
) {
    val cores = LocalCores.current
    val acoes = LocalAcoes.current
    val cabecalho = rememberEstadoCabecalho()

    Column(Modifier.fillMaxSize()) {
        CabecalhoGrande(
            "Definições",
            cabecalho,
            navegacao = { BotaoIcone(Icones.Voltar, "Voltar", aoVoltar) },
        )
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(cabecalho.ligacao),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                Seccao("Gestos") {
                    LinhaInterruptor(
                        titulo = "Trocar direção dos gestos",
                        subtitulo = if (definicoes.trocarGestos) "Direita: mensagem · Esquerda: ligar"
                        else "Direita: ligar · Esquerda: mensagem",
                        valor = definicoes.trocarGestos,
                        aoMudar = { v -> definir { trocarGestos(v) } },
                    )
                    Divisoria(20.dp)
                    LinhaInterruptor(
                        titulo = "Vibração nos gestos",
                        subtitulo = "Vibra quando o gesto vai disparar",
                        valor = definicoes.vibracao,
                        aoMudar = { v -> definir { vibracao(v) } },
                    )
                }
            }
            item {
                Seccao("Chamadas") {
                    val semPermissao = definicoes.perguntarSim && !permissoes.estadoTelefone
                    LinhaInterruptor(
                        titulo = "Perguntar sempre o SIM",
                        subtitulo = if (semPermissao) "Falta autorizar o acesso aos cartões SIM: toca para autorizar"
                        else "Escolhe o cartão antes de cada chamada (dual SIM)",
                        valor = definicoes.perguntarSim,
                        aoMudar = { v ->
                            definir { perguntarSim(v) }
                            if (v && !permissoes.estadoTelefone) aoPedirPermissao(Manifest.permission.READ_PHONE_STATE)
                        },
                    )
                }
            }
            item {
                Seccao("Aspeto") {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                        Text("Tema", color = cores.texto, fontSize = 17.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(cores.botaoAcao)
                                .padding(4.dp)
                                .selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Tema.entries.forEach { t ->
                                val sel = definicoes.tema == t
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (sel) cores.separadorSelecionado else Color.Transparent)
                                        .selectable(selected = sel, role = Role.RadioButton) { definir { tema(t) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        t.titulo,
                                        color = if (sel) cores.texto else cores.textoSecundario,
                                        fontSize = 14.sp,
                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Seccao("Ajuda") {
                    LinhaBotao(
                        Icones.Info,
                        "Mostrar outra vez a dica dos gestos",
                        if (definicoes.dicaVista) "Volta a aparecer no topo de Recentes" else "A dica já está visível em Recentes",
                    ) {
                        definir { dicaVista(false) }
                        acoes.aviso("A dica aparece outra vez em Recentes")
                    }
                }
            }
            item {
                Seccao("Permissões") {
                    LinhaBotao(
                        Icones.Escudo,
                        "Permissões da app",
                        listOf(
                            "Registo de chamadas" to permissoes.registo,
                            "Contactos" to permissoes.contactos,
                            "Fazer chamadas" to permissoes.ligar,
                        ).joinToString("\n") { (nome, ok) -> "$nome: ${if (ok) "sim" else "não"}" },
                    ) { acoes.abrirDefinicoesApp() }
                }
            }
            item {
                Text(
                    "Ligar Rápido ${BuildConfig.VERSION_NAME}\nSem acesso à Internet: nada sai do telemóvel.",
                    color = cores.textoSecundario,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp, start = 24.dp, end = 24.dp),
                )
            }
        }
    }
}

@Composable
private fun Seccao(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) {
    val cores = LocalCores.current
    Column {
        RotuloGrupo(titulo, Modifier.padding(start = 28.dp, top = 14.dp, bottom = 8.dp))
        Column(
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(cores.cartao),
            content = conteudo,
        )
    }
}

@Composable
private fun LinhaInterruptor(titulo: String, subtitulo: String, valor: Boolean, aoMudar: (Boolean) -> Unit) {
    val cores = LocalCores.current
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = valor, role = Role.Switch, onValueChange = aoMudar)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, color = cores.texto, fontSize = 17.sp)
            Spacer(Modifier.height(2.dp))
            Text(subtitulo, color = cores.textoSecundario, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = valor,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = cores.mensagem,
                checkedBorderColor = cores.mensagem,
                uncheckedThumbColor = cores.textoSecundario,
                uncheckedTrackColor = cores.botaoAcao,
                uncheckedBorderColor = cores.textoSecundario,
            ),
        )
    }
}

@Composable
private fun LinhaBotao(icone: ImageVector, titulo: String, subtitulo: String, aoTocar: () -> Unit) {
    val cores = LocalCores.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = aoTocar)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, contentDescription = null, tint = cores.textoSecundario, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = cores.texto, fontSize = 17.sp)
            Spacer(Modifier.height(2.dp))
            Text(subtitulo, color = cores.textoSecundario, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}
