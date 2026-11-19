package com.fretmaster.music

import com.fretmaster.data.model.ChordCategory
import com.fretmaster.data.model.ChordShape

private fun c(name: String, frets: List<Int>, fingers: List<Int> = emptyList(), desc: String = "") =
    ChordShape(name = name, frets = frets, fingers = fingers, description = desc)

val chordCategories = listOf(
    ChordCategory("Basic", listOf(
        c("C", listOf(-1, 3, 2, 0, 1, 0), listOf(0, 3, 2, 0, 1, 0), "The essential open C chord"),
        c("G", listOf(3, 2, 0, 0, 0, 3), listOf(2, 1, 0, 0, 0, 3), "Full open G chord"),
        c("D", listOf(-1, -1, 0, 2, 3, 2), listOf(0, 0, 0, 1, 3, 2), "Standard open D major"),
        c("A", listOf(-1, 0, 2, 2, 2, 0), listOf(0, 0, 1, 2, 3, 0), "Open A major"),
        c("E", listOf(0, 2, 2, 1, 0, 0), listOf(0, 2, 3, 1, 0, 0), "Open E major"),
        c("F (mini)", listOf(-1, -1, 3, 2, 1, 1), listOf(0, 0, 3, 2, 1, 1), "Three-finger F (no barre)"),
        c("C/G", listOf(3, 3, 2, 0, 1, 0), listOf(3, 4, 2, 0, 1, 0), "C with G bass"),
        c("G/B", listOf(-1, 2, 0, 0, 0, 3), listOf(0, 1, 0, 0, 0, 2), "G with B bass"),
        c("D/F#", listOf(2, -1, 0, 2, 3, 2), listOf(1, 0, 0, 2, 3, 4), "D with F# bass"),
    )),
    ChordCategory("Minor", listOf(
        c("Am", listOf(-1, 0, 2, 2, 1, 0), listOf(0, 0, 2, 3, 1, 0), "Open A minor"),
        c("Em", listOf(0, 2, 2, 0, 0, 0), listOf(0, 2, 3, 0, 0, 0), "Open E minor"),
        c("Dm", listOf(-1, -1, 0, 2, 3, 1), listOf(0, 0, 0, 2, 3, 1), "Open D minor"),
        c("Fm", listOf(-1, -1, 3, 1, 1, 1), listOf(0, 0, 3, 1, 2, 4), "F minor"),
        c("F#m", listOf(2, 4, 4, 2, 2, 2), listOf(1, 3, 4, 1, 1, 1), "F# minor barre"),
        c("Gm", listOf(3, 5, 5, 3, 3, 3), listOf(1, 2, 4, 1, 1, 1), "G minor barre"),
        c("G#m", listOf(4, 6, 6, 4, 4, 4), listOf(1, 2, 4, 1, 1, 1), "G# minor barre"),
        c("Bm", listOf(-1, 2, 4, 4, 3, 2), listOf(0, 1, 3, 4, 2, 1), "B minor barre"),
        c("Cm", listOf(-1, 3, 5, 5, 4, 3), listOf(0, 1, 3, 4, 2, 1), "C minor barre"),
        c("C#m", listOf(4, 4, 6, 6, 5, 4), listOf(1, 1, 3, 4, 2, 1), "C# minor barre"),
        c("Ebm", listOf(-1, 6, 8, 8, 7, 6), listOf(0, 1, 3, 4, 2, 1), "Eb minor barre"),
    )),
    ChordCategory("Barre", listOf(
        c("F", listOf(1, 3, 3, 2, 1, 1), listOf(1, 3, 4, 2, 1, 1), "F major barre"),
        c("F#", listOf(2, 4, 4, 3, 2, 2), listOf(1, 3, 4, 2, 1, 1), "F# major barre"),
        c("G", listOf(3, 5, 5, 4, 3, 3), listOf(1, 3, 4, 2, 1, 1), "G major barre"),
        c("Ab", listOf(4, 6, 6, 5, 4, 4), listOf(1, 3, 4, 2, 1, 1), "Ab major barre"),
        c("A", listOf(5, 7, 7, 6, 5, 5), listOf(1, 3, 4, 2, 1, 1), "A major barre"),
        c("Bb", listOf(6, 8, 8, 7, 6, 6), listOf(1, 3, 4, 2, 1, 1), "Bb major barre"),
        c("B", listOf(7, 9, 9, 8, 7, 7), listOf(1, 3, 4, 2, 1, 1), "B major barre"),
        c("C", listOf(8, 10, 10, 9, 8, 8), listOf(1, 3, 4, 2, 1, 1), "C major barre"),
        c("C#", listOf(9, 11, 11, 10, 9, 9), listOf(1, 3, 4, 2, 1, 1), "C# major barre"),
        c("D", listOf(10, 12, 12, 11, 10, 10), listOf(1, 3, 4, 2, 1, 1), "D major barre"),
        c("Eb", listOf(11, 13, 13, 12, 11, 11), listOf(1, 3, 4, 2, 1, 1), "Eb major barre"),
    )),
    ChordCategory("Dominant 7th", listOf(
        c("A7", listOf(-1, 0, 2, 0, 2, 0), listOf(0, 0, 1, 0, 2, 0), "A dominant 7th"),
        c("B7", listOf(-1, 2, 1, 2, 0, 2), listOf(0, 2, 1, 3, 0, 4), "B dominant 7th"),
        c("C7", listOf(-1, 3, 2, 3, 1, 0), listOf(0, 2, 1, 3, 1, 0), "C dominant 7th"),
        c("D7", listOf(-1, -1, 0, 2, 1, 2), listOf(0, 0, 0, 2, 1, 3), "D dominant 7th"),
        c("E7", listOf(0, 2, 0, 1, 0, 0), listOf(0, 2, 0, 1, 0, 0), "E dominant 7th"),
        c("F7", listOf(1, 3, 1, 2, 1, 1), listOf(1, 3, 1, 2, 1, 1), "F dominant 7th barre"),
        c("F#7", listOf(2, 4, 2, 3, 2, 2), listOf(1, 3, 1, 2, 1, 1), "F# dominant 7th"),
        c("G7", listOf(3, 2, 0, 0, 0, 1), listOf(3, 1, 0, 0, 0, 2), "G dominant 7th"),
        c("Bb7", listOf(-1, 1, 3, 1, 3, 1), listOf(0, 1, 3, 1, 4, 1), "Bb dominant 7th"),
        c("Eb7", listOf(-1, 6, 8, 6, 8, 6), listOf(0, 1, 3, 1, 4, 1), "Eb dominant 7th barre"),
    )),
    ChordCategory("Major 7th", listOf(
        c("Amaj7", listOf(-1, 0, 2, 1, 2, 0), listOf(0, 0, 2, 1, 3, 0), "A major 7th"),
        c("Bmaj7", listOf(-1, 2, 4, 3, 4, 2), listOf(0, 1, 3, 2, 4, 1), "B major 7th"),
        c("Cmaj7", listOf(-1, 3, 2, 0, 0, 0), listOf(0, 3, 2, 0, 0, 0), "C major 7th"),
        c("Dmaj7", listOf(-1, -1, 0, 2, 2, 2), listOf(0, 0, 0, 1, 2, 3), "D major 7th"),
        c("Emaj7", listOf(0, 2, 1, 1, 0, 0), listOf(0, 3, 1, 2, 0, 0), "E major 7th"),
        c("Fmaj7", listOf(-1, -1, 3, 2, 1, 0), listOf(0, 0, 3, 2, 1, 0), "F major 7th"),
        c("Gmaj7", listOf(3, 2, 0, 0, 0, 2), listOf(3, 1, 0, 0, 0, 2), "G major 7th"),
    )),
    ChordCategory("Minor 7th", listOf(
        c("Am7", listOf(-1, 0, 2, 0, 1, 0), listOf(0, 0, 2, 0, 1, 0), "A minor 7th"),
        c("Bm7", listOf(-1, 2, 0, 2, 0, 2), listOf(0, 1, 0, 2, 0, 3), "B minor 7th"),
        c("Cm7", listOf(-1, 3, 1, 3, 4, 3), listOf(0, 1, 1, 3, 4, 3), "C minor 7th"),
        c("Dm7", listOf(-1, -1, 0, 2, 1, 1), listOf(0, 0, 0, 2, 1, 1), "D minor 7th"),
        c("Em7", listOf(0, 2, 0, 0, 0, 0), listOf(0, 2, 0, 0, 0, 0), "E minor 7th"),
        c("Fm7", listOf(1, 3, 1, 1, 1, 1), listOf(1, 3, 1, 1, 1, 1), "F minor 7th barre"),
        c("F#m7", listOf(2, 4, 2, 2, 2, 2), listOf(1, 3, 1, 1, 1, 1), "F# minor 7th"),
        c("Gm7", listOf(3, 5, 3, 3, 3, 3), listOf(1, 3, 1, 1, 1, 1), "G minor 7th barre"),
    )),
    ChordCategory("Suspended", listOf(
        c("Asus2", listOf(-1, 0, 2, 2, 0, 0), listOf(0, 0, 1, 2, 0, 0), "A suspended 2nd"),
        c("Asus4", listOf(-1, 0, 2, 2, 3, 0), listOf(0, 0, 1, 2, 3, 0), "A suspended 4th"),
        c("Csus2", listOf(-1, 3, 0, 0, 3, 3), listOf(0, 2, 0, 0, 3, 4), "C suspended 2nd"),
        c("Csus4", listOf(-1, 3, 3, 0, 1, 3), listOf(0, 2, 3, 0, 1, 4), "C suspended 4th"),
        c("Dsus2", listOf(-1, -1, 0, 2, 3, 0), listOf(0, 0, 0, 1, 2, 0), "D suspended 2nd"),
        c("Dsus4", listOf(-1, -1, 0, 2, 3, 3), listOf(0, 0, 0, 1, 2, 3), "D suspended 4th"),
        c("Esus4", listOf(0, 2, 2, 2, 0, 0), listOf(0, 1, 2, 3, 0, 0), "E suspended 4th"),
        c("Gsus4", listOf(3, 3, 0, 0, 1, 3), listOf(2, 3, 0, 0, 1, 4), "G suspended 4th"),
    )),
    ChordCategory("Add 9", listOf(
        c("Aadd9", listOf(-1, 0, 2, 4, 2, 0), listOf(0, 0, 2, 4, 3, 0), "A add 9"),
        c("Cadd9", listOf(-1, 3, 2, 0, 3, 0), listOf(0, 2, 1, 0, 3, 0), "C add 9"),
        c("Dadd9", listOf(2, -1, 0, 2, 3, 0), listOf(1, 0, 0, 2, 3, 0), "D add 9"),
        c("Eadd9", listOf(0, 2, 2, 1, 0, 2), listOf(0, 2, 3, 1, 0, 4), "E add 9"),
        c("Fadd9", listOf(-1, -1, 3, 2, 1, 3), listOf(0, 0, 3, 2, 1, 4), "F add 9"),
        c("Gadd9", listOf(3, 0, 0, 2, 0, 3), listOf(3, 0, 0, 1, 0, 2), "G add 9"),
    )),
    ChordCategory("Augmented", listOf(
        c("Aaug", listOf(-1, 0, 3, 2, 2, 1), listOf(0, 0, 3, 2, 1, 1), "A augmented"),
        c("Caug", listOf(-1, 3, 2, 1, 1, 0), listOf(0, 4, 3, 1, 2, 0), "C augmented"),
        c("Daug", listOf(-1, -1, 0, 3, 3, 2), listOf(0, 0, 0, 2, 3, 1), "D augmented"),
        c("Eaug", listOf(0, 3, 2, 1, 1, 0), listOf(0, 4, 3, 1, 2, 0), "E augmented"),
        c("Faug", listOf(-1, -1, 3, 2, 2, 1), listOf(0, 0, 3, 2, 1, 1), "F augmented"),
        c("Gaug", listOf(3, 2, 1, 0, 0, 3), listOf(3, 2, 1, 0, 0, 4), "G augmented"),
    )),
    ChordCategory("Diminished", listOf(
        c("Adim", listOf(-1, 0, 1, 2, 1, -1), listOf(0, 0, 2, 3, 1, 0), "A diminished"),
        c("Bdim", listOf(-1, 2, 3, 4, 3, -1), listOf(0, 1, 2, 4, 3, 0), "B diminished"),
        c("Cdim7", listOf(-1, 3, 4, 2, 4, -1), listOf(0, 3, 4, 1, 2, 0), "C diminished 7th"),
        c("Ddim", listOf(-1, -1, 0, 1, 3, 1), listOf(0, 0, 0, 1, 3, 2), "D diminished"),
        c("Edim7", listOf(0, 1, 2, 0, 2, 0), listOf(0, 1, 2, 0, 3, 0), "E diminished 7th"),
        c("F#dim7", listOf(2, 3, 4, 2, 4, 2), listOf(1, 2, 3, 1, 4, 1), "F# diminished 7th"),
    )),
)

fun getAllChords(): List<ChordShape> = chordCategories.flatMap { it.chords }

fun findChord(name: String): ChordShape? = getAllChords().find { it.name == name }
