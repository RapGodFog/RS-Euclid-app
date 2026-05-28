package gf;

import java.util.Arrays;

/**
 * Поле GF(5^7) = GF(5)[z] / (f(z)), f — монический неприводимый степени 7.
 */
public class Gf5Pow7Field {
    private final PolyGf5 modulus;

    public Gf5Pow7Field(PolyGf5 modulus) {
        if (modulus.degree() != 7) {
            throw new IllegalArgumentException("степень модуля должна быть 7");
        }
        if (modulus.get(7) != 1) {
            throw new IllegalArgumentException("модуль должен быть моническим (коэфф. при z^7 = 1)");
        }
        this.modulus = modulus;
    }

    /** Стандартный примитивный многочлен степени 7 над GF(5): z^7 + z^2 + 2. */
    public static PolyGf5 defaultModulus() {
        return new PolyGf5(2, 0, 1, 0, 0, 0, 0, 1);
    }

    public PolyGf5 getModulus() {
        return modulus;
    }

    public Gf5Pow7Element add(Gf5Pow7Element x, Gf5Pow7Element y) {
        return x.add(y);
    }

    public Gf5Pow7Element sub(Gf5Pow7Element x, Gf5Pow7Element y) {
        return x.sub(y);
    }

    public Gf5Pow7Element mul(Gf5Pow7Element x, Gf5Pow7Element y) {
        int[] p = new int[13];
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 7; j++) {
                p[i + j] = Gf5.add(p[i + j], Gf5.mul(x.getCoeff(i), y.getCoeff(j)));
            }
        }
        PolyGf5 prod = new PolyGf5(p);
        PolyGf5 rem = prod.mod(modulus);
        int[] c = new int[7];
        for (int i = 0; i < 7; i++) {
            c[i] = rem.get(i);
        }
        return new Gf5Pow7Element(c);
    }

    public Gf5Pow7Element pow(Gf5Pow7Element base, long exp) {
        Gf5Pow7Element r = Gf5Pow7Element.one();
        Gf5Pow7Element b = base;
        long e = exp;
        while (e > 0) {
            if ((e & 1L) == 1L) {
                r = mul(r, b);
            }
            b = mul(b, b);
            e >>>= 1;
        }
        return r;
    }

    /**
     * Обратный по умножению: ищем t такое, что t·a ≡ 1 (mod f),
     * где f — модуль поля (расширенный алгоритм Евклида).
     */
    public Gf5Pow7Element inv(Gf5Pow7Element x) {
        if (isZero(x)) {
            throw new ArithmeticException("обратного у нуля нет");
        }
        PolyGf5 a = toPoly(x);
        PolyGf5 r0 = modulus;
        PolyGf5 r1 = a;
        PolyGf5 s0 = PolyGf5.one();
        PolyGf5 s1 = PolyGf5.zero();
        PolyGf5 t0 = PolyGf5.zero();
        PolyGf5 t1 = PolyGf5.one();
        while (!isPolyZero(r1)) {
            PolyGf5[] qr = polyDivMod(r0, r1);
            PolyGf5 q = qr[0];
            PolyGf5 r2 = qr[1];
            PolyGf5 s2 = s0.sub(q.mul(s1));
            PolyGf5 t2 = t0.sub(q.mul(t1));
            r0 = r1;
            r1 = r2;
            s0 = s1;
            s1 = s2;
            t0 = t1;
            t1 = t2;
        }
        if (r0.degree() != 0) {
            throw new ArithmeticException("gcd не константа — модуль неприводим?");
        }
        int lead = r0.get(0);
        PolyGf5 invLead = scalarInvPoly(lead);
        PolyGf5 invA = t0.mul(invLead).mod(modulus);
        return fromPoly(invA);
    }

    public Gf5Pow7Element div(Gf5Pow7Element x, Gf5Pow7Element y) {
        return mul(x, inv(y));
    }

    public boolean isZero(Gf5Pow7Element x) {
        for (int i = 0; i < 7; i++) {
            if (x.getCoeff(i) != 0) {
                return false;
            }
        }
        return true;
    }

    public Gf5Pow7Element fromPoly(PolyGf5 p) {
        p = p.mod(modulus);
        int[] c = new int[7];
        for (int i = 0; i < 7; i++) {
            c[i] = p.get(i);
        }
        return new Gf5Pow7Element(c);
    }

    private PolyGf5 toPoly(Gf5Pow7Element x) {
        int[] c = new int[7];
        for (int i = 0; i < 7; i++) {
            c[i] = x.getCoeff(i);
        }
        return new PolyGf5(c);
    }

    private static boolean isPolyZero(PolyGf5 p) {
        return p.degree() == 0 && p.get(0) == 0;
    }

    /** Деление с остатком: r0 = q*r1 + r2, возвращает [q, r2]. */
    private static PolyGf5[] polyDivMod(PolyGf5 r0, PolyGf5 r1) {
        if (isPolyZero(r1)) {
            throw new ArithmeticException("деление на ноль");
        }
        int d0 = r0.degree();
        int d1 = r1.degree();
        if (d0 < d1) {
            return new PolyGf5[]{PolyGf5.zero(), r0};
        }
        int[] num = new int[d0 + 1];
        for (int i = 0; i <= d0; i++) {
            num[i] = r0.get(i);
        }
        int[] q = new int[d0 - d1 + 1];
        for (int k = d0; k >= d1; k--) {
            if (num[k] == 0) {
                continue;
            }
            int factor = Gf5.div(num[k], r1.get(d1));
            q[k - d1] = factor;
            for (int j = 0; j <= d1; j++) {
                num[k - d1 + j] = Gf5.sub(num[k - d1 + j], Gf5.mul(factor, r1.get(j)));
            }
        }
        PolyGf5 rem;
        if (d1 == 0) {
            rem = PolyGf5.zero();
        } else {
            rem = new PolyGf5(Arrays.copyOf(num, d1));
        }
        return new PolyGf5[]{new PolyGf5(q), rem};
    }

    private static PolyGf5 scalarInvPoly(int c) {
        return new PolyGf5(Gf5.inv(c));
    }

    /** Мультипликативный порядок элемента (делит q−1). */
    public long order(Gf5Pow7Element g) {
        if (isZero(g)) {
            return -1;
        }
        long qm1 = orderGroup();
        long ord = qm1;
        long n = qm1;
        for (long p = 2; p * p <= n; p++) {
            if (n % p != 0) {
                continue;
            }
            while (n % p == 0) {
                n /= p;
            }
            while (ord % p == 0 && isOne(pow(g, ord / p))) {
                ord /= p;
            }
        }
        if (n > 1) {
            long p = n;
            while (ord % p == 0 && isOne(pow(g, ord / p))) {
                ord /= p;
            }
        }
        return ord;
    }

    public long orderGroup() {
        long p = 5;
        for (int i = 1; i < 7; i++) {
            p *= 5;
        }
        return p - 1;
    }

    public boolean isOne(Gf5Pow7Element x) {
        return x.getCoeff(0) == 1
                && x.getCoeff(1) == 0 && x.getCoeff(2) == 0 && x.getCoeff(3) == 0
                && x.getCoeff(4) == 0 && x.getCoeff(5) == 0 && x.getCoeff(6) == 0;
    }

    /** Вложение целого n в GF(5^7) как n·1 (характеристика 5). */
    public Gf5Pow7Element intEmbed(int n) {
        int r = n % 5;
        if (r < 0) {
            r += 5;
        }
        return Gf5Pow7Element.one().mulScalar(r);
    }

    /** base^{exp} при любом целом exp (по модулю порядка группы q−1). */
    public Gf5Pow7Element powSigned(Gf5Pow7Element base, long exp, long groupOrder) {
        if (groupOrder <= 0) {
            throw new IllegalArgumentException("groupOrder > 0");
        }
        long e = exp % groupOrder;
        if (e < 0) {
            e += groupOrder;
        }
        return pow(base, e);
    }

    /** Примитивный элемент α: обычно класс z. */
    public Gf5Pow7Element primitiveAlpha() {
        return Gf5Pow7Element.zVar();
    }
}
