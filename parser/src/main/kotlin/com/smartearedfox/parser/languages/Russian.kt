package com.smartearedfox.parser.languages

import com.smartearedfox.parser.LanguagePack
import com.smartearedfox.parser.words

internal val Russian = LanguagePack(
    code = "ru",
    filler = Regex("э+(-э+)*|э+м+|м{2,}|хм+"),
    units = setOf("мм"),
    repeatable = words(
        """
        очень чуть еле едва да нет так много мало давно долго далеко скоро быстро тихо медленно только вот ну ха
        ноль один одна два две три четыре пять шесть семь восемь девять десять сто
        """,
    ),
    openers = listOf(listOf("новая", "заметка")),
    verbs = words(
        """
        запиши запишите записать запишем добавь добавьте добавить добавим сохрани сохраните сохранить
        внеси внесите внести занеси занесите занести
        """,
    ),
    prepositions = words("в во на"),
    links = words("мне это пожалуйста заметку страницу странице раздел разделе"),
    pageWords = words("страницу странице раздел разделе"),
    endings = words(
        """
        а я ы и у ю е о й ь ой ей ою ею ом ем ам ям ами ями ах ях ов ев ью ьи ье ьё
        ый ий ая яя ое ее ую юю ого его ому ему ым им ых их ые ие ыми ими
        """,
    ) + "",
)
