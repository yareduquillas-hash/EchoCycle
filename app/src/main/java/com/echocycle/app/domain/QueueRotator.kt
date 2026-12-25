package com.echocycle.app.domain

import com.echocycle.app.model.RotationMode
import com.echocycle.app.model.SoundClip
import com.echocycle.app.model.SoundPack
import kotlin.random.Random

data class RotationStepResult(
    val updatedPack: SoundPack,
    val playedClip: SoundClip?,
    val nextClip: SoundClip?
)

object QueueRotator {

    /**
     * Advances the queue after [pack.activeClip] has just sounded (or been skipped).
     * Returns the updated pack pointing to the next tone to load into Android's system default.
     */
    fun advance(
        pack: SoundPack,
        mode: RotationMode,
        random: Random = Random.Default
    ): RotationStepResult {
        val clips = pack.clips
        if (clips.isEmpty()) {
            return RotationStepResult(
                updatedPack = pack.copy(currentIndex = 0, shuffleBag = emptyList()),
                playedClip = null,
                nextClip = null
            )
        }

        val safeCurrentIndex = pack.currentIndex.coerceIn(0, clips.lastIndex)
        val playedClip = clips[safeCurrentIndex]

        if (clips.size == 1) {
            val single = clips.first()
            return RotationStepResult(
                updatedPack = pack.copy(
                    currentIndex = 0,
                    shuffleBag = emptyList(),
                    lastPlayedClipId = single.id
                ),
                playedClip = single,
                nextClip = single
            )
        }

        return when (mode) {
            RotationMode.SEQUENTIAL -> {
                val nextIndex = (safeCurrentIndex + 1) % clips.size
                val nextClip = clips[nextIndex]
                RotationStepResult(
                    updatedPack = pack.copy(
                        currentIndex = nextIndex,
                        lastPlayedClipId = playedClip.id
                    ),
                    playedClip = playedClip,
                    nextClip = nextClip
                )
            }

            RotationMode.SHUFFLE_BAG -> {
                val validIds = clips.mapTo(HashSet()) { it.id }
                // Remove played clip and any stale IDs from the current bag.
                val remaining = pack.shuffleBag
                    .filter { it in validIds && it != playedClip.id }
                    .toMutableList()

                if (remaining.isEmpty()) {
                    // Build a fresh cycle excluding the clip that just played so every other
                    // clip is heard before it repeats and back-to-back repeats never occur.
                    remaining.addAll(
                        clips.map { it.id }
                            .filter { it != playedClip.id }
                            .shuffled(random)
                    )
                }

                val nextId = remaining.removeAt(0)
                val nextIndex = clips.indexOfFirst { it.id == nextId }.coerceAtLeast(0)
                val nextClip = clips[nextIndex]

                RotationStepResult(
                    updatedPack = pack.copy(
                        currentIndex = nextIndex,
                        shuffleBag = remaining,
                        lastPlayedClipId = playedClip.id
                    ),
                    playedClip = playedClip,
                    nextClip = nextClip
                )
            }
        }
    }

    /**
     * Reorders clips while preserving the active clip selection by ID.
     */
    fun reorder(pack: SoundPack, fromIndex: Int, toIndex: Int): SoundPack {
        val clips = pack.clips
        if (clips.size <= 1) return pack
        if (fromIndex !in clips.indices || toIndex !in clips.indices || fromIndex == toIndex) {
            return pack
        }

        val activeId = clips.getOrNull(pack.currentIndex.coerceIn(0, clips.lastIndex))?.id
        val mutable = clips.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)

        val newActiveIndex = activeId?.let { id -> mutable.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?: 0

        return pack.copy(
            clips = mutable,
            currentIndex = newActiveIndex
        )
    }

    /**
     * Removes a clip cleanly while keeping [currentIndex] and [shuffleBag] valid.
     */
    fun removeClip(pack: SoundPack, clipId: String): SoundPack {
        val removedIdx = pack.clips.indexOfFirst { it.id == clipId }
        if (removedIdx < 0) return pack

        val newClips = pack.clips.filterNot { it.id == clipId }
        val newIndex = when {
            newClips.isEmpty() -> 0
            pack.currentIndex > removedIdx -> pack.currentIndex - 1
            pack.currentIndex >= newClips.size -> 0
            else -> pack.currentIndex
        }
        val newBag = pack.shuffleBag.filterNot { it == clipId }
        val newLast = pack.lastPlayedClipId?.takeIf { it != clipId }

        return pack.copy(
            clips = newClips,
            currentIndex = newIndex,
            shuffleBag = newBag,
            lastPlayedClipId = newLast
        )
    }

    /**
     * Computes a fresh shuffled bag excluding [currentClipId] when switching modes.
     */
    fun freshBag(pack: SoundPack, currentClipId: String?, random: Random = Random.Default): List<String> {
        val ids = pack.clips.map { it.id }
        if (ids.size <= 1) return emptyList()
        val bag = ids.filter { it != currentClipId }.shuffled(random)
        return bag
    }
}
