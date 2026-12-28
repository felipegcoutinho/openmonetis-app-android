package com.openmonetis.feature.auth.pairing

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.openmonetis.core.data.security.BiometricCapability
import com.openmonetis.core.data.security.BiometricLockHelper
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.pageTitleLarge
import com.openmonetis.core.designsystem.theme.asTabularMono
import java.util.concurrent.Executors

@Composable
fun QrPairingScannerScreen(
    viewModel: QrPairingViewModel,
    initialDeepLinkUri: String?,
    onBack: () -> Unit,
    onPaired: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val canOfferBiometric = remember(context) {
        BiometricLockHelper.checkCapability(context) == BiometricCapability.AVAILABLE
    }
    var biometricError by remember { mutableStateOf<String?>(null) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(initialDeepLinkUri) {
        if (!initialDeepLinkUri.isNullOrBlank()) {
            viewModel.onQrCodeScanned(initialDeepLinkUri)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && initialDeepLinkUri.isNullOrBlank()) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                QrPairingEvent.PairedSuccessfully -> onPaired()
            }
        }
    }

    LaunchedEffect(uiState.detectedPayload) {
        if (uiState.detectedPayload != null) {
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (hasCameraPermission && uiState.detectedPayload == null) Color.Black else colors.background),
    ) {
        when {
            uiState.detectedPayload != null -> {
                val payload = uiState.detectedPayload!!
                PairingConfirmationContent(
                    serverHost = payload.serverHost,
                    deviceName = uiState.deviceName,
                    isExchanging = uiState.isExchanging,
                    errorMessage = uiState.errorMessage,
                    onDeviceNameChanged = viewModel::onDeviceNameChanged,
                    onConfirm = { viewModel.onConfirmPairing(canOfferBiometric) },
                    onRescan = viewModel::onRescanClicked,
                    onBack = onBack,
                )
            }

            !hasCameraPermission -> {
                CameraPermissionContent(
                    permissionRequestedOnce = permissionRequestedOnce,
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenSystemSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    },
                    onBack = onBack,
                )
            }

            else -> {
                CameraQrViewfinder(
                    errorMessage = uiState.errorMessage,
                    onQrDetected = viewModel::onQrCodeScanned,
                    onBack = onBack,
                )
            }
        }
    }

    if (uiState.showBiometricOffer) {
        AlertDialog(
            onDismissRequest = viewModel::onBiometricOfferDismissed,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = colors.brandStrong,
                )
            },
            title = { Text("Ativar biometria?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Exigir biometria ou PIN ao abrir o OpenMonetis.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!biometricError.isNullOrBlank()) {
                        Text(
                            text = biometricError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.destructive,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val activity = context as? FragmentActivity
                        if (activity == null) {
                            viewModel.onBiometricLockConfirmed()
                            return@TextButton
                        }
                        BiometricLockHelper.authenticate(
                            activity = activity,
                            title = "Ativar biometria",
                            subtitle = "Confirme sua biometria ou PIN",
                            onSuccess = {
                                biometricError = null
                                viewModel.onBiometricLockConfirmed()
                            },
                            onError = { message -> biometricError = message },
                        )
                    },
                ) {
                    Text("Ativar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onBiometricOfferDismissed) {
                    Text("Depois")
                }
            },
        )
    }
}

