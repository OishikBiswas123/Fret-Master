package com.fretmaster.ui.fretboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fretmaster.FretMasterApp
import com.fretmaster.components.FretMark
import com.fretmaster.components.FretMarkKind
import com.fretmaster.components.FretboardCanvas
import com.fretmaster.components.SegmentedTabs
import com.fretmaster.components.StudioChip
import com.fretmaster.components.StudioHeroPanel
import com.fretmaster.components.StudioIconButton
import com.fretmaster.components.StudioPanel
import com.fretmaster.components.StudioPillButton
import com.fretmaster.components.StudioScreen
import com.fretmaster.music.EAR_CHORD_QUALITIES
import com.fretmaster.music.EAR_INTERVALS
import com.fretmaster.music.NOTE_NAMES
import com.fretmaster.music.STANDARD_GUITAR
import com.fretmaster.music.midiAtPosition
import com.fretmaster.ui.theme.NeonCoral
import com.fretmaster.ui.theme.NeonMint
import com.fretmaster.ui.theme.NeonViolet
import com.fretmaster.ui.theme.RaisedSurface
import com.fretmaster.ui.theme.TextDimGray
import com.fretmaster.ui.theme.TextGray
import com.fretmaster.ui.theme.TextWhite

@Composable
fun EarTrainingScreen(
    onBack: () -> Unit,
    viewModel: EarTrainingViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val app = LocalContext.current.applicationContext as FretMasterApp
    val settings by app.settingsStore.settings.collectAsState()
    val answered = state.phase == EarPhase.ANSWERED

    val marks = remember(state.mode, state.phase, state.question.targetPitch, state.tapped) {
        if (state.phase == EarPhase.ASK || state.mode != EarMode.NOTE) {
            emptyList()
        } else {
            val target = state.question.targetPitch.mod(12)
            val map = LinkedHashMap<Pair<Int, Int>, FretMark>()
            for (string in 0 until STANDARD_GUITAR.stringCount) {
                for (fret in 0..12) {
                    val midi = midiAtPosition(STANDARD_GUITAR, string, fret)
                    if (midi.mod(12) != target) continue
                    map[string to fret] = FretMark(
                        string = string,
                        fret = fret,
                        label = NOTE_NAMES[target],
                        kind = FretMarkKind.CORRECT,
                    )
                }
            }
            state.tapped.forEach { tap ->
                val midi = midiAtPosition(STANDARD_GUITAR, tap.string, tap.fret)
                if (midi.mod(12) != target) {
                    map[tap.string to tap.fret] = FretMark(
                        string = tap.string,
                        fret = tap.fret,
                        label = NOTE_NAMES[midi.mod(12)],
                        kind = FretMarkKind.WRONG,
                    )
                }
            }
            map.values.toList()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) viewModel.stopPlayback()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopPlayback()
        }
    }

    StudioScreen(
        title = "Ear Training",
        subtitle = "Notes · intervals · chord quality",
        accent = NeonViolet,
        onBack = onBack,
        actions = {
            if (state.isPlaying) {
                StudioIconButton(
                    icon = Icons.Default.Stop,
                    contentDescription = "Stop playback",
                    accent = NeonViolet,
                    onClick = viewModel::stopPlayback,
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StudioHeroPanel(
                title = if (state.phase == EarPhase.FINISHED) {
                    "Round complete"
                } else {
                    state.mode.title
                },
                subtitle = if (state.phase == EarPhase.FINISHED) {
                    "${state.correctCount} of ${EarTrainingViewModel.ROUND_SIZE} correct"
                } else {
                    "Question ${state.questionNumber} of ${EarTrainingViewModel.ROUND_SIZE} · score ${state.correctCount} · streak ${state.streak}"
                },
                icon = Icons.Default.Hearing,
                accent = NeonViolet,
            )

            SegmentedTabs(
                items = EarMode.entries.map { it.title },
                selectedIndex = EarMode.entries.indexOf(state.mode),
                accent = NeonViolet,
                onSelect = { viewModel.setMode(EarMode.entries[it]) },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(EarTrainingViewModel.ROUND_SIZE) { index ->
                    val filled = if (state.phase == EarPhase.FINISHED) true else index < state.questionNumber
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (filled) NeonViolet else RaisedSurface),
                    )
                }
            }

            if (state.phase == EarPhase.FINISHED) {
                ResultsPanel(
                    score = state.correctCount,
                    bestStreak = state.bestStreak,
                    onRestart = viewModel::restart,
                )
            } else {
                when (state.mode) {
                    EarMode.NOTE -> NotePromptPanel(
                        targetName = state.targetNoteName,
                        isPlaying = state.isPlaying,
                        answered = answered,
                        onReplay = viewModel::replay,
                    )
                    EarMode.INTERVAL -> ChoicePromptPanel(
                        title = "Which interval do you hear?",
                        hint = "The two notes play one after the other.",
                        choices = EAR_INTERVALS.map { it.label },
                        columns = 5,
                        answer = state.question.interval?.label,
                        chosen = state.chosen,
                        answered = answered,
                        isPlaying = state.isPlaying,
                        onReplay = viewModel::replay,
                        onSelect = viewModel::submitChoice,
                    )
                    EarMode.CHORD -> ChoicePromptPanel(
                        title = "Which chord quality do you hear?",
                        hint = "Listen to the colour, not just the root.",
                        choices = EAR_CHORD_QUALITIES.map { it.label },
                        columns = 2,
                        answer = state.question.chord?.label,
                        chosen = state.chosen,
                        answered = answered,
                        isPlaying = state.isPlaying,
                        onReplay = viewModel::replay,
                        onSelect = viewModel::submitChoice,
                    )
                }

                if (answered) {
                    FeedbackPanel(
                        state = state,
                        onNext = viewModel::nextQuestion,
                    )
                }

                if (state.mode == EarMode.NOTE) {
                    StudioPanel(accent = NeonMint) {
                        Text(
                            text = "NECK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = NeonMint,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (answered) {
                                "Green dots show every place that note lives."
                            } else {
                                "Tap any string and fret that plays the note."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
                        )
                        Spacer(Modifier.height(10.dp))
                        FretboardCanvas(
                            marks = marks,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            leftHanded = settings.leftHanded,
                            accent = NeonMint,
                            onFretTap = viewModel::submitNoteTap,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotePromptPanel(
    targetName: String,
    isPlaying: Boolean,
    answered: Boolean,
    onReplay: () -> Unit,
) {
    StudioPanel(accent = NeonViolet) {
        Text(
            text = "FIND THIS NOTE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = NeonViolet,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = targetName,
            style = MaterialTheme.typography.displayLarge.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (answered) {
                "Answer revealed on the neck below."
            } else {
                "Hear it once, then find it anywhere on the neck."
            },
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
        )
        Spacer(Modifier.height(10.dp))
        StudioPillButton(
            text = if (isPlaying) "Playing…" else "Hear the note",
            onClick = onReplay,
            accent = NeonViolet,
            icon = Icons.AutoMirrored.Filled.VolumeUp,
        )
    }
}

@Composable
private fun ChoicePromptPanel(
    title: String,
    hint: String,
    choices: List<String>,
    columns: Int,
    answer: String?,
    chosen: String?,
    answered: Boolean,
    isPlaying: Boolean,
    onReplay: () -> Unit,
    onSelect: (String) -> Unit,
) {
    StudioPanel(accent = NeonViolet) {
        Text(
            text = "LISTEN",
            style = MaterialTheme.typography.labelSmall.copy(
                color = NeonViolet,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall.copy(color = TextGray),
        )
        Spacer(Modifier.height(10.dp))
        StudioPillButton(
            text = if (isPlaying) "Playing…" else "Hear again",
            onClick = onReplay,
            accent = NeonViolet,
            icon = Icons.Default.PlayArrow,
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { label ->
                        val isAnswer = answered && label == answer
                        val isWrongChoice = answered && label == chosen && chosen != answer
                        StudioChip(
                            selected = isAnswer || isWrongChoice,
                            onClick = { if (!answered) onSelect(label) },
                            label = label,
                            accent = when {
                                isAnswer -> NeonMint
                                isWrongChoice -> NeonCoral
                                else -> NeonViolet
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackPanel(
    state: EarTrainingState,
    onNext: () -> Unit,
) {
    val correct = state.lastCorrect == true
    val accent = if (correct) NeonMint else NeonCoral
    val tappedName = state.tapped.lastOrNull()?.let { tap ->
        val midi = midiAtPosition(STANDARD_GUITAR, tap.string, tap.fret)
        NOTE_NAMES[midi.mod(12)]
    }
    val detail = when (state.mode) {
        EarMode.NOTE -> if (correct) {
            "You found ${state.targetNoteName}."
        } else {
            "You tapped ${tappedName ?: "a note"}. The target was ${state.targetNoteName}."
        }
        EarMode.INTERVAL -> {
            val interval = state.question.interval
            "It was ${interval?.label ?: state.question.answerLabel} — ${interval?.fullName ?: "that interval"}."
        }
        EarMode.CHORD -> "It was ${state.question.chord?.label ?: state.question.answerLabel}."
    }

    StudioPanel(accent = accent) {
        Text(
            text = if (correct) "CORRECT" else "NOT QUITE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = accent,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (correct) "Nice ear." else "Listen once more, then keep going.",
            style = MaterialTheme.typography.titleLarge.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
        )
        Spacer(Modifier.height(12.dp))
        StudioPillButton(
            text = if (state.questionNumber >= EarTrainingViewModel.ROUND_SIZE) {
                "See results"
            } else {
                "Next question"
            },
            onClick = onNext,
            accent = accent,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ResultsPanel(
    score: Int,
    bestStreak: Int,
    onRestart: () -> Unit,
) {
    val total = EarTrainingViewModel.ROUND_SIZE
    val message = when {
        score == total -> "Perfect round. Your ear is locked in."
        score >= 8 -> "Strong round. You are hearing the details."
        score >= 5 -> "Solid start. Repeat the round and watch the score climb."
        else -> "Every round trains the ear. Go again."
    }
    StudioPanel(accent = NeonViolet) {
        Text(
            text = "SCORE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = NeonViolet,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$score / $total",
            style = MaterialTheme.typography.displayLarge.copy(
                color = TextWhite,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextGray),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Best streak: $bestStreak",
            style = MaterialTheme.typography.bodySmall.copy(color = TextDimGray),
        )
        Spacer(Modifier.height(14.dp))
        StudioPillButton(
            text = "New round",
            onClick = onRestart,
            accent = NeonViolet,
            icon = Icons.Default.Refresh,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
