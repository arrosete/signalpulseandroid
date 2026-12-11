package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.kernel.AgentDiagnosticSnapshot
import com.example.data.kernel.BlackboardEntrySnapshot
import com.example.data.kernel.BoundaryFault
import com.example.data.kernel.KernelDiagnosticsSnapshot
import com.example.data.kernel.Option
import com.example.data.kernel.StateTransitionEntry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanNeon
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.PurpleAccent
import com.example.ui.theme.RoseCritical

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KernelInspectorSheet(
    diagnostics: KernelDiagnosticsSnapshot,
    onDismiss: () -> Unit,
    onTogglePause: () -> Unit,
    onStepOnce: () -> Unit,
    onResyncAll: () -> Unit,
    onClearTransitions: () -> Unit,
    onClearFaults: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Blackboard, 1 = Transitions, 2 = Faults
    var selectedDomainFilter by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkBackground,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("kernel_inspector_sheet")
        ) {
            // Top Title Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CyanNeon.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Memory,
                            contentDescription = "Dominatus Kernel",
                            tint = CyanNeon,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Copeland / Dominatus Kernel",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "LIVE HFSM STACKS & VERSIONED BLACKBOARD",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyanNeon,
                            letterSpacing = 0.8.sp
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("kernel_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Kernel Inspector",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Heartbeat & Deterministic Time Control Card
            KernelHeartbeatCard(
                diagnostics = diagnostics,
                onTogglePause = onTogglePause,
                onStepOnce = onStepOnce,
                onResyncAll = onResyncAll
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4-Agent HFSM Stack Matrix (2x2)
            AgentMatrixGrid(
                agents = diagnostics.agents,
                selectedDomain = selectedDomainFilter,
                onSelectDomain = { clickedDomain ->
                    selectedDomainFilter = if (selectedDomainFilter == clickedDomain) null else clickedDomain
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Segmented Tabs: Blackboard | Transitions | Faults
            val filteredBb = remember(diagnostics.blackboardEntries, selectedDomainFilter) {
                if (selectedDomainFilter == null) diagnostics.blackboardEntries
                else diagnostics.blackboardEntries.filter {
                    it.domain.equals(selectedDomainFilter, ignoreCase = true) || it.domain == "System"
                }
            }
            val filteredTransitions = remember(diagnostics.recentTransitions, selectedDomainFilter) {
                if (selectedDomainFilter == null) diagnostics.recentTransitions
                else diagnostics.recentTransitions.filter { entry ->
                    val domainAgent = diagnostics.agents.firstOrNull { it.domain == selectedDomainFilter }?.agentId
                    entry.agentId == domainAgent
                }
            }
            val filteredFaults = remember(diagnostics.recentFaults, selectedDomainFilter) {
                if (selectedDomainFilter == null) diagnostics.recentFaults
                else diagnostics.recentFaults.filter { it.domain.equals(selectedDomainFilter, ignoreCase = true) }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InspectorTabChip(
                    label = "Blackboard (${filteredBb.size})",
                    selected = selectedTab == 0,
                    accent = CyanNeon,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f).testTag("kernel_tab_blackboard")
                )
                InspectorTabChip(
                    label = "Transitions (${filteredTransitions.size})",
                    selected = selectedTab == 1,
                    accent = PurpleAccent,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f).testTag("kernel_tab_transitions")
                )
                InspectorTabChip(
                    label = "Faults (${filteredFaults.size})",
                    selected = selectedTab == 2,
                    accent = if (filteredFaults.isNotEmpty()) RoseCritical else EmeraldSignal,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f).testTag("kernel_tab_faults")
                )
            }

            if (selectedDomainFilter != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filtered to $selectedDomainFilter agent",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = CyanNeon
                    )
                    Text(
                        text = "Show All",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { selectedDomainFilter = null }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tab Content List
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (selectedTab) {
                    0 -> BlackboardEntryList(entries = filteredBb)
                    1 -> TransitionLogList(
                        transitions = filteredTransitions,
                        onClear = onClearTransitions
                    )
                    2 -> BoundaryFaultList(
                        faults = filteredFaults,
                        onClear = onClearFaults
                    )
                }
            }
        }
    }
}

