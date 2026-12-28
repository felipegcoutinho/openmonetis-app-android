package com.openmonetis.feature.home.composer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import com.openmonetis.core.designsystem.components.LucideIcons
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.openmonetis.core.designsystem.components.rememberRejectHaptic
import com.openmonetis.core.model.CategoryItem
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openmonetis.core.designsystem.components.BannerTone
import com.openmonetis.core.designsystem.components.OpenMonetisBrandLogo
import com.openmonetis.core.designsystem.components.OpenMonetisDatePickerField
import com.openmonetis.core.designsystem.components.OpenMonetisGlassTopBar
import com.openmonetis.core.designsystem.components.OpenMonetisPersonAvatar
import com.openmonetis.core.designsystem.components.OpenMonetisPrimaryButton
import com.openmonetis.core.designsystem.components.rememberConfirmHaptic
import com.openmonetis.core.designsystem.components.OpenMonetisSuccessBar
import com.openmonetis.core.designsystem.components.OpenMonetisSecondaryButton
import com.openmonetis.core.designsystem.components.OpenMonetisStatusBanner
import com.openmonetis.core.designsystem.components.OpenMonetisSurfaceCard
import com.openmonetis.core.designsystem.components.OpenMonetisTextField
import com.openmonetis.core.designsystem.components.currencyTextFieldValue
import com.openmonetis.core.designsystem.theme.OpenMonetisMotion
import com.openmonetis.core.designsystem.theme.OpenMonetisRadii
import com.openmonetis.core.designsystem.theme.OpenMonetisTheme
import com.openmonetis.core.designsystem.theme.asTabularMono
import com.openmonetis.core.designsystem.theme.rememberPrefersReducedMotion
import com.openmonetis.core.model.MoneyFormatter
import com.openmonetis.core.model.TransactionActionScope
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionComposerScreen(
    viewModel: TransactionComposerViewModel,
    onClose: () -> Unit,
    onSubmitted: (message: String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = OpenMonetisTheme.colors
    val context = LocalContext.current
    val hazeState = remember { HazeState() }

    var showNewTagDialog by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showInvoiceSheet by remember { mutableStateOf(false) }

    // Closing (X or system back) never throws typed data away silently.
    val requestClose: () -> Unit = {
        if (viewModel.hasUnsavedChanges()) showDiscardDialog = true else onClose()
    }
    BackHandler(onBack = requestClose)

    // Each card can be scrolled into view when the first validation error sits inside it.
    val amountSection = remember { BringIntoViewRequester() }
    val detailsSection = remember { BringIntoViewRequester() }
    val classificationSection = remember { BringIntoViewRequester() }
    val paymentSection = remember { BringIntoViewRequester() }
    val rejectHaptic = rememberRejectHaptic()
    LaunchedEffect(uiState.validationAttempt) {
        if (uiState.validationAttempt == 0) return@LaunchedEffect
        rejectHaptic()
        val errors = uiState.fieldErrors
        val target = when {
            ComposerField.AMOUNT in errors -> amountSection
            ComposerField.NAME in errors -> detailsSection
            ComposerField.CATEGORY in errors || ComposerField.SPLIT in errors -> classificationSection
            else -> paymentSection
        }
        target.bringIntoView()
    }

    // A new manual entry starts where the user starts: typing the amount.
    val amountFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        val state = viewModel.uiState.value
        if (state.editingRecordId == null && state.inboxItemId == null && state.amountInput.isEmpty()) {
            kotlinx.coroutines.delay(280L)
            runCatching { amountFocus.requestFocus() }
            keyboard?.show()
        }
    }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.addAttachmentFromUri(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            viewModel.addAttachmentFromUri(uri)
        }
    }

    // Peak moment of the app: the save is confirmed where the user tapped (haptic + check on the
    // button) before the composer closes, instead of only a snackbar on the screen behind it.
    val confirmHaptic = rememberConfirmHaptic()
    val reducedMotionForSuccess = rememberPrefersReducedMotion()
    var successLabel by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ComposerEvent.Submitted -> {
                    confirmHaptic()
                    successLabel = when {
                        event.queuedOffline -> "Salvo na fila de envio"
                        uiState.editingRecordId != null -> "Alterações salvas"
                        uiState.inboxItemId != null -> "Captura lançada"
                        else -> "Lançamento salvo"
                    }
                    kotlinx.coroutines.delay(if (reducedMotionForSuccess) 250L else 650L)
                    onSubmitted(event.message)
                    successLabel = null
                }
            }
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isTransfer = uiState.type == ComposerType.TRANSFER
    val isCreditCard = !isTransfer && uiState.paymentMethod == ComposerPaymentMethod.CREDIT_CARD
    val isEditing = uiState.editingRecordId != null

    val filteredCategories = remember(uiState.catalogs.categories, uiState.type) {
        uiState.catalogs.categories.filter { it.type == uiState.type.apiValue }
    }
    val matchingRecentEstablishments = remember(uiState.catalogs.recentEstablishments, uiState.name) {
        val q = uiState.name.trim()
        if (q.isEmpty()) {
            uiState.catalogs.recentEstablishments.take(6)
        } else {
            uiState.catalogs.recentEstablishments
                .filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }
                .take(5)
        }
    }

    val amountColor = when (uiState.type) {
        ComposerType.INCOME -> colors.success
        ComposerType.TRANSFER -> colors.info
        ComposerType.EXPENSE -> colors.foreground
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = statusTop + 76.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navBottom + 108.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Centered Hero Card: Type selector + Hero masked BRL amount
            OpenMonetisSurfaceCard(
                modifier = Modifier.bringIntoViewRequester(amountSection),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ComposerTypeSelector(
                        selected = uiState.type,
                        onSelected = viewModel::onTypeSelected,
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = when (uiState.type) {
                                ComposerType.EXPENSE -> "Valor da despesa"
                                ComposerType.INCOME -> "Valor da receita"
                                ComposerType.TRANSFER -> "Valor da transferência"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.mutedForeground,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "R$",
                                style = MaterialTheme.typography.headlineSmall.asTabularMono().copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = colors.mutedForeground,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = currencyTextFieldValue(uiState.amountInput),
                                onValueChange = { next -> viewModel.onAmountChanged(next.text) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next,
                                ),
                                textStyle = MaterialTheme.typography.displaySmall.asTabularMono().copy(
                                    fontSize = 38.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = amountColor,
                                    textAlign = TextAlign.Center,
                                ),
                                cursorBrush = SolidColor(colors.brandStrong),
                                modifier = Modifier
                                    .width(IntrinsicSize.Min)
                                    .widthIn(min = 104.dp)
                                    .focusRequester(amountFocus),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.Center) {
                                        if (uiState.amountInput.isEmpty()) {
                                            Text(
                                                text = "0,00",
                                                style = MaterialTheme.typography.displaySmall.asTabularMono().copy(
                                                    fontSize = 38.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                ),
                                                color = colors.mutedForeground.copy(alpha = 0.36f),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                        ComposerFieldError(uiState.fieldErrors[ComposerField.AMOUNT])
                    }
                }
            }

            // 2. Details Card: Description + Establishment suggestions + Date Picker ("10 de Dez. 2026") + Settled
            OpenMonetisSurfaceCard(
                modifier = Modifier.bringIntoViewRequester(detailsSection),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OpenMonetisTextField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChanged,
                        label = "Descrição ou estabelecimento",
                        placeholder = "Ex.: Uber, Padaria, Salário",
                        isError = ComposerField.NAME in uiState.fieldErrors,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        leadingIcon = {
                            Box(modifier = Modifier.padding(start = 8.dp)) {
                                OpenMonetisBrandLogo(
                                    logo = uiState.resolvedEstablishmentLogo,
                                    fallbackIcon = Icons.Outlined.Storefront,
                                    size = 34.dp,
                                )
                            }
                        },
                    )
                    ComposerFieldError(uiState.fieldErrors[ComposerField.NAME])

                    if (uiState.establishmentSearchResults.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            uiState.establishmentSearchResults.forEach { result ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(colors.background)
                                        .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .clickable { viewModel.onSelectEstablishmentLogoResult(result) }
                                        .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OpenMonetisBrandLogo(
                                        logo = result.logoUrl,
                                        fallbackIcon = Icons.Outlined.Storefront,
                                        size = 24.dp,
                                    )
                                    Text(
                                        text = result.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.foreground,
                                    )
                                }
                            }
                        }
                    } else if (matchingRecentEstablishments.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            matchingRecentEstablishments.forEach { place ->
                                val cachedLogo = uiState.catalogs.establishmentLogos[place.lowercase()]
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(colors.secondary)
                                        .clickable { viewModel.onSelectRecentEstablishment(place) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (cachedLogo != null) {
                                        OpenMonetisBrandLogo(
                                            logo = cachedLogo,
                                            fallbackIcon = Icons.Outlined.Storefront,
                                            size = 20.dp,
                                        )
                                    }
                                    Text(
                                        text = place,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.foreground,
                                    )
                                }
                            }
                        }
                    }

                    // Date selector formatted as "10 de Dez. 2026" with calendar + quick pills
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val today = LocalDate.now().toString()
                        val yesterday = LocalDate.now().minusDays(1).toString()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                // Names the date the way this entry is lived: bought, paid, received, moved.
                                text = when {
                                    isTransfer -> "Data da transferência"
                                    uiState.type == ComposerType.INCOME -> "Data do recebimento"
                                    isCreditCard -> "Data da compra"
                                    else -> "Data do pagamento"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.foreground,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuickDateChip(
                                    label = "Hoje",
                                    selected = uiState.purchaseDate == today,
                                    onClick = { viewModel.onDateSelected(today) },
                                )
                                QuickDateChip(
                                    label = "Ontem",
                                    selected = uiState.purchaseDate == yesterday,
                                    onClick = { viewModel.onDateSelected(yesterday) },
                                )
                            }
                        }
                        OpenMonetisDatePickerField(
                            label = "",
                            isoDate = uiState.purchaseDate,
                            onDateSelected = viewModel::onDateSelected,
                        )
                    }

                    if (!isCreditCard) {
                        HorizontalDivider(color = colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.onSettledToggled(!uiState.isSettled) },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (uiState.type == ComposerType.INCOME) "Já recebido" else "Já pago",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.foreground,
                                )
                                Text(
                                    text = if (uiState.isSettled) {
                                        "Confirmado no saldo do mês"
                                    } else {
                                        "Pendente de confirmação"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedForeground,
                                )
                            }
                            Switch(
                                checked = uiState.isSettled,
                                onCheckedChange = viewModel::onSettledToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.primaryForeground,
                                    checkedTrackColor = colors.primary,
                                    uncheckedThumbColor = colors.mutedForeground,
                                    uncheckedTrackColor = colors.secondary,
                                    uncheckedBorderColor = colors.border,
                                ),
                            )
                        }
                    }
                }
            }

            // 3. Classification Card: Category + People/Splits (decided per entry, so it comes first)
            if (!isTransfer) {
                OpenMonetisSurfaceCard(
                    modifier = Modifier.bringIntoViewRequester(classificationSection),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (filteredCategories.isNotEmpty()) {
                            ComposerCategoryPicker(
                                categories = filteredCategories,
                                recentCategoryIds = uiState.recentCategoryIds,
                                selectedCategoryId = uiState.selectedCategoryId,
                                suggestionSource = uiState.categorySuggestionSource,
                                error = uiState.fieldErrors[ComposerField.CATEGORY],
                                onSelect = viewModel::onCategorySelected,
                                onShowAll = { showCategorySheet = true },
                            )
                        }

                        if (uiState.catalogs.people.isNotEmpty()) {
                            if (filteredCategories.isNotEmpty()) {
                                HorizontalDivider(color = colors.border)
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ComposerSectionTitle("Pessoa")
                                    if (uiState.catalogs.people.size >= 2) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = "Dividir",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.mutedForeground,
                                            )
                                            Switch(
                                                checked = uiState.isSplitEnabled,
                                                onCheckedChange = viewModel::onToggleSplitEnabled,
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = colors.primaryForeground,
                                                    checkedTrackColor = colors.primary,
                                                    uncheckedThumbColor = colors.mutedForeground,
                                                    uncheckedTrackColor = colors.secondary,
                                                    uncheckedBorderColor = colors.border,
                                                ),
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    uiState.catalogs.people.forEach { person ->
                                        val isSelected = if (uiState.isSplitEnabled) {
                                            uiState.splitDrafts.any { it.personId == person.id }
                                        } else {
                                            uiState.selectedPersonId == person.id
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                                .background(if (isSelected) colors.accent else colors.background)
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 1.dp,
                                                    color = if (isSelected) colors.brandStrong else colors.border,
                                                    shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                                )
                                                .clickable {
                                                    if (uiState.isSplitEnabled) {
                                                        viewModel.onTogglePersonInSplit(person.id)
                                                    } else {
                                                        viewModel.onPersonSelected(person.id)
                                                    }
                                                }
                                                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            OpenMonetisPersonAvatar(
                                                name = person.name,
                                                avatarUrl = person.effectiveAvatarUrl,
                                                size = 30.dp,
                                            )
                                            Text(
                                                text = person.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = colors.foreground,
                                            )
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = uiState.isSplitEnabled && uiState.splitDrafts.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                            .background(colors.background)
                                            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        uiState.splitDrafts.forEach { draft ->
                                            val person = uiState.catalogs.people.firstOrNull { it.id == draft.personId }
                                            if (person != null) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                ) {
                                                    OpenMonetisPersonAvatar(
                                                        name = person.name,
                                                        avatarUrl = person.effectiveAvatarUrl,
                                                        size = 32.dp,
                                                    )
                                                    Text(
                                                        text = person.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = colors.foreground,
                                                        modifier = Modifier.weight(1f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Row(
                                                        modifier = Modifier
                                                            .width(126.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(colors.card)
                                                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Text(
                                                            text = "R$",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.mutedForeground,
                                                        )
                                                        BasicTextField(
                                                            value = currencyTextFieldValue(draft.amountInput),
                                                            onValueChange = { next ->
                                                                viewModel.onSplitAmountChanged(person.id, next.text)
                                                            },
                                                            singleLine = true,
                                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                            textStyle = MaterialTheme.typography.titleSmall.asTabularMono().copy(
                                                                color = colors.foreground,
                                                                textAlign = TextAlign.End,
                                                            ),
                                                            cursorBrush = SolidColor(colors.brandStrong),
                                                            modifier = Modifier.weight(1f),
                                                            decorationBox = { inner ->
                                                                Box(contentAlignment = Alignment.CenterEnd) {
                                                                    if (draft.amountInput.isEmpty()) {
                                                                        Text(
                                                                            text = "0,00",
                                                                            style = MaterialTheme.typography.titleSmall.asTabularMono(),
                                                                            color = colors.mutedForeground.copy(alpha = 0.5f),
                                                                        )
                                                                    }
                                                                    inner()
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                ComposerFieldError(uiState.fieldErrors[ComposerField.SPLIT])
                            }
                        }

                    }
                }
            }

            // 4. Payment & Origin Card (usually the saved default)
            OpenMonetisSurfaceCard(
                modifier = Modifier.bringIntoViewRequester(paymentSection),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!isTransfer) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComposerSectionTitle("Meio de pagamento")
                            val methods = if (uiState.type == ComposerType.INCOME) {
                                ComposerPaymentMethod.entries.filterNot { it == ComposerPaymentMethod.CREDIT_CARD }
                            } else {
                                ComposerPaymentMethod.entries
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                methods.forEach { method ->
                                    SelectablePill(
                                        label = method.label,
                                        selected = uiState.paymentMethod == method,
                                        onClick = { viewModel.onPaymentMethodSelected(method) },
                                    )
                                }
                            }
                        }
                    }

                    if (isTransfer) {
                        TransferFromToStackedCards(
                            accounts = uiState.catalogs.accounts,
                            sourceAccountId = uiState.sourceAccountId,
                            destinationAccountId = uiState.destinationAccountId,
                            onSelectSource = viewModel::onSourceAccountSelected,
                            onSelectDestination = viewModel::onDestinationAccountSelected,
                            onSwap = viewModel::swapTransferAccounts,
                        )
                        ComposerFieldError(uiState.fieldErrors[ComposerField.TRANSFER_ACCOUNTS])
                    } else if (isCreditCard) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComposerSectionTitle("Cartão")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                uiState.catalogs.cards.forEach { card ->
                                    val isSelected = card.id == uiState.selectedCardId
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                            .background(if (isSelected) colors.accent else colors.background)
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) colors.brandStrong else colors.border,
                                                shape = RoundedCornerShape(OpenMonetisRadii.Control),
                                            )
                                            .clickable { viewModel.onCardSelected(card.id) }
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        OpenMonetisBrandLogo(
                                            logo = card.logo,
                                            fallbackIcon = Icons.Outlined.CreditCard,
                                            size = 30.dp,
                                            fallbackTint = colors.brandStrong,
                                            fallbackBackground = colors.accent,
                                        )
                                        Text(
                                            text = card.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.foreground,
                                        )
                                    }
                                }
                            }
                            ComposerFieldError(uiState.fieldErrors[ComposerField.CARD])
                        }
                        if (uiState.canChooseInvoice && uiState.selectedCardId != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ComposerInvoiceField(
                                    title = when {
                                        uiState.condition != ComposerCondition.INSTALLMENT -> "Fatura"
                                        isEditing -> "Fatura desta parcela"
                                        else -> "Fatura da 1ª parcela"
                                    },
                                    invoice = uiState.invoice,
                                    isLoadingQuote = uiState.isLoadingInvoiceQuote,
                                    onClick = { showInvoiceSheet = true },
                                )
                                ComposerFieldError(uiState.fieldErrors[ComposerField.INVOICE])
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComposerSectionTitle("Conta")
                            AccountLogoPickerRow(
                                accounts = uiState.catalogs.accounts,
                                selectedId = uiState.selectedAccountId,
                                onSelected = viewModel::onAccountSelected,
                            )
                            ComposerFieldError(uiState.fieldErrors[ComposerField.ACCOUNT])
                        }
                    }

                    if (!isEditing) {
                        HorizontalDivider(color = colors.border)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ComposerSectionTitle("Condição")
                            val conditions = if (isTransfer) {
                                listOf(ComposerCondition.SINGLE, ComposerCondition.RECURRING)
                            } else {
                                ComposerCondition.entries
                            }
                            ComposerSegmentedRow(
                                options = conditions.map { it to it.label },
                                selected = uiState.condition,
                                onSelected = viewModel::onConditionSelected,
                            )

                            if (uiState.condition == ComposerCondition.INSTALLMENT) {
                                if (uiState.isLoadingInstallments) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.brand,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "Calculando parcelas...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.mutedForeground,
                                        )
                                    }
                                } else if (uiState.installmentOptions.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        uiState.installmentOptions.take(24).forEach { opt ->
                                            val label = "${opt.count}x ${MoneyFormatter.formatBrl(opt.minimumAmount)}"
                                            SelectablePill(
                                                label = label,
                                                selected = uiState.selectedInstallmentCount == opt.count,
                                                onClick = { viewModel.onInstallmentCountSelected(opt.count) },
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "Informe o valor acima para simular o parcelamento.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.mutedForeground,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            } else if (uiState.condition == ComposerCondition.RECURRING) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ComposerRecurrenceFrequency.entries.forEach { freq ->
                                        SelectablePill(
                                            label = freq.label,
                                            selected = uiState.recurrenceFrequency == freq,
                                            onClick = { viewModel.onRecurrenceFrequencySelected(freq) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Extras Card: tags, receipts and note stay one tap away (progressive disclosure), so
            // the quick path is amount → description → category → save. Opens by itself when used.
            val extrasCount = uiState.selectedTagIds.size + uiState.attachments.size +
                (if (uiState.note.isNotBlank()) 1 else 0)
            var extrasExpanded by rememberSaveable { mutableStateOf(false) }
            val showExtras = extrasExpanded || extrasCount > 0 || uiState.isPreparingAttachment
            OpenMonetisSurfaceCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = extrasCount == 0) { extrasExpanded = !extrasExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Mais detalhes",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.foreground,
                            )
                            Text(
                                text = if (extrasCount > 0) {
                                    listOfNotNull(
                                        uiState.selectedTagIds.size.takeIf { it > 0 }?.let { if (it == 1) "1 etiqueta" else "$it etiquetas" },
                                        uiState.attachments.size.takeIf { it > 0 }?.let { if (it == 1) "1 comprovante" else "$it comprovantes" },
                                        "observação".takeIf { uiState.note.isNotBlank() },
                                    ).joinToString(" · ")
                                } else {
                                    "Etiquetas, comprovantes e observação"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.mutedForeground,
                            )
                        }
                        if (extrasCount == 0) {
                            Icon(
                                imageVector = if (showExtras) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showExtras) "Recolher detalhes" else "Mostrar detalhes",
                                tint = colors.mutedForeground,
                            )
                        }
                    }

                    AnimatedVisibility(visible = showExtras) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Tags + inline creation
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComposerSectionTitle("Etiquetas")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                uiState.catalogs.tags.forEach { tag ->
                                    SelectablePill(
                                        label = "#${tag.name}",
                                        selected = tag.id in uiState.selectedTagIds,
                                        onClick = { viewModel.onToggleTag(tag.id) },
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                        .background(colors.secondary)
                                        .clickable { showNewTagDialog = true }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = "Nova etiqueta",
                                        tint = colors.brandStrong,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Nova etiqueta",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.brandStrong,
                                    )
                                }
                            }
                        }

                            HorizontalDivider(color = colors.border)

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ComposerSectionTitle("Comprovantes")
                        if (uiState.attachments.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.attachments.forEach { att ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                                            .background(colors.background)
                                            .border(1.dp, colors.border, RoundedCornerShape(OpenMonetisRadii.Control))
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (att.mimeType == "application/pdf") {
                                                Icons.Outlined.PictureAsPdf
                                            } else {
                                                Icons.Outlined.AttachFile
                                            },
                                            contentDescription = null,
                                            tint = colors.brandStrong,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = att.fileName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeAttachment(att) },
                                            modifier = Modifier.size(44.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remover",
                                                tint = colors.mutedForeground,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OpenMonetisSecondaryButton(
                                text = "Anexos",
                                onClick = {
                                    documentPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                                },
                                enabled = !uiState.isPreparingAttachment && !uiState.isSubmitting,
                                leadingIcon = Icons.Outlined.AttachFile,
                                modifier = Modifier.weight(1f),
                            )
                            OpenMonetisSecondaryButton(
                                text = "Câmera",
                                onClick = {
                                    val file = viewModel.createCameraFile()
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                },
                                enabled = !uiState.isPreparingAttachment && !uiState.isSubmitting,
                                leadingIcon = Icons.Outlined.CameraAlt,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    HorizontalDivider(color = colors.border)

                    OpenMonetisTextField(
                        value = uiState.note,
                        onValueChange = viewModel::onNoteChanged,
                        label = "Observação",
                        placeholder = "Opcional",
                        singleLine = false,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )

                        }
                    }

                    if (isEditing && uiState.supportsSeriesScope) {
                        HorizontalDivider(color = colors.border)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Aplicar alterações em",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.mutedForeground,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TransactionActionScope.entries.forEach { scope ->
                                    val isSelected = scope == uiState.editScope
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                                            .background(if (isSelected) colors.accent else colors.background)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) colors.brandStrong else colors.border,
                                                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
                                            )
                                            .clickable { viewModel.onEditScopeSelected(scope) }
                                            .padding(horizontal = 8.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = scope.labelPtBr,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) colors.foreground else colors.mutedForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        }

        // Top floating Haze bar
        OpenMonetisGlassTopBar(
            title = when {
                isEditing -> "Editar lançamento"
                uiState.inboxItemId != null -> "Confirmar captura"
                else -> "Novo lançamento"
            },
            subtitle = uiState.inboxSourceLabel,
            hazeState = hazeState,
            navigationIcon = {
                IconButton(onClick = requestClose) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar",
                        tint = colors.foreground,
                    )
                }
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Sticky thumb-zone Save button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(colors.background.copy(alpha = 0.96f))
                .border(0.5.dp, colors.border.copy(alpha = 0.5f))
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = navBottom + 14.dp,
                ),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Errors from the server show right above the button the user just tapped.
            AnimatedVisibility(visible = !uiState.errorMessage.isNullOrBlank()) {
                OpenMonetisStatusBanner(
                    message = uiState.errorMessage.orEmpty(),
                    tone = BannerTone.ERROR,
                )
            }
            val currentSuccessLabel = successLabel
            if (currentSuccessLabel != null) {
                OpenMonetisSuccessBar(text = currentSuccessLabel)
            } else {
                OpenMonetisPrimaryButton(
                    text = when {
                        uiState.isSubmitting -> "Salvando..."
                        isEditing -> "Salvar alterações"
                        uiState.inboxItemId != null -> "Confirmar e lançar"
                        else -> "Salvar lançamento"
                    },
                    onClick = viewModel::onSubmit,
                    loading = uiState.isSubmitting,
                    enabled = !uiState.isPreparingAttachment,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            textContentColor = colors.mutedForeground,
            title = { Text(if (isEditing) "Descartar alterações?" else "Descartar lançamento?") },
            text = { Text("O que você preencheu será perdido.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onClose()
                }) {
                    Text("Descartar", color = colors.destructive, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Continuar editando", color = colors.foreground)
                }
            },
        )
    }

    if (showInvoiceSheet) {
        ComposerInvoiceSheet(
            invoice = uiState.invoice,
            fallbackPeriod = uiState.purchaseDate.take(7),
            onSelect = { period ->
                viewModel.onInvoicePeriodSelected(period)
                showInvoiceSheet = false
            },
            onDismiss = { showInvoiceSheet = false },
        )
    }

    if (showCategorySheet) {
        ComposerCategorySheet(
            categories = filteredCategories,
            selectedCategoryId = uiState.selectedCategoryId,
            onSelect = { id ->
                viewModel.onCategorySelected(id)
                showCategorySheet = false
            },
            onDismiss = { showCategorySheet = false },
        )
    }

    if (showNewTagDialog) {
        AlertDialog(
            onDismissRequest = { showNewTagDialog = false },
            containerColor = colors.card,
            titleContentColor = colors.foreground,
            title = { Text("Nova etiqueta") },
            text = {
                OpenMonetisTextField(
                    value = newTagName,
                    onValueChange = { newTagName = it },
                    label = "",
                    placeholder = "Ex.: Viagem, Trabalho",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newTagName.isNotBlank() && !uiState.isCreatingTag,
                    onClick = {
                        viewModel.onCreateTagInline(newTagName)
                        newTagName = ""
                        showNewTagDialog = false
                    },
                ) {
                    Text("Criar", color = colors.brandStrong, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTagDialog = false }) {
                    Text("Cancelar", color = colors.mutedForeground)
                }
            },
        )
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(if (selected) colors.primary.copy(alpha = 0.14f) else colors.secondary)
            .border(
                width = 1.dp,
                color = if (selected) colors.primary else colors.border,
                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.brandStrong else colors.mutedForeground,
        )
    }
}

