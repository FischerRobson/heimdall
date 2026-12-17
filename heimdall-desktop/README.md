# Heimdall Desktop

The Heimdall dashboard as an app, for any JVM on this machine: no Java of your own, no agent, nothing to add to the application.

It starts [`heimdall-standalone`](../README.md#heimdall-standalone) on a Java runtime it carries (cut down with `jlink`), on `127.0.0.1` and a free port, with a token made for that run only, and signs its window in with it. The window opens on **JVMs**: the Java processes of your user; **watch** attaches to one. When that JVM runs Heimdall itself, the page offers its own dashboard, which has everything (requests, beans, logs…) instead of what JMX alone shows.

Only JVMs on this machine can be picked from the window. To watch one elsewhere, run `heimdall-standalone` with `heimdall.standalone.target=host:port`.

## Installers

Each release has them for Linux (`.AppImage`, `.deb`), Windows (`.exe`) and macOS (`.dmg`). They are **not signed** yet: Windows SmartScreen asks for confirmation, and on macOS open it the first time with right-click → Open.

## Building

```shell
# from the repository root: the standalone jar
./mvnw -pl heimdall-standalone -am package -DskipTests
cd heimdall-desktop
npm ci
npm test            # the helpers, without Electron
npm run resources   # build/resources: the jar and the jlink runtime (needs JDK 21+)
npm start           # run it
npm run dist        # the installers for this OS, in dist/
```
