# Runnable quick-start examples

These examples target Kotaml 0.114.0 and resolve dependencies from Maven Central. From the repository root, with a JDK suitable for the Gradle wrapper:

```sh
./gradlew -p docs/examples run
./gradlew -p docs/examples runTree
./gradlew -p docs/examples runJson
```

The three entry points mirror the page's read/write, tree and JSON snippets. The
package declarations keep their `main` functions separate. `kotaml-json` is only
needed by the JSON example.
