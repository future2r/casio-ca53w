# Casio CA-53W-1

Simulation of the CASIO CA-53W-1 calculator watch (module 3208) with Java 27 and JavaFX 27.

![Casio CA-53W-1: the watch head showing Sunday, 10:58:50 PM, with alarm and hourly time signal on](docs/screenshot.png)

The CA-53W-1 is a digital wristwatch with an 8-digit calculator, a daily alarm with hourly time
signal, a dual time and a 1/100-second stopwatch. The simulation reproduces its behaviour as
described in the operation guide for module 3208; it does not emulate the original firmware.

## Behaviour beyond the operation guides

The behaviour follows the Japanese operation guide (2018) where the two guides differ. Details that
neither guide describes are filled in as follows:

- The calculator cuts digits that do not fit instead of rounding; division by zero shows `0.` and `E`.
  While `E` is shown, the operator sign is hidden unless a constant is set. A single operator key ends
  a constant calculation. An operator key after clearing a wrong number applies to the result before it,
  in a constant calculation to the `0` shown.
- `E` covers the eighth digit of the result; continuing with `MODE/C` uncovers it.
- The stopwatch starts again at zero after 23:59'59.99 and keeps running. It measures with the clock of
  the computer: setting that clock changes a running measurement.
- The time goes on while it is set, also the minutes; `0` for the seconds keeps the values entered.
  An alarm or time signal due at the minute reached by rounding up with `0` does not sound.
- `■ PM` still switches AM/PM when the minutes have been entered and the date, which does not show it,
  blinks.
- The dual time is independent of the time: setting the time does not change it. Only `0` for the
  seconds moves both when it rounds up.
- Setting the alarm time switches the alarm on.
- The automatic return drops the values of a setting that was not ended with `ADJ`.
- Values that do not exist after setting are corrected: hours and minutes to their maximum, the month
  to 1 to 12, the day to the last day of the month.
- The calendar shows month and day without leading zeros; while setting, all digits are shown.
- A computer that was suspended does not sound alarms or signals for the time it missed.
- The watch keeps its own time: as soon as any setting has been changed, it does not follow daylight saving changes of
  the computer. The stopwatch starts at zero after every start.

## Requirements

JDK 27 as `JAVA_HOME` (Maven runs on it) and as a toolchain in `~/.m2/toolchains.xml` (compiling, tests, running and
packaging use it).

## Build and run

| Command | Result |
|---|---|
| `./mvnw verify` | Compiles (warnings are errors), checks the code style with Checkstyle, runs the tests, checks the Javadoc for completeness |
| `./mvnw compile exec:exec` | Starts the watch |
| `./mvnw -Ppackage package` | Runtime image (`target/image`), application folder (`target/dist/Casio CA-53W-1`) and its ZIP |

## Releases

A release is a commit whose POM carries the version without `-SNAPSHOT`, with a tag `vX.Y.Z` on it (numbers only, as
jpackage requires). The property `app.version` never has the suffix and must already be the release version. To release
`1.0.0` from an up-to-date `main` without local changes (the quotes are for PowerShell):

```
./mvnw versions:set "-DnewVersion=1.0.0" "-DgenerateBackupPoms=false"
./mvnw verify
git commit -am "Release 1.0.0"
git tag v1.0.0
./mvnw versions:set "-DnewVersion=1.0.1-SNAPSHOT" "-DgenerateBackupPoms=false"
./mvnw versions:set-property "-Dproperty=app.version" "-DnewVersion=1.0.1" "-DgenerateBackupPoms=false"
git commit -am "Start development of 1.0.1"
git push origin main v1.0.0
```

The tag starts `release.yml`, which stops if the tag, the project version and `app.version` differ. It builds, tests
and publishes a GitHub release with unsigned ZIPs for Windows and Linux (x64). Afterwards, complete the release notes on
GitHub: the generated ones list only pull requests. If the workflow fails because of the code, fix it and release the
next version instead of moving the tag.

## License

MIT, see `LICENSE`. CASIO is a trademark of CASIO Computer Co., Ltd.; this project is not affiliated
with CASIO.
