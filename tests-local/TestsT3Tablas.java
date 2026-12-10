import java.util.Arrays;

/**
 * Pruebas de regresion contra "Comprobacion de las dos tablas" (PDF del profesor).
 *
 * Ejecutar desde la raiz del repositorio despues de mvn clean package:
 *   New-Item -ItemType Directory -Force target/test-classes | Out-Null
 *   javac -cp "target/loopover.jar" -d target/test-classes tests-local/TestsT3Tablas.java
 *   java -Xmx2g -cp "target/loopover.jar;target/test-classes" TestsT3Tablas
 *
 * Las expectativas se transcriben de las tablas 1, 2 y 3 del PDF.
 */
public final class TestsT3Tablas {
    private static int correctas;

    private static final String[] TABLEROS = {
        "12010203080510150413060009071411",
        "01140203040507061108100915001213",
        "02140012010307131106050410090815",
        "08091311141202070015010305061004",
        "03120102060705100011080409131415"
    };

    // Tabla 1: TOROIDAL, ADMISIBLE y PERMUTACIONES.
    private static final int[] TOROIDAL = {18, 16, 32, 36, 22};
    private static final int[] ADMISIBLE = {4, 4, 5, 7, 4};
    private static final int[] PERMUTACIONES = {6, 6, 5, 7, 4};

    // Tabla 2: indices Lehmer de pares, impares y patron L.
    private static final int[] IDX_PARES = {
        21643348, 10142282, 3347010, 29087629, 22039347
    };
    private static final int[] IDX_IMPARES = {
        4916308, 669660, 2952362, 3070575, 4822721
    };
    private static final int[] IDX_L = {
        2325926, 1516200, 1224260, 447968, 2326075
    };

