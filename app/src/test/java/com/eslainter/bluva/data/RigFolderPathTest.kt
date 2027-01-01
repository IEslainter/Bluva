package com.eslainter.bluva.data

import org.junit.Assert.assertEquals
import org.junit.Test

class RigFolderPathTest {
    @Test
    fun collapsesRepeatedSeparatorsAndWhitespace() {
        assertEquals("Personajes/Principales", RigFolderPath.normalize(" // Personajes/// Principales / "))
    }

    @Test
    fun acceptsWindowsSeparators() {
        assertEquals("Personajes/Extras", RigFolderPath.normalize("Personajes\\Extras"))
    }

    @Test
    fun removesEmptyAndDotSegments() {
        assertEquals("Personajes/Extras", RigFolderPath.normalize("./Personajes/../Personajes/./Extras"))
    }

    @Test
    fun rootPathRemainsEmpty() {
        assertEquals("", RigFolderPath.normalize("///"))
        assertEquals("", RigFolderPath.normalize(" . / .. "))
    }
}
