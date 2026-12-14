package me.eigenraven.personalspace.dimension;

import java.util.ArrayList;
import java.util.List;

public class OakTreePositionsTest {
    public static void main(String[] args) {
        for (long seed : new long[]{0, 1, -1, 987654321}) {
            List<Long> positions = new ArrayList<>();
            boolean[] offsetsX = new boolean[8], offsetsZ = new boolean[8];
            for (int x = -256; x < 256; x++) {
                for (int z = -256; z < 256; z++) {
                    boolean selected = OakTreePositions.candidate(seed, x, z);
                    if (selected != OakTreePositions.candidate(seed, x, z)) throw new AssertionError("not deterministic");
                    if (!selected) continue;
                    offsetsX[Math.floorMod(x, 8)] = true;
                    offsetsZ[Math.floorMod(z, 8)] = true;
                    for (long other : positions) {
                        int dx = Math.abs(x - (int) (other >> 32));
                        int dz = Math.abs(z - (int) other);
                        if (dx < 6 && dz < 6) throw new AssertionError("trees overlap");
                    }
                    positions.add(((long) x << 32) | (z & 0xffffffffL));
                }
            }
            if (positions.size() < 800 || positions.size() > 1400) throw new AssertionError("unexpected density: " + positions.size());
            for (int i = 0; i < 8; i++) {
                if (!offsetsX[i] || !offsetsZ[i]) throw new AssertionError("restricted tree offsets");
            }
        }
    }
}
