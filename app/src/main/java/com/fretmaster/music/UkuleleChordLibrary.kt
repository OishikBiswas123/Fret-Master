package com.fretmaster.music

import com.fretmaster.data.model.ChordCategory
import com.fretmaster.data.model.ChordShape

/**
 * Ukulele chord shapes in standard reentrant tuning: G4 – C4 – E4 – A4.
 *
 * Frets follow the same order as the strings, so index 0 is the 4th (G)
 * string and index 3 is the 1st (A) string. Every shape below sounds exactly
 * the notes its name promises; the chord-tone test guards against regressions.
 */
private fun u(name: String, frets: List<Int>, desc: String = "") =
    ChordShape(name = name, frets = frets, description = desc)

val ukuleleChordCategories = listOf(
    ChordCategory("Basic", listOf(
        u("C", listOf(0, 0, 0, 3), "The essential open C chord"),
        u("C#", listOf(1, 1, 1, 4), "C# major barre"),
        u("D", listOf(2, 2, 2, 0), "Standard open D major"),
        u("Eb", listOf(3, 3, 3, 1), "Eb major barre"),
        u("E", listOf(1, 4, 0, 2), "Open E major"),
        u("F", listOf(2, 0, 1, 0), "Open F major"),
        u("F#", listOf(3, 1, 2, 1), "F# major"),
        u("G", listOf(0, 2, 3, 2), "Open G major"),
        u("Ab", listOf(1, 3, 4, 3), "Ab major barre"),
        u("A", listOf(2, 1, 0, 0), "Open A major"),
        u("Bb", listOf(3, 2, 1, 1), "Bb major"),
        u("B", listOf(4, 3, 2, 2), "B major"),
    )),
    ChordCategory("Minor", listOf(
        u("Cm", listOf(0, 3, 3, 3), "C minor"),
        u("C#m", listOf(1, 1, 0, 4), "C# minor"),
        u("Dm", listOf(2, 2, 1, 0), "Open D minor"),
        u("Ebm", listOf(3, 3, 2, 1), "Eb minor"),
        u("Em", listOf(0, 4, 3, 2), "Open E minor"),
        u("Fm", listOf(1, 0, 1, 3), "F minor"),
        u("F#m", listOf(2, 1, 2, 0), "F# minor"),
        u("Gm", listOf(0, 2, 3, 1), "G minor"),
        u("Abm", listOf(1, 3, 4, 2), "Ab minor"),
        u("Am", listOf(2, 0, 0, 0), "Open A minor"),
        u("Bbm", listOf(3, 1, 1, 1), "Bb minor"),
        u("Bm", listOf(4, 2, 2, 2), "B minor"),
    )),
    ChordCategory("Dominant 7th", listOf(
        u("C7", listOf(0, 0, 0, 1), "C dominant 7th"),
        u("C#7", listOf(1, 1, 1, 2), "C# dominant 7th"),
        u("D7", listOf(2, 2, 2, 3), "D dominant 7th"),
        u("Eb7", listOf(3, 3, 3, 4), "Eb dominant 7th"),
        u("E7", listOf(1, 2, 0, 2), "E dominant 7th"),
        u("F7", listOf(2, 3, 1, 3), "F dominant 7th"),
        u("F#7", listOf(3, 4, 2, 4), "F# dominant 7th"),
        u("G7", listOf(0, 2, 1, 2), "G dominant 7th"),
        u("Ab7", listOf(1, 3, 2, 3), "Ab dominant 7th"),
        u("A7", listOf(0, 1, 0, 0), "A dominant 7th"),
        u("Bb7", listOf(1, 2, 1, 1), "Bb dominant 7th"),
        u("B7", listOf(2, 3, 2, 2), "B dominant 7th"),
    )),
    ChordCategory("Major 7th", listOf(
        u("Cmaj7", listOf(0, 0, 0, 2), "C major 7th"),
        u("Dmaj7", listOf(2, 2, 2, 4), "D major 7th"),
        u("Emaj7", listOf(1, 3, 0, 2), "E major 7th"),
        u("Fmaj7", listOf(2, 4, 1, 3), "F major 7th"),
        u("Gmaj7", listOf(0, 2, 2, 2), "G major 7th"),
        u("Amaj7", listOf(1, 1, 0, 0), "A major 7th"),
        u("Bbmaj7", listOf(3, 2, 1, 0), "Bb major 7th"),
        u("Bmaj7", listOf(4, 3, 2, 1), "B major 7th"),
    )),
    ChordCategory("Minor 7th", listOf(
        u("Cm7", listOf(3, 3, 3, 3), "C minor 7th"),
        u("Dm7", listOf(2, 2, 1, 3), "D minor 7th"),
        u("Em7", listOf(0, 2, 0, 2), "E minor 7th"),
        u("Fm7", listOf(1, 3, 1, 3), "F minor 7th"),
        u("Gm7", listOf(0, 2, 1, 1), "G minor 7th"),
        u("Am7", listOf(0, 0, 0, 0), "Open A minor 7th"),
        u("Bbm7", listOf(1, 1, 1, 1), "Bb minor 7th barre"),
        u("Bm7", listOf(2, 2, 2, 2), "B minor 7th barre"),
    )),
    ChordCategory("Sixth", listOf(
        u("C6", listOf(0, 0, 0, 0), "C sixth"),
        u("D6", listOf(2, 2, 2, 2), "D sixth barre"),
        u("E6", listOf(1, 1, 0, 2), "E sixth"),
        u("F6", listOf(2, 2, 1, 3), "F sixth"),
        u("G6", listOf(0, 2, 0, 2), "G sixth"),
        u("A6", listOf(2, 4, 2, 4), "A sixth"),
        u("B6", listOf(1, 3, 2, 2), "B sixth"),
        u("Cm6", listOf(2, 3, 3, 3), "C minor 6th"),
        u("Dm6", listOf(2, 2, 1, 2), "D minor 6th"),
        u("Em6", listOf(0, 1, 0, 2), "E minor 6th"),
        u("Am6", listOf(2, 4, 2, 3), "A minor 6th"),
    )),
    ChordCategory("Suspended", listOf(
        u("Csus2", listOf(0, 2, 3, 3), "C suspended 2nd"),
        u("Dsus2", listOf(2, 2, 0, 0), "D suspended 2nd"),
        u("Gsus2", listOf(0, 2, 3, 0), "G suspended 2nd"),
        u("Asus2", listOf(2, 4, 0, 2), "A suspended 2nd"),
        u("Csus4", listOf(0, 0, 1, 3), "C suspended 4th"),
        u("Dsus4", listOf(0, 2, 3, 0), "D suspended 4th"),
        u("Gsus4", listOf(0, 2, 3, 3), "G suspended 4th"),
        u("Asus4", listOf(2, 2, 0, 0), "A suspended 4th"),
    )),
    ChordCategory("Add 9", listOf(
        u("Cadd9", listOf(0, 2, 0, 3), "C add 9"),
        u("Dadd9", listOf(2, 4, 2, 5), "D add 9"),
        u("Eadd9", listOf(1, 4, 2, 2), "E add 9"),
        u("Fadd9", listOf(0, 0, 1, 0), "F add 9"),
        u("Gadd9", listOf(2, 2, 3, 2), "G add 9"),
    )),
    ChordCategory("Diminished", listOf(
        u("Cdim", listOf(5, 3, 2, 3), "C diminished"),
        u("Ddim", listOf(1, 2, 1, 5), "D diminished"),
        u("Edim", listOf(0, 4, 0, 1), "E diminished"),
        u("Gdim", listOf(0, 1, 3, 1), "G diminished"),
        u("Cdim7", listOf(2, 3, 2, 3), "C diminished 7th"),
        u("C#dim7", listOf(0, 1, 0, 1), "C# diminished 7th"),
        u("Ddim7", listOf(1, 2, 1, 2), "D diminished 7th"),
        u("Ebdim7", listOf(5, 3, 2, 0), "Eb diminished 7th"),
    )),
    ChordCategory("Augmented", listOf(
        u("Caug", listOf(1, 0, 0, 3), "C augmented"),
        u("Daug", listOf(3, 2, 2, 1), "D augmented"),
        u("Ebaug", listOf(0, 3, 3, 2), "Eb augmented"),
    )),
)
