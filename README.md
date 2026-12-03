# Next Up

**CS 2114 Project 3, Group 93:** Aditya Banerjee, Nicolas Marchese, Al-Farouq Mohamed, Ha Minh Nguyen

Next Up is a desktop app for running an office-hours line on one shared laptop. Students join with their name and question and get a private ticket number; they can leave early with it. Up to **two TAs** log in with a PIN and each call, finish, or put back students at their own desk. A live board shows who each desk is helping, who is next, and a wait-time estimate for every student. The line is **saved after every change and restored when the app restarts**, so nobody loses their spot. When the TA closes the line, the board shows how many students were helped and the average wait.

The line is a **queue we wrote ourselves**: `LinkedDeque<T>`, a doubly linked deque with sentinel nodes. The app follows **MVC**. The model (`nextup.model`) knows nothing about the controller or views and tells them about changes only through the `LineObserver` interface.

![System diagram](docs/system-diagram.png)

## Project layout

| Package | Classes | Role |
|---|---|---|
| `nextup.model` | `LinkedDeque<T>`, `HelpRequest`, `OfficeHoursLine`, `LineObserver`, `LineSnapshot`, `LineEntry`, `TimeSource`, `LineRuleException` | The line and all its rules, including the two TA desks and turning the line into save text and back. No view, no controller, no `System.out`. |
| `nextup.model` (test helpers) | `FakeTimeSource`, `RecordingObserver` | A clock tests set by hand, and an observer that counts updates. |
| `nextup.controller` | `LineController`, `ActionResult`, `LineFile`, `Runner`, `ConsoleRunner` | Carries actions to the model, owns TA login, saves and restores the line file, and wires the program (`Runner` opens the window; `ConsoleRunner` is the D4 terminal version). |
| `nextup.view` | `MainWindow`, `StudentPanel`, `TaPanel`, `BoardView`, `Theme`; `StudentView`, `TaView`, `ConsoleInput` | The window: student panel, TA desks, and live board. The terminal screens from D4 are kept for `ConsoleRunner`. |
| `nextup.demo` | `ModelDemo` | Runs the model alone, with no view. |

## How to run

**Setup:** import this folder into Eclipse as an existing project. `CS2-Support` must be in the workspace, since it provides `student.TestCase` and JUnit.

### The model, with no view

- **Tests:** right-click `src/nextup/model`, then Run As → JUnit Test. `OfficeHoursLineTest`, `ModelTypesTest`, and `LinkedDequeTest` create no view, controller, or `Scanner`. `ModelBoundaryTest` reads the model's source files and fails if any of them imports `nextup.view` or `nextup.controller`, or uses `System.out`.
- **Driver:** run `src/nextup/demo/ModelDemo.java` as a Java Application. It walks the whole MVP path and five bad inputs against the model only, and prints the snapshot the model sends after each change:

```
> Ana, Ben, and Cal join
  now helping: nobody | waiting: 1.Ana(0m) 2.Ben(0m) 3.Cal(0m) | helped 0, avg 0.0 min
> Bad input: " ana " joins again
  refused: You're already in line at #1.
...
> Dee joins: Cal is ~4 min away, Dee ~8 (the wait-time estimate)
  now helping: nobody | waiting: 1.Cal(7m, est 4m) 2.Dee(0m, est 8m) | helped 1, avg 3.0 min
...
> TA closes the line
  now helping: nobody | waiting: | helped 3, avg 5.3 min | CLOSED
```

### The app (the window)

Run `src/nextup/controller/Runner.java` as a Java Application. Everything happens in one window: students on the top left, the TA desks below them, and the live board on the right for the room to see.

| Step | Do this | You see |
|---|---|---|
| 1. A student joins | Type a name (`Ana`) and a question (`Recursion?`), then **Join the line** (or press Enter) | `You're #1. Your ticket is 6916.` The board lists `1. Ana (estimate after first student)`, names only. |
| 2. The TA sets a PIN (first run only) | Type `1234` under **Choose a TA PIN**, then **Set PIN** | The login card |
| 3. The TA logs in | Type `1234`, then **Log in** | Two desk boxes with **Call next**, **Finish**, and **Put back** |
| 4. Two TAs call students | **Call next** at Desk 1, then at Desk 2 | The board's **Now helping** shows `Desk 1: Ana` and `Desk 2: Ben`. Each desk box shows its student's question. |
| 5. Finish | **Finish** at either desk | `Desk 1 is free.` Helped goes up, and every waiting student gets an estimate like `about 3 min left`. With two TAs working, estimates are halved. |
| 6. Leave early | Type the ticket under **Your ticket number**, then **Leave the line** | `You left the line.` |
| 7. Close the line | **Close the line**, then **Click again to close** | The board shows `Line closed` and the final totals. Closing logs the TA out. |
| 8. Start a new line | Type the TA PIN under **Start a new line: TA PIN**, then **Start a new line** | An empty, open line with the stats back at zero. Log in again to run it. |

**Save and restore:** the line is written to `nextup-line.txt` (in the folder the app runs from) after every change. Close the window or even kill the program, run `Runner` again, and the board says `Restored the line: 3 waiting.` with everyone in the same order with the same tickets. A damaged file is kept as `nextup-line.txt.bad` and a new line starts; a closed session also starts a new line. The TA PIN is never saved, so each session's TA chooses it again.

Buttons that can't do anything right now are turned off (for example, Finish at a free desk), and every refused action shows the model's reason in red under the panel, so bad input never crashes the app.

### The terminal version (D4)

Run `src/nextup/controller/ConsoleRunner.java`. This is the D4 program: the student and TA menus in the terminal, one TA desk, plus the Swing board in its own window. It does not save the line.

### From a terminal, without Eclipse

