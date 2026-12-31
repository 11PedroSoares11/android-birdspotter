package com.example.cmu_8230289_8230125_8230178.util

import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.platform.app.InstrumentationRegistry
import org.mockito.invocation.InvocationOnMock

/** Obtém a string localizada no idioma ativo do dispositivo/emulador de teste. */
fun str(@StringRes resId: Int, vararg formatArgs: Any): String =
    InstrumentationRegistry.getInstrumentation().targetContext.getString(resId, *formatArgs)

/** Executa [block] na main thread (ViewModels que usam viewModelScope devem ser criados aqui). */
@Suppress("UNCHECKED_CAST")
fun <T> ComposeTestRule.onUiThread(block: () -> T): T {
    var result: Any? = null
    runOnUiThread { result = block() }
    return result as T
}

/** Campo de texto identificado pela sua label (ex.: "Email"). */
fun ComposeTestRule.textField(label: String): SemanticsNodeInteraction =
    onNode(hasText(label).and(hasSetTextAction()))

fun ComposeTestRule.waitUntilTextExists(text: String, timeoutMillis: Long = 5_000) {
    waitUntil(timeoutMillis) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
}

fun ComposeTestRule.waitUntilTextGone(text: String, timeoutMillis: Long = 5_000) {
    waitUntil(timeoutMillis) { onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }
}

/** Chama o callback que está na posição [index] dos parâmetros do método mockado. */
@Suppress("UNCHECKED_CAST")
fun <A> InvocationOnMock.invokeCallback(index: Int, arg: A) {
    (getArgument<Any>(index) as (A) -> Unit).invoke(arg)
}

@Suppress("UNCHECKED_CAST")
fun InvocationOnMock.invokeCallback(index: Int) {
    (getArgument<Any>(index) as () -> Unit).invoke()
}