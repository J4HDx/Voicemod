package com.voicemod.callai

/**
 * Data class para definir los parámetros de un efecto de voz.
 *
 * @property name Nombre del efecto (ej. "Voz Robótica").
 * @property pitchFactor Factor de cambio de tono. 1.0 es normal, < 1.0 es más grave, > 1.0 es más agudo.
 * @property rateFactor Factor de cambio de velocidad. 1.0 es normal.
 * @property formantShiftFactor Factor de cambio de formantes. 1.0 es normal. > 1.0 para voces más "pequeñas" o femeninas.
 * @property addReverb Booleano para añadir o no efecto de reverberación.
 * @property autoTune Booleano para simular un efecto de Auto-Tune.
 */
data class VoiceModel(
    val name: String,
    val pitchFactor: Float = 1.0f,
    val rateFactor: Float = 1.0f,
    val formantShiftFactor: Float = 1.0f,
    val addReverb: Boolean = false,
    val autoTune: Boolean = false
)
