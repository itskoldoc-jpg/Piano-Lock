package com.personal.pianolock

import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        startForegroundService(Intent(this, LockService::class.java))

        setContent {
            PianoLockScreen(
                onUnlock = {
                    finish()
                }
            )
        }
    }
}

@Composable
fun PianoLockScreen(onUnlock: () -> Unit) {
    val secuenciaSecreta = remember {
        listOf("E", "D#", "E", "D#", "E", "B", "D", "C", "A")
    }
    var progreso by remember { mutableIntStateOf(0) }

    val teclasBlancas = listOf(
        "C" to "Do", "D" to "Re", "E" to "Mi",
        "F" to "Fa", "G" to "Sol", "A" to "La", "B" to "Si"
    )
    val teclasNegras = listOf("C#", "D#", null, "F#", "G#", "A#", null)

    fun presionarNota(nota: String) {
        reproducirNota(nota)
        if (nota == secuenciaSecreta[progreso]) {
            progreso++
            if (progreso == secuenciaSecreta.size) {
                onUnlock()
            }
        } else {
            progreso = if (nota == secuenciaSecreta[0]) 1 else 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            repeat(secuenciaSecreta.size) { index ->
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = if (index < progreso) Color(0xFF4CAF50) else Color(0xFF444444),
                            shape = RoundedCornerShape(50)
                        )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                teclasBlancas.forEach { (id, nombre) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, Color.Black, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                            .background(Color.White, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                            .clickable { presionarNota(id) },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = nombre,
                            color = Color.Black,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.6f)
            ) {
                teclasNegras.forEachIndexed { index, notaNegra ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        if (notaNegra != null && index < teclasBlancas.size - 1) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 16.dp)
                                    .width(32.dp)
                                    .fillMaxHeight()
                                    .background(Color(0xFF1A1A1A), RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .border(1.dp, Color.Black, RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .clickable { presionarNota(notaNegra) }
                            )
                        }
                    }
                }
            }
        }
    }
}

fun reproducirNota(nota: String) {
    val frecuencias = mapOf(
        "C" to 523.25, "C#" to 554.37, "D" to 587.33, "D#" to 622.25,
        "E" to 659.25, "F" to 698.46, "F#" to 739.99, "G" to 783.99,
        "G#" to 830.61, "A" to 440.00, "A#" to 466.16, "B" to 493.88
    )
    val freq = frecuencias[nota] ?: return

    thread {
        val sampleRate = 44100
        val duracionSeg = 0.25
        val numSamples = (sampleRate * duracionSeg).toInt()
        val buffer = ShortArray(numSamples)

        for (i in 0 until numSamples) {
            val fadeOut = 1.0 - (i.toDouble() / numSamples)
            val sample = sin(2.0 * PI * i / (sampleRate / freq)) * fadeOut
            buffer[i] = (sample * Short.MAX_VALUE * 0.5).toInt().toShort()
        }

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(buffer, 0, buffer.size)
        audioTrack.play()
        Thread.sleep((duracionSeg * 1000).toLong() + 50)
        audioTrack.release()
    }
}