@Composable
private fun TransferFromToStackedCards(
    accounts: List<com.openmonetis.core.model.AccountItem>,
    sourceAccountId: String?,
    destinationAccountId: String?,
    onSelectSource: (String) -> Unit,
    onSelectDestination: (String) -> Unit,
    onSwap: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()

    var expandedPicker by remember { mutableStateOf<String?>(null) }
    var swapRotationTarget by remember { mutableFloatStateOf(0f) }
    val swapRotation by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else swapRotationTarget,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "transferSwapRotation",
    )
    val swapInteraction = remember { MutableInteractionSource() }
    val swapPressed by swapInteraction.collectIsPressedAsState()
    val swapScale by animateFloatAsState(
        targetValue = if (swapPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = OpenMonetisMotion.snappySpring(),
        label = "transferSwapScale",
    )

    val sourceAccount = accounts.firstOrNull { it.id == sourceAccountId }
    val destinationAccount = accounts.firstOrNull { it.id == destinationAccountId }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TransferAccountBlock(
                    directionLabel = "De",
                    account = sourceAccount,
                    isExpanded = expandedPicker == "from",
                    onClick = { expandedPicker = if (expandedPicker == "from") null else "from" },
                )
                TransferAccountBlock(
                    directionLabel = "Para",
                    account = destinationAccount,
                    isExpanded = expandedPicker == "to",
                    onClick = { expandedPicker = if (expandedPicker == "to") null else "to" },
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(2f)
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = swapScale
                        scaleY = swapScale
                        rotationZ = swapRotation
                    }
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(3.dp, colors.card, CircleShape)
                    .clickable(
                        interactionSource = swapInteraction,
                        indication = null,
                        onClick = {
                            swapRotationTarget += 180f
                            onSwap()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Inverter contas",
                    tint = colors.primaryForeground,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        AnimatedVisibility(visible = expandedPicker != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ComposerSectionTitle(
                    if (expandedPicker == "from") "Selecionar conta de origem" else "Selecionar conta de destino",
                )
                AccountLogoPickerRow(
                    accounts = accounts,
                    selectedId = if (expandedPicker == "from") sourceAccountId else destinationAccountId,
                    onSelected = { id ->
                        if (expandedPicker == "from") onSelectSource(id) else onSelectDestination(id)
                        expandedPicker = null
                    },
                )
            }
        }
    }
}

