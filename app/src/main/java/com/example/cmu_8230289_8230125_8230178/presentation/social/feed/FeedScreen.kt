package com.example.cmu_8230289_8230125_8230178.presentation.social.feed

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Nature
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.Observation
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun FeedScreen(
    viewModel: FeedViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadFeed()
    }

    val context = LocalContext.current
    val noNumberMessage = stringResource(R.string.share_error_no_number)
    val smsDeniedMessage = stringResource(R.string.share_sms_permission_denied)
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    var observationToShare by remember { mutableStateOf<Observation?>(null) }
    var pickedContact by remember { mutableStateOf<PickedContact?>(null) }

    val contactPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val contact = readPickedContact(context, uri)
            if (contact != null && contact.number.isNotBlank()) {
                pickedContact = contact
            } else {
                Toast.makeText(context, noNumberMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val contactToSend = pickedContact
        val sightingToShare = observationToShare
        if (granted && contactToSend != null && sightingToShare != null) {
            sendSms(context, contactToSend.number, buildSightingMessage(context, sightingToShare))
        } else if (!granted) {
            Toast.makeText(context, smsDeniedMessage, Toast.LENGTH_SHORT).show()
        }
        pickedContact = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.ALL)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.currentFilter == FeedFilter.ALL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.feed_general),
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.currentFilter == FeedFilter.ALL) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.REGION)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.currentFilter == FeedFilter.REGION) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.feed_region),
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.currentFilter == FeedFilter.REGION) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { viewModel.onEvent(FeedEvent.SetFilter(FeedFilter.FAVORITES)) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uiState.currentFilter == FeedFilter.FAVORITES) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(R.string.collection_favorites),
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.currentFilter == FeedFilter.FAVORITES) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val titleText = when (uiState.currentFilter) {
            FeedFilter.ALL -> stringResource(R.string.feed_title_all)
            FeedFilter.REGION -> stringResource(R.string.feed_title_region)
            FeedFilter.FAVORITES -> stringResource(R.string.feed_title_favorites)
        }

        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.observations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val emptyMessage = when (uiState.currentFilter) {
                    FeedFilter.ALL -> stringResource(R.string.feed_empty_all)
                    FeedFilter.REGION -> stringResource(R.string.feed_empty_region)
                    FeedFilter.FAVORITES -> stringResource(R.string.feed_empty_favorites)
                }
                Text(text = emptyMessage, color = Color.Gray)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.observations, key = { it.id }) { observation ->
                    SightingFeedCard(
                        observation = observation,
                        canShare = observation.userId == currentUserId,
                        onShareClick = {
                            observationToShare = observation
                            contactPicker.launch(
                                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                            )
                        }
                    )
                }
            }
        }
    }

    val sharedObservation = observationToShare
    val contact = pickedContact
    if (sharedObservation != null && contact != null) {
        val message = buildSightingMessage(context, sharedObservation)
        ShareSightingDialog(
            contact = contact,
            message = message,
            onSms = {
                val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
                if (permission == PackageManager.PERMISSION_GRANTED) {
                    sendSms(context, contact.number, message)
                    pickedContact = null
                } else {
                    smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                }
            },
            onDismiss = { pickedContact = null }
        )
    }
}

@Composable
fun SightingFeedCard(
    observation: Observation,
    canShare: Boolean = true,
    onShareClick: () -> Unit = {}
) {
    val dateFormatted = remember(observation.createdAt) {
        val date = observation.createdAt.toDate()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        sdf.format(date)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = observation.observerName.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Column {
                        Text(
                            text = observation.observerName,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = dateFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = observation.speciesName,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(color = Color.LightGray.copy(alpha = 0.4f), thickness = 1.dp)

            if (observation.birdType.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Nature,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Tipo: ${observation.birdType}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (observation.comments.isNotBlank()) {
                Text(
                    text = "\"${observation.comments}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(14.dp)
                    )
                    val locationText = if (observation.latitude != 0.0 && observation.longitude != 0.0) {
                        "GPS: ${String.format("%.4f", observation.latitude)}, ${String.format("%.4f", observation.longitude)}"
                    } else {
                        "Registo Geral de Campo"
                    }
                    Text(
                        text = locationText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }

                if (canShare) {
                    IconButton(onClick = onShareClick) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = stringResource(R.string.share_sighting_content_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}