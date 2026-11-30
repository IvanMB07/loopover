import java.util.Arrays;

/**
 * Pruebas locales Tarea 3, sin JUnit ni dependencias adicionales.
 * Ejecutar después de mvn package usando target/loopover.jar en el classpath.
 */
public final class TestsT3Local {
    private static int correctas;
    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
        correctas++;
        System.out.println("[OK] " + mensaje);
    }

    public static void main(String[] args) throws Exception {
        Estado resuelto = new Estado("00010203040506070809101112131415");
        comprobar(Heuristicas.heuristicaManhattanToroidal(resuelto) == 0, "Manhattan toroidal del resuelto = 0");
        comprobar(Heuristicas.heuristicaManhattanAdmisible(resuelto) == 0, "Manhattan admisible del resuelto = 0");
        comprobar(Heuristicas.heuristicaPermutaciones(resuelto) == 0, "Permutaciones del resuelto = 0");

        Estado estadoPrueba = resuelto.aplicar(Estado.ACCIONES[0]);
        System.out.println();
        System.out.println("--- Diagnóstico A* ---");
        System.out.println("Estado de prueba A*: " + estadoPrueba);
        System.out.println("Heurística inicial A*: "
                + Heuristicas.heuristicaManhattanAdmisible(estadoPrueba));
        boolean tieneSucesorResuelto = false;
        for (Sucesor sucesor : estadoPrueba.sucesores()) {
            if (sucesor.estado().esResuelto()) {
                tieneSucesorResuelto = true;
                System.out.println("Acción que vuelve al resuelto: "
                        + Estado.accionComoTexto(sucesor.accion()));
            }
        }
        System.out.println("¿Existe sucesor directo resuelto?: " + tieneSucesorResuelto);
        comprobar(Heuristicas.heuristicaManhattanToroidal(estadoPrueba) > 0, "Manhattan detecta tablero desplazado");
        comprobar(Heuristicas.heuristicaManhattanAdmisible(estadoPrueba) >= 1, "Manhattan admisible detecta tablero desplazado");
        comprobar(Heuristicas.heuristicaManhattanAdmisible(estadoPrueba)
                <= Heuristicas.heuristicaManhattanToroidal(estadoPrueba), "La heurística admisible no supera Manhattan total");

        comprobar(PBD.localizarPieza(resuelto.bitboard(), 0) == 0, "SWAR localiza ficha 0");
        comprobar(PBD.localizarPieza(resuelto.bitboard(), 15) == 15, "SWAR localiza ficha 15");

        PBD pares = PBD.desdeRecurso("/pdb8.dat", 0);
        PBD impares = PBD.desdeRecurso("/pdb8_impares.dat", 1);
        PBD patronL = PBD.desdeRecurso("/pdbL.dat", HeuristicasPBD.PIEZAS_L);
        comprobar(pares.tamanno() == 32_432_400, "Tamaño PBD pares correcto");
        comprobar(impares.tamanno() == 32_432_400, "Tamaño PBD impares correcto");
        comprobar(patronL.tamanno() == 3_603_600, "Tamaño PBD L correcto");
        comprobar(Arrays.equals(patronL.piezas(), new int[]{0,1,2,3,4,8,12}), "Patrón L conservado y ordenado");
        comprobar(pares.valor(resuelto) == 0, "PBD pares devuelve 0 en resuelto");
        comprobar(impares.valor(resuelto) == 0, "PBD impares devuelve 0 en resuelto");
        comprobar(patronL.valor(resuelto) == 0, "PBD L devuelve 0 en resuelto");

        HeuristicasPBD combinadas = new HeuristicasPBD();
        comprobar(combinadas.valorMaximo(resuelto) == 0, "Combinación PBD_8 = 0 en resuelto");
        comprobar(combinadas.valorMaximoConL(resuelto) == 0, "Combinación PBD_8_L = 0 en resuelto");
        comprobar(combinadas.funcion(HeuristicasPBD.Tipo.PBD_8_L).applyAsInt(resuelto.bitboard()) == 0,
                "La función PBD_8_L opera sobre bitboard");

        Busqueda voraz = new Busqueda(estadoPrueba, Busqueda.Estrategia.VORAZ, 20,
                1000, Heuristicas::heuristicaManhattanToroidal);
        Nodo solucionVoraz = voraz.buscar();
        comprobar(solucionVoraz != null && solucionVoraz.estado().esResuelto(), "VORAZ encuentra una solución para un estado alcanzable");

        Busqueda aEstrella = new Busqueda(estadoPrueba, Busqueda.Estrategia.A_ESTRELLA, 20,
                1_000_000, Heuristicas::heuristicaManhattanAdmisible);
        Nodo solucionA = aEstrella.buscar();
        System.out.println("Resultado A*: " + (solucionA == null ? "null" : solucionA.estado()));
        System.out.println("A* nodosExpandidos=" + aEstrella.nodosExpandidos()
                + ", estadosVisitados=" + aEstrella.estadosVisitados()
                + ", tiempoMs=" + aEstrella.tiempoMs()
                + ", limiteVisitados=" + aEstrella.limiteVisitadosAlcanzado());
        comprobar(solucionA != null && solucionA.estado().esResuelto(), "A* admisible encuentra solución para el estado de prueba");
        comprobar(solucionA.profundidad() == 5, "A* devuelve la solución óptima de profundidad 5");

        System.out.println("Pruebas superadas: " + correctas);
    }
}