```
cp <workspace>/CS2-Support/student.jar .
javac -d out -cp student.jar $(find src -name '*.java')
java -cp out nextup.demo.ModelDemo
java -cp out nextup.controller.Runner
java -cp out nextup.controller.ConsoleRunner
java -Djava.security.manager=allow -cp out:student.jar org.junit.runner.JUnitCore \
  nextup.model.LinkedDequeTest nextup.model.OfficeHoursLineTest nextup.model.ModelTypesTest \
  nextup.model.ModelBoundaryTest nextup.controller.LineControllerTest \
  nextup.controller.BadInputTest nextup.view.ConsoleInputTest nextup.view.ViewTest \
  nextup.view.BoardViewTest nextup.model.TwoDeskTest nextup.model.SaveRestoreTest \
  nextup.controller.LineFileTest nextup.controller.DeskControllerTest nextup.view.WindowTest
```

(`-Djava.security.manager=allow` is needed only on Java 18 or newer.)

**Build into `out`, not `bin`.** `bin` is Eclipse's folder. A terminal `javac` on a newer Java than Eclipse's writes class files Eclipse can't load, and Eclipse then fails with `UnsupportedClassVersionError` until you run Project → Clean.

## Reflection

*This is our final (D5) README. The first part covers the D4 change feature; "What the D5 stretch goals did to the design" covers the final build. Our Deliverable 3 Reflection and Next Steps are kept at the end, under "Deliverable 3 record" (D3 was graded Exceeds).*

### How our design absorbed the change

**The change feature: wait-time estimates**, the one we named in D3. Each waiting student sees about how long until they're called: their position times the average length of a finished help session (from `callNext` to `finishCurrent`), rounded up to a whole minute. Until someone has been helped, there is nothing to base it on, so the estimate is `-1` and the screens say so.

**Prediction (D3) vs. what actually changed:**

