package ru.college.propusk.di

import android.content.Context
import ru.college.propusk.BuildConfig
import ru.college.propusk.data.AuthRepository
import ru.college.propusk.data.DemoDataSeeder
import ru.college.propusk.data.PassRepository
import ru.college.propusk.data.RoomPassRepository
import ru.college.propusk.data.SessionManager
import ru.college.propusk.data.db.AppDatabase
import ru.college.propusk.domain.check.PassVerifier
import ru.college.propusk.domain.qr.QrCodec
import java.time.Clock

/** Ручное внедрение зависимостей: объекты создаются один раз на процесс. */
class AppContainer(context: Context) {
    val clock: Clock = Clock.systemDefaultZone()
    val database: AppDatabase = AppDatabase.build(context)
    val session = SessionManager()
    val qrCodec = QrCodec(BuildConfig.QR_SECRET)
    val passRepository: PassRepository = RoomPassRepository(database, clock)
    val authRepository = AuthRepository(database.userDao(), DemoDataSeeder(database, clock), clock)
    val verifier = PassVerifier(passRepository, qrCodec, clock)
}
