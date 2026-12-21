package com.inshirah.app.data.repository

import android.content.Context
import com.inshirah.app.core.security.AndroidKeystoreVaultCipher
import com.inshirah.app.data.local.InshirahDatabase
import com.inshirah.app.data.local.PersonalVaultEntity
import com.inshirah.app.domain.personal.PersonalRecords
import com.inshirah.app.domain.personal.PersonalRecordsCodec
import com.inshirah.app.domain.personal.PeriodRecord
import com.inshirah.app.domain.personal.PeriodTimelineRules
import com.inshirah.app.domain.personal.QadaBalanceRules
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
        require(!today.isAfter(LocalDate.now())) { "A period cannot start in the future." }
        require(!current.isPeriodActive) { "There is already an open period record." }
        val updated = PeriodTimelineRules.sortAndValidate(
            current.periods + PeriodRecord(today.toEpochDay(), null)
        )
        current.copy(periods = updated)
    }

    suspend fun addCompletedPeriod(start: LocalDate, end: LocalDate) = update { current ->
        require(!start.isAfter(LocalDate.now()) && !end.isAfter(LocalDate.now())) {
            "Period dates cannot be in the future."
        }
        require(!end.isBefore(start)) { "The end date cannot precede the start date." }
        val updated = PeriodTimelineRules.sortAndValidate(
            current.periods + PeriodRecord(start.toEpochDay(), end.toEpochDay())
        )
        current.copy(periods = updated)
    }

    suspend fun endPeriod(today: LocalDate = LocalDate.now()) = update { current ->
        require(!today.isAfter(LocalDate.now())) { "A period cannot end in the future." }
        val activeIndex = current.periods.indexOfLast { it.endEpochDay == null }
        if (activeIndex < 0) current
        else {
            val active = current.periods[activeIndex]
            require(!today.isBefore(LocalDate.ofEpochDay(active.startEpochDay))) {
                "The end date cannot precede the start date."
            }
            val updated = current.periods.toMutableList().apply {
                this[activeIndex] = active.copy(endEpochDay = today.toEpochDay())
            }
            current.copy(periods = PeriodTimelineRules.sortAndValidate(updated))
        }
    }

    suspend fun updatePeriod(originalStartEpochDay: Long, updatedPeriod: PeriodRecord) = update { current ->
        require(updatedPeriod.startEpochDay <= LocalDate.now().toEpochDay()) { "Period dates cannot be in the future." }
        require(updatedPeriod.endEpochDay == null || updatedPeriod.endEpochDay <= LocalDate.now().toEpochDay()) {
            "Period dates cannot be in the future."
        }
        val index = current.periods.indexOfFirst { it.startEpochDay == originalStartEpochDay }
        require(index >= 0) { "The period record no longer exists." }
        val updated = current.periods.toMutableList().apply { this[index] = updatedPeriod }
        current.copy(periods = PeriodTimelineRules.sortAndValidate(updated))
    }

    suspend fun deletePeriod(startEpochDay: Long) = update { current ->
        require(current.periods.any { it.startEpochDay == startEpochDay }) { "The period record no longer exists." }
        current.copy(periods = current.periods.filterNot { it.startEpochDay == startEpochDay })
    }

    suspend fun adjustQada(delta: Int, date: LocalDate = LocalDate.now()) = update { current ->
        require(!date.isAfter(LocalDate.now())) { "A qada history entry cannot be in the future." }
        QadaBalanceRules.applyAdjustment(current, delta, date)
    }

    suspend fun addQada(days: Int, date: LocalDate = LocalDate.now()) {
        require(days > 0) { "The number of qada days must be positive." }
        adjustQada(days, date)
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
