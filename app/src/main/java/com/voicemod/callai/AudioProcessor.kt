package com.voicemod.callai

import be.tarsos.dsp.AudioEvent
import be.tarsos.dsp.io.jvm.AudioDispatcherFactory
import be.tarsos.dsp.io.jvm.WaveformWriter
import be.tarsos.dsp.pitch.PitchDetectionHandler
import be.tarsos.dsp.pitch.PitchDetectionResult
import be.tarsos.dsp.pitch.PitchProcessor
import be.tarsos.dsp.processing.AudioProcessor
import be.tarsos.dsp.processing.RateTransposer
import be.tarsos.dsp.processing.effects.DelayEffect
import be.tarsos.dsp.synthesis.FormantShifter
import be.tarsos.dsp.synthesis.PitchShifter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.round

/**
 * Clase encargada de procesar archivos de audio para aplicar efectos de voz.
 */
class AudioProcessor {

    suspend fun applyEffect(
        inputPath: String,
        outputPath: String,
        voiceModel: VoiceModel,
        onProgress: (Float) -> Unit,
        onFinished: (Boolean, String?) -> Unit
    ) {
        withContext(Dispatchers.IO) {
            try {
                val inputFile = File(inputPath)
                val sampleRate = 44100f
                val bufferSize = 2048
                val overlap = 0

                val dispatcher = AudioDispatcherFactory.fromFile(inputFile, bufferSize, overlap)
                val format = dispatcher.format

                // Cadena de procesadores de audio
                val processors = mutableListOf<AudioProcessor>()

                // 1. Notificador de Progreso
                val totalBytes = inputFile.length()
                processors.add(AudioProcessor { audioEvent, _ ->
                    val progress = (audioEvent.timeStamp.toFloat() * format.frameSize * format.frameRate) / totalBytes
                    onProgress(progress.coerceIn(0f, 1f))
                    true
                })

                // 2. Cambio de Tono (Pitch Shifter)
                if (voiceModel.pitchFactor != 1.0f) {
                    processors.add(PitchShifter(voiceModel.pitchFactor.toDouble(), sampleRate.toDouble(), bufferSize.toDouble(), overlap.toDouble()))
                }

                // 3. Auto-Tune (Simulado)
                if (voiceModel.autoTune) {
                    processors.add(AutoTuneProcessor(sampleRate, bufferSize))
                }

                // 4. Cambio de Formantes
                if (voiceModel.formantShiftFactor != 1.0f) {
                    processors.add(FormantShifter(sampleRate, bufferSize, voiceModel.formantShiftFactor.toDouble()))
                }

                // 5. Cambio de Velocidad (Rate)
                if (voiceModel.rateFactor != 1.0f) {
                    processors.add(RateTransposer(voiceModel.rateFactor.toDouble()))
                }

                // 6. Reverberación
                if (voiceModel.addReverb) {
                    processors.add(DelayEffect(0.4, 0.2))
                }

                // 7. Escritor de Archivo
                val outputFile = RandomAccessFile(outputPath, "rw")
                processors.add(WaveformWriter(format, outputFile))

                // Añade todos los procesadores al dispatcher
                processors.forEach { dispatcher.addAudioProcessor(it) }

                // Ejecuta el procesamiento
                dispatcher.run()

                onFinished(true, null)

            } catch (e: Exception) {
                e.printStackTrace()
                onFinished(false, e.message)
            }
        }
    }
}

/**
 * Procesador que simula un efecto de Auto-Tune cuantizando el tono a la nota musical más cercana.
 */
private class AutoTuneProcessor(sampleRate: Float, bufferSize: Int) : AudioProcessor {
    private val pitchShifter = PitchShifter(1.0, sampleRate.toDouble(), bufferSize.toDouble(), 0.0)
    private var lastCorrectionFactor = 1.0

    private val pitchHandler = PitchDetectionHandler { result, _ ->
        if (result.pitch > 0) {
            val targetFrequency = closestSemitone(result.pitch)
            lastCorrectionFactor = targetFrequency / result.pitch
        }
        pitchShifter.setPitchShiftFactor(lastCorrectionFactor)
    }

    private val pitchDetector = PitchProcessor(PitchProcessor.PitchEstimationAlgorithm.YIN, sampleRate, bufferSize, pitchHandler)

    override fun process(audioEvent: AudioEvent): Boolean {
        pitchDetector.process(audioEvent)
        pitchShifter.process(audioEvent)
        return true
    }

    override fun processingFinished() {
        pitchDetector.processingFinished()
        pitchShifter.processingFinished()
    }

    private fun closestSemitone(frequency: Float): Double {
        if (frequency == 0f) return 0.0
        // Fórmula para convertir frecuencia a nota MIDI y redondearla
        val midiNote = 69 + 12 * log2(frequency / 440.0)
        val roundedMidi = round(midiNote)
        // Convertir la nota MIDI redondeada de nuevo a frecuencia
        return 440.0 * 2.0.pow((roundedMidi - 69) / 12.0)
    }
}
