package com.pluto.app.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.domain.model.Currency
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.ExchangeRate
import com.pluto.app.domain.model.Money
import com.pluto.app.domain.model.WalletTransaction
import com.pluto.app.domain.model.WalletTransactionType
import com.pluto.app.domain.model.WalletValuation
import com.pluto.app.ui.components.CurrencyBadge
import com.pluto.app.ui.components.DualCurrencyAmountView
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.components.PlutoTopBar
import com.pluto.app.ui.components.SectionHeader
import com.pluto.app.ui.components.pairedAmount
import com.pluto.app.ui.components.signedDualAmount
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailScreen(
  wallet: CurrencyWallet,
  viewModel: WalletViewModel,
  onNavigateBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  LaunchedEffect(wallet.id) {
    viewModel.setSelectedWalletId(wallet.id)
  }

  val walletsLoadState by viewModel.walletsLoadState.collectAsStateWithLifecycle()
  val loadedWallets = (walletsLoadState as? WalletsLoadState.Loaded)?.wallets
  val liveWallet = loadedWallets?.find { it.id == wallet.id }
  var wasObservedInStore by remember(wallet.id) { mutableStateOf(false) }
  LaunchedEffect(liveWallet, wallet.id) {
    if (liveWallet != null) {
      wasObservedInStore = true
    }
  }
  val isDeletedOrMissing = wasObservedInStore && walletsLoadState is WalletsLoadState.Loaded && liveWallet == null
  val currentWallet = liveWallet ?: wallet
  var showDeleteDialog by remember { mutableStateOf(false) }

  if (isDeletedOrMissing) {
    Scaffold(
      modifier = modifier
        .fillMaxSize()
        .testTag("wallet_detail_not_found"),
      topBar = {
        PlutoTopBar(
          title = "Wallet Not Found",
          onNavigateBack = onNavigateBack,
          backButtonTestTag = "wallet_detail_back_button"
        )
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center
      ) {
        EmptyState(
          icon = Icons.Rounded.AccountBalanceWallet,
          title = "Wallet not found",
          description = "This currency wallet was deleted or is no longer available.",
          actionText = "Back to Wallets",
          onActionClick = onNavigateBack,
          actionTestTag = "wallet_not_found_back_button",
          modifier = Modifier.widthIn(max = 520.dp)
        )
      }
    }
    return
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Delete ${currentWallet.currency.code} Wallet") },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
        ) {
          Text("Are you sure you want to delete this wallet and its ledger history? Recorded expenses in this currency will NOT be affected.")
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteWallet(currentWallet.id) {
              showDeleteDialog = false
              onNavigateBack()
            }
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("confirm_delete_wallet_button")
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteDialog = false },
          modifier = Modifier.heightIn(min = 48.dp)
        ) {
          Text("Cancel")
        }
      }
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      PlutoTopBar(
        title = "${currentWallet.currency.code} Ledger",
        onNavigateBack = onNavigateBack,
        titleStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        backButtonTestTag = "wallet_detail_back_button",
        actions = {
          IconButton(
            onClick = { showDeleteDialog = true },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("wallet_detail_delete_button")
          ) {
            Icon(
              Icons.Rounded.Delete,
              contentDescription = "Delete ${currentWallet.currency.code} wallet",
              tint = MaterialTheme.colorScheme.error
            )
          }
        }
      )
    }
  ) { innerPadding ->
    WalletDetailPaneContent(
      wallet = currentWallet,
      viewModel = viewModel,
      onRecoverMissingWallet = onNavigateBack,
      modifier = Modifier.padding(innerPadding)
    )
  }
}

