# Casio CA-53W-1

Simulation of the CASIO CA-53W-1 calculator watch (module 3208) with Java 27 and JavaFX 27.

The CA-53W-1 is a digital wristwatch with an 8-digit calculator, a daily alarm with hourly time
signal, a dual time and a 1/100-second stopwatch. The simulation reproduces its behaviour as
described in the operation guide for module 3208; it does not emulate the original firmware.

## Requirements

- JDK 27, with `JAVA_HOME` pointing to it: Maven runs on it.
- An entry for this JDK in `~/.m2/toolchains.xml`: compiling, testing, running and packaging use it.

  ```xml
  <toolchains>
      <toolchain>
          <type>jdk</type>
          <provides>
              <version>27</version>
          </provides>
          <configuration>
              <jdkHome>/path/to/jdk-27</jdkHome>
          </configuration>
      </toolchain>
  </toolchains>
  ```

Maven itself is provided by the Maven Wrapper.

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw compile exec:exec` | Starts the watch |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/Casio CA-53W-1`) and its ZIP |

On Windows use `mvnw.cmd` instead of `./mvnw`.

## Status

Project skeleton. Planned in this order:

1. Calculator mode
2. Timekeeping with calendar, time setting, daily alarm, hourly time signal, dual time and stopwatch
3. Watch head and LCD drawn in JavaFX; mouse and PC keyboard input
4. Buzzer sounds, saved settings, packaging

## License

MIT, see `LICENSE`. CASIO is a trademark of CASIO Computer Co., Ltd.; this project is not affiliated
with CASIO.
