package dev.comfyfluffy.caustica.rt.terrain;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.Arrays;

/** Greedy quads in section-local coordinates. Zero is air, solids have an opaque alpha byte, and water carries its height in ninths of a block. */
final class VoxySurface {
    interface Voxels { int color(int x, int y, int z); }
    // The uploader needs a nonempty VkBuffer. Masked tiles publish fineMask in its address
    // lane and project sprite UVs in the shader, so per-triangle UVs would never be read.
    private static final float[] MASKED_UV_PLACEHOLDER = {0f};
    private static final long THIN_PANE = Long.MIN_VALUE;
    private static final int GLASS_FLAG = 256; // TERRAIN_PRIM_VOXY_GLASS in world_common.slang
    private final int scale;
    private final boolean coverageMask;
    private final int waterMaterial;
    private boolean emitsWater;
    private int[][] positionRows;
    private int rowWidth, pitchShift;
    private Long2IntOpenHashMap waterPositions, panePositions;

    private void sharePositions(int span, int pitch) {
        pitchShift = Integer.numberOfTrailingZeros(pitch);
        rowWidth = (span >> pitchShift) + 1;
        positionRows = new int[(span + 1) * rowWidth][];
    }

    private VoxySurface(int scale, boolean coverageMask, int waterMaterial) {
        this.scale = scale;
        this.coverageMask = coverageMask;
        this.waterMaterial = waterMaterial;
    }

    static boolean isWater(int cell) {
        return cell != 0 && (cell >>> 24) != 255;
    }

    static int water(int rgb, int height) {
        return (height << 24) | (rgb & 0xffffff);
    }

    private final FloatArrayList vertices = new FloatArrayList();
    private final FloatArrayList material = new FloatArrayList();
    private final IntArrayList indices = new IntArrayList();

    static RtTerrainMesher.PackedSection mesh(Voxels voxels) {
        return mesh(16, 1, false, 0, voxels);
    }

    static RtTerrainMesher.PackedSection mesh(int size, int scale, boolean coverageMask, int waterMaterial, Voxels voxels) {
        return mesh(size, scale, coverageMask, waterMaterial, voxels, null);
    }

    static RtTerrainMesher.PackedSection mesh(int size, int scale, boolean coverageMask, int waterMaterial,
                                               Voxels voxels, VoxyMacroFaces solids) {
        return mesh(size, scale, coverageMask, waterMaterial, voxels, solids, null);
    }

    static RtTerrainMesher.PackedSection mesh(int size, int scale, boolean coverageMask, int waterMaterial,
                                               Voxels voxels, VoxyMacroFaces solids, VoxyMacroShape shape) {
        return mesh(size, scale, coverageMask, waterMaterial, voxels, solids, shape, null);
    }

    static RtTerrainMesher.PackedSection mesh(int size, int scale, boolean coverageMask, int waterMaterial,
                                               Voxels voxels, VoxyMacroFaces solids, VoxyMacroShape shape,
                                               VoxyMacroPanes panes) {
        int side = size + 2, plane = side * side;
        // Include the six neighbour planes to cull faces shared with adjacent sections.
        int[] cells = new int[side * plane];
        boolean hasSolids = false, hasWater = false;
        for (int y = -1; y <= size; y++) {
            for (int z = -1; z <= size; z++) {
                for (int x = -1; x <= size; x++) {
                    int color = voxels.color(x, y, z);
                    cells[(x + 1) + side * (z + 1) + plane * (y + 1)] = color;
                    if (x >= 0 && x < size && y >= 0 && y < size && z >= 0 && z < size) {
                        hasSolids |= (color >>> 24) == 255;
                        hasWater |= isWater(color);
                    }
                }
            }
        }
        if (!hasSolids && !hasWater) return null;
        var result = new VoxySurface(scale, coverageMask, waterMaterial);
        if (solids != null) result.sharePositions(size * scale, solids.pitch());
        int[] stride = {1, plane, side};
        if (solids != null && hasSolids) result.emitMacroSolids(cells, size, stride, solids, shape, panes);
        if (hasWater || solids == null) result.emitCells(cells, size, stride, solids == null);
        int count = result.indices.size() / 3;
        if (count == 0) return null;
        // Cutout invokes any-hit for both coverage and water shadow transmission.
        boolean anyHit = coverageMask || result.emitsWater;
        return new RtTerrainMesher.PackedSection(result.vertices.toFloatArray(), result.indices.toIntArray(),
                coverageMask ? MASKED_UV_PLACEHOLDER : new float[count * 6], result.material.toFloatArray(),
                anyHit ? new int[]{0, count, 0, 0} : new int[]{count, 0, 0, 0},
                new int[]{0, anyHit ? 0 : count, count, count}, new float[0]);
    }