@Composable
private fun KernelHeartbeatCard(
    diagnostics: KernelDiagnosticsSnapshot,
    onTogglePause: () -> Unit,
    onStepOnce: () -> Unit,
    onResyncAll: () -> Unit
) {
    val statusColor = if (diagnostics.isPaused) AmberWarning else EmeraldSignal
    val mins = diagnostics.uptimeSeconds / 60L
    val secs = diagnostics.uptimeSeconds % 60L
    val uptimeStr = String.format("%02d:%02d", mins, secs)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DarkSurface)
            .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (diagnostics.isPaused) "PAUSED" else "RUNNING (${diagnostics.tickIntervalMs}ms)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = statusColor
                )
            }

            Text(
                text = "TICK #${diagnostics.tickCount} • REV #${diagnostics.totalBlackboardRevisions} • UP $uptimeStr",
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onTogglePause,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("kernel_pause_button"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (diagnostics.isPaused) EmeraldSignal else AmberWarning
                )
            ) {
                Icon(
                    imageVector = if (diagnostics.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    contentDescription = if (diagnostics.isPaused) "Resume Kernel" else "Pause Kernel",
                    tint = Color(0xFF090D16),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (diagnostics.isPaused) "Resume" else "Pause",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF090D16)
                )
            }

            OutlinedButton(
                onClick = onStepOnce,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("kernel_step_button"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = "Step One Tick",
                    tint = CyanNeon,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Step +1",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CyanNeon
                )
            }

            OutlinedButton(
                onClick = onResyncAll,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("kernel_resync_button"),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Resync All Agents",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Resync",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun AgentMatrixGrid(
    agents: List<AgentDiagnosticSnapshot>,
    selectedDomain: String?,
    onSelectDomain: (String) -> Unit
) {
    val rows = agents.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowAgents ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowAgents.forEach { agent ->
                    val accent = domainAccent(agent.domain)
                    val isSelected = selectedDomain == agent.domain
                    val borderColor = if (isSelected) accent else DarkBorder

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) accent.copy(alpha = 0.12f) else DarkSurfaceElevated)
                            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectDomain(agent.domain) }
                            .padding(10.dp)
                            .testTag("kernel_agent_card_${agent.agentId}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = agent.agentId,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (agent.latestResultOk) EmeraldSignal else RoseCritical)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Live HFSM Stack Breadcrumbs
                        Text(
                            text = agent.stateStack.joinToString(" ▸ "),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = agent.lastStep,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${agent.totalTransitions}tx",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = accent.copy(alpha = 0.85f)
                            )
                        }

                        if (agent.winningUtilityScore > 0f && agent.winningUtilityRule is Option.Some) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "U=${String.format("%.2f", agent.winningUtilityScore)} ${agent.winningUtilityRule.value}",
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = AmberWarning,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowAgents.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun InspectorTabChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else DarkSurface)
            .border(1.dp, if (selected) accent else DarkBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BlackboardEntryList(entries: List<BlackboardEntrySnapshot>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(entries, key = { it.keyName }) { entry ->
            var expanded by remember(entry.keyName) { mutableStateOf(false) }
            val accent = domainAccent(entry.domain)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurface)
                    .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(11.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.keyName,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkSurfaceElevated)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "rev #${entry.revision}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = EmeraldSignal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = entry.valuePreview,
                    fontSize = 12.sp,
                    color = if (entry.isPresent) MaterialTheme.colorScheme.onSurface else AmberWarning,
                    maxLines = if (expanded) 5 else 2,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.padding(top = 6.dp)) {
                        Text(
                            text = "Type: ${entry.typeTag}  •  Writer: ${entry.writerAgent}  •  Updated: ${entry.updatedAtFormatted}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitionLogList(
    transitions: List<StateTransitionEntry>,
    onClear: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FixedRingBuffer (newest first)",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClear)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("kernel_clear_transitions_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = "Clear Transition Log",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Clear",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (transitions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DarkSurface)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No HFSM transitions recorded yet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(transitions, key = { it.id }) { item ->
                    val opColor = when (item.operation) {
                        "PUSH", "UTILITY_PUSH" -> PurpleAccent
                        "POP" -> EmeraldSignal
                        "GOTO", "UTILITY_GOTO" -> CyanNeon
                        else -> AmberWarning
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurface)
                            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(opColor.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = item.operation,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = opColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.agentId,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "T#${item.tick} • ${item.timestampFormatted}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${item.fromState}  →  ${item.toState}  (depth=${item.stackDepth})",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = CyanNeon
                        )

                        if (item.reason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.reason,
                                fontSize = 11.sp,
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
private fun BoundaryFaultList(
    faults: List<BoundaryFault>,
    onClear: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CopeResult.Err Hardware & OS Faults",
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (faults.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("kernel_clear_faults_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = "Clear Faults",
                        tint = RoseCritical,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear",
                        fontSize = 11.sp,
                        color = RoseCritical
                    )
                }
            }
        }

        if (faults.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmeraldSignal.copy(alpha = 0.08f))
                    .border(1.dp, EmeraldSignal.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "All Boundaries Nominal",
                    tint = EmeraldSignal,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "All Copeland Boundaries Nominal",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = EmeraldSignal
                )
                Text(
                    text = "No OS scan throttles, permission denials, or hardware faults recorded.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(faults, key = { it.id }) { fault ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoseCritical.copy(alpha = 0.08f))
                            .border(1.dp, RoseCritical.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(11.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Boundary Fault",
                                    tint = RoseCritical,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${fault.domain} • ${fault.code}",
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = RoseCritical
                                )
                            }
                            Text(
                                text = fault.timestampFormatted,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = fault.message,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

private fun domainAccent(domain: String): Color = when (domain) {
    "Wi-Fi" -> CyanNeon
    "Cellular" -> EmeraldSignal
    "GNSS" -> AmberWarning
    "Bluetooth" -> PurpleAccent
    else -> CyanNeon
}
