package com.example.cmu_8230289_8230125_8230178.util

import androidx.lifecycle.ViewModel
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import org.mockito.Mockito
import org.mockito.invocation.InvocationOnMock
import org.mockito.kotlin.mock

fun ViewModel.callOnCleared() {
    val method = ViewModel::class.java.getDeclaredMethod("onCleared")
    method.isAccessible = true
    method.invoke(this)
}

fun <T> completedTask(result: T): Task<T> {
    val task: Task<T> = mock()
    Mockito.`when`(task.isComplete).thenReturn(true)
    Mockito.`when`(task.isSuccessful).thenReturn(true)
    Mockito.`when`(task.isCanceled).thenReturn(false)
    Mockito.`when`(task.result).thenReturn(result)
    Mockito.`when`(task.exception).thenReturn(null)
    Mockito.`when`(task.addOnSuccessListener(Mockito.any())).thenAnswer { invocation ->
        @Suppress("UNCHECKED_CAST")
        val listener = invocation.getArgument<OnSuccessListener<in T>>(0)
        listener.onSuccess(result)
        task
    }
    Mockito.`when`(task.addOnFailureListener(Mockito.any())).thenReturn(task)
    Mockito.`when`(task.addOnCompleteListener(Mockito.any())).thenAnswer { invocation ->
        @Suppress("UNCHECKED_CAST")
        val listener = invocation.getArgument<OnCompleteListener<T>>(0)
        listener.onComplete(task)
        task
    }
    return task
}

@Suppress("UNCHECKED_CAST")
fun <A> InvocationOnMock.invokeCallback(index: Int, arg: A) {
    (getArgument<Any>(index) as (A) -> Unit).invoke(arg)
}

@Suppress("UNCHECKED_CAST")
fun InvocationOnMock.invokeCallback(index: Int) {
    (getArgument<Any>(index) as () -> Unit).invoke()
}