package rs;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;

import java.util.ArrayList;
import java.util.List;

/**
 * Кодер Рида–Соломона над GF(5^7): g(X) = ∏ (X − α^{j0+i}), кодирование c(X) = g(X)·i(X).
 */
public class RsEncoder {
    private final Gf5Pow7Field field;
    private final Gf5Pow7Element alpha;
    private final int j0;
    private final int t;

    public RsEncoder(Gf5Pow7Field field, Gf5Pow7Element alpha, int j0, int t) {
        this.field = field;
        this.alpha = alpha;
        this.j0 = j0;
        this.t = t;
        if (t <= 0) {
            throw new IllegalArgumentException("t должно быть > 0");
        }
    }

    public int getParityLength() {
        return 2 * t;
    }

    public int getJ0() {
        return j0;
    }

    public int getT() {
        return t;
    }

    /**
     * Порождающий многочлен g(X) степени 2t (монический).
     * Сомножитель (X − β) задаём как [−β, 1] по коэффициентам.
     */
    public RsPoly generatorPoly() {
        RsPoly g = new RsPoly(field, Gf5Pow7Element.one());
        for (int i = 0; i < 2 * t; i++) {
            long exp = (long) j0 + i;
            Gf5Pow7Element root = field.pow(alpha, exp);
            Gf5Pow7Element neg = root.neg();
            RsPoly linear = new RsPoly(field, neg, Gf5Pow7Element.one());
            g = g.mul(linear);
        }
        return g;
    }

    /**
     * Тот же g(X), но записанный как произведение линейных множителей (без раскрытия скобок).
     * Корни: α^{j0}, α^{j0+1}, …, α^{j0+2t−1}, где α — выбранный в конструкторе элемент.
     */
    public String generatorAsProductString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 2 * t; i++) {
            if (i > 0) {
                sb.append(" · ");
            }
            long exp = (long) j0 + i;
            sb.append("(X - α^").append(exp).append(")");
        }
        return sb.toString();
    }

    /**
     * Кодирование по учебной формуле: c(X) = g(X) · i(X),
     * где i(X) — информационный многочлен (коэффициенты — строки ввода).
     */
    public RsPoly encodeMultiply(List<Gf5Pow7Element> infoSymbols) {
        RsPoly gx = generatorPoly();
        RsPoly ix = new RsPoly(field, new ArrayList<>(infoSymbols), false);
        return gx.mul(ix);
    }
}
