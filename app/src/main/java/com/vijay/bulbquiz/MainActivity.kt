package com.vijay.bulbquiz

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.sqrt

private val Ink = Color(0xFF20221F)
private val Paper = Color(0xFFFAFAF7)
private val Yellow = Color(0xFFF2D95C)
private val Green = Color(0xFF4DBB74)
private val Muted = Color(0xFF777970)

private data class QuizQuestion(
    val prompt: String,
    val options: List<String>,
    val answerIndex: Int
)

private val questions = listOf(
    QuizQuestion("What is the capital of Japan?", listOf("Seoul", "Tokyo", "Bangkok", "Beijing"), 1),
    QuizQuestion("What is 7 × 8?", listOf("54", "56", "58", "64"), 1),
    QuizQuestion("Which language gives a web page its structure?", listOf("HTML", "CSS", "SQL", "Bash"), 0),
    QuizQuestion("Which planet is known as the Red Planet?", listOf("Venus", "Jupiter", "Mars", "Mercury"), 2),
    QuizQuestion("How many sides does a hexagon have?", listOf("Five", "Six", "Seven", "Eight"), 1)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(background = Paper, surface = Paper)) {
                BulbQuizApp()
            }
        }
    }
}

@Composable
private fun BulbQuizApp() {
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableIntStateOf(-1) }
    var correctAnswers by remember { mutableIntStateOf(0) }
    var answerSubmitted by remember { mutableStateOf(false) }
    var quizFinished by remember { mutableStateOf(false) }
    val tiltLightOn = rememberTiltLight()
    val percentage = correctAnswers * 100 / questions.size
    val bulbColor = if (quizFinished) resultColor(percentage) else Yellow

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("THINKING BULB", fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp, color = Ink)
                Text("QUIZ  /  01", fontSize = 12.sp, color = Muted)
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "A little light\nfor your big ideas.",
                fontSize = 34.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
            Text(
                "Tilt your phone to switch on the bulb.",
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 15.sp,
                color = Muted
            )

            Spacer(Modifier.height(4.dp))
            BulbIllustration(isOn = tiltLightOn, color = bulbColor)
            Text(
                text = if (tiltLightOn) "LIGHT ON" else "TILT TO TURN ON",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
                color = if (tiltLightOn) bulbColor else Muted
            )

            Spacer(Modifier.height(28.dp))
            if (quizFinished) {
                ResultPanel(
                    percentage = percentage,
                    correctAnswers = correctAnswers,
                    onRestart = {
                        questionIndex = 0
                        selectedOption = -1
                        correctAnswers = 0
                        answerSubmitted = false
                        quizFinished = false
                    }
                )
            } else {
                QuestionPanel(
                    questionIndex = questionIndex,
                    selectedOption = selectedOption,
                    answerSubmitted = answerSubmitted,
                    onSelect = { if (!answerSubmitted) selectedOption = it },
                    onContinue = {
                        if (!answerSubmitted) {
                            if (selectedOption == questions[questionIndex].answerIndex) {
                                correctAnswers++
                            }
                            answerSubmitted = true
                        } else if (questionIndex == questions.lastIndex) {
                            quizFinished = true
                        } else {
                            questionIndex++
                            selectedOption = -1
                            answerSubmitted = false
                        }
                    }
                )
            }

            Spacer(Modifier.height(32.dp))
            Text(
                "5 QUESTIONS  ·  1 BULB  ·  1 BRIGHT IDEA",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
                color = Muted
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BulbIllustration(isOn: Boolean, color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
    ) {
        val centerX = size.width / 2f
        val top = 14.dp.toPx()
        val globeTop = 55.dp.toPx()
        val globeBottom = 135.dp.toPx()
        val halfWidth = 34.dp.toPx()

        drawLine(
            color = Color(0xFF777970),
            start = Offset(centerX, top),
            end = Offset(centerX, globeTop),
            strokeWidth = 2.dp.toPx()
        )

        if (isOn) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.32f), color.copy(alpha = 0f)),
                    center = Offset(centerX, (globeTop + globeBottom) / 2f),
                    radius = 95.dp.toPx()
                ),
                radius = 95.dp.toPx(),
                center = Offset(centerX, (globeTop + globeBottom) / 2f)
            )
        }

        val globe = Path().apply {
            moveTo(centerX - 11.dp.toPx(), globeBottom)
            cubicTo(centerX - 11.dp.toPx(), globeBottom - 13.dp.toPx(), centerX - halfWidth, globeTop + 40.dp.toPx(), centerX - halfWidth, globeTop + 25.dp.toPx())
            cubicTo(centerX - halfWidth, globeTop - 8.dp.toPx(), centerX + halfWidth, globeTop - 8.dp.toPx(), centerX + halfWidth, globeTop + 25.dp.toPx())
            cubicTo(centerX + halfWidth, globeTop + 40.dp.toPx(), centerX + 11.dp.toPx(), globeBottom - 13.dp.toPx(), centerX + 11.dp.toPx(), globeBottom)
            close()
        }
        drawPath(globe, color = if (isOn) color else Color(0xFF292B28))
        if (isOn) {
            drawPath(globe, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.5.dp.toPx()))
        }

        val baseTop = globeBottom + 2.dp.toPx()
        drawLine(Color(0xFF777970), Offset(centerX - 12.dp.toPx(), baseTop), Offset(centerX + 12.dp.toPx(), baseTop), 2.dp.toPx())
        drawLine(Color(0xFF777970), Offset(centerX - 10.dp.toPx(), baseTop + 7.dp.toPx()), Offset(centerX + 10.dp.toPx(), baseTop + 7.dp.toPx()), 2.dp.toPx())
        drawLine(Color(0xFF777970), Offset(centerX - 7.dp.toPx(), baseTop + 14.dp.toPx()), Offset(centerX + 7.dp.toPx(), baseTop + 14.dp.toPx()), 2.dp.toPx())
    }
}

