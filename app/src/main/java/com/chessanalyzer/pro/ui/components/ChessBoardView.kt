package com.chessanalyzer.pro.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.chessanalyzer.pro.chess.ChessMove
import com.chessanalyzer.pro.chess.ChessPosition
import com.chessanalyzer.pro.chess.Piece
import com.chessanalyzer.pro.chess.Square
import com.chessanalyzer.pro.ui.theme.AppColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ChessBoardView(
    position: ChessPosition,
    isFlipped: Boolean,
    selectedSquare: Square?,
    legalDestinations: Set<Square>,
    lastMove: ChessMove?,
    bestMoveArrow: Pair<Square, Square>?,
    showBestArrow: Boolean,
    onSquareTap: (Square) -> Unit,
    onDragMove: (from: Square, to: Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentPos by rememberUpdatedState(position)
    val currentFlipped by rememberUpdatedState(isFlipped)
    val currentOnTap by rememberUpdatedState(onSquareTap)
    val currentOnDragMove by rememberUpdatedState(onDragMove)

    var draggingFrom by remember { mutableStateOf<Square?>(null) }
    var draggingPiece by remember { mutableStateOf<Piece?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val checkedKingSquare = remember(position) {
        if (position.isInCheck(position.sideToMove)) position.findKing(position.sideToMove) else null
    }

    // Always force LTR on the chessboard so files a-h and coordinates render correctly in Arabic mode.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .aspectRatio(1f)
                .shadow(10.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, AppColors.Border, RoundedCornerShape(10.dp))
        ) {
            val boardSizePx = with(LocalDensity.current) { maxWidth.toPx() }
            val squareSizePx = boardSizePx / 8f
            val squareSizeDp = maxWidth / 8f

            fun offsetToSquare(offset: Offset): Square? {
                val col = (offset.x / squareSizePx).toInt()
                val row = (offset.y / squareSizePx).toInt()
                if (col !in 0..7 || row !in 0..7) return null
                val file = if (currentFlipped) 7 - col else col
                val rank = if (currentFlipped) row else 7 - row
                return Square.of(file, rank)
            }

            fun squareCenter(square: Square): Offset {
                val col = if (isFlipped) 7 - square.file else square.file
                val row = if (isFlipped) square.rank else 7 - square.rank
                return Offset(
                    x = (col + 0.5f) * squareSizePx,
                    y = (row + 0.5f) * squareSizePx
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { pos ->
                            offsetToSquare(pos)?.let { sq -> currentOnTap(sq) }
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val sq = offsetToSquare(start) ?: return@detectDragGestures
                                val piece = currentPos.pieceAt(sq)
                                if (piece != null && piece.color == currentPos.sideToMove) {
                                    draggingFrom = sq
                                    draggingPiece = piece
                                    dragOffset = start
                                    currentOnTap(sq)
                                }
                            },
                            onDrag = { change, _ ->
                                if (draggingFrom != null) {
                                    change.consume()
                                    dragOffset = change.position
                                }
                            },
                            onDragEnd = {
                                val from = draggingFrom
                                val to = offsetToSquare(dragOffset)
                                draggingFrom = null
                                draggingPiece = null
                                if (from != null && to != null && from != to) {
                                    currentOnDragMove(from, to)
                                }
                            },
                            onDragCancel = {
                                draggingFrom = null
                                draggingPiece = null
                            }
                        )
                    }
            ) {
                // Layer 1: Board squares, highlights, and check glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sqSize = size.width / 8f
                    for (row in 0..7) {
                        for (col in 0..7) {
                            val file = if (isFlipped) 7 - col else col
                            val rank = if (isFlipped) row else 7 - row
                            val sq = Square.of(file, rank)
                            val isLight = sq.isLightSquare

                            val isLastMove = lastMove != null && (lastMove.from == sq || lastMove.to == sq)
                            val isSelected = selectedSquare == sq

                            val baseColor = when {
                                isLastMove && isLight -> AppColors.BoardLastMoveLight
                                isLastMove && !isLight -> AppColors.BoardLastMoveDark
                                isLight -> AppColors.BoardLightSquare
                                else -> AppColors.BoardDarkSquare
                            }

                            val topLeft = Offset(col * sqSize, row * sqSize)
                            drawRect(
                                color = baseColor,
                                topLeft = topLeft,
                                size = Size(sqSize, sqSize)
                            )

                            if (isSelected) {
                                drawRect(
                                    color = AppColors.BoardSelected.copy(alpha = 0.42f),
                                    topLeft = topLeft,
                                    size = Size(sqSize, sqSize)
                                )
                                drawRect(
                                    color = AppColors.BoardSelected.copy(alpha = 0.9f),
                                    topLeft = Offset(topLeft.x + 1.5f, topLeft.y + 1.5f),
                                    size = Size(sqSize - 3f, sqSize - 3f),
                                    style = Stroke(width = 3f)
                                )
                            }

                            if (checkedKingSquare == sq) {
                                val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            AppColors.BoardCheckGlow.copy(alpha = 0.85f),
                                            AppColors.BoardCheckGlow.copy(alpha = 0.35f),
                                            Color.Transparent
                                        ),
                                        center = center,
                                        radius = sqSize * 0.65f
                                    ),
                                    radius = sqSize * 0.65f,
                                    center = center
                                )
                            }
                        }
                    }
                }

                // Layer 2: Coordinates (ranks on left column, files on bottom row)
                for (row in 0..7) {
                    val rank = if (isFlipped) row else 7 - row
                    val file = if (isFlipped) 7 else 0
                    val sq = Square.of(file, rank)
                    val textColor = if (sq.isLightSquare) AppColors.BoardDarkSquare else AppColors.BoardLightSquare
                    Text(
                        text = (rank + 1).toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier
                            .offset(x = 2.dp, y = squareSizeDp * row + 1.dp)
                    )
                }
                for (col in 0..7) {
                    val file = if (isFlipped) 7 - col else col
                    val rank = if (isFlipped) 7 else 0
                    val sq = Square.of(file, rank)
                    val textColor = if (sq.isLightSquare) AppColors.BoardDarkSquare else AppColors.BoardLightSquare
                    Box(
                        modifier = Modifier
                            .size(squareSizeDp)
                            .offset(x = squareSizeDp * col, y = squareSizeDp * 7)
                            .padding(end = 2.dp, bottom = 0.5.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        Text(
                            text = ('a' + file).toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    }
                }

                // Layer 3: Pieces (skip the piece currently being dragged)
                for (row in 0..7) {
                    for (col in 0..7) {
                        val file = if (isFlipped) 7 - col else col
                        val rank = if (isFlipped) row else 7 - row
                        val sq = Square.of(file, rank)
                        val piece = position.pieceAt(sq) ?: continue
                        if (sq == draggingFrom) continue

                        Image(
                            painter = painterResource(pieceDrawableRes(piece)),
                            contentDescription = "${piece.color} ${piece.type} on ${sq.algebraic()}",
                            modifier = Modifier
                                .size(squareSizeDp)
                                .offset(x = squareSizeDp * col, y = squareSizeDp * row)
                                .padding(squareSizeDp * 0.05f)
                        )
                    }
                }

                // Layer 4: Legal move dots and capture rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sqSize = size.width / 8f
                    for (sq in legalDestinations) {
                        val center = squareCenter(sq)
                        val hasTargetPiece = position.pieceAt(sq) != null
                        if (hasTargetPiece) {
                            drawCircle(
                                color = Color(0xFF0F172A).copy(alpha = 0.38f),
                                radius = sqSize * 0.43f,
                                center = center,
                                style = Stroke(width = sqSize * 0.085f)
                            )
                        } else {
                            drawCircle(
                                color = Color(0xFF0F172A).copy(alpha = 0.32f),
                                radius = sqSize * 0.16f,
                                center = center
                            )
                        }
                    }

                    // Layer 5: Colored Best Move Arrow overlay
                    if (showBestArrow && bestMoveArrow != null) {
                        val (fromSq, toSq) = bestMoveArrow
                        if (fromSq != toSq) {
                            val start = squareCenter(fromSq)
                            val end = squareCenter(toSq)
                            drawBestMoveArrow(
                                start = start,
                                end = end,
                                squareSize = sqSize,
                                fillColor = AppColors.BoardBestArrow.copy(alpha = 0.90f),
                                outlineColor = AppColors.BoardBestArrowOutline.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Layer 6: Active dragged piece floating slightly enlarged under finger
                val activeDragPiece = draggingPiece
                if (activeDragPiece != null) {
                    val dragSizePx = squareSizePx * 1.18f
                    Image(
                        painter = painterResource(pieceDrawableRes(activeDragPiece)),
                        contentDescription = null,
                        modifier = Modifier
                            .zIndex(10f)
                            .size(squareSizeDp * 1.18f)
                            .offset {
                                IntOffset(
                                    x = (dragOffset.x - dragSizePx / 2f).roundToInt(),
                                    y = (dragOffset.y - dragSizePx * 0.65f).roundToInt()
                                )
                            }
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBestMoveArrow(
    start: Offset,
    end: Offset,
    squareSize: Float,
    fillColor: Color,
    outlineColor: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val angle = atan2(dy, dx)

    val headLength = squareSize * 0.42f
    val headHalfWidth = squareSize * 0.25f
    val shaftWidth = squareSize * 0.145f

    // Shorten end slightly so arrowhead tip lands cleanly inside the destination square
    val tipX = end.x - cos(angle) * (squareSize * 0.08f)
    val tipY = end.y - sin(angle) * (squareSize * 0.08f)

    // Shorten start slightly from center
    val startX = start.x + cos(angle) * (squareSize * 0.10f)
    val startY = start.y + sin(angle) * (squareSize * 0.10f)

    val shaftEndX = tipX - cos(angle) * (headLength * 0.72f)
    val shaftEndY = tipY - sin(angle) * (headLength * 0.72f)

    val leftWingX = tipX - cos(angle) * headLength + sin(angle) * headHalfWidth
    val leftWingY = tipY - sin(angle) * headLength - cos(angle) * headHalfWidth

    val rightWingX = tipX - cos(angle) * headLength - sin(angle) * headHalfWidth
    val rightWingY = tipY - sin(angle) * headLength + cos(angle) * headHalfWidth

    val headPath = Path().apply {
        moveTo(tipX, tipY)
        lineTo(leftWingX, leftWingY)
        lineTo(shaftEndX, shaftEndY)
        lineTo(rightWingX, rightWingY)
        close()
    }

    // Dark casing outline for high contrast on both light and dark squares
    drawCircle(
        color = outlineColor,
        radius = shaftWidth * 0.85f,
        center = Offset(startX, startY)
    )
    drawLine(
        color = outlineColor,
        start = Offset(startX, startY),
        end = Offset(shaftEndX, shaftEndY),
        strokeWidth = shaftWidth + 4.5f,
        cap = StrokeCap.Round
    )
    drawPath(
        path = headPath,
        color = outlineColor,
        style = Stroke(width = 5f, join = StrokeJoin.Round, cap = StrokeCap.Round)
    )

    // Main vibrant arrow body
    drawCircle(
        color = fillColor,
        radius = shaftWidth * 0.62f,
        center = Offset(startX, startY)
    )
    drawLine(
        color = fillColor,
        start = Offset(startX, startY),
        end = Offset(shaftEndX, shaftEndY),
        strokeWidth = shaftWidth,
        cap = StrokeCap.Round
    )
    drawPath(
        path = headPath,
        color = fillColor
    )
}