@Composable
private fun TransferAccountBlock(
    directionLabel: String,
    account: com.openmonetis.core.model.AccountItem?,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.background)
            .border(
                width = if (isExpanded) 1.5.dp else 1.dp,
                color = if (isExpanded) colors.brandStrong else colors.border,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OpenMonetisBrandLogo(
            logo = account?.logo,
            fallbackIcon = Icons.Outlined.AccountBalance,
            size = 38.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = directionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.mutedForeground,
            )
            Text(
                text = account?.name ?: "Escolher conta",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account != null) {
                Text(
                    text = "Saldo: ${MoneyFormatter.formatBrl(account.balance)}",
                    style = MaterialTheme.typography.labelSmall.asTabularMono(),
                    color = colors.mutedForeground,
                )
            }
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = "Alterar conta",
            tint = colors.mutedForeground,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AccountLogoPickerRow(
    accounts: List<com.openmonetis.core.model.AccountItem>,
    selectedId: String?,
    onSelected: (String) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        accounts.forEach { account ->
            val isSelected = account.id == selectedId
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                    .background(if (isSelected) colors.accent else colors.background)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.brandStrong else colors.border,
                        shape = RoundedCornerShape(OpenMonetisRadii.Control),
                    )
                    .clickable { onSelected(account.id) }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OpenMonetisBrandLogo(
                    logo = account.logo,
                    fallbackIcon = Icons.Outlined.AccountBalance,
                    size = 30.dp,
                )
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.foreground,
                )
            }
        }
    }
}

