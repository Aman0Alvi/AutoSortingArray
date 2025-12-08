package org.example;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.util.Arrays;
import java.util.Random;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Benchmark suite for AutoSortingArray.
 *
 * Two benchmarks:
 *
 *    Bulk "sort N values" (offline sorting):
 *     - bulkSort_autoSortingArray: insert N values (O(N) total)
 *     - bulkSort_arraysSortInt: Arrays.sort(int[]) (dual-pivot quicksort, O(N log N))
 *     - bulkSort_arraysSortInteger: Arrays.sort(Integer[]) (TimSort-like, O(N log N))
 *     - bulkSort_cloneIntArrayBaseline: just copies the array (O(N))
 *
 *     Maintaining a sorted structure under single insert:
 *     - maintainSorted_autoSortingArray_singleInsert:
 *          AutoSortingArray add/remove (O(1) for fixed universe)
 *     - maintainSorted_sortedIntArray_binarySearchShift:
 *          sorted int[] using binarySearch + System.arraycopy (O(N))
 *     - maintainSorted_sortedIntArray_resortArraysSort:
 *          sorted int[] rebuilt by Arrays.sort after append (O(N log N))
 *     - maintainSorted_treeSet_redBlackTree_singleInsert:
 *          TreeSet<Integer> (red–black tree, O(log N))
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 1, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Fork(1)
public class AutoSortingArrayBenchmark {

    // ============================================================
    //  BULK SORT BENCHMARKS — O(N) vs O(N log N)
    // ============================================================

    @State(Scope.Thread)
    public static class BulkSortInputState {

        @Param({"1000", "10000", "30000"})
        public int n;
        public int[] values;

        @Setup(Level.Trial)
        public void setup() {
            values = new int[n];
            for (int i = 0; i < n; i++) {
                values[i] = i;      // 0..n-1, all distinct, within [0..MAX_VALUE]
            }

            Random rnd = new Random(12345);
            for (int i = n - 1; i > 0; i--) {
                int j = rnd.nextInt(i + 1);
                int tmp = values[i];
                values[i] = values[j];
                values[j] = tmp;
            }
        }
    }

    /**
     * Bulk sort via AutoSortingArray by inserting all N values.
     * Demonstrates O(N) total time (each add() is O(1) for fixed universe).
     */
    @Benchmark
    public void bulkSort_autoSortingArray(BulkSortInputState s, Blackhole bh) {
        AutoSortingArray arr = new AutoSortingArray();
        int insertedCount = 0;
        for (int v : s.values) {
            if (arr.add(v)) {
                insertedCount++;
            }
        }
        bh.consume(arr);
        bh.consume(insertedCount);
    }

    /**
     * Bulk sort using Arrays.sort on primitive int[].
     * Java's dual-pivot quicksort (O(N log N)).
     */
    @Benchmark
    public void bulkSort_arraysSortInt(BulkSortInputState s, Blackhole bh) {
        int[] copy = Arrays.copyOf(s.values, s.values.length);
        Arrays.sort(copy);
        bh.consume(copy);
    }

    /**
     * Bulk sort using Arrays.sort on boxed Integer[].
     * Goes through object sort (TimSort-like, O(N log N)) and includes boxing cost.
     */
    @Benchmark
    public void bulkSort_arraysSortInteger(BulkSortInputState s, Blackhole bh) {
        Integer[] boxed = new Integer[s.values.length];
        for (int i = 0; i < s.values.length; i++) {
            boxed[i] = s.values[i];
        }
        Arrays.sort(boxed);
        bh.consume(boxed);
    }

    /**
     * Baseline: just clone the int[].
     * Gives a pure O(N) memory-copy cost to compare against.
     */
    @Benchmark
    public void bulkSort_cloneIntArrayBaseline(BulkSortInputState s, Blackhole bh) {
        int[] copy = Arrays.copyOf(s.values, s.values.length);
        bh.consume(copy);
    }

    // ============================================================
    //  MAINTAINING SORTED STRUCTURE UNDER SINGLE INSERT
    // ============================================================

    @State(Scope.Thread)
    public static class MaintainingSortedState {

