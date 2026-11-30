import java.util.Arrays;

/**
 * Bateria ampliada de pruebas locales de la Tarea 3.
 *
 * No requiere JUnit. Ejecutar despues de mvn clean package:
 * java -Xmx1g -cp "target/loopover.jar;target/test-classes" TestsT3Local
 *
 * Las comprobaciones de Lehmer y Manhattan incluyen calculos de referencia
 * independientes de los metodos probados.
 */
public final class TestsT3Local {
    private static int correctas;

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("[FALLO] " + mensaje);
        }
        correctas++;
        System.out.println("[OK] " + mensaje);
    }

    private static Estado estado(String texto) {
        return new Estado(texto);
    }

    private static int distanciaToroidal(int a, int b) {
        int d = Math.abs(a - b);
        return Math.min(d, 4 - d);
    }

    /** Manhattan de referencia, calculada usando la API de Estado. */
    private static int manhattanReferencia(Estado estado) {
        int suma = 0;
        for (int casilla = 0; casilla < 16; casilla++) {
            int ficha = estado.ficha(casilla);
            suma += distanciaToroidal(casilla / 4, ficha / 4);
            suma += distanciaToroidal(casilla % 4, ficha % 4);
        }
        return suma;
    }

    /**
     * Rango Lehmer independiente: elimina la pieza minima y ordena las
     * posiciones libres explicitamente, sin usar los coeficientes de PBD.
     */
    private static int indiceLehmerReferencia(PBD pdb, long tableroNormalizado) {
        int[] piezas = pdb.piezas();
        boolean[] ocupada = new boolean[16];
        int indice = 0;
        int minimo = piezas[0];

        for (int i = 1; i < piezas.length; i++) {
            int pieza = piezas[i];
            int casilla = -1;
            for (int c = 0; c < 16; c++) {
                int valor = (int) ((tableroNormalizado >>> (4 * c)) & 0xF);
                if (valor == pieza) {
                    casilla = c;
                    break;
                }
            }
            comprobar(casilla >= 0, "La pieza " + pieza + " del patron existe en el tablero");
            int rango = 0;
            for (int c = 0; c < casilla; c++) {
                if (c != minimo && !ocupada[c]) rango++;
            }
            int factor = permutacionesReferencia(15 - (i - 1), piezas.length - 1 - i);
            indice += rango * factor;
            ocupada[casilla] = true;
        }
        return indice;
    }

    private static int permutacionesReferencia(int n, int k) {
        int resultado = 1;
        for (int i = 0; i < k; i++) resultado *= n - i;
        return resultado;
    }

    /** Traslacion geometrica global del tablero, sin usar acciones de Estado. */
    private static Estado trasladarGlobalmente(Estado original, int dr, int dc) {
        int[] fichas = new int[16];
        for (int fila = 0; fila < 4; fila++) {
            for (int col = 0; col < 4; col++) {
                int nuevaFila = (fila + dr) % 4;
                int nuevaCol = (col + dc) % 4;
                fichas[nuevaFila * 4 + nuevaCol] = original.ficha(fila, col);
            }
        }
        return new Estado(fichas);
    }

    private static void probarHeuristicas(Estado e, String nombre) {
        int referencia = manhattanReferencia(e);
        int toroidal = Heuristicas.heuristicaManhattanToroidal(e.bitboard());
        int admisible = Heuristicas.heuristicaManhattanAdmisible(e.bitboard());
        comprobar(toroidal == referencia, nombre + ": Manhattan coincide con calculo independiente");
        comprobar(admisible == Math.max(
                (sumaFilas(e) + 3) / 4, (sumaColumnas(e) + 3) / 4),
                nombre + ": Manhattan admisible coincide con formula independiente");
        comprobar(admisible <= toroidal, nombre + ": Manhattan admisible no supera Manhattan toroidal");
        comprobar(Heuristicas.heuristicaManhattanToroidal(e) == toroidal,
                nombre + ": sobrecarga Estado/bitboard de Manhattan");
        comprobar(Heuristicas.heuristicaManhattanAdmisible(e) == admisible,
                nombre + ": sobrecarga Estado/bitboard de Manhattan admisible");
        comprobar(Heuristicas.heuristicaPermutaciones(e)
                        == Heuristicas.heuristicaPermutaciones(e.bitboard()),
                nombre + ": sobrecarga Estado/bitboard de permutaciones");
        comprobar(Heuristicas.heuristicaPermutaciones(e) >= admisible,
                nombre + ": permutaciones incluye el componente posicional");
    }

    private static int sumaFilas(Estado e) {
        int suma = 0;
        for (int i = 0; i < 16; i++) suma += distanciaToroidal(i / 4, e.ficha(i) / 4);
        return suma;
    }

    private static int sumaColumnas(Estado e) {
        int suma = 0;
        for (int i = 0; i < 16; i++) suma += distanciaToroidal(i % 4, e.ficha(i) % 4);
        return suma;
    }

    public static void main(String[] args) throws Exception {
        Estado resuelto = estado("00010203040506070809101112131415");
        Estado prueba5 = estado("12000102030506070409101108131415");
        Estado prueba9 = estado("01021012130906140507000804110315");
        Estado prueba10 = estado("15110004070814120305061301090210");

        System.out.println("=== HEURISTICAS ===");
        probarHeuristicas(resuelto, "Resuelto");
        probarHeuristicas(prueba5, "Estado oficial profundidad 5");
        probarHeuristicas(prueba9, "Estado oficial profundidad 9");
        probarHeuristicas(prueba10, "Estado oficial profundidad 10");
        comprobar(Heuristicas.heuristicaManhattanToroidal(resuelto) == 0,
                "Manhattan toroidal del resuelto es cero");
        comprobar(Heuristicas.heuristicaManhattanAdmisible(resuelto) == 0,
                "Manhattan admisible del resuelto es cero");
        comprobar(Heuristicas.heuristicaPermutaciones(resuelto) == 0,
                "Permutaciones del resuelto es cero");

        System.out.println("\n=== SWAR ===");
        for (Estado e : new Estado[]{resuelto, prueba5, prueba9, prueba10}) {
            boolean[] vistas = new boolean[16];
            for (int ficha = 0; ficha < 16; ficha++) {
                int casilla = PBD.localizarPieza(e.bitboard(), ficha);
                comprobar(casilla >= 0 && casilla < 16,
                        "SWAR localiza ficha " + ficha + " en " + e);
                comprobar(e.ficha(casilla) == ficha,
                        "SWAR devuelve la casilla correcta de ficha " + ficha);
                comprobar(!vistas[casilla], "SWAR devuelve posiciones distintas para fichas distintas");
                vistas[casilla] = true;
            }
        }

        System.out.println("\n=== PBD, NORMALIZACION Y LEHMER ===");
        PBD pares = PBD.desdeRecurso("/pdb8.dat", 0);
        PBD impares = PBD.desdeRecurso("/pdb8_impares.dat", 1);
        PBD patronL = PBD.desdeRecurso("/pdbL.dat", HeuristicasPBD.PIEZAS_L);
        comprobar(pares.tamanno() == 32_432_400, "Tamaño PBD pares");
        comprobar(impares.tamanno() == 32_432_400, "Tamaño PBD impares");
        comprobar(patronL.tamanno() == 3_603_600, "Tamaño PBD L");
        comprobar(Arrays.equals(patronL.piezas(), new int[]{0, 1, 2, 3, 4, 8, 12}),
                "Patron L ordenado y conservado");
        comprobar(Arrays.equals(pares.piezas(), new int[]{0, 2, 4, 6, 8, 10, 12, 14}),
                "Patron de pares correcto");
        comprobar(Arrays.equals(impares.piezas(), new int[]{1, 3, 5, 7, 9, 11, 13, 15}),
                "Patron de impares correcto");

        PBD[] tablas = {pares, impares, patronL};
        String[] nombres = {"Pares", "Impares", "L"};
        Estado[] estados = {resuelto, prueba5, prueba9, prueba10};
        for (int t = 0; t < tablas.length; t++) {
            PBD pdb = tablas[t];
            for (Estado e : estados) {
                long normalizado = pdb.normalizar(e.bitboard());
                int indice = pdb.calcularIndice(normalizado);
                comprobar(indice >= 0 && indice < pdb.tamanno(),
                        nombres[t] + ": indice Lehmer dentro de los limites");
                comprobar(indice == indiceLehmerReferencia(pdb, normalizado),
                        nombres[t] + ": indice Lehmer coincide con ranking independiente");
                comprobar(pdb.valor(e) >= 0 && pdb.valor(e) <= 255,
                        nombres[t] + ": valor PBD dentro del rango de byte sin signo");
            }
        }

        for (PBD pdb : tablas) {
            for (Estado e : new Estado[]{resuelto, prueba5, prueba9}) {
                for (int dr = 0; dr < 4; dr++) {
                    for (int dc = 0; dc < 4; dc++) {
                        Estado trasladado = trasladarGlobalmente(e, dr, dc);
                        comprobar(pdb.normalizar(e.bitboard()) == pdb.normalizar(trasladado.bitboard()),
                                "Normalizacion invariante ante traslacion global (" + dr + "," + dc + ")");
                        comprobar(pdb.valor(e) == pdb.valor(trasladado),
                                "Valor PBD invariante ante traslacion global (" + dr + "," + dc + ")");
                    }
                }
            }
        }

        comprobar(pares.valor(resuelto) == 0, "PBD pares resuelto = 0");
        comprobar(impares.valor(resuelto) == 0, "PBD impares resuelto = 0");
        comprobar(patronL.valor(resuelto) == 0, "PBD L resuelto = 0");

        System.out.println("\n=== COMBINACIONES PBD ===");
        HeuristicasPBD hp = new HeuristicasPBD();
        for (Estado e : estados) {
            int p = hp.valorPares(e);
            int i = hp.valorImpares(e);
            int l = hp.valorL(e);
            comprobar(hp.valorMaximo(e) == Math.max(p, i), "PBD_8 = max(pares, impares)");
            comprobar(hp.valorMaximoConL(e) == Math.max(Math.max(p, i), l),
                    "PBD_8_L = max(pares, impares, L)");
            comprobar(hp.valorSuma(e) == p + i, "PBD_8_SUMA = pares + impares");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PARES_8).applyAsInt(e.bitboard()) == p,
                    "Funcion PARES_8 opera sobre bitboard");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.IMPARES_8).applyAsInt(e.bitboard()) == i,
                    "Funcion IMPARES_8 opera sobre bitboard");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8).applyAsInt(e.bitboard()) == Math.max(p, i),
                    "Funcion PBD_8 opera sobre bitboard");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8_L).applyAsInt(e.bitboard())
                            == Math.max(Math.max(p, i), l),
                    "Funcion PBD_8_L opera sobre bitboard");
            comprobar(hp.funcion(HeuristicasPBD.Tipo.PBD_8_SUMA).applyAsInt(e.bitboard()) == p + i,
                    "Funcion PBD_8_SUMA opera sobre bitboard");
        }

        System.out.println("\n=== BUSQUEDA ===");
        Busqueda voraz = new Busqueda(prueba5, Busqueda.Estrategia.VORAZ, 20,
                1_000_000, Heuristicas::heuristicaManhattanToroidal);
        Nodo solucionVoraz = voraz.buscar();
        comprobar(solucionVoraz != null && solucionVoraz.estado().esResuelto(),
                "VORAZ resuelve el estado oficial de profundidad 5");

        Busqueda aEstrella = new Busqueda(prueba5, Busqueda.Estrategia.A_ESTRELLA, 20,
                1_000_000, Heuristicas::heuristicaManhattanAdmisible);
        Nodo solucionA = aEstrella.buscar();
        comprobar(solucionA != null && solucionA.estado().esResuelto(),
                "A* admisible resuelve el estado oficial de profundidad 5");
        comprobar(solucionA.profundidad() == 5,
                "A* admisible encuentra el optimo de profundidad 5");

        Busqueda aEstrellaPbd = new Busqueda(prueba9, Busqueda.Estrategia.A_ESTRELLA, 20,
                2_000_000, hp.funcion(HeuristicasPBD.Tipo.PBD_8_L));
        Nodo solucionPbd = aEstrellaPbd.buscar();
        comprobar(solucionPbd != null && solucionPbd.estado().esResuelto(),
                "A* con PBD_8_L resuelve el estado oficial de profundidad 9");
        comprobar(solucionPbd.profundidad() == 9,
                "A* con PBD_8_L encuentra el optimo de profundidad 9");

        System.out.println("\nPruebas superadas: " + correctas);
    }
}
