# Arabic word list

`ar.txt` is what the TV uses to know if a word exists (فرفطها and حرفين وكلمة).

- First part, up to `#`: known words, one per line, simplified (أ إ آ → ا, ى ئ → ي, ؤ → و, ة → ه, no ء), sorted.
- Second part: about 11,000 common words in normal spelling, used for "كان فيكن تقولوا" and to count what a big word hides.

**Sources**

- [wordfreq](https://github.com/rspeer/wordfreq) 3.1.1 by Robyn Speer, Arabic data, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). It is built from Wikipedia, OpenSubtitles, Google Books Ngrams (http://books.google.com/ngrams) and other sources listed in its README.
- Rare words were filtered with the [Ayaspell](http://ayaspell.sourceforge.net/) Arabic spell-check dictionary.
- Changed here: words filtered and simplified, Lebanese everyday words added, rude words left out of the suggestions.

This list is shared under CC BY-SA 4.0 too.
