package org.example;

public class App {
    public static void main(String[] args) {
        AutoSortingArray arr = new AutoSortingArray();

        arr.add(5);
        arr.add(100);
        arr.add(1);
        arr.add(5); // duplicate, ignored

        System.out.println("Size: " + arr.size()); // 3
        for (int i = 0; i < arr.size(); i++) {
            System.out.println("arr[" + i + "] = " + arr.get(i));
        }

        System.out.println("indexOf(5) = " + arr.indexOf(5));   // 1
        System.out.println("indexOf(42) = " + arr.indexOf(42)); // -1

        int removed = arr.removeAt(1);
        System.out.println("Removed: " + removed);
        System.out.println("Size now: " + arr.size());
    }
}
