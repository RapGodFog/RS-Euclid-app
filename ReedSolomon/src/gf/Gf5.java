package gf;

/**
 * Арифметика в поле GF(5) = {0,1,2,3,4}.
 */
public final class Gf5 {
    private Gf5() {
    }

    public static int add(int a, int b) {
        return (a + b) % 5;
    }

    public static int sub(int a, int b) {
        return (a - b + 5) % 5;
    }

    public static int mul(int a, int b) {
        return (a * b) % 5;
    }

    /** a / b при b != 0 (в GF(5) деление = умножение на обратный). */
    public static int div(int a, int b) {
        return mul(a, inv(b));
    }

    public static int inv(int a) {
        if (a == 0) {
            throw new ArithmeticException("0 не имеет обратного в GF(5)");
        }
        // a^4 = 1 для ненулевого a в GF(5)
        for (int x = 1; x < 5; x++) {
            if (mul(a, x) == 1) {
                return x;
            }
        }
        throw new IllegalStateException("не найден обратный");
    }

    public static int pow(int a, int e) {
        int r = 1;
        int b = a;
        while (e > 0) {
            if ((e & 1) == 1) {
                r = mul(r, b);
            }
            b = mul(b, b);
            e >>>= 1;
        }
        return r;
    }
}
