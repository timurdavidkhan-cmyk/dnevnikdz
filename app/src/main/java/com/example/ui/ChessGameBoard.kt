package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

private enum class ChessColor { WHITE, BLACK }
private enum class ChessType { KING, QUEEN, ROOK, BISHOP, KNIGHT, PAWN }

private data class ChessPiece(val color: ChessColor, val type: ChessType) {
    fun symbol(): String = when (color) {
        ChessColor.WHITE -> when (type) {
            ChessType.KING -> "♔"
            ChessType.QUEEN -> "♕"
            ChessType.ROOK -> "♖"
            ChessType.BISHOP -> "♗"
            ChessType.KNIGHT -> "♘"
            ChessType.PAWN -> "♙"
        }
        ChessColor.BLACK -> when (type) {
            ChessType.KING -> "♚"
            ChessType.QUEEN -> "♛"
            ChessType.ROOK -> "♜"
            ChessType.BISHOP -> "♝"
            ChessType.KNIGHT -> "♞"
            ChessType.PAWN -> "♟"
        }
    }

    fun value(): Int = when (type) {
        ChessType.PAWN -> 100
        ChessType.KNIGHT -> 320
        ChessType.BISHOP -> 330
        ChessType.ROOK -> 500
        ChessType.QUEEN -> 900
        ChessType.KING -> 20000
    }
}

private data class ChessPos(val r: Int, val c: Int)

private data class ChessState(
    val board: List<List<ChessPiece?>>,
    val turn: ChessColor = ChessColor.WHITE,
    val whiteCastleK: Boolean = true,
    val whiteCastleQ: Boolean = true,
    val blackCastleK: Boolean = true,
    val blackCastleQ: Boolean = true,
    val enPassant: ChessPos? = null
)

private fun initialChessBoard(): List<List<ChessPiece?>> = List(8) { r ->
    List(8) { c ->
        when (r) {
            0 -> ChessPiece(ChessColor.BLACK, backRankType(c))
            1 -> ChessPiece(ChessColor.BLACK, ChessType.PAWN)
            6 -> ChessPiece(ChessColor.WHITE, ChessType.PAWN)
            7 -> ChessPiece(ChessColor.WHITE, backRankType(c))
            else -> null
        }
    }
}

private fun backRankType(c: Int): ChessType = when (c) {
    0, 7 -> ChessType.ROOK
    1, 6 -> ChessType.KNIGHT
    2, 5 -> ChessType.BISHOP
    3 -> ChessType.QUEEN
    else -> ChessType.KING
}

private fun inChessBounds(r: Int, c: Int): Boolean = r in 0..7 && c in 0..7

private fun findKing(board: List<List<ChessPiece?>>, color: ChessColor): ChessPos? {
    for (r in 0..7) {
        for (c in 0..7) {
            val p = board[r][c]
            if (p != null && p.color == color && p.type == ChessType.KING) {
                return ChessPos(r, c)
            }
        }
    }
    return null
}

private fun isSquareAttacked(board: List<List<ChessPiece?>>, target: ChessPos, byColor: ChessColor): Boolean {
    // Pawn attacks
    val pawnRowOffset = if (byColor == ChessColor.WHITE) 1 else -1
    listOf(-1, 1).forEach { dc ->
        val pr = target.r + pawnRowOffset
        val pc = target.c + dc
        if (inChessBounds(pr, pc)) {
            val p = board[pr][pc]
            if (p != null && p.color == byColor && p.type == ChessType.PAWN) return true
        }
    }
    // Knight attacks
    listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1).forEach { (dr, dc) ->
        val nr = target.r + dr
        val nc = target.c + dc
        if (inChessBounds(nr, nc)) {
            val p = board[nr][nc]
            if (p != null && p.color == byColor && p.type == ChessType.KNIGHT) return true
        }
    }
    // King attacks
    for (dr in -1..1) {
        for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val kr = target.r + dr
            val kc = target.c + dc
            if (inChessBounds(kr, kc)) {
                val p = board[kr][kc]
                if (p != null && p.color == byColor && p.type == ChessType.KING) return true
            }
        }
    }
    // Diagonal rays (Bishop / Queen)
    listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1).forEach { (dr, dc) ->
        var r = target.r + dr
        var c = target.c + dc
        while (inChessBounds(r, c)) {
            val p = board[r][c]
            if (p != null) {
                if (p.color == byColor && (p.type == ChessType.BISHOP || p.type == ChessType.QUEEN)) return true
                break
            }
            r += dr
            c += dc
        }
    }
    // Orthogonal rays (Rook / Queen)
    listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).forEach { (dr, dc) ->
        var r = target.r + dr
        var c = target.c + dc
        while (inChessBounds(r, c)) {
            val p = board[r][c]
            if (p != null) {
                if (p.color == byColor && (p.type == ChessType.ROOK || p.type == ChessType.QUEEN)) return true
                break
            }
            r += dr
            c += dc
        }
    }
    return false
}

