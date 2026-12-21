package com.inshirah.app.data.repository

import android.content.Context
import com.inshirah.app.core.security.AndroidKeystoreVaultCipher
import com.inshirah.app.data.local.InshirahDatabase
import com.inshirah.app.data.local.PersonalVaultEntity
import com.inshirah.app.domain.personal.PersonalRecords
import com.inshirah.app.domain.personal.PersonalRecordsCodec
import com.inshirah.app.domain.personal.PeriodRecord
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class PersonalVaultState(
    val records: PersonalRecords? = null,
    val isLoading: Boolean = true,
    val hasError: Boolean = false
)

class PersonalRepository(context: Context) {
    private val dao = InshirahDatabase.get(context).dao()
    private val cipher = AndroidKeystoreVaultCipher()

    val state: Flow<PersonalVaultState> = dao.observePersonalVault()
        .map { entity ->
            val records = entity?.let { PersonalRecordsCodec.decode(cipher.decrypt(it.encryptedPayload)) }
                ?: PersonalRecords.EMPTY
            PersonalVaultState(records = records, isLoading = false)
        }
        .onStart { emit(PersonalVaultState()) }
        .catch { emit(PersonalVaultState(isLoading = false, hasError = true)) }

    suspend fun read(): PersonalRecords {
        val entity = dao.getPersonalVault() ?: return PersonalRecords.EMPTY
        return PersonalRecordsCodec.decode(cipher.decrypt(entity.encryptedPayload))
    }

    suspend fun startPeriod(today: LocalDate = LocalDate.now()) = update { current ->
        if (current.isPeriodActive) current
        else current.copy(periods = current.periods + PeriodRecord(today.toEpochDay(), null))
    }

    suspend fun endPeriod(today: LocalDate = LocalDate.now()) = update { current ->
        if (!current.isPeriodActive) current
        else current.copy(
            periods = current.periods.dropLast(1) + current.periods.last().copy(
                endEpochDay = maxOf(today.toEpochDay(), current.periods.last().startEpochDay)
            )
        )
    }

    suspend fun adjustQada(delta: Int) = update { current ->
        current.copy(qadaDays = (current.qadaDays.toLong() + delta).coerceIn(0, Int.MAX_VALUE.toLong()).toInt())
    }

    suspend fun addQada(days: Int) {
        if (days <= 0) return
        adjustQada(days)
    }

    suspend fun isPeriodActive(): Boolean = read().isPeriodActive

    private suspend fun update(transform: (PersonalRecords) -> PersonalRecords) = mutationMutex.withLock {
        val updated = transform(read())
        val encrypted = cipher.encrypt(PersonalRecordsCodec.encode(updated))
        dao.upsertPersonalVault(PersonalVaultEntity(encryptedPayload = encrypted))
    }

    private companion object {
        // Multiple screens/receivers may construct repositories; serialize read-modify-write globally.
        val mutationMutex = Mutex()
    }
}
