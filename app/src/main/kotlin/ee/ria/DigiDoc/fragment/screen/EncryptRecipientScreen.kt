// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.fragment.screen

import android.content.res.Configuration
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarDefaults.inputFieldColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.text.isDigitsOnly
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.asFlow
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.cryptolib.Addressee
import ee.ria.DigiDoc.domain.model.settings.CDOCSetting
import ee.ria.DigiDoc.ui.component.crypto.EncryptPasswordDialog
import ee.ria.DigiDoc.ui.component.crypto.bottombar.EncryptBottomBar
import ee.ria.DigiDoc.ui.component.crypto.bottombar.EncryptButtonBottomBar
import ee.ria.DigiDoc.ui.component.crypto.bottomsheet.RecipientBottomSheet
import ee.ria.DigiDoc.ui.component.menu.SettingsMenuBottomSheet
import ee.ria.DigiDoc.ui.component.shared.ContentLoadingScreen
import ee.ria.DigiDoc.ui.component.shared.InvisibleElement
import ee.ria.DigiDoc.ui.component.shared.MessageDialog
import ee.ria.DigiDoc.ui.component.shared.PreventResize
import ee.ria.DigiDoc.ui.component.shared.Recipient
import ee.ria.DigiDoc.ui.component.shared.StatusAnnouncer
import ee.ria.DigiDoc.ui.component.shared.StatusSnackbarHost
import ee.ria.DigiDoc.ui.component.shared.TabItem
import ee.ria.DigiDoc.ui.component.shared.TabView
import ee.ria.DigiDoc.ui.component.shared.TopBar
import ee.ria.DigiDoc.ui.component.shared.recipientCertText
import ee.ria.DigiDoc.ui.component.shared.recipientContentDescription
import ee.ria.DigiDoc.ui.component.shared.rememberLocalNetworkPermissionRequester
import ee.ria.DigiDoc.ui.theme.Dimensions.SPadding
import ee.ria.DigiDoc.ui.theme.Dimensions.XSPadding
import ee.ria.DigiDoc.ui.theme.Dimensions.dividerHeight
import ee.ria.DigiDoc.ui.theme.Dimensions.iconSizeXXS
import ee.ria.DigiDoc.ui.theme.Dimensions.invisibleElementHeight
import ee.ria.DigiDoc.ui.theme.Dimensions.zeroPadding
import ee.ria.DigiDoc.ui.theme.RIADigiDocTheme
import ee.ria.DigiDoc.utils.Route
import ee.ria.DigiDoc.utils.accessibility.AccessibilityUtil.Companion.readCharacterByCharacter
import ee.ria.DigiDoc.utils.accessibility.AccessibilityUtil.Companion.sendAccessibilityEvent
import ee.ria.DigiDoc.utils.accessibility.AccessibilityUtil.Companion.spokenDates
import ee.ria.DigiDoc.utils.extensions.reachedBottom
import ee.ria.DigiDoc.utils.snackbar.SnackBarManager.showMessage
import ee.ria.DigiDoc.utils.snackbar.SnackbarType
import ee.ria.DigiDoc.utilsLib.logging.LoggingUtil.Companion.debugLog
import ee.ria.DigiDoc.utilsLib.validator.PersonalCodeValidator
import ee.ria.DigiDoc.viewmodel.EncryptRecipientViewModel
import ee.ria.DigiDoc.viewmodel.EncryptViewModel
import ee.ria.DigiDoc.viewmodel.shared.SharedContainerViewModel
import ee.ria.DigiDoc.viewmodel.shared.SharedMenuViewModel
import ee.ria.DigiDoc.viewmodel.shared.SharedRecipientViewModel
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

