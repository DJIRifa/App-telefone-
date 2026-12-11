package pt.joao.ligarrapido.data

/** Contacto já preparado para pesquisa no teclado (nome em T9 e variantes de cada número). */
class EntradaT9(
    val contacto: Contacto,
    val palavras: List<String>,
    val completo: String,
    val numeros: List<Pair<NumeroTelefone, List<String>>>,
)

data class Sugestao(val contacto: Contacto, val numero: NumeroTelefone?)

object T9 {

    /** Calculado fora do ecrã (no ViewModel), para o teclado abrir sem esperar. Favoritos primeiro. */
    fun indice(contactos: List<Contacto>): List<EntradaT9> =
        contactos.sortedByDescending { it.favorito }.map { c ->
            val palavras = Numeros.t9Palavras(c.nomeBusca)
            EntradaT9(c, palavras, palavras.joinToString(""), c.numeros.map { n -> n to Numeros.variantes(n) })
        }

    /** Contacto cujo número começa pelos dígitos escritos ou cujo nome corresponde em T9. */
    fun sugerir(d: String, entradas: List<EntradaT9>): Sugestao? {
        if (d.length < 2 || d.any { it == '*' || it == '#' }) return null
        for (e in entradas) for ((n, variantes) in e.numeros) {
            if (variantes.any { it.startsWith(d) }) return Sugestao(e.contacto, n)
        }
        if (d.all { it.isDigit() }) {
            for (e in entradas) {
                if (e.palavras.any { it.startsWith(d) } || e.completo.startsWith(d)) {
                    return Sugestao(e.contacto, e.contacto.numeroPrincipal)
                }
            }
        }
        return null
    }
}
