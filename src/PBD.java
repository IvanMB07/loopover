import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** PBD (Pattern Database) con índice denso de Lehmer. */
public final class PBD {
    public static final int TAMANNO = 32_432_400;
    static final long MASCARA_UNOS = 0x1111111111111111L;
    static final long MASCARA_TOPS = 0x8888888888888888L;

    private final byte[] datos;
    private final int[] piezas;
    private final int[] resto;
    private final int[] coefs;
    private final int minimo;

    public static PBD desdeRecurso(String nombreRecurso, int minimo) throws IOException {
        if (minimo != 0 && minimo != 1)
            throw new IllegalArgumentException("El minimo debe ser 0 o 1");
        int[] patron = new int[8];
        for (int i = 0; i < patron.length; i++) patron[i] = minimo + 2 * i;
        return desdeRecurso(nombreRecurso, patron);
    }

    public static PBD desdeRecurso(String nombreRecurso, int[] piezas) throws IOException {
        if (nombreRecurso == null) throw new IllegalArgumentException("Recurso nulo");
        try (InputStream in = PBD.class.getResourceAsStream(nombreRecurso)) {
            if (in == null) throw new IOException("No existe el recurso PBD: " + nombreRecurso);
            return new PBD(in.readAllBytes(), piezas);
        }
    }

    public int tamanno() { return datos.length; }
    public int[] piezas() { return piezas.clone(); }

    private PBD(byte[] completo, int[] patron) throws IOException {
        if (completo == null || patron == null) throw new IllegalArgumentException("Datos o patrón nulos");
        if (patron.length < 2 || patron.length > 10)
            throw new IllegalArgumentException("El patrón debe tener entre 2 y 10 piezas");
        this.piezas = patron.clone();
        Arrays.sort(this.piezas);
        for (int i = 0; i < this.piezas.length; i++) {
            if (this.piezas[i] < 0 || this.piezas[i] > 15)
                throw new IllegalArgumentException("Pieza fuera de rango: " + this.piezas[i]);
            if (i > 0 && this.piezas[i] == this.piezas[i - 1])
                throw new IllegalArgumentException("Pieza repetida: " + this.piezas[i]);
        }
        this.minimo = this.piezas[0];
        int esperado = permutaciones(15, this.piezas.length - 1);
        if (completo.length != esperado + 4)
            throw new IOException("Longitud PBD incorrecta: " + completo.length + ", esperada " + (esperado + 4));
        long cabecera = (completo[0] & 0xFFL) | ((completo[1] & 0xFFL) << 8)
                | ((completo[2] & 0xFFL) << 16) | ((completo[3] & 0xFFL) << 24);
        if (cabecera != esperado)
            throw new IOException("Cabecera PBD incorrecta: " + cabecera + ", esperada " + esperado);
        this.datos = Arrays.copyOfRange(completo, 4, completo.length);
        this.resto = Arrays.copyOfRange(this.piezas, 1, this.piezas.length);
        this.coefs = new int[resto.length];
        for (int i = 0; i < coefs.length; i++)
            coefs[i] = permutaciones(14 - i, resto.length - 1 - i);
    }

    private static int permutaciones(int n, int k) {
        int resultado = 1;
        for (int i = 0; i < k; i++) resultado *= n - i;
        return resultado;
    }

    public int valor(long tablero) {
        int indice = calcularIndice(normalizar(tablero));
        return datos[indice] & 0xFF;
    }

    public int valor(Estado estado) { return valor(estado.bitboard()); }

    long normalizar(long estado) {
        int casilla = localizarPieza(estado, minimo);
        int dr = (minimo / 4 - casilla / 4 + 4) % 4;
        int dc = (minimo % 4 - casilla % 4 + 4) % 4;
        return trasladar(estado, dr, dc);
    }

    private static long trasladar(long estado, int dr, int dc) {
        for (int i = 0; i < dr; i++) estado = rotarColumna(estado, true);
        for (int i = 0; i < dc; i++) estado = rotarFila(estado, true);
        return estado;
    }

    private static long rotarFila(long estado, boolean derecha) {
        long resultado = 0L;
        for (int i = 0; i < 16; i++) {
            int ficha = ficha(estado, i);
            int fila = i / 4, col = i % 4;
            int nuevaCol = (col + (derecha ? 1 : 3)) % 4;
            resultado |= (long) ficha << (4 * (fila * 4 + nuevaCol));
        }
        return resultado;
    }

    private static long rotarColumna(long estado, boolean abajo) {
        long resultado = 0L;
        for (int i = 0; i < 16; i++) {
            int ficha = ficha(estado, i);
            int fila = i / 4, col = i % 4;
            int nuevaFila = (fila + (abajo ? 1 : 3)) % 4;
            resultado |= (long) ficha << (4 * (nuevaFila * 4 + col));
        }
        return resultado;
    }

    static int localizarPieza(long estado, int valor) {
        if (valor < 0 || valor > 15) throw new IllegalArgumentException("Ficha fuera de rango: " + valor);
        long y = estado ^ (MASCARA_UNOS * valor);
        long anySet = (y | (y << 1) | (y << 2) | (y << 3)) & MASCARA_TOPS;
        long ceros = (~anySet) & MASCARA_TOPS;
        if (ceros == 0) throw new IllegalArgumentException("No se encuentra la ficha " + valor);
        return Long.numberOfTrailingZeros(ceros) / 4;
    }

    private int rangoLibre(int celda) {
        return celda < minimo ? celda : celda - 1;
    }

    int calcularIndice(long estado) {
        int indice = 0;
        int usadas = 0;
        for (int i = 0; i < resto.length; i++) {
            int celda = localizarPieza(estado, resto[i]);
            int ocupadasMenores = Integer.bitCount(usadas & ((1 << celda) - 1));
            int rango = rangoLibre(celda) - ocupadasMenores;
            indice += rango * coefs[i];
            usadas |= 1 << celda;
        }
        return indice;
    }

    private static int ficha(long estado, int casilla) {
        return (int) ((estado >>> (4 * casilla)) & 0xF);
    }
}