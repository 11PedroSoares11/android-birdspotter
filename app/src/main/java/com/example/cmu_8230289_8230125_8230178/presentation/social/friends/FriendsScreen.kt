package com.example.cmu_8230289_8230125_8230178.presentation.social.friends

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.cmu_8230289_8230125_8230178.R
import com.example.cmu_8230289_8230125_8230178.domain.model.User
import com.example.cmu_8230289_8230125_8230178.presentation.social.SocialEvent
import com.example.cmu_8230289_8230125_8230178.presentation.social.SocialViewModel
import com.example.cmu_8230289_8230125_8230178.presentation.social.friends.groups.GroupsScreen
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.util.concurrent.Executors

@Composable
fun FriendsScreen(
    viewModel: SocialViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var selectedSection by remember { mutableStateOf("Amigos") }
    var requestsTabSelected by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedUserForProfile by remember { mutableStateOf<User?>(null) }

    var showShareDialog by remember { mutableStateOf(false) }
    var showScanDialog by remember { mutableStateOf(false) }
    var activeShareTitle by remember { mutableStateOf("") }
    var activeSharePayload by remember { mutableStateOf("") }

    val friends = uiState.friendsList
    val requests = uiState.pendingRequests
    val groupInvites = uiState.pendingGroupInvites
    val sentRequests = uiState.sentRequests
    val sentIds = uiState.sentRequestUserIds
    val allUsers = uiState.allUsersList
    val isLoading = uiState.isLoading

    val friendIds = friends.map { it.uid }
    val requestIds = requests.map { it.uid }

    val suggestions = allUsers.filter { user ->
        user.uid !in friendIds && user.uid !in requestIds &&
                user.name.contains(searchQuery, ignoreCase = true)
    }

    val filteredFriends = friends.filter {
        it.name.contains(searchQuery, ignoreCase = true)
    }

    val totalRequestsCount = requests.size + groupInvites.size

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    activeShareTitle = "O Meu Perfil QR / NFC"
                    activeSharePayload = "BS:FRIEND:${viewModel.currentUserId}"
                    showShareDialog = true
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Icon(Icons.Default.QrCode, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(modifier = Modifier.width(4.dp))
                Text("O Meu QR/NFC", fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }

            OutlinedButton(
                onClick = { showScanDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Ler QR/NFC", fontSize = 12.sp)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { selectedSection = "Amigos" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedSection == "Amigos") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(
                    stringResource(R.string.social_friends),
                    color = if (selectedSection == "Amigos") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { selectedSection = "Grupos" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedSection == "Grupos") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(
                    stringResource(R.string.social_groups),
                    color = if (selectedSection == "Grupos") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { selectedSection = "Pedidos" },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedSection == "Pedidos") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Text(
                    "${stringResource(R.string.requests_tab)} ($totalRequestsCount)",
                    color = if (selectedSection == "Pedidos") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            when (selectedSection) {
                "Amigos" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text(stringResource(R.string.search_friends_placeholder)) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (suggestions.isNotEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.social_suggestions_title),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(suggestions, key = { "sug_${it.uid}" }) { user ->
                                    val isSent = sentIds.contains(user.uid)
                                    FriendItemRow(
                                        name = user.name,
                                        subtitle = "${user.totalDiscovered} ${stringResource(R.string.species_suffix)}",
                                        actionText = if (isSent) stringResource(R.string.social_sent) else stringResource(R.string.social_add),
                                        isActionEnabled = !isSent,
                                        onActionClick = {
                                            if (!isSent) {
                                                viewModel.onEvent(SocialEvent.SendFriendRequest(user))
                                            }
                                        }
                                    )
                                }
                                item { Spacer(modifier = Modifier.height(8.dp)) }
                            }
                            item {
                                Text(
                                    text = "${stringResource(R.string.social_my_friends_count)} (${filteredFriends.size})",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (filteredFriends.isEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(R.string.no_friends_found),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(filteredFriends, key = { "friend_${it.uid}" }) { friend ->
                                    FriendWithActionsRow(
                                        name = friend.name,
                                        subtitle = if (friend.bio.isNotEmpty()) friend.bio else stringResource(R.string.social_friend_subtitle_default),
                                        onProfileClick = { selectedUserForProfile = friend },
                                        onRemoveClick = { viewModel.onEvent(SocialEvent.RemoveFriend(friend)) }
                                    )
                                }
                            }
                        }
                    }
                }
                "Grupos" -> {
                    GroupsScreen(
                        friendsList = friends,
                        onShareGroupClick = { group ->
                            activeShareTitle = "Grupo: ${group.name}"
                            activeSharePayload = "BS:GROUP:${group.id}"
                            showShareDialog = true
                        },
                        viewModel = viewModel
                    )
                }
                "Pedidos" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        PrimaryTabRow(selectedTabIndex = requestsTabSelected) {
                            Tab(
                                selected = requestsTabSelected == 0,
                                onClick = { requestsTabSelected = 0 },
                                text = { Text("${stringResource(R.string.social_requests_received)} ($totalRequestsCount)", fontSize = 13.sp) }
                            )
                            Tab(
                                selected = requestsTabSelected == 1,
                                onClick = { requestsTabSelected = 1 },
                                text = { Text("${stringResource(R.string.social_requests_sent)} (${sentRequests.size})", fontSize = 13.sp) }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (requestsTabSelected == 0) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (requests.isEmpty() && groupInvites.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(stringResource(R.string.social_no_requests_received), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                } else {
                                    if (requests.isNotEmpty()) {
                                        item {
                                            Text("Pedidos de Amizade (${requests.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        items(requests, key = { "req_${it.uid}" }) { user ->
                                            Card(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(text = user.name, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            text = stringResource(R.string.social_sent_friend_request),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        IconButton(
                                                            onClick = { viewModel.onEvent(SocialEvent.RejectRequest(user)) },
                                                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                                        ) {
                                                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_reject), tint = MaterialTheme.colorScheme.onErrorContainer)
                                                        }

                                                        IconButton(
                                                            onClick = { viewModel.onEvent(SocialEvent.AcceptRequest(user)) },
                                                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                                        ) {
                                                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.btn_accept), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        item { Spacer(modifier = Modifier.height(12.dp)) }
                                    }

                                    if (groupInvites.isNotEmpty()) {
                                        item {
                                            Text("Convites para Grupos (${groupInvites.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        }
                                        items(groupInvites, key = { "grp_inv_${it.id}" }) { group ->
                                            Card(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(text = group.name, fontWeight = FontWeight.Bold)
                                                        Text(
                                                            text = group.description.ifBlank { "Convite para juntar ao grupo" },
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        IconButton(
                                                            onClick = { viewModel.onEvent(SocialEvent.RejectGroupInvite(group)) },
                                                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                                        ) {
                                                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.btn_reject), tint = MaterialTheme.colorScheme.onErrorContainer)
                                                        }

                                                        IconButton(
                                                            onClick = { viewModel.onEvent(SocialEvent.AcceptGroupInvite(group)) },
                                                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                                        ) {
                                                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.btn_accept), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (sentRequests.isEmpty()) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(stringResource(R.string.social_no_sent_requests), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                } else {
                                    items(sentRequests, key = { "sent_${it.uid}" }) { user ->
                                        Card(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(text = user.name, fontWeight = FontWeight.Bold)
                                                    Text(text = stringResource(R.string.social_waiting_response), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }

                                                OutlinedButton(
                                                    onClick = { viewModel.onEvent(SocialEvent.CancelSentRequest(user)) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(stringResource(R.string.btn_cancel_request), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        SocialQrNfcShareDialog(
            title = activeShareTitle,
            payload = activeSharePayload,
            onDismiss = { showShareDialog = false }
        )
    }

    if (showScanDialog) {
        SocialQrNfcScanDialog(
            onCodeSubmit = { code ->
                viewModel.onEvent(SocialEvent.ProcessShareCode(code))
                showScanDialog = false
            },
            onDismiss = { showScanDialog = false }
        )
    }

    selectedUserForProfile?.let { user ->
        AlertDialog(
            onDismissRequest = { selectedUserForProfile = null },
            confirmButton = {
                TextButton(onClick = { selectedUserForProfile = null }) {
                    Text(stringResource(R.string.btn_close))
                }
            },
            title = null,
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!user.photoUrl.isNullOrEmpty()) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    if (user.bio.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = user.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.social_stats_label),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.Start)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatCard(
                            label = stringResource(R.string.stats_streak),
                            value = "${user.streakDays} ${stringResource(R.string.days)}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileStatCard(
                            label = stringResource(R.string.stats_discovered),
                            value = "${user.totalDiscovered}",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileStatCard(
                            label = stringResource(R.string.social_observations_count),
                            value = "${user.totalObservations}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        )
    }
}

@Composable
fun QrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier.size(200.dp)
) {
    val qrBitmap = remember(payload) {
        try {
            val size = 512
            val bitMatrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
            for (x in 0 until size) {
                for (y in 0 until size) {
                    bmp.setPixel(
                        x,
                        y,
                        if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                    )
                }
            }
            bmp.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    if (qrBitmap != null) {
        Image(
            bitmap = qrBitmap,
            contentDescription = "QR Code",
            modifier = modifier
        )
    }
}

@Composable
fun SocialQrNfcShareDialog(
    title: String,
    payload: String,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    DisposableEffect(payload) {
        BirdSpotterHceService.activePayload = payload
        onDispose {
            BirdSpotterHceService.activePayload = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(12.dp)
                ) {
                    QrCodeCanvas(payload = payload)
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = payload,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )

                        TextButton(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(payload))
                                copied = true
                            }
                        ) {
                            Text(if (copied) "Copiado!" else "Copiar")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Nfc,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Emissor NFC ativo! Encosta as traseiras dos telemóveis ou aponta a câmara ao QR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close))
            }
        }
    )
}

@OptIn(ExperimentalGetImage::class)
@Composable
fun QrCameraScannerView(
    onQrDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasScanned by remember { mutableStateOf(false) }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            barcodeScanner.close()
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analysis ->
                        analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                            val mediaImage = imageProxy.image
                            if (mediaImage != null && !hasScanned) {
                                val image = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                barcodeScanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        val code = barcodes.firstOrNull()?.rawValue
                                        if (!code.isNullOrBlank() && !hasScanned) {
                                            hasScanned = true
                                            onQrDetected(code)
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }

                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalyzer
                    )
                } catch (e: Exception) {
                    Log.e("QrScanner", "Erro ao iniciar câmara: ${e.message}", e)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = modifier
    )
}

@Composable
fun SocialQrNfcScanDialog(
    onCodeSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var enteredCode by remember { mutableStateOf("") }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    NfcReaderEffect(
        onPayloadRead = { nfcPayload ->
            onCodeSubmit(nfcPayload)
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ler QR Code / NFC", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        QrCameraScannerView(
                            onQrDetected = { scannedCode ->
                                onCodeSubmit(scannedCode)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Permitir acesso à Câmara para ler QR")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Nfc, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Recetor NFC ativo (aproxima outro telemóvel) ou insere manualmente:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = enteredCode,
                    onValueChange = { enteredCode = it },
                    label = { Text("Código (BS:FRIEND:... ou BS:GROUP:...)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (enteredCode.isNotBlank()) {
                        onCodeSubmit(enteredCode)
                    }
                },
                enabled = enteredCode.isNotBlank()
            ) {
                Text("Processar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}

@Composable
fun FriendWithActionsRow(
    name: String,
    subtitle: String,
    onProfileClick: () -> Unit,
    onRemoveClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = onProfileClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(stringResource(R.string.social_profile_btn), fontSize = 11.sp)
                }

                Button(
                    onClick = onRemoveClick,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        stringResource(R.string.social_remove_btn),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FriendItemRow(
    name: String,
    subtitle: String,
    actionText: String,
    isActionEnabled: Boolean = true,
    onActionClick: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = name, fontWeight = FontWeight.Bold)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = onActionClick,
                enabled = isActionEnabled,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(actionText)
            }
        }
    }
}