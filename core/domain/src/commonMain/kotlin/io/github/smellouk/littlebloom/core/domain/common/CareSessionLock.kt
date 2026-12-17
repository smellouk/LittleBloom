package io.github.smellouk.littlebloom.core.domain.common

import kotlinx.coroutines.sync.Mutex

/**
 * Process-wide lock for read-modify-write on running feeding and sleep sessions. Shared by every
 * use-case instance (the reminder coordinator has its own) and by both session types: a baby is
 * either feeding or asleep, so a start has to see the other type's state without a race.
 */
internal val careSessionLock = Mutex()