@Composable
private fun CameraQrViewfinder(
    errorMessage: String?,
    onQrDetected: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = OpenMonetisTheme.colors
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener(
                    {
                        val cameraProvider = runCatching { cameraProviderFuture.get() }.getOrNull()
                            ?: return@addListener
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { imageAnalysis ->
                                imageAnalysis.setAnalyzer(
                                    analysisExecutor,
                                    ZxingQrAnalyzer { decodedText ->
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onQrDetected(decodedText)
                                        }
                                    },
                                )
                            }
                        runCatching {
                            cameraProvider.unbindAll()
                            boundCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                            )
                        }
                    },
                    ContextCompat.getMainExecutor(ctx),
                )
                previewView
            },
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.58f))
            val frameSize = size.minDimension * 0.70f
            val left = (size.width - frameSize) / 2f
            val top = (size.height - frameSize) / 2f - 28.dp.toPx()
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(frameSize, frameSize),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                blendMode = BlendMode.Clear,
            )
            drawRoundRect(
                color = colors.brand,
                topLeft = Offset(left, top),
                size = Size(frameSize, frameSize),
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f)),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Voltar",
                    tint = Color.White,
                )
            }

            if (boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                IconButton(
                    onClick = {
                        torchEnabled = !torchEnabled
                        boundCamera?.cameraControl?.enableTorch(torchEnabled)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f)),
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                        contentDescription = if (torchEnabled) "Desligar lanterna" else "Ligar lanterna",
                        tint = if (torchEnabled) colors.brand else Color.White,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                OpenMonetisStatusBanner(
                    message = errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OpenMonetisRadii.Card))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(OpenMonetisRadii.Card),
                    )
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Aponte para o QR Code",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Ajustes → Integrações → Aplicativo Android",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PairingConfirmationContent(
    serverHost: String,
    deviceName: String,
    isExchanging: Boolean,
    errorMessage: String?,
    onDeviceNameChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Voltar",
                tint = colors.foreground,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Conectar celular",
            style = MaterialTheme.typography.pageTitleLarge,
            color = colors.foreground,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = serverHost,
            style = MaterialTheme.typography.bodyLarge.asTabularMono(),
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.height(32.dp))

        OpenMonetisTextField(
            value = deviceName,
            onValueChange = onDeviceNameChanged,
            label = "Nome do aparelho",
            placeholder = "Ex.: Pixel 8",
            enabled = !isExchanging,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.PhoneAndroid,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                )
            },
        )

        AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                OpenMonetisStatusBanner(
                    message = errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OpenMonetisPrimaryButton(
            text = if (isExchanging) "Conectando..." else "Confirmar",
            onClick = onConfirm,
            loading = isExchanging,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        OpenMonetisSecondaryButton(
            text = "Escanear novamente",
            onClick = onRescan,
            enabled = !isExchanging,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun CameraPermissionContent(
    permissionRequestedOnce: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Voltar",
                tint = colors.foreground,
            )
        }

        Spacer(modifier = Modifier.weight(0.6f))

        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.CameraAlt,
                contentDescription = null,
                tint = colors.brandStrong,
                modifier = Modifier.size(30.dp),
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Permitir câmera",
            style = MaterialTheme.typography.pageTitleLarge,
            color = colors.foreground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Usada apenas para ler o QR Code de pareamento.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.mutedForeground,
        )

        Spacer(modifier = Modifier.weight(1f))

        OpenMonetisPrimaryButton(
            text = if (permissionRequestedOnce) "Abrir ajustes" else "Permitir câmera",
            onClick = if (permissionRequestedOnce) onOpenSystemSettings else onRequestPermission,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        OpenMonetisSecondaryButton(
            text = "Voltar",
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/**
 * Pure open-source CameraX + ZXing QR decoder (zero proprietary ML Kit / Play Services).
 */
private class ZxingQrAnalyzer(
    private val onQrDecoded: (String) -> Unit,
) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.TRY_HARDER to true,
            ),
        )
    }

    private var lastProcessedMs = 0L

    override fun analyze(image: ImageProxy) {
        try {
            val now = System.currentTimeMillis()
            if (now - lastProcessedMs < 180L) return
            if (image.format != ImageFormat.YUV_420_888) return

            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)

            val source = PlanarYUVLuminanceSource(
                data,
                plane.rowStride,
                image.height,
                0,
                0,
                image.width,
                image.height,
                false,
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val result = try {
                reader.decodeWithState(bitmap)
            } catch (_: NotFoundException) {
                null
            } finally {
                reader.reset()
            }

            if (result != null && result.text.isNotBlank()) {
                lastProcessedMs = now
                onQrDecoded(result.text)
            }
        } finally {
            image.close()
        }
    }
}
