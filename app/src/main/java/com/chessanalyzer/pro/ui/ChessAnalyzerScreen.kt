package com.chessanalyzer.pro.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chessanalyzer.pro.R
import com.chessanalyzer.pro.chess.GameStatus
import com.chessanalyzer.pro.chess.MoveRecord
import com.chessanalyzer.pro.chess.PieceColor
import com.chessanalyzer.pro.engine.EngineScore
import com.chessanalyzer.pro.engine.EngineStatus
import com.chessanalyzer.pro.ui.components.ChessBoardView
import com.chessanalyzer.pro.ui.components.FenDialog
import com.chessanalyzer.pro.ui.components.PromotionDialog
import com.chessanalyzer.pro.ui.components.SettingsDialog
import com.chessanalyzer.pro.ui.components.VerticalEvalBar
import com.chessanalyzer.pro.ui.theme.AppColors
import com.chessanalyzer.pro.util.AppLanguage

@Composable
fun ChessAnalyzerScreen(
    state: ChessUiState,
    viewModel: ChessViewModel
) {
    val focusManager = LocalFocusManager.current
    val gameStatus = state.game.status

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Scrollable upper area keeps layout crisp even on shorter Android phones
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TopHeaderBar(
                language = state.language,
                onToggleLanguage = viewModel::toggleLanguage,
                onOpenFen = { viewModel.showFenDialog(true) },
                onOpenSettings = { viewModel.showSettings(true) }
            )

            SideAndTurnRow(
                playerColor = state.playerColor,
                sideToMove = state.game.currentPosition.sideToMove,
                gameStatus = gameStatus,
                onSelectColor = viewModel::selectPlayerColor
            )

            EngineEvaluationCard(state = state)

            // Board + Vertical Eval Bar
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerticalEvalBar(
                        score = state.analysis.score?.takeIf {
                            state.analysis.fen == state.game.currentPosition.toFen()
                        },
                        isFlipped = state.isFlipped,
                        modifier = Modifier.fillMaxHeight()
                    )

                    ChessBoardView(
                        position = state.game.currentPosition,
                        isFlipped = state.isFlipped,
                        selectedSquare = state.selectedSquare,
                        legalDestinations = state.legalDestinations,
                        lastMove = state.game.lastMove,
                        bestMoveArrow = state.bestMoveArrow,
                        showBestArrow = state.showBestArrow,
                        onSquareTap = viewModel::onSquareTap,
                        onDragMove = viewModel::onDragMove,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                    )
                }
            }

            ManualMoveEntryRow(
                value = state.moveInputText,
                feedback = state.moveFeedback,
                onValueChange = viewModel::onMoveInputChange,
                onSubmit = {
                    focusManager.clearFocus()
                    viewModel.submitManualMove()
                }
            )

            MoveHistoryStrip(
                moves = state.game.moves,
                currentPly = state.game.currentPly,
                onJumpToPly = viewModel::jumpToPly
            )
        }

        // Fixed bottom action bar with the 4 core actions always within thumb reach
        BottomActionBar(
            canUndo = state.game.canUndo,
            isAnalyzing = state.isAnalysisActive && !gameStatus.isGameOver,
            onUndo = viewModel::undo,
            onReset = viewModel::reset,
            onFlip = viewModel::flipBoard,
            onToggleAnalyze = viewModel::toggleAnalyze
        )
    }

    // Dialogs
    state.pendingPromotion?.let { pending ->
        PromotionDialog(
            color = pending.color,
            onSelect = viewModel::onPromotionSelected,
            onDismiss = viewModel::dismissPromotion
        )
    }

    if (state.showFenDialog) {
        FenDialog(
            currentFen = state.game.currentPosition.toFen(),
            onLoadFen = viewModel::loadFen,
            onDismiss = { viewModel.showFenDialog(false) }
        )
    }

    if (state.showSettingsDialog) {
        SettingsDialog(
            language = state.language,
            targetDepth = state.targetDepth,
            infiniteAnalysis = state.infiniteAnalysis,
            threads = state.threads,
            showBestArrow = state.showBestArrow,
            autoAnalyze = state.autoAnalyze,
            onLanguageChange = viewModel::setLanguage,
            onDepthChange = viewModel::setTargetDepth,
            onInfiniteChange = viewModel::setInfiniteAnalysis,
            onThreadsChange = viewModel::setThreads,
            onShowArrowChange = viewModel::setShowBestArrow,
            onAutoAnalyzeChange = viewModel::setAutoAnalyze,
            onDismiss = { viewModel.showSettings(false) }
        )
    }
}

