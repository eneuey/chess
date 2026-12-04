package client;

import chess.*;
import client.exception.ResponseException;

import java.util.Collection;

import static ui.EscapeSequences.*;

public class BoardRenderer {
    private static final int BOARD_SIZE = 8;
    private static final String COLUMNS = "abcdefgh";

    public String render(ChessBoard board, ChessGame.TeamColor perspective, String whiteUsername, String blackUsername) {
        StringBuilder builder = new StringBuilder();
        ChessGame.TeamColor oppositePerspective = (perspective == ChessGame.TeamColor.WHITE)
                ? ChessGame.TeamColor.BLACK
                : ChessGame.TeamColor.WHITE;
        builder.append(getDisplayUsername(whiteUsername, blackUsername, oppositePerspective))
                .append(System.lineSeparator())
                .append(getColumnLabel(perspective));
        boolean isLightSquare = false;
        for(int i = 0; i < BOARD_SIZE; i++) {
            isLightSquare = !isLightSquare;
            int rowIndex = (perspective == ChessGame.TeamColor.WHITE) ? 8 - i : i + 1;
            builder.append(SET_BG_COLOR_DARK_GREY).append(EM_SPACE).append(rowIndex).append(" ").append(RESET_BG_COLOR);
            for(int j = 0; j < BOARD_SIZE; j++) {
                int colIndex = (perspective == ChessGame.TeamColor.WHITE) ? j + 1 : 8 - j;
                ChessPosition currentPos = new ChessPosition(rowIndex, colIndex);
                builder.append(getBackground(isLightSquare, false))
                        .append(getDisplayPiece(board.getPiece(currentPos)))
                        .append(RESET_BG_COLOR);
                isLightSquare = !isLightSquare;
            }
            builder.append(SET_BG_COLOR_DARK_GREY)
                    .append(" ").append(rowIndex)
                    .append(EM_SPACE)
                    .append(RESET_BG_COLOR)
                    .append(System.lineSeparator());
        }
        builder.append(getColumnLabel(perspective))
                .append(getDisplayUsername(whiteUsername, blackUsername, perspective));
        return builder.toString();
    }

    private String getBackground(boolean isWhiteSquare, boolean isHighlighted) {
        if(isHighlighted) {
            return (isWhiteSquare) ? SET_BG_COLOR_YELLOW : SET_BG_COLOR_GREEN;
        }
        return (isWhiteSquare) ? SET_BG_COLOR_TAN : SET_BG_COLOR_DARK_GREEN;
    }

    private String getDisplayPiece(ChessPiece piece) {
        String square;
        if(piece != null) {
            String color = (piece.getTeamColor() == ChessGame.TeamColor.WHITE)
                    ? SET_TEXT_COLOR_WHITE : SET_TEXT_COLOR_BLACK;
            ChessPiece.PieceType pieceType = piece.getPieceType();
            square = switch (pieceType) {
                case KING -> color + BLACK_KING + RESET_TEXT_COLOR;
                case QUEEN -> color + BLACK_QUEEN + RESET_TEXT_COLOR;
                case BISHOP -> color + BLACK_BISHOP + RESET_TEXT_COLOR;
                case KNIGHT -> color + BLACK_KNIGHT + RESET_TEXT_COLOR;
                case ROOK -> color + BLACK_ROOK + RESET_TEXT_COLOR;
                case PAWN -> color + BLACK_PAWN + RESET_TEXT_COLOR;
            };
        }
        else {
            square = EMPTY;
        }
        return square;
    }

    private String getColumnLabel(ChessGame.TeamColor perspective) {
        StringBuilder builder = new StringBuilder();
        builder.append(SET_BG_COLOR_DARK_GREY).append(EMPTY);
        for (int i = 0; i < BOARD_SIZE; i++) {
            int columnIndex = (perspective == ChessGame.TeamColor.WHITE)
                    ? i
                    : BOARD_SIZE - 1 - i;
            builder.append(" ").append(COLUMNS.charAt(columnIndex)).append(EM_SPACE);
        }
        builder.append(EMPTY).append(RESET_BG_COLOR).append(System.lineSeparator());
        return  builder.toString();
    }

    private String getDisplayUsername(String whiteUsername, String blackUsername, ChessGame.TeamColor playerColor) {
        String username = (playerColor == ChessGame.TeamColor.WHITE)
                ? whiteUsername
                :blackUsername;
        String displayUsername = (username == null)
                ? "Not assigned"
                : username;
        String displayPlayerColor = (playerColor == ChessGame.TeamColor.WHITE)
                ? "White player: "
                : "Black player: ";
        return SET_TEXT_COLOR_MAGENTA + displayPlayerColor + displayUsername + RESET_TEXT_COLOR;
    }

    public String highlightMoves(ChessBoard board, ChessGame.TeamColor perspective, String whiteUsername,
                                 String blackUsername, ChessPosition startingPos) throws ResponseException {
        if(board.getPiece(startingPos) == null) {
            throw new ResponseException(ResponseException.Code.ClientError, "No piece on requested square");
        }
        ChessGame tempGame = new ChessGame(board);
        Collection<ChessMove> validMoves = tempGame.validMoves(startingPos);

        StringBuilder builder = new StringBuilder();
        ChessGame.TeamColor oppositePerspective = (perspective == ChessGame.TeamColor.WHITE)
                ? ChessGame.TeamColor.BLACK
                : ChessGame.TeamColor.WHITE;
        builder.append(getDisplayUsername(whiteUsername, blackUsername, oppositePerspective))
                .append(System.lineSeparator())
                .append(getColumnLabel(perspective));
        boolean isLightSquare = false;
        for(int i = 0; i < BOARD_SIZE; i++) {
            isLightSquare = !isLightSquare;
            int rowIndex = (perspective == ChessGame.TeamColor.WHITE) ? 8 - i : i + 1;
            builder.append(SET_BG_COLOR_DARK_GREY).append(EM_SPACE).append(rowIndex).append(" ").append(RESET_BG_COLOR);
            for(int j = 0; j < BOARD_SIZE; j++) {
                int colIndex = (perspective == ChessGame.TeamColor.WHITE) ? j + 1 : 8 - j;
                ChessPosition currentPos = new ChessPosition(rowIndex, colIndex);
                boolean isHighlighted = isHighlighted(currentPos, validMoves);
                builder.append(getBackground(isLightSquare, isHighlighted));
                builder.append(getDisplayPiece(board.getPiece(currentPos))).append(RESET_BG_COLOR);
                isLightSquare = !isLightSquare;
            }
            builder.append(SET_BG_COLOR_DARK_GREY)
                    .append(" ").append(rowIndex)
                    .append(EM_SPACE)
                    .append(RESET_BG_COLOR)
                    .append(System.lineSeparator());
        }
        builder.append(getColumnLabel(perspective))
                .append(getDisplayUsername(whiteUsername, blackUsername, perspective));
        return builder.toString();
    }

    private boolean isHighlighted(ChessPosition currentPos, Collection<ChessMove> validMoves) {
        for(ChessMove move : validMoves) {
            if(move.getEndPosition().equals(currentPos)) {
                return true;
            }
        }
        return false;
    }
}
