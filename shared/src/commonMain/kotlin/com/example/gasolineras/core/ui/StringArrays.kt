package com.example.gasolineras.core.ui

/**
 * The item at [index] of a `stringArrayResource`, or a blank label while it is not there. On web the array is empty
 * until its strings load (Compose Resources reads them asynchronously there; Android and iOS read them before the
 * first frame), so indexing it directly throws during the first composition.
 */
fun List<String>.itemOrBlank(index: Int): String = getOrElse(index) { "" }
