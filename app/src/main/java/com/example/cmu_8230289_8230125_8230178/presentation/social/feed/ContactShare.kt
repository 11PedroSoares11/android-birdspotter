package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.SmsManager
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import java.util.Locale

data class PickedContact(val name: String, val number: String)

fun readPickedContact(context: Context, uri: Uri): PickedContact? {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    return try {
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                PickedContact(
                    name = cursor.getString(0).orEmpty(),
                    number = cursor.getString(1).orEmpty()
                )
            } else {
                null
            }
        }
    } catch (e: Exception) {
        null
    }
}

fun buildSightingMessage(context: Context, observation: Observation): String {
    val place = when {
        observation.location.isNotBlank() -> observation.location
        observation.latitude != 0.0 && observation.longitude != 0.0 ->
            String.format(Locale.US, "%.4f, %.4f", observation.latitude, observation.longitude)
        else -> null
    }
    return if (place != null) {
        context.getString(R.string.share_message_with_place, observation.speciesName, place)
    } else {
        context.getString(R.string.share_message_no_place, observation.speciesName)
    }
}

fun sendSms(context: Context, number: String, body: String) {
    try {
        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        val parts = smsManager.divideMessage(body)
        smsManager.sendMultipartTextMessage(number, null, parts, null, null)
        Toast.makeText(context, context.getString(R.string.share_sms_sent), Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.share_sms_failed), Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ShareSightingDialog(
    contact: PickedContact,
    message: String,
    onSms: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.share_dialog_title, contact.name),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = contact.number,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            Button(onClick = onSms) {
                Text(stringResource(R.string.share_action_sms))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}