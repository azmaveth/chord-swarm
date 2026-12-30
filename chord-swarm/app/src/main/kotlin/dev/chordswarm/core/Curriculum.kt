package dev.chordswarm.core

/** The bug that ends a level, and its page in the field guide. */
data class Bug(val name: String, val latin: String, val note: String)

enum class Chapter(val title: String, val about: String) {
    REST("One finger at a time", "Nine letters and space, no holding. Most of what you type is in here."),
    HOLD("Hold space", "Space doubles as a shift key: hold it and add a finger."),
    SENTENCES("Sentences", "Punctuation and capitals, enough for real messages."),
    CODE("Numbers and code", "Digits, brackets and symbols."),
    WORDS("Word chords", "Whole words in one press. Needs the stage 2 file on your Twiddler."),
}

data class Level(
    val id: Int,
    val chapter: Chapter,
    val title: String,
    val tip: String,
    /** Keys introduced here. */
    val keys: String,
    val bug: Bug,
    val bosses: List<String>,
    /** Word chords introduced here. */
    val chords: List<String> = emptyList(),
    /** Short texts written for this level, on top of the shared word list. */
    val snippets: List<String> = emptyList(),
) {
    val targets: List<Target> get() = keys.map(Layout::target) + chords.map(Layout::word)
}

