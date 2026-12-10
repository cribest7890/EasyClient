# EasyClient example addon

This directory contains two complete addon examples.

## OCS addon

The OCS example is a script-only addon and needs no Java compilation.

1. Zip the contents of `ocs/` so `module.json` and `main.ocs` are at the archive root.
2. Put the zip in `.minecraft/easyclient/modules/`.
3. EasyClient hot-reloads it automatically.

```bash
cd example-addon/ocs
zip -r ../example-ocs.zip module.json main.ocs
```

## Java addon

The Java example extends `EasyModule` and is loaded from a nested `main.jar`.

1. Build `ExampleModule` against EasyClient and Minecraft.
2. Put the compiled classes in `main.jar`.
3. Zip `module.json` and `main.jar` so both are at the archive root.
4. Put the zip in `.minecraft/easyclient/modules/`.

Example with an existing Loom workspace:

```bash
cd example-addon/java
javac -cp "/path/to/EasyClient-26.3-universal.jar:/path/to/minecraft-merged-deobf-26.3.jar" \
  -d build/classes src/main/java/example/addon/ExampleModule.java
cd build/classes && jar --create --file ../../main.jar .
cd ../..
zip -r ../example-java.zip module.json main.jar
```

External modules must use the public API package `io.cribest7890.easyclient.api`.
The loader reads `module.json`, applies its metadata, and supports live reload.