@Composable
private fun QuestionPanel(
    questionIndex: Int,
    selectedOption: Int,
    answerSubmitted: Boolean,
    onSelect: (Int) -> Unit,
    onContinue: () -> Unit
) {
    val question = questions[questionIndex]
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE7E7E1), RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("QUESTION ${questionIndex + 1} OF ${questions.size}", fontSize = 11.sp, letterSpacing = 1.sp, color = Muted)
            Text("${questionIndex + 1} / ${questions.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Ink)
        }
        Spacer(Modifier.height(16.dp))
        Text(question.prompt, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, color = Ink)
        Spacer(Modifier.height(14.dp))

        question.options.forEachIndexed { index, option ->
            val isSelected = selectedOption == index
            val isCorrectAnswer = answerSubmitted && index == question.answerIndex
            val isWrongSelection = answerSubmitted && isSelected && index != question.answerIndex
            val optionColor = when {
                isCorrectAnswer -> Color(0xFFE1F4E7)
                isWrongSelection -> Color(0xFFFFE6E2)
                isSelected -> Color(0xFFFFF6C9)
                else -> Color(0xFFF6F6F2)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(optionColor)
                    .clickable(enabled = !answerSubmitted) { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${'A' + index}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Muted)
                Spacer(Modifier.width(12.dp))
                Text(option, fontSize = 15.sp, color = Ink)
            }
        }

        if (answerSubmitted) {
            val wasCorrect = selectedOption == question.answerIndex
            Text(
                if (wasCorrect) "Correct! Nice one." else "Not quite. The answer is ${question.options[question.answerIndex]}.",
                modifier = Modifier.padding(top = 8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (wasCorrect) Color(0xFF258344) else Color(0xFF9A4A39)
            )
        }

        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onContinue,
            enabled = if (answerSubmitted) true else selectedOption >= 0,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Ink,
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFE4E4DF),
                disabledContentColor = Muted
            )
        ) {
            Text(
                when {
                    !answerSubmitted -> "Check answer"
                    questionIndex == questions.lastIndex -> "See my light"
                    else -> "Next question"
                },
                modifier = Modifier.padding(vertical = 4.dp),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ResultPanel(percentage: Int, correctAnswers: Int, onRestart: () -> Unit) {
    val title = when (percentage) {
        100 -> "Brilliantly bright!"
        0 -> "A little more practice."
        else -> "Your light is $percentage%."
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE7E7E1), RoundedCornerShape(18.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (percentage == 0) "☠" else "$percentage%", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = resultColor(percentage))
        Spacer(Modifier.height(8.dp))
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
        Text("$correctAnswers correct out of ${questions.size}", modifier = Modifier.padding(top = 8.dp), fontSize = 15.sp, color = Muted)
        Text(
            "Your bulb changes from dark to green as your score grows.",
            modifier = Modifier.padding(top = 12.dp),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = Muted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRestart,
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White)
        ) {
            Text("Try again", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun rememberTiltLight(): Boolean {
    val context = LocalContext.current
    val sensorManager = remember(context) { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val accelerometer = remember(sensorManager) { sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    var isTilted by remember { mutableStateOf(false) }

    DisposableEffect(sensorManager, accelerometer) {
        if (accelerometer == null) {
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val magnitude = sqrt(x * x + y * y + z * z).coerceAtLeast(0.01f)
                    val uprightComponent = (abs(z) / magnitude).coerceIn(0f, 1f)
                    val tiltDegrees = Math.toDegrees(acos(uprightComponent).toDouble()).toFloat()
                    val threshold = if (isTilted) 18f else 27f
                    isTilted = tiltDegrees > threshold
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }

            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    return isTilted
}

private fun resultColor(percentage: Int): Color {
    val score = (percentage / 100f).coerceIn(0f, 1f)
    return if (score <= 0.5f) {
        lerp(Color(0xFF171917), Yellow, score * 2f)
    } else {
        lerp(Yellow, Green, (score - 0.5f) * 2f)
    }
}
