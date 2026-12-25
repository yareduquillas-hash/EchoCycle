package com.echocycle.app

import com.echocycle.app.domain.QueueRotator
import com.echocycle.app.model.RotationMode
import com.echocycle.app.model.SoundClip
import com.echocycle.app.model.SoundPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class QueueRotatorTest {

    private fun packWithClips(count: Int): SoundPack = SoundPack(
        id = "p1",
        name = "Hornet",
        clips = (1..count).map { idx ->
            SoundClip(
                id = "c$idx",
                displayName = "Clip $idx",
                mediaStoreUri = "content://media/external/audio/media/$idx"
            )
        }
    )

    @Test
    fun sequentialWrapsAroundCleanly() {
        var pack = packWithClips(3)
        val first = QueueRotator.advance(pack, RotationMode.SEQUENTIAL)
        assertEquals("c1", first.playedClip?.id)
        assertEquals("c2", first.nextClip?.id)
        pack = first.updatedPack

        val second = QueueRotator.advance(pack, RotationMode.SEQUENTIAL)
        assertEquals("c2", second.playedClip?.id)
        assertEquals("c3", second.nextClip?.id)
        pack = second.updatedPack

        val third = QueueRotator.advance(pack, RotationMode.SEQUENTIAL)
        assertEquals("c3", third.playedClip?.id)
        assertEquals("c1", third.nextClip?.id)
        assertEquals(0, third.updatedPack.currentIndex)
    }

    @Test
    fun shuffleBagPlaysAllWithoutBackToBackRepeats() {
        for (size in listOf(2, 3, 5)) {
            var pack = packWithClips(size)
            val random = Random(seed = 42L + size)
            var previousId = pack.activeClip?.id

            repeat(50 * size) {
                val res = QueueRotator.advance(pack, RotationMode.SHUFFLE_BAG, random)
                assertNotEquals(
                    "Back-to-back repeat detected for pack size $size",
                    previousId,
                    res.nextClip?.id
                )
                previousId = res.nextClip?.id
                pack = res.updatedPack
            }
        }
    }

    @Test
    fun shuffleBagCoversEveryClipBeforeRepeatingCycle() {
        var pack = packWithClips(5)
        val random = Random(123)
        val seenInFirstCycle = mutableSetOf<String>()
        seenInFirstCycle.add(pack.activeClip!!.id)

        repeat(4) {
            val res = QueueRotator.advance(pack, RotationMode.SHUFFLE_BAG, random)
            seenInFirstCycle.add(res.nextClip!!.id)
            pack = res.updatedPack
        }

        assertEquals(setOf("c1", "c2", "c3", "c4", "c5"), seenInFirstCycle)
    }

    @Test
    fun emptyAndSingleClipPacksAreSafe() {
        val empty = packWithClips(0)
        val emptyRes = QueueRotator.advance(empty, RotationMode.SHUFFLE_BAG)
        assertNull(emptyRes.playedClip)
        assertNull(emptyRes.nextClip)

        val single = packWithClips(1)
        val singleRes = QueueRotator.advance(single, RotationMode.SHUFFLE_BAG)
        assertEquals("c1", singleRes.playedClip?.id)
        assertEquals("c1", singleRes.nextClip?.id)
        assertEquals(0, singleRes.updatedPack.currentIndex)
    }

    @Test
    fun reorderPreservesActiveClipPointer() {
        val pack = packWithClips(4).copy(currentIndex = 1) // c2 active
        val reordered = QueueRotator.reorder(pack, fromIndex = 1, toIndex = 3)
        assertEquals(listOf("c1", "c3", "c4", "c2"), reordered.clips.map { it.id })
        assertEquals("c2", reordered.activeClip?.id)
        assertEquals(3, reordered.currentIndex)
    }

    @Test
    fun removeClipAdjustsIndexAndShuffleBag() {
        val pack = packWithClips(4).copy(
            currentIndex = 2, // c3
            shuffleBag = listOf("c1", "c4", "c2")
        )
        val afterRemoveBefore = QueueRotator.removeClip(pack, "c1")
        assertEquals(1, afterRemoveBefore.currentIndex)
        assertEquals("c3", afterRemoveBefore.activeClip?.id)
        assertEquals(listOf("c4", "c2"), afterRemoveBefore.shuffleBag)
    }
}
