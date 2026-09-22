package swzzmodeserver.tools;

/**
 * 最小二乘多项式拟合 + R² 计算工具
 * 对应 C# 的 Multiplication.MultiLine 和 FittingFunct/FittingFunctW2
 */
public class FittingUtils {

    /**
     * 用最小二乘法拟合二元多次曲线 y = a0 + a1*x + a2*x^2 + ... + a[dimension]*x^dimension
     * 返回系数 [a0, a1, ..., a[dimension]]
     */
    public static double[] multiLine(double[] arrX, double[] arrY, int length, int dimension) {
        int n = dimension + 1;
        double[][] guass = new double[n][n + 1];
        for (int i = 0; i < n; i++) {
            int j;
            for (j = 0; j < n; j++) {
                guass[i][j] = sumArr(arrX, j + i, length);
            }
            guass[i][j] = sumArr(arrX, i, arrY, 1, length);
        }
        return computGauss(guass, n);
    }

    /** 二次拟合的 R²（决定系数） */
    public static double quadraticR2(double[] x, double[] y) {
        double[] ratio = polyfit(y, x, 2);
        double[] yy = new double[y.length];
        for (int i = 0; i < x.length; i++) {
            yy[i] = ratio[0] + ratio[1] * x[i] + ratio[2] * x[i] * x[i];
        }
        return pearson(y, yy);
    }

    // ================= 内部辅助 =================

    private static double sumArr(double[] arr, int n, int length) {
        double s = 0;
        for (int i = 0; i < length; i++) {
            if (arr[i] != 0 || n != 0) {
                s += Math.pow(arr[i], n);
            } else {
                s += 1;
            }
        }
        return s;
    }

    private static double sumArr(double[] arr1, int n1, double[] arr2, int n2, int length) {
        double s = 0;
        for (int i = 0; i < length; i++) {
            if ((arr1[i] != 0 || n1 != 0) && (arr2[i] != 0 || n2 != 0)) {
                s += Math.pow(arr1[i], n1) * Math.pow(arr2[i], n2);
            } else {
                s += 1;
            }
        }
        return s;
    }

    /** 列主元高斯消元 + 回代求解（Multiplication.ComputGauss） */
    private static double[] computGauss(double[][] guass, int n) {
        double[] x = new double[n];
        for (int j = 0; j < n; j++) {
            double max = 0;
            int k = j;
            for (int i = j; i < n; i++) {
                if (Math.abs(guass[i][j]) > max) {
                    max = guass[i][j];
                    k = i;
                }
            }
            if (k != j) {
                for (int m = j; m < n + 1; m++) {
                    double temp = guass[j][m];
                    guass[j][m] = guass[k][m];
                    guass[k][m] = temp;
                }
            }
            if (max == 0) {
                return x;
            }
            for (int i = j + 1; i < n; i++) {
                double s = guass[i][j];
                for (int m = j; m < n + 1; m++) {
                    guass[i][m] = guass[i][m] - guass[j][m] * s / guass[j][j];
                }
            }
        }
        for (int i = n - 1; i >= 0; i--) {
            double s = 0;
            for (int j = i + 1; j < n; j++) {
                s += guass[i][j] * x[j];
            }
            x[i] = (guass[i][n] - s) / guass[i][i];
        }
        return x;
    }

    private static double[] polyfit(double[] y, double[] x, int order) {
        double[][] guass = getArray(y, x, order);
        return calGuass(guass, order + 1);
    }

    private static double[][] getArray(double[] y, double[] x, int n) {
        double[][] result = new double[n + 1][n + 2];
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= n; j++) {
                result[i][j] = calSum(x, i + j);
            }
            result[i][n + 1] = calMulti(y, x, i);
        }
        return result;
    }

    private static double calSum(double[] input, int order) {
        double result = 0;
        for (double v : input) {
            result += Math.pow(v, order);
        }
        return result;
    }

    private static double calMulti(double[] y, double[] x, int order) {
        double result = 0;
        for (int i = 0; i < x.length; i++) {
            result += Math.pow(x[i], order) * y[i];
        }
        return result;
    }

    /** 列主元高斯消元 + 回代（FittingFunct.Cal_Guass，选最小主元） */
    private static double[] calGuass(double[][] guass, int count) {
        for (int j = 0; j < count; j++) {
            int k = j;
            double min = guass[j][j];
            for (int i = j; i < count; i++) {
                if (Math.abs(guass[i][j]) < min) {
                    min = guass[i][j];
                    k = i;
                }
            }
            if (k != j) {
                for (int x = j; x <= count; x++) {
                    double temp = guass[k][x];
                    guass[k][x] = guass[j][x];
                    guass[j][x] = temp;
                }
            }
            for (int m = j + 1; m < count; m++) {
                double div = guass[m][j] / guass[j][j];
                for (int n = j; n <= count; n++) {
                    guass[m][n] = guass[m][n] - guass[j][n] * div;
                }
            }
        }
        return getValue(guass, count);
    }

    private static double[] getValue(double[][] guass, int count) {
        double[] x = new double[count];
        x[count - 1] = guass[count - 1][count] / guass[count - 1][count - 1];
        for (int i = count - 2; i >= 0; i--) {
            double temp = 0;
            for (int j = i; j < count; j++) {
                temp += x[j] * guass[i][j];
            }
            x[i] = (guass[i][count] - temp) / guass[i][i];
        }
        return x;
    }

    /** Pearson 相关系数的平方 R²（Welford 在线算法） */
    private static double pearson(double[] dataA, double[] dataB) {
        int n = 0;
        double r = 0;
        double meanA = 0, meanB = 0, varA = 0, varB = 0;
        int len = Math.min(dataA.length, dataB.length);
        for (int i = 0; i < len; i++) {
            double currentA = dataA[i];
            double currentB = dataB[i];
            double deltaA = currentA - meanA;
            double scaleDeltaA = deltaA / ++n;
            double deltaB = currentB - meanB;
            double scaleDeltaB = deltaB / n;
            meanA += scaleDeltaA;
            meanB += scaleDeltaB;
            varA += scaleDeltaA * deltaA * (n - 1);
            varB += scaleDeltaB * deltaB * (n - 1);
            r += (deltaA * deltaB * (n - 1)) / n;
        }
        return (r / Math.sqrt(varA * varB)) * (r / Math.sqrt(varA * varB));
    }
}