@Composable
private fun TopHeaderBar(
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onOpenFen: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AppColors.AccentEmerald.copy(alpha = 0.16f))
                        .border(1.dp, AppColors.AccentEmerald.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.offline_badge),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.AccentEmerald,
                        letterSpacing = 0.5.sp
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_subtitle),
                fontSize = 11.sp,
                color = AppColors.TextSecondary,
                maxLines = 1
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Instant EN / العربية switcher pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.SurfaceElevated)
                    .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp))
                    .clickable(onClick = onToggleLanguage)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.ENGLISH) "عربي" else "EN",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppColors.AccentCyan
                )
            }

            IconButton(
                onClick = onOpenFen,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = stringResource(R.string.paste_fen),
                    tint = AppColors.TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = AppColors.TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun SideAndTurnRow(
    playerColor: PieceColor,
    sideToMove: PieceColor,
    gameStatus: GameStatus,
    onSelectColor: (PieceColor) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Side selector pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.Surface)
                .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SideToggleButton(
                label = stringResource(R.string.white),
                swatchColor = Color(0xFFF1F5F9),
                selected = playerColor == PieceColor.WHITE,
                onClick = { onSelectColor(PieceColor.WHITE) }
            )
            SideToggleButton(
                label = stringResource(R.string.black),
                swatchColor = Color(0xFF1F2937),
                selected = playerColor == PieceColor.BLACK,
                onClick = { onSelectColor(PieceColor.BLACK) }
            )
        }

        // Turn / Game status badge
        val (statusText, badgeColor) = when (gameStatus) {
            GameStatus.CHECKMATE_WHITE_WINS -> stringResource(R.string.status_checkmate_white) to AppColors.AccentEmerald
            GameStatus.CHECKMATE_BLACK_WINS -> stringResource(R.string.status_checkmate_black) to AppColors.AccentDanger
            GameStatus.STALEMATE -> stringResource(R.string.status_stalemate) to AppColors.AccentAmber
            GameStatus.DRAW_FIFTY_MOVE -> stringResource(R.string.status_draw_fifty) to AppColors.AccentAmber
            GameStatus.DRAW_INSUFFICIENT_MATERIAL -> stringResource(R.string.status_draw_insufficient) to AppColors.AccentAmber
            GameStatus.DRAW_THREEFOLD_REPETITION -> stringResource(R.string.status_draw_repetition) to AppColors.AccentAmber
            GameStatus.CHECK -> {
                val side = stringResource(if (sideToMove == PieceColor.WHITE) R.string.white_to_move else R.string.black_to_move)
                "$side · ${stringResource(R.string.status_check)}" to AppColors.AccentDanger
            }
            GameStatus.ONGOING -> {
                val side = stringResource(if (sideToMove == PieceColor.WHITE) R.string.white_to_move else R.string.black_to_move)
                val turnHint = stringResource(if (sideToMove == playerColor) R.string.your_turn else R.string.opponent_turn)
                "$side · $turnHint" to (if (sideToMove == playerColor) AppColors.AccentCyan else AppColors.TextSecondary)
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(AppColors.Surface)
                .border(
                    1.dp,
                    if (gameStatus == GameStatus.CHECK || gameStatus.isGameOver) badgeColor.copy(alpha = 0.6f) else AppColors.Border,
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = statusText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (gameStatus == GameStatus.ONGOING) AppColors.TextPrimary else badgeColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SideToggleButton(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) AppColors.AccentCyan.copy(alpha = 0.22f) else Color.Transparent,
        label = "sideBg"
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(1.dp, if (selected) AppColors.AccentCyan else AppColors.Border, CircleShape)
        )
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AppColors.AccentCyan else AppColors.TextSecondary
        )
    }
}

