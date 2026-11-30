import java.io.IOException;
import java.util.function.LongToIntFunction;

/** Heurísticas basadas en las PBD de pares, impares y patrón en L. */
public final class HeuristicasPBD {
    public static final String RECURSO_PARES = "/pdb8.dat";
    public static final String RECURSO_IMPARES = "/pdb8_impares.dat";
    public static final String RECURSO_L = "/pdbL.dat";
    public static final int[] PIEZAS_L = {0, 1, 2, 3, 4, 8, 12};

    public enum Tipo { PARES_8, IMPARES_8, PBD_8, PBD_8_SUMA, PBD_8_L }

    private final PBD pares;
    private final PBD impares;
    private final PBD l;

    public HeuristicasPBD() throws IOException {
        pares = PBD.desdeRecurso(RECURSO_PARES, 0);
        impares = PBD.desdeRecurso(RECURSO_IMPARES, 1);
        l = PBD.desdeRecurso(RECURSO_L, PIEZAS_L);
    }

    public LongToIntFunction funcion(Tipo tipo) {
        if (tipo == null) throw new IllegalArgumentException("Tipo heurístico nulo");
        return switch (tipo) {
            case PARES_8 -> pares::valor;
            case IMPARES_8 -> impares::valor;
            case PBD_8 -> b -> Math.max(pares.valor(b), impares.valor(b));
            case PBD_8_SUMA -> b -> pares.valor(b) + impares.valor(b);
            case PBD_8_L -> b -> Math.max(Math.max(pares.valor(b), impares.valor(b)), l.valor(b));
        };
    }

    public int valorPares(Estado estado) { return pares.valor(estado); }
    public int valorImpares(Estado estado) { return impares.valor(estado); }
    public int valorL(Estado estado) { return l.valor(estado); }
    public int valorMaximo(Estado estado) { return Math.max(valorPares(estado), valorImpares(estado)); }
    public int valorMaximoConL(Estado estado) { return Math.max(valorMaximo(estado), valorL(estado)); }
    public int valorSuma(Estado estado) { return valorPares(estado) + valorImpares(estado); }
}