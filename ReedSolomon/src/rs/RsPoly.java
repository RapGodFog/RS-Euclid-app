package rs;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Многочлен над GF(5^7) по переменной X (коэффициенты снизу вверх).
 */
public class RsPoly {
    private final Gf5Pow7Field field;
    private final List<Gf5Pow7Element> coeff;

    public RsPoly(Gf5Pow7Field field, List<Gf5Pow7Element> coeff) {
        this(field, coeff, true);
    }

    /**
     * @param trimTrailing если true — убираем старшие нулевые коэффициенты (канонический вид многочлена);
     *                     для i(X) из k символов (в т.ч. с нулями на конце) передавайте false.
     */
    public RsPoly(Gf5Pow7Field field, List<Gf5Pow7Element> coeff, boolean trimTrailing) {
        this.field = field;
        this.coeff = new ArrayList<>(coeff);
        if (trimTrailing) {
            trim();
        }
    }

    public RsPoly(Gf5Pow7Field field, Gf5Pow7Element... c) {
        this.field = field;
        this.coeff = new ArrayList<>();
        Collections.addAll(this.coeff, c);
        trim();
    }

    private void trim() {
        int d = coeff.size() - 1;
        while (d > 0 && field.isZero(coeff.get(d))) {
            d--;
        }
        while (coeff.size() > d + 1) {
            coeff.remove(coeff.size() - 1);
        }
    }

    public int degree() {
        return coeff.isEmpty() ? -1 : coeff.size() - 1;
    }

    public boolean isZeroPoly() {
        for (Gf5Pow7Element c : coeff) {
            if (!field.isZero(c)) {
                return false;
            }
        }
        return true;
    }

    public Gf5Pow7Element get(int i) {
        return i < coeff.size() ? coeff.get(i) : Gf5Pow7Element.zero();
    }

