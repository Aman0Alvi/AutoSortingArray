package org.example;

/**
 * Auto-sorting array-set of ints in [0..32767] with fixed operations that don't approach anywhere even close to 32767
 * Uses a cached depth Fenwick trees with bitsets (succinct data structure),
 *
 * Behaves like a sorted ArrayList<Integer> (no duplicates).
 * 
 * add(value), removeValue(value): 2(O(log(32))) = O(10) fixed operations
 * get(index): 2(O(log(32))) + O(1) = O(10–14) fixed steps
 * removeAt(index): 4(O(log(32))) + O(1) = O(20) fixed operations
 */
public final class AutoSortingArray {

    public static final int MAX_VALUE = 32767;
    private static final int CELL_SIZE1 = 1024; // 32*32 = 2^10
    private static final int NUM_BLOCKS = 32;  // B2
    private static final int WORDS_PER_BLOCK = 32; // B1
    private static final int NUM_WORDS = NUM_BLOCKS*WORDS_PER_BLOCK; // 1024

    private static final int[] POPCOUNT_8BIT = new int[256];
    private static final int[][] RANK_SELECT_8BIT = new int[256][];

    static {
        // Look-up tables made once upon loading. In future, I'll look into the idea of creating these on the fly when needed to save memory
        for (int b = 0; b < 256; b++) {
            int count = 0;
            int[] indicesTemp = new int[8]; 
            for (int i = 0; i < 8; i++) {
                if ((b & (1 << i)) != 0) {
                    indicesTemp[count++] = i;
                }
            }
            POPCOUNT_8BIT[b] = count;
            int[] indices = new int[count];
            System.arraycopy(indicesTemp, 0, indices, 0, count);
            RANK_SELECT_8BIT[b] = indices;
        }
    }

    private static final class FenwickSearchResult {
        int index; // 1-based index in Fenwick tree
        int residual; // leftover K in that bucket
    }

    private final FenwickSearchResult tmpLevel2 = new FenwickSearchResult();
    private final FenwickSearchResult tmpLevel1 = new FenwickSearchResult();

    private final int[] bitMask0 = new int[NUM_WORDS];  // 1024 words, each 32 bits => covers [0..32767]; indexed 0..1023

    private final int[] fenwick2 = new int[NUM_BLOCKS + 1]; // Fenwick over B2 blocks: indices 1..32
    private final int[][] fenwick1 = new int[NUM_BLOCKS][WORDS_PER_BLOCK + 1];  // Fenwick over B1 words per B2 block: fenwick1[b2][1..32]

    private int size = 0; // number of elements present

    /**
     * Adds value to the set, keeping it sorted.
     * @return true if inserted, false if it was already present.
     */
    public boolean add(int value) {
        checkValueRange(value);

        // Decompose the value into our unit system 
        int B2 = value >>> 10; // value / 1024
        int rem = value & 0x3FF; // value % 1024
        int B1 = rem >>> 5; // rem / 32
        int B0 = rem & 0x1F; // rem % 32

        int cellIndex = (B2 << 5) + B1; // B2*32 + B1 (0-based)
        int bitMask = 1 << B0;

        int word = bitMask0[cellIndex];

        // if bit already set, skip. I don't support duplicates, but they can be supported with tracking stacked numbers. But just a later TODO thing
        if ((word & bitMask) != 0) {
            return false;
        }

        bitMask0[cellIndex] = word | bitMask;
        fenwickAdd32(fenwick1[B2], B1 + 1, +1);
        fenwickAdd32(fenwick2, B2 + 1, +1);

        size++;
        return true;
    }

    /**
     * Returns the value at the given sorted index (0-based).
     */
    public int get(int index) {
        checkIndex(index);
        int rank1Based = index + 1;
        return selectByRank(rank1Based);
    }

    /**
     * Removes and returns the value at the given sorted index (0-based).
     */
    public int removeAt(int index) {
        checkIndex(index);
        int rank1Based = index + 1;
        int value = selectByRank(rank1Based);
        removeValueInternal(value);
        return value;
    }

