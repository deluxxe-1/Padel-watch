package com.padelwatch

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import com.padelwatch.theme.*
import kotlinx.coroutines.delay

// ===== Navigation State =====
enum class Screen {
    START, SETUP, MATCH, SUMMARY
}

@Composable
fun PadelApp() {
    var currentScreen by remember { mutableStateOf(Screen.START) }
    var matchState by remember { mutableStateOf(MatchState()) }
    var history by remember { mutableStateOf(listOf<MatchState>()) }

    // Team config
    var teamAName by remember { mutableStateOf("") }
    var teamBName by remember { mutableStateOf("") }
    var maxSets by remember { mutableIntStateOf(3) }
    var goldenPoint by remember { mutableStateOf(false) }

    when (currentScreen) {
        Screen.START -> StartScreen(
            onStart = { currentScreen = Screen.SETUP }
        )
        Screen.SETUP -> SetupScreen(
            teamAName = teamAName,
            teamBName = teamBName,
            maxSets = maxSets,
            goldenPoint = goldenPoint,
            onTeamANameChange = { teamAName = it },
            onTeamBNameChange = { teamBName = it },
            onMaxSetsChange = { maxSets = it },
            onGoldenPointChange = { goldenPoint = it },
            onPlay = {
                matchState = PadelScoreEngine.startMatch(teamAName, teamBName, maxSets, goldenPoint)
                history = listOf(matchState)
                currentScreen = Screen.MATCH
            }
        )
        Screen.MATCH -> MatchScreen(
            state = matchState,
            onScorePoint = { team ->
                history = history + matchState
                matchState = PadelScoreEngine.scorePoint(matchState, team)
                if (matchState.isFinished) {
                    matchState = matchState.copy(endTimeMs = System.currentTimeMillis())
                    currentScreen = Screen.SUMMARY
                }
            },
            onUndo = {
                if (history.size > 1) {
                    matchState = history.last()
                    history = history.dropLast(1)
                }
            },
            onEndMatch = {
                matchState = matchState.copy(
                    isFinished = true,
                    endTimeMs = System.currentTimeMillis()
                )
                currentScreen = Screen.SUMMARY
            }
        )
        Screen.SUMMARY -> SummaryScreen(
            state = matchState,
            onNewMatch = {
                matchState = MatchState()
                history = emptyList()
                teamAName = ""
                teamBName = ""
                currentScreen = Screen.START
            }
        )
    }
}

