import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

/** One-off: javac GenerateRsaPem.java && java GenerateRsaPem */
public class GenerateRsaPem {
    public static void main(String[] args) throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();

        byte[] priv = kp.getPrivate().getEncoded();
        byte[] pub = kp.getPublic().getEncoded();

        String privPem = toPem(priv, "PRIVATE KEY");
        String pubPem = toPem(pub, "PUBLIC KEY");

        Path dir = Path.of("src/main/resources/rsa");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("private.pem"), privPem);
        Files.writeString(dir.resolve("public.pem"), pubPem);
        System.out.println("Wrote " + dir.toAbsolutePath());
    }

    private static String toPem(byte[] der, String type) {
        String b64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + b64 + "\n-----END " + type + "-----\n";
    }
}
