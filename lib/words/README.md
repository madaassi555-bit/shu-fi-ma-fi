# Arabic word list

`ar.txt` is what the TV uses to know if a word exists (فرفطها and حرفين وكلمة).

- First part, up to `#`: known words, one per line, simplified (أ إ آ → ا, ى ئ → ي, ؤ → و, ة → ه, no ء), sorted.
- Second part: about 11,000 common words in normal spelling, used for "كان فيكن تقولوا" and to count what a big word hides.

**Sources**

- [wordfreq](https://github.com/rspeer/wordfreq) 3.1.1 by Robyn Speer, Arabic data, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). It is built from Wikipedia, OpenSubtitles, Google Books Ngrams (http://books.google.com/ngrams) and other sources listed in its README.
- Rare words were filtered with the [Ayaspell](http://ayaspell.sourceforge.net/) Arabic spell-check dictionary.
- Changed here: words filtered and simplified, Lebanese everyday words added, rude words left out of the suggestions.

This list is shared under CC BY-SA 4.0 too.

# English word list

`en.txt` is the same thing for the English version (`en.html`): about 114,000 known words, `#`, then about 10,500 common words. Lower case, letters only.

- Source: [SCOWL](http://wordlist.aspell.net/) by Kevin Atkinson, through the npm package [wordlist-english](https://github.com/jacksonrayhamilton/wordlist-english) 1.2.1 (MIT). The licence is in `SCOWL-Copyright.txt`.
- Changed here: levels 10–70 merged, American and British spellings both kept, accents and apostrophes removed, rude words left out.
