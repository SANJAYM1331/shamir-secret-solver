import java.io.FileReader;
import java.math.BigInteger;
import java.util.*;
import org.json.simple.*;
import org.json.simple.parser.JSONParser;

public class shamirsecretsolver {

    // Use a large prime for modulo to keep secret positive
    static final BigInteger P = new BigInteger("100000000000000000003");

    static class Share {
        int x;
        BigInteger y;
        Share(int x, BigInteger y) { this.x = x; this.y = y; }
    }

    // Lagrange interpolation at x=0 with modulo
    public static BigInteger interpolateAtZero(List<Share> shares) {
        BigInteger secret = BigInteger.ZERO;
        int k = shares.size();

        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(shares.get(i).x);
            BigInteger yi = shares.get(i).y;
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;

            for (int j = 0; j < k; j++) {
                if (i != j) {
                    BigInteger xj = BigInteger.valueOf(shares.get(j).x);
                    numerator = numerator.multiply(xj.negate()).mod(P);
                    denominator = denominator.multiply(xi.subtract(xj)).mod(P);
                }
            }

            BigInteger term = yi.multiply(numerator)
                                .multiply(denominator.modInverse(P))
                                .mod(P);
            secret = secret.add(term).mod(P);
        }
        return secret;
    }

    // Check which shares are invalid
    public static List<Share> findInvalidShares(List<Share> shares, List<Share> polyShares) {
        List<Share> invalid = new ArrayList<>();
        int k = polyShares.size();

        for (Share s : shares) {
            BigInteger computedY = BigInteger.ZERO;
            for (int i = 0; i < k; i++) {
                BigInteger xi = BigInteger.valueOf(polyShares.get(i).x);
                BigInteger yi = polyShares.get(i).y;
                BigInteger numerator = BigInteger.ONE;
                BigInteger denominator = BigInteger.ONE;

                for (int j = 0; j < k; j++) {
                    if (i != j) {
                        BigInteger xj = BigInteger.valueOf(polyShares.get(j).x);
                        numerator = numerator.multiply(BigInteger.valueOf(s.x).subtract(xj)).mod(P);
                        denominator = denominator.multiply(xi.subtract(xj)).mod(P);
                    }
                }

                BigInteger term = yi.multiply(numerator)
                                    .multiply(denominator.modInverse(P))
                                    .mod(P);
                computedY = computedY.add(term).mod(P);
            }

            if (!computedY.equals(s.y.mod(P))) invalid.add(s);
        }
        return invalid;
    }

    public static void main(String[] args) {
        try {
            JSONParser parser = new JSONParser();
            JSONObject json = (JSONObject) parser.parse(new FileReader("testcase.json"));

            for (Object key : json.keySet()) {
                if (key.equals("keys")) continue;
                JSONObject testCase = (JSONObject) json.get(key);
                System.out.println("=== Test Case " + key + " ===");

                JSONObject keys = (JSONObject) testCase.get("keys");
                int n = ((Long) keys.get("n")).intValue();
                int k = ((Long) keys.get("k")).intValue();

                List<Share> allShares = new ArrayList<>();
                for (int i = 1; i <= n; i++) {
                    JSONObject shareJson = (JSONObject) testCase.get(String.valueOf(i));
                    if (shareJson == null) continue;
                    int base = Integer.parseInt((String) shareJson.get("base"));
                    String valueStr = (String) shareJson.get("value");
                    BigInteger value = new BigInteger(valueStr, base);
                    allShares.add(new Share(i, value));
                }

                BigInteger secret = null;
                List<Share> invalidShares = new ArrayList<>();
                boolean found = false;

                outer:
                for (int i = 0; i <= allShares.size() - k; i++) {
                    List<Share> candidateShares = allShares.subList(i, i + k);
                    BigInteger candidateSecret = interpolateAtZero(candidateShares);
                    List<Share> wrongShares = findInvalidShares(allShares, candidateShares);

                    if (wrongShares.isEmpty()) {
                        secret = candidateSecret;
                        invalidShares = wrongShares;
                        found = true;
                        break outer;
                    }
                }

                if (!found) {
                    secret = interpolateAtZero(allShares.subList(0, k));
                    invalidShares = findInvalidShares(allShares, allShares.subList(0, k));
                }

                System.out.println("Secret: " + secret);
                if (!invalidShares.isEmpty()) {
                    System.out.println("Wrong Shares Detected:");
                    for (Share s : invalidShares) {
                        System.out.println("x=" + s.x + ", y=" + s.y);
                    }
                } else {
                    System.out.println("No wrong share detected.");
                }
                System.out.println();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
