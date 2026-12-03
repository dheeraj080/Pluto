package com.pluto.app.ui.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pluto.app.R
import com.pluto.app.domain.model.CurrencyWallet
import com.pluto.app.domain.model.PortfolioValuationSummary
import com.pluto.app.domain.model.UserSettings
import com.pluto.app.domain.model.WalletValuation
import com.pluto.app.ui.components.CurrencyBadge
import com.pluto.app.ui.components.DualCurrencyAmountView
import com.pluto.app.ui.components.EmptyState
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.components.PlutoTopBar
import com.pluto.app.ui.components.SectionHeader
import com.pluto.app.ui.components.dualAmount
import com.pluto.app.ui.components.pairedAmount
import com.pluto.app.ui.theme.PlutoMotion
import com.pluto.app.ui.theme.PlutoNumericStyle
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing
import com.pluto.app.ui.theme.plutoPressableScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletListScreen(
  viewModel: WalletViewModel,
  userSettings: UserSettings,
  onNavigateBack: () -> Unit,
  onAddWalletClick: () -> Unit,
  onWalletClick: (CurrencyWallet) -> Unit,
  onEditWalletClick: (CurrencyWallet) -> Unit,
  modifier: Modifier = Modifier
) {
  val walletsLoadState by viewModel.walletsLoadState.collectAsStateWithLifecycle()
  val valuationSummary by viewModel.portfolioValuation.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  var walletToDelete by remember { mutableStateOf<CurrencyWallet?>(null) }
  var selectedWalletId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is WalletUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
        is WalletUiEvent.TransactionRecorded -> snackbarHostState.showSnackbar(event.message)
        else -> {}
      }
    }
  }

  if (walletToDelete != null) {
    val wallet = walletToDelete!!
    AlertDialog(
      onDismissRequest = { walletToDelete = null },
      title = { Text("Delete ${wallet.currency.code} Wallet?") },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
        ) {
          Text(
            text = "This removes the ${wallet.currency.code} wallet from your portfolio. Recorded ${wallet.currency.code} expenses remain intact."
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteWallet(wallet.id) {
              if (selectedWalletId == wallet.id) {
                selectedWalletId = null
              }
              walletToDelete = null
            }
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("confirm_delete_wallet_button")
        ) {
          Text("Delete Wallet")
        }
      },
      dismissButton = {
        TextButton(
          onClick = { walletToDelete = null },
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
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      PlutoTopBar(
        title = "Currency Wallets",
        onNavigateBack = onNavigateBack,
        titleStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        backButtonTestTag = "wallet_list_back_button"
      )
    },
    floatingActionButton = {
      val fabInteraction = remember { MutableInteractionSource() }
      FloatingActionButton(
        onClick = onAddWalletClick,
        interactionSource = fabInteraction,
        shape = PlutoShapes.large,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(
          defaultElevation = 0.dp,
          pressedElevation = 0.dp,
          focusedElevation = 0.dp,
          hoveredElevation = 0.dp
        ),
        modifier = Modifier
          .plutoPressableScale(
            enabled = true,
            pressedScale = PlutoMotion.PressScale,
            interactionSource = fabInteraction
          )
          .testTag("wallet_fab_add")
      ) {
        Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Wallet")
      }
    }
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
    ) {
      val isWideLayout = maxWidth >= 600.dp
      val summary = valuationSummary

      when (val loadState = walletsLoadState) {
        is WalletsLoadState.Loading -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .testTag("wallet_list_loading"),
            contentAlignment = Alignment.Center
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(PlutoSpacing.md)
            ) {
              CircularProgressIndicator(modifier = Modifier.testTag("wallet_list_loading_indicator"))
              Text(
                text = "Loading currency wallets...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }

        is WalletsLoadState.Error -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .testTag("wallet_list_error"),
            contentAlignment = Alignment.Center
          ) {
            EmptyState(
              icon = Icons.Rounded.Warning,
              title = "Couldn't load wallets",
              description = loadState.message,
              actionText = "Retry",
              onActionClick = viewModel::retryWallets,
              actionTestTag = "wallet_list_retry_button"
            )
          }
        }

        is WalletsLoadState.Loaded -> {
          if (loadState.wallets.isEmpty()) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
              contentAlignment = Alignment.Center
            ) {
              EmptyState(
                icon = Icons.Rounded.AccountBalanceWallet,
                illustrationRes = R.drawable.img_empty_wallets,
                title = "No Currency Wallets",
                description = "Track money you hold across countries. Add a wallet for EUR, USD, INR or other currencies.",
                actionText = "Add Your First Wallet",
                onActionClick = onAddWalletClick,
                actionTestTag = "wallet_empty_add_button",
                modifier = Modifier.widthIn(max = 520.dp)
              )
            }
          } else if (summary == null) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .testTag("wallet_list_loading"),
              contentAlignment = Alignment.Center
            ) {
              CircularProgressIndicator(modifier = Modifier.testTag("wallet_list_loading_indicator"))
            }
          } else if (isWideLayout) {
            val activeWallet = summary.walletValuations
              .find { it.wallet.id == selectedWalletId }?.wallet
              ?: summary.walletValuations.firstOrNull()?.wallet

            Row(modifier = Modifier.fillMaxSize()) {
              LazyColumn(
                modifier = Modifier
                  .weight(0.46f)
                  .fillMaxHeight()
                  .testTag("wallet_list_items"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                item(key = "portfolio_hero") {
                  PortfolioHeroCard(summary = summary)
                }
                item(key = "wallets_header") {
                  SectionHeader(title = "Your Wallets")
                }
                items(summary.walletValuations, key = { it.wallet.id }) { valuation ->
                  WalletItemCard(
                    valuation = valuation,
                    isSelected = activeWallet?.id == valuation.wallet.id,
                    onCardClick = { selectedWalletId = valuation.wallet.id },
                    onEditClick = { onEditWalletClick(valuation.wallet) },
                    onDeleteClick = { walletToDelete = valuation.wallet }
                  )
                }
              }

              VerticalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
              )

              Box(
                modifier = Modifier
                  .weight(0.54f)
                  .fillMaxHeight()
              ) {
                if (activeWallet != null) {
                  WalletDetailPaneContent(
                    wallet = activeWallet,
                    viewModel = viewModel
                  )
                }
              }
            }
          } else {
            Box(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.TopCenter
            ) {
              LazyColumn(
                modifier = Modifier
                  .widthIn(max = 600.dp)
                  .fillMaxSize()
                  .testTag("wallet_list_items"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                item(key = "portfolio_hero") {
                  PortfolioHeroCard(summary = summary)
                }

                item(key = "wallets_header") {
                  SectionHeader(title = "Your Wallets")
                }

                items(summary.walletValuations, key = { it.wallet.id }) { valuation ->
                  WalletItemCard(
                    valuation = valuation,
                    onCardClick = { onWalletClick(valuation.wallet) },
                    onEditClick = { onEditWalletClick(valuation.wallet) },
                    onDeleteClick = { walletToDelete = valuation.wallet }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PortfolioHeroCard(
  summary: PortfolioValuationSummary,
  modifier: Modifier = Modifier
) {
  val total = dualAmount(summary.totalValuedDestAmount, summary.totalValuedHomeAmount)
  val heroBg = MaterialTheme.colorScheme.primary
  val heroFg = MaterialTheme.colorScheme.onPrimary

  PlutoCard(
    modifier = modifier.fillMaxWidth(),
    shape = PlutoShapes.extraLarge,
    containerColor = heroBg,
    contentColor = heroFg,
    borderColor = heroBg,
    testTag = "portfolio_hero_card"
  ) {
    Column(modifier = Modifier.padding(PlutoSpacing.xl)) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        Text(
          text = "CURRENT PORTFOLIO VALUE",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          letterSpacing = androidx.compose.ui.unit.TextUnit(0.9f, androidx.compose.ui.unit.TextUnitType.Sp),
          color = heroFg.copy(alpha = 0.72f)
        )
        Surface(
          shape = PlutoShapes.small,
          color = heroFg.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, heroFg.copy(alpha = 0.22f))
        ) {
          Text(
            text = "${summary.totalWalletsCount} currenc${if (summary.totalWalletsCount == 1) "y" else "ies"}",
            style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
            fontWeight = FontWeight.SemiBold,
            color = heroFg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = total.primary,
        style = MaterialTheme.typography.headlineLarge.merge(PlutoNumericStyle),
        fontWeight = FontWeight.Bold,
        color = heroFg,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )

      total.secondary?.let { secondary ->
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "$secondary in home currency (${summary.homeCurrency.code})",
          style = MaterialTheme.typography.bodyMedium.merge(PlutoNumericStyle),
          fontWeight = FontWeight.Medium,
          color = heroFg.copy(alpha = 0.78f),
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }

      if (summary.isPartiallyValued) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "(${summary.unavailableWalletsCount} wallet rate currently unavailable)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error
        )
      }
    }
  }
}

@Composable
private fun WalletItemCard(
  valuation: WalletValuation,
  onCardClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  isSelected: Boolean = false,
  modifier: Modifier = Modifier
) {
  val wallet = valuation.wallet
  val codeLower = wallet.currency.code.lowercase()
  val cardContainer = if (isSelected) {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  } else {
    MaterialTheme.colorScheme.surface
  }
  val cardBorder = if (isSelected) {
    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
  }
  val summaryInteraction = remember { MutableInteractionSource() }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = PlutoShapes.large,
    color = cardContainer,
    border = cardBorder
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Primary clickable summary body (sibling to Edit/Delete actions — zero nested clickables)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .clickable(
            interactionSource = summaryInteraction,
            indication = ripple(),
            role = Role.Button,
            onClickLabel = "Open ${wallet.currency.code} wallet ledger",
            onClick = onCardClick
          )
          .padding(horizontal = PlutoSpacing.lg, vertical = PlutoSpacing.lg)
          .testTag("wallet_card_$codeLower")
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          CurrencyBadge(currency = wallet.currency)
          Text(
            text = wallet.currency.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val fontScale = LocalDensity.current.fontScale
          val stackMetrics = maxWidth < 320.dp || fontScale >= 1.3f

          val holdingBlock: @Composable (Modifier) -> Unit = { blockModifier ->
            Column(modifier = blockModifier) {
              Text(
                text = "Holding Balance",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = wallet.balance.format(),
                style = MaterialTheme.typography.titleLarge.merge(PlutoNumericStyle),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
              (valuation as? WalletValuation.Valued)?.let { valued ->
                pairedAmount(wallet.balance, valued.homeValue).secondary?.let { secondary ->
                  Text(
                    text = secondary,
                    style = MaterialTheme.typography.bodySmall.merge(PlutoNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
            }
          }

          val valuationBlock: @Composable (Modifier, Alignment.Horizontal) -> Unit = { blockModifier, align ->
            when (valuation) {
              is WalletValuation.Valued -> {
                Column(
                  modifier = blockModifier,
                  horizontalAlignment = align
                ) {
                  val valuationPair = dualAmount(valuation.destValue, valuation.homeValue)
                  DualCurrencyAmountView(
                    primaryAmount = valuationPair.primary,
                    secondaryAmount = valuationPair.secondary,
                    primaryStyle = MaterialTheme.typography.titleMedium,
                    secondaryStyle = MaterialTheme.typography.bodySmall,
                    secondaryColor = MaterialTheme.colorScheme.primary,
                    secondaryFontWeight = FontWeight.Medium,
                    horizontalAlignment = align
                  )
                  Text(
                    text = "${valuation.compositionPercentage.toPlainString()}% of portfolio",
                    style = MaterialTheme.typography.labelSmall.merge(PlutoNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
              }
              is WalletValuation.Unavailable -> {
                Text(
                  text = "Rate unavailable",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  fontWeight = FontWeight.Medium,
                  modifier = blockModifier
                )
              }
            }
          }

          if (stackMetrics) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              holdingBlock(Modifier.fillMaxWidth())
              valuationBlock(Modifier.fillMaxWidth(), Alignment.Start)
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Bottom
            ) {
              holdingBlock(Modifier.weight(1f))
              valuationBlock(Modifier.weight(1f), Alignment.End)
            }
          }
        }
      }

      HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
      )

      // Sibling action row outside clickable summary so TalkBack & touch targets stay discrete and 48dp+
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = PlutoSpacing.sm, vertical = 2.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
      ) {
        TextButton(
          onClick = onEditClick,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics {
              contentDescription = "Edit ${wallet.currency.code} balance"
            }
            .testTag("edit_wallet_$codeLower")
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Edit",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
          )
        }

        Spacer(modifier = Modifier.width(PlutoSpacing.xs))

        TextButton(
          onClick = onDeleteClick,
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics {
              contentDescription = "Delete ${wallet.currency.code} wallet"
            }
            .testTag("delete_wallet_$codeLower")
        ) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Delete",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.error
          )
        }
      }
    }
  }
}