@Composable
fun WalletDetailPaneContent(
  wallet: CurrencyWallet,
  viewModel: WalletViewModel,
  modifier: Modifier = Modifier,
  onRecoverMissingWallet: (() -> Unit)? = null
) {
  LaunchedEffect(wallet.id) {
    viewModel.setSelectedWalletId(wallet.id)
  }

  val walletsLoadState by viewModel.walletsLoadState.collectAsStateWithLifecycle()
  val allWallets by viewModel.allWallets.collectAsStateWithLifecycle()
  val loadedWallets = (walletsLoadState as? WalletsLoadState.Loaded)?.wallets
  val liveWallet = loadedWallets?.find { it.id == wallet.id }
  var wasObservedInStore by remember(wallet.id) { mutableStateOf(false) }
  LaunchedEffect(liveWallet, wallet.id) {
    if (liveWallet != null) {
      wasObservedInStore = true
    }
  }

  if (walletsLoadState is WalletsLoadState.Error) {
    val errState = walletsLoadState as WalletsLoadState.Error
    Box(
      modifier = modifier
        .fillMaxSize()
        .testTag("wallet_detail_error"),
      contentAlignment = Alignment.Center
    ) {
      EmptyState(
        icon = Icons.Rounded.Warning,
        title = "Couldn't load wallet",
        description = errState.message,
        actionText = "Retry",
        onActionClick = viewModel::retryWallets,
        actionTestTag = "wallet_detail_retry_button",
        modifier = Modifier.widthIn(max = 520.dp)
      )
    }
    return
  }

  if (wasObservedInStore && walletsLoadState is WalletsLoadState.Loaded && liveWallet == null) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .testTag("wallet_detail_not_found"),
      contentAlignment = Alignment.Center
    ) {
      EmptyState(
        icon = Icons.Rounded.AccountBalanceWallet,
        title = "Wallet not found",
        description = "This currency wallet was deleted or is no longer available.",
        actionText = if (onRecoverMissingWallet != null) "Back to Wallets" else null,
        onActionClick = onRecoverMissingWallet,
        actionTestTag = "wallet_not_found_back_button",
        modifier = Modifier.widthIn(max = 520.dp)
      )
    }
    return
  }

  val currentWallet = liveWallet ?: wallet
  val transactions by viewModel.selectedWalletTransactions.collectAsStateWithLifecycle()
  val valuationSummary by viewModel.portfolioValuation.collectAsStateWithLifecycle()
  val isTransactionSubmitting by viewModel.isTransactionSubmitting.collectAsStateWithLifecycle()

  val walletValuation = valuationSummary?.walletValuations?.find { it.wallet.id == currentWallet.id }
  val homeRate = (walletValuation as? WalletValuation.Valued)?.currentRate

  var showDepositDialog by remember { mutableStateOf(false) }
  var showWithdrawDialog by remember { mutableStateOf(false) }
  var showTransferDialog by remember { mutableStateOf(false) }
  var depositError by remember { mutableStateOf<String?>(null) }
  var withdrawError by remember { mutableStateOf<String?>(null) }
  var transferError by remember { mutableStateOf<String?>(null) }

  if (showDepositDialog) {
    DepositDialog(
      wallet = currentWallet,
      homeRate = (walletValuation as? WalletValuation.Valued)?.currentRate,
      isSubmitting = isTransactionSubmitting,
      externalErrorMessage = depositError,
      onClearExternalError = { depositError = null },
      onDismiss = {
        depositError = null
        showDepositDialog = false
      },
      onConfirm = { amount, note ->
        depositError = null
        viewModel.deposit(
          walletId = currentWallet.id,
          amount = amount,
          note = note,
          onSuccess = {
            depositError = null
            showDepositDialog = false
          },
          onError = { msg -> depositError = msg }
        )
      }
    )
  }

  if (showWithdrawDialog) {
    WithdrawDialog(
      wallet = currentWallet,
      homeRate = (walletValuation as? WalletValuation.Valued)?.currentRate,
      isSubmitting = isTransactionSubmitting,
      externalErrorMessage = withdrawError,
      onClearExternalError = { withdrawError = null },
      onDismiss = {
        withdrawError = null
        showWithdrawDialog = false
      },
      onConfirm = { amount, note ->
        withdrawError = null
        viewModel.withdraw(
          walletId = currentWallet.id,
          amount = amount,
          note = note,
          onSuccess = {
            withdrawError = null
            showWithdrawDialog = false
          },
          onError = { msg -> withdrawError = msg }
        )
      }
    )
  }

  if (showTransferDialog) {
    val otherWallets = allWallets.filter { it.id != currentWallet.id }
    TransferDialog(
      sourceWallet = currentWallet,
      availableWallets = otherWallets,
      homeRate = (walletValuation as? WalletValuation.Valued)?.currentRate,
      homeRates = valuationSummary?.walletValuations
        .orEmpty()
        .mapNotNull { (it as? WalletValuation.Valued)?.currentRate }
        .associateBy { it.fromCurrency.code },
      isSubmitting = isTransactionSubmitting,
      externalErrorMessage = transferError,
      onClearExternalError = { transferError = null },
      onDismiss = {
        transferError = null
        showTransferDialog = false
      },
      onConfirm = { destWalletId, amount, note ->
        transferError = null
        viewModel.transfer(
          sourceWalletId = currentWallet.id,
          destinationWalletId = destWalletId,
          amount = amount,
          note = note,
          onSuccess = {
            transferError = null
            showTransferDialog = false
          },
          onError = { msg -> transferError = msg }
        )
      }
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxSize()
        .testTag("wallet_detail_content"),
      contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 36.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Header holding balance card
      item(key = "wallet_hero_card") {
        WalletHeroCard(
          wallet = currentWallet,
          valuation = walletValuation
        )
      }

      // Actions: Deposit, Withdraw, Transfer
      item(key = "wallet_actions_row") {
        WalletActionsRow(
          hasOtherWallets = allWallets.size > 1,
          onDepositClick = { showDepositDialog = true },
          onWithdrawClick = { showWithdrawDialog = true },
          onTransferClick = { showTransferDialog = true }
        )
      }

      // Section header
      item(key = "wallet_ledger_header") {
        SectionHeader(
          title = "Ledger History",
          badgeText = "${transactions.size} entries",
          modifier = Modifier.padding(top = PlutoSpacing.sm)
        )
      }

      if (walletsLoadState is WalletsLoadState.Loading && transactions.isEmpty()) {
        item(key = "wallet_ledger_loading") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
          ) {
            CircularProgressIndicator()
          }
        }
      } else if (transactions.isEmpty()) {
        item(key = "wallet_ledger_empty") {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 24.dp),
            contentAlignment = Alignment.Center
          ) {
            EmptyState(
              icon = Icons.AutoMirrored.Rounded.ReceiptLong,
              title = "No Ledger Transactions",
              description = "This wallet was opened with ${
                pairedAmount(
                  currentWallet.initialBalance,
                  homeRate?.takeIf { it.fromCurrency == currentWallet.currency }
                    ?.convert(currentWallet.initialBalance)
                ).compactLabel()
              }. Record deposits, withdrawals, or transfers to track movements.",
              actionText = "Deposit Funds",
              onActionClick = { showDepositDialog = true },
              actionTestTag = "empty_deposit_action_button"
            )
          }
        }
      } else {
        items(transactions, key = { it.id }) { tx ->
          TransactionItemCard(
            transaction = tx,
            walletCurrency = currentWallet.currency,
            homeRate = homeRate
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletHeroCard(
  wallet: CurrencyWallet,
  valuation: WalletValuation?,
  modifier: Modifier = Modifier
) {
  val heroBg = MaterialTheme.colorScheme.primary
  val heroFg = MaterialTheme.colorScheme.onPrimary

  PlutoCard(
    modifier = modifier.fillMaxWidth(),
    shape = PlutoShapes.extraLarge,
    containerColor = heroBg,
    contentColor = heroFg,
    borderColor = heroBg,
    testTag = "wallet_hero_card"
  ) {
    Column(modifier = Modifier.padding(PlutoSpacing.xl)) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(end = 8.dp)
        ) {
          CurrencyBadge(currency = wallet.currency)
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = wallet.currency.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = heroFg,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }

        Surface(
          shape = PlutoShapes.small,
          color = heroFg.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, heroFg.copy(alpha = 0.22f))
        ) {
          Text(
            text = "Opened with ${
              pairedAmount(
                wallet.initialBalance,
                (valuation as? WalletValuation.Valued)?.currentRate
                  ?.takeIf { it.fromCurrency == wallet.currency }
                  ?.convert(wallet.initialBalance)
              ).compactLabel()
            }",
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            modifier = Modifier.padding(horizontal = PlutoSpacing.sm, vertical = PlutoSpacing.xs),
            color = heroFg
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "CURRENT HOLDING BALANCE",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = androidx.compose.ui.unit.TextUnit(0.9f, androidx.compose.ui.unit.TextUnitType.Sp),
        color = heroFg.copy(alpha = 0.72f)
      )

      Text(
        text = wallet.balance.format(),
        style = MaterialTheme.typography.headlineLarge.merge(PlutoNumericStyle),
        fontWeight = FontWeight.Bold,
        color = heroFg,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.height(4.dp))

      when (valuation) {
        is WalletValuation.Valued -> {
          val walletPair = pairedAmount(wallet.balance, valuation.homeValue)
          walletPair.secondary?.let { secondary ->
            Text(
              text = secondary,
              style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
              color = heroFg.copy(alpha = 0.85f),
              fontWeight = FontWeight.SemiBold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(PlutoSpacing.xxs))
          }
          Text(
            text = "${valuation.homeValue.currency.code} reference · ${valuation.compositionPercentage.toPlainString()}% of portfolio",
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = heroFg.copy(alpha = 0.72f),
            fontWeight = FontWeight.Medium
          )
        }
        is WalletValuation.Unavailable -> {
          Text(
            text = "Exchange rate currently unavailable for portfolio valuation",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
          )
        }
        null -> {}
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletActionsRow(
  hasOtherWallets: Boolean,
  onDepositClick: () -> Unit,
  onWithdrawClick: () -> Unit,
  onTransferClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val fontScale = LocalDensity.current.fontScale
      val useWrappedGrid = maxWidth < 360.dp || fontScale >= 1.25f

      if (useWrappedGrid) {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = onDepositClick,
            modifier = Modifier
              .weight(1f, fill = true)
              .widthIn(min = 132.dp)
              .heightIn(min = 48.dp)
              .testTag("wallet_action_deposit"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Deposit", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          FilledTonalButton(
            onClick = onWithdrawClick,
            modifier = Modifier
              .weight(1f, fill = true)
              .widthIn(min = 132.dp)
              .heightIn(min = 48.dp)
              .testTag("wallet_action_withdraw"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Withdraw", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          OutlinedButton(
            onClick = onTransferClick,
            enabled = hasOtherWallets,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("wallet_action_transfer"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Transfer", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = onDepositClick,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("wallet_action_deposit"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Deposit", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          FilledTonalButton(
            onClick = onWithdrawClick,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("wallet_action_withdraw"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Withdraw", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          OutlinedButton(
            onClick = onTransferClick,
            enabled = hasOtherWallets,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("wallet_action_transfer"),
            shape = PlutoShapes.large,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
          ) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Transfer", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }

    if (!hasOtherWallets) {
      Text(
        text = "Add another currency wallet to transfer funds between wallets.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("wallet_transfer_disabled_hint")
      )
    }
  }
}

@Composable
private fun TransactionItemCard(
  transaction: WalletTransaction,
  walletCurrency: Currency,
  homeRate: ExchangeRate? = null,
  modifier: Modifier = Modifier
) {
  val isPositive = transaction.isPositiveMovement
  val color = if (isPositive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
  val iconTint = color
  val iconBg = MaterialTheme.colorScheme.surfaceVariant

  val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()) }
  val dateString = remember(transaction.timestamp) { dateFormat.format(Date(transaction.timestamp)) }
  val typeLabel = when (transaction.type) {
    WalletTransactionType.DEPOSIT -> "Deposit"
    WalletTransactionType.WITHDRAWAL -> "Withdrawal"
    WalletTransactionType.TRANSFER_IN -> "Transfer Received"
    WalletTransactionType.TRANSFER_OUT -> "Transfer Sent"
  }
  val homeEquivalent = homeRate
    ?.takeIf { it.fromCurrency == transaction.amount.currency }
    ?.convert(transaction.amount)
  val amountPair = signedDualAmount(
    dest = transaction.amount.takeIf { homeEquivalent != null },
    home = homeEquivalent ?: transaction.amount,
    isPositive = isPositive
  )
  val accessibilitySummary = buildString {
    append("$typeLabel, ${amountPair.spokenText()} in ${walletCurrency.code}, $dateString")
    if (transaction.note.isNotBlank()) {
      append(", note: ${transaction.note}")
    }
  }

  PlutoCard(
    modifier = modifier
      .fillMaxWidth()
      .semantics(mergeDescendants = true) {
        contentDescription = accessibilitySummary
      },
    onClick = null,
    shape = PlutoShapes.large,
    testTag = "wallet_transaction_item_${transaction.id}"
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .padding(PlutoSpacing.lg)
    ) {
      val fontScale = LocalDensity.current.fontScale
      val stackAmount = maxWidth < 320.dp || fontScale >= 1.4f

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Type Icon Circle
        Surface(
          shape = CircleShape,
          color = iconBg,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.size(42.dp)
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = when (transaction.type) {
                WalletTransactionType.DEPOSIT -> Icons.Rounded.ArrowDownward
                WalletTransactionType.WITHDRAWAL -> Icons.Rounded.ArrowUpward
                WalletTransactionType.TRANSFER_IN -> Icons.Rounded.SwapHoriz
                WalletTransactionType.TRANSFER_OUT -> Icons.Rounded.SwapHoriz
              },
              contentDescription = null,
              tint = iconTint,
              modifier = Modifier.size(20.dp)
            )
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = typeLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
          )

          if (transaction.note.isNotBlank()) {
            Text(
              text = transaction.note,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }

          if (transaction.targetAmount != null && transaction.exchangeRate != null) {
            val targetAmount = transaction.targetAmount
            val rateStr = transaction.exchangeRate.rate.stripTrailingZeros().toPlainString()
            val targetHome = homeRate
              ?.takeIf { it.fromCurrency == targetAmount.currency }
              ?.convert(targetAmount)
            val targetLabel = pairedAmount(targetAmount, targetHome).compactLabel()
            val rateInfo = if (transaction.type == WalletTransactionType.TRANSFER_OUT) {
              "Sent to ${targetAmount.currency.code} ($targetLabel @ rate $rateStr)"
            } else {
              "Received from ${targetAmount.currency.code} ($targetLabel @ rate $rateStr)"
            }
            Text(
              text = rateInfo,
              style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
              color = MaterialTheme.colorScheme.primary
            )
          }

          Text(
            text = dateString,
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
          )

          if (stackAmount) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = amountPair.primary,
              style = MaterialTheme.typography.titleMedium.merge(PlutoNumericStyle),
              fontWeight = FontWeight.Bold,
              color = color
            )
            amountPair.secondary?.let { secondary ->
              Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        if (!stackAmount) {
          Spacer(modifier = Modifier.width(12.dp))
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = amountPair.primary,
              style = MaterialTheme.typography.titleMedium.merge(PlutoNumericStyle),
              fontWeight = FontWeight.Bold,
              color = color
            )
            amountPair.secondary?.let { secondary ->
              Text(
                text = secondary,
                style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DepositDialog(
  wallet: CurrencyWallet,
  homeRate: ExchangeRate? = null,
  isSubmitting: Boolean = false,
  externalErrorMessage: String? = null,
  onClearExternalError: () -> Unit = {},
  onDismiss: () -> Unit,
  onConfirm: (BigDecimal, String) -> Unit
) {
  var amountInput by remember { mutableStateOf("") }
  var noteInput by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val displayedError = errorMessage ?: externalErrorMessage
  val balanceHome = homeRate
    ?.takeIf { it.fromCurrency == wallet.currency }
    ?.convert(wallet.balance)
  val amountHome = remember(amountInput, homeRate, wallet.currency) {
    val parsed = amountInput.trim().toBigDecimalOrNull() ?: return@remember null
    homeRate
      ?.takeIf { it.fromCurrency == wallet.currency }
      ?.convert(Money.of(parsed, wallet.currency))
  }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = { Text("Deposit to ${wallet.currency.code} Wallet") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .testTag("deposit_dialog_scroll_body"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Enter amount to add to your holding balance:",
          style = MaterialTheme.typography.bodyMedium
        )

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            val sanitized = wallet.currency.sanitizeAmountInput(it) ?: return@OutlinedTextField
            amountInput = sanitized
            errorMessage = null
            onClearExternalError()
          },
          label = { Text("Amount (${wallet.currency.code})") },
          placeholder = { Text(wallet.currency.zeroPlaceholder()) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          keyboardOptions = KeyboardOptions(
            keyboardType = if (wallet.currency.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Next
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_amount_input")
        )

        amountHome?.takeIf { it.currency != wallet.currency }?.let { home ->
          Text(
            text = "≈ ${home.format()}",
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("deposit_amount_home_preview")
          )
        }

        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          label = { Text("Note (optional)") },
          placeholder = { Text("e.g. Salary, ATM Deposit") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_note_input")
        )

        if (displayedError != null) {
          Text(
            text = displayedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("deposit_error_message")
          )
        }
      }
    },
    confirmButton = {
      PlutoButton(
        text = if (isSubmitting) "Processing..." else "Deposit",
        onClick = {
          val bd = try {
            BigDecimal(amountInput.trim())
          } catch (_: Exception) {
            null
          }
          if (bd == null || bd <= BigDecimal.ZERO) {
            errorMessage = "Please enter an amount strictly greater than zero"
          } else {
            onConfirm(bd, noteInput)
          }
        },
        variant = PlutoButtonVariant.PRIMARY,
        enabled = !isSubmitting,
        testTag = "deposit_confirm_button"
      )
    },
    dismissButton = {
      PlutoButton(
        text = "Cancel",
        onClick = onDismiss,
        variant = PlutoButtonVariant.GHOST,
        enabled = !isSubmitting
      )
    }
  )
}

@Composable
private fun WithdrawDialog(
  wallet: CurrencyWallet,
  homeRate: ExchangeRate? = null,
  isSubmitting: Boolean = false,
  externalErrorMessage: String? = null,
  onClearExternalError: () -> Unit = {},
  onDismiss: () -> Unit,
  onConfirm: (BigDecimal, String) -> Unit
) {
  var amountInput by remember { mutableStateOf("") }
  var noteInput by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  val displayedError = errorMessage ?: externalErrorMessage
  val balanceHome = homeRate
    ?.takeIf { it.fromCurrency == wallet.currency }
    ?.convert(wallet.balance)
  val amountHome = remember(amountInput, homeRate, wallet.currency) {
    val parsed = amountInput.trim().toBigDecimalOrNull() ?: return@remember null
    homeRate
      ?.takeIf { it.fromCurrency == wallet.currency }
      ?.convert(Money.of(parsed, wallet.currency))
  }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = { Text("Withdraw from ${wallet.currency.code} Wallet") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .testTag("withdraw_dialog_scroll_body"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Available balance: ${pairedAmount(wallet.balance, balanceHome).compactLabel()}",
          style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary
        )

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            val sanitized = wallet.currency.sanitizeAmountInput(it) ?: return@OutlinedTextField
            amountInput = sanitized
            errorMessage = null
            onClearExternalError()
          },
          label = { Text("Amount (${wallet.currency.code})") },
          placeholder = { Text(wallet.currency.zeroPlaceholder()) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          keyboardOptions = KeyboardOptions(
            keyboardType = if (wallet.currency.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Next
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("withdraw_amount_input")
        )

        amountHome?.takeIf { it.currency != wallet.currency }?.let { home ->
          Text(
            text = "≈ ${home.format()}",
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("withdraw_amount_home_preview")
          )
        }

        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          label = { Text("Note (optional)") },
          placeholder = { Text("e.g. Cash withdrawal") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("withdraw_note_input")
        )

        if (displayedError != null) {
          Text(
            text = displayedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("withdraw_error_message")
          )
        }
      }
    },
    confirmButton = {
      PlutoButton(
        text = if (isSubmitting) "Processing..." else "Withdraw",
        onClick = {
          val bd = try {
            BigDecimal(amountInput.trim())
          } catch (_: Exception) {
            null
          }
          if (bd == null || bd <= BigDecimal.ZERO) {
            errorMessage = "Please enter an amount strictly greater than zero"
          } else if (bd > wallet.balance.amount) {
            errorMessage = "Insufficient funds. Available: ${pairedAmount(wallet.balance, balanceHome).compactLabel()}"
          } else {
            onConfirm(bd, noteInput)
          }
        },
        variant = PlutoButtonVariant.PRIMARY,
        enabled = !isSubmitting,
        testTag = "withdraw_confirm_button"
      )
    },
    dismissButton = {
      PlutoButton(
        text = "Cancel",
        onClick = onDismiss,
        variant = PlutoButtonVariant.GHOST,
        enabled = !isSubmitting
      )
    }
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransferDialog(
  sourceWallet: CurrencyWallet,
  availableWallets: List<CurrencyWallet>,
  homeRate: ExchangeRate? = null,
  homeRates: Map<String, ExchangeRate> = emptyMap(),
  isSubmitting: Boolean = false,
  externalErrorMessage: String? = null,
  onClearExternalError: () -> Unit = {},
  onDismiss: () -> Unit,
  onConfirm: (String, BigDecimal, String) -> Unit
) {
  var selectedDestWalletId by remember {
    mutableStateOf(availableWallets.firstOrNull()?.id ?: "")
  }
  var amountInput by remember { mutableStateOf("") }
  var noteInput by remember { mutableStateOf("") }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var expandedDropdown by remember { mutableStateOf(false) }

  val targetWallet = availableWallets.find { it.id == selectedDestWalletId }
  val displayedError = errorMessage ?: externalErrorMessage
  val balanceHome = homeRate
    ?.takeIf { it.fromCurrency == sourceWallet.currency }
    ?.convert(sourceWallet.balance)
  val amountHome = remember(amountInput, homeRate, sourceWallet.currency) {
    val parsed = amountInput.trim().toBigDecimalOrNull() ?: return@remember null
    homeRate
      ?.takeIf { it.fromCurrency == sourceWallet.currency }
      ?.convert(Money.of(parsed, sourceWallet.currency))
  }

  AlertDialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    title = { Text("Transfer from ${sourceWallet.currency.code}") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .navigationBarsPadding()
          .imePadding()
          .testTag("transfer_dialog_scroll_body"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "Available balance: ${pairedAmount(sourceWallet.balance, balanceHome).compactLabel()}",
          style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary
        )

        // Destination wallet selector
        ExposedDropdownMenuBox(
          expanded = expandedDropdown,
          onExpandedChange = { expandedDropdown = !expandedDropdown }
        ) {
          OutlinedTextField(
            value = targetWallet?.let { "${it.currency.name} (${it.currency.code})" } ?: "Select destination",
            onValueChange = {},
            readOnly = true,
            label = { Text("Transfer to") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDropdown) },
            modifier = Modifier
              .fillMaxWidth()
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
              .testTag("transfer_dest_selector")
          )

          ExposedDropdownMenu(
            expanded = expandedDropdown,
            onDismissRequest = { expandedDropdown = false }
          ) {
            availableWallets.forEach { w ->
              DropdownMenuItem(
                text = {
                  Text(
                    text = "${w.currency.name} (${w.currency.code}) — Balance: ${
                      pairedAmount(
                        w.balance,
                        homeRates[w.currency.code]?.convert(w.balance)
                      ).compactLabel()
                    }",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                },
                onClick = {
                  selectedDestWalletId = w.id
                  expandedDropdown = false
                  onClearExternalError()
                }
              )
            }
          }
        }

        OutlinedTextField(
          value = amountInput,
          onValueChange = {
            val sanitized = sourceWallet.currency.sanitizeAmountInput(it) ?: return@OutlinedTextField
            amountInput = sanitized
            errorMessage = null
            onClearExternalError()
          },
          label = { Text("Amount (${sourceWallet.currency.code})") },
          placeholder = { Text(sourceWallet.currency.zeroPlaceholder()) },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyLarge.merge(PlutoNumericStyle),
          keyboardOptions = KeyboardOptions(
            keyboardType = if (sourceWallet.currency.decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal,
            imeAction = ImeAction.Next
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_amount_input")
        )

        amountHome?.takeIf { it.currency != sourceWallet.currency }?.let { home ->
          Text(
            text = "≈ ${home.format()}",
            style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("transfer_amount_home_preview")
          )
        }

        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          label = { Text("Note (optional)") },
          placeholder = { Text("e.g. Monthly savings, FX swap") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("transfer_note_input")
        )

        if (displayedError != null) {
          Text(
            text = displayedError,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.testTag("transfer_error_message")
          )
        }
      }
    },
    confirmButton = {
      PlutoButton(
        text = if (isSubmitting) "Processing..." else "Confirm Transfer",
        onClick = {
          val bd = try {
            BigDecimal(amountInput.trim())
          } catch (_: Exception) {
            null
          }
          if (selectedDestWalletId.isBlank()) {
            errorMessage = "Please select a destination wallet"
          } else if (bd == null || bd <= BigDecimal.ZERO) {
            errorMessage = "Please enter an amount strictly greater than zero"
          } else if (bd > sourceWallet.balance.amount) {
            errorMessage = "Insufficient funds. Available: ${pairedAmount(sourceWallet.balance, balanceHome).compactLabel()}"
          } else {
            onConfirm(selectedDestWalletId, bd, noteInput)
          }
        },
        variant = PlutoButtonVariant.PRIMARY,
        enabled = !isSubmitting,
        testTag = "transfer_confirm_button"
      )
    },
    dismissButton = {
      PlutoButton(
        text = "Cancel",
        onClick = onDismiss,
        variant = PlutoButtonVariant.GHOST,
        enabled = !isSubmitting
      )
    }
  )
}
