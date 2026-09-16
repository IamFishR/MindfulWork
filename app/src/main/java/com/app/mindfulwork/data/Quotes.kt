package com.app.mindfulwork.data

import java.time.LocalDate

object Quotes {
    private val all = listOf(
        Quote(
            text = "The best way to capture moments is to pay attention.",
            author = "Jon Kabat-Zinn"
        ),
        Quote(
            text = "Almost everything will work again if you unplug it for a few minutes, including you.",
            author = "Anne Lamott"
        ),
        Quote(
            text = "Your attention is the most valuable thing you have.",
            author = "Jenny Odell"
        ),
        Quote(
            text = "The present moment is the only time over which we have dominion.",
            author = "Thich Nhat Hanh"
        ),
        Quote(
            text = "What we pay attention to grows.",
            author = "Adyashanti"
        ),
        Quote(
            text = "Beware the barrenness of a busy life.",
            author = "Socrates"
        ),
        Quote(
            text = "You cannot do a kindness too soon, for you never know how soon it will be too late.",
            author = "Ralph Waldo Emerson"
        )
    )

    fun forToday(date: LocalDate = LocalDate.now()): Quote {
        val index = (date.toEpochDay() % all.size).toInt().let { if (it < 0) it + all.size else it }
        return all[index]
    }
}
