#!/usr/bin/env python3
"""Builds Twiddler configs: stock TabSpace (Brandon Rhodes, 1999) plus a phone/agent command layer.

  python3 build_layout.py        writes twiddler4/{1,2}.cfg and twiddler3/stage{1,2}/twiddler.cfg

Chord notation: row (0=mini buttons, 1=index .. 4=pinky) + column (L/M/R as printed in the Twiddler docs).
T1..T4 are the thumb buttons (Num, Alt, Ctrl, Shift).
"""
import os, struct

LETTERS = """
1R <BS>
1M <SPACE>
1L <TAB>
2R i
2M e
2L o
3R n
3M t
3L r
4R a
4M h
4L s
T1+1R <DEL>
T1+1L <ESC>
T1+2R <LEFT>
1R+2R 1
1M+2R c
1L+2R -
T1+2M <UP>
1R+2M 2
1M+2M d
1L+2M <ENTER>
T1+2L <RIGHT>
1R+2L 3
1M+2L u
1L+2L .
T1+3R <PGUP>
1R+3R 4
1M+3R f
1L+3R (
T1+3M <DOWN>
1R+3M 5
1M+3M l
1L+3M )
T1+3L <HOME>
1R+3L 6
1M+3L w
1L+3L ,
T1+4R <PGDN>
1R+4R 7
1M+4R g
1L+4R '
T1+4M <INS>
1R+4M 8
1M+4M m
1L+4M `
T1+4L <END>
1R+4L 9
1M+4L y
1L+4L "
T1+1R+2R <F1>
T1+1R+2M <F2>
T1+1R+2L <F3>
T1+1R+3R <F4>
1R+2R+3R 0
1M+2R+3R b
1L+2R+3R [
1R+2M+3R |
1L+2M+3R /
1R+2L+3R ^
1L+2L+3R !
T1+1R+3M <F5>
1R+2M+3M .
1M+2M+3M p
1L+2M+3M ]
1R+2L+3M +
1L+2L+3M ?
T1+1R+3L <F6>
1R+2M+3L &
1L+2M+3L \\
1R+2L+3L -
1M+2L+3L v
1L+2L+3L ;
T1+1R+4R <F7>
1R+2M+4R ^
1L+2M+4R %
1R+2L+4R %
1L+2L+4R ~
T1+3R+4R <NUMLOCK>
1R+3R+4R <
1M+3R+4R j
1L+3R+4R {
T1+1R+4M <F8>
1R+2M+4M ~
1M+2M+4M q
1L+2M+4M _
1R+2L+4M *
1L+2L+4M #
T1+3M+4M <CAPSLOCK>
1R+3M+4M >
1M+3M+4M k
1L+3M+4M }
T1+1R+4L <F9>
1R+2L+4L /
1M+2L+4L z
1L+2L+4L $
T1+3L+4L <SCROLLLOCK>
1R+3L+4L =
1M+3L+4L x
1L+3L+4L :
T1+1R+2R+3R <F10>
T1+1R+2M+3M <F11>
T1+1R+2L+3L <F12>
1L+2L+3M+4M &
1L+2L+3L+4L @
"""
WORDS = """
2R+3R in
2M+3R en
2L+3R on
2R+3M it
2M+3M te
2L+3M to
2R+3L ri
2M+3L er
2L+3L or
2R+4R ai
2M+4R ea
2L+4R oa
3R+4R an
3M+4R at
3L+4R ar
2R+4M hi
2M+4M he
2L+4M ho
3R+4M hn
3M+4M th
3L+4M hr
2R+4L is
2M+4L es
2L+4L so
3R+4L ns
3M+4L st
3L+4L rs
1M+2M+3R nd
1M+2L+3R of
2R+3R+4R ain
2M+3L+4R are
1M+2R+4M ch
1M+2L+4M qu
2M+3M+4M the
1M+3L+4M wh
1M+2R+3R+4R ing
1M+2M+3R+4R and
1M+2L+3R+4R ong
"""

# Word chords used in stage 2, best first by time saved. Twiddler 4 string offsets are 8-bit, so the table must stay small.
STAGE2 = "the ing er or th and in en an at es it on to st is ea te so".split()

# Command layer. Key Mapper on the phone gives these keys a meaning. F1-F12 rather than F13-F24 because the Twiddler 3's
# RN42 Bluetooth module only documents F1-F12. TabSpace's own Num + number chords send the same keys.
MINI = {"0M": "<F1>", "0L": "<F2>", "0R": "<F3>"}          # voice, send, last app
GRID = ["2R", "2M", "2L", "3R", "3M", "3L", "4R", "4M", "4L"]   # app launcher -> F4..F12

BITS = {"T1": 0, "1R": 1, "1M": 2, "1L": 3, "T2": 4, "2R": 5, "2M": 6, "2L": 7, "T3": 8, "3R": 9, "3M": 10, "3L": 11,
        "T4": 12, "4R": 13, "4M": 14, "4L": 15, "0L": 16, "0M": 17, "0R": 18}
HID = {chr(97 + i): 4 + i for i in range(26)}
HID.update({c: 0x1E + i for i, c in enumerate("1234567890")})
HID.update({"<ENTER>": 0x28, "<ESC>": 0x29, "<BS>": 0x2A, "<TAB>": 0x2B, "<SPACE>": 0x2C, "-": 0x2D, "=": 0x2E, "[": 0x2F,
            "]": 0x30, "\\": 0x31, ";": 0x33, "'": 0x34, "`": 0x35, ",": 0x36, ".": 0x37, "/": 0x38, "<CAPSLOCK>": 0x39,
            "<SCROLLLOCK>": 0x47, "<INS>": 0x49, "<HOME>": 0x4A, "<PGUP>": 0x4B, "<DEL>": 0x4C, "<END>": 0x4D,
            "<PGDN>": 0x4E, "<RIGHT>": 0x4F, "<LEFT>": 0x50, "<DOWN>": 0x51, "<UP>": 0x52, "<NUMLOCK>": 0x53})
