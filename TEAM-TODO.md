# Next Up: who does what for Deliverable 5

**We present on Fri Dec 4, at the start of lab (1:25 PM).** Aditya has an excused absence, so Nicolas, Al-Farouq, and Ha Minh present and demo. The code, README, and slides are done; what's left is below.

## ✅ Done (Aditya)

- [x] All three stretch goals: the Swing board, two TA desks, and save/restore, with tests
- [x] The window app (`Runner`) replaces the terminal menus; the D4 terminal version is kept as `ConsoleRunner`
- [x] 117 tests pass
- [x] README: run instructions, the D5 design reflection, attribution for every file, the GenAI note, and the demo scripts
- [x] Slides: `slides/NextUp-D5-3min.pdf` and `slides/NextUp-D5-10min.pdf`, repo link on the title slide, timings and speakers in the corner of each slide

## Everyone: before Friday

| # | Task | Who |
|---|---|---|
| 1 | **Upload the slide deck to Canvas** (Project 3 - Deliverable 5 - Final Build & Presentation). One upload for the group. Use the 3-minute or 10-minute PDF, whichever the TA wants. | Aditya, or anyone if he hasn't |
| 2 | **Write your own writeup** in `writeups/` (½–1 page, see `writeups/README.md`) and commit it under your own GitHub account | Everyone |
| 3 | **Al-Farouq: sign the Honor Pledge** in `StudentView`, `TaView`, `ViewTest`, and `ConsoleInputTest`. Only you can sign it. | Al-Farouq |
| 4 | **Rehearse** the demo in the README ("Our demo (window app)") at least twice, timed. Swap who drives. | Nicolas, Al-Farouq, Ha Minh |
| 5 | **Submit your own GenAI transcript** on Canvas (Project 3 - Deliverable 5 - GenAI Transcript) | Everyone |

## On Friday, before you start

1. **Pull** (right-click NextUp → Team → Pull), then right-click NextUp → **Refresh**.
2. **Run the tests once** (right-click `src` → Run As → JUnit Test). You should see 117 green.
3. **Delete `nextup-line.txt`** from the project folder if it's there, so the line starts empty.
4. Run **`src/nextup/controller/Runner.java`** as a Java Application. Maximize the window.

## If something goes wrong in the demo

| What you see | What to do |
|---|---|
| The app opens with old students in it | That's save/restore working. Click **Close the line** twice (after finishing the desks), close the window, and run `Runner` again for an empty line. |
| `UnsupportedClassVersionError` | Project → Clean, then run again. |
| Can't log in after restarting | The PIN is never saved. Set it again under **Choose a TA PIN**. |
| Estimates say "estimate after first student" | No one has been finished yet. Call and **Finish** one student first. |
| Estimates say "about 1 min left" | Expected in a fast demo: sessions take seconds, and estimates round up to whole minutes. |

## Don't break these

1. **Don't edit code on Friday.** It's tested and pushed. If you find a problem, say what it is in the demo instead.
2. **Commit as yourself.** Your name on your writeup commit counts toward the 50% rule.
