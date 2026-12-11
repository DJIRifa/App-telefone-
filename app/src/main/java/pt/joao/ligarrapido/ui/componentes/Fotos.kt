package pt.joao.ligarrapido.ui.componentes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import kotlin.math.min

/**
 * Fotos dos contactos já reduzidas ao tamanho do avatar e enviadas para a GPU,
 * para o scroll não ter de descodificar nem redimensionar nada.
 */
object Fotos {
    /** Lado mínimo em píxeis: chega para um avatar de 52 dp num ecrã de alta densidade. */
    private const val LADO = 160

    private val cache = LruCache<String, ImageBitmap>(200)
    private val falhadas = HashSet<String>()

    fun obter(uri: String): ImageBitmap? = cache.get(uri)

    /** Descodifica (fora da thread principal) e guarda; devolve null se não houver foto. */
    fun carregar(context: Context, uri: String): ImageBitmap? {
        cache.get(uri)?.let { return it }
        synchronized(falhadas) { if (uri in falhadas) return null }
        val bmp = try {
            descodificar(context, uri)
        } catch (e: Exception) {
            null
        }
        if (bmp == null) {
            synchronized(falhadas) { falhadas += uri }
            return null
        }
        bmp.prepareToDraw()
        return bmp.asImageBitmap().also { cache.put(uri, it) }
    }

    /** Para as primeiras linhas já terem foto quando aparecem. */
    fun preCarregar(context: Context, uris: Collection<String>) {
        for (u in uris) carregar(context, u)
    }

    private fun descodificar(context: Context, uri: String): Bitmap? {
        val cr = context.contentResolver
        val u = uri.toUri()
        // Primeiro só as dimensões (aqui o decodeStream devolve sempre null; o resultado vem em "limites").
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val entrada = cr.openInputStream(u) ?: return null
        entrada.use { BitmapFactory.decodeStream(it, null, limites) }
        val menor = min(limites.outWidth, limites.outHeight)
        if (menor <= 0) return null
        var amostra = 1
        while (menor / (amostra * 2) >= LADO) amostra *= 2
        val opcoes = BitmapFactory.Options().apply { inSampleSize = amostra }
        return cr.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, opcoes) }
    }
}
