package com.example.hazora.ui.modules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.hazora.viewmodel.HazoraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusterAndGateHub(
    viewModel: HazoraViewModel,
    initialVisitorMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember(initialVisitorMode) {
        mutableIntStateOf(if (initialVisitorMode) 1 else 0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = selectedSection == 0,
                onClick = { selectedSection = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = { Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("muster_segment_rollcall")
            ) {
                Text(stringResource(R.string.muster_tab_rollcall))
            }
            SegmentedButton(
                selected = selectedSection == 1,
                onClick = { selectedSection = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = { Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("muster_segment_visitors")
            ) {
                Text(stringResource(R.string.muster_tab_visitors))
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            if (selectedSection == 0) {
                MusterConsoleModule(viewModel = viewModel)
            } else {
                VisitorGateModule(viewModel = viewModel)
            }
        }
    }
}