@Composable
private fun ComposerSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = OpenMonetisTheme.colors.foreground,
    )
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
            .background(if (selected) colors.accent else colors.background)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.brandStrong else colors.border,
                shape = RoundedCornerShape(OpenMonetisRadii.Pill),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.foreground else colors.mutedForeground,
        )
    }
}

@Composable
private fun <T> ComposerSegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.secondary)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(innerRadius))
                    .background(if (isSelected) colors.card else colors.secondary)
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, colors.border, RoundedCornerShape(innerRadius))
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelected(value) }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.foreground else colors.mutedForeground,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Entry type switch: a tinted indicator slides to the chosen type, which takes the same colour the
 * amount uses (expense red, income green, transfer blue) and the icons of the home quick actions,
 * so the choice reads at a glance and the change is felt (tick haptic) as well as seen.
 */
@Composable
private fun ComposerTypeSelector(
    selected: ComposerType,
    onSelected: (ComposerType) -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberPrefersReducedMotion()
    val types = ComposerType.entries
    val selectedIndex = types.indexOf(selected)

    fun accentOf(type: ComposerType) = when (type) {
        ComposerType.EXPENSE -> colors.destructive
        ComposerType.INCOME -> colors.success
        ComposerType.TRANSFER -> colors.info
    }
    fun iconOf(type: ComposerType) = when (type) {
        ComposerType.EXPENSE -> LucideIcons.ArrowUpRight
        ComposerType.INCOME -> LucideIcons.ArrowDownLeft
        ComposerType.TRANSFER -> LucideIcons.ArrowLeftRight
    }
    fun labelOf(type: ComposerType) = when (type) {
        ComposerType.EXPENSE -> "Despesa"
        ComposerType.INCOME -> "Receita"
        // Same wording as the home quick action; "Transferência" + icon does not fit a third.
        ComposerType.TRANSFER -> "Transferir"
    }

    val indicatorPosition by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "composerTypeIndicator",
    )
    val accent by animateColorAsState(
        targetValue = accentOf(selected),
        animationSpec = if (reducedMotion) snap() else tween(OpenMonetisMotion.DurationBaseMs),
        label = "composerTypeAccent",
    )
    val innerRadius = OpenMonetisRadii.concentricInner(OpenMonetisRadii.Control, 4.dp)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
            .background(colors.secondary)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        val segmentWidth = maxWidth / types.size
        // Sliding indicator under the labels (one element that moves, not three that blink).
        Box(
            modifier = Modifier
                .offset { IntOffset((segmentWidth * indicatorPosition).roundToPx(), 0) }
                .width(segmentWidth)
                .height(48.dp)
                .clip(RoundedCornerShape(innerRadius))
                .background(colors.card)
                .background(accent.copy(alpha = if (colors.isDark) 0.18f else 0.10f))
                .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(innerRadius)),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            types.forEach { type ->
                val isSelected = type == selected
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) accentOf(type) else colors.mutedForeground,
                    animationSpec = if (reducedMotion) snap() else tween(OpenMonetisMotion.DurationFastMs),
                    label = "composerTypeContent",
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(innerRadius))
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelected(type)
                                }
                            },
                        ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = iconOf(type),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = labelOf(type),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = contentColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Inline error under a field: says what to fix, where it is, and is announced by TalkBack. */