HID.update({f"<F{i}>": 0x39 + i for i in range(1, 13)})
HID.update({f"<F{i}>": 0x68 + i - 13 for i in range(13, 25)})
SHIFTED = dict(zip("!@#$%^&*()_+{}|:\"~<>?", "1234567890-=[]\\;'`,./"))


# Bytes 0x60-0x7F. Community docs call this a chord index to recompute per file, but every config exported by the
# official Tuner carries these same 32 bytes whatever chords it holds, so copy them as they are.
TUNER_TABLE = bytes([0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 12, 13, 15, 17, 20, 22, 24, 26, 29] + [0x80] * 12)


def key(name):
    """-> (shift?, HID code)"""
    return (True, HID[SHIFTED[name]]) if name in SHIFTED else (False, HID[name])


def mask(chord):
    m = 0
    for k in chord.split("+"):
        m |= 1 << BITS[k]
    return m


def table(text):
    rows = [line.split(" ", 1) for line in text.strip().splitlines()]
    out = {mask(c): v for c, v in rows}
    assert len(out) == len(rows), "duplicate chord"
    return out


def encode_v7(chords, words):
    """Twiddler 4. Header defaults match an empty config exported by the official Tuner."""
    system = {0x3001: 0x0601, 0x80002: 0x0201, 0x80004: 0x0A01, 0x80008: 0x0C01, 0x80110: 0x0101, 0x82000: 0x0501,
              0x84000: 0x0401, 0x88000: 0x0B01}
    entries, strings = {m: (t, 0) for m, t in system.items()}, b""
    for m, name in chords.items():
        assert m not in entries, hex(m)
        shift, code = key(name)
        entries[m] = (0x2002 if shift else 0x0002, code)
    for m, w in sorted(words.items()):
        assert m not in entries, hex(m)
        assert len(strings) <= 0xFF, "string offset must fit in 8 bits"
        entries[m] = (0x0007 | len(strings) << 8, 0)
        strings += b"".join(struct.pack("<HH", 2, HID[c]) for c in w) + bytes(4)
    return v7_file(entries, strings, thumbs=(0, 3, 1, 2), dedicated=(0, 0, 0, 9))


def v7_file(entries, strings, thumbs, dedicated, flags=(0x09, 0x20, 0), idle=600, repeat=100):
    order = sorted(entries)
    head = struct.pack("<IBBBBHHHH", 0, 7, *flags, len(order), idle, repeat, 0) + bytes(48)
    head += struct.pack("<4I", *thumbs) + bytes(dedicated) + bytes(12) + TUNER_TABLE
    return head + b"".join(struct.pack("<IHH", m, *entries[m]) for m in order) + strings


def encode_v5(chords, words, mini):
    """Twiddler 3, firmware 12 or newer."""
    entries, strings = {}, []
    for m, name in chords.items():
        shift, code = key(name)
        entries[m] = (0x20 if shift else 0, code)
    for m, w in sorted(words.items()):
        assert m not in entries, hex(m)
        entries[m] = (0xFF, len(strings))
        strings.append(struct.pack("<H", 2 + 2 * len(w)) + b"".join(bytes((0, HID[c])) for c in w))
    return v5_file(entries, strings, [(0, key(mini[b])[1]) for b in ("0L", "0M", "0R")])


def v5_file(entries, strings, mouse, flags=5, sleep=300, repeat=10, options=0x64):
    head = struct.pack("<BBHH", 5, flags, len(entries), sleep) + b"".join(bytes(p) for p in mouse)
    head += bytes((repeat, options, 0, 0))
    body = b"".join(struct.pack("<HBB", m, *entries[m]) for m in sorted(entries))
    at, locations = len(head) + len(body) + 4 * len(strings), b""
    for s in strings:
        locations += struct.pack("<I", at)
        at += len(s)
    return head + body + locations + b"".join(strings)


def layouts():
    letters, words = table(LETTERS), table(WORDS)
    words = {m: w for m, w in words.items() if w in STAGE2}
    assert len(words) == len(STAGE2)
    t4 = {**letters, **{mask(b): k for b, k in MINI.items()}, **{mask("0R+" + g): f"<F{4+i}>" for i, g in enumerate(GRID)}}
    t3 = {**letters, **{mask("T1+T2+" + g): f"<F{4+i}>" for i, g in enumerate(GRID)}}
    assert len(t4) == len(letters) + 12 and len(t3) == len(letters) + 9, "command layer overlaps TabSpace"
    return t4, t3, words


if __name__ == "__main__":
    t4, t3, words = layouts()
    here = os.path.dirname(os.path.abspath(__file__))
    for path, data in (("twiddler4/1.cfg", encode_v7(t4, {})), ("twiddler4/2.cfg", encode_v7(t4, words)),
                       ("twiddler3/stage1/twiddler.cfg", encode_v5(t3, {}, MINI)),
                       ("twiddler3/stage2/twiddler.cfg", encode_v5(t3, words, MINI))):
        os.makedirs(os.path.dirname(os.path.join(here, path)), exist_ok=True)
        with open(os.path.join(here, path), "wb") as f:
            f.write(data)
        print(path, len(data), "bytes")