    // Tabla 2: valores PBD pares, impares, L, MAX, MAX_L y SUM.
    private static final int[] VAL_PARES = {5, 5, 4, 5, 5};
    private static final int[] VAL_IMPARES = {6, 5, 4, 5, 5};
    private static final int[] VAL_L = {4, 5, 5, 4, 5};
    private static final int[] VAL_MAX = {6, 5, 4, 5, 5};
    private static final int[] VAL_MAX_L = {6, 5, 5, 5, 5};
    private static final int[] VAL_SUM = {11, 10, 8, 10, 10};

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("[FALLO] " + mensaje);
        }
        correctas++;
        System.out.println("[OK] " + mensaje);
    }

    public static void main(String[] args) throws Exception {
        PBD pares = PBD.desdeRecurso("/pdb8.dat", 0);
        PBD impares = PBD.desdeRecurso("/pdb8_impares.dat", 1);
        PBD patronL = PBD.desdeRecurso("/pdbL.dat", HeuristicasPBD.PIEZAS_L);
        HeuristicasPBD hp = new HeuristicasPBD();

        comprobar(pares.tamanno() == 32_432_400, "Tamano tabla PBD pares");
        comprobar(impares.tamanno() == 32_432_400, "Tamano tabla PBD impares");
        comprobar(patronL.tamanno() == 3_603_600, "Tamano tabla PBD patron L");
        comprobar(Arrays.equals(pares.piezas(), new int[]{0, 2, 4, 6, 8, 10, 12, 14}),
                "Patron de piezas pares");
        comprobar(Arrays.equals(impares.piezas(), new int[]{1, 3, 5, 7, 9, 11, 13, 15}),
                "Patron de piezas impares");
        comprobar(Arrays.equals(patronL.piezas(), new int[]{0, 1, 2, 3, 4, 8, 12}),
                "Patron de piezas L");

        System.out.println("=== TABLA 1: HEURISTICAS ===");
        for (int i = 0; i < TABLEROS.length; i++) {
            Estado estado = new Estado(TABLEROS[i]);
            int toroidal = Heuristicas.heuristicaManhattanToroidal(estado.bitboard());
            int admisible = Heuristicas.heuristicaManhattanAdmisible(estado.bitboard());
            int permutaciones = Heuristicas.heuristicaPermutaciones(estado.bitboard());

            comprobar(toroidal == TOROIDAL[i],
                    "Tablero " + (i + 1) + ": Manhattan toroidal = " + TOROIDAL[i]
                            + " (obtenido " + toroidal + ")");
            comprobar(admisible == ADMISIBLE[i],
                    "Tablero " + (i + 1) + ": Manhattan admisible = " + ADMISIBLE[i]
                            + " (obtenido " + admisible + ")");
            comprobar(permutaciones == PERMUTACIONES[i],
                    "Tablero " + (i + 1) + ": Permutaciones = " + PERMUTACIONES[i]
                            + " (obtenido " + permutaciones + ")");
        }

        System.out.println("\n=== TABLA 2: INDICES LEHMER Y VALORES PBD ===");
        for (int i = 0; i < TABLEROS.length; i++) {
            Estado estado = new Estado(TABLEROS[i]);
            long normalizadoPares = pares.normalizar(estado.bitboard());
            long normalizadoImpares = impares.normalizar(estado.bitboard());
            long normalizadoL = patronL.normalizar(estado.bitboard());

            int idxPares = pares.calcularIndice(normalizadoPares);
            int idxImpares = impares.calcularIndice(normalizadoImpares);
            int idxL = patronL.calcularIndice(normalizadoL);

            comprobar(idxPares == IDX_PARES[i],
                    "Tablero " + (i + 1) + ": indice Lehmer pares = " + IDX_PARES[i]
                            + " (obtenido " + idxPares + ")");
            comprobar(idxImpares == IDX_IMPARES[i],
                    "Tablero " + (i + 1) + ": indice Lehmer impares = " + IDX_IMPARES[i]
                            + " (obtenido " + idxImpares + ")");
            comprobar(idxL == IDX_L[i],
                    "Tablero " + (i + 1) + ": indice Lehmer L = " + IDX_L[i]
                            + " (obtenido " + idxL + ")");

            int p = hp.valorPares(estado);
            int impar = hp.valorImpares(estado);
            int l = hp.valorL(estado);
            int max = hp.valorMaximo(estado);
            int maxL = hp.valorMaximoConL(estado);
            int suma = hp.valorSuma(estado);

            comprobar(p == VAL_PARES[i], "Tablero " + (i + 1) + ": PARES = " + VAL_PARES[i]
                    + " (obtenido " + p + ")");
            comprobar(impar == VAL_IMPARES[i], "Tablero " + (i + 1) + ": IMPARES = " + VAL_IMPARES[i]
                    + " (obtenido " + impar + ")");
            comprobar(l == VAL_L[i], "Tablero " + (i + 1) + ": L = " + VAL_L[i]
                    + " (obtenido " + l + ")");
            comprobar(max == VAL_MAX[i], "Tablero " + (i + 1) + ": MAX = " + VAL_MAX[i]
                    + " (obtenido " + max + ")");
            comprobar(maxL == VAL_MAX_L[i], "Tablero " + (i + 1) + ": MAX_L = " + VAL_MAX_L[i]
                    + " (obtenido " + maxL + ")");
            comprobar(suma == VAL_SUM[i], "Tablero " + (i + 1) + ": SUM = " + VAL_SUM[i]
                    + " (obtenido " + suma + ")");

            comprobar(hp.funcion(HeuristicasPBD.Tipo.PARES_8).applyAsInt(estado.bitboard()) == p,
                    "Tablero " + (i + 1) + ": funcion PARES_8");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.IMPARES_8).applyAsInt(estado.bitboard()) == impar,
                    "Tablero " + (i + 1) + ": funcion IMPARES_8");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8).applyAsInt(estado.bitboard()) == max,
                    "Tablero " + (i + 1) + ": funcion PBD_8");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8_L).applyAsInt(estado.bitboard()) == maxL,
                    "Tablero " + (i + 1) + ": funcion PBD_8_L");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8_SUMA).applyAsInt(estado.bitboard()) == suma,
                    "Tablero " + (i + 1) + ": funcion PBD_8_SUMA");
        }

        System.out.println("\nPruebas de tablas superadas: " + correctas);
        System.out.println("Tableros contrastados: " + TABLEROS.length);
    }
}
