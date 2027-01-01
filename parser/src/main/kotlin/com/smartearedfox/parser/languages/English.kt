package com.smartearedfox.parser.languages

import com.smartearedfox.parser.LanguagePack
import com.smartearedfox.parser.words

internal val English = LanguagePack(
    code = "en",
    filler = Regex("u+h+|u+m+|e+r+m+|m{2,}|h+m+"),
    units = setOf("mm"),
    repeatable = words(
        """
        very really so no yes yeah bye ha had that long far many much
        zero oh one two three four five six seven eight nine ten hundred
        """,
    ),
    openers = listOf(listOf("new", "note")),
    verbs = words("add write save put record note"),
    // The engine often hears "two" in "add to ideas".
    prepositions = words("to two too in into on onto"),
    links = words("this that it down a the my new note page please"),
    pageWords = setOf("page"),
    endings = setOf("", "s", "es"),
)
