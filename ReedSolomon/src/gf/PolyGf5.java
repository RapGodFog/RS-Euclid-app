package gf;

import java.util.Arrays;

/**
 * Многочлен над GF(5): коэффициенты от младшей степени [c0, c1, ...].
 */
public class PolyGf5 {
    private int[] coeff;

    public PolyGf5(int... c) {
        if (c.length == 0) {
            coeff = new int[]{0};
        } else {
            coeff = trim(Arrays.copyOf(c, c.length));
        }
    }

    public static PolyGf5 zero() {
        return new PolyGf5(0);
    }

    public static PolyGf5 one() {
        return new PolyGf5(1);
    }

    private static int[] trim(int[] a) {
        int d = a.length - 1;
        while (d > 0 && a[d] == 0) {
            d--;
        }
        return Arrays.copyOf(a, d + 1);
    }

    public int degree() {
        return coeff.length - 1;
    }

    public int get(int i) {
        return i < coeff.length ? coeff[i] : 0;
    }

    public PolyGf5 add(PolyGf5 other) {
        int n = Math.max(coeff.length, other.coeff.length);
        int[] r = new int[n];
        for (int i = 0; i < n; i++) {
            r[i] = Gf5.add(get(i), other.get(i));
        }
        return new PolyGf5(r);
    }

    public PolyGf5 sub(PolyGf5 other) {
        int n = Math.max(coeff.length, other.coeff.length);
        int[] r = new int[n];
        for (int i = 0; i < n; i++) {
            r[i] = Gf5.sub(get(i), other.get(i));
        }
        return new PolyGf5(r);
    }

    public PolyGf5 mul(PolyGf5 other) {
        int[] r = new int[coeff.length + other.coeff.length - 1];
        for (int i = 0; i < coeff.length; i++) {
            for (int j = 0; j < other.coeff.length; j++) {
                r[i + j] = Gf5.add(r[i + j], Gf5.mul(coeff[i], other.coeff[j]));
            }
        }
        return new PolyGf5(r);
    }

    /** Остаток this mod mod (mod — монический многочлен). */
    public PolyGf5 mod(PolyGf5 mod) {
        PolyGf5 a = this;
        int md = mod.degree();
        if (md < 0) {
            throw new ArithmeticException("деление на ноль");
        }
        int[] buf = new int[Math.max(a.coeff.length, md + 1)];
        System.arraycopy(a.coeff, 0, buf, 0, a.coeff.length);
        for (int k = buf.length - 1; k >= md; k--) {
            if (buf[k] == 0) {
                continue;
            }
            int factor = Gf5.div(buf[k], mod.get(md));
            for (int j = 0; j <= md; j++) {
                buf[k - md + j] = Gf5.sub(buf[k - md + j], Gf5.mul(factor, mod.get(j)));
            }
        }
        return new PolyGf5(Arrays.copyOf(buf, md));
    }

    public PolyGf5 divExact(PolyGf5 b) {
        // Частное q: a = q*b (предполагаем точное деление)
        PolyGf5 a = this;
        int bd = b.degree();
        int ad = a.degree();
        if (bd < 0) {
            throw new ArithmeticException("деление на ноль");
        }
        int[] num = Arrays.copyOf(a.coeff, ad + 1);
        int[] q = new int[ad - bd + 1];
        for (int k = ad; k >= bd; k--) {
            if (num[k] == 0) {
                continue;
            }
            int factor = Gf5.div(num[k], b.get(bd));
            q[k - bd] = factor;
            for (int j = 0; j <= bd; j++) {
                num[k - bd + j] = Gf5.sub(num[k - bd + j], Gf5.mul(factor, b.get(j)));
            }
        }
        for (int v : num) {
            if (v != 0) {
                throw new ArithmeticException("деление нецелое");
            }
        }
        return new PolyGf5(q);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int i = degree(); i >= 0; i--) {
            int c = get(i);
            if (c == 0 && i > 0) {
                continue;
            }
            if (sb.length() > 0 && c != 0) {
                sb.append(" + ");
            }
            if (i == 0) {
                sb.append(c);
            } else if (c == 1) {
                sb.append(i == 1 ? "z" : "z^" + i);
            } else {
                sb.append(c).append("*z^").append(i);
            }
        }
        if (sb.length() == 0) {
            return "0";
        }
        return sb.toString();
    }
}
