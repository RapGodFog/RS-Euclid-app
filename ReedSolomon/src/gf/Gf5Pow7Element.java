package gf;

import java.util.Arrays;

/**
 * Элемент поля GF(5^7) как многочлен степени &lt; 7 над GF(5) по модулю f(z),
 * f — неприводимый степени 7 (монический).
 */
public final class Gf5Pow7Element {
    /** 7 коэффициентов: a0 + a1*z + ... + a6*z^6 */
    private final int[] a;

    public Gf5Pow7Element(int[] coeffs) {
        if (coeffs.length != 7) {
            throw new IllegalArgumentException("нужно ровно 7 коэффициентов");
        }
        this.a = new int[7];
        for (int i = 0; i < 7; i++) {
            int v = coeffs[i] % 5;
            if (v < 0) {
                v += 5;
            }
            this.a[i] = v;
        }
    }

    public static Gf5Pow7Element zero() {
        return new Gf5Pow7Element(new int[7]);
    }

    public static Gf5Pow7Element one() {
        int[] c = new int[7];
        c[0] = 1;
        return new Gf5Pow7Element(c);
    }

    /** Класс неизвестной z mod f(z): [0,1,0,0,0,0,0]. */
    public static Gf5Pow7Element zVar() {
        int[] c = new int[7];
        c[1] = 1;
        return new Gf5Pow7Element(c);
    }

    public int getCoeff(int i) {
        return a[i];
    }

    public Gf5Pow7Element add(Gf5Pow7Element o) {
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            r[i] = Gf5.add(a[i], o.a[i]);
        }
        return new Gf5Pow7Element(r);
    }

    public Gf5Pow7Element sub(Gf5Pow7Element o) {
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            r[i] = Gf5.sub(a[i], o.a[i]);
        }
        return new Gf5Pow7Element(r);
    }

    public Gf5Pow7Element neg() {
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            r[i] = Gf5.sub(0, a[i]);
        }
        return new Gf5Pow7Element(r);
    }

    public Gf5Pow7Element mulScalar(int s) {
        int[] r = new int[7];
        for (int i = 0; i < 7; i++) {
            r[i] = Gf5.mul(a[i], s);
        }
        return new Gf5Pow7Element(r);
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Gf5Pow7Element)) {
            return false;
        }
        return Arrays.equals(a, ((Gf5Pow7Element) obj).a);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(a);
    }

    /** Вектор [a0,…,a6] — коэффициенты при базисе 1, z, …, z^6 (mod f(z)). */
    public String toCoeffString() {
        StringBuilder sb = new StringBuilder();
        sb.append('[');
        for (int i = 0; i < 7; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(a[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    public String toStringAlpha() {
        return toCoeffString();
    }

    int[] raw() {
        return Arrays.copyOf(a, 7);
    }
}