        /**
         * Size of the sorted structures before each insertion.
         */
        @Param({"1000", "10000", "30000"})
        public int n;

        /**
         * AutoSortingArray containing {0, 1, ..., n-1}.
         */
        public AutoSortingArray autoSortingArray;

        /**
         * Sorted int[] containing {0, 1, ..., n-1}.
         * Used for both the O(N) and O(N log N) array insertion benchmarks.
         */
        public int[] sortedIntArray;

        /**
         * TreeSet<Integer>: Java's red–black tree implementation.
         * Also contains {0, 1, ..., n-1}.
         */
        public TreeSet<Integer> redBlackTree;

        /**
         * A value not in [0..n-1], but still in [0..MAX_VALUE], used for insertion.
         */
        public int insertValue;

        @Setup(Level.Trial)
        public void setup() {
            autoSortingArray = new AutoSortingArray();
            sortedIntArray = new int[n];
            redBlackTree = new TreeSet<>();

            for (int i = 0; i < n; i++) {
                autoSortingArray.add(i);
                sortedIntArray[i] = i;
                redBlackTree.add(i);
            }

            // Choose an insert value outside [0..n-1], but within [0..MAX_VALUE].
            insertValue = AutoSortingArray.MAX_VALUE - 1;
            if (insertValue < n) {
                insertValue = AutoSortingArray.MAX_VALUE; // just in case
            }
        }
    }

    /**
     * Maintaining a sorted structure with AutoSortingArray under single insert.
     *
     * For this fixed universe [0..32767], each add() is O(1) with a small,
     * bounded number of operations (unrolled Fenwick + bit ops).
     *
     * We add and then remove to keep the structure size/state constant
     * across benchmark iterations.
     */
    @Benchmark
    public void maintainSorted_autoSortingArray_singleInsert(MaintainingSortedState s,
                                                             Blackhole bh) {
        boolean added = s.autoSortingArray.add(s.insertValue);
        if (added) {
            s.autoSortingArray.removeValue(s.insertValue);
        }
        bh.consume(added);
    }

    /**
     * Maintaining a sorted structure with a plain sorted int[]:
     *
     *   Arrays.binarySearch to find the insertion index (O(log N))
     *   System.arraycopy to shift the tail right by 1 (O(N))
     *
     * This does NOT call Arrays.sort for insertion — it models the
     * optimal way to keep a plain Java array sorted.
     *
     * Overall complexity: O(N) per insert, dominated by the shifting cost.
     */
    @Benchmark
    public void maintainSorted_sortedIntArray_binarySearchShift(MaintainingSortedState s,
                                                                Blackhole bh) {
        int[] base = s.sortedIntArray;
        int n = base.length;
        int v = s.insertValue;

        int pos = Arrays.binarySearch(base, v);
        if (pos < 0) {
            pos = -pos - 1; // insertion point
        }

        int[] newArr = new int[n + 1];
        System.arraycopy(base, 0, newArr, 0, pos);
        newArr[pos] = v;
        System.arraycopy(base, pos, newArr, pos + 1, n - pos);

        bh.consume(newArr);
    }

    /**
     * Maintaining a sorted structure with a naive "re-sort on each insert":
     *
     *   Copy base array to new array of size N+1
     *   Append the new value at the end
     *   Call Arrays.sort(newArr)
     *
     * This literally uses Java's Arrays.sort(int[]) (dual-pivot quicksort).
     * Complexity: O(N log N) per insert, because the full sort is redone.
     */
    @Benchmark
    public void maintainSorted_sortedIntArray_resortArraysSort(MaintainingSortedState s, Blackhole bh) {
        int[] base = s.sortedIntArray;
        int n = base.length;
        int v = s.insertValue;

        int[] newArr = Arrays.copyOf(base, n + 1);
        newArr[n] = v;

        Arrays.sort(newArr);

        bh.consume(newArr);
    }

    @Benchmark
    public void maintainSorted_treeSet_redBlackTree_singleInsert(MaintainingSortedState s,Blackhole bh) {
        boolean added = s.redBlackTree.add(s.insertValue);
        if (added) {
            s.redBlackTree.remove(s.insertValue);
        }
        bh.consume(added);
    }
}
