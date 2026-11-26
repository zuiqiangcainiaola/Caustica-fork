import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.rocksdb.*;

/** Export the logical, live records including the WAL from an independent database copy. */
class ExportSections {
    public static void main(String[] args) throws Exception {
        RocksDB.loadLibrary();
        var handles = new ArrayList<ColumnFamilyHandle>();
        try (var options = new Options(); var dbOptions = new DBOptions()) {
            var families = RocksDB.listColumnFamilies(options, args[0]).stream()
                    .map(ColumnFamilyDescriptor::new).toList();
            try (var db = RocksDB.openReadOnly(dbOptions, args[0], families, handles)) {
                try {
                    for (var family : handles) {
                        String name = new String(family.getName(), java.nio.charset.StandardCharsets.UTF_8);
                        String file;
                        if (name.equals("world_sections")) file = args[1];
                        else if (name.equals("id_mappings") && args.length == 3) file = args[2];
                        else continue;
                        try (var it = db.newIterator(family);
                             var out = new DataOutputStream(new BufferedOutputStream(
                                     Files.newOutputStream(Path.of(file))))) {
                            for (it.seekToFirst(); it.isValid(); it.next()) {
                                byte[] value = it.value();
                                out.write(it.key());
                                out.writeInt(value.length);
                                out.write(value);
                            }
                            it.status();
                        }
                    }
                } finally {
                    handles.forEach(ColumnFamilyHandle::close);
                }
            }
        }
    }
}