| Class | D3 prediction | What actually changed | Matched? |
|---|---|---|---|
| `OfficeHoursLine` | Yes: field `totalHelpMillis`, `finishCurrent()` adds to it, new private `estimateMinutes(int)`, `getSnapshot()` passes it into each `LineEntry` | Exactly those four. Two small extras: the private helper `toEntry` takes the estimate as a parameter, and `putBack`'s Javadoc now says a put-back is not a finished session | ✅ |
| `LineEntry` | Yes: field `estimatedWaitMinutes`, constructor parameter, getter `getEstimatedWaitMinutes()` | Exactly those three. The constructor also rejects estimates below `-1` | ✅ |
| `StudentView`, `TaView` | Yes: print "about N min" or the no-estimate text | Both views display the estimate or the first-session message in `update`. The student screen displays names and the TA screen also displays questions. | ✅ |
| `LineSnapshot` | No | Unchanged. The estimate rides along inside each `LineEntry` | ✅ |
| `LineController`, `ActionResult` | No | No code changed. `git diff ca5c846 -- src/nextup/controller/LineController.java src/nextup/controller/ActionResult.java` shows only the filled-in LLM Statement in the header comment. The new `BadInputTest` drives the controller as it was, with no new method | ✅ |
| `LinkedDeque`, `HelpRequest`, `LineObserver`, `TimeSource`, `ConsoleInput`, `Runner` | No | Unchanged after the views were merged. `git diff ca5c846` on all six files shows no code change (only the header comments of `Runner` and `ConsoleInput`, and `ConsoleInput`'s `@author` line). This row describes D4; the D5 Swing board later added its wiring to `Runner` | ✅ |

**Not in the prediction (what surprised us):**
- **`ModelTypesTest`:** adding one constructor parameter to `LineEntry` meant editing all **nine** existing `new LineEntry(...)` calls in this test. The prediction listed the new test cases but not this ripple.
- **`ModelDemo`:** we changed it to print the estimate, so the "model alone" demo shows the feature. It isn't part of the app, so the prediction didn't list it either way.
- **`StudentView`, `TaView`:** we expected to change only what the views displayed, but we also changed when they displayed it. Removing the cached snapshots meant rendering directly in `update()` and removing the separate Show the line option. This kept the views from storing a copy of the model's state.
- **`ViewTest` scripts:** the views moved TA login from student option `4` to `3` when Show the line was removed. Every scripted test that logged in as TA had to change its `4` to `3`. That is a view change rippling into view tests only, but the prediction didn't list it.
- **`Runner` and the stretch goal:** in D3 we predicted no change to `Runner` because the wait-time estimate adds no new object: it travels inside `LineEntry` to observers that already exist. That held, and the estimate never touched `Runner`. Then we built the Swing board early, which is a different kind of change: a new view. `Runner` is the one place that creates objects and connects them, so a new observer has to be added there. The change stopped at that one spot, with no change to the model or controller. What we learned: a new field flows through the snapshot, while a new view costs only its own class and its wiring in `Runner`.
- **No surprise in the controller:** all 13 `BadInputTest` cases passed against the D3 controller on the first run. The estimate added no new way for input to go wrong that the controller had to catch.

### Did the change cross the model/view line?

The estimate is computed entirely in the model, in the private `estimateMinutes`. It reaches the views the same way every other number does: inside `LineEntry`, through `update(LineSnapshot)`. The views use no new import and call no new model method beyond one getter, and `ModelBoundaryTest` still passes. Both views render directly from the callback and retain no snapshot or queue data. The student view uses a local loop-exit flag set by the close notification. The views needed no other model API.

### What changed from our D3 plan

| D3 plan | What we did | Why |
|---|---|---|
| The plan didn't say what the student being helped shows | Their estimate is `0` | They aren't waiting anymore, and `-1` would wrongly say "no estimate yet" |
| "Rounded up to minutes" | Kept, and tested (`testEstimateRoundsUp`: one 90-second session puts the front of the line at 2 minutes, not 1) | Rounding down would promise "0 min" to the front of the line after short sessions |
| New tests in `OfficeHoursLineTest` and `ModelTypesTest` | All of those, plus a new test file, `BadInputTest`, with one test per row of our validation table | The D4 rubric's Exceeds box for bad input is "each bad-input case has a test" |
| No change to `LinkedDequeTest` | Added `testInterleavedOrder` | The D4 rubric's Exceeds box for JUnit tests is "order after interleaved enqueues and dequeues" |
| Both views print estimates, and the student menu gets a screen heading | The observer callback redraws the active queue and the menus are labeled Student and TA. Student option 3 is now TA login. | Drawing from notifications let us remove both cached snapshots and the separate Show the line option. Switching roles displays the new menu immediately and the queue redraws on the next successful line action. |

### What doesn't work yet

**All 121 tests pass (run Dec 2, in Eclipse and from a terminal, with and without a screen):** 8 `LinkedDequeTest`, 24 `OfficeHoursLineTest`, 8 `ModelTypesTest`, 1 `ModelBoundaryTest`, 12 `TwoDeskTest`, 11 `SaveRestoreTest`, 8 `LineControllerTest`, 13 `BadInputTest`, 6 `LineFileTest`, 5 `DeskControllerTest`, 3 `ConsoleInputTest`, 5 `ViewTest`, 6 `BoardViewTest`, and 11 `WindowTest`.

**What we ran in the window app (`Runner`), all with no crash:** six students join; the TA sets a PIN and logs in; both desks call a student, one finishes, and the waiting students get estimates that are halved with two TAs working; a blank name and Call next at a busy desk each show their message in red; the program is killed and restarted and the line comes back in the same order; a damaged save file is kept as `nextup-line.txt.bad` and a new line starts; the line closes and shows the final totals, and the TA PIN starts a new, empty line.

**What we ran in the D4 terminal program (now `ConsoleRunner`), all with no crash:**
- **The demo path:** set PIN `1234`; Ana and Ben join; Ben sees "estimate after first student"; the TA logs in, calls Ana, and finishes her; Ben then sees "about 1 min left"; the TA calls and finishes Ben, then closes the line, and the final stats print.
- **The demo's bad inputs:** `abc` at the menu, a blank name, a wrong PIN, and Call next while helping. Each prints its message ("Enter a number 1 to 3.", "Name can't be blank.", "Wrong PIN", "Finish with Ben first.").

**Not working yet or missing:** nothing fails. One limit to know for the demo:
- Wait times and estimates are whole minutes, so a quick hand run shows `0 min` waits and "about 1 min left". The tests use `FakeTimeSource` to check real numbers (`testEstimateAfterTwoSessions`).

### What design change would make the next feature cheaper

One design change that would make future features cheaper is using the Builder pattern to construct `LineEntry` objects. Adding the estimated wait time required us to change the constructor and update every existing constructor call, even in tests unrelated to the new feature. A builder would allow us to add optional fields with default values without changing existing calls. This would reduce the number of files affected by future features while keeping `LineEntry` immutable and preserving our existing MVC separation.

### What the D5 stretch goals did to the design

We built all three D1 stretch goals for the final build. The table shows where each one landed, using the same check as the D4 prediction.

| Stretch goal | Classes that changed | Classes that did not |
|---|---|---|
| **Live Swing board** | New view `BoardView`; one line in `Runner` to add it as an observer | Every model and controller class |
| **Two TAs, one line** | `OfficeHoursLine` (one "now helping" slot per desk), `LineSnapshot` (one entry per desk), `LineController` (desk versions of Call next, Finish, Put back), and the views that show desks | `LinkedDeque`, `HelpRequest`, `LineEntry`, `LineObserver`, `ActionResult`. The old no-argument methods mean desk 1, so all 70 D4 tests passed with no edits |
| **Save and restore** | `OfficeHoursLine` (`toSaveText`, `fromSaveText`), and a new controller class `LineFile` | Every view. `LineFile` is just one more `LineObserver`, so it saves after every change without the model knowing a file exists |
| **The window replaces the terminal** | New views `MainWindow`, `StudentPanel`, `TaPanel`, `Theme`; a new `Runner`. The D4 `Runner` was renamed `ConsoleRunner` | The model. The window panels call the same `LineController` methods the terminal menus called |

**What this taught us:**
- **The observer list was the most useful seam we designed.** Three new things (the board, the save file, the window panels) plugged in as observers. None of them needed the model to change.
- **A new rule costs more than a new screen.** Two desks was the only stretch goal that reached into the model, the snapshot, and the controller at once, because it changed a rule of the line ("one student is being helped") instead of only how the line is shown.
- **Keeping the old method names saved us.** Adding `callNext(int desk)` next to `callNext()` instead of replacing it meant no D4 test or view had to change.
- **Save/restore reuses the model's own checks.** `fromSaveText` rejects a hand-edited file with the same rules `join` uses, so a damaged file can't put the line into a state the app couldn't reach by clicking.

## Next Steps

### What's left for the final build (D5), in order

| # | Item | Owner |
|---|---|---|
| 1 | Code: done. All 121 tests pass, and all three stretch goals work in the window app | Aditya (**done**) |
| 2 | Slide deck (PDF) with the repo link on the title slide, uploaded to Canvas; a 3-minute and a 10-minute version are in `slides/` | Aditya (**done**); one person uploads |
| 3 | Individual writeups in `writeups/` (see `writeups/README.md`) | Everyone, each their own |
| 4 | Rehearse the demo below, timed, with a different person driving each time | Nicolas, Al-Farouq, Ha Minh (Aditya has an excused absence on Dec 4) |

### Stretch goals

| Stretch goal (D1) | Decision |
|---|---|
| Wait-time estimates | **Done.** It was our D4 change feature. |
| Live "Now Helping" Swing board | **Done (D5). Owner: Aditya.** `BoardView` is a third `LineObserver` in the same program as the terminal views. `Runner` creates it and adds it as an observer; the model and controller did not change. The terminal keeps the main thread, `update` hands each immutable `LineSnapshot` to Swing with `SwingUtilities.invokeLater`, and the board stores no copy. `BoardViewTest` checks the board text and updates without opening a window. |
| Two TAs, one line | **Done (D5).** `OfficeHoursLine` holds one "now helping" slot per desk (`DESKS = 2`); `callNext(desk)`, `finishCurrent(desk)`, and `putBack(desk)` work on one desk, and the old no-argument methods mean desk 1, so every D4 test still passes unchanged. `LineSnapshot` carries one entry per desk. Estimates divide by the number of desks that have called someone, so one TA alone still gets the one-TA estimate. Tests: `TwoDeskTest`, `DeskControllerTest`. |
| Save and restore the line | **Done (D5).** The model turns the whole line into text and back (`toSaveText`, `fromSaveText`), checking every saved value with the same rules `join` uses. `LineFile` (controller) is an observer that writes the file after every change and restores it at startup; a missing, damaged, or unreadable file starts a new line with a message instead of crashing. Tests: `SaveRestoreTest`, `LineFileTest`. |

### Our demo (window app)

**Before you start:** pull, then in Eclipse right-click NextUp → Refresh. Run the tests once (right-click `src` → Run As → JUnit Test) so the green bar is ready to show. Delete `nextup-line.txt` from the project folder if it is there, so the app starts with an empty line. Run `src/nextup/controller/Runner.java` as a Java Application.

**3-minute version**

| Time | What we show | Who drives |
|---|---|---|
| 0:00–0:20 | **What it is:** one laptop runs office hours. Students join, two TAs help, and a board shows the room who's next. | Nicolas |
| 0:20–1:10 | **Students join:** Ana, Ben, Cal, and Dee join with a question each; each gets `You're #N. Your ticket is ...`. The board shows names only, never questions. Bad input: click **Join** with a blank name and read the red `Name can't be blank.` | Al-Farouq |
| 1:10–2:00 | **Two TAs:** set PIN `1234`, log in. **Call next** at Desk 1 and Desk 2: the board shows `Desk 1: Ana`, `Desk 2: Ben`, and each desk box shows its student's question. **Finish** at Desk 1: Cal and Dee now get estimates (`about 1 min left`), divided by the two desks working. Point out that **Call next** at a busy desk is turned off. | Al-Farouq |
| 2:00–2:30 | **Save and restore:** close the window and run `Runner` again. The board says `Restored the line: ...` with everyone in the same order. (The PIN is never saved, so set it again.) | Ha Minh |
| 2:30–2:50 | **Tests:** show the green bar, 121 tests. Name `TwoDeskTest`, `SaveRestoreTest`, and `BadInputTest`. | Ha Minh |
| 2:50–3:00 | **Close the line:** finish the desks, **Close the line** twice, and read the final totals. One sentence on MVC: the panels only call the controller, and every screen and the save file update through `LineObserver`. | Nicolas |

**10-minute version:** the same demo in the middle, with slides around it. The timings are on each slide of `slides/NextUp-D5-10min.pdf`.

| Time | Part | Who |
|---|---|---|
| 0:00–1:00 | The problem and what Next Up does | Nicolas |
| 1:00–2:30 | Design: MVC, the observer, and our own queue (`LinkedDeque`) | Ha Minh |
| 2:30–3:30 | D4 change feature: our prediction vs. what changed | Nicolas |
| 3:30–5:00 | The three stretch goals and where each landed in the design | Al-Farouq |
| 5:00–8:00 | Live demo (the 3-minute script above, slower) | Al-Farouq drives, Ha Minh narrates |
| 8:00–9:00 | Tests and bad input | Ha Minh |
| 9:00–10:00 | What we learned and what we'd change | Nicolas |

### Who does what

| Item | Owner |
|---|---|
| Model: wait-time estimates and their tests, `ModelDemo` | Aditya (**done**) |
| Views: show the estimate, keep no copy of model state, `ViewTest` cases | Al-Farouq (**done**) |
| `testInterleavedOrder`, Reflection: "what would make the next feature cheaper" and "what surprised us" | Nicolas (**done**) |
| `BadInputTest`, the "Bad input → test" table, confirm the controller is unchanged | Ha Minh (**done**) |
| D5 stretch goal: Swing `BoardView`, its `Runner` wiring, and its tests | Aditya (**done**) |
| D5 stretch goals: two TA desks, save and restore, the window app, and their tests | Aditya (**done**) |
| D5 slide deck (3- and 10-minute versions) | Aditya (**done**) |
| D5 presentation and demo on Dec 4 | Nicolas, Al-Farouq, Ha Minh |
| D5 individual writeups | Everyone |

### Bad input → test

Every test below passes. Each `BadInputTest` case runs through the controller with the real model, the same path `Runner` uses.

| Bad input (from our D2 validation table, plus D4) | Test |
|---|---|
| Blank name or question | `BadInputTest.testBlankNameOrQuestion` |
| Joining twice | `BadInputTest.testJoinTwice` |
| Call next, finish, or put back on an empty line | `BadInputTest.testEmptyLineTaCommands` |
| Wrong or used ticket | `BadInputTest.testWrongOrUsedTicket` |
| Ticket text is not a number | `BadInputTest.testTicketNotANumber` |
| Invalid menu choice (`9`, `abc`) | `ConsoleInputTest.testReadMenuChoice` |
| Extremely long name or question | `BadInputTest.testTooLong` |
| Flooding the line | `BadInputTest.testFloodTheLine` |
| Removing someone else | `BadInputTest.testRemoveSomeoneElse` |
| TA commands without logging in, wrong PIN | `BadInputTest.testTaCommandsWhileLoggedOut` |
| Newlines, tabs, control characters | `BadInputTest.testControlCharacters` |
| Call next or close while helping, close twice, join after close | `BadInputTest.testWrongOrderTaCommands` |
| Bad PIN at startup | `BadInputTest.testBadPin` |
| Input ends (Ctrl+D) | `ConsoleInputTest.testReadMenuChoiceEndOfInput` |
| **New in D4:** estimate before anyone has been helped | `BadInputTest.testEstimateWithNobodyHelped`, `OfficeHoursLineTest.testEstimateBeforeAnyHelp` |
| **New in D4:** an estimate below `-1` | `ModelTypesTest.testLineEntryBadInput` |
| **New in D5:** a desk that doesn't exist, a busy desk, a free desk | `TwoDeskTest.testBadDeskNumber`, `TwoDeskTest.testBusyDeskRefused`, `TwoDeskTest.testFreeDeskRefused`, `DeskControllerTest.testDeskBadInput` |
| **New in D5:** closing while a desk is busy | `TwoDeskTest.testCloseNeedsBothDesksFree`, `WindowTest.testCloseRefusedWhileHelping` |
| **New in D5:** a damaged, hand-edited, or foreign save file | `SaveRestoreTest` (8 bad-file tests), `LineFileTest.testDamagedFileKept` |
| **New in D5:** a save file that can't be read or written | `LineFileTest.testUnreadableAndUnwritable` |
| **New in D5:** starting a new line while the line is open, or with the wrong PIN | `TwoDeskTest.testStartNewLineWhileOpen`, `DeskControllerTest.testStartNewLine`, `WindowTest.testStartNewLineButton` |
| **New in D5:** blank name, letters as a ticket, and a short PIN typed into the window | `WindowTest.testJoinBlankName`, `WindowTest.testLeave`, `WindowTest.testPinAndLogin` |

## Attribution

One row per class and test file. "How" means wrote, revised, reviewed, tested, or GenAI-assisted.

| File | Who | How |
|---|---|---|
| `model/LinkedDeque.java` | Nicolas Marchese, Ha Minh Nguyen | Method bodies written with GenAI (ChatGPT) and committed by Ha Minh. Skeleton (signatures and Javadoc) generated by Aditya with Claude from our D2 spec. |
| `model/LinkedDequeTest.java` | Nicolas Marchese, Ha Minh Nguyen | Tests written with GenAI (ChatGPT) and committed by Ha Minh. Test names and cases from our D2 test plan, laid out by Aditya with Claude. D4: Nicolas used ChatGPT to implement `testInterleavedOrder` using the cases laid out by Aditya with Claude. |
| `model/OfficeHoursLine.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed and tested by Aditya. D4: wait-time estimates added with Claude from our D3 prediction; reviewed and tested by Aditya. D5: two TA desks and save/restore added with Claude; reviewed and tested by Aditya. |
| `model/HelpRequest.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed and tested by Aditya. |
| `model/LineEntry.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed and tested by Aditya. D4: estimate field and getter added with Claude; reviewed and tested by Aditya. |
| `model/LineSnapshot.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed and tested by Aditya. D5: one entry per TA desk, added with Claude. |
| `model/LineObserver.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed by Aditya. |
| `model/TimeSource.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed by Aditya. |
| `model/LineRuleException.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 spec; reviewed and tested by Aditya. |
| `model/FakeTimeSource.java` | Aditya Banerjee | Test helper written with GenAI (Claude); reviewed by Aditya. |
| `model/RecordingObserver.java` | Aditya Banerjee | Test helper written with GenAI (Claude); reviewed by Aditya. |
| `model/OfficeHoursLineTest.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 test plan; reviewed and run by Aditya. D4: five estimate tests from our D3 test list, written with Claude; reviewed and run by Aditya. |
| `model/ModelTypesTest.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 test plan; reviewed and run by Aditya. D4: estimate cases added with Claude. |
| `model/ModelBoundaryTest.java` | Aditya Banerjee | Written with GenAI (Claude) from our D2 test plan; reviewed and run by Aditya. |
| `demo/ModelDemo.java` | Aditya Banerjee | Written with GenAI (Claude); reviewed and run by Aditya. D4: shows the estimate, revised with Claude. |
| `controller/ActionResult.java` | Ha Minh Nguyen | Written by Ha Minh with GenAI (ChatGPT). Skeleton generated by Aditya with Claude from our D2 spec. |
| `controller/LineController.java` | Ha Minh Nguyen, Aditya Banerjee | Written by Ha Minh with GenAI (ChatGPT). Skeleton generated by Aditya with Claude from our D2 spec. D5: Aditya added the desk versions of the TA actions, `hasTaPin`, and `refreshSnapshot` with Claude. |
| `controller/ConsoleRunner.java` | Ha Minh Nguyen, Aditya Banerjee | Written by Ha Minh with GenAI (ChatGPT) as `Runner`, the D4 entry point. Skeleton generated by Aditya with Claude from our D2 spec. D5: Aditya added the Swing board wiring and renamed it `ConsoleRunner` when the window became the main app, with Claude. |
| `controller/Runner.java` | Aditya Banerjee | D5: the window version of the entry point, written with GenAI (Claude); reviewed and run by Aditya. |
| `controller/LineFile.java` | Aditya Banerjee | D5 save/restore stretch goal, written with GenAI (Claude); reviewed and tested by Aditya. |
| `controller/LineControllerTest.java` | Ha Minh Nguyen | Written by Ha Minh with GenAI (ChatGPT). Test names and cases laid out by Aditya with Claude. |
| `controller/BadInputTest.java` | Ha Minh Nguyen | Test bodies and helpers written with GenAI (Claude Code) for Ha Minh, from the cases in each test's comment; reviewed and run by Ha Minh. Test names and cases laid out by Aditya with Claude from our D2 validation table. |
| `controller/LineFileTest.java` | Aditya Banerjee | D5 tests written with GenAI (Claude); reviewed and run by Aditya. |
| `controller/DeskControllerTest.java` | Aditya Banerjee | D5 tests written with GenAI (Claude); reviewed and run by Aditya. |
| `view/ConsoleInput.java` | Al-Farouq Mohamed, Aditya Banerjee | Written by Al-Farouq with GenAI (ChatGPT). Skeleton generated by Aditya with Claude from our D2 spec. Aditya fixed the prompt order in `readLine` after a hand run and, with Claude, filled in the header disclosure and `@author` line for D4. |
| `view/StudentView.java` | Al-Farouq Mohamed, Aditya Banerjee | Written by Al-Farouq with GenAI (ChatGPT). Skeleton generated by Aditya with Claude from our D2 spec. Aditya fixed the average-wait format after the first full run. D4: ChatGPT drafted the estimate display and observer-based redraw for Al-Farouq’s assigned view work. Aditya changed the estimate label to "about N min left" so the unit is clear. |
| `view/TaView.java` | Al-Farouq Mohamed, Aditya Banerjee | Written by Al-Farouq with GenAI (ChatGPT). Skeleton generated by Aditya with Claude from our D2 spec. Aditya fixed the average-wait format after the first full run. D4: ChatGPT drafted the estimate display and observer-based redraw for Al-Farouq’s assigned view work. |
| `view/ConsoleInputTest.java` | Al-Farouq Mohamed, Aditya Banerjee | Written by Al-Farouq with GenAI (ChatGPT). Test names and cases laid out by Aditya with Claude. Aditya added the header disclosure and class comment with Claude for D4. |
| `view/ViewTest.java` | Al-Farouq Mohamed | Written by Al-Farouq with GenAI (ChatGPT). Test names and cases laid out by Aditya with Claude. D4: ChatGPT drafted the deterministic estimate test and the scripted Leave and Put back test from the cases Aditya laid out with Claude. |
| `view/BoardView.java` | Aditya Banerjee | D5 stretch goal, written with GenAI (Claude) from our plan; extended for two desks and the window; reviewed and run by Aditya. |
| `view/MainWindow.java` | Aditya Banerjee | D5 window, written with GenAI (Claude); reviewed and run by Aditya. |
| `view/StudentPanel.java` | Aditya Banerjee | D5 window, written with GenAI (Claude); reviewed and run by Aditya. |
| `view/TaPanel.java` | Aditya Banerjee | D5 window, written with GenAI (Claude); reviewed and run by Aditya. |
| `view/Theme.java` | Aditya Banerjee | D5 window styling, written with GenAI (Claude); reviewed by Aditya. |
| `view/BoardViewTest.java` | Aditya Banerjee | D5 tests written with GenAI (Claude); reviewed and run by Aditya. |
| `view/WindowTest.java` | Aditya Banerjee | D5 tests that type into the window's panels and click their buttons, written with GenAI (Claude); reviewed and run by Aditya. |
| `model/TwoDeskTest.java` | Aditya Banerjee | D5 tests written with GenAI (Claude); reviewed and run by Aditya. |
| `model/SaveRestoreTest.java` | Aditya Banerjee | D5 tests written with GenAI (Claude); reviewed and run by Aditya. |

## GenAI note

Aditya used Claude Code (Anthropic) to set up this repository. It was given our D2 specification and test plan and the D3 instructions and rubric. It generated the skeleton of every class (packages, signatures, Javadoc, and TODO steps) and the test method names and cases for each test file. It then wrote the line half of the model: `OfficeHoursLine`, the small model types, the two test helpers, `ModelDemo`, and the model tests. Aditya reviewed that code and ran the tests; all 28 pass.

**D4:** Aditya used Claude Code again to add the wait-time estimate to the model (`OfficeHoursLine`, `LineEntry`), its tests, and the `ModelDemo` output, following our D3 prediction table. It also laid out the D4 test stubs and TODO steps for the others (`testInterleavedOrder`, the two new `ViewTest` cases, and `BadInputTest`) from the D4 rubric and our D2 validation table. Aditya reviewed the estimate math by hand against the test cases (4- and 6-minute sessions give 5, 10, 15) and ran every test. **Al-Farouq’s D4 work:** OpenAI ChatGPT drafted the Java changes for both views, wrote and ran the view tests with JUnit, and drafted the corresponding README entries. **Nicolas's D4 work:** ChatGPT generated the interleaved queue test from the provided test cases and drafted the corresponding README reflection and attribution entries. **Ha Minh's D4 work:** Claude Code (Anthropic) wrote the 13 `BadInputTest` bodies from the cases in each test's comment, ran the full test suite and the `git diff` check that shows the controller is unchanged, and filled in the matching README rows.

Following the D3 tip, Aditya described our classes to Claude and asked which ones wait-time estimates would force us to edit. Its list was `OfficeHoursLine`, `LineEntry`, and both views, with no controller changes. That list stays on the correct sides of our model/view line, so we kept the feature. Claude's list is the prediction table in the D3 Next Steps, under "Deliverable 3 record".

Nicolas, Ha Minh, and Al-Farouq used ChatGPT (OpenAI) to help complete their parts: the Queue (`LinkedDeque` and its tests), the controller (`ActionResult`, `LineController`, `Runner`, and `LineControllerTest`), and the views (`ConsoleInput`, `StudentView`, `TaView`, and their tests). Each started from the skeleton and the TODO steps in their files, which came from our D2 spec. All 70 D4 tests passed, and the D4 demo path and its bad inputs were run by hand in `Runner` (see "What doesn't work yet").

**D5:** Aditya used Claude Code (Anthropic) to write the Swing board (`BoardView`), then the other two stretch goals and the window: two TA desks in the model and controller, save and restore (`toSaveText`, `fromSaveText`, `LineFile`), the window classes (`MainWindow`, `StudentPanel`, `TaPanel`, `Theme`, and the new `Runner`), and their tests (`BoardViewTest`, `TwoDeskTest`, `SaveRestoreTest`, `LineFileTest`, `DeskControllerTest`, `WindowTest`). The finished app was also run and clicked through: joining, both desks, finishing, killing the program and restoring the line, and starting with a damaged save file. All 121 tests pass. On Dec 2, Claude also added **Start a new line** (`OfficeHoursLine.startNewLine`, `LineController.startNewLine`, and the TA panel form, with tests), changed turned-off buttons so they look turned off, and built the slide decks in `slides/` from this README and screenshots of the running app; Aditya reviewed them.

## Deliverable 3 record

Kept as submitted for D3 (graded Exceeds), so D4 can compare against it.

### D3 Reflection

#### What changed from our specification

Each change lists what prompted it.

**Model: the line (Aditya)**

| What the D2 spec said | What we built | Why (what prompted it) |
|---|---|---|
| `OfficeHoursLine` picks random tickets with "a `boolean[]` and a retry loop." | Added an `int ticketsIssued` field. When all 9000 tickets are used, `join` throws "No tickets are left this session." | While writing `newTicket()` we saw that the retry loop would spin forever once every ticket was used. One counter makes that impossible. |
| The test plan used a fake `TimeSource` and a `RecordingObserver` but did not list them as classes. | Both are real classes in `nextup.model`: `FakeTimeSource` and `RecordingObserver`. | Both `OfficeHoursLineTest` and `LineControllerTest` need them. Two copies would drift apart. |
| The test plan had a "small model types" table but named no test file for it. | Added `ModelTypesTest`. | D3's attribution needs one row per test file, so each test needs a home. |
| The test plan said "search `nextup.model` to check it does not import `nextup.view`..." | That check is now an automatic test, `ModelBoundaryTest`. | A manual search is easy to forget. As a test, it runs every time and names the file that broke the rule. |
| D3 asks for "a tiny driver or a test." | Added `ModelDemo` in its own package, `nextup.demo`. | It prints, and our own rule is that nothing in `nextup.model` uses `System.out`. A separate package keeps that rule true. |
| `join` rules were listed but not their order, and some messages were "a matching message." | The order is: closed, blank, too long, already being helped, already waiting, full. The new messages are "Question can't be blank.", "You're being helped right now.", "The line is closed.", and "The line is already closed." | A test of a student who is already in line *and* hits a full line showed that "The line is full." is the less useful answer. Saying where they are comes first. |
| `LineEntry.minutesWaited` for the student being helped was not defined. | For position 0, it is the wait from join to being called, which stops growing once they're called. | That matches what `finishCurrent` adds to the stats, so the number on screen equals the number in the average. |
| `HelpRequest` checked tickets "1000-9999." | Added public constants `HelpRequest.MIN_TICKET` and `MAX_TICKET`, and `OfficeHoursLine` uses them. | The range was written in two classes. Now it lives in one place. |

**The Queue, controller, and views**

No public method signature changed from the D2 spec in `LinkedDeque`, `LineController`, `ActionResult`, `Runner`, or the views. What did change:

| What the D2 spec said | What we built | Why (what prompted it) |
|---|---|---|
| `LinkedDeque` is a doubly linked deque with sentinels. | Built as specified. It also rejects `null` in `enqueue` and `addToFront`, and `remove(null)` returns `false`. | `remove` finds an entry with `equals`, which a `null` entry can't call. Refusing `null` up front means the loop never meets one. |
| The spec named only the controller's failure messages ("Wrong PIN", "Only a TA can do that.", "Enter your ticket number, like 4821."). | Success messages for every action ("TA PIN set.", "You left the line.", "Now helping: Ana", ...), plus "Enter a PIN with 4 to 8 digits." and "The TA PIN is already set." | `ActionResult` always carries a message, and the view prints it with no logic of its own, so every outcome needed a sentence. |
| `ActionResult` fields | Made both fields `final`. | A result never changes after it's made, so nothing should be able to change it. |
| The spec didn't say what the views do when input ends. | `readMenuChoice` returns `-1` and `readLine` returns `null`, and both views stop cleanly. | Writing `ViewTest` with a scripted `Scanner` showed that every script ends, and the views must not crash when it does. |
| The views print "average wait" from `LineSnapshot`. | They print it with one decimal (`String.format("%.1f", ...)`). | The first full run printed `6.333333333333333E-4 min`, because the model keeps the average as an exact `double`. |

#### Did the model really stand alone?

Yes. `OfficeHoursLineTest` (19 tests) and `ModelTypesTest` (8 tests) run with no view, controller, or `Scanner`. `ModelDemo` drives the full MVP path the same way. `ModelBoundaryTest` checks the source and confirms that no model file imports `nextup.view` or `nextup.controller`, or prints. Nothing had to move across the model/view line to make the model run.

The one dependency we felt was *inside* the model: `OfficeHoursLine` cannot run until `LinkedDeque` works, so its tests stayed red until the Queue was merged.

It was still true after the controller and views were merged. The views import only `LineObserver`, `LineSnapshot`, and `LineEntry` from the model, and never `OfficeHoursLine`, `LinkedDeque`, or `HelpRequest`. Everything the screens needed was already in the snapshot, and nothing was added to the model for them.

#### What happened to our unknowns

These are the five unknowns from our Deliverable 1 scope:

| Unknown (D1) | Status |
|---|---|
| How does a view find out the line changed without the model knowing it exists? | **Figured out.** The Observer pattern from the Week 10 Counter example. `OfficeHoursLine` calls `LineObserver.update(LineSnapshot)` after every change, and both views implement it. |
| How do we unit test wait times that depend on the clock? | **Figured out.** The model asks a `TimeSource` for the time. Tests pass `FakeTimeSource` and set it by hand, so "waited 3 minutes" takes no real time. |
| Should the deque be generic, and which operations do we need? | **Figured out.** It's generic `LinkedDeque<T>`, with `addToFront` (put back), `remove` (leaving early), `toList` (snapshots), and `size`, on top of the core four. |
| How do we make tickets unique but not guessable? | **Figured out.** Tickets are random numbers from 1000 to 9999. A `boolean[]` makes sure none is ever reused, and `LineEntry` has no ticket field, so no screen can show someone else's. |
| Can a terminal `Scanner` loop and a Swing window run at the same time, and on which thread? | **Still open.** Only the Swing-board stretch goal needs it, and the MVP doesn't. |

#### What doesn't work yet

**All 49 tests pass:** 7 `LinkedDequeTest`, 19 `OfficeHoursLineTest`, 8 `ModelTypesTest`, 1 `ModelBoundaryTest`, 8 `LineControllerTest`, 3 `ConsoleInputTest`, and 3 `ViewTest`.

**What we ran in `Runner`, all with no crash:**
- **The MVP path:** set a PIN, two students join, the TA logs in, calls next, puts back, calls again, finishes both, and closes.
- **Every bad input from our D2 validation table:**
  - a PIN that's too short;
  - `abc`, `9`, or a blank line at a menu;
  - a blank name, then "Try again?" and a retry;
  - a name that is only tabs (counts as blank), and a name with a tab and a control character inside (both are removed);
  - a name over 30 characters and a question over 120;
  - joining twice;
  - leaving with a blank ticket, `abc`, a huge number, or a ticket that isn't in line;
  - a wrong or blank PIN;
  - Call next with no one waiting, and Call next or Close while still helping someone ("Finish with Ana first.");
  - Finish or Put back with no one being helped;
  - the 51st student joining a full line;
  - input ending at the PIN prompt, a student menu, or the TA menu.

**Not working yet or missing:**
- The first run printed the average wait as `6.333333333333333E-4 min`. **Fixed** (see the views row above).
- Typing into `Runner` by hand showed every prompt one step late: "Your name:" appeared only after the name was typed. `readLine` checked `hasNextLine()`, which waits for input, before printing the prompt. The tests missed it because their input is all there at the start. **Fixed:** the prompt prints first, on the same line as the answer.
- Wait times use whole minutes, so a short demo shows `0 min` everywhere. This is correct, but the demo needs a waiting student and a few real minutes, or the tests' `FakeTimeSource`, to show a real number.
- The menus are numbers only. Typing `join` instead of `1` is rejected the same way as `abc`.

### D3 Next Steps

#### 1. Finish the MVP (in order)

| # | Item | Owner |
|---|---|---|
| 1 | Turn the hand-run bad-input list above into one scripted test that runs the whole program, so it is checked on every run and not only by hand | Ha Minh |
| 2 | Add `ViewTest` cases for Leave and Put back, which are only exercised by hand today | Al-Farouq |
| 3 | Clean up the screens: show the student's own position after joining, and a header that says which screen (Student / TA) is showing | Al-Farouq |

#### 2. Our change feature: wait-time estimates

Each waiting student sees an estimate of how long until they're called. The estimate is their position times the average length of recent help sessions (the time from `callNext` to `finishCurrent`). This **adds model state and logic**: the model currently tracks waits (join to called), but not how long helping takes. A user reaches it through the controller and views, because it shows up on both screens. It was one of our D1 stretch goals.

**Our prediction, by method:**

| Class | Will change? | Exactly what |
|---|---|---|
| `OfficeHoursLine` | **Yes** | A new field `long totalHelpMillis`. `finishCurrent()` adds `now - calledAtMillis` to it (only finished students count, not put-backs). A new private `int estimateMinutes(int position)` returns `position × totalHelpMillis / helpedCount`, rounded up to minutes, or `-1` when nobody has been helped yet. `getSnapshot()` passes it into each `LineEntry`. |
| `LineEntry` | **Yes** | A new field `estimatedWaitMinutes`, a new constructor parameter, and a new getter `getEstimatedWaitMinutes()`. |
| `StudentView`, `TaView` | **Yes** | The code that draws the line prints "about 6 min" next to each name, or "estimate after first student" when the estimate is `-1`. |
| `LineSnapshot` | No | It already carries a list of `LineEntry`, so the new field rides along. |
| `LineController`, `ActionResult` | No | The estimate is data that flows out through the snapshot. No new action goes in. |
| `LinkedDeque`, `HelpRequest`, `LineObserver`, `TimeSource`, `ConsoleInput`, `Runner` | No | The Queue, the request, the observer contract, and input don't care about estimates. |

If this holds, the feature touches the model and the views but **no controller code and not the Queue**. That is what our model/view line should give us. In Deliverable 4 we will compare this table to what actually changed.

#### 3. Stretch goals

| Stretch goal (D1) | Decision |
|---|---|
| Wait-time estimates | **Committed.** It's our change feature. |
| Live "Now Helping" Swing board | **Deferred until the change feature is done.** A second view would show off the Observer design, but our unknown about running Swing and a `Scanner` together is still open. |
| Two TAs, one line | **Dropped.** It would rework `nowHelping` into a list and every TA command. That's too big alongside the change feature. |
| Save and restore the line | **Dropped.** File I/O adds error cases that have nothing to do with the Queue. |

#### 4. New tests needed

| Test | Cases | Owner |
|---|---|---|
| `OfficeHoursLineTest` | No estimate (`-1`) before anyone is helped. After helping two students for 4 and 6 minutes, position 3 shows 15. A put-back doesn't count as a help session. Estimates update after `leave`. | Aditya |
| `ModelTypesTest` | `LineEntry` with estimate `-1` is allowed; `-2` throws `IllegalArgumentException`. | Aditya |
| `ViewTest` | StudentView prints the estimate, and prints the "after first student" text when it's `-1`. | Al-Farouq |
| `LineControllerTest` | No new cases. This confirms the prediction that the controller doesn't change. | Ha Minh |
| `LinkedDequeTest` | No new cases. | Nicolas |

#### 5. Who does what for D4

| Item | Owner |
|---|---|
| Model changes for estimates and their tests | Aditya |
| View changes for estimates and their tests | Al-Farouq |
| Confirm the controller needed no change, and update the system diagram | Ha Minh |
| Compare the prediction to what actually changed (D4 write-up) | Nicolas |
