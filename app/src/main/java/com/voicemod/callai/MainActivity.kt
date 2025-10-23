package com.voicemod.callai

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.voicemod.callai.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val audioProcessor = AudioProcessor()

    // Grabación y Reproducción
    private var audioRecord: AudioRecord? = null
    private var mediaPlayer: MediaPlayer? = null
    private var originalAudioPath: String = ""
    private var processedAudioPath: String = ""

    // Estado de la App
    @Volatile
    private var isRecording = false
    private var selectedVoice: VoiceModel? = null

    companion object {
        private const val REQUEST_PERMISSIONS_CODE = 101
        private const val SAMPLE_RATE = 44100
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    private val voiceModels = listOf(
        VoiceModel(name = "Anuel AA", pitchFactor = 0.9f, rateFactor = 0.95f, addReverb = true, autoTune = true),
        VoiceModel(name = "Femenina", pitchFactor = 1.5f, rateFactor = 1.0f, formantShiftFactor = 1.2f),
        VoiceModel(name = "Robótica", pitchFactor = 0.7f, rateFactor = 1.0f, addReverb = true),
        VoiceModel(name = "Demoníaca", pitchFactor = 0.5f, rateFactor = 0.8f, addReverb = true),
        VoiceModel(name = "Caricatura", pitchFactor = 1.8f, rateFactor = 1.2f, formantShiftFactor = 1.1f)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        requestPermissions()
    }

    private fun requestPermissions() {
        val permissions = arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        if (permissions.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) {
            ActivityCompat.requestPermissions(this, permissions, REQUEST_PERMISSIONS_CODE)
        }
    }

    private fun setupUI() {
        binding.playButton.isEnabled = false

        binding.btnAnuel.setOnClickListener { selectVoice(voiceModels[0]) }
        binding.btnFemenina.setOnClickListener { selectVoice(voiceModels[1]) }
        binding.btnRobot.setOnClickListener { selectVoice(voiceModels[2]) }
        binding.btnDemon.setOnClickListener { selectVoice(voiceModels[3]) }
        binding.btnCartoon.setOnClickListener { selectVoice(voiceModels[4]) }

        binding.recordButton.setOnClickListener {
            if (isRecording) stopRecording() else startRecording()
        }

        binding.playButton.setOnClickListener {
            startPlaying()
        }
    }

    private fun selectVoice(voice: VoiceModel) {
        if (isRecording) {
            Toast.makeText(this, "Detén la grabación para cambiar de voz", Toast.LENGTH_SHORT).show()
            return
        }
        selectedVoice = voice
        binding.titleTextView.text = "Voz: ${voice.name}"
        Toast.makeText(this, "Voz '${voice.name}' seleccionada", Toast.LENGTH_SHORT).show()
    }

    private fun startRecording() {
        if (selectedVoice == null) {
            Toast.makeText(this, "Por favor, elige una voz primero", Toast.LENGTH_SHORT).show()
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions()
            return
        }

        isRecording = true
        binding.recordButton.setImageResource(android.R.drawable.ic_media_pause)
        binding.playButton.isEnabled = false
        originalAudioPath = "${externalCacheDir?.absolutePath}/original_audio.wav"
        processedAudioPath = "${externalCacheDir?.absolutePath}/processed_audio.wav"

        lifecycleScope.launch(Dispatchers.IO) {
            writeAudioDataToFile()
        }

        Toast.makeText(applicationContext, "Grabando...", Toast.LENGTH_SHORT).show()
    }

    private suspend fun writeAudioDataToFile() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return

        val bufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        audioRecord = AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT, bufferSize)
        val data = ByteArray(bufferSize)
        val file = File(originalAudioPath)
        val fileOutputStream = FileOutputStream(file)

        audioRecord?.startRecording()

        while (isRecording) {
            val read = audioRecord!!.read(data, 0, bufferSize)
            if (read != AudioRecord.ERROR_INVALID_OPERATION) {
                fileOutputStream.write(data)
            }
        }

        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        fileOutputStream.close()

        // Escribe la cabecera WAV
        val wavHeader = WavHeader(file.length(), SAMPLE_RATE.toLong(), 1, 16)
        wavHeader.writeHeader(file)
    }


    private fun stopRecording() {
        isRecording = false
        binding.recordButton.setImageResource(android.R.drawable.ic_btn_speak_now)
        Toast.makeText(this, "Grabación detenida. Procesando...", Toast.LENGTH_LONG).show()
        processAudio()
    }

    private fun processAudio() {
        if (originalAudioPath.isEmpty() || selectedVoice == null) return

        binding.progressBar.visibility = View.VISIBLE
        binding.progressBar.progress = 0

        lifecycleScope.launch {
            audioProcessor.applyEffect(
                inputPath = originalAudioPath,
                outputPath = processedAudioPath,
                voiceModel = selectedVoice!!,
                onProgress = { progress ->
                    runOnUiThread { binding.progressBar.progress = (progress * 100).toInt() }
                },
                onFinished = { success, error ->
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        if (success) {
                            Toast.makeText(applicationContext, "Procesamiento completado!", Toast.LENGTH_SHORT).show()
                            binding.playButton.isEnabled = true
                        } else {
                            Toast.makeText(applicationContext, "Error en el procesamiento: $error", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
        }
    }

    private fun startPlaying() {
        if (processedAudioPath.isEmpty()) return

        mediaPlayer = MediaPlayer().apply {
            try {
                setDataSource(processedAudioPath)
                prepare()
                start()
                Toast.makeText(applicationContext, "Reproduciendo...", Toast.LENGTH_SHORT).show()
                setOnCompletionListener {
                    binding.playButton.setImageResource(android.R.drawable.ic_media_play)
                }
            } catch (e: Exception) {
                Toast.makeText(applicationContext, "Error al reproducir: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        binding.playButton.setImageResource(android.R.drawable.ic_media_pause)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSIONS_CODE) {
            if (!(grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                Toast.makeText(this, "Los permisos son necesarios para usar la app", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRecording = false
        audioRecord?.release()
        mediaPlayer?.release()
        File(originalAudioPath).delete()
        File(processedAudioPath).delete()
    }
}
