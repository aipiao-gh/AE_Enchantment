package dev.aeenchantment;

final class StorageTiers {
    static final int POINTS_PER_BYTE = 1;
    static final int CELL_TYPES = 32;
    static final int ECO_CELL_TYPES = 128;

    static final CellTier[] CELLS = {
            new CellTier(1, 8, 0.5),
            new CellTier(4, 32, 1.0),
            new CellTier(16, 128, 1.5),
            new CellTier(64, 512, 2.0),
            new CellTier(256, 2048, 2.5)
    };
    static final MatrixTier LE4 = new MatrixTier("le4", 4, 8192, 4.0);
    static final MatrixTier LE6 = new MatrixTier("le6", 16, 16384, 9.0);
    static final MatrixTier LE9 = new MatrixTier("le9", 64, 32768, 16.0);

    record CellTier(int capacityKiB, int bytesPerType, double idleDrain) {
    }

    record MatrixTier(String name, int capacityMiB, int bytesPerType, double idleDrain) {
        long bytes() {
            return capacityMiB * 1024L * 1024L;
        }
    }

    private StorageTiers() {
    }
}
