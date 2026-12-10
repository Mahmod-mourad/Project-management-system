package com.rafqio.projects.feature.profile

import com.rafqio.projects.core.common.AppError
import com.rafqio.projects.core.common.Result
import com.rafqio.projects.core.common.Session
import com.rafqio.projects.core.common.SessionState
import com.rafqio.projects.core.testing.FakeSessions
import com.rafqio.projects.feature.profile.domain.Organisation
import com.rafqio.projects.feature.profile.domain.Profile
import com.rafqio.projects.feature.profile.domain.ProfileEdit
import com.rafqio.projects.feature.profile.domain.ProfileRepository
import kotlinx.coroutines.delay

internal val NOUR = Profile("nour@example.com", "member", "Nour Adel", "0100", "Design")

internal val ACME = Organisation("Acme", members = 3, projects = 2, tasks = 9)

internal fun signedIn() =
    FakeSessions(initial = SessionState.SignedIn(Session("jwt-1", "user-uuid", "tenant-uuid", "member")))

internal class FakeProfileRepository : ProfileRepository {
    var profileAnswer: Result<Profile, AppError> = Result.Success(NOUR)
    var organisationAnswer: Result<Organisation, AppError> = Result.Success(ACME)
    var failWith: AppError? = null
    var takesMillis = 0L
    var newToken: String? = null
    var whileChangingPassword: suspend () -> Unit = {}
    val calls = mutableListOf<String>()

    override suspend fun profile() = profileAnswer.also { calls += "profile" }

    override suspend fun organisation(tenantId: String) = organisationAnswer.also { calls += "organisation $tenantId" }

    override suspend fun update(
        userId: String,
        edit: ProfileEdit,
    ): Result<Profile, AppError> {
        val saved = NOUR.copy(fullName = edit.fullName, phone = edit.phone, department = edit.department)
        return answer("update $userId ${edit.fullName}", saved)
    }

    override suspend fun changePassword(
        current: String,
        new: String,
    ): Result<String?, AppError> {
        whileChangingPassword()
        return answer("change-password", newToken)
    }

    override suspend fun deleteAccount(password: String) = answer("delete-account", Unit)

    override suspend fun logOut() = answer("logout", Unit)

    private suspend fun <T> answer(
        call: String,
        value: T,
    ): Result<T, AppError> {
        calls += call
        delay(takesMillis)
        return failWith?.let { Result.Failure(it) } ?: Result.Success(value)
    }
}
