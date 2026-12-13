package com.memo.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Proveedor de reloj inyectable para evitar System.currentTimeMillis() directo y facilitar tests. */
interface ClockProvider {
    fun nowMillis(): Long
    fun zoneId(): ZoneId

    fun today(): LocalDate = Instant.ofEpochMilli(nowMillis()).atZone(zoneId()).toLocalDate()

    fun nowZoned(): ZonedDateTime = Instant.ofEpochMilli(nowMillis()).atZone(zoneId())

    fun nowLocalMinutes(): Int {
        val zdt = nowZoned()
        return zdt.hour * 60 + zdt.minute
    }
}

/** Implementación real usando el reloj del sistema y la zona horaria local. */
class SystemClockProvider : ClockProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
