package me.eigenraven.personalspace.dimension;

final class OakTreePositions {
    private OakTreePositions() {
    }

    static boolean candidate(long seed, int x, int z) {
        long priority = priority(seed, x, z);
        if ((priority & 511) >= 3) return false;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx == 0 && dz == 0) continue;
                long other = priority(seed, x + dx, z + dz);
                if ((other & 511) < 3 && (other < priority || (other == priority
                        && (dx < 0 || (dx == 0 && dz < 0))))) return false;
            }
        }
        return true;
    }

    private static long priority(long seed, int x, int z) {
        long value = seed ^ ((long) x * 341873128712L) ^ ((long) z * 132897987541L);
        value = (value ^ (value >>> 30)) * 0xbf58476d1ce4e5b9L;
        value = (value ^ (value >>> 27)) * 0x94d049bb133111ebL;
        return value ^ (value >>> 31);
    }
}