private fun isKingInCheck(board: List<List<ChessPiece?>>, color: ChessColor): Boolean {
    val kingPos = findKing(board, color) ?: return false
    val opponent = if (color == ChessColor.WHITE) ChessColor.BLACK else ChessColor.WHITE
    return isSquareAttacked(board, kingPos, opponent)
}

private fun pseudoLegalMovesFor(state: ChessState, from: ChessPos): List<ChessPos> {
    val board = state.board
    val piece = board[from.r][from.c] ?: return emptyList()
    val moves = mutableListOf<ChessPos>()

    fun addRay(dr: Int, dc: Int) {
        var nr = from.r + dr
        var nc = from.c + dc
        while (inChessBounds(nr, nc)) {
            val target = board[nr][nc]
            if (target == null) {
                moves.add(ChessPos(nr, nc))
            } else {
                if (target.color != piece.color) moves.add(ChessPos(nr, nc))
                break
            }
            nr += dr
            nc += dc
        }
    }

    when (piece.type) {
        ChessType.PAWN -> {
            val dir = if (piece.color == ChessColor.WHITE) -1 else 1
            val startRow = if (piece.color == ChessColor.WHITE) 6 else 1
            if (inChessBounds(from.r + dir, from.c) && board[from.r + dir][from.c] == null) {
                moves.add(ChessPos(from.r + dir, from.c))
                if (from.r == startRow && board[from.r + 2 * dir][from.c] == null) {
                    moves.add(ChessPos(from.r + 2 * dir, from.c))
                }
            }
            listOf(-1, 1).forEach { dc ->
                val nr = from.r + dir
                val nc = from.c + dc
                if (inChessBounds(nr, nc)) {
                    val target = board[nr][nc]
                    if ((target != null && target.color != piece.color) || state.enPassant == ChessPos(nr, nc)) {
                        moves.add(ChessPos(nr, nc))
                    }
                }
            }
        }
        ChessType.KNIGHT -> {
            listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1).forEach { (dr, dc) ->
                val nr = from.r + dr
                val nc = from.c + dc
                if (inChessBounds(nr, nc) && board[nr][nc]?.color != piece.color) {
                    moves.add(ChessPos(nr, nc))
                }
            }
        }
        ChessType.BISHOP -> listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1).forEach { (dr, dc) -> addRay(dr, dc) }
        ChessType.ROOK -> listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1).forEach { (dr, dc) -> addRay(dr, dc) }
        ChessType.QUEEN -> listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1).forEach { (dr, dc) -> addRay(dr, dc) }
        ChessType.KING -> {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = from.r + dr
                    val nc = from.c + dc
                    if (inChessBounds(nr, nc) && board[nr][nc]?.color != piece.color) {
                        moves.add(ChessPos(nr, nc))
                    }
                }
            }
            // Castling
            val opp = if (piece.color == ChessColor.WHITE) ChessColor.BLACK else ChessColor.WHITE
            val homeRow = if (piece.color == ChessColor.WHITE) 7 else 0
            if (from.r == homeRow && from.c == 4 && !isSquareAttacked(board, from, opp)) {
                val canK = if (piece.color == ChessColor.WHITE) state.whiteCastleK else state.blackCastleK
                val canQ = if (piece.color == ChessColor.WHITE) state.whiteCastleQ else state.blackCastleQ
                if (canK &&
                    board[homeRow][5] == null && board[homeRow][6] == null &&
                    board[homeRow][7] == ChessPiece(piece.color, ChessType.ROOK) &&
                    !isSquareAttacked(board, ChessPos(homeRow, 5), opp) &&
                    !isSquareAttacked(board, ChessPos(homeRow, 6), opp)
                ) {
                    moves.add(ChessPos(homeRow, 6))
                }
                if (canQ &&
                    board[homeRow][3] == null && board[homeRow][2] == null && board[homeRow][1] == null &&
                    board[homeRow][0] == ChessPiece(piece.color, ChessType.ROOK) &&
                    !isSquareAttacked(board, ChessPos(homeRow, 3), opp) &&
                    !isSquareAttacked(board, ChessPos(homeRow, 2), opp)
                ) {
                    moves.add(ChessPos(homeRow, 2))
                }
            }
        }
    }
    return moves
}