private const val RECIPIENT_TAB_INDEX = 0
private const val PASSWORD_TAB_INDEX = 1
private const val NO_ADDED_INDEX = -1

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun EncryptRecipientScreen(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    sharedMenuViewModel: SharedMenuViewModel,
    sharedContainerViewModel: SharedContainerViewModel,
    sharedRecipientViewModel: SharedRecipientViewModel,
    encryptRecipientViewModel: EncryptRecipientViewModel = hiltViewModel(),
) {
    val logTag = "EncryptRecipientScreen"
    val context = LocalContext.current

    val scope = rememberCoroutineScope()
    val requestLocalNetworkPermission = rememberLocalNetworkPermissionRequester()

    val cryptoContainer by sharedContainerViewModel.cryptoContainer.collectAsState()
    val cryptoContainerContentVersion by sharedContainerViewModel.cryptoContainerContentVersion.collectAsState()

    val isEncrypting by encryptRecipientViewModel.isEncrypting.collectAsState()
    val isSettingsMenuBottomSheetVisible = rememberSaveable { mutableStateOf(false) }
    val showPasswordDialog = rememberSaveable { mutableStateOf(false) }

    val recipientAddedSuccess = remember { mutableStateOf(false) }
    val recipientAddedSuccessText = stringResource(id = R.string.crypto_recipients_recipient_add_success)

    val encryptionButtonEnabled = remember { mutableStateOf(true) }
    val containerEncryptedSuccess = remember { mutableStateOf(false) }
    val containerEncryptedSuccessText = stringResource(id = R.string.crypto_create_success)

    var statusAnnouncement by remember { mutableStateOf("") }

    val containerRecipientList by encryptRecipientViewModel.containerRecipients.collectAsState()

    val hasRecipients = containerRecipientList.isNotEmpty()
    val showRecipientBottomSheet = remember { mutableStateOf(false) }
    var actionRecipient by rememberSaveable { mutableStateOf<Addressee?>(null) }
    val clickedRecipient = rememberSaveable { mutableStateOf<Addressee?>(null) }
    val openRemoveRecipientDialog = rememberSaveable { mutableStateOf(false) }

    val recipientRemoved = stringResource(id = R.string.recipient_removed)
    val recipientRemovalCancelled = stringResource(id = R.string.recipient_removal_cancelled)

    val removeRecipientDialogMessage =
        stringResource(id = R.string.crypto_recipient_remove_confirmation_message)
    val removeRecipientCancelButtonContentDescription =
        stringResource(id = R.string.crypto_cancel_recipient_removal_button)
    val removeRecipientOkButtonContentDescription =
        stringResource(id = R.string.crypto_confirm_recipient_removal_button)

    val invalidPersonalCodeMessage =
        stringResource(id = R.string.signature_update_mobile_id_invalid_personal_code)

    val closeRecipientDialog = {
        openRemoveRecipientDialog.value = false
    }
    val dismissRemoveRecipientDialog = {
        closeRecipientDialog()
        sendAccessibilityEvent(context, recipientRemovalCancelled)
    }

    val encryptViewModel: EncryptViewModel =
        hiltViewModel(
            viewModelStoreOwner =
                remember {
                    navController.getBackStackEntry(Route.Encrypt.route)
                },
        )
    val isCdoc2 = encryptViewModel.cdocSetting == CDOCSetting.CDOC2
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(RECIPIENT_TAB_INDEX) }

    val tabRecipientTitle = stringResource(R.string.crypto_encrypt_tab_recipient)
    val tabPasswordTitle = stringResource(R.string.crypto_encrypt_tab_password)

    var expanded by rememberSaveable { mutableStateOf(false) }
    val searchText by encryptRecipientViewModel.searchText.collectAsState()
    val recipientSearchState by encryptRecipientViewModel.recipientSearchState.collectAsState()
    val hasSearched by encryptRecipientViewModel.hasSearched.asFlow().collectAsState(false)

    val dismissSearch = {
        expanded = false
        encryptRecipientViewModel.onSearchTextChange("")
    }

    LaunchedEffect(cryptoContainer, cryptoContainerContentVersion) {
        cryptoContainer?.let {
            encryptRecipientViewModel.updateContainerRecipients(sharedContainerViewModel)
        }
    }

    LaunchedEffect(encryptRecipientViewModel.isRecipientAdded) {
        encryptRecipientViewModel.isRecipientAdded.asFlow().collect { isRecipientAdded ->
            if (isRecipientAdded) {
                withContext(Main) {
                    recipientAddedSuccess.value = true
                    encryptRecipientViewModel.handleIsRecipientAdded(false)
                }
            }
        }
    }

    LaunchedEffect(encryptRecipientViewModel.isContainerEncrypted) {
        encryptRecipientViewModel.isContainerEncrypted.asFlow().collect { isContainerEncrypted ->
            if (isContainerEncrypted) {
                withContext(Main) {
                    containerEncryptedSuccess.value = true
                    delay(2000)

                    encryptRecipientViewModel.handleIsContainerEncrypted(false)
                    containerEncryptedSuccess.value = false
                    navController.navigate(Route.Encrypt.route) {
                        popUpTo(Route.Home.route) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                    delay(500)
                    encryptionButtonEnabled.value = true
                }
            }
        }
    }

    LaunchedEffect(encryptRecipientViewModel.encryptedContainer) {
        encryptRecipientViewModel.encryptedContainer.asFlow().collect { encrypted ->
            encrypted?.let {
                sharedContainerViewModel.setCryptoContainer(it, true)
                encryptRecipientViewModel.resetEncryptedContainer()
            }
        }
    }

    LaunchedEffect(encryptRecipientViewModel.errorState) {
        encryptRecipientViewModel.errorState.asFlow().collect { error ->
            error?.let {
                showMessage(context, error)
                encryptionButtonEnabled.value = true
                encryptRecipientViewModel.resetErrorState()
            }
        }
    }

    LaunchedEffect(recipientAddedSuccess.value) {
        if (recipientAddedSuccess.value) {
            showMessage(recipientAddedSuccessText, SnackbarType.SUCCESS)
            recipientAddedSuccess.value = false
        }
    }

    LaunchedEffect(containerEncryptedSuccess.value) {
        if (containerEncryptedSuccess.value) {
            showMessage(containerEncryptedSuccessText, SnackbarType.SUCCESS)
            containerEncryptedSuccess.value = false
        }
    }

    LaunchedEffect(statusAnnouncement) {
        if (statusAnnouncement.isNotEmpty()) {
            delay(1.seconds)
            statusAnnouncement = ""
        }
    }

    LaunchedEffect(hasRecipients) {
        if (hasRecipients && selectedTabIndex == PASSWORD_TAB_INDEX) {
            selectedTabIndex = RECIPIENT_TAB_INDEX
        }
    }

    Scaffold(
        modifier =
            modifier
                .semantics {
                    testTagsAsResourceId = true
                }.testTag("encryptRecipientsScreen"),
        snackbarHost = { StatusSnackbarHost() },
        topBar = {
            if (!expanded || isEncrypting) {
                TopBar(
                    modifier = modifier,
                    sharedMenuViewModel = sharedMenuViewModel,
                    title = null,
                    showRightSideIcons = !isEncrypting,
                    onLeftButtonClick = {
                        if (isEncrypting) {
                            encryptRecipientViewModel.cancelEncryption()
                            encryptionButtonEnabled.value = true
                        }
                        navController.navigateUp()
                    },
                    onRightSecondaryButtonClick = {
                        isSettingsMenuBottomSheetVisible.value = true
                    },
                )
            }
        },
        bottomBar = {
            if (cryptoContainer != null) {
                if (isCdoc2 && selectedTabIndex == PASSWORD_TAB_INDEX) {
                    EncryptButtonBottomBar(
                        modifier = modifier,
                        encryptButtonIcon = R.drawable.ic_m3_arrow_forward_48dp_wght400,
                        encryptButtonName = R.string.next_button,
                        encryptButtonContentDescription = R.string.next_button,
                        isEncryptButtonEnabled = !isEncrypting,
                        onEncryptButtonClick = { showPasswordDialog.value = true },
                    )
                } else {
                    EncryptBottomBar(
                        modifier = modifier,
                        isEncryptButtonEnabled = encryptionButtonEnabled.value && !isEncrypting,
                        onEncryptClick = {
                            if (encryptionButtonEnabled.value) {
                                encryptionButtonEnabled.value = false
                                expanded = false
                                scope.launch {
                                    if (encryptRecipientViewModel.encryptsWithManualKeyServer(cryptoContainer)) {
                                        requestLocalNetworkPermission()
                                    }
                                    encryptRecipientViewModel.encrypt(cryptoContainer)
                                }
                            }
                        },
                    )
                }
            }
        },
    ) { paddingValues ->
        SettingsMenuBottomSheet(
            navController = navController,
            isBottomSheetVisible = isSettingsMenuBottomSheetVisible,
        )

        @Composable
        fun RecipientTab(tabModifier: Modifier) {
            RecipientTabContent(
                modifier = tabModifier,
                expanded = expanded,
                onExpandedChange = { expanded = it },
                searchText = searchText,
                onSearchTextChange = encryptRecipientViewModel::onSearchTextChange,
                invalidPersonalCodeMessage = invalidPersonalCodeMessage,
                onSearch = { encryptRecipientViewModel.onQueryTextChange(it) },
                onDismissSearch = dismissSearch,
                recipientList = recipientSearchState.recipients,
                hasSearched = hasSearched,
                allFoundRecipientsAdded = recipientSearchState.allFoundRecipientsAdded,
                containerRecipientList = containerRecipientList,
                onAddRecipientToContainer = { recipient ->
                    encryptRecipientViewModel.addRecipientToContainer(
                        recipient,
                        sharedContainerViewModel,
                    )
                },
                onRecipientClick = { recipient ->
                    clickedRecipient.value = recipient
                    showRecipientBottomSheet.value = true
                },
                onAnnounce = { statusAnnouncement = it },
            )
        }

        if (isCdoc2) {
            Column(
                modifier = modifier.padding(paddingValues).fillMaxSize(),
            ) {
                StatusAnnouncer(message = statusAnnouncement)

                TabView(
                    modifier = modifier,
                    testTag = "encryptRecipientTabView",
                    selectedTabIndex = selectedTabIndex,
                    onTabSelected = { index ->
                        selectedTabIndex = index
                        if (index != RECIPIENT_TAB_INDEX) expanded = false
                    },
                    tabItems =
                        listOf(
                            TabItem(tabRecipientTitle) {
                                RecipientTab(Modifier.fillMaxSize())
                            },
                            TabItem(tabPasswordTitle, enabled = !hasRecipients) {
                                PasswordTabContent(modifier = Modifier.fillMaxSize())
                            },
                        ),
                )
            }
        } else {
            Column(
                modifier = modifier.padding(paddingValues).fillMaxWidth(),
            ) {
                StatusAnnouncer(message = statusAnnouncement)

                RecipientTab(Modifier.fillMaxWidth())
            }
        }

        if (showPasswordDialog.value) {
            EncryptPasswordDialog(
                modifier = modifier,
                onDismiss = { showPasswordDialog.value = false },
                onEncrypt = { keyLabel, password ->
                    debugLog(logTag, "User submitted password encryption dialog")
                    showPasswordDialog.value = false
                    encryptionButtonEnabled.value = false
                    encryptRecipientViewModel.encryptWithPassword(
                        keyLabel = keyLabel,
                        password = password.toByteArray(Charsets.UTF_8),
                        sharedContainerViewModel = sharedContainerViewModel,
                    )
                },
            )
        }

        if (openRemoveRecipientDialog.value) {
            MessageDialog(
                modifier = modifier,
                title = stringResource(R.string.recipient_remove_button),
                message = removeRecipientDialogMessage,
                showIcons = false,
                dismissButtonText = stringResource(R.string.cancel_button),
                confirmButtonText = stringResource(R.string.remove_title),
                dismissButtonContentDescription = removeRecipientCancelButtonContentDescription,
                confirmButtonContentDescription = removeRecipientOkButtonContentDescription,
                onDismissRequest = dismissRemoveRecipientDialog,
                onDismissButton = dismissRemoveRecipientDialog,
                onConfirmButton = {
                    scope.launch(IO) {
                        sharedContainerViewModel.removeRecipient(cryptoContainer, actionRecipient)
                    }

                    closeRecipientDialog()
                    sendAccessibilityEvent(context, recipientRemoved)
                },
            )
        }

        if (isEncrypting) {
            ContentLoadingScreen(modifier = modifier, contentPadding = paddingValues)
        }

        RecipientBottomSheet(
            modifier = modifier,
            showSheet = showRecipientBottomSheet,
            clickedRecipient = clickedRecipient,
            sharedRecipientViewModel = sharedRecipientViewModel,
            navController = navController,
            isRecipientRemoveShown = true,
            openRemoveRecipientDialog = openRemoveRecipientDialog,
            onRecipientRemove = { actionRecipient = it },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
private fun RecipientTabContent(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    invalidPersonalCodeMessage: String,
    onSearch: (String) -> Unit,
    onDismissSearch: () -> Unit,
    recipientList: List<Addressee>,
    hasSearched: Boolean,
    allFoundRecipientsAdded: Boolean,
    containerRecipientList: List<Addressee>,
    onAddRecipientToContainer: (Addressee) -> Unit,
    onRecipientClick: (Addressee) -> Unit,
    onAnnounce: (String) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val searchListState = rememberLazyListState()
    val mainListState = rememberLazyListState()
    val recipientText = stringResource(id = R.string.crypto_recipient_title)
    val addedRecipientText = stringResource(id = R.string.crypto_recipient_added_title)
    val spokenDateFormat = stringResource(id = R.string.spoken_date_format)
    val locale = LocalConfiguration.current.locales[0]
    var addedFromIndex by remember { mutableIntStateOf(NO_ADDED_INDEX) }

    LaunchedEffect(recipientList) {
        if (addedFromIndex == NO_ADDED_INDEX) return@LaunchedEffect
        val focusedRecipient = recipientList.getOrNull(addedFromIndex)
        addedFromIndex = NO_ADDED_INDEX
        focusedRecipient?.let {
            onAnnounce(
                recipientContentDescription(
                    it,
                    recipientText,
                    spokenDates(recipientCertText(context, it), spokenDateFormat, locale),
                ),
            )
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Start,
    ) {
        if (!expanded) {
            Text(
                text = stringResource(id = R.string.crypto_container_recipients_title),
                maxLines = 2,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(SPadding)
                        .semantics { heading() }
                        .focusable(enabled = true)
                        .focusTarget()
                        .focusProperties { canFocus = true },
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        val searchBarPadding = if (!expanded) SPadding else zeroPadding
        SearchBar(
            modifier = Modifier.padding(horizontal = searchBarPadding),
            inputField = {
                SearchBarDefaults.InputField(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .semantics {
                                if (searchText.isDigitsOnly()) {
                                    readCharacterByCharacter(searchText)
                                }
                            },
                    query = searchText,
                    onQueryChange = onSearchTextChange,
                    onSearch = {
                        if (searchText.isDigitsOnly() &&
                            searchText.length == 11 &&
                            !PersonalCodeValidator.isPersonalCodeValid(searchText)
                        ) {
                            showMessage(invalidPersonalCodeMessage)
                            return@InputField
                        }
                        onSearch(searchText)
                        focusManager.clearFocus()
                    },
                    expanded = expanded,
                    enabled = true,
                    placeholder = {
                        PreventResize {
                            Text(stringResource(id = R.string.crypto_recipients_search))
                        }
                    },
                    leadingIcon = {
                        Icon(
                            modifier = Modifier.size(iconSizeXXS),
                            imageVector = ImageVector.vectorResource(R.drawable.ic_m3_search_48dp_wght400),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (expanded) {
                            IconButton(
                                modifier =
                                    Modifier
                                        .padding(end = XSPadding)
                                        .size(iconSizeXXS)
                                        .testTag("searchCancelButton"),
                                onClick = onDismissSearch,
                                content = {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_m3_close_48dp_wght400),
                                        contentDescription =
                                            stringResource(
                                                id = R.string.crypto_recipients_search_cancel,
                                            ),
                                    )
                                },
                            )
                        }
                    },
                    onExpandedChange = onExpandedChange,
                    colors = inputFieldColors(),
                    interactionSource = null,
                )
            },
            expanded = expanded,
            onExpandedChange = onExpandedChange,
        ) {
            LazyColumn(
                state = searchListState,
                modifier = Modifier.testTag("lazyColumnScrollView"),
            ) {
                if (recipientList.isNotEmpty()) {
                    item {
                        HorizontalDivider(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(SPadding)
                                    .height(dividerHeight),
                        )
                    }
                    itemsIndexed(recipientList) { index, recipient ->
                        RecipientItem(
                            modifier = Modifier,
                            recipient = recipient,
                            isMoreOptionsButtonShown = false,
                            onClick = {
                                addedFromIndex = index
                                onAddRecipientToContainer(it)
                            },
                        )
                    }
                } else if (hasSearched) {
                    item {
                        val emptyListText =
                            if (allFoundRecipientsAdded) {
                                R.string.crypto_recipients_already_added
                            } else {
                                R.string.crypto_recipients_search_empty
                            }
                        Box(
                            modifier =
                                Modifier
                                    .then(
                                        if (containerRecipientList.isEmpty()) {
                                            Modifier.fillParentMaxSize()
                                        } else {
                                            Modifier.fillMaxWidth()
                                        },
                                    ).padding(SPadding),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                modifier = Modifier.testTag("encryptRecipientsListEmpty"),
                                textAlign = TextAlign.Center,
                                text = stringResource(id = emptyListText),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
                if (containerRecipientList.isNotEmpty()) {
                    item {
                        Text(
                            modifier =
                                Modifier
                                    .padding(horizontal = SPadding)
                                    .padding(top = SPadding)
                                    .semantics {
                                        heading()
                                        testTagsAsResourceId = true
                                    }.testTag("encryptRecentlyAddedRecipientsListTitle"),
                            text = stringResource(R.string.crypto_container_latest_recipients_title),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Start,
                        )
                    }
                    items(containerRecipientList, key = { recipientKey(it) }) { recipient ->
                        RecipientItem(
                            modifier = Modifier.animateItem(),
                            recipient = recipient,
                            recipientText = addedRecipientText,
                            onClick = { onRecipientClick(it) },
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(invisibleElementHeight))
                    if (searchListState.reachedBottom()) {
                        InvisibleElement(modifier = Modifier)
                    }
                }
            }
        }
        if (!expanded) {
            LazyColumn(
                state = mainListState,
                modifier = Modifier.testTag("lazyColumnScrollView"),
            ) {
                item {
                    Text(
                        modifier =
                            Modifier
                                .padding(horizontal = SPadding)
                                .padding(top = SPadding)
                                .semantics {
                                    heading()
                                    testTagsAsResourceId = true
                                }.testTag("encryptRecipientsDescription"),
                        text = stringResource(R.string.crypto_recipients_description),
                        textAlign = TextAlign.Start,
                    )
                }
                if (containerRecipientList.isNotEmpty()) {
                    item {
                        Text(
                            modifier =
                                Modifier
                                    .padding(horizontal = SPadding)
                                    .padding(top = SPadding)
                                    .semantics {
                                        heading()
                                        testTagsAsResourceId = true
                                    }.testTag("encryptRecipientsListTitle"),
                            text = stringResource(R.string.crypto_container_added_recipients_title),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Start,
                        )
                    }
                    items(containerRecipientList, key = { recipientKey(it) }) { recipient ->
                        RecipientItem(
                            modifier = Modifier.animateItem(),
                            recipient = recipient,
                            recipientText = addedRecipientText,
                            onClick = { onRecipientClick(it) },
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(invisibleElementHeight))
                        if (mainListState.reachedBottom()) {
                            InvisibleElement(modifier = Modifier)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordTabContent(modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier) {
        item {
            Text(
                modifier =
                    Modifier
                        .padding(horizontal = SPadding)
                        .padding(top = SPadding)
                        .semantics {
                            heading()
                            testTagsAsResourceId = true
                        }.testTag("encryptPasswordDescription"),
                text = stringResource(R.string.crypto_password_encryption_description),
                textAlign = TextAlign.Start,
            )
        }
    }
}

@Composable
private fun RecipientItem(
    modifier: Modifier,
    recipient: Addressee,
    isMoreOptionsButtonShown: Boolean = true,
    recipientText: String = stringResource(id = R.string.crypto_recipient_title),
    onClick: (Addressee) -> Unit = {},
) {
    Column(modifier = modifier) {
        Recipient(
            recipient = recipient,
            isMoreOptionsButtonShown = isMoreOptionsButtonShown,
            recipientText = recipientText,
            onClick = onClick,
        )
        HorizontalDivider(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(SPadding)
                    .height(dividerHeight),
        )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EncryptRecipientScreenPreview() {
    RIADigiDocTheme {
        EncryptRecipientScreen(
            sharedMenuViewModel = hiltViewModel(),
            sharedContainerViewModel = hiltViewModel(),
            sharedRecipientViewModel = hiltViewModel(),
            navController = rememberNavController(),
        )
    }
}

private fun recipientKey(recipient: Addressee): String =
    recipient.lockIndex?.let { "lock-$it" } ?: "added-${recipient.data.contentHashCode()}"
