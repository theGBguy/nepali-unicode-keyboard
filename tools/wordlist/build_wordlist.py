#!/usr/bin/env python3
"""Builds app/src/main/assets/words_ne.tsv, the keyboard's Romanized-typing word list.

Sources:
  1. Word counts from the Nepali Wikipedia dump (text CC BY-SA 4.0; see README.md here).
  2. colloquial_ne.tsv: everyday words written for this project (Wikipedia is formal).
  3. verbs_ne.tsv: verb stems written for this project, expanded to their common forms.

Usage (from the repo root; the dump is ~55 MB and is not committed):
  curl -L -o /tmp/newiki.xml.bz2 https://dumps.wikimedia.org/newiki/latest/newiki-latest-pages-articles.xml.bz2
  python3 tools/wordlist/build_wordlist.py /tmp/newiki.xml.bz2

Without the dump, the current list is kept and only the project's own files are merged in. That
can add and raise words but not remove or lower them:
  python3 tools/wordlist/build_wordlist.py

Output lines: word<TAB>frequency[<TAB>aliases], most frequent first.
"""
import bz2
import collections
import os
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "words_ne.tsv")
MAX_WORDS = 60000
MIN_COUNT = 3
MAX_LEN = 20

# Devanagari letters and signs used in Nepali, excluding danda and digits
TOKEN = re.compile(r"[\u0900-\u0963\u0971-\u097F]+")
# A word must start with an independent vowel or consonant (not a vowel sign or halant)
VALID_START = re.compile(r"^[\u0905-\u0914\u0915-\u0939\u0958-\u095F]")
# Wikipedia markup words that dominate the counts but are never typed in chat
MARKUP = {"श्रेणी", "चित्र", "सन्दर्भ", "सामग्रीहरू", "जनगणना", "बाह्य", "कडीहरू", "स्रोत", "टिप्पणी"}


def wiki_counts(path):
    counts = collections.Counter()
    in_text = False
    with bz2.open(path, "rt", encoding="utf-8") as f:
        for line in f:
            if "<text" in line:
                in_text = True
            if in_text:
                counts.update(TOKEN.findall(line))
            if "</text>" in line:
                in_text = False
    return counts


def colloquial():
    rows = []
    with open(os.path.join(HERE, "colloquial_ne.tsv"), encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            parts = line.split("\t")
            rows.append((parts[0], int(parts[1]), parts[2] if len(parts) > 2 else ""))
    return rows


# Above rare Wikipedia words, below the common ones in colloquial_ne.tsv
VERB_FREQUENCY = 300
VERB_ENDINGS = {
    "consonant": "्नु ्न ्ने ्नुस् ्नुहोस् ्नुहुन्छ ्छु ्छ ्छौ ्छौं ्छन् ्दै ्दैन ्दिन ्थ्यो ्यो ्यौ े ें ेको ेर ेन ौं".split(),
    "cluster": "नु न ने नुस् नुहोस् नुहुन्छ न्छु न्छ न्छौ न्छौं न्छन् ँदै ँदैन न्थ्यो ्यो ्यौ े ें ेको ेर ेन ौं".split(),
    "vowel": "नु न ने नुस् नुहोस् नुहुन्छ न्छु न्छ न्छौ न्छौं न्छन् ँदै ँदैन न्थ्यो यो यौ ए एँ एको एर एन".split(),
    "aau": "उनु उन उने उनुस् उनुहोस् उनुहुन्छ उँछु उँछ उँछौ उँछौं उँछन् उँदै उँदैन उँथ्यो यो यौ ए एँ एको एर एन औं".split(),
}


def verb_forms():
    with open(os.path.join(HERE, "verbs_ne.tsv"), encoding="utf-8") as f:
        for line in f:
            if not line.strip() or line.startswith("#"):
                continue
            kind, stems = line.rstrip("\n").split("\t")
            for stem in stems.split():
                for ending in VERB_ENDINGS[kind]:
                    yield stem + ending


def wiki_words(path):
    words = {}
    for word, n in wiki_counts(path).most_common():
        if n < MIN_COUNT or len(words) >= MAX_WORDS:
            break
        if word in MARKUP or len(word) > MAX_LEN or not VALID_START.match(word):
            continue
        words[word] = [n, ""]
    return words


def current_words():
    words = {}
    with open(OUT, encoding="utf-8") as f:
        for line in f:
            if line.startswith("#"):
                continue
            parts = line.rstrip("\n").split("\t")
            words[parts[0]] = [int(parts[1]), parts[2] if len(parts) > 2 else ""]
    return words


def main():
    words = wiki_words(sys.argv[1]) if len(sys.argv) > 1 else current_words()
    for word in verb_forms():
        entry = words.setdefault(word, [0, ""])
        entry[0] = max(entry[0], VERB_FREQUENCY)
    for word, n, aliases in colloquial():
        entry = words.setdefault(word, [0, ""])
        entry[0] = max(entry[0], n)
        entry[1] = aliases
    # Typed without the nasal, "gaye" is गए ("they went") more often than गएँ ("I went")
    for word, (n, _) in list(words.items()):
        if word.endswith("एँ") and word[:-1] in words:
            entry = words[word[:-1]]
            entry[0] = max(entry[0], 2 * n)
    with open(OUT, "w", encoding="utf-8") as f:
        f.write("# Nepali word list for Romanized typing. Built by tools/wordlist/build_wordlist.py\n")
        f.write("# from Nepali Wikipedia word counts (CC BY-SA 4.0) and tools/wordlist/colloquial_ne.tsv.\n")
        for word, (n, aliases) in sorted(words.items(), key=lambda kv: -kv[1][0]):
            f.write(f"{word}\t{n}\t{aliases}\n" if aliases else f"{word}\t{n}\n")
    print(f"wrote {len(words)} words to {os.path.normpath(OUT)} ({os.path.getsize(OUT) // 1024} KB)")


if __name__ == "__main__":
    main()
