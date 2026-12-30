package local.simplehomelite;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/** Inflate one block (at most 65,535 bytes). Decode only the requested page. */
final class PlaceCatalog {
    final int page;
    final String title;
    final Place place;

    PlaceCatalog(int page, String title, Place place) {
        this.page = page;
        this.title = title;
        this.place = place;
    }

    private static String translated(String value) {
        if (!value.startsWith("@") || value.length() < 3) return value;
        String code = value.substring(1, 3);
        String country = new Locale("", code).getDisplayCountry(Locale.CHINA);
        String remaining = value.substring(3);
        return remaining.startsWith(" · " + country + "  ") ? remaining.substring(3) : country + remaining;
    }

    private static void skip(DataInputStream in, int amount) throws IOException {
        if (amount < 0 || in.skipBytes(amount) != amount) throw new IOException("Bad place offset");
    }

    // Each 32-bit value occupies four byte planes, most significant byte first.
    private static int number(byte[] block, int rows, int index) {
        return (block[index] << 24) | ((block[index + rows] & 255) << 16)
                | ((block[index + 2 * rows] & 255) << 8) | (block[index + 3 * rows] & 255);
    }

    static ArrayList<PlaceCatalog> read(InputStream input, int page) throws IOException {
        DataInputStream in = new DataInputStream(input);
        if (in.readInt() != 0x4a504332 || page < 0 || page >= in.readInt())
            throw new IOException("Unknown place page");
        skip(in, page * 14);
        int start = in.readInt(), length = in.readUnsignedShort(), size = in.readUnsignedShort();
        int rows = in.readUnsignedShort(), first = in.readUnsignedShort(), count = in.readUnsignedShort();
        if (count == 0 || first + count > rows || rows * 18 > size)
            throw new IOException("Invalid place index");
        skip(in, start - 22 - page * 14);
        byte[] compressed = new byte[length], block = new byte[size];
        in.readFully(compressed);
        DataInputStream zip = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(compressed)));
        try {
            zip.readFully(block);
            if (zip.read() != -1) throw new IOException("Invalid place block");
        } finally {
            zip.close();
        }

        // Do not allocate strings for neighbouring pages. The archive retains feature
        // and administrative codes. They are not needed to reconstruct the label.
        String[][] fields = new String[count][6];
        int pos = rows * 12;
        for (int col = 0; col < 6; col++) {
            for (int row = 0; row < rows; row++) {
                int begin = pos;
                while (pos < size && block[pos] != '\t') pos++;
                if (pos == size) throw new IOException("Truncated place column");
                if (row >= first && row < first + count && col != 3 && col != 4)
                    fields[row - first][col] = new String(block, begin, pos - begin, "UTF-8");
                pos++;
            }
        }
        ArrayList<PlaceCatalog> result = new ArrayList<PlaceCatalog>();
        for (int i = 0; i < count; i++) {
            int row = first + i;
            int id = number(block, rows, row);
            String[] f = fields[i];
            if (id < 0) {
                result.add(new PlaceCatalog(-id, translated(f[0]), null));
                continue;
            }
            String label = f[2].replace("\001", f[0]);
            if (label.endsWith("\002")) {
                int comma = f[5].indexOf(',');
                label = label.substring(0, label.length() - 1)
                        + "  " + (comma < 0 ? f[5] : f[5].substring(0, comma));
            }
            label = translated(label);
            double lat = number(block, rows, 4 * rows + row) / 100000.0;
            double lon = number(block, rows, 8 * rows + row) / 100000.0;
            try {
                Place point = new Place(Integer.toString(id), f[0], f[1], lat, lon, label);
                result.add(new PlaceCatalog(-1, label, point));
            } catch (IllegalArgumentException unavailable) {
                result.add(new PlaceCatalog(-2, label + "  ·  电视不支持该时区", null));
            }
        }
        // A few GeoNames records share both a name and an administrative parent.
        // Keep both source IDs while making the alternative points distinguishable.
        java.util.HashSet<String> seen = new java.util.HashSet<String>();
        java.util.HashSet<String> duplicate = new java.util.HashSet<String>();
        for (PlaceCatalog item : result)
            if (item.place != null && !seen.add(item.title)) duplicate.add(item.title);
        for (int i = 0; i < result.size() && !duplicate.isEmpty(); i++) {
            PlaceCatalog item = result.get(i);
            if (item.place == null || !duplicate.contains(item.title)) continue;
            Place p = item.place;
            String label = p.label + "  (" + p.lat + ", " + p.lon + ")";
            result.set(i, new PlaceCatalog(-1, label,
                    new Place(p.id, p.name, p.zone, p.lat, p.lon, label)));
        }
        return result;
    }
}
