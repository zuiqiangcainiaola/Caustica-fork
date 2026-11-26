import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.impl.launch.knot.Knot;

/** Activate the release mod's Fabric transformations without starting a graphics backend. */
class ImportLauncher {
    public static void main(String[] args) throws Exception {
        var loader = new Knot(EnvType.CLIENT).init(new String[]{
                "--gameDir", Path.of(".").toAbsolutePath().toString(), "--version", "26.2"});
        try {
            loader.loadClass("survey.HeadlessImport").getMethod("run", String[].class)
                    .invoke(null, (Object)args);
        } catch (ReflectiveOperationException error) {
            error.printStackTrace();
            System.exit(1);
        }
        System.exit(0);
    }
}