    /**
     * Removes the given value if present.
     * @return true if removed, false if not present.
     */
    public boolean removeValue(int value) {
        if (!contains(value)) {
            return false;
        }
        removeValueInternal(value);
        return true;
    }

    /**
     * @return true if value is present.
     */
    public boolean contains(int value) {
        if (value < 0 || value > MAX_VALUE) return false;

        int B2 = value >>> 10;
        int rem = value & 0x3FF;
        int B1 = rem >>> 5;
        int B0 = rem & 0x1F;

        int cellIndex = (B2 << 5) + B1;
        int bitMask = 1 << B0;

        return (bitMask0[cellIndex] & bitMask) != 0;
    }

    /**
     * Returns the sorted index (0-based) of value, or -1 if not present.
     */
    public int indexOf(int value) {
        if (value < 0 || value > MAX_VALUE) return -1;

        int B2 = value >>> 10;
        int rem = value & 0x3FF;
        int B1 = rem >>> 5;
        int B0 = rem & 0x1F;

        int cellIndex = (B2 << 5) + B1;
        int bitMask = 1 << B0;
        int word = bitMask0[cellIndex];

        if ((word & bitMask) == 0) {
            return -1;
        }

        int rank = 0;
       
        if (B2 > 0) {  // blocks before this B2
            rank += fenwickPrefixSum32(fenwick2, B2);
        }
        
        int[] fw1 = fenwick1[B2];
        if (B1 > 0) { // words before this B1 within the block
            rank += fenwickPrefixSum32(fw1, B1);
        }

        int mask = (1 << B0) - 1;
        int popCount = popCount32(word & mask); // bits before B0 within this word
       
        return rank + popCount; // rank is number of elements strictly < value = 0-based index
    }

    /**
     * @return current number of elements.
     */
    public int size() {
        return size;
    }

    /**
     * @return true if empty.
     */
    public boolean isEmpty() {
        return size == 0;
    }

    /**
     * Removes all elements.
     */
    public void clear() {
        for (int i = 0; i < NUM_WORDS; i++) {
            bitMask0[i] = 0;
        }
        for (int b = 0; b < NUM_BLOCKS; b++) {
            for (int i = 0; i <= WORDS_PER_BLOCK; i++) {
                fenwick1[b][i] = 0;
            }
        }
        for (int i = 0; i <= NUM_BLOCKS; i++) {
            fenwick2[i] = 0;
        }
        size = 0;
    }

    private void removeValueInternal(int value) {
        int B2 = value >>> 10;
        int rem = value & 0x3FF;
        int B1 = rem >>> 5;
        int B0 = rem & 0x1F;

        int cellIndex = (B2 << 5) + B1;
        int bitMask = 1 << B0;

        int word = bitMask0[cellIndex];
        word &= ~bitMask;
        bitMask0[cellIndex] = word; // This is to clear the bit in bitMask0

        fenwickAdd32(fenwick1[B2], B1 + 1, -1);
        fenwickAdd32(fenwick2, B2 + 1, -1);

        size--;
    }

    private int selectByRank(int rank) {
        fenwickFindByOrder32(fenwick2, rank, tmpLevel2); // Find B2 block
        int B2 = tmpLevel2.index - 1;
        int localRank2 = tmpLevel2.residual;

        int[] fw1 = fenwick1[B2];
        fenwickFindByOrder32(fw1, localRank2, tmpLevel1);
        int B1 = tmpLevel1.index - 1; // Find B1 word within that block
        int localRank1 = tmpLevel1.residual;

        int cellIndex = (B2 << 5) + B1;
        int word = bitMask0[cellIndex];
        int B0 = bitScanRank(word, localRank1); // Then B0 within that 32-bit word

        return (B2 << 10) + (B1 << 5) + B0;
    }

