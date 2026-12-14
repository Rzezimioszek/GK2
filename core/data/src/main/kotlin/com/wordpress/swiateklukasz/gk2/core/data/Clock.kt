package com.wordpress.swiateklukasz.gk2.core.data

import javax.inject.Inject

/** Źródło czasu — w testach podmieniane na stały zegar. */
fun interface Clock {
    fun now(): Long
}

class SystemClock @Inject constructor() : Clock {
    override fun now(): Long = System.currentTimeMillis()
}
