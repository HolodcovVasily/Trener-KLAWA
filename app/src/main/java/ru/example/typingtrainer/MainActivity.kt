package ru.example.typingtrainer

import android.content.Context
import android.hardware.input.InputManager
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Задания. Чтобы добавить новый текст — допишите строку в этот список.
// ---------------------------------------------------------------------------

private val TASKS = listOf(
    // Простые слова и предложения
    "мама и папа",
    "у меня есть кот",
    "кот сидит на окне",
    "сегодня хорошая погода",
    "я люблю читать книги",
    "летом мы поедем на дачу",
    "у нашего дома растёт большое дерево",

    // Задания про Мишу
    "Миша любит играть",
    "Миша читает книгу",
    "Миша строит дом из кубиков",
    "Миша рисует весёлого кота",
    "Миша играет с машинками",
    "Миша любит гулять на улице",
    "Миша построил большой замок из песка",
    "Миша отправился искать клад",
    "Миша нашёл красивую ракушку на берегу",
    "Миша мечтает стать отважным путешественником",

    // Задания про Алису
    "Алиса любит рисовать",
    "Алиса читает сказки",
    "Алиса кормит маленького котёнка",
    "Алиса собирает красивые цветы",
    "Алиса играет с куклами",
    "Алиса испекла вкусное печенье",
    "Алиса нашла волшебную палочку",
    "Алиса нарисовала радугу и большое солнце",
    "Алиса отправилась в сказочное путешествие",

    // Миша и Алиса вместе
    "Миша и Алиса лучшие друзья",
    "Миша и Алиса играют вместе",
    "Миша и Алиса любят животных",
    "Миша и Алиса строят крепость",
    "Миша и Алиса пошли гулять в лес",
    "Миша и Алиса нашли старую карту",
    "Миша и Алиса отправились на поиски сокровищ",
    "Миша и Алиса устроили весёлый праздник",
    "Миша и Алиса помогли маленькому щенку",
    "Миша и Алиса любят проводить время вместе",

    // Более длинные предложения
    "У Миши есть красный велосипед.",
    "Алиса подарила маме красивую открытку.",
    "Миша и Алиса построили домик для игрушек.",
    "На даче Миша и Алиса нашли много интересных вещей.",
    "В воскресенье вся семья отправилась на прогулку.",
    "Вечером Миша и Алиса читали интересную сказку.",
    "Маленький котёнок спрятался в большой коробке.",
    "Скоро наступит лето и начнутся весёлые каникулы."
)

/** Максимум лишних символов сверх длины задания (чтобы поле не росло бесконечно). */
private const val MAX_EXTRA_CHARS = 10

private val BackgroundColor = Color(0xFFFFF8EE)
private val CardColor = Color.White
private val TitleColor = Color(0xFF3D3A5C)
private val NeutralText = Color(0xFF8A879E)
private val CorrectColor = Color(0xFF1E9E4A)
private val CorrectBg = Color(0xFFD9F5E3)
private val WrongColor = Color(0xFFD62F2F)
private val WrongBg = Color(0xFFFFDADA)
private val CursorBg = Color(0xFFFFF0B3)
private val AccentColor = Color(0xFF5B6EF5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(primary = AccentColor, background = BackgroundColor)
            ) {
                TypingTrainerScreen()
            }
        }
    }
}

private fun randomTask(exclude: String? = null): String {
    val pool = TASKS.filter { it != exclude }.ifEmpty { TASKS }
    return pool.random()
}

/**
 * Преобразует событие физической клавиатуры в символ.
 * Символ берётся из системной раскладки (KeyCharacterMap) с учётом Shift/CapsLock,
 * поэтому русская и английская раскладки работают так, как выбрано в
 * «Настройки → Система → Языки и ввод → Физическая клавиатура».
 */
private fun printableChar(event: AndroidKeyEvent): Char? {
    if (event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null
    val code = event.unicodeChar
    if (code == 0) return null
    if (code and KeyCharacterMap.COMBINING_ACCENT != 0) return null // «мёртвые» клавиши
    val ch = code.toChar()
    if (ch.isISOControl()) return null
    return ch
}

@Composable
private fun rememberKeyboardConnected(): Boolean {
    val context = LocalContext.current
    var connected by remember { mutableStateOf(isPhysicalKeyboardConnected()) }
    DisposableEffect(context) {
        val im = context.getSystemService(Context.INPUT_SERVICE) as InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { connected = isPhysicalKeyboardConnected() }
            override fun onInputDeviceRemoved(deviceId: Int) { connected = isPhysicalKeyboardConnected() }
            override fun onInputDeviceChanged(deviceId: Int) { connected = isPhysicalKeyboardConnected() }
        }
        im.registerInputDeviceListener(listener, null)
        connected = isPhysicalKeyboardConnected()
        onDispose { im.unregisterInputDeviceListener(listener) }
    }
    return connected
}

