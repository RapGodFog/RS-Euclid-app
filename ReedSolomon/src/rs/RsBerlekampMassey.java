package rs;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;

import java.util.List;

/** Поиск многочлена локаторов ошибок Λ(X) по синдромам (алгоритм Берлекэмпа–Мэсси). */
public final class RsBerlekampMassey {

    private RsBerlekampMassey() {
    }

    /**
     * Минимальный многочлен связи по S_0 … S_{N−1}; для RS совпадает с Λ(X)
     * (с точностью до умножения на константу).
     */
    public static RsPoly findLocator(Gf5Pow7Field field, List<Gf5Pow7Element> syndromes) {
        int n = syndromes.size();
        RsPoly c = new RsPoly(field, Gf5Pow7Element.one());
        RsPoly b = new RsPoly(field, Gf5Pow7Element.one());
        int l = 0;
        int mShift = 1;
        Gf5Pow7Element bDiscrep = Gf5Pow7Element.one();

        for (int nIdx = 0; nIdx < n; nIdx++) {
            Gf5Pow7Element d = syndromes.get(nIdx);
            for (int i = 1; i <= c.degree(); i++) {
                if (nIdx - i >= 0) {
                    d = field.add(d, field.mul(c.get(i), syndromes.get(nIdx - i)));
                }
            }
            if (field.isZero(d)) {
                mShift++;
            } else if (2 * l <= nIdx) {
                RsPoly t = c;
                Gf5Pow7Element scale = field.mul(d, field.inv(bDiscrep));
                c = c.sub(b.scalarMul(scale).shift(mShift));
                l = nIdx + 1 - l;
                b = t;
                bDiscrep = d;
                mShift = 1;
            } else {
                Gf5Pow7Element scale = field.mul(d, field.inv(bDiscrep));
                c = c.sub(b.scalarMul(scale).shift(mShift));
                mShift++;
            }
        }
        return c;
    }
}