// ===== START SCREEN =====
@Composable
fun StartScreen(onStart: () -> Unit) {
    // Pulse animation for the logo
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        // Ambient background glow
        Box(
            modifier = Modifier
                .size(150.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(PadelGreen.copy(alpha = 0.15f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "🎾",
                fontSize = 38.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.scale(scale)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "PADEL",
                style = MaterialTheme.typography.titleLarge,
                color = PadelGreen,
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "WATCH",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                letterSpacing = 5.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            FilledTonalButton(
                onClick = onStart,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PadelGreen,
                    contentColor = DarkBackground
                ),
                modifier = Modifier
                    .height(36.dp)
                    .fillMaxWidth(0.9f)
            ) {
                Text(
                    text = "EMPEZAR",
                    style = MaterialTheme.typography.labelLarge,
                    color = DarkBackground
                )
            }
        }
    }
}

// ===== SETUP SCREEN =====
@Composable
fun SetupScreen(
    teamAName: String,
    teamBName: String,
    maxSets: Int,
    goldenPoint: Boolean,
    onTeamANameChange: (String) -> Unit,
    onTeamBNameChange: (String) -> Unit,
    onMaxSetsChange: (Int) -> Unit,
    onGoldenPointChange: (Boolean) -> Unit,
    onPlay: () -> Unit
) {
    val listState = rememberScalingLazyListState()

    ScalingLazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp)
    ) {
        item {
            Text(
                text = "CONFIGURACIÓN",
                style = MaterialTheme.typography.labelMedium,
                color = PadelGold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // Team A configuration
        item {
            Button(
                onClick = { /* Could launch text input intent here */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurfaceVariant,
                    contentColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(TeamAGradient))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(teamAName.ifBlank { "Equipo 1" }, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Team B configuration
        item {
            Button(
                onClick = { /* Could launch text input intent here */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurfaceVariant,
                    contentColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(TeamBGradient))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(teamBName.ifBlank { "Equipo 2" }, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Sets selector (Stepper style design)
        item {
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(DarkSurfaceVariant).padding(6.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("SETS A JUGAR", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onMaxSetsChange(3) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (maxSets == 3) PadelGreen else DarkSurface,
                                contentColor = if (maxSets == 3) DarkBackground else TextPrimary
                            ),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Text("3", style = MaterialTheme.typography.titleLarge)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = { onMaxSetsChange(5) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (maxSets == 5) PadelGreen else DarkSurface,
                                contentColor = if (maxSets == 5) DarkBackground else TextPrimary
                            ),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Text("5", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }

        // Golden point toggle
        item {
            Button(
                onClick = { onGoldenPointChange(!goldenPoint) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (goldenPoint) PadelGold else DarkSurfaceVariant,
                    contentColor = if (goldenPoint) DarkBackground else TextPrimary
                ),
                modifier = Modifier.fillMaxWidth().height(38.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Text("⚡", fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Punto de Oro", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Play button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PadelGreen,
                    contentColor = DarkBackground
                ),
                modifier = Modifier.fillMaxWidth(0.9f).height(36.dp)
            ) {
                Text(
                    text = "A JUGAR",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

// ===== MATCH SCREEN =====
@Composable
fun MatchScreen(
    state: MatchState,
    onScorePoint: (Int) -> Unit,
    onUndo: () -> Unit,
    onEndMatch: () -> Unit
) {
    var showConfirmEnd by remember { mutableStateOf(false) }
    var timerText by remember { mutableStateOf("00:00") }
    var lastEventText by remember { mutableStateOf("") }
    var showEvent by remember { mutableStateOf(false) }

    // Timer update
    LaunchedEffect(state.startTimeMs) {
        while (true) {
            timerText = PadelScoreEngine.formatDuration(state.startTimeMs, 0)
            delay(1000)
        }
    }

    // Show event notification
    LaunchedEffect(state.lastEvent) {
        if (state.lastEvent.isNotEmpty()) {
            lastEventText = state.lastEvent
            showEvent = true
            delay(1500)
            showEvent = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        // Redesigned UI
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Timer at the top edge
            Text(
                text = timerText,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(2.dp))

            // Main scoreboard (Massive)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Team A
                TeamScoreSide(
                    teamName = state.teamAName,
                    points = PadelScoreEngine.getPointDisplayA(state),
                    games = state.gamesA,
                    color = PadelGreen,
                    isServing = state.servingTeam == 1,
                    onClick = { onScorePoint(1) },
                    modifier = Modifier.weight(1f)
                )

                // Divider
                Box(modifier = Modifier.width(1.dp).height(32.dp).background(TextMuted.copy(alpha = 0.3f)))

                // Team B
                TeamScoreSide(
                    teamName = state.teamBName,
                    points = PadelScoreEngine.getPointDisplayB(state),
                    games = state.gamesB,
                    color = PadelPurple,
                    isServing = state.servingTeam == 2,
                    onClick = { onScorePoint(2) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sets display (Capsules)
            if (!state.isFinished || state.completedSets.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.completedSets.forEachIndexed { idx, (ga, gb) ->
                        SetScoreBox(ga, gb, isCurrent = false)
                        if (idx < state.completedSets.size - 1) {
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                    }
                    if (!state.isFinished) {
                        if (state.completedSets.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        SetScoreBox(state.gamesA, state.gamesB, isCurrent = true)
                    }
                }
            } else {
                // Placeholder if completely empty and finished (rare)
                Spacer(modifier = Modifier.height(16.dp))
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Serving indicator & status, Action buttons at the bottom curvature
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                SmallActionButton(text = "↩", onClick = onUndo, color = TextSecondary)
                
                val statusText = when {
                    state.isTiebreak -> "🔥 TIEBREAK"
                    state.isDeuce -> "DEUCE"
                    state.advantageTeam == 1 -> "AD ${state.teamAName}"
                    state.advantageTeam == 2 -> "AD ${state.teamBName}"
                    else -> "Saca: ${if (state.servingTeam == 1) "Eq 1" else "Eq 2"}"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    color = when {
                        state.isTiebreak -> PadelRed
                        state.isDeuce || state.advantageTeam != 0 -> PadelGold
                        else -> TextMuted
                    }
                )

                SmallActionButton(text = "■", onClick = { showConfirmEnd = true }, color = PadelRed)
            }
        }

        // Event notification overlay
        AnimatedVisibility(
            visible = showEvent,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(DarkBackground.copy(alpha = 0.95f))
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = lastEventText,
                    style = MaterialTheme.typography.titleMedium,
                    color = PadelGold,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Confirm end dialog
        if (showConfirmEnd) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DarkBackground.copy(alpha = 0.9f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showConfirmEnd = false },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "¿Finalizar\npartido?",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(
                            onClick = {
                                showConfirmEnd = false
                                onEndMatch()
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = DarkSurfaceVariant),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Text("Sí", color = PadelRed)
                        }
                        FilledTonalButton(
                            onClick = { showConfirmEnd = false },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = PadelGreen),
                            modifier = Modifier.size(50.dp)
                        ) {
                            Text("No", color = DarkBackground)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SetScoreBox(gamesA: Int, gamesB: Int, isCurrent: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCurrent) DarkSurfaceVariant else DarkSurface)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Text(
            text = gamesA.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isCurrent) PadelGreen else PadelGreen.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
        Text(
            text = "-",
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 1.dp)
        )
        Text(
            text = gamesB.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = if (isCurrent) PadelPurple else PadelPurple.copy(alpha = 0.5f),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun TeamScoreSide(
    teamName: String,
    points: String,
    games: Int,
    color: Color,
    isServing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Pulse animation for the serving glow
    val infiniteTransition = rememberInfiniteTransition(label = "serve_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .let { m ->
                if (isServing) {
                    m.background(
                        Brush.radialGradient(
                            colors = listOf(color.copy(alpha = glowAlpha), Color.Transparent)
                        )
                    )
                } else m
            }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = teamName.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = color.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            // Massive points
            Text(
                text = points,
                style = MaterialTheme.typography.displayLarge,
                color = color,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SmallActionButton(text: String, onClick: () -> Unit, color: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(DarkSurfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = color
        )
    }
}

// ===== SUMMARY SCREEN =====
@Composable
fun SummaryScreen(state: MatchState, onNewMatch: () -> Unit) {
    val listState = rememberScalingLazyListState()

    val winnerName = when (state.winner) {
        1 -> state.teamAName
        2 -> state.teamBName
        else -> "—"
    }

    // Trophy animation
    val infiniteTransition = rememberInfiniteTransition(label = "trophy_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophy_scale"
    )

    ScalingLazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(DarkBackground),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp)
    ) {
        item {
            Text(
                text = "🏆",
                fontSize = 36.sp,
                modifier = Modifier.scale(scale).padding(bottom = 4.dp)
            )
        }
        item {
            Text(
                text = "¡VICTORIA!",
                style = MaterialTheme.typography.titleLarge,
                color = PadelGold,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
        }

        // Winner Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(PadelGold.copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = winnerName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = PadelGold,
                    textAlign = TextAlign.Center
                )
            }
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }

        // Start stats
        item {
            StatCard(label = "SETS", value = "${state.setsWonA} - ${state.setsWonB}")
        }
        item {
            StatCard(label = "PUNTOS", value = "${state.totalPointsWonA} - ${state.totalPointsWonB}")
        }
        item {
            StatCard(label = "SETS JUG.", value = "${state.completedSets.size}")
        }
        item {
            val durMs = state.endTimeMs - state.startTimeMs
            StatCard(label = "TIEMPO", value = PadelScoreEngine.formatDuration(0, durMs))
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }

        item {
            FilledTonalButton(
                onClick = onNewMatch,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PadelGreen,
                    contentColor = DarkBackground
                ),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Text(
                    text = "NUEVO PARTIDO",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun StatCard(label: String, value: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurfaceVariant)
            .padding(vertical = 6.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}
