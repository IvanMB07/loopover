/**
 * Heurísticas para el puzzle Loopover 4x4.
 * Las distancias se calculan sobre el tablero toroidal.
 */
public final class Heuristicas {
    private Heuristicas() {}

    public static int heuristicaManhattanToroidal(Estado estado) {
        return heuristicaManhattanToroidal(estado.bitboard());
    }

    /** Suma de distancias toroidales de fila y columna de todas las fichas. */
    public static int heuristicaManhattanToroidal(long bitboard) {
        int total = 0;
        for (int i = 0; i < 16; i++) {
            int ficha = ficha(bitboard, i);
            total += distancia(i / 4, ficha / 4);
            total += distancia(i % 4, ficha % 4);
        }
        return total;
    }

    public static int heuristicaManhattanAdmisible(Estado estado) {
        return heuristicaManhattanAdmisible(estado.bitboard());
    }

    /**
     * max(ceil(sumaFila/4), ceil(sumaCol/4)); cada acción puede reducir
     * cada una de las sumas como máximo en cuatro unidades.
     */
    public static int heuristicaManhattanAdmisible(long bitboard) {
        int sumaFila = 0, sumaCol = 0;
        for (int i = 0; i < 16; i++) {
            int ficha = ficha(bitboard, i);
            sumaFila += distancia(i / 4, ficha / 4);
            sumaCol += distancia(i % 4, ficha % 4);
        }
        return Math.max((sumaFila + 3) / 4, (sumaCol + 3) / 4);
    }

    public static int heuristicaPermutaciones(Estado estado) {
        return heuristicaPermutaciones(estado.bitboard());
    }

    /**
     * Máximo entre las componentes posicionales y de orden interno.
     * Es una heurística no admisible, como advierte el enunciado.
     */
    public static int heuristicaPermutaciones(long bitboard) {
        int sumaFila = 0, sumaCol = 0;
        for (int i = 0; i < 16; i++) {
            int ficha = ficha(bitboard, i);
            sumaFila += distancia(i / 4, ficha / 4);
            sumaCol += distancia(i % 4, ficha % 4);
        }
        int posFilas = (sumaFila + 3) / 4;
        int posCols = (sumaCol + 3) / 4;
        int ordFilas = costeOrdenFilas(bitboard);
        int ordCols = costeOrdenColumnas(bitboard);
        return Math.max(Math.max(posFilas, posCols), Math.max(ordFilas, ordCols));
    }

    private static int costeOrdenFilas(long bitboard) {
        int coste = 0;
        for (int fila = 0; fila < 4; fila++) {
            int[] fichas = new int[4];
            for (int col = 0; col < 4; col++) fichas[col] = ficha(bitboard, fila * 4 + col);
            coste += minimoRotaciones(fichas, fila);
        }
        return coste;
    }

    private static int costeOrdenColumnas(long bitboard) {
        int coste = 0;
        for (int col = 0; col < 4; col++) {
            int[] fichas = new int[4];
            for (int fila = 0; fila < 4; fila++) fichas[fila] = ficha(bitboard, fila * 4 + col);
            coste += minimoRotacionesColumna(fichas, col);
        }
        return coste;
    }

    /**
     * Coste de orden interno de una fila: número de fichas "homing" (cuya fila
     * destino es esta fila) que no pueden alinearse en su columna destino
     * mediante una rotación cíclica de la fila.
     * Equivale a: numHoming - max_{giro} (fichas homing alineadas tras giro).
     */
    private static int minimoRotaciones(int[] fichas, int fila) {
        int numHoming = 0;
        for (int f : fichas) if (f / 4 == fila) numHoming++;
        if (numHoming == 0) return 0;

        int maxAlineadas = 0;
        for (int giro = 0; giro < 4; giro++) {
            int alineadas = 0;
            for (int i = 0; i < 4; i++) {
                int f = fichas[i];
                if (f / 4 == fila && (i + giro) % 4 == f % 4) alineadas++;
            }
            if (alineadas > maxAlineadas) maxAlineadas = alineadas;
        }
        return numHoming - maxAlineadas;
    }

    /**
     * Coste de orden interno de una columna: número de fichas "homing" (cuya
     * columna destino es esta columna) que no pueden alinearse en su fila
     * destino mediante una rotación cíclica de la columna.
     * Equivale a: numHoming - max_{giro} (fichas homing alineadas tras giro).
     */
    private static int minimoRotacionesColumna(int[] fichas, int col) {
        int numHoming = 0;
        for (int f : fichas) if (f % 4 == col) numHoming++;
        if (numHoming == 0) return 0;

        int maxAlineadas = 0;
        for (int giro = 0; giro < 4; giro++) {
            int alineadas = 0;
            for (int i = 0; i < 4; i++) {
                int f = fichas[i];
                if (f % 4 == col && (i + giro) % 4 == f / 4) alineadas++;
            }
            if (alineadas > maxAlineadas) maxAlineadas = alineadas;
        }
        return numHoming - maxAlineadas;
    }

    private static int localizarEnFila(long bitboard, int fila, int ficha) {
        for (int col = 0; col < 4; col++)
            if (ficha(bitboard, fila * 4 + col) == ficha) return col;
        return -1;
    }

    private static int localizarEnColumna(long bitboard, int ficha, int col) {
        for (int fila = 0; fila < 4; fila++)
            if (ficha(bitboard, fila * 4 + col) == ficha) return fila;
        return -1;
    }

    private static int ficha(long bitboard, int casilla) {
        return (int) ((bitboard >>> (4 * casilla)) & 0xF);
    }

    private static int distancia(int a, int b) {
        int d = Math.abs(a - b);
        return Math.min(d, 4 - d);
    }
}