    public RsPoly add(RsPoly other) {
        int n = Math.max(coeff.size(), other.coeff.size());
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            r.add(field.add(get(i), other.get(i)));
        }
        return new RsPoly(field, r);
    }

    public RsPoly sub(RsPoly other) {
        return sub(other, true);
    }

    public RsPoly sub(RsPoly other, boolean trimTrailing) {
        int n = Math.max(coeff.size(), other.coeff.size());
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            r.add(field.sub(get(i), other.get(i)));
        }
        return new RsPoly(field, r, trimTrailing);
    }

    public RsPoly mul(RsPoly other) {
        int da = degree();
        int db = other.degree();
        if (da < 0 || db < 0) {
            return new RsPoly(field, Gf5Pow7Element.zero());
        }
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (int k = 0; k <= da + db; k++) {
            r.add(Gf5Pow7Element.zero());
        }
        for (int i = 0; i <= da; i++) {
            for (int j = 0; j <= db; j++) {
                Gf5Pow7Element t = field.mul(get(i), other.get(j));
                r.set(i + j, field.add(r.get(i + j), t));
            }
        }
        return new RsPoly(field, r);
    }

    /** this * X^shift */
    public RsPoly shift(int shift) {
        if (shift < 0) {
            throw new IllegalArgumentException("shift >= 0");
        }
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (int i = 0; i < shift; i++) {
            r.add(Gf5Pow7Element.zero());
        }
        r.addAll(coeff);
        return new RsPoly(field, r, false);
    }

    /** Остаток this mod g (g — монический). */
    public RsPoly mod(RsPoly g) {
        if (g.degree() < 0) {
            throw new ArithmeticException("деление на ноль");
        }
        List<Gf5Pow7Element> buf = new ArrayList<>();
        for (int i = 0; i < coeff.size(); i++) {
            buf.add(coeff.get(i));
        }
        int md = g.degree();
        while (buf.size() <= md) {
            buf.add(Gf5Pow7Element.zero());
        }
        for (int k = buf.size() - 1; k >= md; k--) {
            if (field.isZero(buf.get(k))) {
                continue;
            }
            Gf5Pow7Element factor = field.div(buf.get(k), g.get(md));
            for (int j = 0; j <= md; j++) {
                Gf5Pow7Element t = field.mul(factor, g.get(j));
                int idx = k - md + j;
                buf.set(idx, field.sub(buf.get(idx), t));
            }
        }
        List<Gf5Pow7Element> rem = new ArrayList<>();
        for (int i = 0; i < md; i++) {
            rem.add(buf.get(i));
        }
        return new RsPoly(field, rem, true);
    }

    public Gf5Pow7Field getField() {
        return field;
    }

    public String toPrettyString() {
        StringBuilder sb = new StringBuilder();
        int d = degree();
        for (int i = d; i >= 0; i--) {
            if (field.isZero(get(i))) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(" + ");
            }
            Gf5Pow7Element c = get(i);
            if (i == 0) {
                sb.append("(").append(c.toCoeffString()).append(")");
            } else if (field.isOne(c)) {
                sb.append(i == 1 ? "X" : "X^" + i);
            } else {
                sb.append("(").append(c.toCoeffString()).append(")*X^").append(i);
            }
        }
        if (sb.length() == 0) {
            return "0";
        }
        return sb.toString();
    }

    /** Все k коэффициентов при X^0 … X^{k−1}, в т.ч. нулевые (для отображения i(X)). */
    public String toPrettyStringFixedLength(int k) {
        if (k <= 0) {
            return "0";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < k; i++) {
            if (i > 0) {
                sb.append(" + ");
            }
            Gf5Pow7Element c = get(i);
            sb.append("(").append(c.toCoeffString()).append(")");
            if (i > 0) {
                sb.append("*X^").append(i);
            }
        }
        return sb.toString();
    }

    public Gf5Pow7Element eval(Gf5Pow7Element x) {
        int d = degree();
        if (d < 0) {
            return Gf5Pow7Element.zero();
        }
        Gf5Pow7Element acc = get(d);
        for (int i = d - 1; i >= 0; i--) {
            acc = field.add(field.mul(acc, x), get(i));
        }
        return acc;
    }

    public RsPoly scalarMul(Gf5Pow7Element s) {
        if (field.isZero(s)) {
            return new RsPoly(field, Gf5Pow7Element.zero());
        }
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (Gf5Pow7Element c : coeff) {
            r.add(field.mul(c, s));
        }
        return new RsPoly(field, r);
    }

    public RsPoly formalDerivative() {
        int d = degree();
        if (d < 0) {
            return new RsPoly(field, Gf5Pow7Element.zero());
        }
        List<Gf5Pow7Element> r = new ArrayList<>();
        for (int k = 0; k < d; k++) {
            Gf5Pow7Element scale = field.intEmbed(k + 1);
            r.add(field.mul(scale, get(k + 1)));
        }
        return new RsPoly(field, r);
    }

    public RsPoly[] divMod(RsPoly den) {
        int db = den.degree();
        if (db < 0) {
            throw new ArithmeticException("деление на ноль");
        }
        int da = degree();
        if (da < db) {
            return new RsPoly[]{new RsPoly(field, Gf5Pow7Element.zero()), this};
        }
        List<Gf5Pow7Element> buf = new ArrayList<>();
        for (int i = 0; i <= da; i++) {
            buf.add(coeff.get(i));
        }
        int dq = da - db;
        List<Gf5Pow7Element> qList = new ArrayList<>();
        for (int i = 0; i <= dq; i++) {
            qList.add(Gf5Pow7Element.zero());
        }
        for (int k = da; k >= db; k--) {
            if (field.isZero(buf.get(k))) {
                continue;
            }
            Gf5Pow7Element factor = field.div(buf.get(k), den.get(db));
            qList.set(k - db, factor);
            for (int j = 0; j <= db; j++) {
                int idx = k - db + j;
                buf.set(idx, field.sub(buf.get(idx), field.mul(factor, den.get(j))));
            }
        }
        List<Gf5Pow7Element> rem = new ArrayList<>();
        for (int i = 0; i < db; i++) {
            rem.add(buf.get(i));
        }
        return new RsPoly[]{new RsPoly(field, qList), new RsPoly(field, rem)};
    }

    public RsPoly exactDivBy(RsPoly g) {
        RsPoly[] qr = divMod(g);
        if (!qr[1].isZeroPoly()) {
            return null;
        }
        return qr[0];
    }
}
