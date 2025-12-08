# AutoSortingArray (Java)

## Cost of Insertion (Maintaining a Sorted Structure) Visual
<img width="512" height="315" alt="image" src="https://github.com/user-attachments/assets/f137b52a-e7ae-4e71-8750-4dc08d28b4f7" />

## Sorting Over Given Input Size Visual
<img width="451" height="279" alt="image" src="https://github.com/user-attachments/assets/09a2a097-b2aa-40c3-a9cf-3d7c16183c0a" />

## Cost of Insertion (Maintaining a Sorted Structure) Benchmark Table
<img width="750" height="72" alt="image" src="https://github.com/user-attachments/assets/cbefdbdb-71d0-4cf6-96c8-ddb7d110c16f" />

## Sorting Over Given Input Size Benchmark Table
<img width="559" height="67" alt="image" src="https://github.com/user-attachments/assets/7ea8745d-62ea-440e-8c65-424fb56883aa" />

Research Report Paper:

[Succient_Data_Structure.pdf](https://github.com/user-attachments/files/24023315/Succient_Data_Structure.pdf)

We will use [Gradle][gradle] to automate common development tasks, [JUnit][junit] for unit testing, and [JMH][jmh] for benchmarking.

## Building the App

You can build the app using:

```bash
./gradlew build
```

## Testing the App

You can run the automated suite of tests using:

```bash
./gradlew test
```

## Running the App

You can run the app using:

```bash
./gradlew run --quiet --console=plain
```

The two flags passed to the `run` command hide the noisy output from Gradle. You can see the details from Gradle by omitting those flags.

## Running Benchmarks

You can run the benchmarking utility using:

```bash
./gradlew jmh
```

[gradle]: https://gradle.org/
[jmh]: https://github.com/openjdk/jmh
[junit]: https://junit.org/
[more-than-equations]: https://morethanequations.com/Computer-Science/Labs/Get-There-as-Fast-as-Possible
