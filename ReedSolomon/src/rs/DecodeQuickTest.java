package rs;

import gf.Gf5Pow7Element;
import gf.Gf5Pow7Field;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class DecodeQuickTest {
    public static void main(String[] args) {
        Gf5Pow7Field f = new Gf5Pow7Field(Gf5Pow7Field.defaultModulus());
        Gf5Pow7Element al = f.primitiveAlpha();
        testOneError(f, al, 1, 2);
        testOneError(f, al, 1, 11);
        testTwoErrors(f, al, 1, 2);
        System.out.println("OK");
    }

    private static void testOneError(Gf5Pow7Field f, Gf5Pow7Element al, int j0, int t) {
        RsEncoder enc = new RsEncoder(f, al, j0, t);
        List<Gf5Pow7Element> info = randomInfo(f, 4);
        RsPoly c = enc.encodeMultiply(info);
        int n = info.size() + 2 * t;
        List<Gf5Pow7Element> rL = coeffs(c, n);
        int pos = 1;
        Gf5Pow7Element err = new Gf5Pow7Element(new int[]{3, 0, 0, 0, 0, 0, 0});
        rL.set(pos, f.add(rL.get(pos), err));
        assertDecode(f, al, j0, t, enc, info, rL, n, "1 err t=" + t);
    }

    private static void testTwoErrors(Gf5Pow7Field f, Gf5Pow7Element al, int j0, int t) {
        RsEncoder enc = new RsEncoder(f, al, j0, t);
        List<Gf5Pow7Element> info = randomInfo(f, 4);
        RsPoly c = enc.encodeMultiply(info);
        int n = info.size() + 2 * t;
        List<Gf5Pow7Element> rL = coeffs(c, n);
        rL.set(0, f.add(rL.get(0), new Gf5Pow7Element(new int[]{1, 0, 0, 0, 0, 0, 0})));
        rL.set(3, f.add(rL.get(3), new Gf5Pow7Element(new int[]{2, 0, 0, 0, 0, 0, 0})));
        assertDecode(f, al, j0, t, enc, info, rL, n, "2 err t=" + t);
    }

    private static void assertDecode(
            Gf5Pow7Field f,
            Gf5Pow7Element al,
            int j0,
            int t,
            RsEncoder enc,
            List<Gf5Pow7Element> info,
            List<Gf5Pow7Element> rL,
            int n,
            String label) {
        RsPoly r = new RsPoly(f, rL, false);
        var d = RsEuclideanDecoder.decode(f, al, j0, t, enc.generatorPoly(), r, n, f.orderGroup());
        if (d.recoveredMessage == null) {
            throw new AssertionError(label + ": decode failed\n" + d.verificationNote);
        }
        RsPoly expected = new RsPoly(f, new ArrayList<>(info), false);
        if (!polyCoeffsEqual(f, expected, d.recoveredMessage, info.size())) {
            throw new AssertionError(label + ": i' != i");
        }
    }

    private static boolean polyCoeffsEqual(Gf5Pow7Field f, RsPoly a, RsPoly b, int k) {
        for (int i = 0; i < k; i++) {
            if (!a.get(i).equals(b.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static List<Gf5Pow7Element> coeffs(RsPoly c, int n) {
        List<Gf5Pow7Element> rL = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            rL.add(c.get(i));
        }
        return rL;
    }

    private static List<Gf5Pow7Element> randomInfo(Gf5Pow7Field f, int k) {
        Random rnd = new Random(42);
        List<Gf5Pow7Element> info = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            int[] c = new int[7];
            c[0] = rnd.nextInt(5);
            if (c[0] != 0) {
                info.add(new Gf5Pow7Element(c));
            } else {
                info.add(Gf5Pow7Element.zero());
            }
        }
        return info;
    }
}