private fun applyChessMove(
    state: ChessState,
    from: ChessPos,
    to: ChessPos,
    promotionType: ChessType = ChessType.QUEEN
): Pair<ChessState, ChessPiece?> {
    val moving = state.board[from.r][from.c] ?: return state to null
    val mutableBoard = state.board.map { it.toMutableList() }

    var captured = mutableBoard[to.r][to.c]
    // En passant capture
    if (moving.type == ChessType.PAWN && to == state.enPassant && captured == null) {
        captured = mutableBoard[from.r][to.c]
        mutableBoard[from.r][to.c] = null
    }

    // Castling rook shift
    if (moving.type == ChessType.KING && abs(to.c - from.c) == 2) {
        val homeRow = from.r
        if (to.c == 6) {
            mutableBoard[homeRow][5] = mutableBoard[homeRow][7]
            mutableBoard[homeRow][7] = null
        } else if (to.c == 2) {
            mutableBoard[homeRow][3] = mutableBoard[homeRow][0]
            mutableBoard[homeRow][0] = null
        }
    }

    val finalPiece = if (moving.type == ChessType.PAWN && (to.r == 0 || to.r == 7)) {
        moving.copy(type = promotionType)
    } else {
        moving
    }

    mutableBoard[from.r][from.c] = null
    mutableBoard[to.r][to.c] = finalPiece

    var wk = state.whiteCastleK
    var wq = state.whiteCastleQ
    var bk = state.blackCastleK
    var bq = state.blackCastleQ
    if (moving.type == ChessType.KING) {
        if (moving.color == ChessColor.WHITE) { wk = false; wq = false }
        else { bk = false; bq = false }
    }
    if (moving.type == ChessType.ROOK) {
        if (from == ChessPos(7, 7)) wk = false
        if (from == ChessPos(7, 0)) wq = false
        if (from == ChessPos(0, 7)) bk = false
        if (from == ChessPos(0, 0)) bq = false
    }
    if (to == ChessPos(7, 7)) wk = false
    if (to == ChessPos(7, 0)) wq = false
    if (to == ChessPos(0, 7)) bk = false
    if (to == ChessPos(0, 0)) bq = false

    val nextEnPassant = if (moving.type == ChessType.PAWN && abs(to.r - from.r) == 2) {
        ChessPos((from.r + to.r) / 2, from.c)
    } else null

    val nextState = ChessState(
        board = mutableBoard.map { it.toList() },
        turn = if (state.turn == ChessColor.WHITE) ChessColor.BLACK else ChessColor.WHITE,
        whiteCastleK = wk,
        whiteCastleQ = wq,
        blackCastleK = bk,
        blackCastleQ = bq,
        enPassant = nextEnPassant
    )
    return nextState to captured
}

