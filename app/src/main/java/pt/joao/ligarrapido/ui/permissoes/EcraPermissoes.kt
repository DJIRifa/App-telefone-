package pt.joao.ligarrapido.ui.permissoes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.tema.LocalCores

/** Primeiro arranque: explica cada permissão antes de a pedir. */
@Composable
fun EcraPermissoes(aoContinuar: () -> Unit, aoAgoraNao: () -> Unit) {
    val cores = LocalCores.current
    Column(
        Modifier
            .fillMaxSize()
            .background(cores.fundo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(56.dp))
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(cores.ligar),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icones.Telefone, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Ligar Rápido",
                color = cores.texto,
                fontSize = 32.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Liga e manda mensagens com um gesto. Para isso a app precisa de três autorizações:",
                color = cores.textoSecundario,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(cores.cartao)
                    .padding(vertical = 6.dp),
            ) {
                LinhaPermissao(Icones.Relogio, "Registo de chamadas", "Para mostrar as tuas chamadas recentes.")
                LinhaPermissao(Icones.Pessoa, "Contactos", "Para mostrar nomes, fotos e favoritos.")
                LinhaPermissao(
                    Icones.Telefone, "Fazer chamadas",
                    "Para ligar logo com um gesto. Sem isto, o número abre no Telefone e só tens de carregar em ligar.",
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "A app não tem acesso à Internet: nada sai do telemóvel.",
                color = cores.textoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(cores.ligar)
                .clickable(role = Role.Button, onClick = aoContinuar),
            contentAlignment = Alignment.Center,
        ) {
            Text("Continuar", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(role = Role.Button, onClick = aoAgoraNao),
            contentAlignment = Alignment.Center,
        ) {
            Text("Agora não", color = cores.textoSecundario, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun LinhaPermissao(icone: ImageVector, titulo: String, texto: String) {
    val cores = LocalCores.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.Start,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(cores.separadorSelecionado),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icone, contentDescription = null, tint = cores.texto, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = cores.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(texto, color = cores.textoSecundario, fontSize = 14.sp, lineHeight = 19.sp)
        }
    }
}
