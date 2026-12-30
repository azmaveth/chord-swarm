# Chord Swarm

An Android game that teaches you to type on a [Twiddler](https://www.mytwiddler.com/), the one-handed chording keyboard,
together with the keyboard layout it teaches.

![Learning a chord, brackets, word chords, the results page and the chord chart](chord-swarm/docs/screens.png)

Moths named after software bugs fly at your lamp. You catch each one by typing its letters.
[Watch a short clip](chord-swarm/docs/demo.mp4).

## The game

- **26 levels**: single letters, letters that share the space key, punctuation and capitals, numbers and code symbols, arrows,
  then 19 chords that type a whole word or letter group at once.
- **A finger diagram** drawn from behind, as you see the Twiddler while typing with your left hand. A short bar is a curled
  finger, a long one a reach. It appears later as you learn a key, and comes back after a mistake.
- **Corrections about your fingers**, such as "That was o. Your middle finger reached too far. Stay home."
- **Your pace**: the speed follows how long you take per key.
- **Night shift**, an endless mode that leans on your weakest keys, and a **chord chart** that shows any chord you press.
- No account, no ads, no network permission. Progress stays on the phone.

It needs Android 10 or later. Without a Twiddler you can press chords on the screen with several fingers.

### Install it

Download `chord-swarm-<version>.apk` from the [latest release](https://github.com/azmaveth/chord-swarm/releases/latest) on your
phone and open it. Android asks you to allow installs from your browser the first time. The game has no network access, so it
cannot update itself: install a newer release over the old one and your progress stays.

To build it yourself, see [chord-swarm/README.md](chord-swarm/README.md).

The diagram and the instructions assume the left hand. The game only teaches the layout below, so load that first.

## The layout

The letters are stock **TabSpace**, unchanged. On top of it:

- **Phone keys**: the three mouse buttons send F1, F2 and F3 in place of clicks, and Num + Alt + a finger key sends F4 to F12.
  A key remapper such as [Key Mapper](https://github.com/keymapperorg/KeyMapper) can turn those into voice input, send, or opening an app.
- **Stage 2** adds 19 of TabSpace's word chords (the, and, ing, er, in, ...). It moves nothing you already learned.

| File | For |
|---|---|
| [`twiddler3/stage1/twiddler.cfg`](twiddler3/stage1/twiddler.cfg) | Twiddler 3, letters and symbols |
| [`twiddler3/stage2/twiddler.cfg`](twiddler3/stage2/twiddler.cfg) | Twiddler 3, plus the word chords |
| [`twiddler4/1.cfg`](twiddler4/1.cfg), [`twiddler4/2.cfg`](twiddler4/2.cfg) | The same two for the Twiddler 4. **Not tested on a device.** |
| [`cheatsheet.html`](cheatsheet.html) | Printable chart for the Twiddler 3 |
| [`build_layout.py`](build_layout.py) | Writes all four config files. Edit this to change the layout. |

### Loading it on a Twiddler 3

You need firmware 0.12 or later. Num + Shift + middle finger curled in types the version.

1. If you use a MacBook, unplug its charger first. [The maker warns](https://www.mytwiddler.com/doc/doku.php?id=getting_started) that some supply up to 20 V over USB.
2. Switch the Twiddler on and connect it by USB. Its config cannot be changed over Bluetooth.
3. Back up the `twiddler.cfg` on the drive that appears, then copy the stage 1 file over it.
4. **Eject the drive before you unplug it.** Losing power during a write can corrupt the Twiddler's memory.

## Credits and license

The TabSpace layout is by Brandon Craig Rhodes, who explains its design in
[The TabSpace Twiddler Key Assignments](https://rhodesmill.org/brandon/projects/tabspace-guide.pdf) (1999). It is his work and is
not covered by the license here.

Everything else in this repository is under the [MIT License](LICENSE), except the fonts (Alegreya, Alegreya Sans and
JetBrains Mono), which are under the [SIL Open Font License](chord-swarm/licenses/), and the Gradle wrapper, which is under
the Apache License 2.0.

This project is not affiliated with Tek Gear, the maker of the Twiddler.
