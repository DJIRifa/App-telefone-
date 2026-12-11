package pt.joao.ligarrapido.ui.componentes

import android.content.Context
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pt.joao.ligarrapido.ui.Icones
import pt.joao.ligarrapido.ui.tema.LocalCores

private val PALETA = listOf(
    Color(0xFF3F51B5), Color(0xFF00796B), Color(0xFF8E44AD), Color(0xFFC2185B),
    Color(0xFF5D4037), Color(0xFF1565C0), Color(0xFF00838F),
)

/** Cor fixa calculada a partir do nome. */
fun corDoNome(nome: String): Color = PALETA[Math.floorMod(nome.trim().hashCode(), PALETA.size)]

fun inicial(nome: String): String {
    val t = nome.trim()
    if (t.isEmpty()) return "?"
    val cp = t.codePointAt(0)
    return String(Character.toChars(cp)).uppercase()
}

/**
 * Foto do contacto se existir; senão círculo com a inicial.
 * [nome] null = número desconhecido (círculo cinzento com uma pessoa).
 */
@Composable
fun Avatar(nome: String?, fotoUri: String?, tamanho: Dp, modifier: Modifier = Modifier) {
    val cores = LocalCores.current
    val foto = fotoUri?.let { rememberFoto(it) }
    Box(
        modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(if (nome == null) cores.avatarDesconhecido else corDoNome(nome)),
        contentAlignment = Alignment.Center,
    ) {
        when {
            foto != null -> Image(foto, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            nome == null -> Icon(Icones.Pessoa, contentDescription = null, tint = Color.White, modifier = Modifier.size(tamanho * 0.52f))
            else -> Text(
                inicial(nome),
                color = Color.White,
                fontSize = (tamanho.value * 0.39f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

private object CacheFotos {
    private val cache = LruCache<String, ImageBitmap>(160)
    private val falhadas = HashSet<String>()

    fun obter(uri: String): ImageBitmap? = cache.get(uri)

    fun carregar(context: Context, uri: String): ImageBitmap? {
        cache.get(uri)?.let { return it }
        synchronized(falhadas) { if (uri in falhadas) return null }
        val bmp = try {
            context.contentResolver.openInputStream(uri.toUri())?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) {
            null
        }
        if (bmp == null) {
            synchronized(falhadas) { falhadas += uri }
            return null
        }
        return bmp.asImageBitmap().also { cache.put(uri, it) }
    }
}

@Composable
private fun rememberFoto(uri: String): ImageBitmap? {
    val context = LocalContext.current
    val foto by produceState(initialValue = CacheFotos.obter(uri), uri) {
        if (value == null) value = withContext(Dispatchers.IO) { CacheFotos.carregar(context.applicationContext, uri) }
    }
    return foto
}
