package pt.joao.ligarrapido.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf

/** Vibrações curtas: ao passar o limite de um gesto e ao tocar numa tecla. */
class Vibracao(context: Context) {
    private val vibrador: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    fun limite() = vibrar(VibrationEffect.EFFECT_CLICK)

    fun tecla() = vibrar(VibrationEffect.EFFECT_TICK)

    private fun vibrar(efeito: Int) {
        val v = vibrador ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createPredefined(efeito))
        } catch (e: Exception) {
            // Sem vibração: não é grave.
        }
    }
}

val LocalVibracao = staticCompositionLocalOf<Vibracao> { error("Vibracao não fornecida") }