    private void emitCells(int[] cells, int size, int[] stride, boolean includeSolids) {
        int plane = stride[1], side = stride[2];
        long[] mask = new long[size * size];
        for (int axis = 0; axis < 3; axis++) {
            int du = stride[(axis + 1) % 3], dv = stride[(axis + 2) % 3];
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int slice = 0; slice < size; slice++) {
                    int origin = 1 + side + plane + stride[axis] * slice;
                    boolean hasOtherFaces = false;
                    for (int v = 0; v < size; v++) {
                        for (int u = 0; u < size; u++) {
                            int i = origin + du * u + dv * v;
                            int cell = cells[i], adjacent = cells[i + sign * stride[axis]];
                            if (cell == 0 || (!includeSolids && !isWater(cell))) continue;
                            // A submerged solid still has a visible bed/shore face. Emit only the fluid-air interface.
                            if (isWater(cell) && isWater(cells[i + plane])) cell = water(cell, scale * 9);
                            if (axis != 1 && isWater(adjacent) && isWater(cells[i + sign * stride[axis] + plane]))
                                adjacent = water(adjacent, scale * 9);
                            long face = 0;
                            if (adjacent == 0 || (cell != 0 && !isWater(cell) && isWater(adjacent)))
                                face = Integer.toUnsignedLong(cell);
                            else if (axis != 1 && isWater(cell) && isWater(adjacent) && (cell >>> 24) > (adjacent >>> 24))
                                face = Integer.toUnsignedLong(cell) | ((long)(adjacent >>> 24) << 32);
                            if (face == 0) continue;
                            hasOtherFaces = true;
                            mask[size * v + u] = face;
                        }
                    }
                    if (hasOtherFaces) emitPlane(mask, size, axis, slice * scale, scale, sign, scale);
                }
            }
        }
    }

    private void emitMacroSolids(int[] cells, int size, int[] stride, VoxyMacroFaces solids, VoxyMacroShape shape, VoxyMacroPanes roof) {
        int pitch = solids.pitch(), n = scale / pitch, faceSize = size * n;
        int[] step = {1, n * n, n};
        long full = -1L >>> (64 - n * n * n);
        long[][] edge = new long[3][2];
        for (int axis = 0; axis < 3; axis++)
            for (int bit = 0; bit < n * n * n; bit++) {
                int d = (bit / step[axis]) % n;
                if (d == 0) edge[axis][0] |= 1L << bit;
                if (d == n - 1) edge[axis][1] |= 1L << bit;
            }
        long[] occupied = new long[cells.length];
        for (int y = -1; y <= size; y++)
            for (int z = -1; z <= size; z++)
                for (int x = -1; x <= size; x++) {
                    int i = (x + 1) + stride[1] * (y + 1) + stride[2] * (z + 1);
                    if ((cells[i] >>> 24) != 255) continue;
                    if (shape != null && shape.uniformGrid && x >= 0 && x < size && y >= 0 && y < size && z >= 0 && z < size
                            && cells[i - 1] != 0 && cells[i + 1] != 0 && cells[i - stride[1]] != 0
                            && cells[i + stride[1]] != 0 && cells[i - stride[2]] != 0 && cells[i + stride[2]] != 0
                            && shape.canSkipInterior(x, y, z)) {
                        occupied[i] = full;
                        continue;
                    }
                    long bits = shape == null ? full : shape.occupied(x, y, z, full);
                    if (bits != full) {
                        // A mixed LOD cell can also touch water selected from the other endpoint.
                        if (x >= 0 && isWater(cells[i - 1])) bits |= edge[0][0];
                        if (x < size && isWater(cells[i + 1])) bits |= edge[0][1];
                        if (y >= 0 && isWater(cells[i - stride[1]])) bits |= edge[1][0];
                        if (y < size && isWater(cells[i + stride[1]])) bits |= edge[1][1];
                        if (z >= 0 && isWater(cells[i - stride[2]])) bits |= edge[2][0];
                        if (z < size && isWater(cells[i + stride[2]])) bits |= edge[2][1];
                    }
                    occupied[i] = bits;
                }
        var occupancy = roof == null ? null : new VoxyMacroPanes.Occupancy() {
            private int index(int x, int y, int z) {
                return x / n + 1 + stride[1] * (y / n + 1) + stride[2] * (z / n + 1);
            }

            @Override public boolean solid(int x, int y, int z) {
                int bit = x % n + (z % n) * n + (y % n) * n * n;
                return (occupied[index(x, y, z)] & (1L << bit)) != 0;
            }

            @Override public int color(int x, int y, int z) {
                return cells[index(x, y, z)];
            }
        };
        var panes = roof == null ? null : roof.select(occupancy, solids);
        boolean hasPanes = panes != null && !panes.isEmpty();
        long[][] masks = new long[n][faceSize * faceSize];
        for (int axis = 0; axis < 3; axis++) {
            int au = (axis + 1) % 3, av = (axis + 2) % 3, shift = step[axis];
            int across = (n - 1) * shift;
            for (int sign = -1; sign <= 1; sign += 2) {
                long boundary = edge[axis][sign > 0 ? 1 : 0];
                for (int slice = 0; slice < size; slice++) {
                    int origin = 1 + stride[1] + stride[2] + slice * stride[axis];
                    int used = 0;
                    for (int v = 0; v < size; v++)
                        for (int u = 0; u < size; u++) {
                            int i = origin + u * stride[au] + v * stride[av];
                            long bits = occupied[i];
                            if (bits == 0) continue;
                            long other = occupied[i + sign * stride[axis]];
                            // Align the adjacent bits: inside this cell except on its outer
                            // plane, where the opposite face of the next cell supplies them.
                            long inside = sign > 0 ? bits >>> shift : bits << shift;
                            long outside = sign > 0 ? other << across : other >>> across;
                            long visible = bits & ~((inside & ~boundary) | (outside & boundary));
                            while (visible != 0) {
                                int bit = Long.numberOfTrailingZeros(visible);
                                visible &= visible - 1;
                                int d = (bit / shift) % n, su = u * n + (bit / step[au]) % n;
                                int sv = v * n + (bit / step[av]) % n;
                                if (hasPanes) {
                                    int localD = slice * n + d;
                                    int x = axis == 0 ? localD : axis == 1 ? sv : su;
                                    int y = axis == 0 ? su : axis == 1 ? localD : sv;
                                    int z = axis == 0 ? sv : axis == 1 ? su : localD;
                                    var pane = VoxyMacroPanes.get(panes, x, y, z);
                                    if (pane != null) {
                                        // Edge faces have fractional width and are emitted with the solid joins.
                                        if (pane.axis() == axis) {
                                            masks[d][sv * faceSize + su] = THIN_PANE
                                                    | VoxyMacroPanes.face(pane.material(axis, sign), 0xffffff);
                                            used |= 1 << d;
                                        }
                                        continue;
                                    }
                                }
                                // Project into the occupied run behind this face. Stop at
                                // the next gap so a recessed window cannot paint a nearer wall.
                                int depth = sign > 0 ? d + 1 : n - d;
                                if (bits != full) {
                                    int run = 1;
                                    while (run < depth && (bits & (1L << (bit - sign * run * shift))) != 0) run++;
                                    depth = run;
                                }
                                int start = (slice * n + d - (sign > 0 ? depth - 1 : 0)) * pitch;
                                masks[d][sv * faceSize + su] =
                                        solids.sampleAt(axis, sign, start, depth * pitch, su * pitch, sv * pitch, cells[i]);
                                used |= 1 << d;
                            }
                        }
                    while (used != 0) {
                        int d = Integer.numberOfTrailingZeros(used);
                        used &= used - 1;
                        emitPlane(masks[d], faceSize, axis, slice * scale + d * pitch, pitch, sign, pitch);
                    }
                }
            }
        }
        if (hasPanes) {
            var strips = roof.strips(panes, occupancy);
            for (int i = 0; i < strips.size();) {
                var strip = strips.get(i++);
                int end = strip.start() + 1;
                while (i < strips.size() && strips.get(i).start() == end && strip.samePlane(strips.get(i))) {
                    i++;
                    end++;
                }
                int tangent = (strip.axis() + 1) % 3;
                float lo = strip.low() / 16f, hi = strip.high() / 16f;
                boolean narrowU = tangent == strip.across();
                fractionalQuad(strip.axis(), strip.sign(), strip.plane(),
                        narrowU ? lo : strip.start(), narrowU ? strip.start() : lo,
                        narrowU ? hi : end, narrowU ? end : hi, strip.face(), strip.glass());
            }
        }
    }

    private void emitPlane(long[] mask, int size, int axis, int start, int depth, int sign, int pitch) {
        for (int i = 0; i < mask.length; i++) {
            long face = mask[i];
            int color = (int) face;
            if (color == 0) continue;
            int u = i % size, v = i / size;
            int width = 1;
            while (u + width < size && mask[i + width] == face) width++;
            int height = 1;
            nextRow: while (v + height < size) {
                for (int dx = 0; dx < width; dx++) {
                    if (mask[i + size * height + dx] != face) break nextRow;
                }
                height++;
            }
            for (int row = 0; row < height; row++)
                Arrays.fill(mask, i + row * size, i + row * size + width, 0);
            int d = sign > 0 ? start + depth : start;
            boolean water = isWater(color);
            emitsWater |= water;
            u *= pitch;
            v *= pitch;
            width *= pitch;
            height *= pitch;
            if (face < 0) {
                fractionalQuad(axis, sign, d - sign * 7f / 16, u, v, u + width, v + height,
                        face & Long.MAX_VALUE, true);
                continue;
            }
            int bottomY = axis == 0 ? u : axis == 1 ? start : v;
            int topY = bottomY + (axis == 0 ? width : axis == 1 ? depth : height);
            float drop = water ? scale - (color >>> 24) / 9f : 0;
            float lift = water ? (face >>> 32) / 9f : 0;
            int solidMaterial = water ? 0 : (int)(face >>> 32);
            int materialId = water ? waterMaterial : Math.max(0, solidMaterial - 1);
            int flags = 4 | (water ? 8 : 0) | (coverageMask ? 16 : 0) | (solidMaterial != 0 ? 32 : 0);
            int a = vertex(axis, d, u, v, bottomY, topY, lift, drop);
            int b = vertex(axis, d, u + width, v, bottomY, topY, lift, drop);
            int c = vertex(axis, d, u + width, v + height, bottomY, topY, lift, drop);
            int e = vertex(axis, d, u, v + height, bottomY, topY, lift, drop);
            emitQuad(axis, sign, a, b, c, e, color, flags, materialId);
        }
    }

    private void fractionalQuad(int axis, int sign, float d, float u, float v, float endU, float endV,
                                long face, boolean glass) {
        int a = fractionalVertex(axis, d, u, v);
        int b = fractionalVertex(axis, d, endU, v);
        int c = fractionalVertex(axis, d, endU, endV);
        int e = fractionalVertex(axis, d, u, endV);
        int flags = 4 | 16 | 32 | (glass ? GLASS_FLAG : 0);
        emitQuad(axis, sign, a, b, c, e, (int)face, flags, (int)(face >>> 32) - 1);
    }

    private int fractionalVertex(int axis, float d, float u, float v) {
        float x = axis == 0 ? d : axis == 1 ? v : u;
        float y = axis == 0 ? u : axis == 1 ? d : v;
        float z = axis == 0 ? v : axis == 1 ? u : d;
        if (x == (int)x && y == (int)y && z == (int)z)
            return vertex(axis, (int)d, (int)u, (int)v, 0, 0, 0, 0);

        if (panePositions == null) panePositions = new Long2IntOpenHashMap();
        long key = ((long)(x * 16) << 22) | ((long)(y * 16) << 11) | (long)(z * 16);
        int vertex = vertices.size() / 3;
        int existing = panePositions.putIfAbsent(key, vertex + 1);
        if (existing != 0) return existing - 1;
        vertices.add(x); vertices.add(y); vertices.add(z);
        return vertex;
    }

    private void emitQuad(int axis, int sign, int a, int b, int c, int e, int color, int flags, int materialId) {
        indices.add(a); indices.add(sign > 0 ? b : e); indices.add(c);
        indices.add(a); indices.add(c); indices.add(sign > 0 ? e : b);
        for (int tri = 0; tri < 2; tri++) {
            for (int n = 0; n < 3; n++) material.add(n == axis ? sign : 0);
            material.add(0);
            material.add(((color >>> 16) & 255) / 255f);
            material.add(((color >>> 8) & 255) / 255f);
            material.add((color & 255) / 255f);
            material.add(0);
            material.add(Float.intBitsToFloat(materialId));
            material.add(Float.intBitsToFloat(flags));
            material.add(0);
            material.add(0);
        }
    }

    private int vertex(int axis, int d, int u, int v, int bottomY, int topY, float lift, float drop) {
        int y = axis == 0 ? u : axis == 1 ? d : v;
        int x = axis == 0 ? d : axis == 1 ? v : u;
        int z = axis == 0 ? v : axis == 1 ? u : d;
        float height = y + (y == bottomY ? lift : y == topY ? -drop : 0);
        int index = vertices.size() / 3;
        if (positionRows != null) {
            // Solid corners lie on the tile lattice. Terrain occupies a sparse subset of its Y/Z rows.
            if (height == (int)height) {
                int rowIndex = (int)height * rowWidth + (z >> pitchShift);
                int[] row = positionRows[rowIndex];
                if (row == null) positionRows[rowIndex] = row = new int[rowWidth];
                int column = x >> pitchShift;
                int existing = row[column];
                if (existing != 0) return existing - 1;
                row[column] = index + 1;
            } else {
                // Water carries fractional ninths. Preserve the exact float used by the intersection.
                if (waterPositions == null) waterPositions = new Long2IntOpenHashMap();
                long key = ((long)Float.floatToRawIntBits(height) << 32) | (x << 16) | z;
                int existing = waterPositions.putIfAbsent(key, index + 1);
                if (existing != 0) return existing - 1;
            }
        }
        vertices.add(x);
        vertices.add(height);
        vertices.add(z);
        return index;
    }
}