@Composable
private fun EngineEvaluationCard(state: ChessUiState) {
    val isCurrentAnalysis = state.analysis.fen == state.game.currentPosition.toFen()
    val score = if (isCurrentAnalysis) state.analysis.score else null
    val depth = if (isCurrentAnalysis) state.analysis.depth else 0
    val selDepth = if (isCurrentAnalysis) state.analysis.selectiveDepth else 0
    val bestSan = if (isCurrentAnalysis) state.analysis.bestMoveSan else null
    val pvSan = if (isCurrentAnalysis) state.analysis.pvSan else emptyList()

    val evalText = score?.formatWhitePerspective() ?: "—"
    val evalColor = when (score) {
        is EngineScore.Mate -> if (score.whiteMoves > 0) Color(0xFFF8FAFC) else Color(0xFFF87171)
        is EngineScore.Centipawns -> when {
            score.whiteCp >= 50 -> Color(0xFFF8FAFC)
            score.whiteCp <= -50 -> Color(0xFFFB7185)
            else -> AppColors.AccentCyan
        }
        null -> AppColors.TextMuted
    }

    val advantageText = when (score) {
        is EngineScore.Mate -> {
            if (score.whiteMoves > 0) stringResource(R.string.mate_in_white, score.whiteMoves)
            else stringResource(R.string.mate_in_black, -score.whiteMoves)
        }
        is EngineScore.Centipawns -> when {
            score.whiteCp >= 35 -> stringResource(R.string.white_advantage)
            score.whiteCp <= -35 -> stringResource(R.string.black_advantage)
            else -> stringResource(R.string.equal_position)
        }
        null -> when (val st = state.engineStatus) {
            EngineStatus.Starting -> stringResource(R.string.engine_starting)
            EngineStatus.Analyzing -> stringResource(R.string.engine_analyzing)
            EngineStatus.Unavailable -> stringResource(R.string.engine_unavailable)
            is EngineStatus.Error -> stringResource(R.string.engine_error, st.detail)
            EngineStatus.Ready -> stringResource(R.string.engine_ready)
            EngineStatus.Idle -> stringResource(R.string.engine_idle)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Numeric evaluation pill (always LTR so +1.25 / -M3 never mirrors in Arabic)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.SurfaceElevated)
                                .border(1.dp, evalColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = evalText,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = evalColor
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = advantageText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (state.engineStatus is EngineStatus.Error || state.engineStatus is EngineStatus.Unavailable) {
                                AppColors.AccentDanger
                            } else {
                                AppColors.TextPrimary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (state.engineStatus == EngineStatus.Analyzing || state.engineStatus == EngineStatus.Starting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.6.dp,
                                    color = AppColors.AccentCyan
                                )
                            }
                            Text(
                                text = if (selDepth > depth && depth > 0) {
                                    stringResource(R.string.depth_sel_label, depth, selDepth)
                                } else {
                                    stringResource(R.string.depth_label, depth)
                                },
                                fontSize = 11.sp,
                                color = AppColors.TextSecondary
                            )
                            Text(
                                text = "·",
                                fontSize = 11.sp,
                                color = AppColors.TextMuted
                            )
                            Text(
                                text = state.analysis.engineName,
                                fontSize = 10.5.sp,
                                color = AppColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Best move callout pill
                if (bestSan != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AppColors.AccentCyan.copy(alpha = 0.14f))
                            .border(1.dp, AppColors.AccentCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AppColors.AccentCyan,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.best_move_label),
                            fontSize = 10.5.sp,
                            color = AppColors.TextSecondary
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = bestSan,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = AppColors.AccentCyan
                            )
                        }
                    }
                }
            }

            // Principal Variation (top line)
            if (pvSan.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.top_line_label) + ":",
                        fontSize = 11.sp,
                        color = AppColors.TextMuted
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = pvSan.joinToString(" "),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = AppColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualMoveEntryRow(
    value: String,
    feedback: MoveFeedback?,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.move_input_hint),
                            fontSize = 12.sp,
                            color = AppColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    isError = feedback is MoveFeedback.Error,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = AppColors.Surface,
                        unfocusedContainerColor = AppColors.Surface,
                        focusedBorderColor = AppColors.AccentCyan,
                        unfocusedBorderColor = AppColors.Border,
                        errorBorderColor = AppColors.AccentDanger,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary,
                        cursorColor = AppColors.AccentCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                )
            }

            Button(
                onClick = onSubmit,
                enabled = value.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.SurfaceElevated,
                    contentColor = AppColors.AccentCyan,
                    disabledContainerColor = AppColors.Surface,
                    disabledContentColor = AppColors.TextMuted
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (value.isNotBlank()) AppColors.AccentCyan.copy(alpha = 0.6f) else AppColors.Border
                ),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.height(50.dp)
            ) {
                Text(
                    text = stringResource(R.string.move_submit),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        when (feedback) {
            is MoveFeedback.Error -> Text(
                text = stringResource(R.string.move_invalid, feedback.badMove),
                fontSize = 11.5.sp,
                color = AppColors.AccentDanger,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            is MoveFeedback.Success -> Text(
                text = stringResource(R.string.move_applied, feedback.label),
                fontSize = 11.5.sp,
                color = AppColors.AccentEmerald,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            is MoveFeedback.SuccessBatch -> Text(
                text = stringResource(R.string.moves_applied_count, feedback.count),
                fontSize = 11.5.sp,
                color = AppColors.AccentEmerald,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            null -> {}
        }
    }
}

@Composable
private fun MoveHistoryStrip(
    moves: List<MoveRecord>,
    currentPly: Int,
    onJumpToPly: (Int) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(currentPly, moves.size) {
        if (moves.isNotEmpty() && currentPly > 0) {
            listState.animateScrollToItem((currentPly - 1).coerceIn(0, moves.lastIndex))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.Surface,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Border)
    ) {
        if (moves.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.no_moves_yet),
                    fontSize = 11.5.sp,
                    color = AppColors.TextMuted
                )
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(moves) { index, record ->
                        val ply = index + 1
                        val isActive = ply == currentPly
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (record.movedBy == PieceColor.WHITE) {
                                Text(
                                    text = "${record.fullMoveNumber}.",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = AppColors.TextMuted,
                                    modifier = Modifier.padding(start = 3.dp)
                                )
                            } else if (index == 0) {
                                Text(
                                    text = "${record.fullMoveNumber}...",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = AppColors.TextMuted
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (isActive) AppColors.AccentCyan.copy(alpha = 0.22f) else Color.Transparent
                                    )
                                    .border(
                                        width = if (isActive) 1.dp else 0.dp,
                                        color = if (isActive) AppColors.AccentCyan else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onJumpToPly(ply) }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = record.san,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isActive) AppColors.AccentCyan else AppColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomActionBar(
    canUndo: Boolean,
    isAnalyzing: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onFlip: () -> Unit,
    onToggleAnalyze: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, RoundedCornerShape(14.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ActionButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            label = stringResource(R.string.action_undo),
            enabled = canUndo,
            onClick = onUndo,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            icon = Icons.Rounded.RestartAlt,
            label = stringResource(R.string.action_reset),
            enabled = true,
            onClick = onReset,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            icon = Icons.Rounded.SwapVert,
            label = stringResource(R.string.action_flip),
            enabled = true,
            onClick = onFlip,
            modifier = Modifier.weight(1f)
        )
        ActionButton(
            icon = if (isAnalyzing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
            label = stringResource(if (isAnalyzing) R.string.action_stop else R.string.action_analyze),
            enabled = true,
            highlight = true,
            highlightColor = if (isAnalyzing) AppColors.AccentDanger else AppColors.AccentCyan,
            onClick = onToggleAnalyze,
            modifier = Modifier.weight(1.15f)
        )
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    highlight: Boolean = false,
    highlightColor: Color = AppColors.AccentCyan,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        highlight -> highlightColor.copy(alpha = 0.18f)
        else -> AppColors.SurfaceElevated
    }
    val contentColor = when {
        !enabled -> AppColors.TextMuted.copy(alpha = 0.55f)
        highlight -> highlightColor
        else -> AppColors.TextPrimary
    }
    val borderColor = when {
        highlight -> highlightColor.copy(alpha = 0.65f)
        else -> AppColors.Border.copy(alpha = if (enabled) 0.9f else 0.4f)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
