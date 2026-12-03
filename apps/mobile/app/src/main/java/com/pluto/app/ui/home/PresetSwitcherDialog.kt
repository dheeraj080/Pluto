package com.pluto.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pluto.app.domain.model.DashboardPreset
import com.pluto.app.ui.components.PlutoButton
import com.pluto.app.ui.components.PlutoButtonVariant
import com.pluto.app.ui.components.PlutoCard
import com.pluto.app.ui.theme.PlutoShapes
import com.pluto.app.ui.theme.PlutoSpacing

/**
 * Dialog allowing users to switch active dashboard layout preset between Monthly Budget,
 * Custom Horizon, and Daily Focus.
 */
@Composable
fun PresetSwitcherDialog(
  currentPreset: DashboardPreset,
  onDismiss: () -> Unit,
  onPresetSelected: (DashboardPreset) -> Unit
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = "Switch Layout Preset",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Choose how your Home dashboard prioritizes cash flow, cycle runway, and daily pacing.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PresetOptionRow(
          icon = Icons.Rounded.CalendarMonth,
          title = DashboardPreset.MONTHLY.displayName,
          subtitle = DashboardPreset.MONTHLY.subtitle,
          isSelected = currentPreset == DashboardPreset.MONTHLY,
          testTag = "switch_to_monthly",
          onClick = {
            onPresetSelected(DashboardPreset.MONTHLY)
            onDismiss()
          }
        )

        PresetOptionRow(
          icon = Icons.Rounded.DateRange,
          title = DashboardPreset.CUSTOM_HORIZON.displayName,
          subtitle = DashboardPreset.CUSTOM_HORIZON.subtitle,
          isSelected = currentPreset == DashboardPreset.CUSTOM_HORIZON,
          testTag = "switch_to_horizon",
          onClick = {
            onPresetSelected(DashboardPreset.CUSTOM_HORIZON)
            onDismiss()
          }
        )

        PresetOptionRow(
          icon = Icons.Rounded.Speed,
          title = DashboardPreset.DAILY_TRACKER.displayName,
          subtitle = DashboardPreset.DAILY_TRACKER.subtitle,
          isSelected = currentPreset == DashboardPreset.DAILY_TRACKER,
          testTag = "switch_to_daily",
          onClick = {
            onPresetSelected(DashboardPreset.DAILY_TRACKER)
            onDismiss()
          }
        )
      }
    },
    confirmButton = {
      PlutoButton(
        text = "Done",
        onClick = onDismiss,
        variant = PlutoButtonVariant.GHOST,
        testTag = "preset_dialog_close"
      )
    }
  )
}

@Composable
private fun PresetOptionRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  isSelected: Boolean,
  testTag: String,
  onClick: () -> Unit
) {
  PlutoCard(
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .semantics { selected = isSelected },
    onClick = onClick,
    shape = PlutoShapes.large,
    containerColor = if (isSelected) {
      MaterialTheme.colorScheme.surfaceVariant
    } else {
      MaterialTheme.colorScheme.surface
    },
    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    testTag = testTag
  ) {
    Row(
      modifier = Modifier.padding(PlutoSpacing.md),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Surface(
        shape = PlutoShapes.medium,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(38.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
          )
          if (isSelected) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
              shape = PlutoShapes.extraSmall,
              color = MaterialTheme.colorScheme.primary
            ) {
              Text(
                text = "ACTIVE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}