@Composable
private fun ComposerFieldError(message: String?) {
    val colors = OpenMonetisTheme.colors
    AnimatedVisibility(visible = message != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = colors.destructive,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.destructive,
            )
        }
    }
}

private fun CategoryItem.displayName(): String =
    if (!parentName.isNullOrBlank()) "$parentName · $name" else name

/**
 * Category choice tuned for speed: the user's most used categories first (from the last two
 * months), the current pick always visible, and the full searchable list one tap away.
 */
@Composable
private fun ComposerCategoryPicker(
    categories: List<CategoryItem>,
    recentCategoryIds: List<String>,
    selectedCategoryId: String?,
    suggestionSource: String?,
    error: String?,
    onSelect: (String) -> Unit,
    onShowAll: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    val quickPicks = remember(categories, recentCategoryIds, selectedCategoryId) {
        val byId = categories.associateBy { it.id }
        val ordered = LinkedHashSet<String>()
        selectedCategoryId?.takeIf { it in byId }?.let { ordered += it }
        recentCategoryIds.filter { it in byId }.forEach { ordered += it }
        categories.forEach { if (ordered.size < 8) ordered += it.id }
        ordered.take(8).mapNotNull { byId[it] }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ComposerSectionTitle("Categoria")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPicks.forEach { category ->
                SelectablePill(
                    label = category.displayName(),
                    selected = selectedCategoryId == category.id,
                    onClick = { onSelect(category.id) },
                )
            }
            if (categories.size > quickPicks.size) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(OpenMonetisRadii.Pill))
                        .background(colors.secondary)
                        .clickable(onClick = onShowAll)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.brandStrong,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Todas (${categories.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.brandStrong,
                    )
                }
            }
        }
        if (suggestionSource != null && error == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = colors.mutedForeground,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Mesma categoria do último “$suggestionSource”",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.mutedForeground,
                )
            }
        }
        ComposerFieldError(error)
    }
}

/** Full category list with search, grouped as "Pai · Filha", for anything beyond the quick picks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComposerCategorySheet(
    categories: List<CategoryItem>,
    selectedCategoryId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = OpenMonetisTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(categories, query) {
        val q = query.trim()
        categories
            .filter { q.isEmpty() || it.displayName().contains(q, ignoreCase = true) }
            .sortedBy { it.displayName().lowercase() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.card,
        contentColor = colors.foreground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Escolha a categoria",
                style = MaterialTheme.typography.titleMedium,
                color = colors.foreground,
            )
            OpenMonetisTextField(
                value = query,
                onValueChange = { query = it },
                label = "",
                placeholder = "Buscar categoria",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.mutedForeground,
                    )
                },
            )
            if (filtered.isEmpty()) {
                Text(
                    text = "Nenhuma categoria com esse nome.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedForeground,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                filtered.forEach { category ->
                    val isSelected = category.id == selectedCategoryId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(OpenMonetisRadii.Control))
                            .clickable { onSelect(category.id) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = category.displayName(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.foreground,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selecionada",
                                tint = colors.brandStrong,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
