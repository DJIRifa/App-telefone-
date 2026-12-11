package pt.joao.ligarrapido.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class Tema(val titulo: String) { ESCURO("Escuro"), CLARO("Claro"), SISTEMA("Sistema") }

data class Definicoes(
    /** false: direita = ligar, esquerda = mensagem. true: ao contrário. */
    val trocarGestos: Boolean = false,
    val vibracao: Boolean = true,
    val perguntarSim: Boolean = false,
    val tema: Tema = Tema.ESCURO,
    val dicaVista: Boolean = false,
    val boasVindasVistas: Boolean = false,
)

private val Context.armazem by preferencesDataStore(name = "definicoes")

class RepositorioDefinicoes(private val context: Context) {

    private object Chaves {
        val troca = booleanPreferencesKey("trocar_gestos")
        val vibracao = booleanPreferencesKey("vibracao")
        val sim = booleanPreferencesKey("perguntar_sim")
        val tema = stringPreferencesKey("tema")
        val dica = booleanPreferencesKey("dica_vista")
        val boasVindas = booleanPreferencesKey("boas_vindas_vistas")
    }

    val fluxo: Flow<Definicoes> = context.armazem.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            Definicoes(
                trocarGestos = p[Chaves.troca] ?: false,
                vibracao = p[Chaves.vibracao] ?: true,
                perguntarSim = p[Chaves.sim] ?: false,
                tema = Tema.entries.firstOrNull { it.name == p[Chaves.tema] } ?: Tema.ESCURO,
                dicaVista = p[Chaves.dica] ?: false,
                boasVindasVistas = p[Chaves.boasVindas] ?: false,
            )
        }

    suspend fun trocarGestos(v: Boolean) = context.armazem.edit { it[Chaves.troca] = v }
    suspend fun vibracao(v: Boolean) = context.armazem.edit { it[Chaves.vibracao] = v }
    suspend fun perguntarSim(v: Boolean) = context.armazem.edit { it[Chaves.sim] = v }
    suspend fun tema(v: Tema) = context.armazem.edit { it[Chaves.tema] = v.name }
    suspend fun dicaVista(v: Boolean) = context.armazem.edit { it[Chaves.dica] = v }
    suspend fun boasVindasVistas() = context.armazem.edit { it[Chaves.boasVindas] = true }
}