private fun isPhysicalKeyboardConnected(): Boolean =
    InputDevice.getDeviceIds().any { id ->
        val d = InputDevice.getDevice(id) ?: return@any false
        !d.isVirtual &&
            (d.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
            d.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
    }

@Composable
private fun TypingTrainerScreen() {
    var task by rememberSaveable { mutableStateOf(randomTask()) }
    var typed by rememberSaveable { mutableStateOf("") }
    val keyboardConnected = rememberKeyboardConnected()
    val focusRequester = remember { FocusRequester() }

    val finished = typed == task

    fun newTask() { task = randomTask(task); typed = "" }
    fun clear() { typed = "" }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .systemBarsPadding()
            .focusRequester(focusRequester)
            .focusable()
            // Preview: события обрабатываются здесь раньше любых кнопок,
            // поэтому фокус на кнопке не мешает набору.
            .onPreviewKeyEvent { ke ->
                if (ke.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val native = ke.nativeKeyEvent
                when (native.keyCode) {
                    AndroidKeyEvent.KEYCODE_DEL -> {
                        if (typed.isNotEmpty()) typed = typed.dropLast(1)
                        true
                    }
                    AndroidKeyEvent.KEYCODE_ENTER, AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        if (finished) newTask()
                        true
                    }
                    else -> {
                        if (finished) return@onPreviewKeyEvent false
                        val ch = printableChar(native) ?: return@onPreviewKeyEvent false
                        if (typed.length < task.length + MAX_EXTRA_CHARS) typed += ch
                        true
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---- Верх: название и индикатор клавиатуры ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Тренажёр печати",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = TitleColor
                )
                KeyboardIndicator(keyboardConnected)
            }

            // ---- Задание ----
            Text("Напечатай текст", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = TitleColor)
            Card {
                Text(
                    text = taskText(task, typed),
                    fontSize = 44.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // ---- Результат ----
            Text("Твой результат", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = TitleColor)
            Card(modifier = Modifier.weight(1f)) {
                Text(
                    text = typedText(task, typed),
                    fontSize = 44.sp,
                    lineHeight = 60.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (finished) {
                Text(
                    "Молодец! Ты справился!",
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CorrectBg, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = CorrectColor,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            } else if (!keyboardConnected) {
                Text(
                    "Подключите USB-клавиатуру к планшету через OTG-переходник",
                    fontSize = 18.sp,
                    color = NeutralText
                )
            }

            // ---- Кнопки ----
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BigButton("Новое задание", AccentColor, Modifier.weight(1f)) { newTask() }
                BigButton("Очистить", Color(0xFFFF8A3D), Modifier.weight(1f)) { clear() }
            }
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(CardColor, RoundedCornerShape(24.dp))
            .padding(24.dp)
    ) { content() }
}

@Composable
private fun BigButton(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(72.dp)
            // Кнопки не берут фокус с клавиатуры, чтобы Tab/Пробел не мешали набору.
            .focusProperties { canFocus = false },
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color)
    ) {
        Text(label, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun KeyboardIndicator(connected: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(CardColor, RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            Modifier
                .size(16.dp)
                .background(if (connected) CorrectColor else WrongColor, CircleShape)
        )
        Spacer(Modifier.size(10.dp))
        Text(
            if (connected) "Клавиатура подключена" else "Клавиатура не найдена",
            fontSize = 18.sp,
            color = TitleColor
        )
    }
}

/** Текст задания: следующий символ подсвечен жёлтым, остальные нейтральные. */
private fun taskText(task: String, typed: String): AnnotatedString = buildAnnotatedString {
    task.forEachIndexed { i, ch ->
        val style = when {
            i < typed.length -> SpanStyle(color = Color(0xFFC3C1D1))      // уже набрано — бледнее
            i == typed.length -> SpanStyle(color = TitleColor, background = CursorBg)
            else -> SpanStyle(color = TitleColor)
        }
        withStyle(style) { append(ch) }
    }
}

/** Набранный текст: зелёное — верно, красное — ошибка (в том числе лишние символы). */
private fun typedText(task: String, typed: String): AnnotatedString = buildAnnotatedString {
    typed.forEachIndexed { i, ch ->
        val ok = i < task.length && task[i] == ch
        val style = if (ok) SpanStyle(color = CorrectColor, background = CorrectBg)
        else SpanStyle(color = WrongColor, background = WrongBg)
        withStyle(style) { append(ch) }
    }
    if (typed.length < task.length) {
        withStyle(SpanStyle(color = NeutralText)) { append("▏") }
    }
}