    private static void checkValueRange(int value) {
        if (value < 0 || value > MAX_VALUE) {
            throw new IllegalArgumentException(
                "Value out of range [0.." + MAX_VALUE + "]: " + value
            );
        }
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index: " + index + ", size: " + size);
        }
    }

    private static void fenwickAdd32(int[] fenwick, int index, int delta) {
        int i = index;
        if (i < 1 || i > 32) return;

        fenwick[i] += delta;
        i += i & -i;
        if (i > 32) return;

        fenwick[i] += delta;
        i += i & -i;
        if (i > 32) return;

        fenwick[i] += delta;
        i += i & -i;
        if (i > 32) return;

        fenwick[i] += delta;
        i += i & -i;
        if (i > 32) return;

        fenwick[i] += delta;
    }

    private static int fenwickPrefixSum32(int[] fenwick, int index) {
        int sum = 0;
        int i = index;
        if (i < 1) return 0;

        sum += fenwick[i];
        i -= i & -i;
        if (i < 1) return sum;

        sum += fenwick[i];
        i -= i & -i;
        if (i < 1) return sum;

        sum += fenwick[i];
        i -= i & -i;
        if (i < 1) return sum;

        sum += fenwick[i];
        i -= i & -i;
        if (i < 1) return sum;

        sum += fenwick[i];
        return sum;
    }

    private static void fenwickFindByOrder32(int[] fenwick, int k, FenwickSearchResult out) {
        int index = 0;
        int K = k;

        // bit = 16
        int next = index + 16;
        if (next <= 32) {
            int v = fenwick[next];
            if (v < K) {
                K -= v;
                index = next;
            }
        }
        // bit = 8
        next = index + 8;
        if (next <= 32) {
            int v = fenwick[next];
            if (v < K) {
                K -= v;
                index = next;
            }
        }
        // bit = 4
        next = index + 4;
        if (next <= 32) {
            int v = fenwick[next];
            if (v < K) {
                K -= v;
                index = next;
            }
        }
        // bit = 2
        next = index + 2;
        if (next <= 32) {
            int v = fenwick[next];
            if (v < K) {
                K -= v;
                index = next;
            }
        }
        // bit = 1
        next = index + 1;
        if (next <= 32) {
            int v = fenwick[next];
            if (v < K) {
                K -= v;
                index = next;
            }
        }

        out.index = index + 1; // 1-based
        out.residual = K;
    }

    private static int popCount32(int x) { // This trick is from the Hackers Delight book, the classic loopless popcount. Credits to Henry S. Warren Jr.
        int m1 = 0x55555555;
        int m2 = 0x33333333;
        int m4 = 0x0F0F0F0F;

        x = x - ((x >>> 1) & m1);
        x = (x & m2) + ((x >>> 2) & m2);
        x = (x + (x >>> 4)) & m4;
        x = x + (x >>> 8);
        x = x + (x >>> 16);

        return x & 0x3F;
    }

    private static int bitScanRank(int word, int k) {
        int remaining = k;
        int totalBefore = 0;

        // byte 0 (bits 0-7)
        int byte0 = word & 0xFF;
        int count0 = POPCOUNT_8BIT[byte0];
        if (remaining <= totalBefore + count0) {
            int localRank = remaining - totalBefore; // 1-based in this byte
            return RANK_SELECT_8BIT[byte0][localRank - 1];
        }
        totalBefore += count0;

        // byte 1 (bits 8-15)
        int byte1 = (word >>> 8) & 0xFF;
        int count1 = POPCOUNT_8BIT[byte1];
        if (remaining <= totalBefore + count1) {
            int localRank = remaining - totalBefore;
            return 8 + RANK_SELECT_8BIT[byte1][localRank - 1];
        }
        totalBefore += count1;

        // byte 2 (bits 16-23)
        int byte2 = (word >>> 16) & 0xFF;
        int count2 = POPCOUNT_8BIT[byte2];
        if (remaining <= totalBefore + count2) {
            int localRank = remaining - totalBefore;
            return 16 + RANK_SELECT_8BIT[byte2][localRank - 1];
        }
        totalBefore += count2;

        // byte 3 (bits 24-31)
        int byte3 = (word >>> 24) & 0xFF;
        int count3 = POPCOUNT_8BIT[byte3];
        if (remaining <= totalBefore + count3) {
            int localRank = remaining - totalBefore;
            return 24 + RANK_SELECT_8BIT[byte3][localRank - 1];
        }

        // Should not happen if k is valid
        throw new IllegalStateException("bitScanRank: rank not found");
    }
}