private fun legalMovesFor(state: ChessState, from: ChessPos): List<ChessPos> {
    val piece = state.board[from.r][from.c] ?: return emptyList()
    return pseudoLegalMovesFor(state, from).filter { to ->
        val (simulated, _) = applyChessMove(state, from, to)
        !isKingInCheck(simulated.board, piece.color)
    }
}

private fun allLegalMovesFor(state: ChessState, color: ChessColor): List<Pair<ChessPos, ChessPos>> {
    val all = mutableListOf<Pair<ChessPos, ChessPos>>()
    for (r in 0..7) {
        for (c in 0..7) {
            if (state.board[r][c]?.color == color) {
                val from = ChessPos(r, c)
                legalMovesFor(state, from).forEach { to ->
                    all.add(from to to)
                }
            }
        }
    }
    return all
}

@Composable
fun ChessGameBoard(
    onHumanWon: () -> Unit
) {
    var gameState by remember { mutableStateOf(ChessState(initialChessBoard())) }
    var selected by remember { mutableStateOf<ChessPos?>(null) }
    var vsBot by remember { mutableStateOf(true) }
    var statusText by remember { mutableStateOf("Ход белых") }
    var isGameOver by remember { mutableStateOf(false) }
    var promotionPending by remember { mutableStateOf<Pair<ChessPos, ChessPos>?>(null) }

    val legalTargets = remember(gameState, selected, isGameOver) {
        if (isGameOver) emptySet()
        else selected?.let { pos ->
            if (gameState.board[pos.r][pos.c]?.color == gameState.turn) {
                legalMovesFor(gameState, pos).toSet()
            } else emptySet()
        } ?: emptySet()
    }

    fun evaluatePostMove(next: ChessState, movedColor: ChessColor, captured: ChessPiece?) {
        val oppMoves = allLegalMovesFor(next, next.turn)
        val oppInCheck = isKingInCheck(next.board, next.turn)
        when {
            oppMoves.isEmpty() && oppInCheck -> {
                isGameOver = true
                val winnerRu = if (movedColor == ChessColor.WHITE) "Белые" else "Чёрные"
                statusText = "МАТ! Победили $winnerRu 🏆"
                if (movedColor == ChessColor.WHITE) {
                    onHumanWon()
                }
            }
            oppMoves.isEmpty() -> {
                isGameOver = true
                statusText = "ПАТ — ничья!"
            }
            oppInCheck -> {
                val sideRu = if (next.turn == ChessColor.WHITE) "белых" else "чёрных"
                statusText = "ШАХ! Ход $sideRu"
            }
            else -> {
                val sideRu = if (next.turn == ChessColor.WHITE) "белых" else if (vsBot) "бота" else "чёрных"
                statusText = if (captured != null) "Взятие ${captured.symbol()} • Ход $sideRu" else "Ход $sideRu"
            }
        }
    }

    LaunchedEffect(gameState, vsBot, isGameOver, promotionPending) {
        if (vsBot && gameState.turn == ChessColor.BLACK && !isGameOver && promotionPending == null) {
            delay(360L)
            val allMoves = allLegalMovesFor(gameState, ChessColor.BLACK)
            if (allMoves.isEmpty()) {
                isGameOver = true
                val inCheck = isKingInCheck(gameState.board, ChessColor.BLACK)
                statusText = if (inCheck) "МАТ! Победили белые 🏆" else "ПАТ — ничья!"
                if (inCheck) onHumanWon()
            } else {
                val chosen = allMoves.maxByOrNull { (from, to) ->
                    val (afterBot, cap) = applyChessMove(gameState, from, to)
                    val oppMoves = allLegalMovesFor(afterBot, ChessColor.WHITE)
                    val oppCheck = isKingInCheck(afterBot.board, ChessColor.WHITE)
                    if (oppMoves.isEmpty() && oppCheck) {
                        1_000_000
                    } else {
                        // Avoid moving into an immediate bad trade
                        val capScore = cap?.value() ?: 0
                        val targetAttacked = isSquareAttacked(afterBot.board, to, ChessColor.WHITE)
                        val movingVal = gameState.board[from.r][from.c]?.value() ?: 0
                        val tradePenalty = if (targetAttacked) movingVal / 2 else 0
                        val centerBonus = (4 - abs(to.r - 3)) + (4 - abs(to.c - 3))
                        val checkBonus = if (oppCheck) 45 else 0
                        capScore - tradePenalty + centerBonus + checkBonus
                    }
                } ?: allMoves.first()

                val (nextState, captured) = applyChessMove(gameState, chosen.first, chosen.second)
                gameState = nextState
                evaluatePostMove(nextState, ChessColor.BLACK, captured)
            }
        }
    }

    val checkedKingPos = remember(gameState) {
        if (isKingInCheck(gameState.board, gameState.turn)) findKing(gameState.board, gameState.turn) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(selected = vsBot, onClick = { vsBot = true }, label = { Text("Против бота") })
            FilterChip(selected = !vsBot, onClick = { vsBot = false }, label = { Text("2 игрока") })
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = {
                    gameState = ChessState(initialChessBoard())
                    selected = null
                    isGameOver = false
                    promotionPending = null
                    statusText = "Новая партия: ход белых"
                },
                modifier = Modifier.testTag("chess_reset_btn")
            ) {
                Text("Заново")
            }
        }

        Surface(
            color = if (checkedKingPos != null || isGameOver) MaterialTheme.colorScheme.tertiaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleSmall,
                color = if (checkedKingPos != null || isGameOver) MaterialTheme.colorScheme.onTertiaryContainer
                else MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
        ) {
            for (r in 0..7) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    for (c in 0..7) {
                        val pos = ChessPos(r, c)
                        val piece = gameState.board[r][c]
                        val isLight = (r + c) % 2 == 0
                        val isSelected = selected == pos
                        val isTarget = pos in legalTargets
                        val isKingCheckSquare = checkedKingPos == pos
                        val cellColor = when {
                            isKingCheckSquare -> Color(0xFFEF5350)
                            isSelected -> Color(0xFFFBBF24)
                            isTarget && piece != null -> Color(0xFFEF9A9A)
                            isTarget -> Color(0xFFA7F3D0)
                            isLight -> Color(0xFFF4EDE0)
                            else -> Color(0xFF7B9E89)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .background(cellColor)
                                .clickable(enabled = !isGameOver && promotionPending == null && (!vsBot || gameState.turn == ChessColor.WHITE)) {
                                    if (isTarget && selected != null) {
                                        val from = selected!!
                                        val moving = gameState.board[from.r][from.c]
                                        if (moving?.type == ChessType.PAWN && (pos.r == 0 || pos.r == 7)) {
                                            promotionPending = from to pos
                                            selected = null
                                        } else {
                                            val movedColor = gameState.turn
                                            val (nextState, captured) = applyChessMove(gameState, from, pos)
                                            gameState = nextState
                                            selected = null
                                            evaluatePostMove(nextState, movedColor, captured)
                                        }
                                    } else if (piece != null && piece.color == gameState.turn) {
                                        selected = if (selected == pos) null else pos
                                    } else {
                                        selected = null
                                    }
                                }
                        ) {
                            if (piece != null) {
                                Text(
                                    text = piece.symbol(),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (piece.color == ChessColor.WHITE) Color(0xFF1F2937) else Color(0xFF0F172A)
                                )
                            } else if (isTarget) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(0.28f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xFF1E3A34).copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    promotionPending?.let { (from, to) ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Превращение пешки") },
            text = { Text("Выберите фигуру для превращения:") },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        ChessType.QUEEN to "♕ Ферзь",
                        ChessType.ROOK to "♖ Ладья",
                        ChessType.BISHOP to "♗ Слон",
                        ChessType.KNIGHT to "♘ Конь"
                    ).forEach { (type, label) ->
                        TextButton(onClick = {
                            val movedColor = gameState.turn
                            val (nextState, captured) = applyChessMove(gameState, from, to, type)
                            gameState = nextState
                            promotionPending = null
                            evaluatePostMove(nextState, movedColor, captured)
                        }) {
                            Text(label)
                        }
                    }
                }
            }
        )
    }
}
