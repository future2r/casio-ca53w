# Casio CA-53W-1

Simulation of the CASIO CA-53W-1 calculator watch (module 3208) with Java 27 and JavaFX 27.

![Casio CA-53W-1: the watch head showing Sunday, 10:58:50 PM, with alarm and hourly time signal on](docs/screenshot.png)

The CA-53W-1 is a digital wristwatch with an 8-digit calculator, a daily alarm with hourly time
signal, a dual time and a 1/100-second stopwatch. The simulation reproduces its behaviour as
described in the operation guide for module 3208; it does not emulate the original firmware.

## Using the watch

The upper side button `MODE/C` switches through the modes: time → calculator → alarm → dual time →
stopwatch → time. After something was done in a mode, it returns directly to the time. The lower
side button `ADJ` starts and ends setting; while setting, `MODE/C` moves to the next digit.

| Mode | Keys |
|---|---|
| Time | Hold `÷`: calendar (year, month-day). `ADJ`: set the time: `0` resets the seconds (30 s and more round up), `+` switches 12/24 hours, `MODE/C` moves through hour, minute, year, month and day, the digit keys enter them, `■ PM` switches AM/PM |
| Calculator | Eight digits, `■ PM` is the decimal point. Press an operator twice for a constant (`K`). `MODE/C` clears the entry, a second press everything, a third goes on to the next mode. `ADJ` switches the key tone |
| Alarm | `4`: alarm on/off. `×`: hourly time signal on/off. Hold `0` and `+`: sound check. `ADJ`: set the alarm time; this switches the alarm on |
| Dual time | `ADJ`: set the hour and minute; the seconds follow the time |
| Stopwatch | `+`: start/stop. `0`: lap time while running, release the lap time, reset when stopped. Hold `÷`: hours |

The calculator, the alarm mode and any setting return to the time after three minutes without input.
Any key stops the sounding alarm.

Click the keys with the mouse, or use the PC keyboard; the numeric keypad matches the watch best.
The window can be resized; the watch keeps its proportions.

| PC key | Watch key |
|---|---|
| `0`–`9` | digits |
| `,` `.` `P` | `■ PM` |
| `+` `-` `*` `/` (numeric keypad), `X` | `+` `−` `×` `÷` |
| `Enter` | `=` |
| `Esc`, `M` | `MODE/C` (hold while setting to move quickly) |
| `Space`, `A` | `ADJ` |

### Where the simulation fills gaps of the operation guides

The behaviour follows the Japanese operation guide (2018) where the two guides differ. Details that
neither guide describes are filled in as follows:

- The calculator cuts digits that do not fit instead of rounding; division by zero shows `0.` and `E`.
  While `E` is shown, the operator sign is hidden. A single operator key ends a constant calculation.
- Setting the alarm time switches the alarm on.
- Values that do not exist after setting are corrected: hours and minutes to their maximum, the month
  to 1 to 12, the day to the last day of the month.
- The calendar shows month and day without leading zeros; while setting, all digits are shown.
- A computer that was suspended does not sound alarms or signals for the time it missed.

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

Complete: all modes with mouse and PC keyboard, the buzzer (key tone, alarm, hourly time signal,
stopwatch signal), and packaging. The time, the alarm, the dual time, the switches and the window
size are kept in the user preferences (`name/ulbricht/casio-ca53w`); the stopwatch starts at zero
after every start. The watch keeps its own time: once set, it does not follow daylight saving
changes of the computer.

## License

MIT, see `LICENSE`. CASIO is a trademark of CASIO Computer Co., Ltd.; this project is not affiliated
with CASIO.
