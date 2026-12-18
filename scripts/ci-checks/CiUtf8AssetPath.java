import java.nio.charset.StandardCharsets;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/** Fail before Gradle if the runner cannot open a committed UTF-8 asset by its real path. */
class CiUtf8AssetPath {
    public static void main(String[] args) throws Exception {
        final String name = "app/src/main/assets/hoeren_passages/pas/Hauptzollamt_(M\u00fcnchen)_p046.mp3";
        final String pathEncoding = System.getProperty("sun.jnu.encoding", "");
        if (!StandardCharsets.UTF_8.equals(Charset.defaultCharset()) || !"UTF-8".equalsIgnoreCase(pathEncoding)) {
            throw new IllegalStateException("Java needs UTF-8 default and filesystem encodings; filesystem=" + pathEncoding);
        }
        final byte[] observed = Files.readAllBytes(Path.of(name));
        final Process readBlob = new ProcessBuilder("git", "cat-file", "blob", "HEAD:" + name)
            .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        final byte[] committed = readBlob.getInputStream().readAllBytes();
        if (readBlob.waitFor() != 0 || observed.length == 0 || !MessageDigest.isEqual(observed, committed)) {
            throw new IllegalStateException("UTF-8 asset bytes differ from the exact checked-out Git blob");
        }
        System.out.println("UTF-8 filesystem asset verified: " + observed.length + " bytes, sha256=" +
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(observed)));
    }
}
