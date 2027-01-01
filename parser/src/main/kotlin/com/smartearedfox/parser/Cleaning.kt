package com.smartearedfox.parser

private const val SENTENCE_END = ".!?…"

internal class Cleaned(val words: List<String>, val fillers: List<String>, val repeats: Int)

/** Removes sounds like "um" and words said twice. Real words that are only sometimes unneeded stay. */
internal class Cleaning(private val language: LanguagePack) {
    private val kept = mutableListOf<String>()
    private val fillers = mutableListOf<String>()
    private var repeats = 0
    private var isAfterFiller = false
    private var isNewSentence = false

    fun clean(words: List<String>): Cleaned {
        for (word in words) {
            when {
                isFiller(word) -> removeFiller(word)
                isRepeat(word) -> removeRepeat(word)
                else -> keep(word)
            }
        }
        return Cleaned(kept, fillers, repeats)
    }

    private fun isFiller(word: String): Boolean {
        val bare = word.bare()
        // "ER" is not "er": letters in capitals are an abbreviation.
        val isAbbreviation = bare.length > 1 && word.none(Char::isLowerCase)
        val isUnit = bare in language.units && kept.lastOrNull()?.last()?.isDigit() == true
        return !isAbbreviation && !isUnit && language.filler.matches(bare)
    }

    private fun removeFiller(word: String) {
        fillers += word.trim { !it.isLetterOrDigit() }.lowercase()
        isAfterFiller = true
        if (kept.isEmpty() || kept.last().last() in SENTENCE_END) {
            isNewSentence = true
        } else {
            val end = word.takeLastWhile { it in SENTENCE_END }
            if (end.isNotEmpty()) kept[kept.lastIndex] = kept.last().trimEnd { !it.isLetterOrDigit() } + end
        }
    }

    private fun isRepeat(word: String): Boolean {
        val last = kept.lastOrNull() ?: return false
        val bare = word.bare()
        // After a comma the word may be repeated on purpose, but not if the comma only marks "um".
        val isJoined = last.last().isLetterOrDigit() || (isAfterFiller && last.last() == ',')
        return isJoined && bare == last.bare() && bare !in language.repeatable && bare.none(Char::isDigit)
    }

    private fun removeRepeat(word: String) {
        repeats++
        isAfterFiller = false
        kept[kept.lastIndex] = kept.last().trimEnd(',') + word.takeLastWhile { !it.isLetterOrDigit() }
    }

    private fun keep(word: String) {
        kept += if (isNewSentence) word.capitalized() else word
        isAfterFiller = false
        isNewSentence = false
    }
}