object Curriculum {
    const val LETTERS = "abcdefghijklmnopqrstuvwxyz"
    const val CAPITALS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    val levels: List<Level> = buildList {
        fun level(
            chapter: Chapter, title: String, keys: String, tip: String, bug: Bug, bosses: List<String>,
            chords: List<String> = emptyList(), snippets: List<String> = emptyList(),
        ) = add(Level(size + 1, chapter, title, tip, keys, bug, bosses, chords, snippets))

        // One finger at a time
        level(
            Chapter.REST, "Straight down", " eth",
            "Rest your fingers on the middle column. That is home, and each finger already has a key: space, e, t and h.",
            Bug("Off-by-One", "Fencepostia unitaria", "Always found one branch away from where you looked."),
            listOf("the teeth", "tee hee hee", "he the tee"),
            snippets = listOf("the tee", "he he", "tee hee", "eh eh", "hee hee", "the the", "eh he", "tee tee"),
        )
        level(
            Chapter.REST, "Curl in", "ina",
            "Pull a finger toward your palm and it lands on the near column: i, n, a.",
            Bug("Null Pointer", "Nihil indicans", "Points at nothing, with total confidence."),
            listOf("then eat it", "an ant in the tent", "i hit the net in ten"),
        )
        level(
            Chapter.REST, "Reach out", "ors",
            "Stretch a finger away from your palm for the far column: o, r, s.",
            Bug("Memory Leak", "Memoria effluens", "Small when it arrives. Keep an eye on it."),
            listOf("the rain is on the roses", "this test has no errors", "she sits near the shore"),
        )
        level(
            Chapter.REST, "Take it back", "\b",
            "Curl your index finger in for backspace. From now on a wrong key jams your lamp, and backspace clears it.",
            Bug("Regression", "Reversio tarda", "You removed it last spring. It is back."),
            listOf("rats ate thr\be toaster", "no reason to resi\bt", "she has hin\bs other shirt"),
        )

        // Hold space
        level(
            Chapter.HOLD, "Space plus middle", "cdu",
            "Hold space with your index finger, add your middle finger, and let go of both together: c, d, u.",
            Bug("Race Condition", "Cursor simultaneus", "Two of them land. Which came first depends on the day."),
            listOf("turn the cache around", "run the docs in a thread", "our code is not cursed"),
        )
        level(
            Chapter.HOLD, "Space plus ring", "flw",
            "Same hold, now with your ring finger: f, l, w.",
            Bug("Infinite Loop", "Circulus perpetuus", "Flies around the lamp. Flies around the lamp. Flies around the lamp."),
            listOf("write a new file for the tool", "the flow failed in the cloud", "what did we all learn"),
        )
        level(
            Chapter.HOLD, "Space plus pinky", "gmy",
            "Same hold, now with your pinky: g, m, y.",
            Bug("Scope Creep", "Ambitus crescens", "Was a much smaller moth on Monday."),
            listOf("show me the log messages", "why is my image so grainy", "good morning to my machine"),
        )
        level(
            Chapter.HOLD, "Two on top", "bpv",
            "Hold space and press middle and ring in the same column: b curled in, p at home, v reaching out.",
            Bug("Merge Conflict", "Bifurca discordans", "The left wings and the right wings disagree."),
            listOf("push the branch and open a pr", "please review both proposals", "the problem is probably in the db"),
        )
        level(
            Chapter.HOLD, "Two below", "jkx",
            "Hold space and press ring and pinky in the same column: j, k, x.",
            Bug("Deadlock", "Mora mutua", "Waits for the moth that is waiting for it."),
            listOf("just fix the broken index", "jack asked for six extra jokes", "check the task box next to it"),
        )
        level(
            Chapter.HOLD, "The rare pair", "qz",
            "Hold space and press middle and pinky: q at home, z reaching out. That completes the alphabet.",
            Bug("Heisenbug", "Incertus incertus", "Changes its wing pattern when you look closely."),
            listOf("the quick brown fox jumps over the lazy dog", "quit the frozen process quietly", "amaze me with a quiz question"),
        )

        // Sentences
        level(
            Chapter.SENTENCES, "Stop, pause, send", ".,\n",
            "Hold tab instead of space: reach out with your index finger, then add one more. Enter is tab plus middle at home.",
            Bug("Flaky Test", "Proba fragilis", "Passes when you watch it twice."),
            listOf("yes, run it.\n", "first, read the logs.\n", "stop, wait, then try again.\n", "no. leave it as it was.\n"),
            snippets = listOf("ok.\n", "yes.\n", "no.\n", "done.\n", "go on.\n", "hi,\n", "thanks,\n", "well, no.\n", "one, two.\n", "wait, what.\n", "etc.\n"),
        )
        level(
            Chapter.SENTENCES, "Tone of voice", "'-?!",
            "Tab again. The hyphen is tab plus middle, curled in. The apostrophe is tab plus pinky, curled in. For ? and ! your middle finger reaches out too.",
            Bug("Edge Case", "Margo improbabilis", "Nobody has ever seen one. That is what the ticket says."),
            listOf("what's next?\n", "don't do that!\n", "can't you re-run it?\n", "it's a one-line fix!\n"),
            snippets = listOf("it's", "don't", "can't", "what?", "why?", "how?", "yes!", "no!", "i'm", "you're", "let's", "that's", "we'll", "really?", "re-run", "built-in", "opt-in", "wait!", "who's there?", "well-known"),
        )
        level(
            Chapter.SENTENCES, "Capitals", "ITASC",
            "Hold Shift with your thumb, then press the letter as usual. It works for every letter.",
            Bug("Kernel Panic", "Nucleus pavidus", "Loud. Final. Usually a driver."),
            listOf("Hello, Claude.\n", "Ship it on Friday? No!\n", "What does the API say?\n", "I think it's a DNS problem.\n"),
            snippets = listOf("I", "I'm", "The", "This", "API", "TODO", "README", "OK", "Yes", "No", "Can", "Claude", "Android", "Monday", "HTTP", "JSON", "Thanks!", "Hello", "Is it?", "So far", "CLI", "USB", "PR", "It's", "That's it", "Also"),
        )

        // Numbers and code
        level(
            Chapter.CODE, "One to five", "12345",
            "Hold backspace: curl your index finger in, then add one more. Middle gives 1 2 3, ring starts at 4.",
            Bug("Rounding Error", "Fractio neglecta", "About 0.30000000000000004 cm long."),
            listOf("see line 432.", "12 of 54 tests failed", "version 3.5.1"),
            snippets = listOf("1", "2", "3", "4", "5", "12", "42", "35", "21", "54", "15", "33", "24", "51", "123", "345", "v2", "3.5", "1.2.3", "24.5", "line 42", "part 3", "step 1", "443", "1,234"),
        )
        level(
            Chapter.CODE, "Six to zero", "67890",
            "Still holding backspace: ring reaches out for 6, pinky gives 7 8 9. Zero is index, middle and ring, all curled in.",
            Bug("Integer Overflow", "Numerus inundans", "Specimen number 2,147,483,648 is negative."),
            listOf("port 8080 is taken", "it's 97 percent done", "retry in 60, then 90"),
            snippets = listOf("6", "7", "8", "9", "0", "10", "60", "87", "90", "76", "98", "100", "200", "404", "500", "2027", "8080", "3000", "0.9", "16.7", "1970", "1080", "60 fps", "8 gb", "v0.6", "top 10"),
        )
        level(
            Chapter.CODE, "Round brackets", "()\"/;",
            "Tab plus ring gives ( ) and tab plus pinky, reaching out, gives the quote. Slash and semicolon stack middle and ring on top of tab.",
            Bug("Syntax Error", "Syntaxis rupta", "Missing one leg. Hard to say which."),
            listOf("print(\"hello\");", "open(\"notes.md\");", "cd src/main/app", "say(\"hi\"); // done"),
            snippets = listOf("()", "f(x)", "run();", "\"ok\"", "a/b", "go();", "/tmp", "/home", "src/", "(yes)", "\"no\";", "f(1, 2);", "//", "and/or", "print()", "log(\"x\");", "./run", "exit(0);", "\"\"", "ls /etc"),
        )
        level(
            Chapter.CODE, "Square and curly", "[]{}:=",
            "Square brackets stack middle and ring on tab, curly ones stack ring and pinky. Curled in opens and home closes. Colon and equals both reach out.",
            Bug("Unclosed Bracket", "Parenthesis aperta", "Its cocoon has an opening and no end."),
            listOf("let x = [1, 2, 3];", "{ \"port\": 3000 }", "if (ok) { run(); }", "map[key] = value;"),
            snippets = listOf("[]", "{}", "[0]", "x = 1", "a[i]", "{ }", "key:", "x == y", "[1, 2]", "id = 7", "{x: 1}", "todo:", "http://", "a = b", "list[0]", "[ok]", "[ ]", "y = {}", "note: ", "== 0"),
        )
        level(
            Chapter.CODE, "Compare and add", "<>_+*",
            "Backspace plus ring and pinky gives < curled in and > at home. For + and * your middle finger reaches out instead.",
            Bug("Segfault", "Fissura segmentata", "Lands where it has no permission to."),
            listOf("a_b = a + b * 2;", "if (i < max_len) {", "x => x * x", "list<string>"),
            snippets = listOf("<", ">", "_", "+", "*", "a + b", "x < y", "i > 0", "->", "=>", "my_var", "i++", "+1", "<br>", "2 * 3", "*.md", "_id", "a_b", "x += 1", "<div>", ">=", "<=", "**ok**"),
        )
        level(
            Chapter.CODE, "Shell and tags", "#$%@",
            "Four symbols, four stretches. @ is all four fingers reaching out at once.",
            Bug("Regex", "Expressio irregularis", "Matches everything except the one you wanted."),
            listOf("echo \"\$HOME\" # here", "@app.get(\"/\")", "100% sure", "see #42, @claude"),
            snippets = listOf("#", "$", "%", "@", "# title", "$5", "50%", "@me", "#1", "\$PATH", "100%", "a@b.com", "## why", "@app", "$ ls", "$(pwd)", "5 % 2", "#todo", "### notes", "@claude"),
        )
        level(
            Chapter.CODE, "The odd ones", "&|~^`\\",
            "The last symbols. The backtick is the easy one: tab plus pinky at home. A pair of them wraps code in a message.",
            Bug("Zombie Process", "Processus immortuus", "Already dead. Still on the list."),
            listOf("ls ~/src | sort", "a && b || c", "run `make` first", "x ^ y & ~z"),
            snippets = listOf("&", "|", "~", "^", "`", "\\", "~/", "&&", "||", "a & b", "`ls`", "\\n", "| wc", "~/src", "^c", "```", "`x`", "a | b", "\\t", "&& ok", "2 ^ 8", "cd ~", "`npm`", "|| true"),
        )
        level(
            Chapter.CODE, "Get around",
            "${Keys.LEFT}${Keys.UP}${Keys.RIGHT}${Keys.DOWN}\t${Keys.ESC}",
            "Hold Num with your thumb and your middle finger becomes the arrows: left, up, right. Down is your ring finger at home.",
            Bug("Focus Trap", "Captura foci", "Tab in. No way out."),
            listOf(
                "${Keys.UP}${Keys.UP}${Keys.DOWN}${Keys.DOWN}${Keys.LEFT}${Keys.RIGHT}${Keys.LEFT}${Keys.RIGHT}ba\n",
                "${Keys.ESC}:wq\n", "git st\t${Keys.UP}${Keys.UP}\n",
            ),
            snippets = listOf(
                "${Keys.LEFT}${Keys.LEFT}", "${Keys.UP}\n", "${Keys.UP}${Keys.UP}\n", "${Keys.RIGHT}\t", "\tok", "${Keys.DOWN}${Keys.DOWN}\n",
                "${Keys.ESC}", "${Keys.ESC}:q\n", "cd s\t\n", "${Keys.UP}${Keys.DOWN}", "${Keys.LEFT}${Keys.RIGHT}", "\t\t\n", "ls\t", "${Keys.DOWN}\t", "${Keys.RIGHT}${Keys.RIGHT}",
                "${Keys.LEFT}x${Keys.RIGHT}", "${Keys.ESC}${Keys.ESC}", "${Keys.UP}${Keys.LEFT}", "${Keys.DOWN}${Keys.RIGHT}", "${Keys.ESC}u",
            ),
        )

        // Word chords
        level(
            Chapter.WORDS, "The big three", "",
            "Press t, h and e together and the whole word comes out. These three save you the most time.",
            Bug("Stack Overflow", "Acervus superfluens", "Built entirely of smaller copies of itself."),
            listOf("the king and the ring", "sing and bring the thing", "the evening and the morning"),
            chords = listOf("the", "and", "ing"),
            snippets = listOf("thing", "then", "hand", "land", "being", "using", "sand", "going", "other", "there", "standing", "bring", "handing", "they", "nothing", "morning", "finding", "band", "these", "andes"),
        )
        level(
            Chapter.WORDS, "Endings", "",
            "Two letters, two fingers, one press. You already know where each letter lives.",
            Bug("Cache Miss", "Latebra vacua", "It was just here."),
            listOf("an error in one corner", "never ignore one error", "more information on order"),
            chords = listOf("in", "on", "er", "or"),
            snippets = listOf("inner", "error", "corner", "into", "once", "never", "born", "person", "minor", "order", "win", "for", "under", "worker", "version", "point", "winter", "ordinary", "phone", "server"),
        )
        level(
            Chapter.WORDS, "Beginnings", "",
            "Four more pairs. Watch at: ring stays home while the pinky curls.",
            Bug("Timeout", "Tempus exactum", "Takes thirty seconds to land, then gives up."),
            listOf("then an ant sat on that", "the agent went that way", "when can they attend"),
            chords = listOf("th", "en", "an", "at"),
            snippets = listOf("then", "that", "when", "than", "agent", "open", "data", "can", "path", "math", "want", "state", "event", "ten", "plan", "with", "both", "often", "many", "cat"),
        )
        level(
            Chapter.WORDS, "Small words", "",
            "Four of the most common words in English. Two fingers each.",
            Bug("Hallucination", "Phantasma certissimum", "Cites three papers about itself. None of them exist."),
            listOf("it is best to quit it", "this visit is to test it", "it is to edit notes"),
            chords = listOf("it", "is", "es", "to"),
            snippets = listOf("this", "edit", "wait", "yes", "best", "tool", "list", "tokens", "write", "notes", "history", "exist", "unit", "files", "into", "stop", "issues", "item", "auto", "test"),
        )
        level(
            Chapter.WORDS, "The last five", "",
            "The final set. In st and so your pinky reaches out for the s, just as it does alone.",
            Bug("Context Overflow", "Oblivio contextus", "Has forgotten what the lamp was for."),
            listOf("so start each test", "read the last update", "some states are so late"),
            chords = listOf("st", "ea", "te", "so"),
            snippets = listOf("some", "start", "test", "read", "each", "update", "team", "also", "last", "clean", "write", "stream", "person", "great", "note", "first", "state", "solve", "easy", "delete"),
        )
    }

    fun level(id: Int) = levels[id - 1]

    /** Every key a level may use: its own, and the ones before it. */
    fun available(level: Level): Set<Char> = when (level.chapter) {
        // Word chords only build on the letters, so they can be learned before numbers and code.
        Chapter.WORDS -> (LETTERS + " \b").toSet()
        else -> buildSet {
            for (l in levels.take(level.id)) {
                addAll(l.keys.toList())
                if (l.keys.any { it in CAPITALS }) addAll(CAPITALS.toList())
            }
        }
    }

    /** Word chords known by this level, its own included. */
    fun knownChords(level: Level): List<String> =
        if (level.chapter == Chapter.WORDS) levels.take(level.id).flatMap { it.chords } else emptyList()

    /** The level that teaches backspace. From here on, mistakes jam the lamp. */
    val backspaceLevel = levels.first { Keys.BACKSPACE in it.keys }.id
}
